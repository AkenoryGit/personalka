package com.akenory.personalka.server

import com.akenory.personalka.domain.account.AccountRules
import com.akenory.personalka.domain.format.AccountFormat
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.InputType
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.html
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.lang
import kotlinx.html.link
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.span
import kotlinx.html.stream.createHTML
import kotlinx.html.title
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Connection
import java.util.Base64
import java.util.UUID

/**
 * Вход помощника (OAuth 2.1 с PKCE): программа сама находит адреса, регистрируется и открывает нашу страницу, где
 * тренер вводит почту и пароль «Персоналки» — как в приложении. Пароль остаётся на этом сервере, программа получает
 * только свои ключи. Возврат — лишь на сайты ChatGPT и Claude или на компьютер самого тренера.
 */
class HelperAuth(private val helper: Helper) {
    private val random = SecureRandom()
    private val now get() = helper.now()

    fun register(c: Connection, body: JsonObject): JsonObject {
        val uris = (body["redirect_uris"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }.orEmpty()
        if (uris.isEmpty() || uris.size > 10 || uris.any { !trusted(it) }) throw OAuthError("invalid_redirect_uri")
        val method = body.text("token_endpoint_auth_method").ifEmpty { "client_secret_basic" }
        if (method !in METHODS) throw OAuthError("invalid_client_metadata")
        val id = UUID.randomUUID().toString()
        val secret = if (method == "none") null else key()
        val name = body.text("client_name").filter { !it.isISOControl() }.trim().take(60).ifEmpty { "Помощник" }
        c.update(
            "INSERT INTO helper_client (id, name, redirect_uris, method, secret_hash, created_ms) VALUES (?, ?, ?, ?, ?, ?)",
            id, name, uris.joinToString("\n"), method, secret?.let(Accounts::tokenHash), now,
        )
        return buildJsonObject {
            put("client_id", id)
            put("client_id_issued_at", now / 1000)
            secret?.let {
                put("client_secret", it)
                put("client_secret_expires_at", 0)
            }
            put("client_name", name)
            putJsonArray("redirect_uris") { uris.forEach { add(it) } }
            putJsonArray("grant_types") { add("authorization_code"); add("refresh_token") }
            putJsonArray("response_types") { add("code") }
            put("token_endpoint_auth_method", method)
        }
    }

    /** Запрос входа проверен; иначе — текст для страницы: возвращать браузер по непроверенному адресу нельзя. */
    fun request(c: Connection, p: Parameters): AuthRequest {
        val client = c.queryOne("SELECT name, redirect_uris FROM helper_client WHERE id = ?", p["client_id"].orEmpty()) { it.getString(1) to it.getString(2).split("\n") }
            ?: throw HelperRefusal("Программа не зарегистрирована. Удалите подключение в ChatGPT или Claude и добавьте его заново.")
        val redirect = p["redirect_uri"] ?: client.second.singleOrNull().orEmpty()
        if (!trusted(redirect) || client.second.none { sameRedirect(it, redirect) }) throw HelperRefusal("Адрес возврата не подходит. Добавьте подключение заново.")
        val challenge = p["code_challenge"].orEmpty()
        if (p["response_type"] != "code" || p["code_challenge_method"] != "S256" || !CHALLENGE.matches(challenge)) {
            throw HelperRefusal("Программа прислала неполный запрос. Добавьте подключение заново.")
        }
        p["resource"]?.let { if (!ours(it)) throw HelperRefusal("Программа просит доступ не к этому серверу.") }
        return AuthRequest(p["client_id"]!!, client.first, redirect, challenge, p["state"])
    }

    fun approve(c: Connection, request: AuthRequest, coach: Coach): String {
        val code = key()
        c.update(
            "INSERT INTO helper_connection (id, coach_id, client_id, name, redirect_uri, code_hash, code_until, challenge, created_ms, used_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            UUID.randomUUID().toString(), coach.id, request.clientId, request.name, request.redirect, Accounts.tokenHash(code), now + CODE_MS, request.challenge, now, now,
        )
        return code
    }

    /** Ключи по коду или по ключу обновления. `null` — отказ `invalid_grant`; отзыв подключения при этом сохраняется. */
    fun token(c: Connection, p: Parameters, basic: String?): JsonObject? {
        val client = client(c, p, basic)
        p["resource"]?.let { if (!ours(it)) throw OAuthError("invalid_target") }
        val connection = when (p["grant_type"]) {
            "authorization_code" -> byCode(c, client, p)
            "refresh_token" -> byRefresh(c, client, p["refresh_token"].orEmpty())
            else -> throw OAuthError("unsupported_grant_type")
        } ?: return null
        val coach = c.queryOne("SELECT coach_id FROM helper_connection WHERE id = ?", connection) { it.getString(1) }?.let { helper.accounts.byId(c, it) }
        if (coach == null || !helper.access.allowed(c, coach)) return null
        val access = key()
        val refresh = key()
        c.update(
            "INSERT INTO helper_spent_refresh (hash, connection_id, spent_ms) SELECT refresh_hash, id, ? FROM helper_connection WHERE id = ? AND refresh_hash IS NOT NULL ON CONFLICT DO NOTHING",
            now, connection,
        )
        c.update(
            "UPDATE helper_connection SET code_hash = NULL, code_until = NULL, challenge = NULL, access_hash = ?, access_until = ?, refresh_hash = ?, unproven = TRUE, used_ms = ? WHERE id = ?",
            Accounts.tokenHash(access), now + ACCESS_MS, Accounts.tokenHash(refresh), now, connection,
        )
        return buildJsonObject {
            put("access_token", access)
            put("token_type", "Bearer")
            put("expires_in", ACCESS_MS / 1000)
            put("refresh_token", refresh)
            put("scope", "$SCOPE $OFFLINE")
        }
    }

    private fun client(c: Connection, p: Parameters, basic: String?): String {
        val pair = basic?.takeIf { it.startsWith("Basic ", true) }?.let {
            runCatching { String(Base64.getDecoder().decode(it.substring(6).trim())).split(":", limit = 2).map { v -> URLDecoder.decode(v, "UTF-8") } }.getOrNull()
        }
        val id = pair?.getOrNull(0) ?: p["client_id"].orEmpty()
        val secret = pair?.getOrNull(1) ?: p["client_secret"]
        val (method, hash) = c.queryOne("SELECT method, secret_hash FROM helper_client WHERE id = ?", id) { it.getString(1) to it.getBytes(2) } ?: throw OAuthError("invalid_client", HttpStatusCode.Unauthorized)
        if (method != "none" && (secret == null || !MessageDigest.isEqual(hash, Accounts.tokenHash(secret)))) throw OAuthError("invalid_client", HttpStatusCode.Unauthorized)
        return id
    }

    private fun byCode(c: Connection, client: String, p: Parameters): String? {
        val row = c.queryOne(
            "SELECT id, code_until, challenge, redirect_uri FROM helper_connection WHERE code_hash = ? AND client_id = ? FOR UPDATE", Accounts.tokenHash(p["code"].orEmpty()), client,
        ) { listOf(it.getString(1), it.getString(3), it.getString(4)) to it.getLong(2) } ?: return null
        val (id, challenge, redirect) = row.first
        val sent = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(p["code_verifier"].orEmpty().toByteArray()))
        if (row.second >= now && sameText(sent, challenge) && (p["redirect_uri"] ?: redirect) == redirect) return id
        // Код одноразовый: неверная попытка его сжигает.
        c.update("DELETE FROM helper_connection WHERE id = ?", id)
        return null
    }

