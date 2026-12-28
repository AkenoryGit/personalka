package com.akenory.personalka.ui.calendar

import com.akenory.personalka.ui.components.fit
import com.akenory.personalka.ui.components.forFont
import com.akenory.personalka.data.restrictions.RestrictionSaveResult
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.RestrictionFormRules
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.theme.OnAurora
import com.akenory.personalka.ui.theme.AuroraBrush
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.width
import com.akenory.personalka.domain.calendar.SearchHit
import com.akenory.personalka.domain.calendar.SearchKind
import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.restriction.PersonalRules
import com.akenory.personalka.domain.restriction.PostponeChoice
import kotlinx.coroutines.delay
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.calendar.CalendarPlace
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.calendar.CalendarTraining
import com.akenory.personalka.data.calendar.CalendarZone
import com.akenory.personalka.data.calendar.MoveResult
import com.akenory.personalka.data.calendar.WorkHours
import com.akenory.personalka.data.calendar.joinRestrictionLabels
import com.akenory.personalka.data.money.SalaryRepository
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.training.EditScope
import com.akenory.personalka.domain.calendar.CalendarDrag
import com.akenory.personalka.domain.calendar.CalendarGrid
import com.akenory.personalka.domain.calendar.CalendarView
import com.akenory.personalka.domain.calendar.CalendarViews
import com.akenory.personalka.domain.calendar.DaySpan
import com.akenory.personalka.domain.calendar.MonthRules
import com.akenory.personalka.domain.calendar.MoveProblem
import com.akenory.personalka.domain.calendar.ZoneKind
import com.akenory.personalka.domain.format.CalendarFormat
import com.akenory.personalka.domain.format.CalendarMoneyFormat
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.TrainingFormat
import com.akenory.personalka.domain.format.ZoneFormat
import com.akenory.personalka.domain.money.DayMoney
import com.akenory.personalka.domain.reference.TypePresets
import com.akenory.personalka.domain.training.TrainingTime
import com.akenory.personalka.ui.clients.MenuAction
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.Panel
import com.akenory.personalka.ui.components.PrimaryButton
import com.akenory.personalka.ui.components.SecondaryButton
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.shell.LocalWide
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.Motion
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.tabular
import com.akenory.personalka.ui.training.ConflictPanel
import com.akenory.personalka.ui.training.ScopePanel
import com.akenory.personalka.ui.training.TrainingCardHost
import com.akenory.personalka.ui.training.TrainingCardKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

internal const val TODAY_LABEL = "Сегодня"

/** Кнопки окна зоны (ТЗ 5.3, макет «Нажатие на запрет»). */
internal const val EDIT_ZONE = "Изменить"
internal const val SKIP_DAY = "Пропустить этот день"
internal const val DELETE_ZONE = "Удалить"
internal const val ZONE_NOTE_TAG = "zone-note"
internal const val ZONE_MARKED_TAG = "zone-marked"

/** Меню по длительному нажатию на тренировку (ТЗ 5.3, макет «Удержание на тренировке»). */
internal const val NEW_AT_THIS_TIME = "Новая тренировка на это время"
internal const val CANCEL_TRAINING = "Отменить"
internal const val COPY_TRAINING = "Копировать"

/** После «Копировать»: вставить её предлагает форма новой тренировки (5.5). */
internal const val COPIED = "Тренировка скопирована"

/** Проведённую или с отметками «пришёл» не перенести туда, где её ещё нельзя было бы отметить. */
internal const val MARKED_STAYS = "Проведённую тренировку нельзя перенести в будущее"

/** День в строке недели. */
fun weekDayTag(date: LocalDate) = "week-$date"

private const val ID_SEPARATOR = "\n"

/**
 * «Календарь» (ТЗ 5.3): шапка с месяцем и мини-календарём, «Сегодня», видом и фильтром мест; вид «День» со строкой
 * недели пн–вс или «Несколько дней» (3, 5, 7) со строкой дней над колонками — сетка с дежурствами и запретами под
 * тренировками, жесты — перенос, меню, быстрое создание; «Месяц» — сетка дней со списком выбранного дня; «Список»
 * — тренировки по дням подряд.
 *
 * Вид запоминается на этом телефоне отдельно для сложенного и разложенного Fold ([DevicePrefs]); по умолчанию
 * на сложенном — «День», на разложенном — «Несколько дней» по настройке тренера. Фильтр мест скрывает
 * тренировки, дежурства и запреты других мест; показ отменённых включается в меню вида.
 *
 * Выбранный день — один на все виды (шаг 1.12а): на сетке это первая колонка листания, в «Месяце» — выбранная
 * клетка, в «Списке» — первый видимый день. Пока открыт «Месяц» или «Список», листание сетки и страница месяца
 * стоят на выбранном дне, поэтому другой вид открывается сразу на нём, без кадра со старым днём.
 *
 * Выбранный день, положение сетки, страница месяца, прокрутка списка, фильтр мест, открытый список «+N», открытая
 * зона, меню тренировки, вопрос для серии и окно «Поставить всё равно?» хранятся выше всего, что зависит от ширины
 * экрана: сложение и разложение Fold их не сбрасывают.
 *
 * Нажатие на тренировку открывает её карточку (5.4, шаг 1.14) — снизу на сложенном, справа на разложенном
 * ([TrainingCardHost]); «Отменить» в меню блока — сразу её панель отмены (5.6).
 *
 * @param scope записи из окон: «Пропустить этот день» и его «Отменить» доживают до конца, даже если экран закрыли.
 * @param card открытая карточка ([TrainingCardKey]); хранится в приложении: «Назад» закрывает сначала её.
 * @param onCard открыть другую карточку или закрыть (`null`).
 * @param onEdit «Изменить» и «Перенести вместо отмены» в карточке — форма тренировки.
 * @param onClient имя клиента в карточке — его карточка; [onGroup] — карточка группы.
 * @param onCreate новая тренировка на это время: удержание на пустом месте и «Новая тренировка на это время».
 * @param onEditZone «Изменить» в окне зоны: форма дежурства или своего запрета (шаг 1.13а).
 * @param goTo открыть этот день — так «Главная» открывает сегодня и завтра (шаг 1.16); [onWent] — день открыт.
 * @param onDiary «Дневник» в карточке — экран дневника (шаг 2.1).
 * @param hideMoney суммы скрыты глазом «Главной» (шаг 5.52) — в календаре их тоже нет; [onHideMoney] — «Деньги по
 *   дням» в меню открывает суммы снова.
 */
