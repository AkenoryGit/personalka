package com.akenory.personalka.domain.widget

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.home.HomeRules
import com.akenory.personalka.domain.home.HomeSlot
import com.akenory.personalka.domain.watch.WatchSlot
import kotlinx.datetime.LocalDateTime

/**
 * Идущая тренировка на экране блокировки (шаг 5.53, только Android): тихое уведомление, пока тренировка идёт и её не
 * отметили. Берётся из расписания виджетов ([WidgetDay]) — в базу не ходит.
 *
 * @param title имя клиента или название группы.
 * @param text «ПТ · ББ · до 11:50», второй строкой — «Дальше в 12:00 · Морозов Д.» или «Последняя на сегодня».
 * @param publicText «ПТ · ББ · до 11:50» без имён: телефон, который прячет содержимое уведомлений, покажет только это.
 * @param untilText «до 11:50» — в строке состояния.
 * @param minutes сколько длится; [passed] — сколько минут прошло.
 */
data class LiveTraining(
    val id: String,
    val title: String,
    val text: String,
    val publicText: String,
    val untilText: String,
    val minutes: Int,
    val passed: Int,
    val end: LocalDateTime,
)

/** Правила идущей тренировки (шаг 5.53): что показать в эту минуту и когда начнётся следующая. */
object LiveRules {
    /** Вместо имени, когда телефон прячет содержимое уведомлений на экране блокировки. */
    const val PUBLIC_TITLE = "Идёт тренировка"
    const val LAST_TODAY = "Последняя на сегодня"

    /** Идущая в минуту [now] — та же «Сейчас», что на «Главной»; не идёт или уже отмечена — `null`. */
    fun now(day: WidgetDay, now: LocalDateTime): LiveTraining? {
        val id = HomeRules.nearest(day.slots.map { it.home() }, now)?.id ?: return null
        val s = day.slots.first { it.slot.id == id }.slot
        if (now < s.start) return null
        val minutes = s.durationMin.coerceAtLeast(1)
        val until = "до" + RuText.NBSP + DateFormat.time(s.end.time)
        val line = listOf(s.typeShort, s.placeShort, until).filter { it.isNotEmpty() }.joinToString(DOT)
        return LiveTraining(
            id = s.id,
            title = name(s),
            text = line + "\n" + next(day, s, now),
            publicText = line,
            untilText = until,
            minutes = minutes,
            passed = ClubTime.minutesBetween(s.start, now).coerceIn(0L, minutes.toLong()).toInt(),
            end = s.end,
        )
    }

    /** Начало следующей неотмеченной тренировки — на это время ставится будильник; впереди пусто — `null`. */
    fun nextStart(day: WidgetDay, now: LocalDateTime): LocalDateTime? =
        day.slots.map { it.slot }.filter { !it.marked && it.start > now }.minOfOrNull { it.start }

    /** Кто следующий сегодня; место — только когда оно другое: туда надо перейти. */
    private fun next(day: WidgetDay, current: WatchSlot, now: LocalDateTime): String {
        val s = day.slots.map { it.slot }
            .filter { !it.marked && it.id != current.id && it.start > now && it.start.date == now.date }
            .minWithOrNull(compareBy({ it.start }, { it.id })) ?: return LAST_TODAY
        val place = s.placeShort.takeIf { it.isNotEmpty() && it != current.placeShort }
        return listOfNotNull("Дальше в" + RuText.NBSP + DateFormat.time(s.start.time), name(s), place).joinToString(DOT)
    }

    private fun name(s: WatchSlot): String = s.name ?: s.typeShort

    private fun WidgetSlot.home() = HomeSlot(slot.id, slot.start, slot.durationMin, slot.group, cancelled = false, marked = slot.marked)

    private const val DOT = " · "
}
