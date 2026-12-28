package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.format.RuText.NBSP
import com.akenory.personalka.domain.report.MonthResult
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/** Плитка карточки месяца: крупное число и подпись под ним. */
data class MonthTile(val value: String, val label: String)

/** Тексты итога месяца (ТЗ 5.22, шаг 5.55, макет `docs/mockups/new-screens/`): строка на «Главной» и карточка. */
object MonthResultFormat {
    const val TITLE = "Итог месяца"
    const val APP = "Персоналка"
    const val PLAN = "План"
    const val PLAN_DONE = "План выполнен"
    const val SHARE = "Поделиться"
    const val HIDE = "Скрыть"
    const val OPEN = "Открыть итог"
    const val CLOSE = "Закрыть"

    /** Под «Итог месяца» в «Зарплате» и «Отчётах»: зачем туда заходить. */
    const val LINK_NOTE = "Можно поделиться картинкой"

    /** Где открыть итог снова: «Зарплата», а пока она не настроена — «Отчёты». */
    const val IN_SALARY = "Зарплате"
    const val IN_REPORTS = "Отчётах"

    private const val NO_SUMS = "На картинке нет сумм и имён"
    private const val DOT = " · "

    /** План выполнен — с этого числа процентов. */
    const val FULL = 100

    /** «Итог декабря» — строка на «Главной». Не «закрыт», как в макете: закрытым приложение называет сверенный месяц (5.14). */
    fun of(month: YearMonth): String = "Итог ${DateFormat.monthGenitive(month.firstDay)}"

    /** «126 тренировок · план 104 %»; плана нет — «126 тренировок · 31 клиент». */
    fun note(r: MonthResult): String {
        val right = r.planPercent?.let { "план $it$NBSP%" } ?: RuText.count(r.clients, "клиент", "клиента", "клиентов")
        return RuText.count(r.trainings, "тренировка", "тренировки", "тренировок") + DOT + right
    }

    /** Заголовок карточки: «Декабрь»; год — если месяц не этого года и не прошлый. */
    fun title(month: YearMonth, today: LocalDate): String {
        val near = month.year == today.year || month.lastDay.year == today.year - 1 && today.yearMonth.month.ordinal == 0 && month.month.ordinal == 11
        return if (near) SalaryFormat.monthName(month) else SalaryFormat.month(month)
    }

    /** Под крупным числом: «тренировок проведено», «тренировка проведена» — двумя строками. */
    fun done(count: Int): String = RuText.plural(count, "тренировка\nпроведена", "тренировки\nпроведены", "тренировок\nпроведено")

    fun plan(percent: Int): String = if (percent >= FULL) PLAN_DONE else PLAN

    fun percent(percent: Int): String = "$percent$NBSP%"

    /** Плитки: клиенты, часы, рекорды, самый плотный день. Чего нет — той плитки нет, нулей карточка не показывает. */
    fun tiles(r: MonthResult): List<MonthTile> = buildList {
        if (r.clients > 0) add(MonthTile(RuText.digits(r.clients.toLong()), RuText.plural(r.clients, "клиент", "клиента", "клиентов")))
        val hours = hours(r.minutes)
        if (hours > 0) add(MonthTile(RuText.digits(hours.toLong()), RuText.plural(hours, "час", "часа", "часов") + " тренировок"))
        if (r.records > 0) add(MonthTile(RuText.digits(r.records.toLong()), RuText.plural(r.records, "личный рекорд", "личных рекорда", "личных рекордов")))
        r.busiest?.let {
            add(MonthTile(DateFormat.dayMonth(it.date), "самый плотный день: " + RuText.count(it.trainings, "тренировка", "тренировки", "тренировок")))
        }
    }

    /** Часы — до целого, как их называют вслух: 104 ч 40 мин → 105. */
    private fun hours(minutes: Int): Int = (minutes + 30) / 60

    /** Под «Поделиться»: что уйдёт на картинке и, после «Главной», где открыть итог снова. */
    fun shareNote(where: String?): String = NO_SUMS + (where?.let { ". ${stays(it)}" } ?: "")

    /** Где открыть итог снова, когда он ушёл с «Главной». */
    fun stays(where: String): String = "Итог останется в «$where»"

    /** Смахнули с «Главной». */
    fun hidden(month: YearMonth, where: String): String = "${of(month)} остался в «$where»"

    /** Имя картинки: «Итог месяца — декабрь 2026.png». */
    fun fileName(month: YearMonth): String = "$TITLE — ${DateFormat.month(month.firstDay)} ${month.year}.png"

    /** Карточка словами — для TalkBack: числа и подписи одной фразой. */
    fun spoken(r: MonthResult, today: LocalDate): String = buildList {
        add("$TITLE, ${title(r.month, today)}")
        add(RuText.digits(r.trainings.toLong()) + NBSP + done(r.trainings).replace('\n', ' '))
        r.planPercent?.let { add("${plan(it)} ${percent(it)}") }
        tiles(r).forEach { add("${it.value} ${it.label}") }
    }.joinToString(". ")
}
