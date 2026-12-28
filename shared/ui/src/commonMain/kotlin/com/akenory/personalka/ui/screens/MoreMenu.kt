package com.akenory.personalka.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.about.AppTheme
import com.akenory.personalka.domain.format.AboutFormat
import com.akenory.personalka.domain.format.CompetitionFormat
import com.akenory.personalka.domain.format.HelperFormat
import com.akenory.personalka.domain.format.MoreFormat
import com.akenory.personalka.domain.format.ReportFormat
import com.akenory.personalka.domain.format.TourFormat
import com.akenory.personalka.domain.money.Versions
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.settings.SettingsPage
import com.akenory.personalka.domain.settings.SettingsSearch
import com.akenory.personalka.ui.clients.SearchField
import com.akenory.personalka.ui.competitions.CompetitionRoute
import com.akenory.personalka.ui.components.FeelState
import com.akenory.personalka.ui.components.pressScale
import com.akenory.personalka.ui.groups.GroupRoute
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.reports.ReportsRoute
import com.akenory.personalka.ui.settings.CABINETS_ROW_TAG
import com.akenory.personalka.ui.settings.CALENDAR_ROW_TAG
import com.akenory.personalka.ui.settings.CANCELS_ROW_TAG
import com.akenory.personalka.ui.settings.COLLEAGUES_ROW_TAG
import com.akenory.personalka.ui.settings.DATA_ROW_TAG
import com.akenory.personalka.ui.settings.DIARY_ROW_TAG
import com.akenory.personalka.ui.settings.HELPER_ROW_TAG
import com.akenory.personalka.ui.settings.LOOK_ROW_TAG
import com.akenory.personalka.ui.settings.PLACES_ROW_TAG
import com.akenory.personalka.ui.settings.PROFILE_ROW_TAG
import com.akenory.personalka.ui.settings.RATES_ROW_TAG
import com.akenory.personalka.ui.settings.REMINDERS_ROW_TAG
import com.akenory.personalka.ui.settings.SERVER_ROW_TAG
import com.akenory.personalka.ui.settings.SettingsRoute
import com.akenory.personalka.ui.shell.LocalWide
import com.akenory.personalka.ui.shell.Section
import com.akenory.personalka.ui.shell.ShellState
import com.akenory.personalka.ui.shell.TopBar
import com.akenory.personalka.ui.slots.SlotsRoute
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.PlaceColor
import com.akenory.personalka.ui.theme.insetLevel
import com.akenory.personalka.ui.theme.raised
import kotlinx.datetime.LocalDate
import kotlinx.datetime.yearMonth

/** Группы пунктов «Ещё» (шаг 3.15а, 5.51): работа — плитками, настройки, данные, помощь. */
enum class MoreGroup(val title: String) {
    WORK(MoreFormat.WORK),
    SETUP(MoreFormat.SETUP),
    DATA(MoreFormat.DATA),
    HELP(TourFormat.HELP),
}

/**
 * Пункты «Ещё» (ТЗ 5.1, 5.16) по порядку на экране. Экран в стопке раздела называется [route], под названием —
 * [note]: что внутри; у настроек вместо неё — что задано сейчас ([moreValues], шаг 5.51). [page] — экран для поиска.
 * [tag] у бывших строк «Настроек» прежний.
 */
