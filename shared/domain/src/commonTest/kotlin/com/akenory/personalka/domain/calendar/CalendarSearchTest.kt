package com.akenory.personalka.domain.calendar

import com.akenory.personalka.domain.format.CalendarSearchFormat
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.Restriction
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Поиск по календарю и «Мои дела» (ТЗ 5.3, шаг 5.48а): примеры с макета «Поиск „орлов“» и «Мои дела». */
class CalendarSearchTest {
    private val today = LocalDate(2026, 12, 4) // пятница

    private fun training(
        id: String,
        date: LocalDate,
        hour: Int,
        clients: List<String> = listOf("Орлов Артём"),
        group: String? = null,
        members: List<String> = emptyList(),
        cancelled: Boolean = false,
    ) = SearchableTraining(
        id = id,
        start = LocalDateTime(date, LocalTime(hour, 0)),
        durationMin = 60,
        typeShort = if (group != null) "Гр" else "ПТ",
        typeName = if (group != null) "Групповая" else "Персональная",
        placeShort = "ДБ",
        placeName = "Детский бассейн",
        clients = clients,
        groupName = group,
        members = members,
        cancelled = cancelled,
    )

    private fun task(
        id: String,
        reason: String,
        kind: BlockKind = BlockKind.PERSONAL,
        date: LocalDate? = today,
        from: LocalTime = LocalTime(19, 0),
        to: LocalTime = LocalTime(19, 30),
        weekdays: Set<DayOfWeek> = emptySet(),
        validFrom: LocalDate = LocalDate(2026, 11, 1),
        validTo: LocalDate? = null,
    ) = Restriction(
        id = id, locationId = Restriction.ALL_PLACES, reason = reason, startTime = from, endTime = to,
        weekdays = weekdays, date = if (weekdays.isEmpty()) date else null, validFrom = validFrom, validTo = validTo, kind = kind,
    )

    @Test
    fun wordsIgnoreCaseAndYo() {
        val words = SearchText.words("  ОРЛОВ  артем ")
        assertEquals(listOf("орлов", "артем"), words)
        assertTrue(SearchText.matchesAll(words, listOf("Орлов Артём")))
        // Внутри слова тоже: «лов» — в «Орлов».
        assertTrue(SearchText.matchesAll(SearchText.words("лов"), listOf("Орлов Артём")))
        assertFalse(SearchText.matchesAll(SearchText.words("орлов ева"), listOf("Орлов Артём")))
        assertTrue(SearchText.words("   ").isEmpty())
    }

    @Test
    fun highlightRangesInOriginalText() {
        assertEquals(listOf(13..17), SearchText.ranges("Купить ласты Орлову", SearchText.words("орлов")))
        assertEquals(listOf(0..4, 6..10), SearchText.ranges("Орлов Артём", SearchText.words("артем орлов")))
        // Пересекающиеся совпадения сливаются.
        assertEquals(listOf(0..4), SearchText.ranges("Орлов", SearchText.words("орл лов")))
        assertTrue(SearchText.ranges("Стоматолог", SearchText.words("орлов")).isEmpty())
    }

    @Test
    fun trainingFoundByClientTypeAndPlace() {
        val t = training("t1", today, 16)
        val hit = assertNotNull(CalendarSearch.training(t, SearchText.words("орлов")))
        assertEquals("ПТ · Орлов Артём", hit.title)
        assertEquals("16:00–17:00 · Детский бассейн", hit.line)
        assertEquals(16 * 60, hit.start)
        assertNotNull(CalendarSearch.training(t, SearchText.words("детский")))
        assertNotNull(CalendarSearch.training(t, SearchText.words("персональная орлов")))
        assertNull(CalendarSearch.training(t, SearchText.words("белова")))
        // Без слова тренировки не показываются.
        assertNull(CalendarSearch.training(t, emptyList()))
    }

    @Test
    fun groupFoundByChildInComposition() {
        val t = training(
            "g1", LocalDate(2026, 12, 10), 18, clients = listOf("Белова Ева", "Орлова Мария"),
            group = "Дельфины", members = listOf("Белова Ева", "Орлова Мария"),
        )
        val hit = assertNotNull(CalendarSearch.training(t, SearchText.words("орлов")))
        assertEquals("Группа «Дельфины»", hit.title)
        assertEquals("18:00–19:00 · Орлова Мария в составе", hit.line)
        // По названию группы — строка с местом.
        assertEquals("18:00–19:00 · Детский бассейн", CalendarSearch.training(t, SearchText.words("дельф"))?.line)
    }

