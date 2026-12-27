package com.akenory.personalka.server

import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Connection
import java.util.Base64
import java.util.UUID

/** Isolated narrow new-row typed CAS. No runtime registration or owner grant until actual end-to-end gates.
 * The caller runs each method in a database transaction, and authenticates same-origin/CSRF or mobile bearer.
 * Uncertain reserved/local evidence is never cleared automatically. */
internal class AssistantCompetitionResultCreateStore(
    private val access:AssistantAccess,private val auth:Auth,private val cohort:OwnerProtectedCohortProof,
    private val lease:AssistantInstallationLeaseProof,private val registry:OwnerProtectedCasProof,
    private val keys:DiaryPayloadKeys,private val now:()->Long,
    private val capabilityReady:(Connection)->Boolean,
):AssistantCompetitionResultBrowserStore {
    companion object { const val CAPABILITY="assistant_competition_result_create_v1" }
    private val owner=access.coachId
    private val grants=AssistantGrants(access,now)
    private val planner=AssistantCompetitionResultCreatePlanning(owner,now)
    private val random=SecureRandom()
    private class Preview(val request:AssistantCompetitionResultCreateRequest,val clientName:String,val grantRevision:Long,
        val target:OwnerProtectedCohortProof.Selection,val browser:ByteArray,val secret:ByteArray)
    private class Stored(val request:AssistantCompetitionResultCreateRequest,val clientName:String,val rev:Long,
        val session:Long,val installation:String,val device:String,val state:String,val receipt:JsonObject?,val submittedHash:ByteArray?)
    /** ACK replay requires only immutable binding, receipt and digests, never decrypted draft. */
    private class Retired(val session:Long,val installation:String,val device:String,val receipt:JsonObject,val submittedHash:ByteArray)
    private val previews=LinkedHashMap<String,Preview>()
    private fun token()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
    private fun digest(value:String)=AssistantAccess.digest(value)
    private fun same(a:ByteArray?,b:ByteArray)=a!=null&&MessageDigest.isEqual(a,b)
    private fun browserHash(key:String)=digest("result-browser:"+key)
    private fun previewHash(secret:String)=digest("result-preview:"+secret)
    private fun aad(id:String,epoch:String,rev:Long)="competition-card-result-v1|$owner|$epoch|$id|$rev".toByteArray(Charsets.UTF_8)
    private fun lock(c:Connection){c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}}
    private fun revision(c:Connection,forUpdate:Boolean=false):Long?{
        if(grants.eligible(c,auth.accounts)==null)return null
        return c.queryOne("SELECT revision FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read AND result_competition_create"+if(forUpdate)" FOR UPDATE"else "",owner){it.getLong(1)}
    }
    private fun keyReady(c:Connection)=c.query("SELECT DISTINCT payload_key_id FROM assistant_result_create_intent WHERE coach_id=? AND payload_cipher IS NOT NULL",owner){it.getString(1)}.all(keys::canRead)
    private fun target(c:Connection):OwnerProtectedCohortProof.Selection?=cohort.selection(c)?.takeIf{keyReady(c)&&capabilityReady(c)}
    override fun browserCsrf(c:Connection,key:String?):String?=if(target(c)!=null&&revision(c)!=null)grants.csrf(c,auth.accounts,key)else null
    private fun browserRevision(c:Connection,key:String,csrf:String?,forUpdate:Boolean=false):Long?{
        val rev=revision(c,forUpdate)?:return null
        return rev.takeIf{sameText(grants.csrf(c,auth.accounts,key),csrf)}
    }
    override fun previewBrowser(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserView?{
        val rev=browserRevision(c,key,csrf)?:return null
        val t=target(c)?:return null
        val client=planner.select(c,exactName)?:return null
        val issued=now()
        val r=AssistantCompetitionResultCreateRequest(UUID.randomUUID().toString(),t.epoch,client.localCoachId,client.id,client.sequence,client.revision,
            Ids.newId(issued),date,event,timeCs,title,issued,issued+AssistantCompetitionResultCreateRules.MAX_TTL_MS)
        if(AssistantCompetitionResultCreateRules.problem(r,issued)!=null||planner.check(c,client,draft(r),r.resultId)!=null)return null
        val secret=token()
        synchronized(previews){
            previews.entries.removeIf{it.value.request.expiresAt<=now()};while(previews.size>=16)previews.remove(previews.keys.first())
            previews[r.commandId]=Preview(r,client.displayName,rev,t,browserHash(key),previewHash(secret))
        }
        return AssistantCompetitionResultBrowserView(r.commandId,client.displayName,r.date,r.event,r.timeCs,requireNotNull(r.eventName),secret)
    }
    private fun draft(r:AssistantCompetitionResultCreateRequest)=AssistantCompetitionResultCreatePlanning.Draft(r.date,r.event,r.timeCs,r.eventName)
    private fun current(c:Connection,r:AssistantCompetitionResultCreateRequest,name:String):Boolean{
        val client=planner.select(c,name)?:return false
        return client.id==r.clientId&&client.localCoachId==r.localCoachId&&client.sequence==r.clientSequence&&client.revision==r.clientRevision&&
            planner.check(c,client,draft(r),r.resultId)==null&&AssistantCompetitionResultCreateRules.problem(r,now())==null
    }
    private class BrowserState(val state:String,val revision:Long,val browser:ByteArray,val preview:ByteArray)
    private fun browserState(c:Connection,id:String)=c.queryOne("SELECT state,grant_revision,browser_hash,preview_hash FROM assistant_result_create_intent WHERE coach_id=? AND command_id=?",owner,id){
        BrowserState(it.getString(1),it.getLong(2),it.getBytes(3),it.getBytes(4))
    }
    private fun matching(s:BrowserState,rev:Long,key:String,secret:String)=s.revision==rev&&same(s.browser,browserHash(key))&&same(s.preview,previewHash(secret))
    override fun browserStatus(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
        val rev=browserRevision(c,key,csrf)?:return null
        return browserState(c,id)?.takeIf{matching(it,rev,key,secret)}?.state
    }
    override fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
        val rev=browserRevision(c,key,csrf,true)?:return null
        lock(c)
        browserState(c,id)?.let{return it.state.takeIf{_->matching(it,rev,key,secret)}}
        val p=synchronized(previews){previews[id]}?:return null
        val t=target(c)?:return null
        val r=p.request
        if(t!=p.target||p.grantRevision!=rev||!same(p.browser,browserHash(key))||!same(p.secret,previewHash(secret))||
            !current(c,r,p.clientName))return null
        val plain=buildJsonObject{put("client_name",p.clientName);put("date",r.date.toString());put("style",r.event.style.name)
            put("distance_m",r.event.distanceM);put("pool_m",r.event.poolM);put("time_cs",r.timeCs);put("event_name",r.eventName)}.toString().toByteArray(Charsets.UTF_8)
        val enc=try{keys.seal(aad(id,r.epoch,rev),plain)}finally{plain.fill(0)}
        c.update("""INSERT INTO assistant_result_create_intent(command_id,coach_id,epoch,grant_revision,mobile_session_id,installation_id,device_id,
          local_coach_id,client_id,client_seq,client_version,client_updated_at,result_id,issued_at,expires_at,state,browser_hash,preview_hash,payload_key_id,payload_nonce,payload_cipher)
          VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'QUEUED',?,?,?,?,?)""",
          id,owner,r.epoch,rev,t.session,t.installation,t.device,r.localCoachId,r.clientId,r.clientSequence,r.clientRevision.version,r.clientRevision.updatedAt,
          r.resultId,r.issuedAt,r.expiresAt,p.browser,p.secret,enc.keyId,enc.nonce,enc.cipher)
        synchronized(previews){previews.remove(id)}
        return "QUEUED"
    }

    private fun stored(c:Connection,id:String):Stored?=c.queryOne("""SELECT command_id,epoch,grant_revision,mobile_session_id,installation_id,device_id,
      local_coach_id,client_id,client_seq,client_version,client_updated_at,result_id,issued_at,expires_at,state,
      payload_key_id,payload_nonce,payload_cipher,receipt::text,submitted_hash
      FROM assistant_result_create_intent WHERE coach_id=? AND command_id=? FOR UPDATE""",owner,id){rs->
        val plain=keys.open(aad(rs.getString(1),rs.getString(2),rs.getLong(3)),rs.getString(16),rs.getBytes(17),rs.getBytes(18))
        val data=try{Json.parseToJsonElement(plain.toString(Charsets.UTF_8)).jsonObject}finally{plain.fill(0)}
        fun str(k:String)=data.getValue(k).jsonPrimitive.content
        fun num(k:String)=data.getValue(k).jsonPrimitive.int
        val r=AssistantCompetitionResultCreateRequest(rs.getString(1),rs.getString(2),rs.getString(7),rs.getString(8),rs.getLong(9),
            DiaryRevision(rs.getInt(10),rs.getLong(11)),rs.getString(12),LocalDate.parse(str("date")),SwimEvent(SwimStyle.valueOf(str("style")),num("distance_m"),num("pool_m")),
            num("time_cs"),str("event_name"),rs.getLong(13),rs.getLong(14))
        Stored(r,str("client_name"),rs.getLong(3),rs.getLong(4),rs.getString(5),rs.getString(6),rs.getString(15),
            rs.getString(19)?.let{Json.parseToJsonElement(it).jsonObject},rs.getBytes(20))
    }
    private fun retired(c:Connection,id:String):Retired?=c.queryOne("""SELECT mobile_session_id,installation_id,device_id,receipt::text,submitted_hash
        FROM assistant_result_create_intent WHERE coach_id=? AND command_id=? AND state='ACKNOWLEDGED'
        AND payload_nonce IS NULL AND payload_cipher IS NULL AND payload_retired_at IS NOT NULL FOR UPDATE""",owner,id){
        Retired(it.getLong(1),it.getString(2),it.getString(3),Json.parseToJsonElement(it.getString(4)).jsonObject,it.getBytes(5))
    }
    private fun retiredBound(c:Connection,s:Retired,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,id:String):Boolean=
        s.session==session&&s.device==device&&credential?.installation==s.installation&&lease.owned(c,coach,session,credential,"result:"+id)?.acknowledged==true
    private fun publicReceipt(receipt:JsonObject)=JsonObject(receipt.filterKeys{it!="canonical_digest"})
    private fun retiredReply(s:Retired)=buildJsonObject{put("state","ACKNOWLEDGED");put("receipt",publicReceipt(s.receipt))}
    private fun state(value:String)=buildJsonObject{put("state",value)}
    private fun row(r:AssistantCompetitionResultCreateRequest,updated:Long=r.issuedAt)=buildJsonObject{
        put("id",r.resultId);put("coachId",r.localCoachId);put("createdAt",r.issuedAt);put("updatedAt",updated);put("version",1);put("deletedAt",JsonNull)
        put("clientId",r.clientId);put("date",r.date.toString());put("style",r.event.style.name);put("distanceM",r.event.distanceM);put("poolM",r.event.poolM)
        put("timeCs",r.timeCs);put("kind","COMPETITION");put("eventName",r.eventName);put("note",JsonNull)
    }
    private fun rowDigest(data:JsonObject)=digest(JsonObject(data.toSortedMap()).toString())
    private fun rowDigestText(data:JsonObject)=rowDigest(data).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
    private fun command(r:AssistantCompetitionResultCreateRequest)="result:"+r.commandId
    private fun authorized(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String):Boolean=
        coach.id==owner&&capability==CAPABILITY&&grants.eligible(c,auth.accounts)!=null&&lease.boundDevice(c,coach,session,credential,device)
    private fun bound(s:Stored,session:Long,device:String,credential:AssistantInstallationLeaseProof.Credential?)=
        s.session==session&&s.device==device&&credential?.installation==s.installation
    private fun live(c:Connection,s:Stored,rev:Long?):Boolean{
        val t=target(c)?:return false
        return rev==s.rev&&t.epoch==s.request.epoch&&t.session==s.session&&t.device==s.device&&t.installation==s.installation&&current(c,s.request,s.clientName)
    }
    private fun ownsLease(c:Connection,s:Stored,coach:Coach,credential:AssistantInstallationLeaseProof.Credential?)=
        lease.owned(c,coach,s.session,credential,command(s.request))
    private fun reserved(c:Connection,r:AssistantCompetitionResultCreateRequest)=c.queryOne("SELECT command_id FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity='result' AND row_id=?",owner,r.epoch,r.resultId){it.getString(1)}==r.commandId
    private fun payload(s:Stored)=buildJsonObject{
        val r=s.request
        put("command_id",r.commandId);put("state",s.state);put("epoch",r.epoch);put("local_coach_id",r.localCoachId);put("client_id",r.clientId)
        put("client_seq",r.clientSequence);put("client_version",r.clientRevision.version);put("client_updated_at",r.clientRevision.updatedAt)
        put("result_id",r.resultId);put("date",r.date.toString());put("style",r.event.style.name);put("distance_m",r.event.distanceM);put("pool_m",r.event.poolM)
        put("time_cs",r.timeCs);put("event_name",r.eventName);put("issued_at",r.issuedAt);put("expires_at",r.expiresAt)
    }
    /** Current bound installation only. Old clients never advertise this route capability. */
    fun next(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        val rev=revision(c,true)
        lock(c)
        val id=c.queryOne("""SELECT command_id FROM assistant_result_create_intent WHERE coach_id=? AND mobile_session_id=? AND installation_id=? AND device_id=?
            AND state IN ('QUEUED','RESERVED','COMMITTED') ORDER BY CASE state WHEN 'COMMITTED' THEN 0 WHEN 'RESERVED' THEN 1 ELSE 2 END,issued_at LIMIT 1""",owner,session,credential!!.installation,device){it.getString(1)}
            ?:return state("IDLE")
        val s=stored(c,id)?:return null
        if(s.state=="QUEUED"&&!live(c,s,rev)){
            val next=if(now()>=s.request.expiresAt)"EXPIRED" else if(rev!=s.rev)"REVOKED" else "CONFLICT"
            c.update("UPDATE assistant_result_create_intent SET state=? WHERE coach_id=? AND command_id=? AND state='QUEUED'",next,owner,id)
            return state(next)
        }
        return payload(s)
    }
    fun reserve(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        val rev=revision(c,true);lock(c)
        retired(c,id)?.let{return if(retiredBound(c,it,coach,session,credential,device,id))state("ACKNOWLEDGED")else null}
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request
        if(s.state=="RESERVED")return state(if(live(c,s,rev)&&reserved(c,r)&&ownsLease(c,s,coach,credential)!=null)"RESERVED" else "CONFLICT")
        if(s.state!="QUEUED")return state(s.state)
        if(!live(c,s,rev))return state("CONFLICT")
        if(lease.claim(c,coach,session,requireNotNull(credential),"protected_v1",command(r))==null)return state("QUEUED")
        check(registry.reserveResult(c,r.resultId,r.epoch,r.commandId,row(r))){"result reservation changed"}
        check(c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES(?,?,'result',?,?)",owner,r.epoch,r.resultId,r.commandId)==1)
        check(c.update("UPDATE assistant_result_create_intent SET state='RESERVED' WHERE coach_id=? AND command_id=? AND state='QUEUED'",owner,id)==1)
        return state("RESERVED")
    }
    /** Proof of exact client dependency and absent reserved result, never a generic sync API. */
    fun basis(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        val rev=revision(c,true);lock(c);if(retired(c,id)!=null)return null
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request
        if(s.state!="RESERVED"||!live(c,s,rev)||!reserved(c,r)||ownsLease(c,s,coach,credential)==null)return null
        val base=c.queryOne("SELECT data::text FROM sync_row WHERE owner=? AND entity='client' AND id=? AND seq=? AND deleted_at IS NULL",owner,r.clientId,r.clientSequence){
            Json.parseToJsonElement(it.getString(1)).jsonObject
        }?:return null
        return buildJsonObject{put("client_seq",r.clientSequence);put("client",base);put("result_absent",true)}
    }
    private fun committedReply(c:Connection,s:Stored):JsonObject?{
        val r=s.request;val receipt=s.receipt?:return null
        val seq=receipt["seq"]?.jsonPrimitive?.longOrNull?:return null
        val updated=receipt["updated_at"]?.jsonPrimitive?.longOrNull?:return null
        if(s.state=="ACKNOWLEDGED")return buildJsonObject{put("state",s.state);put("receipt",publicReceipt(receipt))}
        val actual=c.queryOne("SELECT data::text FROM sync_row WHERE owner=? AND entity='result' AND id=? AND seq=? AND deleted_at IS NULL",owner,r.resultId,seq){
            Json.parseToJsonElement(it.getString(1)).jsonObject
        }?:return null
        if(actual!=row(r,updated))return null
        return buildJsonObject{put("state","COMMITTED");put("receipt",receipt);put("canonical",actual);put("canonical_digest",rowDigestText(actual))}
    }
    /** Only the exact one local new-row payload from typed domain operation may be committed. */
    fun commit(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String,submitted:JsonObject):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        val rev=revision(c,true);lock(c)
        retired(c,id)?.let{
            if(!retiredBound(c,it,coach,session,credential,device,id))return null
            return if(same(it.submittedHash,rowDigest(submitted)))retiredReply(it)else state("CONFLICT")
        }
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request
        if(submitted!=row(r)||ownsLease(c,s,coach,credential)==null)return state("CONFLICT")
        val hash=rowDigest(submitted)
        if(s.state in setOf("COMMITTED","ACKNOWLEDGED"))return if(same(s.submittedHash,hash))committedReply(c,s)else state("CONFLICT")
        if(s.state!="RESERVED"||!live(c,s,rev)||!reserved(c,r)||!registry.canInsertResult(c,r.resultId,r.epoch,r.commandId,submitted))return state("CONFLICT")
        val canonicalAt=maxOf(now(),r.issuedAt);val canonical=row(r,canonicalAt)
        val seq=c.queryOne("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
          VALUES(?,'result',?,1,?,?,?::jsonb,nextval('sync_seq'),?) RETURNING seq""",owner,r.resultId,canonicalAt,s.device,canonical.toString(),owner){it.getLong(1)}?:error("result insert failed")
        check(registry.markInsertedResult(c,r.resultId,r.epoch,r.commandId,seq)){"result mark failed"}
        val receipt=buildJsonObject{put("result_id",r.resultId);put("seq",seq);put("version",1);put("updated_at",canonicalAt)}
        check(c.update("UPDATE assistant_result_create_intent SET state='COMMITTED',receipt=?::jsonb,submitted_hash=? WHERE coach_id=? AND command_id=? AND state='RESERVED'",receipt.toString(),hash,owner,id)==1)
        return buildJsonObject{put("state","COMMITTED");put("receipt",receipt);put("canonical",canonical);put("canonical_digest",rowDigestText(canonical))}
    }
    /** Exact canonical read-back digest reported by mobile, after durable local receipt/outbox ACK. */
    fun acknowledge(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String,seq:Long,canonicalDigest:String):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        lock(c)
        retired(c,id)?.let{
            if(!retiredBound(c,it,coach,session,credential,device,id))return null
            return state(if(it.receipt["seq"]?.jsonPrimitive?.longOrNull==seq&&it.receipt["canonical_digest"]?.jsonPrimitive?.contentOrNull==canonicalDigest)"ACKNOWLEDGED"else "CONFLICT")
        }
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request;val receipt=s.receipt?:return state("CONFLICT")
        val expectedSeq=receipt["seq"]?.jsonPrimitive?.longOrNull?:return state("CONFLICT")
        val updated=receipt["updated_at"]?.jsonPrimitive?.longOrNull?:return state("CONFLICT")
        if(seq!=expectedSeq||canonicalDigest!=rowDigestText(row(r,updated)))return state("CONFLICT")
        val held=ownsLease(c,s,coach,credential)?:return state("CONFLICT")
        if(s.state=="ACKNOWLEDGED")return state("ACKNOWLEDGED")
        if(s.state!="COMMITTED"||!reserved(c,r)||committedReply(c,s)==null)return state("CONFLICT")
        check(lease.acknowledge(c,coach,session,requireNotNull(credential),"protected_v1",held,true)){"result lease ACK changed"}
        check(c.update("DELETE FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity='result' AND row_id=? AND command_id=?",owner,r.epoch,r.resultId,r.commandId)==1)
        val verifiedReceipt=JsonObject(receipt+("canonical_digest" to JsonPrimitive(canonicalDigest)))
        val retiredAt=now()
        check(c.update("UPDATE assistant_result_create_intent SET state='ACKNOWLEDGED',acknowledged_at=?,receipt=?::jsonb,payload_nonce=NULL,payload_cipher=NULL,payload_retired_at=? WHERE coach_id=? AND command_id=? AND state='COMMITTED'",retiredAt,verifiedReceipt.toString(),retiredAt,owner,id)==1)
        return state("ACKNOWLEDGED")
    }
}
