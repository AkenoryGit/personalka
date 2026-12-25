package com.akenory.personalka.data.assistant

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.sync.ProtectedPlanLedgerProof
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.domain.assistant.*
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*

/** Synthetic-only actual command worker. No scheduler, production caller or assistant access to mobile credentials. */
class AssistantTypedMoveProofClient(
    private val db:PersonalkaDatabase,private val calendar:CalendarRepository,private val sync:SyncRepository,
    private val ledger:ProtectedPlanLedgerProof,private val http:HttpClient,private val url:suspend ()->String,
    private val clock:()->Long,
    private val beforeCommit:suspend ()->Unit={},
    private val afterCommit:suspend ()->Unit={},
    private val canonicalClockProof:Boolean=false,private val installation:AssistantMobileCredential?=null,private val runtimePriming:Boolean=false,private val admissionValid:()->Boolean={true},private val retainBases:Boolean=false,
){
    private fun engine(serverNow:Long?):AssistantMoveProof{
        if(serverNow==null)return AssistantMoveProof(db,calendar,clock=clock)
        val mark=kotlin.time.TimeSource.Monotonic.markNow()
        val trusted={serverNow+mark.elapsedNow().inWholeMilliseconds}
        return AssistantMoveProof(db,calendar.withTrustedAssistantClock(trusted),canonicalClockProof=true,clock=trusted)
    }
    data class Outcome(val commandId:String,val state:String)
    private data class Command(val r:AssistantMoveRequest,val seq:Long,val epoch:String,val state:String)
    private class LocalRollback:RuntimeException()
    private fun malformed():Nothing=throw AccountException(AccountException.SERVER,"Неверный ответ proof переноса")
    private fun JsonObject.text(name:String)=(this[name] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull?:malformed()
    private fun JsonObject.long(name:String)=(this[name] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?:malformed()
    private suspend fun call(token:String,device:String,epoch:String,path:String,extra:Map<String,JsonElement> = emptyMap()):JsonObject{
        if(!admissionValid())throw AccountException(AccountException.UNAUTHORIZED,"Подключение изменилось")
        val body=JsonObject(mapOf("device_id" to JsonPrimitive(device),"epoch" to JsonPrimitive(epoch),"capability" to JsonPrimitive("assistant_typed_move_proof_v1"))+extra)
        return serverCall{http.post(url().trimEnd('/')+"/api/v1/assistant/move-write-proof/"+path){
            bearerAuth(token);installation?.let{header("X-Personalka-Installation",it.installation);header("X-Personalka-Installation-Secret",it.secret)};setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }
    private fun parse(row:JsonObject):Command{
        if(row.keys!=setOf("command_id","local_coach_id","training_id","version","updated_at","old_start","new_start","duration_min",
                "type_id","location_id","issued_at","expires_at","source_seq","epoch","state"))malformed()
        fun int(k:String)=row.long(k).takeIf{it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()}?.toInt()?:malformed()
        fun time(k:String)=runCatching{LocalDateTime.parse(row.text(k))}.getOrElse{malformed()}
        val r=AssistantMoveRequest(row.text("command_id"),row.text("local_coach_id"),row.text("training_id"),
            AssistantMoveRevision(int("version"),row.long("updated_at"),time("old_start"),int("duration_min"),row.text("type_id"),row.text("location_id")),
            time("new_start"),row.long("issued_at"),row.long("expires_at"))
        return Command(r,row.long("source_seq"),row.text("epoch"),row.text("state"))
    }
    private fun command(c:Command)=mapOf("command_id" to JsonPrimitive(c.r.commandId))
    private suspend fun refused(token:String,device:String,c:Command,reason:String):Outcome {
        val result=call(token,device,c.epoch,"refuse",command(c)+("reason" to JsonPrimitive(reason)))
        return Outcome(c.r.commandId,result.text("state"))
    }
    private suspend fun finish(token:String,device:String,c:Command,receipt:ProtectedPlanLedgerProof.Reply):Outcome{
        val seq=receipt.seq?:malformed()
        val accepted=call(token,device,c.epoch,"ack",command(c)+("seq" to JsonPrimitive(seq)))
        val state=accepted.text("state")
        if(state!="ACKNOWLEDGED")return Outcome(c.r.commandId,state)
        return Outcome(c.r.commandId,if(ledger.retire(c.r.trainingId,c.epoch,seq,retainBases))state else "PROTECTED_PENDING")
    }

    /** Foreground synthetic entrypoint only. Actual ordinary exchange precedes, busy serializes protected worker following. */
    suspend fun runNext(token:String,device:String,epoch:String):Outcome?{
        val clean=sync.sync()
        return sync.exclusiveProtectedProof {
            val poll=call(token,device,epoch,"poll")
            if(poll.keys!=setOf("command")+(if(canonicalClockProof)setOf("server_now")else emptySet()))malformed()
            val engine=engine(if(canonicalClockProof)poll.long("server_now").takeIf{it>0}?:malformed() else null)
            if(poll["command"]==JsonNull)return@exclusiveProtectedProof null
            val c=parse(poll["command"] as? JsonObject?:malformed())
            val r=c.r
            if(c.epoch!=epoch||c.seq<=0||c.state !in setOf("QUEUED","RESERVED","COMMITTED"))malformed()
            val old=r.expected.start.toString();val target=r.newStart.toString()
            // If local transaction/ack already happened before interruption, finish without applying again.
            val already=ledger.acceptedReceipt(r.trainingId,epoch,r.commandId)
            if(already!=null)return@exclusiveProtectedProof finish(token,device,c,already)
            var intent=ledger.prepareMove(r.trainingId,r.commandId,old,target,c.seq,epoch)
            if(intent==null){
                if(c.state=="COMMITTED")return@exclusiveProtectedProof Outcome(r.commandId,"PROTECTED_PENDING")
                if(!clean||db.syncDao().pending()!=0)return@exclusiveProtectedProof refused(token,device,c,"LOCAL_PENDING")
                when(val check=engine.preview(r)){
                    is AssistantMoveLocalResult.Refused->return@exclusiveProtectedProof refused(token,device,c,check.reason.name)
                    is AssistantMoveLocalResult.Ready->Unit
                    else->malformed()
                }
                val reserved=call(token,device,epoch,"reserve",command(c)).text("state")
                if(reserved!="RESERVED")return@exclusiveProtectedProof Outcome(r.commandId,reserved)
                if(runtimePriming){
                    val basis=call(token,device,epoch,"basis",command(c))
                    if(basis.keys!=setOf("seq","data")||basis.long("seq")!=c.seq||
                        !ledger.primeReserved(r.trainingId,c.seq,epoch,basis["data"]as? JsonObject?:malformed()))
                        return@exclusiveProtectedProof refused(token,device,c,"LOCAL_PENDING")
                }
                // Local domain action and persisted command snapshot are one Room transaction. Failure rolls back both.
                if(!admissionValid())return@exclusiveProtectedProof Outcome(r.commandId,"PROTECTED_PENDING")
                try{
                    intent=db.withWriteTransaction {
                        val applied=engine.applyConfirmed(r)
                        if(applied !is AssistantMoveLocalResult.Applied)throw LocalRollback()
                        ledger.prepareMove(r.trainingId,r.commandId,old,target,c.seq,epoch)?:throw LocalRollback()
                    }
                }catch(_:LocalRollback){
                    return@exclusiveProtectedProof refused(token,device,c,AssistantMoveRefusal.UNEXPECTED_DOMAIN_EFFECT.name)
                }
            }
            val i=intent?:malformed()
            if(i.operation!=r.commandId||i.epoch!=epoch||i.seq!=c.seq)malformed()
            val v=i.snapshot.long("version");val t=i.snapshot.long("updatedAt")
            beforeCommit()
            val result=call(token,device,epoch,"commit",command(c)+mapOf("version" to JsonPrimitive(v),"updated_at" to JsonPrimitive(t)))
            val state=result.text("state")
            if(state !in setOf("COMMITTED","ACKNOWLEDGED")){
                ledger.acknowledge(i,ProtectedPlanLedgerProof.Reply(r.commandId,false,null,null,null))
                return@exclusiveProtectedProof Outcome(r.commandId,state)
            }
            val seq=result.long("seq")
            if(seq<=c.seq||result.long("version")!=v||(if(canonicalClockProof)result.long("updated_at")<=0 else result.long("updated_at")!=t))malformed()
            afterCommit() // synthetic lost-response test hook, not invoked by production
            val receipt=ProtectedPlanLedgerProof.Reply(r.commandId,true,seq,v,result.long("updated_at"))
            when(ledger.acknowledge(i,receipt)){
                ProtectedPlanLedgerProof.Ack.CLEARED,ProtectedPlanLedgerProof.Ack.REPLAY->{
                    val local=ledger.acceptedReceipt(r.trainingId,epoch,r.commandId)?:return@exclusiveProtectedProof Outcome(r.commandId,"PROTECTED_PENDING")
                    finish(token,device,c,local)
                }
                else->Outcome(r.commandId,"PROTECTED_PENDING")
            }
        }
    }
}
