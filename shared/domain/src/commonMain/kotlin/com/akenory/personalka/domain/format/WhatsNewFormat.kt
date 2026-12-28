package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.about.News

/** Тексты окна «Что нового» (ТЗ 5.1, шаг 5.56, макет `docs/mockups/new-screens/`, экран 1). */
object WhatsNewFormat {
    const val TITLE = "Что нового"
    const val OK = "Понятно"

    fun title(news: News): String = when (news) {
        News.SEARCH -> "Поиск в «Ещё»"
        News.PAY -> "Оплата одной таблицей"
        News.WIDGETS -> "Новые виджеты"
        News.HIDE_SUMS -> "Скрыть суммы"
        News.LIVE -> "Идущая тренировка"
        News.HELPER -> HelperFormat.TITLE
        News.COLLECT -> "Взносы и справки"
        News.MONTH -> MonthResultFormat.TITLE
    }

    fun note(news: News): String = when (news) {
        News.SEARCH -> "Любая настройка находится по слову"
        News.PAY -> "Все ставки видны сразу"
        News.WIDGETS -> "Тюля, отсчёт и график на экране телефона"
        News.HIDE_SUMS -> "Глаз рядом с «Деньги»"
        News.LIVE -> "Сколько осталось — на экране блокировки"
        News.HELPER -> "Скажите, что записать или перенести"
        News.COLLECT -> "Кто не сдал к соревнованию — на «Главной»"
        News.MONTH -> "Карточкой на «Главной» в начале месяца"
    }
}
