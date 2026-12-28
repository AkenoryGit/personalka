package com.akenory.personalka.ui.home

import com.akenory.personalka.domain.report.MonthResult
import com.akenory.personalka.ui.month.MonthOfferBlock
import com.akenory.personalka.ui.theme.Motion
import com.akenory.personalka.ui.components.rollingAmount
import com.akenory.personalka.ui.components.motionSpec
import com.akenory.personalka.ui.components.toggle
import com.akenory.personalka.ui.theme.PlaceGradient
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.theme.AuroraColors
import com.akenory.personalka.ui.theme.raised
import androidx.compose.runtime.LaunchedEffect
import com.akenory.personalka.ui.components.insetWell
import com.akenory.personalka.ui.components.LocalTilt
import kotlinx.coroutines.flow.conflate
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.backup.BackupState
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.calendar.CalendarTraining
import com.akenory.personalka.data.calendar.NoticeRow
import com.akenory.personalka.data.clients.Birthday
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.clients.ConfirmVisit
import com.akenory.personalka.data.clients.Followup
import com.akenory.personalka.data.clients.WaitRow
import com.akenory.personalka.data.db.entity.ReconciliationItemEntity
import com.akenory.personalka.data.groups.AbsentMember
import com.akenory.personalka.data.groups.GroupRepository
import com.akenory.personalka.data.money.SptWaiting
import com.akenory.personalka.data.training.MissingDiary
import com.akenory.personalka.data.training.TrainingCard
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.cabinet.ConsentDue
import com.akenory.personalka.domain.client.ClientName
import com.akenory.personalka.domain.competition.Collecting
import com.akenory.personalka.domain.format.CabinetLinkFormat
import com.akenory.personalka.domain.format.CalendarFormat
import com.akenory.personalka.domain.format.CalendarSettingsFormat
import com.akenory.personalka.domain.format.ClientFormat
import com.akenory.personalka.domain.format.CompetitionFormat
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.FollowupFormat
import com.akenory.personalka.domain.format.GroupFormat
import com.akenory.personalka.domain.format.HomeFormat
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.format.MoneyFormat
import com.akenory.personalka.domain.format.ReconcileFormat
import com.akenory.personalka.domain.format.ReliabilityFormat
import com.akenory.personalka.domain.format.SptFormat
import com.akenory.personalka.domain.format.SyncFormat
import com.akenory.personalka.domain.format.TrainingCardFormat
import com.akenory.personalka.domain.format.WaitFormat
import com.akenory.personalka.domain.home.HomeRules
import com.akenory.personalka.domain.home.HomeSlot
import com.akenory.personalka.domain.home.TodoKind
import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.restriction.OverdueReminder
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.ReconcileResolution
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.money.AdvanceState
import com.akenory.personalka.domain.money.MonthPeriod
import com.akenory.personalka.domain.money.PlanPace
import com.akenory.personalka.domain.money.SalaryMonth
import com.akenory.personalka.domain.money.SalaryPlan
import com.akenory.personalka.domain.report1c.Reconcile1cRules
import com.akenory.personalka.domain.training.CardAction
import com.akenory.personalka.domain.training.DiaryRules
import com.akenory.personalka.domain.training.StatusRules
import com.akenory.personalka.domain.training.TrainingTime
import com.akenory.personalka.ui.calendar.COPIED
import com.akenory.personalka.ui.calendar.EntryRow
import com.akenory.personalka.ui.components.Tile
import com.akenory.personalka.ui.components.TileRow
import com.akenory.personalka.ui.components.Tone
import com.akenory.personalka.ui.components.ToneCard
import com.akenory.personalka.ui.components.cardTone
import com.akenory.personalka.ui.components.doneTone
import com.akenory.personalka.ui.components.neutralTone
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.Note
import com.akenory.personalka.ui.components.PrimaryButton
import com.akenory.personalka.ui.components.SecondaryButton
import com.akenory.personalka.ui.components.fit
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.shell.LocalWide
import com.akenory.personalka.ui.shell.TopBar
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.PlaceColor
import com.akenory.personalka.ui.theme.tabular
import com.akenory.personalka.ui.tour.TourTarget
import com.akenory.personalka.ui.tour.tourTarget
import com.akenory.personalka.ui.training.TrainingCardHost
import com.akenory.personalka.ui.training.TrainingCardKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus

internal const val NEAREST_TAG = "home-nearest"
internal const val NEAREST_OPEN_TAG = "home-nearest-open"
internal const val NEAREST_DONE_TAG = "home-nearest-done"
internal const val NEAREST_DIARY_TAG = "home-nearest-diary"
internal const val LATER_TAG = "home-later"
internal fun laterRowTag(id: String) = "home-later-$id"
internal const val NEXT_TAG = "home-next"
internal const val TODO_TAG = "home-todo"
internal const val PAST_TAG = "home-past"
internal const val TOMORROW_TAG = "home-tomorrow"
internal const val MONEY_TAG = "home-money"
internal const val BIRTHDAYS_TAG = "home-birthdays"
internal fun birthdayTag(id: String) = "home-birthday-$id"
internal const val MONEY_SETUP_TAG = "home-money-setup"
internal const val MONEY_EYE_TAG = "home-money-eye"
internal const val MONEY_TODAY_TAG = "home-money-today"
internal const val MONEY_MONTH_TAG = "home-money-month"
internal const val MONEY_INFO_TAG = "home-money-info"
internal const val MONEY_PT_TAG = "home-money-pt"
internal const val MONEY_CANCEL_TAG = "home-money-cancel"
internal const val MONEY_NOTE_TAG = "home-money-note"
internal const val MONEY_TIER_TAG = "home-money-tier"
internal const val MONEY_DUTY_TAG = "home-money-duty"
internal fun todoTag(kind: TodoKind) = "home-todo-${kind.name.lowercase()}"
internal fun dayRowTag(id: String) = "home-day-$id"

/** С этой ширины «Главная» на разложенном — в две колонки: день и блоки. */
private val TWO_COLUMNS_FROM = 560.dp

/** Место под «+» внизу ленты: последний пункт не уходит под кнопку. */
private val FAB_SPACE = 88.dp

/**
 * Пункт «Нужно сделать» (5.2): значок, текст, подпись, число справа ([count]; `null` — без числа). [trainingId] — что
 * открыть: группу без отметки — её карточку, «Без дневника» — дневник самой ранней; у пункта про копию — `null`,
 * он ведёт в «Настройки → Данные». [clientId] — карточка клиента: «Удалить данные клиента» — с ближайшим сроком.
 */
data class HomeTodo(
    val kind: TodoKind,
    val title: String,
    val note: String,
    val count: Int?,
    val trainingId: String? = null,
    val clientId: String? = null,
    /** Карточка группы: «Не ходят в группу» (шаг 3.9у) — группа первого ребёнка. */
    val groupId: String? = null,
    /** «Собрать к …» (шаг 5.42) — карточка соревнования сразу с теми, кто не сдал. */
    val competitionId: String? = null,
)

internal fun CalendarTraining.slot() = HomeSlot(id, start, durationMin, group, cancelled, marked)

/**
 * Карточка «Деньги» (5.2, шаг 3.9): [NotSet] — зарплата не настроена, «Настроить зарплату» (5.18); [Month] — текущий
 * месяц тем же расчётом, что вкладка «Месяц» «Зарплаты». [Month.duties] — строка дежурств внизу карточки (шаг 5.44,
 * «Профиль → Зарплата → Дежурства на „Главной“»).
 */
