package com.akenory.personalka.data.sync

import android.content.Context
import com.akenory.personalka.data.account.AccountApi
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.assistant.AssistantWorkerLifecycle
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.account.KeystoreTokens
import com.akenory.personalka.data.account.serverClient
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.prefs.DevicePrefs

/**
 * Синхронизация на Android (шаг 2.10а): тот же адрес сервера и тот же токен в Android Keystore, что у входа
 * (`androidAccount`), — вышел из аккаунта, и обмен останавливается сам ([com.akenory.personalka.domain.sync.SyncProblem.SIGNED_OUT]).
 * [owner] — почта вошедшего аккаунта: вошли в другой — обмен стоит.
 */
fun androidSync(
    context: Context,
    database: PersonalkaDatabase,
    prefs: DevicePrefs,
    owner: () -> String?,
    assistantAccount:AccountRepository?=null,
    assistantCalendar:CalendarRepository?=null,
    serverUrl: suspend () -> String?,
): SyncRepository {
    val url:suspend ()->String={serverUrl()?.takeIf{it.isNotBlank()}?:AccountApi.DEFAULT_URL}
    val ledger=ProtectedPlanLedgerProof(database,serverClient(redirects=false),canonicalClockProof=true,url=url)
    val api=SyncApi(serverClient(),{ledger.armedEpoch()?.let{epoch->prefs.string(SyncRepository.DEVICE)?.let{ProtectedSyncHeaders(it,epoch)}}},url)
    val ordinary=assistantAccount?.let{a->OwnerProtectedOrdinaryLedgerProof(database,api,serverClient(redirects=false),url,
        {token,origin->a.assistantOrdinaryCredential(token,origin)},System::currentTimeMillis)}
    return SyncRepository(database, api, KeystoreTokens(context), prefs, owner, protectedProof=ledger, protectedOrdinary=ordinary,protectedCalendar=assistantCalendar, clock = System::currentTimeMillis)
}

/** Foreground worker only; without an exact bound vault and server admission, no execution. */
fun androidAssistantWorker(account:AccountRepository,database:PersonalkaDatabase,calendar:CalendarRepository,sync:SyncRepository)=
    AssistantWorkerLifecycle(account,database,calendar,sync,requireNotNull(sync.assistantLedger()),ProtectedDiaryLedgerProof(database,true),
        serverClient(redirects=false),System::currentTimeMillis)
