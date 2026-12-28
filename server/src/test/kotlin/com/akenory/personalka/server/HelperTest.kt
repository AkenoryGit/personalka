package com.akenory.personalka.server

import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.assertNull
import io.ktor.client.request.bearerAuth
import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.groups.GroupRepository
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.sync.SyncApi
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.group.GroupDraft
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.PlaceDraft
import com.akenory.personalka.domain.reference.TypePresets
import com.akenory.personalka.domain.training.Repeat
import com.akenory.personalka.domain.training.TrainingDraft
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.parameters
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.security.MessageDigest
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** ChatGPT и Claude: вход, команды и отмена — вместе с настоящими телефонами на том же сервере. */
class HelperTest {
    private val mailer = RecordingMailer()
    private val password = "плавание-2026"
    private val admin = "admin@example.ru"
    private val other = "other@example.ru"

    /** Суббота 24.10.2026, 15:00 по Москве; каждое обращение к часам чуть позже предыдущего. */
    private var clock = 1_792_843_200_000L
    private val monday = LocalDate(2026, 10, 26)
    private val back = "https://claude.ai/api/mcp/auth_callback"
    private val verifier = "v".repeat(50)

    private fun withServer(block: suspend ApplicationTestBuilder.(Database) -> Unit) = testApplication {
        val database = Database.connect(TestDb.fresh())
        application { trener(database, auth = Auth(mailer, setOf(admin), Passwords(memoryKb = 1024, iterations = 1)), sync = Sync { clock }) }
        block(database)
    }

    private suspend fun HttpResponse.obj(): JsonObject = Json.parseToJsonElement(bodyAsText()).jsonObject

