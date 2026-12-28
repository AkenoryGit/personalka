package com.akenory.personalka.ui.components

import androidx.compose.ui.unit.offset
import androidx.compose.ui.layout.layout
import com.akenory.personalka.ui.theme.AuroraSolid
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.Motion
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.Shade
import com.akenory.personalka.ui.theme.AuroraBrush
import com.akenory.personalka.ui.theme.OnAurora
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.theme.raised

// Элементы форм дизайн-системы 0.2 (Button, Chip, TextField, Toggles): первыми их собрали первый запуск
// и конструктор типа (шаг 1.6), дальше ими пользуются все формы.

/**
 * Главная кнопка экрана (стиль «Сияние», шаг 5.13а): перелив «Сияние», белый текст, уровень «сверху»,
 * высота 48, скругление 14. Одна на экран. Недоступная — ровная `surfaceAlt` с `textMuted` (4,6 : 1). [icon] — слева от
 * текста, только когда он помогает узнать действие: «Скопировать список» (шаг 5.42).
 */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val colors = PersonalkaTheme.colors
    val shape = MaterialTheme.shapes.medium
    val press = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = Dimens.button)
            .pressScale(press)
            .then(if (enabled) Modifier.raised(shape, colors).background(AuroraBrush) else Modifier.clip(shape).background(colors.surfaceAlt))
            .clickable(press, LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.space6, vertical = Dimens.space2),
        contentAlignment = Alignment.Center,
    ) {
        val content = if (enabled) OnAurora else colors.textMuted
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space2)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, autoSize = MaterialTheme.typography.labelLarge.fit(), color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Вторая кнопка (шаг 5.14): выпуклая светлая плашка на уровне «сверху», значок слева — «+ Место», «+ Новый тип».
 * Подпись — в одну строку, длинная обрезается многоточием, а не переносится.
 */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) =
    RaisedButton(text, onClick, modifier, icon)

/** Кнопка для редкого действия рядом с главной: «Убрать в архив», «+ Серия». С шага 5.14 — та же выпуклая, что и вторая. */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) =
    RaisedButton(text, onClick, modifier, icon)

@Composable
private fun RaisedButton(text: String, onClick: () -> Unit, modifier: Modifier, icon: ImageVector?) {
    val colors = PersonalkaTheme.colors
    val shape = MaterialTheme.shapes.medium
    val press = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = Dimens.button)
            .pressScale(press)
            .raised(shape, colors, elevation = 4)
            .background(colors.nav)
            .clickable(press, LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Dimens.space2))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, autoSize = MaterialTheme.typography.labelLarge.fit(), color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Низ формы: тонкая линия и главная кнопка во всю ширину. */
@Composable
fun BottomAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, hint: String? = null) {
    val colors = PersonalkaTheme.colors
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
        if (hint != null) {
            Text(
                text = hint,
                modifier = Modifier.padding(start = Dimens.space4, end = Dimens.space4, top = Dimens.space3),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
        }
        PrimaryButton(
            text = text,
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().padding(Dimens.space4),
        )
    }
}

/** Подпись внутри шага формы ([FormStep], шаг 5.18): «Место», «Длительность, мин» — ближе к своим чипам. */
@Composable
fun StepLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(top = Dimens.space3, bottom = Dimens.space1),
        style = MaterialTheme.typography.labelMedium,
        color = PersonalkaTheme.colors.textMuted,
    )
}

/**
 * Чип места (шаг 5.18): всегда переливом цветов места на уровне «сверху», как блок в календаре; выбранный — с галочкой
 * и рамкой цвета текста. [ends] — концы перелива, [ink] — текст, читаемый на обоих.
 */
@Composable
fun PlaceChip(text: String, selected: Boolean, ends: Pair<Color, Color>, ink: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PersonalkaTheme.colors
    val shape = MaterialTheme.shapes.small
    val haptic = LocalHapticFeedback.current
    Box(modifier.heightIn(min = Dimens.touch), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .height(Dimens.chip)
                .then(if (selected) Modifier.border(2.dp, colors.text, shape).padding(3.dp) else Modifier)
                .raised(shape, colors, elevation = 3)
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(ends.first, ends.second)))
                .selectable(selected = selected, role = Role.RadioButton) {
                    haptic.tick()
                    onClick()
                }
                .padding(horizontal = Dimens.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected) Icon(PIcons.Check, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = ink)
        }
    }
}

/** Подпись раздела формы: «Места», «Как работает», «Цвет». */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(top = Dimens.space5, bottom = Dimens.space2),
        style = MaterialTheme.typography.labelMedium,
        color = PersonalkaTheme.colors.textMuted,
    )
}

/**
 * Поле ввода с подписью над ним (TextField): высота 56, вдавленное (уровень −1, шаг 5.13а), в фокусе — рамка 2 dp primary.
 * Ошибка — рамка и строка под полем цветом error. [placeholder] — серым внутри пустого поля: «Необязательно».
 * Многострочное ([singleLine] = `false`) растёт вниз по тексту — план тренировки. Пароль — с [visualTransformation] точками.
 */
