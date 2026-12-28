package com.akenory.personalka.domain.widget

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.HomeFormat
import com.akenory.personalka.domain.format.MoneyFormat
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.format.RuText.NBSP
import com.akenory.personalka.domain.home.HomeRules
import com.akenory.personalka.domain.home.HomeSlot
import com.akenory.personalka.domain.money.Payout
import com.akenory.personalka.domain.money.SalaryMonth
import com.akenory.personalka.domain.watch.WatchSlot
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * «Деньги» для виджетов (шаги 5.9 и 5.58): готовые строки — теми же расчётами, что карточка «Деньги» на «Главной»
 * (ТЗ 5.2). Рисунки — без сумм: [curve] и [ahead] — точки графика «Зарплаты» (заработано с начала месяца по
 * сегодня и прогноз с сегодня до конца), [planLevel] — линия плана, всё в тысячных долях высоты графика; [heat] — сила
 * цвета дня в календаре, 0–4, с 1-го числа. [done] — сколько плана проведено, в тысячных. Плана нет — [done],
 * [planPercent] и [planLevel] `null`. Суммы скрыты глазом «Главной» — [hidden], рисунки остаются.
 *
 * @param monthEnd «к концу ≈ 186 400 ₽»; суммы скрыты — «к концу ≈ 104 %»; всё проведено — `null`.
 * @param todayGain «+6 900 ₽ сегодня», с утра — «сегодня ≈ 13 880 ₽»; тренировок сегодня нет — `null`.
 * @param dayLabel [daySum] «Дня»: «Сегодня» и «+6 900 ₽», с утра — «Сегодня будет» и «≈ 13 880 ₽».
 * @param planToday план выполнен именно сегодня.
 * @param laterDate выплата после ближайшей [paydayDate]: на другой день после получки виджет сразу считает дни до неё.
 */
data class WidgetMoney(
    val monthName: String,
    val month: String,
    val monthEnd: String? = null,
    val todayGain: String? = null,
    val dayLabel: String = WidgetRules.TODAY,
    val daySum: String? = null,
    val done: Int? = null,
    val planPercent: String? = null,
    val planDone: Boolean = false,
    val planToday: Boolean = false,
    val curve: List<Int> = emptyList(),
    val ahead: List<Int> = emptyList(),
    val planLevel: Int? = null,
    val heat: List<Int> = emptyList(),
    val tier: Int = 1,
    val ptCount: Int = 0,
    val tierNext: Int? = null,
    val tierToNext: Int? = null,
    val hasTiers: Boolean = false,
    val paydayDate: LocalDate? = null,
    val paydayAmount: String? = null,
    val laterDate: LocalDate? = null,
    val laterAmount: String? = null,
    val hidden: Boolean = false,
) {
    /** «94 %» — в «Месяце», где слову «плана» тесно. */
    val percent: String? get() = planPercent?.removeSuffix(" плана")
}

/** Настроение Тюли (шаг 5.58): утро до первой, тренировка, скоро следующая, перерыв, сон, план выполнен. */
enum class WidgetMood { HELLO, TRAIN, SOON, REST, SLEEP, WIN }

/** Талисман: крупная фраза [title], строка [line] и плашка [pill]; вместо плашки — отсчёт «через 9:42» до [until]. */
data class WidgetMascot(val mood: WidgetMood, val title: String, val line: String, val pill: String?, val until: LocalDateTime? = null)

/** Ближайшая выплата: [date], сумма всех выплат этого дня [amount] в копейках. */
data class WidgetPayday(val date: LocalDate, val amount: Long)

/**
 * «Бонус» (шаг 5.58): «ещё 14 ПТ» и «до ступени 3», на последней — «Ступень 3» и «максимум»; [part] — сколько до
 * следующей пройдено, в тысячных. Тюля стоит на ступени [tier], золотая — следующая, на последней ([top]) — он сам на ней.
 */
data class WidgetBonus(val part: Int, val big: String, val small: String, val tier: Int, val top: Boolean)

/**
 * Тренировка в виджете: то же, что на часах, плюс ключ цвета [color] — полоска слева, как в расписании «Главной».
 */
data class WidgetSlot(val slot: WatchSlot, val color: String)

/**
 * Что приложение кладёт для виджетов (шаг 5.9): расписание на несколько дней — виджет сам переключает «Сейчас» и
 * «Следующую» по времени; деньги дня [date]; счётчик дел [todo]. Зарплата не настроена — [money] `null`.
 */
data class WidgetDay(
    val date: LocalDate,
    val slots: List<WidgetSlot>,
    val money: WidgetMoney?,
    val todo: Int = 0,
)

/** Строка расписания: «12:00 ▍ Морозов Д. · ПТ · ББ». */
data class WidgetRow(val id: String, val time: String, val name: String, val typePlace: String, val color: String)

/** Состояние «Ближайшей» в виджете. */
enum class WidgetPhase { NOW, NEXT, DONE, EMPTY }

