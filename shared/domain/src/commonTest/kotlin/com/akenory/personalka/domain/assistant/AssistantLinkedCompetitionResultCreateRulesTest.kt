package com.akenory.personalka.domain.assistant

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

class AssistantLinkedCompetitionResultCreateRulesTest {
    private val now=ClubTime.toMillis(LocalDateTime(2024,2,20,12,0))
    private val revision=DiaryRevision(1,now-1000)
    private val r=AssistantLinkedCompetitionResultCreateRequest("linked_fixture_command","multi_linked_fixture","fixture_coach",
        "fixture_client",7,revision,"fixture_competition",8,revision,"fixture_entry",9,revision,"fixture_start",10,revision,
        Ids.newId(now),LocalDate(2024,2,1),SwimEvent(SwimStyle.BACKSTROKE,100,50),8765,"Synthetic linked race",now,now+300_000)
    @Test fun exactInputAndInvalidRefsTimeOrExpiry(){
        assertNull(AssistantLinkedCompetitionResultCreateRules.problem(r,now))
        assertEquals(AssistantLinkedCompetitionResultCreateRefusal.EXPIRED,AssistantLinkedCompetitionResultCreateRules.problem(r,r.expiresAt))
        val bad=listOf(r.copy(competitionId=r.entryId),r.copy(resultId=Ids.newId(now-1)),r.copy(startSequence=0),
            r.copy(entryRevision=revision.copy(updatedAt=now+1)),r.copy(startRevision=revision.copy(version=Int.MAX_VALUE)),r.copy(eventName=" "),r.copy(eventName=" event "),
            r.copy(event=r.event.copy(poolM=30)),r.copy(event=r.event.copy(distanceM=1500)),r.copy(timeCs=0),r.copy(timeCs=600000),
            r.copy(date=LocalDate(2024,2,21)),r.copy(expiresAt=now+300_001))
        for(request in bad)assertEquals(AssistantLinkedCompetitionResultCreateRefusal.INVALID,AssistantLinkedCompetitionResultCreateRules.problem(request,now))
        assertFalse(r.toString().contains(r.eventName));assertFalse(r.toString().contains(r.clientId))
    }
}
