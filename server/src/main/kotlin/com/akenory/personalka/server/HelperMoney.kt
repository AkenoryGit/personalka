package com.akenory.personalka.server

import com.akenory.personalka.data.db.entity.LocationEntity
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.data.money.SalaryMonthData
import com.akenory.personalka.data.training.FormClient
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.MoneyFormat
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.format.SalaryFormat
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.money.BreakdownLine
import com.akenory.personalka.domain.money.MonthPeriod
import com.akenory.personalka.domain.money.MoveProblem
import com.akenory.personalka.domain.money.PayChanges
import com.akenory.personalka.domain.money.PayTraining
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.SavedRate
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.domain.money.TierRules
import com.akenory.personalka.domain.money.TierScheme
import com.akenory.personalka.domain.money.Versions
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.math.BigDecimal

// Зарплата и ставки для помощника (шаг 5.61). Считает и пишет приложение — SalaryRepository и RatesRepository; здесь
// только разбор запроса, проверка «поняли ли мы файл» и ответ. Деньги в ответах и запросах — рубли, внутри — копейки.

internal const val MONEY_INSTRUCTIONS =
    "Деньги — в рублях. Суммы не считайте сами: get_salary считает ровно как приложение. " +
        "Новые ставки или бонусная система из файла: get_rates — что есть сейчас, затем save_rates без confirm_code — он ничего не пишет, а возвращает «было → станет». " +
        "Покажите это тренеру таблицей и только после его согласия повторите тот же запрос с confirm_code. " +
        "Приложение умеет: сумму за тренировку, клиента или час, ступени по числу ПТ за месяц и прибавку к каждой ПТ месяца. " +
        "Чего оно не умеет (проценты, оклад, разовые премии) или что в файле неясно — не подгоняйте и не угадывайте, скажите тренеру. "

private val BONUSES = listOf("tiers", "own", "none")
private const val DETAILS_DAYS = 62
private const val MONTHS_MAX = 12

private const val AMOUNTS_ABOUT =
    "Новые ставки и бонусная система с даты from; всё до неё остаётся как было. Передавайте только то, что меняется, — остальное сохранится. " +
        "Ступени (tiers) меняются только с 1-го числа и действуют на все ПТ месяца; bonus ступени — прибавка к базовой ставке, а не к предыдущей ступени. " +
        "Если в файле даны готовые суммы по ступеням (1080 / 1120 / 1150), то amount — первая, а прибавки — разница с ней: 40, 70. " +
        "Без confirm_code ничего не записывает: возвращает «было → станет», предупреждения и confirm_code. Повторите тот же запрос с ним после согласия тренера."

internal fun moneyTools(client: suspend HelperDevice.(String) -> FormClient): List<Tool> = listOf(
    Tool(
        "get_salary", "Зарплата",
        "Считает заработок так же, как приложение. Без полей — текущий месяц: earned — уже заработано, forecast — ожидается за месяц с учётом обычной доли отмен, план, ступень, из чего сложилось, выплаты. " +
            "from и to — за дни (до $MONTHS_MAX месяцев), year — по месяцам года. client — только тренировки этого клиента. details=true — ещё и список тренировок с суммами (до $DETAILS_DAYS дней).",
        Effect.READ,
        Schema().apply {
            text("month", "Месяц ГГГГ-ММ"); date("from", "Первый день вместо month"); date("to", "Последний день"); int("year", "Год вместо month")
            text("client", "Клиент: фамилия и имя или id"); flag("details", "Список тренировок с суммами")
        }.json(),
    ) { a -> salary(a, client) },
    Tool(
        "get_rates", "Ставки и бонусы",
        "Какие ставки и бонусная система действуют в день date (по умолчанию — сегодня) и все изменения по датам, включая будущие. Отсюда берите названия видов тренировок и мест для save_rates.",
        Effect.READ,
        Schema().apply { date("date", "На какой день") }.json(),
    ) { a -> rates(a.date("date") ?: today()) },
    Tool(
        "save_rates", "Внести ставки и бонусы с даты", AMOUNTS_ABOUT, Effect.CHANGE,
        Schema().apply {
            date("from", "С какого дня действует", true)
            objects("rates", "Ставки по видам тренировок и местам") {
                text("type", "Вид тренировки", true); text("place", "Место; не указано — все места"); number("amount", "Базовая ставка, ₽; не указана — прежняя")
                choice("bonus", "tiers — общая прибавка по ступеням, own — своя (own_bonuses), none — без прибавки; не указано — как раньше", BONUSES)
                numbers("own_bonuses", "Своя прибавка к базовой ставке на ступенях 2, 3, …, ₽"); number("spt_bonus", "Доплата за покупку блока после стартовой, ₽")
            }
            objects("tiers", "Общая бонусная система целиком: ступени после первой") {
                int("from_pt", "С какой ПТ за месяц начинается ступень", true); number("bonus", "Прибавка к каждой ПТ месяца на этой ступени, ₽", true)
            }
            list("pt_types", "Полный список видов, которые считаются как ПТ; не указан — как раньше")
            flag("tiers_off", "true — ступеней больше нет, всем базовая ставка")
            text("confirm_code", "Код из предпросмотра — только после согласия тренера")
        }.json(),
    ) { a -> saveRates(a) },
    Tool(
        "change_rates_date", "Перенести или удалить условия",
        "Условия оплаты, которые начинаются в день date (список — в get_rates): move — начнут действовать с to, delete — удалить, снова действуют прежние. Без confirm_code только показывает, что изменится.",
        Effect.DELETE,
        Schema().apply {
            date("date", "С какого дня действуют сейчас", true); choice("action", "Что сделать", listOf("move", "delete"), true); date("to", "Новая дата для move")
            text("confirm_code", "Код из предпросмотра — только после согласия тренера")
        }.json(),
    ) { a -> changeDate(a) },
)

