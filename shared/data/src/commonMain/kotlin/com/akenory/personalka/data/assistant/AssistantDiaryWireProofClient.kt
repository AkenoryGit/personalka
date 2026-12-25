package com.akenory.personalka.data.assistant

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.sync.*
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

/** Synthetic mobile-only atomic diary worker. No scheduler or production caller. */
class AssistantDiaryWireProofClient(
    private val db:PersonalkaDatabase,private val calendar:CalendarRepository,private val sync:SyncRepository,
    private val ledger:ProtectedDiaryLedgerProof,private val http:HttpClient,private val url:suspend ()->String,private val clock:()->Long,
    private val beforeCommit:suspend ()->Unit={},private val afterCommit:suspend ()->Unit={},private val canonicalClockProof:Boolean=false,private val installation:AssistantMobileCredential?=null,private val runtimePriming:Boolean=false,private val admissionValid:()->Boolean={true},private val retainBases:Boolean=false,
){
    data class Outcome(val commandId:String,val state:String)
    private data class Command(val r:AssistantDiaryRequest,val epoch:String,val state:String,val seqs:Map<DiaryRowRef,Long>)
    private class Rollback:RuntimeException()
    private fun engine(serverNow:Long?):AssistantDiaryMultirowProof{
        if(serverNow==null)return AssistantDiaryMultirowProof(db,calendar,clock=clock)
        val mark=kotlin.time.TimeSource.Monotonic.markNow()
        val trusted={serverNow+mark.elapsedNow().inWholeMilliseconds}
        return AssistantDiaryMultirowProof(db,calendar.withTrustedAssistantClock(trusted),canonicalClockProof=true,clock=trusted)
    }
    private fun malformed():Nothing=throw AccountException(AccountException.SERVER,"Неверный ответ proof дневника")
    private fun JsonObject.optionalText(name:String)=(this[name] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
    private fun JsonObject.text(name:String)=optionalText(name)?:malformed()
    private fun JsonObject.long(name:String)=(this[name] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?:malformed()
    private suspend fun call(token:String,device:String,epoch:String,path:String,extra:Map<String,JsonElement> = emptyMap()):JsonObject{
        if(!admissionValid())throw AccountException(AccountException.UNAUTHORIZED,"Подключение изменилось")
        val body=JsonObject(mapOf("device_id" to JsonPrimitive(device),"epoch" to JsonPrimitive(epoch),"capability" to JsonPrimitive("assistant_diary_wire_proof_v1"))+extra)
        return serverCall{http.post(url().trimEnd('/')+"/api/v1/assistant/diary-wire-proof/"+path){
            bearerAuth(token);installation?.let{header("X-Personalka-Installation",it.installation);header("X-Personalka-Installation-Secret",it.secret)};setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }
    private fun parse(row:JsonObject):Command{
        if(row.keys!=setOf("command_id","epoch","state","local_coach_id","training_id","client_id","participation_id","next_id","next_entity","source_seq","source_version","source_updated_at","source_start",
                "participation_seq","participation_version","participation_updated_at","next_seq","next_version","next_updated_at","next_start","fact","behavior","next_plan","issued_at","expires_at"))malformed()
        fun version(key:String)=row.long(key).takeIf{it in 1..Int.MAX_VALUE.toLong()}?.toInt()?:malformed()
        fun time(key:String)=runCatching{LocalDateTime.parse(row.text(key))}.getOrElse{malformed()}
        val r=AssistantDiaryRequest(row.text("command_id"),row.text("local_coach_id"),row.text("training_id"),row.text("client_id"),row.text("participation_id"),
            DiaryRevision(version("source_version"),row.long("source_updated_at")),DiaryRevision(version("participation_version"),row.long("participation_updated_at")),time("source_start"),
            row.text("fact"),row.optionalText("behavior"),row.optionalText("next_plan"),
            when(row.optionalText("next_entity")){
                "training"->DiaryNextTarget.Training(row.text("next_id"),DiaryRevision(version("next_version"),row.long("next_updated_at")),time("next_start"))
                "client"->DiaryNextTarget.Client(row.text("next_id"),DiaryRevision(version("next_version"),row.long("next_updated_at")))
                null->null
                else->malformed()
            },
            row.long("issued_at"),row.long("expires_at"))
        val seqs=linkedMapOf(DiaryRowRef("training",r.trainingId) to row.long("source_seq"),
            DiaryRowRef("participation",r.participationId) to row.long("participation_seq"))
        r.targetRef()?.let{seqs[it]=row.long("next_seq")}
        if(seqs.values.any{it<=0})malformed()
        return Command(r,row.text("epoch"),row.text("state"),seqs)
    }
    private fun command(c:Command)=mapOf("command_id" to JsonPrimitive(c.r.commandId))
    private fun rows(stamps:List<DiaryWireStamp>,canonical:Boolean)=buildJsonArray{
        for(s in stamps)addJsonObject{
            put("entity",s.ref.entity);put("id",s.ref.id);put("version",s.version);put("updated_at",s.updated);if(canonical)put("seq",s.seq)
        }
    }
    private fun receipt(a:JsonArray):List<DiaryWireStamp> = a.map{element->
        val obj=element as? JsonObject?:malformed()
        if(obj.keys!=setOf("entity","id","seq","version","updated_at"))malformed()
        DiaryWireStamp(DiaryRowRef(obj.text("entity"),obj.text("id")),obj.long("seq"),obj.long("version"),obj.long("updated_at"))
    }
    private suspend fun refuse(token:String,device:String,c:Command):Outcome{
        val state=call(token,device,c.epoch,"refuse",command(c)).text("state")
        return Outcome(c.r.commandId,state)
    }
    private suspend fun finish(token:String,device:String,c:Command,a:List<DiaryWireStamp>):Outcome{
        val result=call(token,device,c.epoch,"ack",command(c)+("rows" to rows(a,true)))
        val state=result.text("state")
        if(state!="ACKNOWLEDGED")return Outcome(c.r.commandId,state)
        return Outcome(c.r.commandId,if(ledger.retire(c.r,c.epoch,a,retainBases))state else "PROTECTED_PENDING")
    }

    suspend fun runNext(token:String,device:String,epoch:String):Outcome?{
        val clean=sync.sync()
        return sync.exclusiveProtectedProof<Outcome?>{
            val p=call(token,device,epoch,"poll")
            if(p.keys!=setOf("command")+(if(canonicalClockProof)setOf("server_now")else emptySet()))malformed()
            val engine=engine(if(canonicalClockProof)p.long("server_now").takeIf{it>0}?:malformed() else null)
            if(p["command"]==JsonNull)return@exclusiveProtectedProof null
            val c=parse(p["command"] as? JsonObject?:malformed())
            val r=c.r
            if(c.epoch!=epoch||c.state !in setOf("QUEUED","RESERVED","COMMITTED"))malformed()
            val oldAck=ledger.acceptedReceipt(r,epoch)
            if(oldAck!=null)return@exclusiveProtectedProof finish(token,device,c,oldAck)
            var bundle=ledger.prepare(r,epoch,c.seqs)
            if(bundle==null){
                if(c.state=="COMMITTED")return@exclusiveProtectedProof Outcome(r.commandId,"PROTECTED_PENDING")
                if(!clean||db.syncDao().pending()!=0)return@exclusiveProtectedProof refuse(token,device,c)
                if(engine.preview(r) !is AssistantDiaryLocalResult.Ready)return@exclusiveProtectedProof refuse(token,device,c)
                val rs=call(token,device,epoch,"reserve",command(c)).text("state")
                if(rs!="RESERVED")return@exclusiveProtectedProof Outcome(r.commandId,rs)
                if(runtimePriming){
                    val result=call(token,device,epoch,"basis",command(c))
                    val raw=result["bases"]as? JsonArray?:malformed()
                    if(result.keys!=setOf("bases")||raw.size!=c.seqs.size)malformed()
                    val bases=raw.map{entry->
                        val b=entry as? JsonObject?:malformed()
                        if(b.keys!=setOf("entity","id","seq","data"))malformed()
                        DiaryCanonicalBase(DiaryRowRef(b.text("entity"),b.text("id")),b.long("seq"),b["data"]as? JsonObject?:malformed())
                    }
                    if(bases.associate{it.ref to it.seq}!=c.seqs||!ledger.primeReserved(epoch,bases))
                        return@exclusiveProtectedProof refuse(token,device,c)
                }
                if(!admissionValid())return@exclusiveProtectedProof Outcome(r.commandId,"PROTECTED_PENDING")
                try{
                    bundle=db.withWriteTransaction{
                        if(engine.applyConfirmed(r) !is AssistantDiaryLocalResult.Applied)throw Rollback()
                        ledger.prepare(r,epoch,c.seqs)?:throw Rollback()
                    }
                }catch(_:Rollback){return@exclusiveProtectedProof refuse(token,device,c)}
            }
            val b=bundle?:malformed()
            val requested=ledger.run{b.stamps()}
            beforeCommit()
            val result=call(token,device,epoch,"commit",command(c)+("rows" to rows(requested,false)))
            val state=result.text("state")
            if(state !in setOf("COMMITTED","ACKNOWLEDGED")){
                ledger.conflict(b)
                return@exclusiveProtectedProof Outcome(r.commandId,state)
            }
            val a=receipt(result["rows"] as? JsonArray?:malformed())
            if(a.size!=requested.size||a.map{it.ref}.toSet()!=requested.map{it.ref}.toSet()||a.any{row->
                    val old=requested.single{it.ref==row.ref};row.seq<=old.seq||row.version!=old.version||(if(canonicalClockProof)row.updated<=0 else row.updated!=old.updated)})malformed()
            afterCommit()
            if(ledger.acknowledge(b,a)!=ProtectedDiaryLedgerProof.Ack.CLEARED)
                return@exclusiveProtectedProof Outcome(r.commandId,"PROTECTED_PENDING")
            val local=ledger.acceptedReceipt(r,epoch)?:return@exclusiveProtectedProof Outcome(r.commandId,"PROTECTED_PENDING")
            finish(token,device,c,local)
        }
    }
}
