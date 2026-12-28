package com.akenory.personalka.domain.money

import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.TrainingKind
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Таблица ставок (шаг 5.51): правка действующих, заполнение пробелов, новые условия с даты и отметка «Получают бонус». */
class RateTableTest {
    private val today = LocalDate(2026, 12, 28)
    private val pt = RateTableType("pt", "ПТ", TrainingKind.PERSONAL, PayUnit.PER_SESSION, true)
    private val spt = RateTableType("spt", "СПТ", TrainingKind.SPT, PayUnit.PER_SESSION, false)
    private val duty = RateTableType("duty", "Дежурство", TrainingKind.DUTY, PayUnit.PER_HOUR, false)
    private val types = listOf(pt, spt, duty)

    private fun rate(type: String, place: String?, from: LocalDate, t1: Long, bonuses: List<Long?>? = null, spt: Long? = null) =
        SavedRate("$type-$place-$from", PayRate(type, place, from, t1, bonuses, spt))

    private val jan = LocalDate(2026, 1, 1)
    private val oct = LocalDate(2026, 10, 1)

    @Test
    fun rows_spt_has_block_and_duty_is_one_cell() {
        val rows = RateTable.rows(types, RateTable.columns(listOf("bb", "db"), types, emptyList()))
        assertEquals(listOf("ПТ" to false, "СПТ" to false, "СПТ" to true, "Дежурство" to false), rows.map { it.type.name to it.spt })
        assertEquals(listOf(RateCell("duty", null)), rows.last().cells)
        assertTrue(rows.last().wide)
    }

    @Test
    fun edit_goes_to_active_version_and_keeps_bonus() {
        val saved = listOf(rate("pt", "bb", jan, 100_000, listOf(4_000)), rate("pt", "bb", oct, 108_000, listOf(4_000)))
        val edit = RateTable.edits(saved, types, mapOf(RateCell("pt", "bb") to "1100"), today).single()
        assertEquals(RateEdit("pt", "bb", oct, RateAmounts(110_000, listOf(4_000)), RateAmounts(108_000, listOf(4_000))), edit)
        assertTrue(edit.changesMoney)
    }

    @Test
    fun same_text_writes_nothing() {
        val saved = listOf(rate("pt", "bb", jan, 108_000))
        assertEquals(emptyList(), RateTable.edits(saved, types, mapOf(RateCell("pt", "bb") to "1080"), today))
    }

    @Test
    fun gap_gets_rate_from_earliest_date_with_sibling_bonus() {
        val early = LocalDate(2025, 9, 1)
        val saved = listOf(rate("pt", "bb", early, 108_000, listOf(4_000)))
        val edit = RateTable.edits(saved, types, mapOf(RateCell("pt", "db") to "970"), today).single()
        assertEquals(RateEdit("pt", "db", early, RateAmounts(97_000, listOf(4_000)), null), edit)
        assertEquals(jan, RateTable.gapFrom(listOf(rate("pt", "bb", oct, 1)), today))
        // Соседней ставки нет — бонус общий, у вида без бонуса — никакого.
        assertNull(RateTable.edits(emptyList(), types, mapOf(RateCell("pt", "db") to "970"), today).single().amounts!!.bonuses)
        assertEquals(emptyList(), RateTable.edits(emptyList(), types, mapOf(RateCell("duty", null) to "200"), today).single().amounts!!.bonuses)
    }

    @Test
    fun spt_block_and_rate_are_one_version() {
        val drafts = mapOf(RateCell("spt", "bb") to "200", RateCell("spt", "bb", true) to "140")
        assertEquals(RateAmounts(20_000, emptyList(), 14_000), RateTable.edits(emptyList(), types, drafts, today).single().amounts)
        assertEquals(setOf(RateCell("spt", "bb", true)), RateTable.problems(emptyList(), drafts - RateCell("spt", "bb"), today).keys)
        assertEquals(emptyMap(), RateTable.problems(emptyList(), drafts, today))
    }

