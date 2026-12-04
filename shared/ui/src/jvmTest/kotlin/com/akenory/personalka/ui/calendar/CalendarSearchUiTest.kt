package com.akenory.personalka.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.restrictions.RestrictionSaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.calendar.SearchFilter
import com.akenory.personalka.domain.calendar.SearchHit
import com.akenory.personalka.domain.calendar.SearchKind
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.format.CalendarSearchFormat
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.RestrictionFormRules
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.TestData
import com.akenory.personalka.ui.awaitNode
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Поиск по календарю и «Мои дела» (ТЗ 5.3, шаг 5.48б): лупа в шапке, слово, чипы, нажатие — день с миганием блока;
 * на разложенном — список слева, день справа. «Сейчас» — вт 20.10.2026 15:40. Имена придуманы.
 */
@OptIn(ExperimentalTestApi::class)
class CalendarSearchUiTest {
    private val folded = 412.dp
    private val unfolded = 900.dp
    private val height = 960.dp
    private val settings = TestData.ready()
    private val clients = TestData.clientsOf(settings)
    private val db = TestData.dbOf(settings)
    private val calendar = TestData.calendarOf(settings)
    private val prefs = MemoryPrefs()
    private val today = TestData.now.date
    private val thursday = today.plus(2, DateTimeUnit.DAY)
    private var millis = ClubTime.toMillis(TestData.now)

    /** ПТ с клиентом в ББ. */
    private fun training(date: LocalDate, hour: Int, last: String, first: String): String = runBlocking {
        val coach = db.coachDao().currentCoach()!!.id
        val id = Ids.newId(millis++)
        db.trainingDao().upsertTraining(
            TrainingEntity(
                id = id,
                sync = SyncFields.new(coach, millis++),
                typeId = settings.types.first().single { it.shortName == "ПТ" }.id,
                locationId = settings.places.first().single { it.shortName == "ББ" }.id,
                start = LocalDateTime(date, LocalTime(hour, 0)),
                durationMin = 50,
            ),
        )
        val client = clients.create(ClientDraft(last, first))
        db.trainingDao().upsertParticipation(ParticipationEntity(Ids.newId(millis++), SyncFields.new(coach, millis++), id, client))
        id
    }

    private fun personal(reason: String, kind: BlockKind, start: LocalDateTime, weekdays: Set<DayOfWeek> = emptySet()): String = runBlocking {
        calendar.settings.savePersonal(true)
        val draft = RestrictionFormRules.newPersonal(start, kind).copy(reason = reason, weekly = weekdays.isNotEmpty(), weekdays = weekdays)
        assertTrue(calendar.restrictions.save(null, draft) is RestrictionSaveResult.Saved)
        db.scheduleDao().blocks().single { it.reason == reason }.id
    }

    private fun ComposeUiTest.openSearch(width: Dp = folded) {
        setContent {
            Box(Modifier.size(width, height)) {
                App("0.1.0", settings, clients, TestData.groupsOf(settings), calendar, prefs, clock = TestData.clock)
            }
        }
        awaitNode(hasTestTag(navTag(Section.CALENDAR)))
        onNodeWithTag(navTag(Section.CALENDAR)).performClick()
        awaitNode(hasTestTag(CALENDAR_SEARCH_BUTTON_TAG))
        onNodeWithTag(CALENDAR_SEARCH_BUTTON_TAG).performClick()
        awaitNode(hasTestTag(CALENDAR_SEARCH_TAG))
    }

