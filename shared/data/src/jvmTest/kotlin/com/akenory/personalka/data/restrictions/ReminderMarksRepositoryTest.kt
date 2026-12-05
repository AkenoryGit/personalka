package com.akenory.personalka.data.restrictions

import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.calendar.ZoneKind
import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.RestrictionFormRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.plus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Отметки «Сделано», перенос и заметка у напоминаний (шаг 5.49а). «Сейчас» — сб 05.12.2026 12:00. */
class ReminderMarksRepositoryTest {
    private lateinit var db: PersonalkaDatabase
    private val today = LocalDate(2026, 12, 5)
    private val now = LocalDateTime(today, LocalTime(12, 0))
    private var millis = ClubTime.toMillis(now)
    private lateinit var calendar: CalendarRepository
    private lateinit var restrictions: RestrictionRepository

    @BeforeTest
    fun open() = runBlocking {
        db = inMemoryPersonalkaDatabase()
        val settings = SettingsRepository(db) { millis }
        settings.completeFirstRun(CoachName("Соколов", "Андрей"), ReferenceRules.defaultPlaces, ReferenceRules.defaultTypes)
        calendar = CalendarRepository(db) { millis++ }
        restrictions = calendar.restrictions
        calendar.settings.savePersonal(true)
    }

    @AfterTest
    fun close() {
        db.close()
    }

    private suspend fun reminder(reason: String, start: LocalDateTime, weekdays: Set<DayOfWeek> = emptySet(), note: String = ""): String {
        val draft = RestrictionFormRules.newPersonal(start, BlockKind.REMINDER)
            .copy(reason = reason, weekly = weekdays.isNotEmpty(), weekdays = weekdays, note = note)
        assertIs<RestrictionSaveResult.Saved>(restrictions.save(null, draft))
        return db.scheduleDao().blocks().single { it.reason == reason && it.sync.deletedAt == null }.id
    }

    private suspend fun zone(id: String, date: LocalDate) =
        calendar.zones(date, date.plus(1, DateTimeUnit.DAY)).first().single { it.id == id && it.kind == ZoneKind.REMINDER }

    @Test
    fun noteKeptThroughEditAndShownInZone(): Unit = runBlocking {
        val id = reminder("Позвонить в сервис", LocalDateTime(today, LocalTime(9, 0)), note = "Спросить про гарантию")
        assertEquals("Спросить про гарантию", restrictions.stored(id)!!.note)
        val z = zone(id, today)
        assertEquals("Позвонить в сервис", z.title)
        assertEquals(PersonalFormat.reminderWhen(today, LocalTime(9, 0)), z.text)
        assertEquals("Спросить про гарантию", z.note)
        // Отметка не теряется при правке времени.
        assertNotNull(restrictions.markDone(id, today))
        val draft = restrictions.stored(id)!!
        assertIs<RestrictionSaveResult.Saved>(restrictions.save(id, RestrictionFormRules.withStart(draft, LocalTime(9, 30))))
        assertTrue(zone(id, today).marked)
        assertTrue(zone(id, today).label.startsWith(PersonalFormat.CHECK))
    }

    @Test
    fun markDoneAndUndo(): Unit = runBlocking {
        val id = reminder("Оплатить аренду дорожки", LocalDateTime(LocalDate(2026, 11, 30), LocalTime(9, 0)), setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY))
        // Сегодня в 9:00 — час прошёл; пн 30.11 тоже. Повтор начался 30.11 — сб 28.11 его ещё не было.
        assertEquals(listOf(LocalDate(2026, 11, 30), today), restrictions.overdue(now).first().map { it.date })
        val (message, undo) = assertNotNull(restrictions.markDone(id, today))
        assertEquals(PersonalFormat.marked(true), message)
        assertEquals(listOf(LocalDate(2026, 11, 30)), restrictions.overdue(now).first().map { it.date })
        // Повтор той же отметки — ничего.
        assertNull(restrictions.markDone(id, today))
        restrictions.undo(undo)
        assertEquals(2, restrictions.overdue(now).first().size)
        // «Не сделано» снимает.
        restrictions.markDone(id, today)
        assertEquals(PersonalFormat.marked(false), restrictions.markDone(id, today, done = false)!!.first)
        // «Личное» выключено — ничего нет.
        calendar.settings.savePersonal(false)
        assertTrue(restrictions.overdue(now).first().isEmpty())
    }

    @Test
    fun postponeOneOffMoves(): Unit = runBlocking {
        val id = reminder("Купить ласты", LocalDateTime(today, LocalTime(9, 0)), note = "Размер 38")
        val to = LocalDateTime(LocalDate(2026, 12, 6), LocalTime(9, 0))
        val (message, undo) = assertNotNull(restrictions.postpone(id, today, to))
        assertEquals(PersonalFormat.postponed(to), message)
        val moved = db.scheduleDao().block(id)!!
        assertEquals(LocalDate(2026, 12, 6), moved.date)
        assertEquals(1, db.scheduleDao().blocks().count { it.sync.deletedAt == null })
        assertTrue(restrictions.overdue(now).first().isEmpty())
        restrictions.undo(undo)
        assertEquals(today, db.scheduleDao().block(id)!!.date)
    }

    @Test
    fun postponeRepeatingSkipsDayAndAddsOneOff(): Unit = runBlocking {
        val id = reminder("Оплатить аренду дорожки", LocalDateTime(today, LocalTime(9, 0)), setOf(DayOfWeek.SATURDAY), note = "Карта в бардачке")
        val to = LocalDateTime(today, LocalTime(13, 0))
        val (_, undo) = assertNotNull(restrictions.postpone(id, today, to))
        assertTrue(today in db.scheduleDao().block(id)!!.skipDates)
        val copy = db.scheduleDao().blocks().single { it.id != id && it.sync.deletedAt == null }
        assertEquals(BlockKind.REMINDER, copy.kind)
        assertEquals(today, copy.date)
        assertEquals(LocalTime(13, 0), copy.startTime)
        assertEquals("Карта в бардачке", copy.note)
        assertTrue(restrictions.overdue(now).first().isEmpty())
        // В 14:00 перенесённое ещё не просрочено, в 14:01… ровно через час — да.
        assertEquals(listOf(copy.id), restrictions.overdue(LocalDateTime(today, LocalTime(14, 0))).first().map { it.id })
        restrictions.undo(undo)
        assertTrue(db.scheduleDao().block(copy.id)!!.sync.deletedAt != null)
        assertTrue(db.scheduleDao().block(id)!!.skipDates.isEmpty())
    }
}
