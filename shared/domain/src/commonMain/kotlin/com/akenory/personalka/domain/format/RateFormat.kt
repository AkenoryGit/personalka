package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.format.RuText.NBSP
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.domain.money.TierRules
import kotlinx.datetime.LocalDate

/** Строки «Оплаты» в настройках (ТЗ 5.16, 3.3). */
object RateFormat {
    private const val DOT = " · "

    const val TITLE = "Оплата"
    const val RATES = "Ставки"
    const val TIERS = "Ступени"
    const val BONUS = "Бонус за количество ПТ"
    const val NO_RATE = "Нет ставки"
    const val ANY_PLACE = "Любое место"
    const val FROM = "Действуют с"
    const val FROM_NOTE = "Тренировки раньше этой даты считаются по прежним ставкам."
    const val FIRST_NOTE = "Первая ставка действует с 1 января — тогда и уже записанные тренировки получат её."
    const val ONLY = "Ставка"
    const val FROM_TIERS = "Общий бонус за количество ПТ"
    const val FROM_TIERS_NONE = "Общего бонуса сейчас нет — впишите свой."
    const val OWN_BONUS = "Своя надбавка к ставке, ₽"
    const val SPT_BONUS = "Доплата за покупку блока"
    const val LIKE_PT = "Надбавки как у ПТ"
    const val HISTORY = "Прежние ставки"
    const val T2_FROM = "Ступень 2 — с какой ПТ"
    const val T3_FROM = "Ступень 3 — с какой ПТ"


    /** Подпись поля надбавки ставки: порог ступени — «от 141»; порога нет — «Ступень 3». */
    fun bonusLabel(tier: Int, from: Int?): String = if (from != null) "от$NBSP$from" else "Ступень$NBSP$tier"
    const val AS_PT = "Считать как ПТ"
    const val AS_PT_NOTE = "Эти тренировки идут в счётчик ПТ месяца, по нему выбирается ступень."
    /** Подсказка пустого поля: «например, 101» — пример, а не значение (шаг 5.3а). */
    fun example(value: Int): String = "например, $value"

    const val TIERS_MONTH = "С месяца"
    const val TIERS_MONTH_NOTE = "Бонус меняется с 1-го числа: прошлые месяцы не пересчитываются."

    /** «Действуют с 01.11.2026» — подпись даты формы. */
    fun date(date: LocalDate): String = DateFormat.full(date)

    /** За что ставка: «за клиента», «за час»; за тренировку — ничего. */
    fun unit(unit: PayUnit): String = when (unit) {
        PayUnit.PER_SESSION -> ""
        PayUnit.PER_CLIENT -> " за${NBSP}клиента"
        PayUnit.PER_HOUR -> " за${NBSP}час"
    }

    /**
     * Суммы ставки (шаг 5.50): база и своя надбавка по ступеням — «920 +40 +80»; надбавка «как в ступенях» — только
     * база «1 080» (надбавка видна в строке ступеней); СПТ — «200 + 140 за блок».
     */
    fun amounts(a: RateAmounts): String {
        val own = a.bonuses.orEmpty().indices.map { TierRules.bonus(a.bonuses.orEmpty(), it + 2) }
        val tiers = (listOf(MoneyFormat.amount(a.t1)) + own.map { "+" + MoneyFormat.amount(it) }).joinToString(" ")
        return if (a.sptBonus != null) "$tiers + ${MoneyFormat.amount(a.sptBonus)} за блок" else tiers
    }

    /** Надбавка по ступеням: «+40 · +70 · +90 · +110»; пустое место — как ступень ниже. Надбавки нет — `null`. */
    fun bonuses(list: List<Long?>): String? {
        if (list.none { it != null }) return null
        return list.indices.joinToString(DOT) { "+" + MoneyFormat.amount(TierRules.bonus(list, it + 2)) }
    }

