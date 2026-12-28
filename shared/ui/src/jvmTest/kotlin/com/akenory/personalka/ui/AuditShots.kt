package com.akenory.personalka.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.PaySchemeKind
import com.akenory.personalka.domain.model.Sex
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.SalarySetupDraft
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.ui.calendar.CALENDAR_VIEW_TAG
import com.akenory.personalka.ui.clients.clientRowTag
import com.akenory.personalka.ui.home.NEAREST_OPEN_TAG
import com.akenory.personalka.ui.screens.MoreItem
import com.akenory.personalka.ui.screens.moreRowTag
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.navTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test

/**
 * Обход разделов, заполненных данными (аудит шага 5.51): внешний экран складного телефона, тёмная тема, крупный
 * шрифт и разложенный экран. Проверяет, что разделы открываются. С `AUDIT_SHOTS=папка` сохраняет снимки.
 */
@OptIn(ExperimentalTestApi::class)
class AuditShots {
    private val settings = TestData.ready(diary = true)
    private val db = TestData.dbOf(settings)
    private var prefix = ""

    private fun rub(r: Long) = r * 100

    private fun fill() = runBlocking {
        val types = settings.types.first().associateBy { it.name }
        val places = settings.places.first().associateBy { it.shortName }
        val pt = types.getValue("ПТ").id
        val split = types.getValue("Сплит").id
        val bb = places.getValue("ББ").id
        val db2 = places.getValue("ДБ").id
        settings.salary.finish(
            SalarySetupDraft(
                scheme = PaySchemeKind.FULL_OFFICIAL,
                advance = rub(20_000),
                schemeFrom = YearMonth(2026, 1),
                rates = mapOf(
                    pt to mapOf(bb to RateAmounts(rub(1080), null), db2 to RateAmounts(rub(1080), null)),
                    split to mapOf(bb to RateAmounts(rub(1400), null)),
                ),
                tiers = TierDraft(true, 11, 31, setOf(pt)),
            ),
            TestData.now.date,
        )
        val clients = TestData.clientsOf(settings)
        val names = listOf(
            "Дельфинова Аделина", "Рыбкина Софья", "Китов Матвей", "Волнова Анастасия", "Морской Лев", "Ластов Тимофей",
            "Заплывалова-Дистанция Екатерина", "Бортиков Илья", "Дорожкина Мира", "Кролев Александр",
        )
        val ids = names.mapIndexed { i, n ->
            val (last, first) = n.split(" ")
            clients.create(
                ClientDraft(
                    last, first, sex = if (last.endsWith("а")) Sex.FEMALE else Sex.MALE,
                    birthDate = LocalDate(2012 + i % 7, 10, 20 + i % 5), contactName = "мама", contactPhone = "+7 900 000-00-0$i",
                ),
            )
        }
        val coach = db.coachDao().currentCoach()!!.id
        val now = TestData.clock()
        var n = 0
        for (offset in -40..21) {
            val date = TestData.now.date.plus(offset, DateTimeUnit.DAY)
            if (date.dayOfWeek.ordinal == 6) continue
            for ((slot, hour) in listOf(9, 11, 15, 17, 18).withIndex()) {
                if ((offset + slot).mod(4) == 3) continue
                val start = LocalDateTime(date, LocalTime(hour, if (slot == 2) 30 else 0))
                val past = start < TestData.now && !(offset == 0 && slot == 2)
                val gone = past && (n % 9 == 4)
                val id = "t${n++}"
                val two = slot == 4
                db.trainingDao().upsertTraining(
                    TrainingEntity(
                        id, SyncFields.new(coach, now), if (two) split else pt, if (slot % 2 == 0 || two) bb else db2, start, 50,
                        status = if (gone) TrainingStatus.CANCELLED else if (past) TrainingStatus.DONE else TrainingStatus.PLANNED,
                    ),
                )
                for (k in 0..if (two) 1 else 0) {
                    db.trainingDao().upsertParticipation(
                        ParticipationEntity(
                            "p$id-$k", SyncFields.new(coach, now), id, ids[(n + k * 3) % ids.size],
                            if (gone) ParticipationStatus.CANCELLED else if (past) ParticipationStatus.ATTENDED else ParticipationStatus.EXPECTED,
                        ),
                    )
                }
            }
        }
    }

