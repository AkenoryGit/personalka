package com.akenory.personalka.domain.money

import com.akenory.personalka.domain.model.TrainingKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

// «Ставки и ступени» в настройках (ТЗ 5.16, 3.3): что тренер вводит и что из этого пишется версиями.
// Расчёт по ставкам — PayRules; здесь — только правила формы. Деньги — копейки.

/**
 * Суммы одной ставки (шаг 5.50): [t1] — база, [bonuses] — своя надбавка на ступенях 2, 3, … (`null` в списке — как
 * ступень ниже), `null` вместо списка — надбавка «как в ступенях»; [sptBonus] — доплата за закрытие СПТ.
 */
data class RateAmounts(val t1: Long, val bonuses: List<Long?>? = emptyList(), val sptBonus: Long? = null) {
    /** Надбавка «как в ступенях». */
    val fromTiers: Boolean get() = bonuses == null

    companion object {
        /** Суммы ступеней 1–3, как до шага 5.50: «920 / 960 / 1 000» — база 920, своя надбавка +40, +80. */
        operator fun invoke(t1: Long, t2: Long?, t3: Long? = null, sptBonus: Long? = null): RateAmounts =
            RateAmounts(t1, TierRules.legacyBonuses(t1, t2, t3), sptBonus)
    }
}

/** Версия ставки из базы с её id: форма сравнивает с ней введённое. */
data class SavedRate(val id: String, val rate: PayRate) {
    val amounts: RateAmounts get() = RateAmounts(rate.amountT1, rate.bonuses, rate.sptCloseBonus)
}

/** Что записать после «Сохранить» в форме ставок типа. */
sealed interface RateChange {
    /** Новая версия места [placeId] (пусто — любое место) с даты формы. */
    data class Add(val placeId: String?, val amounts: RateAmounts) : RateChange

    /** Версия с той же датой уже есть — её суммы правятся, второй версии с одной датой не появляется. */
    data class Replace(val id: String, val amounts: RateAmounts) : RateChange

    /** Ставку, которая начинается в день формы, стёрли — версия удаляется, снова действует прежняя. */
    data class Remove(val id: String) : RateChange
}

/**
 * Ступени (бонусы) в форме: включены, пороги ступеней 2, 3, …, типы «Считать как ПТ» и надбавка на ступенях для ставок
 * «как в ступенях» (ТЗ 3.3, 4.6, шаг 5.50).
 */
data class TierDraft(
    val enabled: Boolean,
    val thresholds: List<Int>,
    val ptTypeIds: Set<String>,
    val bonuses: List<Long?> = emptyList(),
) {
    companion object {
        /** Две ступени сверх первой, без надбавки, — как до шага 5.50. */
        operator fun invoke(enabled: Boolean, t2From: Int, t3From: Int, ptTypeIds: Set<String>): TierDraft =
            TierDraft(enabled, listOf(t2From, t3From), ptTypeIds)
    }
}

/** Правила формы «Ставки и ступени» (ТЗ 5.16, 3.3). */
object RateRules {
    /** Больше 1 000 000 ₽ за одну тренировку не бывает — значит, лишний ноль. */
    const val MAX_AMOUNT = 100_000_000L

    /** Порог ступени — не больше 1 000 ПТ в месяц. */
    const val MAX_TIER_FROM = 1000

    /** Пороги-пример (5.3а): подставляются как пример в подсказке поля и в «ставках-примере» мастера. */
    const val T2_FROM = TierRules.T2_FROM
    const val T3_FROM = TierRules.T3_FROM

    private val SPACES = Regex("[\\s   ₽]")
    private val MONEY = Regex("^(\\d+)(?:[.,](\\d{1,2}))?$")

    /** Сумма из поля: «920», «1 550», «13 546,50», «200 ₽» — в копейках. Пусто или непонятно — `null`. */
    fun money(text: String): Long? {
        val m = MONEY.find(text.replace(SPACES, "")) ?: return null
        val (rub, kop) = m.destructured
        if (rub.length > 9) return null
        val value = rub.toLong() * 100 + kop.padEnd(2, '0').toLong()
        return value.takeIf { it <= MAX_AMOUNT }
    }

    /** Поле суммы заполнено неверно: пустое — можно, остальное — только числом. */
    fun moneyProblem(text: String): String? = when {
        text.isBlank() -> null
        money(text) == null -> "Сумма — числом: 920 или 13 546,50"
        else -> null
    }

    /** Сумма — в поле формы: «920», «13546,50» (без пробелов: так её проще править). */
    fun moneyText(kopecks: Long?): String = when {
        kopecks == null -> ""
        kopecks % 100 == 0L -> (kopecks / 100).toString()
        else -> "${kopecks / 100},${(kopecks % 100).toString().padStart(2, '0')}"
    }

