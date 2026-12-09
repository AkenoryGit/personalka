package com.akenory.personalka.domain.money

import com.akenory.personalka.domain.model.ConductedBy
import com.akenory.personalka.domain.model.Owner
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.PaySchemeKind
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

// Счётчик ПТ, ступень месяца, оплата одной тренировки (ТЗ 4.6, 4.7) и деление групп с коллегами (4.8).
// Деньги — копейки, длительности — минуты. СПТ здесь — базовая ставка, доплата за закрытие (4.9) — SptRules.
// Итоги месяца (4.10) — здесь же, выплаты (4.11) — Payouts, план и «не хватает K ПТ» (4.12) — SalaryPlan.

/** Что расчёту нужно знать о типе тренировки (ТЗ 3.3). */
data class PayType(
    val id: String,
    val kind: TrainingKind,
    val payUnit: PayUnit,
    val countsTowardPt: Boolean,
    val tierDependent: Boolean,
    val splitFallbackTypeId: String? = null,
    /**
     * Запланированные тренировки типа входят в «будет» дня и месяца (шаг 5.10в, просьба Дмитрия 14.11.2026). Снята —
     * в «будет» только проведённые и отмеченные; подсказки плана и ступени считаются по полному прогнозу.
     */
    val inForecast: Boolean = true,
    /**
     * Неполный час дежурства оплачивается как полный (шаг 5.44, просьба Дмитрия 29.11.2026: клуб платит за каждый
     * начатый час — 45 минут как час, 1 ч 15 мин как 2 часа). Выключено — по минутам. Только у дежурств: выключатель
     * один на тренера, «Профиль → Зарплата».
     */
    val roundUpHours: Boolean = false,
)

/**
 * Версия ставки тренера (ТЗ 3.3). [locationId] пусто — для любого места; [sptCloseBonus] — только у СПТ.
 * [amountT1] — базовая ставка (до первого порога ступеней). [bonuses] — своя надбавка к базе на ступенях 2, 3, …
 * (копейки, `null` в списке — как ступень ниже); `null` вместо списка — надбавка «как в ступенях»: из версии ступеней
 * месяца (шаг 5.50, просьба Дмитрия 09.12.2026: в новой мотивации клуба надбавка одна на все виды и места).
 */
data class PayRate(
    val typeId: String,
    val locationId: String?,
    val validFrom: LocalDate,
    val amountT1: Long,
    val bonuses: List<Long?>? = emptyList(),
    val sptCloseBonus: Long? = null,
) {
    /** Надбавка «как в ступенях», а не своя. */
    val fromTiers: Boolean get() = bonuses == null

    /** Ставка ступени [tier]: база + надбавка ступени — своя или [tierBonuses] из ступеней месяца (ТЗ 4.7). */
    fun amount(tier: Int, tierBonuses: List<Long?> = emptyList()): Long = amountT1 + TierRules.bonus(bonuses ?: tierBonuses, tier)

    companion object {
        /**
         * Ставка суммами ступеней 1–3, как она вносилась и хранилась до шага 5.50 (версия базы 29): своя надбавка —
         * разницы с базой, «920 / 960 / 1 000» → 920, +40, +80. Ступень без суммы — как ступень ниже, как и было.
         */
        operator fun invoke(
            typeId: String,
            locationId: String?,
            validFrom: LocalDate,
            amountT1: Long,
            amountT2: Long?,
            amountT3: Long? = null,
            sptCloseBonus: Long? = null,
        ): PayRate = PayRate(typeId, locationId, validFrom, amountT1, TierRules.legacyBonuses(amountT1, amountT2, amountT3), sptCloseBonus)
    }
}

/**
 * Версия ступеней (ТЗ 3.3, TierSchemeVersion): с 1-го числа месяца. [thresholds] — пороги ступеней 2, 3, … по
 * возрастанию; [bonuses] — надбавка к ставке на этих ступенях у ставок «как в ступенях» (шаг 5.50).
 */
data class TierScheme(
    val validFrom: LocalDate,
    val enabled: Boolean = true,
    val thresholds: List<Int> = listOf(TierRules.T2_FROM, TierRules.T3_FROM),
    val ptTypeIds: Set<String>,
    val bonuses: List<Long?> = emptyList(),
) {
    /** Надбавки ступеней для ставок «как в ступенях»: выключенная схема — без надбавок. */
    val activeBonuses: List<Long?> get() = if (enabled) bonuses else emptyList()
}

