package com.akenory.personalka.server

import com.akenory.personalka.domain.sync.SyncRules
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Synthetic accounts A and B on isolated PostgreSQL 16. Never a real coach or client. */
class AssistantSiteTest {
    private val a = "0193a1b2-0000-7000-8000-00000000000a"
    private val b = "0193a1b2-0000-7000-8000-00000000000b"
    private val domain = "assistant.example.test"
    private val origin = "https://" + domain
    private val key = "a".repeat(43) // synthetic fixture, not a deployed key
    private val env = mapOf(
        "TRENER_ASSISTANT_ENABLED" to "true",
        "TRENER_ASSISTANT_COACH_ID" to a,
        "TRENER_ASSISTANT_KEY_SHA256" to HexFormat.of().formatHex(AssistantAccess.digest(key)),
    )
    private var clock = 1_798_268_400_000L

    private fun withServer(access: AssistantAccess?, block: suspend ApplicationTestBuilder.(Database, HttpClient, Auth) -> Unit) =
        testApplication {
            // TestDb.fresh() is the existing CI-only fixture resetting TRENER_TEST_DB_URL.
            val database = Database.connect(TestDb.fresh())
            val auth = Auth(NoMailer, emptySet())
            database.tx { c ->
                coach(c, a, "a@example.test", "Тест A")
                coach(c, b, "b@example.test", "Тест B")
                row(c, a, "coach", a, "timezone" to "Asia/Yekaterinburg")
                row(c, a, "training_type", "type", "name" to "Тип только A")
                row(c, b, "training_type", "type", "name" to "Чужой тип B")
                row(c, b, "location", "pool", "name" to "Чужая локация B")
                row(c, "", "location", "pool", "name" to "Общий бассейн")
                row(c, a, "training", "same-id", "start" to "2026-12-26T09:00", "durationMin" to "50",
                    "status" to "PLANNED", "typeId" to "type", "locationId" to "pool", "fact" to "Секрет дневника A")
                row(c, b, "training", "same-id", "start" to "2026-12-26T12:15", "durationMin" to "60",
                    "status" to "DONE", "typeId" to "type", "locationId" to "pool", "coachId" to a)
                row(c, a, "training", "cancelled", "start" to "2026-12-26T11:00", "durationMin" to "60", "status" to "CANCELLED")
                row(c, a, "training", "removed", "start" to "2026-12-26T14:00", "status" to "DONE", deleted = true)
                row(c, a, "training", "outside", "start" to "2026-12-27T15:00", "status" to "DONE")
                row(c, a, "client", "child", "firstName" to "Секрет имени A", "contactPhone" to "Секрет контакта A")
            }
            application { trener(database, auth = auth, sync = Sync { clock }, assistant = access) }
            block(database, createClient { followRedirects = false }, auth)
        }

    private fun coach(c: Connection, id: String, email: String, name: String) {
        c.update(
            "INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at,synced_at) VALUES (?,?,?,'unused',now(),TIMESTAMPTZ '2026-12-25 01:23:00+00')",
            id, email, name,
        )
        c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy')", id)
    }

    private fun row(c: Connection, owner: String, entity: String, id: String, vararg fields: Pair<String, String>, deleted: Boolean = false) {
        val json = buildJsonObject { fields.forEach { (k, v) -> put(k, v) } }.toString()
        c.update(
            "INSERT INTO sync_row (owner,entity,id,version,updated_at,deleted_at,device_id,data,seq,coach_id) VALUES (?,?,?,1,?,?, 'fixture',?::jsonb,nextval('sync_seq'),?)",
            owner, entity, id, clock, if (deleted) clock else null, json, owner.ifEmpty { a },
        )
    }

    private suspend fun HttpClient.login(secret: String = key, requestOrigin: String = origin) =
        submitForm("/assistant/login", parameters { append("access_key", secret) }) { header("Origin", requestOrigin) }

