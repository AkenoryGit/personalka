package com.akenory.personalka.server

import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.competitions.CompetitionRepository
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.groups.GroupRepository
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.sync.SyncApi
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.data.sync.SyncTransport
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.account.AccountRules
import com.akenory.personalka.domain.account.Feature
import com.akenory.personalka.domain.money.SalarySetupRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.slf4j.LoggerFactory
import java.security.MessageDigest
import java.sql.Connection
import java.util.concurrent.ConcurrentHashMap

/** Команда не выполнена, и ничего не записано: [message] помощник пересказывает тренеру или исправляет запрос. */
class HelperRefusal(override val message: String) : Exception(message)

/** Команда показала, что изменится, и сама себя отменила: в [answer] — «было → станет», на сервер не ушло ничего. */
class HelperPreview(val answer: JsonObject) : Exception("Предпросмотр")

/** Подключение, от имени которого пришла команда: тренер и название программы — «ChatGPT», «Claude». */
data class HelperCaller(val coach: Coach, val name: String)

/** Кто может подключать помощника и что подключено. */
class HelperAccess(private val accounts: Accounts, private val now: () -> Long) {

    /** Почта подтверждена, копия на сервере открыта, доступ не приостановлен и администратор подключение не закрыл. */
    fun allowed(c: Connection, coach: Coach): Boolean =
        coach.confirmed && !coach.suspended && !closed(c, coach) &&
            Feature.SERVER_COPY in open(c, coach)

    fun open(c: Connection, coach: Coach): Set<Feature> = AccountRules.open(accounts.grants(c, coach), ClubTime.today(now()))

    fun status(c: Connection, coach: Coach): HelperStatus = HelperStatus(
        !closed(c, coach),
        c.query("SELECT id, name, created_ms, used_ms FROM helper_connection WHERE coach_id = ? AND access_hash IS NOT NULL ORDER BY created_ms", coach.id) {
            HelperLink(it.getString(1), it.getString(2), ClubTime.today(it.getLong(3)).toString(), ClubTime.today(it.getLong(4)).toString())
        },
    )

    fun open(c: Connection, coachId: String, on: Boolean) {
        if (on) {
            c.update("DELETE FROM helper_closed WHERE coach_id = ?", coachId)
        } else {
            c.update("INSERT INTO helper_closed (coach_id) VALUES (?) ON CONFLICT DO NOTHING", coachId)
            c.update("DELETE FROM helper_connection WHERE coach_id = ?", coachId)
        }
    }

    fun disconnect(c: Connection, coachId: String, id: String) {
        c.update("DELETE FROM helper_connection WHERE coach_id = ? AND id = ?", coachId, id)
    }

    private fun closed(c: Connection, coach: Coach) = !coach.admin && c.queryOne("SELECT 1 FROM helper_closed WHERE coach_id = ?", coach.id) { true } == true
}

data class HelperStatus(val enabled: Boolean, val connections: List<HelperLink>)

data class HelperLink(val id: String, val name: String, val created: String, val used: String)

/**
 * Помощник (ChatGPT, Claude) — ещё одно устройство тренера, только на сервере: база в памяти, тот же [SyncRepository]
 * и те же действия репозиториев, что на телефоне. Команда — одна транзакция PostgreSQL: получить новое, выполнить
 * действие, отправить изменённые строки, записать их прежний вид в журнал. Сбой на любом шаге — не записано ничего.
 *
 * Автоматика телефона (закрытие прошедших, архив, продление серий) здесь не запускается: её делает телефон.
 */
