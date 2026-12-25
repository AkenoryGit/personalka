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
import io.ktor.server.testing.testApplication
import java.sql.Connection
import kotlin.test.*

class AssistantGrantTest {
    private val a = "0193a1b2-0000-7000-8000-00000000000a"
    private val b = "0193a1b2-0000-7000-8000-00000000000b"
    private val emailA = "a@example.test"
    private val emailB = "b@example.test"
    private val domain = "assistant.example.test"
    private val origin = "https://" + domain
    private var now = 1_798_268_400_000L
    private val env = mapOf("TRENER_ASSISTANT_ENABLED" to "true", "TRENER_ASSISTANT_COACH_ID" to a,
        "TRENER_ASSISTANT_MODE" to "durable_otp")
    private val access = requireNotNull(AssistantAccess.fromEnv(domain, env))

    private class FakeMailer : Mailer {
        val codes = mutableListOf<String>()
        override suspend fun send(to: String, subject: String, text: String) {
            assertEquals("a@example.test", to)
            codes += assertNotNull(Regex("[0-9]{6}").find(text)).value
        }
    }

    private fun seed(c: Connection) {
        for ((id,email,at) in listOf(Triple(a,emailA,"09:00"), Triple(b,emailB,"12:15"))) {
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at,synced_at) VALUES (?,?,?,'unused',now(),now())", id,email,"Fixture")
            c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy')", id)
            c.update("INSERT INTO sync_row (owner,entity,id,version,updated_at,device_id,data,seq,coach_id) VALUES (?,'training','same-id',1,?,'fixture',?::jsonb,nextval('sync_seq'),?)",
                id, now, """{"start":"2026-12-26T$at","durationMin":50,"status":"PLANNED"}""", id)
        }
    }

    private fun withServer(mode: AssistantAccess? = access, block: suspend (Database,HttpClient,Auth,FakeMailer)->Unit) = testApplication {
        val db = Database.connect(TestDb.fresh())
        val mailer = FakeMailer()
        val auth = Auth(mailer, setOf(emailA,emailB))
        db.tx { seed(it) }
        application { trener(db, auth = auth, sync = Sync { now }, assistant = mode) }
        block(db,createClient { followRedirects = false },auth,mailer)
    }
    private data class Form(val cookie: String,val csrf: String)
    private fun csrf(html: String) = assertNotNull(Regex("""name="csrf" value="([^"]+)"""").find(html)).groupValues[1]
    private fun cookie(response: HttpResponse, name: String) = assertNotNull(response.headers.getAll(HttpHeaders.SetCookie)?.firstOrNull { it.startsWith("$name=") })
    private suspend fun HttpClient.form(prior: String? = null): Form {
        val response = get("/assistant") { prior?.let { header(HttpHeaders.Cookie,it) } }
        return Form(prior ?: cookie(response,AssistantOtp.COOKIE).substringBefore(';'),csrf(response.bodyAsText()))
    }
    private suspend fun HttpClient.send(form: Form,email: String = emailA) =
        submitForm("/assistant/otp/send",parameters { append("email",email); append("csrf",form.csrf) }) {
            header("Origin",origin); header(HttpHeaders.Cookie,form.cookie)
        }
    private suspend fun HttpClient.verify(form: Form,code: String) =
        submitForm("/assistant/otp/verify",parameters { append("code",code); append("csrf",form.csrf) }) {
            header("Origin",origin); header(HttpHeaders.Cookie,form.cookie)
        }
    private suspend fun HttpClient.challenge(): Form {
        val response = send(form())
        assertEquals(HttpStatusCode.SeeOther,response.status)
        return form(cookie(response,AssistantOtp.COOKIE).substringBefore(';'))
    }
    private suspend fun AdminSessions.form(db: Database,id: String): Form = db.tx { c ->
        val token = open(c,id)
        Form("adm="+token,assertNotNull(find(c,token)).csrf)
    }
    private suspend fun HttpClient.grant(form: Form, revision: Long, enabled: Boolean, scope: Boolean,
        target: String = a,   action: String = "save", source: String = origin, token: String = form.csrf,
        unknown: Boolean = false) =
        submitForm("/admin/coaches/$target/assistant",parameters {
            append("revision",revision.toString()); append("action",action); append("csrf",token)
            if (enabled) append("enabled","on"); if (scope) append("schedule_read","on")
            if (unknown) append("clients.write","on")
        }) { header("Origin",source); header(HttpHeaders.Cookie,form.cookie) }
    private suspend fun HttpClient.schedule(key: String) = get("/assistant?from=2026-12-26&to=2026-12-26") { header(HttpHeaders.Cookie,key) }.bodyAsText()

    @Test fun noGrantNoMailAndOnlyOwnerAdminCanEditWithCsrfAndOrigin() = withServer { db,client,auth,mail ->
        assertEquals(HttpStatusCode.Unauthorized,client.send(client.form(),emailA).status)
        assertTrue(mail.codes.isEmpty())
        val admins = AdminSessions(auth.accounts)
        val owner = admins.form(db,a)
        val other = admins.form(db,b)
        val myPage = client.get("/admin/coaches/$a") { header(HttpHeaders.Cookie,owner.cookie) }
        assertTrue("Доступ ассистента" in myPage.bodyAsText())
        assertEquals("same-origin",myPage.headers["Referrer-Policy"])
        val theirPage = client.get("/admin/coaches/$b") { header(HttpHeaders.Cookie,owner.cookie) }
        assertFalse("Доступ ассистента" in theirPage.bodyAsText())
        assertEquals("no-referrer",theirPage.headers["Referrer-Policy"])
        assertFalse("Доступ ассистента" in client.get("/admin/coaches/$a") { header(HttpHeaders.Cookie,other.cookie) }.bodyAsText())
        assertEquals(HttpStatusCode.Forbidden,client.grant(owner,0,true,true,target=b).status)
        assertEquals(HttpStatusCode.Forbidden,client.grant(other,0,true,true).status)
        assertEquals(HttpStatusCode.Forbidden,client.grant(owner,0,true,true,source="https://evil.example.test").status)
        assertEquals(HttpStatusCode.Forbidden,client.grant(owner,0,true,true,token="bad").status)
        assertEquals(HttpStatusCode.BadRequest,client.grant(owner,0,true,true,unknown=true).status)
        assertEquals(HttpStatusCode.SeeOther,client.grant(owner,0,true,false).status)
        assertEquals(HttpStatusCode.Unauthorized,client.send(client.form()).status)
        assertTrue(mail.codes.isEmpty())
        assertEquals(HttpStatusCode.Forbidden,client.grant(owner,0,true,true).status) // stale
        assertEquals(HttpStatusCode.SeeOther,client.grant(owner,1,true,true).status)
        assertEquals(HttpStatusCode.Unauthorized,client.send(client.form(),emailB).status)
        assertTrue(mail.codes.isEmpty())
    }

    @Test fun persistentCookieIsScopedHashedRotatedAndRevocable() = withServer { db,client,auth,mail ->
        val admin = AdminSessions(auth.accounts).form(db,a)
        assertEquals(HttpStatusCode.SeeOther,client.grant(admin,0,true,true).status)
        val challenge = client.challenge()
        val response = client.verify(challenge,mail.codes.single())
        assertEquals(HttpStatusCode.SeeOther,response.status)
        val issued = cookie(response,AssistantGrants.COOKIE)
        assertTrue("Max-Age=2592000" in issued && "Secure" in issued && "HttpOnly" in issued && "SameSite=Strict" in issued)
        assertFalse(response.headers.getAll(HttpHeaders.SetCookie).orEmpty().any { it.startsWith("assistant_session=") })
        val key = issued.substringBefore(';')
        assertTrue("09:00" in client.schedule(key))
        assertFalse("12:15" in client.schedule(key))
        assertEquals(HttpStatusCode.Unauthorized,client.get("/api/v1/me") { header(HttpHeaders.Authorization,"Bearer "+key.substringAfter('=')) }.status)
        val tokenB = db.tx { auth.accounts.openSession(it,b,"Fixture") }
        assertEquals(HttpStatusCode.OK,client.get("/api/v1/sync/pull?since=0&schema_version="+SyncRules.SCHEMA_VERSION) {
            header(HttpHeaders.Authorization,"Bearer "+tokenB)
        }.status)
        val store = AssistantGrants(access,{now})
        val raw = key.substringAfter('=')
        db.tx { c ->
            val hash = assertNotNull(c.queryOne("SELECT token_hash FROM assistant_device_session") { it.getBytes(1) })
            assertEquals(32,hash.size)
            assertFalse(hash.contentEquals(raw.toByteArray()))
            assertNotNull(store.csrf(c,auth.accounts,raw)) // new process-local store, same DB
        }
        now += 60_001L
        val rotated = client.challenge()
        val next = client.verify(rotated,mail.codes.last())
        val key2 = cookie(next,AssistantGrants.COOKIE).substringBefore(';')
        assertFalse(key == key2)
        assertFalse("09:00" in client.schedule(key))
        assertTrue("09:00" in client.schedule(key2))
        assertEquals(HttpStatusCode.SeeOther,client.grant(admin,3,false,false,action="revoke").status)
        assertFalse("09:00" in client.schedule(key2))
        assertEquals(HttpStatusCode.Forbidden,client.grant(admin,3,true,true).status)
        val status = db.tx { store.status(it,auth.accounts) }
        assertTrue(status.enabled && status.scheduleRead)
        assertNull(status.expiresAt)
        assertTrue(status.events.any { it.action=="device_revoked" })
        assertEquals(0,db.tx { it.queryOne("SELECT count(*) FROM assistant_device_session") { row -> row.getInt(1) } })
    }

    @Test fun disableReenableInvalidatesPendingChallengeAndOldCookie() = withServer { db,client,auth,mail ->
        val admin = AdminSessions(auth.accounts).form(db,a)
        assertEquals(HttpStatusCode.SeeOther,client.grant(admin,0,true,true).status)
        val challenge = client.challenge()
        val key = cookie(client.verify(challenge,mail.codes.single()),AssistantGrants.COOKIE).substringBefore(';')
        now += 60_001L
        val pending = client.challenge()
        assertEquals(HttpStatusCode.SeeOther,client.grant(admin,2,false,true).status)
        assertFalse("09:00" in client.schedule(key))
        assertEquals(HttpStatusCode.SeeOther,client.grant(admin,3,true,true).status)
        assertFalse("09:00" in client.schedule(key))
        assertEquals(HttpStatusCode.Unauthorized,client.verify(pending,mail.codes.last()).status)
    }

    @Test fun expirationAndEligibilityFailClosed() = withServer { db,client,auth,mail ->
        val admin = AdminSessions(auth.accounts).form(db,a)
        assertEquals(HttpStatusCode.SeeOther,client.grant(admin,0,true,true).status)
        val challenge = client.challenge()
        val key = cookie(client.verify(challenge,mail.codes.single()),AssistantGrants.COOKIE).substringBefore(';')
        db.tx { it.update("UPDATE coach SET email_confirmed_at=NULL WHERE id = ?",a) }
        assertFalse("09:00" in client.schedule(key))
        db.tx { it.update("UPDATE coach SET email_confirmed_at=now() WHERE id = ?",a) }
        now += AssistantGrants.MAX_AGE * 1000L
        assertFalse("09:00" in client.schedule(key))
    }

    @Test fun disabledAndLegacyDontExposeGrantAdminRoute() = withServer(
        mode=AssistantAccess.fromEnv(domain,env+("TRENER_ASSISTANT_MODE" to "email_otp"))
    ) { db,client,auth,_ ->
        val admin=AdminSessions(auth.accounts).form(db,a)
        assertFalse("Доступ ассистента" in client.get("/admin/coaches/$a") { header(HttpHeaders.Cookie,admin.cookie) }.bodyAsText())
        assertEquals(HttpStatusCode.NotFound,client.grant(admin,0,true,true).status)
    }
}
