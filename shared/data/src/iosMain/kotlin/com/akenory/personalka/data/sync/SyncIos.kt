package com.akenory.personalka.data.sync

import com.akenory.personalka.data.account.AccountApi
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.assistant.AssistantWorkerLifecycle
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.account.KeychainTokens
import com.akenory.personalka.data.account.serverClient
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.prefs.DevicePrefs
import kotlin.time.Clock

/** Синхронизация на iPhone: тот же адрес сервера и токен в Связке ключей, что у входа (`iosAccount`). */
fun iosSync(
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
        {token,origin->a.assistantOrdinaryCredential(token,origin)},{Clock.System.now().toEpochMilliseconds()})}
    return SyncRepository(database, api, KeychainTokens(), prefs, owner, protectedProof=ledger,protectedOrdinary=ordinary,protectedCalendar=assistantCalendar) { Clock.System.now().toEpochMilliseconds() }
}

/** Foreground worker only; without an exact bound vault and server admission, no execution. */
fun iosAssistantWorker(account:AccountRepository,database:PersonalkaDatabase,calendar:CalendarRepository,sync:SyncRepository)=
    AssistantWorkerLifecycle(account,database,calendar,sync,requireNotNull(sync.assistantLedger()),ProtectedDiaryLedgerProof(database,true),
        serverClient(redirects=false),{Clock.System.now().toEpochMilliseconds()})
