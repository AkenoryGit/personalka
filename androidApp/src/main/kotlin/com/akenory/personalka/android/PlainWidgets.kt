package com.akenory.personalka.android

import android.graphics.Path
import android.graphics.PathMeasure
import androidx.compose.ui.graphics.toArgb
import com.akenory.personalka.android.WidgetBoard.Companion.rgb
import com.akenory.personalka.android.WidgetBoard.Companion.white
import com.akenory.personalka.domain.widget.WidgetMood
import com.akenory.personalka.domain.widget.WidgetMoney
import com.akenory.personalka.domain.widget.WidgetPhase
import com.akenory.personalka.domain.widget.WidgetRules
import com.akenory.personalka.domain.widget.WidgetView
import com.akenory.personalka.ui.reminders.AppLink
import com.akenory.personalka.ui.theme.PlaceColor
import kotlin.math.roundToInt
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/**
 * Обычные виджеты (шаги 5.9 и 5.58): спокойные, у каждого своя картинка — график месяца, календарь по дням, круг
 * времени, лента дня. Днём — светлая бумага приложения, ночью — тёмное «Сияние». Числа рисунка — из макета
 * `docs/mockups/widgets/src/plain.py`: 4 × 2 — 340 × 160, 2 × 2 — 160 × 160, 4 × 4 — 340 × 380.
 */
object PlainWidgets {
    /** Наименьшая высота большого: две строки «дальше». */
    const val LARGE_H = 346f
    private const val ROWS_Y = 252f
    private const val ROW = 34f
    private const val FOOTER = 26f

    /** Сколько строк «дальше» помещается в большой виджет высотой [h] единиц макета. */
    fun rows(h: Float): Int = ((h - ROWS_Y - FOOTER) / ROW).toInt().coerceIn(1, WidgetRules.MAX_ROWS)

    private class Paper(
        val back: Pair<Int, Int>, val text: Int, val muted: Int, val note: Int, val line: List<Int>, val area: Int, val track: Int, val faint: Int, val plan: Int,
        val plus: Int, val plusBack: Int, val gain: Int, val dot: Int, val heat: List<Int>, val check: Int,
    )

    private val DAY = Paper(
        back = rgb(0xFFFDF8) to rgb(0xEFEAE0), text = rgb(0x15171A), muted = rgb(0x5E5C56), note = rgb(0x4C4A45),
        line = listOf(rgb(0x00897B), rgb(0x2F6FD0), rgb(0x6A3FBF)), area = 0x2F6FD0, track = rgb(0xDDD8CC), faint = rgb(0xE4DFD3), plan = rgb(0x77746C),
        plus = rgb(0x0B6B34), plusBack = rgb(0xD3F0D8), gain = rgb(0x0B6B34), dot = rgb(0xE9502F),
        heat = listOf(rgb(0xE3DED2), rgb(0xB9DDD6), rgb(0x6FBDB2), rgb(0x2B948A), rgb(0x0B6660)), check = white(),
    )
    private val NIGHT = Paper(
        back = rgb(0x0F2B3C) to rgb(0x2A1E5C), text = rgb(0xF6F3EC), muted = rgb(0xD3DAE8), note = rgb(0xD3DAE8),
        line = listOf(rgb(0x5FF0D2), rgb(0x7CB8FF), rgb(0xB79BFF)), area = 0x6FD8E6, track = white(.17f), faint = white(.11f), plan = rgb(0xBAC3D6),
        plus = rgb(0x0C2B1A), plusBack = rgb(0x8CF0B4), gain = rgb(0x8CF0B4), dot = rgb(0xFF8A6E),
        heat = listOf(white(.12f), rgb(0x2C6E78), rgb(0x2F9C98), rgb(0x4BCBB6), rgb(0x9BF5DC)), check = rgb(0x0F2B3C),
    )

    private val WidgetBoard.paper get() = if (dark) NIGHT else DAY

    private fun WidgetBoard.back() {
        rect(0f, 0f, w, h, shader = diagonal(paper.back.first, paper.back.second))
        if (!dark) return
        rect(0f, 0f, w, h, shader = radial(w * .08f, 0f, w * .62f, 0f to rgb(0x1AA39A, .42f), 1f to rgb(0x1AA39A, 0f), ry = h * .62f))
        rect(0f, 0f, w, h, shader = radial(w, h, w * .7f, 0f to rgb(0x7A4BE0, .5f), 1f to rgb(0x7A4BE0, 0f), ry = h * .6f))
    }

    // --- Деньги: как рос месяц и дойдёт ли до плана ---