@Composable
fun CalendarScreen(
    calendar: CalendarRepository,
    prefs: DevicePrefs,
    now: LocalDateTime,
    messages: MessageState,
    scope: CoroutineScope,
    card: String?,
    onCard: (String?) -> Unit,
    onEdit: (String) -> Unit,
    onClient: (String) -> Unit,
    onGroup: (String) -> Unit,
    onCreate: (LocalDateTime) -> Unit,
    onEditZone: (CalendarZone) -> Unit,
    goTo: LocalDate? = null,
    onWent: () -> Unit = {},
    onDiary: (String) -> Unit = {},
    onSlots: (() -> Unit)? = null,
    salary: SalaryRepository? = null,
    search: Boolean = false,
    onSearch: (Boolean) -> Unit = {},
    hideMoney: Boolean = false,
    onHideMoney: (Boolean) -> Unit = {},
) {
    val onOpen: (CalendarTraining) -> Unit = { training -> onCard(TrainingCardKey.card(training.id)) }
    val today = now.date
    val wide = LocalWide.current
    val ui = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = pageOf(today)) { PAGE_COUNT }
    val months = rememberPagerState(initialPage = MonthRules.page(today)) { MonthRules.PAGE_COUNT }
    val agenda = rememberSaveable(saver = AgendaState.Saver) { AgendaState(pageOf(today)) }
    val agendaList = rememberLazyListState()
    // Выбранный день «Месяца» и «Списка» — номер дня от 1970 г., как страница листания; на сетке он идёт за листанием.
    var pickedPage by rememberSaveable { mutableIntStateOf(pageOf(today)) }
    val picked = dateOfPage(pickedPage)
    val grid = rememberSaveable(saver = DayGridState.Saver) {
        DayGridState(CalendarGrid.openTop(now.time), prefs.float(DevicePrefs.CALENDAR_HOUR) ?: CalendarGrid.HOUR_DEFAULT_DP)
    }
    var moreIds by rememberSaveable { mutableStateOf<String?>(null) }
    var zoneKey by rememberSaveable { mutableStateOf<String?>(null) }
    // «Удалить» из окна зоны (шаг 5.3р): ключ зоны, чьё удаление спрашивается.
    var zoneDeleteKey by rememberSaveable { mutableStateOf<String?>(null) }
    var menuId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var askKey by rememberSaveable { mutableStateOf<String?>(null) }
    // Поиск (шаг 5.48б): слово, подгрузка и прокрутка — выше ветки сложенного и разложенного, сложение их не сбрасывает.
    val searchState = rememberSaveable(saver = SearchState.Saver) { SearchState() }
    val searchList = rememberLazyListState()
    // Последняя нажатая строка остаётся: погасший блок не рисуется, а повторное нажатие мигает снова ([flashes]).
    var flash by remember { mutableStateOf<GridFlash?>(null) }
    var flashes by remember { mutableIntStateOf(0) }
    val flashAlpha = remember { Animatable(0f) }
    LaunchedEffect(flashes) {
        if (flash == null) return@LaunchedEffect
        // Блок коротко мигает дважды; на сложенном — когда календарь уже открылся вместо поиска.
        flashAlpha.snapTo(0f)
        delay(FLASH_DELAY_MS)
        repeat(2) {
            flashAlpha.animateTo(1f, tween(FLASH_IN_MS))
            flashAlpha.animateTo(0f, tween(FLASH_OUT_MS))
        }
    }

    val work by remember(calendar) { calendar.workHours }.collectAsState(initial = WorkHours())
    // Время вне рабочего графика (шаг 5.10д) — приглушённый фон сетки.
    val offHours by remember(calendar) { calendar.offHours }.collectAsState(initial = { _: LocalDate -> emptyList<IntRange>() })
    val step by remember(calendar) { calendar.dragStep }.collectAsState(initial = CalendarDrag.STEP_DEFAULT)
    // Пунктирный блок новой тренировки — такой длины, какую подставит форма: у типа, который в ней первый.
    val newDuration by remember(calendar) {
        calendar.forms.form().map { it.types.firstOrNull()?.defaultDurationMin ?: TypePresets.DEFAULT_DURATION }
    }.collectAsState(initial = TypePresets.DEFAULT_DURATION)

    // Вид — свой у сложенного и разложенного экрана, на этом телефоне; выбор пишется сразу.
    val weekViewDays by remember(calendar) { calendar.weekViewDays }.collectAsState(initial = CalendarViews.DAY_COUNTS.first())
    var viewChanges by remember { mutableIntStateOf(0) }
    val view = remember(wide, weekViewDays, viewChanges) {
        CalendarViews.parse(prefs.string(viewKey(wide)), wide) ?: CalendarViews.default(wide, weekViewDays)
    }
    fun select(next: CalendarView) {
        prefs.putString(viewKey(wide), next.code)
        viewChanges++
    }
    // Выбранный день: на сетке — первая колонка листания, в «Месяце» и «Списке» — свой.
    val day = if (view.grid) dateOfPage(pager.currentPage) else picked

    // На сетке выбранный день идёт за листанием — с него откроются «Месяц» и «Список».
    LaunchedEffect(view.grid) {
        if (!view.grid) return@LaunchedEffect
        if (pager.currentPage != pickedPage) pager.requestScrollToPage(pickedPage)
        snapshotFlow { pager.currentPage }.collect { pickedPage = it }
    }
    // В «Месяце» и «Списке» сетка ждёт на выбранном дне, страница месяца — на его месяце: другой вид откроется на нём же.
    LaunchedEffect(view, pickedPage) {
        if (!view.grid && pager.currentPage != pickedPage) pager.requestScrollToPage(pickedPage)
        val month = MonthRules.page(dateOfPage(pickedPage))
        if (view != CalendarView.Month && months.currentPage != month) months.requestScrollToPage(month)
    }
    // «Месяц» перелистнули — выбран тот же день в новом месяце, а в месяце сегодняшнего дня — сегодня.
    LaunchedEffect(view) {
        if (view != CalendarView.Month) return@LaunchedEffect
        snapshotFlow { months.settledPage }.collect { page ->
            val current = dateOfPage(pickedPage)
            if (MonthRules.page(current) != page) pickedPage = pageOf(MonthRules.sameDay(current, page, today))
        }
    }
    // «Список» открывается с выбранного дня.
    val isAgenda = view == CalendarView.Agenda
    LaunchedEffect(isAgenda) {
        if (!isAgenda) return@LaunchedEffect
        agenda.jump(dateOfPage(pickedPage))
        agendaList.requestScrollToItem(0)
    }

    /**
     * Открыть [date] в текущем виде: «Сегодня» и мини-календарь. На сетке листание едет к нему, в «Месяце» — страница
     * месяца, «Список» начинается с него.
     */
    fun go(date: LocalDate, animate: Boolean) {
        val page = pageOf(date)
        when {
            view.grid -> ui.launch { if (animate) pager.animateScrollToPage(page) else pager.scrollToPage(page) }
            view == CalendarView.Month -> {
                pickedPage = page
                ui.launch { if (animate) months.animateScrollToPage(MonthRules.page(date)) else months.scrollToPage(MonthRules.page(date)) }
            }
            else -> {
                pickedPage = page
                agenda.jump(date)
                agendaList.requestScrollToItem(0)
            }
        }
    }

    /** Нажатие на заголовок дня в «Месяце» и «Списке»: этот день в виде «День». */
    fun openDay(date: LocalDate) {
        pickedPage = pageOf(date)
        pager.requestScrollToPage(pickedPage)
        select(CalendarView.Day)
    }
    /**
     * Строка поиска (ТЗ 5.3, шаг 5.48б): её день во всех видах сразу, сетка — на её времени, блок мигает. На сложенном —
     * вид «День» вместо поиска; на разложенном поиск остаётся слева, день — справа в текущем виде.
     */
    fun openHit(hit: SearchHit) {
        pickedPage = pageOf(hit.date)
        pager.requestScrollToPage(pickedPage)
        months.requestScrollToPage(MonthRules.page(hit.date))
        agenda.jump(hit.date)
        agendaList.requestScrollToItem(0)
        grid.show(hit.start)
        flash = GridFlash(hit.date, hit.id, hit.start, hit.end)
        flashes++
        // Дело и напоминание (шаг 5.49б): сразу их окно — с заметкой, «Сделано» и «Перенести».
        zoneKey = when (hit.kind) {
            SearchKind.TASK -> "${ZoneKind.PERSONAL}/${hit.id}/${hit.date}"
            SearchKind.REMINDER -> "${ZoneKind.REMINDER}/${hit.id}/${hit.date}"
            SearchKind.TRAINING -> null
        }
        if (!wide) {
            if (view != CalendarView.Day) select(CalendarView.Day)
            onSearch(false)
        }
    }
    // «Ещё сегодня» и «Завтра» с «Главной»: день выбран во всех видах сразу — с какого бы ни открылся календарь.
    LaunchedEffect(goTo) {
        val date = goTo ?: return@LaunchedEffect
        pickedPage = pageOf(date)
        pager.requestScrollToPage(pickedPage)
        months.requestScrollToPage(MonthRules.page(date))
        agenda.jump(date)
        agendaList.requestScrollToItem(0)
        onWent()
    }
    var showCancelled by remember { mutableStateOf(prefs.boolean(DevicePrefs.CALENDAR_SHOW_CANCELLED) ?: true) }
    val places by remember(calendar) { calendar.places }.collectAsState(initial = emptyList())
    var placeId by rememberSaveable { mutableStateOf<String?>(null) }
    // Место убрали в архив — фильтр снова «Все места».
    val place = places.firstOrNull { it.id == placeId }

    // Деньги по дням (ТЗ 5.3, шаг 5.10г): флажок на этом телефоне, по умолчанию включён; [salary] нет — зарплата не
    // настроена, считать нечего. С фильтром места — суммы только по нему. Скрыты глазом «Главной» — нет и здесь.
    var showMoney by remember { mutableStateOf(prefs.boolean(DevicePrefs.CALENDAR_SHOW_MONEY) ?: true) }
    val moneyShown = showMoney && !hideMoney
    val moneyOn = salary != null && moneyShown
    val placeIds = remember(place?.id) { place?.id?.let { setOf(it) } }
    val moneyMonths = when {
        !moneyOn -> emptyList()
        view == CalendarView.Month -> listOf(MonthRules.firstOf(months.settledPage).yearMonth)
        view == CalendarView.Day -> DateFormat.weekStart(day).let { listOf(it.yearMonth, it.plus(6, DateTimeUnit.DAY).yearMonth).distinct() }
        else -> emptyList()
    }
    val money = rememberMonthsMoney(salary.takeIf { moneyOn }, moneyMonths, today, placeIds)
    val dayMoney: ((LocalDate) -> DayMoney?)? = if (moneyOn) { date -> money[date.yearMonth]?.day(date) } else null
    // «Деньги по месяцам»: открыт — год окна; переживает сложение Fold.
    var monthsYear by rememberSaveable { mutableStateOf<Int?>(null) }

    // Что загружено — по виду. Сетка: три недели вокруг выбранного дня — соседние дни при листании уже на месте.
    // «Месяц»: страница и по месяцу с каждой стороны — при свайпе соседний месяц уже с числами и точками.
    // «Список»: его дни. Пока грузится новое окно, видно старое — дни не мигают пустыми.
    val range = when {
        view.grid -> DateFormat.weekStart(day).let { DayRange(it.minus(7, DateTimeUnit.DAY), it.plus(14, DateTimeUnit.DAY)) }
        view == CalendarView.Month -> months.settledPage.let { page ->
            DayRange(
                MonthRules.span(MonthRules.firstOf((page - 1).coerceAtLeast(0))).from,
                MonthRules.span(MonthRules.firstOf((page + 1).coerceAtMost(MonthRules.PAGE_COUNT - 1))).to,
            )
        }
        else -> DayRange(dateOfPage(agenda.from), dateOfPage(agenda.to))
    }
    var loaded by remember { mutableStateOf(emptyMap<LocalDate, List<CalendarTraining>>()) }
    var loadedZones by remember { mutableStateOf(emptyMap<LocalDate, List<CalendarZone>>()) }
    var loadedRange by remember { mutableStateOf<DayRange?>(null) }
    LaunchedEffect(calendar, range) {
        calendar.trainings(range.from, range.to).collect { list ->
            loaded = list.groupBy { it.start.date }
            loadedRange = range
        }
    }
    LaunchedEffect(calendar, range) {
        calendar.zones(range.from, range.to).collect { list ->
            loadedZones = list.groupBy { it.date }
        }
    }
    val itemsOf: (LocalDate) -> List<CalendarTraining> = { date ->
        loaded[date].orEmpty().filter { inPlace(place, it.placeId) && (showCancelled || !it.cancelled) }
    }

    // Перенос (ТЗ 5.3, 4.4, 4.5): у тренировки серии — «Только эту / Эту и следующие», под запретом того же места —
    // окно «Поставить всё равно?», потом сообщение с «Отменить».
    fun moveStored(id: String, start: LocalDateTime, confirmed: Boolean, answer: EditScope? = null) {
        scope.launch {
            when (val result = calendar.move(id, start, confirmed, answer)) {
                is MoveResult.Moved -> messages.showUndo(CalendarFormat.moved(start)) { scope.launch { calendar.undoMove(result.undo) } }
                is MoveResult.AskScope -> askKey = encodeAsk(id, start, result.date, result.question)
                is MoveResult.Confirm -> {
                    pendingKey = encodePending(id, start, answer, result.conflicts)
                }
                is MoveResult.Refused -> {
                    if (result.problem == MoveProblem.MARKED_IN_FUTURE) messages.show(MARKED_STAYS)
                }
            }
        }
    }
    /**
     * Дело, напоминание или запрет перетащили (шаг 5.25): [blockId] из дня [from] на [start], длительность [minutes].
     * У повторяющегося в тот же день — сначала вопрос «Только этот день / Этот и следующие» ([onlyThis] `null`);
     * на другой день — только этот день. Сообщение с «Отменить», как у тренировки.
     */
    fun moveZone(blockId: String, from: LocalDate, start: LocalDateTime, minutes: Int, onlyThis: Boolean?) {
        scope.launch {
            val stored = calendar.restrictions.stored(blockId) ?: return@launch
            val draft = RestrictionFormRules.movedTo(stored, from, start, minutes)
            val repeating = stored.weekly || stored.monthly
            val answer = if (repeating && start.date != from) true else onlyThis
            if (repeating && answer == null) {
                askKey = encodeAsk(ZONE_ASK + listOf(blockId, minutes, draft.kind.name).joinToString(ZONE_ASK), start, from, ZoneFormat.scopeQuestion(draft.kind))
                return@launch
            }
            val result = if (repeating) calendar.restrictions.saveScoped(blockId, draft, from, answer == true) else calendar.restrictions.save(blockId, draft)
            if (result is RestrictionSaveResult.Saved) {
                messages.showUndo(CalendarFormat.moved(start)) { scope.launch { calendar.restrictions.undo(result.undo) } }
            } else {
                messages.show(ZoneFormat.MOVE_FAILED)
            }
        }
    }
    val zonesOf: (LocalDate) -> List<CalendarZone> = { date ->
        loadedZones[date].orEmpty().filter { it.shownIn(place?.id) }.joinRestrictionLabels()
    }

    // Часы сетки — по дням, на которых листание остановилось: во время свайпа подписи часов не прыгают.
    // Дежурство — тоже тренировка и расширяет сетку; запрет — нет: «весь день» не должен открывать ночь.
    val settledDays = (0 until view.columns).map { dateOfPage(pager.settledPage + it) }
    val duties = settledDays.flatMap { date -> zonesOf(date).filter { it.kind == ZoneKind.DUTY }.map { DaySpan(it.id, it.start, it.end) } }
    val hours = CalendarGrid.hours(work.start, work.end, settledDays.flatMap { date -> itemsOf(date).map { it.span() } } + duties)
    val shownDays = (0 until view.columns).map { dateOfPage(pager.currentPage + it) }

    // Напоминания без отметки (шаг 5.49б): коралловая точка у их дней в неделе, над колонками и в «Месяце».
    val overdueDays by remember(calendar, now) { calendar.restrictions.overdue(now).map(PersonalRules::overdueDays) }
        .collectAsState(initial = emptySet())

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
      CompositionLocalProvider(LocalOverdueDays provides overdueDays) {
        Row(Modifier.fillMaxSize()) {
        if (search) {
            CalendarSearchPane(
                search = calendar.search,
                prefs = prefs,
                state = searchState,
                list = searchList,
                today = today,
                showCancelled = showCancelled,
                onBack = { onSearch(false) },
                onOpen = ::openHit,
                modifier = if (wide) Modifier.width(SEARCH_PANE_WIDTH).fillMaxHeight() else Modifier.fillMaxSize(),
            )
        }
        if (!search || wide) Box(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize()) {
                CalendarHeader(
                    month = if (view == CalendarView.Month) MonthRules.firstOf(months.currentPage) else day,
                    day = day,
                    today = today,
                    view = view,
                    views = CalendarViews.options(wide),
                    showCancelled = showCancelled,
                    places = places,
                    place = place,
                    wide = wide,
                    onToday = {
                        if (view.grid) grid.showNow(now.time)
                        go(today, animate = true)
                    },
                    onView = ::select,
                    onShowCancelled = { show ->
                        showCancelled = show
                        prefs.putBoolean(DevicePrefs.CALENDAR_SHOW_CANCELLED, show)
                    },
                    onPlace = { placeId = it?.id },
                    onPick = { date -> go(date, animate = false) },
                    onSlots = onSlots,
                    onSearch = { onSearch(true) },
                    showMoney = if (salary != null) moneyShown else null,
                    onShowMoney = { show ->
                        if (show) onHideMoney(false)
                        showMoney = show
                        prefs.putBoolean(DevicePrefs.CALENDAR_SHOW_MONEY, show)
                    },
                )
                // Свайп по строке дней — неделя вперёд или назад, тот же день недели.
                val onWeek: (Int) -> Unit = { days ->
                    ui.launch { pager.animateScrollToPage((pager.currentPage + days).coerceIn(0, PAGE_COUNT - 1)) }
                }
                // Дорога открывает своё дело (шаг 5.10е).
                val onZone: (CalendarZone) -> Unit = { zone ->
                    val target = if (zone.kind == ZoneKind.TRAVEL) {
                        zonesOf(zone.date).firstOrNull { it.kind == ZoneKind.PERSONAL && it.id == zone.blockId } ?: zone
                    } else {
                        zone
                    }
                    zoneKey = zoneKeyOf(target)
                }
                if (view == CalendarView.Month) {
                    MonthView(
                        months = months,
                        selected = picked,
                        today = today,
                        wide = wide,
                        itemsOf = itemsOf,
                        zonesOf = zonesOf,
                        onSelect = { date ->
                            pickedPage = pageOf(date)
                            // День соседнего месяца — листаем на его месяц.
                            val page = MonthRules.page(date)
                            if (page != months.currentPage) ui.launch { months.animateScrollToPage(page) }
                        },
                        onDay = ::openDay,
                        onOpen = onOpen,
                        onZone = onZone,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        money = if (moneyOn) money else null,
                        onMonths = { monthsYear = MonthRules.firstOf(months.currentPage).year },
                    )
                } else if (view == CalendarView.Agenda) {
                    AgendaView(
                        state = agenda,
                        list = agendaList,
                        ready = loadedRange == range,
                        itemsOf = itemsOf,
                        zonesOf = zonesOf,
                        onTop = { date -> pickedPage = pageOf(date) },
                        onDay = ::openDay,
                        onOpen = onOpen,
                        onZone = onZone,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else if (view == CalendarView.Day) {
                    WeekStrip(day = day, today = today, onSelect = { date -> ui.launch { pager.animateScrollToPage(pageOf(date)) } }, onWeek = onWeek, moneyOf = dayMoney)
                } else {
                    // Нажатие на день над колонкой — этот день в виде «День».
                    DaysHeader(
                        pager = pager,
                        columns = view.columns,
                        today = today,
                        wide = wide,
                        onOpen = { date ->
                            select(CalendarView.Day)
                            ui.launch { pager.scrollToPage(pageOf(date)) }
                        },
                        onWeek = onWeek,
                    )
                }
                if (view.grid) DayGrid(
                    pager = pager,
                    grid = grid,
                    hours = hours,
                    now = now,
                    step = step,
                    columns = view.columns,
                    newDuration = newDuration,
                    itemsOf = itemsOf,
                    zonesOf = zonesOf,
                    menuId = menuId,
                    menu = { training ->
                        TrainingMenu(
                            training = training,
                            onDismiss = { menuId = null },
                            onNew = {
                                menuId = null
                                onCreate(training.start)
                            },
                            onCancel = {
                                menuId = null
                                onCard(TrainingCardKey.cancel(training.id))
                            },
                            onCopy = {
                                menuId = null
                                scope.launch { if (calendar.copy(training.id)) messages.show(COPIED) }
                            },
                        )
                    },
                    onOpen = onOpen,
                    onMore = { hidden -> moreIds = hidden.joinToString(ID_SEPARATOR) { it.id } },
                    onZone = onZone,
                    onCreate = onCreate,
                    onMenu = { training -> menuId = training.id },
                    onMove = { training, start -> moveStored(training.id, start, confirmed = false) },
                    onZoomEnd = { prefs.putFloat(DevicePrefs.CALENDAR_HOUR, grid.hourDp) },
                    onZoneMove = { zone, start -> moveZone(zone.blockId, zone.date, start, zone.end - zone.start, onlyThis = null) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    offHours = offHours,
                    flash = flash,
                    flashAlpha = { flashAlpha.value },
                )
            }

            val openYear = monthsYear
            if (openYear != null && moneyOn) {
                MonthsPanel(
                    year = openYear,
                    months = rememberYearMoney(salary, openYear, today, placeIds),
                    current = MonthRules.firstOf(months.currentPage).yearMonth,
                    onYear = { monthsYear = it },
                    onMonth = { month ->
                        monthsYear = null
                        go(if (month == today.yearMonth) today else month.firstDay, animate = false)
                    },
                    onDismiss = { monthsYear = null },
                )
            }

            val hidden = moreIds?.split(ID_SEPARATOR)?.let { ids -> shownDays.flatMap(itemsOf).filter { it.id in ids } }.orEmpty()
            if (hidden.isNotEmpty()) {
                MorePanel(
                    hidden = hidden,
                    onDismiss = { moreIds = null },
                    onOpen = {
                        moreIds = null
                        onOpen(it)
                    },
                )
            }

            val zone = zoneKey?.let { key -> zonesOf(zoneDateOf(key)).firstOrNull { zoneKeyOf(it) == key } }
            if (zone != null) {
                ZonePanel(
                    zone = zone,
                    // Пропустить день у запрета клуба (его не удалить): сегодняшний и будущий, прошлый ни на что не влияет.
                    // Свой запрет и дежурство пропускаются через «Удалить → Только этот день».
                    canSkip = zone.kind == ZoneKind.RESTRICTION && !zone.editable && zone.date >= today,
                    onDismiss = { zoneKey = null },
                    onEdit = {
                        zoneKey = null
                        onEditZone(zone)
                    },
                    onSkip = {
                        zoneKey = null
                        scope.launch { calendar.skipRestrictionDay(zone.id, zone.date) }
                        messages.showUndo(ZoneFormat.skipped(zone.date)) { scope.launch { calendar.unskipRestrictionDay(zone.id, zone.date) } }
                    },
                    onDelete = {
                        zoneKey = null
                        if (zone.deletesAtOnce) deleteAtOnce(zone, calendar.restrictions, messages, scope) else zoneDeleteKey = zoneKeyOf(zone)
                    },
                    onMark = {
                        zoneKey = null
                        scope.launch {
                            calendar.restrictions.markDone(zone.id, zone.date, !zone.marked)?.let { (message, undo) ->
                                messages.showUndo(message) { scope.launch { calendar.restrictions.undo(undo) } }
                            }
                        }
                    },
                    onPostpone = { choice ->
                        zoneKey = null
                        val start = LocalDateTime(zone.date, LocalTime(zone.start / 60, zone.start % 60))
                        val to = PersonalRules.postponeTo(choice, start, now)
                        scope.launch {
                            calendar.restrictions.postpone(zone.id, zone.date, to)?.let { (message, undo) ->
                                messages.showUndo(message) { scope.launch { calendar.restrictions.undo(undo) } }
                            }
                        }
                    },
                )
            }
            val deleting = zoneDeleteKey?.let { key -> zonesOf(zoneDateOf(key)).firstOrNull { zoneKeyOf(it) == key } }
            if (deleting != null) {
                ZoneDelete(deleting, today, calendar, messages, scope, onDismiss = { zoneDeleteKey = null })
            }

            val ask = askKey?.let(::decodeAsk)
            if (ask != null) {
                // Дело, напоминание или запрет — своими словами (шаг 5.47): «Перенести напоминание?», «Только этот день».
                val zoneAsk = zoneAskOf(ask.id)
                ScopePanel(
                    title = zoneAsk?.let { ZoneFormat.moveTitle(it.kind) } ?: TrainingFormat.SCOPE_MOVE_TITLE,
                    question = ask.question,
                    date = ask.date,
                    back = ZoneFormat.CONFLICT_CANCEL,
                    only = if (zoneAsk != null) ZoneFormat.onlyThisDay(ask.date) else TrainingFormat.onlyThis(ask.date),
                    following = if (zoneAsk != null) ZoneFormat.THIS_AND_FOLLOWING else TrainingFormat.FOLLOWING,
                    onOnlyThis = {
                        askKey = null
                        if (zoneAsk != null) {
                            moveZone(zoneAsk.blockId, ask.date, ask.start, zoneAsk.minutes, onlyThis = true)
                        } else {
                            moveStored(ask.id, ask.start, confirmed = false, answer = EditScope.ONLY_THIS)
                        }
                    },
                    onFollowing = {
                        askKey = null
                        if (zoneAsk != null) {
                            moveZone(zoneAsk.blockId, ask.date, ask.start, zoneAsk.minutes, onlyThis = false)
                        } else {
                            moveStored(ask.id, ask.start, confirmed = false, answer = EditScope.FOLLOWING)
                        }
                    },
                    onDismiss = { askKey = null },
                )
            }

            val pending = pendingKey?.let(::decodePending)
            if (pending != null) {
                ConflictPanel(
                    conflicts = pending.conflicts,
                    onDismiss = { pendingKey = null },
                    onPlace = {
                        pendingKey = null
                        moveStored(pending.id, pending.start, confirmed = true, answer = pending.answer)
                    },
                )
            }
        }
        }
      }
    }
}

