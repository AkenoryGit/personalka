package com.akenory.personalka.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.calendar.CalendarZone
import com.akenory.personalka.data.restrictions.RestrictionRepository
import com.akenory.personalka.data.restrictions.RestrictionUndo
import com.akenory.personalka.data.training.CardResult
import com.akenory.personalka.domain.calendar.ZoneKind
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.TrainingCardFormat
import com.akenory.personalka.domain.format.ZoneFormat
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.OutlineButton
import com.akenory.personalka.ui.components.Panel
import com.akenory.personalka.ui.components.PanelActions
import com.akenory.personalka.ui.components.PrimaryButton
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.tabular
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

internal const val ZONE_DELETE_FOLLOWING_TAG = "zone-delete-following"

/**
 * «Удалить» из окна дежурства или своего запрета (ТЗ 5.3, шаг 5.3р) — как «Удалить» в карточке тренировки (5.4).
 *
 * Дежурство: будущее серии — «Только это — сб 31.10» (дата остаётся пропущенной) или «Это и все следующие»
 * с окном «Удалить 9 дежурств» (серия заканчивается накануне, 4.4); разовое — одно подтверждение; проведённое —
 * «Удалить прошедшее дежурство?», только одно: оно уйдёт из зарплаты. В сверенном месяце сначала спрашивается
 * подтверждение правки, как у тренировки.
 *
 * Свой запрет, личное дело, напоминание — [BlockDeletePanel]: окно и сообщение называют то, что удаляют (шаг 5.47).
 * Разовые дело и напоминание сюда не попадают — удаляются сразу ([deleteAtOnce]). После любого удаления — сообщение
 * с «Отменить».
 */
@Composable
internal fun ZoneDelete(
    zone: CalendarZone,
    today: LocalDate,
    calendar: CalendarRepository,
    messages: MessageState,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
) {
    val duty = zone.kind == ZoneKind.DUTY
    val key = zone.id + zone.date
    var closedOk by rememberSaveable(key) { mutableStateOf(false) }
    var following by rememberSaveable(key) { mutableStateOf(false) }
    val closedMonths by remember(calendar, duty) { if (duty) calendar.cards.closedMonths else flowOf<Set<YearMonth>>(emptySet()) }
        .collectAsState(initial = emptySet())
    val count by produceState<Int?>(null, key) {
        if (duty && !zone.done) value = calendar.cards.followingCount(zone.id)
    }
    // У напоминания текст окна — уже «вт 20.10 · 17:00» (шаг 5.49б): название — после него.
    val head = if (zone.kind == ZoneKind.REMINDER) zone.text + " " + zone.reason else DateFormat.short(zone.date) + " · " + zone.text

    fun dutyDone(result: CardResult?) {
        onDismiss()
        if (result != null) messages.showUndo(result.message) { scope.launch { calendar.cards.undo(result.undo) } }
    }

    val month = zone.date.yearMonth
    when {
        duty && month in closedMonths && !closedOk -> Panel(title = TrainingCardFormat.CLOSED_TITLE, onDismiss = onDismiss) {
            Text(TrainingCardFormat.closedText(month), style = MaterialTheme.typography.bodyLarge, color = PersonalkaTheme.colors.text)
            PanelActions(
                primary = TrainingCardFormat.CLOSED_CHANGE,
                onPrimary = { closedOk = true },
                secondary = TrainingCardFormat.CLOSED_KEEP,
                onSecondary = onDismiss,
            )
        }

        duty && following && count != null -> Panel(title = ZoneFormat.DUTY_FOLLOWING_TITLE, onDismiss = onDismiss) {
            val n = count ?: 0
            Text(ZoneFormat.dutyFollowingText(n, zone.date), style = MaterialTheme.typography.bodyLarge.tabular(), color = PersonalkaTheme.colors.text)
            PanelActions(
                primary = ZoneFormat.deleteDuties(n),
                onPrimary = { scope.launch { dutyDone(calendar.cards.deleteFollowing(zone.id)) } },
                secondary = ZoneFormat.KEEP,
                onSecondary = onDismiss,
            )
        }

        duty -> Panel(title = if (zone.done) ZoneFormat.DUTY_DELETE_DONE_TITLE else ZoneFormat.DUTY_DELETE_TITLE, onDismiss = onDismiss) {
            Text(head, style = MaterialTheme.typography.bodyLarge.tabular(), color = PersonalkaTheme.colors.text)
            Text(
                if (zone.done) ZoneFormat.DUTY_DELETE_DONE_TEXT else ZoneFormat.DUTY_DELETE_TEXT,
                style = MaterialTheme.typography.bodyMedium,
                color = PersonalkaTheme.colors.textMuted,
            )
            val deleteOne: () -> Unit = { scope.launch { dutyDone(calendar.cards.delete(zone.id)) } }
            // «Это и все следующие» — только у будущего дежурства серии; проведённое удаляется одно.
            if (!zone.done && (count ?: 0) > 1) {
                Choices(
                    first = ZoneFormat.dutyOnly(zone.date),
                    onFirst = deleteOne,
                    second = ZoneFormat.DUTY_FOLLOWING,
                    onSecond = { following = true },
                    onKeep = onDismiss,
                )
            } else {
                PanelActions(primary = ZoneFormat.DELETE, onPrimary = deleteOne, secondary = ZoneFormat.KEEP, onSecondary = onDismiss)
            }
        }

        else -> BlockDeletePanel(
            kind = zone.blockKind,
            id = zone.blockId,
            date = zone.date,
            today = today,
            repeating = zone.repeating,
            text = head,
            note = zone.repeat,
            restrictions = calendar.restrictions,
            messages = messages,
            scope = scope,
            onDone = onDismiss,
            onDismiss = onDismiss,
        )
    }
}

