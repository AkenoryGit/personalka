package com.akenory.personalka.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Будильник напоминаний (шаг 2.5) и события телефона, после которых будильник надо поставить заново: перезагрузка,
 * обновление приложения, смена времени или пояса. Проверка идёт в фоне ([goAsync]) — приложение может быть закрыто.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Кнопки личного уведомления (шаг 5.10ж): «Готово» — снять, «Через 10 мин» — показать снова позже.
        val id = intent.getIntExtra(AndroidReminders.EXTRA_ID, 0)
        val title = intent.getStringExtra(AndroidReminders.EXTRA_TITLE).orEmpty()
        val text = intent.getStringExtra(AndroidReminders.EXTRA_TEXT).orEmpty()
        val link = intent.getStringExtra(AndroidReminders.EXTRA_LINK)
        val mark = intent.getStringExtra(AndroidReminders.EXTRA_MARK)
        when (intent.action) {
            AndroidReminders.ACTION_DONE -> {
                NotificationManagerCompat.from(context).cancel(id)
                // Напоминание (шаг 5.49б): «Сделано» — отметка в календаре, в «Нужно сделать» оно не попадёт.
                if (mark != null) markDone(context, mark)
                return
            }
            AndroidReminders.ACTION_SNOOZE -> {
                AndroidReminders.snooze(context, id, title, text, link, mark)
                return
            }
            AndroidReminders.ACTION_SHOW -> {
                AndroidReminders.showAgain(context, id, title, text, link, mark)
                return
            }
        }
        if (intent.action !in ACTIONS) return
        val app = context.applicationContext as PersonalkaApplication
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val check = app.reminders.check()
                AndroidReminders.show(app, check.notices)
                AndroidReminders.schedule(app, check.next)
                // Перевели время или телефон включили: идущая тренировка и виджеты — по новым часам (шаг 5.53).
                if (intent.action != AndroidReminders.ACTION_CHECK) app.widgets.refresh()
            } catch (_: Exception) {
                // Не вышло (база занята восстановлением копии) — будильник поставит следующий запуск приложения.
            } finally {
                pending.finish()
            }
        }
    }

    private fun markDone(context: Context, mark: String) {
        val app = context.applicationContext as PersonalkaApplication
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                app.reminders.markDone(mark)
            } catch (_: Exception) {
                // База занята — отметку тренер поставит сам: напоминание придёт в «Нужно сделать».
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val ACTIONS = setOf(
            AndroidReminders.ACTION_CHECK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
