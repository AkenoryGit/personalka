package com.akenory.personalka.ui.shell

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.akenory.personalka.ui.components.enterOn
import com.akenory.personalka.ui.components.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akenory.personalka.ui.components.MessageHost
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.fit
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.AuroraBrush
import com.akenory.personalka.ui.theme.OnAurora
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.raised
import com.akenory.personalka.ui.theme.screenBackground
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role

/**
 * Широкий ли экран: разложенный Fold или планшет, от 600 dp (ТЗ 5.1). Экраны читают его, чтобы показать
 * две колонки — список слева, подробности справа.
 *
 * Правило для экранов: состояние, которое должно пережить сложение и разложение (прокрутка, выбранная строка),
 * поднимается выше ветки «широкий / узкий» — `rememberSaveable` над `if (wide)`, а не внутри веток. Иначе
 * при смене ширины ветка создаётся заново и прокрутка сбрасывается.
 */
val LocalWide = compositionLocalOf { false }

/** Место, уже оставленное под системную и нижнюю панели при расчёте высоты экрана. */
internal val LocalContentBottomPadding = compositionLocalOf { 0.dp }

const val FAB_TAG = "fab"

/**
 * Оболочка приложения (ТЗ 5.1): на узком экране — нижняя панель из пяти разделов, на широком — боковая
 * слева; кнопка «+» на «Главной» и в «Календаре»; сообщение с «Отменить» над панелью (5.20).
 *
 * Открытый экран не теряется при сложении и разложении Fold: раздел и стопка экранов лежат в [ShellState],
 * а содержимое раздела всегда стоит на одном и том же месте дерева — меняется только отступ под панель,
 * поэтому Compose не пересоздаёт экран и его прокрутку. Окно при этом не пересоздаётся (`configChanges`
 * в манифесте), а на случай пересоздания (смена темы, выгрузка из памяти) всё сохранено через `rememberSaveable`.
 */
@Composable
fun AppShell(
    shell: ShellState,
    messages: MessageState,
    todoCount: Int,
    onNewTraining: () -> Unit,
    immersive: Boolean = false,
    // Открыта карточка тренировки (шаг 1.14): «+» не ложится на её кнопки.
    hideFab: Boolean = false,
    content: @Composable (Section) -> Unit,
) {
    val colors = PersonalkaTheme.colors
    val holder = rememberSaveableStateHolder()
    val direction = LocalLayoutDirection.current
    // Системные панели и вырез камеры; клавиатура сюда не входит — нижняя панель под ней не поднимается.
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val safeStart = safe.calculateStartPadding(direction)
    val safeEnd = safe.calculateEndPadding(direction)
    val safeTop = safe.calculateTopPadding()
    val safeBottom = safe.calculateBottomPadding()

    BoxWithConstraints(Modifier.fillMaxSize().screenBackground(colors)) {
        val wide = maxWidth >= WideFrom
        // Форма во весь экран (конструктор типа) на сложенном прячет нижнюю панель; на разложенном боковая остаётся.
        val showBottomNav = !wide && !immersive
        val contentPadding = if (wide) {
            PaddingValues(start = safeStart + RailWidth, top = safeTop, end = safeEnd, bottom = safeBottom)
        } else {
            PaddingValues(start = safeStart, top = safeTop, end = safeEnd, bottom = safeBottom + if (showBottomNav) NavBarHeight else 0.dp)
        }

        // Содержимое — всегда первым и на одном месте: при смене ширины меняется только отступ.
        Box(Modifier.fillMaxSize().padding(contentPadding)) {
            CompositionLocalProvider(
                LocalWide provides wide,
                LocalContentBottomPadding provides contentPadding.calculateBottomPadding(),
            ) {
                // Шаг 5.51: раздел проявляется на месте, экран поверх — подъезжает справа, «Назад» — слева.
                val depth = shell.stack().size
                val before = remember { Depth(shell.section, depth) }
                val shift = {
                    val from = if (before.section != shell.section) 0.dp else if (depth >= before.size) ENTER_SHIFT else -ENTER_SHIFT
                    before.section = shell.section
                    before.size = depth
                    from
                }
                Box(Modifier.fillMaxSize().enterOn(shell.section to if (wide) null else shell.stack().lastOrNull(), shift)) {
                    holder.SaveableStateProvider(shell.section.name) {
                        content(shell.section)
                    }
                }
            }
        }

        if (wide) {
            NavRail(
                selected = shell.section,
                todoCount = todoCount,
                insets = PaddingValues(start = safeStart, top = safeTop, bottom = safeBottom),
                onSelect = shell::select,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        } else if (showBottomNav) {
            BottomNav(
                selected = shell.section,
                todoCount = todoCount,
                insets = PaddingValues(start = safeStart, end = safeEnd, bottom = safeBottom),
                onSelect = shell::select,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // «+» и сообщение внизу справа: «+» в 16 dp над панелью, а когда есть сообщение — в 16 dp над ним.
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).fillMaxWidth().padding(contentPadding),
            horizontalAlignment = Alignment.End,
        ) {
            if (shell.section.hasFab && !hideFab) {
                NewTrainingButton(onClick = onNewTraining, modifier = Modifier.padding(end = 16.dp, bottom = 16.dp))
            }
            MessageHost(messages)
        }
    }
}

private class Depth(var section: Section, var size: Int)

private val ENTER_SHIFT = 24.dp

/**
 * Кнопка «+» — новая тренировка (шаг 5.13а): «Сияние» с белым «+», уровень «сверху», 56 dp, скругление 16.
 * Одна на экран и не меняется: другое действие — это обычная кнопка.
 */
@Composable
private fun NewTrainingButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PersonalkaTheme.colors
    val shape = MaterialTheme.shapes.large
    val press = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(56.dp)
            .pressScale(press)
            .raised(shape, colors, elevation = 10)
            .background(AuroraBrush)
            .clickable(press, LocalIndication.current, role = Role.Button, onClickLabel = "Новая тренировка", onClick = onClick)
            .testTag(FAB_TAG),
        contentAlignment = Alignment.Center,
    ) {
        Icon(PIcons.Add, contentDescription = "Новая тренировка", tint = OnAurora, modifier = Modifier.size(28.dp))
    }
}

/** Ещё заголовок, а не подпись; длиннее — многоточие. */
private const val TITLE_SMALLEST = 0.8f

/**
 * Верхняя панель экрана: заголовок 24 sp слева, длинный — чуть мельче («Резервная копия и выгрузки» на iPhone);
 * у открытого поверх экрана — «Назад», у формы — «Закрыть» (✕).
 * Действия справа (индикатор синхронизации, «…») добавят экраны, которым они нужны.
 */
@Composable
fun TopBar(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, close: Boolean = false, action: (@Composable () -> Unit)? = null) {
    val colors = PersonalkaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = if (onBack != null) 4.dp else 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = if (close) PIcons.Close else PIcons.ArrowBack,
                    contentDescription = if (close) "Закрыть" else "Назад",
                    tint = colors.text,
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        val style = MaterialTheme.typography.headlineSmall
        Text(
            text = title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = style,
            autoSize = style.fit(TITLE_SMALLEST),
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (action != null) action()
    }
}
