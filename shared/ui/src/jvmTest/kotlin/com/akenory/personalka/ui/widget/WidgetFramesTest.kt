package com.akenory.personalka.ui.widget

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.watch.WatchSlot
import com.akenory.personalka.domain.widget.WidgetDay
import com.akenory.personalka.domain.widget.WidgetMoney
import com.akenory.personalka.domain.widget.WidgetSlot
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/**
 * Кадры виджетов iPhone (шаг 5.58). [writesEveryState] кладёт в `build/widget-frames` JSON всех состояний — тех же, что в
 * `docs/mockups/widgets/src/WidgetShots.kt` для Android; по нему `iosApp/tools/widgets` рисует картинки на любом
 * компьютере. Имена и суммы придуманные.
 */
class WidgetFramesTest {
    private val today = LocalDate(2026, 12, 28)
    private val n = "\u00A0"

    private fun slot(id: String, h: Int, name: String, type: String = "ПТ", place: String = "ББ", color: String = "blue", marked: Boolean = false, date: LocalDate = today) =
        WidgetSlot(WatchSlot(id, LocalDateTime(date, LocalTime(h, 0)), 50, type, place, name, group = false, marked = marked), color)

    /** Месяц: шесть дней в неделю, к 28-му — 168 300 ₽ из 180 000 ₽ плана. */
    private val paid = List(28) { i -> if ((i + 1) % 7 == 6) 0 else listOf(5400, 7900, 6100, 9300, 4200, 7400, 8600)[(i * 3) % 7] }
    private val curve = paid.runningFold(0) { a, b -> a + b }.let { sum -> sum.map { (it * 1000L / (200_000L * sum.last() / 168_300)).toInt() } }
    private val money = WidgetMoney(
        monthName = "Декабрь", month = "168${n}300${n}₽", monthEnd = "к концу ≈${n}186${n}400${n}₽", todayGain = "+6${n}900${n}₽ сегодня",
        daySum = "+6${n}900${n}₽", done = 935, planPercent = "94${n}% плана", curve = curve, ahead = curve.last().let { listOf(it, it + 35, it + 60, it + 92) },
        planLevel = 900, heat = paid.map { if (it == 0) 0 else 1 + (it - 4200) * 3 / 5100 }, tier = 2, ptCount = 126, tierNext = 140, tierToNext = 14,
        hasTiers = true, paydayDate = LocalDate(2027, 1, 10), paydayAmount = "≈${n}103${n}980${n}₽",
    )

    private val slots = listOf(
        slot("p1", 7, "Смирнова И.", marked = true), slot("p2", 8, "Орлов К.", marked = true), slot("p3", 9, "Белова Е.", marked = true),
        slot("a", 11, "Никитин А."), slot("b", 12, "Морозов Д."), slot("c", 13, "Белова Е., Носова Е.", "Сплит", "ББ", "indigo"),
        slot("d", 15, "Дельфины (6)", "Группа", "МБ", "teal"), slot("e", 16, "Зайцев П.", "ПТ", "Зал", "amber"), slot("f", 17, "Крылова А."),
        slot("g", 18, "Соколов М."), slot("h", 19, "Лебедева О."), slot("i", 20, "Фомин Р."),
    ) + listOf("Орлов К.", "Смирнова И.", "Громова Л.", "Павлов Т.", "Зайцев П.", "Никитин А.").mapIndexed { i, name -> slot("t$i", 8 + i, name, date = LocalDate(2026, 12, 29)) }
    private val day = WidgetDay(today, slots, money)

    private fun at(h: Int, m: Int, date: LocalDate = today) = LocalDateTime(date, LocalTime(h, m))

    private fun parse(d: WidgetDay, now: LocalDateTime) = Json.parseToJsonElement(WidgetFrames.json(d, now)).jsonObject

    private fun JsonObject.at(name: String) = getValue(name).jsonObject

    private fun JsonObject.text(name: String) = get(name)?.jsonPrimitive?.content

    private fun JsonObject.list(name: String) = getValue(name).jsonArray

    private fun seconds(t: LocalDateTime) = ClubTime.toMillis(t) / 1000

