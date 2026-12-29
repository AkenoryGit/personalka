package com.akenory.personalka.ui.calendar

import com.akenory.personalka.domain.format.PersonalFormat
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.akenory.personalka.ui.theme.PlaceGradient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.verticalScrollAxisRange
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akenory.personalka.data.calendar.CalendarTraining
import com.akenory.personalka.data.calendar.CalendarZone
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.calendar.BlockPlace
import com.akenory.personalka.domain.calendar.BlockRows
import com.akenory.personalka.domain.calendar.CalendarBadge
import com.akenory.personalka.domain.calendar.CalendarBadges
import com.akenory.personalka.domain.calendar.CalendarDrag
import com.akenory.personalka.domain.calendar.CalendarGrid
import com.akenory.personalka.domain.calendar.DayLayoutRules
import com.akenory.personalka.domain.calendar.DaySpan
import com.akenory.personalka.domain.calendar.DayZoneRules
import com.akenory.personalka.domain.calendar.GridHours
import com.akenory.personalka.domain.calendar.GridView
import com.akenory.personalka.domain.calendar.ZoneKind
import com.akenory.personalka.domain.calendar.ZonePlace
import com.akenory.personalka.domain.client.ReliabilityLevel
import com.akenory.personalka.domain.format.CalendarFormat
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.format.ReliabilityFormat
import com.akenory.personalka.domain.format.WhoKind
import com.akenory.personalka.domain.training.TrainingTime
import com.akenory.personalka.ui.components.reliabilityTone
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.Motion
import com.akenory.personalka.ui.theme.PersonalkaColors
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.PlaceColor
import com.akenory.personalka.ui.theme.WhoTone
import com.akenory.personalka.ui.theme.dutyFill
import com.akenory.personalka.ui.theme.tabular
import com.akenory.personalka.ui.theme.whoTone
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import com.akenory.personalka.domain.tour.TourRules
import com.akenory.personalka.domain.tour.TourStop
import com.akenory.personalka.ui.tour.LocalTour
import com.akenory.personalka.ui.tour.TourTarget
import com.akenory.personalka.ui.tour.tourTarget
import androidx.compose.ui.unit.IntOffset

const val CALENDAR_GRID_TAG = "calendar-grid"
const val CALENDAR_PAGER_TAG = "calendar-pager"

/** Колонка дня в сетке: блоки дня в ней рисуются на Canvas, поэтому тесты и TalkBack видят их через [CalendarBlocks]. */
fun calendarDayTag(date: LocalDate) = "calendar-day-$date"

/** Страница листания — день от 01.01.1970: так номер страницы не нужно сохранять отдельно от даты. */
internal fun dateOfPage(page: Int): LocalDate = EPOCH.plus(page, DateTimeUnit.DAY)

internal fun pageOf(date: LocalDate): Int = date.toEpochDays().toInt()

private val EPOCH = LocalDate(1970, 1, 1)

/** Листать можно до конца 2099 года. */
internal val PAGE_COUNT: Int = pageOf(LocalDate(2100, 1, 1))

/**
 * Блок, как его видит тест и TalkBack: имя, время, короткие тип и место, видимые значки и место в колонке дня,
 * dp от её левого и верхнего края. Что из этого поместится на экране, решается при рисовании (шаг 3.9д).
 *
 * @param time «12:00–13:00»; [start] — только начало, «12:00», для низких и узких блоков.
 * @param type «ПТ», «СПТ», «Груд»; [place] — «ББ», «ДБ»: плашки на блоке; пустые не рисуются.
 * @param who кто ведёт группу — «Вдвоём · Лена», [whoShort] — «Вдвоём» для узкого блока, [whoKind] — цвет плашки;
 *   пусто — не группа или совместное ведение выключено (шаги 3.9л, 3.9п).
 */
@Immutable
data class BlockInfo(
    val id: String,
    val name: String,
    val time: String,
    val start: String,
    val type: String,
    val place: String,
    val rows: BlockRows,
    override val x: Float,
    override val y: Float,
    override val width: Float,
    override val height: Float,
    val cancelled: Boolean,
    val badges: List<CalendarBadge> = emptyList(),
    val who: String = "",
    val whoShort: String = who,
    val whoKind: WhoKind? = null,
    /** Надёжность клиента запланированной ПТ или сплита (шаг 3.14а): «84 %» и её уровень; пусто — не видна. */
    val reliability: String = "",
    val reliabilityLevel: ReliabilityLevel? = null,
    /** Что лежит под тренировкой (шаг 5.27): дела, запреты, дорога и напоминания в её время — значок и подпись. */
    val under: List<Pair<ZoneKind, String>> = emptyList(),
) : GridCard {
    /** Блок словами — для TalkBack и тестов: имя, кто ведёт, время, «тип · место», надёжность, что под ней. */
    val lines: List<String>
        get() = listOfNotNull(
            name,
            who.ifEmpty { null },
            time,
            listOf(type, place).filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { null },
            reliability.ifEmpty { null }?.let { ReliabilityFormat.TITLE + " " + it },
            under.joinToString(" · ") { it.second }.ifEmpty { null }?.let { "под ней: $it" },
        )
}

/** Метка «+N», как её видит тест: подпись и скрытые тренировки. */
@Immutable
data class MoreInfo(val label: String, val ids: List<String>, override val x: Float, override val y: Float, override val width: Float, override val height: Float) : GridCard

sealed interface GridCard {
    val x: Float
    val y: Float
    val width: Float
    val height: Float
}

/**
 * Зона, как её видит тест: подпись, дорожка полоски, минуты суток и место в колонке дня — dp от верхнего края,
 * в пределах сетки. Во всю ширину колонки, под тренировками.
 */
@Immutable
/**
 * Зона в колонке дня. [stack] — 0, если она выглядывает из-под тренировки полосой [ZONE_PEEK] (её можно нажать
 * и тащить; шаги 5.22, 5.27); −1 — тренировок над ней нет.
 */
data class ZoneInfo(val place: ZonePlace, val label: String, val y: Float, val height: Float, val labelRow: Int = 0, val stack: Int = -1) {
    val id: String get() = place.zone.id
    val kind: ZoneKind get() = place.zone.kind
    val lane: Int get() = place.lane
}

/** Блоки, метки «+N» и зоны колонки дня; зоны — в порядке рисования, снизу вверх. */
@Immutable
data class DayBlocks(
    val blocks: List<BlockInfo>,
    val more: List<MoreInfo>,
    val zones: List<ZoneInfo> = emptyList(),
    /** Личные дела и дорога — блоками рядом с тренировками (шаг 5.28). */
    val zoneBlocks: List<ZoneBlockInfo> = emptyList(),
) {
    // Canvas рисует снизу вверх, оба жеста выбирают сверху вниз.
    internal val cards = buildList<GridCard> {
        blocks.filterTo(this) { it.cancelled }
        addAll(zoneBlocks)
        blocks.filterNotTo(this) { it.cancelled }
        addAll(more)
    }

    internal fun cardAt(x: Float, y: Float): GridCard? = cards.lastOrNull {
        x >= it.x && x < it.x + it.width && y >= it.y && y < it.y + it.height
    }
}

/**
 * Личное дело или дорога блоком в раскладке дня (шаг 5.28): делит ширину с тренировками, как пересекающиеся
 * тренировки. [free] — «можно ставить»: узкая колонка справа в треть ширины, тренировки рядом сжимаются.
 */
@Immutable
data class ZoneBlockInfo(
    val kind: ZoneKind,
    val id: String,
    val name: String,
    val note: String,
    override val x: Float,
    override val y: Float,
    override val width: Float,
    override val height: Float,
    val free: Boolean = false,
) : GridCard

val CalendarBlocks = SemanticsPropertyKey<DayBlocks>("CalendarBlocks")
var SemanticsPropertyReceiver.calendarBlocks by CalendarBlocks

/** Высота часа сетки, dp, и её часы — для тестов. */
val CalendarHour = SemanticsPropertyKey<Float>("CalendarHour")
var SemanticsPropertyReceiver.calendarHour by CalendarHour
val CalendarHours = SemanticsPropertyKey<GridHours>("CalendarHours")
var SemanticsPropertyReceiver.calendarHours by CalendarHours

/**
 * Положение сетки: верхняя минута суток и высота часа (ТЗ 5.3). Верхняя минута хранится как есть, а на экран идёт
 * в пределах сетки ([view]): «сейчас − 1 час» при открытии сам упирается в конец часов работы, а после сложения
 * Fold, когда экран стал выше или ниже, картинка снова встаёт в сетку.
 */
@Stable
class DayGridState(top: Float, hourDp: Float) {
    var top by mutableFloatStateOf(top)
        private set
    var hourDp by mutableFloatStateOf(CalendarGrid.clampHour(hourDp))
        private set

    fun view(hours: GridHours, heightDp: Float): GridView = GridView(top, hourDp).clamped(hours, heightDp)

    /** Прокрутка на [dyDp] вниз. Возвращает, на сколько dp сдвинулось на самом деле: у края сетки — меньше. */
    fun scrollBy(dyDp: Float, hours: GridHours, heightDp: Float): Float {
        val before = view(hours, heightDp)
        val after = before.scrolled(dyDp, hours, heightDp)
        top = after.top
        return (after.top - before.top) * before.dpPerMinute
    }

    fun zoomBy(factor: Float, focusDp: Float, hours: GridHours, heightDp: Float) {
        val after = view(hours, heightDp).zoomed(factor, focusDp, hours, heightDp)
        top = after.top
        hourDp = after.hourDp
    }

    /** «Сегодня»: снова «сейчас − 1 час». */
    fun showNow(now: LocalTime) {
        top = CalendarGrid.openTop(now)
    }

    /** Строка поиска (шаг 5.48б): [minute] суток — на час ниже верха, как «сейчас». */
    fun show(minute: Int) {
        top = CalendarGrid.openTop(LocalTime(minute / 60, minute % 60))
    }

    companion object {
        val Saver: Saver<DayGridState, Any> = Saver(
            save = { arrayListOf(it.top, it.hourDp) },
            restore = { saved ->
                @Suppress("UNCHECKED_CAST")
                val list = saved as List<Float>
                DayGridState(list[0], list[1])
            },
        )
    }
}