/** Ширина списка поиска на разложенном Fold: день — справа. */
private val SEARCH_PANE_WIDTH = 380.dp

/** Мигание блока после нажатия на строку поиска: пауза, вспышка и угасание, дважды. */
private const val FLASH_DELAY_MS = 250L
private const val FLASH_IN_MS = 180
private const val FLASH_OUT_MS = 420

/** Загруженные дни: с [from] по [to] не включая. */
private data class DayRange(val from: LocalDate, val to: LocalDate)

/** Перенос, который ждёт ответа «Поставить всё равно?»: тренировка, новое начало, ответ для серии и запреты под ним. */
private class PendingMove(val id: String, val start: LocalDateTime, val answer: EditScope?, val conflicts: List<String>)

private fun encodePending(id: String, start: LocalDateTime, answer: EditScope?, conflicts: List<String>): String =
    (listOf(id, start.toString(), answer?.name.orEmpty()) + conflicts).joinToString(ID_SEPARATOR)

private fun decodePending(text: String): PendingMove {
    val lines = text.split(ID_SEPARATOR)
    return PendingMove(lines[0], LocalDateTime.parse(lines[1]), lines[2].takeIf { it.isNotEmpty() }?.let(EditScope::valueOf), lines.drop(3))
}

/** Перенос тренировки серии, который ждёт ответа «Только эту / Эту и следующие». */
private class AskMove(val id: String, val start: LocalDateTime, val date: LocalDate, val question: String)

