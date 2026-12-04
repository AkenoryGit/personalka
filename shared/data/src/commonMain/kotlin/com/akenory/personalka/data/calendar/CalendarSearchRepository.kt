package com.akenory.personalka.data.calendar

import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.entity.GroupMemberEntity
import com.akenory.personalka.data.restrictions.toRestriction
import com.akenory.personalka.domain.calendar.CalendarSearch
import com.akenory.personalka.domain.calendar.SearchFilter
import com.akenory.personalka.domain.calendar.SearchHit
import com.akenory.personalka.domain.calendar.SearchResult
import com.akenory.personalka.domain.calendar.SearchText
import com.akenory.personalka.domain.calendar.SearchableTraining
import com.akenory.personalka.domain.client.ClientName
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.Restriction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/**
 * Поиск по календарю и «Мои дела» (ТЗ 5.3, шаг 5.48а). Тренировки — все строки базы (серии и так разложены по дням),
 * с клиентами, группой и её составом на день, типом и местом; дежурства и текст дневника не ищутся. Свои дела и
 * напоминания — только когда «Личное» включено в настройках, повторяющиеся раскрываются по дням: вперёд — на
 * [aheadDays][search] дней (дальше подгружается при прокрутке), назад — не дальше [CalendarSearch.PAST_DAYS].
 */
class CalendarSearchRepository(private val db: PersonalkaDatabase) {
    private val trainingDao = db.trainingDao()
    private val clients = db.clientDao()
    private val reference = db.referenceDao()
    private val coaches = db.coachDao()
    private val schedule = db.scheduleDao()

    /** Дела и напоминания включены (5.10е): иначе чипов на экране поиска нет — ищутся только тренировки. */
    val tasksEnabled: Flow<Boolean> = coaches.observeSettings().map { it?.personalEnabled == true }

    /**
     * Что нашлось по [query] с чипом [filter] на день [today]. Без слова — только «Мои дела» (чип «Дела и напоминания»);
     * с другим чипом — пусто: экран показывает подсказку.
     */
    fun search(query: String, filter: SearchFilter, today: LocalDate, aheadDays: Int = CalendarSearch.AHEAD_DAYS): Flow<SearchResult> {
        val words = SearchText.words(query)
        if (words.isEmpty() && filter != SearchFilter.TASKS) return flowOf(SearchResult.EMPTY)
        val until = today.plus(aheadDays, DateTimeUnit.DAY)
        val trainings = if (filter.trainings && words.isNotEmpty()) searchable() else flowOf(emptyList())
        val tasks = if (filter.tasks) personalBlocks() else flowOf(emptyList())
        return combine(trainings, tasks) { list, blocks ->
            val found = list.mapNotNull { CalendarSearch.training(it, words) }
            val shown = found.filter { it.date < until }
            val hits: List<SearchHit> = shown + CalendarSearch.tasks(blocks, words, CalendarSearch.pastFrom(today), until)
            val complete = found.size == shown.size && !CalendarSearch.tasksGoOn(blocks, words, until)
            CalendarSearch.result(hits, today, until, complete)
        }
    }

    /** Свои дела и напоминания; «Личное» выключено — их нет, как и в календаре. */
    private fun personalBlocks(): Flow<List<Restriction>> =
        combine(schedule.observeBlocks(), coaches.observeSettings()) { blocks, settings ->
            if (settings?.personalEnabled != true) {
                emptyList()
            } else {
                blocks.filter { it.kind == BlockKind.PERSONAL || it.kind == BlockKind.REMINDER }.map { it.toRestriction() }
            }
        }

    /** Все тренировки словами, без дежурств. */
    private fun searchable(): Flow<List<SearchableTraining>> {
        val names = combine(
            reference.observeTrainingTypes(),
            reference.observeLocations(),
            clients.observeGroups(),
            clients.observeAllClients(),
            clients.observeAllMembers(),
        ) { types, places, groups, people, members ->
            Lookup(
                types.associateBy { it.id },
                places.associateBy { it.id },
                groups.associate { it.id to it.name },
                people.associate { it.id to ClientName(it.lastName, it.firstName, it.middleName).short },
                members.groupBy { it.groupId },
            )
        }
        return combine(
            trainingDao.observeTrainingsBetween(EARLIEST, LATEST),
            trainingDao.observeParticipationsBetween(EARLIEST, LATEST),
            names,
        ) { list, participations, n ->
            val byTraining = participations.groupBy { it.trainingId }
            list.mapNotNull { t ->
                val type = n.types[t.typeId]
                if (type?.kind == TrainingKind.DUTY) return@mapNotNull null
                val place = n.places[t.locationId]
                // Клиенты — в порядке записи, как на блоке календаря.
                val people = byTraining[t.id].orEmpty().sortedWith(compareBy({ it.sync.createdAt }, { it.id })).mapNotNull { n.clients[it.clientId] }
                val date = t.start.date
                val members = t.groupId?.let { id -> n.members[id].orEmpty().filter { it.on(date) }.mapNotNull { n.clients[it.clientId] } }.orEmpty()
                SearchableTraining(
                    id = t.id,
                    start = t.start,
                    durationMin = t.durationMin,
                    typeShort = type?.shortName.orEmpty(),
                    typeName = type?.name.orEmpty(),
                    placeShort = place?.shortName.orEmpty(),
                    placeName = place?.name.orEmpty(),
                    color = place?.color.orEmpty(),
                    color2 = place?.color2.orEmpty(),
                    clients = people,
                    groupName = t.groupId?.let { n.groups[it] },
                    members = members,
                    cancelled = t.status == TrainingStatus.CANCELLED,
                )
            }
        }
    }

    private class Lookup(
        val types: Map<String, com.akenory.personalka.data.db.entity.TrainingTypeEntity>,
        val places: Map<String, com.akenory.personalka.data.db.entity.LocationEntity>,
        val groups: Map<String, String>,
        val clients: Map<String, String>,
        val members: Map<String, List<GroupMemberEntity>>,
    )

    private companion object {
        val EARLIEST = LocalDateTime(LocalDate(2000, 1, 1), LocalTime(0, 0))
        val LATEST = LocalDateTime(LocalDate(2200, 1, 1), LocalTime(0, 0))
    }
}

private fun GroupMemberEntity.on(date: LocalDate): Boolean = fromDate <= date && (toDate == null || toDate >= date)
