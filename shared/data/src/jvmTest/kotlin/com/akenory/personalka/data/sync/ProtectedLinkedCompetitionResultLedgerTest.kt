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
            clients.competitions.saveStart(r.entryId,r.startId,r.event.style,r.event.distanceM,9900,r.timeCs+10,3)
            assertEquals(2,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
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
            clients.results.save(ResultDraft(r.clientId,r.date,r.event,r.timeCs+20,ResultKind.COMPETITION,r.eventName),r.resultId)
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
            clients.competitions.update(r.competitionId,CompetitionDraft("Edited synthetic race",r.date,r.event.poolM))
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
}
