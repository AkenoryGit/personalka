package com.akenory.personalka.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.calendar.CalendarSearchRepository
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.domain.calendar.CalendarSearch
import com.akenory.personalka.domain.calendar.SearchDay
import com.akenory.personalka.domain.calendar.SearchFilter
import com.akenory.personalka.domain.calendar.SearchHit
import com.akenory.personalka.domain.calendar.SearchKind
import com.akenory.personalka.domain.calendar.SearchResult
import com.akenory.personalka.domain.calendar.SearchText
import com.akenory.personalka.domain.format.CalendarSearchFormat
import com.akenory.personalka.ui.clients.SearchField
import com.akenory.personalka.ui.components.ChoiceChip
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.PlaceColor
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.theme.raised
import com.akenory.personalka.ui.theme.tabular
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.LocalDate

/** Лупа в шапке календаря, экран поиска, его список и кнопка «Прошло · N». */
const val CALENDAR_SEARCH_TAG = "calendar-search"
const val SEARCH_LIST_TAG = "calendar-search-list"
const val SEARCH_PAST_TAG = "calendar-search-past"
const val SEARCH_HINT_TAG = "calendar-search-hint"
const val SEARCH_AHEAD_TAG = "calendar-search-ahead"

/** Строка поиска: вид, id и день — повторяющееся дело в каждый свой день отдельно. */
fun searchRowTag(hit: SearchHit) = "search-row-${hit.key}"

fun searchChipTag(filter: SearchFilter) = "search-chip-${filter.code}"

/** Квадратик строки, отступы и кнопка «Прошло». */
private val TILE = 36.dp
private val TILE_ICON = 20.dp
private val REPEAT_ICON = 14.dp
private val CARD_SHAPE = RoundedCornerShape(16.dp)
private val TILE_SHAPE = RoundedCornerShape(10.dp)

/** Сколько строк до конца «впереди», когда пора подгрузить ещё. */
private const val LOAD_AHEAD_ROWS = 4

/** Дальше этого вперёд список не подгружается: три года. */
private const val MAX_AHEAD_DAYS = 3 * 366

/**
 * Состояние экрана поиска (ТЗ 5.3, шаг 5.48б): слово, сколько дней вперёд загружено, раскрыто ли «Прошло». Хранится
 * в календаре выше ветки сложенного и разложенного Fold: сложение его не сбрасывает.
 */
@Stable
internal class SearchState(query: String = "", aheadDays: Int = CalendarSearch.AHEAD_DAYS, pastOpen: Boolean = false) {
    var query by mutableStateOf(query)
    var aheadDays by mutableIntStateOf(aheadDays)
    var pastOpen by mutableStateOf(pastOpen)

    fun type(text: String) {
        query = text
        aheadDays = CalendarSearch.AHEAD_DAYS
        pastOpen = false
    }

    companion object {
        val Saver: Saver<SearchState, Any> = Saver(
            save = { arrayListOf<Any>(it.query, it.aheadDays, it.pastOpen) },
            restore = { saved ->
                val list = saved as List<*>
                SearchState(list[0] as String, list[1] as Int, list[2] as Boolean)
            },
        )
    }
}

/**
 * Экран поиска по календарю и «Мои дела» (ТЗ 5.3, макет `docs/mockups/search/`): «Назад», вдавленное поле, чипы
 * «Всё / Тренировки / Дела и напоминания» (выбранный запоминается на телефоне), список по дням — впереди, ниже
 * свёрнутое «Прошло · N». Личное выключено — чипов нет, ищутся только тренировки (10.7). Отменённые тренировки —
 * только при «Показывать отменённые», приглушённые и зачёркнутые.
 *
 * @param onOpen нажатие на строку: календарь на её дне.
 */