/** Тренировка сегодня на ленте большого виджета и на дуге «Дня»: минуты от полуночи. */
data class WidgetMark(val id: String, val from: Int, val to: Int, val color: String, val done: Boolean, val running: Boolean)

/** День лентой (шаг 5.58): с [from] до [to] минут от полуночи — 07–21, шире, если тренировки раньше или позже. */
data class WidgetStrip(val from: Int, val to: Int, val now: Int, val marks: List<WidgetMark>)

/**
 * Главное о ближайшей (шаг 5.58) — для «Сейчас» и карточки большого виджета: подпись [note], под ней отсчёт до [until]
 * или готовое время [big]; [sub] — «ПТ · ББ · до 11:50»; [bottom] — нижняя строка «Сейчас»: «в 12:00 Морозов Д.».
 */
data class WidgetClock(val note: String, val big: String?, val until: LocalDateTime?, val sub: String?, val bottom: String?)

/** «Дорожка»: подпись, имя, время в плашке, «ПТ · ББ»; [progress] — где Тюля на дорожке, в тысячных. */
data class WidgetLane(val label: String, val name: String, val pill: String?, val sub: String?, val progress: Int)

/** «День»: «Сегодня» и «+6 900 ₽», внизу «3 из 12»; денег нет — вместо суммы «12 тренировок». */
data class WidgetToday(val label: String, val big: String, val bottom: String?)

/**
 * Что показывают виджеты в минуту [WidgetRules.view]. [progress] — сколько прошло у идущей, в тысячных; [next] — следующие
 * сегодня, а когда сегодня всё — завтрашние после первой: сколько влезает, и [more] — «ещё 7 · последняя в 20:00»,
 * а когда сегодня больше никого — «последняя сегодня». [noMoney] — слова вместо денег: зарплата не настроена или
 * начался новый месяц, а приложение его ещё не посчитало.
 */
data class WidgetView(
    val phase: WidgetPhase,
    val label: String,
    val id: String?,
    val name: String?,
    val typePlace: String?,
    val color: String?,
    val start: LocalDateTime?,
    val end: LocalDateTime?,
    val whenText: String?,
    val progress: Int?,
    val next: List<WidgetRow>,
    val more: String?,
    val money: WidgetMoney?,
    val noMoney: String?,
    val todo: Int?,
    val clock: WidgetClock,
    val lane: WidgetLane,
    val today: WidgetToday,
    val strip: WidgetStrip?,
    val mascot: WidgetMascot,
)

/** Правила виджетов (шаги 5.9 и 5.58). Выбор «Ближайшей» — тем же правилом, что на «Главной» (ТЗ 5.2). */
object WidgetRules {
    private const val DOT = " · "

    /** Сколько следующих тренировок у большого виджета наименьшей высоты; выше — больше (шаг 5.9а). */
    const val NEXT_ROWS: Int = 2

    /** Больше строк большой виджет не показывает: остальное — в «ещё N · последняя в …». */
    const val MAX_ROWS: Int = 8

    /** Пока тренировка идёт, полоска хода и Тюля на дорожке сдвигаются так часто — минутами. */
    const val RUNNING_REFRESH_MIN: Int = 5

    /** В перерыве сдвигаются черта «сейчас» на ленте и солнце «Дня» — реже: спешить некуда. */
    const val BREAK_REFRESH_MIN: Int = 15

    /** До первой, после последней и в выходной — раз в час: солнце «Дня» идёт, утро сменяется днём, день — вечером. */
    const val FREE_REFRESH_MIN: Int = 60

    /** За столько минут до начала — «Скоро!» и отсчёт. */
    const val SOON_MIN: Int = 15

    /** Ночь для Тюли: до пяти утра и с девяти вечера; днём в выходной он в тёмных очках, ночью спит. */
    private const val MORNING = 5
    private const val EVENING = 21

    /** Солнце «Дня» село: в половине девятого вечера небо становится ночным. */
    private val SUNSET = LocalTime(20, 30)

    /** Первая так скоро, что спать уже поздно, — минутами. */
    private const val WAKE_BEFORE_MIN = 120

    /** Лента дня — с 07 до 21, как рабочий день клуба. */
    private const val STRIP_FROM = 7 * 60
    private const val STRIP_TO = 21 * 60
    private const val DAY_MIN = 24 * 60

