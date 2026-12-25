package com.akenory.personalka.server

import com.akenory.personalka.domain.sync.SyncRules
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.sql.Connection
import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** In-memory nonce/challenge/rate tests, with no email or database. */
class AssistantOtpStateTest {
    private var now = 1_798_268_400_000L
    private val otp = AssistantOtp({ now })

    private fun issue(prompt: AssistantOtp.Prompt, recipient: String = "a@example.test"): AssistantOtp.Issued {
        val issued = assertIs<AssistantOtp.Issued>(otp.prepare(prompt.token, prompt.csrf, recipient))
        assertTrue(otp.activate(issued))
        return issued
    }

    @Test fun signedFormAndChallengeAreBoundAndSingleUse() {
        val first = otp.prompt(null)
        val foreign = otp.prompt(null)
        assertFalse(otp.maySend(first.token, foreign.csrf))
        assertFalse(otp.maySend(first.token + "x", first.csrf))
        val issued = issue(first)
        val challenge = otp.prompt(issued.token)
        assertTrue(challenge.codeEntry)
        assertFalse(otp.mayVerify(foreign.token, foreign.csrf))
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(issued.token, foreign.csrf, issued.code, "a@example.test"))
        assertTrue(otp.mayVerify(issued.token, challenge.csrf))
        assertEquals(AssistantOtp.VerifyResult.Accepted, otp.verify(issued.token, challenge.csrf, issued.code, "a@example.test"))
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(issued.token, challenge.csrf, issued.code, "a@example.test"))
        val restarted = AssistantOtp({ now })
        assertFalse(restarted.maySend(first.token, first.csrf))
        assertFalse(restarted.mayVerify(issued.token, challenge.csrf))
    }

    @Test fun fiveAttemptsAndShortExpiry() {
        val issued = issue(otp.prompt(null))
        val p = otp.prompt(issued.token)
        val wrong = if (issued.code == "000000") "111111" else "000000"
        for (left in 4 downTo 1) assertEquals(AssistantOtp.VerifyResult.Wrong(left), otp.verify(p.token, p.csrf, wrong, "a@example.test"))
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(p.token, p.csrf, wrong, "a@example.test"))
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(p.token, p.csrf, issued.code, "a@example.test"))
        now += 60_001L
        val second = issue(otp.prompt(null))
        val p2 = otp.prompt(second.token)
        now += AssistantOtp.CODE_SECONDS * 1000L + 1
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(p2.token, p2.csrf, second.code, "a@example.test"))
    }

    @Test fun resendReplacesOldCodeAndRecipientChangeRevokes() {
        val first = issue(otp.prompt(null))
        val p1 = otp.prompt(first.token)
        assertEquals(AssistantOtp.SendResult.Limited, otp.prepare(p1.token, p1.csrf, "a@example.test"))
        now += 60_001L
        val next = issue(p1)
        val p2 = otp.prompt(next.token)
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(p1.token, p1.csrf, first.code, "a@example.test"))
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(p2.token, p2.csrf, next.code, "changed@example.test"))
        assertEquals(AssistantOtp.VerifyResult.Expired, otp.verify(p2.token, p2.csrf, next.code, "a@example.test"))
    }

    @Test fun globalQuotaAndFailedMailReservation() {
        val first = otp.prompt(null)
        val unsent = assertIs<AssistantOtp.Issued>(otp.prepare(first.token, first.csrf, "a@example.test"))
        // No activation when Mailer fails. The reserved quota remains, not the unused code.
        assertFalse(otp.prompt(unsent.token).codeEntry)
        assertEquals(AssistantOtp.SendResult.Limited, otp.prepare(first.token, first.csrf, "a@example.test"))
        now += 60_001L
        issue(otp.prompt(null))
        now += 60_001L
        issue(otp.prompt(null))
        now += 60_001L
        val p = otp.prompt(null)
        assertEquals(AssistantOtp.SendResult.Limited, otp.prepare(p.token, p.csrf, "a@example.test"))
        now += 3_600_001L
        val fresh = otp.prompt(null)
        // Missing CSRF must never consume the newly available slot.
        assertEquals(AssistantOtp.SendResult.Invalid, otp.prepare(fresh.token, null, "a@example.test"))
        assertIs<AssistantOtp.Issued>(otp.prepare(fresh.token, fresh.csrf, "a@example.test"))
    }

    @Test fun logRedactsAssistantQueryAndUnknownPath() {
        assertEquals("/assistant/otp/verify", maskCabinet("/assistant/otp/verify?code=SYNTHETIC"))
        assertEquals("/assistant/…", maskCabinet("/assistant/SYNTHETIC?email=x"))
        assertEquals("/api/v1/me", maskCabinet("/api/v1/me"))
    }
}

