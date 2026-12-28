package com.akenory.personalka.ui.settings

import com.akenory.personalka.ui.components.SettingsGroup
import androidx.compose.foundation.layout.Arrangement
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.components.toggle
import com.akenory.personalka.ui.components.tick
import com.akenory.personalka.ui.components.rememberHeldText
import com.akenory.personalka.ui.components.CheckBox
import com.akenory.personalka.domain.money.RateTable
import com.akenory.personalka.domain.money.RateCell
import com.akenory.personalka.domain.money.BonusState
import com.akenory.personalka.domain.format.MoneyFormat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.SavedRate
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.domain.money.TierScheme
import com.akenory.personalka.domain.money.Versions
import com.akenory.personalka.ui.components.BottomAction
import com.akenory.personalka.ui.components.Field
import com.akenory.personalka.ui.components.ListCard
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.NavRow
import com.akenory.personalka.ui.components.OutlineButton
import com.akenory.personalka.ui.components.RowDivider
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.components.SwitchRow
import com.akenory.personalka.ui.icons.PIcons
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
internal fun bonusTypeTag(name: String) = "gets-bonus-$name"

/** Поле порога ступени [index] + 2 в форме ступеней; ступени 2 и 3 — прежние метки. */
internal fun tierFromTag(index: Int) = when (index) {
    0 -> T2_FROM_TAG
    1 -> T3_FROM_TAG
    else -> "tiers-from-${index + 2}"
}

/** Поле надбавки ступени [index] + 2 в форме ступеней. */
internal fun tierBonusTag(index: Int) = "tiers-bonus-${index + 2}"
internal fun changeRowTag(date: LocalDate) = "pay-change-$date"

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
internal fun cells(type: TrainingTypeEntity, places: List<LocationEntity>, saved: List<SavedRate>, date: LocalDate): List<Pair<String?, RateAmounts?>> {
    val own = saved.filter { it.rate.typeId == type.id }
    val names = places.associate { it.id to it.shortName }
    return slots(type, places, own).map { slot -> (slot?.let { names[it] }) to RateRules.activeAt(own, slot, date)?.amounts }
}

/** Ступени, действующие в этом месяце, или по умолчанию. */
internal fun currentTiers(types: List<TrainingTypeEntity>, tiers: List<TierScheme>, today: LocalDate): TierDraft =
    RateRules.tierDraft(tiers, today.yearMonth, defaultPtTypes(types))