/**
 * Сетка дней (ТЗ 5.3): колонка времени 48 dp и [columns] дней рядом — «День» или «Несколько дней», которые
 * листаются свайпом. Страница листания — один день: в «Нескольких днях» видно [columns] страниц, а бросок
 * листает не больше чем на [columns] дней (шаг 1.12). Прокрутка и щипок — общие для всех дней. Всё рисуется
 * на Canvas, а прокрутка только сдвигает готовую картинку: блоки при ней не перерисовываются.
 *
 * Жесты (шаг 1.11): длительное нажатие на пустое место — пунктирный блок новой тренировки под пальцем; его тащат,
 * как тренировку, а отпускание открывает форму на его день и время (шаг 1.13в). На тренировку — меню, а со сдвигом —
 * перетаскивание с подсказкой, привязкой к шагу и автопрокруткой у верхнего и нижнего края.
 * День под пальцем — по колонке: в «Нескольких днях» блок переносится в соседнюю колонку обычным движением,
 * а в виде «День» — задержкой у бокового края, которая листает день. Жест разбирает вся сетка, а не колонка дня:
 * при листании колонка меняется, а блок остаётся под пальцем.
 *
 * @param columns сколько дней видно рядом: 1 — «День», 3, 5 или 7 — «Несколько дней».
 * @param itemsOf тренировки дня, отменённые тоже.
 * @param zonesOf дежурства и запреты дня.
 * @param step шаг перетаскивания из настроек, минуты.
 * @param menuId тренировка с открытым меню: обводка и место для [menu].
 * @param menu меню тренировки — под её блоком.
 * @param onZone нажатие на полоску или видимую часть зоны.
 * @param newDuration длительность пунктирного блока новой тренировки: как подставит форма, минуты.
 * @param onCreate отпущен пунктирный блок новой тренировки: её день и начало.
 * @param onMenu длительное нажатие на тренировку без сдвига.
 * @param onMove тренировку перетащили на новое начало — день и время.
 * @param onZoneMove личное дело, напоминание или запрет перетащили (шаг 5.25) — на новое начало.
 * @param onZoomEnd щипок закончен — масштаб пора запомнить.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DayGrid(
    pager: PagerState,
    grid: DayGridState,
    hours: GridHours,
    now: LocalDateTime,
    step: Int,
    columns: Int,
    newDuration: Int,
    itemsOf: (LocalDate) -> List<CalendarTraining>,
    zonesOf: (LocalDate) -> List<CalendarZone>,
    menuId: String?,
    menu: @Composable (CalendarTraining) -> Unit,
    onOpen: (CalendarTraining) -> Unit,
    onMore: (List<CalendarTraining>) -> Unit,
    onZone: (CalendarZone) -> Unit,
    onCreate: (LocalDateTime) -> Unit,
    onMenu: (CalendarTraining) -> Unit,
    onMove: (CalendarTraining, LocalDateTime) -> Unit,
    onZoomEnd: () -> Unit,
    onZoneMove: (CalendarZone, LocalDateTime) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    offHours: (LocalDate) -> List<IntRange> = { emptyList() },
    flash: GridFlash? = null,
    flashAlpha: () -> Float = { 0f },
) {
    val colors = PersonalkaTheme.colors
    val density = LocalDensity.current.density
    // Шаг 5.13б: сетка — ровный уровень (`surface`) во всю ширину: блоки и запреты над ней — уровни +1 и −1.
    BoxWithConstraints(modifier.background(colors.surface).clipToBounds()) {
        val heightDp = maxHeight.value
        // Ширина колонки дня, dp: у «Дня» — вся ширина сетки, у «Нескольких дней» — её доля.
        val columnWidth = (maxWidth - Dimens.timeColumn).value / columns
        val currentHours by rememberUpdatedState(hours)
        val currentHeight by rememberUpdatedState(heightDp)
        val currentWidth by rememberUpdatedState(columnWidth)
        val currentColumns by rememberUpdatedState(columns)
        val currentZoomEnd by rememberUpdatedState(onZoomEnd)
        val hourDp = grid.hourDp
        // Прокрутка читается только при рисовании: при ней не пересобирается ни экран, ни блоки.
        val scrollPx: () -> Float = {
            val view = grid.view(currentHours, currentHeight)
            (view.top - currentHours.startMinute) * view.dpPerMinute * density
        }
        val maxScrollPx: () -> Float = {
            (currentHours.count * grid.hourDp - currentHeight).coerceAtLeast(0f) * density
        }
        val scrollState = rememberScrollableState { delta ->
            -grid.scrollBy(-delta / density, currentHours, currentHeight) * density
        }

        val drag = remember { DragState() }
        val haptic = LocalHapticFeedback.current
        val ui = rememberCoroutineScope()
        val currentItems by rememberUpdatedState(itemsOf)
        val currentZones by rememberUpdatedState(zonesOf)
        val currentStep by rememberUpdatedState(step)
        val currentNewDuration by rememberUpdatedState(newDuration)
        val currentCreate by rememberUpdatedState(onCreate)
        val currentMenu by rememberUpdatedState(onMenu)
        val currentMove by rememberUpdatedState(onMove)
        val currentZoneMove by rememberUpdatedState(onZoneMove)
        val currentZoneTap by rememberUpdatedState(onZone)

        /**
         * Левый край колонки страницы [page], dp от левого края дней. Читает положение листания — вызывать при
         * раскладке, рисовании или в обработчике жеста, а не при сборке экрана.
         */
        fun columnStart(page: Int): Float = (page - pager.currentPage - pager.currentPageOffsetFraction) * currentWidth

        /** Страница (день) под точкой [x], dp от левого края дней; левее и правее колонок — крайняя видимая. */
        fun pageAt(x: Float): Int {
            val inside = x.coerceIn(0f, currentColumns * currentWidth - 0.01f)
            return floor(inside / currentWidth + pager.currentPage + pager.currentPageOffsetFraction).toInt()
        }

        // Куда встанет блок: меняется раз в шаг или при переходе в другую колонку, а не с каждым движением пальца.
        val target by remember(drag, grid, pager) {
            derivedStateOf {
                val training = drag.training
                if (training == null || !drag.moving) return@derivedStateOf null
                val view = grid.view(currentHours, currentHeight)
                val raw = view.top + (drag.pointer.y / density - drag.grab) / view.dpPerMinute
                val minute = CalendarDrag.moveMinute(ClubTime.minuteOfDay(training.start), raw, training.durationMin, currentStep)
                // В виде «День» — день на экране (его листает задержка у края), в «Нескольких днях» — колонка под пальцем.
                val page = if (currentColumns == 1) pager.currentPage else pageAt(drag.pointer.x / density - Dimens.timeColumn.value)
                DragTarget(dateOfPage(page), minute)
            }
        }

        /** Длительное нажатие в точке сетки [position], px. `true` — палец держит блок: тренировку или пунктирный новой. */
        fun hold(position: Offset): Boolean {
            val view = grid.view(currentHours, currentHeight)
            val page = pageAt(position.x / density - Dimens.timeColumn.value)
            val date = dateOfPage(page)
            val x = position.x / density - Dimens.timeColumn.value - columnStart(page)
            val y = (view.top - currentHours.startMinute) * view.dpPerMinute + position.y / density
            val items = currentItems(date)
            val day = dayBlocks(items, currentZones(date), currentWidth, currentHours, grid.hourDp)
            val card = day.cardAt(x, y)
            val block = card as? BlockInfo
            val training = block?.let { b -> items.firstOrNull { it.id == b.id } }
            if (block != null && training != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                drag.hold(training, date, block, position, y - block.y)
                return true
            }
            // На «+N» — ничего: место занято скрытыми тренировками.
            if (card is MoreInfo) return false
            val zoneBlock = (card as? ZoneBlockInfo)
                ?.let { zb -> currentZones(date).firstOrNull { it.kind == zb.kind && it.id == zb.id } }
                ?.takeIf { it.editable && it.kind in MOVABLE_ZONES }
            if (zoneBlock != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val ghost = newTraining(LocalDateTime(date, LocalTime(zoneBlock.start / 60, zoneBlock.start % 60)), zoneBlock.end - zoneBlock.start)
                    .copy(id = ZONE_DRAG_ID, title = zoneBlock.label.ifEmpty { zoneBlock.title }, color = zoneBlock.color)
                val lifted = dayBlocks(listOf(ghost), emptyList(), currentWidth, currentHours, grid.hourDp).blocks.single()
                drag.holdZone(zoneBlock, ghost, date, lifted, position, y - lifted.y)
                return true
            }
            // Шаг 5.25: видимая часть личного дела, напоминания или запрета — их тоже тащат, как тренировку.
            val strip = Dimens.zoneStrip.value
            val lane = if (x < DayZoneRules.LANES * strip) (x / strip).toInt() else null
            val zoneMinute = currentHours.startMinute + y * 60f / grid.hourDp
            val stacked = peekColumnAt(x)?.let { k -> day.zones.lastOrNull { it.stack == k && zoneMinute >= it.place.zone.start && zoneMinute < it.place.zone.end } }
            val zone = (stacked?.place ?: DayZoneRules.at(day.zones.filter { it.kind !in BLOCK_ZONES }.map { it.place }, zoneMinute, lane))
                ?.let { place -> currentZones(date).firstOrNull { it.kind == place.zone.kind && it.id == place.zone.id } }
                ?.takeIf { it.editable && it.kind in MOVABLE_ZONES && it.end > it.start }
                // Запрет — только за левый край (полоса до блоков): по остальной ширине удержание ставит тренировку,
                // и форма спросит про запрет. Личное и напоминание — за любое видимое место.
                ?.takeIf { it.kind == ZoneKind.REMINDER || (it.kind == ZoneKind.RESTRICTION && stacked != null) }
            if (zone != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val ghost = newTraining(LocalDateTime(date, LocalTime(zone.start / 60, zone.start % 60)), zone.end - zone.start)
                    .copy(id = ZONE_DRAG_ID, title = zone.label.ifEmpty { zone.title }, color = zone.color)
                val lifted = dayBlocks(listOf(ghost), emptyList(), currentWidth, currentHours, grid.hourDp).blocks.single()
                drag.holdZone(zone, ghost, date, lifted, position, y - lifted.y)
                return true
            }
            // Пустое место — пунктирный блок новой тренировки: начало под пальцем вниз до шага, длительность как в форме.
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val minute = CalendarDrag.createMinute(view.top + position.y / density / view.dpPerMinute, currentStep)
            val duration = currentNewDuration.coerceIn(1, ClubTime.MINUTES_PER_DAY)
            val fresh = newTraining(LocalDateTime(date, LocalTime(minute / 60, minute % 60)), duration)
            val dashed = dayBlocks(listOf(fresh), emptyList(), currentWidth, currentHours, grid.hourDp).blocks.single()
            drag.create(fresh, date, dashed, position, y - dashed.y)
            return true
        }

        /** Палец стоит или движется, пока блок тащат: [clock] — мс жеста, [dt] — с прошлого раза. `true` — палец у края. */
        fun tick(clock: Long, dt: Long): Boolean {
            if (!drag.moving) return false
            val speed = CalendarDrag.autoScroll(drag.pointer.y / density, currentHeight)
            if (speed != 0f) grid.scrollBy(speed * dt.coerceAtMost(MAX_TICK_MS) / 1000f, currentHours, currentHeight)
            // Листание у бокового края — только в виде «День»: в «Нескольких днях» соседний день — соседняя колонка.
            val side = if (currentColumns == 1) CalendarDrag.side(drag.pointer.x / density - Dimens.timeColumn.value, currentWidth) else 0
            // Пока день листается, задержка не идёт: следующий — через 600 мс после того, как этот встал.
            if (side != drag.edgeSide || pager.isScrollInProgress) {
                drag.edgeSide = side
                drag.edgeSince = clock
            } else if (side != 0 && clock - drag.edgeSince >= CalendarDrag.EDGE_FLIP_MS) {
                // В виде «День» задержка у бокового края листает день; блок остаётся под пальцем.
                drag.edgeSince = clock
                val page = (pager.currentPage + side).coerceIn(0, PAGE_COUNT - 1)
                ui.launch { pager.animateScrollToPage(page) }
            }
            return speed != 0f || side != 0
        }

        fun release() {
            val training = drag.training
            val to = target
            val moved = drag.moved
            val moving = drag.moving
            val creating = drag.creating
            val zone = drag.zone
            drag.reset()
            if (training == null) return
            when {
                zone != null -> when {
                    !moved -> currentZoneTap(zone)
                    to != null && to.start != training.start -> {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        currentZoneMove(zone, to.start)
                    }
                }
                creating -> {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    currentCreate(to?.start ?: training.start)
                }
                !moved -> currentMenu(training)
                moving && to != null && to.start != training.start -> {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    currentMove(training, to.start)
                }
            }
        }

        Row(
            Modifier
                .fillMaxSize()
                .pointerInput(grid) {
                    pinch(
                        onZoom = { factor, focus -> grid.zoomBy(factor, focus.y / density, currentHours, currentHeight) },
                        onEnd = { currentZoomEnd() },
                    )
                }
                .pointerInput(grid, pager) {
                    holdAndDrag(
                        timeColumnPx = Dimens.timeColumn.toPx(),
                        onHold = ::hold,
                        onDrag = { drag.follow(it, CalendarDrag.MENU_SLOP_DP.dp.toPx()) },
                        onTick = ::tick,
                        onRelease = ::release,
                        onCancel = { drag.reset() },
                    )
                }
                .scrollable(scrollState, Orientation.Vertical)
                .semantics {
                    verticalScrollAxisRange = ScrollAxisRange(value = scrollPx, maxValue = maxScrollPx)
                    scrollBy { _, y ->
                        grid.scrollBy(y / density, currentHours, currentHeight)
                        true
                    }
                    calendarHour = hourDp
                    calendarHours = hours
                }
                .testTag(CALENDAR_GRID_TAG),
        ) {
            TimeColumn(hours, hourDp, scrollPx)
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val pageSize = remember(columns, columnWidth) { if (columns == 1) PageSize.Fill else PageSize.Fixed(columnWidth.dp) }
                val snap = remember(columns) { PagerSnapDistance.atMost(columns) }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize().testTag(CALENDAR_PAGER_TAG),
                    pageSize = pageSize,
                    flingBehavior = PagerDefaults.flingBehavior(state = pager, pagerSnapDistance = snap),
                    key = { it },
                ) { page ->
                    val date = dateOfPage(page)
                    val held = drag.training
                    DayColumn(
                        date = date,
                        items = itemsOf(date),
                        zones = zonesOf(date),
                        off = offHours(date),
                        hours = hours,
                        hourDp = hourDp,
                        now = now,
                        scrollPx = scrollPx,
                        ghostId = held?.id?.takeIf { drag.moving && date == drag.from },
                        selectedId = menuId ?: held?.id?.takeIf { !drag.moving },
                        divider = columns > 1,
                        onOpen = onOpen,
                        onMore = onMore,
                        onZone = onZone,
                        flash = flash?.takeIf { it.date == date },
                        flashAlpha = flashAlpha,
                    )
                }
                NowDot(hours, hourDp, now, scrollPx, columns * columnWidth) { columnStart(pageOf(now.date)) }
                DragLayer(drag, target, grid, hours, heightDp, columnWidth, columns, ::columnStart)
            }
        }

        // Меню — под блоком тренировки, как в макете «Удержание на тренировке»: в той колонке, где тренировка.
        val menuPage = menuId?.let { id ->
            (pager.currentPage until pager.currentPage + columns).firstOrNull { page -> itemsOf(dateOfPage(page)).any { it.id == id } }
        }
        val menuDate = menuPage?.let(::dateOfPage)
        val menuTraining = menuDate?.let { date -> itemsOf(date).firstOrNull { it.id == menuId } }
        val menuBlock = menuTraining?.let { t ->
            dayBlocks(itemsOf(t.start.date), zonesOf(t.start.date), columnWidth, hours, hourDp).blocks.firstOrNull { it.id == t.id }
        }
        if (menuPage != null && menuTraining != null && menuBlock != null) {
            val view = grid.view(hours, heightDp)
            val top = menuBlock.y - (view.top - hours.startMinute) * view.dpPerMinute
            Box(
                Modifier
                    .offset(x = Dimens.timeColumn + (columnStart(menuPage) + menuBlock.x).dp, y = top.dp)
                    .size(menuBlock.width.dp, menuBlock.height.dp),
            ) {
                menu(menuTraining)
            }
        }
    }
}

/** Опрос пальца у края, пока он стоит: автопрокрутка и задержка листания идут и без движения. */
private const val TICK_MS = 16L

/** Больше этого за раз сетка не прокручивается: после паузы блок не прыгает. */
private const val MAX_TICK_MS = 50L

/** Куда встанет перетаскиваемая тренировка: день и минута начала. */
@Immutable
private data class DragTarget(val date: LocalDate, val minute: Int) {
    val start: LocalDateTime get() = LocalDateTime(date, LocalTime(minute / 60, minute % 60))
}

/**
 * Тренировка под пальцем после длительного нажатия (ТЗ 5.3). Пока сдвиг меньше 8 dp, отпускание откроет меню;
 * дальше блок тащится — если тренировка не отменена. Палец — px в сетке, остальное — dp колонки дня, где был блок.
 */
