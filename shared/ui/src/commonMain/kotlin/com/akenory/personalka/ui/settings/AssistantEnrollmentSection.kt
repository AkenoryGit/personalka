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
import com.akenory.personalka.data.account.AssistantCohortStatus
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.data.sync.AssistantBaselineFailure
import com.akenory.personalka.data.sync.AssistantBaselinePreparation
import kotlinx.coroutines.CancellationException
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
    var cohort by remember(profile?.email){mutableStateOf<AssistantCohortStatus?>(null)}
    var busy by remember(profile?.email) { mutableStateOf(false) }
    var error by remember(profile?.email) { mutableStateOf(false) }
    var cohortFeedback by remember(profile?.email) { mutableStateOf<String?>(null) }
    var cohortFeedbackError by remember(profile?.email) { mutableStateOf(false) }
    LaunchedEffect(profile?.email) { status=account.assistantEnrollment() }
    val shown=status ?: return
    LaunchedEffect(shown.state,shown.requestId){cohort=if(shown.state=="bound")account.assistantCohort(sync.device)else null}
    SectionLabel("Помощник: подключение устройства")
    val message=when(shown.state){
        "bound"->"Устройство привязано. Права изменений владелец назначает отдельно."
        "approved"->"Владелец подтвердил проверку устройств. Завершите привязку."
        "reported"->"Проверка отправлена. Требуется подтверждение владельца."
        "revoked"->"Привязка отозвана. Можно отозвать старый запрос и начать заново."
        "recovery_required"->"Требуется восстановление незавершённой операции. Не создавайте новую привязку."
        else->if(shown.reviewed) "Запрос опознан владельцем. Изменения через помощника выключены." else if(shown.pending) "Запрос ожидает проверки. Изменения через помощника выключены." else
            "Это устройство не подключено к изменениям через помощника."
    }
    shown.requestId?.let{Text("Код устройства: "+it.take(8),color=PersonalkaTheme.colors.textMuted,modifier=Modifier.testTag("assistant-device-review-code"))}
    Text(message,color=PersonalkaTheme.colors.text,style=MaterialTheme.typography.bodyMedium,modifier=Modifier.testTag("assistant-enrollment-status"))
    Text("Действующих входов: ${shown.activeSessions}. Ожидают отправки: $pendingRows. Проверка других устройств обязательна.",
        color=PersonalkaTheme.colors.textMuted,style=MaterialTheme.typography.bodySmall)
    shown.readySessions?.let { Text("Проверено входов: $it/${shown.activeSessions}.",color=PersonalkaTheme.colors.textMuted) }
    if(error) Text("Нет подтверждения от сервера. Откройте раздел снова.",color=PersonalkaTheme.colors.error)
    if(busy) Text("Выполняется проверка. Не закрывайте раздел.",color=PersonalkaTheme.colors.textMuted)
    val bindAction=if(shown.requestId==null)null else when(shown.state){
        "reviewed"->"Проверить готовность устройства"
        "reported"->"Повторить проверку"
        "approved"->"Завершить привязку"
        "bound"->"Проверить локальную привязку"
        else->null
    }
    if(bindAction!=null) OutlineButton(bindAction,{
        if(!busy){
            busy=true;error=false
            scope.launch {
                try{
                    val snapshot=if(sync.sync())sync.assistantReadiness() else null
                    val result=if(snapshot==null)null else if(shown.state in setOf("approved","bound"))
                        account.bindAssistantInstallation(snapshot) else account.reportAssistantInstallation(snapshot)
                    if(result==null)error=true else status=result
                }finally{busy=false}
            }
        }
    },Modifier.fillMaxWidth().padding(top=Dimens.space2).testTag("assistant-enrollment-readiness"))
    val canCancel=shown.pending&&shown.state !in setOf("bound","recovery_required")
    val canRequest=shown.state=="not_requested"
    if(canCancel||canRequest) OutlineButton(if(canCancel) "Отозвать запрос" else "Запросить подключение этого устройства", {
        if(!busy && (canCancel || (pendingRows==0 && !state.running && state.lastSync!=null))) {
            busy=true; error=false
            scope.launch {
                try {
                    val result=account.assistantEnrollment(if(canCancel) "cancel" else "request")
                    if(result==null) error=true else status=result
                } finally {busy=false}
            }
        }
    },Modifier.fillMaxWidth().padding(top=Dimens.space2).testTag("assistant-enrollment-request"))
    cohort?.let{c->
        if(c.state!="OFF"){
            Text("Защищённая совместная работа: подготовлено ${c.ready} из ${c.active} устройств.",color=PersonalkaTheme.colors.textMuted)
            cohortFeedback?.let{Text(it,color=if(cohortFeedbackError)PersonalkaTheme.colors.error else PersonalkaTheme.colors.text,modifier=Modifier.testTag("assistant-cohort-feedback"))}
            if(c.state=="ACTIVE")Text("Для ожидающей команды откройте приложение на выбранном устройстве. После изменения прав может потребоваться снова открыть приложение.",color=PersonalkaTheme.colors.textMuted)
            val epoch=c.epoch
            if(c.state=="PREPARING"&&epoch!=null)OutlineButton("Подготовить базу этого устройства",{
                if(!busy){
                    busy=true;error=false;cohortFeedbackError=false
                    cohortFeedback="Сверяем локальную базу. Дождитесь подтверждения сервера."
                    scope.launch{
                        try{
                            when(val baseline=sync.prepareProtectedBaselineDetailed(epoch)){
                                is AssistantBaselinePreparation.Blocked->{
                                    cohortFeedbackError=true;cohortFeedback=baselineFailureMessage(baseline.failure)
                                }
                                is AssistantBaselinePreparation.Ready->{
                                    cohortFeedback="Локальная база сверена. Отправляем подтверждение серверу."
                                    val result=account.assistantCohort(sync.device,baseline.snapshot)
                                    if(result==null){
                                        cohortFeedbackError=true;cohortFeedback="База сверена, но сервер не подтвердил отчёт (REPORT). Не перепривязывайте устройство."
                                    }else{
                                        cohort=result
                                        cohortFeedbackError=result.ready==0
                                        cohortFeedback=if(result.ready>0) "Сервер подтвердил базу. Обновите страницу администратора в течение 5 минут." else "Сервер ответил, но пока не подтвердил базу (STATUS)."
                                    }
                                }
                            }
                        }catch(e:CancellationException){throw e}
                        catch(_:Exception){cohortFeedbackError=true;cohortFeedback="Не удалось завершить подготовку (INTERNAL). Данные не очищались."}
                        finally{busy=false}
                    }
                }
            },Modifier.fillMaxWidth().padding(top=Dimens.space2).testTag("assistant-cohort-prepare"))
        }
        OutlineButton("Проверить состояние совместной работы",{
            if(!busy){busy=true;scope.launch{
                try{cohort=account.assistantCohort(sync.device);if(cohort==null)error=true}
                finally{busy=false}
            }}
        },Modifier.fillMaxWidth().padding(top=Dimens.space2).testTag("assistant-cohort-status"))
    }
    if(canRequest && (pendingRows!=0 || state.running || state.lastSync==null))
        Text("Сначала завершите синхронизацию.",color=PersonalkaTheme.colors.textMuted)
}

