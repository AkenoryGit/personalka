package com.akenory.personalka.data.sync

import androidx.room3.useWriterConnection
import androidx.room3.immediateTransaction
import com.akenory.personalka.data.assistant.diaryRevision
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.results.ResultDraft
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.assistant.AssistantCompetitionResultCreateRequest
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.model.ResultKind
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.coroutines.runBlocking
import com.akenory.personalka.domain.assistant.DiaryRowRef
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.security.MessageDigest
import kotlin.test.*

class ProtectedResultCreateLedgerTest {
    private lateinit var db:PersonalkaDatabase
    private lateinit var r:AssistantCompetitionResultCreateRequest
    private lateinit var client:JsonObject
    private lateinit var repo:ClientRepository
    private var now=ClubTime.toMillis(LocalDateTime(2024,2,20,12,0))
    private fun hash(text:String)=MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
    private fun digest(row:JsonObject)=hash(JsonObject(row.entries.sortedBy{it.key}.associate{it.key to it.value}).toString())
    private fun ledger()=ProtectedResultCreateLedger(db,::hash)
    private suspend fun setup() {
        db=inMemoryPersonalkaDatabase()
        SettingsRepository(db){now}.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        repo=ClientRepository(db){now++}
        val id=repo.create(ClientDraft("Тестовый","Клиент"))
        while(true){val rows=db.syncDao().next(500);if(rows.isEmpty())break;rows.forEach{db.syncDao().sent(it.entity,it.rowId,it.updatedAt)}}
        now+=1000
        val c=assertNotNull(db.clientDao().client(id))
        r=AssistantCompetitionResultCreateRequest("result_fixture_command","multi_result_fixture",c.sync.coachId,id,7,c.sync.diaryRevision(),
            Ids.newId(now),LocalDate(2024,2,1),SwimEvent(SwimStyle.BACKSTROKE,100,50),8765,"Synthetic event A",now,now+300_000)
        // Simulate already admitted owner epoch; no server or production.
        client=db.useWriterConnection{conn->conn.immediateTransaction{
            usePrepared("INSERT INTO sync_cas_mode(id,epoch) VALUES('owner',?)"){s->s.bindText(1,r.epoch);s.step()}
            assertNotNull(SyncOutbox.read(this,"client",id))
        }}
    }
    private fun canonical(intent:ProtectedResultCreateLedger.Intent)=JsonObject(intent.row+("updatedAt" to JsonPrimitive(now+500)))
    @Test fun reservedCreateHiddenFromOrdinaryPushAndExactReceiptReplay():Unit=runBlocking{
        setup()
        try{
            assertNull(ledger().create(r,r.clientSequence+1,client))
            assertNull(db.trainingDao().result(r.resultId));assertEquals(0,db.syncDao().pending())
            val intent=assertNotNull(ledger().create(r,r.clientSequence,client))
            assertEquals(r.issuedAt,db.trainingDao().result(r.resultId)?.sync?.createdAt)
            assertEquals(1,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            // New ledger instance represents restart. No duplicate insertion on retry.
            assertEquals(intent.row,ledger().prepared(r)?.row)
            assertNull(ledger().create(r,r.clientSequence,client))
            val canonical=canonical(intent)
            assertNull(ledger().acknowledge(r,intent,12,now+500,canonical,"0".repeat(64)))
            assertEquals(1,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            val a=assertNotNull(ledger().acknowledge(r,intent,12,now+500,canonical,digest(canonical)))
            assertEquals(12L,a.seq);assertEquals(0,db.syncDao().pending())
            assertEquals(now+500,db.trainingDao().result(r.resultId)?.sync?.updatedAt)
            assertEquals(a.digest,ledger().acceptedReceipt(r)?.digest)
            assertNull(ledger().prepared(r))
            // A normal card time correction queues, keeps its canonical predecessor, and is never generic push.
            now+=1000
            repo.results.save(ResultDraft(r.clientId,r.date,r.event,r.timeCs+10,ResultKind.COMPETITION,r.eventName),r.resultId)
            assertEquals(1,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            assertNull(ledger().acceptedReceipt(r))
        }finally{db.close()}
    }
    @Test fun newerLocalEditBeforeReceiptIsNeverCleared():Unit=runBlocking{
        setup()
        try{
            val intent=assertNotNull(ledger().create(r,r.clientSequence,client))
            val canonical=canonical(intent)
            now+=100
            repo.results.save(ResultDraft(r.clientId,r.date,r.event,r.timeCs+20,ResultKind.COMPETITION,r.eventName),r.resultId)
            assertNull(ledger().acknowledge(r,intent,12,r.issuedAt+500,canonical,digest(canonical)))
            assertEquals(r.timeCs+20,db.trainingDao().result(r.resultId)?.timeCs)
            assertEquals(1,db.syncDao().pending());assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            assertNull(ledger().acceptedReceipt(r))
            assertNull(ledger().prepared(r))
        }finally{db.close()}
    }

    @Test fun exactPassiveRegistryPrimesMissingShadowButRejectsMismatchAndPending():Unit=runBlocking{
        setup()
        val http=HttpClient(MockEngine{error("registry primer has no network")})
        try{
            repo.results.save(ResultDraft(r.clientId,r.date,r.event,r.timeCs,ResultKind.COMPETITION,r.eventName))
            val saved=db.trainingDao().resultsOf(r.clientId).single()
            val out=db.syncDao().next(10).single()
            db.syncDao().sent(out.entity,out.rowId,out.updatedAt)
            val row=db.useWriterConnection{conn->conn.immediateTransaction{assertNotNull(SyncOutbox.read(this,"result",saved.id))}}
            val base=DiaryCanonicalBase(DiaryRowRef("result",saved.id),15,row)
            val ordinary=OwnerProtectedOrdinaryLedgerProof(db,SyncApi(http){"https://fixture.invalid"},http,{"https://fixture.invalid"},
                {_,_->null},{now})
            assertFalse(ordinary.primeProtectedResults(r.epoch,listOf(DiaryCanonicalBase(base.ref,15,JsonObject(row+("timeCs" to JsonPrimitive(1)))))))
            assertTrue(ordinary.primeProtectedResults(r.epoch,listOf(base)))
            assertTrue(ordinary.primeProtectedResults(r.epoch,listOf(base)))
            val stamp="90|${saved.id}:15"
            assertTrue(ordinary.matchesProtectedResultStamp(r.epoch,90,1,stamp))
            assertFalse(ordinary.matchesProtectedResultStamp(r.epoch,91,1,stamp))
            assertFalse(ordinary.matchesProtectedResultStamp(r.epoch,90,0,stamp))
            assertFalse(ordinary.primeProtectedResults(r.epoch,listOf(DiaryCanonicalBase(base.ref,16,row))))
            assertFalse(ordinary.primeProtectedResults(r.epoch,emptyList()))
            assertEquals(saved,db.trainingDao().result(saved.id))
            now+=1000
            repo.results.save(ResultDraft(r.clientId,r.date,r.event,r.timeCs+10,ResultKind.COMPETITION,r.eventName),saved.id)
            assertFalse(ordinary.primeProtectedResults(r.epoch,listOf(base)))
            assertFalse(ordinary.matchesProtectedResultStamp(r.epoch,90,1,stamp))
            assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            assertEquals(r.timeCs+10,db.trainingDao().result(saved.id)?.timeCs)
        }finally{http.close();db.close()}
    }

    /** Ordinary pull can see the server commit before worker receipt replay (process/network loss).
     * It must not move the local pending intent into conflict, rewrite it or clear its outbox. */
    @Test fun incomingCanonicalBeforeReceiptReplayRetainsImmutableLocalIntent():Unit=runBlocking{
        setup()
        val http=HttpClient(MockEngine{error("local receive proof has no network")})
        try{
            val intent=assertNotNull(ledger().create(r,r.clientSequence,client))
            val row=canonical(intent)
            val ordinary=OwnerProtectedOrdinaryLedgerProof(db,SyncApi(http){"https://fixture.invalid"},http,{"https://fixture.invalid"},
                {_,_->null},{now})
            val change=buildJsonObject{
                put("entity","result");put("id",r.resultId);put("seq",12);put("version",1)
                put("updated_at",now+500);put("deleted_at",JsonNull);put("protected_epoch",r.epoch);put("data",row)
            }
            db.useWriterConnection{conn->conn.immediateTransaction{
                assertTrue(ordinary.observe(this,change))
                assertEquals(intent.row,SyncOutbox.read(this,"result",r.resultId))
            }}
            assertEquals(1,db.syncDao().pending())
            assertTrue(db.syncDao().nextUnreserved(50).isEmpty())
            // New ledger instance means the immutable local request is reconstructed from durable state.
            assertEquals(intent.row,ledger().prepared(r)?.row)
            assertNotNull(ledger().acknowledge(r,intent,12,now+500,row,digest(row)))
            assertNotNull(ledger().acceptedReceipt(r))
            assertEquals(0,db.syncDao().pending())
            assertEquals(now+500,db.trainingDao().result(r.resultId)?.sync?.updatedAt)
        }finally{http.close();db.close()}
    }
}
