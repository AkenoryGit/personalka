package com.akenory.personalka.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.akenory.personalka.ui.theme.PersonalkaTheme
import kotlinx.datetime.LocalDate

/**
 * Дни с напоминаниями без отметки (шаг 5.49б): у их числа в строке недели, над колонками и в «Месяце» — коралловая
 * точка (10.5: коралл — «сделать»). Задаёт календарь; без него — пусто.
 */
internal val LocalOverdueDays = compositionLocalOf<Set<LocalDate>> { emptySet() }

/** Для тестов: у дня есть точка «напоминание без отметки». */
internal val OverdueDay = SemanticsPropertyKey<Boolean>("OverdueDay")
internal var SemanticsPropertyReceiver.overdueDay by OverdueDay

/** Точка справа вверху у числа дня [date], если в этот день есть неотмеченные напоминания. */
@Composable
internal fun Modifier.overdueDot(date: LocalDate): Modifier {
    if (date !in LocalOverdueDays.current) return this
    val color = PersonalkaTheme.colors.accentGraphic
    return this
        .semantics { overdueDay = true }
        .drawWithContent {
            drawContent()
            val r = OVERDUE_DOT.toPx() / 2
            drawCircle(color, radius = r, center = Offset(size.width - r, r))
        }
}

private val OVERDUE_DOT = 7.dp