    private fun byRefresh(c: Connection, client: String, token: String): String? {
        val hash = Accounts.tokenHash(token)
        c.queryOne("SELECT id, used_ms FROM helper_connection WHERE refresh_hash = ? AND client_id = ? FOR UPDATE", hash, client) { it.getString(1) to it.getLong(2) }?.let { (id, used) ->
            return id.takeIf { used > now - Helper.CONNECTION_MS }
        }
        // Уже обменянный ключ: ответ потерялся или программа обновила его дважды сразу. Позже — ключ украден, отключаем.
        val (id, spent, unproven) = c.queryOne(
            "SELECT h.id, s.spent_ms, h.unproven FROM helper_spent_refresh s JOIN helper_connection h ON h.id = s.connection_id WHERE s.hash = ? AND h.client_id = ? FOR UPDATE OF h",
            hash, client,
        ) { Triple(it.getString(1), it.getLong(2), it.getBoolean(3)) } ?: return null
        val last = c.queryOne("SELECT max(spent_ms) FROM helper_spent_refresh WHERE connection_id = ?", id) { it.getLong(1) }
        if (spent > now - GRACE_MS || (unproven && spent == last)) return id
        c.update("DELETE FROM helper_connection WHERE id = ?", id)
        return null
    }

    /** Чей ключ; `null` — войти заново. */
    fun caller(c: Connection, token: String?): HelperCaller? {
        if (token.isNullOrEmpty()) return null
        val (id, coachId, name) = c.queryOne(
            "SELECT id, coach_id, name FROM helper_connection WHERE access_hash = ? AND access_until > ?", Accounts.tokenHash(token), now,
        ) { Triple(it.getString(1), it.getString(2), it.getString(3)) } ?: return null
        val coach = helper.accounts.byId(c, coachId)?.takeIf { helper.access.allowed(c, it) } ?: return null
        c.update("UPDATE helper_connection SET used_ms = ?, unproven = FALSE WHERE id = ?", now, id)
        return HelperCaller(coach, name)
    }