@Stable
private class DragState {
    var training: CalendarTraining? by mutableStateOf(null)
        private set

    /** Палец сдвинулся больше чем на 8 dp: меню уже не откроется. */
    var moved: Boolean by mutableStateOf(false)
        private set

    var pointer: Offset by mutableStateOf(Offset.Zero)
        private set

    /** День и место блока при нажатии. */
    var from: LocalDate? = null
        private set
    var block: BlockInfo? = null
        private set

    /** Палец при нажатии, px в сетке. */
    var down: Offset = Offset.Zero
        private set

    /** От верха блока до пальца, dp: блок едет вместе с пальцем, а не прыгает к нему верхом. */
    var grab: Float = 0f
        private set

    /** У какого бокового края палец и с какого мига жеста (−1, 0, 1): задержка листания дня. */
    var edgeSide: Int = 0
    var edgeSince: Long = 0L

    /** Пунктирный блок новой тренировки: виден и тащится сразу, меню у него нет. */
    var creating: Boolean by mutableStateOf(false)
        private set

    /** Блок тащится: палец сдвинулся, и тренировка не отменена — отменённую сначала возвращают. Новый — всегда. */
    val moving: Boolean get() = creating || (moved && training?.cancelled == false)

    fun create(training: CalendarTraining, date: LocalDate, block: BlockInfo, down: Offset, grab: Float) {
        hold(training, date, block, down, grab)
        creating = true
    }

    fun hold(training: CalendarTraining, date: LocalDate, block: BlockInfo, down: Offset, grab: Float) {
        creating = false
        zone = null
        this.training = training
        this.from = date
        this.block = block
        this.down = down
        this.grab = grab
        pointer = down
        moved = false
        edgeSide = 0
    }

    /** Тащат личное дело, напоминание или запрет (шаг 5.25): [ghost] — его блок под пальцем. */
    var zone: CalendarZone? = null
        private set

    fun holdZone(zone: CalendarZone, ghost: CalendarTraining, date: LocalDate, block: BlockInfo, down: Offset, grab: Float) {
        hold(ghost, date, block, down, grab)
        this.zone = zone
    }

    fun follow(position: Offset, slopPx: Float) {
        pointer = position
        if (!moved && (position - down).getDistance() > slopPx) moved = true
    }

    fun reset() {
        training = null
        zone = null
        creating = false
        moved = false
        block = null
        from = null
        edgeSide = 0
    }
}

/**
 * Длительное нажатие и перетаскивание (ТЗ 5.3). Первые 400 мс жест ничей: сдвиг пальца — прокрутка или листание,
 * отпускание — нажатие на блок, второй палец — щипок. Через 400 мс без сдвига жест забирается целиком: события
 * поглощаются до прокрутки, листания и нажатия, и палец ведёт [onHold] / [onDrag] / [onRelease].
 *
 * [onHold] — `true`, если палец держит блок (тренировку или пунктирный новой); иначе («+N») остаток жеста
 * просто поглощается.
 * [onTick] получает время жеста и шаг в мс; пока он отвечает `true` (палец у края), опрос идёт каждые 16 мс
 * и без движения пальца — так работают автопрокрутка и задержка листания.
 */
private suspend fun PointerInputScope.holdAndDrag(
    timeColumnPx: Float,
    onHold: (Offset) -> Boolean,
    onDrag: (Offset) -> Unit,
    onTick: (clock: Long, dt: Long) -> Boolean,
    onRelease: () -> Unit,
    onCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (down.position.x < timeColumnPx) return@awaitEachGesture
        val slop = viewConfiguration.touchSlop
        val early = withTimeoutOrNull(CalendarDrag.LONG_PRESS_MS) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed || event.changes.count { it.pressed } > 1) break
                if ((change.position - down.position).getDistance() > slop) break
            }
        }
        if (early != null) return@awaitEachGesture
        if (!onHold(down.position)) {
            consumeUntilUp(down.id)
            return@awaitEachGesture
        }
        var clock = down.uptimeMillis + CalendarDrag.LONG_PRESS_MS
        var last = clock
        var ticking = false
        var finished = false
        try {
            while (true) {
                val event = if (ticking) {
                    withTimeoutOrNull(TICK_MS) { awaitPointerEvent(PointerEventPass.Initial) }
                } else {
                    awaitPointerEvent(PointerEventPass.Initial)
                }
                if (event == null) {
                    clock += TICK_MS
                } else {
                    event.changes.forEach { it.consume() }
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        finished = true
                        onRelease()
                        break
                    }
                    clock = maxOf(clock, change.uptimeMillis)
                    onDrag(change.position)
                }
                ticking = onTick(clock, clock - last)
                last = clock
            }
        } finally {
            if (!finished) onCancel()
        }
    }
}

/** Жест уже обработан: всё до отпускания пальца поглощается, чтобы не стать прокруткой или нажатием. */
private suspend fun AwaitPointerEventScope.consumeUntilUp(id: PointerId) {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        event.changes.forEach { it.consume() }
        if (event.changes.none { it.id == id && it.pressed }) break
    }
}

/**
 * Перетаскиваемый блок и подсказка над пальцем (ТЗ 5.3, макет «Перенос на другой день»): последний слой сетки,
 * над линией «сейчас». Блок приподнят с тенью и стоит на новом времени с привязкой к шагу, подсказка —
 * «Ср 21.10 · 12:15–13:05». Новая тренировка — пустой блок пунктиром с той же подсказкой.
 * Положение читается при раскладке: движение пальца ничего не пересобирает.
 *
 * По горизонтали блок идёт за пальцем в пределах колонки дня, куда встанет: в «Нескольких днях» он переходит
 * в соседнюю колонку вместе с пальцем. [columnStart] — левый край колонки страницы, dp.
 */
@Composable
private fun DragLayer(
    drag: DragState,
    target: DragTarget?,
    grid: DayGridState,
    hours: GridHours,
    heightDp: Float,
    widthDp: Float,
    columns: Int,
    columnStart: (Int) -> Float,
) {
    val training = drag.training
    val block = drag.block
    if (training == null || block == null || target == null || !drag.moving) return
    val colors = PersonalkaTheme.colors
    val density = LocalDensity.current.density
    val measurer = rememberTextMeasurer()
    val styles = blockStyles()
    val icons = badgeIcons()
    val start = target.start
    val moved = training.copy(start = start)
    val lifted = block.copy(x = 0f, y = 0f, time = moved.timeText(), start = DateFormat.time(start.time))
    val shadow = if (colors.isDark) Color.Black else colors.text
    val creating = drag.creating
    Layout(
        content = {
            if (creating) {
                Canvas(Modifier.size(block.width.dp, block.height.dp).semantics { contentDescription = NEW_BLOCK }) {
                    drawNewBlock(lifted, colors)
                }
            } else {
                Canvas(
                    Modifier
                        .size(block.width.dp, block.height.dp)
                        .graphicsLayer {
                            scaleX = Motion.DRAG_SCALE
                            scaleY = Motion.DRAG_SCALE
                            shadowElevation = DRAG_ELEVATION.toPx()
                            shape = RoundedCornerShape(BLOCK_RADIUS)
                            ambientShadowColor = shadow
                            spotShadowColor = shadow
                        },
                ) {
                    drawBlock(lifted, moved, measureBlock(measurer, lifted, blockLines(lifted, measurer, styles), styles), icons, colors)
                }
            }
            Text(
                text = CalendarFormat.dragHint(start, TrainingTime.end(start, training.durationMin)),
                modifier = Modifier
                    .background(colors.inverseSurface, RoundedCornerShape(HINT_RADIUS))
                    .padding(horizontal = HINT_PAD_X, vertical = HINT_PAD_Y),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = colors.inverseText,
                maxLines = 1,
                softWrap = false,
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val lifting = measurables[0].measure(Constraints())
        val hint = measurables[1].measure(Constraints(maxWidth = constraints.maxWidth))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val view = grid.view(hours, heightDp)
            // По вертикали — новое время, по горизонтали блок идёт за пальцем, не выходя из колонки своего дня.
            // В виде «День» колонка одна: при листании у края блок остаётся под пальцем, а не уезжает со страницей.
            val dx = drag.pointer.x / density - drag.down.x / density
            val from = drag.from
            val targetStart = if (columns == 1) 0f else columnStart(pageOf(target.date))
            val fromStart = if (columns == 1 || from == null) targetStart else columnStart(pageOf(from))
            val left = (fromStart + block.x + dx).coerceIn(targetStart, targetStart + (widthDp - block.width).coerceAtLeast(0f))
            val x = left * density
            val y = (target.minute - view.top) * view.dpPerMinute * density
            lifting.place(x.roundToInt(), y.roundToInt())
            val gap = HINT_GAP.toPx()
            val hintX = (x + HINT_SHIFT.toPx()).coerceAtMost(constraints.maxWidth - hint.width - gap).coerceAtLeast(gap)
            val above = y - gap - hint.height
            val hintY = if (above >= 0f) above else y + lifting.height + gap
            hint.place(hintX.roundToInt(), hintY.roundToInt())
        }
    }
}

/** Пунктирный блок новой тренировки — для тестов и TalkBack. */
internal const val NEW_BLOCK = "Место новой тренировки"

/** Новая тренировка под пальцем, пока не отпустили: без клиентов, типа и места — их выберут в форме. */
private fun newTraining(start: LocalDateTime, durationMin: Int) = CalendarTraining(
    id = NEW_BLOCK_ID,
    start = start,
    durationMin = durationMin,
    title = "",
    typeShort = "",
    placeId = "",
    placeShort = "",
    color = "",
    cancelled = false,
    badges = emptyList(),
    marked = false,
)

private const val NEW_BLOCK_ID = "new-training"

/** Подпись полосы запрета: мелкий жирный, поле сверху (шаг 5.28). */
private val PEEK_TEXT = 11.sp
private val PEEK_PAD = 4.dp

/** Дела и дорога рисуются блоками, а не фоном (шаг 5.28). */
private const val BLOCKS_INSTEAD = true

/** Перетаскиваемое дело или запрет — блок под пальцем (шаг 5.25). */
private const val ZONE_DRAG_ID = "zone-drag"

/** Что можно перетащить из зон: своё личное, напоминание, запрет. Дежурство — тренировка, дорога идёт за делом. */
private val MOVABLE_ZONES = setOf(ZoneKind.PERSONAL, ZoneKind.REMINDER, ZoneKind.RESTRICTION)

/** Блок при перетаскивании приподнят (10.5): тень как у макета, 0 8 24. */
private val DRAG_ELEVATION = 8.dp

/** Подсказка над блоком: плашка `inverse-surface`, скругление 8, поля 10 × 6, в 12 dp над блоком и в 14 dp от его края. */
private val HINT_RADIUS = 8.dp
private val HINT_PAD_X = 10.dp
private val HINT_PAD_Y = 6.dp
private val HINT_GAP = 12.dp
private val HINT_SHIFT = 14.dp

/**
 * Щипок двумя пальцами (ТЗ 5.3): [onZoom] получает множитель и точку между пальцами. Пока пальцев два, их движение
 * забирается до прокрутки и листания: сетка не едет и день не меняется.
 */
private suspend fun PointerInputScope.pinch(
    onZoom: (factor: Float, focus: Offset) -> Unit,
    onEnd: () -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var zoomed = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val factor = event.calculateZoom()
                if (factor != 1f) {
                    onZoom(factor, event.calculateCentroid(useCurrent = true))
                    zoomed = true
                }
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
        if (zoomed) onEnd()
    }
}

/** Колонка времени 48 dp: подписи часов; первая — под верхним краем сетки, последняя — над нижним. */
@Composable
private fun TimeColumn(hours: GridHours, hourDp: Float, scrollPx: () -> Float) {
    val colors = PersonalkaTheme.colors
    val measurer = rememberTextMeasurer()
    // Шаг 5.14д: часы «выдавлены» в сетку — полужирные, со светлой чертой снизу и тенью сверху (цвет — textMuted, 4,5 : 1).
    val style = MaterialTheme.typography.bodySmall.tabular().copy(fontWeight = FontWeight.Bold)
    val labels = remember(hours, style, measurer) {
        (hours.startHour..hours.endHour).map { measurer.measure(DateFormat.minuteOfDay(it * 60), style) }
    }
    Box(Modifier.width(Dimens.timeColumn).fillMaxHeight().clipToBounds()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .height((hours.count * hourDp).dp)
                .graphicsLayer { translationY = -scrollPx() },
        ) {
            val hourPx = hourDp.dp.toPx()
            val edge = 2.dp.toPx()
            labels.forEachIndexed { i, label ->
                val line = i * hourPx
                val top = when (i) {
                    0 -> edge
                    labels.lastIndex -> line - label.size.height - edge
                    else -> line - label.size.height / 2f
                }
                val at = Offset(size.width - 6.dp.toPx() - label.size.width, top)
                val px = 1.dp.toPx()
                drawText(label, color = Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.95f), topLeft = at + Offset(0f, px))
                drawText(label, color = (if (colors.isDark) Color.Black else Color(0xFF15171A)).copy(alpha = if (colors.isDark) 0.8f else 0.12f), topLeft = at - Offset(0f, px))
                drawText(label, color = colors.textMuted, topLeft = at)
            }
        }
    }
}

/**
 * Колонка дня. Слои снизу вверх (ТЗ 5.3): фон дня и приглушённое прошлое → дежурства → запреты и полоски зон →
 * линии сетки → тренировки со значками → линия «сейчас». Её точка [NowDot] и перетаскиваемый блок [DragLayer] — выше;
 * на его старом месте — призрак [ghostId], блок под пальцем и с открытым меню [selectedId] — в обводке.
 * [divider] — линия по правому краю: в «Нескольких днях» она отделяет колонки (макеты «3 дня»).
 */
