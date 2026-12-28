package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.about.AppTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Меню «Ещё» (ТЗ 5.1, 5.16; шаг 5.51): поиск, плитки «Работа», настройки и данные. Под пунктом настроек — что задано
 * сейчас; пока не прочитано или не задано — [`*_NOTE`][RATES_NOTE], о чём раздел.
 */
object MoreFormat {
    private const val DOT = " · "

    const val TITLE = "Ещё"
    const val SEARCH = "Поиск по настройкам"
    const val NOT_FOUND = "Ничего не нашлось. Попробуйте другое слово: «ставка», «отмена», «копия»."

    const val WORK = "Работа"
    const val SETUP = "Настройки"
    const val DATA = "Данные"

    const val GROUPS = "Группы"
    const val GROUPS_NOTE = "Кто в какой группе и кто перестал ходить"
    const val SLOTS = "Свободные слоты"
    const val SLOTS_NOTE = "Свободное время, чтобы предложить клиенту"
    const val RECONCILE = "Сверки"
    const val RECONCILE_NOTE = "Проверить месяц: зарплата, дежурства, отчёт 1С"
    const val VACATION = "Отпуск"
    const val VACATION_NOTE = "Снять тренировки на дни отпуска и предупредить клиентов"

    const val PROFILE = "Профиль"
    const val PROFILE_NOTE = "Фото, ФИО, совместное ведение групп"
    const val PLACES = "Места и виды тренировок"
    const val PLACES_NOTE = "Бассейны и залы, виды тренировок и их цвета"
    const val RATES = "Оплата"
    const val RATES_NOTE = "Ставки, бонус за ПТ, день зарплаты"
    const val COLLEAGUES = "Коллеги"
    const val COLLEAGUES_NOTE = "С кем ведёте группы вместе"
    const val CALENDAR = "Расписание"
    const val CALENDAR_NOTE = "Часы работы, график по дням, запреты"
    const val CANCELS = "Отмены"
    const val CANCELS_NOTE = "За сколько отменять без списания, надёжность клиентов"
    const val DIARY = "Дневник"
    const val DIARY_NOTE = "Записи после тренировок"
    const val REMINDERS = "Уведомления"
    const val REMINDERS_NOTE = "Вечерняя сводка и напоминания"
    const val CABINETS = "Кабинеты родителей"
    const val CABINETS_NOTE = "Ссылки для родителей и что им видно"
    const val LOOK = "Оформление"
    const val LOOK_NOTE = "Тема, анимации, виброотклик"

    const val ACCOUNT = "Аккаунт"
    const val ACCOUNT_NOTE = "Вход и копия на сервере"
    const val BACKUP = "Резервная копия и выгрузки"
    const val BACKUP_NOTE = "Резервная копия, восстановление, Excel и календарь"
    const val EXPORTS = "Выгрузки"
    const val EXPORTS_NOTE = "Excel и календарь, чтобы поделиться или посмотреть"

    // --- «Оформление» ---

    const val MOTION = "Анимации"
    const val MOTION_NOTE = "Плавные переходы между экранами. Системное «Уменьшить движение» выключает их само"
    const val HAPTICS = "Виброотклик"
    const val HAPTICS_NOTE = "Лёгкий отклик на переключатели, вкладки, перенос и сохранение"

    // --- Что задано сейчас: строка под пунктом настроек ---

    /** «Ставки с 01.10.2026 · зарплата 10‑го»; ставок нет — «Ставки не заполнены». [from] — действующие сейчас. */
    fun rates(from: LocalDate?, salaryDay: Int?): String {
        val rates = if (from == null) "Ставки не заполнены" else "Ставки с " + DateFormat.full(from)
        return rates + (salaryDay?.let { "${DOT}зарплата $it‑го" } ?: "")
    }

    /** «ББ, МБ · 8 видов тренировок». */
    fun places(names: List<String>, types: Int): String =
        listOf(names.joinToString(", "), RuText.count(types, "вид", "вида", "видов") + " тренировок").filter { it.isNotEmpty() }.joinToString(DOT)

    /** «07:00–23:00 · серии на 8 недель». */
    fun calendar(start: LocalTime, end: LocalTime, weeks: Int): String =
        DateFormat.timeRange(start, end) + DOT + "серии на " + CalendarSettingsFormat.weeks(weeks)

    fun cancels(noticeMinutes: Int): String = "Без списания за " + CalendarSettingsFormat.notice(noticeMinutes)

    fun diary(on: Boolean): String = if (on) "Включён" else "Выключен"

    fun digest(on: Boolean, time: LocalTime): String = if (on) "Сводка " + ReminderFormat.at(time) else "Без вечерней сводки"

    /** «Тема как в телефоне · без анимаций · без вибрации»: выключенное называется, включённое — обычное дело. */
    fun look(theme: AppTheme, motion: Boolean, haptics: Boolean): String = listOfNotNull(
        when (theme) {
            AppTheme.SYSTEM -> "Тема как в телефоне"
            AppTheme.LIGHT -> "Светлая тема"
            AppTheme.DARK -> "Тёмная тема"
        },
        if (motion) null else "без анимаций",
        if (haptics) null else "без вибрации",
    ).joinToString(DOT)
}