/** Ступени любого числа и надбавка (ТЗ 4.6, 4.7, шаг 5.50). */
object TierRules {
    /** Пороги-пример (5.3а): ступень 2 — со 101-й ПТ, ступень 3 — со 151-й. */
    const val T2_FROM = 101
    const val T3_FROM = 151

    /** Порогов не больше 9 — ступеней не больше 10. */
    const val MAX_THRESHOLDS = 9

    /** Ступень по счётчику [n]: 1 + сколько порогов он достиг. */
    fun tierOf(thresholds: List<Int>, n: Int): Int = 1 + thresholds.count { n >= it }

    /**
     * Надбавка ступени [tier] по списку надбавок ступеней 2, 3, …: у ступени нет своей — ближайшей ниже, нет ни одной —
     * 0. Ступень 1 — без надбавки.
     */
    fun bonus(bonuses: List<Long?>, tier: Int): Long =
        (minOf(tier, bonuses.size + 1) downTo 2).firstNotNullOfOrNull { bonuses[it - 2] } ?: 0

    /**
     * Своя надбавка по суммам ступеней 1–3 (до шага 5.50): ступень 2 без суммы — без надбавки, ступень 3 без суммы —
     * как ступень 2. Обе пусто — надбавки нет.
     */
    fun legacyBonuses(t1: Long, t2: Long?, t3: Long?): List<Long?> = when {
        t2 == null && t3 == null -> emptyList()
        t3 == null -> listOf(t2!! - t1)
        else -> listOf(t2?.minus(t1), t3 - t1)
    }

    /** Сумма ступени 2 или 3 по базе и своей надбавке — для телефонов на прежней сборке (3.3); надбавки нет — `null`. */
    fun legacyAmount(t1: Long, bonuses: List<Long?>?, tier: Int): Long? =
        if (bonuses.isNullOrEmpty()) null else t1 + bonus(bonuses, tier)
}

/**
 * Версия схемы выплат владельца группы (ТЗ 3.2, 3.6) — для его доли налога w (4.8). У коллеги хранится только вид
 * схемы — [of]; у тренера доля и НДФЛ берутся из его PaySchemeVersion.
 */
data class OwnerScheme(
    val validFrom: LocalDate,
    val officialShareBp: Int,
    val ndflBp: Int = Versions.NDFL_BP,
) {
    companion object {
        fun of(validFrom: LocalDate, kind: PaySchemeKind) = OwnerScheme(validFrom, Versions.officialShareBp(kind))
    }
}

/** Схемы владельцев групп: [self] — тренера, [colleagues] — по id коллеги. Нет версии на дату — w = 0. */
data class OwnerSchemes(
    val self: List<OwnerScheme> = emptyList(),
    val colleagues: Map<String, List<OwnerScheme>> = emptyMap(),
)

/**
 * Тренировка для расчёта: [start] — локальное время клуба, [clients] — статусы участия её клиентов.
 * [owner] / [ownerColleagueId] — на ком числится группа, [conductedBy] / [colleagueId] — кто провёл (ТЗ 3.4, 4.8);
 * учитываются только у групп. [groupId] — группа тренировки: по ней прогноз берёт ожидаемое число детей (4.12).
 * [coverFor] — за кого дежурство (3.5): в разбивке месяца такие дежурства идут отдельными строками (4.10).
 * [byUs] — отменена по инициативе тренера или клуба: в долю отмен клиентов (4.12) не входит.
 * [coaches] — чей каждый клиент из [clients] (по тому же номеру): нужно только группе «Каждый своих» (4.8,
 * `Participation.coach`); короче списка клиентов или пусто — остальные мои.
 */
data class PayTraining(
    val id: String,
    val typeId: String,
    val locationId: String,
    val start: LocalDateTime,
    val durationMin: Int,
    val status: TrainingStatus,
    val clients: List<ParticipationStatus>,
    val splitHalf: Boolean = false,
    val owner: Owner = Owner.SELF,
    val ownerColleagueId: String? = null,
    val conductedBy: ConductedBy = ConductedBy.SELF,
    val colleagueId: String? = null,
    val groupId: String? = null,
    val coverFor: String? = null,
    val byUs: Boolean = false,
    val coaches: List<Owner> = emptyList(),
) {
    /** Чей клиент номер [index]: нет пометки — мой. */
    fun coachOf(index: Int): Owner = coaches.getOrNull(index) ?: Owner.SELF
}

