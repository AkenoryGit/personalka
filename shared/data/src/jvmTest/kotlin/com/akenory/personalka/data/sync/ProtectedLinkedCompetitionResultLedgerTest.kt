package com.akenory.personalka.data.sync

import androidx.room3.useWriterConnection
import androidx.room3.immediateTransaction
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import com.akenory.personalka.data.assistant.diaryRevision
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.results.ResultDraft
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.competition.CompetitionDraft
import com.akenory.personalka.domain.model.ResultKind
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.result.SwimEvent
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.http.content.TextContent
import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.domain.sync.SyncRules
import com.akenory.personalka.domain.sync.SyncProblem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.security.MessageDigest
import kotlin.test.*

/** Disposable synthetic real Room; no connection to real accounts or production. */
class ProtectedLinkedCompetitionResultLedgerTest{
    private lateinit var db:PersonalkaDatabase
    private lateinit var clients:ClientRepository
    private lateinit var r:AssistantLinkedCompetitionResultCreateRequest
    private lateinit var bases:List<DiaryCanonicalBase>
    private var now=ClubTime.toMillis(LocalDateTime(2024,2,20,12,0))
    private fun hash(text:String)=MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
    private fun digest(rows:JsonObject)=hash(JsonObject(rows.entries.sortedBy{it.key}.associate{(k,v)->
        k to JsonObject(v.jsonObject.entries.sortedBy{it.key}.associate{it.key to it.value})}).toString())
    private fun ledger()=ProtectedLinkedCompetitionResultLedger(db,::hash)
    private fun ordinary(http:HttpClient)=OwnerProtectedOrdinaryLedgerProof(db,SyncApi(http){"https://fixture.invalid"},http,{"https://fixture.invalid"},
        {_,_->AssistantMobileCredential("fixture_installation","fixture_secret")},{now})
    private suspend fun clean(){
        // Test fixture only: initial ordinary exchange already acknowledged.
        while(true){val q=db.syncDao().next(500);if(q.isEmpty())return;q.forEach{db.syncDao().sent(it.entity,it.rowId,it.updatedAt)}}
    }
    private suspend fun setup(){
        db=inMemoryPersonalkaDatabase()
        SettingsRepository(db){now}.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        clients=ClientRepository(db){now++}
        val client=clients.create(ClientDraft("Тестовый","Клиент"))
        val date=LocalDate(2024,2,1);val event=SwimEvent(SwimStyle.BACKSTROKE,100,50);val title="Synthetic linked race"
        val competition=clients.competitions.create(CompetitionDraft(title,date,event.poolM))
        clients.competitions.add(competition,listOf(client))
        val entry=assertNotNull(clients.competitions.row(competition).first()).participants.single().id
        clients.competitions.saveStart(entry,null,event.style,event.distanceM,9900,null,3)
        val start=assertNotNull(clients.competitions.row(competition).first()).participants.single().starts.single().id
        clean();now+=1000
        val c=assertNotNull(db.clientDao().client(client));val cmp=assertNotNull(db.competitionDao().competition(competition))
        val e=assertNotNull(db.competitionDao().entry(entry));val s=assertNotNull(db.competitionDao().start(start))
        r=AssistantLinkedCompetitionResultCreateRequest("linked_ledger_fixture","multi_linked_fixture",c.sync.coachId,
            client,7,c.sync.diaryRevision(),competition,8,cmp.sync.diaryRevision(),entry,9,e.sync.diaryRevision(),
            start,10,s.sync.diaryRevision(),Ids.newId(now),date,event,8765,title,now,now+300_000)
        bases=db.useWriterConnection{conn->conn.immediateTransaction{
            usePrepared("INSERT INTO sync_cas_mode(id,epoch) VALUES('owner',?)"){q->q.bindText(1,r.epoch);q.step()}
            listOf(DiaryRowRef("client",client) to 7L,DiaryRowRef("competition",competition) to 8L,
                DiaryRowRef("competition_entry",entry) to 9L,DiaryRowRef("competition_start",start) to 10L).map{(ref,seq)->
                DiaryCanonicalBase(ref,seq,assertNotNull(SyncOutbox.read(this,ref.entity,ref.id)))}
        }}
    }
    private fun canonical(intent:ProtectedLinkedCompetitionResultLedger.Intent)=JsonObject(intent.rows.mapValues{
        JsonObject(it.value.jsonObject+("updatedAt" to JsonPrimitive(r.issuedAt+500)))})
    private fun stamps()=listOf(
        ProtectedLinkedCompetitionResultLedger.Stamp(DiaryRowRef("competition_start",r.startId),12,r.startRevision.version.toLong()+1,r.issuedAt+500),
        ProtectedLinkedCompetitionResultLedger.Stamp(DiaryRowRef("result",r.resultId),13,1,r.issuedAt+500))