sealed interface HomeMoney {
    data object NotSet : HomeMoney

    data class Month(val view: SalaryMonth, val duties: Boolean = false) : HomeMoney
}

/** Синхронизация для «Нужно сделать»: сервер подключён; [late] — изменения ждут отправки больше суток (5.2). */
data class SyncTodo(val late: Boolean, val lastSync: LocalDateTime?)

/**
 * Пункты «Нужно сделать» в порядке ТЗ 5.2. С шага 1.16 — группы без отметки и копия (в режиме «Только телефон»),
 * с шага 2.1 — «Без дневника» ([noDiary] — `DiaryRepository.missing`), с шага 2.4 — клиенты без записи ([followup]),
 * с шага 2.4б — освободившееся время листа ожидания ([waiting]), с шага 3.9х — его «Пора записать», с шага 2.10а — [sync]: сервер подключён — вместо
 * копии «Изменения не отправлены больше суток»; с шага 2.13а — отозванные согласия ([consents] —
 * `CabinetRepository.due`); с шага 3.7а — СПТ, ждущие покупки ([spt] — `SptRepository.waiting`); с шага 3.9 — аванс
 * ([advance] — `SalaryRepository.advance`): с дня аванса, пока сумма не введена; с шага 3.12 — кого предупредить
 * об отпуске ([notices] — `CalendarSettingsRepository.notices`); с шага 3.9у — кто не ходит в группу 30 дней
 * ([absent] — `GroupRepository.absent`); с шага 3.14 — «Уточнить, придёт ли» ([confirm] — `ClientReliability.confirm`); с шага 5.42 —
 * «Собрать к …» ([competitions] — `CompetitionRepository.collecting`), у каждого соревнования свой пункт. [backup] `null` — раздела копии нет
 * (тесты). Их число —
 * счётчик дел на значке «Главной».
 */
fun homeTodos(
    trainings: List<CalendarTraining>,
    backup: BackupState?,
    now: LocalDateTime,
    noDiary: List<MissingDiary> = emptyList(),
    followup: Followup = Followup.EMPTY,
    waiting: List<WaitRow> = emptyList(),
    sync: SyncTodo? = null,
    consents: List<ConsentDue> = emptyList(),
    spt: List<SptWaiting> = emptyList(),
    advance: AdvanceState? = null,
    notices: List<NoticeRow> = emptyList(),
    report1c: List<ReconciliationItemEntity> = emptyList(),
    absent: List<AbsentMember> = emptyList(),
    confirm: List<ConfirmVisit> = emptyList(),
    reminders: List<OverdueReminder> = emptyList(),
    hideMoney: Boolean = false,
    competitions: List<Collecting> = emptyList(),
): List<HomeTodo> = buildList {
    if (reminders.isNotEmpty()) {
        // Напоминания без отметки (шаг 5.49б): нажатие — окно со списком, у каждого «Сделано» и «Перенести».
        add(
            HomeTodo(
                kind = TodoKind.REMINDERS,
                title = PersonalFormat.OVERDUE_TODO,
                note = PersonalFormat.overdueNote(reminders.map { it.start to it.title }, now.date),
                count = reminders.size,
            ),
        )
    }
    if (confirm.isNotEmpty()) {
        // Сегодня придут клиенты с красной надёжностью (шаг 3.14): нажатие — карточка первого, там «Позвонить» и Макс.
        add(
            HomeTodo(
                kind = TodoKind.CONFIRM_VISIT,
                title = ReliabilityFormat.CONFIRM_TODO,
                note = ReliabilityFormat.confirmNote(confirm.map { it.name to it.start }),
                count = confirm.size,
                clientId = confirm.first().clientId,
            ),
        )
    }
    val groups = HomeRules.unmarkedGroups(trainings.map { it.slot() }, now)
    if (groups.isNotEmpty()) {
        val byId = trainings.associateBy { it.id }
        add(
            HomeTodo(
                kind = TodoKind.UNMARKED_GROUPS,
                title = HomeFormat.unmarkedGroups(groups.size),
                note = HomeFormat.unmarkedGroupsNote(groups.map { it.start to byId.getValue(it.id).title }, now.date),
                count = groups.size,
                trainingId = groups.first().id,
            ),
        )
    }
    if (notices.isNotEmpty()) {
        // Кого предупредить об отпуске (5.16, шаг 3.12): нажатие — список с «Предупредил» у каждого.
        add(HomeTodo(TodoKind.VACATION_NOTICE, CalendarSettingsFormat.NOTICE_TODO, HomeFormat.names(notices.map { it.title }), count = notices.size))
    }
    competitions.forEach { c ->
        // Взносы и справки к соревнованию (5.21, шаг 5.42): нажатие — его карточка сразу с теми, кто не сдал.
        add(
            HomeTodo(
                kind = TodoKind.COLLECT,
                title = CompetitionFormat.collectTodo(c.competition.name),
                note = CompetitionFormat.collectNote(c, now.date),
                count = c.people,
                competitionId = c.competition.id,
            ),
        )
    }
    if (noDiary.isNotEmpty()) {
        add(
            HomeTodo(
                kind = TodoKind.NO_DIARY,
                title = HomeFormat.NO_DIARY,
                note = HomeFormat.noDiaryNote(noDiary.map { it.start to it.title }, now.date),
                count = noDiary.size,
                trainingId = noDiary.first().id,
            ),
        )
    }
    val freed = waiting.filter { it.match != null }
    if (freed.isNotEmpty()) {
        val names = freed.map { CalendarFormat.client(ClientName(it.client.lastName, it.client.firstName)) }
        add(HomeTodo(TodoKind.FREED_TIME, WaitFormat.todo(freed.first().match!!, freed.size), WaitFormat.todoNote(names), count = freed.size))
    }
    val due = waiting.filter { it.due }
    if (due.isNotEmpty()) {
        // Настал день «Напомнить с» (шаг 3.9х): нажатие — «Клиенты» → «Без записи», строки сверху «Ждут время».
        val names = due.map { CalendarFormat.client(ClientName(it.client.lastName, it.client.firstName)) }
        add(HomeTodo(TodoKind.WAIT_REMIND, WaitFormat.REMIND_TODO, WaitFormat.todoNote(names), count = due.size))
    }
    if (followup.rows.isNotEmpty()) {
        val names = followup.rows.map { ClientName(it.client.lastName, it.client.firstName) }
        add(HomeTodo(TodoKind.NOT_BOOKED, FollowupFormat.todo(names.size), FollowupFormat.todoNote(names), count = names.size))
    }
    if (absent.isNotEmpty()) {
        // Не ходят в группу 30 дней (5.10, шаг 3.9у): нажатие — карточка группы первого, там «В архив», «Убрать», «Оставить».
        val names = absent.map { "${it.client.lastName} ${it.client.firstName}" }
        add(HomeTodo(TodoKind.GROUP_ABSENT, GroupFormat.ABSENT_TODO, GroupFormat.absentNote(names), count = absent.size, groupId = absent.first().group.id))
    }
    spt.firstOrNull()?.let { nearest ->
        // СПТ ждут покупки (4.9): ближайший срок и его клиент; нажатие — «Инфо» клиента с «Купил блок со скидкой».
        add(HomeTodo(TodoKind.SPT_PURCHASE, SptFormat.TODO, SptFormat.todoNote(nearest.case.windowUntil, nearest.name), count = spt.size, clientId = nearest.case.clientId))
    }
    // Расхождения с 1С (8.4, шаг 4.2в): открытые и «Написал администратору» старше 3 дней; нажатие — «Сверки».
    val open1c = report1c.count { it.resolution == ReconcileResolution.OPEN }
    val late1c = report1c.count { it.resolution == ReconcileResolution.ASKED_ADMIN && Reconcile1cRules.remind(it.resolvedAt, ClubTime.toMillis(now)) }
    if (open1c + late1c > 0) {
        add(HomeTodo(TodoKind.RECONCILE, ReconcileFormat.TODO_TITLE, ReconcileFormat.todoNote(open1c, late1c), count = open1c + late1c))
    }
    if (advance != null && advance.ask(now.date)) {
        // Аванс (4.11): нажатие — «Зарплата» → «Выплаты» с открытым окном суммы.
        add(HomeTodo(TodoKind.ADVANCE, HomeFormat.ADVANCE, HomeFormat.advanceNote(advance, hideMoney), count = null))
    }
    if (sync != null) {
        // «С сервером» (5.2): вместо напоминаний о копии — изменения, не отправленные больше суток.
        if (sync.late) add(HomeTodo(TodoKind.BACKUP, SyncFormat.LATE, SyncFormat.lateNote(sync.lastSync), count = null))
    } else if (backup != null) {
        HomeRules.backup(backup.folder != null, backup.last, now)?.let { todo ->
            add(HomeTodo(TodoKind.BACKUP, HomeFormat.backup(todo), HomeFormat.backupNote(todo, backup.last), count = null))
        }
    }
    if (consents.isNotEmpty()) {
        // Отозванные согласия (6.1): данные клиента удаляются в течение 30 дней, ближайший срок — в подписи.
        add(
            HomeTodo(
                kind = TodoKind.CONSENT_REVOKED,
                title = CabinetLinkFormat.deleteData(consents.size),
                note = CabinetLinkFormat.deleteNote(consents.map { it.name }, consents.first().deleteBy, now.date),
                count = consents.size,
                clientId = consents.first().clientId,
            ),
        )
    }
}.sortedBy { it.kind }