/**
 * Доплата ([amount] больше нуля) или удержание месяца (ТЗ 3.6); [inClubAccrual] — входит в начисление клуба.
 * [date] — день внесения: на графике накопления по дням (5.12) она прибавляется в этот день.
 */
data class PayAdjustment(val amount: Long, val inClubAccrual: Boolean = true, val date: LocalDate? = null)

/** Пометка сплита с одним клиентом (ТЗ 4.7): в календаре он остаётся сплитом. */
enum class SplitMark { AS_PT, HALF }

/**
 * Оплата одной тренировки: [amount] — G по 4.7, пометка сплита и «нет ставки» (0 ₽ и пункт в «Нужно сделать»).
 * По 4.8: [earned] — заработано мной, [accrued] — начислено мне клубом, [settlement] — взаиморасчёт с коллегой
 * [colleagueId]: больше нуля — коллега отдаёт мне, меньше — я коллеге. Не у групп — всё моё: G, G, 0.
 * [colleagueClients] — сколько из [paidClients] детей коллеги у группы «Каждый своих» (4.8), у остальных 0.
 */
data class TrainingPay(
    val trainingId: String,
    val amount: Long,
    val paidClients: Int,
    val splitMark: SplitMark? = null,
    val rateMissing: Boolean = false,
    val earned: Long = amount,
    val accrued: Long = amount,
    val colleagueId: String? = null,
    val settlement: Long = 0,
    val colleagueClients: Int = 0,
)

/**
 * Сколько детей ждать на запланированной группе (ТЗ 4.12): [total] — всех, из них [colleague] — детей коллеги у
 * группы «Каждый своих» (4.8), у остальных 0.
 */
data class ExpectedKids(val total: Int, val colleague: Int = 0)

/**
 * Деньги месяца по 4.6: счётчик и ступень по проведённым и прогнозные, заработок по текущей ступени, прогноз — по
 * прогнозной. [accrued] — начислено клубом (группы коллег — 0, мои группы — целиком, 4.8), [settlements] — итог
 * взаиморасчёта по каждому коллеге: больше нуля — коллега должен мне. [groupChildren] — оплаченные дети в группах,
 * которые я вёл (один или вместе; у «Каждый своих» — только мои), [dutyMinutes] — часы проведённых дежурств к оплате
 * (с «Неполный час — как полный» — каждое до целого часа вверх, шаг 5.44), [dutyEarned] — заработано на них. [sptBonus] — доплаты за СПТ, закрытые
 * покупкой в этом месяце (4.9): входят в заработано, начислено и прогноз. [adjustments] — доплаты и удержания месяца
 * (4.10): все — в заработано и прогноз, с `in_club_accrual` — ещё и в начислено. [forecastTrainings],
 * [forecastAccrued] и [forecastSettlements] — то же по прогнозной ступени, будто все запланированные состоялись:
 * из них «Если всё пройдёт по расписанию — ≈ …» на руки (5.12).
 * [forecast] — прогноз с обычной долей отмен [cancels] (шаг 3.9щ): запланированные ПТ и сплиты — со скидкой на неё,
 * и по ступени [likelyTier] от ожидаемого счётчика; [scheduled] — будто всё по расписанию состоялось. Доли нет —
 * они равны. [likelyPtCount] — ожидаемый счётчик ПТ с той же скидкой (по нему [likelyTier]; шаг 5.3ш).
 * [plannedNow] — запланированные тренировки месяца с ожидаемыми детьми групп по ступени, до которой доведут
 * сегодняшние ПТ (проведено + запланировано на сегодня): из них «будет ≈ …» за сегодня на «Главной» (шаги 5.3ш, 5.3щ).
 */
data class MonthPay(
    val month: YearMonth,
    val ptCount: Int,
    val tier: Int,
    val forecastPtCount: Int,
    val forecastTier: Int,
    val earned: Long,
    val forecast: Long,
    val trainings: List<TrainingPay>,
    val accrued: Long = earned,
    val settlements: Map<String, Long> = emptyMap(),
    val groupChildren: Int = 0,
    val dutyMinutes: Int = 0,
    val dutyEarned: Long = 0,
    val sptBonus: Long = 0,
    val adjustments: Long = 0,
    val forecastTrainings: List<TrainingPay> = trainings,
    val forecastAccrued: Long = accrued,
    val forecastSettlements: Map<String, Long> = settlements,
    val scheduled: Long = forecast,
    val likelyTier: Int = forecastTier,
    val cancels: CancelShare? = null,
    val likelyPtCount: Int = forecastPtCount,
    val plannedNow: List<TrainingPay> = emptyList(),
) {
    /** Взаиморасчёт S (4.10): мне должны минус я должен, по всем коллегам. */
    val settlement: Long get() = settlements.values.sum()

    /** Взаиморасчёт по прогнозу. */
    val forecastSettlement: Long get() = forecastSettlements.values.sum()

    /** Тренировки без ставки — пункты «Нужно сделать». */
    val missingRate: List<String> get() = trainings.filter { it.rateMissing }.map { it.trainingId }
}

