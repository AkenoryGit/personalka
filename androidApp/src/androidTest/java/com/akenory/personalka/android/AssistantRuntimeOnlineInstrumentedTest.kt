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
class AssistantRuntimeOnlineInstrumentedTest{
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
    @Test fun configureAndBind()=runBlocking{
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
        status("reviewed")
        assertTrue(app.sync.sync())
        val ready=assertNotNull(app.sync.assistantReadiness())
        assertEquals("reported",assertNotNull(app.account.reportAssistantInstallation(ready)).state)
        status("approved")
        assertTrue(app.sync.sync())
        assertEquals("bound",assertNotNull(app.account.bindAssistantInstallation(assertNotNull(app.sync.assistantReadiness()))).state)
        assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun runMove()=runBlocking{
        fixture()
        val target=assertNotNull(InstrumentationRegistry.getArguments().getString("move_target"))
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,app.assistantWorker.runOnce())
        assertTrue(app.database.trainingDao().allTrainings().any{it.start.toString()==target})
        assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun runDiary()=runBlocking{
        fixture()
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,app.assistantWorker.runOnce())
        verifyDiary()
    }
    private suspend fun verifyDiary(){
        val trainings=app.database.trainingDao().allTrainings()
        val source=trainings.single{it.fact=="Synthetic online fact"}
        assertEquals("Synthetic online behavior",app.database.trainingDao().participationsOf(source.id).single().behavior)
        assertEquals(1,trainings.count{it.plan=="Synthetic online next plan"&&it.planCarriedFromId==source.id})
        assertEquals(0,app.database.syncDao().pending())
    }
    @Test fun verifyRestart()=runBlocking{
        fixture()
        val target=assertNotNull(InstrumentationRegistry.getArguments().getString("move_target"))
        assertTrue(app.database.trainingDao().allTrainings().any{it.start.toString()==target})
        verifyDiary()
        assertEquals(AssistantWorkerLifecycle.State.IDLE,app.assistantWorker.runOnce())
        verifyDiary()
    }
}