private fun HelperDevice.today(): LocalDate = ClubTime.today(now())

private fun rub(kopecks: Long): JsonPrimitive = if (kopecks % 100 == 0L) JsonPrimitive(kopecks / 100) else JsonPrimitive(BigDecimal.valueOf(kopecks, 2))
private fun JsonObjectBuilder.rub(name: String, kopecks: Long?) = kopecks?.let { put(name, rub(it)) }

/** Неразрывные пробелы экрана помощнику не нужны. */
private fun plain(text: String) = text.replace('\u00A0', ' ').replace('\u202F', ' ').replace('\u2009', ' ')
private fun JsonArrayBuilder.line(text: String) = add(plain(text))

private fun Args.money(name: String): Long? = text(name)?.ifEmpty { null }?.let { sum(name, it) }
private fun sum(name: String, text: String): Long = RateRules.money(text) ?: refuse("«$name» — сумма в рублях от 0 до ${RateRules.MAX_AMOUNT / 100}")
private fun Args.month(name: String): YearMonth? =
    text(name)?.ifEmpty { null }?.let { runCatching { YearMonth.parse(it) }.getOrNull() ?: refuse("«$name» — месяц ГГГГ-ММ") }

// --- Зарплата ---

private suspend fun HelperDevice.salary(a: Args, client: suspend HelperDevice.(String) -> FormClient): JsonObject {
    val today = today()
    if (listOf("month", "from", "year").count(a::has) > 1 || (a.has("to") && !a.has("from"))) refuse("Нужно что-то одно: month, from и to или year")
    val who = a.text("client")?.ifEmpty { null }?.let { client(it) }
    a.int("year")?.let { year ->
        if (who != null || a.flag("details")) refuse("По году — только итоги месяцев; для клиента и списка тренировок укажите month или from и to")
        return year(year, today)
    }
    val month = a.month("month") ?: today.yearMonth
    val days = a.date("from")
    val from = days ?: month.firstDay
    val to = if (days == null) month.lastDay else a.date("to") ?: days
    if (to < from) refuse("«to» раньше «from»")
    if (from.plus(MONTHS_MAX, DateTimeUnit.MONTH) <= to) refuse("Период — не больше $MONTHS_MAX месяцев")
    if (a.flag("details") && from.daysUntil(to) > DETAILS_DAYS) refuse("Список тренировок — не больше чем за $DETAILS_DAYS дней")
    val data = settings.months.period(from, to, today).first()
    val list = if (who != null || a.flag("details")) trainings(data.months, from, to, who?.id) else emptyList()
    return buildJsonObject {
        when {
            who != null -> {
                put("client", who.name.full); put("from", from.toString()); put("to", to.toString())
                put("trainings", list.size)
                rub("earned", list.sumOf { it.earned })
                rub("expected", list.sumOf { it.expected })
                put("note", "earned — по проведённым, expected — запланированные, если состоятся. У сплита и группы — сумма за всю тренировку, а не доля клиента")
            }
            days == null -> monthly(data.months.single())
            else -> {
                put("from", from.toString()); put("to", to.toString())
                rub("earned", data.view.total)
                rub("expected", data.months.sumOf { m -> m.planned(from, to) })
                put("note", "earned — по проведённым, expected — запланированные в эти дни, если все состоятся")
                putJsonArray("months") { data.view.parts.forEach { p -> addJsonObject { put("month", p.month.toString()); rub("earned", p.earned); put("tier", p.tier) } } }
                lines(data.months.first(), data.view.breakdown)
                putJsonArray("adjustments") {
                    data.view.adjustments.forEach { (month, item) ->
                        val entity = item.adjustment?.let { i -> data.months.first { it.view.month == month }.adjustments.getOrNull(i) }
                        addJsonObject { put("date", item.date.toString()); rub("amount", item.amount); put("comment", entity?.comment.orEmpty()) }
                    }
                }
                val direct = data.months.mapNotNull { it.direct }.sumOf { d ->
                    val ids = inside(d.input.trainings, from, to)
                    d.pay.trainings.filter { it.trainingId in ids }.sumOf { it.earned }
                }
                if (direct != 0L) rub("direct_from_clients", direct)
            }
        }
        if (a.flag("details")) putJsonArray("list") {
            list.forEach { t ->
                addJsonObject {
                    put("training_id", t.id); put("start", t.start); put("title", t.title); put("type", t.type); put("place", t.place); put("status", t.status)
                    if (t.expected != 0L) rub("expected", t.expected) else rub("earned", t.earned)
                    if (t.missing) put("no_rate", true)
                    if (t.direct) put("direct_from_client", true)
                }
            }
        }
        if (settings.rates.rates.first().isEmpty()) put("warning", "Ставки в приложении ещё не внесены, поэтому сумм нет")
    }
}

