package com.akenory.personalka.data.prefs

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * «Скрыть суммы» (шаг 5.52): глаз у «Денег» на «Главной». Один на «Главную», календарь, виджеты и часы — чтобы сумма,
 * спрятанная в одном месте, не осталась видна в другом. «Зарплата» показывает суммы всегда: туда заходят за ними.
 * Хранится в [DevicePrefs]: другой телефон — свой глаз.
 */
class MoneyPrivacy(private val prefs: DevicePrefs) {
    private val state = MutableStateFlow(prefs.boolean(DevicePrefs.MONEY_HIDDEN) ?: false)
    val hidden: StateFlow<Boolean> = state

    fun change(hidden: Boolean) {
        prefs.putBoolean(DevicePrefs.MONEY_HIDDEN, hidden)
        state.value = hidden
    }
}
