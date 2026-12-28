package com.akenory.personalka.ui.clients

import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.components.PlaceBadge
import com.akenory.personalka.ui.theme.PlaceColor
import com.akenory.personalka.ui.components.PlaceDot
import com.akenory.personalka.ui.components.SegmentTabs
import com.akenory.personalka.ui.components.doneTone
import com.akenory.personalka.ui.components.neutralTone
import com.akenory.personalka.ui.components.chargedTone
import com.akenory.personalka.ui.components.TileRow
import com.akenory.personalka.ui.components.Tile
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.clients.ClientRow
import com.akenory.personalka.data.clients.ClientTrainingRow
import com.akenory.personalka.data.clients.Followup
import com.akenory.personalka.data.clients.RelativeRow
import com.akenory.personalka.data.clients.WaitRow
import com.akenory.personalka.data.clients.adultOn
import com.akenory.personalka.data.clients.avatar
import com.akenory.personalka.data.db.entity.ClientEntity
import com.akenory.personalka.data.money.SptCaseView
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.data.training.TrainingRepository
import com.akenory.personalka.domain.cabinet.CabinetLinkRules
import com.akenory.personalka.domain.client.ClientRules
import com.akenory.personalka.domain.client.ClientStats
import com.akenory.personalka.domain.client.Relations
import com.akenory.personalka.domain.client.Reliability
import com.akenory.personalka.domain.format.CabinetLinkFormat
import com.akenory.personalka.domain.format.ClientReportFormat
import com.akenory.personalka.domain.format.ClientFormat
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.FollowupFormat
import com.akenory.personalka.domain.format.ReliabilityFormat
import com.akenory.personalka.domain.format.PeriodCancelFormat
import com.akenory.personalka.domain.format.ResultFormat
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.format.SptFormat
import com.akenory.personalka.domain.format.TrainingFormat
import com.akenory.personalka.domain.format.WaitFormat
import com.akenory.personalka.domain.model.ClientStatus
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.SptCaseStatus
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.money.SptRules
import com.akenory.personalka.domain.series.ClientScheduleRules
import com.akenory.personalka.domain.series.ScheduleSeries
import com.akenory.personalka.domain.training.ClientOutcome
import com.akenory.personalka.ui.components.ChoiceChip
import com.akenory.personalka.ui.components.EditableAvatar
import com.akenory.personalka.ui.components.Field
import com.akenory.personalka.ui.components.ListCard
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.Note
import com.akenory.personalka.ui.components.OutlineButton
import com.akenory.personalka.ui.components.Panel
import com.akenory.personalka.ui.components.PanelActions
import com.akenory.personalka.ui.components.ReliabilityChip
import com.akenory.personalka.ui.components.RowDivider
import com.akenory.personalka.ui.components.SecondaryButton
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.results.ResultFormPanel
import com.akenory.personalka.ui.results.ResultWho
import com.akenory.personalka.ui.results.ResultsTab
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.tabular
import com.akenory.personalka.ui.training.DatePickerPanel
import com.akenory.personalka.ui.training.ErrorText
import com.akenory.personalka.ui.training.PeriodCancelPanel
import com.akenory.personalka.ui.training.PickBox
import com.akenory.personalka.ui.training.TrainingFormKey
import com.akenory.personalka.ui.training.WAIT_LINE_TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

const val CARD_MENU_TAG = "client-card-menu"
const val ADD_RELATIVE_TAG = "add-relative"
const val DELETE_SURNAME_TAG = "delete-surname"
fun relativeRowTag(name: String) = "relative-$name"
private const val NEW_RESULT = "new"
const val CARD_ADD_TRAINING_TAG = "card-add-training"
const val CARD_NOTE_TAG = "card-note"
const val CLIENT_NO_PHOTO_TAG = "client-no-photo"
const val CARD_ADD_SERIES_TAG = "card-add-series"
const val CARD_ADD_RESULT_TAG = "card-add-result"
const val END_DAY_TAG = "end-day"
fun cardTabTag(tab: CardTab) = "card-tab-${tab.name}"
fun changeFromTag(seriesId: String) = "change-from-$seriesId"
fun endSeriesTag(seriesId: String) = "end-series-$seriesId"

/** Вкладки карточки (5.9). «Результаты» — только когда они есть (10.7: пустое не показывается). */
enum class CardTab(val title: String) { TRAININGS("Тренировки"), RESULTS(ResultFormat.TAB), INFO("Инфо"), SCHEDULE("Расписание") }

private enum class HistoryFilter(val title: String) { ALL("Все"), DONE("Проведённые"), CANCELLED("Отменённые") }

/**
 * Карточка клиента (5.9, макеты ClCard, ClCardResults, ClCardInfo, ClCardSchedule, ClRelInfo): имя, «Ребёнок» или
 * «Взрослый», возраст и расписание; счётчики; «+ Тренировка» и «+ Результат»; вкладки «Тренировки», «Результаты»
 * (когда они есть), «Инфо» и «Расписание». Пока нет ни тренировок, ни серий, ни результатов, нет ни счётчиков,
 * ни вкладок — сразу «Инфо» (10.7: пустое не показывается).
 *
 * Меню «…»: «Изменить», «В лист ожидания…», «Не будет на период…», «Объединить с…», «В архив», «Удалить полностью» — с двойным
 * подтверждением и вводом фамилии. Третья кнопка «Кабинет» (2.13) — только с [cabinet]: режим «С сервером»,
 * открытые и включённые кабинеты.
 *
 * @param onForm открыть форму тренировки ([TrainingFormKey]): «+ Тренировка», «+ Серия», «Изменить с даты…».
 * @param startTab вкладка при открытии: «СПТ ждут покупки» открывает «Инфо».
 * @param onCompetition «Открыть соревнование» из окна старта (шаг 5.42); `null` — кнопки нет.
 */
