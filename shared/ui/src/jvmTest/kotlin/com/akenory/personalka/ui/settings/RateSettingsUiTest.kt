package com.akenory.personalka.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.format.RuText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.TestData
import com.akenory.personalka.ui.awaitNode
import com.akenory.personalka.ui.screens.MoreItem
import com.akenory.personalka.ui.screens.moreRowTag
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** «Ещё → Настройки → Ставки и ступени» (шаг 3.6, ТЗ 5.16, 3.3). «Сейчас» — вт 20.10.2026 15:40. */
@OptIn(ExperimentalTestApi::class)
class RateSettingsUiTest {
    private val settings = TestData.ready()

    private fun s(text: String) = text.replace('_', RuText.NBSP).replace('^', RuText.THIN)
    private fun rub(r: Long) = r * 100
    private fun typeId(name: String) = runBlocking { settings.types.first().single { it.name == name }.id }
    private fun placeId(short: String) = runBlocking { settings.places.first().single { it.shortName == short }.id }
    private fun rates() = runBlocking { settings.rates.rates.first().map { it.rate } }

    private fun ComposeUiTest.openRates() {
        setContent {
            Box(Modifier.size(412.dp, 900.dp)) {
                App("0.1.0", settings, TestData.clientsOf(settings), TestData.groupsOf(settings), TestData.calendarOf(settings), clock = TestData.clock)
            }
        }
        awaitNode(hasTestTag(navTag(Section.MORE)))
        onNodeWithTag(navTag(Section.MORE)).performClick()
        awaitNode(hasTestTag(RATES_ROW_TAG))
        onNodeWithTag(RATES_ROW_TAG).performClick()
        awaitNode(hasTestTag(EDIT_TABLE_TAG))
    }

    /** «Другой бонус у отдельного вида» → форма ставок одного вида. */
    private fun ComposeUiTest.openTypes() {
        openRates()
        onNodeWithTag(OTHER_BONUS_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(rateTypeTag("ПТ")))
    }

    private fun ComposeUiTest.openTable() {
        openRates()
        onNodeWithTag(EDIT_TABLE_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(rateCellTag("ПТ", "ББ")))
    }

    @Test
    fun tableFillsGapsAtOnce() = runComposeUiTest {
        openTable()
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performTextReplacement("1080")
        // Полоска над клавиатурой: в какой клетке курсор и «Дальше» — в соседнюю.
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performClick()
        awaitNode(hasTestTag(GRID_BAR_TAG))
        onNodeWithTag(GRID_NEXT_TAG).performClick()
        onNodeWithTag(rateCellTag("ПТ", "ДБ")).assertIsFocused()
        onNodeWithTag(GRID_LIKE_TAG).assertTextContains(s("Как в_ББ:_1^080"), substring = true).performClick()
        onNodeWithTag(rateCellTag("ПТ", "Зал")).assertIsFocused()
        // Клавиатуру можно убрать, введённое остаётся.
        onNodeWithTag(GRID_HIDE_TAG).performClick()
        onNodeWithTag(GRID_BAR_TAG).assertDoesNotExist()
        onNodeWithTag(rateCellTag("СПТ", "ББ")).performScrollTo().performTextReplacement("200")
        onNodeWithTag(rateCellTag("СПТ", "ББ", spt = true)).performScrollTo().performTextReplacement("140")
        onNodeWithTag(rateCellTag("Дежурство", null)).performScrollTo().performTextReplacement("200")
        onNodeWithTag(TABLE_DONE_TAG).performClick()

        awaitNode(hasText(RateFormat.SAVED_RATES))
        waitUntil(timeoutMillis = 5_000) { rates().size == 4 }
        assertTrue(rates().all { it.validFrom == LocalDate(2026, 1, 1) })
        assertEquals(rub(1080), rates().single { it.typeId == typeId("ПТ") && it.locationId == placeId("ДБ") }.amountT1)
        assertEquals(rub(140), rates().single { it.typeId == typeId("СПТ") }.sptCloseBonus)
        awaitNode(hasTestTag(rateCellTag("ПТ", "ББ")) and hasContentDescription(s("ПТ, ББ: 1^080")))
    }