    @Test
    fun repeatingTaskEveryDayWithRepeatMark() {
        val weekly = task("r1", "Оплатить аренду дорожки", BlockKind.REMINDER, from = LocalTime(9, 0), to = LocalTime(9, 15), weekdays = setOf(DayOfWeek.MONDAY))
        val once = task("p1", "Купить ласты Орлову")
        val hits = CalendarSearch.tasks(listOf(weekly, once), emptyList(), today, LocalDate(2026, 12, 15))
        assertEquals(
            listOf("p1" to today, "r1" to LocalDate(2026, 12, 7), "r1" to LocalDate(2026, 12, 14)),
            hits.map { it.id to it.date },
        )
        val reminder = hits[1]
        assertEquals(SearchKind.REMINDER, reminder.kind)
        assertEquals(CalendarSearchFormat.REMINDER_LINE, reminder.line)
        assertTrue(reminder.repeating)
        assertEquals("дело · до 19:30", hits[0].line)
        assertFalse(hits[0].repeating)
        assertEquals("19:00", CalendarSearch.time(hits[0]))
        // По слову — только подходящие; запреты не ищутся.
        val restriction = task("x", "Орлов на соревнованиях", kind = BlockKind.RESTRICTION)
        assertEquals(listOf("p1"), CalendarSearch.tasks(listOf(weekly, once, restriction), SearchText.words("орлов"), today, LocalDate(2026, 12, 15)).map { it.id })
    }

    @Test
    fun tasksGoOnPastTheWindow() {
        val weekly = task("r1", "Аренда", weekdays = setOf(DayOfWeek.MONDAY))
        val ended = task("r2", "Сборы", weekdays = setOf(DayOfWeek.MONDAY), validTo = LocalDate(2026, 12, 20))
        val later = LocalDate(2027, 1, 1)
        assertTrue(CalendarSearch.tasksGoOn(listOf(weekly), emptyList(), later))
        assertFalse(CalendarSearch.tasksGoOn(listOf(ended), emptyList(), later))
        assertTrue(CalendarSearch.tasksGoOn(listOf(task("p", "Врач", date = LocalDate(2027, 3, 1))), emptyList(), later))
        assertFalse(CalendarSearch.tasksGoOn(listOf(weekly), SearchText.words("врач"), later))
    }

    @Test
    fun daysAheadAndPast() {
        val words = SearchText.words("орлов")
        val hits = listOf(
            training("a", LocalDate(2026, 12, 8), 17),
            training("b", today, 16),
            training("c", LocalDate(2026, 12, 2), 16),
            training("d", LocalDate(2026, 11, 25), 16),
            training("far", LocalDate(2027, 3, 1), 16),
        ).mapNotNull { CalendarSearch.training(it, words) } +
            CalendarSearch.tasks(listOf(task("p1", "Купить ласты Орлову")), words, today, LocalDate(2026, 12, 5)) +
            CalendarSearch.tasks(listOf(task("p0", "Позвонить Орловым", date = LocalDate(2026, 12, 5))), words, today, LocalDate(2026, 12, 6))
        val result = CalendarSearch.result(hits, today, until = LocalDate(2027, 2, 2), complete = false)
        assertEquals(
            listOf("Сегодня, пт\u00A004.12", "Завтра, сб\u00A005.12", "вт\u00A008.12"),
            result.ahead.map { it.title },
        )
        // В дне — по времени: тренировка в 16:00, дело в 19:00. За окном подгрузки — пока не видно.
        assertEquals(listOf("b", "p1"), result.ahead.first().hits.map { it.id })
        assertEquals(4, result.aheadCount)
        // Прошедшее — от вчера назад.
        assertEquals(listOf(LocalDate(2026, 12, 2), LocalDate(2026, 11, 25)), result.past.map { it.date })
        assertEquals(2, result.pastCount)
        assertEquals("впереди 4", CalendarSearchFormat.ahead(result.aheadCount))
        assertEquals("Прошло · 23", CalendarSearchFormat.past(23))
    }

    @Test
    fun filterRememberedByCode() {
        assertEquals(SearchFilter.TASKS, SearchFilter.parse(SearchFilter.TASKS.code))
        assertEquals(SearchFilter.ALL, SearchFilter.parse(null))
        assertEquals(SearchFilter.ALL, SearchFilter.parse("старое"))
        assertTrue(SearchFilter.ALL.trainings && SearchFilter.ALL.tasks)
        assertFalse(SearchFilter.TASKS.trainings)
        assertFalse(SearchFilter.TRAININGS.tasks)
    }
}