    /**
     * Деньги для виджета из месяца «Главной» (зарплата настроена, месяц текущий — проверяет приложение). [hidden] —
     * суммы скрыты глазом «Главной» (шаг 5.52): вместо них точки, проценты, ступень и рисунки остаются.
     */
    fun money(view: SalaryMonth, today: LocalDate, payouts: List<Payout> = emptyList(), hidden: Boolean = false): WidgetMoney {
        val earned = view.today ?: 0
        val ahead = view.todayAhead ?: 0
        val plan = view.plan?.takeIf { it > 0 }
        val chart = view.chart
        val payday = payday(payouts, today)
        val later = payday?.let { payday(payouts, it.date.plus(1, DateTimeUnit.DAY)) }
        val money = WidgetMoney(
            monthName = DateFormat.month(today).replaceFirstChar { it.uppercaseChar() },
            month = MoneyFormat.rub(view.pay.earned),
            // Шаг 5.10в: сумма к концу — без снятых типов, как «будет» на «Главной»; план — по полному прогнозу.
            monthEnd = if (view.shown.forecast > view.pay.earned) TO_END + MoneyFormat.approxRub(view.shown.forecast) else null,
            todayGain = when {
                earned != 0L -> MoneyFormat.signedRub(earned) + " сегодня"
                ahead > 0 -> "сегодня " + MoneyFormat.approxRub(ahead)
                else -> null
            },
            dayLabel = if (earned == 0L && ahead > 0) TODAY_WILL else TODAY,
            daySum = if (earned == 0L && ahead > 0) MoneyFormat.approxRub(ahead) else MoneyFormat.signedRub(earned),
            done = plan?.let { permille(view.pay.earned, it) },
            planPercent = view.percent?.let { "$it$NBSP% плана" },
            planDone = plan != null && view.pay.earned >= plan,
            planToday = plan != null && reachedOn(today.day, chart.earned, plan),
            curve = chart.earned.map { permille(it, chart.top) },
            ahead = chart.forecast.map { permille(it, chart.top) },
            planLevel = plan?.let { permille(it, chart.top) },
            heat = heat(daily(view, today)),
            tier = view.tiers?.tier ?: 1,
            ptCount = view.pay.ptCount,
            tierNext = view.tiers?.nextFrom,
            tierToNext = view.tiers?.toNext,
            hasTiers = view.tiers != null,
            paydayDate = payday?.date,
            paydayAmount = payday?.let { MoneyFormat.approxRub(it.amount) },
            laterDate = later?.date,
            laterAmount = later?.let { MoneyFormat.approxRub(it.amount) },
        )
        if (!hidden) return money
        return money.hideSums().copy(
            monthEnd = view.forecastPercent?.takeIf { money.monthEnd != null }?.let { "$TO_END≈$NBSP$it$NBSP%" },
        )
    }

    /** Суммы — точками: телефон с виджетами лежит на бортике, их видят все. */
    internal fun WidgetMoney.hideSums(): WidgetMoney = copy(
        month = HomeFormat.HIDDEN_SUM, monthEnd = null, todayGain = null, dayLabel = TODAY, daySum = HomeFormat.HIDDEN_SUM,
        paydayAmount = null, laterAmount = null, hidden = true,
    )

    /**
     * Деньги на день [today]: свои — как есть; вчерашние в том же месяце — без сегодняшней части. На iPhone приложение
     * считает только на экране, и утром до первого запуска месяц в виджете всё равно верный. Другой месяц — `null`.
     */
    private fun WidgetMoney.on(date: LocalDate, today: LocalDate): WidgetMoney? = when {
        date == today -> this
        date < today && date.year == today.year && date.month == today.month ->
            copy(todayGain = null, dayLabel = TODAY, daySum = null, planToday = false).let { m ->
                if (m.paydayDate == null || m.paydayDate >= today) m else m.copy(paydayDate = m.laterDate, paydayAmount = m.laterAmount, laterDate = null, laterAmount = null)
            }
        else -> null
    }

    private fun daily(view: SalaryMonth, today: LocalDate): List<Long> {
        val out = LongArray(today.day)
        view.days.forEach { if (it.date.year == today.year && it.date.month == today.month && it.date.day <= today.day) out[it.date.day - 1] += it.amount }
        return out.toList()
    }

    /**
     * Сила цвета дня в «Месяце»: 0 — ничего не заработано, 4 — лучшие дни. Мера — девять десятых дней: разовая премия
     * не делает остальные дни бледными; обычные дни различаются, даже когда меньше половины лучшего нет.
     */
    internal fun heat(days: List<Long>): List<Int> {
        val paid = days.filter { it > 0 }.sorted()
        if (paid.isEmpty()) return days.map { 0 }
        val high = paid[(paid.size - 1) * 9 / 10]
        val low = minOf(paid.first(), high / 2)
        return days.map { d ->
            when {
                d <= 0 -> 0
                d >= high || high == low -> 4
                else -> (1 + (3 * (d - low) + (high - low) / 2) / (high - low)).toInt().coerceIn(1, 4)
            }
        }
    }

    /** План перейдён именно в день [day]: накануне ещё не хватало. */
    private fun reachedOn(day: Int, earned: List<Long>, plan: Long): Boolean =
        day in 1..earned.lastIndex && earned[day] >= plan && earned[day - 1] < plan