    private suspend fun HttpClient.signIn(): String {
        val response = login()
        assertEquals(HttpStatusCode.SeeOther, response.status)
        val cookie = assertNotNull(response.headers[HttpHeaders.SetCookie])
        assertTrue("HttpOnly" in cookie && "Secure" in cookie && "SameSite=Strict" in cookie && "Path=/assistant" in cookie)
        assertFalse(key in cookie, "the password cannot be a session token")
        return cookie.substringBefore(';')
    }

    private suspend fun HttpClient.schedule(cookie: String, extra: String = "") = get("/assistant?from=2026-12-26&to=2026-12-26" + extra) {
        header(HttpHeaders.Cookie, cookie)
    }

    @Test fun invalidConfigFailsClosed() {
        assertNull(AssistantAccess.fromEnv(domain, emptyMap()))
        assertNull(AssistantAccess.fromEnv(domain, env - "TRENER_ASSISTANT_COACH_ID"))
        assertNull(AssistantAccess.fromEnv(domain, env + ("TRENER_ASSISTANT_ENABLED" to "false")))
        assertNull(AssistantAccess.fromEnv(domain, env + ("TRENER_ASSISTANT_KEY_SHA256" to "invalid")))
        assertNull(AssistantAccess.fromEnv(domain, env + ("TRENER_ASSISTANT_COACH_ID" to "")))
        assertNull(AssistantAccess.fromEnv("evil.example/path", env))
        assertNotNull(AssistantAccess.fromEnv(domain, env))
    }

    @Test fun defaultDisabledDoesNotAlterApp() = withServer(null) { database, client, auth ->
        val tokenB = database.tx { auth.accounts.openSession(it, b, "Телефон B") }
        assertEquals(HttpStatusCode.NotFound, client.get("/assistant").status)
        assertEquals(HttpStatusCode.NotFound, client.login().status)
        assertEquals(HttpStatusCode.OK, client.get("/health").status)
        assertEquals(HttpStatusCode.OK, client.get("/api/v1/me") { header(HttpHeaders.Authorization, "Bearer " + tokenB) }.status)
    }