    @Test
    fun firstFrameIsThisMinute() {
        val file = parse(day, at(11, 24))
        assertEquals(WidgetFrames.VERSION, file.getValue("v").jsonPrimitive.int)
        val e = file.list("entries")[0].jsonObject
        assertEquals(seconds(at(11, 24)), e.getValue("t").jsonPrimitive.long)
        assertEquals("684", e.text("min"))
        assertEquals("NOW", e.text("phase"))
        assertEquals("480", e.text("progress"))
        assertEquals("до${n}11:50", e.text("lockTime"))
        assertEquals("сегодня 12", e.text("lockCount"))
        assertEquals("осталось", e.at("clock").text("note"))
        assertEquals(seconds(at(11, 50)).toString(), e.at("clock").text("until"))
        assertNull(e.at("clock")["big"])
        assertEquals("TRAIN", e.at("mascot").text("mood"))
        assertEquals(listOf("Морозов Д.", "Белова Е., Носова Е."), e.list("next").map { it.jsonObject.text("name") })
        assertEquals("ещё 6 · последняя в${n}20:00", e.text("more"))
        // Лента: сделанная, идущая и будущая; цвет — номер пары.
        val marks = e.at("strip").list("marks").map { m -> m.jsonArray.map { it.jsonPrimitive.int } }
        assertEquals(listOf(listOf(420, 470, 0, 1), listOf(660, 710, 0, 2), listOf(780, 830, 1, 0)), listOf(marks[0], marks[3], marks[5]))
        assertEquals(listOf("#2D84E0", "#57A1F6"), file.list("colors")[0].jsonArray.map { it.jsonPrimitive.content })
        // Приложение не открывали три дня: последний кадр — полночь, до пяти утра он ещё верен.
        assertEquals(seconds(at(5, 0, LocalDate(2026, 12, 31))).toString(), file.text("till"))
        // Дальше — каждые пять минут тренировки, и каждый кадр знает свой день.
        val next = file.list("entries").map { it.jsonObject }
        assertEquals(seconds(at(11, 25)), next[1].getValue("t").jsonPrimitive.long)
        assertEquals(next.map { it.text("t")!!.toLong() }, next.map { it.text("t")!!.toLong() }.sorted())
        assertEquals("28", file.list("days")[next[0].getValue("d").jsonPrimitive.int].jsonObject.text("day"))
        assertEquals("29", file.list("days")[next.last { it.text("min") == "0" }.let { next.first { e -> e.text("min") == "0" } }.getValue("d").jsonPrimitive.int].jsonObject.text("day"))
    }

    @Test
    fun moneyAndCalendarArePerDay() {
        val days = parse(day, at(11, 24)).list("days").map { it.jsonObject }
        // Декабрь 2026-го начинается со вторника.
        assertEquals(listOf("28", "1", "31"), listOf("day", "skip", "length").map { days[0].text(it) })
        assertEquals("+6${n}900${n}₽ сегодня", days[0].at("money").text("gain"))
        assertEquals("94$n%", days[0].at("money").text("percent"))
        assertEquals("ещё 14${n}ПТ", days[0].at("money").at("bonus").text("big"))
        assertEquals(listOf("13", "дней", "10.01 · ≈${n}103${n}980${n}₽"), listOf("days", "unit", "line").map { days[0].at("pay").text(it) })
        assertNull(days[1].at("money")["gain"])
        assertEquals("12", days[1].at("pay").text("days"))
        // Новый год: месяц ещё не посчитан — виджет просит открыть приложение, а не настроить зарплату.
        val january = parse(day.copy(date = LocalDate(2026, 12, 31), slots = emptyList()), at(20, 0, LocalDate(2026, 12, 31))).list("days")[1].jsonObject
        assertEquals(listOf("1", "4", "31", "Откройте Персоналку"), listOf("day", "skip", "length", "noMoney").map { january.text(it) })
        assertNull(january["money"])
        assertEquals("Зарплата ещё не настроена", parse(day.copy(money = null), at(11, 24)).list("days")[0].jsonObject.text("noMoney"))
    }

    @Test
    fun anyNameIsValidJson() {
        val name = "\"Кит\" \\ Ко\n\t👶 ё"
        val e = parse(WidgetDay(today, listOf(slot("q", 12, name)), null), at(11, 0)).list("entries")[0].jsonObject
        assertEquals(name, e.text("name"))
    }

