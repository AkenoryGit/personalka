package com.akenory.personalka.ui.settings

import com.akenory.personalka.ui.components.SettingsGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.akenory.personalka.data.db.entity.LocationEntity
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.data.money.RatesRepository
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.TierRules
import com.akenory.personalka.domain.money.PayChanges
import com.akenory.personalka.domain.money.MoveProblem
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.SavedRate
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.domain.money.TierScheme
import com.akenory.personalka.domain.money.Versions
import com.akenory.personalka.ui.components.BottomAction
import com.akenory.personalka.ui.components.CheckRow
import com.akenory.personalka.ui.components.Field
import com.akenory.personalka.ui.components.ListCard
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.NavRow
import com.akenory.personalka.ui.components.PanelActions
import com.akenory.personalka.ui.components.Panel
import com.akenory.personalka.ui.components.OutlineButton
import com.akenory.personalka.ui.components.RowDivider
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.components.SwitchRow
import com.akenory.personalka.ui.icons.PIcons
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
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

internal const val RATES_ROW_TAG = "settings-rates"
internal const val TIERS_ROW_TAG = "settings-tiers"
internal const val RATE_FROM_TAG = "rate-from"
internal const val LIKE_PT_TAG = "rate-like-pt"
internal const val FROM_TIERS_TAG = "rate-from-tiers"
internal const val TIERS_MONTH_TAG = "tiers-month"
internal const val TIERS_ON_TAG = "tiers-on"
internal const val T2_FROM_TAG = "tiers-t2"
internal const val T3_FROM_TAG = "tiers-t3"
internal const val ADD_TIER_TAG = "tiers-add"
internal const val REMOVE_TIER_TAG = "tiers-remove"
internal const val NEW_CHANGE_TAG = "pay-change-new"
internal const val CHANGE_FROM_TAG = "pay-change-from"
internal const val CHANGE_TIERS_TAG = "pay-change-tiers"
internal const val DELETE_CHANGE_TAG = "pay-change-delete"
internal fun rateTypeTag(name: String) = "rate-type-$name"

/** Поле ставки места [place]: 0 — ставка (база), 3 — доплата СПТ (номера — как до шага 5.50). */
internal fun rateFieldTag(place: String?, field: Int) = "rate-${place ?: "any"}-$field"

/** Поле своей надбавки места [place] на ступени [tier] (2, 3, …). */
internal fun rateBonusTag(place: String?, tier: Int) = "rate-${place ?: "any"}-bonus-$tier"
internal fun rateHistoryTag(date: LocalDate) = "rate-history-$date"
internal fun asPtTag(name: String) = "as-pt-$name"

/** Поле порога ступени [index] + 2 в форме ступеней; ступени 2 и 3 — прежние метки. */
internal fun tierFromTag(index: Int) = when (index) {
    0 -> T2_FROM_TAG
    1 -> T3_FROM_TAG
    else -> "tiers-from-${index + 2}"
}

/** Поле надбавки ступени [index] + 2 в форме ступеней. */
internal fun tierBonusTag(index: Int) = "tiers-bonus-${index + 2}"
internal fun changeRowTag(date: LocalDate) = "pay-change-$date"
internal fun changeTypeTag(name: String) = "pay-change-type-$name"

/** Поля ставки одного места: база, доплата СПТ и своя надбавка на ступенях 2, 3, … */
private const val BASE = 0
private const val SPT = 1
private const val BONUS = 2
private const val FIELDS = BONUS + TierRules.MAX_THRESHOLDS

/** Поля надбавки в строке: на сложенном Fold больше четырёх сумм в ряд не помещается. */
private const val BONUSES_IN_ROW = 4

/** Места, по которым у типа ставки: дежурство — одна ставка на любое место (`null`), остальные — по местам. */
private fun slots(type: TrainingTypeEntity, places: List<LocationEntity>, saved: List<SavedRate>): List<String?> {
    if (!RateRules.perPlace(type.kind)) return listOf(null)
    val anyPlace = saved.any { it.rate.typeId == type.id && it.rate.locationId == null }
    return places.map { it.id } + if (anyPlace) listOf(null) else emptyList()
}

