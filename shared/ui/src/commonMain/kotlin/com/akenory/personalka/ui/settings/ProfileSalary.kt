package com.akenory.personalka.ui.settings

import com.akenory.personalka.ui.components.OptionRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.account.Feature
import com.akenory.personalka.domain.format.RateFormat
import com.akenory.personalka.domain.format.SalarySetupFormat
import com.akenory.personalka.domain.model.PaySchemeKind
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.SalarySetupRules
import com.akenory.personalka.domain.money.Versions
import com.akenory.personalka.ui.components.BottomAction
import com.akenory.personalka.ui.components.Field
import com.akenory.personalka.ui.components.ListCard
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.NavRow
import com.akenory.personalka.ui.components.RowDivider
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.components.SwitchRow
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.salary.Hint
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.ShellState
import com.akenory.personalka.ui.shell.TopBar
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.training.DatePickerPanel
import com.akenory.personalka.ui.training.PickBox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

internal const val PAY_DAY_ROW_TAG = "profile-pay-day"
internal const val PROFILE_PAY_DAY_TAG = "profile-pay-day-field"
internal const val PROFILE_ADVANCE_DAY_TAG = "profile-advance-day"
internal const val SCHEME_ROW_TAG = "profile-scheme"
internal const val PAY_EXTRA_ROW_TAG = "pay-extra"
internal const val CO_COACHING_TAG = "profile-co-coaching"
internal const val SALARY_FROM_TAG = "profile-salary-from"
internal const val PROFILE_ADVANCE_TAG = "profile-advance"
internal const val FORECAST_ROW_TAG = "profile-forecast"
internal const val DUTY_ROUND_UP_TAG = "profile-duty-round-up"
internal const val DUTY_ON_HOME_TAG = "profile-duty-on-home"
internal fun forecastTypeTag(id: String) = "forecast-type-$id"
internal fun profileSchemeTag(k: PaySchemeKind) = "profile-scheme-${k.name}"

/**
 * «Выплаты» в «Оплате» (ТЗ 5.16; шаг 5.51 — раньше в «Профиле»): день зарплаты и схема выплат на сегодня строками
 * (нажатие — форма с месяцем), «Дополнительно» — прогноз и дежурства. Схема — только когда есть из чего выбирать или
 * действует не «Вся сумма» (4.11).
 */
@Composable
internal fun PayoutRows(settings: SettingsRepository, open: Set<Feature>, today: LocalDate, shell: ShellState) {
    val schemes by remember(settings) { settings.salary.schemes }.collectAsState(initial = emptyList())
    val dutyRoundUp by remember(settings) { settings.salary.dutyRoundUp }.collectAsState(initial = false)
    val dutyOnHome by remember(settings) { settings.salary.dutyOnHome }.collectAsState(initial = false)
    val types by remember(settings) { settings.types }.collectAsState(initial = emptyList())
    val scheme = Versions.activeIn(schemes, today.yearMonth) { it.scheme.validFrom }?.scheme
    SectionLabel(SalarySetupFormat.PAYOUTS)
    ListCard {
        NavRow(
            title = SalarySetupFormat.PAY_DAY,
            subtitle = scheme?.let { SalarySetupFormat.salaryDay(it.salaryDay) } ?: SalarySetupFormat.PAY_DAY_NOT_SET,
            // Зарплата не настроена — день спросит мастер «Зарплаты»: своя версия схемы здесь пропустила бы мастер.
            onClick = { if (schemes.isEmpty()) shell.select(Section.SALARY) else shell.open(SettingsRoute.PAY_DAY) },
            modifier = Modifier.testTag(PAY_DAY_ROW_TAG),
        )
        if (SalarySetupRules.schemeRow(open)) {
            RowDivider()
            NavRow(
                title = SalarySetupFormat.SCHEME,
                subtitle = scheme?.let { SalarySetupFormat.schemeRow(it.kind, it.advanceDefault, it.validFrom) } ?: SalarySetupFormat.NOT_SET,
                onClick = { shell.open(SettingsRoute.SCHEME) },
                modifier = Modifier.testTag(SCHEME_ROW_TAG),
            )
        }
        if (forecastTypes(types).isNotEmpty() || dutyRows(types, dutyRoundUp, dutyOnHome)) {
            RowDivider()
            NavRow(SalarySetupFormat.EXTRA, { shell.open(SettingsRoute.PAY_EXTRA) }, Modifier.testTag(PAY_EXTRA_ROW_TAG), SalarySetupFormat.EXTRA_NOTE)
        }
    }
}