class Helper(
    val database: Database,
    val accounts: Accounts,
    private val sync: Sync,
    /** Адрес сайта: по нему программы находят вход. */
    val origin: String = "https://trener.example.ru",
) : AutoCloseable {
    val now: () -> Long get() = sync.now

    /** Адрес, который вставляют в ChatGPT и Claude. */
    val address = "$origin/mcp"
    val access = HelperAccess(accounts, sync.now)
    private val log = LoggerFactory.getLogger("helper")
    private val slots = ConcurrentHashMap<String, Slot>()

    private class Slot {
        val busy = Mutex()

        @Volatile
        var device: HelperDevice? = null

        @Volatile
        var usedAt = 0L

        fun drop() {
            device?.close()
            device = null
        }
    }

    /** Только чтение: действие, записавшее что-нибудь, — ошибка. */
    suspend fun read(caller: HelperCaller, block: suspend (HelperDevice) -> JsonObject): JsonObject = run(caller, write = false, null, block)

    /** Изменение; ответ дополняется номером действия — по нему его отменяют. */
    suspend fun write(caller: HelperCaller, tool: String, request: JsonObject, block: suspend (HelperDevice) -> JsonObject): JsonObject =
        run(caller, write = true, tool to request, block)

    private suspend fun run(caller: HelperCaller, write: Boolean, call: Pair<String, JsonObject>?, block: suspend (HelperDevice) -> JsonObject): JsonObject {
        val slot = slots.computeIfAbsent(caller.coach.id) { Slot() }
        return slot.busy.withLock {
            slot.usedAt = System.currentTimeMillis()
            try {
                if (slot.device == null) makeRoom()
                val device = slot.device ?: HelperDevice(caller.coach.id, sync).also { fresh ->
                    slot.device = fresh
                    // Первая загрузка всей базы — до общей блокировки обмена, чтобы телефоны не ждали.
                    database.tx { c -> fresh.exchange(c, caller.coach, access.open(c, caller.coach)) }
                }
                database.tx { c -> perform(c, caller, device, write, call, block) }
            } catch (e: HelperPreview) {
                // Правки остались только в базе в памяти — она больше не копия сервера.
                slot.drop()
                e.answer
            } catch (e: HelperRefusal) {
                // Отказ до записи: база в памяти та же, что на сервере.
                if (slot.device?.clean() != true) slot.drop()
                throw e
            } catch (e: Throwable) {
                slot.drop()
                throw e
            }
        }
    }

    /** Баз в памяти не больше [LOADED_MAX]: место новой уступает та, которой дольше не пользовались и которая сейчас свободна. */
    private fun makeRoom() {
        val loaded = slots.values.filter { it.device != null }.sortedBy { it.usedAt }
        var extra = loaded.size - LOADED_MAX + 1
        for (slot in loaded) {
            if (extra <= 0) return
            if (!slot.busy.tryLock()) continue
            try {
                slot.drop()
                extra--
            } finally {
                slot.busy.unlock()
            }
        }
    }

    private fun perform(
        c: Connection,
        caller: HelperCaller,
        device: HelperDevice,
        write: Boolean,
        call: Pair<String, JsonObject>?,
        block: suspend (HelperDevice) -> JsonObject,
    ): JsonObject {
        if (write) c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))") { }
        val coach = accounts.byId(c, caller.coach.id)?.takeIf { access.allowed(c, it) } ?: throw HelperRefusal("Доступ помощника к «Персоналке» закрыт")
        device.exchange(c, coach, access.open(c, coach))
        val hash = call?.let { digest(it.first + "|" + it.second) }
        if (hash != null) repeated(c, coach.id, hash)?.let { return it }
        device.journal.clear()
        val answer = runBlocking { withTimeout(COMMAND_MS) { block(device) } }
        if (!write) {
            check(device.clean()) { "Команда чтения изменила данные" }
            return answer
        }
        device.exchange(c, coach, access.open(c, coach))
        if (device.journal.isEmpty()) return answer
        val id = remember(c, coach.id, caller.name, call!!.first, answer.text("result"), hash!!, answer, device.journal.values)
        return JsonObject(answer + ("action_id" to JsonPrimitive(id)))
    }

    /** Программа повторила запрос, не дождавшись ответа: последнее действие то же и только что — ответ прежний, второй раз не пишем. */
    private fun repeated(c: Connection, coachId: String, hash: ByteArray): JsonObject? = c.queryOne(
        "SELECT id, answer, request_hash, at_ms, undone_ms FROM helper_action WHERE coach_id = ? ORDER BY id DESC LIMIT 1", coachId,
    ) { rs ->
        val same = MessageDigest.isEqual(rs.getBytes(3), hash) && rs.getLong(4) > now() - REPEAT_MS && rs.getObject(5) == null
        if (same) JsonObject(Json.parseToJsonElement(rs.getString(2)).jsonObject + ("action_id" to JsonPrimitive(rs.getLong(1)))) else null
    }

    private fun remember(
        c: Connection, coachId: String, name: String, tool: String, title: String, hash: ByteArray, answer: JsonObject, changes: Collection<HelperChange>,
    ): Long = c.queryOne(
        "INSERT INTO helper_action (coach_id, connection_name, at_ms, tool, title, request_hash, answer, changes) VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb) RETURNING id",
        coachId, name, now(), tool, title.take(TITLE_MAX), hash, answer.toString(), buildJsonArray { changes.forEach { add(it.json()) } }.toString(),
    ) { it.getLong(1) }!!

    /** Последние действия помощника, новые сверху. */
    suspend fun actions(coachId: String, limit: Int): List<HelperAction> = database.tx { c -> c.query(
        "SELECT id, connection_name, at_ms, title, undone_ms IS NOT NULL FROM helper_action WHERE coach_id = ? ORDER BY id DESC LIMIT ?", coachId, limit,
    ) { HelperAction(it.getLong(1), it.getString(2), it.getLong(3), it.getString(4), it.getBoolean(5)) } }

    /**
     * Отменить действие: строки возвращаются к прежнему виду, созданные — удаляются. Если хоть одну с тех пор меняли
     * (на телефоне или другой командой), не меняется ничего: чужая правка важнее.
     */
    suspend fun undo(caller: HelperCaller, id: Long?): String {
        val slot = slots.computeIfAbsent(caller.coach.id) { Slot() }
        return slot.busy.withLock {
            database.tx { c ->
                c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))") { }
                val coach = accounts.byId(c, caller.coach.id)?.takeIf { access.allowed(c, it) } ?: throw HelperRefusal("Доступ помощника к «Персоналке» закрыт")
                val (action, title, changes) = c.queryOne(
                    "SELECT id, title, changes::text FROM helper_action WHERE coach_id = ? AND undone_ms IS NULL AND (?::bigint IS NULL OR id = ?::bigint) ORDER BY id DESC LIMIT 1",
                    coach.id, id, id,
                ) { Triple(it.getLong(1), it.getString(2), Json.parseToJsonElement(it.getString(3)) as JsonArray) } ?: throw HelperRefusal("Отменять нечего: действия нет или оно уже отменено")
                val at = now()
                val undone = changes.map { HelperChange.of(it.jsonObject) }
                val back = undone.map { change ->
                    val stored = c.queryOne(
                        "SELECT seq, updated_at, version, data::text FROM sync_row WHERE owner IN (?, ?) AND entity = ? AND id = ?", coach.id, Sync.CLUB, change.entity, change.id,
                    ) { Stored(it.getLong(1), it.getLong(2), it.getLong(3), Json.parseToJsonElement(it.getString(4)).jsonObject) }
                    if (stored == null || stored.seq != change.seq) {
                        throw HelperRefusal("«$title» уже нельзя отменить целиком: эти записи с тех пор меняли. Ничего не изменено — исправьте отдельной командой")
                    }
                    val updated = maxOf(at, stored.updatedAt + 1)
                    val before = change.before
                    val deleted = if (before == null) updated else before["deletedAt"]?.let { (it as? JsonPrimitive)?.longOrNull }
                    val data = JsonObject(
                        (before ?: stored.data) + mapOf(
                            "updatedAt" to JsonPrimitive(updated),
                            "version" to JsonPrimitive(stored.version + 1),
                            "deletedAt" to (deleted?.let { JsonPrimitive(it) } ?: JsonNull),
                        ),
                    )
                    Change(change.entity, change.id, stored.version + 1, updated, deleted, data)
                }
                val results = sync.push(c, coach, HelperDevice.ID, back)
                if (results.any { it.first != PushResult.ACCEPTED }) error("Отмена не записалась")
                follow(c, coach.id, undone.zip(results) { change, r -> Triple(change.entity, change.id, change.was) to r.second!! }.toMap())
                c.update("UPDATE helper_action SET undone_ms = ? WHERE id = ?", at, action)
                title
            }
        }
    }

    /** Отмена вернула строки к виду после прежних действий — и у тех новый номер строки, иначе их уже не отменить. */
    private fun follow(c: Connection, coachId: String, moved: Map<Triple<String, String, Long>, Long>) {
        c.query("SELECT id, changes::text FROM helper_action WHERE coach_id = ? AND undone_ms IS NULL", coachId) {
            it.getLong(1) to (Json.parseToJsonElement(it.getString(2)) as JsonArray).map { row -> HelperChange.of(row.jsonObject) }
        }.forEach { (id, changes) ->
            val fresh = changes.map { it.copy(seq = moved[Triple(it.entity, it.id, it.seq)] ?: it.seq) }
            if (fresh != changes) c.update("UPDATE helper_action SET changes = ?::jsonb WHERE id = ?", JsonArray(fresh.map { it.json() }).toString(), id)
        }
    }

    private data class Stored(val seq: Long, val updatedAt: Long, val version: Long, val data: JsonObject)

    /** Раз в 5 минут: базы, которыми давно не пользовались, — из памяти; старые журнал и ключи — из PostgreSQL. */
    suspend fun keepTidy() {
        selfCheck()
        while (true) {
            for (slot in slots.values) {
                slot.busy.withLock { if (slot.usedAt < System.currentTimeMillis() - IDLE_MS) slot.drop() }
            }
            try {
                database.tx { purge(it) }
            } catch (e: Exception) {
                log.error("Не убраны старые записи помощника: ${e.message}")
            }
            delay(TIDY_MS)
        }
    }

    fun purge(c: Connection) {
        c.update("DELETE FROM helper_action WHERE at_ms < ?", now() - ACTIONS_MS)
        c.update("DELETE FROM helper_spent_refresh WHERE spent_ms < ?", now() - CONNECTION_MS)
        c.update("DELETE FROM helper_connection WHERE used_ms < ? OR (access_hash IS NULL AND code_until < ?)", now() - CONNECTION_MS, now())
        c.update(
            "DELETE FROM helper_client x WHERE created_ms < ? AND NOT EXISTS (SELECT 1 FROM helper_connection h WHERE h.client_id = x.id)", now() - CONNECTION_MS,
        )
    }

    /** База в памяти открывается на этом сервере: ошибка видна в журнале сразу после выкладки, остальной сервер работает. */
    private suspend fun selfCheck() {
        try {
            HelperDevice("", sync).use { it.settings.places.first() }
            log.info("Помощник готов")
        } catch (e: Throwable) {
            log.error("Помощник не запустится: ${e.message}", e)
        }
    }

    override fun close() = slots.values.forEach { it.drop() }

    companion object {
        private const val LOADED_MAX = 6
        private const val COMMAND_MS = 20_000L
        private const val REPEAT_MS = 2 * 60_000L
        private const val IDLE_MS = 10 * 60_000L
        private const val TIDY_MS = 5 * 60_000L
        private const val TITLE_MAX = 300
        private const val ACTIONS_MS = 14 * 24 * 60 * 60_000L

        /** Подключением не пользовались столько — вход заново. */
        const val CONNECTION_MS = 90 * 24 * 60 * 60_000L

        fun digest(text: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
    }
}

