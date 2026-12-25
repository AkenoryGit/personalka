package com.akenory.personalka.server

import io.ktor.client.request.*
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import kotlin.test.*

/** Actual ordinary authenticated endpoints + real web admin fake-mail flow, synthetic only. */
class AssistantInstallationBindingProofTest {
    @Test fun exactLiveRosterApprovalIssueReplayRebindAndUncertainRecovery()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val mailer=RecordingMailer();val password="Synthetic-password-123"
        val passwords=Passwords(memoryKb=1024,iterations=1)
        val auth=Auth(mailer,setOf("a@example.test","b@example.test"),passwords)
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val tokens=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",id,email,"Fixture",passwords.hash(password))
            listOf(auth.accounts.openSession(c,owner,"Fixture A1"),auth.accounts.openSession(c,owner,"Fixture A2"),auth.accounts.openSession(c,other,"Fixture B"))
        }
        val sessions=database.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it))}}
        val stage=AssistantEnrollmentRequestProof(owner,bindingEnabled=true)
        val lease=AssistantInstallationLeaseProof(owner)
        application{trener(database,auth=auth,assistant=access,assistantEnrollmentProof=stage)}
        val client=createClient{followRedirects=false}
        val api="/api/v1/assistant-enrollment-proof";val ownPage="/admin/coaches/$owner";val origin="https://assistant.example.test"
        suspend fun status(token:String)=Json.parseToJsonElement(client.get(api){bearerAuth(token)}.bodyAsText()).jsonObject
        fun state(obj:JsonObject)=obj["state"]!!.jsonPrimitive.content
        fun id(obj:JsonObject)=obj["request_id"]!!.jsonPrimitive.content
        fun secret()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)})
        fun credential()=AssistantInstallationLeaseProof.Credential(UUID.randomUUID().toString(),secret())
        fun hash(value:String)=MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        suspend fun request(token:String):String{
            assertEquals(HttpStatusCode.OK,client.post("$api/request"){bearerAuth(token)}.status)
            return id(status(token))
        }
        assertEquals(HttpStatusCode.NotFound,client.post("$api/request"){bearerAuth(tokens[2])}.status)
        var r1=request(tokens[0]);val r2=request(tokens[1]);var k1=credential();val k2=credential()
        assertEquals(HttpStatusCode.OK,client.submitForm("/admin/login",parameters{append("email","a@example.test");append("password",password)}).status)
        val logged=client.submitForm("/admin/code",parameters{append("email","a@example.test");append("code",mailer.lastCode())})
        assertEquals(HttpStatusCode.SeeOther,logged.status)
        val cookie=assertNotNull(logged.headers[HttpHeaders.SetCookie]).substringBefore(';')
        suspend fun page()=client.get(ownPage){header(HttpHeaders.Cookie,cookie)}.bodyAsText()
        fun hidden(name:String,h:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(h)).groupValues[1]
        val csrf=hidden("csrf",page())
        suspend fun review(r:String)=client.submitForm("$ownPage/assistant-device-review-proof",parameters{append("csrf",csrf);append("request_id",r)}){
            header(HttpHeaders.Cookie,cookie);header("Origin",origin)
        }
        suspend fun approval(r:String,snapshot:String,src:String=origin,path:String=ownPage)=client.submitForm("$path/assistant-device-binding-proof",parameters{
            append("csrf",csrf);append("request_id",r);append("action","approve");append("snapshot",snapshot)
        }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
        suspend fun revoke(r:String)=client.submitForm("$ownPage/assistant-device-binding-proof",parameters{
            append("csrf",csrf);append("request_id",r);append("action","revoke")
        }){header(HttpHeaders.Cookie,cookie);header("Origin",origin)}
        suspend fun report(token:String,r:String,k:AssistantInstallationLeaseProof.Credential,dev:String,cursor:Long=0,pending:Long=0,cap:String="protected_v1")=
            client.post("$api/report"){
                bearerAuth(token);setBody(TextContent(buildJsonObject{
                    put("request_id",r);put("installation_id",k.installation);put("credential_hash",hash(k.secret));put("device_id",dev)
                    put("cursor",cursor);put("pending",pending);put("capability",cap)
                }.toString(),ContentType.Application.Json))
            }
        suspend fun bind(token:String,r:String,k:AssistantInstallationLeaseProof.Credential,suppliedSecret:String=k.secret)=client.post("$api/bind"){
            bearerAuth(token);header("X-Personalka-Installation",k.installation);header("X-Personalka-Installation-Secret",suppliedSecret)
            setBody(TextContent(buildJsonObject{put("request_id",r)}.toString(),ContentType.Application.Json))
        }
        assertEquals(HttpStatusCode.Conflict,report(tokens[0],r1,k1,"A1").status) // no review
        assertEquals(HttpStatusCode.SeeOther,review(r1).status)
        assertEquals(HttpStatusCode.Conflict,report(tokens[0],r1,k1,"A1",pending=1).status)
        assertEquals(HttpStatusCode.Conflict,report(tokens[0],r1,k1,"A1",cursor=1).status)
        assertEquals(HttpStatusCode.Conflict,report(tokens[0],r1,k1,"A1",cap="legacy").status)
        assertEquals(HttpStatusCode.OK,report(tokens[0],r1,k1,"A1").status)
        assertEquals("reported",state(status(tokens[0])));assertEquals(1,status(tokens[0])["ready_sessions"]!!.jsonPrimitive.int)
        assertEquals(HttpStatusCode.Forbidden,approval(r1,"a".repeat(64)).status) // second active device unready
        assertEquals(HttpStatusCode.Conflict,bind(tokens[0],r1,k1).status)
        assertEquals(HttpStatusCode.SeeOther,review(r2).status)
        assertEquals(HttpStatusCode.OK,report(tokens[1],r2,k2,"A2").status)
        val stale=hidden("snapshot",page())
        assertEquals(HttpStatusCode.OK,report(tokens[1],r2,k2,"A2").status)
        assertEquals(HttpStatusCode.Forbidden,approval(r1,stale).status)
        val fresh=hidden("snapshot",page())
        assertEquals(HttpStatusCode.Forbidden,approval(r1,fresh,"https://wrong.example.test").status)
        assertEquals(HttpStatusCode.Forbidden,approval(r1,fresh,path="/admin/coaches/$other").status)
        assertEquals(HttpStatusCode.SeeOther,approval(r1,fresh).status)
        assertEquals("approved",state(status(tokens[0])))
        assertEquals(HttpStatusCode.Conflict,bind(tokens[0],r1,k1,secret()).status)
        assertEquals(HttpStatusCode.OK,bind(tokens[0],r1,k1).status)
        assertEquals(HttpStatusCode.OK,bind(tokens[0],r1,k1).status)
        assertEquals("bound",state(status(tokens[0])));assertEquals(false,status(tokens[0])["execution_enabled"]!!.jsonPrimitive.boolean)
        assertEquals(HttpStatusCode.Conflict,client.post("$api/cancel"){bearerAuth(tokens[0])}.status)
        assertEquals(HttpStatusCode.SeeOther,approval(r2,hidden("snapshot",page())).status)
        assertEquals(HttpStatusCode.OK,bind(tokens[1],r2,k2).status)
        assertEquals(2,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_installation_proof WHERE coach_id=? AND NOT revoked AND octet_length(secret_hash)=32",owner){it.getInt(1)}})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_fence"){it.getInt(1)}})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_grant"){it.getInt(1)}})
        val old=k1
        assertEquals(HttpStatusCode.SeeOther,revoke(r1).status);assertEquals("revoked",state(status(tokens[0])))
        assertFalse(database.tx{lease.live(it,sessions[0].first,sessions[0].second,old)})
        assertEquals(HttpStatusCode.OK,client.post("$api/cancel"){bearerAuth(tokens[0])}.status)
        r1=request(tokens[0]);k1=credential()
        assertEquals(HttpStatusCode.SeeOther,review(r1).status)
        assertEquals(HttpStatusCode.OK,report(tokens[0],r1,k1,"A1").status)
        assertEquals(HttpStatusCode.SeeOther,approval(r1,hidden("snapshot",page())).status)
        assertEquals(HttpStatusCode.OK,bind(tokens[0],r1,k1).status)
        val held=database.tx{assertNotNull(lease.claim(it,sessions[0].first,sessions[0].second,k1,"protected_v1","fixture-uncertain"))}
        assertFalse(held.acknowledged)
        assertEquals(HttpStatusCode.SeeOther,revoke(r1).status)
        assertEquals("recovery_required",state(status(tokens[0])))
        assertEquals(HttpStatusCode.Conflict,client.post("$api/cancel"){bearerAuth(tokens[0])}.status)
        assertNull(database.tx{lease.claim(it,sessions[1].first,sessions[1].second,k2,"protected_v1","another-command")})
        assertEquals(1,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getInt(1)}})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_fence"){it.getInt(1)}})
    }
}
