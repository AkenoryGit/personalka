package com.akenory.personalka.domain.widget

import com.akenory.personalka.domain.watch.WatchSlot
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Идущая тренировка на экране блокировки (шаг 5.53). */
class LiveTrainingTest {
    private val sunday = LocalDate(2026, 11, 8)

    private fun slot(id: String, hour: Int, name: String? = "Клиент $id", place: String = "ББ", type: String = "ПТ", minutes: Int = 50, marked: Boolean = false, day: Int = 8, minute: Int = 0) =
        WidgetSlot(WatchSlot(id, LocalDateTime(2026, 11, day, hour, minute), minutes, type, place, name, group = false, marked = marked), "blue")

    private fun day(vararg slots: WidgetSlot) = WidgetDay(sunday, slots.toList(), money = null)

    private fun at(hour: Int, minute: Int, day: Int = 8) = LocalDateTime(2026, 11, day, hour, minute)

    private fun s(text: String) = text.replace('_', '\u00A0')

    @Test
    fun runningShowsWhoUntilWhenAndNext() {
        val live = LiveRules.now(day(slot("a", 11), slot("b", 12), slot("c", 13)), at(11, 24))!!
        assertEquals("a", live.id)
        assertEquals("Клиент a", live.title)
        assertEquals(s("ПТ · ББ · до_11:50\nДальше в_12:00 · Клиент b"), live.text)
        assertEquals(s("до_11:50"), live.untilText)
        assertEquals(24, live.passed)
        assertEquals(50, live.minutes)
        assertEquals(at(11, 50), live.end)
    }

    @Test
    fun namesStayOutOfPublicText() {
        // Телефон прячет содержимое уведомлений — на блокировке ни своего, ни следующего имени.
        val live = LiveRules.now(day(slot("a", 11), slot("b", 12)), at(11, 0))!!
        assertEquals(s("ПТ · ББ · до_11:50"), live.publicText)
        assertEquals("Идёт тренировка", LiveRules.PUBLIC_TITLE)
    }

    @Test
    fun nextPlaceOnlyWhenItIsAnother() {
        assertEquals(s("Дальше в_12:00 · Клиент b · МБ"), LiveRules.now(day(slot("a", 11), slot("b", 12, place = "МБ")), at(11, 10))!!.text.lines()[1])
        assertEquals("Последняя на сегодня", LiveRules.now(day(slot("a", 11), slot("b", 7, day = 9)), at(11, 10))!!.text.lines()[1])
        // Уже отмеченная следующая — не следующая.
        assertEquals("Последняя на сегодня", LiveRules.now(day(slot("a", 11), slot("b", 12, marked = true)), at(11, 10))!!.text.lines()[1])
    }

    @Test
    fun nothingBeforeStartAfterEndAndWhenMarked() {
        val d = day(slot("a", 11))
        assertNull(LiveRules.now(d, at(10, 59)))
        assertEquals("a", LiveRules.now(d, at(11, 0))?.id)
        assertEquals("a", LiveRules.now(d, at(11, 49))?.id)
        assertNull(LiveRules.now(d, at(11, 50)))
        // «Проведено» раньше конца — карточка уходит сразу.
        assertNull(LiveRules.now(day(slot("a", 11, marked = true)), at(11, 20)))
        assertNull(LiveRules.now(day(), at(11, 20)))
    }

    @Test
    fun overlappingShowsTheFirstAndThenTheSecond() {
        val d = day(slot("a", 11), slot("b", 11, minute = 30))
        assertEquals("a", LiveRules.now(d, at(11, 40))?.id)
        // Вторая уже началась — «Дальше» о ней не говорит.
        assertEquals("Последняя на сегодня", LiveRules.now(d, at(11, 40))!!.text.lines()[1])
        assertEquals("b", LiveRules.now(d, at(11, 55))?.id)
    }

    @Test
    fun withoutNameTypeIsTitle() {
        assertEquals("Деж", LiveRules.now(day(slot("d", 15, name = null, type = "Деж", place = "")), at(15, 5))?.title)
        assertEquals(s("Деж · до_15:50"), LiveRules.now(day(slot("d", 15, name = null, type = "Деж", place = "")), at(15, 5))?.publicText)
    }

    @Test
    fun wakesAtNextUnmarkedStart() {
        val d = day(slot("a", 11), slot("b", 12, marked = true), slot("c", 13), slot("e", 7, day = 9))
        assertEquals(at(11, 0), LiveRules.nextStart(d, at(10, 0)))
        // В минуту начала — уже следующая: идущую показали.
        assertEquals(at(13, 0), LiveRules.nextStart(d, at(11, 0)))
        assertEquals(at(7, 0, day = 9), LiveRules.nextStart(d, at(13, 0)))
        assertNull(LiveRules.nextStart(d, at(7, 0, day = 9)))
    }
}
