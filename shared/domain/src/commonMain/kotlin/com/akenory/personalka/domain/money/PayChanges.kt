package com.akenory.personalka.domain.money

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

// «Изменения оплаты» в «Ставках и ступенях» (ТЗ 5.16, шаг 5.50, просьба Дмитрия 09.12.2026): новые условия вносятся
// заранее с даты, их можно поправить, перенести или удалить; старые остаются. Отдельной записи «изменения» нет:
// изменение — все версии ставок и ступеней, которые начинаются в один день.

/**
 * Изменение оплаты с даты [date]: типы с новой ставкой в этот день ([typeIds], по порядку ставок) и меняются ли
 * ступени ([tiers]).
 */
data class PayChange(val date: LocalDate, val typeIds: List<String>, val tiers: Boolean)

/** Почему изменение не переносится на дату. */
sealed interface MoveProblem {
    /** На новой дате у типа [typeId] и места [placeId] уже есть своя ставка. */
    data class Busy(val typeId: String, val placeId: String?) : MoveProblem

    /** В изменении есть ступени, а новая дата — не 1-е число (ступени меняются только с 1-го, 4.6). */
    data object TiersNotFirst : MoveProblem

    /** На новый месяц уже есть свои ступени. */
    data object TiersBusy : MoveProblem
}

object PayChanges {
    /** Все изменения: каждая дата, с которой начинается версия ставки или ступеней; будущие сверху, по убыванию даты. */
    fun list(rates: List<SavedRate>, tiers: List<TierScheme>): List<PayChange> =
        (rates.map { it.rate.validFrom } + tiers.map { it.validFrom }).distinct().sortedDescending()
            .map { of(it, rates, tiers) }

    /** Изменение с даты [date]: пустое, если в этот день ничего не начинается (новое, ещё не вписанное). */
    fun of(date: LocalDate, rates: List<SavedRate>, tiers: List<TierScheme>): PayChange = PayChange(
        date,
        rates.filter { it.rate.validFrom == date }.map { it.rate.typeId }.distinct(),
        tiers.any { it.validFrom == date },
    )

    /** Изменение уже действует (дата не позже [today]): правка пересчитает месяцы с его месяца. */
    fun started(date: LocalDate, today: LocalDate): Boolean = date <= today

    /** С какого месяца пересчитается зарплата при правке изменения [date]. */
    fun recalcFrom(date: LocalDate): YearMonth = date.yearMonth

    /** Дата нового изменения по умолчанию — 1-е число следующего месяца: с него меняются и ставки, и ступени. */
    fun defaultDate(today: LocalDate): LocalDate = today.yearMonth.firstDay.plus(DatePeriod(months = 1))

    /** Ступени в изменении с даты [date] правятся, только если это 1-е число (4.6). */
    fun tiersEditable(date: LocalDate): Boolean = date.day == 1

    /**
     * Можно ли перенести изменение [from] на [to]: все его версии переезжают вместе, а двух версий одного типа и места
     * (и двух версий ступеней) с одной датой не бывает. `null` — можно; та же дата — тоже `null` (переносить нечего).
     */
    fun moveProblem(from: LocalDate, to: LocalDate, rates: List<SavedRate>, tiers: List<TierScheme>): MoveProblem? {
        if (from == to) return null
        val hasTiers = tiers.any { it.validFrom == from }
        if (hasTiers && to.day != 1) return MoveProblem.TiersNotFirst
        if (hasTiers && tiers.any { it.validFrom == to }) return MoveProblem.TiersBusy
        val moving = rates.filter { it.rate.validFrom == from }.map { it.rate.typeId to it.rate.locationId }.toSet()
        return rates.firstOrNull { it.rate.validFrom == to && (it.rate.typeId to it.rate.locationId) in moving }
            ?.let { MoveProblem.Busy(it.rate.typeId, it.rate.locationId) }
    }

    /**
     * Что останется без ставки, если удалить изменение [date]: типы и места, у которых до этой даты версии нет.
     * Тренировки этих типов и мест с этой даты попадут в «Нужно сделать» как «нет ставки».
     */
    fun orphans(date: LocalDate, rates: List<SavedRate>): List<Pair<String, String?>> =
        rates.filter { it.rate.validFrom == date }
            .filter { r -> rates.none { it.rate.typeId == r.rate.typeId && it.rate.locationId == r.rate.locationId && it.rate.validFrom < date } }
            .map { it.rate.typeId to it.rate.locationId }
}