    /**
     * Строка типа в списке ставок: «ББ 920 / 960 / 1 000 · ДБ 830 · Зал —», у дежурства — «200 ₽ за час»;
     * ни одной ставки — «Нет ставки».
     */
    fun summary(cells: List<Pair<String?, RateAmounts?>>, unit: PayUnit): String {
        if (cells.all { it.second == null }) return NO_RATE
        if (cells.size == 1 && cells[0].first == null) return "${amounts(cells[0].second!!)}$NBSP₽${unit(unit)}"
        return cells.joinToString(DOT) { (place, a) -> "${place ?: ANY_PLACE}$NBSP${a?.let(::amounts) ?: "—"}" } + unit(unit)
    }

    /** Заголовок версии в «Прежних ставках»: «с 01.10.2026». */
    fun since(date: LocalDate): String = "с$NBSP${DateFormat.full(date)}"

    /**
     * Строка ступеней: «Бонус от 101 · 141 · 176 · 201 ПТ», выключены — «Без бонуса»; [from] — с какого числа
     * (шаг 5.50: ступеней сколько угодно).
     */
    fun tiers(draft: TierDraft, from: LocalDate?): String {
        val head = if (draft.enabled) "Бонус от ${draft.thresholds.joinToString(DOT)}${NBSP}ПТ" else "Без бонуса"
        return if (from != null) "$head$DOT${since(from)}" else head
    }

    /** Надбавка ступеней под их строкой: «надбавка +40 · +70 · +90 · +110»; выключены или надбавки нет — `null`. */
    fun tierBonuses(draft: TierDraft): String? = if (!draft.enabled) null else bonuses(draft.bonuses)?.let { "надбавка $it" }

    /** Строка раздела в «Настройках»: «Нет ставки у 3 типов» или ступени. */
    fun settingsRow(missing: Int, tiers: TierDraft): String =
        if (missing > 0) "Нет ставки у ${RuText.count(missing.toLong(), "вида", "видов", "видов")}" else tiers(tiers, null)

    /** Сообщение после «Сохранить»: «Ставки «ПТ» с 01.11.2026 сохранены». */
    fun saved(type: String, from: LocalDate): String = "Ставки «$type» ${since(from)} сохранены"

    /** Сообщение после ступеней: «Бонус за количество ПТ с 01.11.2026 сохранён». */
    fun tiersSaved(from: LocalDate): String = "Бонус за количество ПТ ${since(from)} сохранён"

    /** «Ноябрь 2026» — месяц формы ступеней. */
    fun month(from: LocalDate): String = DateFormat.monthYear(from)

    // «Изменения оплаты» (ТЗ 5.16, шаг 5.50): условия с даты, их перенос и удаление.
    const val NEW_CHANGE = "Новые условия с даты"
    const val TIERS_FIRST_ONLY = "Бонус за количество ПТ меняется только с 1-го числа месяца."
    const val TIERS_CHANGED = "меняется"
    const val SAME = "как раньше"
    const val DELETE_CHANGE = "Удалить изменение"
    const val DELETE_TEXT = "Снова будут действовать прежние ставки и бонус."
    const val DELETE = "Удалить"
    const val KEEP = "Не удалять"
    const val TIERS_NOT_FIRST = "Бонус меняется с 1-го числа: выберите 1-е число."

    /** Заголовок экрана изменения: «Условия с 01.02.2027». */
    fun changeTitle(date: LocalDate): String = "Условия ${since(date)}"

    /** Строка изменения в списке: «С 01.02.2027 · впереди»; уже действующее — без пометки. */
    fun changeRow(date: LocalDate, today: LocalDate): String =
        "С$NBSP${DateFormat.full(date)}" + if (date > today) "${DOT}впереди" else ""

    /** Состав изменения: «Ступени · ПТ · Сплит»; пока ничего — «Пока ничего не меняется». */
    fun changeParts(tiers: Boolean, types: List<String>): String =
        (listOfNotNull("Бонус".takeIf { tiers }) + types).joinToString(DOT).ifEmpty { "Пока ничего не меняется" }

    /** Подсказка у изменения, которое уже действует: «Уже действует: пересчитаются месяцы с января 2026». */
    fun started(date: LocalDate): String = "Уже действует: пересчитаются месяцы с ${DateFormat.monthGenitive(date)}$NBSP${date.year}"

    /** Строка бонуса в изменении: «меняется» или «как раньше». */
    fun changeTiers(changed: Boolean): String = if (changed) TIERS_CHANGED else SAME