private class Paid(
    val id: String, val start: String, val title: String, val type: String, val place: String, val status: String, val earned: Long, val expected: Long, val missing: Boolean, val direct: Boolean,
)

private fun inside(trainings: List<PayTraining>, from: LocalDate, to: LocalDate): Set<String> =
    trainings.filter { it.start.date in from..to }.map { it.id }.toSet()

/** Запланированное с [from] по [to] без скидки на отмены: по ступени, до которой доведёт расписание. */
private fun SalaryMonthData.planned(from: LocalDate, to: LocalDate): Long {
    val done = view.pay.trainings.filter { it.earned != 0L }.map { it.trainingId }.toSet()
    val ids = inside(input!!.trainings.filter { it.status == TrainingStatus.PLANNED }, from, to)
    return view.shown.forecastTrainings.filter { it.trainingId in ids && it.trainingId !in done }.sumOf { it.earned }
}

private suspend fun HelperDevice.trainings(months: List<SalaryMonthData>, from: LocalDate, to: LocalDate, clientId: String?): List<Paid> {
    val own = clientId?.let { id -> clients.trainings(id).first().map { it.training.id }.toSet() }
    val club = months.flatMap { it.view.pay.trainings }.associateBy { it.trainingId }
    val ahead = months.flatMap { it.view.shown.forecastTrainings }.associateBy { it.trainingId }
    val direct = months.flatMap { it.direct?.pay?.trainings.orEmpty() }.associateBy { it.trainingId }
    val directAhead = months.flatMap { it.direct?.pay?.forecastTrainings.orEmpty() }.associateBy { it.trainingId }
    return calendar.trainings(from, to.plus(1, DateTimeUnit.DAY)).first().filter { own == null || it.id in own }.sortedBy { it.start }.map { t ->
        val pay = club[t.id] ?: direct[t.id]
        val earned = pay?.earned ?: 0
        val planned = !t.cancelled && !t.done
        Paid(
            t.id, t.start.toString(), t.title, t.typeName, t.placeShort, if (t.cancelled) "cancelled" else if (t.done) "done" else "planned", earned,
            if (planned && earned == 0L) (ahead[t.id] ?: directAhead[t.id])?.earned ?: 0 else 0, pay?.rateMissing == true, t.id in direct,
        )
    }
}

private fun JsonObjectBuilder.monthly(d: SalaryMonthData) {
    val v = d.view
    put("month", v.month.toString())
    put("state", when (v.period) { MonthPeriod.PAST -> "прошедший"; MonthPeriod.CURRENT -> "идёт"; MonthPeriod.FUTURE -> "впереди" })
    if (v.closed) put("checked", true)
    rub("earned", v.pay.earned)
    if (v.hasForecast) rub("forecast", v.shown.forecast)
    v.plan?.let { rub("plan", it); put("plan_percent", v.percent); if (v.hasForecast) put("plan_percent_forecast", v.shownPercent) }
    v.today?.let { putJsonObject("today") { rub("earned", it); rub("ahead", v.todayAhead) } }
    v.tiers?.let { t ->
        putJsonObject("tiers") {
            put("pt_done", t.count); put("tier", t.tier)
            if (v.hasForecast) { put("pt_scheduled", t.forecastCount); put("tier_by_schedule", t.forecastTier) }
            put("next_tier_from_pt", t.nextFrom); put("pt_left_to_next", t.toNext); rub("next_adds_per_pt", t.perPt)
        }
    }
    lines(d, v.breakdown)
    if (d.adjustments.isNotEmpty()) putJsonArray("adjustments") { d.adjustments.forEach { x -> addJsonObject { rub("amount", x.amount); put("comment", x.comment) } } }
    val payout = if (v.period == MonthPeriod.FUTURE) v.forecastPayout else v.payout
    if (payout.payouts.isNotEmpty()) putJsonArray(if (v.period == MonthPeriod.FUTURE) "payouts_by_schedule" else "payouts") {
        payout.payouts.forEach { p -> addJsonObject { put("what", SalaryFormat.payout(p.kind)); put("date", p.date.toString()); rub("amount", p.amount) } }
    }
    if (d.payTypes && payout.ndfl != 0L) rub("tax", payout.ndfl)
    rub("on_hand", v.totals.onHand)
    if (v.hasForecast) rub("on_hand_by_schedule", v.forecastOnHand)
    if (v.colleagues.isNotEmpty()) putJsonArray("colleagues") {
        v.colleagues.forEach { s ->
            addJsonObject { put("what", SalaryFormat.settlement(d.colleagues[s.colleagueId] ?: "Коллега", s.total)); rub("amount", kotlin.math.abs(s.total)); put("settled", s.isSettled) }
        }
    }
    d.direct?.let { putJsonObject("direct_from_clients") { rub("earned", it.earned); rub("ahead", it.ahead); put("trainings", it.held) } }
    v.pay.missingRate.size.takeIf { it > 0 }?.let { put("trainings_without_rate", it) }
    v.work?.let { putJsonObject("work") { put("hours_per_week", it.perWeek); rub("per_hour", it.perHour) } }
}