/**
 * Разовые личное дело и напоминание удаляются из окна сразу, без второго вопроса, с «Отменить» в сообщении — как кнопкой
 * в форме (шаг 5.47). Повторяющимся нужен выбор «Только этот день / Этот и все следующие», запрету — подтверждение (5.3р).
 */
internal val CalendarZone.deletesAtOnce: Boolean
    get() = !repeating && (kind == ZoneKind.PERSONAL || kind == ZoneKind.REMINDER)

/** «Удалить» разового дела или напоминания: сразу, сообщение «Напоминание удалено» с «Отменить». */
internal fun deleteAtOnce(zone: CalendarZone, restrictions: RestrictionRepository, messages: MessageState, scope: CoroutineScope) {
    scope.launch {
        val (message, undo) = restrictions.delete(zone.blockId) ?: return@launch
        messages.showUndo(message) { scope.launch { restrictions.undo(undo) } }
    }
}

/**
 * Удаление своего запрета, личного дела или напоминания (шаги 5.3р, 5.47) — в окне календаря и внизу формы.
 * Заголовок — по виду записи: «Удалить напоминание?». Повторяющееся — «Только этот день — вс 29.11» (у сегодняшнего
 * и будущего дня: день пропускается), «Этот и все следующие» (действует до накануне), «Не удалять»; разовое —
 * «Удалить» и «Не удалять». [text] — что удаляют («вс 29.11 · 20:00 Скинуть часы») или вопрос формы, [note] — повтор.
 * После удаления — [onDone] и сообщение с «Отменить».
 */
@Composable
internal fun BlockDeletePanel(
    kind: BlockKind,
    id: String,
    date: LocalDate,
    today: LocalDate,
    repeating: Boolean,
    text: String,
    note: String?,
    restrictions: RestrictionRepository,
    messages: MessageState,
    scope: CoroutineScope,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
) {
    fun run(action: suspend () -> Pair<String, RestrictionUndo>?) {
        scope.launch {
            val result = action()
            onDone()
            val (message, undo) = result ?: return@launch
            messages.showUndo(message) { scope.launch { restrictions.undo(undo) } }
        }
    }

    Panel(title = ZoneFormat.deleteTitle(kind), onDismiss = onDismiss) {
        Text(text, style = MaterialTheme.typography.bodyLarge.tabular(), color = PersonalkaTheme.colors.text)
        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.textMuted) }
        if (repeating) {
            Choices(
                first = ZoneFormat.onlyThisDay(date).takeIf { date >= today },
                onFirst = { run { restrictions.skipDay(id, date) } },
                second = ZoneFormat.THIS_AND_FOLLOWING,
                onSecond = { run { restrictions.endBefore(id, date) } },
                onKeep = onDismiss,
            )
        } else {
            PanelActions(primary = ZoneFormat.DELETE, onPrimary = { run { restrictions.delete(id) } }, secondary = ZoneFormat.KEEP, onSecondary = onDismiss)
        }
    }
}

/** «Только это — …» главной кнопкой, «… и все следующие» контурной, «Не удалять» текстом — как у тренировки серии. */
@Composable
private fun Choices(first: String?, onFirst: () -> Unit, second: String, onSecond: () -> Unit, onKeep: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = Dimens.space2), verticalArrangement = Arrangement.spacedBy(Dimens.space2)) {
        if (first != null) PrimaryButton(first, onFirst, Modifier.fillMaxWidth())
        OutlineButton(second, onSecond, Modifier.fillMaxWidth().testTag(ZONE_DELETE_FOLLOWING_TAG))
        TextButton(onClick = onKeep, modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.button)) {
            Text(ZoneFormat.KEEP, style = MaterialTheme.typography.labelLarge, color = PersonalkaTheme.colors.text)
        }
    }
}