    private fun ComposeUiTest.shot(name: String) {
        waitForIdle()
        val image = onNodeWithTag(FRAME).captureToImage()
        System.getenv("AUDIT_SHOTS")?.let {
            File(it, "$prefix-$name.png").writeBytes(Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }

    /** Прокрутить основной список экрана и снять ещё раз. */
    private fun ComposeUiTest.down(name: String) {
        val lists = onAllNodes(hasScrollAction()).fetchSemanticsNodes()
        val biggest = lists.indices.maxByOrNull { lists[it].size.height.toLong() * lists[it].size.width } ?: return
        val node: SemanticsNodeInteraction = onAllNodes(hasScrollAction())[biggest]
        repeat(2) { node.performTouchInput { swipeUp() } }
        shot(name)
    }

    private fun ComposeUiTest.walk(width: Int, height: Int, theme: String = "light", font: Float = 1f) {
        fill()
        val prefs = MemoryPrefs().apply {
            putString(DevicePrefs.APP_THEME, theme)
            putString(DevicePrefs.CALENDAR_SHOW_MONEY, "true")
        }
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                Box(Modifier.size(width.dp, height.dp).testTag(FRAME)) {
                    App("0.1.0", settings, TestData.clientsOf(settings), TestData.groupsOf(settings), TestData.calendarOf(settings), prefs = prefs, clock = TestData.clock)
                }
            }
        }
        awaitNode(hasTestTag(NEAREST_OPEN_TAG))
        shot("10-home")
        down("11-home-low")
        onAllNodes(hasTestTag(NEAREST_OPEN_TAG)).onFirst().performScrollTo().performClick()
        shot("12-training")
        down("13-training-low")
        section(Section.CALENDAR)
        shot("20-calendar")
        for ((i, view) in listOf("Неделя", "Месяц", "Список").withIndex()) {
            onNodeWithTag(CALENDAR_VIEW_TAG).performClick()
            waitForIdle()
            if (onAllNodes(hasText(view)).fetchSemanticsNodes().isEmpty()) continue
            onAllNodes(hasText(view)).onFirst().performClick()
            shot("2${i + 1}-$view")
        }
        section(Section.CLIENTS)
        shot("30-clients")
        onNodeWithTag(clientRowTag("Бортиков Илья")).performClick()
        shot("31-client")
        down("32-client-low")
        section(Section.SALARY)
        shot("40-salary")
        down("41-salary-low")
        section(Section.MORE)
        onNodeWithTag(moreRowTag(MoreItem.REPORTS)).performScrollTo().performClick()
        shot("50-reports")
        down("51-reports-low")
    }

    private fun ComposeUiTest.section(s: Section) {
        val tag = hasTestTag(navTag(s))
        onAllNodes(tag).onFirst().performClick()
        waitForIdle()
    }

    @Test
    fun fold() = runComposeUiTest {
        prefix = "fold"
        walk(412, 650)
    }

    @Test
    fun dark() = runComposeUiTest {
        prefix = "dark"
        walk(412, 650, theme = "dark")
    }

    @Test
    fun largeFont() = runComposeUiTest {
        prefix = "font"
        walk(412, 650, font = 1.3f)
    }

    @Test
    fun smallPhone() = runComposeUiTest {
        prefix = "small"
        walk(360, 640)
    }

    @Test
    fun unfolded() = runComposeUiTest {
        prefix = "wide"
        walk(840, 760)
    }

    private companion object {
        const val FRAME = "frame"
    }
}