    /** Все строки списка поиска. */
    private val rows = SemanticsMatcher("строка поиска") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("search-row-") == true
    }

    private fun ComposeUiTest.exists(tag: String): Boolean = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun hit(kind: SearchKind, id: String, date: LocalDate) =
        SearchHit(kind, id, date, 0, 0, "", "")

    private fun ComposeUiTest.flashOf(date: LocalDate): String? =
        onAllNodes(hasTestTag(calendarDayTag(date))).fetchSemanticsNodes().firstOrNull()?.config?.getOrNull(CalendarFlash)

    @Test
    fun foldedFindsTrainingAndTaskThenOpensDay() = runComposeUiTest {
        val pt = training(thursday, 16, "Орлов", "Артём")
        training(thursday, 18, "Белова", "Ева")
        personal("Купить ласты Орлову", BlockKind.PERSONAL, LocalDateTime(today, LocalTime(19, 0)))
        openSearch()
        // Без слова — подсказка, нижней панели нет.
        awaitNode(hasTestTag(SEARCH_HINT_TAG))
        assertFalse(exists(navTag(Section.HOME)))

        onNodeWithContentDescription(CalendarSearchFormat.PLACEHOLDER).performTextInput("орлов")
        val training = searchRowTag(hit(SearchKind.TRAINING, pt, thursday))
        awaitNode(hasTestTag(training))
        assertTrue(exists(SEARCH_AHEAD_TAG))
        assertFalse(onAllNodes(hasTestTag(SEARCH_LIST_TAG)).fetchSemanticsNodes().isEmpty())
        // Белова не подходит.
        assertEquals(2, onAllNodes(rows).fetchSemanticsNodes().size)

        // Нажатие — «День» на четверге, поиск закрыт, блок мигает.
        onNodeWithTag(training).performClick()
        awaitNode(hasTestTag(CALENDAR_GRID_TAG))
        assertFalse(exists(CALENDAR_SEARCH_TAG))
        waitUntil(timeoutMillis = 3_000) { flashOf(thursday) == pt }
    }

    @Test
    fun myTasksWithChipRememberedAndRepeatsByDay() = runComposeUiTest {
        val reminder = personal("Оплатить аренду дорожки", BlockKind.REMINDER, LocalDateTime(LocalDate(2026, 10, 5), LocalTime(9, 0)), setOf(DayOfWeek.MONDAY))
        openSearch()
        onNodeWithTag(searchChipTag(SearchFilter.TASKS)).performClick()
        // Без слова — все свои дела впереди: каждый понедельник отдельно.
        awaitNode(hasTestTag(searchRowTag(hit(SearchKind.REMINDER, reminder, LocalDate(2026, 10, 26)))))
        assertTrue(exists(searchRowTag(hit(SearchKind.REMINDER, reminder, LocalDate(2026, 11, 2)))))
        assertEquals(SearchFilter.TASKS.code, prefs.string(DevicePrefs.CALENDAR_SEARCH_FILTER))
        // Прошедшее свёрнуто: пн 19.10, 12.10, 05.10.
        onNodeWithTag(SEARCH_LIST_TAG).performScrollToKey("past")
        onNodeWithTag(SEARCH_PAST_TAG).performClick()
        onNodeWithTag(SEARCH_LIST_TAG).performScrollToKey("p-2026-10-19")
        awaitNode(hasTestTag(searchRowTag(hit(SearchKind.REMINDER, reminder, LocalDate(2026, 10, 19)))))

        // «Назад» — календарь; лупа снова — чип запомнен.
        onNodeWithContentDescription(CalendarSearchFormat.BACK).performClick()
        awaitNode(hasTestTag(CALENDAR_GRID_TAG))
        onNodeWithTag(CALENDAR_SEARCH_BUTTON_TAG).performClick()
        awaitNode(hasTestTag(searchRowTag(hit(SearchKind.REMINDER, reminder, LocalDate(2026, 10, 26)))))
    }

    @Test
    fun personalOffHasNoChips() = runComposeUiTest {
        training(thursday, 16, "Орлов", "Артём")
        openSearch()
        awaitNode(hasTestTag(SEARCH_HINT_TAG))
        assertFalse(exists(searchChipTag(SearchFilter.TASKS)))
    }

    @Test
    fun wideKeepsListAndShowsDayOnTheRight() = runComposeUiTest {
        val pt = training(thursday, 16, "Орлов", "Артём")
        openSearch(unfolded)
        onNodeWithContentDescription(CalendarSearchFormat.PLACEHOLDER).performTextInput("Орлов")
        val row = searchRowTag(hit(SearchKind.TRAINING, pt, thursday))
        awaitNode(hasTestTag(row))
        onNodeWithTag(row).performClick()
        waitUntil(timeoutMillis = 3_000) { flashOf(thursday) == pt }
        // Список остался слева.
        assertTrue(exists(CALENDAR_SEARCH_TAG))
        assertTrue(exists(row))
    }
}