data class HelperAction(val id: Long, val from: String, val at: Long, val title: String, val undone: Boolean)

/** Строка, которую изменила команда: [before] — данные до неё (`null` — не было), [seq] — номер после, [was] — номер до. */
data class HelperChange(val entity: String, val id: String, val before: JsonObject?, val seq: Long, val was: Long) {
    fun json() = buildJsonObject {
        put("entity", entity)
        put("id", id)
        put("before", before ?: JsonNull)
        put("seq", seq)
        put("was", was)
    }

    companion object {
        fun of(json: JsonObject) = HelperChange(json.text("entity"), json.text("id"), json["before"] as? JsonObject, json["seq"]!!.jsonPrimitive.long, json["was"]!!.jsonPrimitive.long)
    }
}

/** База одного тренера в памяти сервера и действия над ней — те же классы, что в приложении. */
class HelperDevice(coachId: String, private val sync: Sync) : SyncTransport, AutoCloseable {
    val now: () -> Long = sync.now
    val db = inMemoryPersonalkaDatabase()
    val calendar = CalendarRepository(db, clock = now)
    val clients = ClientRepository(db, now)
    val groups = GroupRepository(db, now)
    val competitions = CompetitionRepository(db, now)

    /** Открыты ли аккаунту виды оплаты: закрыты — схем, налога и аванса нет и в ответах, как в приложении. */
    private val payTypes = MutableStateFlow(true)
    val settings = SettingsRepository(db, payTypes, now)