    @Test
    fun tableShowsWhatChangesAndGuardsLeaving() = runComposeUiTest {
        runBlocking { settings.rates.saveRates(typeId("ПТ"), LocalDate(2026, 1, 1), mapOf(placeId("ББ") to RateAmounts(rub(1080), listOf(rub(40))))) }
        openRates()
        // Нажатие на клетку открывает правку сразу в ней.
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performClick()
        awaitNode(hasTestTag(TABLE_DONE_TAG))
        onNodeWithTag(rateCellTag("ПТ", "ББ")).assertIsFocused().performTextReplacement("1100")
        onNodeWithContentDescription("Назад").performClick()
        awaitNode(hasText(RateFormat.LEAVE_TITLE))
        onNodeWithText(RateFormat.SAVE).performClick()
        awaitNode(hasText(RateFormat.WILL_CHANGE))
        onNodeWithText(s("ПТ, ББ: 1^080 → 1^100_₽")).assertExists()
        onNodeWithText(s("Пересчитаются месяцы с января_2026.")).assertExists()
        onNodeWithText(RateFormat.SAVE).performClick()
        waitUntil(timeoutMillis = 5_000) { rates().single().amountT1 == rub(1100) }
        // Надбавка и дата прежние.
        assertEquals(listOf<Long?>(rub(40)), rates().single().bonuses)
        assertEquals(LocalDate(2026, 1, 1), rates().single().validFrom)

        // Ушёл без сохранения — ничего не записано.
        awaitNode(hasTestTag(EDIT_TABLE_TAG))
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performClick()
        awaitNode(hasTestTag(TABLE_DONE_TAG))
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performTextReplacement("5")
        onNodeWithContentDescription("Назад").performClick()
        onNodeWithText(RateFormat.LEAVE_DROP).performClick()
        awaitNode(hasTestTag(EDIT_TABLE_TAG))
        assertEquals(rub(1100), rates().single().amountT1)
    }

    @Test
    fun badSumKeepsTableOpen() = runComposeUiTest {
        openTable()
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performTextReplacement("восемьсот")
        onNodeWithText("Сумма — числом: 920 или 13 546,50").assertExists()
        onNodeWithTag(TABLE_DONE_TAG).performClick()
        onNodeWithTag(TABLE_DONE_TAG).assertExists()
        assertTrue(rates().isEmpty())
    }

    @Test
    fun firstPtRatesFromJanuary() = runComposeUiTest {
        openTypes()
        onNodeWithText(s("Нет ставки у 9_видов")).assertDoesNotExist()
        onNodeWithTag(rateTypeTag("ПТ")).assertTextContains("Нет ставки")
        onNodeWithTag(rateTypeTag("ПТ")).performClick()
        awaitNode(hasTestTag(RATE_FROM_TAG))
        // Первая ставка — с 1 января: её получат и уже записанные тренировки.
        onNodeWithText("01.01.2026").assertExists()
        // Ступеней нет — у ставки одно поле, без надбавки.
        onNodeWithTag(FROM_TIERS_TAG).assertDoesNotExist()
        onNodeWithTag(rateBonusTag("ББ", 2)).assertDoesNotExist()
        onNodeWithTag(rateFieldTag("ББ", 0)).performTextReplacement("920")
        onNodeWithTag(rateFieldTag("ДБ", 0)).performTextReplacement("восемьсот")
        onNodeWithText("Сумма — числом: 920 или 13 546,50").performScrollTo()
        onNodeWithText("Сохранить").assertIsNotEnabled()
        onNodeWithTag(rateFieldTag("ДБ", 0)).performTextReplacement("830")
        onNodeWithText("Сохранить").performClick()

        awaitNode(hasText(s("Ставки «ПТ» с_01.01.2026 сохранены")))
        waitUntil(timeoutMillis = 5_000) { rates().size == 2 }
        val bb = rates().single { it.locationId == placeId("ББ") }
        assertEquals(LocalDate(2026, 1, 1), bb.validFrom)
        assertEquals(rub(920), bb.amountT1)
        assertEquals(emptyList(), bb.bonuses)
        awaitNode(hasText(s("ББ_920 · ДБ_830 · Зал_—")))
    }

    @Test
    fun babyBonusesLikePt() = runComposeUiTest {
        runBlocking {
            settings.rates.saveRates(typeId("ПТ"), LocalDate(2026, 1, 1), mapOf(placeId("ББ") to RateAmounts(rub(920), rub(960), rub(1000))))
            settings.rates.saveTiers(YearMonth(2026, 1), TierDraft(true, 101, 151, setOf(typeId("ПТ"))))
        }
        openTypes()
        onNodeWithTag(rateTypeTag("ПТ")).assertTextContains(s("ББ_920 +40 +80"), substring = true)
        onNodeWithTag(rateTypeTag("Грудничковое")).performScrollTo().performClick()
        awaitNode(hasTestTag(LIKE_PT_TAG))
        // У ступеней надбавки нет — своя надбавка по порогам «от 101», «от 151».
        onNodeWithTag(rateBonusTag("ББ", 2)).assert(hasContentDescription(s("от_101")))
        onNodeWithTag(rateFieldTag("ББ", 0)).performTextReplacement("750")
        onNodeWithTag(LIKE_PT_TAG).performScrollTo().performClick()
        onNodeWithTag(rateBonusTag("ББ", 2)).assertTextContains("40")
        onNodeWithTag(rateBonusTag("ББ", 3)).assertTextContains("80")
        onNodeWithText("Сохранить").performClick()
        waitUntil(timeoutMillis = 5_000) { rates().any { it.typeId == typeId("Грудничковое") } }
        val baby = rates().single { it.typeId == typeId("Грудничковое") }
        assertEquals(listOf<Long?>(rub(40), rub(80)), baby.bonuses)
        assertEquals(rub(830), baby.amount(3))
    }

