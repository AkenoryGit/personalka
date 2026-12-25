package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.Samples
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.AssistantMoveRefusal
import com.akenory.personalka.domain.assistant.AssistantMoveRequest
import com.akenory.personalka.domain.assistant.AssistantMoveRules
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.training.Repeat
import com.akenory.personalka.domain.training.TrainingDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

/** Synthetic actual Room/TrainingRepository path. No network, server data or credentials. */
class AssistantMoveProofTest {
    private lateinit var db: PersonalkaDatabase
    private lateinit var calendar: CalendarRepository
    private lateinit var settings: SettingsRepository
    private lateinit var clientId: String
    private lateinit var proof: AssistantMoveProof
    private var now = ClubTime.toMillis(LocalDateTime(2026,10,20,15,40))

    @BeforeTest fun open() = runBlocking {
        db = inMemoryPersonalkaDatabase()
        settings = SettingsRepository(db) { now }
        settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
        calendar = CalendarRepository(db) { now }
        clientId = ClientRepository(db) { now++ }.create(ClientDraft("Тестовый","Клиент"))
        proof = AssistantMoveProof(db,calendar) { now }
    }
    @AfterTest fun close() { db.close() }

    private fun at(h:Int,m:Int=0) = LocalDateTime(2026,10,20,h,m)
    private suspend fun type() = settings.types.first().single { it.shortName=="ПТ" }.id
    private suspend fun place(short:String="ББ") = settings.places.first().single { it.shortName==short }.id
    private suspend fun create(start:LocalDateTime=at(16),location:String?=null,repeat:Repeat?=null): TrainingEntity {
        now += 1000
        val saved = assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(start,type(),listOf(clientId),null,location ?: place(),50,repeat,plan="Тестовый план")))
        val id = assertNotNull(saved.createdId)
        return assertNotNull(db.trainingDao().training(id))
    }
    /** Only synthetic tests simulate that the initial fixture changes received a successful sync acknowledgement. */
    private suspend fun acknowledgeFixture() {
        val batch = db.syncDao().next(10_000)
        for (row in batch) db.syncDao().sent(row.entity,row.rowId,row.updatedAt)
        assertEquals(0,db.syncDao().pending())
        now += 1000
    }
    private suspend fun request(t:TrainingEntity,destination:LocalDateTime=at(18)):AssistantMoveRequest =
        AssistantMoveRequest("synthetic-command",assertNotNull(db.coachDao().currentCoach()).id,t.id,
            t.assistantRevision(),destination,now,now+AssistantMoveRules.MAX_TTL_MS)

    @Test fun dryRunMakesNoChangesAndActualCalendarMovePreservesOtherFields():Unit=runBlocking {
        val t=create()
        val participants=db.trainingDao().participationsOf(t.id)
        acknowledgeFixture()
        val cmd=request(t)
        assertIs<AssistantMoveLocalResult.Ready>(proof.preview(cmd))
        assertEquals(t,db.trainingDao().training(t.id))
        assertEquals(participants,db.trainingDao().participationsOf(t.id))
        assertEquals(0,db.syncDao().pending())
        val result=assertIs<AssistantMoveLocalResult.Applied>(proof.applyConfirmed(cmd))
        val after=assertNotNull(db.trainingDao().training(t.id))
        assertEquals(at(18),after.start)
        assertEquals(t.sync.version+1,result.version)
        assertEquals(t,after.copy(start=t.start,sync=t.sync))
        assertEquals(participants,db.trainingDao().participationsOf(t.id))
        assertEquals(1,db.syncDao().pending())
        assertEquals(t.id,db.syncDao().next(2).single().rowId)
        // Repeating the same revision cannot do the move again; it is NOT a durable receipt.
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.STALE_REVISION),proof.applyConfirmed(cmd))
        assertEquals(after,db.trainingDao().training(t.id))
    }
    @Test fun afterPreviewLocalChangeOrOtherPendingEditIsNeverOverwritten():Unit=runBlocking {
        val t=create()
        acknowledgeFixture()
        val cmd=request(t)
        assertIs<AssistantMoveLocalResult.Ready>(proof.preview(cmd))
        now += 1000
        val changed=t.copy(plan="Новая локальная запись",sync=t.sync.touched(now))
        db.trainingDao().upsertTraining(changed)
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.STALE_REVISION),proof.applyConfirmed(cmd))
        assertEquals(changed,db.trainingDao().training(t.id))
        acknowledgeFixture()
        val fresh=request(changed)
        create(at(20))
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.LOCAL_PENDING),proof.applyConfirmed(fresh))
        assertEquals(changed,db.trainingDao().training(t.id))
    }
    @Test fun wrongOwnerDeletedAndMarkedAreRefused():Unit=runBlocking {
        val t=create()
        acknowledgeFixture()
        val cmd=request(t)
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.DIFFERENT_LOCAL_COACH),proof.preview(cmd.copy(localCoachId="different-coach")))
        now+=1000
        val done=t.copy(status=TrainingStatus.DONE,sync=t.sync.touched(now))
        db.trainingDao().upsertTraining(done)
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.UNSUPPORTED_TRAINING),proof.applyConfirmed(request(done)))
        now+=1000
        db.trainingDao().upsertTraining(done.copy(sync=done.sync.deleted(now)))
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.MISSING),proof.applyConfirmed(request(done)))
    }
    @Test fun seriesAndAttendanceAndCarriedPlanAreOutOfScope():Unit=runBlocking {
        val t=create()
        val p=db.trainingDao().participationsOf(t.id).single()
        now+=1000
        db.trainingDao().upsertParticipation(p.copy(status=ParticipationStatus.ATTENDED,sync=p.sync.touched(now)))
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.UNSUPPORTED_PARTICIPATION),proof.preview(request(t)))
        now+=1000
        db.trainingDao().upsertParticipation(p.copy(sync=p.sync.touched(now)))
        val carried=t.copy(planCarriedFromId="fixture-source",planCarriedText="fixture",sync=t.sync.touched(now))
        db.trainingDao().upsertTraining(carried)
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.CARRIED_PLAN),proof.preview(request(carried)))
        val series=create(at(19),repeat=Repeat(setOf(DayOfWeek.TUESDAY)))
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.UNSUPPORTED_TRAINING),proof.preview(request(series,at(20))))
    }
    @Test fun newRestrictionAndWaitlistAndOccupiedDestinationAreRefused():Unit=runBlocking {
        val t=create(at(16),place("ДБ"))
        acknowledgeFixture()
        val cmd=request(t,at(17))
        assertIs<AssistantMoveLocalResult.Ready>(proof.preview(cmd))
        db.scheduleDao().upsertBlock(Samples.block(place("ДБ")).copy(skipDates=emptyList()))
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.RESTRICTION),proof.applyConfirmed(cmd))
        assertEquals(t,db.trainingDao().training(t.id))
        create(at(18))
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.OCCUPIED),proof.preview(request(t,at(18))))
        db.clientDao().upsertWaitEntry(Samples.waitEntry(clientId,type()))
        acknowledgeFixture()
        assertEquals(AssistantMoveLocalResult.Refused(AssistantMoveRefusal.WAITLIST),proof.applyConfirmed(request(t,at(20))))
        assertEquals(t,db.trainingDao().training(t.id))
    }
}
