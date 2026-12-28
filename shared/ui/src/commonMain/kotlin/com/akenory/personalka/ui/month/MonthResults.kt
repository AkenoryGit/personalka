package com.akenory.personalka.ui.month

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.domain.report.MonthResultRules
import kotlinx.datetime.YearMonth

/**
 * Итог месяца на этом телефоне (ТЗ 5.22, шаг 5.55): какой видели последним. Его и более ранние «Главная» больше не
 * предлагает; снова открыть — «Зарплата» → «Месяц» или «Отчёты».
 */
class MonthResults(private val prefs: DevicePrefs) {
    var seen: YearMonth? by mutableStateOf(read())
        private set

    /** Итог [month] открыли или смахнули. Ответ — что помнилось до этого, для «Отменить» ([restore]). */
    fun see(month: YearMonth): YearMonth? {
        val before = seen
        restore(MonthResultRules.seen(month, before))
        return before
    }

    fun restore(before: YearMonth?) {
        seen = before
        prefs.putString(DevicePrefs.MONTH_RESULT_SEEN, before?.toString().orEmpty())
    }

    private fun read(): YearMonth? =
        prefs.string(DevicePrefs.MONTH_RESULT_SEEN)?.takeIf { it.isNotEmpty() }?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
}
