package com.akenory.personalka.domain.money

import com.akenory.personalka.domain.format.MoneyFormat
import com.akenory.personalka.domain.format.ReconcileFormat
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.format.SalaryFormat
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Сверка дежурств месяца (ТЗ 5.14, шаг 3.9в): часы и деньги проведённых — те же, что в «Зарплате». */
class DutyCheckTest {
    private val duty = PayType("duty", TrainingKind.DUTY, PayUnit.PER_HOUR, countsTowardPt = false, tierDependent = false)
    private val pt = PayType("pt", TrainingKind.PERSONAL, PayUnit.PER_SESSION, countsTowardPt = true, tierDependent = true)
    private val from = LocalDate(2026, 1, 1)
    private val october = YearMonth(2026, 10)
    private val today = LocalDate(2026, 10, 20)
    private val n = RuText.NBSP

    private fun t(id: String, type: String, day: Int, hour: Int, minutes: Int, status: TrainingStatus, coverFor: String? = null, month: Int = 10) =
        PayTraining(id, type, "db", LocalDateTime(2026, month, day, hour, 0), minutes, status, emptyList(), coverFor = coverFor)

    private fun input(vararg trainings: PayTraining) = MonthInput(
        october, trainings.toList(), listOf(duty, pt),
        listOf(PayRate("duty", null, from, 20_000), PayRate("pt", "db", from, 92_000)), emptyList(),
    )

    private fun check(vararg trainings: PayTraining, checked: Int? = null, on: LocalDate = today): DutyCheck {
        val input = input(*trainings)
        return DutyCheckRules.build(input, input.pay(), on, checked)
    }

    @Test
    fun rowsHoursAndMoney() {
        val c = check(
            t("d2", "duty", 13, 15, 240, TrainingStatus.DONE),
            t("d1", "duty", 6, 8, 240, TrainingStatus.DONE, coverFor = "Александра"),
            t("d3", "duty", 27, 15, 240, TrainingStatus.PLANNED),
            t("d4", "duty", 8, 15, 240, TrainingStatus.CANCELLED),
            t("p1", "pt", 6, 9, 50, TrainingStatus.DONE),
            t("d5", "duty", 30, 15, 240, TrainingStatus.DONE, month = 9),
        )
        assertEquals(listOf("d1", "d2", "d3"), c.rows.map { it.trainingId }, "По порядку, без отменённых, ПТ и чужого месяца")
        assertEquals(480, c.doneMinutes)
        assertEquals(160_000, c.doneAmount, "2 × 4 ч × 200 ₽ — как в «Зарплате»")
        assertEquals(240, c.plannedMinutes)
        assertEquals(DutyCheckState.NONE, c.state)
        assertTrue(c.canCheck && c.visible)
        assertEquals("Проведено ${SalaryFormat.hours(480)} · ${MoneyFormat.rub(160_000)}", ReconcileFormat.doneTotal(c))
        assertEquals("Дежурства за октябрь 2026\nвт${n}06.10, 08:00–12:00, ДБ — 4${n}ч (за кого: Александра)\nвт${n}13.10, 15:00–19:00, ДБ — 4${n}ч\nИтого: 8${n}ч", ReconcileFormat.shareText(october, c) { "ДБ" })
    }

    @Test
    fun checkedAndChanged() {
        val done = t("d1", "duty", 6, 8, 240, TrainingStatus.DONE)
        assertEquals(DutyCheckState.CHECKED, check(done, checked = 240).state)
        val changed = check(done, t("d2", "duty", 7, 8, 120, TrainingStatus.DONE), checked = 240)
        assertEquals(DutyCheckState.CHANGED, changed.state)
        assertEquals("Сверены на 4${n}ч, потом часы изменились — теперь 6${n}ч", ReconcileFormat.changed(240, changed.doneMinutes))
        // Дежурства удалили, а отметка осталась — сверка видна, чтобы было видно изменение.
        assertTrue(check(checked = 240).visible)
        assertFalse(check().visible)
    }