    /** «Условия с 01.02.2027 сохранены». */
    fun changeSaved(date: LocalDate): String = "Условия ${since(date)} сохранены"

    /** «и ещё 4» — строки, которые не поместились. */
    fun more(count: Int): String = "и ещё $count"

    /** «Условия перенесены на 15.02.2027». */
    fun moved(to: LocalDate): String = "Условия перенесены на$NBSP${DateFormat.full(to)}"

    /** «Удалить условия с 01.02.2027?» */
    fun deleteTitle(date: LocalDate): String = "Удалить условия ${since(date)}?"

    /** «Останутся без ставки: ПТ · ББ, Сплит · ДБ» — тренировки этих типов и мест с этой даты будут «нет ставки». */
    fun orphans(names: List<String>): String = "Останутся без ставки: ${names.joinToString(", ")}"

    /** «Условия с 01.02.2027 удалены». */
    fun deleted(date: LocalDate): String = "Условия ${since(date)} удалены"

    /** Перенос не удался: на новой дате у типа и места уже своя ставка. */
    fun busy(to: LocalDate, what: String): String =
        "С$NBSP${DateFormat.full(to)} у «$what» уже есть ставка — поправьте её в том изменении"

    /** Перенос не удался: на новый месяц уже есть ступени. */
    fun tiersBusy(to: LocalDate): String = "${since(to).replaceFirstChar { it.uppercaseChar() }} уже есть свой бонус — поправьте его в том изменении"

    // Таблица ставок (шаг 5.51).
    const val TABLE = "Ставки, ₽"
    const val KIND_COLUMN = "Вид тренировки"
    const val EDIT_TABLE = "Исправить или дополнить"
    const val DONE = "Готово"
    const val NEXT = "Дальше"
    const val SAVE = "Сохранить"
    const val HIDE_KEYBOARD = "Убрать клавиатуру"
    const val NO_RATE_CELL = "нет ставки"
    const val FILL = "Вписать"
    const val TABLE_NOTE = "Нажмите клетку и впишите сумму. Не ведёте такую тренировку в этом месте — оставьте клетку пустой.\n" +
        "Здесь правят ошибки и пробелы. Изменились сами условия — «$NEW_CHANGE»."
    const val CHANGE_TABLE_NOTE = "Впишите только то, что меняется. Остальное останется как раньше."
    const val WILL_CHANGE = "Что изменится"
    const val BACK_TO_TABLE = "Вернуться к таблице"
    const val LEAVE_TITLE = "Сохранить изменения?"
    const val LEAVE_TEXT = "Вы вписали суммы, но не сохранили их."
    const val LEAVE_DROP = "Не сохранять"
    const val SAVED_RATES = "Ставки сохранены"
    const val DATES = "Условия по датам"
    const val ACTIVE_NOW = "Действуют сейчас"
    const val BONUS_OFF = "Без бонуса"
    const val OTHER_BONUS = "Другой бонус у отдельного вида"
    const val OTHER_BONUS_TITLE = "Другой бонус"
    const val OTHER_BONUS_NOTE = "Если у вида своя надбавка, не как у всех"
    const val OTHER_BONUS_HINT = "Выберите вид тренировки: у него можно вписать свою надбавку вместо общей."
    const val BONUS_ON = "Прибавлять бонус"
    const val BONUS_OFF_NOTE = "Выключено — ставка одна при любом числе ПТ"
    const val BONUS_ON_NOTE = "Прибавляется к каждой тренировке месяца, включая первые"
    const val BONUS_ROWS = "Сколько ПТ за месяц — сколько прибавить"
    const val BONUS_ADD = "Добавить ступень"
    const val BONUS_TYPES = "Какие тренировки участвуют"
    const val BONUS_COUNTS = "Идут в счёт"
    const val BONUS_GETS = "Получают бонус"
    const val BONUS_OWN = "свой бонус"
    const val BONUS_TYPES_NOTE = "«Идут в счёт» — по ним считается количество ПТ за месяц. «Получают бонус» — к чьей ставке он прибавляется."
    const val PER_PT = "ПТ"
    const val FROM_PT = "от"

