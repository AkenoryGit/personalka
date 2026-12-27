package com.akenory.personalka.data.assistant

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

/** Synthetic Room, real CompetitionRepository and ordinary result card readback. */
class AssistantLinkedCompetitionResultCreateProofTest {
    private lateinit var db:PersonalkaDatabase
    private lateinit var clients:ClientRepository
    private lateinit var proof:AssistantLinkedCompetitionResultCreateProof
    private lateinit var client:String
    private lateinit var competition:String
    private lateinit var entry:String
    private lateinit var start:String
    private var now=ClubTime.toMillis(LocalDateTime(2024,2,20,12,0))
    private val date=LocalDate(2024,2,1)
    private val event=SwimEvent(SwimStyle.BACKSTROKE,100,50)
    private val title="Synthetic linked race"
    private val time=8765

    private suspend fun clean(){
        // Disposable fixture: represents initial acknowledged sync; production never discards pending.
        while(true){val q=db.syncDao().next(500);if(q.isEmpty())return;q.forEach{db.syncDao().sent(it.entity,it.rowId,it.updatedAt)}}
    }
    private suspend fun setup(){
        db=inMemoryPersonalkaDatabase()
        SettingsRepository(db){now}.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        clients=ClientRepository(db){now++}
        client=clients.create(ClientDraft("Тестовый","Клиент"))
        competition=clients.competitions.create(CompetitionDraft(title,date,event.poolM))
        clients.competitions.add(competition,listOf(client))
        entry=assertNotNull(clients.competitions.row(competition).first()).participants.single().id
        // Existing ordinary persisted race, including nonempty entry time and prior place; only result is blank.
        clients.competitions.saveStart(entry,null,event.style,event.distanceM,9900,null,3)
        start=assertNotNull(clients.competitions.row(competition).first()).participants.single().starts.single().id
        clean();now+=1000
        proof=AssistantLinkedCompetitionResultCreateProof(db){now}
    }
    private suspend fun request():AssistantLinkedCompetitionResultCreateRequest{
        val c=assertNotNull(db.clientDao().client(client));val cmp=assertNotNull(db.competitionDao().competition(competition))
        val e=assertNotNull(db.competitionDao().entry(entry));val s=assertNotNull(db.competitionDao().start(start))
        return AssistantLinkedCompetitionResultCreateRequest("linked_fixture_command","multi_linked_fixture",c.sync.coachId,
            client,7,c.sync.diaryRevision(),competition,8,cmp.sync.diaryRevision(),entry,9,e.sync.diaryRevision(),
            start,10,s.sync.diaryRevision(),Ids.newId(now),date,event,time,title,now,now+300_000)
    }
    private suspend fun refused(r:AssistantLinkedCompetitionResultCreateRequest)=
        assertIs<AssistantLinkedCompetitionResultCreateLocalResult.Refused>(proof.applyConfirmed(r)).reason

