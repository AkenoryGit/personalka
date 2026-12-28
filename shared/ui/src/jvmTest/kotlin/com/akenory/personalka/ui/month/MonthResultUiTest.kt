package com.akenory.personalka.ui.month

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.backup.BackupFolder
import com.akenory.personalka.data.backup.BackupRepository
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.ResultEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.format.MonthResultFormat
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.PaySchemeKind
import com.akenory.personalka.domain.model.ResultKind
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.SalarySetupDraft
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.TestData
import com.akenory.personalka.ui.awaitNode
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.home.MONEY_PT_TAG
import com.akenory.personalka.ui.home.MONEY_TAG
import com.akenory.personalka.ui.home.NEAREST_TAG
import com.akenory.personalka.ui.reports.REPORTS_PREV_TAG
import com.akenory.personalka.ui.salary.SALARY_EARNED_TAG
import com.akenory.personalka.ui.salary.SALARY_PREV_TAG
import com.akenory.personalka.ui.screens.MoreItem
import com.akenory.personalka.ui.screens.moreRowTag
import com.akenory.personalka.ui.settings.BackupTools
import com.akenory.personalka.ui.settings.PlatformFiles
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import com.akenory.personalka.ui.theme.Dimens
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Итог месяца карточкой (ТЗ 5.22, шаг 5.55, макет `new-screens/`, экраны 2–4). «Сейчас» — ср 4.11.2026 09:00, итог —
 * за октябрь. Имена придуманы. С `AUDIT_SHOTS=папка` сохраняет снимки экранов и саму картинку.
 */
@OptIn(ExperimentalTestApi::class)
class MonthResultUiTest {
    private val settings = TestData.ready()
    private val db = TestData.dbOf(settings)
    private val october = YearMonth(2026, 10)
    private val prefs = MemoryPrefs()
    private val files = Files()
    private var now = LocalDateTime(2026, 11, 4, 9, 0)

    private fun s(text: String) = text.replace('_', RuText.NBSP)

    private class Files : PlatformFiles {
        var image: Pair<String, ImageBitmap>? = null

        override fun pickFolder(onPicked: (uri: String, name: String) -> Unit) = Unit

        override fun openFile(onOpened: (ByteArray) -> Unit) = Unit

        override fun share(name: String, mime: String, bytes: ByteArray) = Unit

        override fun shareImage(name: String, image: ImageBitmap) {
            this.image = name to image
        }
    }

    private object NoFolder : BackupFolder {
        override suspend fun write(folder: String, name: String, bytes: ByteArray): Boolean = true

        override suspend fun list(folder: String): List<String> = emptyList()

        override suspend fun delete(folder: String, name: String) = Unit
    }

    /** Октябрь: [trainings] проведённых ПТ по 50 минут, до шести в день, 9 клиентов; [open] — одна ещё без отметки. */
    private fun october(trainings: Int = 40, plan: Long? = null, open: Boolean = false, salary: Boolean = true) = runBlocking {
        // Прошедшие ПТ приложение отмечает само — тренировка без отметки остаётся, только если это выключить.
        if (open) TestData.calendarOf(settings).reminders.saveAutoDone(false)
        val pt = settings.types.first().single { it.shortName == "ПТ" }.id
        val bb = settings.places.first().single { it.shortName == "ББ" }.id
        if (salary) {
            settings.salary.finish(
                SalarySetupDraft(
                    scheme = PaySchemeKind.FULL_OFFICIAL, advance = 20_000_00, schemeFrom = YearMonth(2026, 1),
                    rates = mapOf(pt to mapOf(bb to RateAmounts(1_000_00, null))), tiers = TierDraft(true, 11, 31, setOf(pt)),
                ),
                TestData.now.date,
            )
            settings.months.savePlan(october, plan)
        }
        val ids = (1..9).map { TestData.clientsOf(settings).create(ClientDraft("Клиентов$it", "Имя")) }
        val coach = db.coachDao().currentCoach()!!.id
        val stamp = TestData.clock()
        for (n in 0 until trainings) {
            val day = 1 + n / 6
            val start = LocalDateTime(2026, 10, day, 9 + n % 6, 0)
            val waits = open && n == trainings - 1
            db.trainingDao().upsertTraining(
                TrainingEntity("t$n", SyncFields.new(coach, stamp), pt, bb, start, 50, status = if (waits) TrainingStatus.PLANNED else TrainingStatus.DONE),
            )
            db.trainingDao().upsertParticipation(
                ParticipationEntity("p$n", SyncFields.new(coach, stamp), "t$n", ids[n % ids.size], if (waits) ParticipationStatus.EXPECTED else ParticipationStatus.ATTENDED),
            )
        }
        // Два личных рекорда: 41,20 после 42,00 и 40,10 после 41,20.
        for ((n, time) in listOf(LocalDate(2026, 9, 15) to 4200, LocalDate(2026, 10, 3) to 4120, LocalDate(2026, 10, 20) to 4010).withIndex()) {
            db.trainingDao().upsertResult(
                ResultEntity("r$n", SyncFields.new(coach, stamp), ids[0], time.first, SwimStyle.FREESTYLE, 50, 25, time.second, ResultKind.TRAINING),
            )
        }
    }