object PayRules {

    /** Оплаченный клиент (ТЗ 4.6): пришёл или отменил со списанием. */
    fun isPaid(status: ParticipationStatus): Boolean =
        status == ParticipationStatus.ATTENDED || status == ParticipationStatus.CANCELLED_CHARGED

    /**
     * p — число оплаченных клиентов. В прогнозе ([forecast]) запланированная тренировка считается состоявшейся:
     * её ожидаемые клиенты — тоже оплаченные (4.6, 4.12). [expected] — ожидаемое число детей запланированной группы
     * ([expectedChildren]): с ним в прогнозе p — оно, а не состав.
     */
    fun paidClients(training: PayTraining, forecast: Boolean = false, expected: Int? = null): Int {
        val planned = forecast && training.status == TrainingStatus.PLANNED
        if (planned && expected != null) return expected
        return training.clients.count { isPaid(it) || (planned && it == ParticipationStatus.EXPECTED) }
    }

    /**
     * Сколько из оплаченных детей — коллеги (4.8): только у группы «Каждый своих», у остальных 0. В прогнозе у
     * запланированной считаются и ожидаемые; с [expected] — оно.
     */
    fun paidColleague(training: PayTraining, forecast: Boolean = false, expected: Int? = null): Int {
        if (training.conductedBy != ConductedBy.EACH_OWN) return 0
        val planned = forecast && training.status == TrainingStatus.PLANNED
        if (planned && expected != null) return expected
        return training.clients.withIndex().count { (i, status) ->
            training.coachOf(i) == Owner.COLLEAGUE && (isPaid(status) || (planned && status == ParticipationStatus.EXPECTED))
        }
    }

    /**
     * Ожидаемое число детей запланированной группы (ТЗ 4.12): среднее оплаченных по последним 4 проведённым
     * тренировкам этой группы до неё, до целого, половина вверх. Истории нет — `null`, и прогноз берёт состав.
     * У группы «Каждый своих» (4.8) — по последним 4 проведённым «Каждый своих», свои и дети коллеги отдельно.
     * Шаг 5.3ш (просьба Дмитрия 06.11.2026): среднее не больше тех из состава тренировки, кто ещё может прийти (отменённые заранее — нет; состава нет — без ограничения);
     * группа уже началась ([now] не раньше начала: идёт или закончилась, но ещё не закрыта) — только отмеченные:
     * пришли и отмена со списанием, неотмеченные не считаются.
     */
    fun expectedChildren(training: PayTraining, history: List<PayTraining>, now: LocalDateTime? = null): ExpectedKids? {
        val groupId = training.groupId ?: return null
        val eachOwn = training.conductedBy == ConductedBy.EACH_OWN
        if (now != null && training.start <= now) {
            return ExpectedKids(paidClients(training), paidColleague(training))
        }
        val last = history
            .filter { it.groupId == groupId && it.status == TrainingStatus.DONE && it.start < training.start }
            .filter { !eachOwn || it.conductedBy == ConductedBy.EACH_OWN }
            .sortedByDescending { it.start }
            .take(EXPECTED_FROM_LAST)
        if (last.isEmpty()) return null
        val size = last.size.toLong()
        // Состав у тренировки не записан — ограничивать нечем: только среднее.
        val roster = training.clients.isNotEmpty()
        val possible = training.clients.withIndex().filter { (_, status) -> status != ParticipationStatus.CANCELLED }
        if (!eachOwn) {
            val average = roundDiv(last.sumOf { paidClients(it).toLong() }, size).toInt()
            return ExpectedKids(if (roster) minOf(average, possible.size) else average)
        }
        val possibleColleague = possible.count { (i, _) -> training.coachOf(i) == Owner.COLLEAGUE }
        var colleague = roundDiv(last.sumOf { paidColleague(it).toLong() }, size).toInt()
        var own = roundDiv(last.sumOf { (paidClients(it) - paidColleague(it)).toLong() }, size).toInt()
        if (roster) {
            colleague = minOf(colleague, possibleColleague)
            own = minOf(own, possible.size - possibleColleague)
        }
        return ExpectedKids(own + colleague, colleague)
    }

