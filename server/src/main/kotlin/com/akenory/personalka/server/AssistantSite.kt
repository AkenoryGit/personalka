package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.account.AccountRules
import com.akenory.personalka.domain.account.Feature
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.html.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Connection
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.HexFormat

/** Preview only. Configuration must explicitly enable exactly one trainer, with a separate random access key.
 * Incomplete/invalid configuration disables only this module; the main server remains operational.
 * The key is generated as 32 random bytes, base64url without padding; only its SHA-256 is configured.
 */
class AssistantAccess private constructor(val coachId: String, val origin: String, private val keyHash: ByteArray) {
    fun matches(key: String): Boolean =
        KEY.matches(key) && MessageDigest.isEqual(keyHash, digest(key))

    companion object {
        internal val KEY = Regex("[A-Za-z0-9_-]{43}")
        private val UUID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
        private val DOMAIN = Regex("[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+")
        private val HASH = Regex("[0-9a-fA-F]{64}")

        internal fun digest(text: String): ByteArray =
            MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))

        fun fromEnv(domain: String, env: Map<String, String> = System.getenv()): AssistantAccess? {
            if (env["TRENER_ASSISTANT_ENABLED"] != "true") return null
            val id = env["TRENER_ASSISTANT_COACH_ID"] ?: return null
            val hash = env["TRENER_ASSISTANT_KEY_SHA256"] ?: return null
            if (!UUID.matches(id) || !HASH.matches(hash) || !DOMAIN.matches(domain)) return null
            return AssistantAccess(id, "https://" + domain, HexFormat.of().parseHex(hash))
        }
    }
}

/** At most one active, independently revocable browser session. Never a coach/admin API token.
 * Session state is deliberately in memory: process restart revokes it without schema changes.
 */
internal class AssistantSessions(private val now: () -> Long, private val random: SecureRandom = SecureRandom()) {
    private data class Session(val hash: ByteArray, val csrf: String, val until: Long)
    private var active: Session? = null
    private fun randomKey() = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))

    @Synchronized fun open(): String {
        val key = randomKey()
        active = Session(AssistantAccess.digest(key), randomKey(), now() + MAX_AGE * 1000L)
        return key
    }

    @Synchronized fun csrf(key: String?): String? {
        val s = active ?: return null
        if (s.until <= now()) {
            active = null
            return null
        }
        if (key == null || !AssistantAccess.KEY.matches(key)) return null
        return s.csrf.takeIf { MessageDigest.isEqual(s.hash, AssistantAccess.digest(key)) }
    }

    @Synchronized fun close(key: String?, csrf: String?): Boolean {
        if (!sameText(this.csrf(key), csrf)) return false
        active = null
        return true
    }

    companion object {
        const val COOKIE = "assistant_session"
        const val MAX_AGE = 12 * 60 * 60
    }
}

private data class AssistantRange(val from: LocalDate, val to: LocalDate) {
    companion object {
        fun parse(from: String?, to: String?, today: LocalDate): AssistantRange? {
            val a = if (from == null) today else runCatching { LocalDate.parse(from) }.getOrNull() ?: return null
            val b = if (to == null) a else runCatching { LocalDate.parse(to) }.getOrNull() ?: return null
            if (a.year !in 2000..2100 || b.year !in 2000..2100 || ChronoUnit.DAYS.between(a, b) !in 0L..30L) return null
            return AssistantRange(a, b)
        }
    }
}

private data class AssistantSnapshot(val syncedAt: OffsetDateTime?, val zone: ZoneId)
private data class AssistantSlot(val start: LocalDateTime, val duration: Int?, val type: String?, val location: String?, val status: String)
private data class AssistantSchedule(val slots: List<AssistantSlot>, val incomplete: Boolean)

/** Only authorized coach ID from server configuration is accepted. No client names, IDs, contacts, diary or salary.
 * Public club labels may be used for this coach's own entries; other private owners never appear in the query.
 */
private fun snapshot(c: Connection, accounts: Accounts, access: AssistantAccess, now: Long): AssistantSnapshot? {
    val coach = accounts.byId(c, access.coachId)?.takeIf { it.confirmed && !it.suspended } ?: return null
    if (Feature.SERVER_COPY !in AccountRules.open(accounts.grants(c, coach), ClubTime.today(now))) return null
    val zoneName = c.queryOne(
        "SELECT data->>'timezone' FROM sync_row WHERE owner = ? AND entity = 'coach' AND id = owner AND deleted_at IS NULL ORDER BY seq DESC LIMIT 1",
        coach.id,
    ) { it.getString(1) }
    val zone = runCatching { ZoneId.of(zoneName ?: ClubTime.DEFAULT_ZONE_ID) }.getOrDefault(ZoneId.of(ClubTime.DEFAULT_ZONE_ID))
    val syncedAt = c.queryOne("SELECT synced_at FROM coach WHERE id = ?", coach.id) { it.getObject(1, OffsetDateTime::class.java) }
    return AssistantSnapshot(syncedAt, zone)
}

