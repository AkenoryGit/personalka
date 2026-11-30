package com.akenory.personalka.domain.group

import com.akenory.personalka.domain.client.Reliability
import com.akenory.personalka.domain.format.GroupFormat
import com.akenory.personalka.domain.model.Sex
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** «Не ходит 30 дней» (шаг 3.9у, ТЗ 5.10). Группа — по субботам. */
class GroupAbsenceTest {
    private fun day(d: Int, m: Int = 10) = LocalDate(2026, m, d)
    private val saturdays = listOf(day(5, 9), day(12, 9), day(19, 9), day(26, 9), day(3), day(10), day(17), day(24))

    @Test
    fun asksAfterThirtyDaysWithoutGroup() {
        val input = AbsenceInput(fromDate = day(1, 9), lastAttended = day(19, 9), keptOn = null, keeps = 0)
        assertNull(GroupAbsence.ask(input, saturdays, day(18)), "29 дней — рано")
        assertEquals(Absence(day(19, 9), attendedEver = true), GroupAbsence.ask(input, saturdays, day(19)))
    }

    @Test
    fun neverCameCountsFromJoining() {
        val input = AbsenceInput(fromDate = day(10, 9), lastAttended = null, keptOn = null, keeps = 0)
        assertNull(GroupAbsence.ask(input, saturdays, day(9)))
        assertEquals(Absence(day(10, 9), attendedEver = false), GroupAbsence.ask(input, saturdays, day(10)))
    }

    @Test
    fun noGroupHeldNoQuestion() {
        val input = AbsenceInput(fromDate = day(1, 9), lastAttended = day(19, 9), keptOn = null, keeps = 0)
        // Каникулы: после 19.09 группа не проходила.
        assertNull(GroupAbsence.ask(input, saturdays.filter { it <= day(19, 9) }, day(27)))
    }

    @Test
    fun keepAsksOnceMoreThenNever() {
        val first = AbsenceInput(fromDate = day(1, 9), lastAttended = day(5, 9), keptOn = day(10), keeps = 1)
        val later = saturdays + listOf(day(31), day(7, 11), day(14, 11))
        assertNull(GroupAbsence.ask(first, later, day(8, 11)), "после «Оставить» — 30 дней тишины")
        assertEquals(Absence(day(5, 9), attendedEver = true), GroupAbsence.ask(first, later, day(9, 11)))
        assertNull(GroupAbsence.ask(first.copy(keptOn = day(9, 11), keeps = 2), later, LocalDate(2027, 3, 1)), "после второго — больше не спрашивает")
    }

    @Test
    fun lines() {
        assertEquals("не была с 19.09", GroupFormat.absentSince(Absence(day(19, 9), true), Sex.FEMALE))
        assertEquals("ни разу не был", GroupFormat.absentSince(Absence(day(19, 9), false), Sex.MALE))
        assertEquals("Оставили. Спрошу ещё раз через 30\u00A0дней", GroupFormat.kept(1))
        assertEquals("Оставили. Спрошу ещё раз через 20\u00A0дней", GroupFormat.kept(1, 20))
        assertEquals("Оставили. Больше не спрошу", GroupFormat.kept(2))
    }

    @Test
    fun daysFromSettings() {
        // Шаг 5.46: срок — из настроек. 20 дней: спросит 09.10, а не 19.10; после «Оставить» — через те же 20 дней.
        val input = AbsenceInput(fromDate = day(1, 9), lastAttended = day(19, 9), keptOn = null, keeps = 0)
        val twenty = AbsenceSettings(days = 20)
        assertNull(GroupAbsence.ask(input, saturdays, null, day(8), twenty), "19 дней — рано")
        assertEquals(Absence(day(19, 9), attendedEver = true), GroupAbsence.ask(input, saturdays, null, day(9), twenty))
        val kept = input.copy(keptOn = day(9), keeps = 1)
        assertNull(GroupAbsence.ask(kept, saturdays, null, day(28), twenty))
        assertEquals(Absence(day(19, 9), attendedEver = true), GroupAbsence.ask(kept, saturdays, null, day(29), twenty))
        // Правило выключено — не спрашивает, сколько бы дней ни прошло.
        assertNull(GroupAbsence.ask(input, saturdays, null, day(24), AbsenceSettings(absent = false)))
    }

    @Test
    fun rareFromSettings() {
        // Ходит на 4 из 10 (40 %): по умолчанию (ниже 50 %) — спрашивает; порог 40 % — уже нет; правило выключено — нет.
        val input = AbsenceInput(fromDate = day(1, 9), lastAttended = day(17), keptOn = null, keeps = 0)
        val forty = Reliability(done = 4, cancelled = 6)
        assertEquals(40, GroupAbsence.ask(input, saturdays, forty, day(18), AbsenceSettings())?.rarePercent)
        assertNull(GroupAbsence.ask(input, saturdays, forty, day(18), AbsenceSettings(rareBelow = 40)))
        assertEquals(40, GroupAbsence.ask(input, saturdays, forty, day(18), AbsenceSettings(rareBelow = 60))?.rarePercent)
        assertNull(GroupAbsence.ask(input, saturdays, forty, day(18), AbsenceSettings(rare = false)))
        // «Оставить» у редкого — тишина на срок из настроек (спрашиваем только о редких: «не был 20 дней» тоже подошло бы).
        val kept = input.copy(keptOn = day(18), keeps = 1)
        val rareOnly = AbsenceSettings(absent = false, days = 20)
        assertNull(GroupAbsence.ask(kept, saturdays, forty, day(6, 11), rareOnly))
        assertEquals(40, GroupAbsence.ask(kept, saturdays, forty, day(7, 11), rareOnly)?.rarePercent)
    }

    @Test
    fun titleFromSettings() {
        val gone = Absence(day(19, 9), true)
        val rare = Absence(day(19, 9), true, rarePercent = 33, rareTotal = 12)
        assertEquals("Не ходят 30\u00A0дней", GroupFormat.absentTitle(listOf(gone)))
        assertEquals("Не ходят 20\u00A0дней", GroupFormat.absentTitle(listOf(gone), AbsenceSettings(days = 20)))
        assertEquals("Не ходят или ходят редко", GroupFormat.absentTitle(listOf(gone, rare)))
        assertEquals("Ходят редко", GroupFormat.absentTitle(listOf(rare), AbsenceSettings(absent = false)))
    }
}