/** Synthetic A/B accounts and fake in-memory mail capture, never SMTP or real data. */
class AssistantOtpSiteTest {
    private val a = "0193a1b2-0000-7000-8000-00000000000a"
    private val b = "0193a1b2-0000-7000-8000-00000000000b"
    private val emailA = "a@example.test"
    private val emailB = "b@example.test"
    private val domain = "assistant.example.test"
    private val origin = "https://" + domain
    private var clock = 1_798_268_400_000L
    private val env = mapOf("TRENER_ASSISTANT_ENABLED" to "true", "TRENER_ASSISTANT_COACH_ID" to a,
        "TRENER_ASSISTANT_MODE" to "email_otp")

    private class FakeMailer(private val fail: Boolean = false) : Mailer {
        data class Captured(val to: String, val subject: String, val code: String)
        val messages = mutableListOf<Captured>()
        override suspend fun send(to: String, subject: String, text: String) {
            if (fail) throw MailException("synthetic unavailable")
            val code = assertNotNull(Regex("[0-9]{6}").find(text)).value
            assertFalse(code in subject)
            messages.add(Captured(to, subject, code))
        }
    }

    private fun withServer(
        access: AssistantAccess? = AssistantAccess.fromEnv(domain, env),
        mailer: FakeMailer = FakeMailer(),
        block: suspend ApplicationTestBuilder.(Database, HttpClient, Auth, FakeMailer) -> Unit,
    ) = testApplication {
        val database = Database.connect(TestDb.fresh())
        val auth = Auth(mailer, emptySet())
        database.tx { c ->
            coach(c, a, emailA)
            coach(c, b, emailB)
            row(c, a, "training", "id", "start" to "2026-12-26T09:00", "durationMin" to "50", "status" to "PLANNED")
            row(c, b, "training", "id", "start" to "2026-12-26T12:15", "durationMin" to "60", "status" to "DONE", "coachId" to a)
        }
        application { trener(database, auth = auth, sync = Sync { clock }, assistant = access) }
        block(database, createClient { followRedirects = false }, auth, mailer)
    }