private fun JsonObjectBuilder.lines(d: SalaryMonthData, list: List<BreakdownLine>) = putJsonArray("lines") {
    list.forEach { x ->
        addJsonObject {
            put("what", plain(SalaryFormat.lineTitle(x, d.types[x.typeId]?.name ?: "Тренировка", d.places[x.locationId]?.shortName ?: "")))
            put("how", plain(SalaryFormat.lineNote(x, x.colleagueId?.let { d.colleagues[it] })))
            if (x.count > 0) put("trainings", x.count)
            rub("amount", x.amount)
        }
    }
}

private suspend fun HelperDevice.year(year: Int, today: LocalDate): JsonObject {
    val y = settings.months.year(year, today).first()
    return buildJsonObject {
        put("year", year); rub("earned", y.earned); rub("on_hand", y.onHand); put("pt", y.ptCount)
        if (y.planMonths > 0) put("plan_met", "${y.planMetMonths} из ${y.planMonths} месяцев")
        putJsonArray("months") {
            y.rows.forEach { r ->
                addJsonObject {
                    put("month", r.month.toString()); rub("earned", r.earned); rub("forecast", r.forecast); rub("plan", r.plan); put("plan_percent", r.percent); rub("on_hand", r.onHand)
                    put("pt", r.ptCount); if (r.groupChildren > 0) put("group_children", r.groupChildren); if (r.dutyMinutes > 0) put("duty_hours", r.dutyMinutes / 60.0)
                }
            }
        }
    }
}

// --- Ставки ---

/** Всё, что нужно для ставок: виды и места в порядке тренера, все версии ставок и ступеней. */
private class Terms(val types: List<TrainingTypeEntity>, val places: List<LocationEntity>, val rates: List<SavedRate>, val tiers: List<TierScheme>) {
    fun own(typeId: String) = rates.filter { it.rate.typeId == typeId }

    /** Места вида: дежурство — одна ставка на все; остальные — действующие места и, если такая ставка есть, «любое место». */
    fun slots(type: TrainingTypeEntity): List<String?> = when {
        !RateRules.perPlace(type.kind) || places.isEmpty() -> listOf(null)
        else -> places.map { it.id } + if (own(type.id).any { it.rate.locationId == null }) listOf(null) else emptyList()
    }

    fun active(typeId: String, placeId: String?, date: LocalDate) = RateRules.activeAt(own(typeId), placeId, date)
    fun scheme(date: LocalDate): TierScheme? = Versions.activeIn(tiers, date.yearMonth) { it.validFrom }
    fun type(id: String) = types.firstOrNull { it.id == id }?.name ?: "Вид в архиве"
    fun cell(typeId: String, placeId: String?) = type(typeId) + (placeId?.let { id -> " · " + (places.firstOrNull { it.id == id }?.shortName ?: "место в архиве") } ?: "")
    fun ptNames(ids: Set<String>) = types.filter { it.id in ids }.joinToString { it.name }
}

private suspend fun HelperDevice.terms(): Terms = Terms(
    settings.types.first().filter { !it.archived }, settings.places.first().filter { !it.archived }, settings.rates.rates.first(), settings.rates.tiers.first(),
)

/** Как вид получает прибавку: общая из ступеней, своя, никакой. */
private fun bonusOf(type: TrainingTypeEntity, a: RateAmounts): String = when {
    !type.tierDependent -> "none"
    a.fromTiers -> "tiers"
    a.bonuses.orEmpty().any { it != null && it != 0L } -> "own"
    else -> "none"
}