    private fun ComposeUiTest.start(width: Int = 412, height: Int = 915, font: Float = 1f, sharing: Boolean = true, theme: String = "light") {
        prefs.putString(DevicePrefs.APP_THEME, theme)
        val backup = if (sharing) BackupTools(BackupRepository(db, prefs, NoFolder, clock = TestData.clock), files) else null
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                Box(Modifier.size(width.dp, height.dp).testTag(FRAME)) {
                    App(
                        "0.1.0", settings, TestData.clientsOf(settings), TestData.groupsOf(settings), TestData.calendarOf(settings), prefs,
                        backup = backup, clock = { ClubTime.toMillis(now) },
                    )
                }
            }
        }
        awaitNode(hasTestTag(NEAREST_TAG))
    }

    private fun ComposeUiTest.shot(name: String) {
        val folder = System.getenv("AUDIT_SHOTS") ?: return
        waitForIdle()
        save(File(folder, "$name.png"), onNodeWithTag(FRAME).captureToImage())
    }

    private fun save(file: File, image: ImageBitmap) = file.writeBytes(Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)

    private fun ComposeUiTest.count(matcher: SemanticsMatcher) = onAllNodes(matcher).fetchSemanticsNodes().size

    private fun ComposeUiTest.gone(matcher: SemanticsMatcher) = waitUntil(timeoutMillis = 5_000) { count(matcher) == 0 }

    private val row = hasTestTag(MONTH_ROW_TAG)

    /** Блоки «Главной» идут сверху вниз с одним промежутком. */
    private fun ComposeUiTest.sameGaps(vararg tags: String) {
        waitForIdle()
        tags.map { it to onNodeWithTag(it).getUnclippedBoundsInRoot() }.zipWithNext { (above, a), (below, b) ->
            assertEquals(Dimens.space3.value, (b.top - a.bottom).value, 1f, "Между $above и $below")
        }
    }

    @Test
    fun homeOffersOnceAndCardOpens() = runComposeUiTest {
        october(trainings = 40, plan = 30_000_00)
        start()
        awaitNode(row)
        onNodeWithText("Итог октября").assertIsDisplayed()
        onNodeWithText(s("40_тренировок · план 133_%"), substring = true).assertIsDisplayed()
        sameGaps(MONEY_TAG, MONEY_PT_TAG, MONTH_ROW_TAG, NEAREST_TAG)
        shot("home")

        onNodeWithTag(MONTH_ROW_TAG).performClick()
        awaitNode(hasContentDescription(s("40_тренировок проведено"), substring = true))
        val spoken = MonthResultFormat.TITLE + ", Октябрь. " + s("40_тренировок проведено. План выполнен 133_%. 9 клиентов. 33 часа тренировок. 2 личных рекорда. 01.10 самый плотный день: 6_тренировок")
        onNode(hasContentDescription(spoken)).assertIsDisplayed()
        onNodeWithText("На картинке нет сумм и имён. Итог останется в «Зарплате»").assertExists()
        shot("card")

        onNodeWithTag(MONTH_CLOSE_TAG).performClick()
        gone(hasTestTag(MONTH_CARD_TAG))
        // Открыли — на «Главной» итога больше нет, и телефон это помнит.
        gone(row)
        sameGaps(MONEY_TAG, MONEY_PT_TAG, NEAREST_TAG)
        assertEquals("2026-10", prefs.string(DevicePrefs.MONTH_RESULT_SEEN))
    }

    @Test
    fun swipeHidesAndUndoReturns() = runComposeUiTest {
        october()
        start()
        awaitNode(row)
        onNodeWithTag(MONTH_ROW_TAG).performTouchInput { swipeRight() }
        gone(row)
        onNodeWithText("Итог октября остался в «Зарплате»").assertIsDisplayed()
        assertEquals("2026-10", prefs.string(DevicePrefs.MONTH_RESULT_SEEN))
        onNodeWithText(MessageState.UNDO_LABEL).performClick()
        awaitNode(row)
        waitForIdle()
        onNodeWithText("Итог октября").assertIsDisplayed()
        assertNull(prefs.string(DevicePrefs.MONTH_RESULT_SEEN)?.takeIf { it.isNotEmpty() })
    }

    @Test
    fun homeWaitsForMarksAndSalaryStillOpens() = runComposeUiTest {
        // Одна тренировка без отметки: на «Главной» подводить рано, а в «Зарплате» прошлого месяца итог уже есть.
        october(open = true)
        start()
        onNodeWithTag(navTag(Section.SALARY)).performClick()
        awaitNode(hasTestTag(SALARY_EARNED_TAG))
        // Текущий месяц не кончился — итога нет.
        assertEquals(0, count(hasTestTag(MONTH_LINK_TAG)))
        onNodeWithTag(SALARY_PREV_TAG).performClick()
        awaitNode(hasTestTag(MONTH_LINK_TAG))
        shot("salary")
        onNodeWithTag(MONTH_LINK_TAG).performScrollTo().performClick()
        awaitNode(hasContentDescription(s("39_тренировок проведено"), substring = true))
        // Открыт не с «Главной» — подсказывать, где он останется, незачем.
        onNodeWithText("На картинке нет сумм и имён").assertExists()
        onNodeWithTag(MONTH_CLOSE_TAG).performClick()
        onNodeWithTag(navTag(Section.HOME)).performClick()
        awaitNode(hasTestTag(NEAREST_TAG))
        assertEquals(0, count(row))
    }

    @Test
    fun reportsOpenResultWithoutSalary() = runComposeUiTest {
        now = LocalDateTime(2026, 11, 11, 9, 0)
        october(salary = false)
        start(sharing = false)
        // С 11-го числа «Главная» итог не предлагает.
        waitForIdle()
        assertEquals(0, count(row))
        onNodeWithTag(navTag(Section.MORE)).performClick()
        awaitNode(hasTestTag(moreRowTag(MoreItem.REPORTS)))
        onNodeWithTag(moreRowTag(MoreItem.REPORTS)).performScrollTo().performClick()
        onNodeWithTag(REPORTS_PREV_TAG).performClick()
        awaitNode(hasTestTag(MONTH_LINK_TAG))
        shot("reports")
        onNodeWithTag(MONTH_LINK_TAG).performScrollTo().performClick()
        // Плана нет — нет и полосы.
        awaitNode(hasContentDescription(s("40_тренировок проведено. 9 клиентов"), substring = true))
        // Делиться нечем — кнопки нет.
        assertEquals(0, count(hasTestTag(MONTH_SHARE_TAG)))
        shot("card-no-plan")
    }

    @Test
    fun pictureIsTheSameOnAnyPhone() = runComposeUiTest {
        // Маленький телефон с крупным шрифтом: картинка всё равно 1080 × 1350 и с обычными буквами.
        october(trainings = 126, plan = 200_000_00)
        start(width = 344, height = 760, font = 1.3f)
        awaitNode(row)
        shot("home-small")
        onNodeWithTag(MONTH_ROW_TAG).performClick()
        awaitNode(hasTestTag(MONTH_SHARE_TAG))
        shot("card-small")
        onNodeWithTag(MONTH_SHARE_TAG).performScrollTo()
        shot("card-small-low")
        onNodeWithTag(MONTH_SHARE_TAG).performClick()
        waitUntil(timeoutMillis = 5_000) { files.image != null }
        val (name, image) = files.image!!
        assertEquals("Итог месяца — октябрь 2026.png", name)
        assertEquals(1080 to 1350, image.width to image.height)
        System.getenv("AUDIT_SHOTS")?.let { save(File(it, "picture.png"), image) }
    }

    @Test
    fun unfoldedAndDark() = runComposeUiTest {
        october(plan = 40_000_00)
        start(width = 840, height = 720, theme = "dark")
        awaitNode(row)
        shot("home-wide")
        onNodeWithTag(MONTH_ROW_TAG).performClick()
        awaitNode(hasTestTag(MONTH_SHARE_TAG))
        shot("card-wide")
        onNodeWithTag(MONTH_SHARE_TAG).performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { files.image != null }
        System.getenv("AUDIT_SHOTS")?.let { save(File(it, "picture-plan.png"), files.image!!.second) }
    }

    private companion object {
        const val FRAME = "frame"
    }
}
