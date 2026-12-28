package com.akenory.personalka.android

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.util.TypedValue
import android.widget.RemoteViews
import com.akenory.personalka.R
import com.akenory.personalka.android.BrightWidgets.bonus
import com.akenory.personalka.android.BrightWidgets.day
import com.akenory.personalka.android.BrightWidgets.lane
import com.akenory.personalka.android.BrightWidgets.payday
import com.akenory.personalka.android.BrightWidgets.pool
import com.akenory.personalka.android.BrightWidgets.tyulya
import com.akenory.personalka.android.PlainWidgets.large
import com.akenory.personalka.android.PlainWidgets.medium
import com.akenory.personalka.android.PlainWidgets.month
import com.akenory.personalka.android.PlainWidgets.now
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.widget.WidgetCodec
import com.akenory.personalka.domain.widget.WidgetDay
import com.akenory.personalka.domain.widget.WidgetPhase
import com.akenory.personalka.domain.widget.WidgetRules
import com.akenory.personalka.domain.widget.WidgetView
import com.akenory.personalka.ui.reminders.AppLink
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.datetime.LocalDateTime

/**
 * Виджеты на экране телефона (шаги 5.9 и 5.58) — из текста, который положило приложение ([WidgetBridge]). Виджет не
 * ходит в базу: всё, что нужно, уже в тексте, а «сейчас» он считает сам. Рисунок — картинкой под точный размер
 * виджета ([PlainWidgets], [BrightWidgets]), слова и отсчёт — текстом поверх ([WidgetBoard]). Нажатие на тренировку
 * открывает её карточку, на остальное — «Главную».
 */
object Widgets {
    /**
     * Виджет: наименьший размер в единицах макета, своя ли у него ночь, что открывает нажатие и сколько строк «дальше»
     * помещается по высоте.
     */
    internal class Kind(
        val provider: Class<*>, val w: Float, val h: Float, val night: Boolean = false, val opens: Opens = Opens.HOME,
        val rows: (Float) -> Int = { WidgetRules.NEXT_ROWS }, val draw: WidgetBoard.(WidgetView?) -> Unit,
    )

    /** Нажатие на виджет: «Главная», карточка ближайшей тренировки или карточка, только пока она сегодня. */
    internal enum class Opens { HOME, CARD, TODAY }

    internal val KINDS = listOf(
        Kind(WidgetLarge::class.java, 340f, PlainWidgets.LARGE_H, night = true, rows = PlainWidgets::rows) { large(it) },
        Kind(WidgetMedium::class.java, 340f, 160f, night = true) { medium(it) },
        Kind(WidgetSmallNow::class.java, 160f, 160f, night = true, opens = Opens.CARD) { now(it) },
        Kind(WidgetSmallMonth::class.java, 160f, 160f, night = true) { month(it) },
        Kind(BrightPool::class.java, 340f, 160f) { pool(it) },
        Kind(BrightLane::class.java, 340f, 160f, opens = Opens.CARD) { lane(it) },
        Kind(BrightTyulya::class.java, 340f, 160f, opens = Opens.TODAY) { tyulya(it) },
        Kind(BrightBonus::class.java, 160f, 160f) { bonus(it) },
        Kind(BrightDay::class.java, 160f, 160f) { day(it) },
        Kind(BrightPayday::class.java, 160f, 160f) { payday(it) },
    )

    /**
     * Минута, которую показывают виджеты. [exact] — телефон меняет кадр точно в срок; [millis] — настоящее время: отсчёт
     * идёт по часам, которые не зависят от перевода времени.
     */
    internal class Moment(val now: LocalDateTime, val exact: Boolean, private val millis: Long = System.currentTimeMillis()) {
        private val elapsed = SystemClock.elapsedRealtime()

        fun base(until: LocalDateTime): Long = elapsed + ClubTime.toMillis(until) - millis
    }

    /** Что и для каких виджетов нарисовано последним: в ту же минуту то же самое второй раз не рисуется. */
    private var drawn: String? = null

