package com.akenory.personalka.ui.settings

import androidx.compose.ui.test.hasText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.TestData
import com.akenory.personalka.ui.awaitNode
import com.akenory.personalka.ui.screens.MORE_SEARCH_TAG
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test

/**
 * Обход «Ещё» и «Оплаты» на внешнем экране складного телефона (412×650 dp) и с клавиатурой на пол-экрана (412×360).
 * Проверяет, что всё нужное достаётся и на таком экране. С `SETTINGS_SHOTS=папка` сохраняет снимки.
 */
@OptIn(ExperimentalTestApi::class)
class SettingsShots {
    private val settings = TestData.ready()
    private val height = mutableStateOf(650)

    private fun ComposeUiTest.shot(name: String) {
        waitForIdle()
        val image = onNodeWithTag(FRAME).captureToImage()
        System.getenv("SETTINGS_SHOTS")?.let {
            File(it, "$name.png").writeBytes(Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }

    private fun ComposeUiTest.tap(tag: String, next: String) {
        onNodeWithTag(tag).performScrollTo().performClick()
        awaitNode(hasTestTag(next))
    }

    private fun ComposeUiTest.back(next: String) {
        onNodeWithContentDescription("Назад").performClick()
        awaitNode(hasTestTag(next))
    }

    @Test
    fun lowScreen() = runComposeUiTest {
        runBlocking {
            val types = settings.types.first()
            val places = settings.places.first()
            fun type(name: String) = types.single { it.name == name }.id
            val each: Map<String?, RateAmounts> = places.associate { it.id to RateAmounts(108_000, null) }
            settings.rates.saveRates(type("ПТ"), LocalDate(2026, 1, 1), each)
        }
        setContent {
            Box(Modifier.size(412.dp, height.value.dp).testTag(FRAME)) {
                App("0.1.0", settings, TestData.clientsOf(settings), TestData.groupsOf(settings), TestData.calendarOf(settings), clock = TestData.clock)
            }
        }
        awaitNode(hasTestTag(navTag(Section.MORE)))
        shot("00-home")
        onNodeWithTag(navTag(Section.MORE)).performClick()
        awaitNode(hasTestTag(RATES_ROW_TAG))
        shot("01-more")
        onNodeWithTag(LOOK_ROW_TAG).performScrollTo()
        shot("02-more-low")
        onNodeWithTag(MORE_SEARCH_TAG).performTextInput("бонус")
        shot("03-search")
        onNodeWithTag(MORE_SEARCH_TAG).performTextReplacement("")

        tap(RATES_ROW_TAG, EDIT_TABLE_TAG)
        shot("10-pay")
        onNodeWithTag(OTHER_BONUS_TAG).performScrollTo()
        shot("11-pay-low")
        tap(EDIT_TABLE_TAG, TABLE_DONE_TAG)
        shot("12-table")
        height.value = 360
        onNodeWithTag(rateCellTag("ПТ", "ДБ")).performScrollTo().performClick()
        awaitNode(hasTestTag(GRID_BAR_TAG))
        shot("13-table-keyboard")
        onNodeWithTag(rateCellTag("ПТ", "ДБ")).performTextReplacement("1200")
        onNodeWithTag(GRID_NEXT_TAG).performClick()
        shot("14-table-next")
        onNodeWithTag(GRID_HIDE_TAG).performClick()
        height.value = 650
        shot("15-table-changed")
        onNodeWithTag(TABLE_DONE_TAG).performClick()
        shot("16-will-change")
        onNodeWithText(RateFormat.SAVE).performClick()
        awaitNode(hasTestTag(EDIT_TABLE_TAG))
        // Сообщение «Ставки сохранены» лежит над нижней панелью: ждём, пока уйдёт.
        waitUntil(timeoutMillis = 15_000) { onAllNodes(hasText(RateFormat.SAVED_RATES)).fetchSemanticsNodes().isEmpty() }

        tap(TIERS_ROW_TAG, TIERS_ON_TAG)
        onNodeWithTag(TIERS_ON_TAG).performClick()
        shot("20-bonus")
        onNodeWithTag(T2_FROM_TAG).performScrollTo().performTextReplacement("101")
        onNodeWithTag(tierBonusTag(0)).performTextReplacement("40")
        onNodeWithTag(CHECK_MORE_TAG).performScrollTo()
        shot("21-bonus-low")
        back(EDIT_TABLE_TAG)
        tap(PAY_EXTRA_ROW_TAG, FORECAST_ROW_TAG)
        shot("22-pay-extra")
        back(EDIT_TABLE_TAG)
        tap(OTHER_BONUS_TAG, rateTypeTag("ПТ"))
        shot("23-other-bonus")
        back(EDIT_TABLE_TAG)
        onNodeWithTag(NEW_CHANGE_TAG).performScrollTo().performClick()
        shot("24-new-change")
        onNodeWithText("Готово").performClick()
        awaitNode(hasTestTag(CHANGE_FROM_TAG))
        shot("25-change")
        back(EDIT_TABLE_TAG)
        back(RATES_ROW_TAG)

        for ((i, row) in listOf(PROFILE_ROW_TAG, PLACES_ROW_TAG, CALENDAR_ROW_TAG, CANCELS_ROW_TAG, DIARY_ROW_TAG, REMINDERS_ROW_TAG, LOOK_ROW_TAG).withIndex()) {
            onNodeWithTag(row).performScrollTo().performClick()
            onNodeWithContentDescription("Назад").assertExists()
            shot("3$i-$row")
            back(RATES_ROW_TAG)
        }
        for (section in listOf(Section.CALENDAR, Section.CLIENTS, Section.SALARY)) {
            onNodeWithTag(navTag(section)).performClick()
            shot("40-${section.name.lowercase()}")
        }
    }

    private companion object {
        const val FRAME = "frame"
    }
}