    /** Тренировки месяца [month] — по дате начала в поясе клуба. */
    fun inMonth(trainings: List<PayTraining>, month: YearMonth): List<PayTraining> =
        trainings.filter { it.start.date.yearMonth == month }

    /**
     * Какие типы считаются как ПТ в месяце: список версии ступеней; версии ещё нет (ступени появляются с первым
     * открытием «Зарплаты», 3.3) — по отметкам «Считать как ПТ» типов.
     */
    fun ptTypeIds(scheme: TierScheme?, types: List<PayType>): Set<String> =
        scheme?.ptTypeIds ?: types.filter { it.countsTowardPt }.map { it.id }.toSet()

    /**
     * Счётчик N (ТЗ 4.6): тренировки из [trainings] с типом из [ptTypeIds] и хотя бы одним оплаченным клиентом.
     * Сплит с одним или двумя клиентами — 1, место не важно. В прогнозе — ещё запланированные с ожидаемыми клиентами.
     */
    fun ptCount(trainings: List<PayTraining>, ptTypeIds: Set<String>, forecast: Boolean = false): Int =
        trainings.count { it.typeId in ptTypeIds && paidClients(it, forecast) > 0 }

    /** Ступень по счётчику [n] (ТЗ 4.6): 1 + сколько порогов достигнуто; выключенная схема или её нет — всегда 1. */
    fun tier(scheme: TierScheme?, n: Int): Int =
        if (scheme == null || !scheme.enabled) 1 else TierRules.tierOf(scheme.thresholds, n)

    /**
     * Оплата одной тренировки по ступени месяца [tier] (ТЗ 4.7). Ставка — по типу, месту и дню тренировки (3.3),
     * ступень — только у типов с `tier_dependent`. Округление — до копейки по каждой тренировке, половина вверх.
     * Дежурство и `OTHER` без клиентов оплачиваются, когда проведены (в прогнозе — когда не отменены).
     * Группа делится с коллегами по 4.8 ([share]); G считается по ставкам тренера. [tierBonuses] — надбавка ступеней
     * месяца для ставок «как в ступенях» (шаг 5.50).
     */
    fun pay(
        training: PayTraining,
        types: Map<String, PayType>,
        rates: List<PayRate>,
        tier: Int,
        forecast: Boolean = false,
        owners: OwnerSchemes = OwnerSchemes(),
        expected: ExpectedKids? = null,
        tierBonuses: List<Long?> = emptyList(),
    ): TrainingPay {
        val type = types[training.typeId]
        val p = paidClients(training, forecast, expected?.total)
        val happened = when (training.status) {
            TrainingStatus.DONE -> true
            TrainingStatus.PLANNED -> forecast
            TrainingStatus.CANCELLED -> false
        }
        fun result(amount: Long, mark: SplitMark? = null) = TrainingPay(training.id, amount, p, mark)
        val missing = TrainingPay(training.id, 0, p, rateMissing = true)
        if (type == null) return missing

        fun amountOf(of: PayType): Long? =
            rateOf(of.id, training, rates)?.amount(if (of.tierDependent) tier else 1, tierBonuses)

        return when (type.kind) {
            TrainingKind.PERSONAL, TrainingKind.SPT ->
                if (p == 0) result(0) else amountOf(type)?.let { result(it) } ?: missing
            TrainingKind.SPLIT -> when {
                p == 0 -> result(0)
                p >= 2 -> amountOf(type)?.let { result(it) } ?: missing
                training.splitHalf -> amountOf(type)?.let { result(half(it), SplitMark.HALF) } ?: missing
                else -> type.splitFallbackTypeId?.let { types[it] }?.let(::amountOf)
                    ?.let { result(it, SplitMark.AS_PT) } ?: missing
            }
            TrainingKind.GROUP -> if (p == 0) result(0) else amountOf(type)?.let {
                share(result(p * it), training, owners, paidColleague(training, forecast, expected?.colleague))
            } ?: missing
            TrainingKind.DUTY -> if (!happened) result(0) else amountOf(type)?.let { result(perHour(it, paidMinutes(training.durationMin, type.roundUpHours))) } ?: missing
            TrainingKind.OTHER -> {
                val due = if (training.clients.isEmpty()) happened else p > 0
                if (!due) return result(0)
                val rate = amountOf(type) ?: return missing
                result(
                    when (type.payUnit) {
                        PayUnit.PER_SESSION -> rate
                        PayUnit.PER_CLIENT -> p * rate
                        PayUnit.PER_HOUR -> perHour(rate, training.durationMin)
                    },
                )
            }
        }
    }