    fun WidgetBoard.medium(view: WidgetView?) {
        back()
        val m = view?.money
        if (m == null) {
            lull(0f, 58f, w - 22, h - 58, 3.6f)
            words(view?.noMoney ?: WidgetRules.NO_DATA, 20f, 44f, 22f, Ink.HEAVY, paper.text, w - 60)
            return
        }
        val more = h - 160
        // У высокого виджета график ниже, а сверху просторнее.
        val top = 58 + more * .25f
        val down = more * .12f
        val pill = m.todayGain?.let { width(it, 13.5f, Ink.BOLD) + 20 } ?: 0f
        // Широкая сумма не упирается в плашку: чуть мельче, а от 30 проходит под ней.
        val sum = (35 * (w - 42 - pill) / width(m.month, 35f, Ink.HEAVY)).coerceIn(30f, 35f)
        val wide = width(m.month, sum, Ink.HEAVY).coerceAtMost(w - 60)
        val planFrom = maxOf(w - 114, 20 + wide + 12 + width(WidgetRules.PLAN, 13f, Ink.SEMI))
        // Ноль — чуть выше края: в первые дни месяца точка «сегодня» не прячется в скруглённом углу.
        val planY = chart(m, 0f, top, w - 22, h - top - LIFT, 3.6f, planFrom, floor = h)
        if (planY != null) text(WidgetRules.PLAN, planFrom - 4, planY + 4.5f, 13f, Ink.SEMI, paper.muted, Side.END)
        text(m.monthName, 20f, 28 + down, 14f, Ink.SEMI, paper.muted, max = w - 44 - pill)
        text(m.month, 20f, 62 + down, sum, Ink.HEAVY, paper.text, max = w - 60)
        text(m.planPercent, 20f, 82 + down, 14.5f, Ink.BOLD, paper.text)
        pill(m.todayGain, w - 16, 13 + down * .5f, 13.5f, paper.plus, paper.plusBack, 10f, Ink.BOLD, Side.END)
        text(m.monthEnd, w - 22, h - 11, 13f, Ink.SEMI, paper.text, Side.END)
    }

    /**
     * График «Зарплаты»: заработано с начала месяца — линией, дальше прогноз — точками, план — пунктиром с [planFrom].
     * Высоты уже посчитаны в тысячных; тень под линией — до [floor]. Возвращает строку подписи «план».
     */
    private fun WidgetBoard.chart(
        m: WidgetMoney, x0: Float, y0: Float, wide: Float, high: Float, line: Float, planFrom: Float, step: Int = 1, floor: Float = y0 + high,
    ): Float? {
        if (m.curve.size < 2 && m.ahead.size < 2) {
            lull(x0, y0, wide, high, line)
            return null
        }
        val days = daysInMonth(now.date)
        val px = { i: Int -> x0 + wide * i / days }
        val py = { v: Int -> y0 + high - high * v / 1000f }
        val last = m.curve.lastIndex
        val points = m.curve.mapIndexed { i, v -> px(i) to py(v) }.filterIndexed { i, _ -> i % step == 0 || i == last }
        if (points.size > 1) {
            shape(
                smooth(points).apply {
                    lineTo(points.last().first, floor)
                    lineTo(points.first().first, floor)
                    close()
                },
                shader = vertical(points.minOf { it.second }, floor, 0f to rgb(paper.area, .34f), 1f to rgb(paper.area, .02f)),
            )
        }
        val planY = m.planLevel?.let(py)
        if (planY != null) line(planFrom, planY, x0 + wide, planY, 1.6f, paper.plan, floatArrayOf(3f, 5f))
        val ahead = m.ahead.mapIndexed { i, v -> px(last.coerceAtLeast(0) + i) to py(v) }
        if (ahead.size > 1) stroke(smooth(ahead), line, paper.line[2], dash = floatArrayOf(.1f, line * 1.9f))
        if (points.size > 1) stroke(smooth(points), line, shader = linear(x0, 0f, x0 + wide, 0f, 0f to paper.line[0], .55f to paper.line[1], 1f to paper.line[2]))
        val (x, y) = points.lastOrNull() ?: return planY
        val dotX = x.coerceAtLeast(14f)
        circle(dotX, y, line * 2.7f, (paper.dot and 0xFFFFFF) or 0x40000000)
        circle(dotX, y, line * 1.45f + 1.1f, paper.back.first)
        circle(dotX, y, line * 1.45f - 1.1f + .3f, paper.dot)
        return planY
    }