private fun schedule(c: Connection, access: AssistantAccess, range: AssistantRange): AssistantSchedule {
    // Limit bounds response and database work. Labels: project-owned rows first, then common club reference only.
    // Training rows always come from exactly the configured trainer, regardless of data.coachId or user input.
    val entries = c.query(
        """
        SELECT t.data->>'start', t.data->>'durationMin', t.data->>'status',
          (SELECT r.data->>'name' FROM sync_row r WHERE r.entity = 'training_type' AND r.deleted_at IS NULL
             AND r.owner = t.owner AND r.id = t.data->>'typeId' LIMIT 1),
          (SELECT r.data->>'name' FROM sync_row r WHERE r.entity = 'location' AND r.deleted_at IS NULL
             AND r.owner IN (t.owner, '') AND r.id = t.data->>'locationId'
             ORDER BY (r.owner = t.owner) DESC LIMIT 1)
        FROM sync_row t WHERE t.owner = ? AND t.entity = 'training' AND t.deleted_at IS NULL
          AND substring(t.data->>'start', 1, 10) BETWEEN ? AND ?
        ORDER BY t.data->>'start', t.id LIMIT 501
        """.trimIndent(),
        access.coachId, range.from.toString(), range.to.toString(),
    ) { rs ->
        val start = runCatching { LocalDateTime.parse(rs.getString(1)) }.getOrNull()
        val duration = rs.getString(2)?.toIntOrNull()?.takeIf { it in 5..600 }
        val status = when (rs.getString(3)) {
            "PLANNED" -> "Запланировано"
            "DONE" -> "Проведено"
            "CANCELLED" -> "Отменено"
            else -> "Неизвестный статус"
        }
        start?.let { AssistantSlot(it, duration, rs.getString(4)?.take(100), rs.getString(5)?.take(100), status) }
    }
    return AssistantSchedule(entries.take(500).filterNotNull(), entries.size > 500 || entries.any { it == null })
}

/** PostgreSQL itself rejects writes in these transactions. This never changes the pool's default for the other routes. */
private suspend fun <T> Database.assistantRead(block: (Connection) -> T): T = withContext(Dispatchers.IO) {
    dataSource.connection.use { c ->
        c.isReadOnly = true
        c.autoCommit = false
        try {
            block(c)
        } finally {
            c.rollback()
            c.autoCommit = true
            c.isReadOnly = false
        }
    }
}

/** Disabled unless configured at installation. Independent routes, no database writes or existing auth side effects. */
fun Route.assistantSite(database: Database, auth: Auth, access: AssistantAccess, now: () -> Long) {
    val sessions = AssistantSessions(now)
    val loginLimit = RateLimit(5, now) // independent global limit, not shared with application login
    val readLimit = RateLimit(30, now)
    val accounts = auth.accounts

    get("/assistant") {
        call.privateAssistantHeaders()
        val csrf = sessions.csrf(call.request.cookies[AssistantSessions.COOKIE])
        if (csrf == null) return@get call.assistantLogin()
        if (!readLimit.allow("read")) return@get call.respond(HttpStatusCode.TooManyRequests)
        // Deliberately reject all other selectors. No coach_id, client_id or arbitrary queries are accepted.
        if (call.request.queryParameters.names().any { it != "from" && it != "to" } ||
            call.request.queryParameters.names().any { call.request.queryParameters.getAll(it)?.size != 1 }) {
            return@get call.respond(HttpStatusCode.BadRequest)
        }
        val view = database.assistantRead { c ->
            val snapshot = snapshot(c, accounts, access, now()) ?: return@assistantRead null
            val today = java.time.Instant.ofEpochMilli(now()).atZone(snapshot.zone).toLocalDate()
            val range = AssistantRange.parse(call.request.queryParameters["from"], call.request.queryParameters["to"], today)
            if (range == null) return@assistantRead View.Invalid
            View.Schedule(snapshot, range, schedule(c, access, range))
        }
        when (view) {
            null -> {
                sessions.close(call.request.cookies[AssistantSessions.COOKIE], csrf)
                call.assistantLogin("Доступ закрыт", HttpStatusCode.Forbidden)
            }
            View.Invalid -> call.respond(HttpStatusCode.BadRequest)
            is View.Schedule -> call.assistantPage(view, csrf)
        }
    }

    post("/assistant/login") {
        call.privateAssistantHeaders()
        if (call.request.headers["Origin"] != access.origin) return@post call.respond(HttpStatusCode.Forbidden)
        if (!loginLimit.allow("login")) return@post call.respond(HttpStatusCode.TooManyRequests)
        val form = runCatching { call.receiveParameters() }.getOrNull()
        if (form == null || form.names() != setOf("access_key") || !access.matches(form.getAll("access_key")?.singleOrNull().orEmpty())) {
            return@post call.assistantLogin("Вход не выполнен", HttpStatusCode.Unauthorized)
        }
        if (database.assistantRead { snapshot(it, accounts, access, now()) } == null) {
            return@post call.assistantLogin("Вход не выполнен", HttpStatusCode.Unauthorized)
        }
        val key = sessions.open()
        call.response.header(HttpHeaders.SetCookie, AssistantSessions.COOKIE + "=" + key +
            "; Max-Age=" + AssistantSessions.MAX_AGE + "; Path=/assistant; HttpOnly; Secure; SameSite=Strict")
        call.assistantRedirect()
    }

    post("/assistant/logout") {
        call.privateAssistantHeaders()
        if (call.request.headers["Origin"] != access.origin) return@post call.respond(HttpStatusCode.Forbidden)
        val form = runCatching { call.receiveParameters() }.getOrNull()
        if (!sessions.close(call.request.cookies[AssistantSessions.COOKIE], form?.get("csrf"))) {
            return@post call.respond(HttpStatusCode.Forbidden)
        }
        call.response.header(HttpHeaders.SetCookie, AssistantSessions.COOKIE + "=; Max-Age=0; Path=/assistant; HttpOnly; Secure; SameSite=Strict")
        call.assistantRedirect()
    }
}