/**
 * «Главная» (ТЗ 5.2, шаг 1.16): «Ближайшая», «Нужно сделать» и «Деньги» (шаг 3.9). На разложенном Fold слева —
 * расписание дня, справа — блоки. Нажатие на тренировку открывает её карточку здесь же ([TrainingCardHost]), как в
 * календаре.
 *
 * Прокрутка и «Показать прошедшие» объявлены над веткой по ширине — сложение их не сбрасывает.
 *
 * @param trainings `CalendarRepository.homeTrainings` — от самой старой неотмеченной группы и вперёд.
 * @param todos [homeTodos]: их считает приложение — счётчик дел нужен и на значке «Главной».
 * @param card открытая карточка ([TrainingCardKey]); [onCard] — открыть или закрыть.
 * @param onDay «Ещё сегодня», «Сегодня всё» и «Завтра» — этот день в «Календаре».
 * @param onBackup пункт про копию — «Настройки → Данные».
 * @param onCompetition «Собрать к …» — карточка соревнования с теми, кто не сдал (шаг 5.42).
 * @param onDiary «Дневник» у «Ближайшей» и в карточке, пункт «Без дневника» — экран дневника (5.7).
 * @param onNoBooking пункт «Клиенты без записи» — «Клиенты» с фильтром «Без записи».
 * @param onClientInfo пункт «СПТ ждут покупки» — карточка клиента на «Инфо».
 * @param money карточка «Деньги»; `null` — её нет (ещё не прочитана или тесты без зарплаты).
 * @param onSalary нажатие на «Деньги» и «Настроить зарплату» — раздел «Зарплата».
 * @param onAdvance пункт «Введите сумму аванса» — «Зарплата» → «Выплаты» с окном аванса.
 * @param notices пункт «Предупредить об отпуске» — окно со списком ([VacationNoticePanel]) здесь же.
 * @param birthdays блок «День рождения сегодня» (шаг 3.9р); нажатие на имя — карточка клиента ([onClient]).
 * @param clients, groups пункты из [PANEL_KINDS] открывают окно со списком здесь же ([TodoListPanel], шаги 3.16,
 *   3.16а); `null` (тесты без них) — как раньше, экран.
 * @param onForm «Записать» в окне «Без записи» — форма тренировки.
 * @param consents окно «Удалить данные клиента» (шаг 3.16а): отозванные согласия.
 * @param hideMoney суммы скрыты глазом у «Денег» (шаг 5.52); [onHideMoney] — скрыть или показать.
 * @param monthResult итог прошлого месяца под «Деньгами» (5.22, шаг 5.55); `null` — предлагать нечего. [onMonthResult] —
 *   открыть карточку, [onHideMonthResult] — строку смахнули.
 */
