package com.akenory.personalka.ui.settings

import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.akenory.personalka.data.db.entity.LocationEntity
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.data.money.RatesRepository
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.account.Feature
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.money.MoveProblem
import com.akenory.personalka.domain.money.PayChanges
import com.akenory.personalka.domain.money.RateCell
import com.akenory.personalka.domain.money.RateEdit
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.RateTable
import com.akenory.personalka.ui.components.BottomAction
import com.akenory.personalka.ui.components.ListCard
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.NavRow
import com.akenory.personalka.ui.components.OutlineButton
import com.akenory.personalka.ui.components.Panel
import com.akenory.personalka.ui.components.PanelActions
import com.akenory.personalka.ui.components.PrimaryButton
import com.akenory.personalka.ui.components.RowDivider
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.shell.LocalContentBottomPadding
import com.akenory.personalka.ui.shell.ShellState
import com.akenory.personalka.ui.shell.TopBar
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.training.DatePickerPanel
import com.akenory.personalka.ui.training.ErrorText
import com.akenory.personalka.ui.training.PickBox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.yearMonth

internal const val MISSING_TAG = "pay-missing"
internal const val EDIT_TABLE_TAG = "pay-edit-table"
internal const val TABLE_DONE_TAG = "pay-table-done"
internal const val CHANGE_SAVE_TAG = "pay-change-save"
internal const val OTHER_BONUS_TAG = "pay-other-bonus"

/** Не больше строк «Что изменится»: дальше — «и ещё N». */
private const val LINES = 6

/**
 * «Ещё → Оплата» (ТЗ 5.16, 3.3; шаг 5.51): сверху — тренировки месяца без ставки, таблица «вид × место», бонус за
 * количество ПТ, «Выплаты» и «Условия по датам». Таблица показывает то, что действует сегодня; нажатие на клетку
 * открывает правку сразу в этой клетке.
 */
@Composable
internal fun RatesScreen(
    settings: SettingsRepository,
    open: Set<Feature>,
    places: List<LocationEntity>,
    types: List<TrainingTypeEntity>,
    today: LocalDate,
    shell: ShellState,
    onBack: (() -> Unit)?,
) {
    val rates = settings.rates
    val saved by remember(rates) { rates.rates }.collectAsState(initial = null)
    val tiers by remember(rates) { rates.tiers }.collectAsState(initial = null)
    val month by remember(settings, today) { settings.months.month(today.yearMonth, today) }.collectAsState(initial = null)
    var picking by rememberSaveable { mutableStateOf(false) }
    val loaded = saved ?: return
    val loadedTiers = tiers ?: return
    val model = remember(types, places, loaded) { RateGridModel(types, places, loaded) }
    val tierDraft = currentTiers(types, loadedTiers, today)
    val changes = PayChanges.list(loaded, loadedTiers)
    val names = types.associate { it.id to it.name }
    val missing = remember(month, model) { month?.let { RateTable.missingCells(it.view.breakdown, model.types) }.orEmpty() }
        .filterKeys { RateTable.value(loaded, it, today) == null && model.name(it).isNotEmpty() }
    val activeDate = changes.map { it.date }.filter { it <= today }.maxOrNull()
    val edit: (RateCell?) -> Unit = { shell.open(SettingsRoute.ratesEdit(it)) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(RateFormat.TITLE, onBack = onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                if (missing.isNotEmpty()) MissingCard(missing.values.sum(), missing.keys.map(model::name)) { edit(missing.keys.first()) }
                SectionLabel(RateFormat.TABLE)
                RateGridView(model, { RateTable.value(loaded, it, today) }, missing.keys, { edit(it) })
                ListCard(Modifier.padding(top = Dimens.space3)) {
                    NavRow(RateFormat.EDIT_TABLE, { edit(null) }, Modifier.testTag(EDIT_TABLE_TAG))
                }

                SectionLabel(RateFormat.BONUS)
                ListCard {
                    NavRow(RateFormat.bonusRow(tierDraft), { shell.open(SettingsRoute.TIERS) }, Modifier.testTag(TIERS_ROW_TAG), RateFormat.bonusRest(tierDraft))
                    RowDivider()
                    NavRow(RateFormat.OTHER_BONUS, { shell.open(SettingsRoute.BONUS_TYPES) }, Modifier.testTag(OTHER_BONUS_TAG), RateFormat.OTHER_BONUS_NOTE)
                }

                PayoutRows(settings, open, today, shell)

                if (changes.isNotEmpty()) {
                    SectionLabel(RateFormat.DATES)
                    ListCard {
                        changes.forEachIndexed { index, change ->
                            if (index > 0) RowDivider()
                            NavRow(
                                title = RateFormat.changeRow(change.date, today),
                                subtitle = if (change.date == activeDate) RateFormat.ACTIVE_NOW else RateFormat.changeParts(change.tiers, change.typeIds.mapNotNull { names[it] }),
                                onClick = { shell.open(SettingsRoute.change(change.date)) },
                                modifier = Modifier.testTag(changeRowTag(change.date)),
                            )
                        }
                    }
                }
                PrimaryButton(RateFormat.NEW_CHANGE, { picking = true }, Modifier.padding(top = Dimens.space5).fillMaxWidth().testTag(NEW_CHANGE_TAG))
                Spacer(Modifier.height(Dimens.space6))
            }
        }
        if (picking) {
            DatePickerPanel(PayChanges.defaultDate(today), { picking = false; shell.open(SettingsRoute.change(it)) }, { picking = false })
        }
    }
}

