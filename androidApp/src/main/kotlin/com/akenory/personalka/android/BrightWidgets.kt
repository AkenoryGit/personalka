package com.akenory.personalka.android

import com.akenory.personalka.R
import com.akenory.personalka.android.WidgetBoard.Companion.rgb
import com.akenory.personalka.android.WidgetBoard.Companion.white
import com.akenory.personalka.domain.widget.WidgetMood
import com.akenory.personalka.domain.widget.WidgetPhase
import com.akenory.personalka.domain.widget.WidgetRules
import com.akenory.personalka.domain.widget.WidgetStrip
import com.akenory.personalka.domain.widget.WidgetView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Яркие виджеты (шаги 5.9б и 5.58): каждый — сцена во весь размер, без слов понятно, как дела. Числа рисунка — из
 * макета `docs/mockups/widgets/src/scenes.py`: 4 × 2 — 340 × 160, 2 × 2 — 160 × 160. Клетка выше или шире — лишнее
 * достаётся воде, небу и Тюле. День и ночь не различаются: сцена своя, а у «Дня» небо меняется по часам.
 */
object BrightWidgets {
    // --- Бассейн плана: вода поднимается к отметке ---

    fun WidgetBoard.pool(view: WidgetView?) {
        val more = h - 160
        val m = view?.money
        val part = m?.done?.let { it / 1000f }
        val top = 38f
        // В начале месяца воды — на донышке; план не задан — просто полбассейна, без отметки.
        val y = top + (h - top) * (1 - (part ?: .5f).coerceIn(.05f, 1f))
        rect(0f, 0f, w, h, shader = vertical(0f, h, 0f to rgb(0x0E4A9C), 1f to rgb(0x072A5E)))
        var q = 20f
        while (q < w) {
            line(q, 0f, q, h, 1f, white(.07f), round = false)
            q += 20
        }
        q = 14f
        while (q < h) {
            line(0f, q, w, q, 1f, white(.07f), round = false)
            q += 20
        }
        if (part != null) line(0f, top, w, top, 2f, white(.75f), floatArrayOf(7f, 6f), round = false)

        shape(wave(y, 7f, 86f, 20f), shader = vertical(y - 4, h, 0f to rgb(0x63C5FF, .85f), 1f to rgb(0x1565C0, .85f)))
        val swims = part != null && part > .8f
        val k = (if (swims) .6f else .68f) * (1 + more / 160 * .45f)
        val sealTop = (y - (if (swims) 92 else 103) * k).coerceAtLeast(2 - 20 * k)
        seal(
            when {
                m?.planDone == true -> R.drawable.widget_happy
                swims -> R.drawable.widget_swim
                else -> R.drawable.widget_hello
            },
            w - 24 - 106 * k - (if (swims) 42 else 53), sealTop, k,
        )
        // У поверхности вода прозрачнее, глубже тела не видно.
        val deep = maxOf(y + 60, h) - y - 3
        shape(
            wave(y + 9, 6f, 96f, -14f),
            shader = vertical(y + 3, y + 3 + deep, 0f to rgb(0x2A8FE6, .62f), 34 / deep to rgb(0x1A73CF, .93f), 50 / deep to rgb(0x1565C0), 1f to rgb(0x0A3C8F)),
        )
        stroke(wave(y + 9, 6f, 96f, -14f, bottom = null), 2.4f, shader = linear(0f, 0f, w, 0f, 0f to rgb(0xD6F1FF, 0f), .5f to rgb(0xD6F1FF, 0f), .68f to rgb(0xD6F1FF, .95f), 1f to rgb(0xD6F1FF, .95f)))
        listOf(150f to 16f, 196f to 26f, 300f to 18f).forEach { (x0, wide) ->
            val x = x0 + w - 340
            shape(
                android.graphics.Path().apply {
                    moveTo(x, y + 14)
                    rLineTo(wide, 0f)
                    rLineTo(wide + 26, h)
                    rLineTo(-wide - 52, 0f)
                    close()
                },
                shader = vertical(y + 14, y + 14 + h, 0f to white(0f), .2f to white(.11f), 1f to white(0f)),
            )
        }
        listOf(Triple(222f, 128f, 4f), Triple(236f, 112f, 2.6f), Triple(318f, 120f, 5f), Triple(306f, 138f, 3f), Triple(206f, 146f, 3f)).forEach { (x, by, r) ->
            if (by + more > y + 16) bubble(x + w - 340, by + more, r)
        }
        // Под буквами вода темнее; нет отметки «план» — тень до самого верха, без видимого края.
        rect(0f, if (part == null) 0f else top + 2, 232f, h, shader = linear(0f, 0f, 232f, 0f, 0f to rgb(0x062A63, .5f), .55f to rgb(0x062A63, .36f), 1f to rgb(0x062A63, 0f)))

        if (part != null) pill(WidgetRules.PLAN, 20f, top - 11, 12f, rgb(0x0A3C8F), rgb(0xFFD54A), 9f, Ink.BOLD)
        val room = w - 152 * (1 + more / 160 * .3f)
        if (m == null) {
            words(view?.noMoney ?: WidgetRules.NO_DATA, 20f, 108 + more, 21f, Ink.HEAVY, white(), room)
            return
        }
        text(m.monthName, 20f, 78 + more, 14f, Ink.MEDIUM, white(.95f))
        text(m.month, 20f, 113 + more, 36f, Ink.HEAVY, white(), max = room)
        text(m.planPercent ?: WidgetRules.NO_PLAN, 20f, 138 + more, 17f, Ink.BOLD, white(), max = room)
    }