    @Test
    fun clearing_is_allowed_only_without_earlier_rate() {
        val cell = RateCell("pt", "bb")
        val one = listOf(rate("pt", "bb", jan, 100_000))
        assertEquals(emptyMap(), RateTable.problems(one, mapOf(cell to ""), today))
        assertNull(RateTable.edits(one, types, mapOf(cell to ""), today).single().amounts)
        val two = one + rate("pt", "bb", oct, 108_000)
        assertEquals(setOf(cell), RateTable.problems(two, mapOf(cell to ""), today).keys)
    }

    @Test
    fun new_conditions_blank_means_as_before() {
        val feb = LocalDate(2027, 2, 1)
        val cell = RateCell("pt", "bb")
        val saved = listOf(rate("pt", "bb", jan, 108_000))
        assertEquals(RateEdit("pt", "bb", feb, RateAmounts(115_000, null), RateAmounts(108_000, null)), RateTable.edits(saved, types, mapOf(cell to "1150"), today, feb).single())
        assertEquals(emptyList(), RateTable.edits(saved, types, mapOf(cell to ""), today, feb))
        // Своя сумма этой даты стёрта — снова прежняя: такую версию `RateRules.changes` удалит.
        val changed = saved + rate("pt", "bb", feb, 115_000)
        val back = RateTable.edits(changed, types, mapOf(cell to ""), today, feb).single()
        assertEquals(108_000L, back.amounts?.t1)
        assertTrue(RateRules.changes(changed, feb, mapOf("bb" to back.amounts)).single() is RateChange.Remove)
        assertEquals(108_000L, RateTable.previous(changed, cell, feb))
    }

    @Test
    fun missing_duty_is_one_cell_for_all_places() {
        val lines = listOf(
            BreakdownLine(BreakdownSection.DUTY, "duty", "bb", count = 1, missing = true),
            BreakdownLine(BreakdownSection.DUTY, "duty", "db", count = 2, missing = true),
            BreakdownLine(BreakdownSection.DUTY, "duty", "db", count = 5),
        )
        assertEquals(mapOf(RateCell("duty", null) to 3), RateTable.missingCells(lines, types))
    }

    @Test
    fun bonus_off_and_on_does_not_touch_earlier_months() {
        val dec = LocalDate(2026, 12, 1)
        val saved = listOf(rate("pt", "bb", jan, 108_000))
        assertEquals(BonusState.GETS, RateTable.bonusState(saved, pt, dec))
        assertEquals(listOf(RateEdit("pt", "bb", dec, RateAmounts(108_000, emptyList()), RateAmounts(108_000, null))), RateTable.bonusEdits(saved, pt, dec, gets = false))
        assertEquals(emptyList(), RateTable.bonusEdits(saved, pt, dec, gets = true))
    }

    @Test
    fun enabling_silent_type_first_clears_its_old_bonuses() {
        val dec = LocalDate(2026, 12, 1)
        val silent = pt.copy(tierDependent = false)
        val saved = listOf(rate("pt", "bb", jan, 108_000, listOf(4_000)))
        assertEquals(BonusState.NONE, RateTable.bonusState(saved, silent, dec))
        val edits = RateTable.bonusEdits(saved, silent, dec, gets = true)
        assertEquals(listOf(jan to emptyList(), dec to null), edits.map { it.from to it.amounts!!.bonuses })
    }

    @Test
    fun sample_is_filled_neighbour_with_other_sum() {
        val row = RateTable.rows(listOf(pt), listOf("bb", "db", "hall")).first()
        val values = mapOf(RateCell("pt", "bb") to 53_000L)
        assertEquals(RateCell("pt", "bb") to 53_000L, RateTable.sample(row, RateCell("pt", "db"), values::get))
        assertNull(RateTable.sample(row, RateCell("pt", "bb"), values::get))
    }
}