    /**
     * Перерисовать все виджеты на экране и идущую тренировку ([LiveNotice]); поставить будильник на следующую смену.
     * [force] — просит система: рисовать, даже если ничего не изменилось. Вызывать не из главного потока.
     */
    @Synchronized
    fun updateAll(context: Context, force: Boolean = false) {
        val manager = AppWidgetManager.getInstance(context)
        val prefs = (context.applicationContext as PersonalkaApplication).prefs
        val text = prefs.string(WidgetBridge.KEY)
        val day = text?.let(WidgetCodec::decode)
        val moment = Moment(ClubTime.now(System.currentTimeMillis() + LEAD_MS), exact(context))
        val shown = KINDS.flatMap { kind -> manager.getAppWidgetIds(ComponentName(context, kind.provider)).map { Shown(kind, it, sizes(context, kind, manager.getAppWidgetOptions(it))) } }
        val key = listOf(text, moment.now, moment.exact, dark(context), shown.joinToString { "${it.id} ${it.sizes}" }).joinToString("|")
        if (force || key != drawn) {
            shown.forEach { put(context, manager, it, day, moment) }
            drawn = key
        }
        val live = LiveNotice.update(context, prefs, day, moment.now)
        if ((shown.isNotEmpty() || live) && day != null) schedule(context, ClubTime.toMillis(WidgetRules.nextUpdate(day, moment.now)) - LEAD_MS, moment.exact)
    }

    private class Shown(val kind: Kind, val id: Int, val sizes: List<Size>)

    /** Размер виджета в dp; [quality] — подробность рисунка: 1 — точка в точку. */
    internal data class Size(val w: Float, val h: Float, val quality: Float = 1f)

    /**
     * Размеры, под которые нужен рисунок. Android 12+ называет все сразу (вертикально и боком, на Fold — ещё и второй
     * экран); раньше — вертикальный и горизонтальный из границ. Размер неизвестен — как в макете.
     */
    private fun sizes(context: Context, kind: Kind, options: Bundle): List<Size> {
        fun size(width: String, height: String) = Size(options.getInt(width).toFloat(), options.getInt(height).toFloat())
        val tall = size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        val wide = size(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        val all = mutableListOf<Size>()
        named(options).ifEmpty { listOf(tall, wide) }.forEach { s ->
            if (s.w > 0 && s.h > 0 && all.size < MAX_SIZES && all.none { away(it, s) < 2 }) all += s
        }
        if (all.isEmpty()) return listOf(Size(kind.w, kind.h))
        if (all.size > 2) return all
        // Два размера — обычный телефон: второй нужен только при повороте, он рисуется грубее. Больше — Fold: оба экрана в полную силу.
        val main = if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) wide else tall
        val near = all.minBy { away(it, main) }
        return all.map { if (it == near) it else it.copy(quality = SPARE) }
    }

    private fun away(a: Size, b: Size): Float = abs(a.w - b.w) + abs(a.h - b.h)