    /** Подпись под видом в таблице: за что ставка. */
    fun per(unit: PayUnit, spt: Boolean): String = when {
        spt -> "за покупку"
        unit == PayUnit.PER_CLIENT -> "за клиента"
        unit == PayUnit.PER_HOUR -> "за час"
        else -> "за тренировку"
    }

    fun rowName(type: String, spt: Boolean): String = if (spt) "$type: блок" else type

    /** Название клетки: «Мини-группа, ДБ»; у дежурства места нет. */
    fun cellName(type: String, spt: Boolean, place: String?): String = listOfNotNull(rowName(type, spt), place).joinToString(", ")

    /** «Как в ББ: 530» — одним нажатием вписать то же, что в соседней клетке. */
    fun likeCell(place: String, amount: Long): String = "Как в$NBSP$place:$NBSP${MoneyFormat.amount(amount)}"

    /** «3 тренировки без ставки». */
    fun missing(count: Int): String = "${RuText.count(count.toLong(), "тренировка", "тренировки", "тренировок")} без ставки"

    /** «Мини-группа, ДБ — не вошло в зарплату». */
    fun missingWhere(names: List<String>): String = "${names.take(2).joinToString("; ")}${if (names.size > 2) " и ещё ${names.size - 2}" else ""} — не вошло в зарплату"

    /** Строка «Что изменится»: «ПТ, ББ: 1 080 → 1 150 ₽». */
    fun changeLine(name: String, before: Long?, after: Long?): String =
        "$name: ${before?.let(MoneyFormat::amount) ?: "—"} → ${after?.let { "${MoneyFormat.amount(it)}$NBSP₽" } ?: "убрать"}"

    /** «Пересчитаются месяцы с января 2026.» */
    fun recalc(from: LocalDate): String = "Пересчитаются месяцы с ${DateFormat.monthGenitive(from)}$NBSP${from.year}."

    /** «До 01.02.2027 тренировки считаются по прежним ставкам.» */
    fun untouchedBefore(date: LocalDate): String = "До$NBSP${DateFormat.full(date)} тренировки считаются по прежним ставкам."

    /** Бонус одной строкой: «От 101 ПТ в месяц +40 ₽». */
    fun bonusRow(draft: TierDraft): String {
        if (!draft.enabled || draft.thresholds.isEmpty()) return BONUS_OFF
        val first = TierRules.bonus(draft.bonuses, 2)
        return "От ${draft.thresholds.first()}${NBSP}ПТ в месяц" + if (first > 0) " +${MoneyFormat.amount(first)}$NBSP₽" else ""
    }

    /** Остальные ступени под строкой бонуса: «141: +70 · 176: +90». */
    fun bonusRest(draft: TierDraft): String? {
        if (!draft.enabled) return null
        return draft.thresholds.drop(1).mapIndexed { i, from -> "$from: +${MoneyFormat.amount(TierRules.bonus(draft.bonuses, i + 3))}" }
            .joinToString(DOT).ifEmpty { null }
    }

    /** «Проверка: ПТ в ББ за месяц». */
    fun checkTitle(type: String, place: String?): String = "Проверка: $type${place?.let { " в$NBSP$it" }.orEmpty()} за месяц"

    /** «1 080 + 40 = 1 120 ₽ за каждую». */
    fun checkEach(base: Long, bonus: Long): String =
        "${MoneyFormat.amount(base)} + ${MoneyFormat.amount(bonus)} = ${MoneyFormat.amount(base + bonus)}$NBSP₽ за каждую"

    /** Ставки ещё нет — проверка показывает только надбавку: «+40 ₽ к каждой». */
    fun checkBonus(bonus: Long): String = "+${MoneyFormat.amount(bonus)}$NBSP₽ к каждой"

    const val LESS = "Меньше тренировок"
    const val MORE = "Больше тренировок"
    const val REMOVE_ROW = "Убрать ступень"

    /** Для чтения вслух: у полей строки бонуса подписи стоят рядом. */
    fun tierFromName(tier: Int): String = "Ступень $tier — с какой ПТ"
    fun tierBonusName(tier: Int): String = "Ступень $tier — сколько прибавить, ₽"
}