    /**
     * Доля налога владельца группы w (ТЗ 4.8) в стомиллионных: `official_share × ndfl_rate` по его схеме на день
     * тренировки. Половина официально — 6 500 000 (0,065), полностью — 13 000 000, ИП и нет схемы — 0.
     */
    fun ownerTax(training: PayTraining, owners: OwnerSchemes): Long {
        val versions = when (training.owner) {
            Owner.SELF -> owners.self
            Owner.COLLEAGUE -> training.ownerColleagueId?.let { owners.colleagues[it] }.orEmpty()
        }
        val scheme = Versions.activeOn(versions, training.start.date) { it.validFrom } ?: return 0
        return scheme.officialShareBp.toLong() * scheme.ndflBp
    }

    /**
     * Деление группы с коллегами (ТЗ 4.8). Доля каждого проводившего на руки — G × (1 − w(O)) / |C|, до копейки,
     * половина вверх. Заработано — G делённое на число проводивших, если я среди них; начислено клубом — G, если
     * группа моя. Коллега для взаиморасчёта — владелец, если группа его, иначе проводивший со мной или вместо меня.
     * «Каждый своих» ([eachOwn]) делит по детям: [colleagueKids] из оплаченных — коллеги.
     */
    fun share(pay: TrainingPay, training: PayTraining, owners: OwnerSchemes, colleagueKids: Int = 0): TrainingPay {
        if (training.conductedBy == ConductedBy.EACH_OWN) return eachOwn(pay, training, owners, colleagueKids)
        val g = pay.amount
        val mine = training.owner == Owner.SELF
        val conductors = if (training.conductedBy == ConductedBy.SELF_AND_COLLEAGUE) 2L else 1L
        val iConducted = training.conductedBy != ConductedBy.COLLEAGUE
        val handShare = roundDiv(g * (TAX_ONE - ownerTax(training, owners)), TAX_ONE * conductors)
        val earned = if (iConducted) roundDiv(g, conductors) else 0
        val settlement = when {
            mine && training.conductedBy == ConductedBy.SELF -> 0
            mine -> -handShare
            iConducted -> handShare
            else -> 0
        }
        val colleague = if (mine) training.colleagueId else training.ownerColleagueId
        return pay.copy(
            earned = earned,
            accrued = if (mine) g else 0,
            colleagueId = colleague.takeIf { settlement != 0L },
            settlement = settlement,
        )
    }

    /**
     * «Каждый своих» (ТЗ 4.8, решение 31.10.2026): оплаченные дети — мои n₁ и коллеги n₂ ([colleagueKids]),
     * R = G / (n₁ + n₂). Заработано — n₁ × R; начислено клубом — G, если группа моя. Взаиморасчёт по доле налога
     * владельца w(O): в моей группе я отдаю коллеге n₂ × R × (1 − w), в группе коллеги он отдаёт мне n₁ × R × (1 − w);
     * до копейки, половина вверх. Дети коллеги в его же группе мне ничего не дают.
     */
    private fun eachOwn(pay: TrainingPay, training: PayTraining, owners: OwnerSchemes, colleagueKids: Int): TrainingPay {
        val g = pay.amount
        val p = pay.paidClients.toLong()
        val theirs = colleagueKids.toLong().coerceIn(0, p)
        val mineSum = roundDiv(g * (p - theirs), p)
        val theirsSum = g - mineSum
        val keep = TAX_ONE - ownerTax(training, owners)
        val mine = training.owner == Owner.SELF
        val settlement = if (mine) -roundDiv(theirsSum * keep, TAX_ONE) else roundDiv(mineSum * keep, TAX_ONE)
        val colleague = if (mine) training.colleagueId else training.ownerColleagueId
        return pay.copy(
            earned = mineSum,
            accrued = if (mine) g else 0,
            colleagueId = colleague.takeIf { settlement != 0L },
            settlement = settlement,
            colleagueClients = theirs.toInt(),
        )
    }