@Composable
fun Field(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    tag: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = PersonalkaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val border = when {
        error != null -> colors.error
        focused -> colors.primary
        else -> Color.Transparent
    }
    val held = rememberHeldText(value, onValueChange)
    Column(modifier) {
        Text(
            text = label,
            modifier = Modifier.padding(bottom = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
        )
        BasicTextField(
            value = held.shown,
            onValueChange = held.onChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.field)
                .semantics {
                    contentDescription = label
                    if (error != null) this.error(error)
                }
                .then(if (tag != null) Modifier.testTag(tag) else Modifier),
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.field)
                        // Шаг 5.13а: поле — вдавленное; рамка только в фокусе и при ошибке.
                        .insetLevel(MaterialTheme.shapes.medium, colors)
                        .border(2.dp, border, MaterialTheme.shapes.medium)
                        .padding(
                            start = Dimens.space4,
                            end = if (trailing != null) 0.dp else Dimens.space4,
                            top = if (singleLine) 0.dp else Dimens.space4,
                            bottom = if (singleLine) 0.dp else Dimens.space4,
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Значок справа (микрофон дневника, 5.7) — у верхнего края: текст под ним переносится, а не заходит.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (placeholder != null && held.shown.text.isEmpty()) {
                                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
                            }
                            inner()
                        }
                        // Кнопка 48 dp в многострочном поле — вровень с первой строкой, высоту поля не меняет.
                        if (trailing != null) Box(if (singleLine) Modifier else Modifier.offset(y = (-12).dp)) { trailing() }
                    }
                }
            },
        )
        // Пустая ошибка — только рамка: текст ошибки стоит один под строкой полей.
        val below = error?.takeIf { it.isNotEmpty() } ?: hint.takeIf { error == null }
        if (below != null) {
            Text(
                text = below,
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) colors.error else colors.textMuted,
            )
        }
    }
}

/**
 * Чип (Chip): высота 36, зона нажатия 48. Выбранный — «Сияние» с белой галочкой (шаг 5.13а), невыбранный — surface-alt;
 * у типа до выбора — точка его цвета. Узкие чипы в ряд (дни недели) — без галочки и во всю свою ширину ([fill]).
 */
@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dot: Shade? = null,
    icon: ImageVector? = null,
    toggle: Boolean = false,
    fill: Boolean = false,
) {
    val colors = PersonalkaTheme.colors
    val shape = MaterialTheme.shapes.small
    val haptic = LocalHapticFeedback.current
    val pick = {
        haptic.tick()
        onClick()
    }
    val select = if (toggle) {
        Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = { pick() })
    } else {
        Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = pick)
    }
    Box(modifier.heightIn(min = Dimens.touch), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .then(if (fill) Modifier.fillMaxWidth() else Modifier)
                .height(Dimens.chip)
                .clip(shape)
                .then(if (selected) Modifier.background(AuroraBrush) else Modifier.insetLevel(shape, colors))
                .then(select)
                .padding(horizontal = if (fill) 0.dp else Dimens.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (fill) Arrangement.Center else Arrangement.spacedBy(6.dp),
        ) {
            val content = if (selected) OnAurora else colors.text
            when {
                fill -> Unit
                selected -> Icon(PIcons.Check, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                icon != null -> Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                dot != null -> ShadeDot(dot)
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = content)
        }
    }
}

/**
 * Точка оттенка: фон блока с кольцом 1,5 dp цвета полосы — светлый оттенок виден и на светлом фоне, потому что
 * кольцо не ниже 3 : 1 (ТЗ 10.4).
 */
@Composable
fun ShadeDot(shade: Shade, modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Box(modifier.size(size).clip(CircleShape).background(shade.fill).border(1.5.dp, shade.ring, CircleShape))
}