internal fun defaultPtTypes(types: List<TrainingTypeEntity>): Set<String> =
    types.filter { it.countsTowardPt && !it.archived }.map { it.id }.toSet()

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
    places: List<LocationEntity>,
    fixedMonth: YearMonth? = null,
) {
    val versions by remember(rates) { rates.tiers }.collectAsState(initial = null)
    val savedRates by remember(rates) { rates.rates }.collectAsState(initial = null)
    val loaded = versions ?: return
    val loadedRates = savedRates ?: return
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
    val rows = RateRules.filledRows(thresholds, bonuses)
    val problem = if (enabled) RateRules.tierRowsProblem(thresholds.take(rows), bonuses.take(rows)) else null
    val from = RateRules.tierFrom(month)
    val states = countable.associate { it.id to RateTable.bonusState(loadedRates, it.table(), from) }
    val getting = states.filterValues { it != BonusState.NONE }.keys.toList()
    var gets by rememberSaveable(monthText) { mutableStateOf(getting) }

    // Бонус включают впервые — его получают виды, что идут в счёт и отмечены «Получает бонус», даже если
    // их ставки вписаны раньше без надбавки.
    fun turn(on: Boolean) {
        enabled = on
        if (!initial.enabled) gets = if (on) (getting + countable.filter { it.tierDependent && it.id in pt }.map { it.id }).distinct() else getting
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().aboveKeyboard()) {
            TopBar(RateFormat.BONUS, onBack = onBack)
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
                SettingsGroup { SwitchRow(RateFormat.BONUS_ON, enabled, ::turn, Modifier.testTag(TIERS_ON_TAG), subtitle = if (enabled) RateFormat.BONUS_ON_NOTE else RateFormat.BONUS_OFF_NOTE) }
                if (enabled) {
                    TierRows(thresholds, { thresholds = it }, bonuses, { bonuses = it }, ::tierFromTag, ::tierBonusTag, problem)
                    // Пример — вид, у которого уже есть ставка: сумма целиком понятнее одной надбавки.
                    fun paidAt(type: TrainingTypeEntity) = places.firstOrNull { RateTable.value(loadedRates, RateCell(type.id, it.id), from) != null }
                    val common = countable.filter { it.id in gets && states[it.id] != BonusState.OWN }
                    val sample = common.firstOrNull { paidAt(it) != null } ?: common.firstOrNull()
                    val place = sample?.let(::paidAt)
                    if (problem == null && sample != null) {
                        BonusCheck(
                            title = RateFormat.checkTitle(sample.name, place?.shortName),
                            base = place?.let { RateTable.value(loadedRates, RateCell(sample.id, it.id), from) },
                            thresholds = thresholds.mapNotNull(RateRules::threshold),
                            bonuses = RateRules.bonuses(bonuses.take(rows)),
                        )
                    }
                }
                SectionLabel(RateFormat.BONUS_TYPES)
                BonusTypes(countable, states, pt, { pt = it }, gets, { gets = it })
                Hint(RateFormat.BONUS_TYPES_NOTE)
                Spacer(Modifier.height(Dimens.space6))
            }
            BottomAction(
                text = "Сохранить",
                enabled = problem == null,
                onClick = {
                    val parsed = thresholds.take(rows).map(RateRules::threshold)
                    val draft = TierDraft(
                        enabled = enabled,
                        thresholds = if (parsed.isNotEmpty() && parsed.all { it != null }) parsed.filterNotNull() else initial.thresholds,
                        ptTypeIds = pt.toSet(),
                        bonuses = if (enabled) RateRules.bonuses(bonuses.take(parsed.size)) else initial.bonuses,
                    )
                    val switched = countable.filter { (it.id in gets) != (states[it.id] != BonusState.NONE) }
                    scope.launch {
                        if (draft != initial || loaded.isEmpty()) rates.saveTiers(month, draft)
                        switched.forEach { rates.saveBonus(it.id, from, it.id in gets) }
                    }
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
 * Строки бонуса «от 101 ПТ + 40 ₽» (шаги 5.50, 5.51): с какой ПТ за месяц и сколько прибавить; «✕» убирает строку,
 * «Добавить ступень» — новая снизу. Общие у экрана бонуса и мастера зарплаты. [problem] — ошибка строк.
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
    val colors = PersonalkaTheme.colors
    val all = List(maxOf(bonuses.size, thresholds.size)) { bonuses.getOrElse(it) { "" } }
    SectionLabel(RateFormat.BONUS_ROWS)
    ListCard {
        thresholds.forEachIndexed { k, value ->
            if (k > 0) RowDivider()
            Row(
                Modifier.fillMaxWidth().padding(start = Dimens.space4, end = Dimens.space1, top = Dimens.space1, bottom = Dimens.space1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
            ) {
                Text(RateFormat.FROM_PT, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                RowField(
                    value, { v -> onThresholds(thresholds.toMutableList().also { it[k] = v }) }, Modifier.weight(1f).testTag(fromTag(k)),
                    name = RateFormat.tierFromName(k + 2), error = value.isNotBlank() && RateRules.threshold(value) == null,
                    placeholder = RateRules.exampleFrom(k + 2).toString(), keyboard = KeyboardType.Number,
                )
                Text(RateFormat.PER_PT, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                Text("+", style = MaterialTheme.typography.titleSmall, color = colors.text)
                RowField(
                    all[k], { v -> onBonuses(all.toMutableList().also { it[k] = v }) }, Modifier.weight(1f).testTag(bonusTag(k)),
                    name = RateFormat.tierBonusName(k + 2), error = RateRules.moneyProblem(all[k]) != null, placeholder = "0", keyboard = KeyboardType.Decimal,
                )
                Text("₽", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                if (thresholds.size > 1) {
                    IconButton(
                        onClick = {
                            onThresholds(thresholds.filterIndexed { i, _ -> i != k })
                            onBonuses(all.filterIndexed { i, _ -> i != k })
                        },
                        modifier = Modifier.testTag(if (k == thresholds.lastIndex) REMOVE_TIER_TAG else "$REMOVE_TIER_TAG-$k"),
                    ) { Icon(PIcons.Close, RateFormat.REMOVE_ROW, tint = colors.textMuted) }
                } else {
                    Spacer(Modifier.width(Dimens.space2))
                }
            }
        }
        if (RateRules.canAddTier(thresholds.size)) {
            RowDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { onThresholds(thresholds + ""); onBonuses(all.take(thresholds.size) + "") }
                    .padding(horizontal = Dimens.space4)
                    .testTag(ADD_TIER_TAG),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space3),
            ) {
                Icon(PIcons.Add, null, tint = colors.text)
                Text(RateFormat.BONUS_ADD, style = MaterialTheme.typography.titleSmall, color = colors.text)
            }
        }
    }
    problem?.let { ErrorText(it) }
}

/** Короткое поле в строке: подписи рядом, а не над ним; [name] читает программа чтения с экрана. */
@Composable
private fun RowField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
    name: String,
    error: Boolean,
    placeholder: String,
    keyboard: KeyboardType,
) {
    val colors = PersonalkaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val held = rememberHeldText(value, onChange)
    BasicTextField(
        value = held.shown,
        onValueChange = held.onChange,
        modifier = modifier.semantics {
            contentDescription = name
            if (error) this.error(name)
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleSmall.copy(color = colors.text, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
        interactionSource = interaction,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.touch)
                    .insetLevel(MaterialTheme.shapes.small, colors)
                    .then(if (error || focused) Modifier.border(2.dp, if (error) colors.error else colors.primary, MaterialTheme.shapes.small) else Modifier)
                    .padding(horizontal = Dimens.space2),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.titleSmall, color = colors.textMuted)
                inner()
            }
        },
    )
}

/** На сколько меняет число ПТ нажатие «−» и «+» в проверке. */
private const val CHECK_STEP = 5

/** «Проверка» (шаг 5.51): сколько выйдет за тренировку и за месяц при таком числе ПТ — считается тем же правилом, что зарплата. */
@Composable
private fun BonusCheck(title: String, base: Long?, thresholds: List<Int>, bonuses: List<Long?>) {
    val colors = PersonalkaTheme.colors
    val haptics = LocalHapticFeedback.current
    var count by rememberSaveable { mutableStateOf(thresholds.firstOrNull() ?: TierRules.T2_FROM) }
    val bonus = TierRules.bonus(bonuses, TierRules.tierOf(thresholds, count))
    fun step(by: Int) {
        haptics.tick()
        count = (count + by).coerceIn(1, RateRules.MAX_TIER_FROM)
    }
    Column(
        Modifier.padding(top = Dimens.space3).fillMaxWidth().clip(MaterialTheme.shapes.large).background(colors.doneContainer).padding(Dimens.space4),
        verticalArrangement = Arrangement.spacedBy(Dimens.space1),
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = colors.onDoneContainer)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton({ step(-CHECK_STEP) }, Modifier.testTag(CHECK_LESS_TAG)) { Icon(PIcons.Remove, RateFormat.LESS, tint = colors.onDoneContainer) }
            Text("$count", Modifier.testTag(CHECK_COUNT_TAG), style = MaterialTheme.typography.headlineSmall, color = colors.onDoneContainer)
            IconButton({ step(CHECK_STEP) }, Modifier.testTag(CHECK_MORE_TAG)) { Icon(PIcons.Add, RateFormat.MORE, tint = colors.onDoneContainer) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (base != null) RateFormat.checkEach(base, bonus) else RateFormat.checkBonus(bonus), Modifier.testTag(CHECK_EACH_TAG), style = MaterialTheme.typography.bodyMedium, color = colors.onDoneContainer)
            if (base != null) Text(MoneyFormat.rub((base + bonus) * count), style = MaterialTheme.typography.titleSmall, color = colors.onDoneContainer)
        }
    }
}

