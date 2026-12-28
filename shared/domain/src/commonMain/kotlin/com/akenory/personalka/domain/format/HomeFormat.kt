package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.RuText.NBSP
import com.akenory.personalka.domain.home.BackupTodo
import com.akenory.personalka.domain.money.AdvanceState
import com.akenory.personalka.domain.money.CancelShare
import com.akenory.personalka.domain.money.PlanPace
import com.akenory.personalka.domain.money.TierProgress
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus

/** Строки «Главной» (ТЗ 5.2, шаг 1.16). */
object HomeFormat {
    private const val DOT = " · "

    // --- «Ближайшая» ---

    const val NEAREST = "Ближайшая"

    /** Идущая сейчас — «Сейчас · 16:00–16:50» (шаг 3.9ф). */
    const val NOW = "Сейчас"

    /** «Ближайшая · 16:00–16:50»; уже идёт — «Сейчас · 16:00–16:50». */
    fun nearest(start: LocalDateTime, end: LocalDateTime, now: LocalDateTime): String =
        (if (now >= start) NOW else NEAREST) + DOT + DateFormat.timeRange(start, end)

    /** Справа в шапке: «через 12 мин», «через 1 ч 20 мин»; идущая — «до конца 35 мин», как в карточке (5.4). */
    fun startsIn(now: LocalDateTime, start: LocalDateTime, end: LocalDateTime): String = when {
        now < start -> "через " + DurationFormat.short(ClubTime.minutesBetween(now, start).coerceAtLeast(1))
        now < end -> "до конца " + DurationFormat.short(ClubTime.minutesBetween(now, end).coerceAtLeast(1))
        else -> ONGOING
    }

    const val ONGOING = "идёт"

    /**
     * Строка под именем у группы: к «Мини-группа · ДБ» добавляется «ждём 2 из 3» — кого ждут из записанных; все —
     * «ждём 3». Никого не ждут (все отменены) — без добавки.
     */
    fun waiting(expected: Int, total: Int): String? = when {
        expected <= 0 -> null
        expected == total -> "ждём ${RuText.digits(expected.toLong())}"
        else -> "ждём ${RuText.digits(expected.toLong())} из ${RuText.digits(total.toLong())}"
    }

    /** «Ещё сегодня: 3, последняя в 19:00»; одна — «Ещё сегодня: 1, в 19:00». */
    /** Подпись над списком оставшихся тренировок дня на «Главной» (шаг 5.12г): «Дальше сегодня · 4». */
    fun laterTitle(count: Int): String = "Дальше сегодня$DOT${RuText.digits(count.toLong())}"

    fun laterToday(count: Int, last: LocalDateTime): String =
        "Ещё сегодня: ${RuText.digits(count.toLong())}, " + (if (count == 1) "" else "последняя ") + "в$NBSP" + DateFormat.time(last.time)

    /**
     * Сегодня больше ничего нет: «Сегодня всё. Завтра первая в 07:00»; следующая не завтра — «Сегодня всё. Следующая —
     * пт 24.10 в 07:00»; впереди ничего — «Сегодня всё. Впереди тренировок нет».
     */
    fun todayDone(next: LocalDateTime?, today: LocalDate): String = "Сегодня всё. " + when {
        next == null -> "Впереди тренировок нет"
        next.date == today.plus(1, DateTimeUnit.DAY) -> "Завтра первая в$NBSP" + DateFormat.time(next.time)
        else -> "Следующая — " + DateFormat.short(next.date) + " в$NBSP" + DateFormat.time(next.time)
    }

    /** Строка следующей тренировки под «Сегодня всё»: «ср 21.10 · Ковалёва Н. · ПТ · ББ». */
    fun nextLine(start: LocalDateTime, title: String, typeShort: String, placeShort: String): String =
        DateFormat.short(start.date) + DOT + title + DOT + typeShort + DOT + placeShort

    // --- Расписание дня на разложенном ---

    /** «Показать прошедшие · 7». */
    fun showPast(count: Int): String = "Показать прошедшие" + DOT + RuText.digits(count.toLong())

    const val HIDE_PAST = "Скрыть прошедшие"

    /** «Завтра: 9 тренировок, первая в 07:00»; пусто — «Завтра тренировок нет». */
    fun tomorrow(count: Int, first: LocalDateTime?): String =
        if (count == 0 || first == null) {
            "Завтра тренировок нет"
        } else {
            "Завтра: ${CalendarFormat.trainings(count)}, первая в$NBSP" + DateFormat.time(first.time)
        }

