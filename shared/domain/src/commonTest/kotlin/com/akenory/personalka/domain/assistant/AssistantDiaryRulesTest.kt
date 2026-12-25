package com.akenory.personalka.domain.assistant

import kotlinx.datetime.LocalDateTime
import kotlin.test.*

class AssistantDiaryRulesTest{
    private val stamp=DiaryRevision(1,900)
    private fun req()=AssistantDiaryRequest("cmd","coach","training","client","participation",stamp,stamp,
        LocalDateTime(2026,12,26,13,0),"Observed fact",null,null,null,1000,2000)

    @Test fun createOnlyAndExplicitOptionalTarget(){
        val r=req()
        assertNull(AssistantDiaryRules.problem(r,1000))
        assertEquals(AssistantDiaryRefusal.INVALID,AssistantDiaryRules.problem(r.copy(fact="   "),1000))
        assertEquals(AssistantDiaryRefusal.INVALID,AssistantDiaryRules.problem(r.copy(behavior=""),1000))
        assertEquals(AssistantDiaryRefusal.INVALID,AssistantDiaryRules.problem(r.copy(nextPlan="Next"),1000))
        assertEquals(AssistantDiaryRefusal.INVALID,AssistantDiaryRules.problem(r.copy(nextPlan="Next",target=DiaryNextTarget.Client("foreign",stamp)),1000))
        assertNull(AssistantDiaryRules.problem(r.copy(nextPlan="Next",target=DiaryNextTarget.Client("client",stamp)),1000))
    }

    @Test fun expiredOrFutureRevisionRefused(){
        val r=req()
        assertEquals(AssistantDiaryRefusal.EXPIRED,AssistantDiaryRules.problem(r,2000))
        assertEquals(AssistantDiaryRefusal.INVALID,AssistantDiaryRules.problem(r,999))
        assertEquals(AssistantDiaryRefusal.INVALID,AssistantDiaryRules.problem(r.copy(trainingRevision=DiaryRevision(1,1001)),1000))
        assertEquals(AssistantDiaryRefusal.INVALID,AssistantDiaryRules.problem(r.copy(fact="a".repeat(4097)),1000))
    }
}