    /** Графику пока не из чего — тихая волна вместо пустоты. */
    private fun WidgetBoard.lull(x0: Float, y0: Float, wide: Float, high: Float, line: Float) {
        val points = listOf(0f to .1f, .3f to .3f, .55f to .42f, .8f to .7f, 1f to .82f).map { (x, y) -> x0 + wide * x to y0 + high * (1 - y) }
        stroke(smooth(points), line, paper.track, dash = floatArrayOf(.1f, line * 1.9f))
    }

    /** Плавная линия через точки: без петель, вниз не заваливается. */
    private fun smooth(points: List<Pair<Float, Float>>): Path = Path().apply {
        moveTo(points[0].first, points[0].second)
        for (i in 1 until points.size) {
            val (x0, y0) = points[i - 1]
            val (x1, y1) = points[i]
            val m = (x0 + x1) / 2
            cubicTo(m, y0, m, y1, x1, y1)
        }
    }

    // --- Месяц: календарь по дням, темнее — больше заработано ---

    fun WidgetBoard.month(view: WidgetView?) {
        back()
        val m = view?.money
        val first = LocalDate(now.date.year, now.date.month.number, 1)
        val skip = first.dayOfWeek.isoDayNumber - 1
        val days = daysInMonth(now.date)
        val rows = (skip + days + 6) / 7
        val cell = (w - 30 - 6 * GAP) / 7
        // Высота строки — под высоту виджета: шесть недель чуть ниже, у высоких клеток — чуть выше квадрата.
        val pitch = ((h - 60 - 7.5f) / rows).coerceAtMost(cell * 1.22f + 3.1f)
        val high = pitch - 3.1f
        val spare = (h - 60 - 7.5f - pitch * rows).coerceAtLeast(0f)
        val top = 60 + spare * .6f
        for (day in 1..days) {
            val i = skip + day - 1
            val x = 15 + i % 7 * (cell + GAP)
            val y = top + i / 7 * pitch
            val radius = minOf(4.6f, high * .32f)
            if (day > now.date.day || m == null) {
                val path = Path().apply { addRoundRect(x + .8f, y + .8f, x + cell - .8f, y + high - .8f, radius - .6f, radius - .6f, Path.Direction.CW) }
                stroke(path, 1.3f, (paper.plan and 0xFFFFFF) or 0xBF000000.toInt(), dash = floatArrayOf(2.2f, 2.4f), round = false)
                continue
            }
            rect(x, y, x + cell, y + high, paper.heat[m.heat.getOrElse(day - 1) { 0 }.coerceIn(0, 4)], radius)
            if (day == now.date.day) {
                val path = Path().apply { addRoundRect(x - 2.2f, y - 2.2f, x + cell + 2.2f, y + high + 2.2f, radius + 1.8f, radius + 1.8f, Path.Direction.CW) }
                stroke(path, 2.4f, paper.dot)
            }
        }
        val down = spare * .3f
        if (m == null) {
            words(view?.noMoney ?: WidgetRules.NO_DATA, 15f, 28 + down, 15.5f, Ink.HEAVY, paper.text, w - 28)
            return
        }
        val percent = text(m.percent, w - 15, 26 + down, 13f, Ink.BOLD, paper.text, Side.END)
        text(m.monthName, 15f, 26 + down, 13f, Ink.SEMI, paper.muted, max = w - 36 - percent)
        text(m.month, 15f, 50 + down, 24f, Ink.HEAVY, paper.text, max = w - 28)
    }

    // --- Сейчас: время бежит по краю ---

    fun WidgetBoard.now(view: WidgetView?) {
        back()
        val inset = 7.5f
        val r = 21f
        val path = Path().apply {
            moveTo(w / 2, inset)
            lineTo(w - inset - r, inset)
            arcTo(w - inset - 2 * r, inset, w - inset, inset + 2 * r, -90f, 90f, false)
            lineTo(w - inset, h - inset - r)
            arcTo(w - inset - 2 * r, h - inset - 2 * r, w - inset, h - inset, 0f, 90f, false)
            lineTo(inset + r, h - inset)
            arcTo(inset, h - inset - 2 * r, inset + 2 * r, h - inset, 90f, 90f, false)
            lineTo(inset, inset + r)
            arcTo(inset, inset, inset + 2 * r, inset + 2 * r, 180f, 90f, false)
            lineTo(w / 2, inset)
        }
        stroke(path, 7f, paper.track)
        val progress = view?.progress
        if (progress != null) {
            val measure = PathMeasure(path, false)
            val done = Path()
            measure.getSegment(0f, measure.length * progress / 1000f, done, true)
            if (progress > 0) stroke(done, 7f, tone(view.color))
        }
        val cx = w / 2
        val room = w - 38
        val shift = (h - 160) / 2
        if (view == null) {
            words(WidgetRules.NO_DATA, cx, 78 + shift, 17f, Ink.HEAVY, paper.text, room, Side.CENTER)
            return
        }
        val clock = view.clock
        if (view.name == null) {
            text(clock.note, cx, 74 + shift, 22f, Ink.HEAVY, paper.text, Side.CENTER, room)
            clock.sub?.let { words(it, cx, 96 + shift, 13.5f, Ink.SEMI, paper.muted, room, Side.CENTER, step = 18f) }
            return
        }
        text(clock.note, cx, 40 + shift, 13f, Ink.SEMI, paper.muted, Side.CENTER, room - 8)
        val until = clock.until
        if (until != null) countdown(until, cx, 76 + shift, 38f, paper.text, Side.CENTER, room) else text(clock.big, cx, 76 + shift, 38f, Ink.HEAVY, paper.text, Side.CENTER, room)
        text(view.name, cx, 99 + shift, 17f, Ink.BOLD, paper.text, Side.CENTER, room)
        text(view.typePlace, cx, 117 + shift, 13.5f, Ink.SEMI, paper.muted, Side.CENTER, room)
        text(clock.bottom, cx, 138 + shift, 13f, Ink.SEMI, paper.text, Side.CENTER, room - 8)
    }

