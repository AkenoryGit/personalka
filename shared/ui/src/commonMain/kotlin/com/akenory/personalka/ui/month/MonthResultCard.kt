package com.akenory.personalka.ui.month

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.akenory.personalka.data.report.ReportRepository
import com.akenory.personalka.domain.format.MonthResultFormat
import com.akenory.personalka.domain.format.MonthTile
import com.akenory.personalka.domain.format.RuText
import com.akenory.personalka.domain.report.MonthResult
import com.akenory.personalka.ui.components.LocalMotion
import com.akenory.personalka.ui.components.TyulyaWave
import com.akenory.personalka.ui.components.done
import com.akenory.personalka.ui.components.pressScale
import com.akenory.personalka.ui.components.rememberAppear
import com.akenory.personalka.ui.components.swallowTaps
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.settings.PlatformFiles
import com.akenory.personalka.ui.theme.AuroraColors
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.Motion
import com.akenory.personalka.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.math.min

internal const val MONTH_CARD_TAG = "month-card"
internal const val MONTH_CLOSE_TAG = "month-card-close"
internal const val MONTH_SHARE_TAG = "month-card-share"

/**
 * Карточка месяца (ТЗ 5.22, шаг 5.55, макет `new-screens/`, экран 3): месяц одним взглядом, без сумм и имён. Тёмный лист
 * начинается под строкой состояния — её значки остаются на фоне темы и читаются в обеих. «Поделиться» отправляет
 * картинку: у неё своя раскладка ([MonthPicture]), одинаковая на любом телефоне.
 *
 * [where] — где открыть итог снова, когда он ушёл с «Главной»; из «Зарплаты» и «Отчётов» — `null`.
 */
@Composable
internal fun MonthResultScreen(
    month: YearMonth,
    today: LocalDate,
    reports: ReportRepository,
    files: PlatformFiles?,
    where: String?,
    onClose: () -> Unit,
) {
    val loaded by remember(reports, month, today) { reports.monthResult(month, today) }.collectAsState(initial = null)
    val result = loaded?.takeIf { it.month == month }
    val appear = rememberAppear()
    val scope = rememberCoroutineScope()
    val picture = rememberGraphicsLayer()
    var sharing by remember { mutableStateOf(false) }
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val direction = LocalLayoutDirection.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = safe.calculateTopPadding())
            .graphicsLayer {
                val p = appear()
                alpha = p
                translationY = RISE.toPx() * (1f - p)
            }
            .clip(RoundedCornerShape(topStart = CORNER, topEnd = CORNER))
            .background(NIGHT)
            .swallowTaps()
            .semantics { paneTitle = MonthResultFormat.TITLE }
            .testTag(MONTH_CARD_TAG)
            .padding(start = safe.calculateStartPadding(direction), end = safe.calculateEndPadding(direction)),
    ) {
        IconButton(onClick = onClose, modifier = Modifier.padding(Dimens.space1).testTag(MONTH_CLOSE_TAG)) {
            Icon(PIcons.Close, contentDescription = MonthResultFormat.CLOSE, tint = LIGHT)
        }
        if (result != null) {
            if (files != null) MonthPicture(result, today, picture)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.space4)
                    .padding(bottom = safe.calculateBottomPadding() + Dimens.space6),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.space4),
            ) {
                Column(
                    Modifier
                        .widthIn(max = CARD_WIDTH)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(CORNER))
                        .aurora()
                        .padding(Dimens.space5)
                        // TalkBack читает карточку одной фразой, а не числами вразбивку.
                        .clearAndSetSemantics { contentDescription = MonthResultFormat.spoken(result, today) },
                ) {
                    LimitedFont { CardContent(result, today, result.planPercent, live = true) }
                }
                if (files != null) {
                    LightButton(
                        MonthResultFormat.SHARE,
                        onClick = {
                            if (!sharing) {
                                sharing = true
                                scope.launch {
                                    try {
                                        files.shareImage(MonthResultFormat.fileName(month), picture.toImageBitmap())
                                    } finally {
                                        sharing = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.widthIn(max = CARD_WIDTH).fillMaxWidth().testTag(MONTH_SHARE_TAG),
                    )
                }
                val note = if (files != null) MonthResultFormat.shareNote(where) else where?.let(MonthResultFormat::stays)
                if (note != null) {
                    Text(note, Modifier.widthIn(max = CARD_WIDTH), style = MaterialTheme.typography.bodySmall, color = MUTED, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/**
 * Картинка для «Поделиться»: 1080 × 1350 на любом телефоне — своя плотность и обычный размер шрифта. На экране её не
 * видно: содержимое записывается в [layer]. План на ней — только выполненный.
 */
@Composable
private fun MonthPicture(result: MonthResult, today: LocalDate, layer: GraphicsLayer) {
    CompositionLocalProvider(LocalDensity provides Density(PICTURE_DENSITY, fontScale = 1f), LocalMotion provides false) {
        Column(
            Modifier
                .clearAndSetSemantics {}
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints.fixed(PICTURE_WIDTH, PICTURE_HEIGHT))
                    layout(0, 0) { placeable.place(0, 0) }
                }
                .drawWithContent { layer.record { this@drawWithContent.drawContent() } }
                .aurora()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CardContent(result, today, result.planPercent?.takeIf { it >= MonthResultFormat.FULL }, live = false)
        }
    }
}

/** Содержимое карточки и картинки. [live] — карточка на экране: Тюля машет, полоса плана подъезжает. */
@Composable
private fun CardContent(result: MonthResult, today: LocalDate, percent: Int?, live: Boolean) {
    val gap = if (live) Dimens.space4 else 0.dp
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(MonthResultFormat.TITLE, style = MaterialTheme.typography.bodyLarge, color = SOFT)
            Text(
                MonthResultFormat.title(result.month, today),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }
        TyulyaWave(Modifier.width(100.dp), hello = live)
    }
    // Число и так огромное — с крупным шрифтом телефона не растёт; подпись, которой мало места рядом, уходит под него.
    val (big, line) = with(LocalDensity.current) { 84.dp.toSp() to 90.dp.toSp() }
    FlowRow(Modifier.fillMaxWidth().padding(top = gap / 2), horizontalArrangement = Arrangement.spacedBy(14.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(
            RuText.digits(result.trainings.toLong()),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = big, lineHeight = line, fontWeight = FontWeight.Bold, letterSpacing = (-0.03).em),
            color = Color.White,
            maxLines = 1,
        )
        Text(MonthResultFormat.done(result.trainings), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal, lineHeight = 21.sp), color = Color.White)
    }
    if (percent != null) PlanLine(percent, live, Modifier.padding(top = gap / 2))
    Column(Modifier.padding(top = gap), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MonthResultFormat.tiles(result).chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { ResultTile(it, Modifier.weight(1f).fillMaxHeight().heightIn(min = if (live) 88.dp else 80.dp)) }
            }
        }
    }
    Text(
        MonthResultFormat.APP,
        Modifier.fillMaxWidth().padding(top = gap),
        style = MaterialTheme.typography.labelMedium,
        color = SOFT,
        textAlign = TextAlign.Center,
    )
}