/** «Оплата → Дополнительно» (шаг 5.51): что считать в «будет» (5.10в) и как считать дежурства (5.44). */
@Composable
internal fun PayExtraScreen(settings: SettingsRepository, shell: ShellState, scope: CoroutineScope, onBack: () -> Unit) {
    val dutyRoundUp by remember(settings) { settings.salary.dutyRoundUp }.collectAsState(initial = false)
    val dutyOnHome by remember(settings) { settings.salary.dutyOnHome }.collectAsState(initial = false)
    val types by remember(settings) { settings.types }.collectAsState(initial = emptyList())
    val forecastTypes = forecastTypes(types)
    Column(Modifier.fillMaxSize()) {
        TopBar(SalarySetupFormat.EXTRA, onBack = onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
            ListCard(Modifier.padding(top = Dimens.space2)) {
                if (forecastTypes.isNotEmpty()) {
                    NavRow(
                        title = SalarySetupFormat.FORECAST,
                        subtitle = SalarySetupFormat.forecastRow(forecastTypes.filter { !it.inForecast }.map { it.name }),
                        onClick = { shell.open(SettingsRoute.FORECAST) },
                        modifier = Modifier.testTag(FORECAST_ROW_TAG),
                    )
                }
                // Дежурства (шаг 5.44): только когда есть действующий тип «Дежурство» — или выключатель уже включён.
                if (dutyRows(types, dutyRoundUp, dutyOnHome)) {
                    if (forecastTypes.isNotEmpty()) RowDivider()
                    SwitchRow(
                        SalarySetupFormat.DUTY_ROUND_UP,
                        dutyRoundUp,
                        { on -> scope.launch { settings.salary.saveDutyRoundUp(on) } },
                        Modifier.padding(horizontal = Dimens.space4).testTag(DUTY_ROUND_UP_TAG),
                        subtitle = SalarySetupFormat.dutyRoundUpNote(dutyRoundUp),
                    )
                    RowDivider()
                    SwitchRow(
                        SalarySetupFormat.DUTY_ON_HOME,
                        dutyOnHome,
                        { on -> scope.launch { settings.salary.saveDutyOnHome(on) } },
                        Modifier.padding(horizontal = Dimens.space4).testTag(DUTY_ON_HOME_TAG),
                        subtitle = SalarySetupFormat.DUTY_ON_HOME_NOTE,
                    )
                }
            }
            Spacer(Modifier.height(Dimens.space6))
        }
    }
}

/** «Совместное ведение групп» (шаг 3.6б) в «Профиле» — пишется сразу. */
@Composable
internal fun CoCoachingRow(settings: SettingsRepository, scope: CoroutineScope) {
    val on by remember(settings) { settings.salary.coCoaching }.collectAsState(initial = false)
    ListCard {
        SwitchRow(
            SalarySetupFormat.CO_COACHING,
            on,
            { value -> scope.launch { settings.salary.saveCoCoaching(value) } },
            Modifier.padding(horizontal = Dimens.space4).testTag(CO_COACHING_TAG),
            subtitle = SalarySetupFormat.CO_COACHING_NOTE,
        )
    }
}

/** Выключатели дежурств (шаг 5.44): есть действующий тип «Дежурство» или один из них уже включён. */
internal fun dutyRows(types: List<TrainingTypeEntity>, roundUp: Boolean, onHome: Boolean): Boolean =
    roundUp || onHome || types.any { !it.archived && it.kind == TrainingKind.DUTY }

/**
 * День зарплаты с месяца (ТЗ 4.11, шаг 5.3а): новая версия схемы выплат с 1-го числа выбранного месяца с тем же видом
 * и авансом; версия того же месяца правится. Примера в поле нет как значения — только в подсказке.
 */