/** Вопрос о переносе дела или запрета, а не тренировки (шаг 5.25): «zone~id~минуты~вид». */
private const val ZONE_ASK = "zone~"

/** Перенос дела, напоминания или запрета, который ждёт ответа: вид записи — для слов окна (шаг 5.47). */
private class ZoneAsk(val blockId: String, val minutes: Int, val kind: BlockKind)

private fun zoneAskOf(id: String): ZoneAsk? {
    if (!id.startsWith(ZONE_ASK)) return null
    val parts = id.removePrefix(ZONE_ASK).split(ZONE_ASK)
    val kind = BlockKind.entries.firstOrNull { it.name == parts.getOrNull(2) } ?: BlockKind.RESTRICTION
    return ZoneAsk(parts[0], parts[1].toInt(), kind)
}

private fun encodeAsk(id: String, start: LocalDateTime, date: LocalDate, question: String): String =
    listOf(id, start.toString(), date.toString(), question).joinToString(ID_SEPARATOR)

private fun decodeAsk(text: String): AskMove {
    val lines = text.split(ID_SEPARATOR)
    return AskMove(lines[0], LocalDateTime.parse(lines[1]), LocalDate.parse(lines[2]), lines.drop(3).joinToString(ID_SEPARATOR))
}

/** Открытая зона: вид, id и день — переживает поворот и сложение, а у повторяющегося запрета id одинаков во все дни. */
private fun zoneKeyOf(zone: CalendarZone): String = "${zone.kind}/${zone.id}/${zone.date}"

