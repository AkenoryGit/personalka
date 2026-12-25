package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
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
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.client.request.get
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import kotlin.test.*

/** Two real Room databases + ordinary sync + protected server-clock plan CAS, synthetic and explicitly opted in. */
class AssistantServerClockMultideviceProofTest {
    @Test fun clockSkewSequentialHandoffAndReorderedOfflineEditsPreserveBoth()=testApplication {
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))
        var clock1=now; var clock2=now
        val tokens=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
            listOf(owner,owner,other,other).map{auth.accounts.openSession(c,it,"Synthetic installation")}
        }
        val ids=database.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it)).second}}
        val db1=inMemoryPersonalkaDatabase();val db2=inMemoryPersonalkaDatabase()
        try {
            val device1="0193a1b2-1111-7000-8000-00000000001a";val device2="0193a1b2-1111-7000-8000-00000000002a"
            val epoch="fixture-multidevice-clock"
            fun headerClient(device:String)=createClient{
                followRedirects=false
                defaultRequest {
                    header("X-Personalka-Proof-Device",device)
                    header("X-Personalka-Proof-Capability","single_executor_proof_v1")
                    header("X-Personalka-Proof-Epoch",epoch)
                }
            }
            val client1=headerClient(device1);val client2=headerClient(device2)
            val api1=SyncApi(client1){"http://localhost"};val api2=SyncApi(client2){"http://localhost"}
            val ledger1=ProtectedPlanLedgerProof(db1,client1,canonicalClockProof=true){"http://localhost"}
            val ledger2=ProtectedPlanLedgerProof(db2,client2,canonicalClockProof=true){"http://localhost"}
            val sync1=SyncRepository(db1,api1,MemoryTokens(tokens[0]),MemoryPrefs().apply{putString("sync.device",device1)},owner={"a@example.test"},protectedProof=ledger1){clock1}
            val sync2=SyncRepository(db2,api2,MemoryTokens(tokens[1]),MemoryPrefs().apply{putString("sync.device",device2)},owner={"a@example.test"},protectedProof=ledger2){clock2}
            application{trener(database,auth=auth,sync=Sync{now},syncFenceProof=OwnerSyncFenceProof(owner,
                mapOf(ids[0] to device1,ids[1] to device2),multipleOrdinaryProof=true,canonicalClockProof=true){now})}
            val settings=SettingsRepository(db1){clock1}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val kid=ClientRepository(db1){clock1++}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            val cal1=CalendarRepository(db1){clock1};val cal2=CalendarRepository(db2){clock2}
            clock1+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(cal1.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            now=clock1+1000;clock2=now
            assertTrue(sync1.connect());assertEquals(Attach.Done,sync2.attach())
            assertEquals(0,db1.syncDao().pending());assertEquals(0,db2.syncDao().pending())
            val base=api1.pull(tokens[0],SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
                .single{it["entity"]==JsonPrimitive("training")&&it["id"]==JsonPrimitive(id)}
            val seq=base["seq"]!!.jsonPrimitive.long;val row=base["data"]!!.jsonObject
            assertTrue(ledger1.enable(id,seq,epoch,row));assertTrue(ledger2.enable(id,seq,epoch,row))
            database.tx {c->
                c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)
                c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id) VALUES (?,?,'training',?)",owner,epoch,id)
            }
            // Device 1 ahead a day; accepted timestamp comes from server, not phone.
            clock1=now+86_400_000
            cal1.diaries.savePlan(id,"First from faster clock")
            val local1=assertNotNull(db1.trainingDao().training(id))
            val p1=assertNotNull(ledger1.prepare(id,"clock_operation_01"))
            val a1=ledger1.send(tokens[0],device1,p1);assertTrue(a1.accepted)
            val replay=ledger1.send(tokens[0],device1,p1);assertEquals(a1.seq,replay.seq)
            assertEquals(ProtectedPlanLedgerProof.Ack.CLEARED,ledger1.acknowledge(p1,replay))
            assertEquals(0,db1.syncDao().pending())
            assertTrue(db1.trainingDao().training(id)!!.sync.updatedAt<local1.sync.updatedAt)
            assertTrue(sync2.sync());assertEquals("First from faster clock",db2.trainingDao().training(id)?.plan)
            // Device 2 behind a day, edits exact next canonical sequence. Same server millisecond is safe.
            clock2=now-86_400_000
            cal2.diaries.savePlan(id,"Second from slower clock")
            val p2=assertNotNull(ledger2.prepare(id,"clock_operation_02"))
            val a2=ledger2.send(tokens[1],device2,p2);assertTrue(a2.accepted);assertTrue(a2.seq!!>a1.seq!!)
            assertEquals(ProtectedPlanLedgerProof.Ack.CLEARED,ledger2.acknowledge(p2,a2))
            assertEquals(0,db2.syncDao().pending())
            assertTrue(sync1.sync());assertEquals("Second from slower clock",db1.trainingDao().training(id)?.plan)
            // Both edit offline same base. Earlier local time arrives first. Later local timestamp cannot override.
            cal1.diaries.savePlan(id,"Offline later clock")
            cal2.diaries.savePlan(id,"Offline earlier clock")
            val p3=assertNotNull(ledger1.prepare(id,"clock_operation_03"))
            val p4=assertNotNull(ledger2.prepare(id,"clock_operation_04"))
            val pending=db1.syncDao().next(2).single();val losing=db1.trainingDao().training(id)
            val a4=ledger2.send(tokens[1],device2,p4);assertTrue(a4.accepted)
            // Same-ms new edit after receipt must not be cleared by ack of previous snapshot.
            cal2.diaries.savePlan(id,"Newer local same time")
            assertEquals(ProtectedPlanLedgerProof.Ack.PRESERVED_NEWER,ledger2.acknowledge(p4,a4))
            assertEquals("Newer local same time",db2.trainingDao().training(id)?.plan)
            val a3=ledger1.send(tokens[0],device1,p3);assertFalse(a3.accepted)
            assertEquals(ProtectedPlanLedgerProof.Ack.CONFLICT,ledger1.acknowledge(p3,a3))
            assertFalse(sync1.sync())
            assertEquals(pending,db1.syncDao().next(2).single());assertEquals(losing,db1.trainingDao().training(id))
            val conflict=assertNotNull(ledger1.conflictView(id))
            assertEquals("Second from slower clock",conflict.basePlan)
            assertEquals("Offline later clock",conflict.localPlan)
            assertEquals("Offline earlier clock",conflict.serverPlan)
            // Old wire client can't bypass reserved protection; separate coach B with two sessions remains legacy.
            val legacy=createClient{followRedirects=false}
            assertEquals(HttpStatusCode.UpgradeRequired,legacy.get("/api/v1/sync/pull?schema_version="+(SyncRules.SCHEMA_VERSION-1)){bearerAuth(tokens[0])}.status)
            val oldApi=SyncApi(legacy){"http://localhost"}
            fun bChange(ver:Int,ts:Long,text:String)=buildJsonObject{put("entity","training");put("id",id);put("version",ver);put("updated_at",ts);put("deleted_at",JsonNull);put("data",buildJsonObject{put("id",id);put("comment",text)})}
            fun accepted(answer:JsonObject)=answer["results"]!!.jsonArray.single().jsonObject["status"]!!.jsonPrimitive.content
            assertEquals("accepted",accepted(oldApi.push(tokens[2],SyncRules.SCHEMA_VERSION-1,"B1",listOf(bChange(1,now,"B1")))))
            assertEquals("accepted",accepted(oldApi.push(tokens[3],SyncRules.SCHEMA_VERSION-1,"B2",listOf(bChange(2,now+1,"B2")))))
            assertEquals("B2",oldApi.pull(tokens[2],SyncRules.SCHEMA_VERSION-1,0,500)["changes"]!!.jsonArray.single().jsonObject["data"]!!.jsonObject["comment"]!!.jsonPrimitive.content)
            assertEquals("Offline earlier clock",database.tx{c->c.queryOne("SELECT data->>'plan' FROM sync_row WHERE owner=? AND entity='training' AND id=?",owner,id){it.getString(1)}})
        }finally{db1.close();db2.close()}
    }
}
