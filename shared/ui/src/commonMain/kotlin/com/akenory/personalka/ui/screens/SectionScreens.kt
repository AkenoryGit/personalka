package com.akenory.personalka.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.calendar.CalendarTraining
import com.akenory.personalka.data.calendar.NoticeRow
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.clients.Followup
import com.akenory.personalka.data.clients.WaitRow
import com.akenory.personalka.data.groups.GroupRepository
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.prefs.MoneyPrivacy
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.about.AppTheme
import com.akenory.personalka.domain.cabinet.ConsentDue
import com.akenory.personalka.domain.calendar.ZoneKind
import com.akenory.personalka.domain.format.MonthResultFormat
import com.akenory.personalka.domain.money.SalarySetupRules
import com.akenory.personalka.domain.report.MonthResultRules
import com.akenory.personalka.ui.about.AboutScreen
import com.akenory.personalka.ui.about.AboutTools
import com.akenory.personalka.ui.calendar.CalendarScreen
import com.akenory.personalka.ui.clients.CabinetTools
import com.akenory.personalka.ui.clients.ClientFilter
import com.akenory.personalka.ui.clients.ClientListState
import com.akenory.personalka.ui.clients.ClientRoute
import com.akenory.personalka.ui.clients.ClientsScreen
import com.akenory.personalka.ui.clients.rememberClientListState
import com.akenory.personalka.ui.competitions.CompetitionRoute
import com.akenory.personalka.ui.competitions.CompetitionsScreen
import com.akenory.personalka.ui.components.FeelState
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.groups.GroupRoute
import com.akenory.personalka.ui.groups.GroupsScreen
import com.akenory.personalka.ui.home.HomeMoney
import com.akenory.personalka.ui.home.HomeScreen
import com.akenory.personalka.ui.home.HomeTodo
import com.akenory.personalka.ui.month.MonthResults
import com.akenory.personalka.ui.reconcile.ReconcileScreen
import com.akenory.personalka.ui.reconcile.Report1cResultScreen
import com.akenory.personalka.ui.reconcile.Report1cRoute
import com.akenory.personalka.ui.reminders.NotificationAccess
import com.akenory.personalka.ui.reminders.Reminders
import com.akenory.personalka.ui.reports.ReportsRoute
import com.akenory.personalka.ui.reports.ReportsScreen
import com.akenory.personalka.ui.salary.SalaryScreen
import com.akenory.personalka.ui.settings.BackupTools
import com.akenory.personalka.ui.settings.LookScreen
import com.akenory.personalka.ui.settings.SettingsRoute
import com.akenory.personalka.ui.settings.SettingsScreen
import com.akenory.personalka.ui.settings.SyncTools
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.ShellState
import com.akenory.personalka.ui.slots.SlotsRoute
import com.akenory.personalka.ui.slots.SlotsScreen
import com.akenory.personalka.ui.training.TrainingFormKey
import com.akenory.personalka.ui.training.VoiceInput
import com.akenory.personalka.ui.watch.WatchTools
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/**
 * Экраны разделов. С шага 1.5 — заготовки: заголовок и пустой экран с тем, в каком шаге раздел появится.
 * Каждый следующий шаг заменяет свою заготовку настоящим экраном: «Ещё → Настройки» — с шага 1.6,
 * «Клиенты» — с шага 1.7, «Ещё → Группы» — с шага 1.8, «Календарь» — с шага 1.9, «Главная» — с шага 1.16.
 *
 * @param now «сейчас» по клубу: от него сегодняшняя дата, возраст и ближайшие тренировки.
 * @param onForm открыть форму тренировки ([TrainingFormKey]): из календаря — новая на это время, из карточки
 *   тренировки — изменение (шаг 1.14); «Изменить» в окне зоны — форму
 *   дежурства или своего запрета (шаг 1.13а); из карточки клиента — новая с этим клиентом и «Изменить с даты…»
 *   его серии (шаг 1.13б); из «Настройки → Календарь» — свой запрет и дежурство (шаг 1.13г).
 * @param card открытая карточка тренировки в календаре (шаг 1.14); [onCard] — открыть или закрыть её.
 * @param backup резервная копия для «Настройки → Данные» (шаг 1.15); `null` — раздела нет.
 * @param account аккаунт на сервере для «Настройки → Данные → Аккаунт» (шаг 2.8а); `null` — строки нет.
 * @param sync синхронизация для «Ещё → Аккаунт → Сервер» (шаг 2.10а); `null` — раздела нет.
 * @param home тренировки «Главной» и [todos] — пункты «Нужно сделать» (шаг 1.16); [homeCard] — карточка, открытая
 *   с «Главной», [onHomeCard] — открыть или закрыть её.
 * @param calendarDay день, который «Главная» попросила открыть в «Календаре»; [onCalendarDay] — открыть его
 *   (раздел «Календарь» переключается) или `null` — день открыт.
 * @param calendarSearch открыт поиск по календарю (шаг 5.48б); [onCalendarSearch] — открыть или закрыть его.
 * @param onDiary открыть дневник тренировки (шаг 2.1) — экран поверх приложения.
 * @param followup «Без записи» (шаг 2.4) для «Клиентов»; [clientList] — поиск и фильтр их списка: пункт «Главной»
 *   открывает «Без записи»; [voice] — голосовой ввод в заметке листа ожидания.
 * @param cabinets ссылки кабинетов (шаг 2.13) — когда сервер подключён и «Кабинеты» открыты у аккаунта; `null` —
 *   ни раздела «Кабинеты» в настройках, ни кнопки «Кабинет» в карточке.
 * @param shareText системное «Поделиться» текстом: «Поделиться расчётом» с коллегой (шаг 3.8).
 * @param privacy скрыты ли суммы (шаг 5.52): глаз у «Денег» и календарь.
 * @param monthResults какой итог месяца уже видели (5.22, шаг 5.55), [monthPlace] — где он остаётся, [onMonthResult] —
 *   открыть карточку; `true` — с «Главной».
 * @param onNews открыть «Что нового» ещё раз (шаг 5.56): строка в «О приложении».
 */