@Composable
fun HomeScreen(
    calendar: CalendarRepository,
    trainings: List<CalendarTraining>,
    todos: List<HomeTodo>,
    now: LocalDateTime,
    messages: MessageState,
    scope: CoroutineScope,
    card: String?,
    onCard: (String?) -> Unit,
    onDay: (LocalDate) -> Unit,
    onBackup: () -> Unit,
    onNoBooking: () -> Unit = {},
    onReconcile: () -> Unit = {},
    onCompetition: (String) -> Unit = {},
    onEdit: (String) -> Unit,
    onClient: (String) -> Unit,
    onGroup: (String) -> Unit,
    onDiary: (String) -> Unit = {},
    onClientInfo: (String) -> Unit = onClient,
    money: HomeMoney? = null,
    onSalary: () -> Unit = {},
    onAdvance: () -> Unit = onSalary,
    notices: List<NoticeRow> = emptyList(),
    birthdays: List<Birthday> = emptyList(),
    clients: ClientRepository? = null,
    groups: GroupRepository? = null,
    onForm: (String) -> Unit = {},
    consents: List<ConsentDue> = emptyList(),
    onConsentDone: ((ConsentDue, Boolean) -> Unit)? = null,
    hideMoney: Boolean = false,
    onHideMoney: (Boolean) -> Unit = {},
    monthResult: MonthResult? = null,
    onMonthResult: (YearMonth) -> Unit = {},
    onHideMonthResult: (YearMonth) -> Unit = {},
) {
    val wide = LocalWide.current
    var noticesOpen by rememberSaveable { mutableStateOf(false) }
    // Открытое окно пункта «Нужно сделать» (шаг 3.16): вид пункта.
    var listOpen by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    val dayScroll = rememberScrollState()
    var showPast by rememberSaveable { mutableStateOf(false) }
    val today = now.date
    val slots = remember(trainings) { trainings.map { it.slot() } }
    val byId = remember(trainings) { trainings.associateBy { it.id } }
    val nearestSlot = HomeRules.nearest(slots, now)
    val nearest = nearestSlot?.let { byId[it.id] }
    val nearestCard by remember(nearest?.id) { nearest?.let { calendar.cards.card(it.id) } ?: flowOf(null) }
        .collectAsState(initial = null)
    val open: (String) -> Unit = { id -> onCard(TrainingCardKey.card(id)) }
    val done: (String) -> Unit = { id ->
        scope.launch {
            calendar.cards.markDone(id)?.let { result -> messages.showUndo(result.message) { scope.launch { calendar.cards.undo(result.undo) } } }
        }
    }
    val onTodo: (HomeTodo) -> Unit = { todo ->
        val id = todo.trainingId
        val client = todo.clientId
        when {
            clients != null && todo.kind in PANEL_KINDS -> listOpen = todo.kind.name
            todo.kind == TodoKind.NOT_BOOKED || todo.kind == TodoKind.FREED_TIME || todo.kind == TodoKind.WAIT_REMIND -> onNoBooking()
            todo.kind == TodoKind.ADVANCE -> onAdvance()
            todo.kind == TodoKind.RECONCILE -> onReconcile()
            todo.kind == TodoKind.VACATION_NOTICE -> noticesOpen = true
            todo.groupId != null -> onGroup(todo.groupId)
            todo.competitionId != null -> onCompetition(todo.competitionId)
            client != null && todo.kind == TodoKind.SPT_PURCHASE -> onClientInfo(client)
            client != null -> onClient(client)
            id == null -> onBackup()
            todo.kind == TodoKind.NO_DIARY -> onDiary(id)
            else -> open(id)
        }
    }

    @Composable
    fun Blocks(laterRow: Boolean) {
        // «Деньги» — первыми (просьба Дмитрия 26.10.2026): сегодня и месяц видны сразу.
        // Итог месяца — в той же колонке: строка уходит вместе со своим отступом, без скачка.
        if (money != null || monthResult != null) Column {
            // Карточка и плитки под ней — с тем же промежутком, что у остальных блоков.
            money?.let { Column(verticalArrangement = Arrangement.spacedBy(Dimens.space3)) { MoneyBlock(it, today, onSalary, hideMoney, onHideMoney) } }
            MonthOfferBlock(monthResult, onMonthResult, onHideMonthResult)
        }
        NearestBlock(
            nearest = nearest,
            card = nearestCard?.takeIf { it.id == nearest?.id },
            later = nearestSlot?.takeIf { laterRow && !HomeRules.todayDone(it, today) }?.let { HomeRules.laterToday(slots, it, today) }.orEmpty()
                .mapNotNull { byId[it.id] },
            now = now,
            onOpen = open,
            onDone = done,
            onDiary = onDiary,
            onDay = onDay,
        )
        // Именинники (шаг 3.9р) — между «Ближайшей» и делами: поздравить до тренировки. Нет — блока нет (10.7).
        if (birthdays.isNotEmpty()) BirthdayBlock(birthdays, onClient)
        if (todos.isNotEmpty()) TodoBlock(todos, onTodo)
    }

    TrainingCardHost(
        key = card,
        wide = wide,
        cards = calendar.cards,
        results = calendar.results,
        now = now,
        messages = messages,
        scope = scope,
        onClose = { onCard(null) },
        onEdit = onEdit,
        onClient = onClient,
        onGroup = onGroup,
        onCopy = { id -> scope.launch { if (calendar.copy(id)) messages.show(COPIED) } },
        onDiary = onDiary,
    ) {
      BoxWithConstraints(Modifier.fillMaxSize()) {
        // Шаг 5.51: рядом с открытой карточкой на Fold двум колонкам тесно — остаётся одна, со списком дня.
        val roomy = maxWidth >= TWO_COLUMNS_FROM
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(dayScroll)) {
                    TopBar(DateFormat.header(today))
                    DaySchedule(
                        trainings = HomeRules.day(slots, today).mapNotNull { byId[it.id] },
                        tomorrow = HomeRules.tomorrow(slots, today).mapNotNull { byId[it.id] },
                        nearestId = nearest?.id,
                        now = now,
                        showPast = showPast,
                        onTogglePast = { showPast = !showPast },
                        onOpen = open,
                        onDay = onDay,
                    )
                    Spacer(Modifier.height(FAB_SPACE))
                }
                if (roomy) Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(scroll).padding(Dimens.space4),
                    verticalArrangement = Arrangement.spacedBy(Dimens.space3),
                ) {
                    // На разложенном строки «Ещё сегодня» нет: весь день — слева.
                    Blocks(laterRow = false)
                    Spacer(Modifier.height(FAB_SPACE))
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                TopBar(DateFormat.header(today))
                Column(
                    Modifier.padding(horizontal = Dimens.space4),
                    verticalArrangement = Arrangement.spacedBy(Dimens.space3),
                ) {
                    Blocks(laterRow = true)
                    Spacer(Modifier.height(FAB_SPACE))
                }
            }
        }
        if (noticesOpen && notices.isNotEmpty()) {
            VacationNoticePanel(
                notices = notices,
                onDone = { row ->
                    scope.launch {
                        calendar.settings.notified(row.id, done = true)
                        messages.showUndo(CalendarSettingsFormat.noticeDone(row.title)) { scope.launch { calendar.settings.notified(row.id, done = false) } }
                    }
                },
                onCopied = { messages.show(CalendarSettingsFormat.NOTICE_COPIED) },
                onClose = { noticesOpen = false },
            )
        }
        val listKind = listOpen?.let { name -> TodoKind.entries.firstOrNull { it.name == name } }
        if (listKind != null && clients != null) {
            TodoListPanel(
                kind = listKind,
                title = todos.firstOrNull { it.kind == listKind }?.title.orEmpty(),
                clients = clients,
                groups = groups,
                now = now,
                messages = messages,
                scope = scope,
                onClose = { listOpen = null },
                onClient = onClient,
                onCard = onCard,
                onForm = onForm,
                calendar = calendar,
                trainings = trainings,
                consents = consents,
                onDiary = onDiary,
                onConsentDone = onConsentDone,
            )
        }
      }
    }
}

/** Карточка блока: surface, скругление 12 (макеты 0.6). Отступы внутри — у содержимого: нижние строки идут во всю ширину. */
@Composable
private fun Block(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // Шаг 5.16: блоки «Главной» («Сегодня всё», «Нужно сделать», дни рождения) — на уровне «сверху».
    Column(
        modifier
            .fillMaxWidth()
            .raised(MaterialTheme.shapes.large, PersonalkaTheme.colors, elevation = 6)
            .background(PersonalkaTheme.colors.surface),
    ) { content() }
}

/** Содержимое блока с отступом 16 и промежутком 8 между строками. */
@Composable
private fun Padded(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(Dimens.space4), verticalArrangement = Arrangement.spacedBy(Dimens.space2)) { content() }
}

/**
 * «Ближайшая» (5.2): время и «через N мин» (идущая — «Сейчас» и «до конца N мин», шаг 3.9ф), имя с полосой цвета места, «Тип · место · каждый вт и чт» (у группы —
 * «ждём 2 из 3»), план; с начала минус 15 минут — «Проведено» (у группы «Все пришли»); строка «Ещё сегодня».
 * Сегодня всё — «Сегодня всё. Завтра первая в 07:00» и строка следующей. «Дневник» появится с дневником (шаг 2.1).
 */
