package com.akenory.personalka.domain.group

import com.akenory.personalka.domain.client.Reliability
import com.akenory.personalka.domain.client.ReliabilityRules
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

// ТЗ 5.10, шаг 3.9у: ребёнок в составе, который давно не ходит в группу.

/**
 * Место ребёнка в составе для вопроса «Не ходит 30 дней»: [fromDate] — с какого дня в группе, [lastAttended] — последняя
 * тренировка группы, на которую он пришёл, [keptOn] — когда тренер последний раз нажал «Оставить», [keeps] — сколько раз.
 */
data class AbsenceInput(
    val fromDate: LocalDate,
    val lastAttended: LocalDate?,
    val keptOn: LocalDate?,
    val keeps: Int,
)

/**
 * Вопрос о ребёнке, который не ходит в группу: [since] — с какого дня его нет (последний раз пришёл или пришёл в группу).
 * [rarePercent] — ходит, но редко (шаг 3.14б): сколько процентов занятий он приходит; `null` — не ходит 30 дней.
 */
data class Absence(val since: LocalDate, val attendedEver: Boolean, val rarePercent: Int? = null, val rareTotal: Int = 0)

/**
 * Настройки вопроса «Не ходят в группу» (шаг 5.46, ТЗ 5.10, 5.16): у каждого тренера свои. [absent] — спрашивать о том,
 * кого нет [days] дней (одно из [GroupAbsence.DAYS_CHOICES]); [rare] — о том, кто ходит реже [rareBelow] % занятий (одно из
 * [GroupAbsence.RARE_CHOICES]). После «Оставить» вопрос повторяется через те же [days] дней. Оба выключены — вопроса нет.
 */
data class AbsenceSettings(
    val absent: Boolean = true,
    val days: Int = GroupAbsence.DAYS,
    val rare: Boolean = true,
    val rareBelow: Int = ReliabilityRules.GROUP_LOW,
) {
    val any: Boolean get() = absent || rare
}

object GroupAbsence {
    /** Через сколько дней без группы приложение спрашивает — по умолчанию (шаг 5.46: тренер выбирает свой срок). */
    const val DAYS = 30

    /** Чипы срока в «Настройки → Дневник и напоминания» (шаг 5.46). */
    val DAYS_CHOICES = listOf(14, 20, 30, 45, 60)

    /** Чипы порога «ходит редко» (шаг 5.46); по умолчанию — [ReliabilityRules.GROUP_LOW]. */
    val RARE_CHOICES = listOf(30, 40, 50, 60, 75)

    /** После стольких «Оставить» больше не спрашивает. */
    const val KEEPS = 2

    /**
     * Спросить ли о ребёнке на [today]: [days] дней и больше он не был на группе (считая от последнего прихода, от дня,
     * когда пришёл в группу, и от последнего «Оставить»), и за это время группа хоть раз прошла — на каникулах никто
     * не «пропадает». [held] — даты проведённых тренировок группы. После второго «Оставить» — не спрашивает.
     */
    fun ask(input: AbsenceInput, held: List<LocalDate>, today: LocalDate, days: Int = DAYS): Absence? {
        if (input.keeps >= KEEPS) return null
        val from = listOfNotNull(input.fromDate, input.lastAttended, input.keptOn).max()
        if (from.plus(days, DateTimeUnit.DAY) > today) return null
        if (held.none { it > from && it <= today }) return null
        return Absence(since = input.lastAttended ?: input.fromDate, attendedEver = input.lastAttended != null)
    }

    /**
     * Ходит редко (шаг 3.14б): в этой группе приходит реже чем на [below] % занятий из десяти и больше
     * (`ReliabilityRules.rareInGroup`). Спрашивает так же: после «Оставить» — через [days] дней, после второго — никогда.
     */
    fun askRare(
        input: AbsenceInput,
        attendance: Reliability?,
        today: LocalDate,
        below: Int = ReliabilityRules.GROUP_LOW,
        days: Int = DAYS,
    ): Absence? {
        if (input.keeps >= KEEPS || !ReliabilityRules.rareInGroup(attendance, below)) return null
        if (input.keptOn != null && input.keptOn.plus(days, DateTimeUnit.DAY) > today) return null
        return Absence(input.lastAttended ?: input.fromDate, input.lastAttended != null, attendance!!.percent, attendance.total)
    }

    /**
     * Вопрос по настройкам тренера [settings] (шаг 5.46): сначала «не был [days] дней», потом «ходит редко»; выключенное
     * правило не спрашивает. [attendance] — посещаемость ребёнка в этой группе ([rare] выключено — не нужна).
     */
    fun ask(
        input: AbsenceInput,
        held: List<LocalDate>,
        attendance: Reliability?,
        today: LocalDate,
        settings: AbsenceSettings,
    ): Absence? =
        (if (settings.absent) ask(input, held, today, settings.days) else null)
            ?: (if (settings.rare) askRare(input, attendance, today, settings.rareBelow, settings.days) else null)
}
