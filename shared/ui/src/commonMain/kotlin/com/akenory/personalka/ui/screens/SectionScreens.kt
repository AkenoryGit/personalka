package com.akenory.personalka.ui.screens

import com.akenory.personalka.ui.theme.raised
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.theme.PlaceColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.calendar.CalendarTraining
import com.akenory.personalka.data.calendar.NoticeRow
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.clients.Followup
import com.akenory.personalka.data.clients.WaitRow
import com.akenory.personalka.data.groups.GroupRepository
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.cabinet.ConsentDue
import com.akenory.personalka.domain.calendar.ZoneKind
import com.akenory.personalka.domain.format.CompetitionFormat
import com.akenory.personalka.domain.format.HelperFormat
import com.akenory.personalka.domain.format.MoreFormat
import com.akenory.personalka.domain.format.ReportFormat
import com.akenory.personalka.domain.format.TourFormat
import com.akenory.personalka.domain.money.SalarySetupRules
import com.akenory.personalka.ui.calendar.CalendarScreen
import com.akenory.personalka.ui.clients.CabinetTools
import com.akenory.personalka.ui.clients.ClientFilter
import com.akenory.personalka.ui.clients.ClientListState
import com.akenory.personalka.ui.clients.ClientRoute
import com.akenory.personalka.ui.clients.ClientsScreen
import com.akenory.personalka.ui.clients.rememberClientListState
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.competitions.CompetitionRoute
import com.akenory.personalka.ui.competitions.CompetitionsScreen
import com.akenory.personalka.ui.groups.GroupRoute
import com.akenory.personalka.ui.groups.GroupsScreen
import com.akenory.personalka.ui.home.HomeMoney
import com.akenory.personalka.ui.home.HomeScreen
import com.akenory.personalka.ui.home.HomeTodo
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.reconcile.ReconcileScreen
import com.akenory.personalka.ui.reconcile.Report1cResultScreen
import com.akenory.personalka.ui.reconcile.Report1cRoute
import com.akenory.personalka.ui.reminders.NotificationAccess
import com.akenory.personalka.ui.reminders.Reminders
import com.akenory.personalka.ui.reports.ReportsRoute
import com.akenory.personalka.ui.reports.ReportsScreen
import com.akenory.personalka.ui.salary.SalaryScreen
import com.akenory.personalka.ui.settings.BackupTools
import com.akenory.personalka.ui.settings.CABINETS_ROW_TAG
import com.akenory.personalka.ui.settings.CALENDAR_ROW_TAG
import com.akenory.personalka.ui.settings.COLLEAGUES_ROW_TAG
import com.akenory.personalka.ui.settings.DATA_ROW_TAG
import com.akenory.personalka.ui.settings.EXPORTS_ROW_TAG
import com.akenory.personalka.ui.settings.HELPER_ROW_TAG
import com.akenory.personalka.ui.settings.PLACES_ROW_TAG
import com.akenory.personalka.ui.settings.PROFILE_ROW_TAG
import com.akenory.personalka.ui.settings.RATES_ROW_TAG
import com.akenory.personalka.ui.settings.REMINDERS_ROW_TAG
import com.akenory.personalka.ui.settings.SERVER_ROW_TAG
import com.akenory.personalka.ui.settings.SettingsRoute
import com.akenory.personalka.ui.settings.SettingsScreen
import com.akenory.personalka.ui.settings.SyncTools
import com.akenory.personalka.ui.shell.LocalWide
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.ShellState
import com.akenory.personalka.ui.shell.TopBar
import com.akenory.personalka.ui.slots.SlotsRoute
import com.akenory.personalka.ui.about.AboutScreen
import com.akenory.personalka.ui.about.AboutTools
import com.akenory.personalka.domain.about.AppTheme
import com.akenory.personalka.domain.format.AboutFormat
import com.akenory.personalka.ui.slots.SlotsScreen
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.training.TrainingFormKey
import com.akenory.personalka.ui.training.VoiceInput
import com.akenory.personalka.ui.watch.WatchTools
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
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
) {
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
            )
        }
        Section.CLIENTS -> ClientsScreen(shell, clients, calendar.forms, messages, scope, now, onForm, followup, clientList, voice, waiting, cabinets?.takeIf { cabinetsOn }, onFindTime = { id ->
            openSlots(SlotsRoute.forWait(id))
        }, onReport = { id ->
            // «⋮ → Отчёт» из карточки клиента (5.15, шаг 5.3к): «Назад» ведёт в «Отчёты» на вкладку «Тренировки».
            shell.select(Section.MORE)
            shell.reset(ReportsRoute.ROOT)
            shell.open(ReportsRoute.forClient(id))
        })
        Section.SALARY -> SalaryScreen(settings, account, now.date, messages, scope, shareText, advanceAsk, { onAdvanceAsk(false) }, { openSlots(SlotsRoute.ROOT) }) {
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
                    MoreItem.BACKUP, MoreItem.EXPORTS -> backup != null
                    else -> true
                }
            }
            MoreScreen(shell, items, onTour) { route, onBack ->
            when {
                route == MoreItem.ABOUT.route -> AboutScreen(versionName, theme, onTheme, about, shareText, messages, scope, onBack)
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
                )
                SlotsRoute.isSlots(route) -> SlotsScreen(calendar, prefs, now, messages, onBack, onForm, shareText, SlotsRoute.waitOf(route))
                Report1cRoute.idOf(route) != null -> Report1cResultScreen(settings.report1c, Report1cRoute.idOf(route)!!, messages, scope, onBack, shareText)
            }
        }
        }
    }
}