    @Test
    fun writesEveryState() {
        val out = File("build/widget-frames").apply { mkdirs() }
        val dots = "•••${n}₽"
        val tomorrow = LocalDate(2026, 12, 29)
        val august = LocalDate(2026, 8, 1)
        val first = WidgetMoney(
            monthName = "Август", month = "0${n}₽", monthEnd = "к концу ≈${n}1${n}234${n}567${n}₽", todayGain = "сегодня ≈${n}13${n}880${n}₽", dayLabel = "Сегодня будет",
            daySum = "≈${n}13${n}880${n}₽", done = 0, planPercent = "0${n}% плана", curve = listOf(0, 0), ahead = List(31) { it * 33 }, planLevel = 760, heat = listOf(0),
            tier = 1, ptCount = 0, tierNext = 90, tierToNext = 90, hasTiers = true, paydayDate = LocalDate(2026, 8, 25), paydayAmount = "≈${n}15${n}000${n}₽",
        )
        val alone = WidgetDay(august, listOf(slot("z", 9, "Константинопольская Е.", date = august)), first)
        val idle = money.copy(
            month = "0${n}₽", curve = List(9) { 0 }, ahead = List(24) { it * 38 }, planPercent = "0${n}% плана", todayGain = null, daySum = "+0${n}₽", done = 0,
            heat = List(8) { 0 }, paydayDate = tomorrow,
        )
        val win = money.copy(done = 1000, planPercent = "101${n}% плана", planDone = true, planToday = true, tier = 3, tierNext = null, tierToNext = null, paydayDate = today)
        val hidden = money.copy(month = dots, todayGain = null, daySum = dots, paydayAmount = null, hidden = true, monthEnd = "к концу ≈${n}104${n}%")
        val states = mapOf(
            "day" to (day to at(11, 24)), "morning" to (day to at(6, 20)), "soon" to (day to at(11, 50)), "break" to (day to at(14, 10)),
            "evening" to (day to at(21, 5)), "last" to (day to at(20, 24)),
            "hidden" to (day.copy(money = hidden) to at(11, 24)),
            // Нет строки «к концу». На iPhone расписание и процент плана всё равно должны читаться.
            "noForecast" to (day.copy(money = money.copy(monthEnd = null)) to at(11, 24)),
            "hiddenNoPlan" to (day.copy(money = hidden.copy(monthEnd = null, done = null, planPercent = null, planLevel = null)) to at(11, 24)),
            "nosalary" to (day.copy(money = null) to at(11, 24)),
            "noplan" to (day.copy(money = money.copy(done = null, planPercent = null, planLevel = null, hasTiers = false)) to at(11, 24)),
            "off" to (day.copy(slots = slots.filter { it.slot.start.date != today }) to at(11, 24)),
            "empty" to (day.copy(slots = emptyList()) to at(11, 24)),
            "win" to (day.copy(money = win) to at(14, 10)),
            "oneahead" to (day.copy(slots = slots.filter { it.slot.start.date == today } + slot("t0", 8, "Орлов К.", date = tomorrow)) to at(21, 5)),
            "idle" to (WidgetDay(LocalDate(2026, 12, 8), emptyList(), idle) to at(13, 0, LocalDate(2026, 12, 8))),
            "first" to (alone to at(8, 30, august)),
            "long" to (alone.copy(money = first.copy(month = "1${n}234${n}567${n}₽", planPercent = "100${n}% плана", done = 1000)) to at(9, 10, august)),
        )
        states.forEach { (name, state) -> File(out, "$name.json").writeText(WidgetFrames.json(state.first, state.second)) }
        // Двенадцать тренировок в день на три дня вперёд: запись остаётся небольшой.
        val busy = WidgetDay(today, (0..2).flatMap { d -> (7..18).map { h -> slot("$d-$h", h, "Константинопольская Е.", date = LocalDate(2026, 12, 28 + d)) } }, money)
        val size = WidgetFrames.json(busy, at(0, 5)).length
        assertTrue(size < 400_000, "Кадры виджетов: $size символов")
    }
}
