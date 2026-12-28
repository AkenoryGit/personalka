package com.akenory.personalka.ui.settings

import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.db.entity.LocationEntity
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.domain.format.MoneyFormat
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.money.RateCell
import com.akenory.personalka.domain.money.RateRow
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.RateTable
import com.akenory.personalka.domain.money.RateTableType
import com.akenory.personalka.domain.money.SavedRate
import com.akenory.personalka.ui.components.ListCard
import com.akenory.personalka.ui.components.PrimaryButton
import com.akenory.personalka.ui.components.tick
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.theme.raised
import androidx.compose.ui.platform.LocalHapticFeedback

internal const val GRID_BAR_TAG = "rates-bar"
internal const val GRID_NEXT_TAG = "rates-next"
internal const val GRID_LIKE_TAG = "rates-like"
internal const val GRID_HIDE_TAG = "rates-hide-keyboard"

/** Клетка таблицы ставок: вид, место (`null` — любое) и доплата за блок. */
internal fun rateCellTag(type: String, place: String?, spt: Boolean = false) = "cell-$type-${place ?: "any"}${if (spt) "-block" else ""}"

/** Ширина колонки с видом: на сложенном Fold рядом помещаются три места. */
private val LABEL = 124.dp

/** Уже клетка не бывает: мест больше — суммы листаются вбок, вид остаётся на месте. */
private val CELL = 72.dp
private const val SMALLEST = 0.75f

/** Столько после касания клетка остаётся выделенной целиком; следующее касание уже ставит курсор. */
private const val SELECT_MILLIS = 300L

/** Всё, что нужно таблице: строки, столбцы и подписи. */
internal class RateGridModel(types: List<TrainingTypeEntity>, places: List<LocationEntity>, val saved: List<SavedRate>) {
    val types: List<RateTableType> = types.map { it.table() }
    val columns: List<String?> = RateTable.columns(places.map { it.id }, this.types, saved)
    val rows: List<RateRow> = RateTable.rows(this.types, columns)
    private val placeNames = places.associate { it.id to it.shortName }
    fun place(id: String?): String = id?.let { placeNames[it] } ?: RateFormat.ANY_PLACE

    /** «Мини-группа, ДБ»; у дежурства — без места. */
    fun name(cell: RateCell): String {
        val row = rows.firstOrNull { cell in it.cells } ?: return ""
        return RateFormat.cellName(row.type.name, row.spt, place(cell.placeId).takeIf { !row.wide })
    }

    fun tag(row: RateRow, cell: RateCell): String = rateCellTag(row.type.name, cell.placeId?.let { placeNames[it] }, cell.spt)
}

internal fun TrainingTypeEntity.table() = RateTableType(id, name, kind, payUnit, tierDependent)

/** Введённое в таблицу и клетка, в которой стоит курсор. Переживает поворот и складывание. */
@Stable
internal class RateGridState(initial: Map<RateCell, String> = emptyMap()) {
    val drafts = mutableStateMapOf<RateCell, String>().apply { putAll(initial) }
    var focused by mutableStateOf<RateCell?>(null)
    private val requesters = mutableMapOf<RateCell, FocusRequester>()
    fun requester(cell: RateCell): FocusRequester = requesters.getOrPut(cell) { FocusRequester() }

    companion object {
        val Saver = listSaver<RateGridState, String>(
            save = { state -> state.drafts.flatMap { (c, text) -> listOf(c.typeId, c.placeId.orEmpty(), if (c.spt) "1" else "", text) } },
            restore = { list -> RateGridState(list.chunked(4).associate { (type, place, spt, text) -> RateCell(type, place.ifEmpty { null }, spt.isNotEmpty()) to text }) },
        )
    }
}

@Composable
internal fun rememberRateGridState(): RateGridState = rememberSaveable(saver = RateGridState.Saver) { RateGridState() }