    /** Строка под именем в расписании дня: «ПТ · ДБ», у ближайшей — «ПТ · ДБ · через 12 мин». */
    fun dayLine(typeShort: String, placeShort: String, startsIn: String? = null): String =
        typeShort + DOT + placeShort + if (startsIn != null) DOT + startsIn else ""

    /** Расписание дня пусто. */
    const val NO_TRAININGS_TODAY = "Сегодня тренировок нет"

    // --- «Нужно сделать» ---

    const val TODO = "Нужно сделать"

    /** «Группа без отметки», несколько — «Группы без отметки». */
    fun unmarkedGroups(count: Int): String = if (count == 1) "Группа без отметки" else "Группы без отметки"

    /** Сколько групп видно в подписи; остальные — «и ещё N». */
    const val MAX_NAMES = 2

    /**
     * Подпись: одна — «18:00 · Вт, Чт 18:00 ДБ (10)» (не сегодня — «пн 19.10 18:00 · …»); несколько — время через
     * запятую: «пн 19.10 18:00, 18:00 и ещё 1».
     */
    fun unmarkedGroupsNote(groups: List<Pair<LocalDateTime, String>>, today: LocalDate): String {
        fun at(start: LocalDateTime) =
            if (start.date == today) DateFormat.time(start.time) else DateFormat.short(start.date) + " " + DateFormat.time(start.time)
        groups.singleOrNull()?.let { (start, title) -> return at(start) + DOT + title }
        val shown = groups.take(MAX_NAMES).joinToString(", ") { at(it.first) }
        val rest = groups.size - MAX_NAMES
        return if (rest > 0) "$shown и ещё ${RuText.digits(rest.toLong())}" else shown
    }

    /** Подпись пункта с именами: «Смирнова Анна, Орлов Пётр и ещё 3». */
    fun names(names: List<String>): String {
        val shown = names.take(MAX_NAMES).joinToString(", ")
        val rest = names.size - MAX_NAMES
        return if (rest > 0) "$shown и ещё ${RuText.digits(rest.toLong())}" else shown
    }

    const val NO_DIARY = "Без дневника"

    /**
     * Подпись «Без дневника»: «Ковалёв / Ковалёва 09:00 · Орлова К. 13:30», не сегодня — «Орлова К. пн 19.10»;
     * не влезли — «и ещё 3».
     */
    fun noDiaryNote(trainings: List<Pair<LocalDateTime, String>>, today: LocalDate): String {
        val shown = trainings.take(MAX_NAMES).joinToString(DOT) { (start, title) ->
            title + " " + if (start.date == today) DateFormat.time(start.time) else DateFormat.short(start.date)
        }
        val rest = trainings.size - MAX_NAMES
        return if (rest > 0) "$shown и ещё ${RuText.digits(rest.toLong())}" else shown
    }

    fun backup(todo: BackupTodo): String = when (todo) {
        BackupTodo.NO_FOLDER -> "Выберите папку для копии"
        BackupTodo.STALE -> "Нет копии больше 7 дней"
    }

    /** Подпись пункта про копию: «Пока данные только в этом телефоне»; давно нет копии — «последняя — 12.10.2026». */
    fun backupNote(todo: BackupTodo, last: LocalDateTime?): String = when {
        todo == BackupTodo.NO_FOLDER -> "Пока данные только в этом телефоне"
        last == null -> BackupFormat.NO_COPIES
        else -> "последняя — " + DateFormat.full(last.date)
    }

    /** Для TalkBack у счётчика дел рядом с заголовком: «Нужно сделать: 3». */
    fun todoCount(count: Int): String = "$TODO: $count"

    /** Пункт «Нужно сделать» с 25-го (4.11): фактическая сумма аванса ещё не введена. */
    const val ADVANCE = "Введите сумму аванса"

    /**
     * Подпись пункта: «аванс 25.10 · ожидается 13 546,50 ₽»; ожидаемой суммы в схеме нет или суммы скрыты ([hidden],
     * шаг 5.52) — «аванс 25.10».
     */
    fun advanceNote(advance: AdvanceState, hidden: Boolean = false): String =
        "аванс " + DateFormat.dayMonth(advance.date) +
            (advance.expected?.takeIf { !hidden }?.let { DOT + "ожидается " + MoneyFormat.rub(it) } ?: "")

    // --- «Скрыть суммы» (шаг 5.52): глаз у «Денег», один на «Главную», календарь, виджеты и часы ---

    /** Вместо любой суммы. */
    const val HIDDEN_SUM = "•••$NBSP₽"

    /** Вместо «будет ≈ …» под суммой месяца: почему точки. */
    const val SUMS_HIDDEN = "Суммы скрыты"

