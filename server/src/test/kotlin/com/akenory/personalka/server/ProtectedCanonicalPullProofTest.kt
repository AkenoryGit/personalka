package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.personalkaDatabase
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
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
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** Synthetic actual two mobile DBs and future protected pull. No production composition. */
class ProtectedCanonicalPullProofTest {
    @Test fun cleanCanonicalAppliesButDirtyConflictPersistsAndOldAckCannotRegressShadow()=testApplication {
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val other="0193a1b2-0000-7000-8000-00000000000b"
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))
        val tokens=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
            listOf(auth.accounts.openSession(c,owner,"Fixture mobile 1"),auth.accounts.openSession(c,owner,"Fixture mobile 2"),auth.accounts.openSession(c,other,"Other"))
        }
        val sessions=database.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it)).second}}
        val file=File.createTempFile("personalka-canonical-conflict",".db");file.delete()
        var one=personalkaDatabase(file.absolutePath)
        val two=inMemoryPersonalkaDatabase()
        try {
            val client=createClient{followRedirects=false}
            val api=SyncApi(client){"http://localhost"}
            val s1=SyncRepository(one,api,MemoryTokens(tokens[0]),MemoryPrefs(),owner={"a@example.test"}){now}
            val s2=SyncRepository(two,api,MemoryTokens(tokens[1]),MemoryPrefs(),owner={"a@example.test"}){now}
            val d1=s1.device;val d2=s2.device
            application{trener(database,auth=auth,sync=Sync{now},syncFenceProof=OwnerSyncFenceProof(owner,mapOf(sessions[0] to d1,sessions[1] to d2)){now})}
            val settings=SettingsRepository(one){now}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val kid=ClientRepository(one){now++}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            val c1=CalendarRepository(one){now};val c2=CalendarRepository(two){now}
            now+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(c1.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            now+=1000
            assertTrue(s1.connect());assertEquals(Attach.Done,s2.attach())
            val base=api.pull(tokens[0],SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
                .single{it["entity"]==JsonPrimitive("training")&&it["id"]==JsonPrimitive(id)}
            val seq=base["seq"]!!.jsonPrimitive.long
            val data=base["data"]!!.jsonObject
            val epoch="fixture-protected-pull"
            var l1=ProtectedPlanLedgerProof(one,client){"http://localhost"}
            val l2=ProtectedPlanLedgerProof(two,client){"http://localhost"}
            assertTrue(l1.enable(id,seq,epoch,data));assertTrue(l2.enable(id,seq,epoch,data))
            database.tx {it.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)}
            now+=1000
            c2.diaries.savePlan(id,"First")
            val p2=assertNotNull(l2.prepare(id,"canonical_operation_01"))
            val a2=l2.send(tokens[1],d2,p2);assertTrue(a2.accepted) // lost ack for now
            assertEquals(ProtectedPlanLedgerProof.Pull.APPLIED,l1.pull(tokens[0],d1,id))
            assertEquals("First",one.trainingDao().training(id)?.plan)
            assertEquals(0,one.syncDao().pending());assertNull(l1.state(id))
            assertEquals(ProtectedPlanLedgerProof.Pull.CURRENT,l1.pull(tokens[0],d1,id))
            now+=1000
            c1.diaries.savePlan(id,"Second")
            val p1=assertNotNull(l1.prepare(id,"canonical_operation_02"))
            val a1=l1.send(tokens[0],d1,p1);assertTrue(a1.accepted)
            assertEquals(ProtectedPlanLedgerProof.Ack.CLEARED,l1.acknowledge(p1,a1))
            val localFirst=assertNotNull(two.trainingDao().training(id))
            val outFirst=two.syncDao().next(2).single()
            // Pull while operation still PREPARED and newer server canonical exists. Do not lose immutable first request.
            assertEquals(ProtectedPlanLedgerProof.Pull.AWAITING_RECEIPT,l2.pull(tokens[1],d2,id))
            assertEquals("PREPARED",l2.state(id));assertEquals(localFirst,two.trainingDao().training(id))
            assertEquals(outFirst,two.syncDao().next(2).single())
            val oldReplay=l2.send(tokens[1],d2,assertNotNull(l2.prepare(id,"ignored_replay_operation")))
            assertEquals(a2.seq,oldReplay.seq)
            assertEquals(ProtectedPlanLedgerProof.Ack.CLEARED,l2.acknowledge(p2,oldReplay))
            // The newer shadow must not regress due to ack of first. Clean local still receives second.
            assertEquals(ProtectedPlanLedgerProof.Pull.APPLIED,l2.pull(tokens[1],d2,id))
            assertEquals("Second",two.trainingDao().training(id)?.plan)
            assertEquals(0,two.syncDao().pending());assertNull(l2.state(id))
            // A1 offline pending loses to canonical changed by A2. Pull records conflict but no data loss.
            now+=1000
            c2.diaries.savePlan(id,"Server third")
            val third=assertNotNull(l2.prepare(id,"canonical_operation_03"))
            now+=1000
            c1.diaries.savePlan(id,"Local losing plan")
            val local=assertNotNull(one.trainingDao().training(id))
            val out=one.syncDao().next(2).single()
            val ack3=l2.send(tokens[1],d2,third);assertTrue(ack3.accepted)
            assertEquals(ProtectedPlanLedgerProof.Ack.CLEARED,l2.acknowledge(third,ack3))
            assertFailsWith<AccountException>{l1.pull(tokens[2],d1,id)}
            assertEquals(local,one.trainingDao().training(id))
            assertEquals(ProtectedPlanLedgerProof.Pull.CONFLICT,l1.pull(tokens[0],d1,id))
            assertEquals("CONFLICT",l1.state(id))
            assertEquals(local,one.trainingDao().training(id));assertEquals(out,one.syncDao().next(2).single())
            val view=assertNotNull(l1.conflictView(id))
            assertEquals("Second",view.basePlan);assertEquals("Local losing plan",view.localPlan);assertEquals("Server third",view.serverPlan)
            assertEquals(ack3.seq,view.canonicalSeq)
            one.close();one=personalkaDatabase(file.absolutePath)
            l1=ProtectedPlanLedgerProof(one,client){"http://localhost"}
            assertEquals("CONFLICT",l1.state(id))
            assertEquals(local,one.trainingDao().training(id));assertEquals(out,one.syncDao().next(2).single())
            assertEquals("Server third",assertNotNull(l1.conflictView(id)).serverPlan)
            assertNull(l1.prepare(id,"must_resolve_explicitly"))
            assertEquals(ProtectedPlanLedgerProof.Pull.CONFLICT,l1.pull(tokens[0],d1,id))
            assertEquals(local,one.trainingDao().training(id));assertEquals(out,one.syncDao().next(2).single())
        }finally{
            one.close();two.close()
            listOf("","-wal","-shm","-journal").forEach{File(file.absolutePath+it).delete()}
        }
    }

    @Test fun noProtectedReadRouteInProductionComposition()=testApplication{
        val db=Database.connect(TestDb.fresh())
        application{trener(db)}
        assertEquals(HttpStatusCode.NotFound,client.post("/api/v1/sync/cas-proof/read").status)
    }
}
