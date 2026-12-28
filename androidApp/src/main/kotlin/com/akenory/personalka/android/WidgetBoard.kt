package com.akenory.personalka.android

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.PathParser
import androidx.core.graphics.withSave
import com.akenory.personalka.R
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.ui.reminders.AppLink
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDateTime

/** Насыщенность надписи: у каждой свой слой — из `RemoteViews` шрифт не поменять. */
enum class Ink(val weight: Int, val layout: Int) {
    MEDIUM(500, R.layout.widget_text_500),
    SEMI(600, R.layout.widget_text_600),
    BOLD(700, R.layout.widget_text_700),
    HEAVY(800, R.layout.widget_text_800),
}

enum class Side { START, CENTER, END }

/** Надпись поверх рисунка: [x] и [baseline] — единицы макета. [until] — отсчёт до этой минуты, секунды ведёт телефон. */
class BoardText(val text: String, val until: LocalDateTime?, val x: Float, val baseline: Float, val size: Float, val ink: Ink, val side: Side, val color: Int, val pill: Boolean)

/** Место нажатия: у строк большого виджета — своя карточка. */
class BoardTap(val box: RectF, val link: AppLink, val label: String)

/** Готовый виджет: рисунок, надписи и места нажатия; [px] — сколько точек экрана в единице макета. */
class BoardFrame(val bitmap: Bitmap, val texts: List<BoardText>, val taps: List<BoardTap>, val px: Float, val w: Float, val h: Float)

/**
 * Доска виджета (шаг 5.58). Всё — в единицах макета (`docs/mockups/widgets`): средний 340 × 160, маленький 160 × 160,
 * большой 340 × 380; у высоких и широких клеток [h] и [w] больше, рисунок занимает лишнее место сам. Фигуры ложатся в
 * картинку, а надписи остаются текстом поверх неё: чёткие и слышны экранному диктору.
 */