/** Две галочки у вида: идёт ли в счёт ПТ и получает ли бонус. */
@Composable
private fun BonusTypes(
    types: List<TrainingTypeEntity>,
    states: Map<String, BonusState>,
    counts: List<String>,
    onCounts: (List<String>) -> Unit,
    gets: List<String>,
    onGets: (List<String>) -> Unit,
) {
    val colors = PersonalkaTheme.colors
    val haptics = LocalHapticFeedback.current
    @Composable
    fun Tick(list: List<String>, id: String, onChange: (List<String>) -> Unit, name: String, tag: String) {
        val on = id in list
        Box(
            Modifier
                .width(CHECK_COLUMN)
                .heightIn(min = 56.dp)
                .toggleable(on, role = Role.Checkbox) { haptics.toggle(it); onChange(if (it) list + id else list - id) }
                .semantics { contentDescription = name }
                .testTag(tag),
            contentAlignment = Alignment.Center,
        ) { CheckBox(on) }
    }
    ListCard {
        Row(Modifier.fillMaxWidth().padding(start = Dimens.space4, top = Dimens.space2, bottom = Dimens.space1), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            listOf(RateFormat.BONUS_COUNTS, RateFormat.BONUS_GETS).forEach {
                Text(it, Modifier.width(CHECK_COLUMN), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        }
        types.forEach { type ->
            RowDivider()
            Row(Modifier.fillMaxWidth().padding(start = Dimens.space4), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(type.name + if (type.archived) " · в архиве" else "", style = MaterialTheme.typography.titleSmall, color = colors.text)
                    if (states[type.id] == BonusState.OWN && type.id in gets) {
                        Text(RateFormat.BONUS_OWN, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
                Tick(counts, type.id, onCounts, "${type.name}: ${RateFormat.BONUS_COUNTS}", asPtTag(type.name))
                Tick(gets, type.id, onGets, "${type.name}: ${RateFormat.BONUS_GETS}", bonusTypeTag(type.name))
            }
        }
    }
}

private val CHECK_COLUMN = 88.dp

internal const val CHECK_LESS_TAG = "bonus-check-less"
internal const val CHECK_MORE_TAG = "bonus-check-more"
internal const val CHECK_COUNT_TAG = "bonus-check-count"
internal const val CHECK_EACH_TAG = "bonus-check-each"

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
internal fun Hint(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = Dimens.space2),
        style = MaterialTheme.typography.bodySmall,
        color = PersonalkaTheme.colors.textMuted,
    )
}
