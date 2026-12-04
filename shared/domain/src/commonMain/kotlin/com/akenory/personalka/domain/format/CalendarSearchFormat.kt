package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.calendar.SearchFilter
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Слова экрана поиска по календарю и «Моих дел» (ТЗ 5.3, шаги 5.48а–5.48б, макет `docs/mockups/search/`). */
object CalendarSearchFormat {
    private const val DOT = " · "

    /** Лупа в шапке календаря. */
    const val SEARCH = "Поиск"
    const val PLACEHOLDER = "Клиент, группа, дело…"
    const val CLEAR = "Стереть"
    const val BACK = "Назад"

    /** Подсказки без слова: «Мои дела» — чип «Дела и напоминания». */
    const val HINT_ALL = "Напишите фамилию, группу, место или дело. Все свои дела — чип «Дела и напоминания»"
    const val HINT_TRAININGS = "Напишите фамилию, группу, тип или место"
    const val NOTHING = "Ничего не нашлось"
    const val NO_TASKS = "Впереди дел и напоминаний нет"
    const val NOTHING_AHEAD = "Впереди ничего нет"

    const val REMINDER_LINE = "напоминание"
    const val REPEATS = "повторяется"

    fun filter(filter: SearchFilter): String = when (filter) {
        SearchFilter.ALL -> "Всё"
        SearchFilter.TRAININGS -> "Тренировки"
        SearchFilter.TASKS -> "Дела и напоминания"
    }

    /** «Сегодня, пт 04.12», «Завтра, сб 05.12», дальше — «вт 08.12». */
    fun dayTitle(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Сегодня, " + DateFormat.short(date)
        today.plus(1, DateTimeUnit.DAY) -> "Завтра, " + DateFormat.short(date)
        else -> DateFormat.short(date)
    }

    /** Справа у первого дня: «впереди 7». */
    fun ahead(count: Int): String = "впереди " + RuText.digits(count.toLong())

    /** Кнопка свёрнутого прошлого: «Прошло · 23». */
    fun past(count: Int): String = "Прошло" + DOT + RuText.digits(count.toLong())

    /** Название тренировки: «ПТ · Орлов Артём», «СПТ · Орлов Артём / Белова Ева», группа — «Группа «Дельфины»». */
    fun trainingTitle(type: String, clients: List<String>, groupName: String?): String = when {
        groupName != null -> group(groupName)
        clients.isEmpty() -> type
        else -> type + DOT + clients.joinToString(" / ")
    }

    fun group(name: String): String = "Группа «$name»"

    /** Под названием: «16:00–17:00 · Детский бассейн» или «18:00–19:00 · Орлова Мария в составе». */
    fun trainingLine(startMinute: Int, endMinute: Int, tail: String): String =
        DateFormat.timeRange(startMinute, endMinute) + if (tail.isEmpty()) "" else DOT + tail

    fun member(name: String): String = "$name в составе"

    /** Дело: «дело · до 19:30». */
    fun taskLine(endMinute: Int): String = "дело" + DOT + "до " + DateFormat.minuteOfDay(endMinute)
}
