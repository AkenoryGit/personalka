package com.akenory.personalka.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.restrictions.RestrictionSaveResult
import com.akenory.personalka.domain.calendar.SearchFilter
import com.akenory.personalka.domain.calendar.SearchHit
import com.akenory.personalka.domain.calendar.SearchKind
import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.home.TodoKind
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.PostponeChoice
import com.akenory.personalka.domain.restriction.RestrictionFormRules
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.TestData
import com.akenory.personalka.ui.awaitNode
import com.akenory.personalka.ui.home.todoPanelTag
import com.akenory.personalka.ui.home.todoReminderDoneTag
import com.akenory.personalka.ui.home.todoReminderLaterTag
import com.akenory.personalka.ui.home.todoReminderPostponeTag
import com.akenory.personalka.ui.home.todoTag
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Напоминания: окно с заметкой, «Сделано» и «Перенести», пункт «Нужно сделать» и точка в календаре (шаг 5.49б).
 * «Сейчас» — вт 20.10.2026 15:40: напоминание в 9:00 уже час как без отметки.
 */
@OptIn(ExperimentalTestApi::class)
class ReminderMarksUiTest {
    private val settings = TestData.ready()
    private val db = TestData.dbOf(settings)
    private val calendar = TestData.calendarOf(settings)
    private val prefs = MemoryPrefs()
    private val today = TestData.now.date

    private fun reminder(reason: String, hour: Int, note: String = ""): String = runBlocking {
        calendar.settings.savePersonal(true)
        val draft = RestrictionFormRules.newPersonal(LocalDateTime(today, LocalTime(hour, 0)), BlockKind.REMINDER).copy(reason = reason, note = note)
        assertTrue(calendar.restrictions.save(null, draft) is RestrictionSaveResult.Saved)
        db.scheduleDao().blocks().single { it.reason == reason }.id
    }

    private fun ComposeUiTest.start() {
        setContent {
            Box(Modifier.size(412.dp, 960.dp)) {
                App("0.1.0", settings, TestData.clientsOf(settings), TestData.groupsOf(settings), calendar, prefs, clock = TestData.clock)
            }
        }
        awaitNode(hasTestTag(navTag(Section.HOME)))
    }

    private fun ComposeUiTest.exists(tag: String): Boolean = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.dotOn(tag: String): Boolean =
        onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().firstOrNull()?.config?.getOrNull(OverdueDay) == true

    private fun overdue() = runBlocking { calendar.restrictions.overdue(TestData.now).first() }

    @Test
    fun homeListMarksAndPostpones() = runComposeUiTest {
        val rent = reminder("Оплатить аренду дорожки", 9, note = "Карта в бардачке")
        val call = reminder("Позвонить в сервис", 11)
        start()
        awaitNode(hasTestTag(todoTag(TodoKind.REMINDERS)))
        onNodeWithTag(todoTag(TodoKind.REMINDERS)).performScrollTo().performClick()
        awaitNode(hasTestTag(todoPanelTag(TodoKind.REMINDERS)))
        onNodeWithText("Карта в бардачке").assertExists()

        // «Сделано» — уходит из списка.
        onNodeWithTag(todoReminderDoneTag("$rent/$today")).performClick()
        waitUntil(timeoutMillis = 3_000) { !exists(todoReminderDoneTag("$rent/$today")) }
        // «Перенести» → «Через час»: 16:40, из списка уходит; список пуст — окно и пункт закрываются.
        onNodeWithTag(todoReminderPostponeTag("$call/$today")).performClick()
        onNodeWithTag(todoReminderLaterTag("$call/$today", PostponeChoice.HOUR)).performClick()
        waitUntil(timeoutMillis = 3_000) { !exists(todoPanelTag(TodoKind.REMINDERS)) }
        waitUntil(timeoutMillis = 3_000) { !exists(todoTag(TodoKind.REMINDERS)) }
        assertTrue(overdue().isEmpty())
        assertEquals(LocalTime(16, 40), runBlocking { db.scheduleDao().block(call)!!.startTime })
    }

    @Test
    fun calendarDotAndPanelFromSearch() = runComposeUiTest {
        val rent = reminder("Оплатить аренду дорожки", 9, note = "Карта в бардачке")
        start()
        onNodeWithTag(navTag(Section.CALENDAR)).performClick()
        awaitNode(hasTestTag(weekDayTag(today)))
        waitUntil(timeoutMillis = 3_000) { dotOn(weekDayTag(today)) }

        // Поиск → «Дела и напоминания» → строка: день и окно напоминания с заметкой.
        onNodeWithTag(CALENDAR_SEARCH_BUTTON_TAG).performClick()
        awaitNode(hasTestTag(searchChipTag(SearchFilter.TASKS)))
        onNodeWithTag(searchChipTag(SearchFilter.TASKS)).performClick()
        val row = searchRowTag(SearchHit(SearchKind.REMINDER, rent, today, 0, 0, "", ""))
        awaitNode(hasTestTag(row))
        onNodeWithTag(row).performClick()
        awaitNode(hasTestTag(ZONE_NOTE_TAG))
        onNodeWithText("Оплатить аренду дорожки", useUnmergedTree = true).assertExists()

        onNodeWithText(PersonalFormat.MARK_DONE).performClick()
        waitUntil(timeoutMillis = 3_000) { overdue().isEmpty() }
        waitUntil(timeoutMillis = 3_000) { !dotOn(weekDayTag(today)) }
        awaitNode(hasText(PersonalFormat.marked(true)))
    }
}