private sealed interface View {
    data object Invalid : View
    data class Schedule(val snapshot: AssistantSnapshot, val range: AssistantRange, val data: AssistantSchedule) : View
}

private fun ApplicationCall.privateAssistantHeaders() {
    response.header(HttpHeaders.CacheControl, "private, no-store")
    response.header("Content-Security-Policy", "default-src 'none'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")
    response.header("X-Robots-Tag", "noindex, nofollow")
    // Same-origin form posts keep their Origin header; cross-origin referrers are stripped.
    response.header("Referrer-Policy", "same-origin")
    response.header("X-Content-Type-Options", "nosniff")
    response.header("X-Frame-Options", "DENY")
}

private suspend fun ApplicationCall.assistantRedirect() {
    response.header(HttpHeaders.Location, "/assistant")
    respond(HttpStatusCode.SeeOther)
}

private suspend fun ApplicationCall.assistantLogin(error: String? = null, status: HttpStatusCode = HttpStatusCode.OK) {
    respondHtml(status) {
        lang = "ru"
        head { title { +"Персоналка — отдельный доступ" }; meta(charset = "utf-8"); meta(name = "viewport", content = "width=device-width, initial-scale=1") }
        body {
            h1 { +"Вход в закрытый раздел «Персоналки»" }
            p { +"Отдельный ключ только для чтения. Не пароль аккаунта." }
            error?.let { p { +it } }
            form(action = "/assistant/login", method = FormMethod.post) {
                label { htmlFor = "access_key"; +"Ключ доступа" }
                input(InputType.password, name = "access_key") {
                    id = "access_key"; required = true; maxLength = "43"; autoComplete = "current-password"
                }
                button(type = ButtonType.submit) { +"Войти" }
            }
        }
    }
}

private val slotFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private suspend fun ApplicationCall.assistantPage(view: View.Schedule, csrf: String) {
    val snapshot = view.snapshot
    respondHtml(HttpStatusCode.OK) {
        lang = "ru"
        head { title { +"Персоналка — расписание" }; meta(charset = "utf-8"); meta(name = "viewport", content = "width=device-width, initial-scale=1") }
        body {
            h1 { +"Расписание: только чтение" }
            p { +("Часовой пояс: " + snapshot.zone.id) }
            p { +("Последний обмен с сервером: " + (snapshot.syncedAt?.atZoneSameInstant(snapshot.zone)?.format(slotFormat) ?: "неизвестен")) }
            p { +"Показаны начала тренировок за выбранные даты, только записи, сохранённые на сервере. Изменения на телефоне могут ещё не прийти; отсутствие записи не гарантирует свободное время." }
            form(action = "/assistant", method = FormMethod.get) {
                label { htmlFor = "from"; +"С" }
                input(InputType.date, name = "from") { id = "from"; value = view.range.from.toString(); required = true }
                label { htmlFor = "to"; +"По" }
                input(InputType.date, name = "to") { id = "to"; value = view.range.to.toString(); required = true }
                button(type = ButtonType.submit) { +"Показать" }
            }
            if (view.data.incomplete) p { +"Не все записи отображены. Выберите меньший период и проверьте календарь." }
            if (view.data.slots.isEmpty()) p { +"За выбранные даты на сервере нет отображаемых тренировок." }
            else table {
                thead { tr { for (label in listOf("Начало", "Конец", "Тип", "Место", "Статус")) th { +label } } }
                tbody {
                    for (row in view.data.slots) tr {
                        td { +row.start.format(slotFormat) }
                        td { +(row.duration?.let { row.start.plusMinutes(it.toLong()).format(slotFormat) } ?: "неизвестен") }
                        td { +(row.type ?: "не указан") }
                        td { +(row.location ?: "не указано") }
                        td { +row.status }
                    }
                }
            }
            form(action = "/assistant/logout", method = FormMethod.post) {
                input(InputType.hidden, name = "csrf") { value = csrf }
                button(type = ButtonType.submit) { +"Выйти" }
            }
        }
    }
}