    @Test fun assistantReadsOnlyApprovedTrainerAndAppRemainsIsolated() = withServer(AssistantAccess.fromEnv(domain, env)) { database, client, auth ->
        val tokenB = database.tx { auth.accounts.openSession(it, b, "Телефон B") }
        val countBefore = database.tx { c -> c.queryOne("SELECT count(*) FROM sync_row") { it.getLong(1) } }
        assertFalse("Тип только A" in client.schedule("assistant_session=" + tokenB).bodyAsText())
        assertFalse("Тип только A" in client.schedule("assistant_session=" + key).bodyAsText())
        assertEquals(HttpStatusCode.Unauthorized, client.login("b".repeat(43)).status)
        assertEquals(HttpStatusCode.Forbidden, client.login(requestOrigin = "https://other.example.test").status)
        val session = client.signIn()
        val response = client.schedule(session)
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.headers[HttpHeaders.CacheControl]!!.contains("no-store"))
        assertEquals("noindex, nofollow", response.headers["X-Robots-Tag"])
        assertEquals("same-origin", response.headers["Referrer-Policy"])
        val html = response.bodyAsText()
        for (visible in listOf("09:00", "09:50", "Тип только A", "Общий бассейн", "Отменено", "Последний обмен с сервером", "Asia/Yekaterinburg")) {
            assertTrue(visible in html, visible)
        }
        for (secret in listOf("12:15", "Чужой тип B", "Чужая локация B", "14:00", "15:00", "Секрет дневника A", "Секрет имени A", "Секрет контакта A", b, "same-id")) {
            assertFalse(secret in html, secret)
        }
        assertEquals(HttpStatusCode.BadRequest, client.schedule(session, "&coach_id=" + b).status)
        assertEquals(HttpStatusCode.BadRequest, client.get("/assistant?from=2026-01-01&to=2026-12-31") { header(HttpHeaders.Cookie, session) }.status)
        assertEquals(HttpStatusCode.NotFound, client.post("/assistant/write") { header(HttpHeaders.Cookie, session) }.status)
        val raw = session.substringAfter('=')
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/v1/me") { header(HttpHeaders.Authorization, "Bearer " + raw) }.status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/v1/sync/pull?since=0&schema_version=" + SyncRules.SCHEMA_VERSION) {
            header(HttpHeaders.Authorization, "Bearer " + raw)
        }.status)
        val colleague = client.get("/api/v1/sync/pull?since=0&schema_version=" + SyncRules.SCHEMA_VERSION) {
            header(HttpHeaders.Authorization, "Bearer " + tokenB)
        }
        assertEquals(HttpStatusCode.OK, colleague.status)
        val colleagueBody = colleague.bodyAsText()
        assertTrue("Чужой тип B" in colleagueBody)
        assertFalse("Тип только A" in colleagueBody || "Секрет имени A" in colleagueBody)
        val countAfter = database.tx { c -> c.queryOne("SELECT count(*) FROM sync_row") { it.getLong(1) } }
        assertEquals(countBefore, countAfter)
    }

    @Test fun revokedOrExpiredSessionsCannotRead() = withServer(AssistantAccess.fromEnv(domain, env)) { database, client, _ ->
        val first = client.signIn()
        val second = client.signIn()
        assertFalse("Тип только A" in client.schedule(first).bodyAsText())
        val page = client.schedule(second).bodyAsText()
        val csrf = assertNotNull(Regex("""name="csrf" value="([^"]+)"""").find(page)).groupValues[1]
        suspend fun logout(value: String, requestOrigin: String = origin) = client.submitForm(
            "/assistant/logout", parameters { append("csrf", value) },
        ) { header(HttpHeaders.Cookie, second); header("Origin", requestOrigin) }
        assertEquals(HttpStatusCode.Forbidden, logout("bad").status)
        assertEquals(HttpStatusCode.Forbidden, logout(csrf, "https://other.example.test").status)
        assertTrue("Тип только A" in client.schedule(second).bodyAsText())
        assertEquals(HttpStatusCode.SeeOther, logout(csrf).status)
        assertFalse("Тип только A" in client.schedule(second).bodyAsText())
        val third = client.signIn()
        database.tx { c -> c.update("UPDATE coach SET status='SUSPENDED' WHERE id = ?", a) }
        assertEquals(HttpStatusCode.Forbidden, client.schedule(third).status)
        database.tx { c -> c.update("UPDATE coach SET status='ACTIVE' WHERE id = ?", a) }
        // A suspension must revoke the session, even if the account is later resumed.
        assertFalse("Тип только A" in client.schedule(third).bodyAsText())
        val fourth = client.signIn()
        database.tx { c -> c.update("DELETE FROM coach_feature WHERE coach_id = ?", a) }
        assertEquals(HttpStatusCode.Forbidden, client.schedule(fourth).status)
        database.tx { c -> c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy')", a) }
        val fifth = client.signIn()
        clock += AssistantSessions.MAX_AGE * 1000L + 1
        assertFalse("Тип только A" in client.schedule(fifth).bodyAsText())
    }

    @Test fun wrongKeyRateLimitIsIndependent() = withServer(AssistantAccess.fromEnv(domain, env)) { database, client, auth ->
        val tokenB = database.tx { auth.accounts.openSession(it, b, "Телефон B") }
        repeat(5) { assertEquals(HttpStatusCode.Unauthorized, client.login("b".repeat(43)).status) }
        assertEquals(HttpStatusCode.TooManyRequests, client.login().status)
        assertEquals(HttpStatusCode.OK, client.get("/api/v1/me") { header(HttpHeaders.Authorization, "Bearer " + tokenB) }.status)
    }
}