/** Группы пунктов «Ещё» (шаг 3.15а): что делаю, как устроена работа, где данные. */
enum class MoreGroup(val title: String) {
    WORK(MoreFormat.WORK),
    SETUP(MoreFormat.SETUP),
    DATA(MoreFormat.DATA),
    HELP(TourFormat.HELP),
}

/**
 * Пункты «Ещё» (ТЗ 5.1, 5.16) по порядку на экране. Экран в стопке раздела называется [route], под названием —
 * [note]: что внутри (шаг 3.15а, «Настроек» отдельным пунктом больше нет). [tag] у бывших строк «Настроек» прежний.
 */
enum class MoreItem(
    val route: String,
    val title: String,
    val note: String,
    val icon: ImageVector,
    val group: MoreGroup,
    val tag: String = "more-$route",
) {
    // У «Групп» с шага 1.8 свой экран (ui/groups).
    GROUPS(GroupRoute.LIST, MoreFormat.GROUPS, MoreFormat.GROUPS_NOTE, PIcons.Groups, MoreGroup.WORK),
    // «Соревнования» (5.21, шаг 5.39) — свой экран (ui/competitions): кто едет, что собрать, заявка и итоги.
    COMPETITIONS(CompetitionRoute.LIST, CompetitionFormat.TITLE, CompetitionFormat.MORE_NOTE, PIcons.Trophy, MoreGroup.WORK),
    // «Свободные слоты» (4.13, 5.13, шаг 4.3) — свой экран (ui/slots).
    SLOTS(SlotsRoute.ROOT, MoreFormat.SLOTS, MoreFormat.SLOTS_NOTE, PIcons.EventAvailable, MoreGroup.WORK),
    // «Сверки» (5.14, шаг 3.9в) — свой экран (ui/reconcile): месяц зарплаты, дежурства, с шага 4.2 — отчёт 1С.
    RECONCILE("reconcile", MoreFormat.RECONCILE, MoreFormat.RECONCILE_NOTE, PIcons.FactCheck, MoreGroup.WORK),
    // «Отчёты» (5.15, шаг 5.3и) — свой экран (ui/reports): сколько тренировок проведено, отменено и списано.
    REPORTS(ReportsRoute.ROOT, ReportFormat.TITLE, ReportFormat.MORE_NOTE, PIcons.BarChart, MoreGroup.WORK),
    VACATION(SettingsRoute.VACATION, MoreFormat.VACATION, MoreFormat.VACATION_NOTE, PIcons.EventBusy, MoreGroup.WORK),
    PROFILE(SettingsRoute.PROFILE, MoreFormat.PROFILE, MoreFormat.PROFILE_NOTE, PIcons.Person, MoreGroup.SETUP, PROFILE_ROW_TAG),
    PLACES(SettingsRoute.PLACES, MoreFormat.PLACES, MoreFormat.PLACES_NOTE, PIcons.LocationOn, MoreGroup.SETUP, PLACES_ROW_TAG),
    RATES(SettingsRoute.RATES, MoreFormat.RATES, MoreFormat.RATES_NOTE, PIcons.CurrencyRuble, MoreGroup.SETUP, RATES_ROW_TAG),
    // Только с совместным ведением групп (5.16, шаг 3.7г).
    COLLEAGUES(SettingsRoute.COLLEAGUES, MoreFormat.COLLEAGUES, MoreFormat.COLLEAGUES_NOTE, PIcons.Handshake, MoreGroup.SETUP, COLLEAGUES_ROW_TAG),
    CALENDAR(SettingsRoute.CALENDAR, MoreFormat.CALENDAR, MoreFormat.CALENDAR_NOTE, PIcons.CalendarMonth, MoreGroup.SETUP, CALENDAR_ROW_TAG),
    REMINDERS(SettingsRoute.REMINDERS, MoreFormat.REMINDERS, MoreFormat.REMINDERS_NOTE, PIcons.Notifications, MoreGroup.SETUP, REMINDERS_ROW_TAG),
    // Только когда сервер подключён и «Кабинеты» открыты у аккаунта (шаг 2.13).
    CABINETS(SettingsRoute.CABINETS, MoreFormat.CABINETS, MoreFormat.CABINETS_NOTE, PIcons.Link, MoreGroup.SETUP, CABINETS_ROW_TAG),
    ACCOUNT(SettingsRoute.SERVER, MoreFormat.ACCOUNT, MoreFormat.ACCOUNT_NOTE, PIcons.Cloud, MoreGroup.DATA, SERVER_ROW_TAG),
    // Только у кого подключение открыто: его адрес приходит с сервера вместе с аккаунтом.
    HELPER(SettingsRoute.HELPER, HelperFormat.TITLE, HelperFormat.NOTE, PIcons.Chat, MoreGroup.DATA, HELPER_ROW_TAG),
    BACKUP(SettingsRoute.DATA, MoreFormat.BACKUP, MoreFormat.BACKUP_NOTE, PIcons.Save, MoreGroup.DATA, DATA_ROW_TAG),
    EXPORTS(SettingsRoute.EXPORTS, MoreFormat.EXPORTS, MoreFormat.EXPORTS_NOTE, PIcons.Download, MoreGroup.DATA, EXPORTS_ROW_TAG),
    // Знакомство с приложением (5.18, шаг 5.3б): своего экрана нет — пункт запускает знакомство заново.
    TOUR("tour", TourFormat.MORE_ITEM, TourFormat.MORE_NOTE, PIcons.Info, MoreGroup.HELP),
    // «О приложении» (5.16, шаг 5.33): тема, версия, обновление, журнал ошибок.
    ABOUT("about", AboutFormat.TITLE, AboutFormat.NOTE, PIcons.Settings, MoreGroup.HELP),
}