    /**
     * Ближайшая выплата для «До получки» (шаг 5.9б): из выплат прошлого и текущего месяца — первая с сегодняшнего дня,
     * сумма всех выплат этого дня (остаток на карту и наличные 10-го — вместе).
     */
    fun payday(payouts: List<Payout>, today: LocalDate): WidgetPayday? {
        val paid = payouts.filter { it.amount > 0 }
        val next = paid.filter { it.date >= today }.minByOrNull { it.date } ?: return null
        return WidgetPayday(next.date, paid.filter { it.date == next.date }.sumOf { it.amount })
    }

    /** «До получки»: крупное число дней и подпись — «2» «дня»; в день выплаты — пусто и «сегодня!». */
    fun paydayDays(date: LocalDate, today: LocalDate): Pair<String, String> {
        val days = today.daysUntil(date)
        return if (days <= 0) "" to "сегодня!" else RuText.digits(days.toLong()) to RuText.plural(days.toLong(), "день", "дня", "дней")
    }

    /** Под числом дней: «10.11 · ≈ 103 980 ₽»; суммы скрыты — только дата. */
    fun paydayLine(m: WidgetMoney): String? {
        val date = m.paydayDate ?: return null
        return listOfNotNull(DateFormat.dayMonth(date), m.paydayAmount).joinToString(DOT)
    }

    /** «Бонус»: «ещё 63 ПТ» «до бонуса», со второй ступени — «до ступени 3»; ступеней нет — `null`. */
    fun bonus(m: WidgetMoney): WidgetBonus? {
        if (!m.hasTiers) return null
        val next = m.tierNext
        val left = m.tierToNext
        if (next == null || left == null) return WidgetBonus(1000, "Ступень " + m.tier, "максимум", m.tier, top = true)
        val part = (m.ptCount.coerceAtLeast(0) * 1000 / next.coerceAtLeast(1)).coerceIn(0, 1000)
        val small = if (m.tier <= 1) "до бонуса" else "до ступени " + (m.tier + 1)
        return WidgetBonus(part, "ещё " + RuText.digits(left.toLong()) + NBSP + "ПТ", small, m.tier, top = false)
    }

    private fun permille(part: Long, whole: Long): Int = ((part * 1000) / whole).coerceIn(0, 1000).toInt()

    /** Что показать в минуту [now]; следующих — до [rows]. Дела — только за свой день: вчерашние не показываются. */
    fun view(day: WidgetDay, now: LocalDateTime, rows: Int = NEXT_ROWS): WidgetView {
        val today = now.date
        val money = day.money?.on(day.date, today)
        val todo = day.todo.takeIf { day.date == today && it > 0 }
        val slots = day.slots.filter { it.slot.start.date == today }
        val total = slots.size
        val done = slots.count { finished(it.slot, now) }
        val nearest = nearest(day.slots, now)
        val s = nearest?.slot
        val phase = when {
            s == null -> WidgetPhase.EMPTY
            s.start.date != today -> WidgetPhase.DONE
            now >= s.start -> WidgetPhase.NOW
            else -> WidgetPhase.NEXT
        }
        val later = if (nearest == null) emptyList() else later(day.slots, nearest, now)
        val fit = rows.coerceIn(0, MAX_ROWS)
        val rest = later.drop(fit)
        return WidgetView(
            phase = phase,
            label = when (phase) {
                WidgetPhase.NOW -> HomeFormat.NOW
                WidgetPhase.NEXT -> NEXT
                else -> if (total > 0) TODAY_DONE else DAY_OFF
            },
            id = s?.id, name = s?.let { name(it) }, typePlace = s?.let { typePlace(it) }, color = nearest?.color,
            start = s?.start, end = s?.end,
            whenText = when (phase) {
                WidgetPhase.NOW -> until(s!!.end)
                WidgetPhase.EMPTY -> null
                else -> at(s!!.start)
            },
            progress = if (phase == WidgetPhase.NOW) progress(s!!, now) else null,
            next = later.take(fit).map { row(it) },
            more = when {
                rest.isNotEmpty() -> "ещё " + RuText.digits(rest.size.toLong()) + DOT + "последняя " + at(rest.last().slot.start)
                later.isEmpty() && (phase == WidgetPhase.NOW || phase == WidgetPhase.NEXT) -> LAST
                else -> null
            },
            money = money,
            noMoney = if (money != null) null else if (day.money == null) SALARY_NOT_SET else NO_DATA,
            todo = todo,
            clock = clock(phase, s, later, total, now),
            lane = lane(phase, s, now),
            today = today(money, total, done),
            strip = strip(slots, now),
            mascot = mascot(phase, s, later.size, total, done, money, now),
        )
    }

    private fun finished(s: WatchSlot, now: LocalDateTime) = s.marked || s.end <= now

    private fun soon(s: WatchSlot, now: LocalDateTime) = now < s.start && ClubTime.minutesBetween(now, s.start) <= SOON_MIN