    fun revoke(c: Connection, p: Parameters, basic: String?) {
        val client = client(c, p, basic)
        val hash = Accounts.tokenHash(p["token"].orEmpty())
        c.update("DELETE FROM helper_connection WHERE client_id = ? AND (access_hash = ? OR refresh_hash = ?)", client, hash, hash)
    }

    private fun ours(resource: String) = resource.trimEnd('/').let { it == helper.origin || it == "${helper.origin}/mcp" }

    private fun key(): String = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))

    companion object {
        const val SCOPE = "personalka"

        /** Без этой отметки ChatGPT и Claude не ждут продления входа и просят войти заново. */
        const val OFFLINE = "offline_access"
        val METHODS = listOf("none", "client_secret_post", "client_secret_basic")
        private const val CODE_MS = 5 * 60_000L
        private const val ACCESS_MS = 60 * 60_000L
        private const val GRACE_MS = 2 * 60_000L
        private val CHALLENGE = Regex("[A-Za-z0-9_-]{43}")
        private val SITES = setOf("claude.ai", "claude.com", "chatgpt.com", "chat.openai.com", "platform.openai.com")
        private val LOCAL = setOf("localhost", "127.0.0.1")

        fun trusted(uri: String): Boolean {
            val u = runCatching { java.net.URI(uri) }.getOrNull() ?: return false
            if (u.fragment != null || u.userInfo != null || uri.any { it.isISOControl() }) return false
            return u.scheme == "https" && u.host in SITES && u.port == -1 || u.scheme == "http" && u.host in LOCAL
        }

        /** Адрес — один из записанных; у программы на компьютере порт каждый раз свой (RFC 8252). */
        private fun sameRedirect(saved: String, sent: String): Boolean {
            if (saved == sent) return true
            val a = java.net.URI(saved)
            val b = java.net.URI(sent)
            return a.scheme == "http" && b.scheme == "http" && a.host == b.host && a.path == b.path && a.query == b.query
        }
    }
}

data class AuthRequest(val clientId: String, val name: String, val redirect: String, val challenge: String, val state: String?)

class OAuthError(val code: String, val status: HttpStatusCode = HttpStatusCode.BadRequest) : Exception(code)

fun Route.helperAuth(helper: Helper, limit: RateLimit) {
    val auth = HelperAuth(helper)
    val origin = helper.origin

    suspend fun ApplicationCall.oauth(block: suspend () -> Unit) {
        response.header(HttpHeaders.CacheControl, "no-store")
        try {
            if (!limit.allow("helper:" + clientIp())) throw OAuthError("temporarily_unavailable", HttpStatusCode.TooManyRequests)
            block()
        } catch (e: OAuthError) {
            respondJson(buildJsonObject { put("error", e.code) }, e.status)
        }
    }

    for (path in listOf("/.well-known/oauth-protected-resource", "/.well-known/oauth-protected-resource/mcp")) {
        get(path) {
            call.respondJson(
                buildJsonObject {
                    put("resource", "$origin/mcp")
                    putJsonArray("authorization_servers") { add(origin) }
                    putJsonArray("scopes_supported") { add(HelperAuth.SCOPE) }
                    putJsonArray("bearer_methods_supported") { add("header") }
                    put("resource_name", "Персоналка")
                },
            )
        }
    }
    for (path in listOf("/.well-known/oauth-authorization-server", "/.well-known/oauth-authorization-server/mcp")) {
        get(path) {
            call.respondJson(
                buildJsonObject {
                    put("issuer", origin)
                    put("authorization_endpoint", "$origin/mcp/authorize")
                    put("token_endpoint", "$origin/mcp/token")
                    put("registration_endpoint", "$origin/mcp/register")
                    put("revocation_endpoint", "$origin/mcp/revoke")
                    putJsonArray("response_types_supported") { add("code") }
                    putJsonArray("grant_types_supported") { add("authorization_code"); add("refresh_token") }
                    putJsonArray("code_challenge_methods_supported") { add("S256") }
                    putJsonArray("token_endpoint_auth_methods_supported") { HelperAuth.METHODS.forEach { add(it) } }
                    putJsonArray("scopes_supported") { add(HelperAuth.SCOPE); add(HelperAuth.OFFLINE) }
                },
            )
        }
    }
    post("/mcp/register") {
        call.oauth {
            val body = call.receiveObject()
            call.respondJson(helper.database.tx { c -> auth.register(c, body) }, HttpStatusCode.Created)
        }
    }
    post("/mcp/token") {
        call.oauth {
            val form = call.receiveParameters()
            val answer = helper.database.tx { c -> auth.token(c, form, call.request.header(HttpHeaders.Authorization)) }
            call.respondJson(answer ?: throw OAuthError("invalid_grant"))
        }
    }
    post("/mcp/revoke") {
        call.oauth {
            val form = call.receiveParameters()
            helper.database.tx { c -> auth.revoke(c, form, call.request.header(HttpHeaders.Authorization)) }
            call.respondJson(JsonObject(emptyMap()))
        }
    }
    get("/mcp/authorize") {
        val page = try {
            page(helper.database.tx { c -> auth.request(c, call.request.queryParameters) }, call.request.queryParameters, null)
        } catch (e: HelperRefusal) {
            page(null, Parameters.Empty, e.message)
        }
        call.helperPage(page)
    }
    post("/mcp/authorize") {
        val form = call.receiveParameters()
        try {
            if (!limit.allow("helper:" + call.clientIp())) throw HelperRefusal("Слишком много попыток. Подождите минуту.")
            val email = AccountRules.email(form["email"].orEmpty())
            val (request, code, problem) = helper.database.tx { c ->
                val request = auth.request(c, form)
                if (email == null) return@tx Triple(request, null, WRONG)
                helper.accounts.countLoginAttempt(c, email, call.clientIp())
                val coach = helper.accounts.passwordMatches(c, email, form["password"].orEmpty())
                when {
                    coach == null -> Triple(request, null, WRONG)
                    !helper.access.allowed(c, coach) -> Triple(request, null, "Для этого аккаунта подключение закрыто: нужна «Копия на сервере». Её открывает администратор «Персоналки».")
                    else -> Triple(request, auth.approve(c, request, coach), null)
                }
            }
            if (code == null) return@post call.helperPage(page(request, form, problem))
            call.cabinetHeaders()
            call.response.header(
                HttpHeaders.Location,
                URLBuilder(request.redirect).apply {
                    parameters.append("code", code)
                    request.state?.let { parameters.append("state", it) }
                }.buildString(),
            )
            call.respond(HttpStatusCode.Found)
        } catch (e: HelperRefusal) {
            call.helperPage(page(null, Parameters.Empty, e.message))
        } catch (e: ApiException) {
            call.helperPage(page(helper.database.tx { c -> auth.request(c, form) }, form, e.message))
        }
    }
}