private fun Terms.sums(type: TrainingTypeEntity, a: RateAmounts, scheme: TierScheme?): List<Long> {
    val thresholds = scheme?.takeIf { it.enabled }?.thresholds.orEmpty()
    if (bonusOf(type, a) == "none" || thresholds.isEmpty()) return listOf(a.t1)
    val bonuses = a.bonuses ?: scheme!!.activeBonuses
    return (1..thresholds.size + 1).map { a.t1 + TierRules.bonus(bonuses, it) }
}

private fun unit(type: TrainingTypeEntity) = if (type.payUnit == PayUnit.PER_SESSION) "за тренировку" else plain(RateFormat.unit(type.payUnit)).trim()

private suspend fun HelperDevice.rates(date: LocalDate): JsonObject {
    val t = terms()
    val scheme = t.scheme(date)
    return buildJsonObject {
        put("date", date.toString())
        putJsonArray("rates") {
            t.types.forEach { type ->
                t.slots(type).forEach { place ->
                    val rate = t.active(type.id, place, date) ?: t.active(type.id, null, date)
                    if (rate != null || place != null || t.slots(type).size == 1) addJsonObject {
                        put("type", type.name); put("short", type.shortName); put("place", if (place == null) "любое" else t.places.first { it.id == place }.shortName); put("unit", unit(type))
                        if (rate == null) {
                            put("amount", "нет ставки")
                        } else {
                            rub("amount", rate.amounts.t1); put("bonus", bonusOf(type, rate.amounts))
                            val sums = t.sums(type, rate.amounts, scheme)
                            if (sums.size > 1) putJsonArray("by_tier") { sums.forEach { add(rub(it)) } }
                            rub("spt_bonus", rate.amounts.sptBonus); put("since", rate.rate.validFrom.toString())
                        }
                        if (type.paidDirect) put("paid_by_client", true)
                    }
                }
            }
        }
        if (scheme?.enabled == true) {
            putJsonObject("tiers") {
                put("since", scheme.validFrom.toString())
                putJsonArray("tiers") { scheme.thresholds.forEachIndexed { i, from -> addJsonObject { put("tier", i + 2); put("from_pt", from); rub("bonus", TierRules.bonus(scheme.bonuses, i + 2)) } } }
                put("pt_types", t.ptNames(scheme.ptTypeIds))
            }
        } else {
            put("tiers", "ступеней нет: базовая ставка при любом числе ПТ")
        }
        putJsonArray("changes") {
            PayChanges.list(t.rates, t.tiers).forEach { c ->
                addJsonObject { put("from", c.date.toString()); put("upcoming", c.date > today()); put("types", c.typeIds.joinToString { t.type(it) }); put("tiers_changed", c.tiers) }
            }
        }
    }
}

