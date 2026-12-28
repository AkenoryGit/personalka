package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.format.RuText.NBSP
import com.akenory.personalka.domain.home.TodoKind
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** Строки уведомлений (ТЗ 5.19) и раздела «Дневник и напоминания» в настройках (5.16, шаг 2.5). */
object ReminderFormat {
    private const val DOT = " · "

    // --- Уведомления ---

    /** Каналы уведомлений: их видно в настройках телефона, каждый можно выключить отдельно. */
    const val CHANNEL_DIGEST = "Вечерняя сводка"
    const val CHANNEL_INSTANT = "Напоминания"

    /** Кнопка в уведомлении: сразу первая тренировка без дневника. */
    const val DIARY_ACTION = "Дневник"

    /** Заголовок сводки: «Нужно сделать: 3». */
    fun digestTitle(count: Int): String = HomeFormat.todoCount(count)

    /**
     * Текст сводки — пункты «Нужно сделать» по порядку через точку: «Группа не отмечена · 3 без дневника · 2 клиента
     * без записи». [items] — вид пункта и его число (`null` — пункт без числа). Несколько пунктов одного вида (сбор к двум
     * соревнованиям, шаг 5.42) складываются в один.
     */
    fun digest(items: List<Pair<TodoKind, Int?>>): String =
        items.groupBy({ it.first }, { it.second ?: 1 }).entries
            .joinToString(DOT) { (kind, counts) -> digestItem(kind, counts.sum()) }
            .replaceFirstChar { it.uppercaseChar() }

    private fun digestItem(kind: TodoKind, n: Int): String = when (kind) {
        TodoKind.CONFIRM_VISIT -> "уточнить, придёт ли " + RuText.count(n, "клиент", "клиента", "клиентов")
        TodoKind.UNMARKED_GROUPS ->
            if (n == 1) "группа не отмечена" else RuText.count(n, "группа", "группы", "групп") + " не отмечены"
        TodoKind.REMINDERS -> RuText.count(n, "напоминание", "напоминания", "напоминаний") + " без отметки"
        TodoKind.VACATION_NOTICE -> "предупредить об отпуске " + RuText.count(n, "клиента", "клиентов", "клиентов")
        TodoKind.COLLECT ->
            RuText.count(n, "участник", "участника", "участников") + RuText.plural(n, " не всё сдал", " не всё сдали", " не всё сдали") + " к старту"
        TodoKind.NO_DIARY -> RuText.digits(n.toLong()) + NBSP + "без дневника"
        TodoKind.FREED_TIME -> "освободилось время"
        TodoKind.WAIT_REMIND -> "пора записать " + RuText.count(n, "клиента", "клиентов", "клиентов")
        TodoKind.NOT_BOOKED -> RuText.count(n, "клиент", "клиента", "клиентов") + " без записи"
        TodoKind.GROUP_ABSENT -> "не ходят в группу: " + RuText.count(n, "ребёнок", "ребёнка", "детей")
        TodoKind.SPT_PURCHASE -> "СПТ ждут покупки"
        TodoKind.ADVANCE -> "введите аванс"
        TodoKind.RECONCILE -> "расхождения с 1С"
        TodoKind.NO_RATE -> "тренировки без ставки"
        TodoKind.BACKUP -> "нет резервной копии"
        TodoKind.CONSENT_REVOKED -> "отозвано согласие"
    }

    const val DAY_PLAN_TITLE = "План на день"

    /** «Аванс» 25-го в 19:00 (5.19): нажатие — окно ввода суммы в «Зарплате». */
    const val ADVANCE_TITLE = "Аванс"
    const val ADVANCE_TEXT = "Введите сумму аванса"

    /** «Сегодня 9 тренировок, первая в 08:00»; одна — «Сегодня 1 тренировка, в 08:00». */
    fun dayPlan(count: Int, first: LocalDateTime): String =
        "Сегодня " + CalendarFormat.trainings(count) + (if (count == 1) ", в$NBSP" else ", первая в$NBSP") + DateFormat.time(first.time)

    /** «Дневник сразу после тренировки»: «16:00–16:50 · заполните дневник»; заголовок — имя клиента или группа. */
    fun instantDiary(start: LocalDateTime, end: LocalDateTime): String = DateFormat.timeRange(start, end) + DOT + "заполните дневник"

    /** «Отметить группу сразу»: «18:00–18:45 · отметьте, кто пришёл»; заголовок — группа. */
    fun instantGroup(start: LocalDateTime, end: LocalDateTime): String = DateFormat.timeRange(start, end) + DOT + "отметьте, кто пришёл"