/** Ставки типа, действующие на [date], по местам — для строки списка. */
private fun cells(type: TrainingTypeEntity, places: List<LocationEntity>, saved: List<SavedRate>, date: LocalDate): List<Pair<String?, RateAmounts?>> {
    val own = saved.filter { it.rate.typeId == type.id }
    val names = places.associate { it.id to it.shortName }
    return slots(type, places, own).map { slot -> (slot?.let { names[it] }) to RateRules.activeAt(own, slot, date)?.amounts }
}

/** Ступени, действующие в этом месяце, или по умолчанию. */
internal fun currentTiers(types: List<TrainingTypeEntity>, tiers: List<TierScheme>, today: LocalDate): TierDraft =
    RateRules.tierDraft(tiers, today.yearMonth, defaultPtTypes(types))

private fun defaultPtTypes(types: List<TrainingTypeEntity>): Set<String> =
    types.filter { it.countsTowardPt && !it.archived }.map { it.id }.toSet()

/** Строка ступеней под заголовком: надбавка и с какого числа — «надбавка +40 · +70 · с 01.02.2027». */
private fun tiersSubtitle(draft: TierDraft, from: LocalDate?): String? =
    listOfNotNull(RateFormat.tierBonuses(draft), from?.let(RateFormat::since)).joinToString(" · ").ifEmpty { null }

/**
 * «Настройки → Ставки и ступени» (ТЗ 5.16, 3.3): ступени этого месяца (сверху: их надбавку берут ставки), типы со
 * ставками по местам на сегодня и
 * «Изменения оплаты» по датам (шаг 5.50). Главная кнопка — «Новые условия с даты»: выбрать день и вписать, что с него
 * меняется.
 */
@Composable
internal fun RatesScreen(
    rates: RatesRepository,
    places: List<LocationEntity>,
    types: List<TrainingTypeEntity>,
    today: LocalDate,
    shell: ShellState,
    onBack: (() -> Unit)?,
) {
    val saved by remember(rates) { rates.rates }.collectAsState(initial = null)
    val tiers by remember(rates) { rates.tiers }.collectAsState(initial = null)
    var picking by rememberSaveable { mutableStateOf(false) }
    val loaded = saved ?: return
    val loadedTiers = tiers ?: return
    val active = Versions.activeIn(loadedTiers, today.yearMonth) { it.validFrom }
    val tierDraft = currentTiers(types, loadedTiers, today)
    val changes = PayChanges.list(loaded, loadedTiers)
    val names = types.associate { it.id to it.name }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(RateFormat.TITLE, onBack = onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                SectionLabel(RateFormat.TIERS)
                ListCard {
                    NavRow(
                        title = RateFormat.tiers(tierDraft, null),
                        subtitle = tiersSubtitle(tierDraft, active?.validFrom),
                        onClick = { shell.open(SettingsRoute.TIERS) },
                        modifier = Modifier.testTag(TIERS_ROW_TAG),
                    )
                }
                SectionLabel(RateFormat.RATES)
                ListCard {
                    types.forEachIndexed { index, type ->
                        if (index > 0) RowDivider()
                        NavRow(
                            title = type.name,
                            subtitle = RateFormat.summary(cells(type, places, loaded, today), type.payUnit),
                            onClick = { shell.open(SettingsRoute.rate(type.id)) },
                            modifier = Modifier.testTag(rateTypeTag(type.name)),
                        )
                    }
                }
                if (changes.isNotEmpty()) {
                    SectionLabel(RateFormat.CHANGES)
                    ListCard {
                        changes.forEachIndexed { index, change ->
                            if (index > 0) RowDivider()
                            NavRow(
                                title = RateFormat.changeRow(change.date, today),
                                subtitle = RateFormat.changeParts(change.tiers, change.typeIds.mapNotNull { names[it] }),
                                onClick = { shell.open(SettingsRoute.change(change.date)) },
                                modifier = Modifier.testTag(changeRowTag(change.date)),
                            )
                        }
                    }
                    Hint(RateFormat.CHANGE_NOTE)
                }
                Spacer(Modifier.height(Dimens.space6))
            }
            BottomAction(text = RateFormat.NEW_CHANGE, onClick = { picking = true }, modifier = Modifier.testTag(NEW_CHANGE_TAG))
        }
        if (picking) {
            DatePickerPanel(PayChanges.defaultDate(today), { picking = false; shell.open(SettingsRoute.change(it)) }, { picking = false })
        }
    }
}

