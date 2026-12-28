package com.akenory.personalka.ui.clients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.akenory.personalka.domain.competition.ClientStart
import com.akenory.personalka.domain.competition.CompetitionRules
import com.akenory.personalka.domain.format.CompetitionFormat
import com.akenory.personalka.domain.result.ResultItem
import com.akenory.personalka.ui.components.CheckRow
import com.akenory.personalka.ui.components.ListCard
import com.akenory.personalka.ui.components.Panel
import com.akenory.personalka.ui.components.PanelActions
import com.akenory.personalka.ui.components.PlaceBadge
import com.akenory.personalka.ui.components.RowDivider
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.tabular
import kotlinx.datetime.LocalDate

fun clientStartTag(name: String) = "client-start-$name"
fun clientStartNoteTag(name: String) = "client-start-note-$name"
fun clientHandTag(item: String) = "client-start-hand-$item"
const val CLIENT_START_OPEN_TAG = "client-start-open"

/**
 * Ближайшие соревнования клиента (шаг 5.42): «Кубок города · сб 16.01», под ним — что не сдано. За неделю до срока и
 * после него подпись красная: пришёл на тренировку — видно, что попросить. Нажатие — окно с отметками ([ClientStartPanel]).
 */
@Composable
internal fun ClientStarts(starts: List<ClientStart>, today: LocalDate, onOpen: (ClientStart) -> Unit) {
    val colors = PersonalkaTheme.colors
    ListCard(Modifier.padding(start = Dimens.space4, end = Dimens.space4, top = Dimens.space3)) {
        starts.forEachIndexed { index, start ->
            if (index > 0) RowDivider(start = 64.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable(role = Role.Button) { onOpen(start) }
                    .semantics(mergeDescendants = true) {}
                    .testTag(clientStartTag(start.competition.name))
                    .padding(start = Dimens.space4, end = Dimens.space3, top = Dimens.space2, bottom = Dimens.space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space3),
            ) {
                PlaceBadge(null, icon = PIcons.Trophy)
                Column(Modifier.weight(1f)) {
                    Text(CompetitionFormat.clientTitle(start, today), style = MaterialTheme.typography.labelLarge.tabular(), color = colors.text)
                    Text(
                        CompetitionFormat.clientNote(start),
                        Modifier.testTag(clientStartNoteTag(start.competition.name)),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = if (CompetitionRules.hurry(start, today)) colors.error else colors.textMuted,
                    )
                }
                Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted)
            }
        }
    }
}

/** Окно соревнования в карточке клиента (шаг 5.42): отметить, что он сдал, не уходя из карточки; его старты; «Открыть соревнование». */
@Composable
internal fun ClientStartPanel(
    start: ClientStart,
    results: List<ResultItem>,
    onHanded: (String, Boolean) -> Unit,
    onOpen: (() -> Unit)?,
    onClose: () -> Unit,
) {
    val colors = PersonalkaTheme.colors
    val c = start.competition
    val me = start.participant
    Panel(c.name, onDismiss = onClose) {
        Column {
            Text(CompetitionFormat.header(c), style = MaterialTheme.typography.bodyMedium.tabular(), color = colors.textMuted)
            CompetitionFormat.dueLine(c)?.let { Text(it, style = MaterialTheme.typography.bodyMedium.tabular(), color = colors.textMuted) }
        }
        if (c.items.isNotEmpty()) {
            SectionLabel(CompetitionFormat.ITEMS)
            c.items.forEach { item ->
                CheckRow(CompetitionFormat.item(item), item.id in me.handedIn, { onHanded(item.id, it) }, Modifier.testTag(clientHandTag(item.title)))
            }
        }
        SectionLabel(CompetitionFormat.STARTS)
        Text(
            CompetitionFormat.starts(me.starts.map { it.event to CompetitionRules.entryTime(it, results, c.date).cs }),
            style = MaterialTheme.typography.bodyLarge.tabular(),
            color = colors.text,
        )
        if (onOpen == null) {
            PanelActions(CompetitionFormat.CLOSE, onClose)
        } else {
            PanelActions(CompetitionFormat.CLOSE, onClose, CompetitionFormat.OPEN, onOpen, secondaryTag = CLIENT_START_OPEN_TAG)
        }
    }
}
