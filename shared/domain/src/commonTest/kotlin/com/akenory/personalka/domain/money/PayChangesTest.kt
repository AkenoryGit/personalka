package com.akenory.personalka.domain.money

import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.format.RuText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** «Изменения оплаты» (шаг 5.50, ТЗ 5.16): условия с даты, перенос и удаление целиком. */
class PayChangesTest {
    private fun d(m: Int, day: Int, y: Int = 2027) = LocalDate(y, m, day)
    private fun rub(r: Long) = r * 100
    private fun s(text: String) = text.replace('_', RuText.NBSP)
    private fun rate(id: String, type: String, place: String?, from: LocalDate, amount: Long) =
        SavedRate(id, PayRate(type, place, from, rub(amount), bonuses = null))

    private val rates = listOf(
        rate("a", "pt", "bb", d(1, 1, 2026), 920),
        rate("b", "pt", "bb", d(2, 1), 1080),
        rate("c", "split", "bb", d(2, 1), 1820),
        rate("d", "split", "bb", d(2, 10), 1900),
        rate("e", "gym", "zal", d(2, 1), 1080),
    )
    private val tiers = listOf(
        TierScheme(d(1, 1, 2026), ptTypeIds = setOf("pt")),
        TierScheme(d(2, 1), thresholds = listOf(101, 141, 176, 201), ptTypeIds = setOf("pt"), bonuses = listOf(rub(40))),
    )

    @Test
    fun changesAreDatesWithVersions() {
        val list = PayChanges.list(rates, tiers)
        assertEquals(listOf(d(2, 10), d(2, 1), d(1, 1, 2026)), list.map { it.date })
        assertEquals(PayChange(d(2, 1), listOf("pt", "split", "gym"), tiers = true), list[1])
        assertEquals(PayChange(d(2, 10), listOf("split"), tiers = false), list[0])
        // Новое изменение, где ещё ничего не вписано, — пустое.
        assertEquals(PayChange(d(3, 1), emptyList(), tiers = false), PayChanges.of(d(3, 1), rates, tiers))
    }

    @Test
    fun defaultsAndTiersOnlyFromFirst() {
        assertEquals(d(1, 1), PayChanges.defaultDate(d(12, 9, 2026)))
        assertEquals(d(2, 1), PayChanges.defaultDate(d(1, 31)))
        assertTrue(PayChanges.tiersEditable(d(2, 1)))
        assertFalse(PayChanges.tiersEditable(d(2, 10)))
        assertTrue(PayChanges.started(d(2, 1), d(2, 1)))
        assertFalse(PayChanges.started(d(2, 1), d(12, 9, 2026)))
        assertEquals(YearMonth(2027, 2), PayChanges.recalcFrom(d(2, 10)))
    }

    @Test
    fun moveKeepsOneVersionPerDay() {
        // Ставки с 10.02 — на 15.02: можно.
        assertNull(PayChanges.moveProblem(d(2, 10), d(2, 15), rates, tiers))
        // Сплит · ББ с 10.02 на 01.02: там уже своя ставка сплита.
        assertEquals(MoveProblem.Busy("split", "bb"), PayChanges.moveProblem(d(2, 10), d(2, 1), rates, tiers))
        // Изменение со ступенями — только на 1-е число и только туда, где своих ступеней нет.
        assertEquals(MoveProblem.TiersNotFirst, PayChanges.moveProblem(d(2, 1), d(2, 5), rates, tiers))
        assertEquals(MoveProblem.TiersBusy, PayChanges.moveProblem(d(2, 1), d(1, 1, 2026), rates, tiers))
        assertNull(PayChanges.moveProblem(d(2, 1), d(3, 1), rates, tiers))
        assertNull(PayChanges.moveProblem(d(2, 1), d(2, 1), rates, tiers))
    }

    @Test
    fun orphansAreTypesWithoutEarlierRate() {
        // Удалить 01.02: ПТ · ББ вернётся к 920, а у сплита и зала до 01.02 ставки нет.
        assertEquals(listOf("split" to "bb", "gym" to "zal"), PayChanges.orphans(d(2, 1), rates))
        assertEquals(emptyList(), PayChanges.orphans(d(2, 10), rates))
    }

    @Test
    fun strings() {
        assertEquals(s("С_01.02.2027 · впереди"), RateFormat.changeRow(d(2, 1), d(12, 9, 2026)))
        assertEquals(s("С_01.02.2027"), RateFormat.changeRow(d(2, 1), d(2, 1)))
        assertEquals("Ступени · ПТ · Сплит", RateFormat.changeParts(true, listOf("ПТ", "Сплит")))
        assertEquals("Пока ничего не меняется", RateFormat.changeParts(false, emptyList()))
        assertEquals(s("Условия с_01.02.2027"), RateFormat.changeTitle(d(2, 1)))
        assertEquals(s("Уже действует: пересчитаются месяцы с февраля_2027"), RateFormat.started(d(2, 10)))
        assertEquals(s("Условия перенесены на_15.02.2027"), RateFormat.moved(d(2, 15)))
    }
}