    /** «Сейчас» и карточка большого: идёт — отсчёт до конца, скоро — до начала, иначе — время. */
    private fun clock(phase: WidgetPhase, s: WatchSlot?, later: List<WidgetSlot>, total: Int, now: LocalDateTime): WidgetClock {
        if (s == null) return WidgetClock(if (total > 0) TODAY_DONE else DAY_OFF, null, null, NOTHING_AHEAD, null)
        val type = typePlace(s)
        return when {
            phase == WidgetPhase.NOW -> WidgetClock(
                "осталось", null, s.end, type + DOT + until(s.end),
                later.firstOrNull()?.let { at(it.slot.start) + " " + name(it.slot) } ?: LAST,
            )
            phase == WidgetPhase.NEXT && soon(s, now) -> WidgetClock("до начала", null, s.start, type + DOT + at(s.start), at(s.start))
            phase == WidgetPhase.NEXT -> WidgetClock("следующая", DateFormat.time(s.start.time), null, type, "сегодня " + RuText.digits(total.toLong()))
            else -> WidgetClock(firstLabel(s.start.date, now.date), DateFormat.time(s.start.time), null, type, dayCount(s, later.size + 1, now.date))
        }
    }

    /** Экран блокировки iPhone, рядом с подписью: «до 11:50», «в 12:00», а когда сегодня всё — «вт 29.12 08:00». */
    fun lockTime(view: WidgetView): String? =
        if (view.phase == WidgetPhase.DONE) view.start?.let { DateFormat.short(it.date) + NBSP + DateFormat.time(it.time) } else view.whenText

    /** Экран блокировки iPhone, под именем: «сегодня 12», а когда сегодня всё — «завтра 11». */
    fun lockCount(view: WidgetView): String? = when (view.phase) {
        WidgetPhase.NOW, WidgetPhase.NEXT -> view.strip?.let { "сегодня " + RuText.digits(it.marks.size.toLong()) }
        WidgetPhase.DONE -> view.clock.bottom
        WidgetPhase.EMPTY -> null
    }

    /** «Дорожка»: идущая — Тюля по ходу тренировки, следующая — на старте, сегодня всё — у бортика на финише. */
    private fun lane(phase: WidgetPhase, s: WatchSlot?, now: LocalDateTime): WidgetLane {
        if (s == null) return WidgetLane("ТРЕНИРОВОК НЕТ", "Впереди свободно", null, null, 1000)
        return WidgetLane(
            label = when (phase) {
                WidgetPhase.NOW -> "СЕЙЧАС"
                WidgetPhase.NEXT -> "СЛЕДУЮЩАЯ"
                else -> firstLabel(s.start.date, now.date).uppercase()
            },
            name = name(s),
            pill = if (phase == WidgetPhase.NOW) until(s.end) else at(s.start),
            sub = typePlace(s),
            progress = when (phase) {
                WidgetPhase.NOW -> progress(s, now)
                WidgetPhase.NEXT -> 0
                else -> 1000
            },
        )
    }

    private fun today(money: WidgetMoney?, total: Int, done: Int): WidgetToday {
        val sum = money?.daySum
        val count = RuText.digits(total.toLong())
        return WidgetToday(
            label = if (sum == null) TODAY else money.dayLabel,
            big = sum ?: if (total > 0) RuText.count(total, "тренировка", "тренировки", "тренировок") else DAY_OFF,
            bottom = when {
                total == 0 -> if (sum == null) null else NO_TRAININGS
                done == 0 -> if (sum == null) null else "впереди $count"
                done == total -> "$count из $count · всё!"
                else -> RuText.digits(done.toLong()) + " из " + count
            },
        )
    }

    /** Лента дня: сегодня тренировок нет — `null`. */
    private fun strip(slots: List<WidgetSlot>, now: LocalDateTime): WidgetStrip? {
        if (slots.isEmpty()) return null
        val marks = slots.map { w ->
            val from = w.slot.start.time.hour * 60 + w.slot.start.time.minute
            WidgetMark(w.slot.id, from, minOf(from + w.slot.durationMin.coerceAtLeast(1), DAY_MIN), w.color, finished(w.slot, now), !w.slot.marked && w.slot.start <= now && now < w.slot.end)
        }
        // Края — целыми часами: под лентой стоят подписи «07» и «21».
        val from = minOf(STRIP_FROM, marks.minOf { it.from } / 60 * 60)
        val to = maxOf(STRIP_TO, (marks.maxOf { it.to } + 59) / 60 * 60)
        return WidgetStrip(from, to, now.time.hour * 60 + now.time.minute, marks)
    }