private fun baselineFailureMessage(failure:AssistantBaselineFailure):String{
    val detail=when(failure){
        AssistantBaselineFailure.LOCAL_MODE,AssistantBaselineFailure.LOCAL_SHADOW->"Контрольная версия локальной базы не совпала."
        AssistantBaselineFailure.CONNECTION->"Нет подключения к своему аккаунту."
        AssistantBaselineFailure.CREDENTIAL->"Не подтверждена текущая привязка устройства."
        AssistantBaselineFailure.PENDING->"Есть ещё несинхронизированные изменения."
        AssistantBaselineFailure.SYNC->"Не завершился обмен с сервером."
        AssistantBaselineFailure.WIRE_SHAPE->"Сервер вернул неподдерживаемый формат."
        AssistantBaselineFailure.LIMIT->"Объём базы превысил допустимый предел проверки."
        AssistantBaselineFailure.CURSOR->"Версия базы изменилась во время проверки."
        AssistantBaselineFailure.LOCAL_MISSING->"В локальной базе отсутствует ожидаемая запись."
        AssistantBaselineFailure.LOCAL_SHAPE->"Структура локальной записи отличается от сервера."
        AssistantBaselineFailure.LOCAL_VALUES->"Содержимое или версия локальной записи отличается от сервера."
        AssistantBaselineFailure.INTERNAL->"Проверка прервана внутренней ошибкой."
    }
    return "База не подтверждена: $detail (${failure.name}) Не очищайте данные и не перепривязывайте устройство."
}