/**
 * Изменение оплаты с даты [date] (ТЗ 5.16, шаг 5.50): что с этого дня меняется — ступени (только с 1-го числа) и
 * ставки по видам. Дата переносит всё изменение целиком, «Удалить изменение» возвращает прежние условия;
 * у обоих — «Отменить».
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
    onBack: () -> Unit,
) {
    val saved by remember(rates) { rates.rates }.collectAsState(initial = null)
    val tiers by remember(rates) { rates.tiers }.collectAsState(initial = null)
    var picking by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val loaded = saved ?: return
    val loadedTiers = tiers ?: return
    val change = PayChanges.of(date, loaded, loadedTiers)
    val empty = change.typeIds.isEmpty() && !change.tiers
    val placeNames = places.associate { it.id to it.shortName }
    val typeNames = types.associate { it.id to it.name }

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

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(RateFormat.changeTitle(date), onBack = onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                SectionLabel(RateFormat.FROM)
                PickBox(
                    text = RateFormat.date(date),
                    icon = PIcons.CalendarMonth,
                    onClick = { picking = true },
                    modifier = Modifier.fillMaxWidth().testTag(CHANGE_FROM_TAG),
                )
                Hint(if (PayChanges.started(date, today)) RateFormat.started(date) else RateFormat.CHANGE_NOTE)
                if (empty) Hint(RateFormat.CHANGE_EMPTY)

                SectionLabel(RateFormat.TIERS)
                if (PayChanges.tiersEditable(date)) {
                    val draft = RateRules.tierDraft(loadedTiers, date.yearMonth, defaultPtTypes(types))
                    ListCard {
                        NavRow(
                            title = RateFormat.tiers(draft, null),
                            subtitle = RateFormat.changeTiers(change.tiers, draft),
                            onClick = { shell.open(SettingsRoute.tiersAt(date.yearMonth)) },
                            modifier = Modifier.testTag(CHANGE_TIERS_TAG),
                        )
                    }
                } else {
                    Hint(RateFormat.TIERS_FIRST_ONLY)
                }

                SectionLabel(RateFormat.RATES)
                ListCard {
                    types.forEachIndexed { index, type ->
                        if (index > 0) RowDivider()
                        NavRow(
                            title = type.name,
                            subtitle = RateFormat.changeType(type.id in change.typeIds, RateFormat.summary(cells(type, places, loaded, date), type.payUnit)),
                            onClick = { shell.open(SettingsRoute.rateAt(type.id, date)) },
                            modifier = Modifier.testTag(changeTypeTag(type.name)),
                        )
                    }
                }
                if (!empty) {
                    Spacer(Modifier.height(Dimens.space4))
                    OutlineButton(RateFormat.DELETE_CHANGE, { deleting = true }, Modifier.fillMaxWidth().testTag(DELETE_CHANGE_TAG))
                }
                Spacer(Modifier.height(Dimens.space6))
            }
        }
        if (picking) {
            DatePickerPanel(date, { picking = false; move(it) }, { picking = false })
        }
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
                        onBack()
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

/**
 * Ставки одного типа (ТЗ 3.3, шаг 5.50): «Действуют с», по местам — ставка (база) и, если ставка зависит от ступени,
 * надбавка: «как в ступенях» (одна на все виды — её вписывают в ступенях) или своя по порогам; у СПТ — доплата за
 * покупку блока. Нажатие на прежнюю ставку переносит в форму её дату и суммы — так правится ошибка в прошлой версии.
 * [fixedDate] — форма открыта из изменения оплаты: дата не меняется, прежних ставок нет.
 */
