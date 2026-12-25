package com.akenory.personalka.server

import com.akenory.personalka.domain.sync.SyncRules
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

/** Actual owner web admin and mobile cohort routes. No production composition, all synthetic. */
class OwnerProtectedCohortProofTest{
    @Test fun exactTwoDevicePrepareAndApprovalUnknownSessionPausesNewCommandsOnly()=testApplication{
        val db=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val mailer=RecordingMailer();val password="Synthetic-password-123"
        val passwords=Passwords(memoryKb=1024,iterations=1)
        val auth=Auth(mailer,setOf("a@example.test","b@example.test"),passwords)
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val stage=AssistantEnrollmentRequestProof(owner,bindingEnabled=true,workerEnabled=true,cohortEnabled=true)
        val binding=assertNotNull(stage.binding);val cohort=assertNotNull(stage.cohort)
        val lease=AssistantInstallationLeaseProof(owner)
        val now=1_800_000_000_000L
        val tokens=db.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test")){
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",id,email,"Fixture",passwords.hash(password))
                c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",id)
            }
            val grants=AssistantGrants(access,{now});assertTrue(grants.save(c,auth.accounts,0,true,true))
            c.update("UPDATE assistant_grant SET schedule_move_write=true,revision=revision+1 WHERE coach_id=?",owner)
            listOf(auth.accounts.openSession(c,owner,"Fixture A1"),auth.accounts.openSession(c,owner,"Fixture A2"),auth.accounts.openSession(c,other,"Fixture B"))
        }
        val sessions=db.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it))}}
        val client=createClient{followRedirects=false}
        application{trener(db,auth=auth,sync=Sync{now},assistant=access,assistantEnrollmentProof=stage)}
        fun key()=AssistantInstallationLeaseProof.Credential(UUID.randomUUID().toString(),Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)}))
        val keys=listOf(key(),key());val devices=listOf("A1","A2")
        fun hash(x:String)=MessageDigest.getInstance("SHA-256").digest(x.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        suspend fun ordinary(token:String,device:String,id:String):String{
            val response=client.post("/api/v1/sync/push"){bearerAuth(token);setBody(TextContent(buildJsonObject{
                put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("changes",buildJsonArray{addJsonObject{
                    put("entity","training");put("id",id);put("version",1);put("updated_at",now);put("deleted_at",JsonNull)
                    put("data",buildJsonObject{put("id",id);put("coachId","fixture");put("version",1);put("updatedAt",now);put("deletedAt",JsonNull)})
                }})
            }.toString(),ContentType.Application.Json))}
            assertEquals(HttpStatusCode.OK,response.status)
            return Json.parseToJsonElement(response.bodyAsText()).jsonObject["results"]!!.jsonArray.single().jsonObject["status"]!!.jsonPrimitive.content
        }
        assertEquals("accepted",ordinary(tokens[0],devices[0],"fixture-training"))
        val cursor=db.tx{c->assertNotNull(c.queryOne("SELECT max(seq) FROM sync_row WHERE owner=?",owner){it.getLong(1)})}
        val digest=hash(cursor.toString()+"|training:fixture-training:"+cursor)
        val requests=db.tx{c->
            val req=(0..1).map{i->
                c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id,reviewed_at) VALUES (?,?,now())",owner,sessions[i].second)
                assertNotNull(c.queryOne("SELECT request_id::text FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?",owner,sessions[i].second){it.getString(1)})
            }
            for(i in 0..1)assertTrue(binding.report(c,sessions[i].second,req[i],keys[i].installation,hash(keys[i].secret),devices[i],cursor,0,"protected_v1"))
            for(i in 0..1){assertTrue(binding.approve(c,req[i],assertNotNull(binding.roster(c).snapshot)));assertTrue(binding.bind(c,sessions[i].second,req[i],keys[i]))}
            req
        }
        val ownPage="/admin/coaches/$owner";val origin="https://assistant.example.test"
        assertEquals(HttpStatusCode.OK,client.submitForm("/admin/login",parameters{append("email","a@example.test");append("password",password)}).status)
        val logged=client.submitForm("/admin/code",parameters{append("email","a@example.test");append("code",mailer.lastCode())});assertEquals(HttpStatusCode.SeeOther,logged.status)
        val cookie=assertNotNull(logged.headers[HttpHeaders.SetCookie]).substringBefore(';')
        val page=client.get(ownPage){header(HttpHeaders.Cookie,cookie)}.bodyAsText()
        assertTrue("Подготовить совместную работу" in page)
        val csrf=assertNotNull(Regex("""name="csrf" value="([^"]+)"""").find(page)).groupValues[1]
        suspend fun admin(action:String,snapshot:String?=null,request:String?=null,src:String=origin,path:String=ownPage)=client.submitForm("$path/assistant-cohort-proof",parameters{
            append("csrf",csrf);append("action",action);snapshot?.let{append("snapshot",it)};request?.let{append("request_id",it)}
        }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
        val current=db.tx{assertNotNull(binding.roster(it).snapshot)}
        assertEquals(HttpStatusCode.Forbidden,admin("prepare",current,requests[0],"https://wrong.example.test").status)
        assertEquals(HttpStatusCode.Forbidden,admin("prepare",current,requests[0],path="/admin/coaches/$other").status)
        assertEquals(HttpStatusCode.SeeOther,admin("prepare",current,requests[0]).status)
        assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_fence"){it.getInt(1)}})
        val epoch=assertNotNull(db.tx{cohort.status(it).epoch})
        suspend fun mobile(i:Int,path:String,extra:Map<String,JsonElement> = emptyMap())=client.post("/api/v1/assistant-enrollment-proof/$path"){
            bearerAuth(tokens[i]);header("X-Personalka-Installation",keys[i].installation);header("X-Personalka-Installation-Secret",keys[i].secret)
            setBody(TextContent(JsonObject(mapOf("request_id" to JsonPrimitive(requests[i]),"device_id" to JsonPrimitive(devices[i]))+extra).toString(),ContentType.Application.Json))
        }
        assertEquals(HttpStatusCode.Conflict,mobile(0,"worker").status)
        val base=mapOf("epoch" to JsonPrimitive(epoch),"cursor" to JsonPrimitive(cursor),"digest" to JsonPrimitive(digest),"pending" to JsonPrimitive(0),"capability" to JsonPrimitive("protected_multi_v1"))
        assertEquals(HttpStatusCode.OK,mobile(0,"cohort/status").status)
        assertEquals(HttpStatusCode.Conflict,mobile(0,"cohort/report",base+("pending" to JsonPrimitive(1))).status)
        assertEquals(HttpStatusCode.Conflict,mobile(0,"cohort/report",base+("digest" to JsonPrimitive("a".repeat(64)))).status)
        assertEquals(HttpStatusCode.OK,mobile(0,"cohort/report",base).status)
        assertEquals(HttpStatusCode.Forbidden,admin("activate","a".repeat(64)).status)
        assertEquals(HttpStatusCode.OK,mobile(1,"cohort/report",base).status)
        val stale=db.tx{assertNotNull(cohort.status(it).snapshot)}
        assertEquals(HttpStatusCode.OK,mobile(1,"cohort/report",base).status)
        assertEquals(HttpStatusCode.Forbidden,admin("activate",stale).status)
        val fresh=db.tx{assertNotNull(cohort.status(it).snapshot)}
        assertEquals(HttpStatusCode.SeeOther,admin("activate",fresh).status)
        val permit=mobile(0,"worker");assertEquals(HttpStatusCode.OK,permit.status)
        assertEquals("multi",Json.parseToJsonElement(permit.bodyAsText()).jsonObject["mode"]!!.jsonPrimitive.content)
        assertEquals(HttpStatusCode.Conflict,mobile(1,"worker").status)
        // Another ordinary device keeps ordinary use but cannot enable/receive assistant commands.
        assertEquals("accepted",ordinary(tokens[1],devices[1],"unprotected-A2"))
        val held=db.tx{assertNotNull(lease.claim(it,sessions[0].first,sessions[0].second,keys[0],"protected_v1","fixture-uncertain-cohort"))}
        val third=db.tx{auth.accounts.openSession(it,owner,"Unknown legacy")}
        assertEquals(HttpStatusCode.Conflict,mobile(0,"worker").status)
        assertEquals("accepted",ordinary(third,"legacy-A3","ordinary-A3"))
        assertEquals("accepted",ordinary(tokens[2],"B1","ordinary-B"))
        assertEquals(HttpStatusCode.SeeOther,admin("pause").status)
        assertEquals("PAUSED",db.tx{cohort.status(it).state})
        assertEquals(HttpStatusCode.Conflict,mobile(0,"worker").status)
        assertEquals(held.epoch,db.tx{c->c.queryOne("SELECT epoch FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getLong(1)}})
        assertEquals(HttpStatusCode.Forbidden,admin("prepare",current,requests[1]).status)
        assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getInt(1)}})
    }
}