    /**
     * Когда перерисовать виджет: начало и конец тренировок, «Скоро!» за [SOON_MIN] минут, полночь, утро и вечер Тюли; пока
     * тренировка идёт — раз в [running] минут, в перерыве — раз в [BREAK_REFRESH_MIN], в свободные часы — раз в
     * [FREE_REFRESH_MIN]. Деньги после конца тренировки пересчитывает приложение.
     */
    fun nextUpdate(day: WidgetDay, now: LocalDateTime, running: Int = RUNNING_REFRESH_MIN): LocalDateTime {
        val midnight = LocalDateTime(now.date.plus(1, DateTimeUnit.DAY), LocalTime(0, 0))
        return (edges(day, now.date).filter { it > now } + listOfNotNull(tick(day, now, running), midnight)).min()
    }

    private fun edges(day: WidgetDay, date: LocalDate): List<LocalDateTime> =
        day.slots.flatMap { listOf(ClubTime.plusMinutes(it.slot.start, -SOON_MIN), it.slot.start, it.slot.end) } +
            listOf(LocalDateTime(date, LocalTime(MORNING, 0)), LocalDateTime(date, SUNSET), LocalDateTime(date, LocalTime(EVENING, 0)))

    /** Следующий сдвиг рисунков: на ровных минутах от полуночи — кадры iPhone и будильник Android совпадают. */
    private fun tick(day: WidgetDay, now: LocalDateTime, running: Int): LocalDateTime? {
        val slots = day.slots.map { it.slot }.filter { it.start.date == now.date }
        val step = when {
            slots.any { it.start <= now && now < it.end && !it.marked } -> running
            slots.any { it.start <= now } && slots.any { it.start > now } -> BREAK_REFRESH_MIN
            now.hour in MORNING until EVENING -> FREE_REFRESH_MIN
            else -> return null
        }
        return ClubTime.plusMinutes(ClubTime.toMinute(now), step - now.time.minute % step)
    }

    /** Тюля: идёт — «Плывём!», скоро — «Скоро!», до первой — «Поехали!», перерыв — «Окно», вечером — «Отдыхаем». */
    private fun mascot(phase: WidgetPhase, s: WatchSlot?, later: Int, total: Int, done: Int, money: WidgetMoney?, now: LocalDateTime): WidgetMascot {
        val win = money?.takeIf { it.planDone }?.let { m -> m.monthName.lowercase() + m.percent?.let { ": $it" }.orEmpty() }
        val night = now.time.hour < MORNING || now.time.hour >= EVENING
        val free = if (night) WidgetMood.SLEEP else WidgetMood.REST
        if (s == null) {
            return when {
                total == 0 -> WidgetMascot(free, DAY_OFF, NOTHING_AHEAD, null)
                win != null -> WidgetMascot(WidgetMood.WIN, PLAN_DONE, win, "можно выдохнуть")
                else -> WidgetMascot(WidgetMood.SLEEP, RESTING, NOTHING_AHEAD, null)
            }
        }
        val left = if (later == 0) LAST else "ещё " + RuText.digits(later.toLong()) + " сегодня"
        val first = firstLabel(s.start.date, now.date) + " " + at(s.start)
        return when {
            phase == WidgetPhase.DONE && total == 0 -> WidgetMascot(free, DAY_OFF, first, dayCount(s, later + 1, now.date))
            phase == WidgetPhase.DONE && win != null -> WidgetMascot(WidgetMood.WIN, PLAN_DONE, win, dayLabel(s.start.date, now.date) + " " + at(s.start))
            phase == WidgetPhase.DONE -> WidgetMascot(WidgetMood.SLEEP, RESTING, first, dayCount(s, later + 1, now.date))
            phase == WidgetPhase.NOW -> WidgetMascot(WidgetMood.TRAIN, "Плывём!", name(s) + DOT + until(s.end), left)
            soon(s, now) -> WidgetMascot(WidgetMood.SOON, "Скоро!", name(s) + " " + at(s.start), null, until = s.start)
            done == 0 && now.time.hour < MORNING && ClubTime.minutesBetween(now, s.start) > WAKE_BEFORE_MIN ->
                WidgetMascot(WidgetMood.SLEEP, RESTING, "первая " + at(s.start), "сегодня " + RuText.digits(total.toLong()))
            done == 0 -> WidgetMascot(WidgetMood.HELLO, "Поехали!", "первая " + at(s.start) + DOT + name(s), "сегодня " + RuText.digits(total.toLong()))
            win != null && money.planToday -> WidgetMascot(WidgetMood.WIN, PLAN_DONE, win, "дальше " + at(s.start))
            else -> WidgetMascot(WidgetMood.REST, "Окно", until(s.start) + DOT + name(s), left)
        }
    }

    /** iPhone: больше кадров не готовим. На три дня по четырнадцать тренировок хватает. */
    const val TIMELINE_MAX: Int = 400

