package com.akenory.personalka.domain.assistant

import com.akenory.personalka.domain.training.TrainingTime
import kotlinx.datetime.LocalDateTime

/**
 * Internal first-step proof for a future assistant command protocol. Not a remote grant or a sync payload.
 * The account UUID is NOT the local coach ID; the future transport must authenticate the account/device
 * before constructing this local command. No client names, contacts or arbitrary row payloads.
 */
data class AssistantMoveRevision(
    val version: Int,
    val updatedAt: Long,
    val start: LocalDateTime,
    val durationMin: Int,
    val typeId: String,
    val locationId: String,
)

data class AssistantMoveRequest(
    val commandId: String,
    val localCoachId: String,
    val trainingId: String,
    val expected: AssistantMoveRevision,
    val newStart: LocalDateTime,
    val issuedAt: Long,
    val expiresAt: Long,
)

/** Only the narrow first operation. Other cases must go through the ordinary app or a later domain command. */
enum class AssistantMoveRefusal {
    INVALID_REQUEST, EXPIRED, DIFFERENT_LOCAL_COACH, MISSING, STALE_REVISION, LOCAL_PENDING,
    UNSUPPORTED_TRAINING, UNSUPPORTED_PARTICIPATION, CARRIED_PLAN, WAITLIST, RESTRICTION, OCCUPIED,
    INVALID_TIME, CLOCK_CONFLICT, UNEXPECTED_DOMAIN_EFFECT,
}

object AssistantMoveRules {
    const val MAX_TTL_MS = 5 * 60 * 1000L
    private val id = Regex("[A-Za-z0-9_-]{1,64}")

    /** Conservative first slice: one future PT, move within the same local calendar day, no duration change. */
    fun problem(request: AssistantMoveRequest, nowMillis: Long, clubNow: LocalDateTime): AssistantMoveRefusal? {
        val expected = request.expected
        return when {
            !id.matches(request.commandId) || !id.matches(request.localCoachId) || !id.matches(request.trainingId) ||
                expected.version < 1 || expected.updatedAt <= 0 ||
                !id.matches(expected.typeId) || !id.matches(expected.locationId) -> AssistantMoveRefusal.INVALID_REQUEST
            request.issuedAt <= 0 || request.expiresAt <= request.issuedAt ||
                request.expiresAt - request.issuedAt > MAX_TTL_MS || nowMillis < request.issuedAt ||
                nowMillis >= request.expiresAt -> AssistantMoveRefusal.EXPIRED
            expected.updatedAt >= nowMillis -> AssistantMoveRefusal.CLOCK_CONFLICT
            expected.start <= clubNow || request.newStart <= clubNow || request.newStart == expected.start ||
                request.newStart.date != expected.start.date ||
                request.newStart.second != 0 || request.newStart.nanosecond != 0 ||
                TrainingTime.problem(request.newStart, expected.durationMin) != null -> AssistantMoveRefusal.INVALID_TIME
            else -> null
        }
    }
}
