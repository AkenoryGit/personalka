package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.sync.ProtectedPlanLedgerProof
import com.akenory.personalka.data.sync.ProtectedDiaryLedgerProof
import com.akenory.personalka.data.sync.SyncRepository
import io.ktor.client.HttpClient
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Bound vault, exact fresh server admission and immutable epoch are checked before the synthetic worker cycle.
 * Not enabled by ordinary account login, binding, or read grant. No background job, no key outside the vault.
 * Stop/cancellation preserves the local ledger and server reservation for exact same-installation recovery. */
class AssistantWorkerLifecycle(
    private val account:AccountRepository,private val db:PersonalkaDatabase,private val calendar:CalendarRepository,
    private val sync:SyncRepository,private val plan:ProtectedPlanLedgerProof,private val diary:ProtectedDiaryLedgerProof,
    private val secureHttp:HttpClient,private val clock:()->Long,
){
    enum class State { IDLE, DENIED, RECOVERY_REQUIRED, ACKNOWLEDGED, DEFERRED }
    private val cycle=Mutex()
    private var running:Job?=null
    suspend fun runOnce():State=cycle.withLock{try{
        if(!account.hasAssistantInstallation())return@withLock State.DENIED
        val admission=account.assistantWorkerPermit(sync.device)?:return@withLock State.DENIED
        val valid={account.assistantWorkerAdmissionCurrent(admission)}
        if(!valid()||(if(admission.multi)!sync.multiPrepared(admission.epoch)else !plan.arm(admission.epoch)))return@withLock State.RECOVERY_REQUIRED
        val credential=AssistantMobileCredential(admission.binding.installation,admission.binding.secret)
            val move=AssistantTypedMoveProofClient(db,calendar,sync,plan,secureHttp,{admission.binding.origin},clock,
                canonicalClockProof=true,installation=credential,runtimePriming=true,admissionValid=valid,retainBases=admission.multi)
            val m=if("move" in admission.kinds)move.runNext(admission.token,admission.device,admission.epoch) else null
            if(m!=null)return@withLock when(m.state){"ACKNOWLEDGED"->State.ACKNOWLEDGED;"QUEUED"->State.DEFERRED;else->State.RECOVERY_REQUIRED}
            // A second typed command is only considered if no move was returned. Server owner-global lease prevents overlap.
            if(!valid())return@withLock State.DENIED
            val note=AssistantDiaryWireProofClient(db,calendar,sync,diary,secureHttp,{admission.binding.origin},clock,
                canonicalClockProof=true,installation=credential,runtimePriming=true,admissionValid=valid)
            val d=if("diary" in admission.kinds)note.runNext(admission.token,admission.device,admission.epoch) else null
            if(d==null)State.IDLE else when(d.state){"ACKNOWLEDGED"->State.ACKNOWLEDGED;"QUEUED"->State.DEFERRED;else->State.RECOVERY_REQUIRED}
        }catch(e:CancellationException){throw e}
        catch(_:Exception){State.RECOVERY_REQUIRED}
    }
    /** Foreground caller owns scope/stop. A denied or uncertain cycle never clears data, never auto-rebinds. */
    fun start(scope:CoroutineScope):Job{
        running?.takeIf{it.isActive}?.let{return it}
        return scope.launch{
            while(isActive){
                val state=runOnce()
                if(state==State.DENIED||state==State.RECOVERY_REQUIRED)break
                delay(if(state==State.ACKNOWLEDGED)1_000 else 30_000)
            }
        }.also{running=it}
    }
    fun stop(){running?.cancel();running=null}
}