    @Test
    fun rateFromTiersTakesTierBonus() = runComposeUiTest {
        val pt = typeId("ПТ")
        runBlocking {
            settings.rates.saveRates(pt, LocalDate(2026, 1, 1), mapOf(placeId("ББ") to RateAmounts(rub(920), rub(960), rub(1000))))
            settings.rates.saveTiers(YearMonth(2026, 10), TierDraft(true, listOf(101, 141, 176, 201), setOf(pt), listOf(rub(40), rub(70), rub(90), rub(110))))
        }
        openRates()
        onNodeWithTag(TIERS_ROW_TAG).performScrollTo().assertTextContains(s("От 101_ПТ в месяц +40_₽"))
        onNodeWithTag(TIERS_ROW_TAG).assertTextContains("141: +70 · 176: +90 · 201: +110", substring = true)
        onNodeWithTag(OTHER_BONUS_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(rateTypeTag("ПТ")))
        onNodeWithTag(rateTypeTag("ПТ")).performClick()
        awaitNode(hasTestTag(FROM_TIERS_TAG))
        // Прежняя ставка — со своей надбавкой: поля по четырём порогам, ступени 4 и 5 пустые (как ступень 3).
        onNodeWithTag(rateBonusTag("ББ", 2)).assertTextContains("40")
        onNodeWithTag(rateBonusTag("ББ", 5)).assert(hasContentDescription(s("от_201")))
        onNodeWithTag(FROM_TIERS_TAG).performClick()
        onNodeWithText("+40 · +70 · +90 · +110").assertExists()
        onNodeWithTag(rateBonusTag("ББ", 2)).assertDoesNotExist()
        onNodeWithTag(LIKE_PT_TAG).assertDoesNotExist()
        onNodeWithTag(rateFieldTag("ББ", 0)).performTextReplacement("1080")
        onNodeWithText("Сохранить").performClick()

        waitUntil(timeoutMillis = 5_000) { rates().size == 2 }
        val now = rates().single { it.validFrom == LocalDate(2026, 10, 20) }
        assertTrue(now.fromTiers)
        assertEquals(rub(1150), now.amount(3, listOf(rub(40), rub(70))))
        awaitNode(hasText(s("ББ_1^080 · ДБ_— · Зал_—")))
    }