    // --- «Настройки → Дневник и напоминания» ---

    const val TITLE = "Уведомления"
    const val TODO = "Что попадает в «Нужно сделать»"
    const val DIARY = "Вести дневник"
    const val DIARY_NOTE = "После тренировки — что планировали, что сделали, как вёл себя клиент. Какие поля показывать, выбирают у вида тренировки"
    const val AUTO_DONE = "Автоотметка «Проведено»"
    const val AUTO_DONE_NOTE = "ПТ, сплит и СПТ отмечаются проведёнными сами в конце тренировки"
    const val DIGEST = "Вечерняя сводка"
    const val DIGEST_NOTE = "Одно уведомление вечером со всеми делами из «Нужно сделать» на «Главной». Если дел нет, не приходит"
    const val FOLLOWUP = "Клиенты без записи"
    const val FOLLOWUP_NOTE = "Попадают в «Нужно сделать», если недавно были на ПТ, сплите или СПТ и не записаны на следующую. Группы не считаются"
    const val RELIABILITY = "Надёжность клиентов"
    const val RELIABILITY_NOTE = "Сколько из последних тренировок клиент пришёл — в карточках и календаре. Видна только вам"
    const val FOLLOWUP_DAYS = "Был на тренировке за последние"
    const val CONFIRM = "Уточнить, придёт ли"
    const val CONFIRM_NOTE =
        "Попадают в «Нужно сделать», если сегодня у клиента ПТ, сплит или мини-группа, а его надёжность ниже порога"
    const val CONFIRM_BELOW = "Надёжность ниже"

    /** «Не ходят в группу» (шаг 5.46): два правила — каждое со своим выключателем и чипами. */
    const val GROUP_ABSENT = "Не ходят в группу"
    const val GROUP_ABSENT_NOTE =
        "Попадают в «Нужно сделать», если ребёнок в составе группы не приходил столько дней, а группа за это время занималась"
    const val GROUP_ABSENT_DAYS = "Нет на занятиях"
    const val GROUP_RARE = "Редко ходят в группу"
    const val GROUP_RARE_NOTE =
        "Попадают в «Нужно сделать», если из 10 и больше отмеченных занятий группы ребёнок пришёл на меньшую долю, чем порог"
    const val GROUP_RARE_BELOW = "Посещаемость ниже"

    /** «50 %» на чипе порога «Уточнить, придёт ли». */
    fun percent(n: Int): String = "$n$NBSP%"
    const val MORE = "Другие уведомления"
    const val INSTANT_DIARY = "Дневник сразу после тренировки"
    const val INSTANT_DIARY_NOTE = "Уведомление через 15 минут после конца, если дневник не заполнен. Без него напомнит только вечерняя сводка"
    const val INSTANT_GROUP = "Отметить группу сразу"
    const val INSTANT_GROUP_NOTE = "Уведомление через 15 минут после конца группы, если не отмечено, кто пришёл. Без него напомнит только вечерняя сводка"
    const val DAY_PLAN = "План на день утром"
    const val DAY_PLAN_NOTE = "Уведомление в 07:00: сколько сегодня тренировок и во сколько первая. В день без тренировок не приходит"
    /** Идущая тренировка на экране блокировки (шаг 5.53): строка настроек и канал уведомлений телефона. */
    const val LIVE = "Идущая тренировка"
    const val LIVE_NOTE = "На экране блокировки: кто сейчас, сколько осталось и кто следующий. Без звука и вибрации"
    const val ADVANCE = "Аванс"
    const val ADVANCE_NOTE = "Уведомление в день аванса в 19:00 — ввести, сколько пришло. Если сумма уже введена, не приходит"
    const val BLOCKED = "Уведомления «Персоналки» выключены в настройках телефона"
    const val BLOCKED_ACTION = "Включить"

    /** Поле времени сводки: «в 21:00». */
    fun at(time: LocalTime): String = "в$NBSP" + DateFormat.time(time)

    /** «14 дней» на чипе срока «без записи». */
    fun days(n: Int): String = RuText.count(n, "день", "дня", "дней")

    /** Строка раздела в «Настройках»: «Дневник · сводка в 21:00»; всё выключено — «Без дневника · без сводки». */
    fun summary(diary: Boolean, digest: Boolean, time: LocalTime): String =
        (if (diary) "Дневник" else "Без дневника") + DOT + if (digest) "сводка " + at(time) else "без сводки"
}
