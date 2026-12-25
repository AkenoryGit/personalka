package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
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
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** Actual on-disk Room restart with real domain edits and Ktor/PostgreSQL synthetic server. */
class ProtectedPlanLedgerProofTest {
    @Test fun persistedFirstBaseAndOperationSurviveRestartAndNeverClearNewerPending()=testApplication {
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val auth=Auth(NoMailer,setOf("a@example.test"))
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))
        val token=database.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",owner,"a@example.test","Fixture")
            auth.accounts.openSession(c,owner,"Fixture mobile")
        }
        val session=database.tx {assertNotNull(auth.accounts.session(it,token)).second}
        val file=File.createTempFile("personalka-cas-ledger",".db")
        file.delete()
        var db=personalkaDatabase(file.absolutePath)
        try {
            val client=createClient{followRedirects=false}
            val api=SyncApi(client){"http://localhost"}
            val sync=SyncRepository(db,api,MemoryTokens(token),MemoryPrefs(),owner={"a@example.test"}){now}
            val device=sync.device
            application{trener(database,auth=auth,sync=Sync{now},syncFenceProof=OwnerSyncFenceProof(owner,mapOf(session to device)){now})}
            val settings=SettingsRepository(db){now}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            var calendar=CalendarRepository(db){now}
            val kid=ClientRepository(db){now++}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            now+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            now+=1000
            assertTrue(sync.connect())
            suspend fun readCanonical():Pair<Long,JsonObject>{
                val row=api.pull(token,SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
                    .single{it["entity"]==JsonPrimitive("training")&&it["id"]==JsonPrimitive(id)}
                return row["seq"]!!.jsonPrimitive.long to row["data"]!!.jsonObject
            }
            var (seq,canonical)=readCanonical()
            var ledger=ProtectedPlanLedgerProof(db,client){"http://localhost"}
            val epoch="fixture-ledger-epoch"
            // Existing offline pending cannot be silently assigned a new base upon enabling.
            now+=1000
            calendar.diaries.savePlan(id,"Legacy offline plan")
            val pending=db.syncDao().next(2).single()
            assertFalse(ledger.enable(id,seq,epoch,canonical))
            assertEquals(pending,db.syncDao().next(2).single())
            assertTrue(sync.sync()) // synthetic explicit legacy reconciliation before fence
            val base=readCanonical();seq=base.first;canonical=base.second
            assertTrue(ledger.enable(id,seq,epoch,canonical))
            database.tx {it.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)}
            now+=1000
            calendar.diaries.savePlan(id,"First durable plan")
            assertEquals("PENDING",ledger.state(id))
            val first=assertNotNull(ledger.prepare(id,"durable_operation_01"))
            assertEquals("PREPARED",ledger.state(id))
            // Server accepted but client lost the response (no local acknowledge). Close real file, reopen.
            val sent=ledger.send(token,device,first)
            assertTrue(sent.accepted)
            val sentSeq=assertNotNull(sent.seq)
            db.close();db=personalkaDatabase(file.absolutePath)
            ledger=ProtectedPlanLedgerProof(db,client){"http://localhost"}
            assertEquals("PREPARED",ledger.state(id))
            assertEquals(1,db.syncDao().pending())
            val replayIntent=assertNotNull(ledger.prepare(id,"ignored_new_operation_0"))
            val replay=ledger.send(token,device,replayIntent)
            assertTrue(replay.accepted);assertEquals(sentSeq,replay.seq)
            assertEquals(ProtectedPlanLedgerProof.Ack.CLEARED,ledger.acknowledge(replayIntent,replay))
            assertEquals(ProtectedPlanLedgerProof.Ack.REPLAY,ledger.acknowledge(replayIntent,replay))
            assertEquals(0,db.syncDao().pending())
            assertNull(ledger.state(id))
            // Accepted snapshot advanced shadow, new domain edit captures new base; further edit cannot remove old operation.
            calendar=CalendarRepository(db){now}
            now+=1000
            calendar.diaries.savePlan(id,"Second durable plan")
            val second=assertNotNull(ledger.prepare(id,"durable_operation_02"))
            val secondAck=ledger.send(token,device,second)
            assertTrue(secondAck.accepted);assertTrue(assertNotNull(secondAck.seq)>sentSeq)
            calendar.diaries.savePlan(id,"Later unsent plan") // same clock ms, distinct row version/snapshot
            val later=assertNotNull(db.trainingDao().training(id))
            val laterPending=db.syncDao().next(2).single()
            db.close();db=personalkaDatabase(file.absolutePath)
            ledger=ProtectedPlanLedgerProof(db,client){"http://localhost"}
            val again=assertNotNull(ledger.prepare(id,"ignored_third_operation"))
            val againAck=ledger.send(token,device,again)
            assertEquals(secondAck.seq,againAck.seq)
            assertEquals(ProtectedPlanLedgerProof.Ack.PRESERVED_NEWER,ledger.acknowledge(again,againAck))
            assertEquals(later,db.trainingDao().training(id))
            assertEquals(laterPending,db.syncDao().next(2).single())
            assertEquals("ACK_NEWER",ledger.state(id))
            db.close();db=personalkaDatabase(file.absolutePath)
            ledger=ProtectedPlanLedgerProof(db,client){"http://localhost"}
            assertEquals("ACK_NEWER",ledger.state(id))
            assertEquals(later,db.trainingDao().training(id))
            assertEquals(laterPending,db.syncDao().next(2).single())
            assertNull(ledger.prepare(id,"must_reconcile_first"))
            val server=database.tx{c->assertNotNull(c.queryOne(
                "SELECT seq,data->>'plan' FROM sync_row WHERE owner=? AND entity='training' AND id=?",owner,id){it.getLong(1) to it.getString(2)})}
            assertEquals(secondAck.seq,server.first);assertEquals("Second durable plan",server.second)
            assertEquals(2,database.tx{it.queryOne("SELECT COUNT(*) FROM owner_sync_cas_receipt"){r->r.getInt(1)}})
        }finally{
            db.close()
            listOf("","-wal","-shm","-journal").forEach{File(file.absolutePath+it).delete()}
        }
    }
}