private const val WRONG = "Почта или пароль не подходят"

private suspend fun ApplicationCall.helperPage(html: String) {
    cabinetHeaders()
    respondText("<!DOCTYPE html>\n$html", ContentType.Text.Html)
}

private fun page(request: AuthRequest?, params: Parameters, problem: String?): String = createHTML().html {
    lang = "ru"
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        meta(name = "color-scheme", content = "light dark")
        title { +"Персоналка" }
        link(rel = "stylesheet", href = CabinetHtml.CSS_PATH)
        link(rel = "stylesheet", href = AdminHtml.CSS_PATH)
    }
    body {
        main("pg nar") {
            div("bar") { span { +"Персоналка" } }
            if (request == null) {
                h1 { +"Не получилось подключить" }
                p("msg") { +problem.orEmpty() }
                return@main
            }
            h1 { +"Подключить «${request.name}»" }
            p("mut") {
                +"Помощник сможет видеть и менять тренировки, клиентов, группы, дневники, соревнования и результаты, считать зарплату и вносить ставки. Изменения появятся в приложении на ваших устройствах, последние действия можно отменить."
            }
            p("mut") {
                +"Имена клиентов, даты рождения, расписание, дневники, заработок и ставки, о которых вы спрашиваете, получит сервис ИИ. Телефоны и личные заметки не передаются."
            }
            form(action = "/mcp/authorize", method = FormMethod.post, classes = "frm cf") {
                for (name in listOf("client_id", "redirect_uri", "response_type", "code_challenge", "code_challenge_method", "state", "resource")) {
                    params[name]?.let { sent -> input(InputType.hidden, name = name) { value = sent } }
                }
                for ((name, title, type) in listOf(Triple("email", AccountFormat.EMAIL, InputType.email), Triple("password", AccountFormat.PASSWORD, InputType.password))) {
                    label {
                        htmlFor = name
                        +title
                    }
                    input(type, name = name, classes = if (problem != null) "inp err" else "inp") {
                        id = name
                        required = true
                        attributes["autocomplete"] = if (type == InputType.email) "username" else "current-password"
                        if (type == InputType.email) value = params["email"].orEmpty()
                    }
                }
                problem?.let { p("msg") { +it } }
                button(type = ButtonType.submit, classes = "btn") { +"Разрешить" }
            }
            p("mut") { +"Почта и пароль — те же, что в приложении. После входа вы вернётесь на ${Url(request.redirect).host}." }
        }
    }
}