    private fun WidgetBoard.tone(key: String?): Int = PlaceColor.of(key).tone(dark).stripe.toArgb()

    private fun Int.clear(alpha: Float): Int = rgb(this and 0xFFFFFF, alpha)

    // --- Большой: деньги, весь день лентой, кто сейчас и дальше ---

    fun WidgetBoard.large(view: WidgetView?) {
        back()
        val m = view?.money
        val wide = w - 340
        when {
            view == null -> words(WidgetRules.NO_DATA, 20f, 60f, 26f, Ink.HEAVY, paper.text, w - 40)
            m == null -> words(view.noMoney.orEmpty(), 20f, 48f, 23f, Ink.HEAVY, paper.text, w - 60)
            else -> {
                val x0 = 190 + wide * .35f
                val planY = chart(m, x0, 20f, w - 20 - x0, 66f, 3.2f, planFrom = x0 + 36, step = 3)
                if (planY != null) text(WidgetRules.PLAN, x0 + 32, planY + 4.5f, 12.5f, Ink.SEMI, paper.muted, Side.END)
                text(m.monthName, 20f, 30f, 14f, Ink.SEMI, paper.muted)
                text(m.month, 20f, 64f, 33f, Ink.HEAVY, paper.text, max = x0 - 26)
                if (m.todayGain != null) text(m.todayGain, 20f, 86f, 14.5f, Ink.BOLD, paper.gain, max = x0 - 26) else text(m.planPercent, 20f, 86f, 14.5f, Ink.BOLD, paper.text, max = x0 - 26)
            }
        }
        if (view == null) {
            peek(WidgetMood.HELLO, 92f)
            return
        }
        strip(view)
        card(view)
        var y = ROWS_Y
        view.next.forEach { row ->
            rect(16f, y, w - 16, y + 30, tone(row.color).clear(if (dark) .17f else .15f), 10f)
            rect(16f, y, 21f, y + 30, tone(row.color), 2.5f)
            text(row.time, 30f, y + 20, 14f, Ink.BOLD, paper.text)
            val type = text(row.typePlace, w - 26, y + 20, 13f, Ink.SEMI, paper.note, Side.END, max = w * .4f)
            text(row.name, 78f, y + 20, 15f, Ink.BOLD, paper.text, max = w - 26 - type - 8 - 78)
            tap(16f, y, w - 16, y + 30, AppLink.Card(row.id), "${row.time} ${row.name}")
            y += ROW
        }
        // Дальше пусто — подпись встаёт сразу под карточку, а место внизу занимает Тюля.
        val free = view.next.isEmpty()
        val line = if (free) 262f else h - 10
        val todo = view.todo?.takeIf { view.phase == WidgetPhase.DONE || view.phase == WidgetPhase.EMPTY }
        if (todo != null) {
            val need = "${WidgetRules.TODO} · $todo"
            val long = width(need, 13f, Ink.SEMI)
            circle(w / 2 - long / 2 - 4, line - 4.5f, 3.2f, paper.dot)
            text(need, w / 2 + 6, line, 13f, Ink.SEMI, paper.text, Side.CENTER)
        } else {
            text(view.more, w / 2, line, 13f, Ink.SEMI, paper.muted, Side.CENTER, max = w - 32)
        }
        if (free) peek(view.mascot.mood, if (todo == null && view.more == null) 254f else 272f)
    }

