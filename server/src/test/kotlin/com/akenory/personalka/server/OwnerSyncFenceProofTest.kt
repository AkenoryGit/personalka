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
import com.akenory.personalka.domain.sync.SyncProblem
import com.akenory.personalka.domain.training.TrainingDraft
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import kotlin.test.*

/** Synthetic PostgreSQL + two actual mobile Room databases, actual ordinary sync, ordinary LWW colleague. */
class OwnerSyncFenceProofTest {
    @Test fun fencedOwnerOldSyncStopsAndCasLosingPendingSurvives()=testApplication {
        val database=Database.connect(TestDb.fresh())
        val a="0193a1b2-0000-7000-8000-00000000000a"
        val b="0193a1b2-0000-7000-8000-00000000000b"
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))
        val tokens=database.tx{c->
            for((id,email) in listOf(a to "a@example.test",b to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
            listOf(auth.accounts.openSession(c,a,"A-old"),auth.accounts.openSession(c,a,"A-upgraded"),auth.accounts.openSession(c,b,"B"))
        }
        val sessionIds=database.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it)).second}}
        val phone=inMemoryPersonalkaDatabase()
        val second=inMemoryPersonalkaDatabase()
        try {
            val client=createClient{followRedirects=false}
            val api=SyncApi(client){"http://localhost"}
            val prefs1=MemoryPrefs();val prefs2=MemoryPrefs()
            val old=SyncRepository(phone,api,MemoryTokens(tokens[0]),prefs1,owner={"a@example.test"}){now}
            val upgraded=SyncRepository(second,api,MemoryTokens(tokens[1]),prefs2,owner={"a@example.test"}){now}
            application {
                trener(database,auth=auth,sync=Sync{now},syncFenceProof=OwnerSyncFenceProof(a,
                    mapOf(sessionIds[0] to old.device,sessionIds[1] to upgraded.device)){now})
            }
            val settings=SettingsRepository(phone){now}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val calendar=CalendarRepository(phone){now}
            val kid=ClientRepository(phone){now++}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            now+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            now+=1000
            assertTrue(old.connect())
            assertEquals(0,phone.syncDao().pending())
            assertEquals(Attach.Done,upgraded.attach())
            assertEquals(0,second.syncDao().pending())
            val base=assertNotNull(phone.trainingDao().training(id))
            assertEquals(base,second.trainingDao().training(id))
            suspend fun canonical(owner:String)=database.tx{c->assertNotNull(c.queryOne(
                "SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='training' AND id=?",owner,id){it.getLong(1) to Json.parseToJsonElement(it.getString(2)).jsonObject})}
            val before=canonical(a)
            val baseSeq=before.first
            // A fence remains absent until a synthetic fixture installs it; B is never fenced.
            val epoch="fixture-epoch-1"
            database.tx { it.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",a,epoch) }
            val bChange=buildJsonObject { put("entity","training");put("id",id);put("version",1);put("updated_at",now);
                put("deleted_at",JsonNull);put("data",buildJsonObject{put("id",id);put("comment","B-old")}) }
            fun status(answer:JsonObject)=answer["results"]!!.jsonArray.single().jsonObject["status"]!!.jsonPrimitive.content
            assertEquals("accepted",status(api.push(tokens[2],SyncRules.SCHEMA_VERSION,"B-old",listOf(bChange))))
            val bBefore=canonical(b)
            val secondCalendar=CalendarRepository(second){now}
            // Two actual offline domain edits, same prior canonical seq. Losing edit has a later timestamp.
            now+=1000
            secondCalendar.diaries.savePlan(id,"Winner plan")
            now+=1000
            calendar.diaries.savePlan(id,"Loser plan (later timestamp)")
            val losingRow=assertNotNull(phone.trainingDao().training(id))
            val losingOutbox=phone.syncDao().next(2).single()
            val cursor=prefs1.string(SyncRepository.SINCE)
            assertFalse(old.sync())
            assertEquals(SyncProblem.UPDATE_REQUIRED,old.state.value.problem)
            assertEquals(cursor,prefs1.string(SyncRepository.SINCE))
            assertEquals(losingRow,phone.trainingDao().training(id))
            assertEquals(losingOutbox,phone.syncDao().next(2).single())
            assertEquals(before,canonical(a))
            assertEquals(HttpStatusCode.UpgradeRequired,client.get("/api/v1/sync/pull?schema_version="+SyncRules.SCHEMA_VERSION){bearerAuth(tokens[0])}.status)
            val c1=OwnerCasPlanProofClient(phone,client){"http://localhost"}
            val c2=OwnerCasPlanProofClient(second,client){"http://localhost"}
            val first=assertNotNull(c2.prepare(base,baseSeq,epoch,"winner_operation_01"))
            val losing=assertNotNull(c1.prepare(base,baseSeq,epoch,"losing_operation_01"))
            assertFailsWith<com.akenory.personalka.data.account.AccountException>{c2.send(tokens[2],upgraded.device,first)}
            assertEquals(before,canonical(a))
            val ack=c2.send(tokens[1],upgraded.device,first)
            assertTrue(ack.accepted)
            val seq=assertNotNull(ack.seq)
            assertTrue(seq>baseSeq)
            // Lost response: exact replay returns identical durable ack, no new seq.
            val replay=c2.send(tokens[1],upgraded.device,first)
            assertTrue(replay.accepted);assertEquals(seq,replay.seq)
            assertEquals(seq,canonical(a).first)
            assertTrue(c2.acknowledge(first,replay))
            assertEquals(0,second.syncDao().pending())
            val lose=c1.send(tokens[0],old.device,losing)
            assertFalse(lose.accepted);assertFalse(c1.acknowledge(losing,lose))
            assertEquals(losingRow,phone.trainingDao().training(id))
            assertEquals(losingOutbox,phone.syncDao().next(2).single())
            assertEquals("Winner plan",canonical(a).second["plan"]!!.jsonPrimitive.content)
            assertEquals(bBefore,canonical(b))
            assertEquals(1,database.tx{it.queryOne("SELECT count(*) FROM owner_sync_cas_receipt"){r->r.getInt(1)}})
            // Ack after another edit cannot dispose the newer pending row even if it is the same timestamp.
            val winner=assertNotNull(second.trainingDao().training(id))
            now+=1000
            secondCalendar.diaries.savePlan(id,"Second accepted plan")
            val reused=assertNotNull(c2.prepare(winner,seq,epoch,"winner_operation_01"))
            assertFalse(c2.send(tokens[1],upgraded.device,reused).accepted)
            assertEquals(1,second.syncDao().pending())
            val p2=assertNotNull(c2.prepare(winner,seq,epoch,"winner_operation_02"))
            val a2=c2.send(tokens[1],upgraded.device,p2);assertTrue(a2.accepted)
            secondCalendar.diaries.savePlan(id,"Newer unsent plan")
            val newLocal=assertNotNull(second.trainingDao().training(id))
            assertFalse(c2.acknowledge(p2,a2))
            assertEquals(newLocal,second.trainingDao().training(id))
            assertEquals(1,second.syncDao().pending())
            assertEquals("Second accepted plan",canonical(a).second["plan"]!!.jsonPrimitive.content)
            // B still uses existing legacy LWW, no read or write of A.
            now+=1000
            val bLater=JsonObject(bChange+mapOf("updated_at" to JsonPrimitive(now),"version" to JsonPrimitive(2),
                "data" to buildJsonObject{put("id",id);put("comment","B-new")}))
            assertEquals("accepted",status(api.push(tokens[2],SyncRules.SCHEMA_VERSION,"B-old",listOf(bLater))))
            val bPull=api.pull(tokens[2],SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
            assertEquals("B-new",bPull.single{it["entity"]==JsonPrimitive("training")}["data"]!!.jsonObject["comment"]!!.jsonPrimitive.content)
            assertEquals("Second accepted plan",canonical(a).second["plan"]!!.jsonPrimitive.content)
        }finally{phone.close();second.close()}
    }

    @Test fun noSyntheticCasRouteInProductionComposition()=testApplication {
        val database=Database.connect(TestDb.fresh())
        application{trener(database)}
        assertEquals(HttpStatusCode.NotFound,client.post("/api/v1/sync/cas-proof/plan").status)
    }
}