    @Test
    fun payChangeFromDate() = runComposeUiTest {
        val pt = typeId("ПТ")
        runBlocking {
            settings.rates.saveRates(pt, LocalDate(2026, 1, 1), mapOf(placeId("ББ") to RateAmounts(rub(920), rub(960), rub(1000))))
        }
        openRates()
        // «Новые условия с даты» — по умолчанию с 1-го числа следующего месяца.
        onNodeWithTag(NEW_CHANGE_TAG).performScrollTo().performClick()
        onNodeWithText("Готово").performClick()
        awaitNode(hasText(s("Условия с_01.11.2026")))
        onNodeWithTag(DELETE_CHANGE_TAG).assertDoesNotExist()

        // Ступени — только этого месяца, без выбора месяца.
        onNodeWithTag(CHANGE_TIERS_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(TIERS_ON_TAG))
        onNodeWithTag(TIERS_MONTH_TAG).assertDoesNotExist()
        onNodeWithTag(TIERS_ON_TAG).performClick()
        onNodeWithTag(tierFromTag(0)).performTextReplacement("101")
        onNodeWithTag(tierFromTag(1)).performTextReplacement("141")
        onNodeWithTag(tierBonusTag(0)).performTextReplacement("40")
        onNodeWithTag(tierBonusTag(1)).performTextReplacement("70")
        onNodeWithText("Сохранить").performClick()
        awaitNode(hasTestTag(CHANGE_TIERS_TAG))
        waitUntil(timeoutMillis = 5_000) { runBlocking { settings.rates.tiers.first() }.isNotEmpty() }
        assertEquals(LocalDate(2026, 11, 1), runBlocking { settings.rates.tiers.first() }.single().validFrom)

        // Ставка ПТ — в таблице: над новой суммой зачёркнута прежняя, внизу «Что изменится».
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performScrollTo().performTextReplacement("1080")
        onNodeWithText(s("ПТ, ББ: 920 → 1^080_₽")).assertExists()
        onNodeWithTag(rateCellTag("ПТ", "ББ")).performClick()
        onNodeWithTag(GRID_HIDE_TAG).performClick()
        onNodeWithText(RateFormat.SAVE).performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { rates().size == 2 }
        assertEquals(rub(1080), rates().single { it.validFrom == LocalDate(2026, 11, 1) }.amountT1)
        // Надбавка вида — прежняя.
        assertEquals(listOf<Long?>(rub(40), rub(80)), rates().single { it.validFrom == LocalDate(2026, 11, 1) }.bonuses)
        awaitNode(hasTestTag(changeRowTag(LocalDate(2026, 11, 1))))
        onNodeWithTag(changeRowTag(LocalDate(2026, 11, 1))).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        awaitNode(hasTestTag(DELETE_CHANGE_TAG))

        // Удалить изменение — снова прежние ставка и ступени, с «Отменить».
        onNodeWithTag(DELETE_CHANGE_TAG).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        onNodeWithText(RateFormat.DELETE).performClick()
        awaitNode(hasText(s("Условия с_01.11.2026 удалены")))
        waitUntil(timeoutMillis = 5_000) { rates().size == 1 }
        assertTrue(runBlocking { settings.rates.tiers.first() }.isEmpty())
        onNodeWithText("Отменить").performClick()
        waitUntil(timeoutMillis = 5_000) { rates().size == 2 }
        awaitNode(hasTestTag(changeRowTag(LocalDate(2026, 11, 1))))
        onNodeWithTag(changeRowTag(LocalDate(2026, 11, 1))).assertTextContains(s("С_01.11.2026 · впереди"))
        onNodeWithTag(changeRowTag(LocalDate(2026, 11, 1))).assertTextContains("Бонус · ПТ")
    }

    @Test
    fun dutyHasOneRateAndSptHasBonus() = runComposeUiTest {
        openTypes()
        onNodeWithTag(rateTypeTag("Дежурство")).performScrollTo().performClick()
        awaitNode(hasTestTag(rateFieldTag(null, 0)))
        onNodeWithTag(rateFieldTag(null, 0)).performTextReplacement("200")
        onNodeWithText("Сохранить").performClick()
        waitUntil(timeoutMillis = 5_000) { rates().isNotEmpty() }
        awaitNode(hasText(s("200_₽ за_час")))

        onNodeWithTag(rateTypeTag("СПТ")).performScrollTo().performClick()
        awaitNode(hasTestTag(rateFieldTag("ББ", 3)))
        onNodeWithTag(rateFieldTag("ББ", 0)).performTextReplacement("200")
        onNodeWithTag(rateFieldTag("ББ", 3)).performTextReplacement("140")
        // Сообщение о дежурстве ещё висит над кнопкой — нажатие через действие, а не по точке.
        onNodeWithText("Сохранить").performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { rates().any { it.typeId == typeId("СПТ") } }
        assertEquals(rub(140), rates().single { it.typeId == typeId("СПТ") }.sptCloseBonus)
        assertEquals(null, rates().single { it.typeId == typeId("Дежурство") }.locationId)
    }