/** Каркас таблицы: слева вид и за что ставка, справа клетки по местам; одна прокрутка вбок на все строки. */
@Composable
private fun GridFrame(model: RateGridModel, modifier: Modifier, cell: @Composable (RateRow, RateCell, Modifier) -> Unit) {
    val colors = PersonalkaTheme.colors
    val scroll: ScrollState = rememberScrollState()
    ListCard(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = Dimens.space3, end = Dimens.space2, top = Dimens.space1, bottom = Dimens.space1)) {
            val cellWidth: Dp = maxOf(CELL, (maxWidth - LABEL) / maxOf(model.columns.size, 1))
            Column {
                Row(Modifier.heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(RateFormat.KIND_COLUMN, Modifier.width(LABEL), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    Row(Modifier.weight(1f).horizontalScroll(scroll)) {
                        model.columns.forEach { place ->
                            Text(
                                model.place(place), Modifier.width(cellWidth).padding(horizontal = 2.dp), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                model.rows.forEach { row ->
                    HorizontalDivider(thickness = 1.dp, color = colors.divider)
                    Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.width(LABEL).padding(top = 4.dp, bottom = 4.dp, end = Dimens.space2)) {
                            RowName(RateFormat.rowName(row.type.name, row.spt))
                            Text(RateFormat.per(row.type.unit, row.spt), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                        Row(Modifier.weight(1f).horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
                            row.cells.forEach { c ->
                                val width = if (row.wide) cellWidth * maxOf(model.columns.size, 1) else cellWidth
                                Box(Modifier.width(width).padding(3.dp), contentAlignment = Alignment.Center) { cell(row, c, Modifier.fillMaxWidth()) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Название строки. Длинное слово («Гидрореабилитация») чуть мельче, а не рвётся посередине. */
@Composable
private fun RowName(name: String) {
    val style = MaterialTheme.typography.titleSmall
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fit = remember(name, style, density) {
        val word = name.split(' ').maxOf { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width }
        val room = with(density) { (LABEL - Dimens.space2).toPx() - 1f }
        if (word <= room) 1f else maxOf(room / word, SMALLEST)
    }
    Text(name, style = style.copy(fontSize = style.fontSize * fit), color = PersonalkaTheme.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** Таблица «посмотреть»: суммы, прочерки и розовые «нет ставки»; нажатие на клетку открывает её правку. */
@Composable
internal fun RateGridView(model: RateGridModel, value: (RateCell) -> Long?, missing: Set<RateCell>, onCell: (RateCell) -> Unit, modifier: Modifier = Modifier) {
    val colors = PersonalkaTheme.colors
    GridFrame(model, modifier) { row, cell, size ->
        val amount = value(cell)
        val lost = amount == null && cell in missing
        val text = amount?.let(MoneyFormat::amount) ?: if (lost) RateFormat.NO_RATE_CELL else "—"
        Box(
            size
                .heightIn(min = Dimens.touch)
                .clip(MaterialTheme.shapes.small)
                .then(if (lost) Modifier.background(colors.errorContainer) else Modifier)
                .clickable(role = Role.Button) { onCell(cell) }
                .semantics { contentDescription = "${model.name(cell)}: $text" }
                .testTag(model.tag(row, cell)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                textAlign = TextAlign.Center,
                style = if (lost) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                color = when {
                    lost -> colors.onErrorContainer
                    amount == null -> colors.textMuted
                    else -> colors.text
                },
            )
        }
    }
}

/**
 * Таблица «вписать»: каждая клетка — поле суммы. Пустая — пунктиром, изменённая — зелёная, в новых условиях над новой
 * суммой зачёркнута прежняя ([old]).
 */
@Composable
internal fun RateGridEdit(
    model: RateGridModel,
    state: RateGridState,
    value: (RateCell) -> Long?,
    problems: Set<RateCell>,
    modifier: Modifier = Modifier,
    old: (RateCell) -> Long? = { null },
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val order = model.rows.flatMap { it.cells }
    GridFrame(model, modifier) { row, cell, size ->
        val saved = RateRules.moneyText(value(cell))
        val text = state.drafts[cell] ?: saved
        val before = old(cell)
        val now = RateRules.money(text)
        GridField(
            text = text,
            onText = { if (it == saved) state.drafts.remove(cell) else state.drafts[cell] = it },
            changed = if (before != null) now != null && now != before else cell in state.drafts,
            old = before?.takeIf { now != null && now != it },
            error = cell in problems,
            name = model.name(cell),
            tag = model.tag(row, cell),
            requester = state.requester(cell),
            last = order.lastOrNull() == cell,
            onFocus = { on -> if (on) state.focused = cell else if (state.focused == cell) state.focused = null },
            onNext = { next(model, state, cell) { focus.clearFocus(); keyboard?.hide() } },
            modifier = size,
        )
    }
}

/** Курсор — в следующую клетку: слева направо, строка за строкой; после последней клавиатура уходит. */
private fun next(model: RateGridModel, state: RateGridState, cell: RateCell, onEnd: () -> Unit) {
    val order = model.rows.flatMap { it.cells }
    val to = order.getOrNull(order.indexOf(cell) + 1)
    if (to == null) onEnd() else state.requester(to).requestFocus()
}

@Composable
private fun GridField(
    text: String,
    onText: (String) -> Unit,
    changed: Boolean,
    old: Long?,
    error: Boolean,
    name: String,
    tag: String,
    requester: FocusRequester,
    last: Boolean,
    onFocus: (Boolean) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier,
) {
    val colors = PersonalkaTheme.colors
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    var focused by remember { mutableStateOf(false) }
    if (field.text != text) field = TextFieldValue(text, TextRange(text.length))
    // Клетка выделяется целиком: новая сумма вписывается поверх старой. Касание само ставит курсор — первое пропускаем.
    var entering by remember { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (focused) {
            field = field.copy(selection = TextRange(0, field.text.length))
            delay(SELECT_MILLIS)
        }
        entering = false
    }
    val shape = MaterialTheme.shapes.small
    val empty = text.isEmpty() && !focused
    val outline = colors.outline
    BasicTextField(
        value = field,
        onValueChange = {
            val changedText = it.text != field.text
            field = if (entering && !changedText) it.copy(selection = TextRange(0, it.text.length)) else it
            if (changedText) onText(it.text)
        },
        modifier = modifier
            .focusRequester(requester)
            .onFocusChanged {
                if (it.isFocused != focused) {
                    focused = it.isFocused
                    entering = it.isFocused
                    onFocus(it.isFocused)
                }
            }
            .semantics {
                contentDescription = name
                if (error) this.error(name)
            }
            .testTag(tag),
        singleLine = true,
        textStyle = MaterialTheme.typography.titleSmall.copy(color = if (changed && !error) colors.onDoneContainer else colors.text, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = if (last) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onNext() }, onDone = { onNext() }),
        decorationBox = { inner ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.touch)
                    .then(
                        when {
                            empty && !error -> Modifier.drawBehind {
                                val w = 1.5.dp.toPx()
                                drawRoundRect(
                                    outline, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(8.dp.toPx()),
                                    Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                                )
                            }
                            changed && !error -> Modifier.clip(shape).background(colors.doneContainer)
                            else -> Modifier.insetLevel(shape, colors)
                        },
                    )
                    .then(if (error || focused) Modifier.border(2.dp, if (error) colors.error else colors.primary, shape) else Modifier)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (old != null) {
                    Text(
                        MoneyFormat.amount(old), style = MaterialTheme.typography.labelSmall, color = if (changed) colors.onDoneContainer else colors.textMuted,
                        textDecoration = TextDecoration.LineThrough, maxLines = 1,
                    )
                }
                inner()
            }
        },
    )
}

/**
 * Полоска над клавиатурой: в какой клетке курсор, «Как в ББ: 530», «Дальше» и «убрать клавиатуру». Одна строка: на
 * сложенном Fold 8 над клавиатурой остаётся около половины экрана, и она нужна таблице.
 */
@Composable
internal fun RateGridBar(model: RateGridModel, state: RateGridState, value: (RateCell) -> Long?) {
    val cell = state.focused ?: return
    val row = model.rows.firstOrNull { cell in it.cells } ?: return
    val colors = PersonalkaTheme.colors
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    val current: (RateCell) -> Long? = { c -> state.drafts[c]?.let(RateRules::money) ?: value(c).takeIf { c !in state.drafts } }
    val sample = RateTable.sample(row, cell, current)
    val last = model.rows.last().cells.last() == cell
    val hide = { focus.clearFocus(); keyboard?.hide(); Unit }
    Row(
        Modifier
            .fillMaxWidth()
            // Кнопки полоски не забирают курсор из клетки: иначе полоска исчезла бы под пальцем.
            .focusProperties { canFocus = false }
            .background(colors.surfaceAlt)
            .padding(start = Dimens.space4, end = Dimens.space1, top = 4.dp, bottom = 4.dp)
            .testTag(GRID_BAR_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
    ) {
        Column(Modifier.weight(1f)) {
            Text(model.name(cell), style = MaterialTheme.typography.titleSmall, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (sample != null) {
            val (from, amount) = sample
            Box(
                Modifier
                    .heightIn(min = Dimens.touch)
                    .raised(MaterialTheme.shapes.medium, colors, elevation = 4)
                    .background(colors.surface)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        state.drafts[cell] = RateRules.moneyText(amount)
                        next(model, state, cell, hide)
                    }
                    .padding(horizontal = Dimens.space3)
                    .testTag(GRID_LIKE_TAG),
                contentAlignment = Alignment.Center,
            ) { Text(RateFormat.likeCell(model.place(from.placeId), amount), style = MaterialTheme.typography.labelLarge, color = colors.text, maxLines = 1) }
        }
        PrimaryButton(if (last) RateFormat.DONE else RateFormat.NEXT, { next(model, state, cell, hide) }, Modifier.testTag(GRID_NEXT_TAG))
        IconButton(onClick = hide, modifier = Modifier.size(Dimens.touch).testTag(GRID_HIDE_TAG)) {
            Icon(PIcons.KeyboardHide, RateFormat.HIDE_KEYBOARD, tint = colors.text)
        }
    }
}
