package com.akenory.personalka.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.ui.theme.AuroraBrush
import com.akenory.personalka.ui.theme.Motion
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.raised
import kotlin.math.roundToInt

// Отклик приложения (шаг 5.51): короткие анимации и виброотклик. Всё собрано здесь, чтобы ощущение было одно на всех
// экранах и выключалось одним переключателем в «Оформлении».

/** Настройки отклика на этом телефоне: хранятся в [DevicePrefs], по умолчанию включены. */
class FeelState(private val prefs: DevicePrefs) {
    var motion: Boolean by mutableStateOf(prefs.boolean(DevicePrefs.APP_MOTION) ?: true)
        private set
    var haptics: Boolean by mutableStateOf(prefs.boolean(DevicePrefs.APP_HAPTICS) ?: true)
        private set

    fun changeMotion(on: Boolean) {
        motion = on
        prefs.putBoolean(DevicePrefs.APP_MOTION, on)
    }

    fun changeHaptics(on: Boolean) {
        haptics = on
        prefs.putBoolean(DevicePrefs.APP_HAPTICS, on)
    }
}

/** Идут ли анимации: переключатель «Анимации» и системное «Уменьшить движение» ([TiltSource.reduceMotion]). */
val LocalMotion = staticCompositionLocalOf { true }

private object QuietHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/** Раздаёт экранам настройки отклика. Выключенная вибрация молчит везде, и в календаре при переносе тоже. */
@Composable
fun FeelProvider(state: FeelState, content: @Composable () -> Unit) {
    val platform = LocalHapticFeedback.current
    val reduced = LocalTilt.current?.reduceMotion() == true
    CompositionLocalProvider(
        LocalMotion provides (state.motion && !reduced),
        LocalHapticFeedback provides if (state.haptics) platform else QuietHaptics,
        content = content,
    )
}

/** Анимация длиной [millis]; выключены — сразу конечное состояние. */
@Composable
fun <T> motionSpec(millis: Int = Motion.SHORT): FiniteAnimationSpec<T> =
    if (LocalMotion.current) tween(millis, easing = FastOutSlowInEasing) else snap()

/**
 * Строка уходит из списка сделанного (шаг 5.42): сперва видно, как встала галочка, потом строка тает, и нижние
 * поднимаются на её место. Анимации выключены — уходит сразу.
 */
@Composable
fun rowLeave(): ExitTransition =
    if (LocalMotion.current) {
        fadeOut(tween(Motion.MEDIUM, delayMillis = Motion.SHORT)) + shrinkVertically(tween(Motion.MEDIUM, delayMillis = Motion.SHORT, easing = FastOutSlowInEasing))
    } else {
        ExitTransition.None
    }

/** Строка вернулась («Отменить»): место раздвигается, и она проявляется. */
@Composable
fun rowEnter(): EnterTransition =
    if (LocalMotion.current) fadeIn(tween(Motion.MEDIUM)) + expandVertically(tween(Motion.MEDIUM, easing = FastOutSlowInEasing)) else EnterTransition.None

/**
 * Сумма «докатывается» до новой, когда изменилась на глазах (отметили тренировку). Первый показ — сразу готовая сумма.
 * По дороге — целые рубли, в конце — точная сумма. [amount] — в копейках.
 */
@Composable
fun rollingAmount(amount: Long): Long {
    val motion = LocalMotion.current
    val progress = remember { Animatable(1f) }
    var from by remember { mutableStateOf(amount) }
    var to by remember { mutableStateOf(amount) }
    LaunchedEffect(amount, motion) {
        if (amount == to && progress.value == 1f) return@LaunchedEffect
        from = between(from, to, progress.value)
        progress.snapTo(0f)
        to = amount
        if (motion) progress.animateTo(1f, tween(Motion.MEDIUM, easing = FastOutSlowInEasing)) else progress.snapTo(1f)
    }
    return between(from, to, progress.value)
}

private fun between(from: Long, to: Long, part: Float): Long =
    if (part >= 1f) to else from + ((to - from) * part.toDouble()).toLong() / KOPECKS * KOPECKS

private const val KOPECKS = 100L

/** Тик выбора: чип, вкладка, раздел, шаг −/+. */
fun HapticFeedback.tick() = performHapticFeedback(HapticFeedbackType.SegmentTick)

/** Переключатель и флажок: включение и выключение отличаются на ощупь. */
fun HapticFeedback.toggle(on: Boolean) =
    performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

/** Действие сделано и сохранено. */
fun HapticFeedback.done() = performHapticFeedback(HapticFeedbackType.Confirm)

/** Кнопка чуть поддаётся под пальцем: масштаб 0,97, пока её держат. */
fun Modifier.pressScale(source: InteractionSource): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED else 1f, motionSpec())
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Появление экрана: при смене [key] содержимое за 200 мс проявляется и подъезжает на [shift]. Уходящий экран не
 * держится: содержимое стоит на своём месте дерева, и прокрутка с набранным текстом не теряются. Первый показ — сразу.
 */
fun Modifier.enterOn(key: Any?, shift: () -> Dp = { 0.dp }): Modifier = composed {
    val motion = LocalMotion.current
    val progress = remember { Animatable(1f) }
    val seen = remember { Seen(key) }
    var from by remember { mutableStateOf(0.dp) }
    LaunchedEffect(key) {
        if (seen.key == key) return@LaunchedEffect
        seen.key = key
        if (!motion) return@LaunchedEffect
        from = shift()
        progress.snapTo(0f)
        progress.animateTo(1f, tween(Motion.MEDIUM, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        val p = progress.value
        alpha = START_ALPHA + (1f - START_ALPHA) * p
        translationX = from.toPx() * (1f - p)
    }
}

private class Seen(var key: Any?)

/** Появление окна: 0 → 1 за 200 мс, дальше стоит. */
@Composable
internal fun rememberAppear(): () -> Float {
    val motion = LocalMotion.current
    val progress = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(Motion.MEDIUM, easing = FastOutSlowInEasing)) }
    return { progress.value }
}

/**
 * Подложка выбранного сегмента: «Сияние», которое переезжает к новому выбору. Лежит под рядом из [count] равных
 * вариантов; [index] меньше нуля — ничего не выбрано, подложки нет.
 */
@Composable
internal fun BoxScope.SlidingHighlight(index: Int, count: Int, shape: Shape) {
    if (index < 0 || count == 0) return
    val position = animateFloatAsState(index.toFloat(), motionSpec(Motion.MEDIUM))
    Box(
        Modifier
            .matchParentSize()
            .layout { measurable, constraints ->
                val width = constraints.maxWidth / count
                val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.placeRelative((position.value * constraints.maxWidth / count).roundToInt(), 0)
                }
            }
            .raised(shape, PersonalkaTheme.colors, elevation = 4)
            .background(AuroraBrush),
    )
}

private const val PRESSED = 0.97f
private const val START_ALPHA = 0.35f