/** Полоса плана: подъезжает вместе с карточкой; дошла до конца — лёгкий отклик под пальцем. */
@Composable
private fun PlanLine(percent: Int, live: Boolean, modifier: Modifier = Modifier) {
    val full = percent >= MonthResultFormat.FULL
    val part = (percent / MonthResultFormat.FULL.toFloat()).coerceIn(0f, 1f)
    val motion = LocalMotion.current
    val haptics = LocalHapticFeedback.current
    val moving = live && motion
    val filled = remember { Animatable(if (moving) 0f else part) }
    LaunchedEffect(part, moving) {
        if (!moving) {
            filled.snapTo(part)
            return@LaunchedEffect
        }
        delay(Motion.MEDIUM.toLong())
        filled.animateTo(part, tween(Motion.LONG, easing = FastOutSlowInEasing))
        if (full) haptics.done()
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.space2)) {
        Box(Modifier.fillMaxWidth().height(12.dp).clip(BAR).background(Color.White.copy(alpha = 0.20f))) {
            if (part > 0f) Box(Modifier.fillMaxWidth(filled.value).fillMaxHeight().clip(BAR).background(MINT))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(MonthResultFormat.plan(percent), style = MaterialTheme.typography.bodyLarge, color = Color.White)
            Text(
                MonthResultFormat.percent(percent),
                style = MaterialTheme.typography.bodyLarge.tabular().copy(fontWeight = FontWeight.SemiBold),
                color = if (full) MINT else Color.White,
            )
        }
    }
}

@Composable
private fun ResultTile(tile: MonthTile, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.12f)).padding(Dimens.space3)) {
        Text(tile.value, style = MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
        Text(tile.label, style = MaterialTheme.typography.bodySmall, color = SOFT)
    }
}

/** Главная кнопка на тёмном листе — светлая: «Сияние» здесь у самой карточки. */
@Composable
private fun LightButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = 52.dp)
            .pressScale(press)
            .clip(RoundedCornerShape(16.dp))
            .background(LIGHT)
            .clickable(press, LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.space4, vertical = Dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space2, Alignment.CenterHorizontally),
    ) {
        Icon(PIcons.Share, contentDescription = null, tint = INK, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = INK)
    }
}

/** Крупный шрифт телефона увеличивает карточку лишь немного: иначе «12 тренировок» в плитке рвётся посреди слова. */
@Composable
private fun LimitedFont(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, min(density.fontScale, MAX_FONT_SCALE)), content = content)
}

/** «Сияние» карточки: общий перелив темы, светлое пятно справа сверху и бирюзовое слева снизу. */
private fun Modifier.aurora(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    drawRect(Brush.linearGradient(AuroraColors, start = Offset(w * 0.1f, 0f), end = Offset(w * 0.9f, h)))
    drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), center = Offset(w * 0.78f, h * 0.06f), radius = w * 0.62f))
    drawRect(Brush.radialGradient(listOf(Color(0xFF3FB7B0).copy(alpha = 0.20f), Color.Transparent), center = Offset(w * 0.10f, h * 0.82f), radius = w * 0.62f))
}

private val NIGHT = Color(0xFF0B1019)
private val LIGHT = Color(0xFFF1EEE7)
private val INK = Color(0xFF15171A)
private val MUTED = Color(0xFFA3A8B4)
private val MINT = Color(0xFF9EF2E2)
private val SOFT = Color.White.copy(alpha = 0.88f)
private val CORNER = 28.dp
private val RISE = 32.dp
private val CARD_WIDTH = 440.dp
private val BAR = RoundedCornerShape(6.dp)
private const val MAX_FONT_SCALE = 1.15f
private const val PICTURE_DENSITY = 2.5f
private const val PICTURE_WIDTH = 1080
private const val PICTURE_HEIGHT = 1350
