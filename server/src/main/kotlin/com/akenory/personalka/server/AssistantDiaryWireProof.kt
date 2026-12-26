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
import java.security.SecureRandom
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import io.ktor.http.HttpHeaders
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.header
import io.ktor.server.routing.get
import kotlinx.html.*
import kotlinx.datetime.LocalDate

/** Synthetic only; fixture seeds already approved command, no browser/production enrollment or actual scope UI. */
class AssistantDiaryWireStage internal constructor(internal val sessionId:Long,internal val deviceId:String,internal val epoch:String,key:ByteArray=ByteArray(32).also{SecureRandom().nextBytes(it)},internal val canonicalClockProof:Boolean=false,internal val lease:AssistantInstallationLeaseProof?=null,internal val runtimePriming:Boolean=false,internal val cohort:OwnerProtectedCohortProof?=null,internal val registry:OwnerProtectedCasProof?=null,keyRing:DiaryPayloadKeys?=null) {
    init{require(cohort==null||(runtimePriming&&lease!=null&&registry!=null))}
    internal val payloadKeys=keyRing?:DiaryPayloadKeys.fixture(key)
}

private const val DIARY_CAP="assistant_diary_wire_proof_v1"
private const val DIARY_MOBILE="/api/v1/assistant/diary-wire-proof"
private const val DIARY_ROOT="/assistant/diary-proof"
private fun JsonObject.dText(k:String)=(this[k] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
private fun JsonObject.dLong(k:String)=(this[k] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
private fun dState(state:String)=buildJsonObject{put("state",state)}
private fun AssistantDiaryRequest.refs():List<DiaryRowRef> = dependencyRefs()
private fun AssistantDiaryRequest.revision(ref:DiaryRowRef):DiaryRevision=revisionOf(ref)
private data class Base(val ref:DiaryRowRef,val seq:Long,val row:JsonObject)
private data class RowStamp(val version:Long,val updated:Long)
private data class Stored(
    val r:AssistantDiaryRequest,val seqs:Map<DiaryRowRef,Long>,val deps:String,val rev:Long,
    val epoch:String,val session:Long,val device:String,val state:String,val receipt:JsonArray?,val browser:ByteArray?,val preview:ByteArray?,val submitted:JsonArray?,
)


internal data class DiaryBrowserChoice(val training:String,val client:String,val name:String,val start:String,
    val sourceSeq:Long,val sourceRevision:DiaryRevision,val participation:String,val participationSeq:Long,val participationRevision:DiaryRevision)
internal class DiaryBrowserSelection(val token:String,val choices:List<DiaryBrowserChoice>,val revision:Long,val browser:ByteArray,val expires:Long,val selection:String)
internal class DiaryBrowserPreview(val request:AssistantDiaryRequest,val seqs:Map<DiaryRowRef,Long>,val deps:String,val revision:Long,val browser:ByteArray,val secret:ByteArray,val name:String,val selection:String)

/** All operations explicit typed fields. No raw sync-row request; only synthetic actor can seed intent. */
internal class DiaryWireStore(val access:AssistantAccess,val auth:Auth,val stage:AssistantDiaryWireStage,val now:()->Long){
    private val grants=AssistantGrants(access,now)
    private val random=SecureRandom()
    private fun aad(id:String,epoch:String,rev:Long)=("diary-proof-v1|"+access.coachId+"|"+epoch+"|"+id+"|"+rev).toByteArray(Charsets.UTF_8)
    private fun encrypt(r:AssistantDiaryRequest,rev:Long,epoch:String):DiaryPayloadKeys.Sealed{
        val plain=buildJsonObject{put("fact",r.fact);put("behavior",r.behavior);put("next_plan",r.nextPlan)}.toString().toByteArray(Charsets.UTF_8)
        return try{stage.payloadKeys.seal(aad(r.commandId,epoch,rev),plain)}finally{plain.fill(0)}
    }
    private fun decrypt(id:String,epoch:String,rev:Long,keyId:String?,nonce:ByteArray?,encrypted:ByteArray?):JsonObject{
        val plain=stage.payloadKeys.open(aad(id,epoch,rev),keyId,nonce,encrypted)
        return try{Json.parseToJsonElement(plain.toString(Charsets.UTF_8)).jsonObject}finally{plain.fill(0)}
    }
    // Never admit a new command while any retained encrypted recovery payload requires an unavailable key.
    private fun payloadKeysReady(c:Connection)=c.query("SELECT DISTINCT payload_key_id FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND payload_cipher IS NOT NULL",access.coachId){it.getString(1)}.all(stage.payloadKeys::canRead)
    private fun revision(c:Connection,lock:Boolean=false):Long?{
        if(grants.eligible(c,auth.accounts)==null)return null
        return c.queryOne("SELECT revision FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read AND diary_read AND diary_create"+
            if(lock)" FOR UPDATE"else "",access.coachId){it.getLong(1)}
    }
    private data class Target(val session:Long,val device:String,val epoch:String,val installation:String?)
    private fun target(c:Connection):Target?=if(stage.cohort==null)Target(stage.sessionId,stage.deviceId,stage.epoch,null)
        else stage.cohort.selection(c)?.let{Target(it.session,it.device,it.epoch,it.installation)}
    private fun selectionKey(c:Connection):String?=target(c)?.let{listOf(it.epoch,it.session,it.device,it.installation.orEmpty()).joinToString("|")}
    private fun fence(c:Connection):Boolean{
        val t=target(c)?:return false
        return payloadKeysReady(c)&&c.queryOne("SELECT epoch FROM owner_sync_fence WHERE coach_id=?",access.coachId){it.getString(1)}==t.epoch
    }
    private fun mobile(c:Connection,token:String?,device:String?,epoch:String?,cap:String?,credential:AssistantInstallationLeaseProof.Credential?):Boolean{
        val t=target(c)?:return false
        return token!=null&&device==t.device&&epoch==t.epoch&&cap==DIARY_CAP&&fence(c)&&grants.eligible(c,auth.accounts)!=null&&
            c.queryOne("SELECT coach_id FROM coach_session WHERE id=? AND token_hash=? AND expires_at>now()",
                t.session,Accounts.tokenHash(token)){it.getString(1)}==access.coachId&&
            (if(stage.cohort!=null)credential?.installation==t.installation&&auth.accounts.byId(c,access.coachId)?.let{stage.lease?.boundDevice(c,it,t.session,credential,t.device)}==true
             else if(stage.runtimePriming) auth.accounts.byId(c,access.coachId)?.let{stage.lease?.runtimeLive(c,it,t.session,credential,t.device)}==true
             else stage.lease==null||auth.accounts.byId(c,access.coachId)?.let{stage.lease.live(c,it,t.session,credential)}==true)
    }

    private val selections=LinkedHashMap<String,DiaryBrowserSelection>()
    private val browserPreviews=LinkedHashMap<String,DiaryBrowserPreview>()
    private fun token()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
    private fun browserHash(key:String)=AssistantAccess.digest("diary-browser:"+key)
    private fun previewHash(secret:String)=AssistantAccess.digest("diary-preview:"+secret)
    private fun same(a:ByteArray,b:ByteArray)=MessageDigest.isEqual(a,b)
    fun browserCsrf(c:Connection,key:String?):String?=if(!fence(c)||revision(c)==null)null else grants.csrf(c,auth.accounts,key)
    private fun browserRevision(c:Connection,key:String?,csrf:String?,lock:Boolean=false):Long?{
        val rev=revision(c,lock)?:return null
        val expected=grants.csrf(c,auth.accounts,key)?:return null
        return rev.takeIf{sameText(expected,csrf)}
    }

    /** Exact own client name search; no list/export/contacts. Candidates limited to the requested date and attended DONE lessons. */
    fun select(c:Connection,key:String,csrf:String?,name:String,date:LocalDate):DiaryBrowserSelection?{
        val rev=browserRevision(c,key,csrf)?:return null
        if(!fence(c))return null
        val clean=name.trim().replace(Regex("\\s+")," ")
        if(clean.isBlank()||clean.length>120)return null
        val choices=c.query("""SELECT t.id,c.id,c.data->>'lastName',c.data->>'firstName',c.data->>'middleName',t.data->>'start',
                t.seq,t.version,t.updated_at,p.id,p.seq,p.version,p.updated_at
            FROM sync_row c JOIN sync_row p ON p.owner=c.owner AND p.entity='participation' AND p.deleted_at IS NULL AND p.data->>'clientId'=c.id
            JOIN sync_row t ON t.owner=c.owner AND t.entity='training' AND t.deleted_at IS NULL AND t.id=p.data->>'trainingId'
            WHERE c.owner=? AND c.entity='client' AND c.deleted_at IS NULL AND c.data->>'status'='ACTIVE'
              AND (lower(trim(concat_ws(' ',c.data->>'lastName',c.data->>'firstName')))=lower(?) OR
                   lower(trim(concat_ws(' ',c.data->>'firstName',c.data->>'lastName')))=lower(?) OR
                   lower(trim(concat_ws(' ',c.data->>'lastName',c.data->>'firstName',nullif(c.data->>'middleName',''))))=lower(?))
              AND p.data->>'status'='ATTENDED' AND t.data->>'status'='DONE' AND t.data->>'owner'='SELF' AND t.data->>'conductedBy'='SELF'
              AND t.data->>'groupId' IS NULL AND t.data->>'seriesId' IS NULL AND COALESCE(trim(t.data->>'fact'),'')=''
              AND substring(t.data->>'start',1,10)=?
              AND EXISTS(SELECT 1 FROM sync_row ty WHERE ty.owner IN (c.owner,'') AND ty.entity='training_type'
                 AND ty.id=t.data->>'typeId' AND ty.deleted_at IS NULL AND ty.data->>'kind'='PERSONAL')
            ORDER BY t.data->>'start',t.id LIMIT 6""",access.coachId,clean,clean,clean,date.toString()){rs->
            DiaryBrowserChoice(rs.getString(1),rs.getString(2),listOfNotNull(rs.getString(3),rs.getString(4),rs.getString(5)?.takeIf{it.isNotBlank()}).joinToString(" "),rs.getString(6),
                rs.getLong(7),DiaryRevision(rs.getInt(8),rs.getLong(9)),rs.getString(10),rs.getLong(11),DiaryRevision(rs.getInt(12),rs.getLong(13)))
        }
        // Unresolvable identical display name+time remains ambiguous, no arbitrary selected row.
        if(choices.size>5||choices.groupingBy{it.name+"|"+it.start}.eachCount().values.any{it>1})return null
        return DiaryBrowserSelection(token(),choices,rev,browserHash(key),now()+AssistantDiaryRules.MAX_TTL_MS,selectionKey(c)?:return null)
    }
    @Synchronized fun rememberSelection(s:DiaryBrowserSelection){
        selections.entries.removeIf{it.value.expires<=now()};while(selections.size>=16)selections.remove(selections.keys.first())
        selections[s.token]=s
    }
    @Synchronized private fun selection(token:String)=selections[token]?.takeIf{it.expires>now()}
    private data class Raw(val ref:DiaryRowRef,val seq:Long,val revision:DiaryRevision,val data:JsonObject)
    private fun raw(c:Connection,ref:DiaryRowRef):Raw?=c.queryOne("SELECT seq,version,updated_at,data::text FROM sync_row WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL",
        access.coachId,ref.entity,ref.id){Raw(ref,it.getLong(1),DiaryRevision(it.getInt(2),it.getLong(3)),LegacyParticipationCanonical.project(ref.entity,Json.parseToJsonElement(it.getString(4)).jsonObject))}
    fun previewBrowser(c:Connection,key:String,csrf:String?,selectionToken:String,chosen:String,fact:String,behavior:String,plan:String):Pair<DiaryBrowserPreview,String>?{
        val rev=browserRevision(c,key,csrf)?:return null
        val selected=selection(selectionToken)?:return null
        if(!fence(c)||selected.selection!=selectionKey(c)||selected.revision!=rev||!same(selected.browser,browserHash(key)))return null
        val choice=selected.choices.singleOrNull{it.training+":"+it.client==chosen}?:return null
        val currentName=c.queryOne("SELECT data->>'lastName',data->>'firstName',data->>'middleName' FROM sync_row WHERE owner=? AND entity='client' AND id=? AND deleted_at IS NULL AND data->>'status'='ACTIVE'",access.coachId,choice.client){rs->
            listOfNotNull(rs.getString(1),rs.getString(2),rs.getString(3)?.takeIf{it.isNotBlank()}).joinToString(" ")
        }
        if(currentName!=choice.name)return null
        val t=raw(c,DiaryRowRef("training",choice.training))?:return null
        if(t.seq!=choice.sourceSeq||t.revision!=choice.sourceRevision||t.data.dText("start")!=choice.start)return null
        val pId=c.query("SELECT id FROM sync_row WHERE owner=? AND entity='participation' AND deleted_at IS NULL AND data->>'trainingId'=? AND data->>'clientId'=?",
            access.coachId,choice.training,choice.client){it.getString(1)}.singleOrNull()?:return null
        if(pId!=choice.participation)return null
        val p=raw(c,DiaryRowRef("participation",pId))?:return null
        if(p.seq!=choice.participationSeq||p.revision!=choice.participationRevision)return null
        val start=runCatching{LocalDateTime.parse(t.data.dText("start").orEmpty())}.getOrNull()?:return null
        // Optional plan targets the next actual planned session or the client pendingPlan, never invents text.
        val nextId=if(plan.isBlank())null else c.queryOne("""SELECT t.id FROM sync_row p JOIN sync_row t ON t.owner=p.owner AND t.entity='training' AND t.deleted_at IS NULL AND t.id=p.data->>'trainingId'
            WHERE p.owner=? AND p.entity='participation' AND p.deleted_at IS NULL AND p.data->>'clientId'=? AND p.data->>'status' NOT IN ('CANCELLED','CANCELLED_CHARGED')
              AND t.data->>'status'='PLANNED' AND t.data->>'start'>? AND t.data->>'groupId' IS NULL
            ORDER BY t.data->>'start',t.id LIMIT 1""",access.coachId,choice.client,start.toString()){it.getString(1)}
        val n=if(plan.isBlank())null else {raw(c,if(nextId==null)DiaryRowRef("client",choice.client)else DiaryRowRef("training",nextId))?:return null}
        val target=when{
            n==null->null
            n.ref.entity=="client"->DiaryNextTarget.Client(n.ref.id,n.revision)
            else->DiaryNextTarget.Training(n.ref.id,n.revision,runCatching{LocalDateTime.parse(n.data.dText("start").orEmpty())}.getOrNull()?:return null)
        }
        val local=t.data.dText("coachId")?:return null
        val issued=now()
        val r=AssistantDiaryRequest(UUID.randomUUID().toString(),local,t.ref.id,choice.client,p.ref.id,t.revision,p.revision,start,
            fact,behavior.takeIf{it.isNotBlank()},plan.takeIf{it.isNotBlank()},target,issued,issued+AssistantDiaryRules.MAX_TTL_MS)
        val seqs=listOfNotNull(t,p,n).associate{it.ref to it.seq}
        if(AssistantDiaryRules.problem(r,issued)!=null||readBases(c,r,seqs)==null)return null
        val secret=token()
        return DiaryBrowserPreview(r,seqs,deps(c),rev,browserHash(key),previewHash(secret),choice.name,selectionKey(c)?:return null) to secret
    }
    @Synchronized fun rememberPreview(p:DiaryBrowserPreview){
        browserPreviews.entries.removeIf{it.value.request.expiresAt<=now()};while(browserPreviews.size>=16)browserPreviews.remove(browserPreviews.keys.first())
        browserPreviews[p.request.commandId]=p
    }
    @Synchronized private fun browserPreview(id:String)=browserPreviews[id]?.takeIf{it.request.expiresAt>now()}
    fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
        val rev=browserRevision(c,key,csrf,true)?:return null
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        val bh=browserHash(key);val ph=previewHash(secret)
        // Status path doesn't decrypt/read diary content; only original same browser and preview can get state.
        val existing=c.queryOne("SELECT state,grant_revision,browser_hash,preview_hash FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=? FOR UPDATE",
            access.coachId,id){rs->Triple(rs.getString(1),rs.getLong(2),rs.getBytes(3) to rs.getBytes(4))}
        if(existing!=null){
            val (state,revision,hashes)=existing
            return state.takeIf{revision==rev&&hashes.first?.let{same(it,bh)}==true&&hashes.second?.let{same(it,ph)}==true}
        }
        val p=browserPreview(id)?:return null
        if(!fence(c)||p.selection!=selectionKey(c)||p.revision!=rev||!same(p.browser,bh)||!same(p.secret,ph)||deps(c)!=p.deps||readBases(c,p.request,p.seqs)==null)return null
        insert(c,p.request,p.seqs,rev,p.deps,p.browser,p.secret)
        return "QUEUED"
    }

    private fun deps(c:Connection):String{
        val pair=c.queryOne("SELECT COALESCE(max(seq),0),count(*) FROM sync_row WHERE owner IN (?,?)",access.coachId,Sync.CLUB){it.getLong(1) to it.getLong(2)}?:error("deps")
        val purge=c.queryOne("SELECT value FROM server_info WHERE key='sync_purged_seq'"){it.getString(1)}?:"0"
        return "${pair.first}:${pair.second}:$purge"
    }
    private fun readBases(c:Connection,r:AssistantDiaryRequest,seqs:Map<DiaryRowRef,Long>):List<Base>?{
        val target=r.target
        if(seqs.keys!=r.refs().toSet())return null
        val rows=mutableListOf<Base>()
        for(ref in r.refs()){
            val expected=r.revision(ref)
            val row=c.queryOne("SELECT seq,version,updated_at,data::text FROM sync_row WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL",
                access.coachId,ref.entity,ref.id){listOf(it.getLong(1),it.getLong(2),it.getLong(3)) to LegacyParticipationCanonical.project(ref.entity,Json.parseToJsonElement(it.getString(4)).jsonObject)}?:return null
            val (stamp,data)=row
            if(stamp[0]!=seqs[ref]||stamp[1]!=expected.version.toLong()||stamp[2]!=expected.updatedAt||data.dText("id")!=ref.id||
                data.dText("coachId")!=r.localCoachId||data.dLong("version")!=stamp[1]||data.dLong("updatedAt")!=stamp[2]||
                data["deletedAt"] !in listOf(null,JsonNull)||data.dText("scope")=="CLUB")return null
            rows+=Base(ref,stamp[0],data)
        }
        val t=rows[0].row;val p=rows[1].row;val next=rows.getOrNull(2)?.row
        fun own(t:JsonObject)=t.dText("owner")=="SELF"&&t.dText("conductedBy")=="SELF"&&t["seriesId"] in listOf(null,JsonNull)&&t["groupId"] in listOf(null,JsonNull)
        if(!own(t)||t.dText("status")!="DONE"||t.dText("start")!=r.start.toString()||
            t.dLong("doneAt")==null||!t.dText("fact").isNullOrBlank()||(r.behavior!=null&&!p.dText("behavior").isNullOrBlank())||
            p.dText("trainingId")!=r.trainingId||p.dText("clientId")!=r.clientId||p.dText("status")!="ATTENDED"||p.dText("coach")!="SELF")return null
        // Exact one existing participation for source and next. Local actual domain also revalidates type/settings/next target.
        when(target){
            is DiaryNextTarget.Training->{
                if(next==null||!own(next)||next.dText("status")!="PLANNED"||next.dText("start")!=target.start.toString()||
                    !next.dText("plan").isNullOrBlank()||next["planCarriedFromId"] !in listOf(null,JsonNull)||next["planCarriedText"] !in listOf(null,JsonNull))return null
                val nextPeople=c.query("SELECT data::text FROM sync_row WHERE owner=? AND entity='participation' AND deleted_at IS NULL AND data->>'trainingId'=?",
                    access.coachId,target.id){rs->
                    val p=LegacyParticipationCanonical.project("participation",Json.parseToJsonElement(rs.getString(1)).jsonObject)
                    listOf(p.dText("clientId"),p.dText("status"),p.dText("coach"))
                }
                if(nextPeople.singleOrNull()!=listOf(r.clientId,"EXPECTED","SELF"))return null
            }
            is DiaryNextTarget.Client->if(next==null||target.id!=r.clientId||next.dText("status")!="ACTIVE"||!next.dText("pendingPlan").isNullOrBlank())return null
            null->if(next!=null)return null
        }
        val people=c.queryOne("SELECT count(*) FROM sync_row WHERE owner=? AND entity='participation' AND deleted_at IS NULL AND data->>'trainingId'=?",access.coachId,r.trainingId){it.getInt(1)}
        if(people!=1)return null
        return rows
    }
    /** Test fixture explicitly seeds a synthetic approved operation; never called by a route or main. */
    fun seed(c:Connection,r:AssistantDiaryRequest,seqs:Map<DiaryRowRef,Long>):Boolean{
        val rev=revision(c,true)?:return false
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        if(!fence(c)||AssistantDiaryRules.problem(r,now())!=null||readBases(c,r,seqs)==null)return false
        insert(c,r,seqs,rev,deps(c),null,null)
        return true
    }
    private fun insert(c:Connection,r:AssistantDiaryRequest,seqs:Map<DiaryRowRef,Long>,rev:Long,stamp:String,browser:ByteArray?,preview:ByteArray?){
        val target=r.target
        val t=this.target(c)?:error("executor unavailable")
        val encrypted=encrypt(r,rev,t.epoch)
        c.update("""INSERT INTO assistant_diary_wire_proof_intent(command_id,coach_id,epoch,grant_revision,mobile_session_id,device_id,
            local_coach_id,training_id,client_id,participation_id,next_id,source_seq,source_version,source_updated_at,source_start,
            participation_seq,participation_version,participation_updated_at,next_seq,next_version,next_updated_at,next_start,next_entity,
            deps_stamp,issued_at,expires_at,state,payload_nonce,payload_cipher,browser_hash,preview_hash,payload_key_id)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'QUEUED',?,?,?,?,?)""",r.commandId,access.coachId,t.epoch,rev,t.session,t.device,
            r.localCoachId,r.trainingId,r.clientId,r.participationId,target?.id,seqs[DiaryRowRef("training",r.trainingId)],r.trainingRevision.version,r.trainingRevision.updatedAt,r.start.toString(),
            seqs[DiaryRowRef("participation",r.participationId)],r.participationRevision.version,r.participationRevision.updatedAt,
            r.targetRef()?.let{seqs[it]},target?.revision?.version,target?.revision?.updatedAt,(target as? DiaryNextTarget.Training)?.start?.toString(),r.targetRef()?.entity,
            stamp,r.issuedAt,r.expiresAt,encrypted.nonce,encrypted.cipher,browser,preview,encrypted.keyId)
    }

    private fun stored(c:Connection,id:String):Stored?=c.queryOne("""SELECT command_id,local_coach_id,training_id,client_id,participation_id,next_id,
        source_seq,source_version,source_updated_at,source_start,participation_seq,participation_version,participation_updated_at,
        next_seq,next_version,next_updated_at,next_start,fact,behavior,next_plan,issued_at,expires_at,deps_stamp,grant_revision,
        epoch,mobile_session_id,device_id,state,receipt::text,payload_nonce,payload_cipher,browser_hash,preview_hash,submitted_stamps::text,next_entity,payload_key_id FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=? FOR UPDATE""",access.coachId,id){rs->
        val payload=decrypt(rs.getString(1),rs.getString(25),rs.getLong(24),rs.getString(36),rs.getBytes(30),rs.getBytes(31))
        val r=AssistantDiaryRequest(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),
            DiaryRevision(rs.getInt(8),rs.getLong(9)),DiaryRevision(rs.getInt(12),rs.getLong(13)),LocalDateTime.parse(rs.getString(10)),
            requireNotNull(payload.dText("fact")),payload.dText("behavior"),payload.dText("next_plan"),when(rs.getString(35)){
                "training"->DiaryNextTarget.Training(rs.getString(6),DiaryRevision(rs.getInt(15),rs.getLong(16)),LocalDateTime.parse(rs.getString(17)))
                "client"->DiaryNextTarget.Client(rs.getString(6),DiaryRevision(rs.getInt(15),rs.getLong(16)))
                null->null
                else->error("invalid stored diary target")
            },
            rs.getLong(21),rs.getLong(22))
        val seqs=r.refs().zip(listOfNotNull(rs.getLong(7),rs.getLong(11),r.target?.let{rs.getLong(14)})).toMap()
        Stored(r,seqs,rs.getString(23),rs.getLong(24),rs.getString(25),rs.getLong(26),rs.getString(27),rs.getString(28),rs.getString(29)?.let{Json.parseToJsonElement(it).jsonArray},rs.getBytes(32),rs.getBytes(33),rs.getString(34)?.let{Json.parseToJsonElement(it).jsonArray})
    }
    private fun bound(c:Connection,row:Stored)=target(c)?.let{row.epoch==it.epoch&&row.session==it.session&&row.device==it.device}==true
    private fun invalid(c:Connection,row:Stored,rev:Long?):String?=when{
        !bound(c,row)||row.rev!=rev||!fence(c)->"REVOKED"
        row.r.expiresAt<=now()->"EXPIRED"
        deps(c)!=row.deps||readBases(c,row.r,row.seqs)==null->"CONFLICT"
        else->null
    }
    private fun mark(c:Connection,row:Stored,state:String)=c.update("UPDATE assistant_diary_wire_proof_intent SET state=? WHERE coach_id=? AND command_id=? AND state IN ('QUEUED','RESERVED')",state,access.coachId,row.r.commandId)
    private fun reserved(c:Connection,row:Stored,ref:DiaryRowRef)=c.queryOne("SELECT command_id FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity=? AND row_id=?",
        access.coachId,row.epoch,ref.entity,ref.id){it.getString(1)}==row.r.commandId
    private fun ownedLease(c:Connection,row:Stored,credential:AssistantInstallationLeaseProof.Credential?)=auth.accounts.byId(c,access.coachId)?.let{stage.lease?.owned(c,it,row.session,credential,"diary:"+row.r.commandId)}
    private fun reserve(c:Connection,row:Stored,rev:Long?,credential:AssistantInstallationLeaseProof.Credential?):JsonObject{
        if(row.state=="RESERVED")return invalid(c,row,rev)?.let{mark(c,row,it);dState(it)}?:dState(if(row.r.refs().all{reserved(c,row,it)}&&(stage.lease==null||ownedLease(c,row,credential)!=null))"RESERVED" else "CONFLICT")
        if(row.state!="QUEUED")return dState(row.state)
        invalid(c,row,rev)?.let{mark(c,row,it);return dState(it)}
        if(row.r.refs().any{ref->c.queryOne("SELECT 1 FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity=? AND row_id=?",
                access.coachId,row.epoch,ref.entity,ref.id){true}==true}){mark(c,row,"CONFLICT");return dState("CONFLICT")}
        if(stage.cohort!=null&&(stage.lease==null||row.r.refs().any{ref->stage.registry?.canMark(c,ref.entity,ref.id,requireNotNull(row.seqs[ref]),row.epoch)!=true})){mark(c,row,"CONFLICT");return dState("CONFLICT")}
        if(stage.lease!=null){
            val coach=auth.accounts.byId(c,access.coachId)?:return dState("REVOKED")
            if(credential==null||stage.lease.claim(c,coach,row.session,credential,"protected_v1","diary:"+row.r.commandId)==null)return dState("QUEUED")
        }
        if(stage.cohort!=null)for(ref in row.r.refs())if(stage.registry?.mark(c,ref.entity,ref.id,requireNotNull(row.seqs[ref]),row.epoch)!=true)error("protected registry preflight changed")
        for(ref in row.r.refs())c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES (?,?,?,?,?)",
            access.coachId,row.epoch,ref.entity,ref.id,row.r.commandId)
        mark(c,row,"RESERVED");return dState("RESERVED")
    }
    private fun basis(c:Connection,row:Stored,rev:Long?,credential:AssistantInstallationLeaseProof.Credential?):JsonObject?{
        if(!stage.runtimePriming||row.state!="RESERVED"||invalid(c,row,rev)!=null||!row.r.refs().all{reserved(c,row,it)}||ownedLease(c,row,credential)==null)return null
        val bases=readBases(c,row.r,row.seqs)?:return null
        return buildJsonObject{put("bases",buildJsonArray{for(b in bases)addJsonObject{
            put("entity",b.ref.entity);put("id",b.ref.id);put("seq",b.seq);put("data",b.row)
        }})}
    }
    private fun payload(row:Stored)=buildJsonObject{
        val r=row.r;val target=r.target
        put("command_id",r.commandId);put("epoch",row.epoch);put("state",row.state);put("local_coach_id",r.localCoachId)
        put("training_id",r.trainingId);put("client_id",r.clientId);put("participation_id",r.participationId);put("next_id",target?.id);put("next_entity",r.targetRef()?.entity)
        put("source_seq",row.seqs[DiaryRowRef("training",r.trainingId)]);put("source_version",r.trainingRevision.version);put("source_updated_at",r.trainingRevision.updatedAt);put("source_start",r.start.toString())
        put("participation_seq",row.seqs[DiaryRowRef("participation",r.participationId)]);put("participation_version",r.participationRevision.version);put("participation_updated_at",r.participationRevision.updatedAt)
        put("next_seq",r.targetRef()?.let{row.seqs[it]});put("next_version",target?.revision?.version);put("next_updated_at",target?.revision?.updatedAt);put("next_start",(target as? DiaryNextTarget.Training)?.start?.toString())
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
    private fun commit(c:Connection,row:Stored,rev:Long?,provided:JsonArray,credential:AssistantInstallationLeaseProof.Credential?):JsonObject{
        if(stage.lease!=null&&ownedLease(c,row,credential)==null)return dState("CONFLICT")
        val given=stamps(provided)?:return dState("CONFLICT")
        if(!bound(c,row))return dState("REVOKED")
        if(row.state in listOf("COMMITTED","ACKNOWLEDGED"))
            return if((row.submitted?.let{stamps(it)}?:row.receipt?.let{stamps(it,true)})==given)receipt(row)else dState("CONFLICT")
        if(row.state!="RESERVED")return dState(row.state)
        invalid(c,row,rev)?.let{mark(c,row,it);return dState(it)}
        val bases=readBases(c,row.r,row.seqs)?:return dState("CONFLICT")
        if(given.keys!=row.r.writeRefs().toSet()||row.r.refs().any{!reserved(c,row,it)}||
            given.any{(ref,stamp)->stamp.version!=row.r.revision(ref).version.toLong()+1||stamp.updated<=0||(!stage.canonicalClockProof&&(stamp.updated<=row.r.revision(ref).updatedAt||stamp.updated>now()))}){
            mark(c,row,"CONFLICT");return dState("CONFLICT")
        }
        // All three preconditions validated before first mutation; any missing RETURNING throws so the entire PostgreSQL txn rolls back.
        val results=buildJsonArray{
            for(base in bases.filter{it.ref in row.r.writeRefs()}){
                val stamp=given.getValue(base.ref)
                val canonicalUpdated=if(stage.canonicalClockProof){if(row.r.revision(base.ref).updatedAt==Long.MAX_VALUE)error("canonical clock exhausted");maxOf(now(),row.r.revision(base.ref).updatedAt+1)}else stamp.updated
                val patch=when(base.ref){
                    DiaryRowRef("training",row.r.trainingId)->mapOf("fact" to JsonPrimitive(row.r.fact))
                    DiaryRowRef("participation",row.r.participationId)->mapOf("behavior" to JsonPrimitive(requireNotNull(row.r.behavior)))
                    row.r.targetRef()->if(base.ref.entity=="client")mapOf("pendingPlan" to JsonPrimitive(requireNotNull(row.r.nextPlan)))else mapOf("plan" to JsonPrimitive(requireNotNull(row.r.nextPlan)),"planCarriedFromId" to JsonPrimitive(row.r.trainingId),"planCarriedText" to JsonPrimitive(requireNotNull(row.r.nextPlan)))
                    else->error("unexpected diary write")
                }
                val data=JsonObject(base.row+patch+mapOf("version" to JsonPrimitive(stamp.version),"updatedAt" to JsonPrimitive(canonicalUpdated)))
                val seq=c.queryOne("""UPDATE sync_row SET version=?,updated_at=?,device_id=?,data=?::jsonb,seq=nextval('sync_seq')
                    WHERE owner=? AND entity=? AND id=? AND seq=? AND deleted_at IS NULL RETURNING seq""",stamp.version,canonicalUpdated,row.device,data.toString(),
                    access.coachId,base.ref.entity,base.ref.id,base.seq){it.getLong(1)}?:error("atomic diary CAS precondition")
                addJsonObject{put("entity",base.ref.entity);put("id",base.ref.id);put("seq",seq);put("version",stamp.version);put("updated_at",canonicalUpdated)}
            }
        }
        c.update("UPDATE assistant_diary_wire_proof_intent SET state='COMMITTED',receipt=?::jsonb,submitted_stamps=?::jsonb WHERE coach_id=? AND command_id=? AND state='RESERVED'",
            results.toString(),provided.toString(),access.coachId,row.r.commandId)
        return receipt(row.copy(state="COMMITTED",receipt=results,submitted=provided))
    }
    private fun ack(c:Connection,row:Stored,provided:JsonArray,credential:AssistantInstallationLeaseProof.Credential?):JsonObject{
        val execution=if(stage.lease!=null)ownedLease(c,row,credential)?:return dState("CONFLICT")else null
        if(!bound(c,row)||provided!=row.receipt)return dState("CONFLICT")
        if(row.state=="ACKNOWLEDGED")return receipt(row)
        if(row.state!="COMMITTED")return dState("CONFLICT")
        // Verify all current canonical seq and reservations before any release.
        for(element in provided){
            val obj=element.jsonObject;val ref=DiaryRowRef(requireNotNull(obj.dText("entity")),requireNotNull(obj.dText("id")))
            val seq=c.queryOne("SELECT seq FROM sync_row WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL",access.coachId,ref.entity,ref.id){it.getLong(1)}
            if(seq!=obj.dLong("seq")||!reserved(c,row,ref))return dState("CONFLICT")
        }
        for(ref in row.r.refs().filter{it !in row.r.writeRefs()}){
            val current=c.queryOne("SELECT seq FROM sync_row WHERE owner=? AND entity=? AND id=? AND deleted_at IS NULL",access.coachId,ref.entity,ref.id){it.getLong(1)}
            if(current!=row.seqs[ref]||!reserved(c,row,ref))return dState("CONFLICT")
        }
        if(stage.lease!=null){
            val coach=auth.accounts.byId(c,access.coachId)?:return dState("REVOKED")
            if(credential==null||execution==null||!stage.lease.acknowledge(c,coach,row.session,credential,"protected_v1",execution,true))return dState("CONFLICT")
        }
        c.update("UPDATE assistant_diary_wire_proof_intent SET state='ACKNOWLEDGED',payload_nonce=NULL,payload_cipher=NULL,payload_retired_at=? WHERE coach_id=? AND command_id=? AND state='COMMITTED'",now(),access.coachId,row.r.commandId)
        c.update("DELETE FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND command_id=?",access.coachId,row.epoch,row.r.commandId)
        return receipt(row.copy(state="ACKNOWLEDGED"))
    }
    private data class Retired(val session:Long,val device:String,val epoch:String,val receipt:JsonArray,val submitted:JsonArray?)
    private fun retired(c:Connection,id:String):Retired?=c.queryOne("""SELECT mobile_session_id,device_id,epoch,receipt::text,submitted_stamps::text
        FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=? AND state='ACKNOWLEDGED' AND payload_retired_at IS NOT NULL FOR UPDATE""",access.coachId,id){rs->
        Retired(rs.getLong(1),rs.getString(2),rs.getString(3),Json.parseToJsonElement(rs.getString(4)).jsonArray,rs.getString(5)?.let{Json.parseToJsonElement(it).jsonArray})
    }
    /** Exact same authenticated assignment may replay an acknowledged receipt without decrypting the retired diary. */
    private fun retiredReplay(c:Connection,id:String,row:Retired,body:JsonObject,action:String,credential:AssistantInstallationLeaseProof.Credential?):JsonObject?{
        val t=target(c)?:return null
        if(row.session!=t.session||row.device!=t.device||row.epoch!=t.epoch)return null
        if(stage.lease!=null&&auth.accounts.byId(c,access.coachId)?.let{stage.lease.owned(c,it,row.session,credential,"diary:"+id)}==null)return dState("CONFLICT")
        val response=buildJsonObject{put("state","ACKNOWLEDGED");put("rows",row.receipt)}
        return when(action){
            "commit"->if((body["rows"] as? JsonArray)?.let{stamps(it)}!=null&&(body["rows"] as JsonArray).let{stamps(it)}==(row.submitted?.let{stamps(it)}?:stamps(row.receipt,true)))response else dState("CONFLICT")
            "ack"->if(body["rows"]==row.receipt)response else dState("CONFLICT")
            "reserve","refuse"->dState("ACKNOWLEDGED")
            else->null
        }
    }
    fun handle(c:Connection,token:String?,body:JsonObject,action:String,credential:AssistantInstallationLeaseProof.Credential?=null):JsonObject?{
        val rev=revision(c,true)
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        if(!mobile(c,token,body.dText("device_id"),body.dText("epoch"),body.dText("capability"),credential))return null
        if(action=="poll"){
            val t=target(c)?:return null
            val id=c.queryOne("SELECT command_id FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND epoch=? AND state IN ('QUEUED','RESERVED','COMMITTED') ORDER BY issued_at,command_id LIMIT 1",access.coachId,t.epoch){it.getString(1)}
            val row=id?.let{stored(c,it)}?:return buildJsonObject{put("command",JsonNull);if(stage.canonicalClockProof)put("server_now",now())}
            if(!bound(c,row))return null
            if(row.state!="COMMITTED")invalid(c,row,rev)?.let{mark(c,row,it);return buildJsonObject{put("command",JsonNull);if(stage.canonicalClockProof)put("server_now",now())}}
            return buildJsonObject{put("command",payload(row));if(stage.canonicalClockProof)put("server_now",now())}
        }
        val id=body.dText("command_id")?:return null
        retired(c,id)?.let{return retiredReplay(c,id,it,body,action,credential)}
        val row=stored(c,id)?:return null
        if(!bound(c,row))return null
        return when(action){
            "reserve"->reserve(c,row,rev,credential)
            "basis"->basis(c,row,rev,credential)
            "refuse"->{if(row.state in listOf("QUEUED","RESERVED")){mark(c,row,"CONFLICT");dState("CONFLICT")}else dState(row.state)}
            "commit"->commit(c,row,rev,body["rows"] as? JsonArray?:return null,credential)
            "ack"->ack(c,row,body["rows"] as? JsonArray?:return null,credential)
            else->null
        }
    }
}


