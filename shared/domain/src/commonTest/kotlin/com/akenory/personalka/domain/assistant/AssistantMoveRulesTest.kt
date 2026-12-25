package com.akenory.personalka.domain.assistant

import com.akenory.personalka.domain.ClubTime
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AssistantMoveRulesTest {
    private val now = LocalDateTime(2026, 10, 20, 15, 40)
    private val millis = ClubTime.toMillis(now)
    private val request = AssistantMoveRequest(
        "synthetic-command", "local-coach", "training",
        AssistantMoveRevision(2, millis - 1000, LocalDateTime(2026,10,20,17,0), 50, "type", "place"),
        LocalDateTime(2026,10,20,18,0), millis, millis + AssistantMoveRules.MAX_TTL_MS,
    )
    @Test fun onlyFutureSameDayExactMinuteAndValidDuration() {
        assertNull(AssistantMoveRules.problem(request,millis,now))
        assertEquals(AssistantMoveRefusal.INVALID_TIME, AssistantMoveRules.problem(request.copy(newStart = LocalDateTime(2026,10,21,18,0)),millis,now))
        assertEquals(AssistantMoveRefusal.INVALID_TIME, AssistantMoveRules.problem(request.copy(newStart = LocalDateTime(2026,10,20,15,0)),millis,now))
        assertEquals(AssistantMoveRefusal.INVALID_TIME, AssistantMoveRules.problem(request.copy(newStart = LocalDateTime(2026,10,20,23,30)),millis,now))
        assertEquals(AssistantMoveRefusal.INVALID_TIME, AssistantMoveRules.problem(request.copy(newStart = LocalDateTime(2026,10,20,18,0,1)),millis,now))
        assertEquals(AssistantMoveRefusal.INVALID_TIME, AssistantMoveRules.problem(request.copy(newStart = request.expected.start),millis,now))
    }
    @Test fun staleExpiredAndNonMonotonicClockFailClosed() {
        assertEquals(AssistantMoveRefusal.EXPIRED, AssistantMoveRules.problem(request,request.expiresAt,now))
        assertEquals(AssistantMoveRefusal.EXPIRED, AssistantMoveRules.problem(request.copy(expiresAt=millis+AssistantMoveRules.MAX_TTL_MS+1),millis,now))
        assertEquals(AssistantMoveRefusal.EXPIRED, AssistantMoveRules.problem(request,millis-1,now))
        assertEquals(AssistantMoveRefusal.CLOCK_CONFLICT, AssistantMoveRules.problem(request.copy(expected=request.expected.copy(updatedAt=millis)),millis,now))
        assertEquals(AssistantMoveRefusal.INVALID_REQUEST, AssistantMoveRules.problem(request.copy(trainingId="bad id"),millis,now))
    }
}