private suspend fun HelperDevice.saveRates(a: Args): JsonObject {
    val from = a.needDate("from")
    if (from.year !in 2000..2100) refuse("«from» — проверьте год")
    val t = terms()
    val asked = a.objects("rates")
    val tiers = tierDraft(a, t, from)
    if (asked.isEmpty() && tiers == null) refuse("Нужны rates, tiers, pt_types или tiers_off")
    val named = a.has("tiers") && tiers!!.bonuses.any { it != null && it != 0L }
    val warnings = mutableListOf<String>()

    val cells = LinkedHashMap<Pair<String, String?>, RateAmounts>()
    val exact = HashSet<Pair<String, String?>>()
    val turnOn = LinkedHashSet<String>()
    for (x in asked) {
        (x.json.keys - RATE_FIELDS).firstOrNull()?.let { refuse("В rates поля «$it» нет. Есть: ${RATE_FIELDS.joinToString()}") }
        val type = t.typeBy(x.need("type"))
        val own = x.numbers("own_bonuses")
        val mode = x.choice("bonus", BONUSES.associateWith { it }) ?: if (own != null) "own" else null
        if ((mode == "own") != (own != null)) refuse("«${type.name}»: own_bonuses нужны вместе с bonus=own")
        if (own != null && own.size !in 1..TierRules.MAX_THRESHOLDS) refuse("«${type.name}»: в own_bonuses от 1 до ${TierRules.MAX_THRESHOLDS} сумм")
        if (x.has("spt_bonus") && type.kind != TrainingKind.SPT) refuse("«${type.name}»: spt_bonus бывает только у стартовой тренировки")
        val place = x.text("place")?.ifEmpty { null }
        if (place != null && !RateRules.perPlace(type.kind)) refuse("«${type.name}»: у дежурства одна ставка на все места, place не нужен")
        val slots = if (place != null) listOf(t.place(place)) else t.slots(type).filter { it != null || t.places.isEmpty() || !RateRules.perPlace(type.kind) }
        for (slot in slots) {
            val key = type.id to slot
            if (key in exact && place == null) continue
            if (key in cells && (place == null || key in exact)) refuse("«${t.cell(type.id, slot)}» указано дважды")
            if (place != null) exact += key
            val current = (t.active(type.id, slot, from) ?: t.active(type.id, null, from))?.amounts
            val like = current ?: t.own(type.id).map { it.rate.locationId }.distinct().firstNotNullOfOrNull { t.active(type.id, it, from) }?.amounts
            if (mode == null && named && like != null && bonusOf(type, like) == "own") {
                refuse("«${type.name}» сейчас получает свою прибавку, а не общую. Спросите тренера и укажите bonus: tiers — новая общая прибавка, own — своя (с own_bonuses), none — без прибавки. Пока ничего не изменено")
            }
            val base = x.money("amount") ?: current?.t1 ?: refuse("«${t.cell(type.id, slot)}»: ставки ещё нет, нужна amount")
            val bonuses = when (mode) {
                "tiers" -> null
                "own" -> own
                "none" -> emptyList()
                else -> if (like != null) like.bonuses else if (type.tierDependent) null else emptyList()
            }
            cells[key] = RateAmounts(base, bonuses, x.money("spt_bonus") ?: current?.sptBonus)
        }
        if ((mode == "tiers" || mode == "own") && !type.tierDependent) turnOn += type.id
    }

    // Что останется без новой прибавки — видно в предпросмотре словами, а не только по отсутствию строки.
    if (named) {
        val left = t.types.filter { type -> cells.keys.none { it.first == type.id } && t.slots(type).any { s -> t.active(type.id, s, from)?.let { bonusOf(type, it.amounts) } == "own" } }
        if (left.isNotEmpty()) warnings += "Своя прибавка, новая общая их не коснётся: ${left.joinToString { it.name }}"
        val none = t.types.filter { it.id in tiers!!.ptTypeIds }.filter { type ->
            val mine = cells.filterKeys { it.first == type.id }.values.ifEmpty { t.slots(type).mapNotNull { s -> t.active(type.id, s, from)?.amounts } }
            mine.isNotEmpty() && mine.none { it.fromTiers || it.bonuses.orEmpty().any { b -> b != null } }
        }
        if (none.isNotEmpty()) warnings += "Считаются как ПТ, но прибавку не получают: ${none.joinToString { it.name }}"
    }
    if (PayChanges.of(from, t.rates, t.tiers).let { it.typeIds.isNotEmpty() || it.tiers }) warnings += "С этой даты условия уже внесены — они будут исправлены"
    val later = cells.keys.mapNotNull { (type, place) -> t.own(type).filter { it.rate.locationId == place && it.rate.validFrom > from }.minByOrNull { it.rate.validFrom }?.let { "${t.cell(type, place)} с ${DateFormat.full(it.rate.validFrom)}" } }
    if (later.isNotEmpty()) warnings += "Дальше уже внесены другие ставки, они останутся: ${later.joinToString()}"
    if (tiers != null) t.tiers.filter { it.validFrom > from }.minByOrNull { it.validFrom }?.let { warnings += "С ${DateFormat.full(it.validFrom)} уже внесены другие ступени, они останутся" }
    val missing = t.types.filter { type -> t.own(type.id).isEmpty() && cells.keys.none { it.first == type.id } }
    if (missing.isNotEmpty()) warnings += "Ставок нет и не указано: ${missing.joinToString { it.name }}"

    return applied(a, from, from, "Условия оплаты с ${DateFormat.full(from)}", warnings) {
        turnOn.forEach { id ->
            settings.rates.saveBonus(id, from, true)
            // Отметка «получает бонус» — у вида целиком: места, о которых не говорили, и более поздние условия остаются как были.
            settings.rates.rates.first().filter { it.rate.typeId == id && (it.rate.validFrom > from || it.rate.validFrom == from && (id to it.rate.locationId) !in cells) }
                .groupBy { it.rate.validFrom }.forEach { (date, list) ->
                    settings.rates.saveRates(id, date, list.associate { it.rate.locationId to (t.active(id, it.rate.locationId, date)?.amounts ?: it.amounts.copy(bonuses = emptyList())) })
                }
        }
        cells.entries.groupBy { it.key.first }.forEach { (id, list) -> settings.rates.saveRates(id, from, list.associate { it.key.second to it.value }) }
        if (tiers != null) settings.rates.saveTiers(from.yearMonth, tiers)
    }
}

private val RATE_FIELDS = setOf("type", "place", "amount", "bonus", "own_bonuses", "spt_bonus")
private val TIER_FIELDS = setOf("from_pt", "bonus")

private fun Args.numbers(name: String): List<Long>? = list(name)?.map { sum(name, it) }

private fun Terms.typeBy(query: String): TrainingTypeEntity =
    types.singleOrNull { words(it.shortName) == words(query) } ?: pick("Вид тренировки", query, types, { it.id }, { it.name })

private fun Terms.place(query: String): String = (places.singleOrNull { words(it.shortName) == words(query) } ?: pick("Место", query, places, { it.id }, { it.name })).id

