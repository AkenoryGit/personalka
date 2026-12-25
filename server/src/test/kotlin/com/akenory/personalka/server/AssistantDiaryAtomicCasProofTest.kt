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
import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.assistant.AssistantDiaryWireProofClient
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.personalkaDatabase
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.sync.*
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.sync.SyncRules
import com.akenory.personalka.domain.training.TrainingDraft
import io.ktor.client.HttpClient
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** Actual Ktor/PostgreSQL and Room multi-row diary mutation; fixture seeds already approved synthetic command. No browser/real grant. */
class AssistantDiaryAtomicCasProofTest{
    private val owner="0193a1b2-0000-7000-8000-00000000000a"
    private val epoch="fixture-diary-epoch"
    private val device="0193a1b2-1111-7000-8000-00000000001a"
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

    private inner class Fixture(
        val database:Database,val client:HttpClient,val token:String,val prefs:MemoryPrefs,val file:File,val time:Time,
        val r:AssistantDiaryRequest,val grants:AssistantGrants,var db:PersonalkaDatabase,val canonicalClock:Boolean=false,val credential:AssistantInstallationLeaseProof.Credential?=null,
    ){
        var runtimeAccount:AccountRepository?=null
        fun lifecycle()=AssistantWorkerLifecycle(requireNotNull(runtimeAccount),db,calendar,sync,ordinary,ledger,client){time.n+deviceOffset}
        var deviceOffset=0L
        var calendar=CalendarRepository(db){time.n+deviceOffset}
        var ordinary=ProtectedPlanLedgerProof(db,client){"http://localhost"}
        var ledger=ProtectedDiaryLedgerProof(db,canonicalClockProof=canonicalClock)
        var sync=SyncRepository(db,SyncApi(client){"http://localhost"},MemoryTokens(token),prefs,owner={"a@example.test"},protectedProof=ordinary){time.n+deviceOffset}
        val refs=r.dependencyRefs()
        fun worker(before:suspend ()->Unit={},after:suspend ()->Unit={})=
            AssistantDiaryWireProofClient(db,calendar,sync,ledger,client,{"http://localhost"},{time.n+deviceOffset},before,after,canonicalClockProof=canonicalClock,installation=credential?.let{AssistantMobileCredential(it.installation,it.secret)})
        fun reopen(){
            db.close();db=personalkaDatabase(file.absolutePath)
            calendar=CalendarRepository(db){time.n+deviceOffset};ordinary=ProtectedPlanLedgerProof(db,client){"http://localhost"};ledger=ProtectedDiaryLedgerProof(db,canonicalClockProof=canonicalClock)
            sync=SyncRepository(db,SyncApi(client){"http://localhost"},MemoryTokens(token),prefs,owner={"a@example.test"},protectedProof=ordinary){time.n+deviceOffset}
        }
        suspend fun canonical():Map<DiaryRowRef,Pair<Long,JsonObject>> = database.tx{c->refs.associateWith{ref->
            assertNotNull(c.queryOne("SELECT seq,data::text FROM sync_row WHERE owner=? AND entity=? AND id=?",owner,ref.entity,ref.id){
                it.getLong(1) to Json.parseToJsonElement(it.getString(2)).jsonObject
            })
        }}
        suspend fun state():String?=database.tx{it.queryOne("SELECT state FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?",owner,r.commandId){rs->rs.getString(1)}}
        suspend fun reserved():Int=database.tx{it.queryOne("SELECT count(*) FROM owner_sync_reserved_row WHERE coach_id=?",owner){rs->rs.getInt(1)}?:-1}
        suspend fun localFields()=listOf(db.trainingDao().training(r.trainingId)?.fact,db.trainingDao().participationsOf(r.trainingId).single().behavior,
            when(val target=r.target){is DiaryNextTarget.Training->db.trainingDao().training(target.id)?.plan;is DiaryNextTarget.Client->db.clientDao().client(target.id)?.pendingPlan;null->null})
        suspend fun pendingRefs()=db.syncDao().next(10).map{DiaryRowRef(it.entity,it.rowId)}.toSet()
    }