@Composable
internal fun CalendarSearchPane(
    search: CalendarSearchRepository,
    prefs: DevicePrefs,
    state: SearchState,
    list: LazyListState,
    today: LocalDate,
    showCancelled: Boolean,
    onBack: () -> Unit,
    onOpen: (SearchHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalkaTheme.colors
    val tasksEnabled by remember(search) { search.tasksEnabled }.collectAsState(initial = false)
    var chosen by remember { mutableStateOf(SearchFilter.parse(prefs.string(DevicePrefs.CALENDAR_SEARCH_FILTER))) }
    val filter = if (tasksEnabled) chosen else SearchFilter.TRAININGS
    val words = SearchText.words(state.query)
    val asksWord = words.isEmpty() && filter != SearchFilter.TASKS

    // Пока грузится новое, видно прежнее — список не мигает пустым.
    var result by remember { mutableStateOf<SearchResult?>(null) }
    LaunchedEffect(search, state.query, filter, today, state.aheadDays) {
        search.search(state.query, filter, today, state.aheadDays).collect { result = it }
    }
    val shown = result?.let { r -> if (showCancelled) r else r.withoutCancelled() }

    Column(modifier.testTag(CALENDAR_SEARCH_TAG)) {
        Row(
            Modifier.fillMaxWidth().padding(start = Dimens.space1, end = Dimens.space3, top = Dimens.space2, bottom = Dimens.space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space1),
        ) {
            IconButton(onClick = onBack) {
                Icon(PIcons.ArrowBack, contentDescription = CalendarSearchFormat.BACK, tint = colors.text)
            }
            SearchField(state.query, state::type, CalendarSearchFormat.PLACEHOLDER, Modifier.weight(1f))
        }
        if (tasksEnabled) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Dimens.space4),
                horizontalArrangement = Arrangement.spacedBy(Dimens.space2),
            ) {
                SearchFilter.entries.forEach { option ->
                    ChoiceChip(
                        text = CalendarSearchFormat.filter(option),
                        selected = option == chosen,
                        onClick = {
                            chosen = option
                            state.aheadDays = CalendarSearch.AHEAD_DAYS
                            prefs.putString(DevicePrefs.CALENDAR_SEARCH_FILTER, option.code)
                        },
                        modifier = Modifier.testTag(searchChipTag(option)),
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                asksWord -> Notice(if (tasksEnabled) CalendarSearchFormat.HINT_ALL else CalendarSearchFormat.HINT_TRAININGS)
                shown == null -> Unit
                shown.isEmpty -> Notice(if (words.isEmpty()) CalendarSearchFormat.NO_TASKS else CalendarSearchFormat.NOTHING)
                else -> Results(shown, words, state, list, onOpen)
            }
        }
    }
}

@Composable
private fun Notice(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.space6, vertical = Dimens.space6).testTag(SEARCH_HINT_TAG),
        style = MaterialTheme.typography.bodyLarge,
        color = PersonalkaTheme.colors.textMuted,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Results(
    result: SearchResult,
    words: List<String>,
    state: SearchState,
    list: LazyListState,
    onOpen: (SearchHit) -> Unit,
) {
    // Индекс последнего дня «впереди» в списке: подгрузка — когда до него осталось несколько строк.
    val pastItems = if (result.complete || result.past.isEmpty()) 0 else 1 + if (state.pastOpen) result.past.size else 0
    val aheadItems = pastItems + result.ahead.size + (if (result.ahead.isEmpty()) 1 else 0)
    val complete by rememberUpdatedState(result.complete)
    val lastAhead by rememberUpdatedState(aheadItems - 1)
    LaunchedEffect(list, state) {
        snapshotFlow {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            !complete && last >= lastAhead - LOAD_AHEAD_ROWS
        }.distinctUntilChanged().filter { it }.collect {
            if (state.aheadDays < MAX_AHEAD_DAYS) state.aheadDays += CalendarSearch.AHEAD_DAYS
        }
    }
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize().testTag(SEARCH_LIST_TAG),
        contentPadding = PaddingValues(start = Dimens.space3, end = Dimens.space3, bottom = Dimens.space6),
    ) {
        // «Прошло» — внизу, как в макете; если впереди повторяется без конца, до низа не дойти — тогда кнопка сверху.
        val pastOnTop = !result.complete
        fun past() {
            if (result.past.isEmpty()) return
            item(key = "past") { PastButton(result.pastCount, state.pastOpen) { state.pastOpen = !state.pastOpen } }
            if (state.pastOpen) {
                result.past.forEach { day ->
                    item(key = "p-${day.date}") { DayBlock(day, words, onOpen, first = false, right = null) }
                }
            }
        }
        if (pastOnTop) past()
        if (result.ahead.isEmpty()) {
            item(key = "nothing-ahead") { Notice(CalendarSearchFormat.NOTHING_AHEAD) }
        }
        result.ahead.forEachIndexed { index, day ->
            item(key = "a-${day.date}") {
                DayBlock(day, words, onOpen, first = index == 0, right = if (index == 0 && result.complete) CalendarSearchFormat.ahead(result.aheadCount) else null)
            }
        }
        if (!pastOnTop) past()
    }
}

/** Заголовок дня и карточка его строк. */
@Composable
private fun DayBlock(day: SearchDay, words: List<String>, onOpen: (SearchHit) -> Unit, first: Boolean, right: String?) {
    val colors = PersonalkaTheme.colors
    Column {
        Row(
            Modifier.fillMaxWidth().padding(start = Dimens.space1, end = Dimens.space1, top = Dimens.space3, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = day.title,
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.bodySmall.let { if (first) it.copy(fontWeight = FontWeight.SemiBold) else it },
                color = if (first) colors.text else colors.textMuted,
            )
            if (right != null) {
                Text(right, Modifier.testTag(SEARCH_AHEAD_TAG), style = MaterialTheme.typography.bodySmall.tabular(), color = colors.textMuted)
            }
        }
        Column(Modifier.fillMaxWidth().raised(CARD_SHAPE, colors, elevation = 4).background(colors.surface)) {
            day.hits.forEachIndexed { i, hit ->
                if (i > 0) HorizontalDivider(color = colors.divider)
                HitRow(hit, words, onOpen)
            }
        }
    }
}