/** Ступени из запроса; о них не говорили или всё совпало — `null`. */
private fun tierDraft(a: Args, t: Terms, from: LocalDate): TierDraft? {
    val off = a.flag("tiers_off")
    if (!off && !a.has("tiers") && !a.has("pt_types")) return null
    if (!PayChanges.tiersEditable(from)) refuse("Ступени и виды, которые считаются как ПТ, меняются только с 1-го числа месяца: ставки можно внести с ${DateFormat.full(from)}, а ступени — отдельно с 1-го")
    val was = RateRules.tierDraft(t.tiers, from.yearMonth, t.types.filter { it.countsTowardPt }.map { it.id }.toSet())
    if (off) {
        if (a.has("tiers")) refuse("Либо tiers, либо tiers_off")
        return was.copy(enabled = false).takeIf { t.scheme(from)?.enabled == true }
    }
    val rows = a.objects("tiers").onEach { x -> (x.json.keys - TIER_FIELDS).firstOrNull()?.let { refuse("В tiers поля «$it» нет. Есть: ${TIER_FIELDS.joinToString()}") } }
        .map { (it.int("from_pt") ?: refuse("В tiers не хватает «from_pt»")) to (it.money("bonus") ?: refuse("В tiers не хватает «bonus»")) }.sortedBy { it.first }
    if (a.has("tiers")) {
        if (rows.size > TierRules.MAX_THRESHOLDS) refuse("Ступеней после первой — не больше ${TierRules.MAX_THRESHOLDS}")
        RateRules.tierProblem(rows.map { it.first.takeIf { n -> n in 2..RateRules.MAX_TIER_FROM } })?.let { refuse("$it. Первая ступень (с 1-й ПТ, без прибавки) в tiers не нужна") }
    } else if (t.scheme(from)?.enabled != true) {
        refuse("Ступеней сейчас нет — вместе с pt_types нужны tiers")
    }
    val types = a.list("pt_types")?.map { t.typeBy(it).id }?.toSet() ?: was.ptTypeIds
    if (types.isEmpty()) refuse("Какие виды тренировок считаются как ПТ? Укажите pt_types")
    val draft = if (a.has("tiers")) TierDraft(true, rows.map { it.first }, types, rows.map { it.second }) else was.copy(ptTypeIds = types)
    return draft.takeIf { t.scheme(from) == null || it != was }
}

private suspend fun HelperDevice.changeDate(a: Args): JsonObject {
    val date = a.needDate("date")
    val t = terms()
    val change = PayChanges.of(date, t.rates, t.tiers)
    if (change.typeIds.isEmpty() && !change.tiers) refuse("С ${DateFormat.full(date)} условия не начинаются. Есть: ${PayChanges.list(t.rates, t.tiers).joinToString { it.date.toString() }}")
    if (a.need("action") == "delete") {
        val orphans = PayChanges.orphans(date, t.rates).map { t.cell(it.first, it.second) }
        return applied(a, date, date, "Условия с ${DateFormat.full(date)} удалены, действуют прежние", listOfNotNull(orphans.takeIf { it.isNotEmpty() }?.let(RateFormat::orphans))) { settings.rates.deleteChange(date) }
    }
    if (a.need("action") != "move") refuse("«action» — move или delete")
    val to = a.needDate("to")
    if (to == date) refuse("Условия и так с этой даты")
    when (val problem = PayChanges.moveProblem(date, to, t.rates, t.tiers)) {
        null -> Unit
        MoveProblem.TiersNotFirst -> refuse(RateFormat.TIERS_NOT_FIRST)
        MoveProblem.TiersBusy -> refuse(plain(RateFormat.tiersBusy(to)))
        is MoveProblem.Busy -> refuse(plain(RateFormat.busy(to, t.cell(problem.typeId, problem.placeId))))
    }
    return applied(a, minOf(date, to), maxOf(date, to), "Условия с ${DateFormat.full(date)} перенесены на ${DateFormat.full(to)}", emptyList()) { settings.rates.moveChange(date, to) }
}

// --- «Было → станет» ---

/** Условия на день строками: ключ — «вид · место», значение — что за тренировку. */
private class Look(val rates: Map<String, String>, val tiers: String, val months: Map<YearMonth, Money>)
private data class Money(val earned: Long, val forecast: Long?, val direct: Long, val checked: Boolean)