    /** Изменённое текущей командой: по строке — вид до первой записи и номер после последней. */
    val journal = LinkedHashMap<Pair<String, String>, HelperChange>()

    private val repository = SyncRepository(
        db,
        this,
        MemoryTokens(coachId),
        MemoryPrefs().apply {
            putBoolean(SyncRepository.CONNECTED, true)
            putString(SyncRepository.DEVICE, ID)
        },
        clock = now,
    )
    private var connection: Connection? = null
    private var coach: Coach? = null

    /** Отправить изменённое и получить новое — внутри транзакции [c]; [open] — открытые аккаунту возможности. */
    fun exchange(c: Connection, coach: Coach, open: Set<Feature>) {
        connection = c
        this.coach = coach
        payTypes.value = SalarySetupRules.payTypes(open)
        try {
            runBlocking {
                if (!repository.sync()) error("Обмен помощника: ${repository.state.value.problem} ${repository.state.value.error.orEmpty()}")
            }
        } finally {
            connection = null
        }
    }

    /** Неотправленных правок нет. */
    fun clean(): Boolean = runBlocking { repository.pendingNow() } == 0

    override suspend fun push(token: String, schemaVersion: Int, device: String, changes: List<JsonObject>): JsonObject {
        val c = connection!!
        val coach = coach!!
        val list = changes(buildJsonObject { put("changes", JsonArray(changes)) }).map { change ->
            val stored = c.queryOne(
                "SELECT updated_at, data::text, seq FROM sync_row WHERE owner = ? AND entity = ? AND id = ?", sync.owner(change, coach.id), change.entity, change.id,
            ) { Triple(it.getLong(1), Json.parseToJsonElement(it.getString(2)).jsonObject, it.getLong(3)) }
            journal.getOrPut(change.entity to change.id) { HelperChange(change.entity, change.id, stored?.second?.takeIf { it.isNotEmpty() }, 0, stored?.third ?: 0) }
            // Часы телефона могли уйти вперёд: команда выполнена по свежим данным, значит её правка — последняя.
            if (stored == null || stored.first < change.updatedAt) return@map change
            val at = stored.first + 1
            change.copy(updatedAt = at, data = if (change.data.isEmpty()) change.data else JsonObject(change.data + ("updatedAt" to JsonPrimitive(at))))
        }
        val results = sync.push(c, coach, device, list)
        return buildJsonObject {
            putJsonArray("results") {
                list.zip(results).forEach { (change, result) ->
                    if (result.first == PushResult.CLUB_ONLY) throw HelperRefusal("Это общие данные клуба — их меняет только администратор")
                    check(result.first == PushResult.ACCEPTED) { "Сервер не принял ${change.entity}" }
                    journal.computeIfPresent(change.entity to change.id) { _, was -> was.copy(seq = result.second!!) }
                    addJsonObject { put("status", result.first.code) }
                }
            }
        }
    }

    override suspend fun pull(token: String, schemaVersion: Int, since: Long, limit: Int, purged: Long?): JsonObject {
        val page = sync.pull(connection!!, coach!!.id, since, limit + 1, purged) ?: throw AccountException(SyncApi.FULL_SYNC, "Нужна полная синхронизация")
        return pullPage(page.rows, page.purged, since, limit)
    }

    override suspend fun deleteData(token: String) = error("Помощник не стирает данные")

    override fun close() = db.close()

    companion object {
        /** Устройство в `sync_row`: по нему видно, что строку записал помощник. */
        const val ID = "assistant"
    }
}
