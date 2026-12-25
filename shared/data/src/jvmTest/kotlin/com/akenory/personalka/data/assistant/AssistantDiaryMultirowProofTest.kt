package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.training.TrainingDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

/** Real Room and DiaryRepository domain rows; all names/data synthetic. No network or production permission. */
class AssistantDiaryMultirowProofTest{
    private lateinit var db:PersonalkaDatabase
    private lateinit var calendar:CalendarRepository
    private lateinit var settings:SettingsRepository
    private lateinit var proof:AssistantDiaryMultirowProof
    private lateinit var client:String
    private lateinit var source:String
    private var next:String?=null
    private var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))

    private suspend fun training(start:LocalDateTime,plan:String=""):String{
        val pt=settings.types.first().single{it.shortName=="ПТ"}.id
        val place=settings.places.first().single{it.shortName=="ББ"}.id
        return assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(start,pt,listOf(client),null,place,50,null,plan))).createdId)
    }
    private suspend fun clean(){
        // Synthetic fixture models successful initial sync. Never called by proof or production.
        while(true){
            val q=db.syncDao().next(500);if(q.isEmpty())return
            q.forEach{db.syncDao().sent(it.entity,it.rowId,it.updatedAt)}
        }
    }
    private suspend fun setup(withNext:Boolean=true){
        db=inMemoryPersonalkaDatabase()
        settings=SettingsRepository(db){now}
        settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        calendar=CalendarRepository(db){now};calendar.reminders.saveDiary(true)
        client=ClientRepository(db){now++}.create(ClientDraft("Тестовый","Клиент"))
        source=training(LocalDateTime(2026,12,26,13,0),"Original planned text")
        next=if(withNext)training(LocalDateTime(2026,12,27,13,0))else null
        now+=1000;calendar.cards.closeEnded()
        assertEquals(TrainingStatus.DONE,db.trainingDao().training(source)?.status)
        assertEquals(ParticipationStatus.ATTENDED,db.trainingDao().participationsOf(source).single().status)
        clean()
        now+=1000
        proof=AssistantDiaryMultirowProof(db,calendar){now}
    }
    private suspend fun request(behavior:String?="Observed behavior",plan:String?="Next plan"):AssistantDiaryRequest{
        val t=assertNotNull(db.trainingDao().training(source));val p=db.trainingDao().participationsOf(source).single()
        val target:DiaryNextTarget?=if(plan==null)null else if(next!=null){
            val id=assertNotNull(next);val row=assertNotNull(db.trainingDao().training(id));DiaryNextTarget.Training(id,row.sync.diaryRevision(),row.start)
        }else DiaryNextTarget.Client(client,assertNotNull(db.clientDao().client(client)).sync.diaryRevision())
        return AssistantDiaryRequest("fixture_diary_command",t.sync.coachId,source,client,p.id,t.sync.diaryRevision(),p.sync.diaryRevision(),t.start,
            "Observed activity",behavior,plan,target,now,now+300_000)
    }

    @Test fun trueDomainThreeRowsPreviewRollbackThenAtomicCreate():Unit=runBlocking{
        setup()
        try{
            val req=request()
            val oldT=assertNotNull(db.trainingDao().training(source));val oldP=db.trainingDao().participationsOf(source).single()
            val oldNext=assertNotNull(db.trainingDao().training(assertNotNull(next)))
            val oldC=assertNotNull(db.clientDao().client(client))
            val expected=setOf(DiaryRowRef("training",source),DiaryRowRef("participation",oldP.id),DiaryRowRef("training",oldNext.id))
            val preview=assertIs<AssistantDiaryLocalResult.Ready>(proof.preview(req));assertEquals(expected,preview.rows)
            assertEquals(oldT,db.trainingDao().training(source));assertEquals(oldP,db.trainingDao().participationsOf(source).single())
            assertEquals(oldNext,db.trainingDao().training(oldNext.id));assertEquals(oldC,db.clientDao().client(client));assertEquals(0,db.syncDao().pending())
            val result=assertIs<AssistantDiaryLocalResult.Applied>(proof.applyConfirmed(req));assertEquals(expected,result.revisions.keys)
            val t=assertNotNull(db.trainingDao().training(source));val p=db.trainingDao().participationsOf(source).single()
            val n=assertNotNull(db.trainingDao().training(oldNext.id))
            assertEquals("Observed activity",t.fact);assertEquals("Observed behavior",p.behavior);assertEquals("Next plan",n.plan)
            assertEquals("Original planned text",t.plan);assertEquals(source,n.planCarriedFromId);assertEquals("Next plan",n.planCarriedText)
            assertEquals(oldT,t.copy(fact=oldT.fact,sync=oldT.sync));assertEquals(oldP,p.copy(behavior=oldP.behavior,sync=oldP.sync))
            assertEquals(oldNext,n.copy(plan=oldNext.plan,planCarriedFromId=oldNext.planCarriedFromId,planCarriedText=oldNext.planCarriedText,sync=oldNext.sync))
            assertEquals(oldC,db.clientDao().client(client))
            assertEquals(expected,db.syncDao().next(5).map{DiaryRowRef(it.entity,it.rowId)}.toSet())
            assertEquals(AssistantDiaryRefusal.STALE_REVISION,assertIs<AssistantDiaryLocalResult.Refused>(proof.applyConfirmed(req)).reason)
            assertEquals(t,db.trainingDao().training(source))
        }finally{db.close()}
    }

    @Test fun noNextStoresPendingPlanInOwnClientAndOmittedBehaviorIsPreserved():Unit=runBlocking{
        setup(false)
        try{
            calendar.diaries.saveBehavior(source,client,"Existing behavior");clean();now+=1000
            val oldP=db.trainingDao().participationsOf(source).single()
            val req=request(behavior=null)
            val expected=setOf(DiaryRowRef("training",source),DiaryRowRef("client",client))
            assertEquals(expected,assertIs<AssistantDiaryLocalResult.Ready>(proof.preview(req)).rows)
            assertNull(db.clientDao().client(client)?.pendingPlan)
            assertEquals(expected,assertIs<AssistantDiaryLocalResult.Applied>(proof.applyConfirmed(req)).revisions.keys)
            assertEquals("Next plan",db.clientDao().client(client)?.pendingPlan)
            assertEquals(oldP,db.trainingDao().participationsOf(source).single())
            assertEquals("Observed activity",db.trainingDao().training(source)?.fact)
            assertEquals(expected,db.syncDao().next(5).map{DiaryRowRef(it.entity,it.rowId)}.toSet())
        }finally{db.close()}
    }

    @Test fun existingTextAndWrongClientRefuseWithoutOverwriting():Unit=runBlocking{
        setup()
        try{
            val req=request()
            assertEquals(AssistantDiaryRefusal.UNSUPPORTED,assertIs<AssistantDiaryLocalResult.Refused>(
                proof.applyConfirmed(req.copy(clientId="foreign-client"))).reason)
            calendar.diaries.saveFact(source,"Existing fact");clean();now+=1000
            val before=assertNotNull(db.trainingDao().training(source))
            val existing=request()
            assertEquals(AssistantDiaryRefusal.EXISTING_TEXT,assertIs<AssistantDiaryLocalResult.Refused>(proof.applyConfirmed(existing)).reason)
            assertEquals(before,db.trainingDao().training(source));assertEquals(0,db.syncDao().pending())
        }finally{db.close()}
    }

    @Test fun earlierNextTargetAndLocalPendingCauseRefusalBeforeAnyRowChanges():Unit=runBlocking{
        setup()
        try{
            val req=request()
            now+=1000
            val earlier=training(LocalDateTime(2026,12,26,18,0))
            val q=db.syncDao().next(10)
            assertEquals(AssistantDiaryRefusal.LOCAL_PENDING,assertIs<AssistantDiaryLocalResult.Refused>(proof.applyConfirmed(req)).reason)
            assertEquals(q,db.syncDao().next(10));assertNull(db.trainingDao().training(source)?.fact)
            clean();now+=1000
            assertEquals(AssistantDiaryRefusal.CHANGED_NEXT_TARGET,assertIs<AssistantDiaryLocalResult.Refused>(proof.applyConfirmed(req)).reason)
            assertNull(db.trainingDao().training(source)?.fact);assertNull(db.trainingDao().training(earlier)?.plan);assertNull(db.trainingDao().training(assertNotNull(next))?.plan)
            assertEquals(0,db.syncDao().pending())
        }finally{db.close()}
    }

    @Test fun existingNextPlanAndDisabledDiaryDoNotPartiallyWriteFact():Unit=runBlocking{
        setup()
        try{
            calendar.diaries.saveNextPlan(source,"Existing next plan");clean();now+=1000
            val req=request()
            assertEquals(AssistantDiaryRefusal.EXISTING_TEXT,assertIs<AssistantDiaryLocalResult.Refused>(proof.applyConfirmed(req)).reason)
            assertNull(db.trainingDao().training(source)?.fact)
            assertEquals("Existing next plan",db.trainingDao().training(assertNotNull(next))?.plan)
            calendar.reminders.saveDiary(false);clean();now+=1000
            assertEquals(AssistantDiaryRefusal.DIARY_DISABLED,assertIs<AssistantDiaryLocalResult.Refused>(proof.applyConfirmed(request(plan=null))).reason)
            assertNull(db.trainingDao().training(source)?.fact);assertEquals(0,db.syncDao().pending())
        }finally{db.close()}
    }
}