    /**
     * Минуты, в которые iPhone сменит кадр виджета (шаг 5.10): сейчас и дальше — каждая следующая из [nextUpdate] на
     * три дня вперёд. На Android вместо этого — будильник: iPhone не будит приложение, кадры готовятся заранее. Завтра
     * и послезавтра идущая сдвигается реже: приложение до этого откроют, и кадры сегодняшнего дня станут частыми.
     */
    fun timeline(day: WidgetDay, now: LocalDateTime): List<LocalDateTime> {
        val until = LocalDateTime(now.date.plus(WIDGET_DAYS, DateTimeUnit.DAY), LocalTime(0, 0))
        val next = { t: LocalDateTime -> nextUpdate(day, t, if (t.date == now.date) RUNNING_REFRESH_MIN else BREAK_REFRESH_MIN) }
        return generateSequence(ClubTime.toMinute(now)) { t -> next(t).takeIf { it <= until } }.take(TIMELINE_MAX).toList()
    }

    private const val WIDGET_DAYS = 3

    const val PAYDAY = "До получки"

    /** В день выплаты: «Получка» и «сегодня!» ([paydayDays]). */
    const val PAYDAY_TODAY = "Получка"
    const val NO_PAYDAY = "Выплат впереди нет"
    const val NO_TIERS = "Ступеней нет"
    const val TODAY = "Сегодня"
    const val PLAN = "план"
    const val NO_PLAN = "план не задан"

    const val NEXT = "Следующая"
    const val TODAY_DONE = "Сегодня всё"

    /** На месте ленты дня, когда сегодня пусто. */
    const val NO_TODAY = "Сегодня тренировок нет"
    const val DAY_OFF = "Выходной"
    const val TODO = "Нужно сделать"
    const val NO_DATA = "Откройте Персоналку"
    const val SALARY_NOT_SET = HomeFormat.SALARY_NOT_SET

    /** Перед отсчётом у «Скоро!»: «через 9:42». */
    const val IN = "через"

    private const val TODAY_WILL = "Сегодня будет"
    private const val TO_END = "к концу "
    private const val NOTHING_AHEAD = "впереди тренировок нет"
    private const val NO_TRAININGS = "тренировок нет"
    private const val LAST = "последняя сегодня"
    private const val RESTING = "Отдыхаем"
    private const val PLAN_DONE = "План есть!"

    private fun at(t: LocalDateTime) = "в" + NBSP + DateFormat.time(t.time)

    private fun until(t: LocalDateTime) = "до" + NBSP + DateFormat.time(t.time)

    private fun firstLabel(date: LocalDate, today: LocalDate): String =
        if (date == today.plus(1, DateTimeUnit.DAY)) "завтра первая" else "следующая " + DateFormat.short(date)

    private fun dayLabel(date: LocalDate, today: LocalDate): String =
        if (date == today.plus(1, DateTimeUnit.DAY)) "завтра" else DateFormat.short(date)

    /** «завтра 11»; день не завтра — «3 тренировки»: дата уже стоит строкой выше. */
    private fun dayCount(s: WatchSlot, count: Int, today: LocalDate): String =
        if (s.start.date == today.plus(1, DateTimeUnit.DAY)) "завтра " + RuText.digits(count.toLong()) else RuText.count(count, "тренировка", "тренировки", "тренировок")

    private fun name(s: WatchSlot): String = s.name ?: s.typeShort

    private fun typePlace(s: WatchSlot): String = listOf(s.typeShort, s.placeShort).filter { it.isNotEmpty() }.joinToString(DOT)

    private fun row(w: WidgetSlot) = WidgetRow(w.slot.id, DateFormat.time(w.slot.start.time), name(w.slot), typePlace(w.slot), w.color)

    private fun progress(s: WatchSlot, now: LocalDateTime): Int {
        val total = s.durationMin.coerceAtLeast(1)
        val gone = ClubTime.minutesBetween(s.start, now).coerceIn(0L, total.toLong()).toInt()
        return gone * 1000 / total
    }

    private fun nearest(slots: List<WidgetSlot>, now: LocalDateTime): WidgetSlot? {
        val id = HomeRules.nearest(slots.map { it.home() }, now)?.id ?: return null
        return slots.first { it.slot.id == id }
    }

    /** Неотмеченные после ближайшей: сегодня — до конца дня, а когда сегодня всё — в день первой следующей. */
    private fun later(slots: List<WidgetSlot>, nearest: WidgetSlot, now: LocalDateTime): List<WidgetSlot> {
        val date = maxOf(now.date, nearest.slot.start.date)
        val ids = HomeRules.laterToday(slots.map { it.home() }, nearest.home(), date).map { it.id }.toSet()
        return slots.filter { it.slot.id in ids && !it.slot.marked }.sortedWith(compareBy({ it.slot.start }, { it.slot.id }))
    }

    private fun WidgetSlot.home() = HomeSlot(slot.id, slot.start, slot.durationMin, slot.group, cancelled = false, marked = slot.marked)
}