@Composable
internal fun PayDayEditor(settings: SettingsRepository, today: LocalDate, messages: MessageState, scope: CoroutineScope, onBack: () -> Unit) {
    val schemes by remember(settings) { settings.salary.schemes }.collectAsState(initial = null)
    val loaded = schemes ?: return
    val current = Versions.activeIn(loaded, today.yearMonth) { it.scheme.validFrom }?.scheme
    var dayText by rememberSaveable { mutableStateOf(current?.salaryDay?.toString() ?: "") }
    var monthText by rememberSaveable { mutableStateOf((if (current == null) YearMonth(today.year, 1) else today.yearMonth).toString()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val month = YearMonth.parse(monthText)
    val day = SalarySetupRules.day(dayText)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(SalarySetupFormat.PAY_DAY, onBack = onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                Spacer(Modifier.height(Dimens.space4))
                Field(
                    SalarySetupFormat.SALARY_DAY,
                    dayText,
                    { dayText = it },
                    error = if (dayText.isNotBlank()) SalarySetupRules.dayProblem(dayText) else null,
                    hint = SalarySetupFormat.SALARY_DAY_NOTE,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    tag = PROFILE_PAY_DAY_TAG,
                    placeholder = RateFormat.example(SalarySetupRules.SALARY_DAY_EXAMPLE),
                )
                SectionLabel(SalarySetupFormat.FROM_MONTH)
                PickBox(RateFormat.month(month.firstDay), PIcons.CalendarMonth, { picking = true }, Modifier.fillMaxWidth().testTag(SALARY_FROM_TAG))
                Hint(SalarySetupFormat.PAY_DAY_NOTE)
                Spacer(Modifier.height(Dimens.space6))
            }
            BottomAction(
                text = "Сохранить",
                enabled = day != null,
                onClick = {
                    val d = day ?: return@BottomAction
                    val base = Versions.activeIn(loaded, month) { it.scheme.validFrom }?.scheme
                    val scheme = base?.copy(validFrom = month.firstDay, salaryDay = d)
                        ?: SalarySetupRules.scheme(month.firstDay, PaySchemeKind.NONE, null, salaryDay = d)
                    scope.launch { settings.salary.saveScheme(month, scheme) }
                    onBack()
                    messages.show("Сохранено")
                },
            )
        }
        if (picking) DatePickerPanel(month.firstDay, { picking = false; monthText = it.yearMonth.toString() }, { picking = false })
    }
}

/**
 * Схема выплат с месяца (ТЗ 4.11): «Вся сумма, без аванса» у всех, «Официально с налогом 6,5 %» — только если
 * открыта у аккаунта; ожидаемый аванс — у схемы с официальной частью. Месяц — переход на новую схему; версия того же
 * месяца правится.
 */
