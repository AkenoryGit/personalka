package com.akenory.personalka.domain.about

/** Новое в приложении для окна «Что нового» (ТЗ 5.1, шаг 5.56). Порядок — в каком строки стоят в окне; слова — `WhatsNewFormat`. */
enum class News { SEARCH, PAY, WIDGETS, LIVE, HELPER, HIDE_SUMS, COLLECT, MONTH }

/**
 * Окно «Что нового» — один раз после обновления. Кто поставил приложение впервые, его не видит: для него всё новое.
 *
 * Следующему выпуску, о котором есть что рассказать, — новое значение [RELEASE] и свои строки в [News], они же —
 * в `.github/testflight.txt`: его люди с iPhone читают в TestFlight. Рассказывать нечего — [RELEASE] не менять: окна не будет.
 */
object WhatsNewRules {
    const val RELEASE = "2026-12"

    /** Больше пяти строк за раз не читают. */
    const val LIMIT = 5

    /** Показать ли окно; [seen] — о каком выпуске этот телефон уже рассказал. */
    fun offered(seen: String?): Boolean = seen != RELEASE

    /**
     * Строки окна: только то, что на этом телефоне есть. [live] — идущая тренировка на экране блокировки (Android,
     * уведомления включены), [helper] — у тренера есть аккаунт на сервере, без него ChatGPT и Claude не подключить.
     */
    fun items(live: Boolean, helper: Boolean): List<News> = News.entries.filter {
        when (it) {
            News.LIVE -> live
            News.HELPER -> helper
            else -> true
        }
    }.take(LIMIT)
}
