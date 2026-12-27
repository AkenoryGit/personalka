package com.akenory.personalka.server

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.serialization.json.*
import java.sql.Connection

/** Distinct opt-in runtime/capability. Existing result/card and old move/diary contracts stay unchanged. */
class AssistantLinkedCompetitionResultCreateStage internal constructor(
    internal val owner:String,internal val cohort:OwnerProtectedCohortProof,internal val lease:AssistantInstallationLeaseProof,
    internal val registry:OwnerProtectedCasProof,internal val keys:DiaryPayloadKeys,
){
    internal fun keysReady(c:Connection)=c.query("SELECT DISTINCT payload_key_id FROM assistant_linked_result_create_intent WHERE coach_id=? AND payload_cipher IS NOT NULL",owner){it.getString(1)}.all(keys::canRead)
    internal fun ready(c:Connection)=keysReady(c)&&AssistantLinkedResultDeviceReadyProof(owner,cohort,lease).ready(c)
}

internal class AssistantLinkedResultDeviceReadyProof(private val owner:String,private val cohort:OwnerProtectedCohortProof,private val lease:AssistantInstallationLeaseProof){
    private fun cursor(c:Connection)=maxOf(c.queryOne("SELECT COALESCE(max(seq),0) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)}?:0,
        c.queryOne("SELECT value FROM server_info WHERE key='sync_purged_seq'"){it.getString(1).toLong()}?:0)
    private data class RegistryStamp(val cursor:Long,val count:Int,val digest:String)
    /** Exact own protected start/result registry, reciprocal pair marker and current sequence. */
    private fun registry(c:Connection,epoch:String):RegistryStamp?{
        val seq=cursor(c)
        val rows=c.query("""SELECT r.entity,r.row_id,r.epoch,s.seq,s.deleted_at FROM owner_protected_row_proof r
            LEFT JOIN sync_row s ON s.owner=r.coach_id AND s.entity=r.entity AND s.id=r.row_id
            WHERE r.coach_id=? AND r.entity IN ('result','competition_start') ORDER BY r.entity,r.row_id LIMIT 20001""",owner){rs->
            val entity=rs.getString(1);val row=rs.getString(2);val e=rs.getString(3);val stamp=rs.getLong(4)
            if(e!=epoch||stamp<=0||rs.getObject(5)!=null||!row.matches(Regex("[A-Za-z0-9_-]{1,64}")))null else "$entity:$row:$stamp"
        }
        if(rows.size>20000||rows.any{it==null})return null
        // Every protected start must be linked to a committed pair, and every committed pair must have both protected rows.
        val mismatch=c.queryOne("""SELECT count(*) FROM owner_linked_competition_result_proof l
          LEFT JOIN owner_protected_row_proof a ON a.coach_id=l.coach_id AND a.entity='competition_start' AND a.row_id=l.start_id AND a.epoch=l.epoch
          LEFT JOIN owner_protected_row_proof b ON b.coach_id=l.coach_id AND b.entity='result' AND b.row_id=l.result_id AND b.epoch=l.epoch
          WHERE l.coach_id=? AND l.committed_start_seq IS NOT NULL AND (l.epoch<>? OR a.row_id IS NULL OR b.row_id IS NULL)""",owner,epoch){it.getInt(1)}
        val orphan=c.queryOne("""SELECT count(*) FROM owner_protected_row_proof a WHERE a.coach_id=? AND a.entity='competition_start'
           AND NOT EXISTS(SELECT 1 FROM owner_linked_competition_result_proof l WHERE l.coach_id=a.coach_id AND l.start_id=a.row_id AND l.epoch=a.epoch AND l.committed_start_seq IS NOT NULL)""",owner){it.getInt(1)}
        if(mismatch!=0||orphan!=0)return null
        val digest=AssistantAccess.digest(seq.toString()+"|"+rows.joinToString("|")).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        return RegistryStamp(seq,rows.size,digest)
    }
    fun report(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,epoch:String,reported:Long,pending:Long,capability:String,registryCount:Long,registryDigest:String):Boolean{
        if(coach.id!=owner||credential==null||pending!=0L||capability!=AssistantLinkedCompetitionResultCreateStore.CAPABILITY)return false
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        if(cohort.selection(c)?.epoch!=epoch||!lease.boundDevice(c,coach,session,credential,device))return false
        val expected=registry(c,epoch)?:return false
        if(reported!=expected.cursor||registryCount!=expected.count.toLong()||registryDigest!=expected.digest)return false
        return c.update("""INSERT INTO assistant_linked_result_device_ready_proof(coach_id,session_id,installation_id,device_id,epoch,cursor,registry_count,registry_digest)
          VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(coach_id,session_id) DO UPDATE SET installation_id=excluded.installation_id,device_id=excluded.device_id,
          epoch=excluded.epoch,cursor=excluded.cursor,registry_count=excluded.registry_count,registry_digest=excluded.registry_digest,reported_at=now()""",
          owner,session,credential.installation,device,epoch,reported,expected.count,expected.digest)==1
    }
    fun ready(c:Connection):Boolean{
        val selected=cohort.selection(c)?:return false
        val expected=registry(c,selected.epoch)?:return false
        val active=c.queryOne("SELECT count(*) FROM coach_session WHERE coach_id=? AND expires_at>now()",owner){it.getInt(1)}?:0
        if(active<=0)return false
        return c.queryOne("""SELECT count(*) FROM assistant_linked_result_device_ready_proof r JOIN coach_session s ON s.id=r.session_id AND s.coach_id=r.coach_id
          JOIN assistant_installation_proof i ON i.coach_id=r.coach_id AND i.session_id=r.session_id AND i.installation_id=r.installation_id AND i.device_id=r.device_id AND NOT i.revoked
          WHERE r.coach_id=? AND r.epoch=? AND r.cursor=? AND r.registry_count=? AND r.registry_digest=?
          AND r.reported_at>now()-interval '5 minutes' AND s.expires_at>now()""",owner,selected.epoch,expected.cursor,expected.count,expected.digest){it.getInt(1)}==active
    }
}
internal fun Route.assistantLinkedCompetitionResultCreateProof(database:Database,auth:Auth,access:AssistantAccess,now:()->Long,
    stage:AssistantLinkedCompetitionResultCreateStage,store:AssistantLinkedCompetitionResultCreateStore,mcp:McpBatches?=null){
    require(stage.owner==access.coachId)
    val ready=AssistantLinkedResultDeviceReadyProof(stage.owner,stage.cohort,stage.lease)
    val grants=AssistantGrants(access,now);val limits=RateLimit(30,now)
    assistantLinkedCompetitionResultGrantProof(database,auth,access,now,stage::ready,
        enabled={grants.status(it,auth.accounts).linkedResult},save={c,rev,on->grants.saveLinkedResultScope(c,auth.accounts,rev,on){stage.ready(c)}})
    val root="/api/v1/assistant/linked-competition-result-create"
    for(action in listOf("permit","readiness","next","reserve","basis","commit","ack"))post("$root/$action"){
        if(!limits.allow("linked-result-"+action))return@post call.respond(HttpStatusCode.TooManyRequests)
        val body=call.receiveObject()
        val required=setOf("device_id","epoch","capability")+(when(action){
            "readiness"->setOf("cursor","pending","registry_count","registry_digest")
            "permit","next"->emptySet()
            "commit"->setOf("command_id","rows")
            "ack"->setOf("command_id","start_seq","result_seq","canonical_digest")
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
            capability!=AssistantLinkedCompetitionResultCreateStore.CAPABILITY||(action !in setOf("permit","readiness","next")&&(id==null||!id.matches(Regex("[A-Za-z0-9_-]{1,64}")))))
            return@post call.respond(HttpStatusCode.BadRequest)
        val result=database.tx{c->
            val (coach,session)=auth.accounts.session(c,token)?:return@tx null
            if(coach.id!=stage.owner)return@tx null
            val actualEpoch=if(id==null)stage.cohort.selection(c)?.epoch else c.queryOne("SELECT epoch FROM assistant_linked_result_create_intent WHERE coach_id=? AND command_id=?",stage.owner,id){it.getString(1)}
            if(actualEpoch!=epoch)return@tx null
            when(action){
                "permit"->{
                    if(grants.eligible(c,auth.accounts)==null||!stage.lease.boundDevice(c,coach,session,credential,device))return@tx null
                    val selection=stage.cohort.selection(c)?:return@tx null
                    val selected=selection.session==session&&selection.device==device&&selection.installation==credential.installation
                    val scope=c.queryOne("SELECT result_linked_create FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read",stage.owner){it.getBoolean(1)}==true
                    val recovery=c.queryOne("SELECT 1 FROM assistant_linked_result_create_intent WHERE coach_id=? AND mobile_session_id=? AND installation_id=? AND device_id=? AND state IN ('RESERVED','COMMITTED') LIMIT 1",stage.owner,session,credential.installation,device){true}==true
                    buildJsonObject{put("epoch",epoch);put("installation_id",credential.installation);put("device_id",device);put("linked_result_enabled",selected&&(scope||recovery))}
                }
                "readiness"->if(grants.eligible(c,auth.accounts)!=null&&ready.report(c,coach,session,credential,device,epoch,n("cursor")?:-1,n("pending")?:-1,capability,n("registry_count")?:-1,t("registry_digest").orEmpty()))
                    buildJsonObject{put("state","READY");put("all_ready",ready.ready(c))}else null
                "next"->store.next(c,coach,session,credential,device,capability,mcp)
                "reserve"->store.reserve(c,coach,session,credential,device,capability,requireNotNull(id))
                "basis"->store.basis(c,coach,session,credential,device,capability,requireNotNull(id))
                "commit"->(body["rows"]as? JsonObject)?.let{store.commit(c,coach,session,credential,device,capability,requireNotNull(id),it)}
                "ack"->store.acknowledge(c,coach,session,credential,device,capability,requireNotNull(id),n("start_seq")?:-1,n("result_seq")?:-1,t("canonical_digest").orEmpty())
                else->null
            }
        }?:return@post call.respond(HttpStatusCode.Forbidden)
        call.response.header("Cache-Control","private, no-store");call.respondJson(result)
    }
}
