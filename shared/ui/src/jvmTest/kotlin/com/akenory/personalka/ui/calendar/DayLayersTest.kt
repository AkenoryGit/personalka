package com.akenory.personalka.ui.calendar

import com.akenory.personalka.data.calendar.CalendarTraining
import com.akenory.personalka.data.calendar.CalendarZone
import com.akenory.personalka.domain.calendar.GridHours
import com.akenory.personalka.domain.calendar.ZoneKind
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DayLayersTest {
    private val start = LocalDateTime(2026, 12, 14, 10, 0)
    private val cancelled = CalendarTraining("old", start, 60, "Отмена", "ПТ", "p", "ББ", "", true)
    private val live = cancelled.copy(id = "live", cancelled = false)
    private val task = CalendarZone("a", ZoneKind.PERSONAL, start.date, 600, 660, "", "", "", "Дело", "", "Дело", null)

    private fun day(items: List<CalendarTraining>, vararg tasks: CalendarZone) =
        dayBlocks(items, tasks.toList(), 360f, GridHours(8, 20), 60f)

    @Test
    fun personalCoversCancellationOnlyDuringOverlap() {
        val day = day(listOf(cancelled), task.copy(start = 630))
        val back = day.blocks.single()
        val front = day.zoneBlocks.single()
        assertEquals(back.width, front.width)
        assertEquals(back, day.cardAt(back.x + 5, front.y - 1))
        assertEquals(front, day.cardAt(back.x + 5, front.y))
    }

    @Test
    fun cancellationDoesNotTakeAColumnOrInterceptAnyCard() {
        val day = day(listOf(live, cancelled), task, task.copy(id = "b"))
        val back = day.blocks.single { it.cancelled }
        assertEquals(back, day.cards.first())
        assertEquals(4, day.cards.size)
        day.cards.drop(1).sortedBy { it.x }.forEachIndexed { i, card ->
            assertEquals(back.width / 3, card.width, 0.01f)
            assertEquals(back.x + i * card.width, card.x, 0.01f)
            assertEquals(card, day.cardAt(card.x + card.width / 2, card.y + 5))
        }
    }

    @Test
    fun freeTasksShareRightColumn() {
        val free = task.copy(free = true)
        val day = day(listOf(cancelled, live), free, free.copy(id = "b"))
        val (a, b) = day.zoneBlocks.sortedBy { it.x }
        assertTrue(a.width > 0)
        assertEquals(a.x + a.width, b.x, 0.01f)
        assertEquals(a, day.cardAt(a.x + 2, a.y + 5))
        assertEquals(b, day.cardAt(b.x + 2, b.y + 5))
    }
}