    /**
     * Деньги месяца [month] (ТЗ 4.6): ступени берутся из версии, действующей 1-го числа; итоговая ступень идёт на все
     * тренировки месяца с `tier_dependent`, а не только на те, что сверх порога. Группы делятся по 4.8 со схемами
     * владельцев [owners]; взаиморасчёт по коллеге — всё, что он должен мне, минус всё, что я должен ему.
     * Доплаты за закрытие СПТ [spt] идут в месяц покупки (4.9), доплаты и удержания [adjustments] — этого месяца (4.10).
     * В прогнозе запланированная группа ждёт столько детей, сколько в среднем было на её последних 4 проведённых
     * (4.12): поэтому в [trainings] можно передавать и прошлые месяцы — считаются только тренировки [month].
     * С долей отмен [cancels] (шаг 3.9щ) запланированных ПТ и сплитов в счётчике и в деньгах прогноза — столько, сколько
     * обычно состоится; ступень прогноза — по такому счётчику. «По расписанию» — без скидки.
     * С [shownOnly] (шаг 5.10в) — прогноз для показа: запланированные типы без [PayType.inForecast] в нём только с
     * отмеченными клиентами, как в «Заработано»; без него — полный прогноз для плана и ступеней.
     */
    fun month(
        month: YearMonth,
        trainings: List<PayTraining>,
        types: List<PayType>,
        rates: List<PayRate>,
        schemes: List<TierScheme>,
        owners: OwnerSchemes = OwnerSchemes(),
        spt: List<SptCase> = emptyList(),
        adjustments: List<PayAdjustment> = emptyList(),
        cancels: CancelShare? = null,
        now: LocalDateTime? = null,
        today: LocalDate? = now?.date,
        shownOnly: Boolean = false,
    ): MonthPay {
        val ofMonth = inMonth(trainings, month)
        val scheme = Versions.activeIn(schemes, month) { it.validFrom }
        val ptIds = ptTypeIds(scheme, types)
        val bonuses = scheme?.activeBonuses.orEmpty()
        val byId = types.associateBy { it.id }
        // Шаг 5.10в: с [shownOnly] запланированные типы без «В прогнозе» идут в прогноз как в факт — только отмеченные.
        val off = { t: PayTraining -> shownOnly && t.status == TrainingStatus.PLANNED && byId[t.typeId]?.inForecast == false }
        val fc = { t: PayTraining -> !off(t) }
        val countForecast = { list: List<PayTraining> -> ptCount(list.filter(fc), ptIds, forecast = true) + ptCount(list.filter(off), ptIds) }
        val n = ptCount(ofMonth, ptIds)
        val nForecast = countForecast(ofMonth)
        val tier = tier(scheme, n)
        val forecastTier = tier(scheme, nForecast)
        val pays = ofMonth.map { pay(it, byId, rates, tier, owners = owners, tierBonuses = bonuses) }
        val sptBonus = SptRules.bonusIn(month, spt, rates)
        val adjusted = adjustments.sumOf { it.amount }
        val adjustedInClub = adjustments.filter { it.inClubAccrual }.sumOf { it.amount }
        val kindOf = { t: PayTraining -> byId[t.typeId]?.kind }
        val expectedOf = { t: PayTraining ->
            if (fc(t) && t.status == TrainingStatus.PLANNED && kindOf(t) == TrainingKind.GROUP) expectedChildren(t, trainings, now) else null
        }
        val forecastPays = ofMonth.map { pay(it, byId, rates, forecastTier, forecast = fc(it), owners = owners, expected = expectedOf(it), tierBonuses = bonuses) }
        val forecast = sptBonus + adjusted + forecastPays.sumOf { it.earned }
        // Прогноз с отменами: запланированные ПТ и сплиты, которые принесут деньги, — со скидкой на обычную долю отмен.
        val discounted = { t: PayTraining -> cancels != null && fc(t) && t.status == TrainingStatus.PLANNED && kindOf(t) in CancelRules.KINDS }
        val plannedPt = ofMonth.count { discounted(it) && it.typeId in ptIds && paidClients(it, forecast = true) > 0 }
        val likelyPtCount = nForecast - plannedPt + (cancels?.keep(plannedPt) ?: plannedPt)
        val likelyTier = tier(scheme, likelyPtCount)
        val likelyPays = if (likelyTier == forecastTier) forecastPays else ofMonth.map {
            pay(it, byId, rates, likelyTier, forecast = fc(it), owners = owners, expected = expectedOf(it), tierBonuses = bonuses)
        }
        // Остаток дня (5.2, шаги 5.3ш и 5.3щ): запланированные — по ступени, до которой доведут сегодняшние ПТ:
        // проведено за месяц плюс запланированные на сегодня. Не переваливаем за порог — по ступени «Заработано».
        val todayPlannedPt = today?.let { day ->
            countForecast(ofMonth.filter { it.status == TrainingStatus.PLANNED && it.start.date == day })
        } ?: 0
        val todayTier = tier(scheme, n + todayPlannedPt)
        val plannedNow = ofMonth.filter { it.status == TrainingStatus.PLANNED }
            .map { pay(it, byId, rates, todayTier, forecast = fc(it), owners = owners, expected = expectedOf(it), tierBonuses = bonuses) }
        val (cut, kept) = ofMonth.zip(likelyPays).partition { (t, _) -> discounted(t) }
        val likely = sptBonus + adjusted + kept.sumOf { it.second.earned } +
            cut.sumOf { it.second.earned }.let { cancels?.keep(it) ?: it }
        val groupChildren = ofMonth.zip(pays)
            .filter { (t, _) -> kindOf(t) == TrainingKind.GROUP && t.conductedBy != ConductedBy.COLLEAGUE }
            .sumOf { (_, pay) -> pay.paidClients - pay.colleagueClients }
        // Часы дежурств — к оплате (шаг 5.44): с «Неполный час — как полный» каждое дежурство до целого часа вверх.
        val duties = ofMonth.zip(pays).filter { (t, _) -> kindOf(t) == TrainingKind.DUTY && t.status == TrainingStatus.DONE }
        val dutyMinutes = duties.sumOf { (t, _) -> paidMinutes(t.durationMin, byId[t.typeId]?.roundUpHours == true) }
        val dutyEarned = duties.sumOf { (_, pay) -> pay.earned }
        return MonthPay(
            month, n, tier, nForecast, forecastTier, pays.sumOf { it.earned } + sptBonus + adjusted, likely, pays,
            accrued = pays.sumOf { it.accrued } + sptBonus + adjustedInClub,
            settlements = settlementsOf(pays),
            groupChildren = groupChildren,
            dutyMinutes = dutyMinutes,
            dutyEarned = dutyEarned,
            sptBonus = sptBonus,
            adjustments = adjusted,
            forecastTrainings = forecastPays,
            forecastAccrued = forecastPays.sumOf { it.accrued } + sptBonus + adjustedInClub,
            forecastSettlements = settlementsOf(forecastPays),
            scheduled = forecast,
            likelyTier = likelyTier,
            cancels = cancels,
            likelyPtCount = likelyPtCount,
            plannedNow = plannedNow,
        )
    }