    // --- Дорожка: Тюля плывёт вместе с тренировкой ---

    fun WidgetBoard.lane(view: WidgetView?) {
        val more = h - 160
        val pool = 84 + more * .35f
        val k = ((h - pool) / 76).coerceIn(1f, 1.5f)
        rect(0f, 0f, w, h, shader = vertical(0f, h, 0f to rgb(0x00796B), 1f to rgb(0x004D43)))
        rect(0f, pool, w, h, shader = vertical(pool, h, 0f to rgb(0x2AD1C0), 1f to rgb(0x00897B)))
        var y = pool + 16
        while (y < h) {
            var x = -20f + (y.toInt() * 7) % 31
            while (x < w) {
                stroke("M$x,$y q14,-9 28,0 q14,9 28,0", 2.4f, white(.2f))
                x += 56
            }
            y += 14
        }
        // Финиш — жёлтый щит с крестом.
        rect(w - 15, pool + 6, w, h, rgb(0xFFC93C))
        line(w - 15, (pool + h) / 2 + 1, w, (pool + h) / 2 + 1, 3.4f, rgb(0x7A5200), round = false)
        line(w - 7, pool + 6, w - 7, h, 3.4f, rgb(0x7A5200), round = false)
        rope(pool - 3, 0f)

        val part = (view?.lane?.progress ?: 0) / 1000f
        moved(104 * k + (w - 196 * k) * part, pool, k) {
            // Тренировка идёт — за Тюлей след и брызги; ждёт или закончил — вода спокойная.
            val swims = view?.phase == WidgetPhase.NOW
            if (swims) {
                listOf(floatArrayOf(92f, 30f, 27f, 4f, .7f), floatArrayOf(100f, 46f, 38f, 5f, .9f), floatArrayOf(90f, 24f, 50f, 4f, .65f), floatArrayOf(136f, 22f, 29f, 3f, .4f), floatArrayOf(160f, 26f, 44f, 3f, .4f))
                    .forEach { (from, long, at, wide, alpha) -> line(-from, at, -from - long, at, wide, white(alpha)) }
            }
            art(R.drawable.widget_lane, -110 * .84f, 32 - 74 * .84f, 194 * .84f, 114 * .84f)
            val foam = "M-86,46 q14,-9 28,0 t28,0 t28,0 t28,0 t28,0 t26,0"
            // Живот под водой: к краям плёнка воды сходит на нет.
            shape("$foam V${(h - pool) / k + 10} H-86 Z", shader = radial(0f, 44f, 92f, 0f to rgb(0x12A594, .72f), .55f to rgb(0x12A594, .62f), 1f to rgb(0x12A594, 0f), ry = 34f))
            stroke(foam, 4.6f, white(.95f))
            if (swims) {
                listOf(Triple(78f, -10f, 3.4f), Triple(86f, 0f, 2.6f), Triple(80f, 8f, 3f), Triple(32f, -54f, 2.6f), Triple(24f, -62f, 1.8f), Triple(-94f, -6f, 3f), Triple(-102f, 4f, 4f), Triple(-92f, 12f, 3.4f))
                    .forEach { (dx, dy, r) -> circle(dx, 32 + dy, r, white(.95f)) }
            }
        }
        rope(h - 9, 6f)

        val down = (pool - 84) * .5f
        val lane = view?.lane
        if (lane == null) {
            words(WidgetRules.NO_DATA, 20f, 52 + down, 24f, Ink.HEAVY, white(), w - 40)
            return
        }
        text(lane.label, 20f, 28 + down, 12f, Ink.BOLD, rgb(0xB2F5EA))
        pill(lane.pill, w - 16, 13 + down, 15f, rgb(0x004D43), white(), 12f, Ink.BOLD, Side.END)
        val sub = text(lane.sub, w - 18, 60 + down, 14f, Ink.SEMI, white(.95f), Side.END)
        text(lane.name, 20f, 58 + down, 28f, Ink.HEAVY, white(), max = w - 40 - (if (sub > 0) sub + 8 else 0f), least = .7f)
    }

