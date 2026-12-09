package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.format.RuText.NBSP
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.domain.money.TierRules
import kotlinx.datetime.LocalDate

/** Строки «Ставок и ступеней» в настройках (ТЗ 5.16, 3.3). */
object RateFormat {
    private const val DOT = " · "

    const val TITLE = "Ставки и ступени"
    const val RATES = "Ставки"
    const val TIERS = "Ступени"
    const val NO_RATE = "Нет ставки"
    const val ANY_PLACE = "Любое место"
    const val FROM = "Действуют с"
    const val FROM_NOTE = "Тренировки раньше этой даты считаются по прежним ставкам."
    const val FIRST_NOTE = "Первая ставка действует с 1 января — тогда и уже записанные тренировки получат её."
    const val ONLY = "Ставка"
    const val FROM_TIERS = "Надбавка как в ступенях"
    const val FROM_TIERS_NONE = "В ступенях надбавки нет — впишите свою."
    const val OWN_BONUS = "Своя надбавка к ставке, ₽"
    const val ADD_TIER = "Ещё ступень"
    const val REMOVE_TIER = "Убрать ступень"
    const val TIER_BONUS = "Надбавка, ₽"
    const val TIERS_BONUS_NOTE = "Надбавка прибавляется к ставке каждой тренировки месяца, у которой «Надбавка как в ступенях». Пусто — как ступень ниже."
    const val SPT_BONUS = "Доплата за покупку блока"
    const val LIKE_PT = "Надбавки как у ПТ"
    const val HISTORY = "Прежние ставки"
    const val TIERS_ON = "Ставка растёт со ступенью"
    const val TIERS_ON_NOTE = "Выключено — весь месяц по ступени 1."
    const val T2_FROM = "Ступень 2 — с какой ПТ"
    const val T3_FROM = "Ступень 3 — с какой ПТ"

    /** Подпись поля порога в форме ступеней: «Ступень 4 — с какой ПТ». */
    fun tierFromLabel(tier: Int): String = "Ступень $tier — с какой ПТ"

    /** Подпись поля надбавки ставки: порог ступени — «от 141»; порога нет — «Ступень 3». */
    fun bonusLabel(tier: Int, from: Int?): String = if (from != null) "от$NBSP$from" else "Ступень$NBSP$tier"
    const val AS_PT = "Считать как ПТ"
    const val AS_PT_NOTE = "Эти тренировки идут в счётчик ПТ месяца, по нему выбирается ступень."
    /** Подсказка пустого поля: «например, 101» — пример, а не значение (шаг 5.3а). */
    fun example(value: Int): String = "например, $value"

    const val TIERS_MONTH = "С месяца"
    const val TIERS_MONTH_NOTE = "Ступени меняются с 1-го числа: прошлые месяцы не пересчитываются."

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
     * Строка ступеней: «Ступени от 101 · 141 · 176 · 201 ПТ», выключены — «Без ступеней»; [from] — с какого числа
     * (шаг 5.50: ступеней сколько угодно).
     */
    fun tiers(draft: TierDraft, from: LocalDate?): String {
        val head = if (draft.enabled) "Ступени от ${draft.thresholds.joinToString(DOT)}${NBSP}ПТ" else "Без ступеней"
        return if (from != null) "$head$DOT${since(from)}" else head
    }

    /** Надбавка ступеней под их строкой: «надбавка +40 · +70 · +90 · +110»; выключены или надбавки нет — `null`. */
    fun tierBonuses(draft: TierDraft): String? = if (!draft.enabled) null else bonuses(draft.bonuses)?.let { "надбавка $it" }

    /** Строка раздела в «Настройках»: «Нет ставки у 3 типов» или ступени. */
    fun settingsRow(missing: Int, tiers: TierDraft): String =
        if (missing > 0) "Нет ставки у ${RuText.count(missing.toLong(), "типа", "типов", "типов")}" else tiers(tiers, null)

    /** Сообщение после «Сохранить»: «Ставки «ПТ» с 01.11.2026 сохранены». */
    fun saved(type: String, from: LocalDate): String = "Ставки «$type» ${since(from)} сохранены"

    /** Сообщение после ступеней: «Ступени с 01.11.2026 сохранены». */
    fun tiersSaved(from: LocalDate): String = "Ступени ${since(from)} сохранены"

    /** «Ноябрь 2026» — месяц формы ступеней. */
    fun month(from: LocalDate): String = DateFormat.monthYear(from)

    // «Изменения оплаты» (ТЗ 5.16, шаг 5.50): условия с даты, их перенос и удаление.
    const val CHANGES = "Изменения оплаты"
    const val NEW_CHANGE = "Новые условия с даты"
    const val CHANGE_EMPTY = "Откройте вид тренировки или ступени и впишите, что меняется. Остальное останется как раньше."
    const val CHANGE_NOTE = "Новые условия накладываются на прежние: что здесь не вписано, остаётся как раньше. Тренировка считается по условиям своего дня."
    const val TIERS_FIRST_ONLY = "Ступени меняются только с 1-го числа: в этом изменении — только ставки."
    const val TIERS_CHANGED = "меняются"
    const val SAME = "как раньше"
    const val DELETE_CHANGE = "Удалить изменение"
    const val DELETE_TEXT = "Снова будут действовать прежние ставки и ступени."
    const val DELETE = "Удалить"
    const val KEEP = "Не удалять"
    const val TIERS_NOT_FIRST = "Ступени меняются с 1-го числа: выберите 1-е число."

    /** Заголовок экрана изменения: «Условия с 01.02.2027». */
    fun changeTitle(date: LocalDate): String = "Условия ${since(date)}"

    /** Строка изменения в списке: «С 01.02.2027 · впереди»; уже действующее — без пометки. */
    fun changeRow(date: LocalDate, today: LocalDate): String =
        "С$NBSP${DateFormat.full(date)}" + if (date > today) "${DOT}впереди" else ""

    /** Состав изменения: «Ступени · ПТ · Сплит»; пока ничего — «Пока ничего не меняется». */
    fun changeParts(tiers: Boolean, types: List<String>): String =
        (listOfNotNull("Ступени".takeIf { tiers }) + types).joinToString(DOT).ifEmpty { "Пока ничего не меняется" }

    /** Подсказка у изменения, которое уже действует: «Уже действует: пересчитаются месяцы с января 2026». */
    fun started(date: LocalDate): String = "Уже действует: пересчитаются месяцы с ${DateFormat.monthGenitive(date)}$NBSP${date.year}"

    /** Строка типа в изменении: новые ставки этой даты или «как раньше: …». */
    fun changeType(changed: Boolean, summary: String): String = if (changed) "новые: $summary" else "$SAME: $summary"

    /** Строка ступеней в изменении: «меняются» или «как раньше», и надбавка, если есть. */
    fun changeTiers(changed: Boolean, draft: TierDraft): String =
        listOfNotNull(if (changed) TIERS_CHANGED else SAME, tierBonuses(draft)).joinToString(DOT)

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
    fun tiersBusy(to: LocalDate): String = "${since(to).replaceFirstChar { it.uppercaseChar() }} уже есть свои ступени — поправьте их в том изменении"
}
