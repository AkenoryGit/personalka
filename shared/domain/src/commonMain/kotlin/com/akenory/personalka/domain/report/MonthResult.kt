package com.akenory.personalka.domain.report

import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.result.ResultItem
import com.akenory.personalka.domain.result.ResultRules
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.yearMonth

/** Самый плотный день месяца: [trainings] проведённых тренировок. */
data class BusyDay(val date: LocalDate, val trainings: Int)

/**
 * Итог месяца одной карточкой (ТЗ 5.22, шаг 5.55). Сумм и имён здесь нет: карточку показывают и отправляют картинкой.
 *
 * [trainings] — проведено, без дежурств; те же тренировки, что в «Отчётах». [planPercent] — выполнение плана зарплаты,
 * плана нет — `null`. [clients] — сколько разных людей пришло, [minutes] — время проведённых тренировок, [records] —
 * личных рекордов за месяц. [waiting] — тренировок месяца ещё без отметки.
 */
data class MonthResult(
    val month: YearMonth,
    val trainings: Int,
    val planPercent: Int?,
    val clients: Int,
    val minutes: Int,
    val records: Int,
    val busiest: BusyDay?,
    val waiting: Int,
) {
    /** Есть что показать: проведена хоть одна тренировка. */
    val any: Boolean get() = trainings > 0

    /** Месяц можно подводить: всё отмечено. */
    val ready: Boolean get() = any && waiting == 0
}

object MonthResultRules {
    /** По какое число следующего месяца итог предлагается на «Главной». */
    const val LAST_DAY = 10

    /** Самый плотный день — от двух тренировок: день с одной ничем не выделяется. */
    private const val BUSY_FROM = 2

    /**
     * За какой месяц предложить итог на «Главной» в день [today]: прошлый, по [LAST_DAY]-е число. [seen] — последний
     * месяц, чей итог уже открыли или смахнули; этот и более ранние больше не предлагаются.
     */
    fun offered(today: LocalDate, seen: YearMonth?): YearMonth? {
        if (today.day > LAST_DAY) return null
        val month = today.yearMonth.firstDay.minus(1, DateTimeUnit.MONTH).yearMonth
        return month.takeIf { seen == null || seen < month }
    }

    /** Что запомнить после показа итога [month]: открытый старый месяц не возвращает на «Главную» новый. */
    fun seen(month: YearMonth, before: YearMonth?): YearMonth = if (before != null && before > month) before else month

    /** Проведённые тренировки, которые считает карточка: без дежурств и отмен. */
    fun done(items: Collection<ReportItem>): List<ReportItem> = items.filter { it.status == ReportStatus.DONE && it.kind != TrainingKind.DUTY }

    /** Есть ли у месяца [month] итог карточкой: месяц прошёл, и проведена хоть одна тренировка. */
    fun available(month: YearMonth, today: LocalDate, items: Collection<ReportItem>): Boolean = month < today.yearMonth && done(items).isNotEmpty()

    /**
     * Итог месяца [month]. [items] — его тренировки из «Отчётов» ([ReportRules.items]), [attended] — кто пришёл: id
     * тренировки → id клиентов, [results] — результаты по каждому клиенту, [planPercent] — план из «Зарплаты».
     */
    fun build(
        month: YearMonth,
        items: List<ReportItem>,
        attended: Map<String, Set<String>>,
        results: Collection<List<ResultItem>>,
        planPercent: Int?,
    ): MonthResult {
        val done = done(items)
        val top = done.groupingBy { it.start.date }.eachCount().entries
            // Дней с тем же числом несколько — самый ранний.
            .maxWithOrNull(compareBy<Map.Entry<LocalDate, Int>> { it.value }.thenByDescending { it.key })
        return MonthResult(
            month = month,
            trainings = done.size,
            planPercent = planPercent,
            clients = done.flatMapTo(HashSet()) { attended[it.trainingId].orEmpty() }.size,
            minutes = done.sumOf { it.durationMin },
            records = results.sumOf { ResultRules.recordsSet(it, month.firstDay, month.lastDay) },
            busiest = top?.takeIf { it.value >= BUSY_FROM }?.let { BusyDay(it.key, it.value) },
            waiting = items.count { it.status == null },
        )
    }
}
