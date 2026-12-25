package com.akenory.personalka.data.assistant

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.calendar.MoveResult
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.restrictions.restrictions
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.AssistantMoveRefusal
import com.akenory.personalka.domain.assistant.AssistantMoveRequest
import com.akenory.personalka.domain.assistant.AssistantMoveRevision
import com.akenory.personalka.domain.assistant.AssistantMoveRules
import com.akenory.personalka.domain.model.ClientStatus
import com.akenory.personalka.domain.model.ConductedBy
import com.akenory.personalka.domain.model.Owner
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.model.WaitStatus
import com.akenory.personalka.domain.restriction.Placement
import com.akenory.personalka.domain.restriction.RestrictionRules
import com.akenory.personalka.domain.training.TrainingTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** Not wired to any production protocol/UI. This proves one guarded local operation, not a remote write. */
internal sealed interface AssistantMoveLocalResult {
    data class Ready(val oldStart: LocalDateTime, val newStart: LocalDateTime, val durationMin: Int) : AssistantMoveLocalResult
    data class Refused(val reason: AssistantMoveRefusal) : AssistantMoveLocalResult
    data class Applied(val version: Int, val updatedAt: Long, val newStart: LocalDateTime) : AssistantMoveLocalResult
}

internal fun TrainingEntity.assistantRevision() = AssistantMoveRevision(
    sync.version, sync.updatedAt, start, durationMin, typeId, locationId,
)

/**
 * The real calendar gesture path performs the mutation. Check before AND after, under the same writer
 * transaction; if the real repository touches other rows, roll back everything, never hand-edit Room
 * or sync_row. This proof assumes the transport has granted the operation on the current local coach,
 * has completed reconciliation, and will obtain a conditional server receipt. Those are NOT implemented.
 */