    @Suppress("DEPRECATION")
    private fun named(options: Bundle): List<Size> =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) emptyList() else options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().map { Size(it.width, it.height) }

    private fun put(context: Context, manager: AppWidgetManager, shown: Shown, day: WidgetDay?, moment: Moment) {
        // Картинки вместе — не больше полутора экранов: столько система принимает от виджета.
        val metrics = context.resources.displayMetrics
        val area = shown.sizes.sumOf { (it.w * it.h * it.quality * it.quality).toDouble() } * metrics.density * metrics.density * if (twoThemes(shown.kind)) 2 else 1
        val limit = metrics.widthPixels.toDouble() * metrics.heightPixels * 1.5 * SAFE
        val fit = if (area > limit) sqrt(limit / area).toFloat() else 1f
        for (scale in listOf(fit, fit / 2)) {
            try {
                manager.updateAppWidget(shown.id, remote(context, shown.kind, shown.sizes.map { it.copy(quality = it.quality * scale) }, day, moment))
                return
            } catch (_: IllegalArgumentException) {
                // Экран меньше, чем думаем (Fold сложен), — картинка вдвое легче.
            }
        }
    }

    /** Готовый виджет под все его размеры. */
    internal fun remote(context: Context, kind: Kind, sizes: List<Size>, day: WidgetDay?, moment: Moment): RemoteViews {
        val views = sizes.map { it to frame(context, kind, it, day, moment) }
        return when {
            views.size == 1 -> views[0].second
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> RemoteViews(views.associate { (size, v) -> SizeF(size.w, size.h) to v })
            else -> RemoteViews(views.maxBy { (size, _) -> size.w }.second, views.minBy { (size, _) -> size.w }.second)
        }
    }

    /** День и ночь — обе сразу (Android 12+): тема телефона сменилась — виджет меняется сам, приложение не просыпается. */
    private fun twoThemes(kind: Kind): Boolean = kind.night && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    private fun frame(context: Context, kind: Kind, size: Size, day: WidgetDay?, moment: Moment): RemoteViews {
        val view = day?.let { WidgetRules.view(it, moment.now, kind.rows(size.h / scale(kind, size))) }?.let { if (moment.exact) it else it.withoutCountdown() }
        val v = RemoteViews(context.packageName, R.layout.widget_scene)
        val id = view?.id?.takeIf { kind.opens == Opens.CARD || kind.opens == Opens.TODAY && (view.phase == WidgetPhase.NOW || view.phase == WidgetPhase.NEXT) }
        v.setOnClickPendingIntent(android.R.id.background, open(context, if (id == null) AppLink.Home else AppLink.Card(id)))
        val light: BoardFrame
        val dark: BoardFrame
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && twoThemes(kind)) {
            light = draw(context, kind, size, view, moment.now, dark = false)
            dark = draw(context, kind, size, view, moment.now, dark = true)
            v.setIcon(R.id.widget_image, "setImageIcon", Icon.createWithBitmap(light.bitmap), Icon.createWithBitmap(dark.bitmap))
        } else {
            light = draw(context, kind, size, view, moment.now, dark = kind.night && dark(context))
            dark = light
            v.setImageViewBitmap(R.id.widget_image, light.bitmap)
        }
        v.removeAllViews(R.id.widget_texts)
        light.texts.forEachIndexed { i, t -> v.addView(R.id.widget_texts, text(context, light, t, dark.texts[i].color, moment)) }
        v.removeAllViews(R.id.widget_taps)
        light.taps.forEach { tap ->
            val box = RemoteViews(context.packageName, R.layout.widget_tap)
            box.setViewPadding(R.id.widget_tap_box, light.at(tap.box.left), light.at(tap.box.top), light.at(light.w - tap.box.right), light.at(light.h - tap.box.bottom))
            box.setOnClickPendingIntent(R.id.widget_tap, open(context, tap.link))
            box.setContentDescription(R.id.widget_tap, tap.label)
            v.addView(R.id.widget_taps, box)
        }
        return v
    }

    /** Во сколько раз виджет крупнее макета: лишняя ширина или высота достаётся рисунку. */
    private fun scale(kind: Kind, size: Size): Float = minOf(size.w / kind.w, size.h / kind.h)

    private fun draw(context: Context, kind: Kind, size: Size, view: WidgetView?, now: LocalDateTime, dark: Boolean): BoardFrame {
        val density = context.resources.displayMetrics.density
        val k = scale(kind, size)
        val w = size.w / k
        val h = size.h / k
        fun points(dp: Float) = (dp * density * size.quality).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(points(size.w), points(size.h), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(bitmap.width / w, bitmap.height / h)
        val radius = corner(context) / (k * density)
        canvas.clipPath(Path().apply { addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW) })
        val board = WidgetBoard(context, canvas, w, h, dark, now, k * density)
        kind.draw(board, view)
        return BoardFrame(bitmap, board.texts, board.taps, k * density, w, h)
    }

    /**
     * Точных будильников телефон не дал («Будильники и напоминания» выключены) — смена кадра может опоздать, и отсчёт ушёл
     * бы в минус. Вместо него — время: «идёт до 11:50».
     */
    private fun WidgetView.withoutCountdown(): WidgetView = copy(
        clock = clock.until?.let { clock.copy(note = if (phase == WidgetPhase.NOW) "идёт до" else "начало в", big = DateFormat.time(it.time), until = null) } ?: clock,
        mascot = mascot.copy(until = null),
    )

    private fun BoardFrame.at(value: Float): Int = (value * px).roundToInt()

    /** Надпись: слой по насыщенности, место — отступами. [night] — её цвет в тёмной теме. */
    private fun text(context: Context, frame: BoardFrame, t: BoardText, night: Int, moment: Moment): RemoteViews {
        val layout = when {
            t.until == null -> t.ink.layout
            t.pill -> R.layout.widget_clock_pill
            t.side == Side.END -> R.layout.widget_clock_end
            else -> R.layout.widget_clock_center
        }
        val v = RemoteViews(context.packageName, layout)
        val id = R.id.widget_text
        val size = t.size * frame.px
        val top = frame.at(t.baseline) + WidgetBoard.paintOf(size, t.ink, WidgetBoard.bolder(context)).fontMetricsInt.ascent
        val left = when (t.side) {
            Side.START -> frame.at(t.x)
            Side.CENTER -> frame.at((2 * t.x - frame.w).coerceAtLeast(0f))
            Side.END -> 0
        }
        val right = when (t.side) {
            Side.START -> 0
            Side.CENTER -> frame.at((frame.w - 2 * t.x).coerceAtLeast(0f))
            Side.END -> frame.at(frame.w - t.x)
        }
        v.setViewPadding(id, left, top, right, 0)
        v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, size)
        if (t.until == null) {
            v.setTextViewText(id, t.text)
        } else {
            v.setChronometer(id, moment.base(t.until), t.text.ifEmpty { null }, true)
            v.setChronometerCountDown(id, true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) v.setColorInt(id, "setTextColor", t.color, night) else v.setTextColor(id, t.color)
        return v
    }

    private fun dark(context: Context): Boolean = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    /** Скругление — как у остальных виджетов телефона. */
    private fun corner(context: Context): Float =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.resources.getDimension(android.R.dimen.system_app_widget_background_radius) else CORNER_DP * context.resources.displayMetrics.density

    fun open(context: Context, link: AppLink): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_BASE + link.code.hashCode(),
        Intent(context, MainActivity::class.java)
            .putExtra(AndroidReminders.EXTRA_LINK, link.code)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun exact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    /**
     * Будильник на следующую смену. Телефон он не будит (`RTC`): экран погашен — виджет обновится, когда его включат. Точный,
     * если телефон разрешает: отсчёт сменяется следующей тренировкой секунда в секунду.
     */
    private fun schedule(context: Context, at: Long, exact: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = PendingIntent.getBroadcast(
            context,
            TICK_REQUEST,
            Intent(context, WidgetTick::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        try {
            if (exact) alarms.setExact(AlarmManager.RTC, at, intent) else alarms.setAndAllowWhileIdle(AlarmManager.RTC, at, intent)
        } catch (_: SecurityException) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC, at, intent)
        }
    }

    /** На столько раньше срока рисуется новый кадр: пока он готов, отсчёт как раз дошёл до нуля. */
    private const val LEAD_MS = 600L
    private const val CORNER_DP = 24f
    private const val MAX_SIZES = 4
    private const val SAFE = .9
    private const val SPARE = .6f
    private const val TICK_REQUEST = 5_900
    private const val REQUEST_BASE = 59_000
}

/** Будильник виджетов: поднять процесс, пересчитать деньги из базы и перерисовать. */
class WidgetTick : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PersonalkaApplication
        val pending = goAsync()
        app.refreshWidgets(force = false) { pending.finish() }
    }
}

/** Общее для всех виджетов: система просит обновить — рисуем из сохранённого и пересчитываем. */
abstract class PersonalkaWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        (context.applicationContext as PersonalkaApplication).refreshWidgets(force = true) { pending.finish() }
    }

    /** Размер виджета поменяли — рисунок под новый. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        val pending = goAsync()
        (context.applicationContext as PersonalkaApplication).drawWidgets { pending.finish() }
    }
}

class WidgetLarge : PersonalkaWidget()

class WidgetMedium : PersonalkaWidget()

class WidgetSmallNow : PersonalkaWidget()

class WidgetSmallMonth : PersonalkaWidget()
