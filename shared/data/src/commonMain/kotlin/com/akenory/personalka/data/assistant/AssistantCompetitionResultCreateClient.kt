package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.sync.ProtectedResultCreateLedger
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*

/** Isolated result worker; caller must have explicit server admission and current installation credential. */
class AssistantCompetitionResultCreateClient(
    private val db: PersonalkaDatabase,
    private val sync: SyncRepository,
    private val http: HttpClient,
    private val url: suspend () -> String,
    private val installation: AssistantMobileCredential,
    private val sha256: (String) -> String,
    private val admissionValid: () -> Boolean,
    private val beforeCommit: suspend () -> Unit = {},
    private val afterCommit: suspend () -> Unit = {},
) {
    class Outcome(val commandId: String,val state: String) {
        override fun toString() = "ResultCreateOutcome(state=$state)"
    }
    private val ledger=ProtectedResultCreateLedger(db,sha256)
    private fun malformed():Nothing=throw AccountException(AccountException.SERVER,"Неверный ответ результата")
    private fun JsonObject.t(k:String)=(this[k] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull?:malformed()
    private fun JsonObject.n(k:String)=(this[k] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?:malformed()
    private fun JsonObject.i(k:String)=n(k).takeIf{it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()}?.toInt()?:malformed()
    private suspend fun call(token:String,device:String,epoch:String,path:String,extra:Map<String,JsonElement> = emptyMap()):JsonObject{
        if(!admissionValid())throw AccountException(AccountException.UNAUTHORIZED,"Подключение изменилось")
        val origin=assistantOrigin(url())?:throw AccountException(AccountException.UNAUTHORIZED,"Неверный адрес подключения")
        val body=JsonObject(mapOf("device_id" to JsonPrimitive(device),"epoch" to JsonPrimitive(epoch),
            "capability" to JsonPrimitive("assistant_competition_result_create_v1"))+extra)
        val reply=serverCall{http.post(origin+"/api/v1/assistant/competition-result-create/"+path){
            bearerAuth(token);header("X-Personalka-Installation",installation.installation)
            header("X-Personalka-Installation-Secret",installation.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
        if(!admissionValid())throw AccountException(AccountException.UNAUTHORIZED,"Подключение изменилось")
        return reply
    }
    private fun parse(row:JsonObject):AssistantCompetitionResultCreateRequest{
        if(row.keys!=setOf("command_id","state","epoch","local_coach_id","client_id","client_seq","client_version","client_updated_at",
                "result_id","date","style","distance_m","pool_m","time_cs","event_name","issued_at","expires_at"))malformed()
        val r=AssistantCompetitionResultCreateRequest(row.t("command_id"),row.t("epoch"),row.t("local_coach_id"),row.t("client_id"),
            row.n("client_seq"),DiaryRevision(row.i("client_version"),row.n("client_updated_at")),row.t("result_id"),
            runCatching{LocalDate.parse(row.t("date"))}.getOrElse{malformed()},
            SwimEvent(runCatching{SwimStyle.valueOf(row.t("style"))}.getOrElse{malformed()},row.i("distance_m"),row.i("pool_m")),
            row.i("time_cs"),row.t("event_name"),row.n("issued_at"),row.n("expires_at"))
        // Actual expiry, canonical absence and owner/device rights are checked server-side every transition.
        if(AssistantCompetitionResultCreateRules.problem(r,r.issuedAt)!=null)malformed()
        return r
    }
    private fun command(r:AssistantCompetitionResultCreateRequest)=mapOf("command_id" to JsonPrimitive(r.commandId))
    private suspend fun finish(token:String,device:String,r:AssistantCompetitionResultCreateRequest,a:ProtectedResultCreateLedger.Receipt):Outcome{
        val reply=call(token,device,r.epoch,"ack",command(r)+mapOf("seq" to JsonPrimitive(a.seq),"canonical_digest" to JsonPrimitive(a.digest)))
        return Outcome(r.commandId,reply.t("state"))
    }
    /** Report only clean post-sync cursor, no sensitive row payload. Server must verify the whole bound cohort. */
    suspend fun reportReadiness(token:String,epoch:String):Boolean{
        try{
            val sessionKey=sha256("result-registry-session:"+token)
            val ready=sync.assistantResultRegistry(epoch,token,sessionKey)?:return false
            val digest=sha256(ready.stamp)
            if(!digest.matches(Regex("[0-9a-f]{64}")))malformed()
            val reply=call(token,ready.deviceId,epoch,"readiness",mapOf("cursor" to JsonPrimitive(ready.cursor),"pending" to JsonPrimitive(0),
                "registry_count" to JsonPrimitive(ready.count),"registry_digest" to JsonPrimitive(digest)))
            if(reply.keys!=setOf("state","all_ready")||reply.t("state")!="READY")malformed()
            return (reply["all_ready"]as?JsonPrimitive)?.takeUnless{it.isString}?.booleanOrNull?:malformed()
        }catch(e:CancellationException){throw e}
        catch(e:Exception){sync.invalidateAssistantResultRegistry();throw e}
    }
    suspend fun runNext(token:String,device:String,epoch:String):Outcome?{
        val clean=sync.sync()
        // A fresh queued command needs current ALL-device readiness, but durable recovery must not depend on it.
        val ready=if(clean){try{reportReadiness(token,epoch)}catch(e:CancellationException){throw e}catch(_:Exception){false}}else false
        return sync.exclusiveProtectedResult<Outcome?>(token,epoch){
            val p=call(token,device,epoch,"next")
            val state=p.t("state")
            if(p.keys==setOf("state")){
                when(state){
                    "IDLE","EXPIRED","REVOKED"->return@exclusiveProtectedResult null
                    "CONFLICT"->return@exclusiveProtectedResult Outcome("",state)
                    else->malformed()
                }
            }
            if(state !in setOf("QUEUED","RESERVED","COMMITTED"))malformed()
            val r=parse(p)
            if(r.epoch!=epoch||device!=sync.device)malformed()
            val old=ledger.acceptedReceipt(r)
            if(old!=null)return@exclusiveProtectedResult finish(token,device,r,old)
            var intent=ledger.prepared(r)
            if(intent==null){
                if(state=="QUEUED"&&clean&&db.syncDao().pending()==0&&!ready)
                    return@exclusiveProtectedResult Outcome(r.commandId,"QUEUED")
                if(state=="COMMITTED"||!clean||db.syncDao().pending()!=0)
                    return@exclusiveProtectedResult Outcome(r.commandId,"PROTECTED_PENDING")
                if(AssistantCompetitionResultCreateProof(db){r.issuedAt}.preview(r) !is AssistantCompetitionResultCreateLocalResult.Ready)
                    return@exclusiveProtectedResult Outcome(r.commandId,"LOCAL_REFUSED")
                val reservation=call(token,device,epoch,"reserve",command(r)).t("state")
                if(reservation!="RESERVED")return@exclusiveProtectedResult Outcome(r.commandId,if(reservation=="ACKNOWLEDGED")"PROTECTED_PENDING" else reservation)
                val basis=call(token,device,epoch,"basis",command(r))
                if(basis.keys!=setOf("client_seq","client","result_absent")||basis["result_absent"]!=JsonPrimitive(true))
                    malformed()
                if(!admissionValid())return@exclusiveProtectedResult Outcome(r.commandId,"PROTECTED_PENDING")
                intent=ledger.create(r,basis.n("client_seq"),basis["client"]as? JsonObject?:malformed())
                    ?:return@exclusiveProtectedResult Outcome(r.commandId,"LOCAL_REFUSED")
            }
            val immutable=intent ?: malformed()
            beforeCommit()
            if(state!="COMMITTED"&&!ledger.exactPending(r,immutable))
                return@exclusiveProtectedResult Outcome(r.commandId,"PROTECTED_PENDING")
            val reply=call(token,device,epoch,"commit",command(r)+("result" to immutable.row))
            val finalState=reply.t("state")
            if(finalState!="COMMITTED")return@exclusiveProtectedResult Outcome(r.commandId,if(finalState=="ACKNOWLEDGED")"PROTECTED_PENDING" else finalState)
            if(reply.keys!=setOf("state","receipt","canonical","canonical_digest"))malformed()
            val receipt=reply["receipt"]as?JsonObject?:malformed()
            if(receipt.keys!=setOf("result_id","seq","version","updated_at")||receipt.t("result_id")!=r.resultId||receipt.i("version")!=1)
                malformed()
            afterCommit()
            val local=ledger.acknowledge(r,immutable,receipt.n("seq"),receipt.n("updated_at"),
                reply["canonical"]as?JsonObject?:malformed(),reply.t("canonical_digest"))
                ?:return@exclusiveProtectedResult Outcome(r.commandId,"PROTECTED_PENDING")
            val durable=ledger.acceptedReceipt(r)?:return@exclusiveProtectedResult Outcome(r.commandId,"PROTECTED_PENDING")
            if(durable.seq!=local.seq||durable.digest!=local.digest)malformed()
            finish(token,device,r,durable)
        }
    }
}