class WidgetBoard(
    private val context: Context,
    val canvas: Canvas,
    val w: Float,
    val h: Float,
    val dark: Boolean,
    val now: LocalDateTime,
    private val px: Float,
) {
    val texts = mutableListOf<BoardText>()
    val taps = mutableListOf<BoardTap>()

    // --- Фигуры ---

    fun rect(left: Float, top: Float, right: Float, bottom: Float, color: Int = BLACK, radius: Float = 0f, shader: Shader? = null) {
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, fill(color, shader))
    }

    fun circle(x: Float, y: Float, r: Float, color: Int = BLACK, shader: Shader? = null) = canvas.drawCircle(x, y, r, fill(color, shader))

    fun ring(x: Float, y: Float, r: Float, color: Int, width: Float) = canvas.drawCircle(x, y, r, line(color, width))

    fun shape(path: Path, color: Int = BLACK, shader: Shader? = null) = canvas.drawPath(path, fill(color, shader))

    /** Фигура из записи SVG — как в макете. */
    fun shape(d: String, color: Int = BLACK, shader: Shader? = null) = shape(PathParser.createPathFromPathData(d), color, shader)

    fun stroke(path: Path, width: Float, color: Int = BLACK, shader: Shader? = null, dash: FloatArray? = null, round: Boolean = true) {
        canvas.drawPath(path, line(color, width, shader, dash, round))
    }

    fun stroke(d: String, width: Float, color: Int = BLACK, round: Boolean = true) = stroke(PathParser.createPathFromPathData(d), width, color, round = round)

    fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int, dash: FloatArray? = null, round: Boolean = true) {
        stroke(Path().apply { moveTo(x0, y0); lineTo(x1, y1) }, width, color, dash = dash, round = round)
    }

    private fun fill(color: Int, shader: Shader?) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        this.color = color
        this.shader = shader
    }

    private fun line(color: Int, width: Float, shader: Shader? = null, dash: FloatArray? = null, round: Boolean = true) = fill(color, shader).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        strokeJoin = Paint.Join.ROUND
        if (dash != null) pathEffect = DashPathEffect(dash, 0f)
    }

    /** Волна во всю ширину: гребень на высоте [y], вниз — до [bottom]. */
    fun wave(y: Float, amp: Float, length: Float, phase: Float = 0f, bottom: Float? = h): Path = Path().apply {
        var x = -length * 2 + phase
        moveTo(x, y)
        repeat(((w / length).toInt() + 4) * 2) { i ->
            rQuadTo(length / 4, if (i % 2 == 0) -amp else amp, length / 2, 0f)
            x += length / 2
        }
        if (bottom != null) {
            lineTo(x, bottom)
            lineTo(-length * 2 + phase, bottom)
            close()
        }
    }

    // --- Переливы ---

    fun vertical(y0: Float, y1: Float, vararg stops: Pair<Float, Int>): Shader = linear(0f, y0, 0f, y1, *stops)

    fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Int>): Shader =
        LinearGradient(x0, y0, x1, y1, stops.map { it.second }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP)

    /** Из верхнего левого угла в нижний правый, на весь виджет. */
    fun diagonal(from: Int, to: Int, right: Float = 1f): Shader =
        LinearGradient(0f, 0f, right, 1f, from, to, Shader.TileMode.CLAMP).apply { setLocalMatrix(Matrix().apply { setScale(w, h) }) }

    fun radial(x: Float, y: Float, r: Float, vararg stops: Pair<Float, Int>, ry: Float = r): Shader =
        RadialGradient(0f, 0f, 1f, stops.map { it.second }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP)
            .apply { setLocalMatrix(Matrix().apply { setScale(r, ry); postTranslate(x, y) }) }

    // --- Рисунки: Тюля по настроениям, пловец, сундук (docs/mockups/widgets/src/art.py) ---

    /** Тюля в своих координатах 200 × 200: ([x], [y]) — левый верхний угол, [k] — масштаб. */
    fun seal(art: Int, x: Float, y: Float, k: Float) = art(art, x - 20 * k, y - 20 * k, 240 * k, 240 * k)

    fun art(art: Int, x: Float, y: Float, width: Float, height: Float) {
        val pw = (width * px).roundToInt().coerceAtLeast(1)
        val ph = (height * px).roundToInt().coerceAtLeast(1)
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.resources, art)) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSize(pw, ph)
        }
        canvas.drawBitmap(bitmap, null, RectF(x, y, x + width, y + height), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        bitmap.recycle()
    }

    fun bubble(x: Float, y: Float, r: Float, edge: Float = .5f) {
        circle(x, y, r, white(.14f))
        ring(x, y, r, white(edge), 1.2f)
        circle(x - r * .35f, y - r * .35f, r * .22f, white(.9f))
    }

    /** Сдвинуть и увеличить часть рисунка: внутри [draw] — снова координаты макета. */
    inline fun moved(dx: Float, dy: Float, k: Float = 1f, draw: () -> Unit) = canvas.withSave {
        translate(dx, dy)
        scale(k, k)
        draw()
    }

    // --- Надписи ---

    /**
     * Надпись на строке [y]. Шире [max] — мельче, но не меньше [least] от своего размера, дальше — с многоточием.
     * Возвращает ширину.
     */
    fun text(s: String?, x: Float, y: Float, size: Float, ink: Ink, color: Int, side: Side = Side.START, max: Float = Float.MAX_VALUE, least: Float = .78f): Float {
        if (s.isNullOrEmpty()) return 0f
        val full = width(s, size, ink)
        val fit = if (full <= max) size else maxOf(size * least, size * max / full)
        val shown = if (width(s, fit, ink) <= max + SLACK) s else TextUtils.ellipsize(s, paint(fit, ink), max * px, TextUtils.TruncateAt.END).toString()
        val wide = width(shown, fit, ink)
        val left = when (side) {
            Side.START -> x
            Side.CENTER -> x - wide / 2
            Side.END -> x - wide
        }
        texts += BoardText(shown, null, left, y, fit, ink, Side.START, color, pill = false)
        return wide
    }

    /** Отсчёт до [until]: крупный, посередине или справа. Больше часа — «1:12:30», поэтому мельче. Возвращает ширину. */
    fun countdown(until: LocalDateTime, x: Float, y: Float, size: Float, color: Int, side: Side, max: Float): Float {
        val widest = widest(until)
        val full = width(widest, size, Ink.HEAVY)
        val fit = if (full <= max) size else size * max / full
        texts += BoardText("", until, x, y, fit, Ink.HEAVY, side, color, pill = false)
        return width(widest, fit, Ink.HEAVY)
    }

    /** Плашка: у [Side.END] [x] — правый край. */
    fun pill(s: String?, x: Float, y: Float, size: Float, color: Int, back: Int, pad: Float = 10f, ink: Ink = Ink.SEMI, side: Side = Side.START, max: Float = Float.MAX_VALUE) {
        if (s.isNullOrEmpty()) return
        val full = width(s, size, ink)
        val fit = if (full + pad * 2 <= max) size else size * (max - pad * 2) / full
        val wide = width(s, fit, ink) + pad * 2
        val left = if (side == Side.END) x - wide else x
        rect(left, y, left + wide, y + size + 11, back, (size + 11) / 2)
        text(s, left + wide / 2, y + (size + 11) / 2 + fit * .355f, fit, ink, color, Side.CENTER)
    }

    /** Плашка «через 9:42»: слово и отсчёт. */
    fun pillCountdown(word: String, until: LocalDateTime, x: Float, y: Float, size: Float, color: Int, back: Int, pad: Float) {
        val wide = width(word + NBSP + widest(until), size, Ink.SEMI) + pad * 2
        rect(x, y, x + wide, y + size + 11, back, (size + 11) / 2)
        texts += BoardText("$word$NBSP%s", until, x + wide / 2, y + (size + 11) / 2 + size * .355f, size, Ink.SEMI, Side.CENTER, color, pill = true)
    }

    /** Две строки вместо одной, если [s] не помещается в [max]: «Зарплата ещё» и «не настроена». */
    fun words(s: String, x: Float, y: Float, size: Float, ink: Ink, color: Int, max: Float, side: Side = Side.START, step: Float = size * 1.18f) {
        val cut = s.indices.filter { s[it] == ' ' }.minByOrNull { maxOf(width(s.take(it), size, ink), width(s.drop(it + 1), size, ink)) }
        if (width(s, size, ink) <= max || cut == null) {
            text(s, x, y, size, ink, color, side, max, least = .6f)
        } else {
            text(s.take(cut), x, y, size, ink, color, side, max, least = .6f)
            text(s.drop(cut + 1), x, y + step, size, ink, color, side, max, least = .6f)
        }
    }

    fun tap(left: Float, top: Float, right: Float, bottom: Float, link: AppLink, label: String) {
        taps += BoardTap(RectF(left, top, right, bottom), link, label)
    }

    fun width(s: String, size: Float, ink: Ink): Float = paint(size, ink).measureText(s) / px

    private fun paint(size: Float, ink: Ink) = paintOf(size * px, ink, bolder)

    private val bolder = bolder(context)

    /** Самая широкая запись отсчёта: телефон пишет «25:42», а больше часа — «1:12:30». */
    private fun widest(until: LocalDateTime): String = if (ClubTime.minutesBetween(now, until) >= 60) "0:00:00" else "00:00"

    companion object {
        private const val BLACK = 0xFF000000.toInt()
        private const val SLACK = .5f
        private const val NBSP = '\u00A0'

        /** Кисть надписи: та же, что у слоёв `widget_text_*`, — по ней ширина и место строки. [bolder] — «Жирный шрифт» телефона. */
        fun paintOf(sizePx: Float, ink: Ink, bolder: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            textSize = sizePx
            typeface = Typeface.create(Typeface.create("sans-serif", Typeface.NORMAL), (ink.weight + bolder).coerceIn(1, 1000), false)
            letterSpacing = if (ink == Ink.HEAVY) -.018f else 0f
        }

        /** На сколько телефон делает все буквы жирнее (Android 12+, «Жирный шрифт» в настройках экрана). */
        fun bolder(context: Context): Int =
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0 else context.resources.configuration.fontWeightAdjustment.takeIf { it != Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED } ?: 0

        /** Цвет макета: [hex] без прозрачности и [alpha] от 0 до 1. */
        fun rgb(hex: Int, alpha: Float = 1f): Int = ((alpha * 255).roundToInt() shl 24) or (hex and 0xFFFFFF)

        fun white(alpha: Float = 1f): Int = rgb(0xFFFFFF, alpha)
    }
}