    /** То же коротко — под суммой в плитке и в виджетах. */
    const val HIDDEN = "скрыто"

    /** Глаз для экранного диктора. */
    const val HIDE_SUMS = "Скрыть суммы"
    const val SHOW_SUMS = "Показать суммы"

    // --- «Деньги» (шаг 3.9) ---

    const val MONEY = "Деньги"

    /** Заголовок карточки: «Деньги · октябрь». */
    fun moneyTitle(month: LocalDate): String = MONEY + DOT + DateFormat.month(month)

    /** Колонки «Денег» (5.2, просьба Дмитрия 26.10.2026): сегодня и месяц. */
    const val TODAY = "Сегодня"
    const val MONTH = "За месяц"

    /**
     * Под суммой колонки: сколько будет по расписанию — «будет ≈ 6 440 ₽»; всё уже проведено — «всё проведено»;
     * в расписании ничего (сумма и прогноз нули) — «тренировок нет».
     */
    fun willBe(earned: Long, forecast: Long): String = when {
        earned == 0L && forecast == 0L -> "тренировок нет"
        forecast == earned -> "всё проведено"
        else -> "будет " + MoneyFormat.approxRub(forecast)
    }

    /** ПТ колонки: «2 ПТ · будет 5»; всё проведено — «4 ПТ»; ПТ в расписании нет — «без ПТ». */
    fun ptLine(done: Int, total: Int): String = when {
        total <= 0 && done == 0 -> "без ПТ"
        total <= done -> RuText.digits(done.toLong()) + NBSP + "ПТ"
        else -> RuText.digits(done.toLong()) + NBSP + "ПТ" + DOT + "будет " + RuText.digits(total.toLong())
    }

    /** Значок ⓘ у «За месяц» (шаг 5.3щ, просьба Дмитрия 07.11.2026): чтение для экранного диктора. */
    const val FORECAST_INFO = "Как считается прогноз"

    /**
     * Пояснение к прогнозу месяца по нажатию на ⓘ (шаг 5.3щ): ПТ и сплиты — с обычной долей отмен [cancels]
     * за 8 недель (доли нет — по расписанию), дети в группах — в среднем по 4 последним занятиям; если ожидаемое
     * расходится с расписанием — «По расписанию, без отмен: 170 ПТ, ≈ 190 000 ₽».
     */
    fun forecastNote(cancels: CancelShare?, likelyPt: Int, scheduledPt: Int, likely: Long, scheduled: Long, hides: Boolean = false): String {
        val first = if (cancels != null) {
            "Прогноз — с обычными отменами: из запланированных ПТ и сплитов отменяется около " +
                WatchFormat.percent(cancels.percent) + " (по последним 8 неделям)."
        } else {
            "Прогноз ПТ и сплитов — по расписанию: прошедших пока мало, чтобы посчитать обычную долю отмен."
        }
        val groups = " Дети в группах — в среднем по 4 последним занятиям, а не весь состав."
        val schedule = if (likelyPt != scheduledPt || likely != scheduled) {
            " По расписанию, без отмен: " + RuText.digits(scheduledPt.toLong()) + NBSP + "ПТ, " + MoneyFormat.approxRub(scheduled) + "."
        } else {
            ""
        }
        // Шаг 5.10в: часть типов снята в «Настройки → Зарплата → Что считать в „будет“».
        val hidden = if (hides) " $FORECAST_HIDDEN_NOTE" else ""
        return first + groups + schedule + hidden
    }

    /** Хвост пояснения, когда часть типов не входит в «будет» (шаг 5.10в). */
    const val FORECAST_HIDDEN_NOTE = "Часть видов не входит в «будет»: они считаются, только когда проведены («Ещё → Оплата»)."


    /** Отменённые тренировки колонки «Денег»: «1 отмена», «3 отмены»; отмен нет — строки нет (10.7). */
    fun cancelledLine(n: Int): String? = if (n <= 0) null else RuText.count(n, "отмена", "отмены", "отмен")

    /**
     * Плашка ступени у заголовка «Денег» (5.2, шаг 3.9с): «Ступень 1 · до бонуса 61 ПТ» — сколько ПТ до 101-й по
     * проведённым; между первой и последней — «Ступень 2 · бонус»; последняя — «Ступень 5 · максимум» (шаг 5.50:
     * ступеней сколько угодно). Ступени выключены ([tiers] `null`) — плашки нет.
     */
    fun tierChip(tiers: TierProgress?): String? = when {
        tiers == null -> null
        tiers.tier <= 1 -> "Ступень 1" + DOT + "до бонуса " + RuText.digits((tiers.firstFrom - tiers.count).toLong()) + NBSP + "ПТ"
        tiers.top -> "Ступень " + tiers.tier + DOT + "максимум"
        else -> "Ступень " + tiers.tier + DOT + "бонус"
    }

