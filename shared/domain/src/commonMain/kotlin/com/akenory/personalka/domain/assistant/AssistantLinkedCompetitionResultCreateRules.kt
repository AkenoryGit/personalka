package com.akenory.personalka.domain.assistant

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.result.ResultRules
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate

/** Complete only an existing exact competition start; creates its linked client-card result atomically. */
data class AssistantLinkedCompetitionResultCreateRequest(
    val commandId: String,
    val epoch: String,
    val localCoachId: String,
    val clientId: String,
    val clientSequence: Long,
    val clientRevision: DiaryRevision,
    val competitionId: String,
    val competitionSequence: Long,
    val competitionRevision: DiaryRevision,
    val entryId: String,
    val entrySequence: Long,
    val entryRevision: DiaryRevision,
    val startId: String,
    val startSequence: Long,
    val startRevision: DiaryRevision,
    val resultId: String,
    val date: LocalDate,
    val event: SwimEvent,
    val timeCs: Int,
    val eventName: String,
    val issuedAt: Long,
    val expiresAt: Long,
) {
    override fun toString() = "AssistantLinkedCompetitionResultCreateRequest(redacted)"
}

enum class AssistantLinkedCompetitionResultCreateRefusal {
    INVALID, EXPIRED, DIFFERENT_LOCAL_COACH, MISSING, STALE_REVISION, LOCAL_PENDING,
    ID_COLLISION, AMBIGUOUS_RESULT, EXISTING_RESULT, INVALID_LINK, UNEXPECTED_DOMAIN_EFFECT,
}

object AssistantLinkedCompetitionResultCreateRules {
    private val id = Regex("[A-Za-z0-9_-]{1,64}")
    private val epoch = Regex("[A-Za-z0-9_-]{1,128}")
    fun problem(r: AssistantLinkedCompetitionResultCreateRequest, now: Long): AssistantLinkedCompetitionResultCreateRefusal? {
        if(r.issuedAt<=0||r.expiresAt<=r.issuedAt||r.expiresAt-r.issuedAt>AssistantCompetitionResultCreateRules.MAX_TTL_MS||now<r.issuedAt)
            return AssistantLinkedCompetitionResultCreateRefusal.INVALID
        if(now>=r.expiresAt)return AssistantLinkedCompetitionResultCreateRefusal.EXPIRED
        val ids=listOf(r.commandId,r.localCoachId,r.clientId,r.competitionId,r.entryId,r.startId,r.resultId)
        if(ids.toSet().size!=ids.size||!ids.all(id::matches)||!epoch.matches(r.epoch)||
            !Ids.V7_PATTERN.matches(r.resultId)||Ids.createdMillis(r.resultId)!=r.issuedAt||
            listOf(r.clientSequence,r.competitionSequence,r.entrySequence,r.startSequence).any{it<=0}||
            listOf(r.clientRevision,r.competitionRevision,r.entryRevision,r.startRevision).any{
                it.version<=0||it.updatedAt<=0||it.updatedAt>r.issuedAt
            }||r.startRevision.version==Int.MAX_VALUE||r.event.poolM !in ResultRules.POOLS||r.event.distanceM !in ResultRules.distances(r.event.style)||
            r.timeCs !in 1..AssistantCompetitionResultCreateRules.MAX_TIME_CS||r.date.year<1900||r.date>ClubTime.today(now)||
            r.eventName.isBlank()||r.eventName!=r.eventName.trim()||r.eventName.length>AssistantCompetitionResultCreateRules.MAX_EVENT_NAME||
            r.eventName.any{it<' '||it=='\u007f'})
            return AssistantLinkedCompetitionResultCreateRefusal.INVALID
        return null
    }
}