    private suspend fun ApplicationTestBuilder.signUp(email: String): String {
        suspend fun send(path: String, vararg fields: Pair<String, String>) = client.post(path) {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { fields.forEach { (k, v) -> put(k, v) } }.toString())
        }
        send("/api/v1/auth/register", "email" to email, "password" to password, "display_name" to "Иван Петров")
        return send("/api/v1/auth/confirm", "email" to email, "password" to password, "code" to mailer.lastCode(), "device_name" to "Телефон").obj().text("token")
    }

    /** Телефон тренера: та же база и та же синхронизация, что в приложении. */
    private inner class Phone(http: HttpClient, token: String) {
        val db = inMemoryPersonalkaDatabase()
        private val now = { clock++ }
        val calendar = CalendarRepository(db, clock = now)
        val clients = ClientRepository(db, now)
        val groups = GroupRepository(db, now)
        val settings = SettingsRepository(db, clock = now)
        val sync = SyncRepository(db, SyncApi(http) { "" }, MemoryTokens(token), MemoryPrefs(), clock = now)
        lateinit var orlov: String
        lateinit var orlova: String

        suspend fun fill() {
            settings.completeFirstRun(
                CoachName("Петров", "Иван"), listOf(PlaceDraft("Большой бассейн", "ББ"), PlaceDraft("Детский бассейн", "ДБ")),
                listOf(
                    TypePresets.of(TrainingKind.PERSONAL).copy(name = "Персональная", shortName = "ПТ"),
                    TypePresets.of(TrainingKind.GROUP).copy(name = "Группа", shortName = "ГР"),
                ),
            )
            calendar.settings.savePersonal(true)
            calendar.reminders.saveDiary(true)
            orlov = clients.create(ClientDraft(lastName = "Орлов", firstName = "Артём", contactPhone = "+7 900 000-00-00", privateNote = "Тайная заметка"))
            orlova = clients.create(ClientDraft(lastName = "Орлова", firstName = "Анна"))
        }

        suspend fun add(clientId: String, start: LocalDateTime, repeat: Repeat? = null): String {
            val form = calendar.forms.form().first()
            val r = calendar.forms.create(TrainingDraft(start, form.types.first { it.kind == TrainingKind.PERSONAL }.id, listOf(clientId), locationId = form.places.first().id, repeat = repeat))
            return assertNotNull((r as SaveResult.Saved).createdId)
        }

        suspend fun exchange() = assertTrue(sync.sync(), sync.state.value.toString())
        suspend fun week() = calendar.trainings(monday, LocalDate(2026, 11, 1)).first()
        suspend fun state(id: String) = calendar.cards.card(id).first()?.state
    }

    private suspend fun ApplicationTestBuilder.phone(email: String = admin): Phone {
        val phone = Phone(client, signUp(email))
        phone.fill()
        assertTrue(phone.sync.connect(), phone.sync.state.value.toString())
        return phone
    }

    /** Адрес из ответа `/me`: по нему приложение показывает «ChatGPT и Claude». */
    private suspend fun ApplicationTestBuilder.helperUrl(token: String): String? =
        (Json.parseToJsonElement(client.get("/api/v1/me") { bearerAuth(token) }.bodyAsText()).jsonObject["helper_url"] as? JsonPrimitive)?.content

    @Test
    fun addressIsShownOnlyWhereItIsOpen() = withServer { db ->
        assertEquals("https://trener.example.ru/mcp", helperUrl(signUp(admin)))
        val token = signUp(other)
        val coach = db.tx { c -> c.queryOne("SELECT id FROM coach WHERE email = ?", other) { it.getString(1) }!! }
        assertEquals("https://trener.example.ru/mcp", helperUrl(token))
        val access = HelperAccess(Accounts(setOf(admin), Passwords(memoryKb = 1024, iterations = 1))) { clock }
        db.tx { c -> access.open(c, coach, false) }
        assertNull(helperUrl(token))
        val oauth = Json.parseToJsonElement(client.get("/.well-known/oauth-authorization-server").bodyAsText()).jsonObject
        assertContains(oauth["scopes_supported"].toString(), "offline_access")
    }

    // --- Вход ---

    private suspend fun ApplicationTestBuilder.register(redirect: String = back) = client.post("/mcp/register") {
        contentType(ContentType.Application.Json)
        setBody("""{"client_name":"Claude","redirect_uris":["$redirect"],"token_endpoint_auth_method":"none"}""")
    }

    private suspend fun ApplicationTestBuilder.approve(clientId: String, email: String, pass: String = password, redirect: String = back): HttpResponse {
        val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        return createClient { followRedirects = false }.submitForm(
            "/mcp/authorize",
            parameters {
                append("client_id", clientId); append("redirect_uri", redirect); append("response_type", "code"); append("code_challenge", challenge)
                append("code_challenge_method", "S256"); append("state", "s1"); append("email", email); append("password", pass)
            },
        )
    }

    private suspend fun ApplicationTestBuilder.token(vararg fields: Pair<String, String>) = client.submitForm("/mcp/token", parameters { fields.forEach { (k, v) -> append(k, v) } })

    private suspend fun ApplicationTestBuilder.link(email: String = admin): Triple<String, String, String> {
        val id = register().obj().text("client_id")
        val answer = approve(id, email)
        assertEquals(HttpStatusCode.Found, answer.status, answer.bodyAsText())
        val url = Url(answer.headers[HttpHeaders.Location]!!)
        assertEquals("s1", url.parameters["state"])
        val keys = token("grant_type" to "authorization_code", "client_id" to id, "code" to url.parameters["code"]!!, "redirect_uri" to back, "code_verifier" to verifier).obj()
        return Triple(id, keys.text("access_token"), keys.text("refresh_token"))
    }

    private suspend fun ApplicationTestBuilder.rpc(key: String, method: String, params: JsonObject = JsonObject(emptyMap())) = client.post("/mcp") {
        header(HttpHeaders.Authorization, "Bearer $key")
        contentType(ContentType.Application.Json)
        setBody(buildJsonObject { put("jsonrpc", "2.0"); put("id", 1); put("method", method); put("params", params) }.toString())
    }

    private suspend fun ApplicationTestBuilder.raw(key: String, tool: String, args: JsonObjectBuilder.() -> Unit): Pair<Boolean, String> {
        val result = rpc(key, "tools/call", buildJsonObject { put("name", tool); putJsonObject("arguments", args) }).obj()["result"]!!.jsonObject
        return result["isError"]!!.jsonPrimitive.boolean to result["content"]!!.jsonArray[0].jsonObject.text("text")
    }

    private suspend fun ApplicationTestBuilder.ok(key: String, tool: String, args: JsonObjectBuilder.() -> Unit = {}): JsonObject {
        val (error, text) = raw(key, tool, args)
        assertFalse(error, "$tool: $text")
        return Json.parseToJsonElement(text).jsonObject
    }

    private suspend fun ApplicationTestBuilder.refused(key: String, tool: String, args: JsonObjectBuilder.() -> Unit): String {
        val (error, text) = raw(key, tool, args)
        assertTrue(error, "$tool: $text")
        assertFalse(text.startsWith("Команда не выполнилась"), text)
        return text
    }

    @Test
    fun signInGivesRotatingKeysAndPasswordChangeClosesThem() = withServer { db ->
        signUp(admin)
        val closed = client.post("/mcp") { setBody("{}") }
        assertEquals(HttpStatusCode.Unauthorized, closed.status)
        assertContains(closed.headers[HttpHeaders.WWWAuthenticate]!!, "/.well-known/oauth-protected-resource/mcp")
        assertEquals("S256", client.get("/.well-known/oauth-authorization-server").obj()["code_challenge_methods_supported"]!!.jsonArray[0].jsonPrimitive.content)
        assertEquals(HttpStatusCode.BadRequest, register("https://evil.example/cb").status)

        val id = register().obj().text("client_id")
        assertContains(approve(id, admin, "не тот пароль").bodyAsText(), "не подходят")
        assertContains(approve(id, admin, redirect = "https://claude.ai/other").bodyAsText(), "Адрес возврата")
        val code = Url(approve(id, admin).headers[HttpHeaders.Location]!!).parameters["code"]!!
        assertEquals(HttpStatusCode.BadRequest, token("grant_type" to "authorization_code", "client_id" to id, "code" to code, "code_verifier" to "x".repeat(50)).status)
        assertEquals(HttpStatusCode.BadRequest, token("grant_type" to "authorization_code", "client_id" to id, "code" to code, "code_verifier" to verifier).status)

        val (claude, access, refresh) = link()
        assertEquals("2025-06-18", rpc(access, "initialize", buildJsonObject { put("protocolVersion", "2025-06-18") }).obj()["result"]!!.jsonObject.text("protocolVersion"))
        assertTrue(rpc(access, "tools/list").obj()["result"]!!.jsonObject["tools"]!!.jsonArray.size > 20)

        suspend fun refresh(key: String) = token("grant_type" to "refresh_token", "client_id" to claude, "refresh_token" to key)
        clock += 61 * 60_000
        assertEquals(HttpStatusCode.Unauthorized, rpc(access, "ping").status)
        refresh(refresh)
        // Ответ потерялся: спустя час прежний ключ ещё действует, ведь новым не пользовались.
        clock += 60 * 60_000
        val second = refresh(refresh).obj()
        assertEquals(HttpStatusCode.OK, rpc(second.text("access_token"), "ping").status)
        // А теперь прежний ключ — чужой: подключение закрывается целиком.
        clock += 10 * 60_000
        assertEquals(HttpStatusCode.BadRequest, refresh(refresh).status)
        assertEquals(HttpStatusCode.Unauthorized, rpc(second.text("access_token"), "ping").status)

        val again = link().second
        db.tx { c -> Accounts(setOf(admin), Passwords(memoryKb = 1024, iterations = 1)).let { it.setPassword(c, it.byEmail(c, admin)!!.id, "новый-пароль-2026") } }
        assertEquals(HttpStatusCode.Unauthorized, rpc(again, "ping").status)
    }

    @Test
    fun changesReachThePhoneAndCanBeUndone() = withServer {
        val phone = phone()
        val at = LocalDateTime(2026, 10, 27, 17, 0)
        val id = phone.add(phone.orlov, at)
        phone.exchange()
        val key = link().second

        val schedule = ok(key, "get_schedule") { put("from", "2026-10-26"); put("to", "2026-11-01") }
        assertEquals(id, schedule["trainings"]!!.jsonArray.single().jsonObject.text("training_id"))

        val moved = ok(key, "update_training") { put("training_id", id); put("time", "18:30") }
        phone.exchange()
        assertEquals(LocalDateTime(2026, 10, 27, 18, 30), phone.state(id)!!.start)

        // Повтор того же запроса (программа не дождалась ответа) — прежний ответ, второго действия нет.
        assertEquals(moved, ok(key, "update_training") { put("training_id", id); put("time", "18:30") })
        assertEquals(1, ok(key, "list_actions")["actions"]!!.jsonArray.size)

        ok(key, "undo")
        phone.exchange()
        assertEquals(at, phone.state(id)!!.start)

        // Новая тренировка: клиент по имени, тип и место — как обычно; отмена убирает её с телефона.
        val double = ok(key, "create_training") { put("date", "2026-10-27"); put("time", "17:20"); putJsonArray("clients") { add("Анна Орлова") }; put("type", "Персональная") }
        assertContains(double["warnings"].toString(), "Орлов")
        ok(key, "undo")
        val made = ok(key, "create_training") { put("date", "2026-10-28"); put("time", "9:00"); putJsonArray("clients") { add("Анна Орлова") }; put("place", "ДБ"); put("type", "Персональная") }
        phone.exchange()
        assertEquals(2, phone.week().size)
        assertEquals("ДБ", phone.week().first { it.id == made.text("training_id") }.placeShort)
        ok(key, "undo") { put("action_id", made["action_id"]!!) }
        phone.exchange()
        assertEquals(listOf(id), phone.week().map { it.id })
    }

    @Test
    fun undoRefusesWhenThePhoneChangedTheRowLater() = withServer {
        val phone = phone()
        val id = phone.add(phone.orlov, LocalDateTime(2026, 10, 27, 17, 0))
        phone.exchange()
        val key = link().second
        val action = ok(key, "cancel_training") { put("training_id", id); put("reason", "Болеет") }["action_id"]!!
        clock += 60_000
        phone.exchange()
        assertTrue(phone.week().single().cancelled)
        phone.calendar.cards.restore(id)
        phone.exchange()
        assertContains(refused(key, "undo") { put("action_id", action) }, "нельзя отменить")
        clock += 60_000
        phone.exchange()
        assertFalse(phone.week().single().cancelled)
    }

    /** Телефон был без связи: его правка другой тренировки и правка помощника не мешают друг другу, часы вперёд — тоже. */
    @Test
    fun offlinePhoneAndHelperBothKeepTheirEdits() = withServer {
        val phone = phone()
        val first = phone.add(phone.orlov, LocalDateTime(2026, 10, 27, 17, 0))
        val second = phone.add(phone.orlova, LocalDateTime(2026, 10, 28, 17, 0))
        clock += 4 * 60_000
        phone.calendar.diaries.savePlan(first, "План с телефона")
        phone.exchange()
        clock -= 4 * 60_000
        val key = link().second

        phone.calendar.diaries.savePlan(second, "Без связи")
        ok(key, "save_diaries") { putJsonArray("items") { addJsonObject { put("training_id", first); put("plan", "От помощника") } }; put("mode", "append") }
        clock += 5 * 60_000
        phone.exchange()
        assertEquals("План с телефона\nОт помощника", phone.calendar.diaries.diary(first)!!.plan)
        assertEquals("Без связи", ok(key, "get_training") { put("training_id", second) }.text("plan"))
        assertContains(refused(key, "save_diaries") { putJsonArray("items") { addJsonObject { put("training_id", second); put("plan", "Другое") } } }, "уже заполнены")
    }

    /** Диктовка за день (задача №2): история клиента, несколько занятий одной командой, у сплита — каждому своё, спорное не затирается. */
    @Test
    fun diariesFromOneDictation() = withServer {
        val phone = phone()
        val form = phone.calendar.forms.form().first()
        phone.settings.addType(TypePresets.of(TrainingKind.SPLIT).copy(name = "Сплит", shortName = "СП"))
        val split = phone.calendar.forms.form().first().types.first { it.kind == TrainingKind.SPLIT }.id
        val kids = phone.groups.create(GroupDraft("Дельфины", form.types.first { it.kind == TrainingKind.GROUP }.id, form.places.first().id))
        phone.groups.addMember(kids, phone.orlova, LocalDate(2026, 9, 1))
        // «Сейчас» — суббота 24 октября, полдень.
        val old = phone.add(phone.orlov, LocalDateTime(2026, 6, 2, 9, 0))
        val single = phone.add(phone.orlov, LocalDateTime(2026, 10, 22, 9, 0))
        val pair = assertNotNull(
            (phone.calendar.forms.create(TrainingDraft(LocalDateTime(2026, 10, 22, 10, 0), split, listOf(phone.orlov, phone.orlova), locationId = form.places.first().id)) as SaveResult.Saved).createdId,
        )
        val group = assertNotNull(
            (phone.calendar.forms.create(TrainingDraft(LocalDateTime(2026, 10, 22, 11, 0), form.types.first { it.kind == TrainingKind.GROUP }.id, emptyList(), kids, form.places.first().id)) as SaveResult.Saved).createdId,
        )
        phone.add(phone.orlov, LocalDateTime(2026, 10, 29, 9, 0))
        phone.calendar.diaries.saveFact(old, "Июньская запись")
        phone.exchange()
        val key = link().second
        suspend fun ids(args: JsonObjectBuilder.() -> Unit) = ok(key, "get_diaries", args)["diaries"]!!.jsonArray.map { it.jsonObject.text("training_id") }

        assertEquals(listOf(old, single, pair), ids { put("client", "Орлов Артём"); put("last", 10) })
        assertEquals(listOf(pair), ids { put("client", "Орлов Артём"); put("last", 1) })
        assertEquals(listOf(group), ids { put("group", "Дельфины"); put("last", 5) })
        assertEquals(listOf(single, pair, group), ids { put("from", "2026-10-22"); put("only_empty", true) })
        assertContains(refused(key, "get_diaries") { put("last", 5) }, "client или group")
        assertContains(refused(key, "get_diaries") { put("client", "Орлов Артём") }, "last")

        // Ошибка в одном занятии — не записано ни одно.
        assertContains(
            refused(key, "save_diaries") {
                putJsonArray("items") {
                    addJsonObject { put("training_id", single); put("fact", "Кроль") }
                    addJsonObject { put("training_id", group); putJsonArray("behavior") { addJsonObject { put("client", "Орлова"); put("text", "Старалась") } } }
                }
            },
            "такого поля дневника нет",
        )
        assertEquals("", ok(key, "get_training") { put("training_id", single) }.text("fact").replace("null", ""))

        ok(key, "save_diaries") {
            putJsonArray("items") {
                // Следующая у Орлова — сплит в тот же день: план ложится туда, как в приложении (4.3).
                addJsonObject { put("training_id", single); put("fact", "Кроль 4×50"); put("next_plan", "Повороты") }
                addJsonObject {
                    put("training_id", pair); put("fact", "Ноги")
                    putJsonArray("behavior") {
                        addJsonObject { put("client", "Орлов Артём"); put("text", "Устал") }
                        addJsonObject { put("client", "Орлова"); put("text", "Старалась") }
                    }
                }
                addJsonObject { put("training_id", group); put("fact", "Старты") }
            }
        }
        phone.exchange()
        assertEquals(emptyList(), ids { put("from", "2026-10-22"); put("only_empty", true) })
        assertEquals(mapOf(phone.orlov to "Устал", phone.orlova to "Старалась"), phone.calendar.diaries.diary(pair)!!.behavior.associate { it.clientId to it.text })
        assertEquals("Повороты", phone.calendar.diaries.diary(pair)!!.plan)
        assertEquals("Старты", phone.calendar.diaries.diary(group)!!.fact)

        // Заполненное не затирается, пустое рядом — пишется; отмена возвращает как было.
        clock += 60_000
        val again = ok(key, "save_diaries") { putJsonArray("items") { addJsonObject { put("training_id", single); put("fact", "Другое"); put("plan", "Кроль") } } }
        assertEquals(1, again["kept"]!!.jsonArray.size)
        clock += 60_000
        phone.exchange()
        assertEquals("Кроль 4×50" to "Кроль", phone.calendar.diaries.diary(single)!!.let { it.fact to it.plan })
        ok(key, "undo")
        ok(key, "undo")
        clock += 60_000
        phone.exchange()
        assertEquals("" to "", phone.calendar.diaries.diary(single)!!.let { it.fact to it.plan })
        assertEquals("", phone.calendar.diaries.diary(pair)!!.plan)
    }

    @Test
    fun helperAsksInsteadOfGuessing() = withServer {
        val phone = phone()
        val id = phone.add(phone.orlov, LocalDateTime(2026, 10, 27, 17, 0), Repeat(setOf(DayOfWeek.TUESDAY)))
        phone.exchange()
        val key = link().second
        assertContains(refused(key, "update_training") { put("training_id", id); put("time", "18:00") }, "scope=only_this")
        assertContains(refused(key, "delete_training") { put("training_id", id); put("scope", "only_this") }, "confirm=true")
        assertContains(refused(key, "get_client") { put("client", "Орл") }, "Похожие")
        assertContains(refused(key, "get_client") { put("client", id); put("clientt", "x") }, "«clientt»")
        val text = ok(key, "get_client") { put("client", "Орлов") }.toString()
        assertContains(text, "Артём")
        // Номер ищем без идентификаторов: в случайном id «900» тоже встречается, и тест изредка падал зря.
        val shown = text.replace(Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"), "id")
        assertFalse("Тайная" in shown || "900" in shown, shown)
        assertEquals(0, ok(key, "list_actions")["actions"]!!.jsonArray.size)

        ok(key, "update_training") { put("training_id", id); put("time", "18:00"); put("scope", "following") }
        phone.exchange()
        assertTrue(phone.calendar.trainings(monday, LocalDate(2026, 11, 30)).first().let { l -> l.size > 3 && l.all { it.start.hour == 18 } })
    }

    @Test
    fun everyKindOfDataIsWritten() = withServer {
        val phone = phone()
        val form = phone.calendar.forms.form().first()
        val group = phone.groups.create(GroupDraft("Дельфины", form.types.first { it.kind == TrainingKind.GROUP }.id, form.places.first().id))
        phone.exchange()
        val key = link().second
        val petr = ok(key, "create_client") { put("last_name", "Белов"); put("first_name", "Пётр"); put("birth_date", "2015-03-02"); put("sex", "мужской") }.text("client_id")
        ok(key, "update_client") { put("client", "Орлов Артём"); put("add_note", "Новое") }
        ok(key, "change_group_member") { put("group", "Дельфины"); put("client", "Белов Петр"); put("action", "add") }
        ok(key, "change_group_member") { put("group", "Дельфины"); put("client", "Орлова"); put("action", "add") }
        val swim = ok(key, "create_training") { put("date", "2026-10-24"); put("time", "13:00"); put("group", "Дельфины") }.text("training_id")
        ok(key, "mark_training") { put("training_id", swim); put("done", true); putJsonArray("absent") { add("Орлова") } }
        val cup = ok(key, "save_competition") { put("name", "Кубок"); put("date", "2026-11-15"); putJsonArray("add_clients") { add(petr) } }.text("competition_id")
        ok(key, "save_start") { put("competition_id", cup); put("client", petr); put("style", "брасс"); put("distance_m", 50); put("entry_time", "45,10") }
        ok(key, "save_competition") { put("competition_id", cup); put("due_date", "2026-11-08") }
        ok(key, "save_competition") { put("competition_id", cup); put("place", "Олимп") }
        suspend fun dueDate() = ok(key, "get_competitions")["competitions"]!!.jsonArray.single().jsonObject["due_date"]
        assertEquals(JsonPrimitive("2026-11-08"), dueDate(), "правка места не стирает срок")
        assertContains(refused(key, "save_competition") { put("competition_id", cup); put("due_date", "2026-11-16") }, "не позже дня соревнования")
        ok(key, "save_competition") { put("competition_id", cup); put("due_date", "") }
        assertEquals(JsonNull, dueDate(), "пустая строка убирает срок")
        ok(key, "save_result") { put("client", petr); put("style", "вольный"); put("distance_m", 50); put("time", "38,20") }
        ok(key, "save_block") { put("kind", "personal"); put("title", "Врач"); put("date", "2026-10-26"); put("time", "10:00"); put("end_time", "11:00") }
        ok(key, "save_block") { put("kind", "restriction"); put("title", "Ремонт"); put("place", "ББ"); put("date", "2026-10-26"); put("time", "12:00"); put("end_time", "14:00") }
        assertContains(refused(key, "create_training") { put("date", "2026-10-26"); put("time", "12:30"); putJsonArray("clients") { add(petr) }; put("place", "ББ"); put("type", "ПТ") }, "ignore_conflicts")
        val zones = ok(key, "get_schedule") { put("from", "2026-10-26") }["zones"]!!.jsonArray.map { it.jsonObject }
        assertEquals(setOf("Врач", "Ремонт"), zones.map { it.text("title") }.toSet(), zones.toString())
        ok(key, "change_block") { put("block_id", zones.first { it.text("title") == "Врач" }.text("id")); put("action", "delete"); put("confirm", true) }
        ok(key, "get_groups"); ok(key, "get_results") { put("client", petr) }; ok(key, "get_competitions"); ok(key, "find_clients"); ok(key, "overview")

        phone.exchange()
        assertEquals("Тайная заметка\nНовое", phone.clients.client(phone.orlov).first()!!.privateNote)
        assertEquals(2, phone.groups.rows(monday).first().single { it.group.id == group }.membersOn(monday).size)
        assertEquals(2, phone.calendar.results.results(petr).first().size + 1)
        val marks = phone.state(swim)!!.participants.associate { it.clientId to it.status.name }
        assertEquals("ATTENDED", marks[petr])
        assertNotEquals("ATTENDED", marks[phone.orlova])
        assertEquals(listOf("Ремонт"), phone.calendar.zones(monday, LocalDate(2026, 10, 27)).first().map { it.reason })
        // Всё созданное помощником отменяется с конца до начала — на телефоне остаётся то, что было.
        while (ok(key, "list_actions")["actions"]!!.jsonArray.any { !it.jsonObject["undone"]!!.jsonPrimitive.boolean }) ok(key, "undo")
        phone.exchange()
        assertEquals(2, phone.calendar.forms.form().first().clients.size)
        assertEquals("Тайная заметка", phone.clients.client(phone.orlov).first()!!.privateNote)
        assertEquals(emptyList(), phone.week())
    }

    @Test
    fun coachesSeeOnlyTheirOwnAndAdminCanClose() = withServer { db ->
        val owner = phone()
        val id = owner.add(owner.orlov, LocalDateTime(2026, 10, 27, 17, 0))
        owner.exchange()
        val colleague = phone(other)
        val coach = db.tx { c -> c.queryOne("SELECT id FROM coach WHERE email = ?", other) { it.getString(1) }!! }
        val key = link(other).second
        assertEquals(0, ok(key, "get_schedule") { put("from", "2026-10-26"); put("to", "2026-11-01") }["trainings"]!!.jsonArray.size)
        refused(key, "cancel_training") { put("training_id", id) }
        assertContains(refused(key, "undo") {}, "Отменять нечего")
        colleague.exchange()
        owner.exchange()
        assertFalse(owner.week().single().cancelled)
        val access = HelperAccess(Accounts(setOf(admin), Passwords(memoryKb = 1024, iterations = 1))) { clock }
        db.tx { c -> access.open(c, coach, false) }
        assertEquals(HttpStatusCode.Unauthorized, rpc(key, "ping").status)
        assertContains(approve(register().obj().text("client_id"), other).bodyAsText(), "подключение закрыто")
    }

    /** V33 на базе, где прежний защищённый режим был включён: его отметки уходят, данные тренера — нет. */
    @Test
    fun upgradeClearsTheOldProtectedMode() {
        val config = TestDb.fresh()
        fun flyway(target: String) = org.flywaydb.core.Flyway.configure().dataSource(config.dbUrl, config.dbUser, config.dbPassword).locations("classpath:db/migration").target(target).load().migrate()
        flyway("32")
        java.sql.DriverManager.getConnection(config.dbUrl, config.dbUser, config.dbPassword).use { c ->
            c.createStatement().use {
                it.execute("INSERT INTO coach (id, email, password_hash, display_name) VALUES ('c1', 'a@example.ru', 'x', 'А')")
                it.execute("INSERT INTO owner_sync_fence (coach_id, epoch) VALUES ('c1', 'e')")
                it.execute("INSERT INTO owner_sync_reserved_row (coach_id, epoch, entity, row_id) VALUES ('c1', 'e', 'training', 't1')")
                it.execute("INSERT INTO owner_protected_row_proof (coach_id, entity, row_id, epoch, initial_seq) VALUES ('c1', 'training', 't1', 'e', 1)")
            }
        }
        Database.connect(config).use { db ->
            db.dataSource.connection.use { c ->
                assertEquals(0L, c.queryOne("SELECT (SELECT count(*) FROM owner_sync_fence) + (SELECT count(*) FROM owner_sync_reserved_row) + (SELECT count(*) FROM owner_protected_row_proof)") { it.getLong(1) })
                assertEquals(1L, c.queryOne("SELECT count(*) FROM coach") { it.getLong(1) })
            }
        }
    }
}
