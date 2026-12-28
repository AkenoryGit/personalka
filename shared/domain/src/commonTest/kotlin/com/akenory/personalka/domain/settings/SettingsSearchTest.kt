package com.akenory.personalka.domain.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Поиск по настройкам в «Ещё» (шаг 5.51): находит и по другим словам, закрытых разделов не показывает. */
class SettingsSearchTest {
    private val all = SettingsPage.entries.toSet()
    private fun pages(query: String, open: Set<SettingsPage> = all) = SettingsSearch.find(query, open).map { it.page }

    @Test
    fun other_words_lead_to_the_same_place() {
        listOf("бонус", "надбавка", "СТУПЕНИ", " порог ").forEach { assertTrue(SettingsPage.TIERS in pages(it), it) }
        assertTrue(SettingsPage.LOOK in pages("вибро"))
        assertTrue(SettingsPage.LOOK in pages("анимации"))
        assertTrue(SettingsPage.RATES in pages("ставка"))
    }

    @Test
    fun closed_and_empty_give_nothing() {
        assertEquals(emptyList(), pages(""))
        assertEquals(emptyList(), pages("бонус", all - SettingsPage.TIERS))
        assertEquals(emptyList(), pages("абракадабра"))
    }
}