/**
 * Передача [WidgetDay] от приложения виджетам (шаг 5.9): простой текст, как у часов. Первая строка — версия, день и
 * дела; вторая — деньги (пустая — зарплата не настроена); дальше — тренировка на строку. Запись прежней сборки
 * ([PREVIOUS]) читается: сразу после обновления виджеты рисуются из неё, без графика и календаря. Чужая версия — `null`.
 */
object WidgetCodec {
    private const val VERSION = "g3"
    private const val PREVIOUS = "g2"
    private const val TAB = '\t'

    fun encode(day: WidgetDay): String = buildString {
        append(listOf(VERSION, day.date.toString(), day.todo.toString()).joinToString(TAB.toString()))
        append('\n')
        day.money?.let { m ->
            append(
                listOf(
                    m.monthName, m.month, m.monthEnd, m.todayGain, m.dayLabel, m.daySum, m.done, m.planPercent, flag(m.planDone),
                    flag(m.planToday), numbers(m.curve), numbers(m.ahead), m.planLevel, numbers(m.heat), m.tier, m.ptCount, m.tierNext,
                    m.tierToNext, flag(m.hasTiers), m.paydayDate, m.paydayAmount, flag(m.hidden), m.laterDate, m.laterAmount,
                ).joinToString(TAB.toString()) { it?.toString()?.let(::clean).orEmpty() },
            )
        }
        day.slots.forEach { w ->
            val s = w.slot
            append('\n')
            append(
                listOf(
                    s.id, s.start.toString(), s.durationMin.toString(), clean(s.typeShort), clean(s.placeShort),
                    s.name?.let(::clean).orEmpty(), flag(s.group), flag(s.marked), clean(w.color),
                ).joinToString(TAB.toString()),
            )
        }
    }

    fun decode(text: String): WidgetDay? = runCatching {
        val lines = text.split('\n')
        val head = lines[0].split(TAB)
        if (head[0] != VERSION && head[0] != PREVIOUS) return null
        WidgetDay(
            date = LocalDate.parse(head[1]),
            todo = head[2].toInt(),
            money = lines[1].takeIf { it.isNotEmpty() }?.split(TAB)?.let { if (head[0] == VERSION) money(it) else previous(it) },
            slots = lines.drop(2).filter { it.isNotEmpty() }.map { line ->
                val f = line.split(TAB)
                WidgetSlot(
                    WatchSlot(
                        id = f[0],
                        start = LocalDateTime.parse(f[1]),
                        durationMin = f[2].toInt(),
                        typeShort = f[3],
                        placeShort = f[4],
                        name = f[5].ifEmpty { null },
                        group = f[6] == "1",
                        marked = f[7] == "1",
                    ),
                    color = f[8],
                )
            },
        )
    }.getOrNull()

    private fun money(f: List<String>) = WidgetMoney(
        monthName = f[0], month = f[1], monthEnd = f[2].ifEmpty { null }, todayGain = f[3].ifEmpty { null },
        dayLabel = f[4], daySum = f[5].ifEmpty { null }, done = f[6].toIntOrNull(), planPercent = f[7].ifEmpty { null },
        planDone = f[8] == "1", planToday = f[9] == "1", curve = numbers(f[10]), ahead = numbers(f[11]),
        planLevel = f[12].toIntOrNull(), heat = numbers(f[13]), tier = f[14].toInt(), ptCount = f[15].toInt(),
        tierNext = f[16].toIntOrNull(), tierToNext = f[17].toIntOrNull(), hasTiers = f[18] == "1",
        paydayDate = f[19].ifEmpty { null }?.let(LocalDate::parse), paydayAmount = f[20].ifEmpty { null }, hidden = f[21] == "1",
        laterDate = f[22].ifEmpty { null }?.let(LocalDate::parse), laterAmount = f[23].ifEmpty { null },
    )

    /** Деньги прежней сборки (0.1.647–0.1.900); последнее поле, «суммы скрыты», — с шага 5.52. */
    private fun previous(f: List<String>) = WidgetMoney(
        monthName = f[1], month = f[8], daySum = f[18].ifEmpty { null }, done = f[12].toIntOrNull(),
        planPercent = f[19].ifEmpty { null }, planDone = f[21] == "1", tier = f[3].toInt(), ptCount = f[22].toInt(),
        tierNext = f[23].toIntOrNull(), tierToNext = f[24].toIntOrNull(), hasTiers = f[25] == "1",
        paydayDate = f[26].ifEmpty { null }?.let(LocalDate::parse), paydayAmount = f[27].ifEmpty { null },
        hidden = f.getOrNull(29) == "1",
    )

    private fun numbers(list: List<Int>): String = list.joinToString(",")

    private fun numbers(text: String): List<Int> = if (text.isEmpty()) emptyList() else text.split(',').map { it.toInt() }

    private fun clean(s: String) = s.replace(TAB, ' ').replace('\n', ' ').replace('\r', ' ')

    private fun flag(b: Boolean) = if (b) "1" else "0"
}