/** «3 тренировки без ставки» — нажатие ведёт прямо в пустую клетку. */
@Composable
private fun MissingCard(count: Int, where: List<String>, onFill: () -> Unit) {
    val colors = PersonalkaTheme.colors
    Row(
        Modifier
            .padding(top = Dimens.space2)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(colors.errorContainer)
            .clickable(role = Role.Button, onClick = onFill)
            .heightIn(min = Dimens.row)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space3)
            .testTag(MISSING_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space3),
    ) {
        Icon(PIcons.Info, null, tint = colors.onErrorContainer)
        Column(Modifier.weight(1f)) {
            Text(RateFormat.missing(count), style = MaterialTheme.typography.titleSmall, color = colors.onErrorContainer)
            Text(RateFormat.missingWhere(where), style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
        }
        Text(RateFormat.FILL, style = MaterialTheme.typography.labelLarge, color = colors.onErrorContainer)
    }
}

/** Не дать уйти с несохранёнными суммами: «Назад» спрашивает, сохранить ли их. */
@Composable
private fun LeaveGuard(shell: ShellState, dirty: () -> Boolean, onAsk: () -> Unit) {
    DisposableEffect(shell) {
        val guard = { dirty().also { if (it) onAsk() } }
        shell.guard = guard
        onDispose { if (shell.guard === guard) shell.guard = null }
    }
}

@Composable
private fun LeavePanel(shell: ShellState, onSave: () -> Unit, onDismiss: () -> Unit) {
    Panel(RateFormat.LEAVE_TITLE, onDismiss = onDismiss) {
        Text(RateFormat.LEAVE_TEXT, style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.text)
        PanelActions(RateFormat.SAVE, onSave, RateFormat.LEAVE_DROP, { onDismiss(); shell.leave() })
    }
}

/** Клавиатура поджимает экран снизу, а не закрывает его: место под нижнюю панель оболочка уже оставила. */
@Composable
internal fun Modifier.aboveKeyboard(): Modifier =
    windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets(bottom = LocalContentBottomPadding.current)))

/** Подпись клеток правки для «Что изменится». */
private fun lines(model: RateGridModel, edits: List<RateEdit>): List<String> = edits.flatMap { e ->
    listOfNotNull(
        (e.before?.t1 to e.amounts?.t1).takeIf { it.first != it.second }?.let { RateFormat.changeLine(model.name(RateCell(e.typeId, e.placeId)), it.first, it.second) },
        (e.before?.sptBonus to e.amounts?.sptBonus).takeIf { it.first != it.second }
            ?.let { RateFormat.changeLine(model.name(RateCell(e.typeId, e.placeId, spt = true)), it.first, it.second) },
    )
}