enum class MoreItem(
    val route: String,
    val title: String,
    val note: String,
    val icon: ImageVector,
    val group: MoreGroup,
    val page: SettingsPage,
    val tag: String = "more-$route",
) {
    // У «Групп» с шага 1.8 свой экран (ui/groups).
    GROUPS(GroupRoute.LIST, MoreFormat.GROUPS, MoreFormat.GROUPS_NOTE, PIcons.Groups, MoreGroup.WORK, SettingsPage.GROUPS),
    // «Соревнования» (5.21, шаг 5.39) — свой экран (ui/competitions): кто едет, что собрать, заявка и итоги.
    COMPETITIONS(CompetitionRoute.LIST, CompetitionFormat.TITLE, CompetitionFormat.MORE_NOTE, PIcons.Trophy, MoreGroup.WORK, SettingsPage.COMPETITIONS),
    // «Свободные слоты» (4.13, 5.13, шаг 4.3) — свой экран (ui/slots).
    SLOTS(SlotsRoute.ROOT, MoreFormat.SLOTS, MoreFormat.SLOTS_NOTE, PIcons.EventAvailable, MoreGroup.WORK, SettingsPage.SLOTS),
    // «Сверки» (5.14, шаг 3.9в) — свой экран (ui/reconcile): месяц зарплаты, дежурства, с шага 4.2 — отчёт 1С.
    RECONCILE("reconcile", MoreFormat.RECONCILE, MoreFormat.RECONCILE_NOTE, PIcons.FactCheck, MoreGroup.WORK, SettingsPage.RECONCILE),
    // «Отчёты» (5.15, шаг 5.3и) — свой экран (ui/reports): сколько тренировок проведено, отменено и списано.
    REPORTS(ReportsRoute.ROOT, ReportFormat.TITLE, ReportFormat.MORE_NOTE, PIcons.BarChart, MoreGroup.WORK, SettingsPage.REPORTS),
    VACATION(SettingsRoute.VACATION, MoreFormat.VACATION, MoreFormat.VACATION_NOTE, PIcons.EventBusy, MoreGroup.WORK, SettingsPage.VACATION),
    RATES(SettingsRoute.RATES, MoreFormat.RATES, MoreFormat.RATES_NOTE, PIcons.CurrencyRuble, MoreGroup.SETUP, SettingsPage.RATES, RATES_ROW_TAG),
    PLACES(SettingsRoute.PLACES, MoreFormat.PLACES, MoreFormat.PLACES_NOTE, PIcons.LocationOn, MoreGroup.SETUP, SettingsPage.PLACES, PLACES_ROW_TAG),
    CALENDAR(SettingsRoute.CALENDAR, MoreFormat.CALENDAR, MoreFormat.CALENDAR_NOTE, PIcons.CalendarMonth, MoreGroup.SETUP, SettingsPage.CALENDAR, CALENDAR_ROW_TAG),
    CANCELS(SettingsRoute.CANCELS, MoreFormat.CANCELS, MoreFormat.CANCELS_NOTE, PIcons.Block, MoreGroup.SETUP, SettingsPage.CANCELS, CANCELS_ROW_TAG),
    DIARY(SettingsRoute.DIARY, MoreFormat.DIARY, MoreFormat.DIARY_NOTE, PIcons.EditNote, MoreGroup.SETUP, SettingsPage.DIARY, DIARY_ROW_TAG),
    REMINDERS(SettingsRoute.REMINDERS, MoreFormat.REMINDERS, MoreFormat.REMINDERS_NOTE, PIcons.Notifications, MoreGroup.SETUP, SettingsPage.REMINDERS, REMINDERS_ROW_TAG),
    // Только с совместным ведением групп (5.16, шаг 3.7г).
    COLLEAGUES(SettingsRoute.COLLEAGUES, MoreFormat.COLLEAGUES, MoreFormat.COLLEAGUES_NOTE, PIcons.Handshake, MoreGroup.SETUP, SettingsPage.COLLEAGUES, COLLEAGUES_ROW_TAG),
    // Только когда сервер подключён и «Кабинеты» открыты у аккаунта (шаг 2.13).
    CABINETS(SettingsRoute.CABINETS, MoreFormat.CABINETS, MoreFormat.CABINETS_NOTE, PIcons.Link, MoreGroup.SETUP, SettingsPage.CABINETS, CABINETS_ROW_TAG),
    PROFILE(SettingsRoute.PROFILE, MoreFormat.PROFILE, MoreFormat.PROFILE_NOTE, PIcons.Person, MoreGroup.SETUP, SettingsPage.PROFILE, PROFILE_ROW_TAG),
    LOOK(SettingsRoute.LOOK, MoreFormat.LOOK, MoreFormat.LOOK_NOTE, PIcons.Palette, MoreGroup.SETUP, SettingsPage.LOOK, LOOK_ROW_TAG),
    ACCOUNT(SettingsRoute.SERVER, MoreFormat.ACCOUNT, MoreFormat.ACCOUNT_NOTE, PIcons.Cloud, MoreGroup.DATA, SettingsPage.ACCOUNT, SERVER_ROW_TAG),
    // Только у кого подключение открыто: его адрес приходит с сервера вместе с аккаунтом.
    HELPER(SettingsRoute.HELPER, HelperFormat.TITLE, HelperFormat.NOTE, PIcons.Chat, MoreGroup.DATA, SettingsPage.HELPER, HELPER_ROW_TAG),
    // «Выгрузки» — строкой внутри (шаг 5.51).
    BACKUP(SettingsRoute.DATA, MoreFormat.BACKUP, MoreFormat.BACKUP_NOTE, PIcons.Save, MoreGroup.DATA, SettingsPage.BACKUP, DATA_ROW_TAG),
    // Знакомство с приложением (5.18, шаг 5.3б): своего экрана нет — пункт запускает знакомство заново.
    TOUR("tour", TourFormat.MORE_ITEM, TourFormat.MORE_NOTE, PIcons.Info, MoreGroup.HELP, SettingsPage.TOUR),
    // «О приложении» (5.16, шаг 5.33): версия, обновление, журнал ошибок.
    ABOUT("about", AboutFormat.TITLE, AboutFormat.NOTE, PIcons.Settings, MoreGroup.HELP, SettingsPage.ABOUT),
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
        MoreItem.CANCELS -> PlaceColor.AMBER
        MoreItem.DIARY, MoreItem.LOOK -> PlaceColor.PINK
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
internal fun MoreScreen(
    shell: ShellState,
    items: List<MoreItem>,
    values: Map<MoreItem, String>,
    onTour: () -> Unit,
    detail: @Composable (route: String, onBack: (() -> Unit)?) -> Unit,
) {
    val wide = LocalWide.current
    val listScroll = rememberScrollState()
    val stack = shell.stack(Section.MORE)
    val root = MoreItem.entries.firstOrNull { it.route == stack.firstOrNull() }
    val top = stack.lastOrNull()
    val back: () -> Unit = { shell.back() }
    // Запрос поиска — над веткой «широкий / узкий»: после «Назад» из найденной настройки список прежний.
    var query by rememberSaveable { mutableStateOf("") }

    Row(Modifier.fillMaxSize()) {
        if (wide || top == null) {
            MoreList(
                items = items,
                values = values,
                query = query,
                onQuery = { query = it },
                onFound = { page ->
                    val route = pageRoute(page)
                    when {
                        page == SettingsPage.TOUR -> onTour()
                        route == null -> Unit
                        else -> route.forEachIndexed { i, r -> if (i == 0) shell.reset(r) else shell.open(r) }
                    }
                },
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

/** Стопка экранов найденной настройки: вложенная открывается поверх своего раздела, «Назад» ведёт в раздел. */
private fun pageRoute(page: SettingsPage): List<String>? = when (page) {
    SettingsPage.TIERS -> listOf(SettingsRoute.RATES, SettingsRoute.TIERS)
    SettingsPage.PAY_DAY -> listOf(SettingsRoute.RATES, SettingsRoute.PAY_DAY)
    SettingsPage.SCHEME -> listOf(SettingsRoute.RATES, SettingsRoute.SCHEME)
    SettingsPage.FORECAST -> listOf(SettingsRoute.RATES, SettingsRoute.PAY_EXTRA, SettingsRoute.FORECAST)
    SettingsPage.PAY_EXTRA -> listOf(SettingsRoute.RATES, SettingsRoute.PAY_EXTRA)
    SettingsPage.EXPORTS -> listOf(SettingsRoute.DATA, SettingsRoute.EXPORTS)
    else -> MoreItem.entries.firstOrNull { it.page == page }?.let { listOf(it.route) }
}

/** Что можно найти: пункты меню и вложенные экраны открытых пунктов. */
private fun openPages(items: List<MoreItem>): Set<SettingsPage> = buildSet {
    items.forEach { add(it.page) }
    if (MoreItem.RATES in items) addAll(listOf(SettingsPage.TIERS, SettingsPage.PAY_DAY, SettingsPage.SCHEME, SettingsPage.PAY_EXTRA, SettingsPage.FORECAST))
    if (MoreItem.BACKUP in items) add(SettingsPage.EXPORTS)
}

/** Что задано сейчас — вторая строка пунктов «Настройки» (шаг 5.51); чего ещё нет, у того остаётся пояснение. */
@Composable
internal fun moreValues(settings: SettingsRepository, calendar: CalendarRepository, today: LocalDate, theme: AppTheme, feel: FeelState): Map<MoreItem, String> {
    val rates by remember(settings) { settings.rates.rates }.collectAsState(initial = null)
    val schemes by remember(settings) { settings.salary.schemes }.collectAsState(initial = emptyList())
    val places by remember(settings) { settings.places }.collectAsState(initial = null)
    val types by remember(settings) { settings.types }.collectAsState(initial = emptyList())
    val hours by remember(calendar) { calendar.settings.prefs }.collectAsState(initial = null)
    val diary by remember(calendar) { calendar.reminders.prefs }.collectAsState(initial = null)
    val coach by remember(settings) { settings.coach }.collectAsState(initial = null)
    return buildMap {
        rates?.let { list ->
            val from = list.map { it.rate.validFrom }.filter { it <= today }.maxOrNull()
            put(MoreItem.RATES, MoreFormat.rates(from, Versions.activeIn(schemes, today.yearMonth) { it.scheme.validFrom }?.scheme?.salaryDay))
        }
        places?.let { list ->
            put(MoreItem.PLACES, MoreFormat.places(list.filter { !it.archived }.map { it.shortName }, types.count { !it.archived }))
        }
        hours?.let {
            put(MoreItem.CALENDAR, MoreFormat.calendar(it.workStart, it.workEnd, it.horizonWeeks))
            put(MoreItem.CANCELS, MoreFormat.cancels(it.cancelNoticeMinutes))
        }
        diary?.let {
            put(MoreItem.DIARY, MoreFormat.diary(it.diary))
            put(MoreItem.REMINDERS, MoreFormat.digest(it.digest, it.digestTime))
        }
        coach?.let { put(MoreItem.PROFILE, CoachName(it.lastName, it.firstName, it.middleName).full) }
        put(MoreItem.LOOK, MoreFormat.look(theme, feel.motion, feel.haptics))
    }
}

internal const val MORE_SEARCH_TAG = "more-search"
internal fun foundTag(title: String) = "found-$title"

@Composable
private fun MoreList(
    items: List<MoreItem>,
    values: Map<MoreItem, String>,
    query: String,
    onQuery: (String) -> Unit,
    onFound: (SettingsPage) -> Unit,
    selected: MoreItem?,
    scroll: ScrollState,
    onOpen: (MoreItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val found = remember(query, items) { SettingsSearch.find(query, openPages(items)) }
    Column(modifier) {
        TopBar(MoreFormat.TITLE)
        SearchField(query, onQuery, MoreFormat.SEARCH, Modifier.padding(horizontal = 16.dp).testTag(MORE_SEARCH_TAG))
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 16.dp)) {
            if (query.isNotBlank()) {
                if (found.isEmpty()) {
                    Text(MoreFormat.NOT_FOUND, Modifier.padding(top = 20.dp, start = 4.dp), style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.textMuted)
                } else {
                    Spacer(Modifier.height(16.dp))
                    MoreCard {
                        found.forEachIndexed { i, entry ->
                            if (i > 0) MoreDivider()
                            val item = items.firstOrNull { it.page == entry.page } ?: if (entry.page == SettingsPage.EXPORTS) MoreItem.BACKUP else MoreItem.RATES
                            MoreRow(item, entry.title, entry.path, false, foundTag(entry.title)) { onFound(entry.page) }
                        }
                    }
                }
            } else {
                items.groupBy { it.group }.forEach { (group, rows) ->
                    Text(
                        text = group.title,
                        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = PersonalkaTheme.colors.textMuted,
                    )
                    if (group == MoreGroup.WORK) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.chunked(TILES).forEach { line ->
                                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    line.forEach { MoreTile(it, it == selected, Modifier.weight(1f).fillMaxHeight()) { onOpen(it) } }
                                    repeat(TILES - line.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    } else {
                        MoreCard {
                            rows.forEachIndexed { i, item ->
                                if (i > 0) MoreDivider()
                                MoreRow(item, item.title, values[item] ?: item.note, item == selected, moreRowTag(item)) { onOpen(item) }
                            }
                        }
                    }
                }
            }
            // Снизу — отступ над плавающей панелью.
            Spacer(Modifier.height(16.dp))
        }
    }
}

private const val TILES = 3

/** Группа пунктов — одной карточкой на уровне «сверху» (шаг 5.14). */
@Composable
private fun MoreCard(content: @Composable () -> Unit) {
    val colors = PersonalkaTheme.colors
    Column(Modifier.fillMaxWidth().raised(MaterialTheme.shapes.large, colors, elevation = 4).background(colors.surface)) { content() }
}

@Composable
private fun MoreDivider() = HorizontalDivider(Modifier.padding(start = 66.dp), thickness = 1.dp, color = PersonalkaTheme.colors.divider)

/** Раздел «Работы»: значок в цветном квадратике и название в одну-две строки. */
@Composable
private fun MoreTile(item: MoreItem, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = PersonalkaTheme.colors
    val shape = MaterialTheme.shapes.large
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(press)
            .then(if (isSelected) Modifier.insetLevel(shape, colors) else Modifier.raised(shape, colors, elevation = 4).background(colors.surface))
            .clickable(press, LocalIndication.current, role = Role.Button, onClick = onClick)
            .semantics { selected = isSelected; contentDescription = item.title + ". " + item.note }
            .testTag(moreRowTag(item))
            .heightIn(min = 84.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MoreIcon(item)
        Text(item.title, style = MaterialTheme.typography.labelMedium, color = colors.text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Пункт: значок, название и под ним [value] — что задано сейчас. */
@Composable
private fun MoreRow(item: MoreItem, title: String, value: String, isSelected: Boolean, tag: String, onClick: () -> Unit) {
    val colors = PersonalkaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            // Шаг 5.16: выбранная строка — вдавленная, а не плоская серая.
            .then(if (isSelected) Modifier.insetLevel(MaterialTheme.shapes.medium, colors) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = isSelected; contentDescription = "$title. $value" }
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MoreIcon(item)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = colors.text)
            Text(value, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(PIcons.ChevronRight, contentDescription = null, tint = colors.textMuted)
    }
}

@Composable
private fun MoreIcon(item: MoreItem) {
    val colors = PersonalkaTheme.colors
    val tint = item.place?.tone(colors.isDark)
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(36.dp).then(if (tint != null) Modifier.raised(shape, colors, elevation = 2).background(tint.block(2)) else Modifier.insetLevel(shape, colors)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(item.icon, contentDescription = null, tint = tint?.text ?: colors.text, modifier = Modifier.size(20.dp))
    }
}