@Composable
internal fun RateEditor(
    rates: RatesRepository,
    type: TrainingTypeEntity,
    places: List<LocationEntity>,
    types: List<TrainingTypeEntity>,
    today: LocalDate,
    messages: MessageState,
    scope: CoroutineScope,
    onBack: () -> Unit,
    fixedDate: LocalDate? = null,
) {
    val all by remember(rates) { rates.rates }.collectAsState(initial = null)
    val tierVersions by remember(rates) { rates.tiers }.collectAsState(initial = null)
    val loaded = all ?: return
    val loadedTiers = tierVersions ?: return
    val own = loaded.filter { it.rate.typeId == type.id }
    val slots = slots(type, places, own)
    val names = places.associate { it.id to it.shortName }
    val tiered = type.tierDependent
    val spt = type.kind == TrainingKind.SPT
    val ptId = RatesRepository.ptTypeId(types)

    fun schemeAt(date: LocalDate) = Versions.activeIn(loadedTiers, date.yearMonth) { it.validFrom }
    fun tierBonusesAt(date: LocalDate) = schemeAt(date)?.activeBonuses.orEmpty()

    // Своя надбавка в полях — та, что действует: у ставки «как в ступенях» — надбавка ступеней (выключили — она и останется).
    fun fieldsAt(date: LocalDate): List<String> = slots.flatMap { slot ->
        val a = RateRules.activeAt(own, slot, date)?.amounts
        val bonuses = a?.let { it.bonuses ?: tierBonusesAt(date) }.orEmpty()
        listOf(RateRules.moneyText(a?.t1), RateRules.moneyText(a?.sptBonus)) +
            (0 until TierRules.MAX_THRESHOLDS).map { RateRules.moneyText(bonuses.getOrNull(it)) }
    }

    // «Как в ступенях» — одно на тип: включено, если так у всех действующих ставок; ставок нет — если у ступеней есть надбавка.
    fun fromTiersAt(date: LocalDate): Boolean {
        if (!tiered) return false
        val active = slots.mapNotNull { RateRules.activeAt(own, it, date)?.amounts }
        return if (active.isEmpty()) tierBonusesAt(date).any { it != null } else active.all { it.fromTiers }
    }

    val key = "${type.id}@${fixedDate ?: ""}"
    var from by rememberSaveable(key) { mutableStateOf((fixedDate ?: RateRules.defaultFrom(own.isNotEmpty(), today)).toString()) }
    var fields by rememberSaveable(key) { mutableStateOf(fieldsAt(LocalDate.parse(from))) }
    var fromTiers by rememberSaveable(key) { mutableStateOf(fromTiersAt(LocalDate.parse(from))) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.parse(from)
    val scheme = schemeAt(date)
    val thresholds = scheme?.takeIf { it.enabled }?.thresholds.orEmpty()
    val tierBonuses = tierBonusesAt(date)

    fun text(slot: Int, field: Int) = fields.getOrElse(slot * FIELDS + field) { "" }
    fun set(slot: Int, field: Int, value: String) {
        fields = fields.toMutableList().also { it[slot * FIELDS + field] = value }
    }

    // Сколько полей своей надбавки: по порогам ступеней на дату, но не меньше, чем уже вписано.
    fun bonusCount(slot: Int): Int {
        val filled = (0 until TierRules.MAX_THRESHOLDS).lastOrNull { text(slot, BONUS + it).isNotBlank() }?.plus(1) ?: 0
        return maxOf(thresholds.size, filled)
    }
    val ownBonuses = tiered && !fromTiers
    val showTiers = tiered && (thresholds.isNotEmpty() || fromTiers || slots.indices.any { bonusCount(it) > 0 })

    // Введённое по местам: пустые поля — `null`; ошибки — под полями, «Сохранить» недоступна.
    val entered = linkedMapOf<String?, RateAmounts?>()
    val problems = mutableMapOf<Int, String>()
    slots.forEachIndexed { i, slot ->
        val bonusFields = if (ownBonuses) (0 until bonusCount(i)).map { BONUS + it } else emptyList()
        val used = listOfNotNull(BASE, if (spt) SPT else null) + bonusFields
        used.forEach { f -> RateRules.moneyProblem(text(i, f))?.let { problems[i * FIELDS + f] = it } }
        val t1 = RateRules.money(text(i, BASE))
        val bonuses: List<Long?>? = when {
            !tiered -> emptyList()
            fromTiers -> null
            else -> RateRules.bonuses(bonusFields.map { text(i, it) })
        }
        val sptBonus = if (spt) RateRules.money(text(i, SPT)) else null
        when {
            RateRules.needsT1(t1, bonuses, sptBonus) -> problems[i * FIELDS + BASE] = "Впишите ставку"
            t1 == null -> {
                if (used.all { text(i, it).isBlank() }) RateRules.emptyProblem(own, slot, date)?.let { problems[i * FIELDS + BASE] = it }
                entered[slot] = null
            }
            else -> entered[slot] = RateAmounts(t1, bonuses, sptBonus)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(type.name, onBack = onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                if (fixedDate == null) {
                    SectionLabel(RateFormat.FROM)
                    PickBox(
                        text = RateFormat.date(date),
                        icon = PIcons.CalendarMonth,
                        onClick = { picking = true },
                        modifier = Modifier.fillMaxWidth().testTag(RATE_FROM_TAG),
                    )
                    Hint(if (own.isEmpty()) RateFormat.FIRST_NOTE else RateFormat.FROM_NOTE)
                } else {
                    Hint(RateFormat.changeTitle(date) + if (PayChanges.started(date, today)) ". " + RateFormat.started(date) else "")
                }

                if (showTiers) {
                    Spacer(Modifier.height(Dimens.space2))
                    SettingsGroup {
                        SwitchRow(
                            RateFormat.FROM_TIERS,
                            fromTiers,
                            { fromTiers = it },
                            Modifier.testTag(FROM_TIERS_TAG),
                            subtitle = if (fromTiers) RateFormat.bonuses(tierBonuses) ?: RateFormat.FROM_TIERS_NONE else null,
                        )
                    }
                }

                slots.forEachIndexed { i, slot ->
                    val place = slot?.let { names[it] }
                    SectionLabel((place ?: RateFormat.ANY_PLACE) + RateFormat.unit(type.payUnit))
                    MoneyField(RateFormat.ONLY, text(i, BASE), { set(i, BASE, it) }, problems[i * FIELDS + BASE] != null, Modifier.fillMaxWidth(), rateFieldTag(place, 0))
                    if (spt) {
                        Spacer(Modifier.height(Dimens.space2))
                        MoneyField(RateFormat.SPT_BONUS, text(i, SPT), { set(i, SPT, it) }, problems[i * FIELDS + SPT] != null, Modifier.fillMaxWidth(), rateFieldTag(place, 3))
                    }
                    if (ownBonuses && bonusCount(i) > 0) {
                        Text(
                            RateFormat.OWN_BONUS,
                            modifier = Modifier.padding(top = Dimens.space3, bottom = Dimens.space1),
                            style = MaterialTheme.typography.bodySmall,
                            color = PersonalkaTheme.colors.textMuted,
                        )
                        (0 until bonusCount(i)).chunked(BONUSES_IN_ROW).forEach { row ->
                            Row(Modifier.padding(bottom = Dimens.space2), horizontalArrangement = Arrangement.spacedBy(Dimens.space2)) {
                                row.forEach { k ->
                                    MoneyField(
                                        RateFormat.bonusLabel(k + 2, thresholds.getOrNull(k)),
                                        text(i, BONUS + k),
                                        { set(i, BONUS + k, it) },
                                        problems[i * FIELDS + BONUS + k] != null,
                                        Modifier.weight(1f),
                                        rateBonusTag(place, k + 2),
                                    )
                                }
                                repeat(BONUSES_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    (0 until FIELDS).firstNotNullOfOrNull { problems[i * FIELDS + it] }?.let { ErrorText(it) }
                }

                if (ownBonuses && ptId != null && RateRules.canCopyPtBonus(type.kind, tiered, type.id == ptId)) {
                    Spacer(Modifier.height(Dimens.space4))
                    OutlineButton(
                        RateFormat.LIKE_PT,
                        {
                            val pt = loaded.filter { it.rate.typeId == ptId }
                            slots.forEachIndexed { i, slot ->
                                val ptHere = (RateRules.activeAt(pt, slot, date) ?: RateRules.activeAt(pt, null, date))?.amounts
                                val bonuses = RateRules.likePt(ptHere, tierBonuses) ?: return@forEachIndexed
                                (0 until TierRules.MAX_THRESHOLDS).forEach { set(i, BONUS + it, RateRules.moneyText(bonuses.getOrNull(it))) }
                            }
                        },
                        modifier = Modifier.testTag(LIKE_PT_TAG),
                    )
                }

                val history = if (fixedDate == null) own.groupBy { it.rate.validFrom }.entries.sortedByDescending { it.key } else emptyList()
                if (history.isNotEmpty()) {
                    SectionLabel(RateFormat.HISTORY)
                    ListCard {
                        history.forEachIndexed { index, (since, versions) ->
                            if (index > 0) RowDivider()
                            val line = versions.sortedBy { v -> places.indexOfFirst { it.id == v.rate.locationId }.let { if (it < 0) Int.MAX_VALUE else it } }
                                .map { (it.rate.locationId?.let { id -> names[id] }) to it.amounts }
                            NavRow(
                                title = RateFormat.since(since),
                                subtitle = RateFormat.summary(line, type.payUnit),
                                onClick = {
                                    from = since.toString()
                                    fields = fieldsAt(since)
                                    fromTiers = fromTiersAt(since)
                                },
                                modifier = Modifier.testTag(rateHistoryTag(since)),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Dimens.space6))
            }
            BottomAction(
                text = "Сохранить",
                enabled = problems.isEmpty(),
                onClick = {
                    scope.launch { rates.saveRates(type.id, date, entered) }
                    onBack()
                    messages.show(RateFormat.saved(type.name, date))
                },
            )
        }
        if (picking) {
            DatePickerPanel(date, { picking = false; from = it.toString() }, { picking = false })
        }
    }
}

/**
 * Ступени (ТЗ 3.3, 4.6, шаг 5.50): с какого месяца, включены ли, строки «порог — надбавка» (сколько угодно, до
 * [TierRules.MAX_THRESHOLDS]) и типы «Считать как ПТ». Смена месяца подставляет ступени, действующие в нём.
 * [fixedMonth] — форма открыта из изменения оплаты: месяц не меняется.
 */
@Composable
internal fun TierEditor(
    rates: RatesRepository,
    types: List<TrainingTypeEntity>,
    today: LocalDate,
    messages: MessageState,
    scope: CoroutineScope,
    onBack: () -> Unit,
    fixedMonth: YearMonth? = null,
) {
    val versions by remember(rates) { rates.tiers }.collectAsState(initial = null)
    val loaded = versions ?: return
    var monthText by rememberSaveable { mutableStateOf((fixedMonth ?: RateRules.defaultTierMonth(today)).toString()) }
    val month = YearMonth.parse(monthText)
    val initial = RateRules.tierDraft(loaded, month, defaultPtTypes(types))
    var enabled by rememberSaveable(monthText) { mutableStateOf(initial.enabled) }
    // Пока ступеней нет — поля пустые, 101 и 151 только в подсказке (шаг 5.3а).
    var thresholds by rememberSaveable(monthText) { mutableStateOf(RateRules.thresholdTexts(loaded, month, initial)) }
    var bonuses by rememberSaveable(monthText) { mutableStateOf(RateRules.bonusTexts(initial)) }
    var pt by rememberSaveable(monthText) { mutableStateOf(initial.ptTypeIds.toList()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    // Архивный тип виден, только пока он в списке: снять отметку можно, поставить новую — нет.
    val countable = types.filter { it.kind != TrainingKind.DUTY && (!it.archived || it.id in pt) }
    val problem = if (enabled) RateRules.tierRowsProblem(thresholds, bonuses) else null
    val from = RateRules.tierFrom(month)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(RateFormat.TIERS, onBack = onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                if (fixedMonth == null) {
                    SectionLabel(RateFormat.TIERS_MONTH)
                    PickBox(
                        text = RateFormat.month(from),
                        icon = PIcons.CalendarMonth,
                        onClick = { picking = true },
                        modifier = Modifier.fillMaxWidth().testTag(TIERS_MONTH_TAG),
                    )
                    Hint(RateFormat.TIERS_MONTH_NOTE)
                } else {
                    Hint(RateFormat.changeTitle(from))
                }
                Spacer(Modifier.height(Dimens.space2))
                SettingsGroup { SwitchRow(RateFormat.TIERS_ON, enabled, { enabled = it }, Modifier.testTag(TIERS_ON_TAG), subtitle = if (enabled) null else RateFormat.TIERS_ON_NOTE) }
                if (enabled) {
                    TierRows(thresholds, { thresholds = it }, bonuses, { bonuses = it }, ::tierFromTag, ::tierBonusTag, problem)
                }
                SectionLabel(RateFormat.AS_PT)
                ListCard {
                    countable.forEachIndexed { index, type ->
                        if (index > 0) RowDivider()
                        CheckRow(
                            title = type.name + if (type.archived) " · в архиве" else "",
                            checked = type.id in pt,
                            onToggle = { on -> pt = if (on) pt + type.id else pt - type.id },
                            modifier = Modifier.padding(horizontal = Dimens.space4).testTag(asPtTag(type.name)),
                        )
                    }
                }
                Hint(RateFormat.AS_PT_NOTE)
                Spacer(Modifier.height(Dimens.space6))
            }
            BottomAction(
                text = "Сохранить",
                enabled = problem == null,
                onClick = {
                    val parsed = thresholds.map(RateRules::threshold)
                    val draft = TierDraft(
                        enabled = enabled,
                        thresholds = if (parsed.isNotEmpty() && parsed.all { it != null }) parsed.filterNotNull() else initial.thresholds,
                        ptTypeIds = pt.toSet(),
                        bonuses = if (enabled) RateRules.bonuses(bonuses.take(parsed.size)) else initial.bonuses,
                    )
                    scope.launch { rates.saveTiers(month, draft) }
                    onBack()
                    messages.show(RateFormat.tiersSaved(from))
                },
            )
        }
        if (picking) {
            DatePickerPanel(from, { picking = false; monthText = it.yearMonth.toString() }, { picking = false })
        }
    }
}

/**
 * Строки ступеней «порог — надбавка» (шаг 5.50): ступень 2, 3, … — с какой ПТ и надбавка к ставкам «как в ступенях»;
 * «Ещё ступень» и «Убрать ступень» (последнюю). Общие у формы ступеней и мастера зарплаты. [problem] — ошибка строк.
 */
@Composable
internal fun TierRows(
    thresholds: List<String>,
    onThresholds: (List<String>) -> Unit,
    bonuses: List<String>,
    onBonuses: (List<String>) -> Unit,
    fromTag: (Int) -> String,
    bonusTag: (Int) -> String,
    problem: String?,
) {
    thresholds.forEachIndexed { k, value ->
        Row(Modifier.padding(top = Dimens.space2), horizontalArrangement = Arrangement.spacedBy(Dimens.space2)) {
            Field(
                RateFormat.tierFromLabel(k + 2),
                value,
                { v -> onThresholds(thresholds.toMutableList().also { it[k] = v }) },
                Modifier.weight(1f),
                error = if (value.isNotBlank() && RateRules.threshold(value) == null) "" else null,
                keyboardOptions = NUMBER,
                tag = fromTag(k),
                placeholder = RateFormat.example(RateRules.exampleFrom(k + 2)),
            )
            val bonus = bonuses.getOrElse(k) { "" }
            MoneyField(
                RateFormat.TIER_BONUS,
                bonus,
                { v -> onBonuses(List(maxOf(bonuses.size, k + 1)) { bonuses.getOrElse(it) { "" } }.toMutableList().also { it[k] = v }) },
                RateRules.moneyProblem(bonus) != null,
                Modifier.weight(1f),
                bonusTag(k),
            )
        }
    }
    problem?.let { ErrorText(it) }
    Row(Modifier.padding(top = Dimens.space2), horizontalArrangement = Arrangement.spacedBy(Dimens.space2)) {
        if (RateRules.canAddTier(thresholds.size)) {
            OutlineButton(RateFormat.ADD_TIER, { onThresholds(thresholds + ""); onBonuses(bonuses.take(thresholds.size) + "") }, Modifier.weight(1f).testTag(ADD_TIER_TAG))
        }
        if (thresholds.size > 1) {
            OutlineButton(RateFormat.REMOVE_TIER, { onThresholds(thresholds.dropLast(1)); onBonuses(bonuses.take(thresholds.size - 1)) }, Modifier.weight(1f).testTag(REMOVE_TIER_TAG))
        }
    }
    Hint(RateFormat.TIERS_BONUS_NOTE)
}

private val NUMBER = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)

/** Поле суммы: цифры с запятой, ошибка — рамкой (текст ошибки — один под строкой полей). */
@Composable
private fun MoneyField(label: String, value: String, onChange: (String) -> Unit, error: Boolean, modifier: Modifier, tag: String) {
    Field(
        label,
        value,
        onChange,
        modifier,
        error = if (error) "" else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        tag = tag,
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = Dimens.space2),
        style = MaterialTheme.typography.bodySmall,
        color = PersonalkaTheme.colors.textMuted,
    )
}
