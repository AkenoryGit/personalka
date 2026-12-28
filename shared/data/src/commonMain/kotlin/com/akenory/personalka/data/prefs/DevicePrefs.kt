package com.akenory.personalka.data.prefs

/**
 * Настройки этого телефона, а не тренера: масштаб календаря (5.3), последний вид отдельно для сложенного
 * и разложенного Fold и показ отменённых (шаг 1.12). В базу, копию и синхронизацию не попадают: на другом
 * телефоне — свой экран.
 */
interface DevicePrefs {
    fun float(key: String): Float?

    fun putFloat(key: String, value: Float)

    fun string(key: String): String?

    fun putString(key: String, value: String)

    fun boolean(key: String): Boolean?

    fun putBoolean(key: String, value: Boolean)

    companion object {
        /** Высота часа в календаре, dp. */
        const val CALENDAR_HOUR = "calendar.hourDp"

        /** Последний вид календаря (`CalendarView.code`) на сложенном и на разложенном экране. */
        const val CALENDAR_VIEW_FOLDED = "calendar.view.folded"
        const val CALENDAR_VIEW_WIDE = "calendar.view.wide"

        /** Показывать ли отменённые тренировки; по умолчанию — да. */
        const val CALENDAR_SHOW_CANCELLED = "calendar.showCancelled"

        /** Деньги по дням в календаре (шаг 5.10г); по умолчанию — да. */
        const val CALENDAR_SHOW_MONEY = "calendar.showMoney"

        /** Чип экрана поиска по календарю (`SearchFilter.code`, шаг 5.48б); нет — «Всё». */
        const val CALENDAR_SEARCH_FILTER = "calendar.search.filter"

        /** Тема приложения (`AppTheme.code`, шаг 5.33); нет — как в телефоне. */
        const val APP_THEME = "app.theme"

        /** Анимации и виброотклик (шаг 5.51); по умолчанию — да. */
        const val APP_MOTION = "app.motion"
        const val APP_HAPTICS = "app.haptics"

        /** Суммы скрыты глазом у «Денег» (шаг 5.52, [MoneyPrivacy]); по умолчанию — нет. */
        const val MONEY_HIDDEN = "money.hidden"

        /** Последний месяц, чей итог открыли или смахнули с «Главной» («2026-12», шаг 5.55); нет — ни одного. */
        const val MONTH_RESULT_SEEN = "month.result.seen"

        /** О каком выпуске этот телефон уже показал «Что нового» (`WhatsNewRules.RELEASE`, шаг 5.56); нет — ни о каком. */
        const val NEWS_SEEN = "news.seen"
    }
}

/** Настройки в памяти: для тестов и платформ, где своего хранилища ещё нет. */
class MemoryPrefs : DevicePrefs {
    private val values = mutableMapOf<String, Any>()

    override fun float(key: String): Float? = values[key] as? Float

    override fun putFloat(key: String, value: Float) {
        values[key] = value
    }

    override fun string(key: String): String? = values[key] as? String

    override fun putString(key: String, value: String) {
        values[key] = value
    }

    override fun boolean(key: String): Boolean? = values[key] as? Boolean

    override fun putBoolean(key: String, value: Boolean) {
        values[key] = value
    }
}