    /** Ставка дежурства — одна на любое место (оно идёт по часам, ТЗ 4.7); у остальных типов ставка — по местам. */
    fun perPlace(kind: TrainingKind): Boolean = kind != TrainingKind.DUTY

    /**
     * Дата, с которой действуют ставки в форме. Первая ставка типа — с 1 января: тогда и тренировки, записанные
     * до настройки зарплаты, получают ставку. Новая ставка — с сегодняшнего дня; тренер меняет дату сам.
     */
    fun defaultFrom(hasRates: Boolean, today: LocalDate): LocalDate = if (hasRates) today else LocalDate(today.year, 1, 1)

    /** Версия места [placeId] (пусто — любое место), действующая в день [date], — без замены на «любое место». */
    fun activeAt(saved: List<SavedRate>, placeId: String?, date: LocalDate): SavedRate? =
        Versions.activeOn(saved.filter { it.rate.locationId == placeId }, date) { it.rate.validFrom }

    /**
     * Что записать: [entered] — введённое по местам (`null` — поля пустые). Совпадает с действующей версией — ничего;
     * у действующей та же дата — правка её; иначе — новая версия с [date]. Пустые поля стирают только версию,
     * которая начинается в [date]; если до неё действует более ранняя — это ошибка формы ([emptyProblem]).
     * Шаг 5.50: версия этой даты, поправленная так, что совпала с версией до неё, удаляется — двух одинаковых подряд нет.
     */
    fun changes(saved: List<SavedRate>, date: LocalDate, entered: Map<String?, RateAmounts?>): List<RateChange> =
        entered.mapNotNull { (placeId, input) ->
            val amounts = input?.let(::normalized)
            val active = activeAt(saved, placeId, date)
            val own = active?.takeIf { it.rate.validFrom == date }
            val before = before(saved, placeId, date)
            when {
                amounts == null -> own?.let { RateChange.Remove(it.id) }
                own != null && before != null && same(before.amounts, amounts) -> RateChange.Remove(own.id)
                active != null && same(active.amounts, amounts) -> null
                own != null -> RateChange.Replace(own.id, amounts)
                else -> RateChange.Add(placeId, amounts)
            }
        }

    /** Версия места [placeId], действующая накануне [date]: та, что снова станет действовать без версии этой даты. */
    fun before(saved: List<SavedRate>, placeId: String?, date: LocalDate): SavedRate? =
        Versions.activeOn(saved.filter { it.rate.locationId == placeId && it.rate.validFrom < date }, date) { it.rate.validFrom }

    /** Своя надбавка без пустых мест в конце: «+40, пусто» — то же, что «+40». */
    fun normalized(a: RateAmounts): RateAmounts = a.copy(bonuses = a.bonuses?.dropLastWhile { it == null })

    /** Суммы одинаковы по смыслу: пустые места в конце своей надбавки не считаются. */
    fun same(a: RateAmounts, b: RateAmounts): Boolean = normalized(a) == normalized(b)

    /**
     * Пустые поля места, где до [date] уже действует ставка: «убрать ставку с даты» нельзя — тренировки остались бы
     * без ставки молча. `null` — можно.
     */
    fun emptyProblem(saved: List<SavedRate>, placeId: String?, date: LocalDate): String? {
        return if (before(saved, placeId, date) != null) "До этой даты ставка есть — впишите новую сумму" else null
    }

    /** Надбавка или доплата СПТ заполнены, а ставка (база) пустая. */
    fun needsT1(t1: Long?, bonuses: List<Long?>?, sptBonus: Long?): Boolean =
        t1 == null && (bonuses.orEmpty().any { it != null } || sptBonus != null)

    /**
     * «Надбавки как у ПТ» (ТЗ 3.3, шаг 5.50): своя надбавка — та же, что у ПТ в этом месте; у ПТ надбавка «как в
     * ступенях» — надбавка ступеней [tierBonuses]. Нет ставки ПТ — `null`.
     */
    fun likePt(pt: RateAmounts?, tierBonuses: List<Long?>): List<Long?>? = pt?.let { it.bonuses ?: tierBonuses }

    /** Надбавка из полей ступеней 2, 3, …: пустое поле — как ступень ниже; пустые в конце не пишутся. */
    fun bonuses(texts: List<String>): List<Long?> = texts.map(::money).dropLastWhile { it == null }

    /** Поля надбавки: столько, сколько порогов в ступенях на дату формы, но не меньше, чем уже вписано. */
    fun bonusFields(thresholds: Int, saved: List<Long?>?): Int = maxOf(thresholds, saved?.size ?: 0)