    /**
     * Оценка месяца под полосой плана (5.2, шаг 3.9с): «Хорошо идёте: к концу месяца ≈ 105 %», отстаёт — «Поднажать:
     * до плана ещё 20 ПТ» (K из 4.12, [pts]); K не найден — «Поднажать: к концу месяца ≈ 84 %». Выполнен — «План
     * выполнен · к концу месяца ≈ 126 %» (шаг 5.43, просьба Дмитрия 29.11.2026: сделано сейчас [percent] уже стоит у
     * суммы, вторая такая же цифра не нужна); прогноз не больше сделанного — просто «План выполнен».
     */
    fun pace(pace: PlanPace, percent: Int, forecastPercent: Int, pts: Int?): String = when (pace) {
        PlanPace.DONE -> if (forecastPercent > percent) "План выполнен" + DOT + monthEnd(forecastPercent) else "План выполнен"
        PlanPace.ON_TRACK -> "Хорошо идёте: " + monthEnd(forecastPercent)
        PlanPace.BEHIND -> if (pts != null) "Поднажать: до плана ещё " + RuText.digits(pts.toLong()) + NBSP + "ПТ" else "Поднажать: " + monthEnd(forecastPercent)
    }

    /**
     * Строка дежурств в «Деньгах» (шаг 5.44, включается в «Профиль → Зарплата»): часы проведённых дежурств месяца к
     * оплате и заработок на них — «Дежурства: 14 ч · 7 000 ₽»; ставки нет или суммы скрыты ([hidden], шаг 5.52) —
     * только часы; дежурств ещё не было — «Дежурств пока не было».
     */
    fun dutyLine(minutes: Int, amount: Long, hidden: Boolean = false): String = when {
        minutes <= 0 && amount == 0L -> "Дежурств пока не было"
        amount == 0L || hidden -> "Дежурства: " + SalaryFormat.hours(minutes)
        else -> "Дежурства: " + SalaryFormat.hours(minutes) + DOT + MoneyFormat.rub(amount)
    }

    /** Прогноз выполнения плана: «к концу месяца ≈ 126 %». */
    private fun monthEnd(percent: Int): String = "к концу месяца ≈$NBSP$percent$NBSP%"

    // --- Плитки под «Деньгами» (шаг 5.11б, новое оформление) ---

    /** Плитка ПТ: «94» и « / 149» мельче, если по расписанию будет больше; подпись «ПТ за месяц». */
    fun ptTileSuffix(done: Int, total: Int): String? = if (total > done) " / " + RuText.digits(total.toLong()) else null
    const val PT_TILE = "ПТ за месяц"

    /** Третья строка плитки ПТ (просьба Дмитрия 19.11.2026): «сегодня 0 / 4», всё проведено — «сегодня 3», ПТ нет — «сегодня без ПТ». */
    fun ptTodayNote(done: Int, total: Int): String = "сегодня " + when {
        total <= 0 && done == 0 -> "без ПТ"
        total <= done -> RuText.digits(done.toLong())
        else -> RuText.digits(done.toLong()) + " / " + RuText.digits(total.toLong())
    }

    /** Третья строка плитки отмен: «сегодня 1», отмен сегодня нет — «сегодня 0». */
    fun cancelTodayNote(n: Int): String = "сегодня " + RuText.digits(n.coerceAtLeast(0).toLong())

    /** Сделано плана у суммы месяца (шаг 5.22 — факт, не прогноз): «90 %». */
    fun planBadge(percent: Int): String = "$percent$NBSP%"

    /** Плитка отмен: «21» и подпись «отмена за месяц» / «отмены за месяц» / «отмен за месяц». */
    fun cancelTile(n: Int): String = RuText.plural(n, "отмена", "отмены", "отмен") + " за месяц"

    /** Плитка дня: сумма за сегодня, подпись «заработано сегодня», третья строка — [willBe]. */
    const val TODAY_TILE = "заработано сегодня"

    /** Зарплата не настроена (5.18): вместо суммы — приглашение и кнопка. */
    const val SALARY_NOT_SET = "Зарплата ещё не настроена"
    const val SALARY_NOT_SET_NOTE = "Посчитаю заработок, бонус и выплаты по вашим тренировкам."
    const val SALARY_SETUP = "Настроить зарплату"
}
