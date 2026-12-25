package com.akenory.personalka.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akenory.personalka.data.assistant.AssistantWorkerLifecycle
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.training.TrainingDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.*

/** Disposable fixture only, actual Application graph, secure native vault, ordinary login/sync, real worker. */
@RunWith(AndroidJUnit4::class)
class AssistantRuntimeAndroidMultiInstrumentedTest{
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val app get()=instrumentation.targetContext.applicationContext as PersonalkaApplication
    private fun fixture(){
        require(InstrumentationRegistry.getArguments().getString("isolated_fixture")=="yes")
        require(android.os.Build.FINGERPRINT.contains("generic")||android.os.Build.MODEL.contains("sdk",true))
    }
    private suspend fun status(expected:String){
        repeat(90){
            if(app.account.assistantEnrollment()?.state==expected)return
            delay(1000)
        }
        error("fixture expected binding state not reached: "+expected)
    }
    @Test fun configurePrimary():Unit=runBlocking{
        fixture()
        assertNull(app.settings.coach.first())
        app.settings.completeFirstRun(CoachName("Fixture","Coach"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        val local=assertNotNull(app.database.coachDao().currentCoach())
        // Exact disposable TLS alias; no real user/server account is ever used.
        app.database.coachDao().upsertCoach(local.copy(serverUrl="https://10.0.2.2"))
        app.account.login("a@example.test","Fixture-only-password-123")
        assertTrue(app.account.account.value?.admin==true,"ordinary synthetic login")
        val now=System.currentTimeMillis()
        fun at(ms:Long):LocalDateTime=ClubTime.now(ms).let{LocalDateTime(it.year,it.month,it.day,it.hour,0)}
        val pt=app.settings.types.first().single{it.shortName=="ПТ"}.id
        val place=app.settings.places.first().single{it.shortName=="ББ"}.id
        val kid=app.clients.create(ClientDraft("Runtime","Diary"))
        val move=app.clients.create(ClientDraft("Runtime","Move"))
        app.calendar.reminders.saveDiary(true)
        assertIs<SaveResult.Saved>(app.calendar.forms.create(TrainingDraft(at(now-4*3_600_000L),pt,listOf(kid),null,place,50)))
        assertIs<SaveResult.Saved>(app.calendar.forms.create(TrainingDraft(at(now+4*3_600_000L),pt,listOf(move),null,place,50)))
        assertIs<SaveResult.Saved>(app.calendar.forms.create(TrainingDraft(at(now+30*3_600_000L),pt,listOf(kid),null,place,50)))
        app.calendar.cards.closeEnded()
        assertTrue(app.sync.connect(),"ordinary sync")
        assertEquals(0,app.database.syncDao().pending())
        assertNotNull(app.account.assistantEnrollment("request"),"actual mobile request")
    }
    @Test fun configureSecondary():Unit=runBlocking{
        fixture();assertNull(app.settings.coach.first())
        app.settings.completeFirstRun(CoachName("Fixture","Coach"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        val local=assertNotNull(app.database.coachDao().currentCoach())
        app.database.coachDao().upsertCoach(local.copy(serverUrl="https://10.0.2.2"))
        app.account.login("a@example.test","Fixture-only-password-123")
        assertTrue(app.sync.connect(takeFromServer=true));assertEquals(0,app.database.syncDao().pending())
        assertNotNull(app.account.assistantEnrollment("request"))
    }
    @Test fun reportBinding():Unit=runBlocking{
        fixture();status("reviewed")
        assertTrue(app.sync.sync())
        val ready=assertNotNull(app.sync.assistantReadiness())
        assertEquals("reported",assertNotNull(app.account.reportAssistantInstallation(ready)).state)
    }
    @Test fun bind():Unit=runBlocking{
        fixture();status("approved")
        assertTrue(app.sync.sync())
        assertEquals("bound",assertNotNull(app.account.bindAssistantInstallation(assertNotNull(app.sync.assistantReadiness()))).state)
        assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun prepareCohort():Unit=runBlocking{
        fixture()
        val readiness=assertNotNull(app.sync.assistantReadiness())
        val device=readiness.deviceId
        val status=assertNotNull(app.account.assistantCohort(device))
        assertEquals("PREPARING", status.state)
        val snapshot=assertNotNull(app.sync.prepareProtectedBaseline(assertNotNull(status.epoch)))
        assertNotNull(app.account.assistantCohort(device,snapshot))
    }
    private fun argument(key:String)=assertNotNull(InstrumentationRegistry.getArguments().getString(key))
    @Test fun offlineMovePlan():Unit=runBlocking{
        fixture()
        val row=app.database.trainingDao().allTrainings().single{it.start.toString()==argument("move_old")}
        app.calendar.diaries.savePlan(row.id,"Synthetic offline plan")
        assertEquals(1,app.database.syncDao().pending())
    }
    @Test fun syncMoveConflict():Unit=runBlocking{
        fixture();assertTrue(app.sync.sync())
        assertEquals(1,app.sync.state.value.protectedConflicts)
        assertEquals(1,app.database.syncDao().pending())
        val preview=app.sync.protectedPlanPreviews().single()
        assertEquals("Synthetic offline plan",preview.localPlan)
        assertEquals(argument("move_old"),app.database.trainingDao().training(preview.trainingId)?.start.toString())
    }
    @Test fun pullDiaryAndResolve():Unit=runBlocking{
        fixture();assertTrue(app.sync.sync());assertEquals(1,app.sync.state.value.protectedConflicts)
        verifyDiary(false)
        val preview=app.sync.protectedPlanPreviews().single()
        assertEquals("Synthetic offline plan",preview.localPlan)
        assertTrue(app.sync.confirmProtectedPlan(preview))
        assertTrue(app.sync.sync());assertEquals(0,app.sync.state.value.protectedConflicts)
        assertEquals(argument("move_target"),app.database.trainingDao().training(preview.trainingId)?.start.toString())
        assertEquals("Synthetic offline plan",app.database.trainingDao().training(preview.trainingId)?.plan)
        verifyDiary()
    }
    @Test fun syncResolved():Unit=runBlocking{
        fixture();assertTrue(app.sync.sync());verifyResolved()
    }
    private suspend fun verifyResolved(){
        val row=app.database.trainingDao().allTrainings().single{it.start.toString()==argument("move_target")}
        assertEquals("Synthetic offline plan",row.plan);verifyDiary()
    }
    @Test fun runMove():Unit=runBlocking{
        fixture()
        val target=assertNotNull(InstrumentationRegistry.getArguments().getString("move_target"))
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,app.assistantWorker.runOnce())
        assertTrue(app.database.trainingDao().allTrainings().any{it.start.toString()==target})
        assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun runDiary():Unit=runBlocking{
        fixture()
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,app.assistantWorker.runOnce())
        verifyDiary()
    }
    private suspend fun verifyDiary(clean:Boolean=true){
        val trainings=app.database.trainingDao().allTrainings()
        val source=trainings.single{it.fact=="Synthetic online fact"}
        assertEquals("Synthetic online behavior",app.database.trainingDao().participationsOf(source.id).single().behavior)
        assertEquals(1,trainings.count{it.plan=="Synthetic online next plan"&&it.planCarriedFromId==source.id})
        if(clean) assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun verifyRestart():Unit=runBlocking{
        fixture()
        val target=assertNotNull(InstrumentationRegistry.getArguments().getString("move_target"))
        assertTrue(app.database.trainingDao().allTrainings().any{it.start.toString()==target})
        verifyDiary()
        verifyResolved()
        assertEquals(if(argument("selected")=="yes") AssistantWorkerLifecycle.State.IDLE else AssistantWorkerLifecycle.State.DENIED,app.assistantWorker.runOnce())
        verifyDiary()
    }
}
