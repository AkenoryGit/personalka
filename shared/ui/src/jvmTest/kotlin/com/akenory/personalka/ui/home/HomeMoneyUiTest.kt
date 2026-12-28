package com.akenory.personalka.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.RateVersionEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.HomeFormat
import com.akenory.personalka.domain.format.MoneyFormat
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.format.SalaryFormat
import com.akenory.personalka.domain.home.TodoKind
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.PaySchemeKind
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.SalarySetupDraft
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.TestData
import com.akenory.personalka.ui.awaitNode
import com.akenory.personalka.ui.salary.ADVANCE_FIELD_TAG
import com.akenory.personalka.ui.salary.SOURCE_EXAMPLE
import com.akenory.personalka.ui.salary.sourceTag
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth

/** «Деньги» и аванс на «Главной» (шаги 3.9 и 3.9а, ТЗ 5.2, 5.19). Две ПТ проведены, одна впереди; имена придуманы. */
@OptIn(ExperimentalTestApi::class)
class HomeMoneyUiTest {
    private val settings = TestData.ready()
    private val db = TestData.dbOf(settings)
    private val october = YearMonth(2026, 10)

    private fun rub(r: Long) = r * 100
    private fun s(text: String) = text.replace('_', RuText.NBSP)

    private fun prepare() = runBlocking {
        val pt = settings.types.first().single { it.shortName == "ПТ" }.id
        val bb = settings.places.first().single { it.shortName == "ББ" }.id
        settings.salary.finish(
            SalarySetupDraft(
                scheme = PaySchemeKind.FULL_OFFICIAL,
                advance = rub(10_000),
                schemeFrom = YearMonth(2026, 1),
                rates = mapOf(pt to mapOf(bb to RateAmounts(rub(920), rub(960), rub(1000)))),
                tiers = TierDraft(true, 101, 151, setOf(pt)),
            ),
            TestData.now.date,
        )
        val coach = db.coachDao().currentCoach()!!.id
        val now = TestData.clock()
        listOf(15 to TrainingStatus.DONE, 16 to TrainingStatus.DONE, 28 to TrainingStatus.PLANNED).forEachIndexed { i, (day, status) ->
            db.trainingDao().upsertTraining(TrainingEntity("t$i", SyncFields.new(coach, now), pt, bb, LocalDateTime(2026, 10, day, 9, 0), 50, status = status))
            val p = if (status == TrainingStatus.DONE) ParticipationStatus.ATTENDED else ParticipationStatus.EXPECTED
            db.trainingDao().upsertParticipation(ParticipationEntity("p$i", SyncFields.new(coach, now), "t$i", "client", p))
        }
    }

