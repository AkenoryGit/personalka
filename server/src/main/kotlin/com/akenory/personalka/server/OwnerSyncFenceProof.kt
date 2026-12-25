package com.akenory.personalka.server

import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.sql.Connection
import io.ktor.http.HttpStatusCode

/**
 * Synthetic-only proof of an owner fence and authenticated mobile per-row CAS. No assistant cookie,
 * no production config or enrollment route. This is not a general sync replacement.
 * The only typed payload is an ordinary mobile edit to plan of an existing own training.
 */
class OwnerSyncFenceProof internal constructor(
    private val owner: String, private val sessions: Map<Long, String>,
    private val ordinarySession: Long? = null, private val multipleOrdinaryProof: Boolean = false,
    private val canonicalClockProof: Boolean = false, private val now: () -> Long,
) {
    private fun epoch(c: Connection, coach: Coach): String? =
        if (coach.id != owner) null else c.queryOne("SELECT epoch FROM owner_sync_fence WHERE coach_id=?", owner) { it.getString(1) }


    /** Optional exact selected session for synthetic ordinary sync; all other fenced legacy requests fail closed. */
    fun ordinary(c:Connection,coach:Coach,session:Long?,device:String?,capability:String?,epochHeader:String?):Boolean{
        if(coach.id!=owner)return false
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        val ep=epoch(c,coach)?:return false
        val selected=if(multipleOrdinaryProof)session?:throw Errors.updateRequired() else ordinarySession?:throw Errors.updateRequired()
        if(session!=selected||device.isNullOrBlank()||sessions[selected]!=device||
            capability!="single_executor_proof_v1"||epochHeader!=ep)throw Errors.updateRequired()
        return true
    }

    private fun reserved(c:Connection,id:String,entity:String,epoch:String):Boolean=
        c.queryOne("SELECT 1 FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity=? AND row_id=?",owner,epoch,entity,id){true}==true

    /** Whole ordinary batch refused, never 'stale' or accepted for reserved rows. */
    fun rejectReservedPush(c:Connection,coach:Coach,changes:List<Change>){
        val ep=epoch(c,coach)?:return
        if(changes.any{reserved(c,it.id,it.entity,ep)})throw ApiException(HttpStatusCode.Conflict,"protected_row_pending","Защищённая запись требует подтверждения")
    }

    private fun forbidden(): Nothing = throw ApiException(HttpStatusCode.Forbidden,"forbidden","Недоступно")
    private fun bad(): Nothing = throw Errors.badRequest("Неверная команда")
    private fun conflict() = buildJsonObject { put("status","conflict") }
    private fun accepted(op:String,seq:Long,version:Long,updated:Long) = buildJsonObject {
        put("status","accepted");put("operation_id",op);put("seq",seq);put("version",version);put("updated_at",updated)
    }
    private data class Receipt(val session:Long,val device:String,val hash:ByteArray,val seq:Long,val version:Long,val updated:Long)

    fun plan(c:Connection,coach:Coach,session:Long,body:JsonObject): JsonObject {
        if(coach.id!=owner) forbidden()
        val device=body.text("device_id")
        if(sessions[session]!=device || device.isBlank() || (ordinarySession!=null&&session!=ordinarySession)) forbidden()
        if(body.keys!=setOf("schema_version","device_id","capability","epoch","operation_id","training_id","base_seq","version","updated_at","plan")) bad()
        if(body.text("capability")!="owner_cas_plan_proof_v1") forbidden()
        fun num(name:String):Long=(body[name] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?:bad()
        val epochValue=body.text("epoch")
        val op=body.text("operation_id")
        val id=body.text("training_id")
        val base=num("base_seq");val ver=num("version");val updated=num("updated_at")
        val plan=body["plan"]?.let { it as? JsonPrimitive }?.takeIf{it.isString}?.content ?:bad()
        if(!op.matches(Regex("[A-Za-z0-9_-]{16,64}"))||id.isBlank()||id.length>64||base<=0||ver<=1||updated<=0||plan.isBlank()||plan.length>2048)bad()
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))") {}
        if(epoch(c,coach)!=epochValue || epochValue.isBlank() || ((ordinarySession!=null||multipleOrdinaryProof)&&!reserved(c,id,"training",epochValue)))forbidden()
        // Fingerprint immutable typed command; no content persisted in receipt or emitted in logs.
        val normalized=buildJsonObject {
            put("device_id",device);put("epoch",epochValue);put("operation_id",op);put("training_id",id)
            put("base_seq",base);put("version",ver);put("updated_at",updated);put("plan",plan)
        }
        val digest=MessageDigest.getInstance("SHA-256").digest(normalized.toString().toByteArray(Charsets.UTF_8))
        val receipt=c.queryOne("""SELECT session_id,device_id,request_hash,canonical_seq,canonical_version,canonical_updated_at
            FROM owner_sync_cas_receipt WHERE coach_id=? AND epoch=? AND operation_id=?""",owner,epochValue,op){
            Receipt(it.getLong(1),it.getString(2),it.getBytes(3),it.getLong(4),it.getLong(5),it.getLong(6))
        }
        if(receipt!=null){
            if(receipt.session!=session||receipt.device!=device||!MessageDigest.isEqual(receipt.hash,digest))return conflict()
            return accepted(op,receipt.seq,receipt.version,receipt.updated)
        }
        val row=c.queryOne("""SELECT seq,version,updated_at,data::text FROM sync_row
            WHERE owner=? AND entity='training' AND id=? AND deleted_at IS NULL""",owner,id){
            listOf(it.getLong(1),it.getLong(2),it.getLong(3)) to (Json.parseToJsonElement(it.getString(4)) as JsonObject)
        }?:return conflict()
        val (stamp,data)=row
        if(stamp[0]!=base || stamp[1]+1!=ver || (!canonicalClockProof&&(updated<=stamp[2] || updated>now())) ||
            data.text("id")!=id || (data["version"] as? JsonPrimitive)?.longOrNull!=stamp[1] ||
            (data["updatedAt"] as? JsonPrimitive)?.longOrNull!=stamp[2] || data.text("owner")!="SELF" || data.text("conductedBy")!="SELF" ||
            data.text("status")!="PLANNED" || data["groupId"] !in listOf(null,JsonNull) ||
            data["seriesId"] !in listOf(null,JsonNull) || data["planCarriedFromId"] !in listOf(null,JsonNull) ||
            data["planCarriedText"] !in listOf(null,JsonNull) || data.text("scope")=="CLUB")return conflict()
        val canonicalUpdated=if(canonicalClockProof){ if(stamp[2]==Long.MAX_VALUE)return conflict();maxOf(now(),stamp[2]+1) }else updated
        val changed=JsonObject(data+mapOf("plan" to JsonPrimitive(plan),"version" to JsonPrimitive(ver),"updatedAt" to JsonPrimitive(canonicalUpdated)))
        val seq=c.queryOne("""UPDATE sync_row SET version=?,updated_at=?,device_id=?,data=?::jsonb,seq=nextval('sync_seq')
            WHERE owner=? AND entity='training' AND id=? AND seq=? AND deleted_at IS NULL RETURNING seq""",
            ver,canonicalUpdated,device,changed.toString(),owner,id,base){it.getLong(1)}?:return conflict()
        c.update("""INSERT INTO owner_sync_cas_receipt
            (coach_id,epoch,operation_id,session_id,device_id,request_hash,canonical_seq,canonical_version,canonical_updated_at)
            VALUES(?,?,?,?,?,?,?,?,?)""",owner,epochValue,op,session,device,digest,seq,ver,canonicalUpdated)
        return accepted(op,seq,ver,canonicalUpdated)
    }

    /** Ordinary mobile proof read; returns only exact enrolled owner's single live training canonical snapshot. */
    fun read(c:Connection,coach:Coach,session:Long,body:JsonObject):JsonObject{
        if(coach.id!=owner)forbidden()
        val device=body.text("device_id")
        if(device.isBlank()||sessions[session]!=device||(ordinarySession!=null&&session!=ordinarySession))forbidden()
        if(body.keys!=setOf("schema_version","device_id","capability","epoch","training_id"))bad()
        if(body.text("capability")!="owner_cas_plan_proof_v1")forbidden()
        val epochValue=body.text("epoch")
        val id=body.text("training_id")
        if(id.isBlank()||id.length>64)bad()
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        if(epoch(c,coach)!=epochValue||epochValue.isBlank()||((ordinarySession!=null||multipleOrdinaryProof)&&!reserved(c,id,"training",epochValue)))forbidden()
        val row=c.queryOne("""SELECT seq,version,updated_at,data::text FROM sync_row
            WHERE owner=? AND entity='training' AND id=? AND deleted_at IS NULL""",owner,id){
            listOf(it.getLong(1),it.getLong(2),it.getLong(3)) to (Json.parseToJsonElement(it.getString(4)) as JsonObject)
        }?:return buildJsonObject{put("status","unavailable")}
        val (stamp,data)=row
        if(data.text("id")!=id||data.text("scope")=="CLUB"||data.text("owner")!="SELF"||
            data.text("conductedBy")!="SELF"||data.text("status")!="PLANNED"||
            data["groupId"] !in listOf(null,JsonNull)||data["seriesId"] !in listOf(null,JsonNull)||
            (data["version"] as? JsonPrimitive)?.longOrNull!=stamp[1]||
            (data["updatedAt"] as? JsonPrimitive)?.longOrNull!=stamp[2])return buildJsonObject{put("status","unavailable")}
        return buildJsonObject{put("status","canonical");put("seq",stamp[0]);put("data",data)}
    }
}
