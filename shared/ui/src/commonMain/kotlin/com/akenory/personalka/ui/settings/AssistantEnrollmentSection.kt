package com.akenory.personalka.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.account.AssistantEnrollmentStatus
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.ui.components.OutlineButton
import com.akenory.personalka.ui.components.SectionLabel
import com.akenory.personalka.ui.theme.Dimens
import com.akenory.personalka.ui.theme.PersonalkaTheme
import kotlinx.coroutines.launch

/** Request only: no sync restrictions or write privileges are installed by this UI. */
@Composable
internal fun AssistantEnrollmentSection(account: AccountRepository, sync: SyncRepository) {
    val profile by account.account.collectAsState()
    val pendingRows by sync.pending.collectAsState(initial=0)
    val state by sync.state.collectAsState()
    val scope=rememberCoroutineScope()
    var status by remember(profile?.email) { mutableStateOf<AssistantEnrollmentStatus?>(null) }
    var busy by remember(profile?.email) { mutableStateOf(false) }
    var error by remember(profile?.email) { mutableStateOf(false) }
    LaunchedEffect(profile?.email) { status=account.assistantEnrollment() }
    val shown=status ?: return
    SectionLabel("Помощник: подключение устройства")
    Text(if(shown.reviewed) "Запрос опознан владельцем. Изменения через помощника выключены." else if(shown.pending) "Запрос ожидает проверки. Изменения через помощника выключены." else
        "Это устройство не подключено к изменениям через помощника.",
        color=PersonalkaTheme.colors.text,style=MaterialTheme.typography.bodyMedium,modifier=Modifier.testTag("assistant-enrollment-status"))
    Text("Действующих входов: ${shown.activeSessions}. Ожидают отправки: $pendingRows. Проверка других устройств обязательна.",
        color=PersonalkaTheme.colors.textMuted,style=MaterialTheme.typography.bodySmall)
    if(error) Text("Нет подтверждения от сервера. Откройте раздел снова.",color=PersonalkaTheme.colors.error)
    OutlineButton(if(shown.pending) "Отозвать запрос" else "Запросить подключение этого устройства", {
        if(!busy && (shown.pending || (pendingRows==0 && !state.running && state.lastSync!=null))) {
            busy=true; error=false
            scope.launch {
                try {
                    val result=account.assistantEnrollment(if(shown.pending) "cancel" else "request")
                    if(result==null) error=true else status=result
                } finally {busy=false}
            }
        }
    },Modifier.fillMaxWidth().padding(top=Dimens.space2).testTag("assistant-enrollment-request"))
    if(!shown.pending && (pendingRows!=0 || state.running || state.lastSync==null))
        Text("Сначала завершите синхронизацию.",color=PersonalkaTheme.colors.textMuted)
}
