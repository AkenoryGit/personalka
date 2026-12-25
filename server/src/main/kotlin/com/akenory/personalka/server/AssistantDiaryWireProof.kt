package com.akenory.personalka.server

import com.akenory.personalka.domain.assistant.*
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.sql.Connection

/** Synthetic only; fixture seeds already approved command, no browser/production enrollment or actual scope UI. */
class AssistantDiaryWireStage internal constructor(internal val sessionId:Long,internal val deviceId:String,internal val epoch:String)

private const val DIARY_CAP="assistant_diary_wire_proof_v1"
private const val DIARY_MOBILE="/api/v1/assistant/diary-wire-proof"
private fun JsonObject.dText(k:String)=(this[k] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
private fun JsonObject.dLong(k:String)=(this[k] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
private fun dState(state:String)=buildJsonObject{put("state",state)}
private fun AssistantDiaryRequest.refs():List<DiaryRowRef> = listOf(DiaryRowRef("training",trainingId),DiaryRowRef("participation",participationId),DiaryRowRef("training",requireNotNull(target).id))
private fun AssistantDiaryRequest.revision(ref:DiaryRowRef):DiaryRevision=when(ref){
    DiaryRowRef("training",trainingId)->trainingRevision
    DiaryRowRef("participation",participationId)->participationRevision
    else->requireNotNull(target).revision
}
private data class Base(val ref:DiaryRowRef,val seq:Long,val row:JsonObject)
private data class RowStamp(val version:Long,val updated:Long)
private data class Stored(
    val r:AssistantDiaryRequest,val seqs:Map<DiaryRowRef,Long>,val deps:String,val rev:Long,
    val epoch:String,val session:Long,val device:String,val state:String,val receipt:JsonArray?,
)

/** All operations explicit typed fields. No raw sync-row request; only synthetic actor can seed intent. */
internal class DiaryWireStore(val access:AssistantAccess,val auth:Auth,val stage:AssistantDiaryWireStage,val now:()->Long){
    private val grants=AssistantGrants(access,now)
    private fun revision(c:Connection,lock:Boolean=false):Long?{
        if(grants.eligible(c,auth.accounts)==null)return null
        return c.queryOne("SELECT revision FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read AND diary_read AND diary_create"+
            if(lock)" FOR UPDATE"else "",access.coachId){it.getLong(1)}
    }
    private fun fence(c:Connection)=c.queryOne("SELECT epoch FROM owner_sync_fence WHERE coach_id=?",access.coachId){it.getString(1)}==stage.epoch
    private fun mobile(c:Connection,token:String?,device:String?,epoch:String?,cap:String?):Boolean=
        token!=null&&device==stage.deviceId&&epoch==stage.epoch&&cap==DIARY_CAP&&fence(c)&&grants.eligible(c,auth.accounts)!=null&&
            c.queryOne("SELECT coach_id FROM coach_session WHERE id=? AND token_hash=? AND expires_at>now()",
                stage.sessionId,Accounts.tokenHash(token)){it.getString(1)}==access.coachId
    private fun deps(c:Connection):String{
        val pair=c.queryOne("SELECT COALESCE(max(seq),0),count(*) FROM sync_row WHERE owner IN (?,?)",access.coachId,Sync.CLUB){it.getLong(1) to it.getLong(2)}?:error("deps")
        val purge=c.queryOne("SELECT value FROM server_info WHERE key='sync_purged_seq'"){it.getString(1)}?:"0"
        return "${pair.first}:${pair.second}:$purge"
    }
    private fun readBases(c:Connection,r:AssistantDiaryRequest,seqs:Map<DiaryRowRef,Long>):List<Base>?{
        val target=r.target as? DiaryNextTarget.Training?:return null
        if(r.behavior==null||r.nextPlan==null||seqs.keys!=r.refs().toSet())return null
        val rows=mutableListOf<Base>()
        for(ref in r.refs()){
            val expected=r.revision(ref)
            val row=c.queryOne("SELECT seq,version,updated_at,data::text FROM sync_row WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL",
                access.coachId,ref.entity,ref.id){listOf(it.getLong(1),it.getLong(2),it.getLong(3)) to Json.parseToJsonElement(it.getString(4)).jsonObject}?:return null
            val (stamp,data)=row
            if(stamp[0]!=seqs[ref]||stamp[1]!=expected.version.toLong()||stamp[2]!=expected.updatedAt||data.dText("id")!=ref.id||
                data.dText("coachId")!=r.localCoachId||data.dLong("version")!=stamp[1]||data.dLong("updatedAt")!=stamp[2]||
                data["deletedAt"] !in listOf(null,JsonNull)||data.dText("scope")=="CLUB")return null
            rows+=Base(ref,stamp[0],data)
        }
        val t=rows[0].row;val p=rows[1].row;val next=rows[2].row
        fun own(t:JsonObject)=t.dText("owner")=="SELF"&&t.dText("conductedBy")=="SELF"&&t["seriesId"] in listOf(null,JsonNull)&&t["groupId"] in listOf(null,JsonNull)
        if(!own(t)||!own(next)||t.dText("status")!="DONE"||next.dText("status")!="PLANNED"||
            t.dText("start")!=r.start.toString()||next.dText("start")!=target.start.toString()||
            t.dLong("doneAt")==null||!t.dText("fact").isNullOrBlank()||!p.dText("behavior").isNullOrBlank()||
            !next.dText("plan").isNullOrBlank()||next["planCarriedFromId"] !in listOf(null,JsonNull)||next["planCarriedText"] !in listOf(null,JsonNull)||
            p.dText("trainingId")!=r.trainingId||p.dText("clientId")!=r.clientId||p.dText("status")!="ATTENDED"||p.dText("coach")!="SELF")return null
        // Exact one existing participation for source and next. Local actual domain also revalidates type/settings/next target.
        val nextPeople=c.query("SELECT data->>'clientId',data->>'status',data->>'coach' FROM sync_row WHERE owner=? AND entity='participation' AND deleted_at IS NULL AND data->>'trainingId'=?",
            access.coachId,target.id){listOf(it.getString(1),it.getString(2),it.getString(3))}
        if(nextPeople.singleOrNull()!=listOf(r.clientId,"EXPECTED","SELF"))return null
        val people=c.queryOne("SELECT count(*) FROM sync_row WHERE owner=? AND entity='participation' AND deleted_at IS NULL AND data->>'trainingId'=?",access.coachId,r.trainingId){it.getInt(1)}
        if(people!=1)return null
        return rows
    }
    /** Test fixture explicitly seeds a synthetic approved operation; never called by a route or main. */
    fun seed(c:Connection,r:AssistantDiaryRequest,seqs:Map<DiaryRowRef,Long>):Boolean{
        val rev=revision(c,true)?:return false
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        if(!fence(c)||AssistantDiaryRules.problem(r,now())!=null||readBases(c,r,seqs)==null)return false
        val target=r.target as DiaryNextTarget.Training
        c.update("""INSERT INTO assistant_diary_wire_proof_intent(command_id,coach_id,epoch,grant_revision,mobile_session_id,device_id,
            local_coach_id,training_id,client_id,participation_id,next_id,source_seq,source_version,source_updated_at,source_start,
            participation_seq,participation_version,participation_updated_at,next_seq,next_version,next_updated_at,next_start,
            fact,behavior,next_plan,deps_stamp,issued_at,expires_at,state)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'QUEUED')""",r.commandId,access.coachId,stage.epoch,rev,stage.sessionId,stage.deviceId,
            r.localCoachId,r.trainingId,r.clientId,r.participationId,target.id,seqs[DiaryRowRef("training",r.trainingId)],r.trainingRevision.version,r.trainingRevision.updatedAt,r.start.toString(),
            seqs[DiaryRowRef("participation",r.participationId)],r.participationRevision.version,r.participationRevision.updatedAt,
            seqs[DiaryRowRef("training",target.id)],target.revision.version,target.revision.updatedAt,target.start.toString(),
            r.fact,r.behavior,r.nextPlan,deps(c),r.issuedAt,r.expiresAt)
        return true
    }
    private fun stored(c:Connection,id:String):Stored?=c.queryOne("""SELECT command_id,local_coach_id,training_id,client_id,participation_id,next_id,
        source_seq,source_version,source_updated_at,source_start,participation_seq,participation_version,participation_updated_at,
        next_seq,next_version,next_updated_at,next_start,fact,behavior,next_plan,issued_at,expires_at,deps_stamp,grant_revision,
        epoch,mobile_session_id,device_id,state,receipt::text FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=? FOR UPDATE""",access.coachId,id){rs->
        val r=AssistantDiaryRequest(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),
            DiaryRevision(rs.getInt(8),rs.getLong(9)),DiaryRevision(rs.getInt(12),rs.getLong(13)),LocalDateTime.parse(rs.getString(10)),
            rs.getString(18),rs.getString(19),rs.getString(20),DiaryNextTarget.Training(rs.getString(6),DiaryRevision(rs.getInt(15),rs.getLong(16)),LocalDateTime.parse(rs.getString(17))),
            rs.getLong(21),rs.getLong(22))
        val seqs=r.refs().zip(listOf(rs.getLong(7),rs.getLong(11),rs.getLong(14))).toMap()
        Stored(r,seqs,rs.getString(23),rs.getLong(24),rs.getString(25),rs.getLong(26),rs.getString(27),rs.getString(28),rs.getString(29)?.let{Json.parseToJsonElement(it).jsonArray})
    }
    private fun bound(row:Stored)=row.epoch==stage.epoch&&row.session==stage.sessionId&&row.device==stage.deviceId
    private fun invalid(c:Connection,row:Stored,rev:Long?):String?=when{
        !bound(row)||row.rev!=rev||!fence(c)->"REVOKED"
        row.r.expiresAt<=now()->"EXPIRED"
        deps(c)!=row.deps||readBases(c,row.r,row.seqs)==null->"CONFLICT"
        else->null
    }
    private fun mark(c:Connection,row:Stored,state:String)=c.update("UPDATE assistant_diary_wire_proof_intent SET state=? WHERE coach_id=? AND command_id=? AND state IN ('QUEUED','RESERVED')",state,access.coachId,row.r.commandId)
    private fun reserved(c:Connection,row:Stored,ref:DiaryRowRef)=c.queryOne("SELECT command_id FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity=? AND row_id=?",
        access.coachId,stage.epoch,ref.entity,ref.id){it.getString(1)}==row.r.commandId
    private fun reserve(c:Connection,row:Stored,rev:Long?):JsonObject{
        if(row.state=="RESERVED")return invalid(c,row,rev)?.let{mark(c,row,it);dState(it)}?:dState(if(row.r.refs().all{reserved(c,row,it)})"RESERVED" else "CONFLICT")
        if(row.state!="QUEUED")return dState(row.state)
        invalid(c,row,rev)?.let{mark(c,row,it);return dState(it)}
        if(row.r.refs().any{ref->c.queryOne("SELECT 1 FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity=? AND row_id=?",
                access.coachId,stage.epoch,ref.entity,ref.id){true}==true}){mark(c,row,"CONFLICT");return dState("CONFLICT")}
        for(ref in row.r.refs())c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES (?,?,?,?,?)",
            access.coachId,stage.epoch,ref.entity,ref.id,row.r.commandId)
        mark(c,row,"RESERVED");return dState("RESERVED")
    }
    private fun payload(row:Stored)=buildJsonObject{
        val r=row.r;val target=r.target as DiaryNextTarget.Training
        put("command_id",r.commandId);put("epoch",row.epoch);put("state",row.state);put("local_coach_id",r.localCoachId)
        put("training_id",r.trainingId);put("client_id",r.clientId);put("participation_id",r.participationId);put("next_id",target.id)
        put("source_seq",row.seqs[DiaryRowRef("training",r.trainingId)]);put("source_version",r.trainingRevision.version);put("source_updated_at",r.trainingRevision.updatedAt);put("source_start",r.start.toString())
        put("participation_seq",row.seqs[DiaryRowRef("participation",r.participationId)]);put("participation_version",r.participationRevision.version);put("participation_updated_at",r.participationRevision.updatedAt)
        put("next_seq",row.seqs[DiaryRowRef("training",target.id)]);put("next_version",target.revision.version);put("next_updated_at",target.revision.updatedAt);put("next_start",target.start.toString())
        put("fact",r.fact);put("behavior",r.behavior);put("next_plan",r.nextPlan);put("issued_at",r.issuedAt);put("expires_at",r.expiresAt)
    }
    private fun stamps(a:JsonArray,receipt:Boolean=false):Map<DiaryRowRef,RowStamp>?{
        val rows=linkedMapOf<DiaryRowRef,RowStamp>()
        for(element in a){
            val obj=element as? JsonObject?:return null
            if(obj.keys!=setOf("entity","id","version","updated_at")+(if(receipt)setOf("seq")else emptySet()))return null
            val key=DiaryRowRef(obj.dText("entity")?:return null,obj.dText("id")?:return null)
            if(key in rows)return null
            rows[key]=RowStamp(obj.dLong("version")?:return null,obj.dLong("updated_at")?:return null)
        }
        return rows
    }
    private fun receipt(row:Stored)=buildJsonObject{put("state",row.state);row.receipt?.let{put("rows",it)}}
    private fun commit(c:Connection,row:Stored,rev:Long?,provided:JsonArray):JsonObject{
        val given=stamps(provided)?:return dState("CONFLICT")
        if(!bound(row))return dState("REVOKED")
        if(row.state in listOf("COMMITTED","ACKNOWLEDGED"))
            return if(row.receipt?.let{stamps(it,true)}==given)receipt(row)else dState("CONFLICT")
        if(row.state!="RESERVED")return dState(row.state)
        invalid(c,row,rev)?.let{mark(c,row,it);return dState(it)}
        val bases=readBases(c,row.r,row.seqs)?:return dState("CONFLICT")
        if(given.keys!=row.seqs.keys||row.r.refs().any{!reserved(c,row,it)}||
            given.any{(ref,stamp)->stamp.version!=row.r.revision(ref).version.toLong()+1||stamp.updated<=row.r.revision(ref).updatedAt||stamp.updated>now()}){
            mark(c,row,"CONFLICT");return dState("CONFLICT")
        }
        // All three preconditions validated before first mutation; any missing RETURNING throws so the entire PostgreSQL txn rolls back.
        val results=buildJsonArray{
            for((i,base) in bases.withIndex()){
                val stamp=given.getValue(base.ref)
                val patch=when(i){
                    0->mapOf("fact" to JsonPrimitive(row.r.fact))
                    1->mapOf("behavior" to JsonPrimitive(requireNotNull(row.r.behavior)))
                    else->mapOf("plan" to JsonPrimitive(requireNotNull(row.r.nextPlan)),"planCarriedFromId" to JsonPrimitive(row.r.trainingId),"planCarriedText" to JsonPrimitive(requireNotNull(row.r.nextPlan)))
                }
                val data=JsonObject(base.row+patch+mapOf("version" to JsonPrimitive(stamp.version),"updatedAt" to JsonPrimitive(stamp.updated)))
                val seq=c.queryOne("""UPDATE sync_row SET version=?,updated_at=?,device_id=?,data=?::jsonb,seq=nextval('sync_seq')
                    WHERE owner=? AND entity=? AND id=? AND seq=? AND deleted_at IS NULL RETURNING seq""",stamp.version,stamp.updated,stage.deviceId,data.toString(),
                    access.coachId,base.ref.entity,base.ref.id,base.seq){it.getLong(1)}?:error("atomic diary CAS precondition")
                addJsonObject{put("entity",base.ref.entity);put("id",base.ref.id);put("seq",seq);put("version",stamp.version);put("updated_at",stamp.updated)}
            }
        }
        c.update("UPDATE assistant_diary_wire_proof_intent SET state='COMMITTED',receipt=?::jsonb WHERE coach_id=? AND command_id=? AND state='RESERVED'",
            results.toString(),access.coachId,row.r.commandId)
        return receipt(row.copy(state="COMMITTED",receipt=results))
    }
    private fun ack(c:Connection,row:Stored,provided:JsonArray):JsonObject{
        if(!bound(row)||provided!=row.receipt)return dState("CONFLICT")
        if(row.state=="ACKNOWLEDGED")return receipt(row)
        if(row.state!="COMMITTED")return dState("CONFLICT")
        // Verify all current canonical seq and reservations before any release.
        for(element in provided){
            val obj=element.jsonObject;val ref=DiaryRowRef(requireNotNull(obj.dText("entity")),requireNotNull(obj.dText("id")))
            val seq=c.queryOne("SELECT seq FROM sync_row WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL",access.coachId,ref.entity,ref.id){it.getLong(1)}
            if(seq!=obj.dLong("seq")||!reserved(c,row,ref))return dState("CONFLICT")
        }
        c.update("UPDATE assistant_diary_wire_proof_intent SET state='ACKNOWLEDGED' WHERE coach_id=? AND command_id=? AND state='COMMITTED'",access.coachId,row.r.commandId)
        c.update("DELETE FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND command_id=?",access.coachId,stage.epoch,row.r.commandId)
        return receipt(row.copy(state="ACKNOWLEDGED"))
    }
    fun handle(c:Connection,token:String?,body:JsonObject,action:String):JsonObject?{
        val rev=revision(c,true)
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        if(!mobile(c,token,body.dText("device_id"),body.dText("epoch"),body.dText("capability")))return null
        if(action=="poll"){
            val id=c.queryOne("SELECT command_id FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND epoch=? AND state IN ('QUEUED','RESERVED','COMMITTED') ORDER BY issued_at,command_id LIMIT 1",access.coachId,stage.epoch){it.getString(1)}
            val row=id?.let{stored(c,it)}?:return buildJsonObject{put("command",JsonNull)}
            if(!bound(row))return null
            if(row.state!="COMMITTED")invalid(c,row,rev)?.let{mark(c,row,it);return buildJsonObject{put("command",JsonNull)}}
            return buildJsonObject{put("command",payload(row))}
        }
        val row=stored(c,body.dText("command_id")?:return null)?:return null
        if(!bound(row))return null
        return when(action){
            "reserve"->reserve(c,row,rev)
            "refuse"->{if(row.state in listOf("QUEUED","RESERVED")){mark(c,row,"CONFLICT");dState("CONFLICT")}else dState(row.state)}
            "commit"->commit(c,row,rev,body["rows"] as? JsonArray?:return null)
            "ack"->ack(c,row,body["rows"] as? JsonArray?:return null)
            else->null
        }
    }
}

internal fun Route.assistantDiaryWireProof(database:Database,auth:Auth,access:AssistantAccess,now:()->Long,stage:AssistantDiaryWireStage){
    val store=DiaryWireStore(access,auth,stage,now);val limits=RateLimit(30,now)
    for(action in listOf("poll","reserve","refuse","commit","ack"))post("$DIARY_MOBILE/$action"){
        if(!limits.allow("diary-"+action))return@post call.respond(HttpStatusCode.TooManyRequests)
        val body=call.receiveObject()
        val keys=setOf("device_id","epoch","capability")+(if(action=="poll")emptySet() else setOf("command_id"))+
            (if(action in listOf("commit","ack"))setOf("rows")else emptySet())
        if(body.keys!=keys)return@post call.respond(HttpStatusCode.BadRequest)
        val result=database.tx{c->store.handle(c,call.bearer(),body,action)}?:return@post call.respond(HttpStatusCode.Forbidden)
        call.respondJson(result)
    }
}