internal class AssistantMoveProof(
    private val db: PersonalkaDatabase,
    private val calendar: CalendarRepository,
    private val canonicalClockProof:Boolean,
    private val clock: () -> Long,
) {
    constructor(db:PersonalkaDatabase,calendar:CalendarRepository,clock:()->Long):this(db,calendar,false,clock)
    private val dao = db.trainingDao()

    /** True dry run through the same actual repository, with deliberate rollback after validation. */
    suspend fun preview(request: AssistantMoveRequest): AssistantMoveLocalResult = execute(request, simulate = true)

    /**
     * Internal local proof, only called by tests so far. Revision recheck prevents duplicate effect,
     * but this is NOT durable command idempotency/receipt (future transport must supply that).
     */
    suspend fun applyConfirmed(request: AssistantMoveRequest): AssistantMoveLocalResult = execute(request, simulate = false)

    private suspend fun execute(request: AssistantMoveRequest, simulate: Boolean): AssistantMoveLocalResult = try {
        db.withWriteTransaction {
            val now = clock()
            val checked = check(request, now)
            if (checked is Check.Refused) return@withWriteTransaction AssistantMoveLocalResult.Refused(checked.reason)
            checked as Check.Ready
            val before = checked.training
            // No override and no series scope. Actual mobile path includes participants, undo, restrictions and waitlist.
            val result = calendar.move(before.id, request.newStart, confirmed = false)
            if (result !is MoveResult.Moved) throw Rollback()
            val after = dao.training(before.id) ?: throw Rollback()
            if (after.start != request.newStart ||
                after.sync.version != before.sync.version + 1 || (if(canonicalClockProof)after.sync.updatedAt<=0 else after.sync.updatedAt <= before.sync.updatedAt) ||
                after.copy(start = before.start, sync = before.sync) != before ||
                dao.participationsOf(before.id).toSet() != checked.people.toSet()) throw Rollback()
            // The queue was empty. Exactly the target training must be pending; any other side effect
            // (including plan carry/waitlist/participant change) invalidates this narrow operation.
            val pending = db.syncDao().next(2)
            if (pending.size != 1 || pending[0].entity != "training" || pending[0].rowId != before.id ||
                pending[0].updatedAt != after.sync.updatedAt) throw Rollback()
            if (simulate) throw Simulated(AssistantMoveLocalResult.Ready(before.start, request.newStart, before.durationMin))
            AssistantMoveLocalResult.Applied(after.sync.version, after.sync.updatedAt, after.start)
        }
    } catch (success: Simulated) {
        success.preview
    } catch (_: Rollback) {
        AssistantMoveLocalResult.Refused(AssistantMoveRefusal.UNEXPECTED_DOMAIN_EFFECT)
    }

    private sealed interface Check {
        data class Ready(val training: TrainingEntity, val people: List<ParticipationEntity>) : Check
        data class Refused(val reason: AssistantMoveRefusal) : Check
    }
    private class Rollback : RuntimeException()
    private class Simulated(val preview: AssistantMoveLocalResult.Ready) : RuntimeException()
    private fun refuse(reason: AssistantMoveRefusal): Check = Check.Refused(reason)

    /** Run under the outer transaction for preview and again immediately before effect. */
    private suspend fun check(request: AssistantMoveRequest, now: Long): Check {
        val clubNow = ClubTime.now(now)
        AssistantMoveRules.problem(request, now, clubNow)?.let { return refuse(it) }
        val coach = db.coachDao().currentCoach()
        if (coach == null || coach.id != request.localCoachId) return refuse(AssistantMoveRefusal.DIFFERENT_LOCAL_COACH)
        val t = dao.training(request.trainingId)?.takeIf { it.sync.deletedAt == null } ?: return refuse(AssistantMoveRefusal.MISSING)
        if (t.sync.coachId != coach.id) return refuse(AssistantMoveRefusal.DIFFERENT_LOCAL_COACH)
        if (t.assistantRevision() != request.expected) return refuse(AssistantMoveRefusal.STALE_REVISION)
        // Do not discard any pending edits (even unrelated). Future protocol must reconcile explicitly.
        if (db.syncDao().pending() != 0) return refuse(AssistantMoveRefusal.LOCAL_PENDING)
        val type = db.referenceDao().trainingType(t.typeId)
        val location = db.referenceDao().location(t.locationId)
        if (t.status != TrainingStatus.PLANNED || t.seriesId != null || t.seriesDetached || t.groupId != null ||
            t.owner != Owner.SELF || t.ownerColleagueId != null || t.conductedBy != ConductedBy.SELF || t.colleagueId != null ||
            t.splitHalf || t.cancelReason != null || t.doneAt != null || t.fact != null || t.coverFor != null ||
            type == null || type.kind != TrainingKind.PERSONAL || type.archived || type.sync.deletedAt != null ||
            location == null || location.archived || location.sync.deletedAt != null) return refuse(AssistantMoveRefusal.UNSUPPORTED_TRAINING)
        val people = dao.participationsOf(t.id)
        val p = people.singleOrNull()
        if (p == null || p.sync.coachId != coach.id || p.status != ParticipationStatus.EXPECTED ||
            p.coach != Owner.SELF || p.confirmedStart != null || p.behavior != null || p.cancelReason != null ||
            p.notifiedAt != null || p.chargeOverridden ||
            db.clientDao().client(p.clientId)?.takeIf { it.sync.deletedAt == null }?.status != ClientStatus.ACTIVE)
            return refuse(AssistantMoveRefusal.UNSUPPORTED_PARTICIPATION)
        // Plan alignment can touch other sessions or client pending plans. Defer those cases entirely.
        if (t.planCarriedFromId != null || t.planCarriedText != null ||
            dao.trainingsOfClient(p.clientId).any { it.planCarriedFromId != null || it.planCarriedText != null })
            return refuse(AssistantMoveRefusal.CARRIED_PLAN)
        // Conservative first slice: do not auto-trigger waitlist matching.
        if (db.clientDao().waitEntries(WaitStatus.WAITING).isNotEmpty()) return refuse(AssistantMoveRefusal.WAITLIST)
        if (t.overRestriction || RestrictionRules.hits(Placement(request.newStart, t.durationMin, t.locationId), db.restrictions()).isNotEmpty())
            return refuse(AssistantMoveRefusal.RESTRICTION)
        val date = request.newStart.date
        val dayStart = LocalDateTime(date, LocalTime(0,0))
        val dayEnd = LocalDateTime(date.plus(1, DateTimeUnit.DAY), LocalTime(0,0))
        val end = TrainingTime.end(request.newStart, t.durationMin)
        if (dao.trainingsBetween(dayStart, dayEnd).any { other ->
            other.id != t.id && other.status != TrainingStatus.CANCELLED &&
                request.newStart < TrainingTime.end(other.start, other.durationMin) && other.start < end
        }) return refuse(AssistantMoveRefusal.OCCUPIED)
        return Check.Ready(t, people)
    }
}
