package com.akenory.personalka.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.domain.format.HelperFormat
import com.akenory.personalka.ui.components.MessageState
import com.akenory.personalka.ui.components.PrimaryButton
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.components.SettingsGroup
import com.akenory.personalka.ui.shell.TopBar
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme

internal const val HELPER_COPY_TAG = "helper-copy"

/** «ChatGPT и Claude»: адрес подключения с сервера, шаги для каждой программы и примеры. */
@Composable
internal fun HelperScreen(account: AccountRepository, messages: MessageState, onBack: (() -> Unit)?) {
    val signedIn by account.account.collectAsState()
    val url = signedIn?.helperUrl ?: return
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(HelperFormat.TITLE, onBack = onBack)
        Column(Modifier.padding(horizontal = Dimens.space4)) {
            Text(HelperFormat.ABOUT, style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.textMuted)
            SectionLabel(HelperFormat.ADDRESS)
            SettingsGroup {
                Line(url)
            }
            PrimaryButton(
                HelperFormat.COPY,
                {
                    clipboard.setText(AnnotatedString(url))
                    messages.show(HelperFormat.COPIED)
                },
                Modifier.fillMaxWidth().padding(top = Dimens.space2).testTag(HELPER_COPY_TAG),
            )
            Lines(HelperFormat.CLAUDE, HelperFormat.CLAUDE_STEPS.mapIndexed { i, step -> "${i + 1}. $step" })
            Lines(HelperFormat.CHATGPT, HelperFormat.CHATGPT_STEPS.mapIndexed { i, step -> "${i + 1}. $step" })
            Lines(HelperFormat.EXAMPLES, HelperFormat.EXAMPLE_LINES)
            Spacer(Modifier.height(Dimens.space6))
        }
    }
}

@Composable
private fun Lines(title: String, lines: List<String>) {
    SectionLabel(title)
    SettingsGroup { lines.forEach { Line(it) } }
}

@Composable
private fun Line(text: String) =
    Text(text, Modifier.padding(vertical = Dimens.space2), style = MaterialTheme.typography.bodyMedium, color = PersonalkaTheme.colors.text)