/** Флажок (Toggles): 20 dp, скругление 4; отмечен — primary с галочкой, пустой — рамка 2 dp outline. */
@Composable
fun CheckBox(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = PersonalkaTheme.colors
    val shape = RoundedCornerShape(4.dp)
    // Галочка вырастает из центра за 150 мс (шаг 5.51), пустая рамка под ней стоит на месте.
    val fill by animateFloatAsState(if (checked) 1f else 0f, motionSpec())
    Box(modifier.size(20.dp).border(2.dp, if (fill < 1f) colors.outline else Color.Transparent, shape), contentAlignment = Alignment.Center) {
        if (fill > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = fill
                        scaleY = fill
                        alpha = fill
                    }
                    .background(AuroraSolid, shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(PIcons.Check, contentDescription = null, tint = OnAurora, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Строка с флажком: нажимается вся строка, высота 56, подпись и пояснение под ней. */
@Composable
fun CheckRow(title: String, checked: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .rowTouch()
            .toggleable(value = checked, role = Role.Checkbox) {
                haptic.toggle(it)
                onToggle(it)
            }
            .padding(horizontal = Dimens.space2, vertical = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckBox(checked, Modifier.padding(start = 2.dp))
        Spacer(Modifier.width(Dimens.space5))
        RowText(title, subtitle, Modifier.weight(1f))
    }
}

/** Один вариант из нескольких (шаг 5.51): кружок вместо флажка — видно, что выбрать можно только один. */
@Composable
fun OptionRow(title: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .rowTouch()
            .selectable(selected = selected, role = Role.RadioButton) {
                if (!selected) haptic.tick()
                onSelect()
            }
            .padding(horizontal = Dimens.space2, vertical = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioMark(selected, Modifier.padding(start = 2.dp))
        Spacer(Modifier.width(Dimens.space5))
        RowText(title, subtitle, Modifier.weight(1f))
    }
}

/** Кружок выбора: 20 dp, у выбранного внутри вырастает точка. */
@Composable
private fun RadioMark(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = PersonalkaTheme.colors
    val fill by animateFloatAsState(if (selected) 1f else 0f, motionSpec())
    Box(modifier.size(20.dp).border(2.dp, if (selected) AuroraSolid else colors.outline, CircleShape), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(10.dp)
                .graphicsLayer {
                    scaleX = fill
                    scaleY = fill
                    alpha = fill
                }
                .background(AuroraSolid, CircleShape),
        )
    }
}

/** Подсветка нажатия шире текста на 8 dp с каждой стороны и со скруглением: строка остаётся на своём месте. */
private fun Modifier.rowTouch(): Modifier = layout { measurable, constraints ->
    val extra = Dimens.space2.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = extra * 2))
    layout(placeable.width - extra * 2, placeable.height) { placeable.place(-extra, 0) }
}.clip(RoundedCornerShape(12.dp))

/** Строка с переключателем (Toggles): настройка в форме, 52 × 32, нажимается вся строка. */
@Composable
fun SwitchRow(title: String, checked: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    val colors = PersonalkaTheme.colors
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .rowTouch()
            .toggleable(value = checked, role = Role.Switch) {
                haptic.toggle(it)
                onToggle(it)
            }
            .padding(horizontal = Dimens.space2, vertical = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(title, subtitle, Modifier.weight(1f))
        Spacer(Modifier.width(Dimens.space4))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                // Шаг 5.16: включённый — «Сиянием» с белым кружком.
                checkedThumbColor = OnAurora,
                checkedTrackColor = AuroraSolid,
                checkedBorderColor = AuroraSolid,
                uncheckedThumbColor = colors.outline,
                uncheckedTrackColor = colors.surfaceAlt,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

@Composable
private fun RowText(title: String, subtitle: String?, modifier: Modifier) {
    val colors = PersonalkaTheme.colors
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.text)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}

/** Выбор одного из трёх-четырёх вариантов в ряд: «За тренировку · За клиента · За час». */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val colors = PersonalkaTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.touch)
            .insetLevel(MaterialTheme.shapes.medium, colors)
            .padding(4.dp),
    ) {
        SlidingHighlight(options.indexOf(selected), options.size, shape)
        Row(Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val isSelected = option == selected
                val ink by animateColorAsState(if (isSelected) OnAurora else colors.text, motionSpec(Motion.MEDIUM))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(shape)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            if (!isSelected) haptic.tick()
                            onSelect(option)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = label(option), style = MaterialTheme.typography.labelMedium, color = ink)
                }
            }
        }
    }
}

/** Пояснение во вдавленной плашке (шаг 5.14) со значком «i»: что будет и где это поправить. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier) {
    val colors = PersonalkaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .insetLevel(MaterialTheme.shapes.medium, colors)
            .padding(Dimens.space3),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
    ) {
        Icon(PIcons.Info, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.text)
    }
}

/**
 * Карточка-список (шаг 5.14): строки разделены тонкой линией; сама карточка — на уровне «сверху», скругление 16,
 * как пункты «Ещё», — так все подменю настроек в одном стиле.
 */
@Composable
fun ListCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = PersonalkaTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .raised(MaterialTheme.shapes.large, colors, elevation = 4)
            .background(colors.surface),
    ) { content() }
}

/** Тонкая линия между строками карточки, с отступом слева. */
@Composable
fun RowDivider(start: androidx.compose.ui.unit.Dp = Dimens.space4) {
    HorizontalDivider(Modifier.padding(start = start), thickness = 1.dp, color = PersonalkaTheme.colors.divider)
}

/** Строка, которая открывает экран: подпись, пояснение и стрелка справа. */
@Composable
fun NavRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, leading: (@Composable () -> Unit)? = null) {
    val colors = PersonalkaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(Dimens.space4))
        }
        RowText(title, subtitle, Modifier.weight(1f))
        Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted)
    }
}
