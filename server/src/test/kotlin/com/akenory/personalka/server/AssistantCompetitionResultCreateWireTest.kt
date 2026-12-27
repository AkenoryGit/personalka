package com.akenory.personalka.server

import com.akenory.personalka.data.account.*
import com.akenory.personalka.data.assistant.*
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.results.ResultRepository
import kotlinx.coroutines.flow.first
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.sync.*
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import io.ktor.client.request.*
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.server.testing.testApplication
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import kotlin.test.*

/** Real Ktor browser/mobile routes, PostgreSQL, actual Room result repository and durable worker recovery.
 * Synthetic only; native Android/Chromium full UI remains separate. */
class AssistantCompetitionResultCreateWireTest{
    @Test fun ownPreviewQueueReserveCommitReplayAckWithForeignAndBadPayloadDenials()=scenario(false)
    @Test fun expiredReservedCommandCannotBeClearedOrReplayedAsNew()=scenario(true)
    private fun scenario(expireReserved:Boolean)=testApplication{
        val db=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        var now=ClubTime.toMillis(LocalDateTime(2025,9,11,15,0))
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf("TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val tokens=db.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach(id,email,display_name,password_hash,email_confirmed_at) VALUES(?,?,?,'fixture',now())",id,email,"Fixture")
            listOf(auth.accounts.openSession(c,owner,"Fixture chosen phone"),auth.accounts.openSession(c,other,"Fixture foreign"))
        }
        val enrollment=AssistantEnrollmentRequestProof(owner,bindingEnabled=true,workerEnabled=true,cohortEnabled=true)
        val binding=assertNotNull(enrollment.binding);val cohort=assertNotNull(enrollment.cohort)
        val lease=AssistantInstallationLeaseProof(owner);val registry=OwnerProtectedCasProof(owner,lease){now}
        val stage=AssistantCompetitionResultCreateStage(owner,cohort,lease,registry,DiaryPayloadKeys.fixture(ByteArray(32){7}))
        val grants=AssistantGrants(access,{now})
        db.tx{c->assertTrue(grants.save(c,auth.accounts,0,true,true))}
        class Vault:InstallationVault{
            private var value:String?=null
            override fun hasRecord()=value!=null
            override fun read()=value
            override fun write(value:String,expected:String?):Boolean{if(this.value!=expected)return false;this.value=value;return true}
            override fun clear():Boolean{value=null;return true}
            override fun newId()=UUID.randomUUID().toString()
            override fun newSecret()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)})
            override fun fingerprint(secret:String)=MessageDigest.getInstance("SHA-256").digest(secret.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        }
        application{trener(db,auth=auth,sync=Sync{now},assistant=access,protectedCasProof=registry,assistantEnrollmentProof=enrollment,assistantCompetitionResultStage=stage)}
        val http=createClient{followRedirects=false}
        val phone=inMemoryPersonalkaDatabase()
        try{
            val device="fixture-result-device";val prefs=MemoryPrefs().apply{putString("sync.device",device)}
            val account=AccountRepository(AccountApi(http,http){"https://localhost"},MemoryTokens(tokens[0]),prefs,"Fixture",AssistantInstallationStore(Vault())){owner}
            val api=SyncApi(http){"https://localhost"}
            val ordinary=OwnerProtectedOrdinaryLedgerProof(phone,api,http,{"https://localhost"},{token,origin->account.assistantOrdinaryCredential(token,origin)}){now}
            val sync=SyncRepository(phone,api,MemoryTokens(tokens[0]),prefs,owner={"a@example.test"},
                protectedProof=ProtectedPlanLedgerProof(phone,http,canonicalClockProof=true){"https://localhost"},protectedOrdinary=ordinary){now}
            SettingsRepository(phone){now}.completeFirstRun(CoachName("Fixture","Coach"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val clientId=ClientRepository(phone){now++}.create(ClientDraft("Synthetic","Athlete"));now+=1000
            assertTrue(sync.connect());assertEquals(0,phone.syncDao().pending())
            account.refresh()
            val request=assertNotNull(assertNotNull(account.assistantEnrollment("request")).requestId)
            db.tx{c->assertTrue(enrollment.reviewed(c,request))}
            assertEquals("reported",assertNotNull(account.reportAssistantInstallation(assertNotNull(sync.assistantReadiness()))).state)
            db.tx{c->assertTrue(binding.approve(c,request,assertNotNull(binding.roster(c).snapshot)))}
            assertEquals("bound",assertNotNull(account.bindAssistantInstallation(assertNotNull(sync.assistantReadiness()))).state)
            db.tx{c->assertTrue(cohort.prepare(c,request,assertNotNull(binding.roster(c).snapshot)))}
            val epoch=assertNotNull(db.tx{cohort.status(it).epoch})
            val baseline=assertNotNull(sync.prepareProtectedBaseline(epoch))
            assertEquals(1,assertNotNull(account.assistantCohort(device,baseline)).ready)
            db.tx{c->assertTrue(cohort.activate(c,assertNotNull(cohort.status(c).snapshot)))}
            val credential=assertNotNull(account.assistantOrdinaryCredential(tokens[0],"https://localhost"))
            val root="/api/v1/assistant/competition-result-create"
            suspend fun mobile(action:String,extra:Map<String,JsonElement> = emptyMap(),token:String=tokens[0],cap:String=AssistantCompetitionResultCreateStore.CAPABILITY)=
                http.post("$root/$action"){
                    bearerAuth(token);header("X-Personalka-Installation",credential.installation);header("X-Personalka-Installation-Secret",credential.secret)
                    setBody(TextContent(JsonObject(mapOf("device_id" to JsonPrimitive(device),"epoch" to JsonPrimitive(epoch),"capability" to JsonPrimitive(cap))+extra).toString(),ContentType.Application.Json))
                }
            fun response(text:String)=Json.parseToJsonElement(text).jsonObject
            val cursor=baseline.cursor
            val emptyDigest=AssistantAccess.digest(cursor.toString()+"|").joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
            assertEquals(HttpStatusCode.Forbidden,mobile("readiness",mapOf("cursor" to JsonPrimitive(cursor),"pending" to JsonPrimitive(0),"registry_count" to JsonPrimitive(0),"registry_digest" to JsonPrimitive("bad"))).status)
            val ready=mobile("readiness",mapOf("cursor" to JsonPrimitive(cursor),"pending" to JsonPrimitive(0),"registry_count" to JsonPrimitive(0),"registry_digest" to JsonPrimitive(emptyDigest)))
            assertEquals(HttpStatusCode.OK,ready.status);assertEquals(JsonPrimitive(true),response(ready.bodyAsText())["all_ready"])
            assertEquals(HttpStatusCode.Forbidden,mobile("next",token=tokens[1]).status)
            assertEquals(HttpStatusCode.BadRequest,mobile("next",cap="protected_v1").status)
            // Synthetic owner grant; admin route separately tested. No implicit grant on readiness.
            val (key,csrf)=db.tx{c->
                assertEquals(false,c.queryOne("SELECT result_competition_create FROM assistant_grant WHERE coach_id=?",owner){it.getBoolean(1)})
                val status=grants.status(c,auth.accounts)
                assertTrue(grants.saveCompetitionResultScope(c,auth.accounts,status.revision,true,{true}))
                val rev=assertNotNull(grants.otpRevision(c,auth.accounts)).second
                val k=assertNotNull(grants.open(c,auth.accounts,"a@example.test",rev))
                k to assertNotNull(grants.csrf(c,auth.accounts,k))
            }
            val browser="/assistant/competition-result-proof";val cookie="assistant_device="+key
            fun hidden(html:String,name:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
            suspend fun preview(name:String,origin:String="https://assistant.example.test")=http.submitForm("$browser/preview",parameters{
                append("csrf",csrf);append("client_name",name);append("day","2025-09-10");append("style","BACKSTROKE");append("distance_m","50")
                append("pool_m","25");append("time_cs","3721");append("event_name","Fixture meet")
            }){header(HttpHeaders.Cookie,cookie);header("Origin",origin)}
            assertEquals(HttpStatusCode.Forbidden,http.get(browser).status)
            assertEquals(HttpStatusCode.Forbidden,preview("Synthetic Athlete","https://wrong.example.test").status)
            val p=preview("Synthetic Athlete");assertEquals(HttpStatusCode.OK,p.status)
            val html=p.bodyAsText();val command=hidden(html,"command");val secret=hidden(html,"preview")
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_result_create_intent"){it.getInt(1)}})
            suspend fun confirm(path:String="confirm")=http.submitForm("$browser/$path",parameters{append("csrf",csrf);append("command",command);append("preview",secret)}){
                header(HttpHeaders.Cookie,cookie);header("Origin","https://assistant.example.test")
            }
            assertEquals(HttpStatusCode.Conflict,confirm("status").status)
            assertEquals(HttpStatusCode.OK,confirm().status);assertEquals(HttpStatusCode.OK,confirm().status)
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_result_create_intent WHERE state='QUEUED' AND payload_cipher IS NOT NULL"){it.getInt(1)}})
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM sync_row WHERE entity='result'"){it.getInt(1)}})
            val next=response(mobile("next").bodyAsText());assertEquals(JsonPrimitive(command),next["command_id"]);assertEquals(JsonPrimitive(clientId),next["client_id"])
            val extra=mapOf("command_id" to JsonPrimitive(command))
            assertEquals(JsonPrimitive("RESERVED"),response(mobile("reserve",extra).bodyAsText())["state"])
            val basis=response(mobile("basis",extra).bodyAsText());assertEquals(JsonPrimitive(true),basis["result_absent"])
            val issue=next.getValue("issued_at").jsonPrimitive.long
            val exact=buildJsonObject{put("id",next.getValue("result_id"));put("coachId",next.getValue("local_coach_id"));put("createdAt",issue);put("updatedAt",issue);put("version",1);put("deletedAt",JsonNull)
                put("clientId",clientId);put("date","2025-09-10");put("style","BACKSTROKE");put("distanceM",50);put("poolM",25);put("timeCs",3721);put("kind","COMPETITION");put("eventName","Fixture meet");put("note",JsonNull)}
            val wrong=JsonObject(exact+("timeCs" to JsonPrimitive(999)))
            assertEquals(JsonPrimitive("CONFLICT"),response(mobile("commit",extra+("result" to wrong)).bodyAsText())["state"])
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM sync_row WHERE entity='result'"){it.getInt(1)}})
            suspend fun verifyExpiredReserved(){
                now=next.getValue("expires_at").jsonPrimitive.long+1
                assertEquals(JsonPrimitive("RESERVED"),response(mobile("next").bodyAsText())["state"])
                assertEquals(JsonPrimitive("CONFLICT"),response(mobile("reserve",extra).bodyAsText())["state"])
                assertEquals(HttpStatusCode.Forbidden,mobile("basis",extra).status)
                assertEquals(JsonPrimitive("CONFLICT"),response(mobile("commit",extra+("result" to exact)).bodyAsText())["state"])
                db.tx{c->assertTrue(grants.saveCompetitionResultScope(c,auth.accounts,grants.status(c,auth.accounts).revision,false,{false}))}
                assertEquals(JsonPrimitive("RESERVED"),response(mobile("next").bodyAsText())["state"])
                assertEquals(JsonPrimitive("CONFLICT"),response(mobile("ack",extra+mapOf("seq" to JsonPrimitive(1),"canonical_digest" to JsonPrimitive("bad"))).bodyAsText())["state"])
                assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_result_create_intent WHERE state='RESERVED' AND payload_cipher IS NOT NULL AND payload_retired_at IS NULL AND receipt IS NULL"){it.getInt(1)}})
                assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_reserved_row WHERE entity='result'"){it.getInt(1)}})
                assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE NOT acknowledged"){it.getInt(1)}})
                assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM sync_row WHERE entity='result'"){it.getInt(1)}})
                assertTrue(ResultRepository(phone){now}.results(clientId).first().isEmpty())
            }
            if(expireReserved){verifyExpiredReserved();return@testApplication}
            now+=1000
            fun sha(text:String)=MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
            val firstWorker=AssistantCompetitionResultCreateClient(phone,sync,http,{"https://localhost"},credential,::sha,{true},afterCommit={error("synthetic crash after canonical commit")})
            assertFailsWith<IllegalStateException>{firstWorker.runNext(tokens[0],device,epoch)}
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM sync_row WHERE owner=? AND entity='result'",owner){it.getInt(1)}})
            assertEquals(1,phone.syncDao().pending())
            // Lost response: retain encrypted draft and reserved evidence until verified local ACK.
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_result_create_intent WHERE state='COMMITTED' AND payload_cipher IS NOT NULL AND payload_nonce IS NOT NULL AND payload_retired_at IS NULL"){it.getInt(1)}})
            val saved=response(mobile("commit",extra+("result" to exact)).bodyAsText());assertEquals(JsonPrimitive("COMMITTED"),saved["state"])
            val replay=response(mobile("commit",extra+("result" to exact)).bodyAsText());assertEquals(saved,replay)
            val seq=saved.getValue("receipt").jsonObject.getValue("seq")
            assertEquals(JsonPrimitive("CONFLICT"),response(mobile("ack",extra+mapOf("seq" to seq,"canonical_digest" to JsonPrimitive("bad"))).bodyAsText())["state"])
            // Owner revokes new commands after commit. Same exact installation may finish durable recovery.
            db.tx{c->assertTrue(grants.saveCompetitionResultScope(c,auth.accounts,grants.status(c,auth.accounts).revision,false,{false}))}
            val recovered=AssistantCompetitionResultCreateClient(phone,sync,http,{"https://localhost"},credential,::sha,{true})
            assertEquals("ACKNOWLEDGED",assertNotNull(recovered.runNext(tokens[0],device,epoch)).state)
            val result=ResultRepository(phone){now}.results(clientId).first().single()
            assertEquals(3721,result.timeCs);assertEquals("Fixture meet",result.eventName)
            assertEquals(0,phone.syncDao().pending())
            val ack=extra+mapOf("seq" to seq,"canonical_digest" to saved.getValue("canonical_digest"))
            assertEquals(JsonPrimitive("ACKNOWLEDGED"),response(mobile("ack",ack).bodyAsText())["state"])
            assertEquals(1,db.tx{c->c.queryOne("""SELECT count(*) FROM assistant_result_create_intent WHERE state='ACKNOWLEDGED'
                AND payload_nonce IS NULL AND payload_cipher IS NULL AND payload_retired_at=acknowledged_at
                AND submitted_hash IS NOT NULL AND receipt->>'canonical_digest'=?""",saved.getValue("canonical_digest").jsonPrimitive.content){it.getInt(1)}})
            // Post-retirement replay does not have any decryptable command payload. Exact receipt only.
            val committedAfterRetirement=response(mobile("commit",extra+("result" to exact)).bodyAsText())
            assertEquals(JsonPrimitive("ACKNOWLEDGED"),committedAfterRetirement["state"])
            assertEquals(saved.getValue("receipt"),committedAfterRetirement["receipt"])
            assertNull(committedAfterRetirement["canonical"])
            assertEquals(JsonPrimitive("CONFLICT"),response(mobile("commit",extra+("result" to wrong)).bodyAsText())["state"])
            assertEquals(JsonPrimitive("CONFLICT"),response(mobile("ack",ack+("canonical_digest" to JsonPrimitive("bad"))).bodyAsText())["state"])
            assertEquals(JsonPrimitive("CONFLICT"),response(mobile("ack",ack+("seq" to JsonPrimitive(seq.jsonPrimitive.long+1))).bodyAsText())["state"])
            assertEquals(HttpStatusCode.Forbidden,mobile("ack",ack,token=tokens[1]).status)
            assertEquals(JsonPrimitive("ACKNOWLEDGED"),response(mobile("reserve",extra).bodyAsText())["state"])
            assertEquals(JsonPrimitive("IDLE"),response(mobile("next").bodyAsText())["state"])
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM owner_result_reservation_proof WHERE committed_seq IS NOT NULL"){it.getInt(1)}})
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_reserved_row WHERE entity='result'"){it.getInt(1)}})
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM sync_row WHERE owner=? AND entity='result'",other){it.getInt(1)}})
        }finally{phone.close()}
    }
}
