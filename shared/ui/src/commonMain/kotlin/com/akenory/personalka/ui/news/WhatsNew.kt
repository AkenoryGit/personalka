package com.akenory.personalka.ui.news

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.domain.about.News
import com.akenory.personalka.domain.about.WhatsNewRules
import com.akenory.personalka.domain.format.WhatsNewFormat
import com.akenory.personalka.ui.components.Panel
import com.akenory.personalka.ui.components.PanelActions
import com.akenory.personalka.ui.components.TyulyaWave
import com.akenory.personalka.ui.icons.PIcons
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import com.akenory.personalka.ui.theme.PlaceColor

internal const val NEWS_TAG = "whats-new"

/** Через сколько после «Главной» выходит окно: сначала видно само приложение, потом рассказ о нём. */
internal const val NEWS_DELAY = 600L

/**
 * «Что нового» на этом телефоне (ТЗ 5.1, шаг 5.56): само — один раз после обновления, потом — из «О приложении». Окно
 * считается прочитанным, когда его закрыли: приложение, убитое с открытым окном, покажет его ещё раз.
 */
class WhatsNew(private val prefs: DevicePrefs) {
    var open: Boolean by mutableStateOf(false)
        private set

    val offered: Boolean get() = WhatsNewRules.offered(prefs.string(DevicePrefs.NEWS_SEEN))

    fun show() {
        open = true
    }

    /** Прочитано или рассказывать не о чем: первый запуск. */
    fun seen() {
        open = false
        prefs.putString(DevicePrefs.NEWS_SEEN, WhatsNewRules.RELEASE)
    }
}

/** Окно «Что нового» (макет `new-screens/`, экран 1): Тюля, до пяти строк и одна кнопка. */
@Composable
internal fun WhatsNewPanel(items: List<News>, onClose: () -> Unit) {
    Panel(WhatsNewFormat.TITLE, onDismiss = onClose, modifier = Modifier.testTag(NEWS_TAG), picture = { TyulyaWave(Modifier.width(76.dp), hello = true) }) {
        items.forEach { NewsRow(it) }
        PanelActions(primary = WhatsNewFormat.OK, onPrimary = onClose)
    }
}

@Composable
private fun NewsRow(news: News) {
    val colors = PersonalkaTheme.colors
    val (icon, place) = look(news)
    val tone = place.tone(colors.isDark)
    Row(
        // TalkBack читает строку целиком: название и пояснение вместе.
        Modifier.fillMaxWidth().padding(vertical = Dimens.space1).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space3),
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tone.block(2)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tone.text, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(WhatsNewFormat.title(news), style = MaterialTheme.typography.titleSmall, color = colors.text)
            Text(WhatsNewFormat.note(news), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
    }
}

private fun look(news: News): Pair<ImageVector, PlaceColor> = when (news) {
    News.SEARCH -> PIcons.Search to PlaceColor.SLATE
    News.PAY -> PIcons.TableChart to PlaceColor.GREEN
    News.WIDGETS -> PIcons.Widgets to PlaceColor.SKY
    News.HIDE_SUMS -> PIcons.VisibilityOff to PlaceColor.INDIGO
    News.LIVE -> PIcons.Timer to PlaceColor.TEAL
    News.HELPER -> PIcons.Chat to PlaceColor.VIOLET
    News.COLLECT -> PIcons.Trophy to PlaceColor.AMBER
    News.MONTH -> PIcons.CalendarMonth to PlaceColor.EMERALD
}
