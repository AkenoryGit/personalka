package com.akenory.personalka.android

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.text.format.DateUtils
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.watch.WatchSlot
import com.akenory.personalka.domain.widget.WidgetCodec
import com.akenory.personalka.domain.widget.WidgetDay
import com.akenory.personalka.domain.widget.WidgetMoney
import com.akenory.personalka.domain.widget.WidgetSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Снимки виджетов «как на телефоне» (шаг 5.58): RemoteViews разворачиваются настоящим Android и рисуются в PNG.
 *
 * В сборку не входит: Robolectric нужен только здесь. Как запустить — в копии проекта, чтобы не менять его самого:
 *
 * 1. Положить этот файл в `androidApp/src/test/kotlin/com/akenory/personalka/android/`.
 * 2. В `androidApp/build.gradle.kts` добавить в `android { }`:
 *    `testOptions { unitTests { isIncludeAndroidResources = true; all { it.maxHeapSize = "2g" } } }`
 *    и в `dependencies { }`: `testImplementation("org.robolectric:robolectric:4.19-beta-1")`, `testImplementation("junit:junit:4.13.2")`.
 * 3. `./gradlew :androidApp:testDebugUnitTest --tests '*WidgetShots*'` — картинки в `/tmp/wshots` (или в папке из `WIDGET_SHOTS`).
 *
 * Имена и суммы придуманные. `d_previews` рисует картинки для списка виджетов телефона: их переложить в
 * `res/drawable-xxhdpi/widget_preview_*.webp` и `res/drawable-night-xxhdpi/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "ru-w411dp-h891dp-xhdpi")
class WidgetShots {
    private val out = File(System.getenv("WIDGET_SHOTS") ?: "/tmp/wshots").apply { mkdirs() }
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val today = LocalDate(2026, 12, 28)
    private val n = "\u00A0"

    private fun slot(id: String, h: Int, m: Int = 0, name: String, type: String = "ПТ", place: String = "ББ", color: String = "blue", marked: Boolean = false, date: LocalDate = today) =
        WidgetSlot(WatchSlot(id, LocalDateTime(date, LocalTime(h, m)), 50, type, place, name, group = false, marked = marked), color)

    /** Месяц: шесть дней в неделю, к 28-му — 168 300 ₽ из 180 000 ₽ плана. */
    private val paid = List(28) { i -> if ((i + 1) % 7 == 6) 0 else listOf(5400, 7900, 6100, 9300, 4200, 7400, 8600)[(i * 3) % 7] }
    private fun money(): WidgetMoney {
        val sum = paid.runningFold(0) { a, b -> a + b }
        val top = 200_000L * sum.last() / 168_300
        val curve = sum.map { (it * 1000L / top).toInt() }
        val last = curve.last()
        return WidgetMoney(
            monthName = "Декабрь", month = "168${n}300${n}₽", monthEnd = "к концу ≈${n}186${n}400${n}₽", todayGain = "+6${n}900${n}₽ сегодня",
            dayLabel = "Сегодня", daySum = "+6${n}900${n}₽", done = 935, planPercent = "94${n}% плана", curve = curve,
            ahead = listOf(last, last + 35, last + 60, last + 92), planLevel = 900, heat = paid.map { if (it == 0) 0 else 1 + (it - 4200) * 3 / 5100 },
            tier = 2, ptCount = 126, tierNext = 140, tierToNext = 14, hasTiers = true, paydayDate = LocalDate(2027, 1, 10), paydayAmount = "≈${n}103${n}980${n}₽",
        )
    }

    private val slots = listOf(
        slot("p1", 7, 0, "Смирнова И.", marked = true), slot("p2", 8, 0, "Орлов К.", marked = true), slot("p3", 9, 0, "Белова Е.", marked = true),
        slot("a", 11, 0, "Никитин А."), slot("b", 12, 0, "Морозов Д."),
        slot("c", 13, 0, "Белова Е., Носова Е.", "Сплит", "ББ", "indigo"), slot("d", 15, 0, "Дельфины (6)", "Группа", "МБ", "teal"),
        slot("e", 16, 0, "Зайцев П.", "ПТ", "Зал", "amber"), slot("f", 17, 0, "Крылова А."), slot("g", 18, 0, "Соколов М."), slot("h", 19, 0, "Лебедева О."), slot("i", 20, 0, "Фомин Р."),
    ) + (0..5).map { slot("t$it", 8 + it, 0, listOf("Орлов К.", "Смирнова И.", "Громова Л.", "Павлов Т.", "Зайцев П.", "Никитин А.")[it], date = LocalDate(2026, 12, 29)) }
    private val day = WidgetDay(today, slots, money(), todo = 3)

    private fun at(h: Int, m: Int, s: Int = 18) = LocalDateTime(today, LocalTime(h, m)) to s

    private val byName = mapOf(
        "large" to WidgetLarge::class.java, "medium" to WidgetMedium::class.java, "now" to WidgetSmallNow::class.java, "month" to WidgetSmallMonth::class.java,
        "pool" to BrightPool::class.java, "lane" to BrightLane::class.java, "tyulya" to BrightTyulya::class.java, "bonus" to BrightBonus::class.java,
        "day" to BrightDay::class.java, "payday" to BrightPayday::class.java,
    )

    /** [real] — настоящий размер места, если экран телефона назвал [w] × [h] неточно. */
    private fun shot(file: String, kind: String, w: Int, h: Int, d: WidgetDay? = day, time: Pair<LocalDateTime, Int> = at(11, 24), exact: Boolean = true, real: Pair<Int, Int> = w to h) {
        val k = Widgets.KINDS.first { it.provider == byName[kind] }
        val moment = Widgets.Moment(time.first, exact, ClubTime.toMillis(time.first) + time.second * 1000L)
        val v = Widgets.remote(context, k, listOf(Widgets.Size(w.toFloat(), h.toFloat())), d, moment)
        val density = context.resources.displayMetrics.density
        val parent = FrameLayout(context)
        val root = v.apply(context, parent)
        parent.addView(root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        clocks(root)
        val pw = (real.first * density).toInt()
        val ph = (real.second * density).toInt()
        parent.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY))
        parent.layout(0, 0, pw, ph)
        val b = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888)
        parent.draw(Canvas(b))
        FileOutputStream(File(out, "$file.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Robolectric не пишет время в Chronometer — пишем то же, что телефон. */
    private fun clocks(v: View) {
        if (v is Chronometer) {
            val t = DateUtils.formatElapsedTime((v.base - SystemClock.elapsedRealtime()) / 1000)
            v.text = v.format?.format(t) ?: t
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) clocks(v.getChildAt(i))
    }

    private fun wide(kind: String) = kind in listOf("medium", "pool", "lane", "tyulya")

    private fun set(prefix: String, d: WidgetDay? = day, time: Pair<LocalDateTime, Int> = at(11, 24), exact: Boolean = true, only: List<String> = byName.keys.toList()) =
        only.forEach { k -> shot("$prefix-$k", k, if (k == "large" || wide(k)) 340 else 160, if (k == "large") 380 else 160, d, time, exact) }

    @Test
    fun a_main() {
        set("day")
        RuntimeEnvironment.setQualifiers("+night")
        set("night", only = listOf("large", "medium", "now", "month"))
        RuntimeEnvironment.setQualifiers("+notnight")
    }

    @Test
    fun b_states() {
        set("morning", time = at(6, 20))
        set("soon", time = at(11, 51).let { LocalDateTime(today, LocalTime(11, 50)) to 18 })
        set("break", time = at(14, 10))
        set("evening", time = at(21, 5))
        val m = money()
        val dots = "•••${n}₽"
        set("hidden", day.copy(money = m.copy(month = dots, todayGain = null, daySum = dots, paydayAmount = null, hidden = true, monthEnd = "к концу ≈${n}104${n}%")))
        set("nosalary", day.copy(money = null))
        set("noplan", day.copy(money = m.copy(done = null, planPercent = null, planLevel = null, hasTiers = false)))
        set("nodata", d = null)
        set("off", day.copy(slots = slots.filter { it.slot.start.date != today }, todo = 0))
        set("empty", day.copy(slots = emptyList(), todo = 0))
        set("win", day.copy(money = m.copy(done = 1000, planPercent = "101${n}% плана", planDone = true, planToday = true, tier = 3, tierNext = null, tierToNext = null, paydayDate = today)), time = at(14, 10))
        set("inexact", exact = false)
        set("last", time = at(20, 24))
        set("todo", day.copy(slots = emptyList()))
        set("oneahead", day.copy(slots = slots.filter { it.slot.start.date == today } + slot("t0", 8, 0, "Орлов К.", date = LocalDate(2026, 12, 29)), todo = 0), time = at(21, 5))
        set("idle", day.copy(money = m.copy(month = "0${n}₽", curve = List(9) { 0 }, ahead = List(24) { it * 38 }, planPercent = "0${n}% плана", todayGain = null, daySum = "+0${n}₽", done = 0, heat = List(8) { 0 }, paydayDate = LocalDate(2026, 12, 29)), date = LocalDate(2026, 12, 8), slots = emptyList()), time = LocalDateTime(2026, 12, 8, 13, 0) to 5)
        set("old", WidgetCodec.decode("g2\t2026-12-28\t3\nДеньги · декабрь\tДекабрь\t\t2\t\t\t\t\t168${n}300${n}₽\t\t\t\t935\t1000\t\t\t0\t\t+6${n}900${n}₽\t94${n}% плана\t\t0\t126\t140\t14\t1\t2027-01-10\t≈${n}103${n}980${n}₽\t\t0\n" + WidgetCodec.encode(day).split("\n").drop(2).joinToString("\n")))
        val first = WidgetDay(LocalDate(2026, 8, 1), listOf(slot("z", 9, 0, "Константинопольская Е.", date = LocalDate(2026, 8, 1))), WidgetMoney(monthName = "Август", month = "0${n}₽", monthEnd = "к концу ≈${n}1${n}234${n}567${n}₽", todayGain = "сегодня ≈${n}13${n}880${n}₽", dayLabel = "Сегодня будет", daySum = "≈${n}13${n}880${n}₽", done = 0, planPercent = "0${n}% плана", curve = listOf(0, 0), ahead = List(31) { it * 33 }, planLevel = 760, heat = listOf(0), tier = 1, ptCount = 0, tierNext = 90, tierToNext = 90, hasTiers = true, paydayDate = LocalDate(2026, 8, 25), paydayAmount = "≈${n}15${n}000${n}₽"))
        set("first", first, LocalDateTime(2026, 8, 1, 8, 30) to 5)
        set("long", first.copy(money = first.money!!.copy(month = "1${n}234${n}567${n}₽", planPercent = "100${n}% плана", done = 1000)), LocalDateTime(2026, 8, 1, 9, 10) to 5)
    }

    @Test
    fun c_sizes() {
        for ((w, h) in listOf(276 to 200, 344 to 184, 420 to 200, 600 to 150, 300 to 130, 344 to 240)) byName.keys.filter(::wide).forEach { shot("w${w}x$h-$it", it, w, h) }
        for ((w, h) in listOf(130 to 184, 164 to 184, 200 to 200, 170 to 120, 146 to 146)) byName.keys.filter { it != "large" && !wide(it) }.forEach { shot("w${w}x$h-$it", it, w, h) }
        for ((w, h) in listOf(340 to 346, 276 to 420, 344 to 420, 380 to 560, 600 to 300, 260 to 260)) shot("w${w}x$h-large", "large", w, h)
    }

    /** Экран назвал один размер, а место дал другое: меньше на обычные поля, меньше сильно и больше. */
    @Test
    fun e_wrong() {
        for (k in byName.keys) {
            val w = if (k == "large" || wide(k)) 340 else 160
            val h = if (k == "large") 380 else 160
            val time = if (k == "tyulya") LocalDateTime(today, LocalTime(11, 50)) to 18 else at(11, 24)
            shot("minus-$k", k, w, h, time = time, real = w - 16 to h - 16)
            shot("tight-$k", k, w, h, time = time, real = w * 87 / 100 to h * 84 / 100)
            shot("plus-$k", k, w, h, time = time, real = w * 114 / 100 to h * 110 / 100)
        }
    }

    /** Картинки для списка виджетов телефона. */
    @Test
    @Config(qualifiers = "ru-w411dp-h891dp-xxhdpi")
    fun d_previews() {
        shot("preview-large", "large", 340, 380)
        byName.keys.filter { it != "large" }.forEach { shot("preview-$it", it, if (wide(it)) 340 else 160, 160) }
        RuntimeEnvironment.setQualifiers("+night")
        shot("preview-night-large", "large", 340, 380)
        listOf("medium", "now", "month").forEach { shot("preview-night-$it", it, if (wide(it)) 340 else 160, 160) }
        RuntimeEnvironment.setQualifiers("+notnight")
    }
}
