package com.akenory.personalka.android

import androidx.room3.useReaderConnection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akenory.personalka.data.assistant.AssistantWorkerLifecycle
import com.akenory.personalka.data.assistant.AssistantTypedMoveProofClient
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import com.akenory.personalka.data.sync.ProtectedPlanLedgerProof
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.model.ResultKind
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.training.TrainingDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
    /** Actual foreground worker makes its separate result readiness report, even before result grant. */
    @Test fun reportResultCapability():Unit=runBlocking{
        fixture()
        app.account.refresh()
        assertTrue(app.sync.sync())
        assertEquals(0,app.database.syncDao().pending())
        val cohort=assertNotNull(app.account.assistantCohort(app.sync.device))
        assertEquals("ACTIVE",cohort.state)
        assertEquals(AssistantWorkerLifecycle.State.IDLE,app.assistantWorker.runOnce())
        assertEquals(0,app.database.syncDao().pending())
        assertTrue(app.clients.results.results(resultFixtureClient()).first().isEmpty())
    }

    private suspend fun resultFixtureClient():String=app.database.clientDao().allClients().single{
        it.lastName=="Runtime"&&it.firstName=="Diary"
    }.id

    /** This uses the exact ResultRepository flow rendered by the ordinary client-card Results tab. */
    private suspend fun verifyStandaloneResult(expectedId:String?=null,expectedSeq:Long?=null){
        val client=resultFixtureClient()
        val item=app.clients.results.results(client).first().single()
        if(expectedId!=null)assertEquals(expectedId,item.id)
        assertEquals(LocalDate(2025,9,10),item.date)
        assertEquals(SwimStyle.BACKSTROKE,item.event.style)
        assertEquals(50,item.event.distanceM)
        assertEquals(25,item.event.poolM)
        assertEquals(3721,item.timeCs)
        assertEquals(ResultKind.COMPETITION,item.kind)
        assertEquals("Fixture online result",item.eventName)
        val raw=assertNotNull(app.database.trainingDao().result(item.id))
        assertEquals(client,raw.clientId)
        assertNull(raw.note)
        assertNull(raw.sync.deletedAt)
        assertEquals(1,raw.sync.version)
        assertEquals(raw.id,item.id)
        app.database.useReaderConnection{connection->
            connection.usePrepared("SELECT seq,canonicalJson FROM sync_cas_shadow WHERE entity='result' AND rowId=?"){s->
                s.bindText(1,item.id)
                assertTrue(s.step(),"authoritative protected result shadow")
                val seq=s.getLong(0)
                assertTrue(seq>0)
                if(expectedSeq!=null)assertEquals(expectedSeq,seq)
                val canonical=Json.parseToJsonElement(s.getText(1)).jsonObject
                assertEquals(item.id,canonical["id"]?.jsonPrimitive?.content)
                assertEquals(client,canonical["clientId"]?.jsonPrimitive?.content)
                assertEquals("3721",canonical["timeCs"]?.jsonPrimitive?.content)
                assertFalse(s.step())
            }
        }
        assertEquals(0,app.database.syncDao().pending())
    }

    @Test fun runStandaloneResult():Unit=runBlocking{
        fixture();app.account.refresh()
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,app.assistantWorker.runOnce())
        verifyStandaloneResult()
    }
    @Test fun pullStandaloneResult():Unit=runBlocking{
        fixture();app.account.refresh()
        assertTrue(app.sync.sync())
        verifyStandaloneResult(argument("result_id"),argument("result_seq").toLong())
    }
    @Test fun verifyStandaloneResultAfterRestart():Unit=runBlocking{
        fixture()
        verifyStandaloneResult(argument("result_id"),argument("result_seq").toLong())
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

    @Test fun offlineBeforeGuardRollback():Unit=runBlocking{
        fixture()
        val row=app.database.trainingDao().allTrainings().single{it.start.toString()==argument("move_old")}
        app.calendar.diaries.savePlan(row.id,"Second offline edit survives guard")
        assertEquals(1,app.database.syncDao().pending())
    }
    @Test fun leaveUnacknowledgedCommit():Unit=runBlocking{
        fixture()
        val admission=assertNotNull(app.account.assistantWorkerPermit(app.sync.device))
        assertTrue(admission.multi)
        val http=HttpClient(Android){followRedirects=false}
        try{
            val ledger=ProtectedPlanLedgerProof(app.database,http,canonicalClockProof=true){admission.binding.origin}
            val worker=AssistantTypedMoveProofClient(app.database,app.calendar,app.sync,ledger,http,{admission.binding.origin},
                System::currentTimeMillis,afterCommit={error("synthetic commit response interrupted")},
                canonicalClockProof=true,installation=AssistantMobileCredential(admission.binding.installation,admission.binding.secret),
                runtimePriming=true,admissionValid={app.account.assistantWorkerAdmissionCurrent(admission)},retainBases=true)
            val failure=runCatching{worker.runNext(admission.token,admission.device,admission.epoch)}.exceptionOrNull()
            assertEquals("synthetic commit response interrupted",failure?.message)
            assertTrue(app.database.trainingDao().allTrainings().any{it.start.toString()==argument("guard_target")})
            assertTrue(app.database.syncDao().pending()>0)
        }finally{http.close()}
    }
    @Test fun verifyGuardAfterRollback():Unit=runBlocking{
        fixture();app.account.refresh()
        assertTrue(app.sync.sync())
        assertEquals(1,app.sync.state.value.protectedConflicts)
        val move=app.database.trainingDao().allTrainings().single{it.start.toString()==argument("move_old")}
        assertEquals("Second offline edit survives guard",move.plan)
        assertEquals(1,app.database.syncDao().pending())
        val unresolved=app.sync.protectedPlanPreviews().single{it.trainingId==move.id}
        assertEquals("Second offline edit survives guard",unresolved.localPlan)
        // Nonreserved protected row still has ordinary CAS capability with existing bound vault.
        val next=app.database.trainingDao().allTrainings().single{it.plan=="Synthetic online next plan"}
        app.calendar.diaries.savePlan(next.id,"Ordinary protected edit after guard")
        val unrelated=app.clients.create(ClientDraft("Runtime","Ordinary guard"))
        assertTrue(app.sync.sync())
        assertEquals(1,app.database.syncDao().pending());assertEquals(1,app.sync.state.value.protectedConflicts)
        assertEquals("Ordinary protected edit after guard",app.database.trainingDao().training(next.id)?.plan)
        assertNotNull(app.database.clientDao().client(unrelated))
        assertEquals(if(InstrumentationRegistry.getArguments().getString("guard_ack_supported")=="yes")0 else 1,app.sync.pendingProtectedReceiptAcknowledgements())
        assertEquals(AssistantWorkerLifecycle.State.DENIED,app.assistantWorker.runOnce())
        assertEquals("Second offline edit survives guard",app.database.trainingDao().training(move.id)?.plan)
    }

    @Test fun verifyGuardAckRetained():Unit=runBlocking{
        fixture();app.account.refresh()
        assertTrue(app.sync.sync())
        assertEquals(if(InstrumentationRegistry.getArguments().getString("guard_ack_supported")=="yes")0 else 1,app.sync.pendingProtectedReceiptAcknowledgements())
        assertEquals(1,app.sync.state.value.protectedConflicts)
        val local=app.database.trainingDao().allTrainings().single{it.start.toString()==argument("move_old")}
        assertEquals("Second offline edit survives guard",local.plan)
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Ordinary protected edit after guard"})
    }

    @Test fun advanceCanonicalAfterLegacyOffline():Unit=runBlocking{
        fixture();app.account.refresh()
        val row=app.database.trainingDao().allTrainings().single{it.plan=="Ordinary protected edit after guard"}
        app.calendar.diaries.savePlan(row.id,"Canonical newer plan")
        assertTrue(app.sync.sync())
        assertEquals("Canonical newer plan",app.database.trainingDao().training(row.id)?.plan)
        assertEquals(1,app.sync.state.value.protectedConflicts)
    }
    @Test fun verifyLegacyUpgradeKeepsPending():Unit=runBlocking{
        fixture();app.account.refresh()
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Stale plan from old APK"})
        assertEquals(1,app.database.syncDao().pending())
        assertFalse(app.sync.sync())
        assertEquals(1,app.database.syncDao().pending())
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Stale plan from old APK"})
        val preview=app.sync.legacyMatchingPreviews().single()
        assertFalse(preview.matching)
        assertEquals("Stale plan from old APK",preview.localPlan)
        assertEquals("Canonical newer plan",preview.serverPlan)
        assertFalse(app.sync.confirmLegacyMatching(preview))
        assertEquals(1,app.database.syncDao().pending())
    }
    @Test fun ownerChoosesLegacyPlanOnBoundDevice():Unit=runBlocking{
        fixture();app.account.refresh()
        val row=app.database.trainingDao().allTrainings().single{it.plan=="Canonical newer plan"}
        app.calendar.diaries.savePlan(row.id,"Stale plan from old APK")
        assertTrue(app.sync.sync())
        assertEquals("Stale plan from old APK",app.database.trainingDao().training(row.id)?.plan)
        assertEquals(1,app.sync.state.value.protectedConflicts)
    }
    @Test fun verifyLegacyMatchingRecovery():Unit=runBlocking{
        fixture();app.account.refresh()
        assertEquals(1,app.database.syncDao().pending())
        val matching=app.sync.legacyMatchingPreviews().single()
        assertTrue(matching.matching);assertEquals("Stale plan from old APK",matching.localPlan);assertEquals(matching.localPlan,matching.serverPlan)
        assertTrue(app.sync.confirmLegacyMatching(matching))
        assertEquals(0,app.database.syncDao().pending())
        assertTrue(app.sync.sync())
        assertTrue(app.database.trainingDao().allTrainings().any{it.plan=="Stale plan from old APK"})
        assertEquals(0,app.database.syncDao().pending())
    }
}