/** День открытой зоны: в «Нескольких днях» она может быть в любой колонке. */
private fun zoneDateOf(key: String): LocalDate = LocalDate.parse(key.substringAfterLast('/'))

/** Где хранится вид: у сложенного и разложенного экрана — свой. */
private fun viewKey(wide: Boolean): String = if (wide) DevicePrefs.CALENDAR_VIEW_WIDE else DevicePrefs.CALENDAR_VIEW_FOLDED

/** Тренировка или зона в месте, выбранном фильтром: `null` — все места. */
private fun inPlace(place: CalendarPlace?, placeId: String): Boolean = place == null || placeId == place.id

/** Строка суммы под числом в строке недели (шаг 5.10г). */
private val WEEK_MONEY_ROW = 14.dp

/** Кружок числа в строке недели: от крупного шрифта не растёт, растут только подписи (шаг 5.51). */
private val WEEK_DAY_CIRCLE = 32.dp

/**
 * Строка недели пн–вс под шапкой (ТЗ 5.3): нажатие открывает день, сегодняшнее число — в оранжевом кружке.
 * Свайп по строке — неделя вперёд или назад ([onWeek]); новая неделя въезжает с той стороны, куда листают.
 */
@Composable
private fun WeekStrip(day: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit, onWeek: (Int) -> Unit, moneyOf: ((LocalDate) -> DayMoney?)? = null) {
    AnimatedContent(
        targetState = DateFormat.weekStart(day),
        modifier = Modifier.fillMaxWidth().clipToBounds().weekSwipe(onWeek).testTag(DAYS_ROW_TAG),
        transitionSpec = {
            val forward = targetState > initialState
            val slide = tween<IntOffset>(Motion.MEDIUM)
            (slideInHorizontally(slide) { if (forward) it else -it } togetherWith slideOutHorizontally(slide) { if (forward) -it else it })
        },
        label = "week",
    ) { monday ->
        WeekRow(monday, day, today, onSelect, moneyOf)
    }
}

