package com.akenory.personalka.server

import com.akenory.personalka.domain.assistant.*
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Connection
import java.util.Base64

/** One pre-existing blank competition start + one new result, committed and acknowledged atomically.
 * The encrypted intent is immutable; uncertain reservation survives expiry/revocation. */
internal class AssistantLinkedCompetitionResultCreateStore(
    private val access:AssistantAccess,private val auth:Auth,private val cohort:OwnerProtectedCohortProof,
    private val lease:AssistantInstallationLeaseProof,private val registry:OwnerProtectedCasProof,
    private val keys:DiaryPayloadKeys,private val now:()->Long,private val capabilityReady:(Connection)->Boolean,
):AssistantCompetitionResultBrowserStore {
    companion object { const val CAPABILITY="assistant_linked_competition_result_create_v1" }
    private val owner=access.coachId
    private val grants=AssistantGrants(access,now)
    private val planner=AssistantLinkedCompetitionResultPlanning(owner,now)
    private val random=SecureRandom()
    private class Preview(val plan:AssistantLinkedCompetitionResultPlanning.Plan,val rev:Long,
        val target:OwnerProtectedCohortProof.Selection,val browser:ByteArray,val secret:ByteArray)
    private class Stored(val request:AssistantLinkedCompetitionResultCreateRequest,val clientName:String,val rev:Long,
        val session:Long,val installation:String,val device:String,val state:String,val receipt:JsonObject?,val submittedHash:ByteArray?)
    private class Retired(val session:Long,val installation:String,val device:String,val receipt:JsonObject,val submittedHash:ByteArray)
    private val previews=LinkedHashMap<String,Preview>()
    private fun token()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
    private fun digest(value:String)=AssistantAccess.digest(value)
    private fun same(a:ByteArray?,b:ByteArray)=a!=null&&MessageDigest.isEqual(a,b)
    private fun browserHash(key:String)=digest("linked-result-browser:"+key)
    private fun previewHash(secret:String)=digest("linked-result-preview:"+secret)
    private fun aad(id:String,epoch:String,rev:Long)="linked-competition-result-v1|$owner|$epoch|$id|$rev".toByteArray(Charsets.UTF_8)
    private fun lock(c:Connection){c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}}
    private fun revision(c:Connection,forUpdate:Boolean=false):Long?{
        if(grants.eligible(c,auth.accounts)==null)return null
        return c.queryOne("SELECT revision FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read AND result_linked_create"+if(forUpdate)" FOR UPDATE"else "",owner){it.getLong(1)}
    }
    private fun keysReady(c:Connection)=c.query("SELECT DISTINCT payload_key_id FROM assistant_linked_result_create_intent WHERE coach_id=? AND payload_cipher IS NOT NULL",owner){it.getString(1)}.all(keys::canRead)
    private fun target(c:Connection)=cohort.selection(c)?.takeIf{keysReady(c)&&capabilityReady(c)}
    override fun browserCsrf(c:Connection,key:String?):String?=if(revision(c)!=null)grants.csrf(c,auth.accounts,key)else null
    private fun browserRevision(c:Connection,key:String,csrf:String?,forUpdate:Boolean=false):Long?{
        val rev=revision(c,forUpdate)?:return null
        return rev.takeIf{sameText(grants.csrf(c,auth.accounts,key),csrf)}
    }
    override fun previewBrowser(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserView?=
        (previewOutcome(c,key,csrf,exactName,date,event,timeCs,title)as? AssistantCompetitionResultBrowserOutcome.Prepared)?.view
    override fun previewOutcome(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserOutcome{
        val rev=browserRevision(c,key,csrf)?:return AssistantCompetitionResultBrowserOutcome.Denied
        val t=target(c)?:return AssistantCompetitionResultBrowserOutcome.Refused(AssistantCompetitionResultBrowserRefusal.STALE_READINESS)
        val plan=when(val outcome=planner.plan(c,exactName,date,event,timeCs,title,t.epoch)){
            is AssistantLinkedCompetitionResultPlanning.Outcome.Ready->outcome.plan
            is AssistantLinkedCompetitionResultPlanning.Outcome.Refused->return AssistantCompetitionResultBrowserOutcome.Refused(outcome.reason,outcome.canonicalTitle)
        }
        val secret=token();val r=plan.request
        synchronized(previews){
            previews.entries.removeIf{it.value.plan.request.expiresAt<=now()};while(previews.size>=16)previews.remove(previews.keys.first())
            previews[r.commandId]=Preview(plan,rev,t,browserHash(key),previewHash(secret))
        }
        return AssistantCompetitionResultBrowserOutcome.Prepared(AssistantCompetitionResultBrowserView(r.commandId,plan.clientName,r.date,r.event,r.timeCs,r.eventName,secret,AssistantCompetitionResultBrowserKind.LINKED_START))
    }
    private fun requestJson(r:AssistantLinkedCompetitionResultCreateRequest)=buildJsonObject{
        put("command_id",r.commandId);put("epoch",r.epoch);put("local_coach_id",r.localCoachId)
        fun ref(prefix:String,id:String,seq:Long,revision:DiaryRevision){put(prefix+"_id",id);put(prefix+"_seq",seq);put(prefix+"_version",revision.version);put(prefix+"_updated_at",revision.updatedAt)}
        ref("client",r.clientId,r.clientSequence,r.clientRevision);ref("competition",r.competitionId,r.competitionSequence,r.competitionRevision)
        ref("entry",r.entryId,r.entrySequence,r.entryRevision);ref("start",r.startId,r.startSequence,r.startRevision)
        put("result_id",r.resultId);put("date",r.date.toString());put("style",r.event.style.name);put("distance_m",r.event.distanceM);put("pool_m",r.event.poolM)
        put("time_cs",r.timeCs);put("event_name",r.eventName);put("issued_at",r.issuedAt);put("expires_at",r.expiresAt)
    }
    private fun parseRequest(data:JsonObject):AssistantLinkedCompetitionResultCreateRequest{
        fun str(k:String)=data.getValue(k).jsonPrimitive.content
        fun num(k:String)=data.getValue(k).jsonPrimitive.long
        fun rev(prefix:String)=DiaryRevision(data.getValue(prefix+"_version").jsonPrimitive.int,num(prefix+"_updated_at"))
        return AssistantLinkedCompetitionResultCreateRequest(str("command_id"),str("epoch"),str("local_coach_id"),str("client_id"),num("client_seq"),rev("client"),
            str("competition_id"),num("competition_seq"),rev("competition"),str("entry_id"),num("entry_seq"),rev("entry"),str("start_id"),num("start_seq"),rev("start"),
            str("result_id"),LocalDate.parse(str("date")),SwimEvent(SwimStyle.valueOf(str("style")),num("distance_m").toInt(),num("pool_m").toInt()),
            num("time_cs").toInt(),str("event_name"),num("issued_at"),num("expires_at"))
    }
    private class BrowserState(val state:String,val revision:Long,val browser:ByteArray,val preview:ByteArray)
    private fun browserState(c:Connection,id:String)=c.queryOne("SELECT state,grant_revision,browser_hash,preview_hash FROM assistant_linked_result_create_intent WHERE coach_id=? AND command_id=?",owner,id){
        BrowserState(it.getString(1),it.getLong(2),it.getBytes(3),it.getBytes(4))
    }
    private fun matching(s:BrowserState,rev:Long,key:String,secret:String)=s.revision==rev&&same(s.browser,browserHash(key))&&same(s.preview,previewHash(secret))
    override fun browserStatus(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
        val rev=browserRevision(c,key,csrf)?:return null
        return browserState(c,id)?.takeIf{matching(it,rev,key,secret)}?.state
    }
    override fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
        val rev=browserRevision(c,key,csrf,true)?:return null
        lock(c);browserState(c,id)?.let{return it.state.takeIf{_->matching(it,rev,key,secret)}}
        val p=synchronized(previews){previews[id]}?:return null
        val t=target(c)?:return null;val r=p.plan.request
        if(t!=p.target||p.rev!=rev||!same(p.browser,browserHash(key))||!same(p.secret,previewHash(secret))||
            planner.recheck(c,r,p.plan.clientName)==null)return null
        enqueue(c,p.plan,rev,t,p.browser,p.secret)
        synchronized(previews){previews.remove(id)}
        return "QUEUED"
    }
    /** Both callers hold grant + sync locks and revalidate the exact approved dependencies. */
    internal fun enqueue(c:Connection,plan:AssistantLinkedCompetitionResultPlanning.Plan,rev:Long,
                         t:OwnerProtectedCohortProof.Selection,browser:ByteArray,secret:ByteArray){
        val r=plan.request
        val id=r.commandId
        val plain=buildJsonObject{put("request",requestJson(r));put("client_name",plan.clientName)}.toString().toByteArray(Charsets.UTF_8)
        val enc=try{keys.seal(aad(id,r.epoch,rev),plain)}finally{plain.fill(0)}
        check(c.update("""INSERT INTO assistant_linked_result_create_intent(command_id,coach_id,epoch,grant_revision,mobile_session_id,installation_id,device_id,
          start_id,result_id,issued_at,expires_at,state,browser_hash,preview_hash,payload_key_id,payload_nonce,payload_cipher)
          VALUES(?,?,?,?,?,?,?,?,?,?,?,'QUEUED',?,?,?,?,?)""",id,owner,r.epoch,rev,t.session,t.installation,t.device,
          r.startId,r.resultId,r.issuedAt,r.expiresAt,browser,secret,enc.keyId,enc.nonce,enc.cipher)==1)
    }
    private fun stored(c:Connection,id:String):Stored?=c.queryOne("""SELECT epoch,grant_revision,mobile_session_id,installation_id,device_id,
      state,payload_key_id,payload_nonce,payload_cipher,receipt::text,submitted_hash,start_id,result_id,issued_at,expires_at
      FROM assistant_linked_result_create_intent WHERE coach_id=? AND command_id=? FOR UPDATE""",owner,id){rs->
        val plain=keys.open(aad(id,rs.getString(1),rs.getLong(2)),rs.getString(7),rs.getBytes(8),rs.getBytes(9))
        val data=try{Json.parseToJsonElement(plain.toString(Charsets.UTF_8)).jsonObject}finally{plain.fill(0)}
        val r=parseRequest(data.getValue("request").jsonObject)
        check(r.commandId==id&&r.epoch==rs.getString(1)&&r.startId==rs.getString(12)&&r.resultId==rs.getString(13)&&
            r.issuedAt==rs.getLong(14)&&r.expiresAt==rs.getLong(15)){"linked intent metadata mismatch"}
        Stored(r,data.getValue("client_name").jsonPrimitive.content,rs.getLong(2),rs.getLong(3),rs.getString(4),rs.getString(5),rs.getString(6),
            rs.getString(10)?.let{Json.parseToJsonElement(it).jsonObject},rs.getBytes(11))
    }
    private fun retired(c:Connection,id:String):Retired?=c.queryOne("""SELECT mobile_session_id,installation_id,device_id,receipt::text,submitted_hash
        FROM assistant_linked_result_create_intent WHERE coach_id=? AND command_id=? AND state='ACKNOWLEDGED'
        AND payload_nonce IS NULL AND payload_cipher IS NULL AND payload_retired_at IS NOT NULL FOR UPDATE""",owner,id){
        Retired(it.getLong(1),it.getString(2),it.getString(3),Json.parseToJsonElement(it.getString(4)).jsonObject,it.getBytes(5))
    }
    private fun retiredBound(c:Connection,s:Retired,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,id:String)=
        s.session==session&&s.device==device&&credential?.installation==s.installation&&lease.owned(c,coach,session,credential,"linked-result:"+id)?.acknowledged==true
    private fun publicReceipt(receipt:JsonObject)=JsonObject(receipt.filterKeys{it!="canonical_digest"})
    private fun retiredReply(s:Retired)=buildJsonObject{put("state","ACKNOWLEDGED");put("receipt",publicReceipt(s.receipt))}
    private fun state(value:String)=buildJsonObject{put("state",value)}
    private fun result(r:AssistantLinkedCompetitionResultCreateRequest,updated:Long=r.issuedAt)=buildJsonObject{
        put("id",r.resultId);put("coachId",r.localCoachId);put("createdAt",r.issuedAt);put("updatedAt",updated);put("version",1);put("deletedAt",JsonNull)
        put("clientId",r.clientId);put("date",r.date.toString());put("style",r.event.style.name);put("distanceM",r.event.distanceM);put("poolM",r.event.poolM)
        put("timeCs",r.timeCs);put("kind","COMPETITION");put("eventName",r.eventName);put("note",JsonNull)
    }
    private fun updatedStart(r:AssistantLinkedCompetitionResultCreateRequest,base:JsonObject,updated:Long=r.issuedAt)=
        JsonObject(base+mapOf("updatedAt" to JsonPrimitive(updated),"version" to JsonPrimitive(r.startRevision.version+1),
            "resultCs" to JsonPrimitive(r.timeCs),"resultId" to JsonPrimitive(r.resultId)))
    private fun pair(start:JsonObject,result:JsonObject)=buildJsonObject{put("competition_start",start);put("result",result)}
    private fun pairDigest(data:JsonObject):ByteArray {
        val normalized=JsonObject(data.toSortedMap().mapValues{(_,v)->JsonObject(v.jsonObject.toSortedMap())})
        return digest(normalized.toString())
    }
    private fun pairDigestText(data:JsonObject)=pairDigest(data).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
    private fun refs(r:AssistantLinkedCompetitionResultCreateRequest)=OwnerProtectedCasProof.LinkedRefs(r.startId,r.startSequence,r.entryId,r.entrySequence,r.competitionId,r.competitionSequence,r.clientId,r.clientSequence)
    private fun command(r:AssistantLinkedCompetitionResultCreateRequest)="linked-result:"+r.commandId
    private fun authorized(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String)=
        coach.id==owner&&capability==CAPABILITY&&grants.eligible(c,auth.accounts)!=null&&lease.boundDevice(c,coach,session,credential,device)
    private fun bound(s:Stored,session:Long,device:String,credential:AssistantInstallationLeaseProof.Credential?)=
        s.session==session&&s.device==device&&credential?.installation==s.installation
    private fun live(c:Connection,s:Stored,rev:Long?):AssistantLinkedCompetitionResultPlanning.Plan?{
        val t=target(c)?:return null
        if(rev!=s.rev||t.epoch!=s.request.epoch||t.session!=s.session||t.device!=s.device||t.installation!=s.installation)return null
        return planner.recheck(c,s.request,s.clientName)
    }
    private fun ownsLease(c:Connection,s:Stored,coach:Coach,credential:AssistantInstallationLeaseProof.Credential?)=lease.owned(c,coach,s.session,credential,command(s.request))
    private fun reserved(c:Connection,r:AssistantLinkedCompetitionResultCreateRequest):Boolean{
        val rows=c.query("""SELECT entity,row_id FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND command_id=?""",owner,r.epoch,r.commandId){it.getString(1) to it.getString(2)}
        return rows.toSet()==setOf("competition_start" to r.startId,"result" to r.resultId)&&rows.size==2
    }
    private fun payload(s:Stored)=JsonObject(requestJson(s.request)+("state" to JsonPrimitive(s.state)))
    fun next(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,mcp:McpBatches?=null):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        val rev=revision(c,true);lock(c)
        fun pending()=c.queryOne("""SELECT command_id FROM assistant_linked_result_create_intent WHERE coach_id=? AND mobile_session_id=? AND installation_id=? AND device_id=?
            AND state IN ('QUEUED','RESERVED','COMMITTED') ORDER BY CASE state WHEN 'COMMITTED' THEN 0 WHEN 'RESERVED' THEN 1 ELSE 2 END,issued_at LIMIT 1""",owner,session,credential!!.installation,device){it.getString(1)}
        // Always finish existing protected work first. The optional pilot never replaces mobile admission.
        val id=pending() ?: run {
            if(mcp==null || rev==null || !mcp.resume(c,session,credential!!.installation,device)) return state("IDLE")
            pending() ?: return state("IDLE")
        }
        val s=stored(c,id)?:return null
        if(s.state=="QUEUED"&&live(c,s,rev)==null){
            val next=if(now()>=s.request.expiresAt)"EXPIRED" else if(rev!=s.rev)"REVOKED" else "CONFLICT"
            c.update("UPDATE assistant_linked_result_create_intent SET state=? WHERE coach_id=? AND command_id=? AND state='QUEUED'",next,owner,id)
            return state(next)
        }
        return payload(s)
    }
    fun reserve(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        val rev=revision(c,true);lock(c)
        retired(c,id)?.let{return if(retiredBound(c,it,coach,session,credential,device,id))retiredReply(it)else null}
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request
        if(s.state=="RESERVED")return state(if(live(c,s,rev)!=null&&reserved(c,r)&&ownsLease(c,s,coach,credential)!=null)"RESERVED" else "CONFLICT")
        if(s.state!="QUEUED")return state(s.state)
        if(live(c,s,rev)==null)return state("CONFLICT")
        if(lease.claim(c,coach,session,requireNotNull(credential),"protected_v1",command(r))==null)return state("QUEUED")
        check(registry.reserveLinkedResult(c,refs(r),r.resultId,r.epoch,r.commandId,result(r))){"linked result reservation changed"}
        for((entity,rowId)in listOf("competition_start" to r.startId,"result" to r.resultId))
            check(c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES(?,?,?,?,?)",owner,r.epoch,entity,rowId,r.commandId)==1)
        check(c.update("UPDATE assistant_linked_result_create_intent SET state='RESERVED' WHERE coach_id=? AND command_id=? AND state='QUEUED'",owner,id)==1)
        return state("RESERVED")
    }
    fun basis(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        val rev=revision(c,true);lock(c);if(retired(c,id)!=null)return null
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request
        if(s.state!="RESERVED"||!reserved(c,r)||ownsLease(c,s,coach,credential)==null)return null
        val plan=live(c,s,rev)?:return null
        return buildJsonObject{for((entity,base)in plan.bases){put(entity+"_seq",base.seq);put(entity,base.data)};put("result_absent",true)}
    }
    private fun canonical(c:Connection,r:AssistantLinkedCompetitionResultCreateRequest,receipt:JsonObject):JsonObject?{
        val startSeq=receipt["start_seq"]?.jsonPrimitive?.longOrNull?:return null
        val resultSeq=receipt["result_seq"]?.jsonPrimitive?.longOrNull?:return null
        val updated=receipt["updated_at"]?.jsonPrimitive?.longOrNull?:return null
        fun fetch(entity:String,id:String,seq:Long)=c.queryOne("SELECT data::text FROM sync_row WHERE owner=? AND entity=? AND id=? AND seq=? AND deleted_at IS NULL",owner,entity,id,seq){Json.parseToJsonElement(it.getString(1)).jsonObject}
        val start=fetch("competition_start",r.startId,startSeq)?:return null
        val resultRow=fetch("result",r.resultId,resultSeq)?:return null
        if(start["resultId"]!=JsonPrimitive(r.resultId)||start["resultCs"]!=JsonPrimitive(r.timeCs)||resultRow!=result(r,updated))return null
        val rows=pair(start,resultRow)
        return rows.takeIf{receipt["canonical_digest"]?.jsonPrimitive?.contentOrNull==pairDigestText(rows)}
    }
    private fun committedReply(c:Connection,s:Stored):JsonObject?{
        val receipt=s.receipt?:return null
        val rows=canonical(c,s.request,receipt)?:return null
        return buildJsonObject{put("state","COMMITTED");put("receipt",publicReceipt(receipt));put("canonical",rows);put("canonical_digest",pairDigestText(rows))}
    }
    fun commit(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String,submitted:JsonObject):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        if(submitted.keys!=setOf("competition_start","result")||submitted.values.any{it !is JsonObject})return state("CONFLICT")
        val hash=pairDigest(submitted)
        val rev=revision(c,true);lock(c)
        retired(c,id)?.let{
            if(!retiredBound(c,it,coach,session,credential,device,id))return null
            return if(same(it.submittedHash,hash))retiredReply(it)else state("CONFLICT")
        }
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request
        if(ownsLease(c,s,coach,credential)==null)return state("CONFLICT")
        if(s.state=="COMMITTED")return if(same(s.submittedHash,hash))committedReply(c,s)else state("CONFLICT")
        if(s.state!="RESERVED"||!reserved(c,r))return state("CONFLICT")
        val plan=live(c,s,rev)?:return state("CONFLICT")
        val startBase=plan.bases.getValue("start").data
        if(r.startRevision.version==Int.MAX_VALUE||submitted!=pair(updatedStart(r,startBase),result(r))||
            !registry.canInsertLinkedResult(c,refs(r),r.resultId,r.epoch,r.commandId,result(r)))return state("CONFLICT")
        val canonicalAt=maxOf(now(),r.issuedAt)
        val start=updatedStart(r,startBase,canonicalAt);val result=result(r,canonicalAt)
        val resultSeq=c.queryOne("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
          VALUES(?,'result',?,1,?,?,?::jsonb,nextval('sync_seq'),?) RETURNING seq""",owner,r.resultId,canonicalAt,s.device,result.toString(),owner){it.getLong(1)}?:error("linked result insert failed")
        val startSeq=c.queryOne("""UPDATE sync_row SET version=?,updated_at=?,device_id=?,data=?::jsonb,seq=nextval('sync_seq')
          WHERE owner=? AND entity='competition_start' AND id=? AND seq=? AND version=? AND updated_at=? AND deleted_at IS NULL RETURNING seq""",
          r.startRevision.version+1,canonicalAt,s.device,start.toString(),owner,r.startId,r.startSequence,r.startRevision.version,r.startRevision.updatedAt){it.getLong(1)}?:error("linked start CAS failed")
        check(registry.markInsertedLinkedResult(c,refs(r),r.resultId,r.epoch,r.commandId,startSeq,resultSeq)){"linked result mark failed"}
        val rows=pair(start,result);val digestText=pairDigestText(rows)
        val receipt=buildJsonObject{put("start_id",r.startId);put("result_id",r.resultId);put("start_seq",startSeq);put("result_seq",resultSeq);
            put("start_version",r.startRevision.version+1);put("result_version",1);put("updated_at",canonicalAt);put("canonical_digest",digestText)}
        check(c.update("UPDATE assistant_linked_result_create_intent SET state='COMMITTED',receipt=?::jsonb,submitted_hash=? WHERE coach_id=? AND command_id=? AND state='RESERVED'",receipt.toString(),hash,owner,id)==1)
        return buildJsonObject{put("state","COMMITTED");put("receipt",publicReceipt(receipt));put("canonical",rows);put("canonical_digest",digestText)}
    }
    fun acknowledge(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,device:String,capability:String,id:String,startSeq:Long,resultSeq:Long,canonicalDigest:String):JsonObject?{
        if(!authorized(c,coach,session,credential,device,capability))return null
        lock(c)
        fun matches(receipt:JsonObject)=receipt["start_seq"]?.jsonPrimitive?.longOrNull==startSeq&&receipt["result_seq"]?.jsonPrimitive?.longOrNull==resultSeq&&
            receipt["canonical_digest"]?.jsonPrimitive?.contentOrNull==canonicalDigest
        retired(c,id)?.let{
            if(!retiredBound(c,it,coach,session,credential,device,id))return null
            return if(matches(it.receipt))retiredReply(it)else state("CONFLICT")
        }
        val s=stored(c,id)?.takeIf{bound(it,session,device,credential)}?:return null
        val r=s.request;val receipt=s.receipt?:return state("CONFLICT")
        val held=ownsLease(c,s,coach,credential)?:return state("CONFLICT")
        if(s.state!="COMMITTED"||!matches(receipt)||!reserved(c,r)||canonical(c,r,receipt)==null)return state("CONFLICT")
        check(lease.acknowledge(c,coach,session,requireNotNull(credential),"protected_v1",held,true)){"linked lease ACK changed"}
        check(c.update("DELETE FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND command_id=?",owner,r.epoch,r.commandId)==2)
        val retiredAt=now()
        check(c.update("UPDATE assistant_linked_result_create_intent SET state='ACKNOWLEDGED',acknowledged_at=?,payload_nonce=NULL,payload_cipher=NULL,payload_retired_at=? WHERE coach_id=? AND command_id=? AND state='COMMITTED'",retiredAt,retiredAt,owner,id)==1)
        return buildJsonObject{put("state","ACKNOWLEDGED");put("receipt",publicReceipt(receipt))}
    }
}
