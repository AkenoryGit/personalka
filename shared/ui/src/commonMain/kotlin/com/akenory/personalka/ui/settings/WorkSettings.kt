package com.akenory.personalka.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.calendar.CalendarSettingsRepository
import com.akenory.personalka.data.reminders.ReminderSettingsRepository
import com.akenory.personalka.domain.about.AppTheme
import com.akenory.personalka.domain.calendar.CalendarSettingsRules
import com.akenory.personalka.domain.format.AboutFormat
import com.akenory.personalka.domain.format.CalendarSettingsFormat
import com.akenory.personalka.domain.format.MoreFormat
import com.akenory.personalka.domain.format.ReminderFormat
import com.akenory.personalka.domain.client.ReliabilityRules
import com.akenory.personalka.ui.components.FeelState
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.components.Segmented
import com.akenory.personalka.ui.components.SettingsGroup
import com.akenory.personalka.ui.components.SwitchRow
import com.akenory.personalka.ui.reminders.NotificationAccess
import com.akenory.personalka.ui.shell.TopBar
import com.akenory.personalka.ui.theme.Dimens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal const val LOOK_THEME_TAG = "look-theme"
internal const val LOOK_MOTION_TAG = "look-motion"
internal const val LOOK_HAPTICS_TAG = "look-haptics"

/** Экран настроек одной колонкой: заголовок и прокручиваемое содержимое с полями по бокам. */
@Composable
private fun SettingsColumn(title: String, onBack: (() -> Unit)?, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
            content()
            Spacer(Modifier.height(Dimens.space6))
        }
    }
}

/**
 * «Ещё → Отмены» (шаг 5.51): за сколько отменять без списания (4.2), надёжность клиентов (4.18) и «Уточнить, придёт
 * ли» с порогом (шаг 5.37) — только при включённой надёжности (10.7). Пишется сразу.
 */
@Composable
internal fun CancelSettingsScreen(
    calendar: CalendarSettingsRepository,
    diary: ReminderSettingsRepository,
    notifications: NotificationAccess?,
    scope: CoroutineScope,
    onBack: (() -> Unit)?,
) {
    val hours by remember(calendar) { calendar.prefs }.collectAsState(initial = null)
    val prefs by remember(diary) { diary.prefs }.collectAsState(initial = null)
    val notice = hours ?: return
    val loaded = prefs ?: return

    fun save(write: suspend ReminderSettingsRepository.() -> Unit) {
        scope.launch {
            diary.write()
            notifications?.changed()
        }
    }

    SettingsColumn(MoreFormat.CANCELS, onBack) {
        SectionLabel(CalendarSettingsFormat.CANCEL_NOTICE)
        Chips(CalendarSettingsRules.CANCEL_NOTICES, notice.cancelNoticeMinutes, CalendarSettingsFormat::notice, ::noticeTag) {
            scope.launch { calendar.saveCancelNotice(it) }
        }
        Hint(CalendarSettingsFormat.CANCEL_NOTICE_NOTE)
        SettingsGroup(Modifier.padding(top = Dimens.space5)) {
            SwitchRow(ReminderFormat.RELIABILITY, loaded.reliability, { on -> save { saveReliability(on) } }, Modifier.testTag(RELIABILITY_SWITCH_TAG), ReminderFormat.RELIABILITY_NOTE)
            if (loaded.reliability) {
                SwitchRow(ReminderFormat.CONFIRM, loaded.confirm, { on -> save { saveConfirm(on) } }, Modifier.testTag(CONFIRM_SWITCH_TAG), ReminderFormat.CONFIRM_NOTE)
                if (loaded.confirm) {
                    SectionLabel(ReminderFormat.CONFIRM_BELOW, Modifier.padding(top = 0.dp))
                    Chips(ReliabilityRules.CONFIRM_CHOICES, loaded.confirmBelow, ReminderFormat::percent, ::confirmBelowTag) { percent ->
                        save { saveConfirmBelow(percent) }
                    }
                }
            }
        }
    }
}

/** «Ещё → Дневник» (шаг 5.51): вести ли дневник и напоминать ли о нём сразу после тренировки. Пишется сразу. */
@Composable
internal fun DiarySettingsScreen(diary: ReminderSettingsRepository, notifications: NotificationAccess?, scope: CoroutineScope, onBack: (() -> Unit)?) {
    val prefs by remember(diary) { diary.prefs }.collectAsState(initial = null)
    val loaded = prefs ?: return
    val focused = LocalWindowInfo.current.isWindowFocused
    var asked by remember { mutableIntStateOf(0) }
    val blocked = remember(notifications, focused, asked) { notifications?.enabled() == false }

    fun save(write: suspend ReminderSettingsRepository.() -> Unit) {
        scope.launch {
            diary.write()
            notifications?.changed()
        }
    }

    SettingsColumn(MoreFormat.DIARY, onBack) {
        if (blocked && loaded.diary && loaded.instantDiary) {
            BlockedNote {
                notifications?.enable()
                asked++
            }
        }
        SettingsGroup(Modifier.padding(top = Dimens.space2)) {
            SwitchRow(ReminderFormat.DIARY, loaded.diary, { on -> save { saveDiary(on) } }, Modifier.testTag(DIARY_SWITCH_TAG), ReminderFormat.DIARY_NOTE)
            if (loaded.diary) {
                SwitchRow(ReminderFormat.INSTANT_DIARY, loaded.instantDiary, { on -> save { saveInstantDiary(on) } }, Modifier.testTag(INSTANT_DIARY_TAG), ReminderFormat.INSTANT_DIARY_NOTE)
            }
        }
    }
}

/** «Ещё → Оформление» (шаг 5.51): тема, анимации и виброотклик — на этом телефоне, меняются сразу. */
@Composable
internal fun LookScreen(theme: AppTheme, onTheme: (AppTheme) -> Unit, feel: FeelState, onBack: (() -> Unit)?) {
    SettingsColumn(MoreFormat.LOOK, onBack) {
        SectionLabel(AboutFormat.THEME)
        Segmented(AppTheme.entries, theme, AboutFormat::theme, onTheme, Modifier.testTag(LOOK_THEME_TAG))
        SettingsGroup(Modifier.padding(top = Dimens.space5)) {
            SwitchRow(MoreFormat.MOTION, feel.motion, feel::changeMotion, Modifier.testTag(LOOK_MOTION_TAG), MoreFormat.MOTION_NOTE)
            SwitchRow(MoreFormat.HAPTICS, feel.haptics, feel::changeHaptics, Modifier.testTag(LOOK_HAPTICS_TAG), MoreFormat.HAPTICS_NOTE)
        }
    }
}