@Composable
fun ClientCard(
    clientId: String,
    rows: List<ClientRow>,
    clients: ClientRepository,
    forms: TrainingRepository,
    nav: ClientNav,
    messages: MessageState,
    scope: CoroutineScope,
    now: LocalDateTime,
    onForm: (String) -> Unit,
    onBack: (() -> Unit)?,
    followup: Followup = Followup.EMPTY,
    waiting: List<WaitRow> = emptyList(),
    cabinet: CabinetTools? = null,
    startTab: CardTab = CardTab.TRAININGS,
    onReport: ((String) -> Unit)? = null,
    onCompetition: ((String) -> Unit)? = null,
) {
    val today = now.date
    val waits = waiting.firstOrNull { it.client.id == clientId }
    val row = rows.firstOrNull { it.client.id == clientId }
    val relatives by remember(clients, clientId, today) { clients.relatives(clientId, today) }.collectAsState(initial = null)
    val trainings by remember(clients, clientId) { clients.trainings(clientId) }.collectAsState(initial = null)
    val series by remember(forms, clientId) { forms.seriesOf(clientId) }.collectAsState(initial = null)
    val results by remember(clients, clientId) { clients.results.results(clientId) }.collectAsState(initial = null)
    val upcomingCount by produceState(initialValue = 4, clients) { value = clients.upcomingInCard() }
    // Надёжность (шаг 3.14): только тренеру, по ПТ, сплитам и мини-группам.
    val reliability by remember(clients, clientId) { clients.reliability.observe().map { it[clientId] } }.collectAsState(initial = null)
    var tab by rememberSaveable(clientId) { mutableStateOf(startTab) }
    var deleteStep by rememberSaveable(clientId) { mutableStateOf(0) }
    var surname by rememberSaveable(clientId) { mutableStateOf("") }
    // «Завершить»: какая серия, последний день и открыт ли выбор даты.
    var ending by rememberSaveable(clientId) { mutableStateOf<String?>(null) }
    var lastDay by rememberSaveable(clientId) { mutableStateOf(ClientScheduleRules.defaultLastDay(today).toString()) }
    var pickingDay by rememberSaveable(clientId) { mutableStateOf(false) }
    // Форма результата: NEW_RESULT — новый, иначе id изменяемого.
    var resultForm by rememberSaveable(clientId) { mutableStateOf<String?>(null) }
    // Окно «Кабинет» (2.13).
    var cabinetOpen by rememberSaveable(clientId) { mutableStateOf(false) }
    // Согласия из кабинета (6.1, шаг 2.13а): «Нет согласия на фото» у ссылки в «Инфо».
    val consents by remember(cabinet) { cabinet?.repository?.consents ?: flowOf(emptyMap()) }.collectAsState(initial = emptyMap())
    // СПТ клиента (4.9, шаг 3.7а): блок в «Инфо» и окно «Купил блок со скидкой» — id дела.
    val spt by remember(clients, clientId, today) { clients.spt.ofClient(clientId, today) }.collectAsState(initial = emptyList())
    var sptEditing by rememberSaveable(clientId) { mutableStateOf<String?>(null) }
    // «Не будет на период» (4.2а, шаг 5.3у).
    var period by rememberSaveable(clientId) { mutableStateOf(false) }
    // Ближайшие соревнования (шаг 5.42): строка под шапкой и её окно — id соревнования.
    val starts by remember(clients, clientId, today) { clients.competitions.ofClient(clientId, today) }.collectAsState(initial = emptyList())
    var startOpen by rememberSaveable(clientId) { mutableStateOf<String?>(null) }

    if (row == null) {
        // Клиента только что удалили или объединили — карточка вот-вот закроется.
        CardTopBar(onBack, menu = null)
        return
    }
    val client = row.client
    val name = "${client.lastName} ${client.firstName}"
    val loadedTrainings = trainings
    val stats = loadedTrainings?.let { list ->
        ClientStats.of(list.map { it.training.start.date to ClientOutcome.of(it.training.status, it.participation.status) }, today)
    }
    val hasTrainings = !loadedTrainings.isNullOrEmpty()
    val schedule = series?.let { ClientScheduleRules.ordered(it, today) }
    val active = client.status != ClientStatus.ARCHIVED
    val hasResults = !results.isNullOrEmpty()
    val showTabs = hasTrainings || !schedule.isNullOrEmpty() || hasResults
    val tabs = CardTab.entries.filter { it != CardTab.RESULTS || hasResults }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CardTopBar(onBack) { close ->
                MenuAction("Изменить", PIcons.Edit, {
                    close()
                    nav.open(ClientRoute.edit(clientId))
                })
                if (active) {
                    // Лист ожидания (4.16): нет записи — новая с этим клиентом, есть — «Изменить» её.
                    MenuAction(if (waits == null) WaitFormat.TO_WAITLIST else WaitFormat.TITLE_EDIT, PIcons.Schedule, {
                        close()
                        nav.open(waits?.let { ClientRoute.waitEdit(it.entry.id) } ?: ClientRoute.waitNew(clientId))
                    })
                }
                // «Не будет на период» (4.2а): отпуск, лето — отменить все тренировки клиента с … по ….
                if (active && hasTrainings) {
                    MenuAction(PeriodCancelFormat.MENU, PIcons.CalendarMonth, {
                        close()
                        period = true
                    })
                }
                // «Отчёт» (5.15, шаг 5.3к): тренировки клиента по парам за месяц — когда они есть.
                if (onReport != null && hasTrainings) {
                    MenuAction(ClientReportFormat.MENU, PIcons.BarChart, {
                        close()
                        onReport(clientId)
                    })
                }
                if (rows.size > 1) {
                    MenuAction("Объединить с…", PIcons.CallMerge, {
                        close()
                        nav.open(ClientRoute.merge(clientId))
                    })
                }
                if (client.status == ClientStatus.ARCHIVED) {
                    MenuAction("Вернуть из архива", PIcons.Unarchive, {
                        close()
                        scope.launch { clients.unarchive(clientId) }
                        messages.show("$name — снова среди активных")
                    })
                } else {
                    MenuAction("В архив", PIcons.Archive, {
                        close()
                        // Сообщение — когда запись прошла: «Отменить» возвращает и места в группах (4.4).
                        scope.launch {
                            val undo = clients.archive(clientId) ?: return@launch
                            messages.showUndo("$name в архиве") { scope.launch { clients.undoArchive(undo) } }
                        }
                    })
                }
                HorizontalDivider(color = PersonalkaTheme.colors.divider)
                MenuAction("Удалить полностью", PIcons.Delete, {
                    close()
                    surname = ""
                    deleteStep = 1
                }, danger = true)
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                CardHeader(row, today, noBooking = clientId in followup.noBooking, waits = waits != null)
                if (starts.isNotEmpty()) ClientStarts(starts, today, onOpen = { startOpen = it.competition.id })
                if (stats != null && !stats.isEmpty) StatsRow(stats)
                reliability?.takeIf { it.total > 0 }?.let { ReliabilityRow(clientId, it) }
                if (active || cabinet != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = Dimens.space4, end = Dimens.space4, top = Dimens.space3),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
                    ) {
                        // Клиента в архиве не записывают: сначала «Вернуть из архива». Кабинет закрыть можно и у него.
                        if (active) {
                            SecondaryButton(
                                ClientFormat.ADD_TRAINING,
                                { onForm(TrainingFormKey.new(clientId = clientId)) },
                                modifier = Modifier.weight(1f).testTag(CARD_ADD_TRAINING_TAG),
                                icon = PIcons.Add,
                            )
                            SecondaryButton(
                                ResultFormat.ADD,
                                { resultForm = NEW_RESULT },
                                modifier = Modifier.weight(1f).testTag(CARD_ADD_RESULT_TAG),
                                icon = PIcons.Add,
                            )
                        }
                        if (cabinet != null) {
                            OutlineButton(
                                CabinetLinkFormat.BUTTON,
                                { cabinetOpen = true },
                                modifier = Modifier.weight(1f).testTag(CARD_CABINET_TAG),
                                icon = PIcons.Link,
                            )
                        }
                    }
                }
                val loadedResults = results
                if (loadedTrainings != null && schedule != null && loadedResults != null) {
                    if (showTabs) {
                        Tabs(tabs, tab) { tab = it }
                    }
                    val shownTab = if (!showTabs) CardTab.INFO else tab.takeIf { it in tabs } ?: CardTab.TRAININGS
                    when (shownTab) {
                        CardTab.TRAININGS -> TrainingsTab(clientId, loadedTrainings, now, upcomingCount)
                        CardTab.RESULTS -> ResultsTab(clientId, loadedResults, today, onOpen = { resultForm = it.id })
                        CardTab.INFO -> InfoTab(
                            client,
                            relatives.orEmpty(),
                            today,
                            nav,
                            clients,
                            messages,
                            scope,
                            noPhoto = cabinet != null && CabinetLinkRules.noPhoto(consents[client.id]),
                            spt = spt,
                            onSpt = { sptEditing = it.case.id },
                        )
                        CardTab.SCHEDULE -> ScheduleTab(
                            list = schedule,
                            today = today,
                            active = active,
                            onChangeFrom = { onForm(TrainingFormKey.series(it)) },
                            onEnd = {
                                lastDay = ClientScheduleRules.defaultLastDay(today).toString()
                                ending = it
                            },
                            onAdd = { onForm(TrainingFormKey.new(clientId = clientId, weekly = true)) },
                        )
                    }
                }
                Spacer(Modifier.height(Dimens.space6))
            }
        }

        spt.firstOrNull { it.case.id == sptEditing }?.let { view ->
            val close = { sptEditing = null }
            SptPurchasePanel(
                case = view.case,
                name = name,
                initial = SptRules.defaultPurchase(view.case, today),
                bonus = view.bonus,
                onSave = { date ->
                    close()
                    scope.launch {
                        val saved = clients.spt.close(view.case.id, date).first ?: return@launch
                        messages.showUndo(SptFormat.closedMessage(saved.name)) { scope.launch { clients.spt.undo(saved) } }
                    }
                },
                onUnmark = if (view.status == SptCaseStatus.CLOSED) {
                    {
                        close()
                        scope.launch {
                            val saved = clients.spt.reopen(view.case.id) ?: return@launch
                            messages.showUndo(SptFormat.reopenedMessage(saved.name)) { scope.launch { clients.spt.undo(saved) } }
                        }
                    }
                } else {
                    null
                },
                onDismiss = close,
            )
        }

        if (period) {
            PeriodCancelPanel(
                clientId = clientId,
                name = name,
                from = today,
                today = today,
                cards = forms.cards,
                messages = messages,
                scope = scope,
                onClose = { period = false },
            )
        }

        starts.firstOrNull { it.competition.id == startOpen }?.let { start ->
            ClientStartPanel(
                start = start,
                results = results.orEmpty(),
                onHanded = { itemId, handed -> scope.launch { clients.competitions.setHanded(start.participant.id, itemId, handed) } },
                onOpen = onCompetition?.let { open ->
                    {
                        startOpen = null
                        open(start.competition.id)
                    }
                },
                onClose = { startOpen = null },
            )
        }

        if (cabinetOpen && cabinet != null) {
            CabinetPanel(client, cabinet, today, messages, scope, onClose = { cabinetOpen = false })
        }

        resultForm?.let { key ->
            val editing = results?.firstOrNull { it.id == key }
            if (key == NEW_RESULT || editing != null) {
                ResultFormPanel(
                    who = listOf(ResultWho(clientId, name)),
                    date = today,
                    editing = editing,
                    results = clients.results,
                    messages = messages,
                    scope = scope,
                    onClose = { resultForm = null },
                    // Сохранённый виден сразу: вкладка «Результаты».
                    onSaved = { tab = CardTab.RESULTS },
                )
            }
        }

        val endingSeries = schedule?.firstOrNull { it.id == ending }
        if (endingSeries != null) {
            val day = LocalDate.parse(lastDay)
            val problem = ClientScheduleRules.lastDayProblem(day, today)
            // Кто ждёт это время из листа ожидания (4.16) — до того, как серию завершат.
            val waitLine by produceState<String?>(null, endingSeries.id, day) { value = clients.waitlist.waitingForSeriesEnd(endingSeries.id, day) }
            Panel(ClientFormat.END_TITLE, onDismiss = { ending = null }) {
                Text(
                    ClientFormat.seriesDays(endingSeries.weekdays, endingSeries.startTime, endingSeries.durationMin),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = PersonalkaTheme.colors.text,
                )
                SectionLabel(ClientFormat.LAST_DAY)
                PickBox(
                    text = TrainingFormat.date(day),
                    icon = PIcons.CalendarMonth,
                    onClick = { pickingDay = true },
                    modifier = Modifier.fillMaxWidth().testTag(END_DAY_TAG),
                    error = problem,
                )
                problem?.let { ErrorText(it) }
                Text(ClientFormat.END_NOTE, style = MaterialTheme.typography.bodySmall, color = PersonalkaTheme.colors.textMuted)
                waitLine?.let { Note(it, Modifier.testTag(WAIT_LINE_TAG)) }
                PanelActions(
                    primary = ClientFormat.END_SERIES,
                    onPrimary = {
                        val id = endingSeries.id
                        ending = null
                        scope.launch {
                            val result = forms.endSeries(id, day) as? SaveResult.Saved ?: return@launch
                            messages.showUndo(result.message) { scope.launch { forms.undo(result.undo) } }
                        }
                    },
                    secondary = "Отмена",
                    onSecondary = { ending = null },
                    primaryEnabled = problem == null,
                )
            }
            if (pickingDay) {
                DatePickerPanel(
                    initial = day,
                    onPick = {
                        pickingDay = false
                        lastDay = it.toString()
                    },
                    onDismiss = { pickingDay = false },
                )
            }
        }

        when (deleteStep) {
            1 -> Panel("Удалить клиента полностью?", onDismiss = { deleteStep = 0 }) {
                Text(
                    "$name: карточка, результаты, связи и будущие тренировки удалятся навсегда, вернуть их будет нельзя. " +
                        "Прошедшие тренировки останутся в зарплате — без имени и записей о клиенте; в карточке тренировки это строка «Удалённый клиент», там же ошибочную отметку можно убрать.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PersonalkaTheme.colors.text,
                )
                PanelActions("Дальше", { deleteStep = 2 }, "Отмена", { deleteStep = 0 })
            }
            2 -> Panel("Введите фамилию клиента", onDismiss = { deleteStep = 0 }) {
                Text(
                    "Так приложение убедится, что удаляется именно $name.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PersonalkaTheme.colors.text,
                )
                Field("Фамилия", surname, { surname = it }, tag = DELETE_SURNAME_TAG)
                PanelActions(
                    primary = "Удалить навсегда",
                    onPrimary = {
                        deleteStep = 0
                        scope.launch { clients.erase(clientId) }
                        nav.back()
                        messages.show(RuText.bySex(client.sex, "$name удалён", "$name удалена", "Клиент удалён"))
                    },
                    secondary = "Отмена",
                    onSecondary = { deleteStep = 0 },
                    primaryEnabled = ClientRules.key(surname) == ClientRules.key(client.lastName),
                )
            }
        }
    }
}

