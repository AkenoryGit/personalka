package com.akenory.personalka.android

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.akenory.personalka.R
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.ReminderFormat
import com.akenory.personalka.domain.widget.LiveRules
import com.akenory.personalka.domain.widget.LiveTraining
import com.akenory.personalka.domain.widget.WidgetDay
import com.akenory.personalka.ui.reminders.AppLink
import kotlinx.datetime.LocalDateTime

/**
 * Идущая тренировка на экране блокировки (шаг 5.53): тихое закреплённое уведомление с обратным отсчётом — кто сейчас,
 * до скольки и кто следующий. Рисуется из того же текста, что виджеты ([Widgets.updateAll]), и уходит само в конце
 * тренировки. С Android 16 просит у телефона место «живого» уведомления: карточка раскрыта, по полосе плывёт Тюля, в
 * строке состояния «до 11:50»; телефон не дал или Android старше — обычное уведомление с полосой.
 *
 * Имя видно, только если телефон показывает содержимое уведомлений на блокировке; иначе — «Идёт тренировка» без имён.
 * Смахнули — до конца этой тренировки не вернётся. Часы показывают тренировку сами, поэтому на них оно не уходит.
 */
object LiveNotice {
    private const val CHANNEL = "live"
    private const val ID = 5_530
    private const val START_REQUEST = 5_901
    private const val DISMISS_REQUEST = 5_902
    private const val DISMISSED = "live.dismissed"
    private const val ENABLED = "live.training"
    internal const val EXTRA_TRAINING = "training"
    internal const val EXTRA_END = "end"

    /** «Идущая тренировка» в «Уведомлениях» — настройка этого телефона, по умолчанию включена. */
    fun enabled(prefs: DevicePrefs): Boolean = prefs.boolean(ENABLED) ?: true

    fun enable(prefs: DevicePrefs, on: Boolean) = prefs.putBoolean(ENABLED, on)

    /** Без звука и вибрации, но не «тихий» канал: тихие часть телефонов на экране блокировки прячет. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, ReminderFormat.LIVE, NotificationManager.IMPORTANCE_DEFAULT)
        channel.setSound(null, null)
        channel.enableVibration(false)
        channel.setShowBadge(false)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /**
     * Показать идущую в минуту [now], обновить или убрать; на начало следующей — будильник. `true` — включено, и виджетам
     * нужен их будильник для полосы хода, даже если на экране нет ни одного.
     */
    fun update(context: Context, prefs: DevicePrefs, day: WidgetDay?, now: LocalDateTime): Boolean {
        val on = enabled(prefs) && AndroidReminders.allowed(context)
        val live = if (on) day?.let { LiveRules.now(it, now) } else null
        val manager = NotificationManagerCompat.from(context)
        if (live == null || prefs.string(DISMISSED) == live.id) {
            manager.cancel(ID)
        } else {
            try {
                manager.notify(ID, build(context, live, System.currentTimeMillis()))
            } catch (_: SecurityException) {
                // Разрешение забрали между проверкой и показом — карточки не будет.
            }
        }
        schedule(context, if (on) day?.let { LiveRules.nextStart(it, now) } else null)
        return on
    }

    /** Тренер смахнул карточку; в конце тренировки её убирает сам телефон — это не «смахнули». */
    internal fun dismissed(prefs: DevicePrefs, id: String, end: Long) {
        if (System.currentTimeMillis() < end) prefs.putString(DISMISSED, id)
    }

    internal fun build(context: Context, live: LiveTraining, nowMillis: Long): Notification {
        val end = ClubTime.toMillis(live.end)
        val hidden = base(context, live, end)
            .setContentTitle(LiveRules.PUBLIC_TITLE)
            .setContentText(live.publicText)
            .build()
        return base(context, live, end)
            .setContentTitle(live.title)
            .setContentText(live.text)
            .setContentIntent(Widgets.open(context, AppLink.Card(live.id)))
            .setDeleteIntent(dismissIntent(context, live.id, end))
            .setTimeoutAfter((end - nowMillis).coerceAtLeast(1L))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(live.untilText)
            .build()
    }

    private fun base(context: Context, live: LiveTraining, end: Long): NotificationCompat.Builder {
        val color = context.getColor(R.color.live_progress)
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(color)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setShowWhen(true)
            .setWhen(end)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setStyle(
                NotificationCompat.ProgressStyle()
                    .addProgressSegment(NotificationCompat.ProgressStyle.Segment(live.minutes).setColor(color))
                    .setProgressTrackerIcon(IconCompat.createWithResource(context, R.drawable.tyulya_swim))
                    .setProgress(live.passed),
            )
    }

    private fun dismissIntent(context: Context, id: String, end: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        DISMISS_REQUEST,
        Intent(context, LiveDismissed::class.java).putExtra(EXTRA_TRAINING, id).putExtra(EXTRA_END, end),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Будильник на начало следующей: карточка уже на месте, когда тренер возьмёт телефон. */
    private fun schedule(context: Context, at: LocalDateTime?) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            START_REQUEST,
            Intent(context, WidgetTick::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (at == null) alarms.cancel(pending) else AndroidReminders.wake(alarms, ClubTime.toMillis(at), pending)
    }
}

/** Карточку идущей тренировки смахнули. */
class LiveDismissed : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(LiveNotice.EXTRA_TRAINING) ?: return
        val prefs = (context.applicationContext as PersonalkaApplication).prefs
        LiveNotice.dismissed(prefs, id, intent.getLongExtra(LiveNotice.EXTRA_END, 0L))
    }
}
