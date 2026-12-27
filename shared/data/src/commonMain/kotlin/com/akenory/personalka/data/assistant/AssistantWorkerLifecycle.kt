package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.account.AssistantWorkerAdmission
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
    private fun outcome(state:String)=when(state){"ACKNOWLEDGED"->State.ACKNOWLEDGED;"QUEUED","DEFERRED"->State.DEFERRED;else->State.RECOVERY_REQUIRED}
    private suspend fun oldStage(admission:AssistantWorkerAdmission?):State?{
        admission?:return null
        val valid={account.assistantWorkerAdmissionCurrent(admission)}
        if(!valid()||(if(admission.multi)!sync.multiPrepared(admission.epoch)else !plan.arm(admission.epoch)))return State.RECOVERY_REQUIRED
        val credential=AssistantMobileCredential(admission.binding.installation,admission.binding.secret)
        var deferred=false
        val move=AssistantTypedMoveProofClient(db,calendar,sync,plan,secureHttp,{admission.binding.origin},clock,
            canonicalClockProof=true,installation=credential,runtimePriming=true,admissionValid=valid,retainBases=admission.multi)
        val m=if("move" in admission.kinds)move.runNext(admission.token,admission.device,admission.epoch)else null
        if(m!=null){val state=outcome(m.state);if(state!=State.DEFERRED)return state;deferred=true}
        if(!valid())return State.DENIED
        val note=AssistantDiaryWireProofClient(db,calendar,sync,diary,secureHttp,{admission.binding.origin},clock,
            canonicalClockProof=true,installation=credential,runtimePriming=true,admissionValid=valid)
        val d=if("diary" in admission.kinds)note.runNext(admission.token,admission.device,admission.epoch)else null
        if(d!=null){val state=outcome(d.state);if(state!=State.DEFERRED)return state;deferred=true}
        return if(deferred)State.DEFERRED else State.IDLE
    }
    private suspend fun resultStage(admission:AssistantWorkerAdmission?,recovering:Boolean=false):State?{
        admission?:return if(recovering)State.RECOVERY_REQUIRED else null
        val valid={account.assistantWorkerAdmissionCurrent(admission)}
        if(!valid()||!sync.multiPrepared(admission.epoch))return if(recovering)State.RECOVERY_REQUIRED else null
        val credential=AssistantMobileCredential(admission.binding.installation,admission.binding.secret)
        val worker=AssistantCompetitionResultCreateClient(db,sync,secureHttp,{admission.binding.origin},credential,account::assistantResultDigest,valid)
        if("result" !in admission.kinds){
            if(recovering)return State.RECOVERY_REQUIRED
            try{worker.reportReadiness(admission.token,admission.epoch)}catch(e:CancellationException){throw e}catch(_:Exception){}
            return State.IDLE
        }
        val value=worker.runNext(admission.token,admission.device,admission.epoch)
        return if(value!=null)outcome(value.state)
            else if(recovering&&sync.pendingAssistantResultKind()=="result")State.RECOVERY_REQUIRED else State.IDLE
    }
    private suspend fun linkedStage(admission:AssistantWorkerAdmission?,recovering:Boolean=false):State?{
        admission?:return if(recovering)State.RECOVERY_REQUIRED else null
        val valid={account.assistantWorkerAdmissionCurrent(admission)}
        if(!valid()||!sync.multiPrepared(admission.epoch))return if(recovering)State.RECOVERY_REQUIRED else null
        val credential=AssistantMobileCredential(admission.binding.installation,admission.binding.secret)
        val worker=AssistantLinkedCompetitionResultCreateClient(db,sync,secureHttp,{admission.binding.origin},credential,account::assistantResultDigest,valid)
        if("linked_result" !in admission.kinds){
            if(recovering)return State.RECOVERY_REQUIRED
            // Readiness is distinct from browser write grant. Both current bound devices report even while off.
            try{worker.reportReadiness(admission.token,admission.epoch)}catch(e:CancellationException){throw e}catch(_:Exception){}
            return State.IDLE
        }
        val value=worker.runNext(admission.token,admission.device,admission.epoch)
        return if(value!=null)outcome(value.state)
            else if(recovering&&sync.pendingAssistantResultKind()=="linked_result")State.RECOVERY_REQUIRED else State.IDLE
    }
    suspend fun runOnce():State=cycle.withLock{try{
        if(!account.hasAssistantInstallation())return@withLock State.DENIED
        // A persisted exact result intent/receipt recovery takes precedence over unrelated fresh work.
        when(sync.pendingAssistantResultKind()){
            "linked_result"->return@withLock linkedStage(account.assistantLinkedResultWorkerPermit(sync.device),true)?:State.RECOVERY_REQUIRED
            "result"->return@withLock resultStage(account.assistantResultWorkerPermit(sync.device),true)?:State.RECOVERY_REQUIRED
        }
        var admitted=false
        var deferred=false
        // A new capability absent/disabled on an older server must not stop prior move/diary/card flow.
        val linked=account.assistantLinkedResultWorkerPermit(sync.device)
        if(linked!=null&&"linked_result" !in linked.kinds){
            if(linkedStage(linked)!=null)admitted=true
        }
        val old=oldStage(account.assistantWorkerPermit(sync.device))
        if(old!=null){
            admitted=true
            if(old==State.DEFERRED)deferred=true else if(old!=State.IDLE)return@withLock old
        }
        val result=resultStage(account.assistantResultWorkerPermit(sync.device))
        if(result!=null){
            admitted=true
            if(result==State.DEFERRED)deferred=true else if(result!=State.IDLE)return@withLock result
        }
        if(linked!=null&&"linked_result" in linked.kinds){
            val value=linkedStage(linked)
            if(value!=null){
                admitted=true
                if(value==State.DEFERRED)deferred=true else if(value!=State.IDLE)return@withLock value
            }
        }
        // A queued lease contention/readiness delay on one route does not starve receipt recovery on another.
        if(deferred)State.DEFERRED else if(admitted)State.IDLE else State.DENIED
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