    @Test fun atomicPairIncomingCanonicalBeforeReceiptReplayAndNoOrdinaryLinkedCorrection():Unit=runBlocking{
        setup()
        val http=HttpClient(MockEngine{error("local proof must not send ordinary protected edits")})
        try{
            val ordinary=ordinary(http)
            assertNull(ledger().create(r,bases.dropLast(1)));assertEquals(0,db.syncDao().pending())
            val intent=assertNotNull(ledger().create(r,bases))
            assertEquals(2,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            assertTrue(ordinary.linkedOrdinaryPendingSafe())
            assertEquals(r.resultId,db.competitionDao().start(r.startId)?.resultId)
            val actual=canonical(intent)
            val stamps=stamps()
            // Server committed both; ordinary pull sees canonical before original command response/replay.
            db.useWriterConnection{conn->conn.immediateTransaction{
                for(a in stamps){
                    val change=buildJsonObject{put("entity",a.ref.entity);put("id",a.ref.id);put("seq",a.seq);put("version",a.version)
                        put("updated_at",a.updatedAt);put("deleted_at",JsonNull);put("protected_epoch",r.epoch);put("data",actual.getValue(a.ref.entity))}
                    assertTrue(ordinary.observe(this,change))
                    assertEquals(intent.rows[a.ref.entity],SyncOutbox.read(this,a.ref.entity,a.ref.id))
                }
            }}
            assertEquals(intent.rows,ledger().prepared(r)?.rows);assertEquals(2,db.syncDao().pending())
            assertNull(ledger().acknowledge(r,intent,stamps,actual,"0".repeat(64)));assertEquals(2,db.syncDao().pending())
            val a=assertNotNull(ledger().acknowledge(r,intent,stamps,actual,digest(actual)))
            assertEquals(a.digest,ledger().acceptedReceipt(r)?.digest);assertEquals(0,db.syncDao().pending())
            val current=stamps.map{DiaryCanonicalBase(it.ref,it.seq,actual.getValue(it.ref.entity).jsonObject)}
            val stamp="13|competition_start:${r.startId}:12|result:${r.resultId}:13"
            assertTrue(ordinary.primeProtectedLinkedResults(r.epoch,current))
            assertTrue(ordinary.matchesProtectedLinkedResultStamp(r.epoch,13,2,stamp))
            assertFalse(ordinary.primeProtectedLinkedResults(r.epoch,current.dropLast(1)))
            // Ordinary card/start correction of linked result is NOT standalone result CAS.
            now+=1000
            assertFailsWith<ProtectedLinkedEditConflict>{
                clients.competitions.saveStart(r.entryId,r.startId,r.event.style,r.event.distanceM,9900,r.timeCs+10,3)
            }
            assertEquals(0,db.syncDao().pending())
            // Synthetic historical old-app pending edit already on disk: new protection must preserve, not erase it.
            val oldStart=assertNotNull(db.competitionDao().start(r.startId))
            val oldResult=assertNotNull(db.trainingDao().result(r.resultId))
            db.competitionDao().upsertStart(oldStart.copy(resultCs=r.timeCs+10,sync=oldStart.sync.touched(now)))
            db.trainingDao().upsertResult(oldResult.copy(timeCs=r.timeCs+10,sync=oldResult.sync.touched(now)))
            assertEquals(2,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            assertFalse(ordinary.linkedOrdinaryPendingSafe())
            ordinary.flush("fixture_token","fixture_device")
            assertEquals(2,ordinary.conflictCount());assertEquals(2,db.syncDao().pending())
            assertEquals(r.timeCs+10,db.trainingDao().result(r.resultId)?.timeCs)
            assertEquals(r.timeCs+10,db.competitionDao().start(r.startId)?.resultCs)
            assertNull(ledger().acceptedReceipt(r))
        }finally{http.close();db.close()}
    }

    @Test fun newerLocalEditInOneRowKeepsBothOutboxAndWithholdsAck():Unit=runBlocking{
        setup()
        try{
            val intent=assertNotNull(ledger().create(r,bases));val canonical=canonical(intent)
            now+=100
            assertFailsWith<ProtectedLinkedEditConflict>{
                clients.results.save(ResultDraft(r.clientId,r.date,r.event,r.timeCs+20,ResultKind.COMPETITION,r.eventName),r.resultId)
            }
            val old=assertNotNull(db.trainingDao().result(r.resultId))
            db.trainingDao().upsertResult(old.copy(timeCs=r.timeCs+20,sync=old.sync.touched(now)))
            assertNull(ledger().acknowledge(r,intent,stamps(),canonical,digest(canonical)))
            assertEquals(r.timeCs+20,db.trainingDao().result(r.resultId)?.timeCs)
            assertEquals(r.timeCs,db.competitionDao().start(r.startId)?.resultCs)
            assertEquals(2,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            assertNull(ledger().acceptedReceipt(r));assertNull(ledger().prepared(r))
        }finally{db.close()}
    }

    @Test fun guardedUnshadowedParentPendingNeverLwwOverwritten():Unit=runBlocking{
        setup()
        val http=HttpClient(MockEngine{error("guarded dependency proof has no network")})
        try{
            val ordinary=ordinary(http)
            val intent=assertNotNull(ledger().create(r,bases));val canonical=canonical(intent)
            assertNotNull(ledger().acknowledge(r,intent,stamps(),canonical,digest(canonical)))
            val parentBase=bases.single{it.ref.entity=="competition"}.row
            now+=1000
            assertFailsWith<ProtectedLinkedEditConflict>{
                clients.competitions.update(r.competitionId,CompetitionDraft("Edited synthetic race",r.date,r.event.poolM))
            }
            assertEquals(0,db.syncDao().pending())
            // Synthetic already-pending legacy compound edit, not a bypass in an ordinary repository.
            val parent=assertNotNull(db.competitionDao().competition(r.competitionId))
            val result=assertNotNull(db.trainingDao().result(r.resultId))
            db.competitionDao().upsertCompetition(parent.copy(name="Edited synthetic race",sync=parent.sync.touched(now)))
            db.trainingDao().upsertResult(result.copy(eventName="Edited synthetic race",sync=result.sync.touched(now)))
            assertFalse(ordinary.linkedOrdinaryPendingSafe())
            // Server protected_conflict on dependency's ordinary push: retain local pending, no fake base.
            db.useWriterConnection{conn->conn.immediateTransaction{
                val change=buildJsonObject{put("entity","competition");put("id",r.competitionId);put("seq",8);put("data",parentBase)}
                // Even if ordinary pull sees the guarded dependency before protected_conflict reply, capture it.
                assertTrue(ordinary.observe(this,change))
                assertTrue(ordinary.unknownConflict(this,"competition",r.competitionId))
            }}
            assertEquals("Edited synthetic race",db.competitionDao().competition(r.competitionId)?.name)
            assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            assertEquals(2,db.syncDao().pending())
        }finally{http.close();db.close()}
    }

    @Test fun secondDeviceRegistryRequiresBothProtectedMarkersForLocallyLinkedResult():Unit=runBlocking{
        setup()
        val http=HttpClient(MockEngine{error("registry primer has no network")})
        try{
            // Existing ordinary linked result + start, representing a clean second device after canonical pull.
            clients.competitions.saveStart(r.entryId,r.startId,r.event.style,r.event.distanceM,9900,r.timeCs,3)
            clean()
            val linked=assertNotNull(db.competitionDao().start(r.startId)?.resultId)
            val actual=db.useWriterConnection{conn->conn.immediateTransaction{
                listOf(DiaryRowRef("competition_start",r.startId) to 12L,DiaryRowRef("result",linked) to 13L).map{(ref,seq)->
                    DiaryCanonicalBase(ref,seq,assertNotNull(SyncOutbox.read(this,ref.entity,ref.id)))}
            }}
            val ordinary=ordinary(http)
            assertFalse(ordinary.primeProtectedLinkedResults(r.epoch,actual.filter{it.ref.entity=="result"}))
            assertTrue(ordinary.primeProtectedLinkedResults(r.epoch,actual))
            assertTrue(ordinary.matchesProtectedLinkedResultStamp(r.epoch,13,2,"13|competition_start:${r.startId}:12|result:$linked:13"))
            assertEquals(0,db.syncDao().pending())
        }finally{http.close();db.close()}
    }

    @Test fun ordinaryStructuralGuardBlocksWholeDomainBeforeMutationButBenignOtherOperationsWork():Unit=runBlocking{
        setup()
        try{
            val intent=assertNotNull(ledger().create(r,bases));val canonical=canonical(intent)
            assertNotNull(ledger().acknowledge(r,intent,stamps(),canonical,digest(canonical)))
            val other=clients.create(ClientDraft("Другой","Тест"));clean();now+=1000
            val start=assertNotNull(db.competitionDao().start(r.startId))
            val result=assertNotNull(db.trainingDao().result(r.resultId))
            val competition=assertNotNull(db.competitionDao().competition(r.competitionId))
            val entry=assertNotNull(db.competitionDao().entry(r.entryId))
            val client=assertNotNull(db.clientDao().client(r.clientId))
            val otherClient=assertNotNull(db.clientDao().client(other))
            assertFailsWith<ProtectedLinkedEditConflict>{clients.competitions.update(r.competitionId,CompetitionDraft("Different synthetic title",r.date,r.event.poolM))}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.competitions.delete(r.competitionId)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.competitions.remove(r.entryId)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.competitions.deleteStart(r.startId)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.competitions.saveStart(r.entryId,r.startId,r.event.style,r.event.distanceM,9900,r.timeCs+1,3)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.competitions.saveStart(r.entryId,null,r.event.style,r.event.distanceM,null,r.timeCs+2,null)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.results.save(ResultDraft(r.clientId,r.date,r.event,r.timeCs+1,ResultKind.COMPETITION,r.eventName),r.resultId)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.results.delete(r.resultId)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.erase(r.clientId)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.merge(r.clientId,other)}
            assertFailsWith<ProtectedLinkedEditConflict>{clients.merge(other,r.clientId)}
            assertEquals(start,db.competitionDao().start(r.startId));assertEquals(result,db.trainingDao().result(r.resultId))
            assertEquals(competition,db.competitionDao().competition(r.competitionId));assertEquals(entry,db.competitionDao().entry(r.entryId))
            assertEquals(client,db.clientDao().client(r.clientId));assertEquals(otherClient,db.clientDao().client(other))
            assertEquals(0,db.syncDao().pending())
            assertEquals(1,db.competitionDao().startRowsOf(r.entryId).size)
            // Benign venue update and unrelated client deletion are ordinary, not blanket owner lock.
            clients.competitions.update(r.competitionId,CompetitionDraft(r.eventName,r.date,r.event.poolM,"Synthetic venue"))
            assertEquals("Synthetic venue",db.competitionDao().competition(r.competitionId)?.place)
            assertEquals(result,db.trainingDao().result(r.resultId))
            clients.erase(other)
            assertNull(db.clientDao().client(other))
            assertNotNull(db.clientDao().client(r.clientId))
        }finally{db.close()}
    }

    @Test fun wholePushUpgradeRefusalRetainsUntouchedOrdinaryPendingAndExactSecureHeader():Unit=runBlocking{
        setup()
        var admitted=false
        var pulls=0
        val safeClient=clients.create(ClientDraft("Новый","Тест"))
        val before=db.syncDao().next(20)
        assertEquals(1,before.size)
        val secure=HttpClient(MockEngine { request ->
            assertTrue(request.url.toString().endsWith("/api/v1/sync/push"))
            assertEquals("protected_linked_ordinary_v1",request.headers["X-Personalka-Linked-Ordinary-Capability"])
            assertEquals("fixture_installation",request.headers["X-Personalka-Installation"])
            assertEquals("fixture_secret",request.headers["X-Personalka-Installation-Secret"])
            val headers=headersOf(HttpHeaders.ContentType,"application/json")
            if(!admitted)respond("""{"code":"linked_upgrade_required","message":"Synthetic recovery required"}""",HttpStatusCode.Conflict,headers)
            else respond("""{"results":[{"status":"accepted"}]}""",HttpStatusCode.OK,headers)
        })
        val normal=HttpClient(MockEngine { request ->
            assertTrue(request.url.toString().contains("/api/v1/sync/pull"))
            assertNull(request.headers["X-Personalka-Installation-Secret"])
            pulls++
            respond("""{"changes":[],"last_seq":0,"has_more":false,"purged_seq":0}""",HttpStatusCode.OK,headersOf(HttpHeaders.ContentType,"application/json"))
        })
        try{
            val ordinary=ordinary(secure)
            val prefs=MemoryPrefs().apply{
                putBoolean(SyncRepository.CONNECTED,true);putString(SyncRepository.OWNER,"fixture@example.invalid")
                putString(SyncRepository.SINCE,"0");putString(SyncRepository.SCHEMA,SyncRules.SCHEMA_VERSION.toString())
            }
            val sync=SyncRepository(db,SyncApi(normal){"https://fixture.invalid"},MemoryTokens("fixture_token"),prefs,
                owner={"fixture@example.invalid"},protectedOrdinary=ordinary){now}
            assertFalse(sync.sync())
            assertEquals(SyncProblem.UPDATE_REQUIRED,sync.state.value.problem)
            assertTrue(sync.state.value.error.orEmpty().contains("LINKED_UPGRADE_REQUIRED"))
            assertEquals(before,db.syncDao().next(20));assertEquals(0,ordinary.conflictCount());assertEquals(0,pulls)
            // Model explicit server admission of same bound updated device; no local queue rewrite/re-admission hack.
            admitted=true
            assertTrue(sync.sync())
            assertEquals(0,db.syncDao().pending());assertEquals(1,pulls)
            assertNotNull(db.clientDao().client(safeClient))
        }finally{normal.close();secure.close();db.close()}
    }

    @Test fun ordinaryStandaloneCasAndAckUseLinkedAdmissionAndDeniedAckIsRetained():Unit=runBlocking{
        setup()
        var allowAck=false
        var writes=0
        var acks=0
        var op=""
        val event=SwimEvent(SwimStyle.FREESTYLE,50,25)
        val date=LocalDate(2024,1,1)
        clients.results.save(ResultDraft(r.clientId,date,event,4567,ResultKind.COMPETITION,"Synthetic standalone"))
        val result=db.trainingDao().resultsOf(r.clientId).single()
        clean();now+=1000
        val base=db.useWriterConnection{conn->conn.immediateTransaction{assertNotNull(SyncOutbox.read(this,"result",result.id))}}
        val secure=HttpClient(MockEngine{request->
            assertEquals("protected_linked_ordinary_v1",request.headers["X-Personalka-Linked-Ordinary-Capability"])
            assertEquals("fixture_installation",request.headers["X-Personalka-Installation"])
            assertEquals("fixture_secret",request.headers["X-Personalka-Installation-Secret"])
            val payload=Json.parseToJsonElement((request.body as TextContent).text).jsonObject
            assertEquals("protected_ordinary_cas_result_v1",payload.getValue("capability").jsonPrimitive.content)
            val headers=headersOf(HttpHeaders.ContentType,"application/json")
            if(request.url.toString().endsWith("/write")){
                writes++;op=payload.getValue("operation_id").jsonPrimitive.content
                respond(buildJsonObject{put("status","accepted");put("operation_id",op);put("seq",20);put("version",2);put("updated_at",now+500)}.toString(),HttpStatusCode.OK,headers)
            }else{
                assertTrue(request.url.toString().endsWith("/ack"));acks++
                assertEquals(op,payload.getValue("operation_id").jsonPrimitive.content)
                if(!allowAck)respond("""{"code":"linked_upgrade_required","message":"Synthetic recovery required"}""",HttpStatusCode.Conflict,headers)
                else respond(buildJsonObject{put("status","acknowledged");put("operation_id",op);put("seq",20)}.toString(),HttpStatusCode.OK,headers)
            }
        })
        try{
            val ordinary=ordinary(secure)
            assertTrue(ordinary.primeProtectedResults(r.epoch,listOf(DiaryCanonicalBase(DiaryRowRef("result",result.id),15,base))))
            // Unlinked ordinary time correction remains available; this is not a linked start correction.
            clients.results.save(ResultDraft(r.clientId,date,event,4500,ResultKind.COMPETITION,"Synthetic standalone"),result.id)
            ordinary.flush("fixture_token","fixture_device")
            assertEquals(1,writes);assertEquals(1,acks)
            assertEquals(0,db.syncDao().pending())
            assertEquals(4500,db.trainingDao().result(result.id)?.timeCs)
            assertEquals(1,ordinary.pendingReceiptAcknowledgements())
            // Server denied receipt ACK, so it remains until an exact later admission.
            allowAck=true
            ordinary.flush("fixture_token","fixture_device")
            assertEquals(1,writes);assertEquals(2,acks)
            assertEquals(0,ordinary.pendingReceiptAcknowledgements())
        }finally{secure.close();db.close()}
    }
}
