package com.akenory.personalka.domain.report

import com.akenory.personalka.domain.format.MonthResultFormat
import com.akenory.personalka.domain.format.MonthTile
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.ResultKind
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.report.ReportStatus.CANCELLED
import com.akenory.personalka.domain.report.ReportStatus.CHARGED
import com.akenory.personalka.domain.report.ReportStatus.DONE
import com.akenory.personalka.domain.result.ResultItem
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Итог месяца карточкой (ТЗ 5.22, шаг 5.55). Числа — из макета `docs/mockups/new-screens/`. */
class MonthResultTest {
    private fun s(text: String) = text.replace('_', RuText.NBSP)

    private val december = YearMonth(2026, 12)

    private var seq = 0
    private fun item(day: Int, status: ReportStatus?, kind: TrainingKind = TrainingKind.PERSONAL, minutes: Int = 50) = ReportItem(
        trainingId = "t${seq++}", key = ReportKey(kind.name, "bb"), kind = kind, payUnit = PayUnit.PER_SESSION,
        start = LocalDateTime(2026, 12, day, 10, 0), durationMin = minutes, status = status, inSalary = status == DONE,
    )

    private val sample = MonthResult(december, 126, 104, 31, 6_280, 7, BusyDay(LocalDate(2026, 12, 17), 9), waiting = 0)

    @Test
    fun offeredUntilTenthAndOnlyOnce() {
        assertEquals(december, MonthResultRules.offered(LocalDate(2027, 1, 1), null))
        assertEquals(december, MonthResultRules.offered(LocalDate(2027, 1, 10), YearMonth(2026, 11)))
        // С 11-го и после открытия — не предлагается.
        assertNull(MonthResultRules.offered(LocalDate(2027, 1, 11), null))
        assertNull(MonthResultRules.offered(LocalDate(2027, 1, 4), december))
        // Открыли старый месяц из «Зарплаты» — декабрь, который уже видели, на «Главную» не возвращается.
        assertEquals(december, MonthResultRules.seen(YearMonth(2026, 9), december))
        assertEquals(december, MonthResultRules.seen(december, YearMonth(2026, 11)))
        assertEquals(december, MonthResultRules.seen(december, null))
    }

    @Test
    fun countsWhatWasDone() {
        val items = listOf(
            item(3, DONE), item(3, DONE, minutes = 60), item(17, DONE, TrainingKind.GROUP), item(17, DONE),
            item(18, CHARGED), item(19, CANCELLED), item(20, DONE, TrainingKind.DUTY, minutes = 240),
        )
        val attended = mapOf(items[0].trainingId to setOf("a"), items[1].trainingId to setOf("a"), items[2].trainingId to setOf("b", "c"), items[4].trainingId to setOf("z"))
        val r = MonthResultRules.build(december, items, attended, emptyList(), planPercent = null)
        // Дежурство и отмены не в счёт; один и тот же человек — один клиент.
        assertEquals(4, r.trainings)
        assertEquals(3, r.clients)
        assertEquals(210, r.minutes)
        // Дней с двумя тренировками два — самый ранний.
        assertEquals(BusyDay(LocalDate(2026, 12, 3), 2), r.busiest)
        assertTrue(r.ready)
        // Осталась тренировка без отметки — подводить рано.
        val open = MonthResultRules.build(december, items + item(30, null), attended, emptyList(), null)
        assertEquals(1, open.waiting)
        assertFalse(open.ready)
        assertTrue(open.any)
        // Ни одной проведённой — показывать нечего; день с одной тренировкой ничем не выделяется.
        assertFalse(MonthResultRules.build(december, listOf(item(5, CANCELLED)), emptyMap(), emptyList(), null).any)
        assertNull(MonthResultRules.build(december, listOf(item(5, DONE)), emptyMap(), emptyList(), null).busiest)
    }

