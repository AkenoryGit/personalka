package com.akenory.personalka.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.akenory.personalka.ui.theme.Motion
import kotlinx.coroutines.delay

// Талисман «Тюля» в приложении (шаг 5.55): те же контуры, что у картинок виджетов в `androidApp/src/main/res/drawable/`
// (`tyulya_wave.xml`, `tyulya_swim.xml`), — нарисованы здесь, чтобы были и на iPhone и чтобы ласта могла помахать.

/** Часть рисунка: контур с заливкой, обводкой или с тем и другим. */
private class Piece(data: String, val fill: Color? = null, val line: Color? = null, val width: Float = 0f) {
    val path: Path = PathParser().parsePathString(data).toPath()
}

private val BODY = Color(0xFF7E9BB5)
private val FIN = Color(0xFF6A879F)
private val BELLY = Color(0xFFD7E3EE)
private val WATER = Color(0xFF4FC3F7)
private val STRAP = Color(0xFF1565C0)
private val RIM = Color(0xFF0D47A1)
private val NOSE = Color(0xFF2B2B2B)
private val PUPIL = Color(0xFF15171A)
private val WHISKER = Color(0xFF4A5E70)

private object Wave {
    val behind = listOf(
        // Низ воды скруглён: на карточке рисунок не выглядит вырезанным из прямоугольника, как у картинки виджета.
        Piece("M0,140 q16,-8 32,0 t32,0 t32,0 t34,0 V146 a12,12 0 0,1 -12,12 H12 a12,12 0 0,1 -12,-12 Z", WATER),
        Piece("M16,104 a46,44 0 1,0 92,0 a46,44 0 1,0 -92,0 Z", BODY),
        Piece("M32,118 a30,26 0 1,0 60,0 a30,26 0 1,0 -60,0 Z", BELLY),
        Piece("M26,120 q-16,4 -20,18 q14,2 24,-8 Z", FIN),
        Piece("M56,92 a6,4 0 1,0 12,0 a6,4 0 1,0 -12,0 Z", NOSE),
        Piece("M40,94 h-14 M40,99 h-12 M84,94 h14 M84,99 h12", line = WHISKER, width = 1.5f),
    )
    val hand = Piece("M100,92 q22,-14 20,-40 q-12,6 -24,26 Z", FIN)
    val front = listOf(
        Piece("M16,74 a4,4 0 0,1 4,-4 h84 a4,4 0 0,1 0,8 h-84 a4,4 0 0,1 -4,-4 Z", STRAP),
        Piece("M34,74 a13,13 0 1,0 26,0 a13,13 0 1,0 -26,0 Z", WATER, RIM, 3f),
        Piece("M64,74 a13,13 0 1,0 26,0 a13,13 0 1,0 -26,0 Z", WATER, RIM, 3f),
        Piece("M43,75 a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0 Z", PUPIL),
        Piece("M73,75 a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0 Z", PUPIL),
        Piece("M41,70 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0 Z", Color.White),
        Piece("M71,70 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0 Z", Color.White),
        Piece("M54,98 q8,8 16,0", line = NOSE, width = 2.5f),
    )
}

private object Swim {
    val pieces = listOf(
        Piece("M11,13 l-10,-7 l3,7 l-3,7 Z", FIN),
        Piece("M9,13 a19,9 0 1,0 38,0 a19,9 0 1,0 -38,0 Z", BODY),
        Piece("M18,16.5 a12,4.5 0 1,0 24,0 a12,4.5 0 1,0 -24,0 Z", BELLY),
        Piece("M36.5,10 a8.5,8.5 0 1,0 17,0 a8.5,8.5 0 1,0 -17,0 Z", BODY),
        Piece("M37,7.2 a1.7,1.7 0 0,1 1.7,-1.7 h12.6 a1.7,1.7 0 0,1 0,3.4 h-12.6 a1.7,1.7 0 0,1 -1.7,-1.7 Z", STRAP),
        Piece("M44.4,7.5 a3.6,3.6 0 1,0 7.2,0 a3.6,3.6 0 1,0 -7.2,0 Z", WATER, RIM, 1.3f),
        Piece("M47.5,7.6 a1.1,1.1 0 1,0 2.2,0 a1.1,1.1 0 1,0 -2.2,0 Z", PUPIL),
        Piece("M51.8,12 a1.7,1.7 0 1,0 3.4,0 a1.7,1.7 0 1,0 -3.4,0 Z", NOSE),
        Piece("M49,15.5 q2,1.5 4,0", line = NOSE, width = 1f),
        Piece("M30,19 q4,9 11,6 q-3,-5 -7,-8 Z", FIN),
    )
}

private fun DrawScope.draw(piece: Piece) {
    piece.fill?.let { drawPath(piece.path, it) }
    piece.line?.let { drawPath(piece.path, it, style = Stroke(piece.width, cap = StrokeCap.Round)) }
}

/**
 * Тюля по пояс в воде. [hello] — помахать ластой, когда появится: два коротких взмаха, дальше стоит. Анимации
 * выключены — не машет. Пустое место над головой у исходной картинки обрезано.
 */
@Composable
fun TyulyaWave(modifier: Modifier = Modifier, hello: Boolean = false) {
    val motion = LocalMotion.current
    val angle = remember { Animatable(0f) }
    LaunchedEffect(hello, motion) {
        if (!hello || !motion) return@LaunchedEffect
        // Сначала появляется экран, потом взмах.
        delay(Motion.LONG.toLong())
        repeat(2) {
            angle.animateTo(-SWING, tween(Motion.LONG, easing = FastOutSlowInEasing))
            angle.animateTo(SWING / 2, tween(Motion.LONG, easing = FastOutSlowInEasing))
        }
        angle.animateTo(0f, tween(Motion.MEDIUM, easing = FastOutSlowInEasing))
    }
    Canvas(modifier.aspectRatio(WAVE_WIDTH / (WAVE_BOTTOM - WAVE_TOP))) {
        val k = size.width / WAVE_WIDTH
        withTransform({
            scale(k, k, Offset.Zero)
            translate(0f, -WAVE_TOP)
        }) {
            Wave.behind.forEach { draw(it) }
            rotate(angle.value, SHOULDER) { draw(Wave.hand) }
            Wave.front.forEach { draw(it) }
        }
    }
}

/** Тюля плывёт — значок строк «Итог декабря» и «Итог месяца». */
@Composable
fun TyulyaSwim(modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(SWIM_WIDTH / SWIM_HEIGHT)) {
        val k = size.width / SWIM_WIDTH
        withTransform({ scale(k, k, Offset.Zero) }) { Swim.pieces.forEach { draw(it) } }
    }
}

private const val WAVE_WIDTH = 130f
private const val WAVE_TOP = 46f
private const val WAVE_BOTTOM = 158f
private const val SWIM_WIDTH = 56f
private const val SWIM_HEIGHT = 30f
private const val SWING = 18f
private val SHOULDER = Offset(101f, 90f)
