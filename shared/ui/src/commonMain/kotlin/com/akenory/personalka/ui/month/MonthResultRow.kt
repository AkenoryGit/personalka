package com.akenory.personalka.ui.month

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.akenory.personalka.domain.format.MonthResultFormat
import com.akenory.personalka.domain.report.MonthResult
import com.akenory.personalka.ui.components.TyulyaSwim
import com.akenory.personalka.ui.components.rowEnter
import com.akenory.personalka.ui.components.rowLeave
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.AuroraSolid
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.raised
import com.akenory.personalka.ui.theme.tabular
import kotlinx.datetime.YearMonth

internal const val MONTH_ROW_TAG = "month-result-row"
internal const val MONTH_LINK_TAG = "month-result-link"

/**
 * «Итог декабря» на «Главной» (ТЗ 5.22, макет `new-screens/`, экран 2): нажатие открывает карточку месяца, взмах в
 * любую сторону убирает строку. С TalkBack взмаха нет — «Скрыть» лежит в действиях строки.
 */
@Composable
internal fun MonthOfferRow(result: MonthResult, onOpen: () -> Unit, onHide: () -> Unit, modifier: Modifier = Modifier) {
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(state = state, backgroundContent = {}, modifier = modifier, onDismiss = { onHide() }) {
        ResultRow(
            title = MonthResultFormat.of(result.month),
            note = MonthResultFormat.note(result),
            onClick = onOpen,
            modifier = Modifier
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(MonthResultFormat.HIDE) {
                            onHide()
                            true
                        },
                    )
                }
                .testTag(MONTH_ROW_TAG),
            accent = true,
        )
    }
}

/** [MonthOfferRow] со своим отступом: появляется и уходит плавно, пока уходит — показывает последний итог. */
@Composable
internal fun ColumnScope.MonthOfferBlock(result: MonthResult?, onOpen: (YearMonth) -> Unit, onHide: (YearMonth) -> Unit) {
    var last by remember { mutableStateOf(result) }
    if (result != null) last = result
    AnimatedVisibility(visible = result != null, enter = rowEnter(), exit = rowLeave()) {
        last?.let { MonthOfferRow(it, { onOpen(it.month) }, { onHide(it.month) }, Modifier.padding(top = Dimens.space3)) }
    }
}

/** «Итог месяца» в «Зарплате» и «Отчётах»: карточку прошедшего месяца можно открыть в любой день. */
@Composable
internal fun MonthResultLink(onClick: () -> Unit, modifier: Modifier = Modifier) =
    ResultRow(MonthResultFormat.TITLE, MonthResultFormat.LINK_NOTE, onClick, modifier.testTag(MONTH_LINK_TAG))

/** Строка с плывущей Тюлей. [accent] — тонкая кайма «Сияния»: на «Главной» это событие, а не раздел. */
@Composable
private fun ResultRow(title: String, note: String, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Boolean = false) {
    val colors = PersonalkaTheme.colors
    val shape = MaterialTheme.shapes.large
    val line = if (colors.isDark) LINE_DARK else AuroraSolid.copy(alpha = 0.34f)
    Row(
        modifier
            .fillMaxWidth()
            .raised(shape, colors, elevation = 6)
            .background(colors.surface)
            .then(if (accent) Modifier.border(1.5.dp, line, shape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = MonthResultFormat.OPEN, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space3),
    ) {
        TyulyaSwim(Modifier.width(56.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Text(note, style = MaterialTheme.typography.bodySmall.tabular(), color = colors.textMuted)
        }
        Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted)
    }
}

private val LINE_DARK = Color(0xFF8C9BFF).copy(alpha = 0.40f)