    @Test
    fun tiersWithPtTypes() = runComposeUiTest {
        openRates()
        // Пока ступеней нет — «Без ступеней», пороги пустые: 101 и 151 только примером в подсказке (5.3а).
        onNodeWithTag(TIERS_ROW_TAG).assertTextContains(RateFormat.BONUS_OFF, substring = true)
        onNodeWithTag(TIERS_ROW_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(TIERS_MONTH_TAG))
        onNodeWithText(s("Октябрь_2026")).assertExists()
        onNodeWithTag(TIERS_ON_TAG).performClick()
        onNodeWithText("Сохранить").assertIsNotEnabled()
        onNodeWithTag(T2_FROM_TAG).performTextReplacement("101")
        onNodeWithTag(T3_FROM_TAG).performTextReplacement("90")
        onNodeWithText("Ступень 3 начинается позже ступени 2").performScrollTo()
        onNodeWithText("Сохранить").assertIsNotEnabled()
        onNodeWithTag(T3_FROM_TAG).performTextReplacement("150")
        // Ещё ступень с 201-й и надбавка по ступеням.
        onNodeWithTag(ADD_TIER_TAG).performScrollTo().performClick()
        onNodeWithTag(tierFromTag(2)).performTextReplacement("201")
        onNodeWithTag(tierBonusTag(0)).performTextReplacement("40")
        onNodeWithTag(tierBonusTag(2)).performTextReplacement("110")
        onNodeWithTag(asPtTag("Кинезио")).performScrollTo().performClick()
        onNodeWithText("Сохранить").assertIsEnabled()
        onNodeWithText("Сохранить").performClick()

        waitUntil(timeoutMillis = 5_000) { runBlocking { settings.rates.tiers.first() }.isNotEmpty() }
        val tier = runBlocking { settings.rates.tiers.first() }.single()
        assertEquals(LocalDate(2026, 10, 1), tier.validFrom)
        assertEquals(listOf(101, 150, 201), tier.thresholds)
        assertEquals(listOf<Long?>(rub(40), null, rub(110)), tier.bonuses)
        assertTrue(tier.enabled)
        // По умолчанию как ПТ — ПТ, сплит, грудничковое, гидро и кинезио; кинезио сняли.
        assertEquals(setOf("ПТ", "Сплит", "Грудничковое", "Гидрореабилитация").map(::typeId).toSet(), tier.ptTypeIds)
        awaitNode(hasText(s("От 101_ПТ в месяц +40_₽")))
    }

    /** Ставка вписана раньше без надбавки (как до 5.50): первый включённый бонус она получает. */
    @Test
    fun firstBonusReachesOldRates() = runComposeUiTest {
        runBlocking {
            settings.rates.saveRates(typeId("ПТ"), LocalDate(2026, 1, 1), mapOf(placeId("ББ") to RateAmounts(rub(1080))))
        }
        openRates()
        onNodeWithTag(TIERS_ROW_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(TIERS_ON_TAG))
        onNodeWithTag(bonusTypeTag("ПТ")).assertIsOff()
        onNodeWithTag(TIERS_ON_TAG).performClick()
        onNodeWithTag(bonusTypeTag("ПТ")).assertIsOn()
        // Передумали — отметки прежние.
        onNodeWithTag(TIERS_ON_TAG).performClick()
        onNodeWithTag(bonusTypeTag("ПТ")).assertIsOff()
        onNodeWithTag(TIERS_ON_TAG).performClick()
        onNodeWithTag(tierFromTag(0)).performTextReplacement("101")
        onNodeWithTag(tierBonusTag(0)).performTextReplacement("40")
        onNodeWithText("Сохранить").performClick()
        // С октября — общая надбавка, до октября ставка прежняя.
        waitUntil(timeoutMillis = 5_000) { rates().size == 2 }
        assertEquals(null, rates().single { it.validFrom == LocalDate(2026, 10, 1) }.bonuses)
        assertEquals(emptyList(), rates().single { it.validFrom == LocalDate(2026, 1, 1) }.bonuses)
    }

    @Test
    fun bonusCheckAndWhoGetsIt() = runComposeUiTest {
        val pt = typeId("ПТ")
        runBlocking {
            settings.rates.saveRates(pt, LocalDate(2026, 1, 1), mapOf(placeId("ББ") to RateAmounts(rub(1080), null)))
            settings.rates.saveTiers(YearMonth(2026, 1), TierDraft(true, listOf(101, 141), setOf(pt), listOf(rub(40), rub(70))))
        }
        openRates()
        onNodeWithTag(TIERS_ROW_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(CHECK_COUNT_TAG))
        onNodeWithTag(CHECK_COUNT_TAG).performScrollTo().assertTextContains("101")
        onNodeWithTag(CHECK_EACH_TAG).assertTextContains(s("1^080 + 40 = 1^120_₽ за каждую"))
        onNodeWithTag(CHECK_LESS_TAG).performClick()
        onNodeWithTag(CHECK_EACH_TAG).assertTextContains(s("1^080 + 0 = 1^080_₽ за каждую"))
        // ПТ больше не получает бонус: с октября, прошлые месяцы — как были.
        onNodeWithTag(bonusTypeTag("ПТ")).performScrollTo().assertIsOn().performClick()
        onNodeWithText("Сохранить").performClick()
        waitUntil(timeoutMillis = 5_000) { rates().size == 2 }
        assertEquals(null, rates().single { it.validFrom == LocalDate(2026, 1, 1) }.bonuses)
        assertEquals(emptyList(), rates().single { it.validFrom == LocalDate(2026, 10, 1) }.bonuses)
        // Ступени не менялись — новой версии нет.
        assertEquals(1, runBlocking { settings.rates.tiers.first() }.size)
    }
}
