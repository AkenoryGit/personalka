package com.akenory.personalka.data.calendar

import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.Samples
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.groups.GroupRepository
import com.akenory.personalka.data.restrictions.RestrictionSaveResult
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.calendar.CalendarSearch
import com.akenory.personalka.domain.calendar.SearchFilter
import com.akenory.personalka.domain.calendar.SearchKind
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.group.GroupDraft
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.RestrictionFormRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Поиск по календарю и «Мои дела» (ТЗ 5.3, шаг 5.48а). «Сегодня» — пт 04.12.2026. Имена придуманы. */
class CalendarSearchRepositoryTest {
    private lateinit var db: PersonalkaDatabase
    private val today = LocalDate(2026, 12, 4)
    private var millis = ClubTime.toMillis(LocalDateTime(today, LocalTime(9, 0)))
    private lateinit var calendar: CalendarRepository
    private lateinit var clients: ClientRepository
    private lateinit var groups: GroupRepository
    private lateinit var settings: SettingsRepository

    @BeforeTest
    fun open() = runBlocking {
        db = inMemoryPersonalkaDatabase()
        settings = SettingsRepository(db) { millis }
        settings.completeFirstRun(CoachName("Соколов", "Андрей"), ReferenceRules.defaultPlaces, ReferenceRules.defaultTypes)
        calendar = CalendarRepository(db) { millis++ }
        clients = ClientRepository(db) { millis++ }
        groups = GroupRepository(db) { millis++ }
    }

    @AfterTest
    fun close() {
        db.close()
    }

    private suspend fun typeId(short: String) = settings.types.first().single { it.shortName == short }.id

    private suspend fun placeId(short: String) = settings.places.first().single { it.shortName == short }.id

    private suspend fun training(type: String, start: LocalDateTime, clientIds: List<String> = emptyList(), groupId: String? = null, status: TrainingStatus = TrainingStatus.PLANNED): String {
        val t = Samples.training(typeId(type), placeId("ДБ"), start).copy(durationMin = 60, groupId = groupId, status = status)
        db.trainingDao().upsertTraining(t)
        clientIds.forEach { db.trainingDao().upsertParticipation(Samples.participation(t.id, it).copy(status = com.akenory.personalka.domain.model.ParticipationStatus.EXPECTED, behavior = null, cancelReason = null, notifiedAt = null)) }
        return t.id
    }

    private fun at(date: LocalDate, h: Int) = LocalDateTime(date, LocalTime(h, 0))

    private suspend fun personal(reason: String, kind: BlockKind, start: LocalDateTime, weekdays: Set<DayOfWeek> = emptySet()) {
        val draft = RestrictionFormRules.newPersonal(start, kind).copy(reason = reason, weekly = weekdays.isNotEmpty(), weekdays = weekdays)
        assertIs<RestrictionSaveResult.Saved>(calendar.restrictions.save(null, draft))
    }

    private suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL, days: Int = CalendarSearch.AHEAD_DAYS) =
        calendar.search.search(query, filter, today, days).first()

    @Test
    fun trainingsTasksAndGroupComposition(): Unit = runBlocking {
        calendar.settings.savePersonal(true)
        val orlov = clients.create(ClientDraft("Орлов", "Артём"))
        val orlova = clients.create(ClientDraft("Орлова", "Мария"))
        val group = groups.create(GroupDraft("Дельфины", typeId("Группа"), placeId("ДБ")))
        groups.addMember(group, orlova, LocalDate(2026, 9, 1))
        val pt = training("ПТ", at(today, 16), listOf(orlov))
        // В группе Орлова в составе, но на эту тренировку не записана.
        val dolphins = training("Группа", at(LocalDate(2026, 12, 10), 18), groupId = group)
        val past = training("ПТ", at(LocalDate(2026, 12, 1), 16), listOf(orlov))
        // Дежурство не ищется, даже по месту.
        training("Деж", at(today, 8))
        personal("Купить ласты Орлову", BlockKind.PERSONAL, at(today, 19))
        personal("Стоматолог", BlockKind.PERSONAL, at(LocalDate(2026, 12, 9), 14))

        val found = search("ОРЛОВ")
        assertEquals(listOf(pt, "", dolphins), found.ahead.flatMap { it.hits }.map { if (it.kind == SearchKind.TRAINING) it.id else "" })
        assertEquals("Купить ласты Орлову", found.ahead.first().hits[1].title)
        assertEquals("Группа «Дельфины»", found.ahead.last().hits.single().title)
        assertTrue(found.ahead.last().hits.single().line.endsWith("Орлова Мария в составе"))
        assertEquals(listOf(past), found.past.flatMap { it.hits }.map { it.id })
        assertTrue(found.complete)

        // Чипы: только тренировки, только дела.
        assertEquals(listOf(pt, dolphins), search("орлов", SearchFilter.TRAININGS).ahead.flatMap { it.hits }.map { it.id })
        assertEquals(listOf("Купить ласты Орлову"), search("орлов", SearchFilter.TASKS).ahead.flatMap { it.hits }.map { it.title })
        // По месту — тренировки без дежурства.
        assertEquals(3, search("детский").let { it.aheadCount + it.pastCount })

        // Без слова: «Мои дела» — все дела впереди; с другим чипом — пусто (на экране подсказка).
        assertEquals(listOf("Купить ласты Орлову", "Стоматолог"), search("", SearchFilter.TASKS).ahead.flatMap { it.hits }.map { it.title })
        assertTrue(search("", SearchFilter.ALL).isEmpty)
    }

    @Test
    fun repeatingByDaysAndLoadedInPortions(): Unit = runBlocking {
        calendar.settings.savePersonal(true)
        personal("Оплатить аренду дорожки", BlockKind.REMINDER, at(LocalDate(2026, 11, 2), 9), setOf(DayOfWeek.MONDAY))
        val first = search("", SearchFilter.TASKS, days = 14)
        assertEquals(listOf(LocalDate(2026, 12, 7), LocalDate(2026, 12, 14)), first.ahead.map { it.date })
        assertTrue(first.ahead.flatMap { it.hits }.all { it.repeating && it.kind == SearchKind.REMINDER })
        // Повтор без конца — дальше есть ещё: список подгрузится.
        assertFalse(first.complete)
        assertEquals(4, search("", SearchFilter.TASKS, days = 28).aheadCount)
        // Прошедшее — от вчера назад: пн 30.11, 23.11, … с 02.11.
        assertEquals(listOf(LocalDate(2026, 11, 30), LocalDate(2026, 11, 23), LocalDate(2026, 11, 16), LocalDate(2026, 11, 9), LocalDate(2026, 11, 2)), first.past.map { it.date })
    }

    @Test
    fun personalOffIsNotSearched(): Unit = runBlocking {
        calendar.settings.savePersonal(true)
        personal("Стоматолог", BlockKind.PERSONAL, at(today, 14))
        assertTrue(calendar.search.tasksEnabled.first())
        calendar.settings.savePersonal(false)
        assertFalse(calendar.search.tasksEnabled.first())
        assertTrue(search("стомат").isEmpty)
        assertTrue(search("", SearchFilter.TASKS).isEmpty)
    }
}