    @Test
    fun roundUpHoursPaysEveryStartedHour() {
        // Шаг 5.44 (просьба Дмитрия 29.11.2026): клуб платит за каждый начатый час.
        assertEquals(60, PayRules.paidMinutes(45, roundUp = true))
        assertEquals(120, PayRules.paidMinutes(75, roundUp = true))
        assertEquals(60, PayRules.paidMinutes(60, roundUp = true))
        assertEquals(0, PayRules.paidMinutes(0, roundUp = true))
        assertEquals(75, PayRules.paidMinutes(75, roundUp = false))
        val trainings = arrayOf(
            t("d1", "duty", 6, 8, 75, TrainingStatus.DONE),
            t("d2", "duty", 7, 8, 45, TrainingStatus.DONE, coverFor = "Александра"),
            t("d3", "duty", 27, 8, 75, TrainingStatus.PLANNED),
            t("p1", "pt", 6, 9, 50, TrainingStatus.DONE),
        )
        // Выключено — по минутам: 1 ч 15 мин × 200 ₽ = 250 ₽, 45 мин = 150 ₽.
        val plain = input(*trainings)
        val plainPay = plain.pay()
        assertEquals(120, plainPay.dutyMinutes)
        assertEquals(40_000, plainPay.dutyEarned)
        assertEquals(40_000, plainPay.earned, "ПТ без клиентов — 0 ₽: в заработке только дежурства")
        // Включено — 2 часа и 1 час: 400 ₽ + 200 ₽; запланированное в «Заработано» не входит.
        val round = MonthInput(october, trainings.toList(), listOf(duty.copy(roundUpHours = true), pt), plain.rates, emptyList())
        val pay = round.pay()
        assertEquals(180, pay.dutyMinutes, "Часы к оплате: 2 ч + 1 ч")
        assertEquals(60_000, pay.dutyEarned)
        assertEquals(60_000, pay.earned)
        assertEquals(60_000 + 40_000, pay.forecast, "Запланированное 1 ч 15 мин в прогнозе — тоже за 2 часа")
        // Разбивка «Зарплаты»: часы к оплате × ставка сходятся с суммой.
        val lines = SalaryMonthRules.breakdown(round, pay).filter { it.section == BreakdownSection.DUTY }
        assertEquals(listOf(120 to 40_000L, 60 to 20_000L), lines.map { it.minutes to it.amount })
        // Сверка — часы по графику клуба, к оплате — отдельно, если больше.
        val c = DutyCheckRules.build(round, pay, today, null)
        assertEquals(120, c.doneMinutes)
        assertEquals(180, c.donePaidMinutes)
        assertEquals("Проведено 2${n}ч · к оплате 3${n}ч · ${MoneyFormat.rub(60_000)}", ReconcileFormat.doneTotal(c))
        assertEquals("Проведено 2${n}ч · ${MoneyFormat.rub(40_000)}", ReconcileFormat.doneTotal(DutyCheckRules.build(plain, plainPay, today, null)))
        // «Поделиться» (шаг 5.44а): часы к оплате, как платит клуб, а не по графику.
        assertEquals(
            "Дежурства за октябрь 2026\nвт${n}06.10, 08:00–09:15, ДБ — 2${n}ч\nср${n}07.10, 08:00–08:45, ДБ — 1${n}ч (за кого: Александра)\nИтого к оплате: 3${n}ч",
            ReconcileFormat.shareText(october, c) { "ДБ" },
        )
        assertEquals(
            "Дежурства за октябрь 2026\nвт${n}06.10, 08:00–09:15, ДБ — 1${n}ч 15${n}мин\nср${n}07.10, 08:00–08:45, ДБ — 45${n}мин (за кого: Александра)\nИтого: 2${n}ч",
            ReconcileFormat.shareText(october, DutyCheckRules.build(plain, plainPay, today, null)) { "ДБ" },
        )
    }

    @Test
    fun futureMonthIsNotChecked() {
        assertFalse(check(t("d1", "duty", 27, 15, 240, TrainingStatus.PLANNED), on = LocalDate(2026, 9, 30)).canCheck)
        assertTrue(check(t("d1", "duty", 6, 15, 240, TrainingStatus.DONE), on = LocalDate(2026, 11, 2)).canCheck)
    }
}