/** Верх карточки: «Назад» и меню «…». */
@Composable
private fun CardTopBar(onBack: (() -> Unit)?, menu: (@Composable (close: () -> Unit) -> Unit)?) {
    val colors = PersonalkaTheme.colors
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(PIcons.ArrowBack, contentDescription = "Назад", tint = colors.text)
            }
        }
        Spacer(Modifier.weight(1f))
        if (menu != null) {
            Box {
                IconButton(onClick = { open = true }, modifier = Modifier.testTag(CARD_MENU_TAG)) {
                    Icon(PIcons.MoreVert, contentDescription = "Ещё действия", tint = colors.text)
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                    menu { open = false }
                }
            }
        }
    }
}

/** Имя, метки и строка «11 лет · Вт, Чт 13:30 · ПТ ББ». */
@Composable
private fun CardHeader(row: ClientRow, today: LocalDate, noBooking: Boolean, waits: Boolean) {
    val colors = PersonalkaTheme.colors
    val client = row.client
    Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.space4)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EditableAvatar(client.avatar(today), client.id, 64.dp)
            Spacer(Modifier.width(Dimens.space4))
            Text(
                "${client.lastName} ${client.firstName}",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text,
            )
        }
        Spacer(Modifier.height(Dimens.space2))
        val line = listOfNotNull(client.birthDate?.let { ClientFormat.age(it, today) }, ClientFormat.schedule(row.schedule))
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space2), verticalAlignment = Alignment.CenterVertically) {
            OutlineLabel(ClientFormat.adult(client.adultOn(today)))
            if (client.status == ClientStatus.ARCHIVED) OutlineLabel("В архиве")
            if (noBooking) OutlineLabel(FollowupFormat.NO_BOOKING, PIcons.CalendarMonth)
            if (waits) OutlineLabel(WaitFormat.LABEL, PIcons.Schedule)
            if (line.isNotEmpty()) {
                Text(line.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        }
    }
}