@Composable
private fun WeekRow(monday: LocalDate, day: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit, moneyOf: ((LocalDate) -> DayMoney?)? = null) {
    val colors = PersonalkaTheme.colors
    // С деньгами строка выше на строку суммы (макет «День: суммы в строке недели»).
    // Шаг 5.11в: неделя — отдельной карточкой на surface, как на холсте нового оформления.
    // Шаг 5.12е (просьба Дмитрия): снизу зазор 8 dp — карточка недели не прилипает к сетке часов.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Dimens.space3, end = Dimens.space3, bottom = Dimens.space2)
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surface)
            .height(((if (moneyOf != null) Dimens.row + WEEK_MONEY_ROW else Dimens.row) - WEEK_DAY_CIRCLE).forFont() + WEEK_DAY_CIRCLE)
            .padding(horizontal = 2.dp),
    ) {
        repeat(7) { i ->
            val date = monday.plus(i, DateTimeUnit.DAY)
            val isSelected = date == day
            val isToday = date == today
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = Dimens.space1, horizontal = 2.dp)
                    // Шаг 5.13б: выбранный день — вдавленный.
                    .then(if (isSelected) Modifier.insetLevel(MaterialTheme.shapes.medium, colors) else Modifier.clip(MaterialTheme.shapes.medium))
                    .clickable(role = Role.Tab) { onSelect(date) }
                    .semantics(mergeDescendants = true) {
                        selected = isSelected
                        contentDescription = DateFormat.short(date) + CalendarMoneyFormat.cellDescription(moneyOf?.invoke(date))
                    }
                    .testTag(weekDayTag(date)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(DateFormat.weekdayShort(date.dayOfWeek), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .overdueDot(date)
                        .clip(CircleShape)
                        .then(if (isToday) Modifier.background(AuroraBrush) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = date.day.toString(),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = if (isToday) OnAurora else colors.text,
                    )
                }
                if (moneyOf != null) {
                    val m = moneyOf(date)
                    Text(
                        text = m?.let(CalendarMoneyFormat::cell).orEmpty(),
                        modifier = Modifier.height(WEEK_MONEY_ROW.forFont()).clearAndSetSemantics { },
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        autoSize = MaterialTheme.typography.labelSmall.fit(),
                        fontWeight = m?.weight() ?: FontWeight.Normal,
                        color = m?.let { colors.moneyText(it) } ?: colors.textMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Окно зоны (ТЗ 5.3, макет «Нажатие на запрет»): «ДБ 17:00–18:00 — групповая тренировка», как повторяется,
 * «Изменить» (дежурство и свой запрет — форма, шаг 1.13а) и «Удалить» (шаг 5.3р, [ZoneDelete]). Запрет клуба меняет
 * только администратор (этап 2): у него «Изменить» и «Удалить» нет, есть «Пропустить этот день» (10.7).
 */
@Composable
private fun ZonePanel(
    zone: CalendarZone,
    canSkip: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onSkip: () -> Unit,
    onDelete: () -> Unit,
    onMark: () -> Unit = {},
    onPostpone: (PostponeChoice) -> Unit = {},
) {
    val colors = PersonalkaTheme.colors
    // «Перенести» у напоминания (шаг 5.49а): вместо кнопок окна — «Через час» и «Завтра в это время».
    var postponing by rememberSaveable(zone.id, zone.date) { mutableStateOf(false) }
    Panel(title = zone.title, onDismiss = onDismiss) {
        Text(text = zone.text, style = MaterialTheme.typography.bodyLarge.tabular(), color = colors.text)
        zone.repeat?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted) }
        if (zone.note.isNotEmpty()) {
            Text(
                text = zone.note,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text,
                modifier = Modifier.fillMaxWidth().testTag(ZONE_NOTE_TAG),
            )
        }
        if (zone.kind == ZoneKind.REMINDER) {
            // Шаг 5.49а: «Сделано», «Перенести», «Изменить»; «Удалить» — внизу формы (10.7: не больше трёх кнопок).
            if (zone.marked) {
                Text(
                    text = PersonalFormat.CHECK + PersonalFormat.DONE_LABEL,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                    modifier = Modifier.testTag(ZONE_MARKED_TAG),
                )
            }
            if (postponing) {
                PrimaryButton(PersonalFormat.POSTPONE_HOUR, { onPostpone(PostponeChoice.HOUR) }, Modifier.fillMaxWidth())
                SecondaryButton(PersonalFormat.POSTPONE_TOMORROW, { onPostpone(PostponeChoice.TOMORROW) }, Modifier.fillMaxWidth(), icon = PIcons.Schedule)
                SecondaryButton(EDIT_ZONE, onEdit, Modifier.fillMaxWidth())
            } else {
                if (zone.marked) {
                    SecondaryButton(PersonalFormat.MARK_UNDONE, onMark, Modifier.fillMaxWidth())
                } else {
                    PrimaryButton(PersonalFormat.MARK_DONE, onMark, Modifier.fillMaxWidth())
                }
                if (!zone.marked) SecondaryButton(PersonalFormat.POSTPONE, { postponing = true }, Modifier.fillMaxWidth(), icon = PIcons.Schedule)
                SecondaryButton(EDIT_ZONE, onEdit, Modifier.fillMaxWidth())
            }
            return@Panel
        }
        if (zone.editable) PrimaryButton(EDIT_ZONE, onEdit, Modifier.fillMaxWidth())
        if (canSkip) SecondaryButton(SKIP_DAY, onSkip, Modifier.fillMaxWidth(), icon = PIcons.EventBusy)
        if (zone.editable) SecondaryButton(DELETE_ZONE, onDelete, Modifier.fillMaxWidth(), icon = PIcons.Delete)
    }
}

/**
 * Меню по длительному нажатию на тренировку (ТЗ 5.3, макет «Удержание на тренировке»): «Новая тренировка на это
 * время», «Отменить», «Копировать». У отменённой «Отменить» нет — она уже отменена.
 */
@Composable
private fun TrainingMenu(
    training: CalendarTraining,
    onDismiss: () -> Unit,
    onNew: () -> Unit,
    onCancel: () -> Unit,
    onCopy: () -> Unit,
) {
    DropdownMenu(expanded = true, onDismissRequest = onDismiss, containerColor = PersonalkaTheme.colors.surface) {
        MenuAction(NEW_AT_THIS_TIME, PIcons.Add, onNew)
        if (!training.cancelled) MenuAction(CANCEL_TRAINING, PIcons.EventBusy, onCancel)
        MenuAction(COPY_TRAINING, PIcons.ContentCopy, onCopy)
    }
}

/** Список под меткой «+N»: скрытые наложения, нажатие — как на блок. */
@Composable
private fun MorePanel(hidden: List<CalendarTraining>, onDismiss: () -> Unit, onOpen: (CalendarTraining) -> Unit) {
    val colors = PersonalkaTheme.colors
    Panel(title = CalendarFormat.moreTitle(hidden.size), onDismiss = onDismiss) {
        hidden.forEach { training ->
            val decoration = if (training.cancelled) TextDecoration.LineThrough else null
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.touch)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button) { onOpen(training) }
                    .padding(vertical = Dimens.space1),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = training.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.text,
                    textDecoration = decoration,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = CalendarFormat.timePlace(training.start, TrainingTime.end(training.start, training.durationMin), training.placeShort),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.textMuted,
                    textDecoration = decoration,
                )
            }
        }
    }
}
