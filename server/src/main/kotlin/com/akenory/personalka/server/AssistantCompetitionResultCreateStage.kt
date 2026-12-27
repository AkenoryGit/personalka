package com.akenory.personalka.server

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.serialization.json.*
import java.sql.Connection

/** Explicit synthetic entrypoint only. Main service runtime never constructs this stage yet. */
class AssistantCompetitionResultCreateStage internal constructor(
    internal val owner:String,internal val cohort:OwnerProtectedCohortProof,internal val lease:AssistantInstallationLeaseProof,
    internal val registry:OwnerProtectedCasProof,internal val keys:DiaryPayloadKeys,
)

internal class AssistantResultDeviceReadyProof(private val owner:String,private val cohort:OwnerProtectedCohortProof,private val lease:AssistantInstallationLeaseProof){
    private fun cursor(c:Connection)=maxOf(c.queryOne("SELECT COALESCE(max(seq),0) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)}?:0,
        c.queryOne("SELECT value FROM server_info WHERE key='sync_purged_seq'"){it.getString(1).toLong()}?:0)
    /** Capability only, not a grant. Old clients never send this report. All current devices must cover the selected cohort. */
    fun report(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,epoch:String,reported:Long,pending:Long,capability:String):Boolean{
        if(coach.id!=owner||credential==null||pending!=0L||capability!=AssistantCompetitionResultCreateStore.CAPABILITY)return false
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        if(cohort.selection(c)?.epoch!=epoch||!lease.boundDevice(c,coach,session,credential,device)||reported!=cursor(c))return false
        return c.update("""INSERT INTO assistant_result_device_ready_proof(coach_id,session_id,installation_id,device_id,epoch,cursor)
          VALUES(?,?,?,?,?,?) ON CONFLICT(coach_id,session_id) DO UPDATE SET installation_id=excluded.installation_id,device_id=excluded.device_id,
          epoch=excluded.epoch,cursor=excluded.cursor,reported_at=now()""",owner,session,credential.installation,device,epoch,reported)==1
    }
    fun ready(c:Connection):Boolean{
        val selected=cohort.selection(c)?:return false
        val current=cursor(c)
        val active=c.queryOne("SELECT count(*) FROM coach_session WHERE coach_id=? AND expires_at>now()",owner){it.getInt(1)}?:0
        if(active<=0)return false
        return c.queryOne("""SELECT count(*) FROM assistant_result_device_ready_proof r JOIN coach_session s ON s.id=r.session_id AND s.coach_id=r.coach_id
          JOIN assistant_installation_proof i ON i.coach_id=r.coach_id AND i.session_id=r.session_id AND i.installation_id=r.installation_id AND i.device_id=r.device_id AND NOT i.revoked
          WHERE r.coach_id=? AND r.epoch=? AND r.cursor=? AND r.reported_at>now()-interval '5 minutes' AND s.expires_at>now()""",owner,selected.epoch,current){it.getInt(1)}==active
    }
}
internal fun Route.assistantCompetitionResultCreateProof(database:Database,auth:Auth,access:AssistantAccess,now:()->Long,stage:AssistantCompetitionResultCreateStage){
    require(stage.owner==access.coachId)
    val ready=AssistantResultDeviceReadyProof(stage.owner,stage.cohort,stage.lease)
    val store=AssistantCompetitionResultCreateStore(access,auth,stage.cohort,stage.lease,stage.registry,stage.keys,now,ready::ready)
    val limits=RateLimit(30,now)
    assistantCompetitionResultBrowserProof(database,access,now,store)
    assistantCompetitionResultGrantProof(database,auth,access,now,ready::ready)
    val root="/api/v1/assistant/competition-result-create"
    for(action in listOf("permit","readiness","next","reserve","basis","commit","ack"))post("$root/$action"){
        if(!limits.allow("result-"+action))return@post call.respond(HttpStatusCode.TooManyRequests)
        val body=call.receiveObject()
        val required=setOf("device_id","epoch","capability")+(when(action){
            "readiness"->setOf("cursor","pending")
            "permit","next"->emptySet()
            "commit"->setOf("command_id","result")
            "ack"->setOf("command_id","seq","canonical_digest")
            else->setOf("command_id")
        })
        if(body.keys!=required||body.toString().length>20_000)return@post call.respond(HttpStatusCode.BadRequest)
        fun n(k:String)=(body[k]as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
        fun t(k:String)=(body[k]as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
        val token=call.bearer()?:return@post call.respond(HttpStatusCode.Unauthorized)
        val credential=call.installationProofCredential()?:return@post call.respond(HttpStatusCode.Unauthorized)
        val device=t("device_id")?:return@post call.respond(HttpStatusCode.BadRequest)
        val epoch=t("epoch")?:return@post call.respond(HttpStatusCode.BadRequest)
        val capability=t("capability")?:return@post call.respond(HttpStatusCode.BadRequest)
        val id=t("command_id")
        if(!device.matches(Regex("[A-Za-z0-9_-]{1,64}"))||!epoch.matches(Regex("[A-Za-z0-9_-]{1,128}"))||
            capability!=AssistantCompetitionResultCreateStore.CAPABILITY||(action !in setOf("permit","readiness","next")&&(id==null||!id.matches(Regex("[A-Za-z0-9_-]{1,64}")))))
            return@post call.respond(HttpStatusCode.BadRequest)
        val result=database.tx{c->
            val (coach,session)=auth.accounts.session(c,token)?:return@tx null
            if(coach.id!=stage.owner)return@tx null
            val actualEpoch=if(id==null)stage.cohort.selection(c)?.epoch else c.queryOne("SELECT epoch FROM assistant_result_create_intent WHERE coach_id=? AND command_id=?",stage.owner,id){it.getString(1)}
            if(actualEpoch!=epoch)return@tx null
            when(action){
                "permit"->{
                    if(AssistantGrants(access,now).eligible(c,auth.accounts)==null||!stage.lease.boundDevice(c,coach,session,credential,device))return@tx null
                    val selection=stage.cohort.selection(c)?:return@tx null
                    val selected=selection.session==session&&selection.device==device&&selection.installation==credential.installation
                    val scope=c.queryOne("SELECT result_competition_create FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read",stage.owner){it.getBoolean(1)}==true
                    val recovery=c.queryOne("SELECT 1 FROM assistant_result_create_intent WHERE coach_id=? AND mobile_session_id=? AND installation_id=? AND device_id=? AND state IN ('RESERVED','COMMITTED') LIMIT 1",stage.owner,session,credential.installation,device){true}==true
                    buildJsonObject{put("epoch",epoch);put("installation_id",credential.installation);put("device_id",device);put("result_enabled",selected&&(scope||recovery))}
                }
                "readiness"->if(AssistantGrants(access,now).eligible(c,auth.accounts)!=null&&ready.report(c,coach,session,credential,device,epoch,n("cursor")?:-1,n("pending")?:-1,capability))
                    buildJsonObject{put("state","READY");put("all_ready",ready.ready(c))}else null
                "next"->store.next(c,coach,session,credential,device,capability)
                "reserve"->store.reserve(c,coach,session,credential,device,capability,requireNotNull(id))
                "basis"->store.basis(c,coach,session,credential,device,capability,requireNotNull(id))
                "commit"->(body["result"]as? JsonObject)?.let{store.commit(c,coach,session,credential,device,capability,requireNotNull(id),it)}
                "ack"->store.acknowledge(c,coach,session,credential,device,capability,requireNotNull(id),n("seq")?:-1,t("canonical_digest").orEmpty())
                else->null
            }
        }?:return@post call.respond(HttpStatusCode.Forbidden)
        call.response.header("Cache-Control","private, no-store");call.respondJson(result)
    }
}