internal fun moreRowTag(item: MoreItem) = item.tag

/** Цвет квадратика значка в «Ещё» (шаг 5.11г): работа — цветами, настройки и данные — нейтральные. */
private val MoreItem.place: PlaceColor?
    get() = when (this) {
        MoreItem.GROUPS, MoreItem.RATES -> PlaceColor.GREEN
        MoreItem.SLOTS, MoreItem.PLACES -> PlaceColor.BLUE
        MoreItem.RECONCILE -> PlaceColor.BROWN
        MoreItem.REPORTS -> PlaceColor.PINK
        MoreItem.COMPETITIONS -> PlaceColor.INDIGO
        MoreItem.VACATION -> PlaceColor.AMBER
        MoreItem.CALENDAR, MoreItem.REMINDERS -> PlaceColor.INDIGO
        else -> null
    }

/**
 * «Ещё»: на узком экране — список, пункт открывается поверх с «Назад»; на широком — список слева
 * и открытый пункт справа (ТЗ 5.1). У пункта бывают вложенные экраны («Места и типы» → тип,
 * «Ставки» → ставка типа): справа виден верхний, «Назад» ведёт к предыдущему.
 *
 * Открытый экран при сложении и разложении стоит на одном месте дерева — в правой части ряда, а список
 * слева то появляется, то нет. Поэтому форма с недописанным текстом переживает сложение, как и прокрутка
 * списка, поднятая над веткой «широкий / узкий».
 */