    @Test fun trueLinkedPathPreviewRollbackThenAtomicTwoRows():Unit=runBlocking{
        setup()
        try{
            val r=request()
            val oldStart=assertNotNull(db.competitionDao().start(start))
            val oldCompetition=db.competitionDao().competition(competition)
            val oldEntry=db.competitionDao().entry(entry)
            val oldClient=db.clientDao().client(client)
            assertIs<AssistantLinkedCompetitionResultCreateLocalResult.Ready>(proof.preview(r))
            assertEquals(oldStart,db.competitionDao().start(start))
            assertNull(db.trainingDao().result(r.resultId));assertEquals(0,db.syncDao().pending())
            now+=100
            assertIs<AssistantLinkedCompetitionResultCreateLocalResult.Applied>(proof.applyConfirmed(r))
            val after=assertNotNull(db.competitionDao().start(start))
            assertEquals(oldStart.copy(sync=oldStart.sync.touched(now),resultCs=time,resultId=r.resultId),after)
            val visible=assertNotNull(clients.competitions.row(competition).first()).participants.single().starts.single()
            assertEquals(r.resultId,visible.resultId);assertEquals(time,visible.resultCs)
            assertEquals(9900,visible.entryCs);assertEquals(3,visible.place)
            val card=clients.results.results(client).first().single()
            assertEquals(r.resultId,card.id);assertEquals(event,card.event);assertEquals(date,card.date)
            assertEquals(ResultKind.COMPETITION,card.kind);assertEquals(title,card.eventName);assertEquals(time,card.timeCs)
            assertEquals(oldCompetition,db.competitionDao().competition(competition));assertEquals(oldEntry,db.competitionDao().entry(entry))
            assertEquals(oldClient,db.clientDao().client(client))
            assertEquals(setOf("competition_start" to start,"result" to r.resultId),db.syncDao().next(3).map{it.entity to it.rowId}.toSet())
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.STALE_REVISION,refused(r))
            assertEquals(1,clients.results.results(client).first().size)
        }finally{db.close()}
    }

    @Test fun legacyTimeOnlyOrDanglingResultIdNeverOverwritten():Unit=runBlocking{
        setup()
        try{
            val before=assertNotNull(db.competitionDao().start(start))
            // Legacy persisted resultCs without link, not a new blank result.
            val legacy=before.copy(resultCs=9988,sync=before.sync.touched(now))
            db.competitionDao().upsertStart(legacy);clean();now+=1000
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.EXISTING_RESULT,refused(request()))
            assertEquals(legacy,db.competitionDao().start(start));assertTrue(clients.results.results(client).first().isEmpty())
            // Persisted dangling ID: even if result row is missing/deleted, do not silently relink.
            val dangling=legacy.copy(resultCs=null,resultId=Ids.newId(now),sync=legacy.sync.touched(now))
            db.competitionDao().upsertStart(dangling);clean();now+=1000
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.EXISTING_RESULT,refused(request()))
            assertEquals(dangling,db.competitionDao().start(start));assertEquals(0,db.syncDao().pending())
        }finally{db.close()}
    }

    @Test fun sameEventStandaloneResultOrTombstoneAndDuplicateStartAreAmbiguous():Unit=runBlocking{
        setup()
        try{
            clients.results.save(ResultDraft(client,date,event,9080,ResultKind.COMPETITION,"Another synthetic event"))
            val prior=clients.results.results(client).first().single()
            clean();now+=1000
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.AMBIGUOUS_RESULT,refused(request()))
            clients.results.delete(prior.id);clean();now+=1000
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.AMBIGUOUS_RESULT,refused(request()))
            assertNull(db.competitionDao().start(start)?.resultId)
        }finally{db.close()}
        setup()
        try{
            clients.competitions.saveStart(entry,null,event.style,event.distanceM,null,null,null)
            clean();now+=1000
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.AMBIGUOUS_RESULT,refused(request()))
            assertTrue(clients.results.results(client).first().isEmpty());assertEquals(0,db.syncDao().pending())
        }finally{db.close()}
    }

    @Test fun staleForeignAndPendingAcrossDependenciesRefuseWithoutEffect():Unit=runBlocking{
        setup()
        try{
            val r=request()
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH,refused(r.copy(localCoachId="different_coach")))
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.MISSING,refused(r.copy(clientId="different_client")))
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.STALE_REVISION,refused(r.copy(competitionRevision=r.competitionRevision.copy(version=r.competitionRevision.version+1))))
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.STALE_REVISION,refused(r.copy(entryRevision=r.entryRevision.copy(version=r.entryRevision.version+1))))
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.INVALID_LINK,refused(r.copy(eventName="Different synthetic title")))
            clients.create(ClientDraft("Другой","Тест"));val q=db.syncDao().next(500)
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.LOCAL_PENDING,refused(r));assertEquals(q,db.syncDao().next(500));clean()
            val old=assertNotNull(db.competitionDao().start(start))
            val foreign=old.copy(sync=old.sync.copy(coachId="different_coach"))
            db.competitionDao().upsertStart(foreign);clean();now+=1000
            assertEquals(AssistantLinkedCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH,refused(request()))
            assertEquals(foreign,db.competitionDao().start(start));assertEquals(0,db.syncDao().pending())
        }finally{db.close()}
    }
}