@Composable
private fun DayColumn(
    date: LocalDate,
    items: List<CalendarTraining>,
    zones: List<CalendarZone>,
    off: List<IntRange>,
    hours: GridHours,
    hourDp: Float,
    now: LocalDateTime,
    scrollPx: () -> Float,
    ghostId: String?,
    selectedId: String?,
    divider: Boolean,
    onOpen: (CalendarTraining) -> Unit,
    onMore: (List<CalendarTraining>) -> Unit,
    onZone: (CalendarZone) -> Unit,
    flash: GridFlash? = null,
    flashAlpha: () -> Float = { 0f },
) {
    val colors = PersonalkaTheme.colors
    val measurer = rememberTextMeasurer()
    val styles = blockStyles()
    val icons = badgeIcons()
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val widthDp = maxWidth.value
        val day = remember(items, zones, widthDp, hours, hourDp) { dayBlocks(items, zones, widthDp, hours, hourDp) }
        val byId = remember(items) { items.associateBy { it.id } }
        val zoneById = remember(zones) { zones.associateBy { it.kind to it.id } }
        // Строки блоков и подписи зон измеряются один раз: щипок меняет высоту блоков, а ширину и строки — редко.
        val texts = remember(items, widthDp, colors, styles) { HashMap<String, BlockText>() }
        val labels = remember(zones, widthDp, colors, styles) { HashMap<String, TextLayoutResult>() }
        val currentDay by rememberUpdatedState(day)
        val currentById by rememberUpdatedState(byId)
        val currentZones by rememberUpdatedState(zoneById)
        val currentHours by rememberUpdatedState(hours)
        val currentHourDp by rememberUpdatedState(hourDp)
        val currentOpen by rememberUpdatedState(onOpen)
        val currentMore by rememberUpdatedState(onMore)
        val currentZone by rememberUpdatedState(onZone)

        Canvas(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .height((hours.count * hourDp).dp)
                .graphicsLayer { translationY = -scrollPx() }
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val x = tap.x / density
                        val y = tap.y / density
                        when (val card = currentDay.cardAt(x, y)) {
                            is BlockInfo -> currentById[card.id]?.let(currentOpen)
                            is ZoneBlockInfo -> currentZones[card.kind to card.id]?.let(currentZone)
                            is MoreInfo -> currentMore(card.ids.mapNotNull { currentById[it] })
                            null -> {
                                // Полоски — у самого края, правее — видимая часть зоны.
                                val strip = Dimens.zoneStrip.value
                                val lane = if (x < DayZoneRules.LANES * strip) (x / strip).toInt() else null
                                val minute = currentHours.startMinute + y * 60f / currentHourDp
                                // Шаг 5.26: на полосе стопки — то дело, чья это полоса.
                                val stacked = peekColumnAt(x)?.let { k -> currentDay.zones.lastOrNull { it.stack == k && minute >= it.place.zone.start && minute < it.place.zone.end } }
                                (stacked?.place ?: DayZoneRules.at(currentDay.zones.filter { it.kind !in BLOCK_ZONES }.map { it.place }, minute, lane))
                                    ?.let { currentZones[it.zone.kind to it.zone.id] }
                                    ?.let(currentZone)
                            }
                        }
                    }
                }
                .semantics {
                    calendarBlocks = day
                    if (flash != null) calendarFlash = flash.id
                    contentDescription = DateFormat.short(date) +
                        day.zones.joinToString("") { zone -> zoneById[zone.kind to zone.id]?.let { "; ${it.title}: ${it.text}" }.orEmpty() } +
                        day.blocks.joinToString("") { "; " + it.lines.joinToString(", ") }
                }
                .testTag(calendarDayTag(date)),
        ) {
            drawBackground(date, hours, hourDp, now, colors)
            drawOffHours(off, hours, hourDp, colors)
            drawZones(day.zones, zoneById, colors)
            day.zones.forEach { zone ->
                val info = zoneById[zone.kind to zone.id] ?: return@forEach
                val label = labels.getOrPut("${zone.kind}/${zone.id}") { measureLabel(measurer, zone, styles.name) }
                drawZoneLabel(zone, info, label, colors)
            }
            drawLines(hours, hourDp, colors, divider)
            // Шаг 5.28: запреты — полосами слева с подписью сверху вниз; дела и дорога — блоками.
            day.zones.filter { it.stack >= 0 }.forEach { zone ->
                val info = zoneById[zone.kind to zone.id] ?: return@forEach
                val text = labels.getOrPut("peek/${zone.kind}/${zone.id}/${zone.height}") { measurePeek(measurer, zone, styles.name) }
                drawPeek(zone, info, text, colors)
            }
            day.cards.forEach { block ->
                when (block) {
                    is MoreInfo -> drawMore(block, measurer, styles.more, colors)
                    is ZoneBlockInfo -> {
                        val info = zoneById[block.kind to block.id] ?: return@forEach
                        drawZoneBlock(block, info, measurer, styles, colors)
                    }
                    is BlockInfo -> {
                        val training = byId[block.id] ?: return@forEach
                        if (block.id == ghostId) {
                            drawGhost(block, colors)
                            return@forEach
                        }
                        val lines = blockLines(block, measurer, styles)
                        val text = texts.getOrPut("${block.id}/$lines/${block.badges.size}/${block.under}/${block.width}") { measureBlock(measurer, block, lines, styles) }
                        drawBlock(block, training, text, icons, colors)
                        if (block.id == selectedId) drawSelected(block, colors)
                    }
                }
            }
            if (flash != null) drawFlash(flash, day, hours, hourDp, flashAlpha(), colors)
            if (date == now.date) drawNow(hours, hourDp, now, colors)
        }
        // Знакомство (5.18): рамка вокруг пустого часа — сегодня или, если сегодня места нет, завтра с начала дня.
        // Нажатия не ловит — удержание идёт в сетку.
        val tour = LocalTour.current
        if (tour?.stop == TourStop.CALENDAR && date == tour.slotDay) {
            val slot = remember(items, hours, now.hour, date) {
                TourRules.slotMinute(
                    nowMinute = if (date == now.date) now.hour * 60 + now.minute else -60,
                    startMinute = hours.startMinute,
                    endMinute = hours.endMinute,
                    busy = items.filter { it.start.date == date }.map { t ->
                        val from = t.start.hour * 60 + t.start.minute
                        from..(from + t.durationMin)
                    },
                )
            }
            if (slot != null) {
                val inset = Dimens.blockInset
                Box(
                    Modifier
                        .padding(start = inset, end = inset)
                        .fillMaxWidth()
                        .height((TourRules.SLOT_MINUTES * hourDp / 60f).dp)
                        .offset { IntOffset(0, (((slot - hours.startMinute) * hourDp / 60f).dp.toPx() - scrollPx()).roundToInt()) }
                        .tourTarget(TourTarget.SLOT),
                )
            }
        }
    }
}

@Immutable
private data class BlockStyles(val name: TextStyle, val meta: TextStyle, val tag: TextStyle, val more: TextStyle)

/** Строки блока: имя — 13/16, время — цифрами одной ширины; плашки типа и места — 11/13; метка «+N». */
@Composable
private fun blockStyles(): BlockStyles = BlockStyles(
    name = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
    meta = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp).tabular(),
    tag = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 13.sp),
    more = MaterialTheme.typography.labelMedium.tabular(),
)

/** Значки блока (ТЗ 5.3): «₽», треугольник «поверх запрета», торт дня рождения, «слои» дежурства, галочка; точка дневника рисуется кругом. */
@Stable
private class BadgeIcons(
    val ruble: Painter,
    val warning: Painter,
    val cake: Painter,
    val layers: Painter,
    val check: Painter,
    val blocked: Painter,
    val task: Painter,
    val reminder: Painter,
    val car: Painter,
)

/**
 * Что мигает после нажатия на строку поиска (шаг 5.48б): тренировка, дело или напоминание [id] в день [date], минуты
 * суток [start]–[end] — по ним мигает полоса, если блока с этим id в колонке нет (напоминание, запрет).
 */
@Immutable
data class GridFlash(val date: LocalDate, val id: String, val start: Int, val end: Int)

val CalendarFlash = SemanticsPropertyKey<String>("CalendarFlash")
var SemanticsPropertyReceiver.calendarFlash by CalendarFlash

/** Обводка и лёгкая заливка «Сиянием» поверх блока; [alpha] 0 — не видно. */
private fun DrawScope.drawFlash(flash: GridFlash, day: DayBlocks, hours: GridHours, hourDp: Float, alpha: Float, colors: PersonalkaColors) {
    if (alpha <= 0f) return
    val block = day.blocks.firstOrNull { it.id == flash.id }
    val zone = day.zoneBlocks.firstOrNull { it.id == flash.id }
    val area = when {
        block != null -> Rect(block.x.dp.toPx(), block.y.dp.toPx(), (block.x + block.width).dp.toPx(), (block.y + block.height).dp.toPx())
        zone != null -> Rect(zone.x.dp.toPx(), zone.y.dp.toPx(), (zone.x + zone.width).dp.toPx(), (zone.y + zone.height).dp.toPx())
        else -> {
            val top = (flash.start - hours.startMinute) * hourDp / 60f
            val bottom = maxOf((flash.end - hours.startMinute) * hourDp / 60f, top + 24f)
            Rect(Dimens.blockInset.toPx(), top.dp.toPx(), size.width - Dimens.blockInset.toPx() / 2, bottom.dp.toPx())
        }
    }
    val corner = CornerRadius(BLOCK_RADIUS.toPx())
    drawRoundRect(color = colors.primary.copy(alpha = 0.22f * alpha), topLeft = area.topLeft, size = area.size, cornerRadius = corner)
    val stroke = FLASH_STROKE.toPx()
    drawRoundRect(
        color = colors.primary.copy(alpha = alpha),
        topLeft = Offset(area.left + stroke / 2, area.top + stroke / 2),
        size = Size(area.width - stroke, area.height - stroke),
        cornerRadius = corner,
        style = Stroke(width = stroke),
    )
}

private val FLASH_STROKE = 3.dp

/** Значок того, что под тренировкой (шаг 5.27): запрет — красный «нельзя», дело, напоминание, дорога. */
private fun underIcon(kind: ZoneKind, icons: BadgeIcons, colors: PersonalkaColors): Pair<Painter, Color> = when (kind) {
    ZoneKind.RESTRICTION -> icons.blocked to (if (colors.isDark) Color(0xFFFF6B6B) else Color(0xFFD32F2F))
    ZoneKind.PERSONAL -> icons.task to (if (colors.isDark) Color(0xFFC9A7FF) else Color(0xFF6A3FB5))
    ZoneKind.REMINDER -> icons.reminder to (if (colors.isDark) Color(0xFFFFC857) else Color(0xFFB26A00))
    ZoneKind.TRAVEL, ZoneKind.DUTY -> icons.car to colors.textMuted
}

/** Значок под тренировкой и зазор до подписи. */
private val UNDER_ICON = 14.dp
private val UNDER_ICON_GAP = 4.dp

@Composable
private fun badgeIcons(): BadgeIcons = BadgeIcons(
    ruble = rememberVectorPainter(PIcons.BadgeRuble),
    warning = rememberVectorPainter(PIcons.BadgeWarning),
    cake = rememberVectorPainter(PIcons.BadgeCake),
    layers = rememberVectorPainter(PIcons.BadgeLayers),
    check = rememberVectorPainter(PIcons.BadgeCheck),
    blocked = rememberVectorPainter(PIcons.Block),
    task = rememberVectorPainter(PIcons.EventAvailable),
    reminder = rememberVectorPainter(PIcons.Notifications),
    car = rememberVectorPainter(PIcons.Car),
)

/** Призрак перетаскиваемого блока и обводка блока под пальцем. */
private val GHOST_STROKE = 1.5.dp
private val GHOST_DASH = 4.dp
private val NEW_DASH = 6.dp
private val SELECTED_STROKE = 2.dp

/**
 * Отступы блока от рамки цвета (1 dp зазора уже вычтен): слева за полосой 9 dp, сверху 3 dp — так в блок на 50 минут
 * при часе 64 dp входят три строки по 16 (шаг 3.9д).
 */
private val BLOCK_GAP = 1.dp
private val BLOCK_RADIUS = 8.dp

/** Свечение линии «сейчас»: полупрозрачная полоса под ней. */
private val NOW_GLOW = 6.dp
private val TEXT_START = 9.dp
private val TEXT_END = 6.dp
private val TEXT_TOP = 3.dp

/**
 * Плашки типа и места (шаг 3.9д): текст цвета блока на полупрозрачной подложке цвета фона — светлее блока в светлой
 * теме и темнее в тёмной, так контраст текста только растёт; поля 3 dp, между плашками и временем 3 dp.
 */
private val TAG_PAD_X = 3.dp
private val TAG_PAD_Y = 1.dp
private val TAG_GAP = 3.dp
private val TAG_RADIUS = 4.dp
private const val TAG_ALPHA = 0.6f

/** Значки (макет «Блоки, значки, наложения»): кружок 16 dp в 3 dp от угла, через 2 dp; имени — на 18 dp меньше за каждый. */
private val BADGE_EDGE = 3.dp
private val BADGE_GAP = 2.dp
private val BADGE_ICON = 12.dp
private val BADGE_DOT = 6.dp
private val BADGE_ROOM = 18.dp

/** Подписи зон: у запрета — слева на плашке цвета фона, у дежурства — справа (макет «День»). */
private val LABEL_TOP = 4.dp
private val LABEL_START = 12.dp
private val LABEL_END = 10.dp
private val LABEL_PAD = 4.dp
private val LABEL_RADIUS = 4.dp