@Composable
private fun MoreScreen(
    shell: ShellState,
    items: List<MoreItem>,
    onTour: () -> Unit,
    detail: @Composable (route: String, onBack: (() -> Unit)?) -> Unit,
) {
    val wide = LocalWide.current
    val listScroll = rememberScrollState()
    val stack = shell.stack(Section.MORE)
    val root = MoreItem.entries.firstOrNull { it.route == stack.firstOrNull() }
    val top = stack.lastOrNull()
    val back: () -> Unit = { shell.back() }

    Row(Modifier.fillMaxSize()) {
        if (wide || top == null) {
            MoreList(
                items = items,
                selected = root,
                scroll = listScroll,
                onOpen = {
                    when {
                        it == MoreItem.TOUR -> onTour()
                        wide -> shell.reset(it.route)
                        else -> shell.open(it.route)
                    }
                },
                modifier = if (wide) Modifier.width(360.dp).fillMaxHeight() else Modifier.weight(1f).fillMaxHeight(),
            )
            if (wide) VerticalDivider(thickness = 1.dp, color = PersonalkaTheme.colors.divider)
        }
        if (top != null) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                // На широком у первого экрана пункта «Назад» нет: список и так слева.
                detail(top, if (!wide || stack.size > 1) back else null)
            }
        }
    }
}

@Composable
private fun MoreList(
    items: List<MoreItem>,
    selected: MoreItem?,
    scroll: ScrollState,
    onOpen: (MoreItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalkaTheme.colors
    Column(modifier.verticalScroll(scroll)) {
        TopBar(MoreFormat.TITLE)
        // Шаг 5.11г: пункты группы — одной карточкой, значок в цветном квадратике, без пояснений под названием
        // (пояснение осталось подписью для экранного диктора).
        items.groupBy { it.group }.forEach { (group, rows) ->
            Text(
                text = group.title,
                modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
            // Шаг 5.14: группы «Ещё» — на уровне «сверху».
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().raised(MaterialTheme.shapes.large, colors, elevation = 4).background(colors.surface)) {
                rows.forEachIndexed { i, item ->
                    val isSelected = item == selected
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 66.dp), thickness = 1.dp, color = colors.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            // Шаг 5.16: выбранная строка — вдавленная, а не плоская серая.
                            .then(if (isSelected) Modifier.insetLevel(MaterialTheme.shapes.medium, colors) else Modifier)
                            .clickable(role = Role.Button) { onOpen(item) }
                            .semantics { this.selected = isSelected; contentDescription = item.title + ". " + item.note }
                            .testTag(moreRowTag(item))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val tint = item.place?.tone(colors.isDark)
                        Box(
                            Modifier.size(36.dp).then(if (tint != null) Modifier.raised(RoundedCornerShape(10.dp), colors, elevation = 2).background(tint.block(2)) else Modifier.insetLevel(RoundedCornerShape(10.dp), colors)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(item.icon, contentDescription = null, tint = tint?.text ?: colors.text, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(item.title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = colors.text)
                        Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted)
                    }
                }
            }
        }
        // Версия — в «О приложении» (шаг 5.33); снизу — только отступ над плавающей панелью.
        Spacer(Modifier.height(16.dp))
    }
}