    /** Поплавки дорожки: два белых, два красных. */
    private fun WidgetBoard.rope(y: Float, phase: Float) {
        line(0f, y + 8.5f, w, y + 8.5f, 9f, rgb(0x00332E, .25f), round = false)
        var x = -phase
        var i = 0
        while (x < w) {
            rect(x, y, x + 11, y + 9, if (i % 4 < 2) white() else rgb(0xFF5252), 3.4f)
            rect(x + 1.5f, y + 1.2f, x + 9.5f, y + 3.6f, white(.6f), 1.2f)
            x += 12.6f
            i++
        }
    }

    // --- Тюля: настроение вашего дня ---

    /** Вид настроения: перелив фона, цвет букв, плашка и место рисунка из макета. */
    private class Look(val art: Int, val from: Int, val to: Int, val ink: Int, val pill: Int, val x: Float, val y: Float, val k: Float)

    /** Рисунок Тюли под настроение [mood]: он же — в обычном большом виджете. */
    fun art(mood: WidgetMood): Int = look(mood).art

    private fun look(mood: WidgetMood): Look = when (mood) {
        WidgetMood.HELLO -> Look(R.drawable.widget_hello, 0x8BF3DE, 0x1BA79C, rgb(0x03312C), white(.45f), 164f, 12f, .84f)
        WidgetMood.TRAIN -> Look(R.drawable.widget_train, 0xFFD84F, 0xFFA726, rgb(0x3A2600), white(.4f), 161f, 12f, .84f)
        WidgetMood.SOON -> Look(R.drawable.widget_soon, 0x7FE3FF, 0x29A9EE, rgb(0x062B45), white(.45f), 164f, 12f, .84f)
        WidgetMood.REST -> Look(R.drawable.widget_rest, 0xFFB199, 0xFF7E8A, rgb(0x4A0D1E), white(.4f), 159f, 8f, .84f)
        WidgetMood.SLEEP -> Look(R.drawable.widget_sleep, 0x4A3BB0, 0x17123F, white(), white(.17f), 172f, 22f, .84f)
        WidgetMood.WIN -> Look(R.drawable.widget_win, 0x5BE08A, 0x17A25B, rgb(0x03311A), white(.4f), 166f, 14f, .8f)
    }

