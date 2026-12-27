package com.akenory.personalka.domain.assistant

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

class AssistantCompetitionResultCreateRulesTest {
    private val now = ClubTime.toMillis(LocalDateTime(2024, 2, 20, 12, 0))
    private val r = AssistantCompetitionResultCreateRequest(
        "fixture_result_command", "fixture_epoch", "fixture_coach", "fixture_client", 7,
        DiaryRevision(1,now - 1000), Ids.newId(now), LocalDate(2024, 2, 1),
        SwimEvent(SwimStyle.BACKSTROKE, 100, 50),8765,"Synthetic event A",now,now+300_000,
    )

    @Test fun happyAndInvalidOrExpired() {
        assertNull(AssistantCompetitionResultCreateRules.problem(r,now))
        assertEquals(AssistantCompetitionResultCreateRefusal.EXPIRED,AssistantCompetitionResultCreateRules.problem(r,r.expiresAt))
        val bad = listOf(
            r.copy(resultId = "bad-id"), r.copy(resultId = Ids.newId(now-1)),
            r.copy(clientSequence = 0), r.copy(clientRevision = DiaryRevision(0,now)),
            r.copy(eventName = null), r.copy(eventName = " "), r.copy(eventName = " event "), r.copy(eventName = "event\ntext"),
            r.copy(event = r.event.copy(poolM = 30)), r.copy(event = r.event.copy(distanceM = 1500)),
            r.copy(timeCs = 0), r.copy(timeCs = 600000), r.copy(date = LocalDate(2024, 2, 21)),
            r.copy(expiresAt = now + 300_001),
        )
        for (request in bad) assertEquals(AssistantCompetitionResultCreateRefusal.INVALID,AssistantCompetitionResultCreateRules.problem(request,now))
        assertFalse(r.toString().contains(r.eventName!!))
        assertFalse(r.toString().contains(r.clientId))
    }
}
