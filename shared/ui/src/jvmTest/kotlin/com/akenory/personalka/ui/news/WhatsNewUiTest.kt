package com.akenory.personalka.ui.news

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.about.News
import com.akenory.personalka.domain.about.WhatsNewRules
import com.akenory.personalka.domain.format.WhatsNewFormat
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.TestData
import com.akenory.personalka.ui.about.ABOUT_NEWS_TAG
import com.akenory.personalka.ui.awaitNode
import com.akenory.personalka.ui.home.NEAREST_TAG
import com.akenory.personalka.ui.reminders.NotificationAccess
import com.akenory.personalka.ui.screens.MoreItem
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** «Что нового» после обновления (ТЗ 5.1, шаг 5.56, макет `new-screens/`, экран 1). С `AUDIT_SHOTS=папка` — снимки. */
@OptIn(ExperimentalTestApi::class)
class WhatsNewUiTest {
    private val prefs = MemoryPrefs()

    private class Access(private val on: Boolean) : NotificationAccess {
        override fun enabled() = on

        override fun enable() = Unit

        override fun changed() = Unit

        override var live: Boolean? = true
    }

    private fun ComposeUiTest.start(
        settings: SettingsRepository = TestData.ready(),
        access: NotificationAccess? = Access(true),
        width: Int = 412,
        height: Int = 915,
        font: Float = 1f,
    ) = setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
            Box(Modifier.size(width.dp, height.dp).testTag(FRAME)) {
                App(
                    "0.1.0", settings, TestData.clientsOf(settings), TestData.groupsOf(settings), TestData.calendarOf(settings), prefs,
                    notifications = access, clock = TestData.clock, tellNews = true,
                )
            }
        }
    }

    private fun ComposeUiTest.shot(name: String) {
        val folder = System.getenv("AUDIT_SHOTS") ?: return
        // Тюля машет — снимок после взмаха.
        mainClock.advanceTimeBy(2_000)
        waitForIdle()
        val bytes = Image.makeFromBitmap(onNodeWithTag(FRAME).captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File(folder, "$name.png").writeBytes(bytes)
    }

    private fun ComposeUiTest.count(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun ComposeUiTest.closed() = waitUntil(timeoutMillis = 5_000) { count(NEWS_TAG) == 0 }

    @Test
    fun onceAfterUpdateAndAgainFromAbout() = runComposeUiTest {
        start()
        awaitNode(hasTestTag(NEWS_TAG))
        onNodeWithText("Идущая тренировка").assertIsDisplayed()
        // Аккаунта нет — вместо ChatGPT и Claude следующая строка.
        onNodeWithText("Скрыть суммы").assertIsDisplayed()
        assertNull(prefs.string(DevicePrefs.NEWS_SEEN))
        shot("news")
        onNodeWithText(WhatsNewFormat.OK).performClick()
        closed()
        assertEquals(WhatsNewRules.RELEASE, prefs.string(DevicePrefs.NEWS_SEEN))
        mainClock.advanceTimeBy(NEWS_DELAY * 2)
        waitForIdle()
        assertEquals(0, count(NEWS_TAG))

        onNodeWithTag(navTag(Section.MORE)).performClick()
        awaitNode(hasText(MoreItem.ABOUT.title))
        onNodeWithText(MoreItem.ABOUT.title).performScrollTo().performClick()
        awaitNode(hasTestTag(ABOUT_NEWS_TAG))
        onNodeWithTag(ABOUT_NEWS_TAG).performClick()
        awaitNode(hasTestTag(NEWS_TAG))
        onNodeWithText(WhatsNewFormat.OK).performClick()
        closed()
    }

    @Test
    fun notForNewCoach() = runComposeUiTest {
        // Первый запуск: для него всё новое, окно не нужно ни сейчас, ни потом.
        start(TestData.fresh())
        waitUntil(timeoutMillis = 5_000) { prefs.string(DevicePrefs.NEWS_SEEN) == WhatsNewRules.RELEASE }
        assertEquals(0, count(NEWS_TAG))
    }

    @Test
    fun noLiveLineWithoutNotifications() = runComposeUiTest {
        // Маленький телефон с крупным шрифтом: окно прокручивается, «Понятно» доступна.
        start(access = Access(false), width = 344, height = 640, font = 1.3f)
        awaitNode(hasTestTag(NEWS_TAG))
        assertEquals(0, onAllNodes(hasText("Идущая тренировка")).fetchSemanticsNodes().size)
        onNodeWithText("Взносы и справки").performScrollTo().assertIsDisplayed()
        shot("news-small")
        onNodeWithText(WhatsNewFormat.OK).performScrollTo().performClick()
        closed()
    }

    @Test
    fun waitsForHome() = runComposeUiTest {
        // Пока открыт другой раздел, окно не выходит.
        start()
        awaitNode(hasTestTag(NEAREST_TAG))
        mainClock.autoAdvance = false
        onNodeWithTag(navTag(Section.CLIENTS)).performClick()
        mainClock.advanceTimeBy(NEWS_DELAY * 3)
        assertEquals(0, count(NEWS_TAG))
        mainClock.autoAdvance = true
        onNodeWithTag(navTag(Section.HOME)).performClick()
        awaitNode(hasTestTag(NEWS_TAG))
    }

    @Test
    fun testFlightTellsSameNews() {
        // «Что проверить» в TestFlight — те же новости; идущей тренировки на iPhone нет.
        val text = File("../../.github/testflight.txt").readText()
        (News.entries - News.LIVE).forEach { assertTrue(WhatsNewFormat.title(it) in text, WhatsNewFormat.title(it)) }
    }

    private companion object {
        const val FRAME = "frame"
    }
}
