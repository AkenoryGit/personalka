package com.akenory.personalka.server

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.sql.Connection

/** Ordinary-sync protection, independent of assistant write issue/admission. */
interface ProtectedOrdinaryGuard{
    fun protectedEpoch(c:Connection,coachId:String,entity:String,rowId:String):String?
    fun hasRows(c:Connection,coachId:String):Boolean
    fun protectedEpochs(c:Connection,coachId:String,rows:List<Pair<String,String>>):Map<Pair<String,String>,String>
    fun ordinary(c:Connection,coach:Coach,device:String,changes:List<Change>,sync:Sync):List<Pair<PushResult,Long?>>
    fun write(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,body:JsonObject):JsonObject
    fun acknowledge(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,body:JsonObject):JsonObject
}
/** Guard-only composition: every authenticated coach is checked only against its own persisted registry.
 * It remains active if assistant grants, flags, cohort, browser and worker issue routes are disabled.
 * No global restriction; no records means normal LWW with the existing sync transaction. */
class ProtectedRegistryGuard(private val now:()->Long):ProtectedOrdinaryGuard{
    private fun forOwner(owner:String)=OwnerProtectedCasProof(owner,AssistantInstallationLeaseProof(owner),now)
    override fun protectedEpoch(c:Connection,coachId:String,entity:String,rowId:String)=forOwner(coachId).protectedEpoch(c,coachId,entity,rowId)
    override fun hasRows(c:Connection,coachId:String)=forOwner(coachId).hasRows(c,coachId)
    override fun protectedEpochs(c:Connection,coachId:String,rows:List<Pair<String,String>>)=forOwner(coachId).protectedEpochs(c,coachId,rows)
    override fun ordinary(c:Connection,coach:Coach,device:String,changes:List<Change>,sync:Sync)=forOwner(coach.id).ordinary(c,coach,device,changes,sync)
    override fun write(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,body:JsonObject):JsonObject{
        val guard=forOwner(coach.id)
        if(!guard.hasRows(c,coach.id))throw ApiException(HttpStatusCode.NotFound,"not_found","Недоступно")
        return guard.write(c,coach,session,credential,body)
    }
    override fun acknowledge(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,body:JsonObject):JsonObject{
        val guard=forOwner(coach.id)
        if(!guard.hasRows(c,coach.id))throw ApiException(HttpStatusCode.NotFound,"not_found","Недоступно")
        return guard.acknowledge(c,coach,session,credential,body)
    }
}
/** Owner-only ordinary mobile CAS; registry outlives command reservation. */
class OwnerProtectedCasProof internal constructor(private val owner:String,private val lease:AssistantInstallationLeaseProof,private val now:()->Long):ProtectedOrdinaryGuard{
    private val entities=setOf("training","participation","client")
    private val id=Regex("[A-Za-z0-9_-]{1,64}")
    private val epochPattern=Regex("[A-Za-z0-9_-]{1,128}")
    private fun lock(c:Connection){c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}}
    fun applies(coach:Coach)=coach.id==owner
    override fun protectedEpoch(c:Connection,coachId:String,entity:String,rowId:String):String?=
        if(coachId!=owner)null else c.queryOne("SELECT epoch FROM owner_protected_row_proof WHERE coach_id=? AND entity=? AND row_id=?",owner,entity,rowId){it.getString(1)}
    override fun protectedEpochs(c:Connection,coachId:String,rows:List<Pair<String,String>>):Map<Pair<String,String>,String>{
        if(coachId!=owner||rows.isEmpty())return emptyMap()
        val keys=rows.distinct()
        val params=(listOf<Any?>(owner)+keys.flatMap{listOf(it.first,it.second)}).toTypedArray()
        val placeholders=keys.joinToString(","){"(?,?)"}
        return c.query("SELECT entity,row_id,epoch FROM owner_protected_row_proof WHERE coach_id=? AND (entity,row_id) IN ($placeholders)",*params){
            (it.getString(1) to it.getString(2)) to it.getString(3)
        }.toMap()
    }
    fun canMark(c:Connection,entity:String,rowId:String,expectedSeq:Long,epoch:String):Boolean{
        if(entity !in entities||!id.matches(rowId)||!epochPattern.matches(epoch)||expectedSeq<=0)return false
        lock(c)
        val actual=current(c,entity,rowId)?:return false
        if(actual.seq!=expectedSeq||actual.data.text("id")!=rowId||actual.data.text("scope")=="CLUB"||
            actual.data.n("version")!=actual.version||actual.data.n("updatedAt")!=actual.updated)return false
        val old=protectedEpoch(c,owner,entity,rowId)
        return old==null||old==epoch
    }
    fun mark(c:Connection,entity:String,rowId:String,expectedSeq:Long,epoch:String):Boolean{
        if(!canMark(c,entity,rowId,expectedSeq,epoch))return false
        if(protectedEpoch(c,owner,entity,rowId)!=null)return true
        return c.update("INSERT INTO owner_protected_row_proof(coach_id,entity,row_id,epoch,initial_seq) VALUES (?,?,?,?,?)",owner,entity,rowId,epoch,expectedSeq)==1
    }
    override fun hasRows(c:Connection,coachId:String):Boolean{
        if(coachId!=owner)return false
        // Same lock as reserve/mark and ordinary push: prevent concurrent account-data erase vs new registry mark.
        lock(c)
        return c.queryOne("SELECT 1 FROM owner_protected_row_proof WHERE coach_id=? LIMIT 1",owner){true}==true
    }
    /** Original LWW behavior retained for unrelated rows and every other coach. */
    override fun ordinary(c:Connection,coach:Coach,device:String,changes:List<Change>,sync:Sync):List<Pair<PushResult,Long?>>{
        if(!applies(coach))return sync.push(c,coach,device,changes)
        lock(c)
        val own=changes.filter{sync.owner(it,coach.id)==owner}.map{it.entity to it.id}
        val protection=protectedEpochs(c,owner,own)
        if(protection.isEmpty())return sync.push(c,coach,device,changes)
        val blocked=changes.map{sync.owner(it,coach.id)==owner&&(it.entity to it.id) in protection}
        val safe=sync.push(c,coach,device,changes.filterIndexed{i,_->!blocked[i]}).iterator()
        return blocked.map{if(it)PushResult.PROTECTED_CONFLICT to null else safe.next()}
    }
    private data class Current(val seq:Long,val version:Long,val updated:Long,val data:JsonObject)
    private data class Receipt(val installation:String,val session:Long,val device:String,val hash:ByteArray,val seq:Long,val version:Long,val updated:Long)
    private fun current(c:Connection,entity:String,rowId:String):Current?=c.queryOne(
        "SELECT seq,version,updated_at,data::text FROM sync_row WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL",owner,entity,rowId){
        Current(it.getLong(1),it.getLong(2),it.getLong(3),LegacyParticipationCanonical.project(entity,Json.parseToJsonElement(it.getString(4)).jsonObject))
    }
    private fun conflict(row:Current?)=buildJsonObject{put("status","protected_conflict");row?.let{put("seq",it.seq);put("data",it.data)}}
    private fun accepted(op:String,seq:Long,version:Long,updated:Long)=buildJsonObject{
        put("status","accepted");put("operation_id",op);put("seq",seq);put("version",version);put("updated_at",updated)
    }
    private fun forbidden():Nothing=throw ApiException(HttpStatusCode.Forbidden,"forbidden","Недоступно")
    private fun bad():Nothing=throw Errors.badRequest("Неверная защищённая запись")
    private fun JsonObject.n(key:String)=(this[key]as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
    override fun write(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,body:JsonObject):JsonObject{
        if(!applies(coach)||credential==null)forbidden()
        if(body.keys!=setOf("schema_version","device_id","capability","epoch","operation_id","entity","id","base_seq","version","updated_at","data"))bad()
        val device=body.text("device_id");val epoch=body.text("epoch");val op=body.text("operation_id")
        val entity=body.text("entity");val rowId=body.text("id")
        if(entity !in entities||!id.matches(rowId)||!id.matches(device)||!epochPattern.matches(epoch)||!op.matches(Regex("[A-Za-z0-9_-]{16,64}"))||
            body.text("capability")!="protected_ordinary_cas_v1")bad()
        val base=body.n("base_seq")?.takeIf{it>0}?:bad()
        val version=body.n("version")?.takeIf{it>0}?:bad()
        val updated=body.n("updated_at")?.takeIf{it>0}?:bad()
        val data=body["data"]as? JsonObject?:bad()
        if(data.toString().length>64*1024)bad()
        lock(c)
        if(!lease.boundDevice(c,coach,session,credential,device)||protectedEpoch(c,owner,entity,rowId)!=epoch)forbidden()
        val normalized=buildJsonObject{put("entity",entity);put("id",rowId);put("epoch",epoch);put("operation_id",op);put("base_seq",base);put("device_id",device);put("version",version);put("updated_at",updated);put("data",data)}
        val hash=MessageDigest.getInstance("SHA-256").digest(normalized.toString().toByteArray(Charsets.UTF_8))
        val receipt=c.queryOne("""SELECT installation_id,session_id,device_id,request_hash,canonical_seq,canonical_version,canonical_updated_at
            FROM owner_protected_ordinary_receipt_proof WHERE coach_id=? AND entity=? AND row_id=? AND operation_id=?""",owner,entity,rowId,op){
            Receipt(it.getString(1),it.getLong(2),it.getString(3),it.getBytes(4),it.getLong(5),it.getLong(6),it.getLong(7))
        }
        if(receipt!=null){
            if(receipt.installation!=credential.installation||receipt.session!=session||receipt.device!=device||!MessageDigest.isEqual(receipt.hash,hash))return conflict(current(c,entity,rowId))
            return accepted(op,receipt.seq,receipt.version,receipt.updated)
        }
        val row=current(c,entity,rowId)?:return conflict(null)
        if(c.queryOne("SELECT 1 FROM owner_sync_reserved_row WHERE coach_id=? AND entity=? AND row_id=?",owner,entity,rowId){true}==true)return conflict(row)
        // No deletion/tombstone or structural schema change yet. Real local domain edits remain ordinary authenticated sync.
        if(row.seq!=base||row.version>=Int.MAX_VALUE||row.updated==Long.MAX_VALUE||row.data.keys!=data.keys||
            data.text("id")!=rowId||data.text("coachId")!=row.data.text("coachId")||data.text("scope")=="CLUB"||
            row.data.n("version")!=row.version||row.data.n("updatedAt")!=row.updated||data.n("version")!=version||data.n("updatedAt")!=updated||
            data["deletedAt"] !in listOf(null,JsonNull))return conflict(row)
        val canonicalVersion=row.version+1;val canonicalUpdated=maxOf(now(),row.updated+1)
        val canonical=JsonObject(data+mapOf("version" to JsonPrimitive(canonicalVersion),"updatedAt" to JsonPrimitive(canonicalUpdated)))
        val seq=c.queryOne("""UPDATE sync_row SET version=?,updated_at=?,device_id=?,data=?::jsonb,seq=nextval('sync_seq')
            WHERE owner=? AND entity=? AND id=? AND seq=? AND deleted_at IS NULL RETURNING seq""",
            canonicalVersion,canonicalUpdated,device,canonical.toString(),owner,entity,rowId,base){it.getLong(1)}?:return conflict(current(c,entity,rowId))
        c.update("""INSERT INTO owner_protected_ordinary_receipt_proof(coach_id,entity,row_id,operation_id,installation_id,session_id,device_id,request_hash,canonical_seq,canonical_version,canonical_updated_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,?)""",owner,entity,rowId,op,credential.installation,session,device,hash,seq,canonicalVersion,canonicalUpdated)
        return accepted(op,seq,canonicalVersion,canonicalUpdated)
    }

    /** Receipt ACK is independent of typed command enable/pause, and never deletes recovery metadata. */
    override fun acknowledge(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,body:JsonObject):JsonObject{
        if(!applies(coach)||credential==null)forbidden()
        if(body.keys!=setOf("schema_version","device_id","capability","epoch","operation_id","entity","id","seq","version","updated_at"))bad()
        val device=body.text("device_id");val epoch=body.text("epoch");val op=body.text("operation_id")
        val entity=body.text("entity");val rowId=body.text("id")
        if(entity !in entities||!id.matches(rowId)||!id.matches(device)||!epochPattern.matches(epoch)||!op.matches(Regex("[A-Za-z0-9_-]{16,64}"))||
            body.text("capability")!="protected_ordinary_cas_v1")bad()
        val seq=body.n("seq")?.takeIf{it>0}?:bad();val version=body.n("version")?.takeIf{it>0}?:bad();val updated=body.n("updated_at")?.takeIf{it>0}?:bad()
        lock(c)
        if(!lease.boundDevice(c,coach,session,credential,device)||protectedEpoch(c,owner,entity,rowId)!=epoch)forbidden()
        val matched=c.queryOne("""SELECT 1 FROM owner_protected_ordinary_receipt_proof WHERE coach_id=? AND entity=? AND row_id=? AND operation_id=?
            AND installation_id=? AND session_id=? AND device_id=? AND canonical_seq=? AND canonical_version=? AND canonical_updated_at=? FOR UPDATE""",
            owner,entity,rowId,op,credential.installation,session,device,seq,version,updated){true}==true
        if(!matched)return buildJsonObject{put("status","protected_conflict")}
        c.update("""UPDATE owner_protected_ordinary_receipt_proof SET local_ack_at=COALESCE(local_ack_at,?)
            WHERE coach_id=? AND entity=? AND row_id=? AND operation_id=?""",maxOf(1L,now()),owner,entity,rowId,op)
        return buildJsonObject{put("status","acknowledged");put("operation_id",op);put("seq",seq)}
    }
}