    /** У типа есть кнопка «Надбавки как у ПТ»: персональный со ступенями, но не сама ПТ. */
    fun canCopyPtBonus(kind: TrainingKind, tierDependent: Boolean, isPt: Boolean): Boolean =
        kind == TrainingKind.PERSONAL && tierDependent && !isPt

    /** Ступени начинаются с 1-го числа месяца (ТЗ 3.3). */
    fun tierFrom(month: YearMonth): LocalDate = month.firstDay

    /** Месяц, с которого форма ступеней предлагает новую версию: текущий. */
    fun defaultTierMonth(today: LocalDate): YearMonth = today.yearMonth

    /**
     * Ступени в форме: действующие в месяце [month] или, пока версий нет, — без ступеней (решение 28.10.2026, шаг 5.3а:
     * пороги одного клуба не подставляются, 101 и 151 — только пример в подсказке поля), как ПТ — типы с отметкой
     * «Считать как ПТ» (ТЗ 3.3).
     */
    fun tierDraft(versions: List<TierScheme>, month: YearMonth, defaultPtTypes: Set<String>): TierDraft {
        val active = Versions.activeIn(versions, month) { it.validFrom }
            ?: return TierDraft(enabled = false, thresholds = listOf(T2_FROM, T3_FROM), ptTypeIds = defaultPtTypes)
        return TierDraft(active.enabled, active.thresholds, active.ptTypeIds, active.bonuses)
    }

    /**
     * Тексты полей порогов: есть версия ступеней в месяце — её пороги, нет — два пустых поля (101 и 151 — пример
     * в подсказке, шаг 5.3а).
     */
    fun thresholdTexts(versions: List<TierScheme>, month: YearMonth, draft: TierDraft): List<String> =
        if (Versions.activeIn(versions, month) { it.validFrom } == null) List(draft.thresholds.size) { "" } else draft.thresholds.map { it.toString() }

    /** Тексты полей надбавки ступеней: по полю на порог, надбавки нет — пусто. */
    fun bonusTexts(draft: TierDraft): List<String> = draft.thresholds.indices.map { moneyText(draft.bonuses.getOrNull(it)) }

    /** Пример порога ступени [tier] (2, 3, …) в подсказке поля — как в ступенях-примере: 101, 141, 176, 201, дальше через 25. */
    fun exampleFrom(tier: Int): Int {
        val example = ExampleRates.TIER_THRESHOLDS
        return example.getOrNull(tier - 2) ?: (example.last() + (tier - 1 - example.size) * 25)
    }

    /** Порог из поля: целое от 1 до [MAX_TIER_FROM]. */
    fun threshold(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_TIER_FROM }

    /** Ошибка порогов: каждый — число, ступени по возрастанию, хотя бы одна. */
    fun tierProblem(thresholds: List<Int?>): String? {
        if (thresholds.isEmpty()) return "Добавьте хотя бы одну ступень"
        if (thresholds.any { it == null }) return "Порог — число ПТ от 1 до $MAX_TIER_FROM"
        val wrong = (1 until thresholds.size).firstOrNull { thresholds[it]!! <= thresholds[it - 1]!! } ?: return null
        return "Ступень ${wrong + 2} начинается позже ступени ${wrong + 1}"
    }

    /**
     * Сколько строк ступеней считать: совсем пустые в конце не в счёт (шаг 5.51) — у кого бонус с одного порога, тому
     * не надо убирать вторую, пустую строку. Первая строка есть всегда.
     */
    fun filledRows(thresholds: List<String>, bonuses: List<String>): Int =
        maxOf(1, thresholds.indices.indexOfLast { thresholds[it].isNotBlank() || !bonuses.getOrNull(it).isNullOrBlank() } + 1)
            .coerceAtMost(thresholds.size)

    /** Ошибка строк ступеней «порог — надбавка»: сначала пороги ([tierProblem]), потом суммы надбавки. */
    fun tierRowsProblem(thresholds: List<String>, bonuses: List<String>): String? =
        tierProblem(thresholds.map(::threshold)) ?: bonuses.take(thresholds.size).firstNotNullOfOrNull(::moneyProblem)

    /** Ошибка порогов ступеней 2 и 3 — как до шага 5.50. */
    fun tierProblem(t2From: Int?, t3From: Int?): String? = tierProblem(listOf(t2From, t3From))

    /** Можно добавить ещё ступень: порогов меньше [TierRules.MAX_THRESHOLDS]. */
    fun canAddTier(thresholds: Int): Boolean = thresholds < TierRules.MAX_THRESHOLDS
}