/** Строка подписи запрета: подпись 13 sp и зазор — подписи запретов одного времени идут одна под другой (5.3ю). */
private val LABEL_ROW = 22.dp

/**
 * Полоска запрета: штриховка цветом места 2 dp через 4 dp и край 1 dp — полоса места не ниже 3 : 1 к сетке.
 * У «Все места» — цветом текста и штрих толще: видно, что закрыто всё (шаг 5.3ю).
 */
private val STRIP_HATCH_STROKE = 2.dp
private val STRIP_HATCH_STROKE_ALL = 3.dp
private val STRIP_HATCH_STEP = 4.dp
private val STRIP_EDGE = 1.dp

/** Штриховка самой зоны запрета: цвет места на 50 % поверх сетки, «Все места» — цвет текста на 35 %, как прежний серый. */
private const val HATCH_PLACE = 0.5f

/** Заливка личного дела (шаг 5.10е): полоса цвета на 28 %, «можно ставить» — на 12 %. */
private const val PERSONAL_FILL = 0.28f
private const val PERSONAL_FREE = 0.12f

/** Черта напоминания (шаг 5.10ж). */
private val REMINDER_LINE = 2.dp

/** Время вне рабочего графика (шаг 5.10д): графит на 7 % поверх сетки. */
private const val OFF_TINT = 0.07f
private const val HATCH_ALL = 0.35f

/**
 * Блоки и зоны дня в dp от левого и верхнего края колонки: раскладка наложений, строки по высоте, значки и полоски
 * зон — правила `shared/domain`. Тренировки начинаются в 8 dp от края — там полоски зон — и кончаются в 8 dp
 * от правого. Зоны обрезаются по часам сетки.
 */
/**
 * Полоса запрета слева (шаг 5.28, решение Дмитрия 20.11.2026): [RESTRICTION_STRIP] и зазор — запрет выглядывает
 * сбоку с подписью сверху вниз; блоки в его время стоят правее полос.
 */
internal val ZONE_PEEK = 24.dp
private val RESTRICTION_STRIP = 22.dp

/** Запретов в одно время — полос рядом, не больше. */
private const val MAX_PEEK = 3

/** Что выглядывает сбоку полосой: запрет. Личное и дорога — блоками (шаг 5.28), дежурство — фон, напоминание — черта. */
private val PEEK_KINDS = setOf(ZoneKind.RESTRICTION)

/** Дела блоками в раскладке: личное и дорога к нему. */
private val BLOCK_ZONES = setOf(ZoneKind.PERSONAL, ZoneKind.TRAVEL)

/** Доля ширины, что остаётся тренировкам рядом с делом «можно ставить». */
private const val FREE_SHARE = 2f / 3f

/** Id дела в общей раскладке с тренировками. */
private fun zoneLayoutId(kind: ZoneKind, id: String) = "zone|$kind|$id"

/** Полоса стопки под точкой [x] (dp от края колонки): номер или `null` — не на стопке. */
internal fun peekColumnAt(x: Float): Int? {
    val from = Dimens.blockInset.value
    if (x < from) return null
    val k = ((x - from) / ZONE_PEEK.value).toInt()
    return k.takeIf { it < MAX_PEEK }
}

/** В узких колонках недели отступа нет — блоку и так тесно. */
private const val PEEK_MIN_WIDTH = 200f

internal fun dayBlocks(
    items: List<CalendarTraining>,
    zones: List<CalendarZone>,
    widthDp: Float,
    hours: GridHours,
    hourDp: Float,
): DayBlocks {
    val inset = Dimens.blockInset.value
    val inner = (widthDp - 2 * inset).coerceAtLeast(0f)
    // Шаг 5.28 (Дмитрий 20.11.2026): личные дела и дорога — блоками в общей раскладке с тренировками; дело
    // «можно ставить» — узкой колонкой справа в треть ширины, остальное рядом с ним сжимается.
    val asBlocks = zones.filter { it.kind in BLOCK_ZONES && it.end > it.start }
    val freeZones = asBlocks.filter { it.free }
    val laid = asBlocks.filter { !it.free }
    val zoneByLayout = asBlocks.associateBy { zoneLayoutId(it.kind, it.id) }
    // Совпадающие дела «можно ставить» делят правую треть.
    val freeLayout = DayLayoutRules.layout(
        freeZones.map { DaySpan(zoneLayoutId(it.kind, it.id), it.start, it.end) },
        maxColumns = maxOf(2, freeZones.size),
    )
    // Шаг 5.29 (Дмитрий 20.11.2026, вариант А): отменённые колонок не занимают — раскладываются только живые,
    // отменённая ложится под ними во всю ширину и рисуется первой.
    val trainingSpans = items.filter { !it.cancelled }.map { it.span() }
    val cancelledSpans = items.filter { it.cancelled }.map { it.span() }
    val spans = trainingSpans + laid.map { DaySpan(zoneLayoutId(it.kind, it.id), it.start, it.end) }
    val spanOf = (spans + cancelledSpans).associateBy { it.id }
    val byId = items.associateBy { it.id }
    val live = DayLayoutRules.layout(spans, DayLayoutRules.maxColumns(inner))
    val layout = live.copy(blocks = cancelledSpans.map { BlockPlace(it.id, column = 0, span = 1, columns = 1) } + live.blocks)
    fun y(minute: Int) = CalendarGrid.heightDp(minute - hours.startMinute, hourDp)
    val wideEnough = widthDp >= PEEK_MIN_WIDTH
    // Запреты — полосами слева (шаг 5.28): у каждого своё место в стопке, в одно время — рядом, до [MAX_PEEK].
    val strips = zones.map { it.span }.filter { wideEnough && it.kind in PEEK_KINDS }.sortedWith(compareBy({ it.start }, { it.end }))
    val stackOf = HashMap<Pair<ZoneKind, String>, Int>()
    val stackEnds = mutableListOf<Int>()
    strips.forEach { z ->
        val free = stackEnds.indexOfFirst { it <= z.start }
        val k = if (free >= 0) free else if (stackEnds.size < MAX_PEEK) stackEnds.size.also { stackEnds.add(0) } else MAX_PEEK - 1
        stackEnds[k] = maxOf(stackEnds[k], z.end)
        stackOf[z.kind to z.id] = k
    }
    fun peek(column: Int, start: Int, end: Int): Float {
        if (column != 0) return 0f
        val deepest = strips.filter { it.start < end && start < it.end }.maxOfOrNull { stackOf.getValue(it.kind to it.id) } ?: return 0f
        return (deepest + 1) * ZONE_PEEK.value
    }
    /** Место блока: колонка раскладки, сжатие рядом с делом «можно ставить» и отступ за полосы запретов. */
    fun place(column: Int, span: Int, columns: Int, start: Int, end: Int, cancelled: Boolean = false): Pair<Float, Float> {
        val width = inner / columns
        var x = inset + column * width
        var w = span * width
        if (!cancelled && freeZones.any { it.start < end && start < it.end }) {
            x = inset + (x - inset) * FREE_SHARE
            w *= FREE_SHARE
        }
        val off = peek(column, start, end)
        return (x + off) to (w - off)
    }
    val blocks = layout.blocks.filter { it.id in byId }.map { place ->
        val span = spanOf.getValue(place.id)
        val training = byId.getValue(place.id)
        val height = CalendarGrid.heightDp(span.end - span.start, hourDp)
        val rows = CalendarGrid.rows(height)
        val (x, width) = place(place.column, place.span, place.columns, span.start, span.end, training.cancelled)
        BlockInfo(
            id = place.id,
            name = training.name,
            time = training.timeText(),
            start = DateFormat.time(training.start.time),
            type = training.typeShort,
            place = training.placeShort,
            rows = rows,
            x = x,
            y = y(span.start),
            width = width,
            height = height,
            cancelled = training.cancelled,
            badges = CalendarBadges.visible(training.badges, rows),
            who = training.who?.full.orEmpty(),
            whoShort = training.who?.short.orEmpty(),
            whoKind = training.who?.kind,
            reliability = training.reliability?.let { ReliabilityFormat.value(it) }.orEmpty(),
            reliabilityLevel = training.reliability?.level,
        )
    }
    fun zoneBlock(z: CalendarZone, x: Float, width: Float, free: Boolean): ZoneBlockInfo? {
        val from = maxOf(z.start, hours.startMinute)
        val to = minOf(z.end, hours.endMinute)
        if (to <= from) return null
        val name = (if (z.kind == ZoneKind.PERSONAL) z.reason.ifEmpty { z.label } else z.label).ifEmpty { z.title }
        val note = DateFormat.timeRange(z.start, z.end)
        return ZoneBlockInfo(z.kind, z.id, name, note, x, y(from), width, CalendarGrid.heightDp(to - from, hourDp), free)
    }
    val zoneBlocks = layout.blocks.mapNotNull { place ->
        val z = zoneByLayout[place.id] ?: return@mapNotNull null
        val (x, width) = place(place.column, place.span, place.columns, z.start, z.end)
        zoneBlock(z, x, width, free = false)
    } + freeLayout.blocks.mapNotNull { place ->
        val z = zoneByLayout.getValue(place.id)
        val width = inner * (1 - FREE_SHARE) / place.columns
        zoneBlock(z, inset + inner * FREE_SHARE + place.column * width, width * place.span, free = true)
    }
    val more = layout.more.map { m ->
        val (x, width) = place(m.column, 1, m.columns, m.start, m.end)
        MoreInfo(
            label = CalendarFormat.more(m.ids.size),
            ids = m.ids,
            x = x,
            y = y(m.start),
            width = width,
            height = CalendarGrid.heightDp(m.end - m.start, hourDp),
        )
    }
    val labelOf = zones.associate { (it.kind to it.id) to it.label }
    val placed = DayZoneRules.lanes(zones.map { it.span }).mapNotNull { place ->
        val from = maxOf(place.zone.start, hours.startMinute)
        val to = minOf(place.zone.end, hours.endMinute)
        if (to <= from) return@mapNotNull null
        ZoneInfo(place, labelOf[place.zone.kind to place.zone.id].orEmpty(), y(from), CalendarGrid.heightDp(to - from, hourDp), stack = stackOf[place.zone.kind to place.zone.id] ?: -1)
    }
    return DayBlocks(blocks, more, stackRestrictionLabels(placed), zoneBlocks)
}

/**
 * Подписи запретов, которые начинаются рядом, — одна под другой, а не друг на друге (шаг 5.3ю): каждой подписи —
 * первая строка, не занятая подписью раньше идущего запрета. Строка — [LABEL_ROW]; что не влезло в зону, не рисуется.
 */
private fun stackRestrictionLabels(zones: List<ZoneInfo>): List<ZoneInfo> {
    val row = LABEL_ROW.value
    val done = ArrayList<ZoneInfo>()
    return zones.map { zone ->
        if (zone.kind != ZoneKind.RESTRICTION || zone.label.isEmpty()) return@map zone
        var index = 0
        while (done.any { other -> overlaps(other.y + other.labelRow * row, zone.y + index * row, row) }) index++
        zone.copy(labelRow = index).also { done += it }
    }
}

private fun overlaps(a: Float, b: Float, size: Float): Boolean = a < b + size && b < a + size

/** Минуты тренировки в её дне; через полночь — до конца дня. */
internal fun CalendarTraining.span(): DaySpan {
    val from = ClubTime.minuteOfDay(start)
    return DaySpan(id, from, minOf(from + durationMin, ClubTime.MINUTES_PER_DAY))
}

/** Время на блоке: «12:00–13:00». */
private fun CalendarTraining.timeText(): String = DateFormat.timeRange(start, TrainingTime.end(start, durationMin))

/**
 * Строка «время и плашки» блока: плашка «кто ведёт» [who] (шаг 3.9л), время (его может не быть) и плашки типа
 * и места; пустая — ничего не рисует.
 */
private class MetaLine(val time: TextLayoutResult?, val tags: List<TextLayoutResult>, val who: TextLayoutResult? = null, val rel: TextLayoutResult? = null) {
    fun with(rel: TextLayoutResult?) = MetaLine(time, tags, who, rel)
}

/** Измеренный текст блока: строки имени и строки «время и плашки»; [inline] — всё в одной строке. */
private class BlockText(val name: List<TextLayoutResult>, val meta: List<MetaLine>, val inline: Boolean, val under: List<Pair<ZoneKind, TextLayoutResult>> = emptyList())

/** Сколько строк по 16 входит в блок по высоте, не меньше одной. */
private fun DrawScope.blockLines(block: BlockInfo, measurer: TextMeasurer, styles: BlockStyles): Int {
    val line = measurer.measure("Ая", styles.name, maxLines = 1).size.height
    val room = (block.height.dp - BLOCK_GAP * 2 - TEXT_TOP).toPx()
    return floor(room / line).toInt().coerceAtLeast(1)
}

/**
 * Что из блока поместится (шаг 3.9д). Имя — фамилия и имя полностью, переносится только между словами на все
 * строки, кроме последней; слово шире строки — с многоточием; справа от имени место под значки. В последней
 * строке — время и плашки «ПТ» и «ББ»; если места мало, первым уходит конец времени («12:00» вместо
 * «12:00–13:00»), затем время, затем плашка типа: место видно дольше всего (ТЗ 5.3). Если под именем осталось две
 * строки, а всё в одну не входит, — время и плашки в двух строках. В блоке в одну строку время и плашки идут
 * за именем, только если имя рядом с ними помещается целиком.
 *
 * Плашка «кто ведёт» (шаги 3.9л, 3.9п) важнее всего, кроме имени: своей строкой сразу под ним, полная («Вдвоём · Лена»),
 * короткая («Вдвоём») или короткая с многоточием; в блоке в две строки рядом с ней — место, если входит, в блоке
 * в одну — она за именем вместо времени и типа.
 */