    /** Тюля выглядывает снизу посередине: макушка — на высоте [top]. */
    private fun WidgetBoard.peek(mood: WidgetMood, top: Float) {
        val k = ((h - top) / PEEK).coerceIn(.4f, 1.1f)
        seal(BrightWidgets.art(mood), w / 2 - 100 * k, h - PEEK * k, k)
    }

    /** День лентой: сделанные — с галочкой, впереди — светлее, черта — сейчас. */
    private fun WidgetBoard.strip(view: WidgetView) {
        rect(16f, 108f, w - 16, 142f, paper.faint, 12f)
        val strip = view.strip
        if (strip == null) {
            text(WidgetRules.NO_TODAY, w / 2, 129.5f, 13f, Ink.SEMI, paper.muted, Side.CENTER)
            return
        }
        val px = { minute: Int -> 20 + (w - 40) * (minute - strip.from) / (strip.to - strip.from).toFloat() }
        strip.marks.forEach { mark ->
            val left = px(mark.from)
            val right = maxOf(px(mark.to), left + 6)
            rect(left, 113f, right, 137f, tone(mark.color).clear(if (mark.done || mark.running) 1f else .42f), 6f)
            if (mark.done && right - left > 11) stroke("M${(left + right) / 2 - 4},125 l3,3.2 l5.4,-6", 2.3f, paper.check)
        }
        if (view.phase == WidgetPhase.NOW || view.phase == WidgetPhase.NEXT) {
            val x = px(strip.now.coerceIn(strip.from, strip.to))
            line(x, 105f, x, 145f, 3f, paper.dot)
            circle(x, 104f, 4.4f, paper.dot)
        }
        val middle = ((strip.from + strip.to) / 2 / 60f).roundToInt() * 60
        text(hour(strip.from), 20f, 159f, 12f, Ink.SEMI, paper.muted)
        text(hour(middle), px(middle), 159f, 12f, Ink.SEMI, paper.muted, Side.CENTER)
        text(hour(strip.to), w - 20, 159f, 12f, Ink.SEMI, paper.muted, Side.END)
    }

    /** Идущая или ближайшая: карточка наполняется временем. */
    private fun WidgetBoard.card(view: WidgetView) {
        val top = 172f
        val bottom = 242f
        val color = if (view.name == null) paper.muted else tone(view.color)
        val row = Path().apply { addRoundRect(16f, top, w - 16, bottom, 18f, 18f, Path.Direction.CW) }
        val edge = view.progress?.takeIf { it > 0 }?.let { 16 + (w - 32) * it / 1000f }
        canvas.save()
        canvas.clipPath(row)
        rect(16f, top, w - 16, bottom, if (dark) white(.1f) else color.clear(.16f))
        if (edge != null) rect(16f, top, edge, bottom, color.clear(if (dark) .42f else .24f))
        canvas.restore()
        val clock = view.clock
        if (view.name == null) {
            text(clock.note, 32f, 204f, 22f, Ink.HEAVY, paper.text, max = w - 64)
            text(clock.sub, 32f, 226f, 14f, Ink.SEMI, paper.text, max = w - 64)
            return
        }
        val until = clock.until
        val big = if (until != null) countdown(until, w - 32, 206f, 25f, paper.text, Side.END, 110f) else text(clock.big, w - 32, 206f, 25f, Ink.HEAVY, paper.text, Side.END, max = 110f)
        val note = text(clock.note, w - 32, 226f, 13f, Ink.SEMI, paper.note, Side.END, max = 130f)
        val title = text(view.name, 32f, 204f, 22f, Ink.HEAVY, paper.text, max = w - 64 - big - 10)
        val sub = text(clock.sub, 32f, 226f, 14f, Ink.SEMI, paper.text, max = w - 64 - note - 8)
        // Яркая черта — только между словами: по буквам и цифрам она бы их перечеркнула.
        if (edge != null && (edge < 28 || edge - 3 > w - 28 || edge - 3 > 36 + maxOf(title, sub) && edge < w - 36 - maxOf(big, note))) {
            canvas.save()
            canvas.clipPath(row)
            rect(edge - 3, top, edge, bottom, color)
            canvas.restore()
        }
        view.id?.let { tap(16f, top, w - 16, bottom, AppLink.Card(it), "${clock.note} ${view.name.orEmpty()}") }
    }

    private fun hour(minute: Int): String = (minute / 60).toString().padStart(2, '0')

    private fun daysInMonth(date: LocalDate): Int {
        val first = LocalDate(date.year, date.month.number, 1)
        return first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
    }

    private const val GAP = 3.7f
    private const val LIFT = 10f

    /** Столько от Тюли видно, когда он выглядывает: ниже — уже за краем. */
    private const val PEEK = 168f
}
