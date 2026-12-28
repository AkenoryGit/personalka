package com.akenory.personalka.domain.settings

import com.akenory.personalka.domain.format.AboutFormat
import com.akenory.personalka.domain.format.BackupFormat
import com.akenory.personalka.domain.format.CalendarSettingsFormat
import com.akenory.personalka.domain.format.CompetitionFormat
import com.akenory.personalka.domain.format.ExcelFormat
import com.akenory.personalka.domain.format.HelperFormat
import com.akenory.personalka.domain.format.MoreFormat
import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.format.ReminderFormat
import com.akenory.personalka.domain.format.ReportFormat
import com.akenory.personalka.domain.format.SalarySetupFormat
import com.akenory.personalka.domain.format.TourFormat

/** Экран, который открывает найденная настройка. Маршрут по нему знает приложение. */
enum class SettingsPage {
    GROUPS, COMPETITIONS, SLOTS, RECONCILE, REPORTS, VACATION,
    RATES, TIERS, PAY_DAY, SCHEME, PAY_EXTRA, FORECAST, PLACES, CALENDAR, CANCELS, DIARY, REMINDERS,
    COLLEAGUES, CABINETS, PROFILE, LOOK, ACCOUNT, HELPER, BACKUP, EXPORTS, TOUR, ABOUT,
}

/** Настройка для поиска: [title] — как на экране, [path] — где она живёт, [words] — как ещё её могут назвать. */
data class SettingsEntry(val page: SettingsPage, val title: String, val path: String, val words: String)

/**
 * Поиск по «Ещё» (шаг 5.51): по названию настройки, её разделу и обиходным словам — «надбавка» находит «Бонус за ПТ»,
 * «тёмная» — «Тему». Каждое слово запроса должно найтись; «ё» и регистр не важны, окончание может отличаться.
 */
object SettingsSearch {
    private val PAY = MoreFormat.RATES