@Composable
fun SectionScreen(
    section: Section,
    shell: ShellState,
    now: LocalDateTime,
    versionName: String,
    settings: SettingsRepository,
    clients: ClientRepository,
    groups: GroupRepository,
    calendar: CalendarRepository,
    prefs: DevicePrefs,
    messages: MessageState,
    scope: CoroutineScope,
    onForm: (String) -> Unit,
    card: String? = null,
    onCard: (String?) -> Unit = {},
    backup: BackupTools? = null,
    account: AccountRepository? = null,
    sync: SyncTools? = null,
    home: List<CalendarTraining> = emptyList(),
    todos: List<HomeTodo> = emptyList(),
    notices: List<NoticeRow> = emptyList(),
    consents: List<ConsentDue> = emptyList(),
    onConsentDone: ((ConsentDue, Boolean) -> Unit)? = null,
    homeCard: String? = null,
    onHomeCard: (String?) -> Unit = {},
    calendarDay: LocalDate? = null,
    onCalendarDay: (LocalDate?) -> Unit = {},
    calendarSearch: Boolean = false,
    onCalendarSearch: (Boolean) -> Unit = {},
    onDiary: (String) -> Unit = {},
    followup: Followup = Followup.EMPTY,
    clientList: ClientListState = rememberClientListState(),
    reminders: Reminders? = null,
    watch: WatchTools? = null,
    notifications: NotificationAccess? = null,
    voice: VoiceInput? = null,
    waiting: List<WaitRow> = emptyList(),
    cabinets: CabinetTools? = null,
    shareText: ((String) -> Unit)? = null,
    advanceAsk: Boolean = false,
    onAdvanceAsk: (Boolean) -> Unit = {},
    onTour: () -> Unit = {},
    theme: AppTheme = AppTheme.SYSTEM,
    onTheme: (AppTheme) -> Unit = {},
    about: AboutTools? = null,
    feel: FeelState = remember { FeelState(prefs) },
    privacy: MoneyPrivacy = remember { MoneyPrivacy(prefs) },
    monthResults: MonthResults = remember { MonthResults(prefs) },
    monthPlace: String = MonthResultFormat.IN_SALARY,
    onMonthResult: (YearMonth, Boolean) -> Unit = { _, _ -> },
    onNews: () -> Unit = {},
) {
    // Суммы скрыты (шаг 5.52): один глаз на «Главную» и календарь.
    val hideMoney by privacy.hidden.collectAsState()
    // «Кабинет» в карточке — только при включённых кабинетах (5.9); раздел «Кабинеты» в настройках — чтобы их включить.
    val cabinetsOn by remember(settings) { settings.cabinetsEnabled }.collectAsState(initial = false)
    val openClient: (String) -> Unit = { id ->
        shell.select(Section.CLIENTS)
        shell.open(ClientRoute.card(id))
    }
    // Имя в карточке тренировки: «Назад» из карточки клиента возвращает в ту же тренировку, она остаётся открытой.
    val openClientLinked: (String) -> Unit = { id -> shell.openLinked(Section.CLIENTS, ClientRoute.card(id)) }
    val openGroup: (String) -> Unit = { id ->
        shell.select(Section.MORE)
        shell.open(GroupRoute.card(id))
    }
    val openSlots: (String) -> Unit = { route ->
        shell.select(Section.MORE)
        shell.reset(route)
    }
    when (section) {
        Section.HOME -> {
            // «Деньги» (5.2, шаг 3.9): текущий месяц тем же расчётом, что «Зарплата»; читается, только пока «Главная» открыта.
            val schemes by remember(settings) { settings.salary.schemes }.collectAsState(initial = null)
            // Строка дежурств в «Деньгах» (шаг 5.44) — по выключателю в «Профиле».
            val dutyOnHome by remember(settings) { settings.salary.dutyOnHome }.collectAsState(initial = false)
            // «Сейчас» — потоком (шаг 5.3ш): прогноз дня узнаёт, что группа началась, без нового чтения базы.
            val nowFlow = remember { MutableStateFlow(now) }
            LaunchedEffect(now) { nowFlow.value = now }
            val month by remember(settings, now.date) { settings.months.month(now.date.yearMonth, now.date, nowFlow) }.collectAsState(initial = null)
            // Именинники (шаг 3.9р) — тоже только пока «Главная» открыта.
            val birthdays by remember(clients, now.date) { clients.birthdays(now.date) }.collectAsState(initial = emptyList())
            // Итог прошлого месяца (5.22, шаг 5.55): с 1-го по 10-е, пока его не открыли и не смахнули.
            val offered = MonthResultRules.offered(now.date, monthResults.seen)
            val monthResult by remember(settings, offered, now.date) {
                offered?.let { settings.reports.monthResult(it, now.date) } ?: flowOf(null)
            }.collectAsState(initial = null)
            val loadedSchemes = schemes
            val money = when {
                loadedSchemes == null -> null
                SalarySetupRules.needed(loadedSchemes) -> HomeMoney.NotSet
                else -> month?.takeIf { it.view.month == now.date.yearMonth }?.let { HomeMoney.Month(it.view, duties = dutyOnHome) }
            }
            HomeScreen(
            calendar = calendar,
            trainings = home,
            todos = todos,
            now = now,
            messages = messages,
            scope = scope,
            card = homeCard,
            onCard = onHomeCard,
            onDay = { date -> onCalendarDay(date) },
            onBackup = {
                shell.select(Section.MORE)
                shell.reset(SettingsRoute.DATA)
            },
            onNoBooking = {
                clientList.filter = ClientFilter.NO_BOOKING
                shell.selectRoot(Section.CLIENTS)
            },
            onReconcile = {
                shell.select(Section.MORE)
                shell.reset(MoreItem.RECONCILE.route)
            },
            // «Собрать к …» (шаг 5.42): «Назад» из соревнования возвращает на «Главную».
            onCompetition = { id -> shell.openLinked(Section.MORE, CompetitionRoute.owing(id)) },
            onEdit = { id -> onForm(TrainingFormKey.edit(id)) },
            onClient = openClientLinked,
            onClientInfo = { id ->
                onHomeCard(null)
                shell.select(Section.CLIENTS)
                shell.open(ClientRoute.info(id))
            },
            onGroup = { id ->
                onHomeCard(null)
                openGroup(id)
            },
            onDiary = onDiary,
            money = money,
            onSalary = { shell.selectRoot(Section.SALARY) },
            onAdvance = {
                onAdvanceAsk(true)
                shell.selectRoot(Section.SALARY)
            },
            notices = notices,
            birthdays = birthdays,
            clients = clients,
            groups = groups,
            onForm = onForm,
            consents = consents,
            onConsentDone = onConsentDone,
            hideMoney = hideMoney,
            onHideMoney = privacy::change,
            monthResult = monthResult?.takeIf { it.month == offered && it.ready },
            onMonthResult = { onMonthResult(it, true) },
            onHideMonthResult = { closed ->
                val before = monthResults.see(closed)
                messages.showUndo(MonthResultFormat.hidden(closed, monthPlace)) { monthResults.restore(before) }
            },
        )
        }
        Section.CALENDAR -> {
            // Деньги по дням (шаг 5.10г): только при настроенной зарплате — иначе считать нечего.
            val calendarSchemes by remember(settings) { settings.salary.schemes }.collectAsState(initial = null)
            val salaryReady = calendarSchemes?.let { !SalarySetupRules.needed(it) } == true
            CalendarScreen(
                calendar = calendar,
                prefs = prefs,
                now = now,
                messages = messages,
                scope = scope,
                card = card,
                onCard = onCard,
                onEdit = { id -> onForm(TrainingFormKey.edit(id)) },
                // Карточка клиента или группы открывается в своём разделе; при группе карточка тренировки закрывается.
                onClient = openClientLinked,
                onGroup = { id ->
                    onCard(null)
                    openGroup(id)
                },
                onCreate = { start -> onForm(TrainingFormKey.new(start)) },
                onEditZone = { zone ->
                    onForm(if (zone.kind == ZoneKind.DUTY) TrainingFormKey.edit(zone.id) else TrainingFormKey.restriction(zone.blockId, zone.date))
                },
                goTo = calendarDay,
                onWent = { onCalendarDay(null) },
                onDiary = onDiary,
                onSlots = { openSlots(SlotsRoute.ROOT) },
                salary = settings.months.takeIf { salaryReady },
                search = calendarSearch,
                onSearch = onCalendarSearch,
                hideMoney = hideMoney,
                onHideMoney = privacy::change,
            )
        }
        Section.CLIENTS -> ClientsScreen(shell, clients, calendar.forms, messages, scope, now, onForm, followup, clientList, voice, waiting, cabinets?.takeIf { cabinetsOn }, onFindTime = { id ->
            openSlots(SlotsRoute.forWait(id))
        }, onReport = { id ->
            // «⋮ → Отчёт» из карточки клиента (5.15, шаг 5.3к): «Назад» ведёт в «Отчёты» на вкладку «Тренировки».
            shell.select(Section.MORE)
            shell.reset(ReportsRoute.ROOT)
            shell.open(ReportsRoute.forClient(id))
        }, onCompetition = { id -> shell.openLinked(Section.MORE, CompetitionRoute.card(id)) })
        Section.SALARY -> SalaryScreen(
            settings, account, now.date, messages, scope, shareText, advanceAsk, { onAdvanceAsk(false) }, { openSlots(SlotsRoute.ROOT) },
            onMonthResult = { onMonthResult(it, false) },
        ) {
            shell.select(Section.MORE)
            shell.reset(SettingsRoute.RATES)
        }
        Section.MORE -> {
            val coCoaching by remember(settings) { settings.salary.coCoaching }.collectAsState(initial = false)
            val helperUrl = account?.account?.collectAsState()?.value?.helperUrl
            val items = MoreItem.entries.filter { item ->
                when (item) {
                    MoreItem.COLLEAGUES -> coCoaching
                    MoreItem.CABINETS -> cabinets != null
                    MoreItem.ACCOUNT -> account != null && backup != null
                    MoreItem.HELPER -> helperUrl != null
                    MoreItem.BACKUP -> backup != null
                    else -> true
                }
            }
            MoreScreen(shell, items, moreValues(settings, calendar, now.date, theme, feel), onTour) { route, onBack ->
            when {
                route == MoreItem.ABOUT.route -> AboutScreen(versionName, about, shareText, messages, scope, onBack, onNews)
                route == SettingsRoute.LOOK -> LookScreen(theme, onTheme, feel, onBack)
                SettingsRoute.isSettings(route) -> SettingsScreen(route, shell, settings, calendar, now, messages, scope, onForm, onBack, backup, reminders, notifications, account, sync, cabinets != null, watch)
                GroupRoute.isGroups(route) -> GroupsScreen(route, shell, groups, clients, settings, messages, scope, now, onBack)
                CompetitionRoute.isCompetitions(route) -> CompetitionsScreen(route, shell, clients, messages, scope, now, onBack, shareText)
                route == MoreItem.RECONCILE.route -> ReconcileScreen(settings, now.date, messages, scope, onBack, shareText, backup?.files) { id ->
                    shell.open(Report1cRoute.of(id))
                }
                ReportsRoute.isReports(route) -> ReportsScreen(
                    reports = settings.reports,
                    calendar = calendar,
                    now = now,
                    messages = messages,
                    scope = scope,
                    onBack = onBack,
                    shareText = shareText,
                    onEdit = { id -> onForm(TrainingFormKey.edit(id)) },
                    onClient = openClientLinked,
                    onGroup = openGroup,
                    onDiary = onDiary,
                    initialClient = ReportsRoute.clientOf(route),
                    prefs = prefs,
                    files = backup?.files,
                    onMonthResult = { onMonthResult(it, false) },
                )
                SlotsRoute.isSlots(route) -> SlotsScreen(calendar, prefs, now, messages, onBack, onForm, shareText, SlotsRoute.waitOf(route))
                Report1cRoute.idOf(route) != null -> Report1cResultScreen(settings.report1c, Report1cRoute.idOf(route)!!, messages, scope, onBack, shareText)
            }
        }
        }
    }
}