@Composable
internal fun SchemeEditor(settings: SettingsRepository, open: Set<Feature>, today: LocalDate, messages: MessageState, scope: CoroutineScope, onBack: () -> Unit) {
    val schemes by remember(settings) { settings.salary.schemes }.collectAsState(initial = null)
    val loaded = schemes ?: return
    val current = Versions.activeIn(loaded, today.yearMonth) { it.scheme.validFrom }?.scheme
    val choices = SalarySetupRules.schemes(open)
    var picked by rememberSaveable { mutableStateOf(current?.kind?.takeIf { it in choices }?.name) }
    var monthText by rememberSaveable { mutableStateOf((if (current == null) YearMonth(today.year, 1) else today.yearMonth).toString()) }
    var advance by rememberSaveable { mutableStateOf(RateRules.moneyText(current?.advanceDefault)) }
    var advanceDay by rememberSaveable { mutableStateOf(current?.advanceDay?.toString() ?: "") }
    var picking by rememberSaveable { mutableStateOf(false) }
    val month = YearMonth.parse(monthText)
    val kind = picked?.let { PaySchemeKind.valueOf(it) }
    val withAdvance = kind != null && SalarySetupRules.hasAdvance(kind)
    val advanceProblem = if (withAdvance) RateRules.moneyProblem(advance) else null
    val advanceDayValue = SalarySetupRules.day(advanceDay)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(SalarySetupFormat.SCHEME, onBack = onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
                SectionLabel(SalarySetupFormat.SCHEME)
                ListCard {
                    choices.forEachIndexed { i, k ->
                        if (i > 0) RowDivider()
                        OptionRow(
                            SalarySetupFormat.scheme(k),
                            kind == k,
                            { picked = k.name },
                            Modifier.padding(horizontal = Dimens.space4).testTag(profileSchemeTag(k)),
                            subtitle = SalarySetupFormat.schemeNote(k),
                        )
                    }
                }
                if (withAdvance) {
                    Spacer(Modifier.height(Dimens.space4))
                    Field(
                        SalarySetupFormat.ADVANCE_DAY,
                        advanceDay,
                        { advanceDay = it },
                        error = if (advanceDay.isNotBlank()) SalarySetupRules.dayProblem(advanceDay) else null,
                        hint = SalarySetupFormat.ADVANCE_DAY_NOTE,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        tag = PROFILE_ADVANCE_DAY_TAG,
                        placeholder = RateFormat.example(SalarySetupRules.ADVANCE_DAY_EXAMPLE),
                    )
                    Spacer(Modifier.height(Dimens.space4))
                    Field(
                        SalarySetupFormat.ADVANCE,
                        advance,
                        { advance = it },
                        error = advanceProblem,
                        hint = SalarySetupFormat.ADVANCE_NOTE,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        tag = PROFILE_ADVANCE_TAG,
                        placeholder = "Необязательно",
                    )
                }
                SectionLabel(SalarySetupFormat.FROM_MONTH)
                PickBox(
                    RateFormat.month(month.firstDay),
                    PIcons.CalendarMonth,
                    { picking = true },
                    Modifier.fillMaxWidth().testTag(SALARY_FROM_TAG),
                )
                Hint(SalarySetupFormat.SCHEME_NOTE)
                Spacer(Modifier.height(Dimens.space6))
            }
            BottomAction(
                text = "Сохранить",
                enabled = kind != null && advanceProblem == null && (!withAdvance || advanceDayValue != null),
                onClick = {
                    val k = kind ?: return@BottomAction
                    // День зарплаты остаётся прежним: его меняет своя строка «Профиля».
                    val salaryDay = current?.salaryDay ?: SalarySetupRules.SALARY_DAY_EXAMPLE
                    val scheme = SalarySetupRules.scheme(month.firstDay, k, RateRules.money(advance), advanceDayValue, salaryDay)
                    scope.launch { settings.salary.saveScheme(month, scheme) }
                    onBack()
                    messages.show("Сохранено")
                },
            )
        }
        if (picking) DatePickerPanel(month.firstDay, { picking = false; monthText = it.yearMonth.toString() }, { picking = false })
    }
}

/** Типы для «Что считать в „будет“»: действующие и через кассу клуба — оплата напрямую считается отдельно (шаг 5.3с). */
internal fun forecastTypes(types: List<TrainingTypeEntity>): List<TrainingTypeEntity> = types.filter { !it.archived && !it.paidDirect }

/**
 * «Что считать в „будет“» (шаг 5.10в): выключатель у каждого типа, пишется сразу. Выключен — запланированные тренировки
 * типа не входят в «будет» дня и месяца; «Заработано», план и ступени не меняются. По умолчанию включены все.
 */
@Composable
internal fun ForecastTypesScreen(settings: SettingsRepository, scope: CoroutineScope, onBack: () -> Unit) {
    val types by remember(settings) { settings.types }.collectAsState(initial = null)
    val list = forecastTypes(types ?: return)
    Column(Modifier.fillMaxSize()) {
        TopBar(SalarySetupFormat.FORECAST, onBack = onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.space4)) {
            // Пояснение — над выключателями (просьба Дмитрия 14.11.2026): снятый тип не пропадает из «Заработано».
            Hint(SalarySetupFormat.FORECAST_INTRO)
            Hint(SalarySetupFormat.FORECAST_ON)
            Hint(SalarySetupFormat.FORECAST_OFF)
            Spacer(Modifier.height(Dimens.space4))
            ListCard {
                list.forEachIndexed { i, type ->
                    if (i > 0) RowDivider()
                    SwitchRow(
                        type.name,
                        type.inForecast,
                        { on -> scope.launch { settings.setInForecast(type.id, on) } },
                        Modifier.padding(horizontal = Dimens.space4).testTag(forecastTypeTag(type.id)),
                    )
                }
            }
            Hint(SalarySetupFormat.FORECAST_PLAN)
            Spacer(Modifier.height(Dimens.space6))
        }
    }
}