    fun WidgetBoard.tyulya(view: WidgetView?) {
        val more = h - 160
        val mood = view?.mascot?.mood ?: WidgetMood.HELLO
        val look = look(mood)
        val right = w - 340
        val cx = 248 + right
        rect(0f, 0f, w, h, shader = diagonal(rgb(look.from), rgb(look.to)))
        when (mood) {
            WidgetMood.TRAIN, WidgetMood.WIN -> rays(cx, 92 + more, white(.2f))
            WidgetMood.SOON -> listOf(60f, 92f, 126f).forEach { circle(cx, 96 + more, it * (1 + more / 160 * .4f), white(.13f)) }
            WidgetMood.REST, WidgetMood.HELLO -> {
                circle(cx + 58, 26f, 26f, rgb(0xFFF3C4, .3f))
                circle(cx + 58, 26f, 17f, rgb(0xFFF3C4))
            }
            WidgetMood.SLEEP -> {
                listOf(floatArrayOf(178f, 22f, 1.6f, .9f), floatArrayOf(172f, 100f, 1.1f, .7f), floatArrayOf(150f, 14f, 1.2f, .6f), floatArrayOf(326f, 70f, 1.5f, .8f), floatArrayOf(120f, 34f, 1f, .6f), floatArrayOf(244f, 14f, 1.3f, .8f), floatArrayOf(186f, 88f, 1.2f, .5f))
                    .forEach { (x, y, r, alpha) -> circle(x + right, y, r, white(alpha)) }
                moved(right, 0f) { shape("M322,14 a17,17 0 1,0 11,29 a14,14 0 0,1 -11,-29 Z", rgb(0xFFE9A8)) }
            }
        }
        if (mood == WidgetMood.WIN) confetti(206f + right)
        val grow = 1 + more / 160 * .4f
        val k = look.k * grow
        val sealX = w - 340 + look.x + 200 * look.k - 200 * k
        val sealY = h + (look.y + 200 * look.k - 160) * grow - 200 * k
        if (mood == WidgetMood.SLEEP) {
            listOf(Triple(18f, 40f, 15f), Triple(27f, 23f, 20f), Triple(41f, 5f, 26f)).forEach { (dx, dy, size) -> letterZ(sealX + dx, sealY + dy, size) }
        }
        seal(look.art, sealX, sealY, k)
        if (mood != WidgetMood.SLEEP && mood != WidgetMood.WIN) {
            shape(wave(142 + more, 6f, 74f, 8f), rgb(0x8EDBFF))
            shape(wave(149 + more, 5f, 88f, -20f), shader = vertical(144 + more, h, 0f to rgb(0x38B6FF), 1f to rgb(0x1284DB)))
        }

        val mascot = view?.mascot
        // Буквы — до щеки Тюли, а тёмные очки шире щёк; у высокого виджета — ближе к середине.
        val room = sealX + (if (mood == WidgetMood.REST) 27 else 34) * k - 24
        val shift = more * .3f + if (mood == WidgetMood.SLEEP || mood == WidgetMood.WIN) 8 else 0
        if (mascot == null) {
            words(WidgetRules.NO_DATA, 20f, 58 + shift, 26f, Ink.HEAVY, look.ink, room)
            return
        }
        text(mascot.title, 20f, 50 + shift, if (mascot.title.length < 8) 34f else 31f, Ink.HEAVY, look.ink, max = room, least = .7f)
        // «Никитин А. · до 11:50» с длинным именем — в две строки, чтобы время осталось видно.
        val halves = mascot.line.split(" · ")
        val long = width(mascot.line, 15f, Ink.SEMI) * .86f > room
        var y = 75 + shift
        if (long && halves.size != 2) {
            words(mascot.line, 20f, y, 15f, Ink.SEMI, look.ink, room, step = 19f)
            y += 38
        } else {
            (if (long) halves else listOf(mascot.line)).forEach { line ->
                text(line, 20f, y, 15f, Ink.SEMI, look.ink, max = room)
                y += 19
            }
        }
        val until = mascot.until
        if (until != null) pillCountdown(WidgetRules.IN, until, 20f, y - 4, 13.5f, look.ink, look.pill, 12f) else pill(mascot.pill, 20f, y - 4, 13.5f, look.ink, look.pill, 12f, max = room)
    }

    /** «z» сна — часть рисунка, а не слово: экранный диктор её не читает. */
    private fun WidgetBoard.letterZ(x: Float, y: Float, size: Float) {
        val s = size * .5f
        stroke("M$x,${y - s} h$s l${-s},$s h$s", size * .13f, rgb(0xD9D2FF))
    }