    @Test
    fun availableAfterMonthEnds() {
        val items = listOf(item(5, DONE), item(6, null))
        // Итог есть и у месяца, где отмечено не всё: «Зарплата» и «Отчёты» дают открыть его сразу после конца месяца.
        assertTrue(MonthResultRules.available(december, LocalDate(2027, 1, 1), items))
        assertFalse(MonthResultRules.available(december, LocalDate(2026, 12, 31), items))
        assertFalse(MonthResultRules.available(december, LocalDate(2027, 1, 1), listOf(item(6, null), item(7, DONE, TrainingKind.DUTY))))
    }

    @Test
    fun recordsOfTheMonth() {
        val free = SwimEvent(SwimStyle.FREESTYLE, 50, 25)
        val back = SwimEvent(SwimStyle.BACKSTROKE, 25, 25)
        fun r(id: String, date: LocalDate, event: SwimEvent, cs: Int) = ResultItem(id, date, event, cs, ResultKind.TRAINING, null)
        val ksenia = listOf(
            r("1", LocalDate(2026, 11, 20), free, 4200), r("2", LocalDate(2026, 12, 5), free, 4120), r("3", LocalDate(2026, 12, 12), free, 4150),
            r("4", LocalDate(2026, 12, 19), free, 4010), r("5", LocalDate(2026, 12, 19), back, 2190), r("6", LocalDate(2027, 1, 9), free, 3900),
        )
        val igor = listOf(r("7", LocalDate(2026, 12, 1), back, 2500), r("8", LocalDate(2026, 12, 2), back, 2400))
        // 41,20 и 40,10 — рекорды; 41,50 медленнее, первый на спине — не рекорд, январский — не в месяце. Плюс один у второго клиента.
        assertEquals(3, MonthResultRules.build(december, listOf(item(5, DONE)), emptyMap(), listOf(ksenia, igor), null).records)
    }

    @Test
    fun textsLikeInMockup() {
        val today = LocalDate(2027, 1, 4)
        assertEquals("Итог декабря", MonthResultFormat.of(december))
        assertEquals(s("126_тренировок · план 104_%"), MonthResultFormat.note(sample))
        assertEquals(s("126_тренировок · 31_клиент"), MonthResultFormat.note(sample.copy(planPercent = null)))
        assertEquals("Декабрь", MonthResultFormat.title(december, today))
        assertEquals(s("Сентябрь_2026"), MonthResultFormat.title(YearMonth(2026, 9), today))
        assertEquals("Сентябрь", MonthResultFormat.title(YearMonth(2026, 9), LocalDate(2026, 12, 28)))
        assertEquals("тренировок\nпроведено", MonthResultFormat.done(126))
        assertEquals("тренировка\nпроведена", MonthResultFormat.done(121))
        assertEquals(MonthResultFormat.PLAN_DONE, MonthResultFormat.plan(100))
        assertEquals(MonthResultFormat.PLAN, MonthResultFormat.plan(99))
        assertEquals(
            listOf(
                MonthTile("31", "клиент"), MonthTile("105", "часов тренировок"), MonthTile("7", "личных рекордов"),
                MonthTile("17.12", s("самый плотный день: 9_тренировок")),
            ),
            MonthResultFormat.tiles(sample),
        )
        // Чего нет — того нет: нулей карточка не показывает.
        assertEquals(listOf("31", "105"), MonthResultFormat.tiles(sample.copy(records = 0, busiest = null)).map { it.value })
        assertEquals("На картинке нет сумм и имён. Итог останется в «Зарплате»", MonthResultFormat.shareNote("Зарплате"))
        assertEquals("На картинке нет сумм и имён", MonthResultFormat.shareNote(null))
        assertEquals("Итог декабря остался в «Зарплате»", MonthResultFormat.hidden(december, "Зарплате"))
        assertEquals("Итог месяца — декабрь 2026.png", MonthResultFormat.fileName(december))
        assertEquals(
            s("Итог месяца, Декабрь. 126_тренировок проведено. План выполнен 104_%. 31 клиент. 105 часов тренировок. 7 личных рекордов. 17.12 самый плотный день: 9_тренировок"),
            MonthResultFormat.spoken(sample, today),
        )
    }
}
