package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.*
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.datetime.LocalDateTime
import kotlinx.html.*
import kotlinx.serialization.json.*
import java.security.SecureRandom
import java.sql.Connection
import java.util.Base64
import java.util.UUID

/** Explicit synthetic route injection only. Main production never enables a write stage. */
class AssistantTypedMoveStage internal constructor(internal val sessionId:Long,internal val deviceId:String,internal val epoch:String,internal val canonicalClockProof:Boolean=false,internal val lease:AssistantInstallationLeaseProof?=null,internal val runtimePriming:Boolean=false,internal val cohort:OwnerProtectedCohortProof?=null,internal val registry:OwnerProtectedCasProof?=null){init{require(cohort==null||(runtimePriming&&lease!=null&&registry!=null))}}

private const val WRITE_ROOT="/assistant/move-write-proof"
private const val WRITE_MOBILE="/api/v1/assistant/move-write-proof"
private const val WRITE_CAP="assistant_typed_move_proof_v1"
private val writeId=Regex("[A-Za-z0-9_-]{1,64}")

private data class WriteCandidate(val id:String,val localCoach:String,val seq:Long,val revision:AssistantMoveRevision)
private class WritePreview(val request:AssistantMoveRequest,val seq:Long,val deps:String,val revision:Long,val browser:ByteArray,val secret:ByteArray,val selection:String)
private data class WriteIntent(
    val r:AssistantMoveRequest,val sourceSeq:Long,val deps:String,val grantRev:Long,val browser:ByteArray,val secret:ByteArray,
    val epoch:String,val session:Long,val device:String,val state:String,val seq:Long?,val version:Long?,val updated:Long?,val submittedUpdated:Long?,
)
private class MoveWriteStore(
    val access:AssistantAccess,val auth:Auth,val stage:AssistantTypedMoveStage,val now:()->Long,
){
    private val grants=AssistantGrants(access,now)
    private val random=SecureRandom()
    private val previews=LinkedHashMap<String,WritePreview>()
    fun secret()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
    fun browserHash(key:String)=AssistantAccess.digest("move-write-browser:"+key)
    fun previewHash(secret:String)=AssistantAccess.digest("move-write-preview:"+secret)
    fun same(a:ByteArray,b:ByteArray)=java.security.MessageDigest.isEqual(a,b)
    fun revision(c:Connection,lock:Boolean=false):Long?{
        if(grants.eligible(c,auth.accounts)==null)return null
        return c.queryOne("SELECT revision FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read AND schedule_move_write"+
            if(lock)" FOR UPDATE" else "",access.coachId){it.getLong(1)}
    }
    fun browser(c:Connection,key:String?,csrf:String?,lock:Boolean=false):Long?{
        val rev=revision(c,lock)?:return null
        val expected=grants.csrf(c,auth.accounts,key)?:return null
        return rev.takeIf{sameText(expected,csrf)}
    }
    fun csrf(c:Connection,key:String?):String?=if(revision(c)==null)null else grants.csrf(c,auth.accounts,key)
    private data class Target(val session:Long,val device:String,val epoch:String,val installation:String?)
    private fun target(c:Connection):Target?=if(stage.cohort==null)Target(stage.sessionId,stage.deviceId,stage.epoch,null)
        else stage.cohort.selection(c)?.let{Target(it.session,it.device,it.epoch,it.installation)}
    fun selectionKey(c:Connection):String?=target(c)?.let{listOf(it.epoch,it.session,it.device,it.installation.orEmpty()).joinToString("|")}
    fun fence(c:Connection):Boolean{
        val t=target(c)?:return false
        return c.queryOne("SELECT epoch FROM owner_sync_fence WHERE coach_id=?",access.coachId){it.getString(1)}==t.epoch
    }
    fun mobile(c:Connection,token:String?,device:String?,epoch:String?,cap:String?,credential:AssistantInstallationLeaseProof.Credential?):Boolean{
        val t=target(c)?:return false
        if(token==null||device!=t.device||epoch!=t.epoch||cap!=WRITE_CAP||!fence(c))return false
        if(grants.eligible(c,auth.accounts)==null)return false
        return c.queryOne("SELECT coach_id FROM coach_session WHERE id=? AND token_hash=? AND expires_at>now()",
            t.session,Accounts.tokenHash(token)){it.getString(1)}==access.coachId &&
            (if(stage.cohort!=null)credential?.installation==t.installation&&auth.accounts.byId(c,access.coachId)?.let{stage.lease?.boundDevice(c,it,t.session,credential,t.device)}==true
             else if(stage.runtimePriming) auth.accounts.byId(c,access.coachId)?.let{stage.lease?.runtimeLive(c,it,t.session,credential,t.device)}==true
             else stage.lease==null||auth.accounts.byId(c,access.coachId)?.let{stage.lease.live(c,it,t.session,credential)}==true)
    }
    fun deps(c:Connection):String{
        val pair=c.queryOne("SELECT COALESCE(max(seq),0),count(*) FROM sync_row WHERE owner IN (?,?)",access.coachId,Sync.CLUB){
            it.getLong(1) to it.getLong(2)
        }?:error("dependency stamp")
        val purge=c.queryOne("SELECT value FROM server_info WHERE key='sync_purged_seq'"){it.getString(1)}?:"0"
        return "${pair.first}:${pair.second}:$purge"
    }
    private val cols="""seq,id,version,updated_at,data->>'id',data->>'coachId',data->>'version',data->>'updatedAt',
        data->>'start',data->>'durationMin',data->>'typeId',data->>'locationId',data->>'status',
        data->>'seriesId',data->>'groupId',data->>'owner',data->>'conductedBy'"""
    private fun candidate(rs:java.sql.ResultSet):WriteCandidate?{
        val seq=rs.getLong(1);val id=rs.getString(2);val v=rs.getLong(3);val updated=rs.getLong(4)
        val local=rs.getString(6)?:return null
        val start=runCatching{LocalDateTime.parse(rs.getString(9))}.getOrNull()?:return null
        val dur=rs.getString(10)?.toIntOrNull()?:return null
        val type=rs.getString(11)?:return null;val place=rs.getString(12)?:return null
        if(seq<=0||!listOf(id,local,type,place).all{writeId.matches(it)}||rs.getString(5)!=id||
            v !in 1..Int.MAX_VALUE.toLong()||rs.getString(7)?.toLongOrNull()!=v||updated<=0||
            rs.getString(8)?.toLongOrNull()!=updated||dur !in 5..600||start<=ClubTime.now(now())||
            rs.getString(13)!="PLANNED"||rs.getString(14)!=null||rs.getString(15)!=null||
            rs.getString(16)!="SELF"||rs.getString(17)!="SELF")return null
        return WriteCandidate(id,local,seq,AssistantMoveRevision(v.toInt(),updated,start,dur,type,place))
    }
    fun candidates(c:Connection)=c.query("SELECT $cols FROM sync_row WHERE owner=? AND entity='training' AND deleted_at IS NULL AND substring(data->>'start',1,10)>=? ORDER BY data->>'start',id LIMIT 100",
        access.coachId,ClubTime.today(now()).toString(),row=::candidate).filterNotNull()
    fun source(c:Connection,id:String)=c.queryOne("SELECT $cols FROM sync_row WHERE owner=? AND entity='training' AND id=? AND deleted_at IS NULL",access.coachId,id,row=::candidate)
    fun exact(c:Connection,r:AssistantMoveRequest,seq:Long)=source(c,r.trainingId)?.let{it.seq==seq&&it.localCoach==r.localCoachId&&it.revision==r.expected}==true
    @Synchronized fun remember(p:WritePreview){
        previews.entries.removeIf{it.value.request.expiresAt<=now()}
        while(previews.size>=16)previews.remove(previews.keys.first())
        previews[p.request.commandId]=p
    }
    @Synchronized fun preview(id:String)=previews[id]?.takeIf{it.request.expiresAt>now()}
    fun stored(c:Connection,id:String,lock:Boolean=false):WriteIntent?=c.queryOne("""SELECT command_id,local_coach_id,training_id,source_version,source_updated_at,old_start,
        duration_min,type_id,location_id,new_start,issued_at,expires_at,source_seq,deps_stamp,grant_revision,session_hash,preview_hash,
        epoch,mobile_session_id,device_id,state,canonical_seq,canonical_version,canonical_updated_at,submitted_updated_at
        FROM assistant_move_write_intent WHERE coach_id=? AND command_id=?"""+if(lock)" FOR UPDATE"else "",access.coachId,id){rs->
        val r=AssistantMoveRequest(rs.getString(1),rs.getString(2),rs.getString(3),
            AssistantMoveRevision(rs.getInt(4),rs.getLong(5),LocalDateTime.parse(rs.getString(6)),rs.getInt(7),rs.getString(8),rs.getString(9)),
            LocalDateTime.parse(rs.getString(10)),rs.getLong(11),rs.getLong(12))
        fun n(i:Int)=(rs.getObject(i) as? Number)?.toLong()
        WriteIntent(r,rs.getLong(13),rs.getString(14),rs.getLong(15),rs.getBytes(16),rs.getBytes(17),rs.getString(18),rs.getLong(19),rs.getString(20),rs.getString(21),n(22),n(23),n(24),n(25))
    }
    fun insert(c:Connection,p:WritePreview){
        val r=p.request
        val t=target(c)?:error("executor unavailable")
        c.update("""INSERT INTO assistant_move_write_intent(command_id,coach_id,epoch,grant_revision,session_hash,preview_hash,mobile_session_id,device_id,
            local_coach_id,training_id,source_seq,source_version,source_updated_at,old_start,new_start,duration_min,type_id,location_id,deps_stamp,issued_at,expires_at,state)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'QUEUED')""",r.commandId,access.coachId,t.epoch,p.revision,p.browser,p.secret,t.session,
            t.device,r.localCoachId,r.trainingId,p.seq,r.expected.version,r.expected.updatedAt,r.expected.start.toString(),r.newStart.toString(),r.expected.durationMin,
            r.expected.typeId,r.expected.locationId,p.deps,r.issuedAt,r.expiresAt)
    }
    fun next(c:Connection):String?{val t=target(c)?:return null;return c.queryOne("""SELECT command_id FROM assistant_move_write_intent WHERE coach_id=? AND epoch=? AND state IN ('QUEUED','RESERVED','COMMITTED')
        ORDER BY CASE state WHEN 'COMMITTED' THEN 0 WHEN 'RESERVED' THEN 1 ELSE 2 END,issued_at,command_id LIMIT 1""",access.coachId,t.epoch){it.getString(1)}}
    fun mark(c:Connection,row:WriteIntent,state:String)=c.update("UPDATE assistant_move_write_intent SET state=? WHERE coach_id=? AND command_id=? AND state IN ('QUEUED','RESERVED')",state,access.coachId,row.r.commandId)
    fun bound(c:Connection,row:WriteIntent)=target(c)?.let{row.epoch==it.epoch&&row.session==it.session&&row.device==it.device}==true
    fun invalid(c:Connection,row:WriteIntent,rev:Long?):String?=when{
        !bound(c,row)||row.grantRev!=rev||!fence(c)->"REVOKED"
        row.r.expiresAt<=now()->"EXPIRED"
        !exact(c,row.r,row.sourceSeq)||deps(c)!=row.deps->"CONFLICT"
        else->null
    }
    private fun reserved(c:Connection,row:WriteIntent)=c.queryOne("SELECT command_id FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity='training' AND row_id=?",
        access.coachId,row.epoch,row.r.trainingId){it.getString(1)}==row.r.commandId
    private fun ownedLease(c:Connection,row:WriteIntent,credential:AssistantInstallationLeaseProof.Credential?)=auth.accounts.byId(c,access.coachId)?.let{stage.lease?.owned(c,it,row.session,credential,"move:"+row.r.commandId)}
    fun reserve(c:Connection,row:WriteIntent,rev:Long?,credential:AssistantInstallationLeaseProof.Credential?):String{
        if(row.state=="RESERVED")return invalid(c,row,rev)?.also{mark(c,row,it)}?:if(reserved(c,row)&&(stage.lease==null||ownedLease(c,row,credential)!=null))"RESERVED" else "CONFLICT"
        if(row.state!="QUEUED")return row.state
        invalid(c,row,rev)?.let{mark(c,row,it);return it}
        if(c.queryOne("SELECT 1 FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity='training' AND row_id=?",
            access.coachId,row.epoch,row.r.trainingId){true}==true){
            mark(c,row,"CONFLICT");return "CONFLICT"
        }
        if(stage.cohort!=null&&(stage.registry?.canMark(c,"training",row.r.trainingId,row.sourceSeq,row.epoch)!=true||stage.lease==null)){mark(c,row,"CONFLICT");return "CONFLICT"}
        if(stage.lease!=null){
            val coach=auth.accounts.byId(c,access.coachId)?:return "REVOKED"
            if(credential==null||stage.lease.claim(c,coach,row.session,credential,"protected_v1","move:"+row.r.commandId)==null)return "QUEUED"
        }
        if(stage.cohort!=null&&stage.registry?.mark(c,"training",row.r.trainingId,row.sourceSeq,row.epoch)!=true)error("protected registry preflight changed")
        c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES(?,?,'training',?,?)",
            access.coachId,row.epoch,row.r.trainingId,row.r.commandId)
        mark(c,row,"RESERVED");return "RESERVED"
    }
    fun basis(c:Connection,row:WriteIntent,rev:Long?,credential:AssistantInstallationLeaseProof.Credential?):JsonObject?{
        if(!stage.runtimePriming||row.state!="RESERVED"||invalid(c,row,rev)!=null||!reserved(c,row)||ownedLease(c,row,credential)==null)return null
        val data=c.queryOne("SELECT data::text FROM sync_row WHERE owner=? AND entity='training' AND id=? AND seq=? AND deleted_at IS NULL",
            access.coachId,row.r.trainingId,row.sourceSeq){Json.parseToJsonElement(it.getString(1)).jsonObject}?:return null
        return buildJsonObject{put("seq",row.sourceSeq);put("data",data)}
    }
    fun receipt(row:WriteIntent)=buildJsonObject{
        put("state",row.state);row.seq?.let{put("seq",it)};row.version?.let{put("version",it)};row.updated?.let{put("updated_at",it)}
    }
    fun commit(c:Connection,row:WriteIntent,rev:Long?,version:Long,updated:Long,credential:AssistantInstallationLeaseProof.Credential?):JsonObject{
        if(stage.lease!=null&&ownedLease(c,row,credential)==null)return writeState("CONFLICT")
        if(!bound(c,row))return writeState("REVOKED")
        if(row.state in listOf("COMMITTED","ACKNOWLEDGED"))
            return if(row.version==version&&(row.submittedUpdated?:row.updated)==updated)receipt(row) else writeState("CONFLICT")
        if(row.state!="RESERVED")return writeState(row.state)
        invalid(c,row,rev)?.let{mark(c,row,it);return writeState(it)}
        if(!reserved(c,row)||version!=row.r.expected.version.toLong()+1||updated<=0||(!stage.canonicalClockProof&&(updated<=row.r.expected.updatedAt||updated>now()))){
            mark(c,row,"CONFLICT");return writeState("CONFLICT")
        }
        val data=c.queryOne("SELECT data::text FROM sync_row WHERE owner=? AND entity='training' AND id=? AND seq=? AND deleted_at IS NULL",
            access.coachId,row.r.trainingId,row.sourceSeq){Json.parseToJsonElement(it.getString(1)).jsonObject}?:return writeState("CONFLICT")
        val canonicalUpdated=if(stage.canonicalClockProof){if(row.r.expected.updatedAt==Long.MAX_VALUE)return writeState("CONFLICT");maxOf(now(),row.r.expected.updatedAt+1)}else updated
        val changed=JsonObject(data+mapOf("start" to JsonPrimitive(row.r.newStart.toString()),"version" to JsonPrimitive(version),"updatedAt" to JsonPrimitive(canonicalUpdated)))
        val seq=c.queryOne("""UPDATE sync_row SET version=?,updated_at=?,device_id=?,data=?::jsonb,seq=nextval('sync_seq')
            WHERE owner=? AND entity='training' AND id=? AND seq=? AND deleted_at IS NULL RETURNING seq""",
            version,canonicalUpdated,row.device,changed.toString(),access.coachId,row.r.trainingId,row.sourceSeq){it.getLong(1)}?:return writeState("CONFLICT")
        c.update("""UPDATE assistant_move_write_intent SET state='COMMITTED',canonical_seq=?,canonical_version=?,canonical_updated_at=?,submitted_updated_at=?
            WHERE coach_id=? AND command_id=? AND state='RESERVED'""",seq,version,canonicalUpdated,updated,access.coachId,row.r.commandId)
        return receipt(row.copy(state="COMMITTED",seq=seq,version=version,updated=canonicalUpdated,submittedUpdated=updated))
    }
    fun ack(c:Connection,row:WriteIntent,seq:Long,credential:AssistantInstallationLeaseProof.Credential?):JsonObject{
        val execution=if(stage.lease!=null)ownedLease(c,row,credential)?:return writeState("CONFLICT")else null
        if(!bound(c,row)||row.seq!=seq)return writeState("CONFLICT")
        if(row.state=="ACKNOWLEDGED")return receipt(row)
        if(row.state!="COMMITTED"||!reserved(c,row))return writeState("CONFLICT")
        val current=c.queryOne("SELECT seq FROM sync_row WHERE owner=? AND entity='training' AND id=? AND deleted_at IS NULL",access.coachId,row.r.trainingId){it.getLong(1)}
        if(current!=seq)return writeState("CONFLICT")
        if(stage.lease!=null){
            val coach=auth.accounts.byId(c,access.coachId)?:return writeState("REVOKED")
            if(credential==null||execution==null||!stage.lease.acknowledge(c,coach,row.session,credential,"protected_v1",execution,true))return writeState("CONFLICT")
        }
        c.update("UPDATE assistant_move_write_intent SET state='ACKNOWLEDGED' WHERE coach_id=? AND command_id=? AND state='COMMITTED'",access.coachId,row.r.commandId)
        c.update("DELETE FROM owner_sync_reserved_row WHERE coach_id=? AND epoch=? AND entity='training' AND row_id=? AND command_id=?",
            access.coachId,row.epoch,row.r.trainingId,row.r.commandId)
        return receipt(row.copy(state="ACKNOWLEDGED"))
    }
}
private fun writeState(state:String)=buildJsonObject{put("state",state)}
private fun JsonObject.wText(key:String)=(this[key] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
private fun JsonObject.wLong(key:String)=(this[key] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
private fun WriteIntent.payload()=buildJsonObject{
    put("command_id",r.commandId);put("local_coach_id",r.localCoachId);put("training_id",r.trainingId)
    put("version",r.expected.version);put("updated_at",r.expected.updatedAt);put("old_start",r.expected.start.toString())
    put("new_start",r.newStart.toString());put("duration_min",r.expected.durationMin);put("type_id",r.expected.typeId);put("location_id",r.expected.locationId)
    put("issued_at",r.issuedAt);put("expires_at",r.expiresAt);put("source_seq",sourceSeq);put("epoch",epoch);put("state",state)
}
private fun ApplicationCall.writeHeaders(){
    response.header(HttpHeaders.CacheControl,"private, no-store")
    response.header("Content-Security-Policy","default-src 'none'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")
    response.header("Referrer-Policy","same-origin");response.header("X-Content-Type-Options","nosniff");response.header("X-Frame-Options","DENY")
}
private fun HTML.writeShell(titleText:String,content:BODY.()->Unit){
    lang="ru";head{title{+titleText};meta(charset="utf-8")}
    body{h1{+titleText};p{+"Перенос одной тренировки. Держите приложение открытым на выбранном устройстве; сохранение подтверждается только после телефона и сервера."};content()}
}
private fun displayState(state:String)=when(state){
    "QUEUED"->"Ожидает телефон";"RESERVED"->"Телефон проверяет и сохраняет";"COMMITTED"->"Сервер сохранил, ожидает подтверждение телефона"
    "ACKNOWLEDGED"->"Сохранено и подтверждено телефоном";"REVOKED"->"Доступ отозван";"EXPIRED"->"Срок истёк";else->"Конфликт, переноса не подтверждено"
}
internal fun Route.assistantTypedMoveProof(database:Database,auth:Auth,access:AssistantAccess,now:()->Long,stage:AssistantTypedMoveStage){
    val store=MoveWriteStore(access,auth,stage,now);val limits=RateLimit(30,now)
    fun key(c:ApplicationCall)=c.request.cookies[AssistantGrants.COOKIE]
    fun origin(c:ApplicationCall)=c.request.headers["Origin"]==access.origin
    suspend fun ApplicationCall.denied(){writeHeaders();respond(HttpStatusCode.Forbidden)}
    get(WRITE_ROOT){
        call.writeHeaders()
        if(!limits.allow("write-page"))return@get call.respond(HttpStatusCode.TooManyRequests)
        val data=database.assistantRead{c->if(!store.fence(c))null else store.csrf(c,key(call))?.let{it to store.candidates(c)}}?:return@get call.denied()
        call.respondHtml{writeShell("Перенос тренировки"){
            form(action="$WRITE_ROOT/preview",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=data.first}
                select{name="training";required=true;for(row in data.second)option{value=row.id;+"${row.revision.start} · ${row.revision.durationMin} мин"}}
                input(InputType.text,name="new_start"){required=true;maxLength="16";placeholder="2026-12-26T17:00"}
                button(type=ButtonType.submit){+"Показать перенос"}
            }
        }}
    }
    post("$WRITE_ROOT/preview"){
        call.writeHeaders();if(!origin(call))return@post call.denied()
        if(!limits.allow("write-preview"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters();if(f.names()!=setOf("csrf","training","new_start")||f.names().any{f.getAll(it)?.size!=1})return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val id=f["training"]?.takeIf{writeId.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val target=runCatching{LocalDateTime.parse(f["new_start"].orEmpty())}.getOrNull()?:return@post call.respond(HttpStatusCode.BadRequest)
        val pair=database.assistantRead{c->
            val rev=store.browser(c,key,f["csrf"])?:return@assistantRead null
            if(!store.fence(c))return@assistantRead null
            val row=store.source(c,id)?:return@assistantRead null
            val issued=now();val r=AssistantMoveRequest(UUID.randomUUID().toString(),row.localCoach,id,row.revision,target,issued,issued+AssistantMoveRules.MAX_TTL_MS)
            if(AssistantMoveRules.problem(r,issued,ClubTime.now(issued))!=null)return@assistantRead null
            val secret=store.secret();WritePreview(r,row.seq,store.deps(c),rev,store.browserHash(key),store.previewHash(secret),store.selectionKey(c)?:return@assistantRead null) to secret
        }?:return@post call.respond(HttpStatusCode.Conflict)
        store.remember(pair.first);val req=pair.first.request
        call.respondHtml{writeShell("Подтвердите перенос"){
            p{+"Было: ${req.expected.start}. Стало: ${req.newStart}. Длительность: ${req.expected.durationMin} мин."}
            p{+"При подтверждении телефон выполнит реальный перенос, если данные и доступ не изменились."}
            form(action="$WRITE_ROOT/confirm",method=FormMethod.post){
                input(InputType.hidden,name="csrf"){value=f["csrf"].orEmpty()}
                input(InputType.hidden,name="command"){value=req.commandId}
                input(InputType.hidden,name="preview"){value=pair.second}
                button(type=ButtonType.submit){+"Подтвердить перенос"}
            }
        }}
    }
    post("$WRITE_ROOT/confirm"){
        call.writeHeaders();if(!origin(call))return@post call.denied()
        if(!limits.allow("write-confirm"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters();if(f.names()!=setOf("csrf","command","preview")||f.names().any{f.getAll(it)?.size!=1})return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val id=f["command"]?.takeIf{writeId.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val secret=f["preview"]?.takeIf{AssistantAccess.KEY.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val state=database.tx{c->
            val rev=store.browser(c,key,f["csrf"],true)?:return@tx null
            c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
            val bh=store.browserHash(key);val ph=store.previewHash(secret)
            val prev=store.stored(c,id,true)
            if(prev!=null)return@tx prev.state.takeIf{prev.grantRev==rev&&store.same(prev.browser,bh)&&store.same(prev.secret,ph)}
            val p=store.preview(id)?:return@tx null
            if(!store.fence(c)||p.selection!=store.selectionKey(c)||p.revision!=rev||!store.same(p.browser,bh)||!store.same(p.secret,ph)||!store.exact(c,p.request,p.seq)||store.deps(c)!=p.deps)return@tx null
            store.insert(c,p);"QUEUED"
        }?:return@post call.respond(HttpStatusCode.Conflict)
        call.respondHtml{writeShell("Состояние переноса"){p{+displayState(state)};a(href=WRITE_ROOT){+"Назад"}}}
    }
    post("$WRITE_MOBILE/poll"){
        if(!limits.allow("write-poll"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveObject();if(f.keys!=setOf("device_id","epoch","capability"))return@post call.respond(HttpStatusCode.BadRequest)
        val result=database.tx{c->
            val rev=store.revision(c,true)
            c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
            if(!store.mobile(c,call.bearer(),f.wText("device_id"),f.wText("epoch"),f.wText("capability"),call.installationProofCredential()))return@tx null
            val row=store.next(c)?.let{store.stored(c,it,true)}?:return@tx buildJsonObject{put("command",JsonNull);if(stage.canonicalClockProof)put("server_now",now())}
            if(!store.bound(c,row))return@tx null
            if(row.state!="COMMITTED")store.invalid(c,row,rev)?.let{store.mark(c,row,it);return@tx buildJsonObject{put("command",JsonNull);if(stage.canonicalClockProof)put("server_now",now())}}
            buildJsonObject{put("command",row.payload());if(stage.canonicalClockProof)put("server_now",now())}
        }?:return@post call.denied()
        call.respondJson(result)
    }
    for(action in listOf("reserve","refuse","commit","ack")+(if(stage.runtimePriming)listOf("basis")else emptyList()))post("$WRITE_MOBILE/$action"){
        if(!limits.allow("write-"+action))return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveObject()
        val keys=setOf("device_id","epoch","capability","command_id")+when(action){"commit"->setOf("version","updated_at");"ack"->setOf("seq");"refuse"->setOf("reason");else->emptySet()}
        if(f.keys!=keys)return@post call.respond(HttpStatusCode.BadRequest)
        val id=f.wText("command_id")?.takeIf{writeId.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val result=database.tx{c->
            val rev=store.revision(c,true)
            c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
            if(!store.mobile(c,call.bearer(),f.wText("device_id"),f.wText("epoch"),f.wText("capability"),call.installationProofCredential()))return@tx null
            val row=store.stored(c,id,true)?:return@tx null
            if(!store.bound(c,row))return@tx null
            when(action){
                "reserve"->writeState(store.reserve(c,row,rev,call.installationProofCredential()))
                "basis"->store.basis(c,row,rev,call.installationProofCredential())
                "refuse"->{
                    if(f.wText("reason")!="LOCAL_PENDING"&&!AssistantMoveRefusal.entries.any{it.name==f.wText("reason")})return@tx null
                    if(row.state in listOf("QUEUED","RESERVED")){store.mark(c,row,"CONFLICT");writeState("CONFLICT")}else writeState(row.state)
                }
                "commit"->store.commit(c,row,rev,f.wLong("version")?:return@tx null,f.wLong("updated_at")?:return@tx null,call.installationProofCredential())
                else->store.ack(c,row,f.wLong("seq")?:return@tx null,call.installationProofCredential())
            }
        }?:return@post call.denied()
        call.respondJson(result)
    }
}

/** Typed adapter only. The existing worker performs full local domain validation before reserving. */
internal class McpMoveCandidate(val stamp:String,val lesson:String,val enqueue:(String)->String)

internal class McpMoves(access:AssistantAccess,auth:Auth,stage:AssistantTypedMoveStage,private val now:()->Long) {
    private val store=MoveWriteStore(access,auth,stage,now)
    private val owner=access.coachId
    init { require(stage.canonicalClockProof && stage.cohort!=null && stage.registry!=null && stage.lease!=null) }

    fun plan(c:Connection,q:JsonObject,p:McpPrincipal):McpMoveCandidate? {
        if(store.revision(c)!=p.revision || !store.fence(c)) return null
        val row=store.source(c,q.text("training_id")) ?: return null
        val selection=store.selectionKey(c) ?: return null
        val target=runCatching{ LocalDateTime.parse(q.text("new_start")) }.getOrNull() ?: return null
        if(row.revision.start.toString()!=q.text("old_start") || row.seq.toString()!=q.text("source_seq")) return null
        val issued=now()
        val r=AssistantMoveRequest(UUID.randomUUID().toString(),row.localCoach,row.id,row.revision,target,
            issued,issued+AssistantMoveRules.MAX_TTL_MS)
        if(AssistantMoveRules.problem(r,issued,ClubTime.now(issued))!=null) return null
        // Match exactly one expected participant, including hidden/cancelled rows in the cardinality check.
        val athlete=c.query("""SELECT concat_ws(' ',u.data->>'lastName',u.data->>'firstName',nullif(u.data->>'middleName',''))
            FROM sync_row part LEFT JOIN sync_row u ON u.owner=part.owner AND u.entity='client'
              AND u.id=part.data->>'clientId' AND u.deleted_at IS NULL AND u.data->>'status'='ACTIVE'
              AND u.data->>'scope' IS DISTINCT FROM 'CLUB' AND part.data->>'status'='EXPECTED'
            WHERE part.owner=? AND part.entity='participation' AND part.deleted_at IS NULL AND part.data->>'trainingId'=?
              AND EXISTS(SELECT 1 FROM sync_row ty WHERE ty.owner IN (part.owner,'') AND ty.entity='training_type'
                AND ty.id=? AND ty.deleted_at IS NULL AND ty.data->>'kind'='PERSONAL') LIMIT 2""",
            owner,row.id,row.revision.typeId){it.getString(1)}.singleOrNull()?.takeIf{it.isNotBlank()} ?: return null
        val occupied=c.queryOne("""SELECT 1 FROM sync_row WHERE owner=? AND entity='training' AND id<>?
            AND deleted_at IS NULL AND data->>'status' IS DISTINCT FROM 'CANCELLED'
            AND substring(data->>'start',1,10)=? AND (data->>'start')::timestamp < ?::timestamp + ? * interval '1 minute'
            AND (data->>'start')::timestamp + (data->>'durationMin')::int * interval '1 minute' > ?::timestamp LIMIT 1""",
            owner,row.id,target.date.toString(),target.toString(),row.revision.durationMin,target.toString()){true}
        if(occupied==true || c.queryOne("""SELECT 1 FROM assistant_move_write_intent WHERE coach_id=? AND training_id=?
            AND state IN ('QUEUED','RESERVED','COMMITTED') LIMIT 1""",owner,row.id){true}==true) return null
        val deps=store.deps(c)
        return McpMoveCandidate("$deps|${row.seq}|$selection","$athlete · ${row.revision.durationMin} мин") { batch->
            store.insert(c,WritePreview(r,row.seq,deps,p.revision,mcpHash(p.id),mcpHash(batch),selection))
            r.commandId
        }
    }
}
