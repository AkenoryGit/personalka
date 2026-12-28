package com.akenory.personalka.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified

/**
 * Крупный шрифт телефона и узкий экран (аудит, шаг 5.51): подпись, которая не влезла, становится мельче — до [smallest]
 * от своего размера, — а не обрывается («сегодня 2 …») и не рвётся посреди слова («проведе / но»). Влезла — не меняется.
 */
internal data class FitText(val largest: TextUnit, val smallest: Float) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        for (step in 0 until STEPS) {
            val size = largest * (1f - (1f - smallest) * step / STEPS)
            if (performLayout(constraints, text, size).fits()) return size
        }
        return largest * smallest
    }

    private companion object {
        const val STEPS = 10
    }
}

/** Всё видно, и ни одна строка не кончается посреди слова. */
private fun TextLayoutResult.fits(): Boolean {
    if (hasVisualOverflow || isLineEllipsized(lineCount - 1)) return false
    val text = layoutInput.text.text
    return (0 until lineCount - 1).all { line ->
        val end = getLineEnd(line)
        end <= 0 || end >= text.length || !text[end - 1].isLetterOrDigit() || !text[end].isLetterOrDigit()
    }
}

private const val SMALLEST = 0.7f

/** Подгонка под место для этого стиля; размер не задан — подгонять нечего. */
internal fun TextStyle.fit(smallest: Float = SMALLEST): TextAutoSize? = if (fontSize.isSpecified) FitText(fontSize, smallest) else null

/** Место под подпись вроде «09:00»: растёт вместе с крупным шрифтом телефона, при обычном — как в макете. */
@Composable
internal fun Dp.forFont(): Dp = this * maxOf(1f, LocalDensity.current.fontScale)

/**
 * Ряд кнопок (шаг 5.51): поровну; кому-то тесно — каждой по подписи, свободное место делится; не помещаются и так
 * (крупный шрифт, узкая карточка) — первая, главная, во всю ширину, остальные под ней поровну.
 */
@Composable
internal fun ButtonRow(gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val space = gap.roundToPx()
        val width = constraints.maxWidth
        fun share(count: Int) = ((width - space * (count - 1)) / count).coerceAtLeast(0)
        val count = measurables.size
        val own = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val spare = width - own.sum() - space * (count - 1)
        val wrap = count > 2 && spare < 0
        val rows = if (wrap) listOf(measurables.take(1), measurables.drop(1)) else listOf(measurables)
        val byText = spare >= 0 && own.any { it > share(count) }
        val placed = rows.filter { it.isNotEmpty() }.map { row ->
            row.mapIndexed { i, it ->
                val each = if (byText) own[i] + spare / count else share(row.size)
                it.measure(Constraints(minWidth = each, maxWidth = each))
            }
        }
        val heights = placed.map { row -> row.maxOf { it.height } }
        layout(width, heights.sum() + space * (placed.size - 1).coerceAtLeast(0)) {
            var y = 0
            placed.forEachIndexed { r, row ->
                var x = 0
                row.forEach {
                    it.placeRelative(x, y + (heights[r] - it.height) / 2)
                    x += it.width + space
                }
                y += heights[r] + space
            }
        }
    }
}