@Composable
private fun NearestBlock(
    nearest: CalendarTraining?,
    card: TrainingCard?,
    later: List<CalendarTraining>,
    now: LocalDateTime,
    onOpen: (String) -> Unit,
    onDone: (String) -> Unit,
    onDiary: (String) -> Unit,
    onDay: (LocalDate) -> Unit,
) {
    val colors = PersonalkaTheme.colors
    val today = now.date
    if (nearest == null || nearest.start.date != today) {
        Block(Modifier.testTag(NEAREST_TAG)) {
            Padded {
                Text(HomeFormat.NEAREST, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                Text(HomeFormat.todayDone(nearest?.start, today), style = MaterialTheme.typography.titleMedium.tabular(), color = colors.text)
            }
            if (nearest != null) {
                // Шаг 5.16: следующая тренировка — плашкой переливом цветов своего места, как блок в календаре.
                BlockRow(
                    text = HomeFormat.nextLine(nearest.start, nearest.title, nearest.typeShort, nearest.placeShort),
                    tag = NEXT_TAG,
                    onClick = { onDay(nearest.start.date) },
                    place = PlaceGradient.of(nearest.color, nearest.color2),
                )
            }
        }
        return
    }
    // Шаг 5.11б: ближайшая — карточка цвета своего места, как блок в календаре.
    val tone = PlaceColor.of(nearest.color).cardTone(colors)
    ToneCard(tone, Modifier.testTag(NEAREST_TAG), raised = true) { NearestBody(nearest, card, now, tone, onOpen, onDone, onDiary) }
    if (later.isNotEmpty()) LaterList(later, onOpen = onOpen, onDay = { onDay(today) })
}

/**
 * «Дальше сегодня · 4» (шаг 5.12г, просьба Дмитрия): все оставшиеся тренировки дня строками — время на плашке цвета места,
 * имя, справа «ПТ · ББ». Строка открывает карточку тренировки, подпись — день в «Календаре».
 */
@Composable
private fun LaterList(later: List<CalendarTraining>, onOpen: (String) -> Unit, onDay: () -> Unit) {
    val colors = PersonalkaTheme.colors
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.touch)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onDay)
                .testTag(LATER_TAG)
                .padding(horizontal = Dimens.space1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(HomeFormat.laterTitle(later.size), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.tabular(), color = colors.textMuted)
            Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(colors.surface)) {
            later.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = 92.dp), thickness = 1.dp, color = colors.divider)
                val tone = PlaceColor.of(t.color).tone(colors.isDark)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable(role = Role.Button) { onOpen(t.id) }
                        .semantics(mergeDescendants = true) {}
                        .testTag(laterRowTag(t.id))
                        .padding(horizontal = Dimens.space4, vertical = Dimens.space2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        DateFormat.time(t.start.time),
                        Modifier.width(64.dp).clip(RoundedCornerShape(10.dp)).background(tone.block(1)).padding(vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = FontWeight.SemiBold),
                        color = tone.text,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.width(Dimens.space3))
                    Text(t.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(Dimens.space2))
                    Text(
                        listOf(t.typeShort, t.placeShort).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun NearestBody(
    nearest: CalendarTraining,
    card: TrainingCard?,
    now: LocalDateTime,
    tone: Tone,
    onOpen: (String) -> Unit,
    onDone: (String) -> Unit,
    onDiary: (String) -> Unit,
) {
    val colors = PersonalkaTheme.colors
    val end = TrainingTime.end(nearest.start, nearest.durationMin)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            HomeFormat.nearest(nearest.start, end, now),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = tone.content,
        )
        Text(HomeFormat.startsIn(now, nearest.start, end), style = MaterialTheme.typography.bodySmall.tabular(), color = tone.content)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.touch)
            .clickable(role = Role.Button) { onOpen(nearest.id) }
            .testTag(NEAREST_OPEN_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(nearest.title, style = MaterialTheme.typography.titleLarge, color = tone.strong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(typeLine(nearest, card), style = MaterialTheme.typography.bodySmall.tabular(), color = tone.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(PIcons.ChevronRight, contentDescription = null, tint = tone.content, modifier = Modifier.size(20.dp))
    }
    card?.plan?.takeIf { it.isNotBlank() }?.let { plan ->
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontSize = MaterialTheme.typography.labelMedium.fontSize, fontWeight = MaterialTheme.typography.labelMedium.fontWeight, color = tone.muted)) {
                    append(TrainingCardFormat.PLAN)
                }
                append(" ")
                append(plan)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = tone.content,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (card != null && StatusRules.canMarkDone(card.state, now)) {
        val action = if (card.state.kind == TrainingKind.GROUP) CardAction.ALL_CAME else CardAction.DONE
        // «Дневник» рядом, как в карточке (5.2): план на следующую пишут сразу после занятия.
        Row(Modifier.fillMaxWidth().padding(top = Dimens.space1), horizontalArrangement = Arrangement.spacedBy(Dimens.space2)) {
            PrimaryButton(
                text = TrainingCardFormat.action(action),
                onClick = { onDone(nearest.id) },
                modifier = Modifier.weight(1f).testTag(NEAREST_DONE_TAG),
            )
            if (DiaryRules.available(card.state, now, card.keepsDiary)) {
                SecondaryButton(
                    text = TrainingCardFormat.action(CardAction.DIARY),
                    onClick = { onDiary(nearest.id) },
                    modifier = Modifier.weight(1f).testTag(NEAREST_DIARY_TAG),
                    icon = PIcons.EditNote,
                )
            }
        }
    }
}

/** «ПТ · ББ · каждый вт и чт»; у группы — «Мини-группа · ДБ · ждём 2 из 3». Пока карточка не прочитана — без добавок. */
private fun typeLine(training: CalendarTraining, card: TrainingCard?): String {
    val base = TrainingCardFormat.typeLine(training.typeShort, training.placeShort, card?.seriesWeekdays)
    if (card == null || card.state.kind != TrainingKind.GROUP) return base
    val waiting = HomeFormat.waiting(card.clients.count { it.state.status == ParticipationStatus.EXPECTED }, card.clients.size)
    return if (waiting == null) base else "$base · $waiting"
}

/** Нижняя строка блока во всю ширину, над ней — линия: «Ещё сегодня: 3, последняя в 19:00 ›». */
@Composable
private fun BlockRow(text: String, tag: String, onClick: () -> Unit, divider: Boolean = true, place: PlaceGradient? = null) {
    val colors = PersonalkaTheme.colors
    val ends = place?.ends(colors.isDark, 1)
    val ink = place?.ink(colors.isDark, 1) ?: colors.text
    Column {
        if (divider && place == null) HorizontalDivider(thickness = 1.dp, color = colors.divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (ends != null) {
                        Modifier.padding(start = Dimens.space3, end = Dimens.space3, bottom = Dimens.space3)
                            .raised(MaterialTheme.shapes.medium, colors, elevation = 4)
                            .background(Brush.linearGradient(listOf(ends.first, ends.second)))
                    } else {
                        Modifier
                    },
                )
                .heightIn(min = Dimens.touch)
                .clickable(role = Role.Button, onClick = onClick)
                .testTag(tag)
                .padding(start = Dimens.space4, end = Dimens.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.tabular(), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(PIcons.ChevronRight, contentDescription = null, tint = if (place != null) ink else colors.textMuted, modifier = Modifier.size(20.dp))
        }
    }
}