private fun DrawScope.measureBlock(measurer: TextMeasurer, block: BlockInfo, lines: Int, styles: BlockStyles): BlockText {
    // Шаг 5.27: что под тренировкой — своей последней строкой, если у блока их две и больше; иначе — только значки.
    if (block.under.isNotEmpty()) {
        val main = measureMain(measurer, block, if (lines >= 2) lines - 1 else 1, styles)
        if (lines < 2) return main
        val width = (block.width.dp - BLOCK_GAP * 2 - TEXT_START - TEXT_END).toPx().coerceAtLeast(0f)
        val icon = UNDER_ICON.toPx() + UNDER_ICON_GAP.toPx()
        var free = width
        val items = block.under.mapIndexedNotNull { i, (kind, text) ->
            val room = free - icon
            if (room <= icon) return@mapIndexedNotNull null
            val label = measurer.measure(
                text = text + if (i < block.under.lastIndex) "  " else "",
                style = styles.meta.copy(fontWeight = FontWeight.Medium),
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                maxLines = 1,
                constraints = Constraints(maxWidth = room.toInt()),
            )
            free -= icon + label.size.width
            kind to label
        }
        return BlockText(main.name, main.meta, main.inline, items)
    }
    return measureMain(measurer, block, lines, styles)
}

private fun DrawScope.measureMain(measurer: TextMeasurer, block: BlockInfo, lines: Int, styles: BlockStyles): BlockText {
    val width = (block.width.dp - BLOCK_GAP * 2 - TEXT_START - TEXT_END).toPx().coerceAtLeast(0f)
    val room = BADGE_ROOM.toPx() * block.badges.size
    val decoration = if (block.cancelled) TextDecoration.LineThrough else null
    val gap = TAG_GAP.toPx()
    val pad = TAG_PAD_X.toPx()
    val nameStyle = styles.name.copy(textDecoration = decoration)
    fun wide(text: String) = measurer.measure(text, nameStyle, softWrap = false, maxLines = 1).size.width.toFloat()
    fun name(max: Float, maxLines: Int): List<TextLayoutResult> {
        // «/» между клиентами остаётся в конце строки, а не переносится в начало следующей.
        val words = block.name.split(' ').filter { it.isNotEmpty() }
            .fold(mutableListOf<String>()) { acc, w -> acc.apply { if (w == "/" && isNotEmpty()) this[lastIndex] += " /" else add(w) } }
        val rows = mutableListOf<String>()
        var i = 0
        while (i < words.size && rows.size < maxLines) {
            if (rows.size == maxLines - 1) {
                rows += words.drop(i).joinToString(" ")
                break
            }
            var row = words[i++]
            while (i < words.size && wide("$row ${words[i]}") <= max) row += " " + words[i++]
            rows += row
        }
        return rows.ifEmpty { listOf("") }.map {
            measurer.measure(
                text = it,
                style = nameStyle,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                maxLines = 1,
                constraints = Constraints(maxWidth = max.toInt().coerceAtLeast(0)),
            )
        }
    }
    fun time(text: String) = measurer.measure(text, styles.meta.copy(textDecoration = decoration), softWrap = false, maxLines = 1)
    fun tag(text: String) = text.takeIf { it.isNotEmpty() }?.let { measurer.measure(it, styles.tag, softWrap = false, maxLines = 1) }
    val type = tag(block.type)
    val place = tag(block.place)
    val both = listOfNotNull(type, place)
    val placeOnly = listOfNotNull(place)
    val start = time(block.start)
    val none = MetaLine(null, emptyList())
    fun MetaLine.width(): Float {
        val parts = listOfNotNull(who?.size?.width?.plus(pad * 2), time?.size?.width?.toFloat(), rel?.size?.width?.plus(pad * 2)) + tags.map { it.size.width + pad * 2 }
        return parts.sum() + gap * (parts.size - 1).coerceAtLeast(0)
    }
    val whoFull = tag(block.who)
    val whoShort = tag(block.whoShort)
    // Надёжность (шаг 3.14а) — последней в строке плашек и только если входит: место и время важнее.
    val rel = tag(block.reliability)
    if (lines <= 1) {
        val free = width - room - wide(block.name) - gap
        val candidates = if (whoFull != null) {
            listOfNotNull(whoFull, whoShort).flatMap { listOf(MetaLine(null, placeOnly, it), MetaLine(null, emptyList(), it)) }
        } else {
            listOf(MetaLine(start, both), MetaLine(start, placeOnly), MetaLine(null, placeOnly))
        }
        val meta = candidates.firstOrNull { it.width() <= free }?.let { m -> m.with(rel).takeIf { rel != null && it.width() <= free } ?: m } ?: none
        val used = meta.width().let { if (it > 0f) it + gap else 0f }
        return BlockText(name(width - room - used, 1), listOf(meta), inline = true)
    }
    fun MetaLine.fits() = width() <= width
    val who = whoFull?.let {
        listOfNotNull(whoFull, whoShort).map { MetaLine(null, emptyList(), it) }.firstOrNull { it.fits() }
            ?: MetaLine(
                null,
                emptyList(),
                measurer.measure(
                    text = block.whoShort,
                    style = styles.tag,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = (width - pad * 2).toInt().coerceAtLeast(0)),
                ),
            )
    }
    fun MetaLine.withRel() = if (rel != null && with(rel).fits()) with(rel) else this
    if (who != null && lines == 2) {
        val withPlace = MetaLine(null, placeOnly, who.who)
        return BlockText(name(width - room, 1), listOf((if (withPlace.fits()) withPlace else who).withRel()), inline = false)
    }
    val title = name(width - room, lines - if (who != null) 2 else 1)
    val rows = lines - title.size - if (who != null) 1 else 0
    val range = time(block.time)
    val whole = MetaLine(range, both)
    val meta = if (rows >= 2 && !whole.fits()) {
        listOf(
            listOf(MetaLine(range, emptyList()), MetaLine(start, emptyList())).firstOrNull { it.fits() } ?: none,
            listOf(MetaLine(null, both), MetaLine(null, placeOnly)).firstOrNull { it.fits() } ?: none,
        )
    } else {
        listOf(
            listOf(whole, MetaLine(start, both), MetaLine(null, both), MetaLine(start, placeOnly), MetaLine(null, placeOnly), MetaLine(start, emptyList()))
                .firstOrNull { it.fits() } ?: none,
        )
    }
    return BlockText(title, listOfNotNull(who) + meta.dropLast(1) + meta.last().withRel(), inline = false)
}

/** Подпись зоны в одну строку: у дежурства — справа, у запрета — слева, на плашке. */
/** Подпись полосы запрета (шаг 5.28): «ДБ · групповая» сверху вниз, во всю высоту без полей. */
private fun DrawScope.measurePeek(measurer: TextMeasurer, zone: ZoneInfo, style: TextStyle): TextLayoutResult =
    measurer.measure(
        text = zone.label,
        style = style.copy(fontSize = PEEK_TEXT, fontWeight = FontWeight.SemiBold),
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        maxLines = 1,
        constraints = Constraints(maxWidth = (zone.height.dp - PEEK_PAD * 2).toPx().toInt().coerceAtLeast(0)),
    )

/** Полоса запрета (шаг 5.28): своё место в стопке слева, штриховка на поверхности, рамка цвета запрета, подпись сверху вниз. */
private fun DrawScope.drawPeek(zone: ZoneInfo, info: CalendarZone, label: TextLayoutResult, colors: PersonalkaColors) {
    val left = (Dimens.blockInset + ZONE_PEEK * zone.stack).toPx()
    val area = Rect(left, zone.y.dp.toPx() + 1.dp.toPx(), left + RESTRICTION_STRIP.toPx(), (zone.y + zone.height).dp.toPx() - 1.dp.toPx())
    if (area.height <= 0f) return
    val radius = CornerRadius(5.dp.toPx())
    val ink = restrictionInk(info, colors)
    drawRoundRect(colors.surface, area.topLeft, area.size, radius)
    hatch(area, lerp(colors.surface, ink, HATCH_PLACE), Dimens.hatchStroke.toPx(), Dimens.hatchStep.toPx())
    drawRoundRect(ink, area.topLeft, area.size, radius, style = Stroke(width = 1.dp.toPx()))
    if (label.size.width == 0) return
    val cx = area.center.x
    val top = area.top + PEEK_PAD.toPx()
    // Сверху вниз: текст повёрнут на 90° по часовой, начало — у верха запрета.
    rotate(90f, pivot = Offset(cx, top)) {
        drawRoundRect(colors.surface.copy(alpha = 0.85f), Offset(cx - 2.dp.toPx(), top - label.size.height / 2f), Size(label.size.width + 4.dp.toPx(), label.size.height.toFloat()), CornerRadius(3.dp.toPx()))
        drawText(label, color = restrictionText(info, colors), topLeft = Offset(cx, top - label.size.height / 2f))
    }
}

/** Личное дело или дорога блоком (шаги 5.28, 5.30). */
private fun DrawScope.drawZoneBlock(zb: ZoneBlockInfo, info: CalendarZone, measurer: TextMeasurer, styles: BlockStyles, colors: PersonalkaColors) {
    // Шаг 5.30 («Минимум цвета»): дело — плоское (без тени и рамки), серое, цвет дела — полоса слева; дорога —
    // то же бледнее; у «можно ставить» — пометка во второй строке.
    val gap = BLOCK_GAP.toPx()
    val rect = Rect(zb.x.dp.toPx() + gap, zb.y.dp.toPx() + gap, (zb.x + zb.width).dp.toPx() - gap, (zb.y + zb.height).dp.toPx() - gap)
    if (rect.width <= 0f || rect.height <= 0f) return
    val corner = CornerRadius(BLOCK_RADIUS.toPx())
    val g = PlaceGradient.of(info.color, info.color2)
    val tone = g.from.tone(colors.isDark)
    val travel = zb.kind == ZoneKind.TRAVEL
    val alpha = if (travel) TRAVEL_ALPHA else 1f
    val shape = Path().apply { addRoundRect(RoundRect(rect, cornerRadius = corner)) }
    clipPath(shape) {
        drawRect(colors.surfaceAlt.copy(alpha = alpha), rect.topLeft, rect.size)
        drawRect(
            Brush.verticalGradient(listOf(g.from.tone(colors.isDark).stripe, g.to.tone(colors.isDark).stripe).map { it.copy(alpha = alpha) }, startY = rect.top, endY = rect.bottom),
            rect.topLeft,
            Size(PLACE_STRIPE.toPx(), rect.height),
        )
    }
    val ink = if (travel) colors.textMuted else tone.text
    val width = (rect.width - TEXT_START.toPx() - TEXT_END.toPx()).toInt().coerceAtLeast(0)
    val title = measurer.measure(zb.name, if (travel) styles.meta else styles.name, overflow = TextOverflow.Ellipsis, softWrap = false, maxLines = 1, constraints = Constraints(maxWidth = width))
    var y = rect.top + TEXT_TOP.toPx()
    if (y + title.size.height > rect.bottom) return
    drawText(title, color = ink, topLeft = Offset(rect.left + TEXT_START.toPx(), y))
    if (travel) return
    y += title.size.height
    val note = (if (info.free) PersonalFormat.FREE_NOTE + " · " else "") + zb.note
    val meta = measurer.measure(note, styles.meta, overflow = TextOverflow.Ellipsis, softWrap = false, maxLines = 1, constraints = Constraints(maxWidth = width))
    if (y + meta.size.height <= rect.bottom) drawText(meta, color = colors.textMuted, topLeft = Offset(rect.left + TEXT_START.toPx(), y))
}

/** Заливка блока тренировки: светлее сетки (шаг 5.30а) — днём белая, ночью поверхность на 9 % к белому. */
private fun blockFill(colors: PersonalkaColors): Color = if (colors.isDark) lerp(colors.surface, Color.White, 0.09f) else Color.White

/** Полоса цвета места или дела слева у блока (шаг 5.30). */
private val PLACE_STRIPE = 6.dp

/** Дорога — бледнее дела (шаг 5.30). */
private const val TRAVEL_ALPHA = 0.55f

private fun DrawScope.measureLabel(measurer: TextMeasurer, zone: ZoneInfo, style: TextStyle): TextLayoutResult {
    val room = when (zone.kind) {
        ZoneKind.DUTY, ZoneKind.PERSONAL, ZoneKind.TRAVEL -> Dimens.blockInset * 2 + LABEL_END
        ZoneKind.RESTRICTION, ZoneKind.REMINDER -> LABEL_START + LABEL_PAD * 2 + Dimens.blockInset
    }
    return measurer.measure(
        text = zone.label,
        style = style,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        maxLines = 1,
        constraints = Constraints(maxWidth = (size.width - room.toPx()).toInt().coerceAtLeast(0)),
    )
}

/** Время вне рабочего графика (шаг 5.10д): чуть темнее сетки; блоки и зоны рисуются поверх. */
private fun DrawScope.drawOffHours(off: List<IntRange>, hours: GridHours, hourDp: Float, colors: PersonalkaColors) {
    if (off.isEmpty()) return
    val hourPx = hourDp.dp.toPx()
    val tint = colors.text.copy(alpha = OFF_TINT)
    off.forEach { range ->
        val from = ((range.first - hours.startMinute) * hourPx / 60f).coerceIn(0f, size.height)
        val to = ((range.last + 1 - hours.startMinute) * hourPx / 60f).coerceIn(0f, size.height)
        if (to > from) drawRect(tint, Offset(0f, from), Size(size.width, to - from))
    }
}

