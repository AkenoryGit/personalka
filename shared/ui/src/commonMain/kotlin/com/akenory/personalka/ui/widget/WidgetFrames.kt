package com.akenory.personalka.ui.widget

import androidx.compose.ui.graphics.toArgb
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.widget.WidgetDay
import com.akenory.personalka.domain.widget.WidgetMark
import com.akenory.personalka.domain.widget.WidgetMoney
import com.akenory.personalka.domain.widget.WidgetRules
import com.akenory.personalka.domain.widget.WidgetView
import com.akenory.personalka.ui.theme.PlaceColor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.yearMonth

/**
 * Кадры виджетов iPhone (шаги 5.10 и 5.58) — JSON, который читает `iosApp/PersonalkaWidgets/Model.swift`. Виджет на
 * Swift ничего не считает: берёт кадр по времени и рисует. Правила те же, что на Android, — [WidgetRules.view].
 *
 * - `days` — что меняется раз в сутки: число и календарь месяца, деньги, выплата. Недельная сетка считается здесь:
 *   у телефона может быть свой часовой пояс, а у клуба — свой.
 * - `colors` — цвета мест парами «день, ночь»; тренировки ссылаются на номер пары.
 * - `entries` — кадры с минуты `t` (секунды от 1970) на три дня вперёд ([WidgetRules.timeline]).
 * - `till` — с этой минуты последний кадр уже неправда: приложение не открывали несколько дней, виджет просит открыть.
 *
 * Меняются поля — меняется [VERSION]: сразу после обновления виджет ещё видит запись прежней сборки и умеет её читать.
 */
object WidgetFrames {
    const val VERSION: Int = 2

    fun json(day: WidgetDay, now: LocalDateTime): String {
        // Под карточкой большого виджета iPhone на любой модели помещаются две строки — столько и по умолчанию.
        val frames = WidgetRules.timeline(day, now).map { it to WidgetRules.view(day, it) }
        val dates = frames.map { it.first.date }.distinct()
        val colors = mutableListOf<String>()
        val color = { key: String -> (if (key in colors) colors.indexOf(key) else colors.size).also { if (it == colors.size) colors += key } }
        val entries = array(frames) { (t, v) -> entry(v, t, dates.indexOf(t.date), color) }
        return obj {
            field("v", VERSION)
            raw("days", array(dates) { date -> day(date, frames.first { it.first.date == date }.second) })
            raw("colors", array(colors) { key -> PlaceColor.of(key).let { "[" + quote(hex(it.tone(false).stripe.toArgb())) + "," + quote(hex(it.tone(true).stripe.toArgb())) + "]" } })
            raw("entries", entries)
            field("till", seconds(WidgetRules.nextUpdate(day, frames.last().first)))
        }
    }

    private fun day(date: LocalDate, v: WidgetView): String {
        val month = date.yearMonth
        return obj {
            field("day", date.day)
            field("skip", month.firstDay.dayOfWeek.isoDayNumber - 1)
            field("length", month.numberOfDays)
            field("noMoney", v.noMoney)
            val m = v.money ?: return@obj
            raw("money", money(m))
            m.paydayDate?.let {
                val (days, unit) = WidgetRules.paydayDays(it, date)
                raw("pay", obj { field("days", days); field("unit", unit); field("line", WidgetRules.paydayLine(m)) })
            }
        }
    }

    private fun money(m: WidgetMoney): String = obj {
        field("name", m.monthName); field("month", m.month); field("monthEnd", m.monthEnd); field("gain", m.todayGain)
        field("done", m.done); field("plan", m.planPercent); field("percent", m.percent); field("planDone", m.planDone)
        raw("curve", m.curve.joinToString(",", "[", "]")); raw("ahead", m.ahead.joinToString(",", "[", "]")); field("level", m.planLevel)
        raw("heat", m.heat.joinToString(",", "[", "]"))
        WidgetRules.bonus(m)?.let { b ->
            raw("bonus", obj { field("part", b.part); field("big", b.big); field("small", b.small); field("tier", b.tier); field("top", b.top) })
        }
    }

    private fun entry(v: WidgetView, t: LocalDateTime, dayIndex: Int, color: (String) -> Int): String = obj {
        field("t", seconds(t)); field("d", dayIndex); field("min", t.hour * 60 + t.minute)
        field("phase", v.phase.name); field("label", v.label)
        field("id", v.id); field("name", v.name); field("type", v.typePlace); field("color", v.color?.let(color))
        field("start", v.start?.let(::seconds)); field("end", v.end?.let(::seconds)); field("progress", v.progress)
        field("lockTime", WidgetRules.lockTime(v)); field("lockCount", WidgetRules.lockCount(v))
        v.clock.let { c ->
            raw("clock", obj { field("note", c.note); field("big", c.big); field("until", c.until?.let(::seconds)); field("sub", c.sub); field("bottom", c.bottom) })
        }
        v.lane.let { l ->
            raw("lane", obj { field("label", l.label); field("name", l.name); field("pill", l.pill); field("sub", l.sub); field("progress", l.progress) })
        }
        v.today.let { raw("today", obj { field("label", it.label); field("big", it.big); field("bottom", it.bottom) }) }
        v.strip?.let { s ->
            raw("strip", obj { field("from", s.from); field("to", s.to); raw("marks", array(s.marks) { "[${it.from},${it.to},${color(it.color)},${state(it)}]" }) })
        }
        v.mascot.let { m ->
            raw("mascot", obj { field("mood", m.mood.name); field("title", m.title); field("line", m.line); field("pill", m.pill); field("until", m.until?.let(::seconds)) })
        }
        raw("next", array(v.next) { r -> obj { field("id", r.id); field("time", r.time); field("name", r.name); field("type", r.typePlace); field("color", color(r.color)) } })
        field("more", v.more)
    }

    /** Тренировка на ленте дня: 0 — впереди, 1 — сделана, 2 — идёт. */
    private fun state(mark: WidgetMark): Int = if (mark.done) 1 else if (mark.running) 2 else 0

    private fun seconds(t: LocalDateTime): Long = ClubTime.toMillis(t) / 1000

    private fun hex(argb: Int): String = "#" + (argb and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()

    private fun <T> array(items: List<T>, item: (T) -> String): String = items.joinToString(",", "[", "]") { item(it) }

    /** Поля объекта JSON; пустые (`null`) не пишутся. */
    private class Obj {
        val parts = mutableListOf<String>()

        fun field(name: String, value: String?) {
            if (value != null) raw(name, quote(value))
        }

        fun field(name: String, value: Number?) {
            if (value != null) raw(name, value.toString())
        }

        fun field(name: String, value: Boolean) = raw(name, value.toString())

        fun raw(name: String, json: String) {
            parts += quote(name) + ":" + json
        }
    }

    private inline fun obj(build: Obj.() -> Unit): String = Obj().apply(build).parts.joinToString(",", "{", "}")

    /** Строка JSON в кавычках. */
    private fun quote(s: String): String = buildString {
        append('"')
        s.forEach { ch ->
            when {
                ch == '"' || ch == '\\' -> append('\\').append(ch)
                ch.code < 0x20 -> append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                else -> append(ch)
            }
        }
        append('"')
    }
}