/** «День рождения сегодня» с тортом и строки «Ковалёв Артём · 9 лет»; нажатие — карточка клиента. */
@Composable
private fun BirthdayBlock(birthdays: List<Birthday>, onClient: (String) -> Unit) {
    val colors = PersonalkaTheme.colors
    Block(Modifier.testTag(BIRTHDAYS_TAG)) {
        Row(
            Modifier.padding(start = Dimens.space4, end = Dimens.space4, top = Dimens.space4, bottom = Dimens.space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
        ) {
            Icon(PIcons.Cake, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Text(ClientFormat.BIRTHDAY_TODAY, style = MaterialTheme.typography.titleMedium, color = colors.text)
        }
        Column(Modifier.padding(bottom = Dimens.space1)) {
            birthdays.forEachIndexed { i, b ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = Dimens.space4), thickness = 1.dp, color = colors.divider)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.touch)
                        .clickable(role = Role.Button) { onClient(b.clientId) }
                        .semantics(mergeDescendants = true) {}
                        .testTag(birthdayTag(b.clientId))
                        .padding(start = Dimens.space4, end = Dimens.space3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(b.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.tabular(), color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** «Нужно сделать · 3»: число у заголовка — счётчик дел, оранжевый, как на значке «Главной». */
@Composable
private fun TodoBlock(todos: List<HomeTodo>, onClick: (HomeTodo) -> Unit) {
    val colors = PersonalkaTheme.colors
    Block(Modifier.tourTarget(TourTarget.TODO).testTag(TODO_TAG)) {
        Row(
            Modifier.padding(start = Dimens.space4, end = Dimens.space4, top = Dimens.space4, bottom = Dimens.space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
        ) {
            Text(HomeFormat.TODO, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Text(
                text = todos.size.toString(),
                modifier = Modifier
                    .heightIn(min = 24.dp)
                    .widthIn(min = 24.dp)
                    .background(colors.accent, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
                    .clearAndSetSemantics { contentDescription = HomeFormat.todoCount(todos.size) },
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = colors.onAccent,
                textAlign = TextAlign.Center,
            )
        }
        Column(Modifier.padding(bottom = Dimens.space1)) {
            todos.forEachIndexed { i, todo ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = 68.dp), thickness = 1.dp, color = colors.divider)
                TodoRow(todo, icon = iconOf(todo.kind), onClick = { onClick(todo) })
            }
        }
    }
}

private fun iconOf(kind: TodoKind): ImageVector = when (kind) {
    TodoKind.CONFIRM_VISIT -> PIcons.Call
    TodoKind.UNMARKED_GROUPS -> PIcons.Groups
    TodoKind.NOT_BOOKED -> PIcons.EventBusy
    TodoKind.GROUP_ABSENT -> PIcons.Groups
    TodoKind.FREED_TIME -> PIcons.EventAvailable
    TodoKind.WAIT_REMIND -> PIcons.Schedule
    TodoKind.BACKUP -> PIcons.FolderOpen
    TodoKind.NO_DIARY -> PIcons.EditNote
    TodoKind.CONSENT_REVOKED -> PIcons.Delete
    TodoKind.SPT_PURCHASE -> PIcons.ShoppingBag
    TodoKind.ADVANCE -> PIcons.Payments
    TodoKind.VACATION_NOTICE -> PIcons.Call
    TodoKind.COLLECT -> PIcons.Trophy
    TodoKind.RECONCILE -> PIcons.FactCheck
    TodoKind.REMINDERS -> PIcons.Notifications
    else -> PIcons.Info
}

/** Строка дела: значок в круге (у «без дневника» — оранжевая точка), текст, подпись, число и стрелка. */
@Composable
private fun TodoRow(todo: HomeTodo, icon: ImageVector, onClick: () -> Unit) {
    val colors = PersonalkaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .testTag(todoTag(todo.kind))
            .padding(start = Dimens.space4, end = Dimens.space3, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space3),
    ) {
        Box(Modifier.size(40.dp).insetLevel(CircleShape, colors), contentAlignment = Alignment.Center) {
            // Шаг 5.31 (Дмитрий 21.11.2026): коралловую точку на значке убрали — её обрезало вдавление, а число
            // и так стоит справа в строке и в шапке «Нужно сделать».
            Icon(icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(todo.title, style = MaterialTheme.typography.labelLarge.tabular(), color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(todo.note, style = MaterialTheme.typography.bodySmall.tabular(), color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        todo.count?.let { Text(it.toString(), style = MaterialTheme.typography.labelLarge.tabular(), color = colors.text) }
        Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
    }
}

/**
 * «Деньги» (5.2) — первый блок «Главной»: сверху «Деньги · октябрь» и плашка ступени; две колонки «Сегодня» и «За месяц» —
 * заработано, «будет ≈ …» по расписанию и ПТ «2 ПТ · будет 5», под ней отмены «2 отмены», если были. Ниже полоса
 * плана — «заряжается» ступенью (шаг 3.9с, просьба Дмитрия): на ступени 1 проведено основным цветом, со 101-й ПТ —
 * зелёным («бонус» действует на весь месяц), со 151-й — зелёным с косыми штрихами; прогноз — цветом рамок, конец
 * полосы — план. Под полосой оценка с точкой: зелёная «Хорошо идёте…», «План выполнен…», янтарная «Поднажать…».
 * Плана нет — ни полосы, ни оценки. Нажатие — «Зарплата». Не настроена — приглашение и «Настроить зарплату» (5.18).
 *
 * Глаз у заголовка (шаг 5.52) прячет суммы: вместо них точки, проценты, ПТ, отмены и ступень остаются — телефон
 * лежит на бортике, и цифры видят клиенты.
 */
@Composable
private fun MoneyBlock(money: HomeMoney, today: LocalDate, onSalary: () -> Unit, hidden: Boolean, onHide: (Boolean) -> Unit) {
    val colors = PersonalkaTheme.colors
    when (money) {
        HomeMoney.NotSet -> Block(Modifier.tourTarget(TourTarget.MONEY).testTag(MONEY_TAG)) {
            Padded {
                Text(HomeFormat.MONEY, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                Text(HomeFormat.SALARY_NOT_SET, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Text(HomeFormat.SALARY_NOT_SET_NOTE, style = MaterialTheme.typography.bodyLarge, color = colors.text)
                PrimaryButton(
                    text = HomeFormat.SALARY_SETUP,
                    onClick = onSalary,
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.space1).testTag(MONEY_SETUP_TAG),
                )
            }
        }
        is HomeMoney.Month -> {
            val view = money.view
            val tier = view.tiers?.tier ?: 1
            // Пояснение к прогнозу месяца (шаг 5.3щ): ⓘ у «будет» раскрывает его под суммой, повторно — прячет.
            var note by rememberSaveable { mutableStateOf(false) }
            val plan = view.plan
            val pace = SalaryPlan.pace(view.pay.earned, view.pay.forecast, plan)
            // Шаг 5.12д (решение Дмитрия 19.11.2026): карточка всегда «Сияние» с бликом от наклона телефона;
            // хорошо или плохо идёт месяц — говорят строка и точка внизу (мятная / янтарная), а не цвет карточки.
            val tone = auroraTone()
            AuroraCard(onSalary, Modifier.tourTarget(TourTarget.MONEY).testTag(MONEY_TAG)) {
                MoneyHead(today, HomeFormat.tierChip(view.tiers), tier, tone.muted, hidden, onHide)
                Column(Modifier.testTag(MONEY_MONTH_TAG)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        val earned = MoneyFormat.rub(rollingAmount(view.pay.earned))
                        Crossfade(hidden, Modifier.weight(1f), animationSpec = motionSpec()) { hide ->
                            Text(
                                if (hide) HomeFormat.HIDDEN_SUM else earned,
                                style = MaterialTheme.typography.displayMedium,
                                color = tone.strong,
                                maxLines = 1,
                            )
                        }
                        // Шаг 5.22 (Дмитрий 20.11.2026): у суммы — сколько плана сделано сейчас; прогноз — в строке внизу.
                        val badge = view.percent?.takeIf { plan != null }
                        if (badge != null) {
                            Text(
                                HomeFormat.planBadge(badge),
                                Modifier.padding(bottom = 6.dp),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = tone.content,
                            )
                        }
                    }
                    Row(
                        Modifier
                            .heightIn(min = 24.dp)
                            .then(
                                // Суммы скрыты — пояснения нет: в нём сумма по расписанию.
                                if (view.period == MonthPeriod.CURRENT && !hidden) {
                                    Modifier.clickable(role = Role.Button, onClickLabel = HomeFormat.FORECAST_INFO) { note = !note }.testTag(MONEY_INFO_TAG)
                                } else {
                                    Modifier
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.space1),
                    ) {
                        Text(
                            if (hidden) HomeFormat.SUMS_HIDDEN else HomeFormat.willBe(view.pay.earned, view.shown.forecast),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = tone.muted,
                            maxLines = 1,
                        )
                        if (view.period == MonthPeriod.CURRENT && !hidden) {
                            Icon(PIcons.Info, contentDescription = HomeFormat.FORECAST_INFO, tint = tone.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (note && view.period == MonthPeriod.CURRENT && !hidden) {
                    InsetNote(
                        HomeFormat.forecastNote(
                            view.shown.cancels, view.shown.likelyPtCount, view.shown.forecastPtCount, view.shown.forecast, view.shown.scheduled,
                            hides = view.shown !== view.pay,
                        ),
                        tone,
                        Modifier.padding(top = Dimens.space1).testTag(MONEY_NOTE_TAG),
                    )
                }
                if (plan != null && pace != null) {
                    val done = (view.pay.earned.toFloat() / plan).coerceIn(0f, 1f)
                    val forecast = (view.pay.forecast.toFloat() / plan).coerceIn(done, 1f)
                    ChargedBar(done, forecast, tier, onTone = true)
                    Row(
                        Modifier.padding(top = Dimens.space1),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
                    ) {
                        Box(Modifier.size(8.dp).background(if (pace == PlanPace.BEHIND) AURORA_BEHIND else AURORA_GOOD, CircleShape))
                        Text(
                            HomeFormat.pace(pace, view.percent ?: 0, view.forecastPercent ?: 0, view.shortfall?.pts),
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = tone.content,
                            // Шаг 5.43: «План выполнен · к концу месяца ≈ 126 %» на узком экране и крупном шрифте — в две строки.
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // Шаг 5.44 (просьба Дмитрия 29.11.2026): часы дежурств месяца к оплате и заработок на них — кто включил.
                if (money.duties) {
                    Text(
                        HomeFormat.dutyLine(view.pay.dutyMinutes, view.pay.dutyEarned, hidden),
                        Modifier.padding(top = Dimens.space1).testTag(MONEY_DUTY_TAG),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = tone.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Три плитки отдельно от цветной карточки (просьба Дмитрия 19.11.2026): ПТ, отмены, сегодня.
            val earnedToday = view.today ?: 0
            TileRow {
                Tile(
                    value = RuText.digits(view.pay.ptCount.toLong()),
                    suffix = HomeFormat.ptTileSuffix(view.pay.ptCount, view.shown.likelyPtCount),
                    label = HomeFormat.PT_TILE,
                    note = HomeFormat.ptTodayNote(view.todayPt ?: 0, (view.todayPt ?: 0) + (view.todayPtAhead ?: 0)),
                    onClick = onSalary,
                    tag = MONEY_PT_TAG,
                )
                Tile(
                    value = RuText.digits(view.monthCancelled.toLong()),
                    label = HomeFormat.cancelTile(view.monthCancelled),
                    note = HomeFormat.cancelTodayNote(view.todayCancelled ?: 0),
                    onClick = onSalary,
                    tag = MONEY_CANCEL_TAG,
                )
                Tile(
                    value = if (hidden) HomeFormat.HIDDEN_SUM else MoneyFormat.rub(earnedToday),
                    label = HomeFormat.TODAY_TILE,
                    note = if (hidden) HomeFormat.HIDDEN else HomeFormat.willBe(earnedToday, earnedToday + (view.todayAhead ?: 0)),
                    onClick = onSalary,
                    tag = MONEY_TODAY_TAG,
                )
            }
        }
    }
}

/**
 * Строка над суммой: «Деньги · декабрь» с глазом слева, плашка ступени справа. Тесно (на iPhone шрифт шире) — остаётся
 * «Деньги», месяц есть в дате экрана; тесно и так, при крупном шрифте, — плашка встаёт строкой ниже (шаг 5.59).
 */
@Composable
private fun MoneyHead(today: LocalDate, chip: String?, tier: Int, color: Color, hidden: Boolean, onHide: (Boolean) -> Unit) {
    val style = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val width = constraints.maxWidth
        val gap = Dimens.space1.roundToPx()
        val right = chip?.let { subcompose(MONEY_TIER_TAG) { TierChip(it, tier) }.single().measure(Constraints(maxWidth = width)) }
        val room = width - EYE.roundToPx() - gap - (right?.let { it.width + gap } ?: 0)
        fun fits(text: String) = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width <= room
        val title = HomeFormat.moneyTitle(today).takeIf(::fits) ?: HomeFormat.MONEY
        val under = right != null && !fits(title)
        val left = subcompose(MONEY_EYE_TAG) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space1)) {
                Text(title, Modifier.weight(1f, fill = false), style = style, color = color, maxLines = 1)
                MoneyEye(hidden, color, onHide)
            }
        }.single().measure(Constraints(maxWidth = width))
        val chipHeight = right?.height ?: 0
        val height = if (under) left.height + gap + chipHeight else maxOf(left.height, chipHeight)
        layout(width, height) {
            left.placeRelative(0, if (under) 0 else (height - left.height) / 2)
            right?.placeRelative(if (under) 0 else width - right.width, if (under) left.height + gap else (height - chipHeight) / 2)
        }
    }
}

/**
 * Глаз у заголовка «Денег» (шаг 5.52): открыт — суммы видны, перечёркнут — скрыты. В строке занимает 24 dp, нажимается
 * на 48; остальная карточка по-прежнему открывает «Зарплату».
 */
@Composable
private fun MoneyEye(hidden: Boolean, tint: Color, onHide: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val label = if (hidden) HomeFormat.SHOW_SUMS else HomeFormat.HIDE_SUMS
    Box(Modifier.size(EYE), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .requiredSize(Dimens.touch)
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    haptics.toggle(!hidden)
                    onHide(!hidden)
                }
                .testTag(MONEY_EYE_TAG),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (hidden) PIcons.VisibilityOff else PIcons.Visibility, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

private val EYE = 24.dp

/** Плашка ступени (шаг 5.12д): вдавленная в карточку; со ступени 2 — с мятной молнией, на ступени 3 — с двумя. */
@Composable
private fun TierChip(text: String, tier: Int) {
    Row(
        Modifier
            .insetWell(CircleShape)
            .padding(start = if (tier > 1) 8.dp else 10.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
            .testTag(MONEY_TIER_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(tier - 1) { Icon(PIcons.Bolt, contentDescription = null, tint = AURORA_GOOD, modifier = Modifier.size(14.dp)) }
        val style = MaterialTheme.typography.labelMedium.tabular()
        Text(text, style = style, autoSize = style.fit(), color = Color.White, maxLines = 1)
    }
}

/** Пояснение ⓘ к прогнозу — вдавленным окошком в карточке, а не серой подложкой (шаг 5.12д). */
@Composable
private fun InsetNote(text: String, tone: Tone, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().insetWell(RoundedCornerShape(14.dp)).padding(Dimens.space3),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
    ) {
        Icon(PIcons.Info, contentDescription = null, tint = tone.muted, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = tone.content)
    }
}

/** «Сияние» — общий перелив темы (`theme/Levels.kt`, шаг 5.13а); текст белый (не ниже 5 : 1 и под бликом). */
private val AURORA = AuroraColors
/** Точка «Хорошо идёте» и молния ступени — мятная; «Поднажать» — янтарная. На «Сиянии» обе читаются. */
private val AURORA_GOOD = Color(0xFF9EF2E2)
private val AURORA_BEHIND = Color(0xFFFFC970)

private fun auroraTone() = Tone(fill = AURORA[1], content = Color.White.copy(alpha = 0.92f), strong = Color.White, muted = Color.White.copy(alpha = 0.86f))

/**
 * Карточка «Деньги» цветом «Сияние» (шаг 5.12д) с бликом: мягкое пятно света и косая полоса двигаются за наклоном
 * телефона ([LocalTilt]). Нет датчика или включено «Уменьшить движение» — блик стоит на месте.
 */
@Composable
private fun AuroraCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val source = LocalTilt.current
    var target by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(source) {
        if (source == null || source.reduceMotion()) return@LaunchedEffect
        source.tilt().conflate().collect { target = it }
    }
    val x by animateFloatAsState(target.x, spring(stiffness = Spring.StiffnessVeryLow), label = "tiltX")
    val y by animateFloatAsState(target.y, spring(stiffness = Spring.StiffnessVeryLow), label = "tiltY")
    Column(
        modifier
            .fillMaxWidth()
            .raised(MaterialTheme.shapes.extraLarge, PersonalkaTheme.colors, elevation = 10)
            // После скругления: иначе подсветка нажатия закрашивает прямоугольные углы (шаг 5.52).
            .clickable(role = Role.Button, onClick = onClick)
            .background(Brush.linearGradient(AURORA))
            .drawBehind {
                val w = size.width
                val h = size.height
                // Шаг 5.19 (просьба Дмитрия 19.11.2026: «эффект почти не заметен, но не переборщи»): пятно и полоса
                // ярче (0,12 → 0,18 и 0,09 → 0,13; выше — белый текст теряет контраст) и ходят шире; напротив пятна — слабое бирюзовое свечение.
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(w * (0.5f + x * 0.6f), h * (0.35f + y * 0.55f)),
                        radius = w * 0.6f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(Color(0xFF3FB7B0).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * (0.5f - x * 0.6f), h * (0.65f - y * 0.55f)),
                        radius = w * 0.55f,
                    ),
                )
                val cx = w * (0.5f + x * 0.8f)
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.13f), Color.Transparent),
                        start = Offset(cx - w * 0.2f, 0f),
                        end = Offset(cx + w * 0.2f, h),
                    ),
                )
            }
            .padding(Dimens.space4),
        verticalArrangement = Arrangement.spacedBy(Dimens.space2),
        content = content,
    )
}

/** Полоса плана, «заряженная» ступенью: проведено — основным цветом, со ступени 2 — зелёным, на ступени 3 — со штрихами. */
@Composable
private fun ChargedBar(done: Float, forecast: Float, tier: Int, onTone: Boolean = false) {
    val colors = PersonalkaTheme.colors
    // На зелёной карточке (шаг 5.11б) дорожка и прогноз — тоном текста карточки, иначе серые полосы на зелёном спорят.
    // На «Сиянии» (шаг 5.12д) — белым: дорожка, прогноз, проведено; со ступени 2 проведено мятное.
    val track = if (onTone) Color.White.copy(alpha = 0.18f) else colors.surfaceAlt
    val ahead = if (onTone) Color.White.copy(alpha = 0.38f) else colors.outline
    val filled = when {
        onTone && tier > 1 -> AURORA_GOOD
        onTone -> Color.White
        tier > 1 -> colors.done
        else -> colors.primary
    }
    // Шаг 5.51: отметили тренировку — полоса подъезжает вместе с суммой.
    val doneNow by animateFloatAsState(done, motionSpec(Motion.MEDIUM))
    val forecastNow by animateFloatAsState(forecast, motionSpec(Motion.MEDIUM))
    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(track)) {
        if (forecast > 0f) Box(Modifier.fillMaxWidth(forecastNow).fillMaxHeight().background(ahead))
        if (done > 0f) {
            Box(Modifier.fillMaxWidth(doneNow).fillMaxHeight().background(filled)) {
                if (tier >= 3) Sparks()
            }
        }
    }
}

/** Косые светлые штрихи по проведённой части полосы на ступени 3 — «заряд максимальный», без анимации. */
@Composable
private fun Sparks() {
    val stroke = Color.White.copy(alpha = 0.28f)
    Canvas(Modifier.fillMaxSize()) {
        val step = 9.dp.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(stroke, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1.dp.toPx())
            x += step
        }
    }
}

/**
 * Расписание дня на разложенном (5.2): прошедшие свёрнуты в «Показать прошедшие · 7», оставшиеся — время, имя,
 * «тип · место» и статус; ближайшая выделена и с «через N мин»; внизу — «Завтра: 9 тренировок, первая в 07:00».
 */
@Composable
private fun DaySchedule(
    trainings: List<CalendarTraining>,
    tomorrow: List<CalendarTraining>,
    nearestId: String?,
    now: LocalDateTime,
    showPast: Boolean,
    onTogglePast: () -> Unit,
    onOpen: (String) -> Unit,
    onDay: (LocalDate) -> Unit,
) {
    val colors = PersonalkaTheme.colors
    val (past, rest) = trainings.partition { HomeRules.isPast(it.slot(), now) }
    if (past.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.touch)
                .clickable(role = Role.Button, onClick = onTogglePast)
                .testTag(PAST_TAG)
                .padding(horizontal = Dimens.space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
        ) {
            Icon(if (showPast) PIcons.ExpandLess else PIcons.ExpandMore, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
            Text(
                if (showPast) HomeFormat.HIDE_PAST else HomeFormat.showPast(past.size),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colors.textMuted,
            )
        }
    }
    if (trainings.isEmpty()) {
        Text(
            HomeFormat.NO_TRAININGS_TODAY,
            Modifier.padding(horizontal = Dimens.space4, vertical = Dimens.space3),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textMuted,
        )
    }
    Column(Modifier.padding(horizontal = Dimens.space2)) {
        (if (showPast) past + rest else rest).forEach { t ->
            val isNearest = t.id == nearestId
            EntryRow(
                time = DateFormat.time(t.start.time),
                stripe = if (t.cancelled) colors.outline else PlaceColor.of(t.color).tone(colors.isDark).stripe,
                title = t.title,
                line = HomeFormat.dayLine(t.typeShort, t.placeShort, if (isNearest) HomeFormat.startsIn(now, t.start, t.slot().end) else null),
                crossed = t.cancelled,
                badges = t.badges,
                tag = dayRowTag(t.id),
                onClick = { onOpen(t.id) },
                status = HomeFormat.ONGOING.takeIf { HomeRules.isOngoing(t.slot(), now) && !isNearest },
                highlighted = isNearest,
            )
        }
    }
    Text(
        text = HomeFormat.tomorrow(tomorrow.size, tomorrow.firstOrNull()?.start),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onDay(now.date.plus(1, DateTimeUnit.DAY)) }
            .testTag(TOMORROW_TAG)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space3),
        style = MaterialTheme.typography.bodySmall.tabular(),
        color = colors.textMuted,
    )
}