/** Фон дня: приглушённое прошлое — только фон, блоки сохраняют цвета. */
private fun DrawScope.drawBackground(date: LocalDate, hours: GridHours, hourDp: Float, now: LocalDateTime, colors: PersonalkaColors) {
    val hourPx = hourDp.dp.toPx()
    val past = when {
        date < now.date -> size.height
        date > now.date -> 0f
        else -> ((ClubTime.minuteOfDay(now) - hours.startMinute) * hourPx / 60f).coerceIn(0f, size.height)
    }
    if (past > 0f) drawRect(colors.pastTint, size = Size(size.width, past))
}

/**
 * Зоны во всю ширину дня (ТЗ 5.3): дежурство — сплошной фон цвета своего типа на 20 %, запрет — штриховка 45°
 * линиями 1,5 dp через 8 dp цветом своего места, «Все места» — цветом текста (шаг 5.3ю). Затем полоски 4 dp у левого
 * края, каждой зоне своя: дежурство — сплошная полоса типа, запрет — частая штриховка цветом места. Зоны идут
 * в порядке рисования: дежурства под запретами.
 */
private fun DrawScope.drawZones(zones: List<ZoneInfo>, byId: Map<Pair<ZoneKind, String>, CalendarZone>, colors: PersonalkaColors) {
    fun rect(zone: ZoneInfo, left: Float, right: Float) = Rect(left, zone.y.dp.toPx(), right, (zone.y + zone.height).dp.toPx())
    fun place(zone: ZoneInfo) = PlaceColor.of(byId[zone.kind to zone.id]?.color)
    zones.forEach { zone ->
        val area = rect(zone, 0f, size.width)
        when (zone.kind) {
            // Шаг 5.16: дежурство — переливом своих цветов (свой цвет дежурства или цвета места) на 20 %.
            ZoneKind.DUTY -> {
                val info = byId[zone.kind to zone.id]
                val g = PlaceGradient.of(info?.color, info?.color2)
                if (g.single) {
                    drawRect(dutyFill(g.from, colors), area.topLeft, area.size)
                } else {
                    drawRect(Brush.linearGradient(listOf(dutyFill(g.from, colors), dutyFill(g.to, colors)), start = area.topLeft, end = Offset(area.right, area.top + area.width * 0.47f)), area.topLeft, area.size)
                }
            }
            // Шаг 5.13б: запрет — вдавленный (уровень −1): углубление с тенью сверху, штриховка — на его дне.
            ZoneKind.RESTRICTION -> {
                val info = byId[zone.kind to zone.id]
                drawInset(area, colors)
                val fill = lerp(colors.inset, restrictionInk(info, colors), if (isAllPlaces(info)) HATCH_ALL else HATCH_PLACE)
                hatch(area, fill, Dimens.hatchStroke.toPx(), Dimens.hatchStep.toPx())
            }
            // Личное дело (шаг 5.10е): заливка цвета личных дел; «можно ставить» — вдвое бледнее.
            // Шаг 5.14д: личное дело и дорога — вдавленные, как запреты; заливка дела — переливом его цветов (5.14е).
            // Шаг 5.28: личное и дорога — блоками в раскладке ([drawZoneBlock]), фона во всю ширину у них нет.
            ZoneKind.PERSONAL -> if (BLOCKS_INSTEAD) Unit else {
                val info = byId[zone.kind to zone.id]
                val free = info?.free == true
                drawInset(area, colors)
                val g = PlaceGradient.of(info?.color, info?.color2)
                val a = if (free) PERSONAL_FREE else PERSONAL_FILL
                val ends = listOf(g.from, g.to).map { lerp(colors.inset, it.tone(colors.isDark).stripe, a) }
                drawRect(Brush.linearGradient(ends, start = area.topLeft, end = Offset(area.right, area.top + area.width * 0.47f)), area.topLeft, area.size)
            }
            ZoneKind.TRAVEL -> if (BLOCKS_INSTEAD) Unit else {
                drawInset(area, colors)
                hatch(area, lerp(colors.inset, place(zone).tone(colors.isDark).stripe, HATCH_PLACE), Dimens.hatchStroke.toPx(), Dimens.hatchStep.toPx())
            }
            // Напоминание (шаг 5.10ж): черта во всю ширину в его время.
            ZoneKind.REMINDER -> drawLine(place(zone).tone(colors.isDark).stripe, area.topLeft, Offset(area.right, area.top), REMINDER_LINE.toPx())
        }
    }
    val strip = Dimens.zoneStrip.toPx()
    zones.forEach { zone ->
        val area = rect(zone, zone.lane * strip, (zone.lane + 1) * strip)
        when (zone.kind) {
            ZoneKind.DUTY -> drawRect(place(zone).tone(colors.isDark).stripe, area.topLeft, area.size)
            ZoneKind.PERSONAL -> Unit
            ZoneKind.RESTRICTION -> {
                val info = byId[zone.kind to zone.id]
                val ink = restrictionInk(info, colors)
                val stroke = if (isAllPlaces(info)) STRIP_HATCH_STROKE_ALL else STRIP_HATCH_STROKE
                hatch(area, ink, stroke.toPx(), STRIP_HATCH_STEP.toPx())
                val edge = STRIP_EDGE.toPx()
                drawRect(ink, Offset(area.right - edge, area.top), Size(edge, area.height))
            }
            ZoneKind.TRAVEL, ZoneKind.REMINDER -> Unit
        }
    }
}

/** Дно вдавленного уровня в сетке: заливка [PersonalkaColors.inset], тень 6 dp внутри по верху, светлая черта снизу. */
private fun DrawScope.drawInset(area: Rect, colors: PersonalkaColors) {
    if (area.width <= 0f || area.height <= 0f) return
    drawRect(colors.inset, area.topLeft, area.size)
    val shade = if (colors.isDark) Color.Black.copy(alpha = 0.6f) else Color(0xFF15171A).copy(alpha = 0.16f)
    val depth = minOf(6.dp.toPx(), area.height)
    drawRect(Brush.verticalGradient(listOf(shade, Color.Transparent), startY = area.top, endY = area.top + depth), area.topLeft, Size(area.width, depth))
    val line = 1.dp.toPx()
    if (area.height > line) drawRect(Color.White.copy(alpha = if (colors.isDark) 0.06f else 0.9f), Offset(area.left, area.bottom - line), Size(area.width, line))
}

/** Запрет на все места — или место не найдено: рисуется без цвета места (шаг 5.3ю). */
private fun isAllPlaces(info: CalendarZone?): Boolean = info == null || info.allPlaces || info.color.isEmpty()

/** Цвет полоски запрета: полоса места; у «Все места» — цвет текста (графит в светлой теме, кремовый в тёмной). */
private fun restrictionInk(info: CalendarZone?, colors: PersonalkaColors): Color =
    if (isAllPlaces(info)) colors.text else PlaceColor.of(info?.color).tone(colors.isDark).stripe

/** Цвет подписи запрета на плашке: текст места (не ниже 4,5 : 1 к сетке), у «Все места» — цвет текста. */
private fun restrictionText(info: CalendarZone?, colors: PersonalkaColors): Color =
    if (isAllPlaces(info)) colors.text else PlaceColor.of(info?.color).tone(colors.isDark).text

/**
 * Штриховка «/» под 45°: линии [stroke] через [step] по перпендикуляру. Линии — x + y = const от края колонки,
 * поэтому у соседних зон они продолжают друг друга.
 */
private fun DrawScope.hatch(area: Rect, color: Color, stroke: Float, step: Float) {
    if (area.width <= 0f || area.height <= 0f) return
    val period = step * sqrt(2f)
    clipRect(area.left, area.top, area.right, area.bottom) {
        var c = floor((area.left + area.top) / period) * period
        val last = area.right + area.bottom + period
        while (c < last) {
            // Концы с запасом на толщину: срез линии под 45° не оставляет зазоров у краёв зоны.
            drawLine(color, Offset(c - area.bottom - stroke, area.bottom + stroke), Offset(c - area.top + stroke, area.top - stroke), stroke)
            c += period
        }
    }
}

/** Подпись зоны вверху, под тренировками: «Дежурство · ББ» справа, «ДБ · групповая тренировка» слева на плашке. */
private fun DrawScope.drawZoneLabel(zone: ZoneInfo, info: CalendarZone, label: TextLayoutResult, colors: PersonalkaColors) {
    val top = zone.y.dp.toPx() + LABEL_TOP.toPx() + zone.labelRow * LABEL_ROW.toPx()
    if (zone.label.isEmpty() || top + label.size.height > (zone.y + zone.height).dp.toPx()) return
    // Шаг 5.28: дело и дорога подписаны в своём блоке, запрет с полосой — на полосе.
    if (zone.kind == ZoneKind.PERSONAL || zone.kind == ZoneKind.TRAVEL || (zone.kind == ZoneKind.RESTRICTION && zone.stack >= 0)) return
    when (zone.kind) {
        ZoneKind.DUTY, ZoneKind.PERSONAL, ZoneKind.TRAVEL -> {
            val text = PlaceColor.of(info.color).tone(colors.isDark).text
            drawText(label, color = text, topLeft = Offset(size.width - LABEL_END.toPx() - label.size.width, top))
        }
        ZoneKind.REMINDER -> {
            val pad = LABEL_PAD.toPx()
            val left = LABEL_START.toPx()
            val tone = PlaceColor.of(info.color).tone(colors.isDark)
            drawRoundRect(
                tone.block(2),
                topLeft = Offset(left, top),
                size = Size(label.size.width + pad * 2, label.size.height.toFloat()),
                cornerRadius = CornerRadius(LABEL_RADIUS.toPx()),
            )
            drawText(label, color = tone.text, topLeft = Offset(left + pad, top))
        }
        ZoneKind.RESTRICTION -> {
            val pad = LABEL_PAD.toPx()
            val left = LABEL_START.toPx()
            drawRoundRect(
                colors.surface,
                topLeft = Offset(left, top),
                size = Size(label.size.width + pad * 2, label.size.height.toFloat()),
                cornerRadius = CornerRadius(LABEL_RADIUS.toPx()),
            )
            drawText(label, color = restrictionText(info, colors), topLeft = Offset(left + pad, top))
        }
    }
}

/** Линии каждый час и пунктир на получасе — над зонами, под тренировками; [divider] — линия между днями справа. */
private fun DrawScope.drawLines(hours: GridHours, hourDp: Float, colors: PersonalkaColors, divider: Boolean) {
    val hourPx = hourDp.dp.toPx()
    val stroke = 1.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
    for (i in 0..hours.count) {
        val y = i * hourPx + stroke / 2
        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), stroke)
        if (i < hours.count) {
            val half = y + hourPx / 2
            drawLine(colors.divider, Offset(0f, half), Offset(size.width, half), stroke, pathEffect = dash)
        }
    }
    if (divider) drawLine(colors.divider, Offset(size.width - stroke / 2, 0f), Offset(size.width - stroke / 2, size.height), stroke)
}

/**
 * Блок (ТЗ 5.3; шаг 5.30 «Минимум цвета»): уровень «сверху» — поверхность с мягкой тенью, цвет места — полоса
 * слева переливом ([PlaceGradient]), текст обычный. Отменённая — пустой пунктирный контур, зачёркнутая.
 */
private fun DrawScope.drawBlock(block: BlockInfo, training: CalendarTraining, text: BlockText, icons: BadgeIcons, colors: PersonalkaColors) {
    val gap = BLOCK_GAP.toPx()
    val rect = Rect(
        left = block.x.dp.toPx() + gap,
        top = block.y.dp.toPx() + gap,
        right = (block.x + block.width).dp.toPx() - gap,
        bottom = (block.y + block.height).dp.toPx() - gap,
    )
    if (rect.width <= 0f || rect.height <= 0f) return
    val gradient = PlaceGradient.of(training.color, training.color2)
    // Шаг 5.30 (решение Дмитрия 21.11.2026, «Минимум цвета»): блок — поверхность «сверху», цвет места — только
    // полоса слева (перелив сверху вниз); текст — обычный. Отменённая — пустой пунктирный контур на заднем плане.
    val stripeFrom = gradient.from.tone(colors.isDark).stripe
    val stripeTo = gradient.to.tone(colors.isDark).stripe
    val ink = if (training.cancelled) colors.textMuted else colors.text
    val whoTone = block.whoKind?.let { whoTone(it, colors.isDark) }
    val corner = CornerRadius(BLOCK_RADIUS.toPx())
    if (!training.cancelled) drawBlockShadow(rect, corner, colors)
    val shape = Path().apply { addRoundRect(RoundRect(rect, cornerRadius = corner)) }
    clipPath(shape) {
        if (training.cancelled) {
            val w = 1.dp.toPx()
            drawRoundRect(
                color = colors.outline,
                topLeft = Offset(rect.left + w / 2, rect.top + w / 2),
                size = Size(rect.width - w, rect.height - w),
                cornerRadius = CornerRadius(corner.x - w / 2),
                style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
            )
        } else {
            // Шаг 5.30а (Дмитрий 21.11.2026: «блоки того же цвета, что фон, сливаются»): блок светлее сетки —
            // днём белый, ночью поверхность на ступень светлее.
            drawRect(blockFill(colors), rect.topLeft, rect.size)
            drawRect(Brush.verticalGradient(listOf(stripeFrom, stripeTo), startY = rect.top, endY = rect.bottom), rect.topLeft, Size(PLACE_STRIPE.toPx(), rect.height))
        }
        val left = rect.left + TEXT_START.toPx()
        var y = rect.top + TEXT_TOP.toPx()
        val line = text.name.first().size.height.toFloat()
        // Зачёркивание — явно и у живой тренировки (шаг 5.49б): измеритель текста кэширует раскладку без учёта
        // зачёркивания, и на Android «09:00» живой тренировки рисовалось зачёркнутым, если под ней лежала
        // отменённая в то же время (Paint абзаца из кэша помнил зачёркивание, а `null` его не снимает).
        val strike = if (training.cancelled) TextDecoration.LineThrough else TextDecoration.None
        text.name.forEach {
            drawText(it, color = ink, topLeft = Offset(left, y), textDecoration = strike)
            y += line
        }
        if (text.inline) {
            text.meta.forEach { drawMeta(it, left + text.name.first().size.width + TAG_GAP.toPx(), rect.top + TEXT_TOP.toPx(), line, ink, whoTone, colors, block.reliabilityLevel, strike) }
        } else {
            text.meta.forEach {
                drawMeta(it, left, y, line, ink, whoTone, colors, block.reliabilityLevel, strike)
                y += line
            }
        }
        // Шаг 5.27: под тренировкой — последней строкой: значок (запрет — красный «нельзя», дело, напоминание,
        // дорога) и подпись; в блоке в одну строку — только значки, справа, перед значками блока.
        if (block.under.isNotEmpty()) {
            val size = UNDER_ICON.toPx()
            if (text.under.isNotEmpty()) {
                val rowTop = if (text.inline) rect.top + TEXT_TOP.toPx() + line else y
                var x = left
                text.under.forEach { (kind, label) ->
                    val (painter, tint) = underIcon(kind, icons, colors)
                    translate(x, rowTop + (line - size) / 2) { with(painter) { draw(Size(size, size), colorFilter = ColorFilter.tint(tint)) } }
                    x += size + UNDER_ICON_GAP.toPx()
                    drawText(label, color = ink, topLeft = Offset(x, rowTop + (line - label.size.height) / 2))
                    x += label.size.width
                }
            } else {
                val kinds = block.under.map { it.first }.distinct()
                var x = rect.right - BADGE_EDGE.toPx() - block.badges.size * (Dimens.badge.toPx() + BADGE_GAP.toPx()) - kinds.size * (size + UNDER_ICON_GAP.toPx())
                kinds.forEach { kind ->
                    val (painter, tint) = underIcon(kind, icons, colors)
                    translate(x, rect.top + TEXT_TOP.toPx() + (line - size) / 2) { with(painter) { draw(Size(size, size), colorFilter = ColorFilter.tint(tint)) } }
                    x += size + UNDER_ICON_GAP.toPx()
                }
            }
        }
        drawBadges(block.badges, rect, icons, colors)
    }
}

