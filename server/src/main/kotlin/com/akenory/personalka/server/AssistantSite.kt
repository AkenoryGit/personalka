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
import kotlinx.coroutines.CancellationException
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

/** Explicit opt-in for one trainer. Invalid/incomplete configuration disables only this module.
 * Legacy ENABLED + separate key hash remains compatible; email OTP must be explicitly selected.
 */
enum class AssistantMode { KEY, EMAIL_OTP, DURABLE_OTP }

class AssistantAccess private constructor(
    val coachId: String,
    val origin: String,
    val mode: AssistantMode,
    private val keyHash: ByteArray?,
) {
    fun matches(key: String): Boolean =
        mode == AssistantMode.KEY && keyHash != null && KEY.matches(key) && MessageDigest.isEqual(keyHash, digest(key))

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
            if (!UUID.matches(id) || !DOMAIN.matches(domain)) return null
            val hash = env["TRENER_ASSISTANT_KEY_SHA256"]
            return when (env["TRENER_ASSISTANT_MODE"]) {
                null, "key" -> if (hash != null && HASH.matches(hash)) {
                    AssistantAccess(id, "https://" + domain, AssistantMode.KEY, HexFormat.of().parseHex(hash))
                } else null
                "email_otp" -> if (hash == null) {
                    AssistantAccess(id, "https://" + domain, AssistantMode.EMAIL_OTP, null)
                } else null // no mixed credentials or implicit switch
                "durable_otp" -> if (hash == null) {
                    AssistantAccess(id, "https://" + domain, AssistantMode.DURABLE_OTP, null)
                } else null
                else -> null
            }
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

internal data class AssistantRange(val from: LocalDate, val to: LocalDate) {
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
internal data class AssistantSlot(val start: LocalDateTime, val duration: Int?, val type: String?, val location: String?, val status: String, val id:String, val seq:Long)
internal data class AssistantSchedule(val slots: List<AssistantSlot>, val incomplete: Boolean)

/** Only authorized coach ID from server configuration is accepted. No client names, IDs, contacts, diary or salary.
 * Public club labels may be used for this coach's own entries; other private owners never appear in the query.
 */
private fun eligibleAssistantCoach(c: Connection, accounts: Accounts, access: AssistantAccess, now: Long): Coach? {
    val coach = accounts.byId(c, access.coachId)?.takeIf { it.confirmed && !it.suspended } ?: return null
    return coach.takeIf { Feature.SERVER_COPY in AccountRules.open(accounts.grants(c, coach), ClubTime.today(now)) }
}

private fun snapshot(c: Connection, accounts: Accounts, access: AssistantAccess, now: Long): AssistantSnapshot? {
    val coach = eligibleAssistantCoach(c, accounts, access, now) ?: return null
    val zoneName = c.queryOne(
        "SELECT data->>'timezone' FROM sync_row WHERE owner = ? AND entity = 'coach' AND id = owner AND deleted_at IS NULL ORDER BY seq DESC LIMIT 1",
        coach.id,
    ) { it.getString(1) }
    val zone = runCatching { ZoneId.of(zoneName ?: ClubTime.DEFAULT_ZONE_ID) }.getOrDefault(ZoneId.of(ClubTime.DEFAULT_ZONE_ID))
    val syncedAt = c.queryOne("SELECT synced_at FROM coach WHERE id = ?", coach.id) { it.getObject(1, OffsetDateTime::class.java) }
    return AssistantSnapshot(syncedAt, zone)
}

internal fun schedule(c: Connection, access: AssistantAccess, range: AssistantRange): AssistantSchedule {
    // Limit bounds response and database work. Labels: project-owned rows first, then common club reference only.
    // Training rows always come from exactly the configured trainer, regardless of data.coachId or user input.
    val entries = c.query(
        """
        SELECT t.data->>'start', t.data->>'durationMin', t.data->>'status',
          (SELECT r.data->>'name' FROM sync_row r WHERE r.entity = 'training_type' AND r.deleted_at IS NULL
             AND r.owner = t.owner AND r.id = t.data->>'typeId' LIMIT 1),
          (SELECT r.data->>'name' FROM sync_row r WHERE r.entity = 'location' AND r.deleted_at IS NULL
             AND r.owner IN (t.owner, '') AND r.id = t.data->>'locationId'
             ORDER BY (r.owner = t.owner) DESC LIMIT 1), t.id, t.seq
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
        start?.let { AssistantSlot(it, duration, rs.getString(4)?.take(100), rs.getString(5)?.take(100), status,rs.getString(6),rs.getLong(7)) }
    }
    return AssistantSchedule(entries.take(500).filterNotNull(), entries.size > 500 || entries.any { it == null })
}

/** PostgreSQL itself rejects writes in these transactions. This never changes the pool's default for the other routes. */
internal suspend fun <T> Database.assistantRead(block: (Connection) -> T): T = withContext(Dispatchers.IO) {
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
fun Route.assistantSite(database: Database, auth: Auth, access: AssistantAccess, now: () -> Long,writeRuntime:AssistantWriteRuntime?=null) {
    val sessions = AssistantSessions(now)
    val loginLimit = RateLimit(5, now) // independent global limit, not shared with application login
    val readLimit = RateLimit(30, now)
    val deviceLogoutLimit = RateLimit(10, now)
    val accounts = auth.accounts
    val otp = if (access.mode != AssistantMode.KEY) AssistantOtp(now) else null
    val durable = if (access.mode == AssistantMode.DURABLE_OTP) AssistantGrants(access, now) else null

    suspend fun ApplicationCall.loginPrompt(error: String? = null, status: HttpStatusCode = HttpStatusCode.OK, fresh: Boolean = false) {
        if (otp == null) assistantLogin(error, status) else otpPrompt(otp, error, status, fresh, durable != null)
    }

    get("/assistant") {
        call.privateAssistantHeaders()
        val deviceKey = call.request.cookies[AssistantGrants.COOKIE]
        val csrf = if (durable == null) sessions.csrf(call.request.cookies[AssistantSessions.COOKIE])
            else if (deviceKey == null || !AssistantAccess.KEY.matches(deviceKey)) null
            else {
                // Bound invalid but syntactically well-formed credentials before opening a database connection.
                if (!readLimit.allow("read")) return@get call.respond(HttpStatusCode.TooManyRequests)
                database.assistantRead { durable.csrf(it, accounts, deviceKey) }
            }
        if (csrf == null) return@get call.loginPrompt()
        if (durable == null && !readLimit.allow("read")) return@get call.respond(HttpStatusCode.TooManyRequests)
        // Deliberately reject all other selectors. No coach_id, client_id or arbitrary queries are accepted.
        if (call.request.queryParameters.names().any { it != "from" && it != "to" } ||
            call.request.queryParameters.names().any { call.request.queryParameters.getAll(it)?.size != 1 }) {
            return@get call.respond(HttpStatusCode.BadRequest)
        }
        val view = database.assistantRead { c ->
            if (durable != null && !sameText(durable.csrf(c, accounts, deviceKey), csrf)) return@assistantRead null
            val snapshot = snapshot(c, accounts, access, now()) ?: return@assistantRead null
            val today = java.time.Instant.ofEpochMilli(now()).atZone(snapshot.zone).toLocalDate()
            val range = AssistantRange.parse(call.request.queryParameters["from"], call.request.queryParameters["to"], today)
            if (range == null) return@assistantRead View.Invalid
            View.Schedule(snapshot, range, schedule(c, access, range),writeRuntime?.kinds(c,accounts).orEmpty())
        }
        when (view) {
            null -> {
                if (durable == null) sessions.close(call.request.cookies[AssistantSessions.COOKIE], csrf)
                else call.clearAssistantDeviceCookie()
                call.loginPrompt("Доступ закрыт", HttpStatusCode.Forbidden, fresh = true)
            }
            View.Invalid -> call.respond(HttpStatusCode.BadRequest)
            is View.Schedule -> call.assistantPage(view, csrf)
        }
    }

    if (otp == null) post("/assistant/login") {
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
        call.assistantSessionCookie(sessions.open())
        call.assistantRedirect()
    } else assistantOtpRoutes(database, auth, access, now, otp, sessions, durable)

    post("/assistant/logout") {
        call.privateAssistantHeaders()
        if (call.request.headers["Origin"] != access.origin) return@post call.respond(HttpStatusCode.Forbidden)
        val form = runCatching { call.receiveParameters() }.getOrNull()
        if (form == null || form.names() != setOf("csrf")) return@post call.respond(HttpStatusCode.Forbidden)
        val csrf = form.getAll("csrf")?.singleOrNull()
        val closed = if (durable == null) sessions.close(call.request.cookies[AssistantSessions.COOKIE], csrf)
            else {
                val key = call.request.cookies[AssistantGrants.COOKIE]
                if (key == null || csrf == null || !AssistantAccess.KEY.matches(key) || !AssistantAccess.KEY.matches(csrf))
                    return@post call.respond(HttpStatusCode.Forbidden)
                if (!deviceLogoutLimit.allow("logout")) return@post call.respond(HttpStatusCode.TooManyRequests)
                database.tx { durable.close(it, accounts, key, csrf) }
            }
        if (!closed) return@post call.respond(HttpStatusCode.Forbidden)
        if (durable == null) call.response.header(HttpHeaders.SetCookie, AssistantSessions.COOKIE + "=; Max-Age=0; Path=/assistant; HttpOnly; Secure; SameSite=Strict")
        else call.clearAssistantDeviceCookie()
        call.assistantRedirect()
    }
}


/** Email OTP routes exist only in the explicitly configured mode. Neither MailCodes nor normal sessions are touched. */
private fun Route.assistantOtpRoutes(
    database: Database,
    auth: Auth,
    access: AssistantAccess,
    now: () -> Long,
    otp: AssistantOtp,
    sessions: AssistantSessions,
    durable: AssistantGrants?,
) {
    // Independent limits also bound rejected requests, before database or mail activity.
    val sendRequests = RateLimit(5, now)
    val verifyRequests = RateLimit(30, now)
    // Bind challenges to policy revision; disable/re-enable, revocation and pairing all invalidate earlier codes.
    data class Recipient(val email: String, val revision: Long?) {
        fun binding() = if (revision == null) email else email + "\u0000" + revision
    }
    fun recipient(c: Connection): Recipient? = if (durable == null) {
        eligibleAssistantCoach(c, auth.accounts, access, now())?.let { Recipient(it.email, null) }
    } else durable.otpRevision(c, auth.accounts)?.let { Recipient(it.first.email, it.second) }

    post("/assistant/otp/send") {
        call.privateAssistantHeaders()
        if (call.request.headers["Origin"] != access.origin) return@post call.respond(HttpStatusCode.Forbidden)
        if (!sendRequests.allow("otp-send")) return@post call.respond(HttpStatusCode.TooManyRequests)
        val form = runCatching { call.receiveParameters() }.getOrNull()
        val cookie = call.request.cookies[AssistantOtp.COOKIE]
        val csrf = form?.getAll("csrf")?.singleOrNull()
        if (form == null || form.names() != setOf("email", "csrf") || !otp.maySend(cookie, csrf)) {
            return@post call.respond(HttpStatusCode.Forbidden)
        }
        val typed = AccountRules.email(form.getAll("email")?.singleOrNull().orEmpty())
        val recipient = database.assistantRead { c -> recipient(c) }
        // The submitted address is merely an anti-abuse identity check. It can never become a recipient.
        if (typed == null || recipient == null || !sameText(typed, recipient.email)) {
            return@post call.otpPrompt(otp, "Не удалось отправить код. Проверьте адрес и возможность доступа.", HttpStatusCode.Unauthorized, durable = durable != null)
        }
        if (!auth.mailer.enabled) {
            return@post call.otpPrompt(otp, "Отправка кода сейчас недоступна.", HttpStatusCode.ServiceUnavailable, durable = durable != null)
        }
        when (val decision = otp.prepare(cookie, csrf, recipient.binding())) {
            AssistantOtp.SendResult.Invalid -> call.respond(HttpStatusCode.Forbidden)
            AssistantOtp.SendResult.Limited -> call.otpPrompt(otp, "Слишком часто. Повторите позже.", HttpStatusCode.TooManyRequests, durable = durable != null)
            is AssistantOtp.Issued -> {
                try {
                    // Fixed subject; code only in this message body. Never log the exception or address.
                    auth.mailer.send(
                        recipient.email,
                        "Вход в закрытый раздел «Персоналки»",
                        "Одноразовый код для отдельного доступа только к расписанию: " + decision.code +
                            "\nДействует 5 минут. Это не код от приложения и не от админки. " +
                            (if (durable != null) "Этот вход привязывает браузер на 30 дней; в админке можно отозвать доступ. " else "") +
                            "Если вы не запрашивали отдельный вход, проигнорируйте письмо.",
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    return@post call.otpPrompt(otp, "Отправка кода сейчас недоступна.", HttpStatusCode.ServiceUnavailable, durable = durable != null)
                }
                if (!otp.activate(decision)) {
                    return@post call.otpPrompt(otp, "Код устарел. Запросите новый.", HttpStatusCode.ServiceUnavailable, fresh = true, durable = durable != null)
                }
                call.otpCookie(decision.token, AssistantOtp.CODE_SECONDS)
                call.assistantRedirect()
            }
        }
    }

    post("/assistant/otp/verify") {
        call.privateAssistantHeaders()
        if (call.request.headers["Origin"] != access.origin) return@post call.respond(HttpStatusCode.Forbidden)
        if (!verifyRequests.allow("otp-verify")) return@post call.respond(HttpStatusCode.TooManyRequests)
        val form = runCatching { call.receiveParameters() }.getOrNull()
        val cookie = call.request.cookies[AssistantOtp.COOKIE]
        val csrf = form?.getAll("csrf")?.singleOrNull()
        if (form == null || form.names() != setOf("code", "csrf") || !otp.mayVerify(cookie, csrf)) {
            return@post call.otpPrompt(otp, "Код больше недействителен. Запросите новый.", HttpStatusCode.Unauthorized, durable = durable != null)
        }
        // Recheck identity/eligibility; if the address or grant changed, an earlier code cannot authenticate.
        val recipient = database.assistantRead { c -> recipient(c) }
        if (recipient == null) {
            otp.discard(cookie)
            return@post call.otpPrompt(otp, "Доступ закрыт.", HttpStatusCode.Forbidden, fresh = true, durable = durable != null)
        }
        when (otp.verify(cookie, csrf, form.getAll("code")?.singleOrNull().orEmpty(), recipient.binding())) {
            AssistantOtp.VerifyResult.Accepted -> {
                if (durable == null) call.assistantSessionCookie(sessions.open())
                else {
                    val key = database.tx { durable.open(it, auth.accounts, recipient.email, recipient.revision!!) }
                        ?: return@post call.otpPrompt(otp, "Доступ закрыт.", HttpStatusCode.Forbidden, fresh = true, durable = true)
                    call.response.header(HttpHeaders.SetCookie, AssistantGrants.COOKIE + "=" + key +
                        "; Max-Age=" + AssistantGrants.MAX_AGE + "; Path=/assistant; HttpOnly; Secure; SameSite=Strict")
                }
                call.otpCookie("", 0)
                call.assistantRedirect()
            }
            AssistantOtp.VerifyResult.Expired -> call.otpPrompt(otp, "Код больше недействителен. Запросите новый.", HttpStatusCode.Unauthorized, fresh = true, durable = durable != null)
            is AssistantOtp.VerifyResult.Wrong -> call.otpPrompt(otp, "Неверный код.", HttpStatusCode.Unauthorized, durable = durable != null)
        }
    }
}

private fun ApplicationCall.assistantSessionCookie(key: String) {
    response.header(HttpHeaders.SetCookie, AssistantSessions.COOKIE + "=" + key +
        "; Max-Age=" + AssistantSessions.MAX_AGE + "; Path=/assistant; HttpOnly; Secure; SameSite=Strict")
}

private fun ApplicationCall.clearAssistantDeviceCookie() {
    response.header(HttpHeaders.SetCookie, AssistantGrants.COOKIE + "=; Max-Age=0; Path=/assistant; HttpOnly; Secure; SameSite=Strict")
}

private fun ApplicationCall.otpCookie(token: String, expiresIn: Int) {
    response.header(HttpHeaders.SetCookie, AssistantOtp.COOKIE + "=" + token + "; Max-Age=" + expiresIn +
        "; Path=/assistant; HttpOnly; Secure; SameSite=Strict")
}

private suspend fun ApplicationCall.otpPrompt(
    otp: AssistantOtp,
    error: String? = null,
    status: HttpStatusCode = HttpStatusCode.OK,
    fresh: Boolean = false,
    durable: Boolean = false,
) {
    val prompt = otp.prompt(request.cookies[AssistantOtp.COOKIE], fresh)
    if (prompt.replaceCookie) otpCookie(prompt.token, AssistantOtp.PREAUTH_SECONDS)
    respondHtml(status) {
        lang = "ru"
        head { title { +"Персоналка — отдельный доступ" }; meta(charset = "utf-8"); meta(name = "viewport", content = "width=device-width, initial-scale=1") }
        body {
            h1 { +"Вход в закрытый раздел «Персоналки»" }
            p { +"Отдельный доступ только для чтения. Не вход в аккаунт или админку." }
            if (durable) p { +"Подтверждённый браузер получает доступ на 30 дней. Владелец может отозвать его в админке." }
            error?.let { p { +it } }
            if (prompt.codeEntry) {
                p { +"Введи одноразовый код из письма. Он действует 5 минут." }
                form(action = "/assistant/otp/verify", method = FormMethod.post) {
                    input(InputType.hidden, name = "csrf") { value = prompt.csrf }
                    label { htmlFor = "code"; +"Одноразовый код" }
                    input(InputType.text, name = "code") {
                        id = "code"; required = true; maxLength = "6"; autoComplete = "one-time-code"
                        attributes["inputmode"] = "numeric"
                    }
                    button(type = ButtonType.submit) { +"Войти" }
                }
            }
            form(action = "/assistant/otp/send", method = FormMethod.post) {
                input(InputType.hidden, name = "csrf") { value = prompt.csrf }
                label { htmlFor = "email"; +"Почта аккаунта" }
                input(InputType.email, name = "email") { id = "email"; required = true; maxLength = "254"; autoComplete = "email" }
                button(type = ButtonType.submit) { +(if (prompt.codeEntry) "Запросить новый код" else "Получить код") }
            }
        }
    }
}

private sealed interface View {
    data object Invalid : View
    data class Schedule(val snapshot: AssistantSnapshot, val range: AssistantRange, val data: AssistantSchedule,val writeKinds:Set<String> = emptySet()) : View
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
            if(view.writeKinds.isNotEmpty()){
                p { +"Отдельные подтверждаемые операции. Для выполнения откройте приложение на выбранном устройстве." }
                if("move" in view.writeKinds)p{a(href="/assistant/move-write-proof"){+"Перенести тренировку"}}
                if("diary" in view.writeKinds)p{a(href="/assistant/diary-proof"){+"Записать дневник проведённой тренировки"}}
                if("result" in view.writeKinds)p{a(href="/assistant/competition-result-proof"){+"Добавить результат соревнования в карточку клиента"}}
            }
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