/**
 * Строка (макет): квадратик 36 dp — место тренировки или значок дела и напоминания их цветом; название и строка под ним
 * с подсветкой найденного; у дел и напоминаний справа время, у повторяющегося — значок повтора.
 */
@Composable
private fun HitRow(hit: SearchHit, words: List<String>, onOpen: (SearchHit) -> Unit) {
    val colors = PersonalkaTheme.colors
    val crossed = hit.cancelled
    val main = if (crossed) colors.textMuted else colors.text
    val decoration = if (crossed) TextDecoration.LineThrough else null
    val mark = SpanStyle(background = colors.primary.copy(alpha = 0.16f), fontWeight = FontWeight.SemiBold)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.touch)
            .clickable(role = Role.Button) { onOpen(hit) }
            .semantics(mergeDescendants = true) {}
            .testTag(searchRowTag(hit))
            .padding(horizontal = Dimens.space3, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space3),
    ) {
        Tile(hit)
        Column(Modifier.weight(1f)) {
            Text(
                text = highlighted(hit.title, words, mark),
                style = MaterialTheme.typography.labelLarge,
                color = main,
                textDecoration = decoration,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hit.repeating) {
                    Icon(PIcons.Repeat, contentDescription = CalendarSearchFormat.REPEATS, tint = colors.textMuted, modifier = Modifier.size(REPEAT_ICON))
                }
                Text(
                    text = highlighted(hit.line, words, mark),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.textMuted,
                    textDecoration = decoration,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hit.kind != SearchKind.TRAINING) {
            Text(CalendarSearch.time(hit), style = MaterialTheme.typography.labelLarge.tabular(), color = main)
        }
    }
}

@Composable
private fun Tile(hit: SearchHit) {
    val colors = PersonalkaTheme.colors
    when (hit.kind) {
        SearchKind.TRAINING -> {
            val tone = PlaceColor.of(hit.color).tone(colors.isDark)
            Box(
                Modifier.size(TILE).clip(TILE_SHAPE).background(if (hit.cancelled) colors.surfaceAlt else tone.block(1)),
                contentAlignment = Alignment.Center,
            ) {
                Text(hit.placeShort, style = MaterialTheme.typography.labelMedium, color = colors.text, maxLines = 1)
            }
        }
        SearchKind.TASK, SearchKind.REMINDER -> {
            val ink = taskInk(hit.kind, colors.isDark)
            Box(Modifier.size(TILE).clip(TILE_SHAPE).background(ink.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(
                    if (hit.kind == SearchKind.TASK) PIcons.EventAvailable else PIcons.Notifications,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(TILE_ICON),
                )
            }
        }
    }
}

/** Дело — фиолетовым, напоминание — янтарным: те же цвета, что значки под тренировкой в сетке (шаг 5.27). */
private fun taskInk(kind: SearchKind, dark: Boolean): Color = when (kind) {
    SearchKind.REMINDER -> if (dark) Color(0xFFFFC857) else Color(0xFFB26A00)
    else -> if (dark) Color(0xFFC9A7FF) else Color(0xFF6A3FB5)
}

@Composable
private fun PastButton(count: Int, open: Boolean, onClick: () -> Unit) {
    val colors = PersonalkaTheme.colors
    Row(
        Modifier
            .padding(top = Dimens.space4)
            .fillMaxWidth()
            .heightIn(min = Dimens.button)
            .clip(MaterialTheme.shapes.medium)
            .insetLevel(MaterialTheme.shapes.medium, colors)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = CalendarSearchFormat.past(count) }
            .testTag(SEARCH_PAST_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(CalendarSearchFormat.past(count), style = MaterialTheme.typography.labelLarge.tabular(), color = colors.text)
        Icon(if (open) PIcons.ArrowDropUp else PIcons.ArrowDropDown, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp))
    }
}

private fun highlighted(text: String, words: List<String>, mark: SpanStyle): AnnotatedString = buildAnnotatedString {
    append(text)
    SearchText.ranges(text, words).forEach { addStyle(mark, it.first, it.last + 1) }
}

/** Без отменённых тренировок: «Показывать отменённые» выключено. Пустые дни уходят. */
private fun SearchResult.withoutCancelled(): SearchResult {
    fun List<SearchDay>.clean() = mapNotNull { day -> day.hits.filter { !it.cancelled }.takeIf { it.isNotEmpty() }?.let { day.copy(hits = it) } }
    return copy(ahead = ahead.clean(), past = past.clean())
}