private fun ApplicationCall.diaryHeaders(){
    response.header(HttpHeaders.CacheControl,"private, no-store")
    response.header("Content-Security-Policy","default-src 'none'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")
    response.header("Referrer-Policy","same-origin");response.header("X-Content-Type-Options","nosniff")
    response.header("X-Frame-Options","DENY");response.header("X-Robots-Tag","noindex, nofollow")
}
private fun HTML.diaryShell(titleText:String,content:BODY.()->Unit){
    lang="ru";head{title{+titleText};meta(charset="utf-8")}
    body{h1{+titleText};p{+"Дневник проведённой тренировки. Держите приложение открытым на выбранном устройстве; сохранение подтверждается только после телефона и сервера."};content()}
}
private fun diaryStatus(state:String)=when(state){
    "QUEUED"->"Ожидает телефон";"RESERVED"->"Телефон проверяет и сохраняет";"COMMITTED"->"Сервер сохранил, ожидает подтверждение телефона"
    "ACKNOWLEDGED"->"Дневник сохранён и подтверждён телефоном";"REVOKED"->"Доступ отозван";"EXPIRED"->"Срок истёк";else->"Конфликт, сохранение не подтверждено"
}

internal fun Route.assistantDiaryWireProof(database:Database,auth:Auth,access:AssistantAccess,now:()->Long,stage:AssistantDiaryWireStage){
    val store=DiaryWireStore(access,auth,stage,now);val limits=RateLimit(30,now)

    fun key(c:ApplicationCall)=c.request.cookies[AssistantGrants.COOKIE]
    fun origin(c:ApplicationCall)=c.request.headers["Origin"]==access.origin
    suspend fun ApplicationCall.denied(){diaryHeaders();respond(HttpStatusCode.Forbidden)}
    get(DIARY_ROOT){
        call.diaryHeaders();if(!limits.allow("diary-page"))return@get call.respond(HttpStatusCode.TooManyRequests)
        val csrf=database.assistantRead{store.browserCsrf(it,key(call))}?:return@get call.denied()
        call.respondHtml{diaryShell("Дневник проведённой тренировки"){
            form(action="$DIARY_ROOT/select",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=csrf}
                label{htmlFor="client_name";+"Имя и фамилия клиента точно"}
                input(InputType.text,name="client_name"){id="client_name";required=true;maxLength="120"}
                label{htmlFor="day";+"Дата проведённой тренировки"}
                input(InputType.date,name="day"){id="day";required=true}
                button(type=ButtonType.submit){+"Найти занятие"}
            }
        }}
    }
    post("$DIARY_ROOT/select"){
        call.diaryHeaders();if(!origin(call))return@post call.denied()
        if(!limits.allow("diary-select"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters()
        if(f.names()!=setOf("csrf","client_name","day")||f.names().any{f.getAll(it)?.size!=1})return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val date=runCatching{LocalDate.parse(f["day"].orEmpty())}.getOrNull()?:return@post call.respond(HttpStatusCode.BadRequest)
        val selection=database.assistantRead{c->store.select(c,key,f["csrf"],f["client_name"].orEmpty(),date)}
            ?:return@post call.respondHtml(HttpStatusCode.Conflict){diaryShell("Уточните занятие"){p{+"Не удалось однозначно выбрать доступное занятие."}}}
        if(selection.choices.isEmpty())return@post call.respondHtml{diaryShell("Занятие не найдено"){p{+"Проверьте имя и дату. Доступны только свои проведённые личные занятия без факта."}}}
        store.rememberSelection(selection)
        call.respondHtml{diaryShell("Выберите занятие"){
            form(action="$DIARY_ROOT/preview",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=f["csrf"].orEmpty()}
                input(InputType.hidden,name="selection"){value=selection.token}
                val sameClient=selection.choices.map{it.client}.distinct().size==1
                label{htmlFor="chosen";+(if(sameClient)"Выберите время занятия" else "Выберите клиента и время")}
                select{id="chosen";name="chosen";required=true
                    option{value="";disabled=true;selected=true;+"Выберите занятие"}
                    for(choice in selection.choices)option{value=choice.training+":"+choice.client;
                        +(if(sameClient)choice.start.substringAfter('T') else "${choice.name} · ${choice.start.substringAfter('T')}")}
                }
                label{htmlFor="fact";+"Ход тренировки"}
                textArea{ id="fact";name="fact";required=true;attributes["maxlength"]="4096"}
                label{htmlFor="behavior";+"Поведение на тренировке"}
                textArea{id="behavior";name="behavior";attributes["maxlength"]="4096"}
                label{htmlFor="next_plan";+"План на следующее занятие"}
                textArea{id="next_plan";name="next_plan";attributes["maxlength"]="4096"}
                button(type=ButtonType.submit){+"Показать дневник"}
            }
        }}
    }
    post("$DIARY_ROOT/preview"){
        call.diaryHeaders();if(!origin(call))return@post call.denied()
        if(!limits.allow("diary-preview"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters();if(f.names()!=setOf("csrf","selection","chosen","fact","behavior","next_plan")||f.names().any{f.getAll(it)?.size!=1})
            return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val pair=database.assistantRead{c->store.previewBrowser(c,key,f["csrf"],f["selection"].orEmpty(),f["chosen"].orEmpty(),f["fact"].orEmpty(),f["behavior"].orEmpty(),f["next_plan"].orEmpty())}
            ?:return@post call.respondHtml(HttpStatusCode.Conflict){diaryShell("Дневник не подготовлен"){p{+"Занятие, план или доступ изменились. Существующий текст не перезаписываем."}}}
        store.rememberPreview(pair.first)
        val p=pair.first;val r=p.request
        call.respondHtml{diaryShell("Подтвердите дневник"){
            p{+"${p.name} · ${r.start}"}
            h2{+"Ход тренировки"};p{+r.fact}
            h2{+"Поведение на тренировке"};p{+(r.behavior?:"Не изменяется")}
            h2{+when(val target=r.target){is DiaryNextTarget.Training->"План на следующее занятие · ${target.start}";is DiaryNextTarget.Client->"План до назначения следующего занятия";null->"План на следующее занятие"}};p{+(r.nextPlan?:"Не изменяется")}
            p{+"Все три поля сохраняются вместе, если телефон подтвердит именно это занятие и следующие ревизии."}
            form(action="$DIARY_ROOT/confirm",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=f["csrf"].orEmpty()}
                input(InputType.hidden,name="command"){value=r.commandId}
                input(InputType.hidden,name="preview"){value=pair.second}
                button(type=ButtonType.submit){+"Подтвердить запись дневника"}
            }
        }}
    }
    post("$DIARY_ROOT/confirm"){
        call.diaryHeaders();if(!origin(call))return@post call.denied()
        if(!limits.allow("diary-confirm"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters();if(f.names()!=setOf("csrf","command","preview")||f.names().any{f.getAll(it)?.size!=1})return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val id=f["command"]?.takeIf{Regex("[A-Za-z0-9_-]{1,64}").matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val secret=f["preview"]?.takeIf{AssistantAccess.KEY.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val state=database.tx{c->store.confirmBrowser(c,key,f["csrf"],id,secret)}?:return@post call.respond(HttpStatusCode.Conflict)
        call.respondHtml{diaryShell("Состояние дневника"){
            p{+diaryStatus(state)}
            if(state!="ACKNOWLEDGED")form(action="$DIARY_ROOT/confirm",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=f["csrf"].orEmpty()}
                input(InputType.hidden,name="command"){value=id}
                input(InputType.hidden,name="preview"){value=secret}
                button(type=ButtonType.submit){+"Проверить состояние"}
            }
            a(href=DIARY_ROOT){+"Назад"}
        }}
    }

    for(action in listOf("poll","reserve","refuse","commit","ack")+(if(stage.runtimePriming)listOf("basis")else emptyList()))post("$DIARY_MOBILE/$action"){
        if(!limits.allow("diary-"+action))return@post call.respond(HttpStatusCode.TooManyRequests)
        val body=call.receiveObject()
        val keys=setOf("device_id","epoch","capability")+(if(action=="poll")emptySet() else setOf("command_id"))+
            (if(action in listOf("commit","ack"))setOf("rows")else emptySet())
        if(body.keys!=keys)return@post call.respond(HttpStatusCode.BadRequest)
        val result=database.tx{c->store.handle(c,call.bearer(),body,action,call.installationProofCredential())}?:return@post call.respond(HttpStatusCode.Forbidden)
        call.respondJson(result)
    }
}