    private fun WidgetBoard.rays(cx: Float, cy: Float, color: Int) {
        val r = maxOf(330f, w + h)
        val path = android.graphics.Path()
        for (i in 0 until 16) {
            val a = 2 * PI * i / 16
            val b = a + PI / 16
            path.moveTo(cx, cy)
            path.lineTo(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
            path.lineTo(cx + (r * cos(b)).toFloat(), cy + (r * sin(b)).toFloat())
            path.close()
        }
        shape(path, color)
    }

    /** Конфетти вокруг Тюли и по верху — на буквы не попадает. Каждый раз одно и то же: виджет не мельтешит. */
    private fun WidgetBoard.confetti(free: Float) {
        val random = Random(11)
        val colors = intArrayOf(0xFF5252, 0xFFD54A, 0x40C4FF, 0xFFFFFF, 0xB388FF)
        var left = (40 * (w * h) / (340 * 160)).toInt().coerceAtMost(90)
        while (left > 0) {
            val x = 4 + random.nextFloat() * (w - 12)
            val y = 2 + random.nextFloat() * (h - 8)
            if (x < free && y > 16) continue
            val wide = listOf(5f, 6f, 8f).random(random)
            val high = listOf(9f, 4f, 6f).random(random)
            canvas.save()
            canvas.rotate(random.nextInt(91).toFloat(), x + wide / 2, y + high / 2)
            rect(x, y, x + wide, y + high, rgb(colors.random(random), .95f), 1.6f)
            canvas.restore()
            left--
        }
    }

    // --- Бонус: Тюля на своей ступени, золотая — следующая ---

    fun WidgetBoard.bonus(view: WidgetView?) {
        val more = h - 160
        val side = (w - 160) / 2
        rect(0f, 0f, w, h, shader = diagonal(rgb(0x7C4DFF), rgb(0x3A1A9E), .6f))
        listOf(26f, 46f, 70f).forEach { circle(138 + side, 66 + more, it, white(.07f)) }
        val m = view?.money
        val bonus = m?.let(WidgetRules::bonus)
        moved(side, more) {
            step(-side, 52f, 24f, 0x7C5CF0, 0x4E2BC4)
            step(108f, 160 + side, 62f, 0xFFE27A, 0xF2A900)
            if (bonus?.top == true) {
                seal(R.drawable.widget_happy, 103f, 98 - 62 * .5f - 22, .31f)
                step(108f, 160 + side, 62f, 0xFFE27A, 0xF2A900)
                star(137f, 19f)
            } else {
                if (bonus != null) {
                    // Путь прыжка: точки — сколько до ступени уже набрано.
                    for (i in 0 until DOTS) {
                        val a = i / (DOTS - 1f)
                        val x = 86 + 46 * a
                        val y = 78 - 26 * sin(PI.toFloat() * (.18f + .62f * a)) + 6 * a
                        circle(x, y, 2.6f, if (a * 1000 <= bonus.part) rgb(0xFFE27A) else white(.4f))
                    }
                    star(134f, 70f)
                }
                seal(if (bonus == null) R.drawable.widget_sleep else R.drawable.widget_hello, 47f, 76f, .33f)
            }
            step(54f, 106f, 40f, 0xDCD0FF, 0xA48AF7)
        }
        when {
            view == null -> words(WidgetRules.NO_DATA, 16f, 34f, 19f, Ink.HEAVY, white(), w - 28)
            m == null -> words(view.noMoney.orEmpty(), 16f, 32f, 17f, Ink.HEAVY, white(), w - 28)
            bonus == null -> text(WidgetRules.NO_TIERS, 16f, 34f, 20f, Ink.HEAVY, white(), max = w - 28)
            else -> {
                // На последней ступени справа от слов — звезда.
                text(bonus.big, 16f, 34f, 22f, Ink.HEAVY, white(), max = if (bonus.top) side + 98 else w - 28)
                text(bonus.small, 16f, 52f, 13f, Ink.SEMI, rgb(0xE9E2FF), max = w - 28)
                // Номера ступеней: на средней — нынешняя, на последней Тюля — сам на золотой.
                val middle = if (bonus.top) bonus.tier - 1 else bonus.tier
                if (middle > 1) text("${middle - 1}", side + 26, 156 + more, 15f, Ink.HEAVY, white(.95f), Side.CENTER)
                if (middle > 0) text("$middle", side + 80, 146 + more, 18f, Ink.HEAVY, rgb(0x2A0F80), Side.CENTER)
                text("${middle + 1}", side + 134, 124 + more, 18f, Ink.HEAVY, rgb(0x5A3600), Side.CENTER)
            }
        }
    }

    private fun WidgetBoard.step(left: Float, right: Float, high: Float, from: Int, to: Int) {
        rect(left, 160 - high, right, 164f, shader = vertical(160 - high, 164f, 0f to rgb(from), 1f to rgb(to)), radius = 7f)
        rect(left, 160 - high, right, 166 - high, white(.45f), 3f)
    }

    private fun WidgetBoard.star(x: Float, y: Float) = moved(x, y) {
        val star = "M0,0 l4.4,9 9.9,1.4 -7.2,7 1.7,9.8 -8.8,-4.6 -8.8,4.6 1.7,-9.8 -7.2,-7 9.9,-1.4 Z"
        shape(star, rgb(0xFFF3C4))
        stroke(star, 1.4f, rgb(0xF2A900))
    }

    // --- День: солнце идёт по дуге, тренировки — точки на ней ---

    fun WidgetBoard.day(view: WidgetView?) {
        val more = h - 160
        val hour = now.time.hour + now.time.minute / 60f
        val night = hour >= NIGHT || hour < DAWN
        val (from, to, ink) = when {
            night -> Triple(0x0B1238, 0x2E2A6B, white())
            hour < 8 -> Triple(0xFF9A76, 0xFFD3A1, rgb(0x3D1410))
            hour < 17 -> Triple(0x2E9BFF, 0x9FE0FF, rgb(0x04233F))
            else -> Triple(0x5B2A86, 0xFF8A5B, white())
        }
        rect(0f, 0f, w, h, shader = vertical(0f, h, 0f to rgb(from), 1f to rgb(to)))
        if (night) {
            listOf(floatArrayOf(22f, 78f, 1.2f, .8f), floatArrayOf(126f, 18f, 1f, .6f), floatArrayOf(148f, 26f, 1.4f, .8f), floatArrayOf(146f, 76f, 1f, .7f), floatArrayOf(120f, 98f, 1.1f, .5f), floatArrayOf(44f, 104f, 1f, .5f), floatArrayOf(100f, 24f, .9f, .6f))
                .forEach { (x, y, r, alpha) -> circle(x * w / 160, y + more * .5f, r, white(alpha)) }
        }
        val strip = view?.strip ?: WidgetStrip(FROM, TO, now.time.hour * 60 + now.time.minute, emptyList())
        val sea = 128 + more
        val high = 52 + more * .8f
        val at = { minute: Float -> ((minute - strip.from) / (strip.to - strip.from)).coerceIn(0f, 1f) }
        val px = { minute: Float -> 16 + (w - 32) * at(minute) }
        val py = { minute: Float -> sea - high * sin(PI.toFloat() * at(minute)) }
        val arc = android.graphics.Path()
        for (i in 0..40) {
            val minute = strip.from + (strip.to - strip.from) * i / 40f
            if (i == 0) arc.moveTo(px(minute), py(minute)) else arc.lineTo(px(minute), py(minute))
        }
        stroke(arc, 2f, white(.75f), dash = floatArrayOf(2f, 5f))
        val dot = if (strip.marks.size > 14) 3.6f else 4.6f
        strip.marks.forEach { mark ->
            val middle = (mark.from + mark.to) / 2f
            circle(px(middle), py(middle), dot, if (mark.done) rgb(0xFFD54A) else white(.45f))
            ring(px(middle), py(middle), dot, white(), 1.4f)
        }
        val sun = strip.now.toFloat()
        if (night) {
            circle(w / 2, 104 + more * .75f, 17f, rgb(0xFFE9A8, .16f))
            moved(w / 2 - 80, more * .75f) { shape("M78,93 a12,12 0 1,0 10,19 a10.5,10.5 0 0,1 -10,-19 Z", rgb(0xFFE9A8)) }
        } else {
            circle(px(sun), py(sun), 21f, rgb(0xFFE27A, .28f))
            circle(px(sun), py(sun), 15f, rgb(0xFFE27A, .45f))
            circle(px(sun), py(sun), 10.5f, rgb(0xFFC93C))
            circle(px(sun) - 3, py(sun) - 3, 4f, white(.7f))
        }
        shape(wave(sea, 4f, 52f), shader = vertical(sea - 2, h, 0f to rgb(if (night) 0x26348F else 0x1E88E5), 1f to rgb(if (night) 0x0B1238 else 0x0A3C8F)))
        if (!night) {
            // Дорожка солнца на воде — справа, где нет подписи.
            (if (px(sun) > 92) listOf(26f to 8f, 16f to 15f) else listOf(26f to 6f)).forEach { (long, dy) ->
                line(px(sun) - long / 2, sea + dy, px(sun) + long / 2, sea + dy, 2.6f, rgb(0xFFE27A, .75f))
            }
        }
        val today = view?.today
        if (today == null) {
            words(WidgetRules.NO_DATA, 16f, 32f, 18f, Ink.HEAVY, ink, w - 28)
            return
        }
        text(today.label, 16f, 28f, 13f, Ink.SEMI, ink)
        text(today.big, 16f, 55f, 26f, Ink.HEAVY, ink, max = w - 28, least = .65f)
        text(today.bottom, 16f, 152 + more, 13f, Ink.BOLD, white())
    }

    // --- До получки: сундук, а в день выплаты он открыт ---

    fun WidgetBoard.payday(view: WidgetView?) {
        val more = h - 160
        val side = w - 160
        val m = view?.money
        val date = m?.paydayDate
        val (days, unit) = date?.let { WidgetRules.paydayDays(it, now.date) } ?: ("" to "")
        val open = date != null && days.isEmpty()
        rect(0f, 0f, w, h, shader = vertical(0f, h, 0f to rgb(0xC91A5E), .45f to rgb(0xA00E47), 1f to rgb(0x4A0530)))
        moved(side, 0f) { shape("M96,0 h26 l30,${130 + more} h-86 Z", shader = vertical(0f, 130 + more, 0f to white(.26f), 1f to white(0f))) }
        shape("M20,0 h14 l10,${110 + more} h-44 Z", shader = vertical(0f, 110 + more, 0f to white(.16f), 1f to white(0f)))
        val grow = 1 + more / 160 * .5f
        moved(side + 160 - 160 * grow, 160 + more - 160 * grow, grow) {
            circle(114f, 100f, 58f, shader = radial(114f, 100f, 58f, 0f to rgb(0xFFE27A, .9f), .5f to rgb(0xFFB300, .35f), 1f to rgb(0xFFB300, 0f)))
            art(if (open) R.drawable.widget_chest_open else R.drawable.widget_chest, 115 - 56 * .92f, 104 - 64 * .92f, 112 * .92f, 96 * .92f)
        }
        shape("M0,${131 + more} q30,-9 62,-4 t${98 + side},-3 V$h H0 Z", rgb(0x5C0A35))
        moved(side, 0f) { listOf(Triple(144f, 56f, 3.4f), Triple(150f, 42f, 2.2f), Triple(136f, 38f, 2.6f)).forEach { (x, y, r) -> bubble(x, y, r, .6f) } }

        val down = more * .35f
        when {
            view == null -> words(WidgetRules.NO_DATA, 16f, 34f, 19f, Ink.HEAVY, white(), w - 28)
            m == null -> words(view.noMoney.orEmpty(), 16f, 32f, 17f, Ink.HEAVY, white(), w - 28)
            date == null -> words(WidgetRules.NO_PAYDAY, 16f, 32f, 17f, Ink.HEAVY, white(), w - 28)
            open -> {
                text(WidgetRules.PAYDAY_TODAY, 16f, 28f, 13f, Ink.SEMI, white())
                text(unit, 16f, 55f, 25f, Ink.HEAVY, white(), max = w - 28)
            }
            else -> {
                text(WidgetRules.PAYDAY, 16f, 28f, 13f, Ink.SEMI, white())
                text(days, 14f, 82 + down, 56f, Ink.HEAVY, white(), max = 72 + side)
                text(unit, 16f, 103 + down, 17f, Ink.BOLD, white())
            }
        }
        text(m?.let(WidgetRules::paydayLine), 16f, 149 + more, 13f, Ink.BOLD, white(), max = w - 28)
    }

    private const val DOTS = 8
    private const val NIGHT = 20.5f
    private const val DAWN = 5f
    private const val FROM = 7 * 60
    private const val TO = 21 * 60
}

class BrightPool : PersonalkaWidget()

class BrightLane : PersonalkaWidget()

class BrightTyulya : PersonalkaWidget()

class BrightBonus : PersonalkaWidget()

class BrightDay : PersonalkaWidget()

class BrightPayday : PersonalkaWidget()