    /** Взаиморасчёт по каждому коллеге: всё, что он должен мне, минус всё, что я должен ему. */
    private fun settlementsOf(pays: List<TrainingPay>): Map<String, Long> = pays.filter { it.colleagueId != null }
        .groupBy { it.colleagueId!! }
        .mapValues { (_, list) -> list.sumOf { it.settlement } }

    private fun rateOf(typeId: String, training: PayTraining, rates: List<PayRate>): PayRate? =
        Versions.rateFor(rates, typeId, training.locationId, training.start.date, { it.typeId }, { it.locationId }, { it.validFrom })

    /** Половина ставки, половина копейки — вверх: 1 550 ₽ → 775 ₽, 1 ₽ 01 коп. → 51 коп. */
    fun half(amount: Long): Long = roundDiv(amount, 2)

    /** Оплата по часам: минуты / 60 × ставка за час, до копейки, половина вверх. */
    fun perHour(ratePerHour: Long, minutes: Int): Long = roundDiv(ratePerHour * minutes, 60)

    /**
     * Минуты дежурства к оплате (шаг 5.44): с [roundUp] — до целого часа вверх (45 мин → 60, 75 → 120, 60 → 60),
     * без — как есть.
     */
    fun paidMinutes(minutes: Int, roundUp: Boolean): Int =
        if (roundUp && minutes > 0) (minutes + MINUTES_IN_HOUR - 1) / MINUTES_IN_HOUR * MINUTES_IN_HOUR else minutes

    private const val MINUTES_IN_HOUR = 60

    /** Единица доли налога [ownerTax]: десятитысячные доли × десятитысячные НДФЛ. */
    private const val TAX_ONE = 100_000_000L

    /** По скольким последним проведённым тренировкам группы ждать детей в прогнозе (4.12). */
    private const val EXPECTED_FROM_LAST = 4

    /** Деление до целого, половина — от нуля (для положительных — вверх): так округляются деньги до копейки. */
    internal fun roundDiv(a: Long, b: Long): Long = if (a < 0) -roundDiv(-a, b) else (a * 2 + b) / (b * 2)
}
