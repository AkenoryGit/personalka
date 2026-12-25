package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.account.AccountApi
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.assistant.AssistantInstallationStore
import com.akenory.personalka.data.assistant.InstallationVault
import com.akenory.personalka.data.assistant.AssistantWorkerLifecycle
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import com.akenory.personalka.data.assistant.AssistantTypedMoveProofClient
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.personalkaDatabase
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.sync.*
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.sync.SyncRules
import com.akenory.personalka.domain.training.TrainingDraft
import io.ktor.client.HttpClient
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** Actual browser forms + Ktor/PostgreSQL + on-disk Room + real CalendarRepository.move + protected ordinary sync. */
class AssistantTypedMoveE2EProofTest {
    private val owner="0193a1b2-0000-7000-8000-00000000000a"
    private val epoch="fixture-assistant-move"
    private val device="0193a1b2-1111-7000-8000-00000000001a"
    private val origin="https://assistant.example.test"
    private val root="/assistant/move-write-proof"
    private class Time(var n:Long)
    private class FixtureVault:InstallationVault{
        private var value:String?=null
        override fun hasRecord()=value!=null
        override fun read()=value
        override fun write(value:String,expected:String?):Boolean{if(this.value!=expected)return false;this.value=value;return true}
        override fun clear():Boolean{value=null;return true}
        override fun newId()=UUID.randomUUID().toString()
        override fun newSecret()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)})
        override fun fingerprint(secret:String)=MessageDigest.getInstance("SHA-256").digest(secret.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
    }
    private data class Preview(val id:String,val secret:String)
    private inner class Fixture(
        val database:Database,val client:HttpClient,val token:String,val cookie:String,val csrf:String,val grants:AssistantGrants,
        val prefs:MemoryPrefs,val file:File,val time:Time,val training:String,var db:PersonalkaDatabase,val canonicalClock:Boolean=false,val lease:AssistantInstallationLeaseProof?=null,val credential:AssistantInstallationLeaseProof.Credential?=null,val coachSession:Pair<Coach,Long>,
    ){
        var runtimeAccount:AccountRepository?=null
        var runtimeStage:AssistantEnrollmentRequestProof?=null
        fun lifecycle()=AssistantWorkerLifecycle(requireNotNull(runtimeAccount),db,calendar,sync,ledger,ProtectedDiaryLedgerProof(db,true),client){time.n+deviceOffset}
        var deviceOffset=0L
        var calendar=CalendarRepository(db){time.n+deviceOffset}
        var ledger=ProtectedPlanLedgerProof(db,client,canonicalClockProof=canonicalClock){"http://localhost"}
        var sync=SyncRepository(db,SyncApi(client){"http://localhost"},MemoryTokens(token),prefs,owner={"a@example.test"},protectedProof=ledger){time.n+deviceOffset}
        fun reopen(){
            db.close();db=personalkaDatabase(file.absolutePath)
            calendar=CalendarRepository(db){time.n+deviceOffset}
            ledger=ProtectedPlanLedgerProof(db,client,canonicalClockProof=canonicalClock){"http://localhost"}
            sync=SyncRepository(db,SyncApi(client){"http://localhost"},MemoryTokens(token),prefs,owner={"a@example.test"},protectedProof=ledger){time.n+deviceOffset}
        }
        fun worker(before:suspend ()->Unit={},after:suspend ()->Unit={},credential:AssistantInstallationLeaseProof.Credential?=this.credential)=
            AssistantTypedMoveProofClient(db,calendar,sync,ledger,client,{"http://localhost"},{time.n+deviceOffset},before,after,canonicalClockProof=canonicalClock,installation=credential?.let{AssistantMobileCredential(it.installation,it.secret)})
        suspend fun preview(target:String="2026-12-26T17:00"):Preview{
            val response=client.submitForm("$root/preview",parameters{append("csrf",csrf);append("training",training);append("new_start",target)}){
                header(HttpHeaders.Cookie,cookie);header("Origin",origin)
            }
            assertEquals(HttpStatusCode.OK,response.status)
            val html=response.bodyAsText()
            assertTrue("Подтвердите перенос" in html)
            assertTrue("Было:" in html&&"Стало:" in html)
            fun hidden(name:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
            return Preview(hidden("command"),hidden("preview"))
        }
        suspend fun confirm(p:Preview,src:String=origin):HttpResponse=client.submitForm("$root/confirm",parameters{
            append("csrf",csrf);append("command",p.id);append("preview",p.secret)
        }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
        suspend fun canonical():Pair<Long,JsonObject> = database.tx{c->assertNotNull(c.queryOne(
            "SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='training' AND id=?",owner,training){it.getLong(1) to Json.parseToJsonElement(it.getString(2)).jsonObject})}
        suspend fun state(id:String):String?=database.tx{it.queryOne("SELECT state FROM assistant_move_write_intent WHERE coach_id=? AND command_id=?",owner,id){r->r.getString(1)}}
        suspend fun reserved():Int=database.tx{it.queryOne("SELECT count(*) FROM owner_sync_reserved_row WHERE coach_id=?",owner){r->r.getInt(1)}?:-1}
    }
    private fun withFixture(canonicalClock:Boolean=false,leaseMode:Boolean=false,runtime:Boolean=false,block:suspend ApplicationTestBuilder.(Fixture)->Unit)=testApplication {
        val database=Database.connect(TestDb.fresh())
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val auth=Auth(NoMailer,setOf("a@example.test"))
        val time=Time(ClubTime.toMillis(LocalDateTime(2026,12,26,15,40)))
        val token=database.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",owner,"a@example.test","Fixture")
            auth.accounts.openSession(c,owner,"Fixture chosen phone")
        }
        val coachSession=database.tx{assertNotNull(auth.accounts.session(it,token))};val session=coachSession.second
        val runtimeStage=if(runtime)AssistantEnrollmentRequestProof(owner,bindingEnabled=true,workerEnabled=true)else null
        val lease=if(leaseMode||runtime)AssistantInstallationLeaseProof(owner,reviewRequired=true)else null
        val credential=if(lease==null||runtime)null else database.tx{c->
            c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id,reviewed_at) VALUES (?,?,now())",owner,session)
            assertNotNull(lease.enroll(c,coachSession.first,session,true))
        }
        val grants=AssistantGrants(access,{time.n})
        val (cookie,csrf)=database.tx{c->
            assertTrue(grants.save(c,auth.accounts,0,true,true))
            c.update("UPDATE assistant_grant SET schedule_move_write=true,revision=revision+1 WHERE coach_id=?",owner)
            val k=assertNotNull(grants.open(c,auth.accounts,"a@example.test",2))
            "assistant_device="+k to assertNotNull(grants.csrf(c,auth.accounts,k))
        }
        val client=createClient{
            followRedirects=false
            defaultRequest{
                header("X-Personalka-Proof-Device",device);header("X-Personalka-Proof-Capability","single_executor_proof_v1");header("X-Personalka-Proof-Epoch",epoch)
            }
        }
        application{trener(database,auth=auth,sync=Sync{time.n},assistant=access,
            syncFenceProof=OwnerSyncFenceProof(owner,mapOf(session to device),ordinarySession=session){time.n},
            assistantTypedMove=AssistantTypedMoveStage(session,device,epoch,canonicalClockProof=canonicalClock,lease=lease,runtimePriming=runtime),
            assistantEnrollmentProof=runtimeStage)}
        val file=File.createTempFile("personalka-typed-move",".db");file.delete()
        val db=personalkaDatabase(file.absolutePath)
        var fixture:Fixture?=null
        try{
            val settings=SettingsRepository(db){time.n}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val calendar=CalendarRepository(db){time.n}
            val kid=ClientRepository(db){time.n++}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            time.n+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            val prefs=MemoryPrefs().apply{putString("sync.device",device)}
            val f=Fixture(database,client,token,cookie,csrf,grants,prefs,file,time,id,db,canonicalClock,lease,credential,coachSession);fixture=f
            time.n+=1000;assertTrue(f.sync.connect());assertEquals(0,db.syncDao().pending())
            val base=f.canonical()
            if(runtime){
                val account=AccountRepository(AccountApi(client,client){"https://localhost"},MemoryTokens(token),prefs,"Fixture chosen phone",
                    AssistantInstallationStore(FixtureVault())){owner}
                account.refresh();assertTrue(account.account.value?.admin==true,"runtime ordinary profile refreshed")
                val requested=assertNotNull(account.assistantEnrollment("request"),"runtime enrollment request")
                val request=assertNotNull(requested.requestId)
                val stage=assertNotNull(runtimeStage)
                // Owner review/approval service already exercised through actual admin POST in the V22 lifecycle test.
                database.tx{c->assertTrue(stage.reviewed(c,request))}
                val snapshot=assertNotNull(f.sync.assistantReadiness(),"runtime clean sync snapshot")
                assertEquals("reported",assertNotNull(account.reportAssistantInstallation(snapshot),"runtime secure report").state)
                database.tx{c->val binding=assertNotNull(stage.binding);assertTrue(binding.approve(c,request,assertNotNull(binding.roster(c).snapshot)))}
                assertEquals("bound",assertNotNull(account.bindAssistantInstallation(snapshot),"runtime secure bind").state)
                assertNull(account.assistantWorkerPermit(device)) // binding alone never authorizes execution
                f.runtimeAccount=account;f.runtimeStage=stage
            }else assertTrue(f.ledger.enable(id,base.first,epoch,base.second))
            database.tx{it.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)}
            block(f)
        }finally{
            (fixture?.db?:db).close()
            listOf("","-wal","-shm","-journal").forEach{File(file.absolutePath+it).delete()}
        }
    }

    @Test fun browserConfirmRealDomainMoveLostResponseRestartAndReceipt()=withFixture{f->
        val local=assertNotNull(f.db.trainingDao().training(f.training));val people=f.db.trainingDao().participationsOf(f.training)
        val before=f.canonical();val p=f.preview()
        assertEquals(HttpStatusCode.Forbidden,f.confirm(p,"https://wrong.example.test").status)
        assertNull(f.state(p.id));assertEquals(before,f.canonical())
        val first=f.confirm(p);assertEquals(HttpStatusCode.OK,first.status);assertTrue("Ожидает телефон" in first.bodyAsText())
        assertEquals(HttpStatusCode.OK,f.confirm(p).status);assertEquals("QUEUED",f.state(p.id));assertEquals(0,f.reserved())
        assertEquals(before,f.canonical());assertEquals(local,f.db.trainingDao().training(f.training))
        f.time.n+=1000
        assertFailsWith<IllegalStateException>{f.worker(after={error("synthetic lost response")}).runNext(f.token,device,epoch)}
        assertEquals("COMMITTED",f.state(p.id));assertEquals(1,f.reserved())
        val committed=f.canonical()
        assertTrue(committed.first>before.first);assertEquals("2026-12-26T17:00",committed.second["start"]!!.jsonPrimitive.content)
        assertEquals(1,f.db.syncDao().pending())
        val moved=assertNotNull(f.db.trainingDao().training(f.training))
        assertEquals(LocalDateTime(2026,12,26,17,0),moved.start)
        assertEquals(local,moved.copy(start=local.start,sync=local.sync));assertEquals(people,f.db.trainingDao().participationsOf(f.training))
        assertTrue("ожидает подтверждение телефона" in f.confirm(p).bodyAsText())
        f.reopen()
        val done=assertNotNull(f.worker().runNext(f.token,device,epoch))
        assertEquals(p.id,done.commandId);assertEquals("ACKNOWLEDGED",done.state)
        assertEquals("ACKNOWLEDGED",f.state(p.id));assertEquals(0,f.reserved());assertEquals(0,f.db.syncDao().pending())
        assertEquals(committed,f.canonical());assertEquals(moved,f.db.trainingDao().training(f.training))
        assertTrue("Сохранено и подтверждено телефоном" in f.confirm(p).bodyAsText())
        assertNull(f.worker().runNext(f.token,device,epoch));assertEquals(committed,f.canonical())
    }

    @Test fun offlinePendingRefusesBeforeReservationAndDoesNotChangeLocalDesired()=withFixture{f->
        val before=f.canonical();val p=f.preview();assertEquals(HttpStatusCode.OK,f.confirm(p).status)
        f.time.n+=1000
        f.calendar.diaries.savePlan(f.training,"Unsynced local plan")
        val local=assertNotNull(f.db.trainingDao().training(f.training));val out=f.db.syncDao().next(2).single()
        val result=assertNotNull(f.worker().runNext(f.token,device,epoch))
        assertEquals("CONFLICT",result.state);assertEquals("CONFLICT",f.state(p.id));assertEquals(0,f.reserved())
        assertEquals(before,f.canonical());assertEquals(local,f.db.trainingDao().training(f.training));assertEquals(out,f.db.syncDao().next(2).single())
    }

    @Test fun revokeAfterLocalDomainBeforeServerCommitPreservesPendingAndReservation()=withFixture{f->
        val before=f.canonical();val p=f.preview();assertEquals(HttpStatusCode.OK,f.confirm(p).status)
        f.time.n+=1000
        val result=assertNotNull(f.worker(before={f.database.tx{assertTrue(f.grants.revoke(it,3))}}).runNext(f.token,device,epoch))
        assertEquals("REVOKED",result.state);assertEquals("REVOKED",f.state(p.id));assertEquals(1,f.reserved())
        assertEquals(before,f.canonical())
        assertEquals(LocalDateTime(2026,12,26,17,0),f.db.trainingDao().training(f.training)?.start)
        assertEquals(f.training,f.db.syncDao().next(2).single().rowId);assertEquals("CONFLICT",f.ledger.state(f.training))
        assertFalse(f.sync.sync());assertEquals(before,f.canonical())
        assertEquals(1,f.reserved())
    }

    @Test fun canonicalClockMoveWithSkewAndLostReceipt()=withFixture(canonicalClock=true,leaseMode=true){f->
        val p=f.preview();assertEquals(HttpStatusCode.OK,f.confirm(p).status)
        f.deviceOffset=86_400_000
        assertFailsWith<com.akenory.personalka.data.account.AccountException>{f.worker(credential=null).runNext(f.token,device,epoch)}
        assertEquals("QUEUED",f.state(p.id));assertEquals(0,f.reserved());assertEquals(0,f.db.syncDao().pending())
        assertFailsWith<IllegalStateException>{f.worker(before={f.time.n+=5_000},after={error("lost canonical reply")}).runNext(f.token,device,epoch)}
        assertEquals("COMMITTED",f.state(p.id));assertEquals(1,f.reserved());assertEquals(1,f.db.syncDao().pending())
        assertEquals(1,f.database.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getInt(1)}})
        val canonical=f.canonical()
        val rawStamp=f.database.tx{c->c.queryOne("SELECT submitted_updated_at,canonical_updated_at FROM assistant_move_write_intent WHERE coach_id=? AND command_id=?",owner,p.id){it.getLong(1) to it.getLong(2)}}!!
        assertNotEquals(rawStamp.first,rawStamp.second);assertEquals(rawStamp.second,canonical.second["updatedAt"]!!.jsonPrimitive.long)
        f.reopen()
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker().runNext(f.token,device,epoch)).state)
        assertEquals(canonical,f.canonical());assertEquals(0,f.reserved());assertEquals(0,f.db.syncDao().pending())
        assertEquals(rawStamp.second,f.db.trainingDao().training(f.training)!!.sync.updatedAt)
        assertEquals(1,f.database.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND acknowledged",owner){it.getInt(1)}})
        assertTrue("Сохранено и подтверждено телефоном" in f.confirm(p).bodyAsText())
    }

    @Test fun revokedInstallationCannotCommitAndUncertainLeaseCannotTransfer()=withFixture(canonicalClock=true,leaseMode=true){f->
        val p=f.preview();assertEquals(HttpStatusCode.OK,f.confirm(p).status);val before=f.canonical()
        assertFailsWith<com.akenory.personalka.data.account.AccountException>{
            f.worker(before={f.database.tx{c->assertTrue(requireNotNull(f.lease).revoke(c,f.coachSession.first,f.coachSession.second,requireNotNull(f.credential)))}}).runNext(f.token,device,epoch)
        }
        assertEquals(before,f.canonical());assertEquals("RESERVED",f.state(p.id));assertEquals(1,f.reserved())
        assertEquals(1,f.db.syncDao().pending())
        assertEquals(1,f.database.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getInt(1)}})
    }

    @Test fun typedWriteProofAbsentByDefault()=testApplication{
        val db=Database.connect(TestDb.fresh());application{trener(db)}
        assertEquals(HttpStatusCode.NotFound,client.get(root).status)
        assertEquals(HttpStatusCode.NotFound,client.post("/api/v1/assistant/move-write-proof/poll").status)
    }
    @Test fun boundVaultRuntimePrimesReservedMoveAndRestartsWithoutDirectCredential()=withFixture(canonicalClock=true,runtime=true){f->
        val p=f.preview();assertEquals(HttpStatusCode.OK,f.confirm(p).status)
        f.deviceOffset=-24*60*60*1000L
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,f.lifecycle().runOnce())
        assertEquals("ACKNOWLEDGED",f.state(p.id));assertEquals(0,f.reserved());assertEquals(0,f.db.syncDao().pending())
        assertEquals("2026-12-26T17:00",f.canonical().second["start"]!!.jsonPrimitive.content)
        f.reopen()
        assertEquals(AssistantWorkerLifecycle.State.IDLE,f.lifecycle().runOnce())
        assertEquals(0,f.db.syncDao().pending())
        val account=assertNotNull(f.runtimeAccount)
        val second=f.database.tx{c->Auth(NoMailer,setOf("a@example.test")).accounts.openSession(c,owner,"Fixture second live device")}
        assertEquals(AssistantWorkerLifecycle.State.DENIED,f.lifecycle().runOnce())
        assertNotNull(f.database.tx{c->Auth(NoMailer,setOf("a@example.test")).accounts.session(c,second)})
        val current=assertNotNull(account.assistantEnrollment())
        f.database.tx{c->assertTrue(assertNotNull(f.runtimeStage?.binding).revoke(c,assertNotNull(current.requestId)))}
        assertEquals(AssistantWorkerLifecycle.State.DENIED,f.lifecycle().runOnce())
        assertEquals("ACKNOWLEDGED",f.state(p.id));assertEquals(0,f.reserved())
    }

}