    val ALL: List<SettingsEntry> = listOf(
        SettingsEntry(SettingsPage.RATES, RateFormat.RATES, PAY, "ставка тариф стоимость цена сколько платят деньги зарплата тренировка"),
        SettingsEntry(SettingsPage.TIERS, RateFormat.BONUS, PAY, "ступени порог надбавка доплата премия бонус 101 больше"),
        SettingsEntry(SettingsPage.RATES, RateFormat.NEW_CHANGE, PAY, "изменение оплаты повышение категория новые ставки дата"),
        SettingsEntry(SettingsPage.PAY_DAY, SalarySetupFormat.PAY_DAY, PAY, "число выплата когда приходит"),
        SettingsEntry(SettingsPage.SCHEME, SalarySetupFormat.SCHEME, PAY, "аванс налог официально карта наличные как платит клуб"),
        SettingsEntry(SettingsPage.FORECAST, SalarySetupFormat.FORECAST, PAY, "прогноз план заработок"),
        SettingsEntry(SettingsPage.PAY_EXTRA, SalarySetupFormat.DUTY_ROUND_UP, PAY, "округление дежурства час минуты"),
        SettingsEntry(SettingsPage.PAY_EXTRA, SalarySetupFormat.DUTY_ON_HOME, PAY, "дежурство главная деньги"),
        SettingsEntry(SettingsPage.PLACES, "Места", MoreFormat.PLACES, "бассейн зал дорожка адрес цвет"),
        SettingsEntry(SettingsPage.PLACES, "Виды тренировок", MoreFormat.PLACES, "типы персональная пт сплит спт группа длительность цвет новый"),
        SettingsEntry(SettingsPage.CALENDAR, CalendarSettingsFormat.WORK_HOURS, MoreFormat.CALENDAR, "часы работы календарь время начало конец"),
        SettingsEntry(SettingsPage.CALENDAR, PersonalFormat.SCHEDULE, MoreFormat.CALENDAR, "график выходной дни недели рабочие часы"),
        SettingsEntry(SettingsPage.CALENDAR, PersonalFormat.PERSONAL, MoreFormat.CALENDAR, "личное дела заметки"),
        SettingsEntry(SettingsPage.CALENDAR, CalendarSettingsFormat.HORIZON, MoreFormat.CALENDAR, "серия серии недели повтор вперёд"),
        SettingsEntry(SettingsPage.CALENDAR, CalendarSettingsFormat.DRAG_STEP, MoreFormat.CALENDAR, "перенос минуты сетка"),
        SettingsEntry(SettingsPage.CALENDAR, ReminderFormat.AUTO_DONE, MoreFormat.CALENDAR, "автоматически отметка проведена"),
        SettingsEntry(SettingsPage.CALENDAR, CalendarSettingsFormat.OWN_RESTRICTIONS, MoreFormat.CALENDAR, "запрет занято блок дежурства клуб"),
        SettingsEntry(SettingsPage.CANCELS, CalendarSettingsFormat.CANCEL_NOTICE, MoreFormat.CANCELS, "отмена списание срок предупреждение"),
        SettingsEntry(SettingsPage.CANCELS, ReminderFormat.RELIABILITY, MoreFormat.CANCELS, "посещаемость пропуски прогулы процент"),
        SettingsEntry(SettingsPage.CANCELS, ReminderFormat.CONFIRM, MoreFormat.CANCELS, "подтвердить порог"),
        SettingsEntry(SettingsPage.DIARY, ReminderFormat.DIARY, MoreFormat.DIARY, "запись отчёт родителям"),
        SettingsEntry(SettingsPage.DIARY, ReminderFormat.INSTANT_DIARY, MoreFormat.DIARY, "уведомление напоминание"),
        SettingsEntry(SettingsPage.REMINDERS, ReminderFormat.DIGEST, MoreFormat.REMINDERS, "напоминание вечер время дела"),
        SettingsEntry(SettingsPage.REMINDERS, ReminderFormat.DAY_PLAN, MoreFormat.REMINDERS, "напоминание"),
        SettingsEntry(SettingsPage.REMINDERS, ReminderFormat.ADVANCE, MoreFormat.REMINDERS, "напоминание сумма"),
        SettingsEntry(SettingsPage.REMINDERS, ReminderFormat.INSTANT_GROUP, MoreFormat.REMINDERS, "напоминание"),
        SettingsEntry(SettingsPage.REMINDERS, ReminderFormat.FOLLOWUP, MoreFormat.REMINDERS, "давно не был пропал"),
        SettingsEntry(SettingsPage.REMINDERS, ReminderFormat.GROUP_ABSENT, MoreFormat.REMINDERS, "группа пропуски дети"),
        SettingsEntry(SettingsPage.REMINDERS, ReminderFormat.GROUP_RARE, MoreFormat.REMINDERS, "группа посещаемость дети"),
        SettingsEntry(SettingsPage.COLLEAGUES, MoreFormat.COLLEAGUES, MoreFormat.SETUP, "доля взаиморасчёт напарник"),
        SettingsEntry(SettingsPage.CABINETS, MoreFormat.CABINETS, MoreFormat.SETUP, "ссылка родители видно"),
        SettingsEntry(SettingsPage.PROFILE, MoreFormat.PROFILE, MoreFormat.SETUP, "имя фамилия фио фото аватарка"),
        SettingsEntry(SettingsPage.PROFILE, SalarySetupFormat.CO_COACHING, MoreFormat.PROFILE, "коллега доля вместе"),
        SettingsEntry(SettingsPage.LOOK, AboutFormat.THEME, MoreFormat.LOOK, "тёмная светлая ночная цвет оформление"),
        SettingsEntry(SettingsPage.LOOK, MoreFormat.MOTION, MoreFormat.LOOK, "движение плавность переходы"),
        SettingsEntry(SettingsPage.LOOK, MoreFormat.HAPTICS, MoreFormat.LOOK, "вибрация звук отклик"),
        SettingsEntry(SettingsPage.ACCOUNT, MoreFormat.ACCOUNT, MoreFormat.DATA, "вход пароль сервер синхронизация почта выйти"),
        SettingsEntry(SettingsPage.HELPER, HelperFormat.TITLE, MoreFormat.DATA, "ии помощник чат нейросеть диктовка"),
        SettingsEntry(SettingsPage.BACKUP, "Резервная копия", MoreFormat.BACKUP, "восстановить файл папка бэкап пароль сохранить"),
        SettingsEntry(SettingsPage.EXPORTS, ExcelFormat.BUTTON, MoreFormat.BACKUP, "excel эксель таблица выгрузка"),
        SettingsEntry(SettingsPage.EXPORTS, BackupFormat.CALENDAR, MoreFormat.BACKUP, "ics google выгрузка"),
        SettingsEntry(SettingsPage.GROUPS, MoreFormat.GROUPS, MoreFormat.WORK, "состав дети"),
        SettingsEntry(SettingsPage.COMPETITIONS, CompetitionFormat.TITLE, MoreFormat.WORK, "старты заявка"),
        SettingsEntry(SettingsPage.SLOTS, MoreFormat.SLOTS, MoreFormat.WORK, "окна время"),
        SettingsEntry(SettingsPage.RECONCILE, MoreFormat.RECONCILE, MoreFormat.WORK, "1с отчёт проверка"),
        SettingsEntry(SettingsPage.REPORTS, ReportFormat.TITLE, MoreFormat.WORK, "статистика сколько"),
        SettingsEntry(SettingsPage.VACATION, MoreFormat.VACATION, MoreFormat.WORK, "каникулы больничный"),
        SettingsEntry(SettingsPage.TOUR, TourFormat.MORE_ITEM, TourFormat.HELP, "обучение подсказки"),
        SettingsEntry(SettingsPage.ABOUT, AboutFormat.TITLE, TourFormat.HELP, "версия обновление журнал ошибок что нового"),
    )

    /**
     * Что нашлось по [query] среди экранов [open]; пустой запрос — ничего. Сначала те, где слова есть в самом названии,
     * внутри — в порядке меню.
     */
    fun find(query: String, open: Set<SettingsPage>): List<SettingsEntry> {
        val words = words(query)
        if (words.isEmpty()) return emptyList()
        return ALL.filter { it.page in open }
            .mapNotNull { entry ->
                val title = words(entry.title)
                val all = title + words(entry.path) + words(entry.words)
                when {
                    words.all { hits(it, title) } -> 0 to entry
                    words.all { hits(it, all) } -> 1 to entry
                    else -> null
                }
            }
            .sortedBy { it.first }
            .map { it.second }
    }

    private fun words(text: String): List<String> =
        text.lowercase().replace('ё', 'е').split(' ', '·', '«', '»', ',', '.', '—', '-', '\u00A0').filter { it.isNotEmpty() }

    /** «Ставками» находит «ставка»: у длинного слова запроса окончание до двух букв может отличаться. */
    private fun hits(query: String, words: List<String>): Boolean {
        val stem = when {
            query.length >= 7 -> query.dropLast(2)
            query.length >= 5 -> query.dropLast(1)
            else -> query
        }
        return words.any { it.startsWith(stem) }
    }
}
