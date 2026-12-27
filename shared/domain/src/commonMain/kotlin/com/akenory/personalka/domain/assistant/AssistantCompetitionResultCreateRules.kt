package com.akenory.personalka.domain.assistant

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.result.ResultRules
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate

/** Standalone client-card competition result only. Never creates/updates a linked competition start. */
data class AssistantCompetitionResultCreateRequest(
    val commandId: String,
    val epoch: String,
    val localCoachId: String,
    val clientId: String,
    val clientSequence: Long,
    val clientRevision: DiaryRevision,
    val resultId: String,
    val date: LocalDate,
    val event: SwimEvent,
    val timeCs: Int,
    val eventName: String?,
    val issuedAt: Long,
    val expiresAt: Long,
) {
    override fun toString() = "AssistantCompetitionResultCreateRequest(redacted)"
}

enum class AssistantCompetitionResultCreateRefusal {
    INVALID, EXPIRED, DIFFERENT_LOCAL_COACH, MISSING, STALE_REVISION, LOCAL_PENDING,
    ID_COLLISION, AMBIGUOUS_RESULT, LINKED_START, UNEXPECTED_DOMAIN_EFFECT,
}

object AssistantCompetitionResultCreateRules {
    const val MAX_TTL_MS = 300_000L
    const val MAX_EVENT_NAME = 256
    // Same range as ResultTime.parse(): 0.01 to 99:59.99.
    const val MAX_TIME_CS = 599999
    private val id = Regex("[A-Za-z0-9_-]{1,64}")
    private val epoch = Regex("[A-Za-z0-9_-]{1,128}")

    fun problem(r: AssistantCompetitionResultCreateRequest, now: Long): AssistantCompetitionResultCreateRefusal? {
        if (r.issuedAt <= 0 || r.expiresAt <= r.issuedAt || r.expiresAt - r.issuedAt > MAX_TTL_MS || now < r.issuedAt)
            return AssistantCompetitionResultCreateRefusal.INVALID
        if (now >= r.expiresAt) return AssistantCompetitionResultCreateRefusal.EXPIRED
        if (!listOf(r.commandId,r.localCoachId,r.clientId).all(id::matches) ||
            !epoch.matches(r.epoch) || !Ids.V7_PATTERN.matches(r.resultId) ||
            Ids.createdMillis(r.resultId) != r.issuedAt || r.resultId in setOf(r.commandId,r.localCoachId,r.clientId) ||
            r.clientSequence <= 0 || r.clientRevision.version <= 0 ||
            r.clientRevision.updatedAt <= 0 || r.clientRevision.updatedAt > r.issuedAt ||
            r.event.poolM !in ResultRules.POOLS || r.event.distanceM !in ResultRules.distances(r.event.style) ||
            r.timeCs !in 1..MAX_TIME_CS || r.date.year < 1900 || r.date > ClubTime.today(now) ||
            r.eventName == null || r.eventName.isBlank() || r.eventName != r.eventName.trim() ||
            r.eventName.length > MAX_EVENT_NAME || r.eventName.any { it < ' ' || it == '\u007f' }
        ) return AssistantCompetitionResultCreateRefusal.INVALID
        return null
    }
}
