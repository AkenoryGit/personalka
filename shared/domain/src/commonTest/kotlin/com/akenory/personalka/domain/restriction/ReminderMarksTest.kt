package com.akenory.personalka.domain.restriction

import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.format.ReminderFormat
import com.akenory.personalka.domain.home.TodoKind
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Отметки напоминаний, перенос и заметка (шаг 5.49а): просьба Дмитрия 05.12.2026. «Сегодня» — сб 05.12.2026. */
class ReminderMarksTest {
    private val today = LocalDate(2026, 12, 5)
    private fun at(h: Int, m: Int = 0, date: LocalDate = today) = LocalDateTime(date, LocalTime(h, m))

    private fun reminder(
        id: String = "r1",
        reason: String = "Оплатить аренду дорожки",
        start: LocalTime = LocalTime(9, 0),
        date: LocalDate? = today,
        weekdays: Set<DayOfWeek> = emptySet(),
        validFrom: LocalDate = LocalDate(2026, 11, 1),
        done: Set<LocalDate> = emptySet(),
        kind: BlockKind = BlockKind.REMINDER,
    ) = Restriction(
        id = id, locationId = Restriction.ALL_PLACES, reason = reason, startTime = start, endTime = LocalTime(start.hour, start.minute + 15),
        weekdays = weekdays, date = if (weekdays.isEmpty()) date else null, validFrom = validFrom, kind = kind, notifyMinutes = 0,
        note = "Карта клуба в бардачке", doneDates = done,
    )

    @Test
    fun overdueAfterAnHourUntilMarked() {
        val r = reminder()
        // 09:59 — ещё нет, 10:00 — час прошёл.
        assertTrue(PersonalRules.overdue(listOf(r), at(9, 59)).isEmpty())
        val list = PersonalRules.overdue(listOf(r), at(10, 0))
        assertEquals(listOf("r1/$today"), list.map { it.key })
        assertEquals("Карта клуба в бардачке", list.single().note)
        // Отмечено «Сделано» — уходит.
        assertTrue(PersonalRules.overdue(listOf(r.copy(doneDates = setOf(today))), at(12, 0)).isEmpty())
        // Дела и запреты отметок не знают.
        assertTrue(PersonalRules.overdue(listOf(reminder(kind = BlockKind.PERSONAL)), at(12, 0)).isEmpty())
    }

    @Test
    fun repeatingEachDayAndNotBeforeUpdate() {
        val daily = reminder(date = null, weekdays = DayOfWeek.entries.toSet())
        // Каждый день — отдельно; не дальше 14 дней назад.
        val all = PersonalRules.overdue(listOf(daily.copy(doneDates = setOf(LocalDate(2026, 12, 3)))), at(8, 0))
        assertEquals(PersonalRules.OVERDUE_DAYS - 1, all.size)
        assertEquals(LocalDate(2026, 11, 21), all.first().date)
        assertEquals(LocalDate(2026, 12, 4), all.last().date)
        // С дня обновления — только с него.
        val fromUpdate = PersonalRules.overdue(listOf(daily), at(10, 0), from = LocalDate(2026, 12, 4))
        assertEquals(listOf(LocalDate(2026, 12, 4), today), fromUpdate.map { it.date })
        assertEquals(setOf(LocalDate(2026, 12, 4), today), PersonalRules.overdueDays(fromUpdate))
    }

    @Test
    fun doneDayHasNoNotification() {
        val daily = reminder(date = null, weekdays = DayOfWeek.entries.toSet(), done = setOf(today))
        val alerts = PersonalRules.alerts(listOf(daily), today, LocalDate(2026, 12, 6))
        assertEquals(listOf(LocalDate(2026, 12, 6)), alerts.map { it.date })
    }

    @Test
    fun postponeHourAndTomorrow() {
        val start = at(9, 0, LocalDate(2026, 12, 4))
        assertEquals(at(11, 45), PersonalRules.postponeTo(PostponeChoice.HOUR, start, at(10, 41)))
        assertEquals(at(11, 40), PersonalRules.postponeTo(PostponeChoice.HOUR, start, at(10, 40)))
        // Поздно вечером — на завтра.
        assertEquals(at(0, 10, LocalDate(2026, 12, 6)), PersonalRules.postponeTo(PostponeChoice.HOUR, start, at(23, 7)))
        // «Завтра в это время» — от сегодня, во время напоминания.
        assertEquals(at(9, 0, LocalDate(2026, 12, 6)), PersonalRules.postponeTo(PostponeChoice.TOMORROW, start, at(10, 41)))
    }

    @Test
    fun postponedDraftIsOneOffWithNote() {
        val weekly = reminder(date = null, weekdays = setOf(DayOfWeek.MONDAY))
        val draft = RestrictionFormRules.postponed(weekly, at(18, 30))
        assertEquals(today, draft.date)
        assertEquals(LocalTime(18, 30), draft.start)
        assertEquals(LocalTime(18, 45), draft.end)
        assertTrue(!draft.weekly && !draft.monthly && draft.weekdays.isEmpty())
        assertEquals("Карта клуба в бардачке", draft.note)
        assertEquals(0, draft.notifyMinutes)
    }

    @Test
    fun noteTrimmedOnlyForPersonal() {
        val task = RestrictionFormRules.newPersonal(at(14), BlockKind.PERSONAL).copy(reason = "Стоматолог", note = "  взять полис  ")
        assertEquals("взять полис", RestrictionFormRules.toRestriction("p", task).note)
        assertEquals("взять полис", RestrictionFormRules.draftOf(RestrictionFormRules.toRestriction("p", task)).note)
        val restriction = RestrictionFormRules.new(at(14), "bb").copy(reason = "Группа", note = "лишнее")
        assertEquals("", RestrictionFormRules.toRestriction("x", restriction).note)
    }

    @Test
    fun wordsForScreenAndDigest() {
        assertEquals("Перенесено на вс 06.12, 09:00", PersonalFormat.postponed(at(9, 0, LocalDate(2026, 12, 6))))
        assertEquals("сб 05.12 · 09:00", PersonalFormat.reminderWhen(today, LocalTime(9, 0)))
        val items = listOf(at(9, 0) to "Аренда", at(18, 0, LocalDate(2026, 12, 4)) to "Позвонить", at(10, 0) to "Ласты", at(11, 0) to "Сервис")
        assertEquals("09:00 Аренда, пт 04.12 18:00 Позвонить, 10:00 Ласты и ещё 1", PersonalFormat.overdueNote(items, today))
        assertEquals("2\u00A0напоминания без отметки", ReminderFormat.digest(listOf(TodoKind.REMINDERS to 2)).replaceFirstChar { it.lowercaseChar() })
    }
}