private suspend fun HelperDevice.look(on: LocalDate, months: List<YearMonth>): Look {
    val t = terms()
    val scheme = t.scheme(on)
    val rows = t.types.flatMap { type ->
        t.slots(type).mapNotNull { place ->
            val rate = t.active(type.id, place, on) ?: if (place == null) return@mapNotNull null else t.active(type.id, null, on)
            val text = rate?.amounts?.let { x ->
                val sums = t.sums(type, x, scheme).joinToString(" / ") { MoneyFormat.amount(it) } + " ₽ " + unit(type)
                val kind = when (bonusOf(type, x)) { "tiers" -> if (scheme?.enabled == true) ", общая прибавка по ступеням" else ""; "own" -> ", своя прибавка"; else -> "" }
                plain(sums + kind + (x.sptBonus?.let { ", за покупку блока +${MoneyFormat.rub(it)}" } ?: ""))
            }
            t.cell(type.id, place) to (text ?: "нет ставки")
        }
    }.toMap()
    val tiers = if (scheme?.enabled != true) {
        "ступеней нет"
    } else {
        plain(scheme.thresholds.indices.joinToString { "с ${scheme.thresholds[it]}-й ПТ +${MoneyFormat.rub(TierRules.bonus(scheme.bonuses, it + 2))}" } + "; считаются: ${t.ptNames(scheme.ptTypeIds)}")
    }
    val money = settings.months.monthsData(months, today()).first().associate { d ->
        d.view.month to Money(d.view.pay.earned, d.view.shown.forecast.takeIf { d.view.hasForecast }, d.direct?.earned ?: 0, d.view.closed)
    }
    return Look(rows, tiers, money)
}

/**
 * Записать [write] и ответить, что изменилось в день [on] и в деньгах месяцев с его месяца. Без верного `confirm_code`
 * запись тут же отменяется ([HelperPreview]): предпросмотр — это настоящая запись, поэтому не расходится с ней. Код —
 * отпечаток запроса и разницы: другой запрос или условия, изменённые за это время на телефоне, требуют нового согласия.
 */
private suspend fun HelperDevice.applied(a: Args, on: LocalDate, until: LocalDate, done: String, warnings: List<String>, write: suspend () -> Unit): JsonObject {
    val today = today()
    val last = maxOf(until.yearMonth, today.yearMonth.takeIf { on <= today } ?: on.yearMonth)
    val all = generateSequence(on.yearMonth) { it.firstDay.plus(1, DateTimeUnit.MONTH).yearMonth }.takeWhile { it <= last }.toList()
    val months = all.takeLast(MONTHS_MAX)
    val before = look(on, months)
    val versions = terms().let { it.rates to it.tiers }
    write()
    val after = look(on, months)
    val rows = (before.rates.keys + after.rates.keys).filter { before.rates[it] != after.rates[it] }
    if (terms().let { it.rates to it.tiers } == versions || (rows.isEmpty() && before.tiers == after.tiers && a.has("from"))) {
        throw HelperPreview(buildJsonObject { put("result", "Менять нечего: с ${DateFormat.full(on)} и так действуют эти условия"); put("saved", false) })
    }
    val code = Helper.digest(
        JsonObject(a.json - "confirm_code").toString() + rows.joinToString { "$it:${before.rates[it]}:${after.rates[it]}" } + before.tiers + after.tiers,
    ).take(4).joinToString("") { "%02x".format(it) }
    val sent = a.text("confirm_code")?.ifEmpty { null }
    val saved = sent == code
    val notes = buildList {
        if (on <= today) {
            add("Дата уже наступила: заработок пересчитается с ${DateFormat.monthGenitive(on)} ${on.year}")
            before.months.filterValues { it.checked }.keys.takeIf { it.isNotEmpty() }?.let { add("Среди них месяцы с отметкой «сверен»: ${it.joinToString()}") }
            if (all.size > months.size) add("Показаны последние $MONTHS_MAX месяцев, пересчитаются и более ранние")
        }
        addAll(warnings)
    }
    val answer = buildJsonObject {
        put("result", if (saved) done else (if (sent == null) "" else "Код не подошёл: запрос или условия изменились. ") + "Предпросмотр, ничего не записано. Покажите тренеру и после согласия повторите тот же запрос с confirm_code")
        put("saved", saved)
        if (!saved) put("confirm_code", code)
        put("date", on.toString())
        putJsonArray("rates") { rows.forEach { r -> addJsonObject { put("what", r); put("was", before.rates[r] ?: "нет ставки"); put("now", after.rates[r] ?: "нет ставки") } } }
        if (before.tiers != after.tiers) putJsonObject("tiers") { put("was", before.tiers); put("now", after.tiers) }
        putJsonArray("money") {
            months.filter { before.months[it] != after.months[it] }.forEach { m ->
                val x = before.months.getValue(m)
                val y = after.months.getValue(m)
                addJsonObject {
                    put("month", m.toString())
                    if (x.earned != y.earned) { rub("earned_was", x.earned); rub("earned_now", y.earned) }
                    if (x.forecast != y.forecast) { rub("forecast_was", x.forecast); rub("forecast_now", y.forecast) }
                    if (x.direct != y.direct) { rub("direct_was", x.direct); rub("direct_now", y.direct) }
                }
            }
        }
        if (notes.isNotEmpty()) putJsonArray("warnings") { notes.forEach { line(it) } }
    }
    return if (saved) answer else throw HelperPreview(answer)
}