/**
 * Строка «время и плашки» с левым краем [x] и верхом строки [y] высотой [line]: плашки — по середине строки.
 * Плашка «кто ведёт» — сплошная, своим цветом на каждый случай [who] (шаг 3.9п): своя один, своя вдвоём, группа
 * коллеги, ведёт коллега.
 */
private fun DrawScope.drawMeta(
    meta: MetaLine,
    x: Float,
    y: Float,
    line: Float,
    ink: Color,
    who: WhoTone?,
    colors: PersonalkaColors,
    level: ReliabilityLevel?,
    strike: TextDecoration = TextDecoration.None,
) {
    var left = x
    val gap = TAG_GAP.toPx()
    if (meta.who != null && who != null) {
        val tag = meta.who
        val width = tag.size.width + TAG_PAD_X.toPx() * 2
        val height = tag.size.height + TAG_PAD_Y.toPx() * 2
        val top = y + (line - height) / 2
        drawRoundRect(color = who.fill, topLeft = Offset(left, top), size = Size(width, height), cornerRadius = CornerRadius(TAG_RADIUS.toPx()))
        drawText(tag, color = who.text, topLeft = Offset(left + TAG_PAD_X.toPx(), top + TAG_PAD_Y.toPx()))
        left += width + gap
    }
    meta.time?.let {
        drawText(it, color = ink, topLeft = Offset(left, y + (line - it.size.height) / 2), textDecoration = strike)
        left += it.size.width + gap
    }
    val padX = TAG_PAD_X.toPx()
    val padY = TAG_PAD_Y.toPx()
    meta.tags.forEach { tag ->
        val width = tag.size.width + padX * 2
        val height = tag.size.height + padY * 2
        val top = y + (line - height) / 2
        drawRoundRect(
            color = colors.surface.copy(alpha = TAG_ALPHA),
            topLeft = Offset(left, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(TAG_RADIUS.toPx()),
        )
        drawText(tag, color = ink, topLeft = Offset(left + padX, top + padY))
        left += width + gap
    }
    meta.rel?.let { tag ->
        // Надёжность — сплошной плашкой цвета уровня, как в карточках.
        val (fill, text) = reliabilityTone(level, colors)
        val width = tag.size.width + padX * 2
        val height = tag.size.height + padY * 2
        val top = y + (line - height) / 2
        drawRoundRect(color = fill, topLeft = Offset(left, top), size = Size(width, height), cornerRadius = CornerRadius(TAG_RADIUS.toPx()))
        drawText(tag, color = text, topLeft = Offset(left + padX, top + padY))
    }
}

/** Призрак на старом месте перетаскиваемого блока: пунктир 1,5 dp цвета рамок (макет «Перенос на другой день»). */
private fun DrawScope.drawGhost(block: BlockInfo, colors: PersonalkaColors) {
    val stroke = GHOST_STROKE.toPx()
    val inset = BLOCK_GAP.toPx() + stroke / 2
    val width = block.width.dp.toPx() - inset * 2
    val height = block.height.dp.toPx() - inset * 2
    if (width <= 0f || height <= 0f) return
    val dash = PathEffect.dashPathEffect(floatArrayOf(GHOST_DASH.toPx(), GHOST_DASH.toPx()))
    drawRoundRect(
        color = colors.outline,
        topLeft = Offset(block.x.dp.toPx() + inset, block.y.dp.toPx() + inset),
        size = Size(width, height),
        cornerRadius = CornerRadius(BLOCK_RADIUS.toPx()),
        style = Stroke(width = stroke, pathEffect = dash),
    )
}

/**
 * Пунктирный блок новой тренировки: заливка фона карточек и пунктир 2 dp цвета текста — виден на любой зоне и любом
 * блоке под ним (ТЗ 5.3, 10.4: графика не ниже 3 : 1).
 */
private fun DrawScope.drawNewBlock(block: BlockInfo, colors: PersonalkaColors) {
    val stroke = SELECTED_STROKE.toPx()
    val inset = BLOCK_GAP.toPx() + stroke / 2
    val width = block.width.dp.toPx() - inset * 2
    val height = block.height.dp.toPx() - inset * 2
    if (width <= 0f || height <= 0f) return
    val topLeft = Offset(block.x.dp.toPx() + inset, block.y.dp.toPx() + inset)
    val corner = CornerRadius(BLOCK_RADIUS.toPx())
    drawRoundRect(color = colors.surface, topLeft = topLeft, size = Size(width, height), cornerRadius = corner)
    val dash = PathEffect.dashPathEffect(floatArrayOf(NEW_DASH.toPx(), NEW_DASH.toPx()))
    drawRoundRect(
        color = colors.text,
        topLeft = topLeft,
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = stroke, pathEffect = dash),
    )
}

/** Блок под пальцем и с открытым меню — обводка 2 dp цвета текста по его краю (макет «Удержание на тренировке»). */
private fun DrawScope.drawSelected(block: BlockInfo, colors: PersonalkaColors) {
    val stroke = SELECTED_STROKE.toPx()
    val width = block.width.dp.toPx() - stroke
    val height = block.height.dp.toPx() - stroke
    if (width <= 0f || height <= 0f) return
    drawRoundRect(
        color = colors.text,
        topLeft = Offset(block.x.dp.toPx() + stroke / 2, block.y.dp.toPx() + stroke / 2),
        size = Size(width, height),
        cornerRadius = CornerRadius((BLOCK_RADIUS + BLOCK_GAP).toPx()),
        style = Stroke(width = stroke),
    )
}

/**
 * Значки в правом верхнем углу (ТЗ 5.3) слева направо по важности, в кружках 16 dp цвета фона: «₽» янтарный,
 * треугольник фиолетовый, точка дневника оранжевая, торт основным цветом, «слои» серые, галочка зелёная.
 */
private fun DrawScope.drawBadges(badges: List<CalendarBadge>, rect: Rect, icons: BadgeIcons, colors: PersonalkaColors) {
    if (badges.isEmpty()) return
    val badge = Dimens.badge.toPx()
    val gap = BADGE_GAP.toPx()
    val icon = BADGE_ICON.toPx()
    var left = rect.right - BADGE_EDGE.toPx() - badges.size * badge - (badges.size - 1) * gap
    val top = rect.top + BADGE_EDGE.toPx()
    badges.forEach { kind ->
        val center = Offset(left + badge / 2, top + badge / 2)
        drawCircle(colors.surface, radius = badge / 2, center = center)
        val (painter, tint) = when (kind) {
            CalendarBadge.CHARGED -> icons.ruble to colors.charged
            CalendarBadge.OVER_RESTRICTION -> icons.warning to colors.over
            CalendarBadge.NO_DIARY -> null to colors.accentGraphic
            CalendarBadge.BIRTHDAY -> icons.cake to colors.primary
            CalendarBadge.OVER_DUTY -> icons.layers to colors.textMuted
            CalendarBadge.DONE -> icons.check to colors.done
        }
        if (painter == null) {
            drawCircle(tint, radius = BADGE_DOT.toPx() / 2, center = center)
        } else {
            translate(center.x - icon / 2, center.y - icon / 2) {
                with(painter) { draw(Size(icon, icon), colorFilter = ColorFilter.tint(tint)) }
            }
        }
        left += badge + gap
    }
}

/** Метка «+N»: нейтральная плашка в последней колонке кластера, по нажатию — список скрытых. */
private fun DrawScope.drawMore(more: MoreInfo, measurer: TextMeasurer, style: TextStyle, colors: PersonalkaColors) {
    val gap = BLOCK_GAP.toPx()
    val rect = Rect(
        left = more.x.dp.toPx() + gap,
        top = more.y.dp.toPx() + gap,
        right = (more.x + more.width).dp.toPx() - gap,
        bottom = (more.y + more.height).dp.toPx() - gap,
    )
    if (rect.width <= 0f || rect.height <= 0f) return
    drawRoundRect(colors.surfaceAlt, rect.topLeft, rect.size, CornerRadius(BLOCK_RADIUS.toPx()))
    val label = measurer.measure(more.label, style, maxLines = 1, softWrap = false)
    // По центру плашки, а у длинной — по центру её первых 48 dp: метка рядом с началом скрытых.
    val area = minOf(rect.height, Dimens.touch.toPx())
    drawText(label, color = colors.text, topLeft = Offset(rect.center.x - label.size.width / 2f, rect.top + (area - label.size.height) / 2f))
}

/**
 * Тень блока на уровне «сверху» (шаг 5.13б): три полупрозрачных скруглённых слоя со сдвигом вниз — мягкий край
 * без размытия, одинаково на Android, iPhone и в тестах.
 */
private fun DrawScope.drawBlockShadow(rect: Rect, corner: CornerRadius, colors: PersonalkaColors) {
    val base = if (colors.isDark) Color.Black else Color(0xFF15171A)
    val alphas = if (colors.isDark) floatArrayOf(0.28f, 0.16f, 0.08f) else floatArrayOf(0.14f, 0.08f, 0.04f)
    alphas.forEachIndexed { i, a ->
        val d = (i + 1).dp.toPx()
        drawRoundRect(
            base.copy(alpha = a),
            topLeft = Offset(rect.left - d / 2, rect.top + d),
            size = Size(rect.width + d, rect.height),
            cornerRadius = CornerRadius(corner.x + d, corner.y + d),
        )
    }
}

/** Высота «сейчас» от верха сетки, px; `null` — сейчас вне её часов. */
private fun Density.nowY(hours: GridHours, hourDp: Float, now: LocalDateTime): Float? {
    val minute = ClubTime.minuteOfDay(now)
    if (minute < hours.startMinute || minute > hours.endMinute) return null
    return (minute - hours.startMinute) * hourDp.dp.toPx() / 60f
}

private fun nowGlow(colors: PersonalkaColors): Color = colors.accent.copy(alpha = if (colors.isDark) 0.30f else 0.22f)

/** Линия «сейчас» — коралловая с мягким свечением, поверх тренировок (ТЗ 5.3, шаг 5.13б). Точка — [NowDot]. */
private fun DrawScope.drawNow(hours: GridHours, hourDp: Float, now: LocalDateTime, colors: PersonalkaColors) {
    val y = nowY(hours, hourDp, now) ?: return
    drawLine(nowGlow(colors), Offset(0f, y), Offset(size.width, y), NOW_GLOW.toPx())
    drawLine(colors.accentGraphic, Offset(0f, y), Offset(size.width, y), Dimens.nowLine.toPx())
}

/**
 * Точка в начале линии «сейчас» (шаг 5.60). Лежит на границе со шкалой времени, поверх неё: внутри колонки дня её
 * свечение срезал край. [start] — левый край сегодняшней колонки, dp от левого края дней, [width] — ширина всех колонок.
 * При листании гаснет у краёв, а не едет по шкале.
 */
@Composable
private fun NowDot(hours: GridHours, hourDp: Float, now: LocalDateTime, scrollPx: () -> Float, width: Float, start: () -> Float) {
    val colors = PersonalkaTheme.colors
    Canvas(Modifier.fillMaxSize()) {
        val x = start()
        val fade = Dimens.nowDot.value
        val alpha = minOf(1f + x / fade, (width - x) / fade).coerceIn(0f, 1f)
        val y = nowY(hours, hourDp, now)
        if (alpha == 0f || y == null) return@Canvas
        val center = Offset(x.dp.toPx(), y - scrollPx())
        val dot = Dimens.nowDot.toPx()
        val glow = nowGlow(colors)
        drawCircle(glow, radius = dot, center = center, alpha = alpha)
        drawCircle(colors.accent, radius = dot / 2, center = center, alpha = alpha)
    }
}