    private fun ComposeUiTest.openHome(now: LocalDateTime = TestData.now, prefs: DevicePrefs = MemoryPrefs(), width: Int = 412, font: Float = 1f) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) {
                Box(Modifier.size(width.dp, 960.dp)) {
                    App("0.1.0", settings, TestData.clientsOf(settings), TestData.groupsOf(settings), TestData.calendarOf(settings), prefs, clock = { ClubTime.toMillis(now) })
                }
            }
        }
        awaitNode(hasTestTag(MONEY_TAG))
    }

    @Test
    fun notSetInvitesToSetup() = runComposeUiTest {
        openHome()
        awaitNode(hasText(HomeFormat.SALARY_NOT_SET))
        onNodeWithTag(MONEY_SETUP_TAG).performScrollTo().performClick()
        // «Настроить зарплату» — мастер в «Зарплате» (5.18).
        awaitNode(hasTestTag(sourceTag(SOURCE_EXAMPLE)))
    }

    @Test
    fun earnedPlanAndTier() = runComposeUiTest {
        prepare()
        openHome()
        // Карточка — одна кнопка: её строки собраны в одном узле.
        awaitNode(hasTestTag(MONEY_TAG) and hasText(MoneyFormat.rub(rub(1840))))
        // Месяц: проведено 2 ПТ, по расписанию будет 3; плана нет — полосы нет.
        awaitIn(MONEY_MONTH_TAG, HomeFormat.willBe(rub(1840), rub(2760)))
        awaitIn(MONEY_PT_TAG, "2")
        awaitIn(MONEY_PT_TAG, HomeFormat.ptTileSuffix(2, 3)!!)
        // 20.10 тренировок нет.
        awaitIn(MONEY_TODAY_TAG, HomeFormat.willBe(0, 0))
        awaitIn(MONEY_PT_TAG, HomeFormat.ptTodayNote(0, 0))
        // Плашка ступени (шаг 3.9с): до 101-й ещё 99 ПТ; плана нет — ни полосы, ни оценки.
        awaitIn(MONEY_TIER_TAG, s("Ступень 1 · до бонуса 99_ПТ"))
        assertEquals(0, onAllNodes(hasTestTag(MONEY_TAG) and hasText("Поднажать", substring = true)).fetchSemanticsNodes().size)
        // План 3 680 ₽: прогноз 2 760 ₽ ниже — «Поднажать: до плана ещё 1 ПТ» (одна ПТ ББ добирает 920 ₽).
        runBlocking { settings.months.savePlan(october, rub(3680)) }
        awaitNode(hasTestTag(MONEY_TAG) and hasText(s("Поднажать: до плана ещё 1_ПТ")))
        // План 2 000 ₽: по расписанию выполняется; 1 500 ₽ — уже выполнен.
        runBlocking { settings.months.savePlan(october, rub(2000)) }
        awaitNode(hasTestTag(MONEY_TAG) and hasText(s("Хорошо идёте: к концу месяца ≈_138_%")))
        runBlocking { settings.months.savePlan(october, rub(1500)) }
        // Шаг 5.43: у суммы — сделано сейчас 122 %, в строке — прогноз к концу месяца 184 %.
        awaitNode(hasTestTag(MONEY_TAG) and hasText(s("122_%")))
        awaitNode(hasTestTag(MONEY_TAG) and hasText(s("План выполнен · к концу месяца ≈_184_%")))
        // Нажатие — «Зарплата». Проверяется заголовок месяца: месяц в этом длинном тесте через раз не успевал
        // посчитаться в Actions; сам «Заработано» проверяют тесты «Зарплаты».
        onNodeWithTag(MONEY_TAG).performScrollTo().performClick()
        awaitNode(hasTestTag(com.akenory.personalka.ui.salary.SALARY_TITLE_TAG))
    }

    /** Помещается — с месяцем. Шрифт мельче обычного: у каждой машины он свой, а в GitHub Actions заметно шире. */
    @Test
    fun titleKeepsMonthWhenItFits() = runComposeUiTest {
        prepare()
        openHome(font = 0.75f)
        awaitNode(hasText(HomeFormat.moneyTitle(TestData.now.date)))
    }

    /** Шаг 5.59: на iPhone шрифт шире, и строка обрывалась — «Деньги · декаб…». Тесно — без месяца. */
    @Test
    fun narrowPhoneShowsShortTitle() = runComposeUiTest {
        prepare()
        openHome(width = 360)
        awaitNode(hasText(HomeFormat.MONEY))
        assertEquals(0, onAllNodes(hasText(HomeFormat.moneyTitle(TestData.now.date))).fetchSemanticsNodes().size)
        assertTrue(chip().top < title().bottom, "плашка в той же строке")
        assertTrue(chip().left >= title().right, "плашка не на заголовке")
    }

    /** Крупный шрифт на узком экране: плашка ступени — строкой ниже, заголовок цел. */
    @Test
    fun largeFontPutsTierBelow() = runComposeUiTest {
        prepare()
        openHome(width = 360, font = 1.5f)
        awaitNode(hasText(HomeFormat.MONEY))
        assertTrue(chip().top >= title().bottom, "плашка под заголовком")
    }

    private fun ComposeUiTest.title() = onAllNodes(hasText(HomeFormat.MONEY), useUnmergedTree = true)[0].fetchSemanticsNode().boundsInRoot
    private fun ComposeUiTest.chip() = onNodeWithTag(MONEY_TIER_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test
    fun todayColumn() = runComposeUiTest {
        prepare()
        // Сегодня (20.10, 15:40) одна ПТ проведена утром, вторая — вечером.
        runBlocking {
            val pt = settings.types.first().single { it.shortName == "ПТ" }.id
            val bb = settings.places.first().single { it.shortName == "ББ" }.id
            val coach = db.coachDao().currentCoach()!!.id
            val now = TestData.clock()
            listOf(9 to TrainingStatus.DONE, 18 to TrainingStatus.PLANNED).forEachIndexed { i, (hour, status) ->
                db.trainingDao().upsertTraining(TrainingEntity("d$i", SyncFields.new(coach, now), pt, bb, LocalDateTime(2026, 10, 20, hour, 0), 50, status = status))
                val p = if (status == TrainingStatus.DONE) ParticipationStatus.ATTENDED else ParticipationStatus.EXPECTED
                db.trainingDao().upsertParticipation(ParticipationEntity("dp$i", SyncFields.new(coach, now), "d$i", "client", p))
            }
            // Отменены: сегодня в 12:00 и 10-го — в колонках «1 отмена» и «2 отмены», деньги не меняются.
            listOf(LocalDateTime(2026, 10, 20, 12, 0), LocalDateTime(2026, 10, 10, 9, 0)).forEachIndexed { i, start ->
                db.trainingDao().upsertTraining(TrainingEntity("c$i", SyncFields.new(coach, now), pt, bb, start, 50, status = TrainingStatus.CANCELLED))
                db.trainingDao().upsertParticipation(ParticipationEntity("cp$i", SyncFields.new(coach, now), "c$i", "client", ParticipationStatus.CANCELLED))
            }
        }
        openHome()
        awaitIn(MONEY_TODAY_TAG, MoneyFormat.rub(rub(920)))
        awaitIn(MONEY_TODAY_TAG, HomeFormat.willBe(rub(920), rub(1840)))
        awaitIn(MONEY_PT_TAG, HomeFormat.ptTodayNote(1, 2))
        awaitIn(MONEY_MONTH_TAG, MoneyFormat.rub(rub(2760)))
        awaitIn(MONEY_MONTH_TAG, HomeFormat.willBe(rub(2760), rub(4600)))
        // Шаг 5.11б–д: ПТ и отмены — плитками под карточкой, третьей строкой — сегодня.
        awaitIn(MONEY_PT_TAG, "3")
        awaitIn(MONEY_PT_TAG, HomeFormat.ptTileSuffix(3, 5)!!)
        awaitIn(MONEY_CANCEL_TAG, "2")
        awaitIn(MONEY_CANCEL_TAG, HomeFormat.cancelTile(2))
        awaitIn(MONEY_CANCEL_TAG, HomeFormat.cancelTodayNote(1))
    }

    @Test
    fun forecastNoteByInfo() = runComposeUiTest {
        prepare()
        openHome()
        // ⓘ у «За месяц» (шаг 5.3щ): нажатие раскрывает пояснение под колонками, повторное — прячет; на «Зарплату» не уходит.
        val note = hasAnyAncestor(hasTestTag(MONEY_NOTE_TAG)) and hasText("Дети в группах", substring = true)
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag(MONEY_INFO_TAG), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(0, onAllNodes(note, useUnmergedTree = true).fetchSemanticsNodes().size)
        onNodeWithTag(MONEY_INFO_TAG, useUnmergedTree = true).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(note, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        // Прошедших ПТ мало — доли отмен нет: прогноз по расписанию, и строки «По расписанию, без отмен» нет.
        val noShare = hasAnyAncestor(hasTestTag(MONEY_NOTE_TAG)) and hasText("прошедших пока мало", substring = true)
        assertEquals(1, onAllNodes(noShare, useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, onAllNodes(hasText("без отмен:", substring = true), useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, onAllNodes(hasTestTag(com.akenory.personalka.ui.salary.SALARY_TITLE_TAG)).fetchSemanticsNodes().size)
        onNodeWithTag(MONEY_INFO_TAG, useUnmergedTree = true).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(note, useUnmergedTree = true).fetchSemanticsNodes().isEmpty() }
    }

    /** Строка внутри колонки «Денег»: карточка — одна кнопка, поэтому ищем в несклеенном дереве. */
    @Test
    fun eyeHidesSumsAndIsRemembered() = runComposeUiTest {
        // Шаг 5.52: телефон лежит на бортике — глаз прячет суммы, проценты, ПТ и ступень остаются.
        prepare()
        runBlocking { settings.months.savePlan(october, rub(3680)) }
        val prefs = MemoryPrefs()
        openHome(prefs = prefs)
        val earned = hasTestTag(MONEY_TAG) and hasText(MoneyFormat.rub(rub(1840)))
        awaitNode(earned)
        onNodeWithTag(MONEY_EYE_TAG, useUnmergedTree = true).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(earned).fetchSemanticsNodes().isEmpty() }
        assertEquals(true, prefs.boolean(DevicePrefs.MONEY_HIDDEN))
        awaitNode(hasTestTag(MONEY_TAG) and hasText(HomeFormat.HIDDEN_SUM))
        awaitIn(MONEY_MONTH_TAG, HomeFormat.SUMS_HIDDEN)
        awaitIn(MONEY_TODAY_TAG, HomeFormat.HIDDEN)
        awaitIn(MONEY_PT_TAG, "2")
        awaitNode(hasTestTag(MONEY_TAG) and hasText(s("Поднажать: до плана ещё 1_ПТ")))
        awaitIn(MONEY_TIER_TAG, s("Ступень 1 · до бонуса 99_ПТ"))
        // Рублей в карточке нет вовсе; пояснения к сумме — тоже: в нём сумма по расписанию.
        val card = onNodeWithTag(MONEY_TAG).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString(" ") { it.text }
        assertFalse(Regex("[0-9]\\s?₽").containsMatchIn(card), card)
        assertEquals(0, onAllNodes(hasTestTag(MONEY_INFO_TAG), useUnmergedTree = true).fetchSemanticsNodes().size)
        // Глаз не открывает «Зарплату»; второе нажатие возвращает суммы.
        onNodeWithTag(MONEY_EYE_TAG, useUnmergedTree = true).performClick()
        awaitNode(earned)
        assertEquals(false, prefs.boolean(DevicePrefs.MONEY_HIDDEN))
    }

    @Test
    fun dutyLineBySwitch() = runComposeUiTest {
        // Шаг 5.44 (просьба Дмитрия 29.11.2026): строка дежурств в «Деньгах» — только по выключателю в «Профиле».
        prepare()
        runBlocking {
            val duty = settings.types.first().single { it.shortName == "Деж" }.id
            val bb = settings.places.first().single { it.shortName == "ББ" }.id
            val coach = db.coachDao().currentCoach()!!.id
            val now = TestData.clock()
            db.referenceDao().upsertRateVersion(RateVersionEntity("r-duty", SyncFields.new(coach, now), duty, null, LocalDate(2026, 1, 1), rub(200)))
            db.trainingDao().upsertTraining(
                TrainingEntity("d1", SyncFields.new(coach, now), duty, bb, LocalDateTime(2026, 10, 14, 15, 0), 75, status = TrainingStatus.DONE),
            )
        }
        openHome()
        awaitNode(hasTestTag(MONEY_TAG) and hasText(MoneyFormat.rub(rub(1840 + 250))))
        assertEquals(0, onAllNodes(hasTestTag(MONEY_DUTY_TAG), useUnmergedTree = true).fetchSemanticsNodes().size, "Выключено — строки нет")
        runBlocking { settings.salary.saveDutyOnHome(true) }
        awaitNode(hasTestTag(MONEY_TAG) and hasText(HomeFormat.dutyLine(75, rub(250))))
        // «Неполный час — как полный»: 1 ч 15 мин — к оплате 2 часа, и сумма месяца растёт.
        runBlocking { settings.salary.saveDutyRoundUp(true) }
        awaitNode(hasTestTag(MONEY_TAG) and hasText(HomeFormat.dutyLine(120, rub(400))))
        awaitNode(hasTestTag(MONEY_TAG) and hasText(MoneyFormat.rub(rub(1840 + 400))))
    }

    private fun ComposeUiTest.awaitIn(column: String, text: String) {
        val matcher = hasAnyAncestor(hasTestTag(column)) and hasText(text)
        waitUntil(timeoutMillis = 5_000) { onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun advanceFromTodoInTwoTaps() = runComposeUiTest {
        prepare()
        // До 25-го пункта нет.
        openHome(LocalDateTime(2026, 10, 25, 10, 0))
        awaitNode(hasTestTag(todoTag(TodoKind.ADVANCE)))
        awaitNode(hasText(HomeFormat.ADVANCE))
        onNodeWithTag(todoTag(TodoKind.ADVANCE)).performClick()
        // Сразу «Выплаты» с окном аванса: сумма подставлена из ожидаемой.
        awaitNode(hasTestTag(ADVANCE_FIELD_TAG))
        onNodeWithTag(ADVANCE_FIELD_TAG).assertTextContains("10000")
        onNodeWithTag(ADVANCE_FIELD_TAG).performTextReplacement("9500")
        awaitNode(hasText(SalaryFormat.SAVE))
        onNode(hasText(SalaryFormat.SAVE)).performClick()
        awaitNode(hasText(SalaryFormat.ADVANCE_RECEIVED))
        assertEquals(rub(9500), runBlocking { db.moneyDao().monthRecord(october) }?.advanceActual)
        // Сумма введена — пункт уходит.
        onNodeWithTag(navTag(Section.HOME)).performClick()
        awaitNode(hasTestTag(MONEY_TAG))
        assertEquals(0, onAllNodes(hasTestTag(todoTag(TodoKind.ADVANCE))).fetchSemanticsNodes().size)
    }

    @Test
    fun noAdvanceTodoBeforeAdvanceDay() = runComposeUiTest {
        prepare()
        openHome(LocalDateTime(2026, 10, 24, 10, 0))
        awaitNode(hasTestTag(MONEY_TAG) and hasText(MoneyFormat.rub(rub(1840))))
        assertEquals(0, onAllNodes(hasTestTag(todoTag(TodoKind.ADVANCE))).fetchSemanticsNodes().size)
    }
}
