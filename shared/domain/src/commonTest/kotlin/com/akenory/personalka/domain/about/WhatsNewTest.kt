package com.akenory.personalka.domain.about

import com.akenory.personalka.domain.format.WhatsNewFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** «Что нового» после обновления (ТЗ 5.1, шаг 5.56). */
class WhatsNewTest {
    private fun titles(live: Boolean, helper: Boolean) = WhatsNewRules.items(live, helper).map(WhatsNewFormat::title)

    @Test
    fun onceForRelease() {
        assertTrue(WhatsNewRules.offered(null))
        assertTrue(WhatsNewRules.offered("2026-01"))
        assertFalse(WhatsNewRules.offered(WhatsNewRules.RELEASE))
    }

    @Test
    fun linesOfMockup() {
        // Android с уведомлениями и аккаунтом — строки макета; вместо «Скрыть суммы» — виджеты: у кого они стоят, те сменят вид сами.
        assertEquals(
            listOf("Поиск в «Ещё»", "Оплата одной таблицей", "Новые виджеты", "Идущая тренировка", "ChatGPT и Claude"),
            titles(live = true, helper = true),
        )
    }

    @Test
    fun onlyWhatThisPhoneHas() {
        // iPhone: живой карточки нет. Без аккаунта: ChatGPT и Claude не подключить. Места занимают следующие строки.
        assertEquals(
            listOf("Поиск в «Ещё»", "Оплата одной таблицей", "Новые виджеты", "ChatGPT и Claude", "Скрыть суммы"),
            titles(live = false, helper = true),
        )
        assertEquals(
            listOf("Поиск в «Ещё»", "Оплата одной таблицей", "Новые виджеты", "Скрыть суммы", "Взносы и справки"),
            titles(live = false, helper = false),
        )
    }

    @Test
    fun shortLines() {
        // Строка окна — название и пояснение: длиннее на сложенном телефоне переносится.
        News.entries.forEach { assertTrue(WhatsNewFormat.note(it).length <= 42, WhatsNewFormat.note(it)) }
    }
}
