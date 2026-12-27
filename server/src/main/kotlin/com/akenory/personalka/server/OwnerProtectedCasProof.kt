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
    private val entities=setOf("training","participation","client","result")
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
        return c.queryOne("SELECT 1 FROM owner_protected_row_proof WHERE coach_id=? UNION ALL SELECT 1 FROM owner_result_reservation_proof WHERE coach_id=? LIMIT 1",owner,owner){true}==true
    }
    /** Original LWW behavior retained for unrelated rows and every other coach. */
    override fun ordinary(c:Connection,coach:Coach,device:String,changes:List<Change>,sync:Sync):List<Pair<PushResult,Long?>>{
        if(!applies(coach))return sync.push(c,coach,device,changes)
        lock(c)
        val own=changes.filter{sync.owner(it,coach.id)==owner}.map{it.entity to it.id}
        val protection=protectedEpochs(c,owner,own)
        // Fast path: ordinary coaches with no result reservation incur no per-result lookup.
        val resultProtection=own.any{it.first=="result"}&&c.queryOne(
            "SELECT 1 FROM owner_result_reservation_proof WHERE coach_id=? LIMIT 1",owner){true}==true
        val blocked=changes.map{change->sync.owner(change,coach.id)==owner&&
            ((change.entity to change.id) in protection || (resultProtection&&change.entity=="result"&&resultReserved(c,change)))}
        if(blocked.none{it})return sync.push(c,coach,device,changes)
        val safe=sync.push(c,coach,device,changes.filterIndexed{i,_->!blocked[i]}).iterator()
        return blocked.map{if(it)PushResult.PROTECTED_CONFLICT to null else safe.next()}
    }

    /** Conservative first-pilot identity. Time/name do not distinguish another race on this day;
     * user must resolve that ambiguity. No uniqueness check is imposed on ordinary unprotected owners. */
    private data class ResultKey(val client:String,val date:String,val style:String,val distance:Long,val pool:Long,val kind:String){
        fun hash()=MessageDigest.getInstance("SHA-256").digest(buildJsonArray{
            add(client);add(date);add(style);add(distance);add(pool);add(kind)
        }.toString().toByteArray(Charsets.UTF_8))
    }
    private fun resultKey(data:JsonObject):ResultKey?{
        fun str(key:String)=(data[key]as? JsonPrimitive)?.takeIf{it.isString}?.content
        val client=str("clientId")?.takeIf{id.matches(it)}?:return null
        val date=str("date")?.takeIf{runCatching{java.time.LocalDate.parse(it).toString()==it}.getOrDefault(false)}?:return null
        val style=str("style")?.takeIf{id.matches(it)}?:return null
        val distance=data.n("distanceM")?.takeIf{it>0}?:return null
        val pool=data.n("poolM")?.takeIf{it>0}?:return null
        val kind=str("kind")?.takeIf{it=="COMPETITION"}?:return null
        return ResultKey(client,date,style,distance,pool,kind)
    }
    private data class ResultReservation(val epoch:String,val command:String,val hash:ByteArray,val committed:Long?)
    private fun resultReservation(c:Connection,rowId:String):ResultReservation?=c.queryOne("""SELECT epoch,command_id,duplicate_hash,committed_seq
        FROM owner_result_reservation_proof WHERE coach_id=? AND row_id=?""",owner,rowId){
        ResultReservation(it.getString(1),it.getString(2),it.getBytes(3),(it.getObject(4)as? Number)?.toLong())
    }
    private fun resultIdExists(c:Connection,rowId:String):Boolean=c.queryOne(
        "SELECT 1 FROM sync_row WHERE owner=? AND entity='result' AND id=?",owner,rowId){true}==true
    private fun duplicateResult(c:Connection,key:ResultKey,rowId:String):Boolean=c.queryOne("""SELECT 1 FROM sync_row
        WHERE owner=? AND entity='result' AND id<>? AND deleted_at IS NULL
          AND data->>'clientId'=? AND data->>'date'=? AND data->>'style'=?
          AND data->>'distanceM'=? AND data->>'poolM'=? AND data->>'kind'=? LIMIT 1""",
        owner,rowId,key.client,key.date,key.style,key.distance.toString(),key.pool.toString(),key.kind){true}==true
    private fun resultReserved(c:Connection,change:Change):Boolean{
        if(resultReservation(c,change.id)!=null)return true
        val key=resultKey(change.data)?:return false
        return c.queryOne("SELECT 1 FROM owner_result_reservation_proof WHERE coach_id=? AND duplicate_hash=?",owner,key.hash()){true}==true
    }
    /** Called only by the typed issue transaction after exact owner authorization and client/domain validation.
     * Reserve absence, not a fictional row revision. Idempotent exact replay; every other request refuses. */
    fun reserveResult(c:Connection,rowId:String,epoch:String,commandId:String,proposedData:JsonObject):Boolean{
        val key=resultKey(proposedData)?:return false
        if(!com.akenory.personalka.domain.Ids.V7_PATTERN.matches(rowId)||!epochPattern.matches(epoch)||
            !epochPattern.matches(commandId)||proposedData.text("id")!=rowId)return false
        lock(c)
        val old=resultReservation(c,rowId)
        if(old!=null)return old.committed==null&&old.epoch==epoch&&old.command==commandId&&MessageDigest.isEqual(old.hash,key.hash())&&
            !resultIdExists(c,rowId)&&!duplicateResult(c,key,rowId)
        if(resultIdExists(c,rowId)||duplicateResult(c,key,rowId)||protectedEpoch(c,owner,"result",rowId)!=null)return false
        return c.update("""INSERT INTO owner_result_reservation_proof(coach_id,row_id,epoch,command_id,duplicate_hash)
            VALUES(?,?,?,?,?) ON CONFLICT DO NOTHING""",owner,rowId,epoch,commandId,key.hash())==1
    }
    /** Re-check absence and duplicate key under the same advisory transaction lock as ordinary push.
     * Caller MUST insert only, then markInsertedResult in the same transaction or roll all of it back. */
    fun canInsertResult(c:Connection,rowId:String,epoch:String,commandId:String,proposedData:JsonObject):Boolean{
        val key=resultKey(proposedData)?:return false
        if(proposedData.text("id")!=rowId)return false
        lock(c)
        val old=resultReservation(c,rowId)?:return false
        return old.committed==null&&old.epoch==epoch&&old.command==commandId&&MessageDigest.isEqual(old.hash,key.hash())&&
            !resultIdExists(c,rowId)&&!duplicateResult(c,key,rowId)
    }
    /** Registry plus committed marker are durable recovery evidence. Failure requires transaction rollback. */
    fun markInsertedResult(c:Connection,rowId:String,epoch:String,commandId:String,expectedSeq:Long):Boolean{
        lock(c)
        val old=resultReservation(c,rowId)?:return false
        if(old.committed!=null||old.epoch!=epoch||old.command!=commandId)return false
        val actual=current(c,"result",rowId)?:return false
        val key=resultKey(actual.data)?:return false
        if(actual.seq!=expectedSeq||!MessageDigest.isEqual(old.hash,key.hash())||duplicateResult(c,key,rowId))return false
        if(!mark(c,"result",rowId,expectedSeq,epoch))return false
        return c.update("""UPDATE owner_result_reservation_proof SET committed_seq=?
            WHERE coach_id=? AND row_id=? AND epoch=? AND command_id=? AND committed_seq IS NULL""",expectedSeq,owner,rowId,epoch,commandId)==1
    }
    /** Caller first proves terminal cancellation/no live lease/receipt. Never remove committed evidence here. */
    fun releaseUncommittedResult(c:Connection,rowId:String,epoch:String,commandId:String):Boolean{
        lock(c)
        if(resultIdExists(c,rowId)||protectedEpoch(c,owner,"result",rowId)!=null)return false
        return c.update("""DELETE FROM owner_result_reservation_proof WHERE coach_id=? AND row_id=? AND epoch=?
            AND command_id=? AND committed_seq IS NULL""",owner,rowId,epoch,commandId)==1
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
            body.text("capability")!=(if(entity=="result")"protected_ordinary_cas_result_v1" else "protected_ordinary_cas_v1"))bad()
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
        if(entity=="result"){
            // Initial protected correction permits time alone (plus canonical stamps), never structural changes or delete.
            val k=resultKey(row.data)?:return conflict(row)
            val reservation=resultReservation(c,rowId)?:return conflict(row)
            val mutable=setOf("timeCs","version","updatedAt")
            if(reservation.committed==null||!MessageDigest.isEqual(reservation.hash,k.hash())||resultKey(data)!=k||
                data.n("timeCs")?.let{it in 1..599999L}!=true||
                (data.filterKeys{it !in mutable}) != (row.data.filterKeys{it !in mutable}))return conflict(row)
        }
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
            body.text("capability")!=(if(entity=="result")"protected_ordinary_cas_result_v1" else "protected_ordinary_cas_v1"))bad()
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