    private fun withFixture(canonicalClock:Boolean=false,mode:String="full",leaseMode:Boolean=false,runtime:Boolean=false,block:suspend ApplicationTestBuilder.(Fixture)->Unit)=testApplication{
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
        database.tx{c->assertTrue(grants.save(c,auth.accounts,0,true,true));c.update(
            "UPDATE assistant_grant SET diary_read=true,diary_create=true,revision=revision+1 WHERE coach_id=?",owner)}
        val stage=AssistantDiaryWireStage(session,device,epoch,canonicalClockProof=canonicalClock,lease=lease,runtimePriming=runtime)
        val client=createClient{
            followRedirects=false
            defaultRequest{
                header("X-Personalka-Proof-Device",device);header("X-Personalka-Proof-Capability","single_executor_proof_v1");header("X-Personalka-Proof-Epoch",epoch)
            }
        }
        application{trener(database,auth=auth,sync=Sync{time.n},assistant=access,syncFenceProof=OwnerSyncFenceProof(owner,mapOf(session to device),ordinarySession=session){time.n},
            assistantDiaryWire=stage,assistantEnrollmentProof=runtimeStage)}
        val file=File.createTempFile("personalka-diary-wire",".db");file.delete()
        val db=personalkaDatabase(file.absolutePath);var f:Fixture?=null
        try{
            val settings=SettingsRepository(db){time.n}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val calendar=CalendarRepository(db){time.n};calendar.reminders.saveDiary(true)
            val kid=ClientRepository(db){time.n++}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            fun rev(f:com.akenory.personalka.data.db.SyncFields)=DiaryRevision(f.version,f.updatedAt)
            val id=assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,13,0),pt,listOf(kid),null,place,50,null,"Original plan"))).createdId)
            val nextId=if(mode=="client_plan")null else assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,27,13,0),pt,listOf(kid),null,place,50))).createdId)
            time.n+=1000;calendar.cards.closeEnded();time.n+=1000
            if(mode in setOf("fact_only","client_plan")){calendar.diaries.saveBehavior(id,kid,"Existing behavior");time.n+=1000}
            val t=assertNotNull(db.trainingDao().training(id));val p=db.trainingDao().participationsOf(id).single();val n=nextId?.let{assertNotNull(db.trainingDao().training(it))}
            val target=when(mode){
                "fact_only","fact_behavior"->null
                "client_plan"->assertNotNull(db.clientDao().client(kid)).let{DiaryNextTarget.Client(kid,rev(it.sync))}
                else->requireNotNull(n).let{DiaryNextTarget.Training(it.id,rev(it.sync),it.start)}
            }
            val req=AssistantDiaryRequest("fixture_diary_wire_command",t.sync.coachId,id,kid,p.id,rev(t.sync),rev(p.sync),t.start,
                "Synthetic fact",if(mode in setOf("fact_only","client_plan"))null else "Synthetic behavior",if(target==null)null else "Synthetic next plan",target,time.n,time.n+300_000)
            val prefs=MemoryPrefs().apply{putString("sync.device",device)}
            val fixture=Fixture(database,client,token,prefs,file,time,req,grants,db,canonicalClock,credential);f=fixture
            assertTrue(fixture.sync.connect());assertEquals(0,db.syncDao().pending())
            // Exact canonical rows from actual ordinary sync; no fabricated local base.
            val api=SyncApi(client){"http://localhost"}
            val rows=api.pull(token,SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
            val bases=fixture.refs.map{ref->
                val row=rows.single{it["entity"]==JsonPrimitive(ref.entity)&&it["id"]==JsonPrimitive(ref.id)}
                DiaryCanonicalBase(ref,row["seq"]!!.jsonPrimitive.long,row["data"]!!.jsonObject)
            }
            if(runtime){
                val account=AccountRepository(AccountApi(client,client){"https://localhost"},MemoryTokens(token),prefs,"Fixture chosen phone",
                    AssistantInstallationStore(FixtureVault())){owner}
                account.refresh();assertTrue(account.account.value?.admin==true,"runtime ordinary profile refreshed")
                val requested=assertNotNull(account.assistantEnrollment("request"),"runtime enrollment request");val request=assertNotNull(requested.requestId)
                val bindingStage=assertNotNull(runtimeStage)
                database.tx{c->assertTrue(bindingStage.reviewed(c,request))}
                val snapshot=assertNotNull(fixture.sync.assistantReadiness(),"runtime clean sync snapshot")
                assertEquals("reported",assertNotNull(account.reportAssistantInstallation(snapshot),"runtime secure report").state)
                database.tx{c->val binding=assertNotNull(bindingStage.binding);assertTrue(binding.approve(c,request,assertNotNull(binding.roster(c).snapshot)))}
                assertEquals("bound",assertNotNull(account.bindAssistantInstallation(snapshot),"runtime secure bind").state)
                assertNull(account.assistantWorkerPermit(device));fixture.runtimeAccount=account
            }else assertTrue(fixture.ledger.enable(epoch,bases))
            val store=DiaryWireStore(access,auth,stage){time.n}
            database.tx{c->
                c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)
                assertTrue(store.seed(c,req,bases.associate{it.ref to it.seq}))
            }
            block(fixture)
        }finally{
            (f?.db?:db).close()
            listOf("","-wal","-shm","-journal").forEach{File(file.absolutePath+it).delete()}
        }
    }

    @Test fun trueThreeRowCommitLostReplyFileRestartAndExactAcknowledgement()=withFixture{f->
        val before=f.canonical();assertEquals(listOf(null,null,null),f.localFields());assertEquals("QUEUED",f.state())
        f.time.n+=1000
        assertFailsWith<IllegalStateException>{f.worker(after={error("synthetic lost reply")}).runNext(f.token,device,epoch)}
        assertEquals("COMMITTED",f.state());assertEquals(3,f.reserved());assertEquals(f.refs.toSet(),f.pendingRefs())
        val committed=f.canonical()
        assertTrue(f.refs.all{committed.getValue(it).first>before.getValue(it).first})
        assertEquals("Synthetic fact",committed.getValue(f.refs[0]).second["fact"]!!.jsonPrimitive.content)
        assertEquals("Synthetic behavior",committed.getValue(f.refs[1]).second["behavior"]!!.jsonPrimitive.content)
        assertEquals("Synthetic next plan",committed.getValue(f.refs[2]).second["plan"]!!.jsonPrimitive.content)
        assertEquals(f.r.trainingId,committed.getValue(f.refs[2]).second["planCarriedFromId"]!!.jsonPrimitive.content)
        assertEquals("Original plan",committed.getValue(f.refs[0]).second["plan"]!!.jsonPrimitive.content)
        assertEquals(listOf("Synthetic fact","Synthetic behavior","Synthetic next plan"),f.localFields())
        f.reopen()
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker().runNext(f.token,device,epoch)).state)
        assertEquals("ACKNOWLEDGED",f.state());assertTrue(f.database.tx{c->c.queryOne("SELECT payload_cipher IS NULL AND payload_retired_at>0 FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?",owner,f.r.commandId){it.getBoolean(1)}}==true);assertEquals(0,f.reserved());assertEquals(emptySet(),f.pendingRefs())
        assertEquals(committed,f.canonical());assertEquals(listOf("Synthetic fact","Synthetic behavior","Synthetic next plan"),f.localFields())
        assertNull(f.worker().runNext(f.token,device,epoch));assertEquals(committed,f.canonical())
    }

    @Test fun midBatchSqlFailureRollsBackAllServerRowsAndPreservesLocalBundle()=withFixture{f->
        val before=f.canonical()
        // Inject deterministic failure after first SQL update; transaction must roll back earlier fact too.
        f.database.tx{c->
            c.createStatement().use{st->
                st.execute("""CREATE FUNCTION diary_fixture_fail() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN
                    IF NEW.entity='participation' THEN RAISE EXCEPTION 'synthetic forced failure'; END IF; RETURN NEW; END $$""")
                st.execute("CREATE TRIGGER diary_fixture_fail BEFORE UPDATE ON sync_row FOR EACH ROW EXECUTE FUNCTION diary_fixture_fail()")
            }
        }
        f.time.n+=1000
        assertFailsWith<AccountException>{f.worker().runNext(f.token,device,epoch)}
        assertEquals(before,f.canonical());assertEquals("RESERVED",f.state());assertEquals(3,f.reserved())
        assertEquals(f.refs.toSet(),f.pendingRefs());assertEquals(listOf("Synthetic fact","Synthetic behavior","Synthetic next plan"),f.localFields())
        // Remove synthetic failure and replay same persisted command, not a second local apply.
        f.database.tx{c->c.createStatement().use{it.execute("DROP TRIGGER diary_fixture_fail ON sync_row")}}
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker().runNext(f.token,device,epoch)).state)
        assertEquals(0,f.reserved());assertEquals(emptySet(),f.pendingRefs())
    }

    @Test fun revokeBeforeAtomicCommitLeavesAllServerRowsAndLocalDesiredIntact()=withFixture{f->
        val before=f.canonical();f.time.n+=1000
        val result=assertNotNull(f.worker(before={f.database.tx{assertTrue(f.grants.revoke(it,2))}}).runNext(f.token,device,epoch))
        assertEquals("REVOKED",result.state);assertEquals("REVOKED",f.state());assertEquals(3,f.reserved())
        assertEquals(before,f.canonical());assertEquals(f.refs.toSet(),f.pendingRefs())
        assertEquals(listOf("Synthetic fact","Synthetic behavior","Synthetic next plan"),f.localFields())
    }

    @Test fun newerOneLocalRowAfterCommitKeepsAllThreePendingAndReservations()=withFixture{f->
        f.time.n+=1000
        val result=assertNotNull(f.worker(after={f.calendar.diaries.saveFact(f.r.trainingId,"Newer local fact")}).runNext(f.token,device,epoch))
        assertEquals("PROTECTED_PENDING",result.state);assertEquals("COMMITTED",f.state());assertEquals(3,f.reserved())
        assertEquals(f.refs.toSet(),f.pendingRefs());assertEquals("Newer local fact",f.localFields()[0])
        assertEquals("Synthetic fact",f.canonical().getValue(f.refs[0]).second["fact"]!!.jsonPrimitive.content)
    }

    @Test fun canonicalClockDiaryWithSkewAndLostReceipt()=withFixture(canonicalClock=true,leaseMode=true){f->
        f.deviceOffset=-86_400_000
        assertFailsWith<IllegalStateException>{f.worker(before={f.time.n+=5_000},after={error("lost canonical diary reply")}).runNext(f.token,device,epoch)}
        assertEquals("COMMITTED",f.state());assertEquals(3,f.reserved());assertEquals(f.refs.toSet(),f.pendingRefs())
        assertEquals(1,f.database.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getInt(1)}})
        val committed=f.canonical()
        val stamps=f.database.tx{c->c.queryOne("SELECT submitted_stamps::text,receipt::text FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?",owner,f.r.commandId){Json.parseToJsonElement(it.getString(1)).jsonArray to Json.parseToJsonElement(it.getString(2)).jsonArray}}!!
        assertTrue(stamps.first.zip(stamps.second).all{(submitted,canonical)->submitted.jsonObject["updated_at"]!=canonical.jsonObject["updated_at"]})
        f.reopen()
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker().runNext(f.token,device,epoch)).state)
        assertEquals(committed,f.canonical());assertEquals(0,f.reserved());assertEquals(emptySet(),f.pendingRefs())
        val localStamps=listOf(f.db.trainingDao().training(f.r.trainingId)!!.sync.updatedAt,f.db.trainingDao().participationsOf(f.r.trainingId).single().sync.updatedAt,
            f.db.trainingDao().training(requireNotNull(f.r.target).id)!!.sync.updatedAt)
        assertEquals(committed.values.map{it.second["updatedAt"]!!.jsonPrimitive.long},localStamps)
        assertEquals(1,f.database.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND acknowledged",owner){it.getInt(1)}})
        assertEquals(listOf("Synthetic fact","Synthetic behavior","Synthetic next plan"),f.localFields())
    }

    @Test fun factOnlyPreservesExistingBehaviorAndDoesNotMutateUnspecifiedPlan()=withFixture(canonicalClock=true,mode="fact_only"){f->
        val before=f.canonical();assertEquals(listOf(null,"Existing behavior",null),f.localFields())
        val unrelatedBefore=f.database.tx{c->c.query("SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='training' AND id<>?",owner,f.r.trainingId){it.getLong(1) to it.getString(2)}}
        f.time.n+=1000
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker(before={f.time.n+=1000}).runNext(f.token,device,epoch)).state)
        assertEquals(listOf("Synthetic fact","Existing behavior",null),f.localFields())
        val after=f.canonical()
        assertTrue(after.getValue(f.refs[0]).first>before.getValue(f.refs[0]).first)
        assertEquals(before.getValue(f.refs[1]),after.getValue(f.refs[1]))
        assertEquals(unrelatedBefore,f.database.tx{c->c.query("SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='training' AND id<>?",owner,f.r.trainingId){it.getLong(1) to it.getString(2)}})
        assertEquals(0,f.reserved());assertEquals(emptySet(),f.pendingRefs())
    }

    @Test fun factBehaviorOnlyChangesTwoRowsWithoutInventedPlan()=withFixture(canonicalClock=true,mode="fact_behavior"){f->
        val before=f.canonical();f.time.n+=1000
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker().runNext(f.token,device,epoch)).state)
        assertEquals(listOf("Synthetic fact","Synthetic behavior",null),f.localFields())
        val after=f.canonical();assertTrue(f.refs.all{after.getValue(it).first>before.getValue(it).first})
        assertEquals(0,f.reserved());assertEquals(emptySet(),f.pendingRefs())
    }

    @Test fun noNextLessonSavesPendingPlanOnClientAndPreservesOmittedBehaviorAcrossLostReply()=withFixture(canonicalClock=true,mode="client_plan"){f->
        val before=f.canonical();assertEquals(listOf(null,"Existing behavior",null),f.localFields())
        f.time.n+=1000
        assertFailsWith<IllegalStateException>{f.worker(before={f.time.n+=1_000},after={error("lost optional plan receipt")}).runNext(f.token,device,epoch)}
        assertEquals("COMMITTED",f.state());assertEquals(3,f.reserved());assertEquals(f.r.writeRefs().toSet(),f.pendingRefs())
        val committed=f.canonical()
        assertEquals(before.getValue(f.refs[1]),committed.getValue(f.refs[1]))
        assertEquals("Synthetic next plan",committed.getValue(f.refs[2]).second["pendingPlan"]!!.jsonPrimitive.content)
        assertEquals(listOf("Synthetic fact","Existing behavior","Synthetic next plan"),f.localFields())
        f.reopen()
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker().runNext(f.token,device,epoch)).state)
        assertEquals(committed,f.canonical());assertEquals(0,f.reserved());assertEquals(emptySet(),f.pendingRefs())
        assertEquals(listOf("Synthetic fact","Existing behavior","Synthetic next plan"),f.localFields())
    }

    @Test fun diaryRemoteProofAbsentByDefault()=testApplication{
        val db=Database.connect(TestDb.fresh());application{trener(db)}
        assertEquals(HttpStatusCode.NotFound,client.post("/api/v1/assistant/diary-wire-proof/poll").status)
    }
    @Test fun boundVaultRuntimePrimesThreeDiaryRowsAndRestartPreservesReceipt()=withFixture(canonicalClock=true,runtime=true){f->
        val before=f.canonical();assertEquals(listOf(null,null,null),f.localFields())
        f.deviceOffset=24*60*60*1000L
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,f.lifecycle().runOnce())
        assertEquals("ACKNOWLEDGED",f.state());assertEquals(0,f.reserved());assertEquals(emptySet(),f.pendingRefs())
        val after=f.canonical();assertTrue(f.refs.all{after.getValue(it).first>before.getValue(it).first})
        assertEquals(listOf("Synthetic fact","Synthetic behavior","Synthetic next plan"),f.localFields())
        f.reopen()
        assertEquals(AssistantWorkerLifecycle.State.IDLE,f.lifecycle().runOnce())
        assertEquals(after,f.canonical());assertEquals(emptySet(),f.pendingRefs())
    }


    @Test fun missingDiaryRecoveryKeyDoesNotMutateOrDropQueuedPayload()=withFixture(canonicalClock=true){f->
        val before=f.canonical()
        f.database.tx{c->c.update("UPDATE assistant_diary_wire_proof_intent SET payload_key_id='missing-fixture-key' WHERE coach_id=? AND command_id=?",owner,f.r.commandId)}
        assertFails{f.worker().runNext(f.token,device,epoch)}
        assertEquals("QUEUED",f.state());assertEquals(0,f.reserved());assertEquals(before,f.canonical())
        assertTrue(f.database.tx{c->c.queryOne("SELECT octet_length(payload_cipher)>16 AND payload_retired_at IS NULL FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?",owner,f.r.commandId){it.getBoolean(1)}}==true)
        f.database.tx{c->c.update("UPDATE assistant_diary_wire_proof_intent SET payload_key_id='fixture-v1' WHERE coach_id=? AND command_id=?",owner,f.r.commandId)}
        assertEquals("ACKNOWLEDGED",assertNotNull(f.worker().runNext(f.token,device,epoch)).state)
        assertTrue(f.database.tx{c->c.queryOne("SELECT payload_cipher IS NULL AND payload_retired_at>0 FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?",owner,f.r.commandId){it.getBoolean(1)}}==true)
    }
}
