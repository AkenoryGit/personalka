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
import com.akenory.personalka.data.competitions.CompetitionRepository
import com.akenory.personalka.domain.competition.CompetitionDraft
import com.akenory.personalka.domain.competition.CollectItem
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

    /** Create ordinary competition/entry/blank start through the real repository before protected baseline. */
    @Test fun configureLinkedCompetition():Unit=runBlocking{
        fixture()
        val repo=CompetitionRepository(app.database,System::currentTimeMillis)
        val client=resultFixtureClient()
        val other=app.database.clientDao().allClients().single{it.lastName=="Runtime"&&it.firstName=="Move"}.id
        val id=repo.create(CompetitionDraft("Fixture linked online meet",LocalDate(2025,9,10),25,"Fixture pool",
            items=listOf(CollectItem("fixture-document","Fixture document"))))
        assertEquals(2,repo.add(id,listOf(client,other)))
        val participants=assertNotNull(repo.row(id).first()).participants
        val target=participants.single{it.clientId==client}
        val untouched=participants.single{it.clientId==other}
        repo.setHanded(target.id,"fixture-document",true)
        repo.saveStart(target.id,null,SwimStyle.BACKSTROKE,50,4123,null,7)
        repo.saveStart(untouched.id,null,SwimStyle.BREASTSTROKE,50,6088,null,null)
        val actual=assertNotNull(repo.row(id).first())
        val blank=actual.participants.single{it.clientId==client}.starts.single()
        assertNull(blank.resultId);assertNull(blank.resultCs);assertEquals(4123,blank.entryCs);assertEquals(7,blank.place)
        assertTrue(app.sync.sync())
        assertEquals(0,app.database.syncDao().pending())
    }

    @Test fun reportLinkedResultCapability():Unit=runBlocking{
        fixture();app.account.refresh();assertTrue(app.sync.sync())
        assertEquals(0,app.database.syncDao().pending())
        assertEquals("ACTIVE",assertNotNull(app.account.assistantCohort(app.sync.device)).state)
        // Actual lifecycle independently reports both standalone and linked capability with clean cursor.
        assertEquals(AssistantWorkerLifecycle.State.IDLE,app.assistantWorker.runOnce())
        assertEquals(0,app.database.syncDao().pending())
        val repo=CompetitionRepository(app.database,System::currentTimeMillis)
        val row=repo.rows.first().single{it.competition.name=="Fixture linked online meet"}
        assertNull(row.participants.single{it.clientId==resultFixtureClient()}.starts.single().resultId)
        assertTrue(app.clients.results.results(resultFixtureClient()).first().isEmpty())
    }

    /** Verify ordinary card/competition flows and local CAS shadows, not a local fake worker result. */
    private suspend fun verifyLinkedResult(expectedResultId:String?=null,expectedStartId:String?=null,expectedResultSeq:Long?=null,expectedStartSeq:Long?=null){
        val client=resultFixtureClient()
        val result=app.clients.results.results(client).first().single()
        if(expectedResultId!=null)assertEquals(expectedResultId,result.id)
        assertEquals(LocalDate(2025,9,10),result.date)
        assertEquals(SwimStyle.BACKSTROKE,result.event.style)
        assertEquals(50,result.event.distanceM);assertEquals(25,result.event.poolM)
        assertEquals(3721,result.timeCs);assertEquals(ResultKind.COMPETITION,result.kind)
        assertEquals("Fixture linked online meet",result.eventName)
        val rawResult=assertNotNull(app.database.trainingDao().result(result.id))
        assertEquals(client,rawResult.clientId);assertNull(rawResult.note);assertNull(rawResult.sync.deletedAt);assertEquals(1,rawResult.sync.version)
        val repo=CompetitionRepository(app.database,System::currentTimeMillis)
        val row=repo.rows.first().single{it.competition.name=="Fixture linked online meet"}
        assertEquals("Fixture pool",row.competition.place);assertEquals(LocalDate(2025,9,10),row.competition.date)
        assertEquals(25,row.competition.poolM)
        assertEquals("fixture-document",row.competition.items.single().id)
        assertEquals(2,row.participants.size)
        val participant=row.participants.single{it.clientId==client}
        assertEquals(setOf("fixture-document"),participant.handedIn)
        val start=participant.starts.single()
        if(expectedStartId!=null)assertEquals(expectedStartId,start.id)
        assertEquals(result.id,start.resultId);assertEquals(3721,start.resultCs);assertEquals(result.event,start.event)
        assertEquals(4123,start.entryCs);assertEquals(7,start.place)
        val untouched=row.participants.single{it.clientId!=client}
        assertTrue(untouched.handedIn.isEmpty())
        val other=untouched.starts.single()
        assertEquals(SwimStyle.BREASTSTROKE,other.event.style);assertEquals(6088,other.entryCs);assertNull(other.resultCs);assertNull(other.resultId);assertNull(other.place)
        assertTrue(app.clients.results.results(untouched.clientId).first().isEmpty())
        val rawStart=assertNotNull(app.database.competitionDao().start(start.id))
        assertEquals(2,rawStart.sync.version);assertNull(rawStart.sync.deletedAt)
        assertEquals(result.id,rawStart.resultId);assertEquals(3721,rawStart.resultCs)
        assertEquals(4123,rawStart.entryCs);assertEquals(7,rawStart.place)
        assertEquals(0,app.database.syncDao().pending())
        suspend fun checkShadow(entity:String,id:String,expected:Long?,fields:Map<String,String>){
            app.database.useReaderConnection{connection->
                connection.usePrepared("SELECT seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?"){s->
                    s.bindText(1,entity);s.bindText(2,id)
                    assertTrue(s.step(),"authoritative linked shadow")
                    val seq=s.getLong(0);assertTrue(seq>0)
                    if(expected!=null)assertEquals(expected,seq)
                    val canonical=Json.parseToJsonElement(s.getText(1)).jsonObject
                    assertEquals(id,canonical["id"]?.jsonPrimitive?.content)
                    fields.forEach{(field,value)->assertEquals(value,canonical[field]?.jsonPrimitive?.content)}
                    assertFalse(s.step())
                }
            }
        }
        checkShadow("result",result.id,expectedResultSeq,mapOf("clientId" to client,"timeCs" to "3721"))
        checkShadow("competition_start",start.id,expectedStartSeq,mapOf("resultId" to result.id,"resultCs" to "3721","entryCs" to "4123","place" to "7"))
    }

    @Test fun runLinkedResult():Unit=runBlocking{
        fixture();app.account.refresh()
        assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,app.assistantWorker.runOnce())
        verifyLinkedResult()
    }
    @Test fun pullLinkedResult():Unit=runBlocking{
        fixture();app.account.refresh();assertTrue(app.sync.sync())
        verifyLinkedResult(argument("result_id"),argument("start_id"),argument("result_seq").toLong(),argument("start_seq").toLong())
    }
    @Test fun verifyLinkedResultAfterRestart():Unit=runBlocking{
        fixture()
        verifyLinkedResult(argument("result_id"),argument("start_id"),argument("result_seq").toLong(),argument("start_seq").toLong())
        if(argument("selected")=="yes"){
            app.account.refresh()
            assertEquals(AssistantWorkerLifecycle.State.IDLE,app.assistantWorker.runOnce())
            verifyLinkedResult(argument("result_id"),argument("start_id"),argument("result_seq").toLong(),argument("start_seq").toLong())
        }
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
