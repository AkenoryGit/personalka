package com.akenory.personalka.data.assistant

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ResultEntity
import com.akenory.personalka.data.results.ResultDraft
import com.akenory.personalka.data.results.ResultRepository
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.model.ClientStatus
import com.akenory.personalka.domain.model.ResultKind

internal sealed interface AssistantCompetitionResultCreateLocalResult {
    data object Ready : AssistantCompetitionResultCreateLocalResult
    data class Applied(val revision: DiaryRevision) : AssistantCompetitionResultCreateLocalResult
    /** Exact local content already present; NOT a server receipt or success claim. */
    data object AlreadyPresent : AssistantCompetitionResultCreateLocalResult
    data class Refused(val reason: AssistantCompetitionResultCreateRefusal) : AssistantCompetitionResultCreateLocalResult
}

/**
 * Local typed proof only, no production caller, no general writes/competition enrolment.
 * Real card repository and SQLite sync-outbox triggers run in one outer transaction.
 * Fixed server-reserved ID prevents duplicate local insertion on retry; no server acknowledgement or
 * absent-row canonical ledger yet. Caller must reserve and check clientSequence/canonical absence separately.
 */
internal class AssistantCompetitionResultCreateProof(
    private val db: PersonalkaDatabase,
    private val clock: () -> Long,
) {
    private val trainings = db.trainingDao()
    private val competitions = db.competitionDao()

    private class Simulated : RuntimeException()
    private class Rollback : RuntimeException()
    private fun refuse(reason: AssistantCompetitionResultCreateRefusal) =
        AssistantCompetitionResultCreateLocalResult.Refused(reason)

    suspend fun preview(r: AssistantCompetitionResultCreateRequest) = execute(r, true)
    suspend fun applyConfirmed(r: AssistantCompetitionResultCreateRequest) = execute(r, false)

    private fun ResultEntity.matches(r: AssistantCompetitionResultCreateRequest) =
        id == r.resultId && sync.coachId == r.localCoachId && sync.version == 1 && sync.deletedAt == null &&
            clientId == r.clientId && date == r.date && style == r.event.style && distanceM == r.event.distanceM &&
            poolM == r.event.poolM && timeCs == r.timeCs && kind == ResultKind.COMPETITION &&
            eventName == r.eventName && note == null

    private suspend fun execute(r: AssistantCompetitionResultCreateRequest, simulate: Boolean): AssistantCompetitionResultCreateLocalResult = try {
        db.withWriteTransaction {
            val now = clock()
            AssistantCompetitionResultCreateRules.problem(r, now)?.let { return@withWriteTransaction refuse(it) }
            val coach = db.coachDao().currentCoach()
            if (coach == null || coach.id != r.localCoachId)
                return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.DIFFERENT_LOCAL_COACH)
            val client = db.clientDao().client(r.clientId)?.takeIf {
                it.sync.coachId == coach.id && it.sync.deletedAt == null && it.status == ClientStatus.ACTIVE
            } ?: return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.MISSING)
            if (client.sync.diaryRevision() != r.clientRevision)
                return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.STALE_REVISION)

            // Do not infer standalone provenance from a linked race. Refuse even a blank-result matching start.
            for (entry in competitions.entriesOfClient(r.clientId)) {
                if (entry.sync.coachId != coach.id)
                    return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.LINKED_START)
                val c = competitions.competition(entry.competitionId)
                    ?: return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.LINKED_START)
                if (c.sync.coachId != coach.id)
                    return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.LINKED_START)
                if (c.sync.deletedAt != null || c.date != r.date || c.poolM != r.event.poolM) continue
                if (competitions.startRowsOf(entry.id).any {
                    it.sync.deletedAt == null && (it.sync.coachId != coach.id || it.clientId != r.clientId ||
                        it.competitionId != c.id || (it.style == r.event.style && it.distanceM == r.event.distanceM))
                }) return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.LINKED_START)
            }

            val prior = trainings.result(r.resultId)
            if (prior != null) {
                // A fixed ID with changed/removed data is a conflict, never overwritten.
                return@withWriteTransaction if (prior.matches(r)) AssistantCompetitionResultCreateLocalResult.AlreadyPresent
                    else refuse(AssistantCompetitionResultCreateRefusal.ID_COLLISION)
            }
            val allBefore = trainings.resultRowsOf(r.clientId)
            if (allBefore.any {
                    it.sync.coachId != coach.id || (it.kind == ResultKind.COMPETITION && it.date == r.date &&
                        it.style == r.event.style && it.distanceM == r.event.distanceM && it.poolM == r.event.poolM)
                }) return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.AMBIGUOUS_RESULT)
            if (db.syncDao().pending() != 0)
                return@withWriteTransaction refuse(AssistantCompetitionResultCreateRefusal.LOCAL_PENDING)

            val draft = ResultDraft(r.clientId, r.date, r.event, r.timeCs, ResultKind.COMPETITION, r.eventName)
            ResultRepository(db) { now }.createWithReservedId(draft, r.resultId)
            val result = trainings.result(r.resultId) ?: throw Rollback()
            if (!result.matches(r) || result.sync != SyncFields.new(coach.id, now) ||
                db.clientDao().client(r.clientId) != client ||
                trainings.resultRowsOf(r.clientId).filter { it.id != r.resultId }.toSet() != allBefore.toSet()) throw Rollback()
            val pending = db.syncDao().next(2)
            if (pending.size != 1 || pending[0].entity != "result" || pending[0].rowId != r.resultId ||
                pending[0].updatedAt != now) throw Rollback()
            if (simulate) throw Simulated()
            AssistantCompetitionResultCreateLocalResult.Applied(result.sync.diaryRevision())
        }
    } catch (_: Simulated) {
        AssistantCompetitionResultCreateLocalResult.Ready
    } catch (_: Rollback) {
        refuse(AssistantCompetitionResultCreateRefusal.UNEXPECTED_DOMAIN_EFFECT)
    }
}
