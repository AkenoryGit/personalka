package com.akenory.personalka.server

import com.akenory.personalka.data.account.*
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.training.TrainingDraft
import com.akenory.personalka.data.assistant.*
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.results.ResultRepository
import com.akenory.personalka.domain.competition.CompetitionDraft
import com.akenory.personalka.domain.model.SwimStyle
import kotlinx.datetime.LocalDate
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
class AssistantLinkedCompetitionResultCreateWireTest{
    @Test fun linkedPermissionExactExistingStartAndAtomicWorkerRecovery()=fixture(false)
    @Test fun mcpBatchToActualRoomAndCanonicalAck()=fixture(true)

    private fun fixture(mcp:Boolean)=testApplication{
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
        val keys=DiaryPayloadKeys.fixture(ByteArray(32){7})
        val linked=AssistantLinkedCompetitionResultCreateStage(owner,cohort,lease,registry,keys)
        val stage=AssistantCompetitionResultCreateStage(owner,cohort,lease,registry,keys,linked)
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
        val moveStage=if(mcp) AssistantTypedMoveStage(0,"","",canonicalClockProof=true,lease=lease,
            runtimePriming=true,cohort=cohort,registry=registry) else null
        application{trener(db,auth=auth,sync=Sync{now},assistant=access,protectedCasProof=registry,assistantEnrollmentProof=enrollment,assistantCompetitionResultStage=stage,assistantTypedMove=moveStage,mcpClient=if(mcp) pilotConfig else null)}
        val http=createClient{followRedirects=false}
        val phone=inMemoryPersonalkaDatabase()
        try{
            val device="fixture-result-device";val prefs=MemoryPrefs().apply{putString("sync.device",device)}
            val account=AccountRepository(AccountApi(http,http){"https://localhost"},MemoryTokens(tokens[0]),prefs,"Fixture",AssistantInstallationStore(Vault())){owner}
            val api=SyncApi(http){"https://localhost"}
            val ordinary=OwnerProtectedOrdinaryLedgerProof(phone,api,http,{"https://localhost"},{token,origin->account.assistantOrdinaryCredential(token,origin)}){now}
            val ledger=ProtectedPlanLedgerProof(phone,http,canonicalClockProof=true){"https://localhost"}
            val sync=SyncRepository(phone,api,MemoryTokens(tokens[0]),prefs,owner={"a@example.test"},
                protectedProof=ledger,protectedOrdinary=ordinary){now}
            val calendar=CalendarRepository(phone){now}
            val settings=SettingsRepository(phone){now}
            settings.completeFirstRun(CoachName("Fixture","Coach"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val clients=ClientRepository(phone){now++}
            val clientId=clients.create(ClientDraft("Synthetic","Athlete"))
            val compId=clients.competitions.create(CompetitionDraft("Fixture meet",LocalDate(2025,9,10),25))
            clients.competitions.add(compId,listOf(clientId))
            val entryId=assertNotNull(clients.competitions.row(compId).first()).participants.single().id
            clients.competitions.saveStart(entryId,null,SwimStyle.BACKSTROKE,50,4123,null,7)
            val startId=assertNotNull(clients.competitions.row(compId).first()).participants.single().starts.single().id
            val secondId=if(mcp) clients.create(ClientDraft("Second","Swimmer")) else null
            if(mcp) {
                val pt=settings.types.first().single{it.shortName=="ПТ"}.id
                val pool=settings.places.first().single{it.shortName=="ББ"}.id
                assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2025,9,12,16,0),pt,listOf(clientId),null,pool,50)))
                clients.competitions.add(compId,listOf(requireNotNull(secondId)))
                val secondEntry=clients.competitions.row(compId).first()!!.participants.single{it.clientId==secondId}
                clients.competitions.saveStart(secondEntry.id,null,SwimStyle.FREESTYLE,50,4000,null,5)
                clients.competitions.saveStart(entryId,null,SwimStyle.BUTTERFLY,50,4300,null,2)
            }
            now+=1000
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
            val root="/api/v1/assistant/linked-competition-result-create"
            suspend fun mobile(action:String,extra:Map<String,JsonElement> = emptyMap(),token:String=tokens[0],cap:String=AssistantLinkedCompetitionResultCreateStore.CAPABILITY)=
                http.post("$root/$action"){
                    bearerAuth(token);header("X-Personalka-Installation",credential.installation);header("X-Personalka-Installation-Secret",credential.secret)
                    setBody(TextContent(JsonObject(mapOf("device_id" to JsonPrimitive(device),"epoch" to JsonPrimitive(epoch),"capability" to JsonPrimitive(cap))+extra).toString(),ContentType.Application.Json))
                }
            fun response(text:String)=Json.parseToJsonElement(text).jsonObject
            fun digestText(s:String)=AssistantAccess.digest(s).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
            val cursor=baseline.cursor
            val emptyDigest=digestText(cursor.toString()+"|")
            val ready=mobile("readiness",mapOf("cursor" to JsonPrimitive(cursor),"pending" to JsonPrimitive(0),"registry_count" to JsonPrimitive(0),"registry_digest" to JsonPrimitive(emptyDigest)))
            assertEquals(HttpStatusCode.OK,ready.status);assertEquals(JsonPrimitive(true),response(ready.bodyAsText())["all_ready"])
            assertEquals(HttpStatusCode.Forbidden,mobile("next",token=tokens[1]).status)
            assertEquals(HttpStatusCode.BadRequest,mobile("next",cap="assistant_competition_result_create_v1").status)
            fun browserOpen(c:java.sql.Connection):Pair<String,String>{
                val rev=assertNotNull(grants.otpRevision(c,auth.accounts)).second
                val k=assertNotNull(grants.open(c,auth.accounts,"a@example.test",rev))
                return k to assertNotNull(grants.csrf(c,auth.accounts,k))
            }
            var browserKey=db.tx{c->assertTrue(grants.saveCompetitionResultScope(c,auth.accounts,grants.status(c,auth.accounts).revision,true,{true}));browserOpen(c)}
            val browser="/assistant/competition-result-proof"
            fun hidden(html:String,name:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
            suspend fun preview(name:String,title:String="Fixture meet",origin:String="https://assistant.example.test")=http.submitForm("$browser/preview",parameters{
                append("csrf",browserKey.second);append("client_name",name);append("day","2025-09-10");append("style","BACKSTROKE");append("distance_m","50")
                append("pool_m","25");append("time_cs","3721");append("event_name",title)
            }){header(HttpHeaders.Cookie,"assistant_device="+browserKey.first);header("Origin",origin)}
            assertEquals(HttpStatusCode.Forbidden,preview("Synthetic Athlete","Fixture meet","https://wrong.example.test").status)
            val noPermission=preview("Synthetic Athlete")
            assertEquals(HttpStatusCode.Conflict,noPermission.status)
            // Existing standalone result grant must not silently authorize linked start mutation.
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_linked_result_create_intent"){it.getInt(1)}})
            browserKey=db.tx{c->
                if(mcp)assertTrue(grants.saveWriteScopes(c,auth.accounts,grants.status(c,auth.accounts).revision,true,false){linked.ready(c)})
                assertTrue(grants.saveLinkedResultScope(c,auth.accounts,grants.status(c,auth.accounts).revision,true,{linked.ready(c)}))
                assertTrue(grants.status(c,auth.accounts).competitionResult)
                browserOpen(c)
            }
            if(mcp) {
                val chosen=AssistantMobileCredential(credential.installation,credential.secret)
                val interrupted=AssistantLinkedCompetitionResultCreateClient(phone,sync,http,{"https://localhost"},chosen,::digestText,{true},
                    afterCommit={throw IllegalStateException("mcp fixture interruption")})
                val worker=AssistantLinkedCompetitionResultCreateClient(phone,sync,http,{"https://localhost"},chosen,::digestText,{true})
                val mover=AssistantTypedMoveProofClient(phone,calendar,sync,ledger,http,{"https://localhost"},{now},
                    canonicalClockProof=true,installation=chosen,runtimePriming=true,retainBases=true)
                runMcpBatch(db,auth,access,linked,http,other,{now},tick={now+=it},
                    move={mover.runNext(tokens[0],device,epoch)?.state},
                    interrupt={interrupted.runNext(tokens[0],device,epoch)},
                    advance={worker.runNext(tokens[0],device,epoch)?.state},
                    editOffline={clients.competitions.saveStart(entryId,
                        clients.competitions.row(compId).first()!!.participants.single{it.id==entryId}.starts.single{it.place==2}.id,
                        SwimStyle.BUTTERFLY,50,4300,null,3)},
                    refresh={now+=1000;assertTrue(sync.sync());assertTrue(worker.reportReadiness(tokens[0],epoch))})
                val starts=clients.competitions.row(compId).first()!!.participants.flatMap{it.starts}
                assertEquals(3,starts.size)
                assertEquals(4123,starts.single{it.id==startId}.entryCs)
                assertEquals(7,starts.single{it.id==startId}.place)
                assertEquals(3,starts.single{it.entryCs==4300}.place)
                val firstCard=clients.results.results(clientId).first()
                val secondCard=clients.results.results(requireNotNull(secondId)).first()
                assertEquals(3801,secondCard.single().timeCs)
                assertEquals(setOf(3721,3911),firstCard.map{it.timeCs}.toSet())
                val results=firstCard+secondCard
                assertEquals(3,results.size)
                assertEquals(setOf(3721,3801,3911),results.map{it.timeCs}.toSet())
                starts.forEach { start->assertEquals(start.resultCs,results.single{it.id==start.resultId}.timeCs) }
                assertEquals(0,phone.syncDao().pending())
                return@testApplication
            }
            assertEquals(HttpStatusCode.NotFound,http.post("/mcp").status)
            val wrongTitle=preview("Synthetic Athlete","Different meet")
            assertEquals(HttpStatusCode.Conflict,wrongTitle.status);assertTrue("Fixture meet" in wrongTitle.bodyAsText())
            val p=preview("Athlete Synthetic");assertEquals(HttpStatusCode.OK,p.status)
            val html=p.bodyAsText();val command=hidden(html,"command");val secret=hidden(html,"preview")
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_linked_result_create_intent"){it.getInt(1)}})
            suspend fun confirm(path:String="confirm")=http.submitForm("$browser/$path",parameters{
                append("csrf",browserKey.second);append("command",command);append("preview",secret)
            }){header(HttpHeaders.Cookie,"assistant_device="+browserKey.first);header("Origin","https://assistant.example.test")}
            assertEquals(HttpStatusCode.Conflict,confirm("status").status)
            assertEquals(HttpStatusCode.OK,confirm().status);assertEquals(HttpStatusCode.OK,confirm().status)
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_linked_result_create_intent WHERE state='QUEUED' AND payload_cipher IS NOT NULL"){it.getInt(1)}})
            val chosen=AssistantMobileCredential(credential.installation,credential.secret)
            val worker=AssistantLinkedCompetitionResultCreateClient(phone,sync,http,{"https://localhost"},chosen,::digestText,{true},afterCommit={throw IllegalStateException("fixture interruption")})
            val snapshot=db.tx{c->c.query("SELECT entity,id,seq,data::text FROM sync_row WHERE owner=? AND entity NOT IN ('result','competition_start') ORDER BY entity,id",owner){listOf(it.getString(1),it.getString(2),it.getString(3),it.getString(4))}}
            assertFailsWith<IllegalStateException>{worker.runNext(tokens[0],device,epoch)}
            assertEquals(2,phone.syncDao().pending())
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_linked_result_create_intent WHERE state='COMMITTED'"){it.getInt(1)}})
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM sync_row WHERE owner=? AND entity='result'",owner){it.getInt(1)}})
            val resume=AssistantLinkedCompetitionResultCreateClient(phone,sync,http,{"https://localhost"},chosen,::digestText,{true})
            val done=assertNotNull(resume.runNext(tokens[0],device,epoch))
            assertEquals("ACKNOWLEDGED",done.state);assertEquals(0,phone.syncDao().pending())
            val visible=assertNotNull(clients.competitions.row(compId).first()).participants.single().starts.single()
            assertEquals(startId,visible.id);assertEquals(3721,visible.resultCs);assertEquals(4123,visible.entryCs);assertEquals(7,visible.place)
            val card=clients.results.results(clientId).first().single();assertEquals(visible.resultId,card.id);assertEquals(3721,card.timeCs)
            assertEquals(snapshot,db.tx{c->c.query("SELECT entity,id,seq,data::text FROM sync_row WHERE owner=? AND entity NOT IN ('result','competition_start') ORDER BY entity,id",owner){listOf(it.getString(1),it.getString(2),it.getString(3),it.getString(4))}})
            assertEquals(1,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_linked_result_create_intent WHERE state='ACKNOWLEDGED' AND payload_cipher IS NULL AND payload_nonce IS NULL"){it.getInt(1)}})
            assertEquals(2,db.tx{c->c.queryOne("SELECT count(*) FROM owner_protected_row_proof WHERE coach_id=? AND entity IN ('result','competition_start')",owner){it.getInt(1)}})
            assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_reserved_row WHERE coach_id=?",owner){it.getInt(1)}})
            assertEquals(HttpStatusCode.OK,confirm("status").status)
            assertEquals(HttpStatusCode.Conflict,preview("Synthetic Athlete").status)
        }finally{phone.close();db.close()}
    }
}