    private fun coach(c: Connection, id: String, email: String) {
        c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at,synced_at) VALUES (?,?,?,'unused',now(),now())", id, email, "Fixture")
        c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy')", id)
    }
    private fun row(c: Connection, owner: String, entity: String, id: String, vararg fields: Pair<String, String>) {
        val json = buildJsonObject { fields.forEach { (k, v) -> put(k, v) } }.toString()
        c.update(
            "INSERT INTO sync_row (owner,entity,id,version,updated_at,device_id,data,seq,coach_id) VALUES (?,?,?,1,?,'fixture',?::jsonb,nextval('sync_seq'),?)",
            owner, entity, id, clock, json, owner,
        )
    }

    private data class Form(val cookie: String, val csrf: String)
    private fun csrf(html: String): String =
        assertNotNull(Regex("""name="csrf" value="([^"]+)"""").find(html)).groupValues[1]
    private fun preCookie(response: HttpResponse): String {
        val value = assertNotNull(response.headers.getAll(HttpHeaders.SetCookie)?.firstOrNull { it.startsWith(AssistantOtp.COOKIE + "=") })
        assertTrue("HttpOnly" in value && "Secure" in value && "SameSite=Strict" in value && "Path=/assistant" in value)
        return value.substringBefore(';')
    }
    private suspend fun HttpClient.form(cookie: String? = null): Form {
        val response = get("/assistant") { cookie?.let { header(HttpHeaders.Cookie, it) } }
        assertEquals(HttpStatusCode.OK, response.status)
        return Form(cookie ?: preCookie(response), csrf(response.bodyAsText()))
    }
    private suspend fun HttpClient.send(form: Form, email: String = emailA, source: String = origin) =
        submitForm("/assistant/otp/send", parameters { append("email", email); append("csrf", form.csrf) }) {
            header("Origin", source); header(HttpHeaders.Cookie, form.cookie)
        }
    private suspend fun HttpClient.verify(form: Form, code: String, source: String = origin) =
        submitForm("/assistant/otp/verify", parameters { append("code", code); append("csrf", form.csrf) }) {
            header("Origin", source); header(HttpHeaders.Cookie, form.cookie)
        }
    private suspend fun HttpClient.challenge(): Form {
        val response = send(form())
        assertEquals(HttpStatusCode.SeeOther, response.status)
        return form(preCookie(response))
    }

    @Test fun configurationIsExplicitAndLegacyUnchanged() {
        assertNull(AssistantAccess.fromEnv(domain, emptyMap()))
        assertNull(AssistantAccess.fromEnv(domain, env + ("TRENER_ASSISTANT_ENABLED" to "false")))
        assertNull(AssistantAccess.fromEnv(domain, env + ("TRENER_ASSISTANT_MODE" to "unknown")))
        val hash = HexFormat.of().formatHex(AssistantAccess.digest("a".repeat(43)))
        assertNull(AssistantAccess.fromEnv(domain, env + ("TRENER_ASSISTANT_KEY_SHA256" to hash)))
        assertEquals(AssistantMode.EMAIL_OTP, AssistantAccess.fromEnv(domain, env)?.mode)
        assertEquals(AssistantMode.KEY, AssistantAccess.fromEnv(domain, (env - "TRENER_ASSISTANT_MODE") + ("TRENER_ASSISTANT_KEY_SHA256" to hash))?.mode)
    }

    @Test fun disabledCannotSendMailOrReachOtpRoutes() = withServer(access = null) { _, client, _, mailer ->
        assertEquals(HttpStatusCode.NotFound, client.get("/assistant").status)
        assertEquals(HttpStatusCode.NotFound, client.send(Form("fake=x", "x")).status)
        assertEquals(HttpStatusCode.NotFound, client.verify(Form("fake=x", "x"), "000000").status)
        assertTrue(mailer.messages.isEmpty())
    }

    @Test fun keyModeDoesNotRegisterMailRoutes() = withServer(
        access = AssistantAccess.fromEnv(domain, (env - "TRENER_ASSISTANT_MODE") +
            ("TRENER_ASSISTANT_KEY_SHA256" to HexFormat.of().formatHex(AssistantAccess.digest("a".repeat(43))))),
    ) { _, client, _, mailer ->
        assertTrue("Ключ доступа" in client.get("/assistant").bodyAsText())
        assertEquals(HttpStatusCode.NotFound, client.send(Form("fake=x", "x")).status)
        assertEquals(HttpStatusCode.NotFound, client.verify(Form("fake=x", "x"), "000000").status)
        assertTrue(mailer.messages.isEmpty())
    }

    @Test fun recipientAndBrowserBoundReadOnlyLoginLeavesOrdinaryAppAlone() = withServer { database, client, auth, mailer ->
        val tokenB = database.tx { auth.accounts.openSession(it, b, "Fixture B") }
        val foreign = client.form()
        assertEquals(HttpStatusCode.Forbidden, client.send(foreign, source = "https://other.example.test").status)
        assertEquals(HttpStatusCode.Unauthorized, client.send(foreign, emailB).status)
        assertTrue(mailer.messages.isEmpty())
        val challenge = client.challenge()
        val message = mailer.messages.single()
        assertEquals(emailA, message.to)
        assertFalse(message.code in message.subject)
        assertEquals(HttpStatusCode.Unauthorized, client.verify(foreign, message.code).status)
        assertEquals(HttpStatusCode.Forbidden, client.verify(challenge, message.code, "https://other.example.test").status)
        val wrong = if (message.code == "000000") "111111" else "000000"
        assertEquals(HttpStatusCode.Unauthorized, client.verify(challenge, wrong).status)
        val accepted = client.verify(challenge, message.code)
        assertEquals(HttpStatusCode.SeeOther, accepted.status)
        val cookies = assertNotNull(accepted.headers.getAll(HttpHeaders.SetCookie))
        val session = assertNotNull(cookies.firstOrNull { it.startsWith(AssistantSessions.COOKIE + "=") }).substringBefore(';')
        assertTrue(cookies.any { it.startsWith(AssistantOtp.COOKIE + "=;") && "Max-Age=0" in it })
        assertEquals(HttpStatusCode.Unauthorized, client.verify(challenge, message.code).status)
        val schedule = client.get("/assistant?from=2026-12-26&to=2026-12-26") { header(HttpHeaders.Cookie, session) }
        val html = schedule.bodyAsText()
        assertEquals(HttpStatusCode.OK, schedule.status)
        assertTrue("09:00" in html)
        assertFalse("12:15" in html || emailA in html || emailB in html)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/v1/me") { header(HttpHeaders.Authorization, "Bearer " + session.substringAfter('=')) }.status)
        assertEquals(HttpStatusCode.OK, client.get("/api/v1/sync/pull?since=0&schema_version=" + SyncRules.SCHEMA_VERSION) {
            header(HttpHeaders.Authorization, "Bearer " + tokenB)
        }.status)
        val counts = database.tx { c ->
            c.queryOne("SELECT (SELECT count(*) FROM coach_session),(SELECT count(*) FROM admin_session),(SELECT count(*) FROM mail_code),(SELECT count(*) FROM mail_send)") {
                List(4) { i -> it.getInt(i + 1) }
            }
        }
        assertEquals(listOf(1, 0, 0, 0), counts)
    }

    @Test fun inactiveOrUnconfirmedOwnerCannotSendOrRedeem() = withServer { database, client, _, mailer ->
        val challenge = client.challenge()
        database.tx { c -> c.update("UPDATE coach SET status='SUSPENDED' WHERE id = ?", a) }
        assertEquals(HttpStatusCode.Forbidden, client.verify(challenge, mailer.messages.single().code).status)
        clock += 60_001L
        database.tx { c -> c.update("UPDATE coach SET status='ACTIVE', email_confirmed_at=NULL WHERE id = ?", a) }
        assertEquals(HttpStatusCode.Unauthorized, client.send(client.form(), emailA).status)
        assertEquals(1, mailer.messages.size)
        database.tx { c -> c.update("UPDATE coach SET email_confirmed_at=now() WHERE id = ?", a); c.update("DELETE FROM coach_feature WHERE coach_id = ?", a) }
        assertEquals(HttpStatusCode.Unauthorized, client.send(client.form(), emailA).status)
        assertEquals(1, mailer.messages.size)
    }

    @Test fun failedMailDoesNotCreateChallengeOrExposeDetails() = withServer(mailer = FakeMailer(fail = true)) { _, client, _, mailer ->
        val p = client.form()
        val failed = client.send(p)
        assertEquals(HttpStatusCode.ServiceUnavailable, failed.status)
        assertFalse("synthetic unavailable" in failed.bodyAsText())
        assertEquals(HttpStatusCode.Unauthorized, client.verify(p, "000000").status)
        assertEquals(HttpStatusCode.TooManyRequests, client.send(p).status)
        assertTrue(mailer.messages.isEmpty())
    }
}