@Composable
private fun Lines(list: List<String>) {
    list.take(LINES).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.text) }
    if (list.size > LINES) Text(RateFormat.more(list.size - LINES), style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.textMuted)
}

/**
 * «Ставки» — правка таблицы (шаг 5.51). «Готово» наверху: его не закрывает клавиатура. Заполненные пробелы пишутся
 * сразу; меняются уже действующие суммы — сначала «Что изменится» с месяцами, которые пересчитаются.
 * [start] — клетка, в которую попасть сразу.
 */
@Composable
internal fun RatesEditScreen(
    rates: RatesRepository,
    places: List<LocationEntity>,
    types: List<TrainingTypeEntity>,
    today: LocalDate,
    start: RateCell?,
    shell: ShellState,
    messages: MessageState,
    scope: CoroutineScope,
) {
    val saved by remember(rates) { rates.rates }.collectAsState(initial = null)
    val state = rememberRateGridState()
    var asking by rememberSaveable { mutableStateOf(false) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    var started by rememberSaveable { mutableStateOf(false) }
    LeaveGuard(shell, { state.drafts.isNotEmpty() }) { leaving = true }
    val loaded = saved ?: return
    val model = remember(types, places, loaded) { RateGridModel(types, places, loaded) }
    val value: (RateCell) -> Long? = { RateTable.value(loaded, it, today) }
    val drafts = state.drafts.toMap()
    val problems = RateTable.problems(loaded, drafts, today)
    val edits = if (problems.isEmpty()) RateTable.edits(loaded, model.types, drafts, today) else emptyList()

    LaunchedEffect(Unit) {
        if (!started && start != null && model.rows.any { start in it.cells }) {
            // Таблица собирается при раскладке, на кадр позже экрана: раньше курсор ставить некуда.
            repeat(2) { withFrameNanos { } }
            state.requester(start).requestFocus()
        }
        started = true
    }

    fun save() {
        shell.leave()
        if (edits.isEmpty()) return
        scope.launch { rates.saveEdits(edits) }
        messages.show(RateFormat.SAVED_RATES)
    }
    fun done() {
        when {
            problems.isNotEmpty() -> state.requester(problems.keys.first()).requestFocus()
            edits.any { it.changesMoney } -> asking = true
            else -> save()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().aboveKeyboard()) {
            TopBar(RateFormat.RATES, onBack = { shell.back() }) {
                PrimaryButton(RateFormat.DONE, ::done, Modifier.testTag(TABLE_DONE_TAG))
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                problems.values.firstOrNull()?.let { ErrorText(it) }
                RateGridEdit(model, state, value, problems.keys, Modifier.padding(top = Dimens.space2))
                Hint(RateFormat.TABLE_NOTE)
                Spacer(Modifier.height(Dimens.space6))
            }
            RateGridBar(model, state, value)
        }
        if (asking) {
            Panel(RateFormat.WILL_CHANGE, onDismiss = { asking = false }) {
                Lines(lines(model, edits))
                edits.filter { it.changesMoney }.minOfOrNull { it.from }?.let {
                    Text(RateFormat.recalc(it), style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.textMuted)
                }
                PanelActions(RateFormat.SAVE, { asking = false; save() }, RateFormat.BACK_TO_TABLE, { asking = false })
            }
        }
        if (leaving) LeavePanel(shell, { leaving = false; done() }) { leaving = false }
    }
}

/**
 * Условия оплаты с даты [date] (ТЗ 5.16, шаг 5.50; таблица — 5.51): та же таблица, вписывают только то, что меняется.
 * Дата переносит всё изменение целиком, «Удалить изменение» возвращает прежние условия; у обоих — «Отменить».
 */
@Composable
internal fun PayChangeScreen(
    rates: RatesRepository,
    date: LocalDate,
    places: List<LocationEntity>,
    types: List<TrainingTypeEntity>,
    today: LocalDate,
    shell: ShellState,
    messages: MessageState,
    scope: CoroutineScope,
) {
    val saved by remember(rates) { rates.rates }.collectAsState(initial = null)
    val tiers by remember(rates) { rates.tiers }.collectAsState(initial = null)
    val state = rememberRateGridState()
    var picking by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    LeaveGuard(shell, { state.drafts.isNotEmpty() }) { leaving = true }
    val loaded = saved ?: return
    val loadedTiers = tiers ?: return
    val change = PayChanges.of(date, loaded, loadedTiers)
    val empty = change.typeIds.isEmpty() && !change.tiers
    val placeNames = places.associate { it.id to it.shortName }
    val typeNames = types.associate { it.id to it.name }
    val model = remember(types, places, loaded) { RateGridModel(types, places, loaded) }
    val value: (RateCell) -> Long? = { RateTable.value(loaded, it, date) }
    val old: (RateCell) -> Long? = { RateTable.previous(loaded, it, date) }
    val drafts = state.drafts.toMap()
    val problems = RateTable.problems(loaded, drafts, today, date)
    val edits = if (problems.isEmpty()) RateTable.edits(loaded, model.types, drafts, today, date) else emptyList()
    // Что меняется против прежних условий: и сохранённое раньше, и только что вписанное.
    val changed = model.rows.flatMap { it.cells }.mapNotNull { cell ->
        val before = old(cell)
        val now = state.drafts[cell]?.let { if (it.isBlank()) before else RateRules.money(it) } ?: value(cell)
        if (now == null || now == before || before == null && cell !in state.drafts) null else RateFormat.changeLine(model.name(cell), before, now)
    }

    fun move(to: LocalDate) {
        if (to == date) return
        if (empty) {
            shell.replaceTop(SettingsRoute.change(to))
            return
        }
        when (val problem = PayChanges.moveProblem(date, to, loaded, loadedTiers)) {
            null -> {
                shell.replaceTop(SettingsRoute.change(to))
                scope.launch {
                    val ids = rates.moveChange(date, to) ?: return@launch
                    messages.showUndo(RateFormat.moved(to)) {
                        scope.launch { rates.moveTo(ids, date) }
                        if (shell.top() == SettingsRoute.change(to)) shell.replaceTop(SettingsRoute.change(date))
                    }
                }
            }
            MoveProblem.TiersNotFirst -> messages.show(RateFormat.TIERS_NOT_FIRST)
            MoveProblem.TiersBusy -> messages.show(RateFormat.tiersBusy(to))
            is MoveProblem.Busy -> {
                val what = listOfNotNull(typeNames[problem.typeId], problem.placeId?.let { placeNames[it] }).joinToString(" · ")
                messages.show(RateFormat.busy(to, what))
            }
        }
    }

    /** Записать вписанное; ошибка — курсор в неё и `false`. */
    fun write(): Boolean {
        problems.keys.firstOrNull()?.let { state.requester(it).requestFocus(); return false }
        if (edits.isNotEmpty()) {
            scope.launch { rates.saveEdits(edits) }
            messages.show(RateFormat.changeSaved(date))
        }
        return true
    }

    /** Бонус — на своём экране: вписанные суммы перед уходом сохраняются, чтобы не пропали. */
    fun openAfterSave(route: String) {
        if (write()) {
            state.drafts.clear()
            shell.open(route)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().aboveKeyboard()) {
            TopBar(RateFormat.changeTitle(date), onBack = { shell.back() })
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                SectionLabel(RateFormat.FROM)
                PickBox(
                    text = RateFormat.date(date),
                    icon = PIcons.CalendarMonth,
                    onClick = { picking = true },
                    modifier = Modifier.fillMaxWidth().testTag(CHANGE_FROM_TAG),
                )
                if (PayChanges.started(date, today)) Hint(RateFormat.started(date))

                SectionLabel(RateFormat.TABLE)
                problems.values.firstOrNull()?.let { ErrorText(it) }
                RateGridEdit(model, state, value, problems.keys, old = old)
                Hint(RateFormat.CHANGE_TABLE_NOTE)

                SectionLabel(RateFormat.BONUS)
                ListCard {
                    if (PayChanges.tiersEditable(date)) {
                        val draft = RateRules.tierDraft(loadedTiers, date.yearMonth, defaultPtTypes(types))
                        NavRow(
                            title = RateFormat.bonusRow(draft),
                            subtitle = RateFormat.changeTiers(change.tiers),
                            onClick = { openAfterSave(SettingsRoute.tiersAt(date.yearMonth)) },
                            modifier = Modifier.testTag(CHANGE_TIERS_TAG),
                        )
                        RowDivider()
                    }
                    NavRow(RateFormat.OTHER_BONUS, { openAfterSave(SettingsRoute.bonusTypesAt(date)) }, Modifier.testTag(OTHER_BONUS_TAG), RateFormat.OTHER_BONUS_NOTE)
                }
                if (!PayChanges.tiersEditable(date)) Hint(RateFormat.TIERS_FIRST_ONLY)

                if (changed.isNotEmpty()) {
                    SectionLabel(RateFormat.WILL_CHANGE)
                    ListCard {
                        Column(Modifier.padding(Dimens.space4), verticalArrangement = Arrangement.spacedBy(Dimens.space1)) {
                            Lines(changed)
                            Text(RateFormat.untouchedBefore(date), style = MaterialTheme.typography.bodySmall, color = PersonalkaTheme.colors.textMuted)
                        }
                    }
                }
                if (!empty) {
                    Spacer(Modifier.height(Dimens.space4))
                    OutlineButton(RateFormat.DELETE_CHANGE, { deleting = true }, Modifier.fillMaxWidth().testTag(DELETE_CHANGE_TAG))
                }
                Spacer(Modifier.height(Dimens.space6))
            }
            if (state.focused != null) {
                RateGridBar(model, state, value)
            } else if (state.drafts.isNotEmpty()) {
                BottomAction(RateFormat.SAVE, { if (write()) shell.leave() }, Modifier.testTag(CHANGE_SAVE_TAG))
            }
        }
        if (picking) {
            DatePickerPanel(date, { picking = false; move(it) }, { picking = false })
        }
        if (leaving) LeavePanel(shell, { leaving = false; if (write()) shell.leave() }) { leaving = false }
        if (deleting) {
            val orphans = PayChanges.orphans(date, loaded).map { (typeId, placeId) ->
                listOfNotNull(typeNames[typeId], placeId?.let { placeNames[it] }).joinToString(" · ")
            }
            Panel(RateFormat.deleteTitle(date), onDismiss = { deleting = false }) {
                Text(RateFormat.DELETE_TEXT, style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.text)
                if (orphans.isNotEmpty()) {
                    Text(RateFormat.orphans(orphans), style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.text)
                }
                PanelActions(
                    primary = RateFormat.DELETE,
                    onPrimary = {
                        deleting = false
                        shell.leave()
                        scope.launch {
                            val ids = rates.deleteChange(date)
                            messages.showUndo(RateFormat.deleted(date)) { scope.launch { rates.restore(ids) } }
                        }
                    },
                    secondary = RateFormat.KEEP,
                    onSecondary = { deleting = false },
                )
            }
        }
    }
}