/** Метка во вдавленной плашке (шаг 5.15, было — рамка): «Ребёнок», «В архиве», «Нет записи» — со значком. */
@Composable
private fun OutlineLabel(text: String, icon: ImageVector? = null) {
    val colors = PersonalkaTheme.colors
    Row(
        Modifier
            .insetLevel(MaterialTheme.shapes.small, colors)
            .padding(horizontal = Dimens.space2, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = colors.text)
    }
}

/** Надёжность (шаг 3.14): «Надёжность 84 %» цветом уровня и «8 отмен из 50». */
@Composable
private fun ReliabilityRow(clientId: String, r: Reliability) {
    Row(
        Modifier.padding(start = Dimens.space4, end = Dimens.space4, top = Dimens.space2).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReliabilityChip(r, ReliabilityFormat.label(r), clientId)
        Spacer(Modifier.width(Dimens.space2))
        Text(ReliabilityFormat.basis(r), style = MaterialTheme.typography.bodySmall, color = PersonalkaTheme.colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Счётчики плитками (шаг 5.11г): «проведено» зелёная, «со списанием» янтарная, если были, остальные нейтральные. */
@Composable
private fun StatsRow(stats: ClientStats) {
    val colors = PersonalkaTheme.colors
    TileRow(Modifier.padding(start = Dimens.space4, end = Dimens.space4, top = Dimens.space3)) {
        Tile(RuText.digits(stats.done.toLong()), "проведено", tone = if (stats.done > 0) colors.doneTone() else colors.neutralTone(), narrow = true)
        Tile(RuText.digits(stats.cancelled.toLong()), "отменено", narrow = true)
        Tile(RuText.digits(stats.charged.toLong()), "со списанием", tone = if (stats.charged > 0) colors.chargedTone() else colors.neutralTone(), narrow = true)
        Tile(ClientFormat.tenths(stats.perMonthTenths), "в месяц", narrow = true)
    }
}

@Composable
private fun Tabs(tabs: List<CardTab>, selected: CardTab, onSelect: (CardTab) -> Unit) {
    SegmentTabs(tabs, selected, { it.title }, onSelect, Modifier.padding(top = Dimens.space3), tag = { cardTabTag(it) })
}

// --- Тренировки ---

/**
 * «Тренировки» (5.9): вверху ближайшие — сколько задано в настройках, у первой план; ниже история от новых
 * к старым со статусом клиента, фильтр «Все / Проведённые / Отменённые». Нажатие раскрывает план, факт
 * и поведение или причину отмены.
 */
@Composable
private fun TrainingsTab(clientId: String, list: List<ClientTrainingRow>, now: LocalDateTime, upcomingCount: Int) {
    val colors = PersonalkaTheme.colors
    var filter by rememberSaveable(clientId) { mutableStateOf(HistoryFilter.ALL) }
    var expanded by rememberSaveable(clientId) { mutableStateOf<String?>(null) }
    val ahead: (ClientTrainingRow) -> Boolean = {
        it.training.start >= now && it.training.status == TrainingStatus.PLANNED && it.participation.status == ParticipationStatus.EXPECTED
    }
    val upcoming = list.filter(ahead).sortedBy { it.training.start }.take(upcomingCount)
    val history = list.filterNot(ahead).sortedByDescending { it.training.start }.filter { row ->
        val outcome = row.outcome
        when (filter) {
            HistoryFilter.ALL -> true
            HistoryFilter.DONE -> outcome == ClientOutcome.DONE
            HistoryFilter.CANCELLED -> outcome == ClientOutcome.CANCELLED || outcome == ClientOutcome.CANCELLED_CHARGED
        }
    }

    Column(Modifier.padding(horizontal = Dimens.space4)) {
        if (upcoming.isNotEmpty()) {
            TabSectionTitle("Ближайшие")
            ListCard {
                upcoming.forEachIndexed { index, row ->
                    if (index > 0) RowDivider()
                    TrainingItem(row, showPlan = index == 0, expanded = false, onClick = null, status = false)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = Dimens.space3), verticalAlignment = Alignment.CenterVertically) {
            Text("История", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space2)) {
            HistoryFilter.entries.forEach { option ->
                ChoiceChip(option.title, filter == option, onClick = { filter = option })
            }
        }
        Spacer(Modifier.height(Dimens.space2))
        if (history.isEmpty()) {
            Text("Здесь пока пусто", style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
        } else {
            ListCard {
                history.forEachIndexed { index, row ->
                    if (index > 0) RowDivider()
                    val id = row.training.id
                    TrainingItem(
                        row = row,
                        showPlan = false,
                        expanded = expanded == id,
                        onClick = { expanded = if (expanded == id) null else id },
                        status = true,
                    )
                }
            }
        }
    }
}

private val ClientTrainingRow.outcome: ClientOutcome get() = ClientOutcome.of(training.status, participation.status)

/** Строка тренировки: дата и время слева, «ПТ · ББ», статус справа; раскрытая — записи дневника. */
@Composable
private fun TrainingItem(row: ClientTrainingRow, showPlan: Boolean, expanded: Boolean, onClick: (() -> Unit)?, status: Boolean) {
    val colors = PersonalkaTheme.colors
    val training = row.training
    val outcome = row.outcome
    val what = listOfNotNull(row.type?.shortName, row.place?.shortName).joinToString(" · ").ifEmpty { "Тренировка" }
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space3),
    ) {
        Column(Modifier.width(72.dp)) {
            Text(DateFormat.short(training.start.date), style = MaterialTheme.typography.labelMedium.tabular(), color = colors.text)
            Text(DateFormat.time(training.start.time), style = MaterialTheme.typography.bodySmall.tabular(), color = colors.textMuted)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Шаг 5.12б: точка цвета места перед «ПТ · ББ», как в календаре.
            Row(verticalAlignment = Alignment.CenterVertically) {
                row.place?.let {
                    PlaceDot(PlaceColor.of(it.color))
                    Spacer(Modifier.width(Dimens.space2))
                }
                Text(what, style = MaterialTheme.typography.bodyLarge, color = colors.text)
            }
            if (row.noDiary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(colors.accentGraphic, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text("нет дневника", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                }
            }
            val plan = training.plan
            if (showPlan && !plan.isNullOrBlank()) {
                Text("План: $plan", style = MaterialTheme.typography.bodySmall, color = colors.text)
            }
            if (expanded) {
                val reason = row.participation.cancelReason ?: training.cancelReason
                listOfNotNull(
                    plan?.let { "План" to it },
                    training.fact?.let { "Факт" to it },
                    row.participation.behavior?.let { "Поведение" to it },
                    reason?.takeIf { outcome == ClientOutcome.CANCELLED || outcome == ClientOutcome.CANCELLED_CHARGED }?.let { "Причина" to it },
                ).filter { it.second.isNotBlank() }.forEach { (label, text) ->
                    Spacer(Modifier.height(Dimens.space1))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.text)
                }
            }
        }
        if (status) StatusLabel(outcome)
    }
}

/** Итог клиента на тренировке (4.1) — те же слова, что в кабинете. */
@Composable
private fun StatusLabel(outcome: ClientOutcome) {
    val colors = PersonalkaTheme.colors
    val (background, content) = when (outcome) {
        ClientOutcome.DONE -> colors.doneContainer to colors.onDoneContainer
        ClientOutcome.CANCELLED_CHARGED -> colors.chargedContainer to colors.onChargedContainer
        ClientOutcome.CANCELLED -> colors.surfaceAlt to colors.text
        ClientOutcome.PLANNED -> Color.Transparent to colors.textMuted
    }
    Row(
        Modifier.background(background, MaterialTheme.shapes.small).padding(horizontal = Dimens.space2, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (outcome == ClientOutcome.DONE) {
            Icon(PIcons.Check, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(outcome.label, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun TabSectionTitle(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = Dimens.space4, bottom = Dimens.space2),
        style = MaterialTheme.typography.labelMedium,
        color = PersonalkaTheme.colors.textMuted,
    )
}

// --- Расписание ---

/**
 * «Расписание» (5.9, макет ClCardSchedule): серии клиента — дни и время, тип · место, период. У идущей —
 * «Изменить с даты…» и «Завершить», завершённая — бледнее и без кнопок; ниже «+ Серия».
 */
@Composable
private fun ScheduleTab(
    list: List<ScheduleSeries>,
    today: LocalDate,
    active: Boolean,
    onChangeFrom: (String) -> Unit,
    onEnd: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val colors = PersonalkaTheme.colors
    Column(Modifier.padding(horizontal = Dimens.space4), verticalArrangement = Arrangement.spacedBy(Dimens.space3)) {
        TabSectionTitle(ClientFormat.SCHEDULE_TITLE)
        if (list.isEmpty()) {
            Text(ClientFormat.NO_SCHEDULE, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
        }
        list.forEach { s ->
            val ended = s.endedOn(today)
            ListCard {
                Column(Modifier.fillMaxWidth().padding(Dimens.space4), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        ClientFormat.seriesDays(s.weekdays, s.startTime, s.durationMin),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = if (ended) colors.textMuted else colors.text,
                    )
                    Text(
                        ClientFormat.seriesPeriod(s.typeShort, s.placeShort, s.validFrom, s.validTo, today),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = colors.textMuted,
                    )
                    if (!ended && active) {
                        Row(Modifier.padding(top = Dimens.space2), verticalAlignment = Alignment.CenterVertically) {
                            SecondaryButton(ClientFormat.CHANGE_FROM, { onChangeFrom(s.id) }, modifier = Modifier.testTag(changeFromTag(s.id)))
                            Spacer(Modifier.width(Dimens.space2))
                            TextButton(onClick = { onEnd(s.id) }, modifier = Modifier.heightIn(min = Dimens.touch).testTag(endSeriesTag(s.id))) {
                                Text(ClientFormat.END_SERIES, style = MaterialTheme.typography.labelLarge, color = colors.text)
                            }
                        }
                    }
                }
            }
        }
        if (active) {
            OutlineButton(
                ClientFormat.ADD_SERIES,
                onAdd,
                modifier = Modifier.fillMaxWidth().testTag(CARD_ADD_SERIES_TAG),
                icon = PIcons.Add,
            )
        }
    }
}

// --- Инфо ---

/**
 * «Инфо» (5.9): дата рождения и пол, родственники (4.17), для связи, фото и видео, имя в 1С. Заметка «видна
 * только вам» — шаг 2.4, стартовая тренировка со статусом и «Купил блок со скидкой» — шаг 3.7а.
 */
@Composable
private fun InfoTab(
    client: ClientEntity,
    relatives: List<RelativeRow>,
    today: LocalDate,
    nav: ClientNav,
    clients: ClientRepository,
    messages: MessageState,
    scope: CoroutineScope,
    noPhoto: Boolean,
    spt: List<SptCaseView>,
    onSpt: (SptCaseView) -> Unit,
) {
    val colors = PersonalkaTheme.colors
    val uri = LocalUriHandler.current
    val max = LocalMaxMessenger.current
    Column(Modifier.padding(horizontal = Dimens.space4).padding(top = Dimens.space4), verticalArrangement = Arrangement.spacedBy(Dimens.space3)) {
        val birth = client.birthDate
        val sex = client.sex
        if (birth != null || sex != null) {
            ListCard {
                if (birth != null) InfoLine("Дата рождения", ClientFormat.birth(birth, today), icon = PIcons.Cake)
                if (birth != null && sex != null) RowDivider()
                if (sex != null) InfoLine("Пол", ClientFormat.sex(sex), icon = PIcons.Person)
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = Dimens.space2), verticalAlignment = Alignment.CenterVertically) {
            Text("Родственники", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            SecondaryButton(
                "Родственник",
                { nav.open(ClientRoute.relative(client.id)) },
                icon = PIcons.Add,
                modifier = Modifier.testTag(ADD_RELATIVE_TAG),
            )
        }
        if (relatives.isEmpty()) {
            Text("Родственников нет", style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
        } else {
            ListCard {
                relatives.forEachIndexed { index, relative ->
                    if (index > 0) RowDivider()
                    RelativeItem(
                        relative = relative,
                        today = today,
                        onOpen = { nav.open(ClientRoute.card(relative.relative.id)) },
                        onEdit = { nav.open(ClientRoute.relation(client.id, relative.link.relationId)) },
                        onRemove = {
                            val id = relative.link.relationId
                            scope.launch { clients.removeRelation(id) }
                            messages.showUndo("Связь убрана") { scope.launch { clients.restoreRelation(id) } }
                        },
                    )
                }
            }
        }

        val phone = client.contactPhone
        val media = client.mediaUrl
        Spacer(Modifier.height(Dimens.space1))
        ListCard {
            if (phone != null || client.contactName != null) {
                InfoLine(
                    label = listOfNotNull("Для связи", client.contactName).joinToString(" · "),
                    value = phone?.let { ClientFormat.phone(it) } ?: "Телефона нет",
                    icon = PIcons.Call,
                    action = if (phone != null) {
                        {
                            val dial = phone.filter { it.isDigit() || it == '+' }
                            Row {
                                if (max != null && max.installed()) {
                                    IconButton(
                                        onClick = { if (max.open(dial)) messages.show(MAX_COPIED) },
                                        modifier = Modifier.testTag(MAX_TAG),
                                    ) {
                                        Icon(PIcons.Chat, contentDescription = "Написать в Макс", tint = colors.text)
                                    }
                                }
                                IconButton(onClick = { runCatching { uri.openUri("tel:$dial") } }) {
                                    Icon(PIcons.Call, contentDescription = "Позвонить", tint = colors.text)
                                }
                            }
                        }
                    } else {
                        null
                    },
                )
                RowDivider()
            }
            if (media != null) {
                InfoLine(
                    label = "Фото и видео",
                    value = media.removePrefix("https://").removePrefix("http://"),
                    icon = PIcons.FolderOpen,
                    // Родитель не дал согласия на фото (6.1): в кабинете ссылки нет.
                    warning = if (noPhoto) CabinetLinkFormat.NO_PHOTO else null,
                    tag = CLIENT_NO_PHOTO_TAG.takeIf { noPhoto },
                    action = {
                        IconButton(onClick = { runCatching { uri.openUri(if ("://" in media) media else "https://$media") } }) {
                            Icon(PIcons.OpenInNew, contentDescription = "Открыть ссылку", tint = colors.text)
                        }
                    },
                )
            } else {
                InfoLine(
                    label = "Фото и видео",
                    value = "Ссылки нет",
                    muted = true,
                    icon = PIcons.FolderOpen,
                    action = {
                        TextButton(onClick = { nav.open(ClientRoute.edit(client.id)) }) {
                            Text("Добавить", style = MaterialTheme.typography.labelLarge, color = colors.text)
                        }
                    },
                )
            }
            val name1c = client.name1c
            if (name1c != null) {
                RowDivider()
                InfoLine("Имя в 1С", name1c, icon = PIcons.FactCheck)
            }
            val note = client.privateNote
            if (note != null) {
                RowDivider()
                NoteLine(note)
            }
        }
        // Стартовая тренировка (4.9): статус и «Купил блок со скидкой» — последним блоком, как в макете ClCardInfo.
        spt.forEach { view ->
            SptBlock(view, today, onClick = { onSpt(view) }, onDecline = {
                scope.launch {
                    val saved = clients.spt.decline(view.case.id) ?: return@launch
                    messages.showUndo(SptFormat.declinedMessage(saved.name)) { scope.launch { clients.spt.undo(saved) } }
                }
            })
        }
    }
}

/** Заметка «только для себя» (5.9): замок, подпись «Заметка · видна только вам», текст целиком. */
@Composable
private fun NoteLine(text: String) {
    val colors = PersonalkaTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = Dimens.row).testTag(CARD_NOTE_TAG)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(ClientFormat.NOTE, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.text)
        }
        Spacer(Modifier.width(Dimens.space2))
        Icon(PIcons.Lock, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
    }
}

/** Строка «Инфо»: подпись мелко, значение под ней, справа — действие; [warning] — пометка под значением. */
@Composable
private fun InfoLine(
    label: String,
    value: String,
    muted: Boolean = false,
    warning: String? = null,
    tag: String? = null,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = PersonalkaTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = Dimens.row).padding(start = Dimens.space4, end = 4.dp, top = Dimens.space2, bottom = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Шаг 5.12б: значок строки в нейтральном квадратике, как пункты «Ещё».
        if (icon != null) {
            PlaceBadge(null, icon = icon)
            Spacer(Modifier.width(Dimens.space3))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge.tabular(),
                color = if (muted) colors.textMuted else colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (warning != null) {
                Text(
                    warning,
                    Modifier.then(if (tag != null) Modifier.testTag(tag) else Modifier),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
        }
        if (action != null) action() else Spacer(Modifier.width(Dimens.space3))
    }
}

/**
 * Родственник (5.9, 4.17): кем приходится, имя, возраст и расписание; в архиве — с пометкой. Нажатие открывает
 * его карточку, долгое — «Изменить связь» и «Убрать связь»; для TalkBack — те же действия у строки.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RelativeItem(relative: RelativeRow, today: LocalDate, onOpen: () -> Unit, onEdit: () -> Unit, onRemove: () -> Unit) {
    val colors = PersonalkaTheme.colors
    var menu by remember { mutableStateOf(false) }
    val person = relative.relative
    val name = "${person.lastName} ${person.firstName}"
    val word = Relations.word(relative.link.role, person.sex, relative.link.label)
    val line = listOfNotNull(person.birthDate?.let { ClientFormat.age(it, today) }, ClientFormat.schedule(relative.schedule)) +
        if (person.status == ClientStatus.ARCHIVED) listOf("в архиве") else emptyList()
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.row)
                .background(if (menu) colors.surfaceAlt else Color.Transparent)
                .combinedClickable(onClick = onOpen, onLongClick = { menu = true })
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction("Изменить связь") { onEdit(); true },
                        CustomAccessibilityAction("Убрать связь") { onRemove(); true },
                    )
                }
                .testTag(relativeRowTag(name))
                .padding(start = Dimens.space4, end = Dimens.space2, top = Dimens.space2, bottom = Dimens.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(word, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                Text(name, style = MaterialTheme.typography.labelLarge, color = colors.text)
                if (line.isNotEmpty()) {
                    Text(
                        line.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = colors.surface) {
            MenuAction("Изменить связь", PIcons.Edit, {
                menu = false
                onEdit()
            })
            MenuAction("Убрать связь", PIcons.LinkOff, {
                menu = false
                onRemove()
            }, danger = true)
        }
    }
}
