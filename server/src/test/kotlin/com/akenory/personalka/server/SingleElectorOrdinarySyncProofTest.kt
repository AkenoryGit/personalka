package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.account.AccountException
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

/** Exact synthetic selected ordinary sync with reserved row excluded from LWW, other sessions/owner unchanged. */
class SingleElectorOrdinarySyncProofTest {
    @Test fun selectedOrdinarySyncContinuesAndCannotDiscardProtectedPending()=testApplication {
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val other="0193a1b2-0000-7000-8000-00000000000b"
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))
        val tokens=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
            listOf(auth.accounts.openSession(c,owner,"Chosen"),auth.accounts.openSession(c,owner,"Other owner device"),auth.accounts.openSession(c,other,"Other coach"))
        }
        val s=database.tx{c->assertNotNull(auth.accounts.session(c,tokens[0])).second}
        val db=inMemoryPersonalkaDatabase()
        try {
            val device="0193a1b2-1111-7000-8000-00000000001a"
            val epoch="fixture-single-elector"
            val selected=createClient{
                followRedirects=false
                defaultRequest {
                    header("X-Personalka-Proof-Device",device)
                    header("X-Personalka-Proof-Capability","single_executor_proof_v1")
                    header("X-Personalka-Proof-Epoch",epoch)
                }
            }
            val legacy=createClient{followRedirects=false}
            val api=SyncApi(selected){"http://localhost"}
            val legacyApi=SyncApi(legacy){"http://localhost"}
            val prefs=MemoryPrefs().apply{putString("sync.device",device)}
            val ledger=ProtectedPlanLedgerProof(db,selected){"http://localhost"}
            val sync=SyncRepository(db,api,MemoryTokens(tokens[0]),prefs,owner={"a@example.test"},protectedProof=ledger){now}
            assertEquals(device,sync.device)
            application{trener(database,auth=auth,sync=Sync{now},syncFenceProof=OwnerSyncFenceProof(owner,mapOf(s to device),ordinarySession=s){now})}
            val settings=SettingsRepository(db){now}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val clients=ClientRepository(db){now++}
            val kid=clients.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            val calendar=CalendarRepository(db){now}
            now+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            now+=1000
            assertTrue(sync.connect());assertEquals(0,db.syncDao().pending())
            val base=api.pull(tokens[0],SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
                .single{it["entity"]==JsonPrimitive("training")&&it["id"]==JsonPrimitive(id)}
            val seq=base["seq"]!!.jsonPrimitive.long;val data=base["data"]!!.jsonObject
            assertTrue(ledger.enable(id,seq,epoch,data))
            // Explicit synthetic consent/preflight completed, no real enrollment route. Persist fence + reserved row.
            database.tx {c->
                c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)
                c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id) VALUES (?,?,'training',?)",owner,epoch,id)
            }
            now+=1000
            calendar.diaries.savePlan(id,"Protected plan")
            val local=assertNotNull(db.trainingDao().training(id))
            val unrelatedId=clients.create(ClientDraft("Обычный","Клиент"))
            assertTrue(db.syncDao().pending()>=2)
            val raw=buildJsonObject{put("entity","training");put("id",id);put("version",local.sync.version);put("updated_at",local.sync.updatedAt)
                put("deleted_at",JsonNull);put("data",JsonObject(data+mapOf("plan" to JsonPrimitive("Unfiltered"))))}
            val unfiltered=assertFailsWith<AccountException>{
                api.push(tokens[0],SyncRules.SCHEMA_VERSION,device,listOf(raw,
                    buildJsonObject{put("entity","client");put("id","must-not-insert");put("version",1);put("updated_at",now);put("deleted_at",JsonNull);put("data",buildJsonObject{put("id","must-not-insert")})}))
            }
            assertEquals(409,unfiltered.status)
            fun count(c:java.sql.Connection,entity:String,row:String)=c.queryOne("SELECT COUNT(*) FROM sync_row WHERE owner=? AND entity=? AND id=?",owner,entity,row){it.getInt(1)}
            assertEquals(0,database.tx{count(it,"client","must-not-insert")})
            val before=database.tx{it.queryOne("SELECT seq FROM sync_row WHERE owner=? AND entity='training' AND id=?",owner,id){r->r.getLong(1)}}
            assertEquals(seq,before)
            // Selected normal SyncRepository sends unrelated changes and explicitly reports unresolved protected pending.
            assertFalse(sync.sync())
            assertEquals("PROTECTED_PENDING",sync.state.value.error)
            assertEquals(1,database.tx{count(it,"client",unrelatedId)})
            val pending=db.syncDao().next(2).single()
            assertEquals(id,pending.rowId);assertEquals(local,db.trainingDao().training(id))
            assertEquals("PENDING",ledger.state(id))
            // Same owner/session old client without capability and other same-owner session both denied.
            assertEquals(HttpStatusCode.UpgradeRequired,legacy.get("/api/v1/sync/pull?schema_version="+SyncRules.SCHEMA_VERSION){bearerAuth(tokens[0])}.status)
            assertEquals(HttpStatusCode.UpgradeRequired,selected.get("/api/v1/sync/pull?schema_version="+SyncRules.SCHEMA_VERSION){bearerAuth(tokens[1])}.status)
            val denied=assertFailsWith<AccountException>{legacyApi.push(tokens[0],SyncRules.SCHEMA_VERSION,device,listOf(raw))}
            assertEquals(426,denied.status)
            assertEquals(pending,db.syncDao().next(2).single())
            // Colleague using old app/wire 29 still normal LWW, even same row id.
            val bRow=JsonObject(raw+mapOf("version" to JsonPrimitive(1),"data" to buildJsonObject{put("id",id);put("comment","B")}))
            val br=legacyApi.push(tokens[2],SyncRules.SCHEMA_VERSION-1,"B-device",listOf(bRow))
            assertEquals("accepted",br["results"]!!.jsonArray.single().jsonObject["status"]!!.jsonPrimitive.content)
            assertEquals("B",legacyApi.pull(tokens[2],SyncRules.SCHEMA_VERSION-1,0,500)["changes"]!!.jsonArray.single().jsonObject["data"]!!.jsonObject["comment"]!!.jsonPrimitive.content)
            // Real protected CAS commit, reply initially not acked. Normal pull observes canonical without forgetting pending.
            val intent=assertNotNull(ledger.prepare(id,"elector_operation_01"))
            val ack=ledger.send(tokens[0],device,intent);assertTrue(ack.accepted)
            assertFalse(sync.sync());assertEquals("PROTECTED_PENDING",sync.state.value.error)
            assertEquals("PREPARED",ledger.state(id))
            assertEquals(local,db.trainingDao().training(id));assertEquals(pending,db.syncDao().next(2).single())
            assertEquals(ProtectedPlanLedgerProof.Ack.CLEARED,ledger.acknowledge(intent,ack))
            assertEquals(0,db.syncDao().pending());assertTrue(sync.sync())
            // Ordinary new training (same entity, different ID) is not reserved, works normally.
            now+=1000
            val ordinaryId=assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,19,0),pt,listOf(kid),null,place,50))).createdId)
            assertTrue(sync.sync());assertEquals(1,database.tx{count(it,"training",ordinaryId)})
            assertEquals(0,db.syncDao().pending());assertNull(ledger.state(ordinaryId))
            // Protected proof refuses unsafe full restore or disconnect without explicit reconciliation.
            assertFalse(sync.connect(takeFromServer=true));assertEquals("PROTECTED_MODE_RECONCILE",sync.state.value.error)
            assertFalse(sync.disconnect());assertEquals("PROTECTED_MODE_RECONCILE",sync.state.value.error)
            assertEquals("Protected plan",db.trainingDao().training(id)?.plan)
            assertEquals(1,database.tx{count(it,"training",id)})
        }finally{db.close()}
    }
}