/** «Другой бонус у отдельного вида» (шаг 5.51): выбрать вид — откроется форма его ставок со своей надбавкой. */
@Composable
internal fun OtherBonusScreen(
    rates: RatesRepository,
    places: List<LocationEntity>,
    types: List<TrainingTypeEntity>,
    today: LocalDate,
    date: LocalDate?,
    shell: ShellState,
    onBack: () -> Unit,
) {
    val saved by remember(rates) { rates.rates }.collectAsState(initial = null)
    val loaded = saved ?: return
    Column(Modifier.fillMaxSize()) {
        TopBar(RateFormat.OTHER_BONUS_TITLE, onBack = onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
            Hint(RateFormat.OTHER_BONUS_HINT)
            ListCard(Modifier.padding(top = Dimens.space3)) {
                types.forEachIndexed { index, type ->
                    if (index > 0) RowDivider()
                    NavRow(
                        title = type.name,
                        subtitle = RateFormat.summary(cells(type, places, loaded, date ?: today), type.payUnit),
                        onClick = { shell.open(if (date != null) SettingsRoute.rateAt(type.id, date) else SettingsRoute.rate(type.id)) },
                        modifier = Modifier.testTag(rateTypeTag(type.name)),
                    )
                }
            }
            Spacer(Modifier.height(Dimens.space6))
        }
    }
}
