package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.AssistantMoveRefusal
import com.akenory.personalka.domain.assistant.AssistantMoveRequest
import com.akenory.personalka.domain.assistant.AssistantMoveRevision
import com.akenory.personalka.domain.assistant.AssistantMoveRules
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

/**
 * Explicit test-only dependency injection; main() cannot construct it from configuration.
 * The stage is validation only. There is deliberately no command commit, direct sync-row write,
 * real device enrollment or admin scope toggle until non-destructive multi-device sync is implemented.
 */
class AssistantMoveValidationStage internal constructor(internal val sessionId: Long, internal val deviceId: String)

private const val VALIDATION_CAP = "assistant_move_validation_v1"
private const val ROOT = "/assistant/move-validation"
private const val MOBILE = "/api/v1/assistant/move-validation"
private val safeId = Regex("[A-Za-z0-9_-]{1,64}")

private data class Candidate(val id: String, val localCoach: String, val seq: Long, val revision: AssistantMoveRevision)
private class Preview(val request: AssistantMoveRequest, val seq: Long, val revision: Long, val sessionHash: ByteArray, val secretHash: ByteArray)
private data class StoredIntent(
    val request: AssistantMoveRequest, val seq: Long, val grantRevision: Long, val sessionHash: ByteArray,
    val previewHash: ByteArray, val mobileSession: Long, val device: String, val state: String, val result: String?,
)

private class MoveValidationStore(
    val access: AssistantAccess, val auth: Auth, val stage: AssistantMoveValidationStage, val now: () -> Long,
) {
    val grants = AssistantGrants(access,now)
    private val random = SecureRandom()
    private val previews = LinkedHashMap<String,Preview>()
    fun newSecret() = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
    fun cookieHash(key: String) = AssistantAccess.digest("move-validation-browser:" + key)
    fun previewHash(secret: String) = AssistantAccess.digest("move-validation-preview:" + secret)
    fun equal(a: ByteArray,b: ByteArray) = java.security.MessageDigest.isEqual(a,b)

    fun revision(c: Connection, lock: Boolean = false): Long? {
        if (grants.eligible(c,auth.accounts) == null) return null
        return c.queryOne(
            "SELECT revision FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read AND schedule_move_validation" +
                if (lock) " FOR UPDATE" else "", access.coachId,
        ) { it.getLong(1) }
    }
    fun browser(c: Connection,key:String?,csrf:String?,lock:Boolean=false):Long? {
        val rev = revision(c,lock) ?: return null
        val expected = grants.csrf(c,auth.accounts,key) ?: return null
        return rev.takeIf { sameText(expected,csrf) }
    }
    fun browserCsrf(c:Connection,key:String?):String? =
        if (revision(c) == null) null else grants.csrf(c,auth.accounts,key)

    // Single exact owner, no names/contacts/diary fields selected or returned. Older/malformed rows fail closed.
    private val columns = """seq, id, version, updated_at, data->>'id', data->>'coachId', data->>'version', data->>'updatedAt',
        data->>'start', data->>'durationMin', data->>'typeId', data->>'locationId', data->>'status',
        data->>'seriesId', data->>'groupId', data->>'owner', data->>'conductedBy'"""
    private fun candidate(rs:java.sql.ResultSet): Candidate? {
        val seq=rs.getLong(1)
        val id=rs.getString(2)
        val version=rs.getLong(3)
        val updated=rs.getLong(4)
        val local=rs.getString(6) ?: return null
        val start=runCatching { LocalDateTime.parse(rs.getString(9)) }.getOrNull() ?: return null
        val duration=rs.getString(10)?.toIntOrNull() ?: return null
        val type=rs.getString(11) ?: return null
        val place=rs.getString(12) ?: return null
        if (!safeId.matches(id)||!safeId.matches(local)||!safeId.matches(type)||!safeId.matches(place)||
            rs.getString(5)!=id || version !in 1..Int.MAX_VALUE.toLong() || rs.getString(7)?.toLongOrNull()!=version ||
            updated <= 0 || rs.getString(8)?.toLongOrNull()!=updated || duration !in 5..600 ||
            rs.getString(13)!="PLANNED" || rs.getString(14)!=null || rs.getString(15)!=null ||
            rs.getString(16)!="SELF" || rs.getString(17)!="SELF" || start<=ClubTime.now(now())) return null
        return Candidate(id,local,seq,AssistantMoveRevision(version.toInt(),updated,start,duration,type,place))
    }
    fun candidates(c:Connection):List<Candidate> = c.query(
        "SELECT $columns FROM sync_row WHERE owner=? AND entity='training' AND deleted_at IS NULL AND substring(data->>'start',1,10) >= ? ORDER BY data->>'start',id LIMIT 100",
        access.coachId,ClubTime.today(now()).toString(),row=::candidate,
    ).filterNotNull()
    fun source(c:Connection,id:String):Candidate? =
        c.queryOne("SELECT $columns FROM sync_row WHERE owner=? AND entity='training' AND id=? AND deleted_at IS NULL",
            access.coachId,id,row=::candidate)

    @Synchronized fun remember(p:Preview) {
        previews.entries.removeIf { it.value.request.expiresAt<=now() }
        while (previews.size>=16) previews.remove(previews.keys.first())
        previews[p.request.commandId]=p
    }
    @Synchronized fun findPreview(id:String):Preview? = previews[id]?.takeIf { it.request.expiresAt>now() }

    fun stored(c:Connection,id:String,lock:Boolean=false):StoredIntent? =
        c.queryOne("""SELECT command_id, local_coach_id, training_id, source_version, source_updated_at, old_start, duration_min, type_id,
            location_id, new_start, issued_at, expires_at, source_seq, grant_revision, session_hash, preview_hash,
            mobile_session_id, device_id, state, validation_result FROM assistant_move_intent WHERE coach_id=? AND command_id=?""" +
            if(lock) " FOR UPDATE" else "",access.coachId,id) { rs ->
            val request=AssistantMoveRequest(rs.getString(1),rs.getString(2),rs.getString(3),
                AssistantMoveRevision(rs.getInt(4),rs.getLong(5),LocalDateTime.parse(rs.getString(6)),rs.getInt(7),rs.getString(8),rs.getString(9)),
                LocalDateTime.parse(rs.getString(10)),rs.getLong(11),rs.getLong(12))
            StoredIntent(request,rs.getLong(13),rs.getLong(14),rs.getBytes(15),rs.getBytes(16),rs.getLong(17),rs.getString(18),rs.getString(19),rs.getString(20))
        }
    fun exactSource(c:Connection,r:AssistantMoveRequest,seq:Long):Boolean =
        source(c,r.trainingId)?.let { it.seq==seq && it.revision==r.expected && it.localCoach==r.localCoachId }==true

    fun insert(c:Connection,p:Preview) {
        val r=p.request
        c.update("""INSERT INTO assistant_move_intent (command_id,coach_id,grant_revision,session_hash,preview_hash,mobile_session_id,device_id,
            training_id,local_coach_id,source_seq,source_version,source_updated_at,old_start,new_start,duration_min,type_id,location_id,issued_at,expires_at,state)
            VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'QUEUED')""",r.commandId,access.coachId,p.revision,p.sessionHash,p.secretHash,
            stage.sessionId,stage.deviceId,r.trainingId,r.localCoachId,p.seq,r.expected.version,r.expected.updatedAt,r.expected.start.toString(),
            r.newStart.toString(),r.expected.durationMin,r.expected.typeId,r.expected.locationId,r.issuedAt,r.expiresAt)
    }
    fun finish(c:Connection,row:StoredIntent,state:String,result:String) {
        c.update("UPDATE assistant_move_intent SET state=?,validation_result=?,completed_at=? WHERE coach_id=? AND command_id=? AND state='QUEUED'",
            state,result,now(),access.coachId,row.request.commandId)
    }
    fun next(c:Connection):String? = c.queryOne(
        "SELECT command_id FROM assistant_move_intent WHERE coach_id=? AND state='QUEUED' ORDER BY issued_at,command_id LIMIT 1",
        access.coachId) { it.getString(1) }

    fun current(c:Connection,row:StoredIntent,revision:Long):String? = when {
        row.grantRevision!=revision || row.mobileSession!=stage.sessionId || row.device!=stage.deviceId -> "REVOKED"
        row.request.expiresAt<=now() -> "EXPIRED"
        !exactSource(c,row.request,row.seq) -> "CONFLICT"
        else -> null
    }
    fun mobile(c:Connection,token:String?,device:String?,cap:String?):Long? {
        if (token==null || device!=stage.deviceId || cap!=VALIDATION_CAP) return null
        // Match the exact enrolled session without extending or altering ordinary coach sessions.
        val id=c.queryOne("SELECT coach_id FROM coach_session WHERE id=? AND token_hash=? AND expires_at>now()",
            stage.sessionId,Accounts.tokenHash(token)) { it.getString(1) } ?: return null
        if (id!=access.coachId) return null
        return revision(c,lock=true)
    }
}

private fun ApplicationCall.moveHeaders() {
    response.header(HttpHeaders.CacheControl,"private, no-store")
    response.header("Content-Security-Policy","default-src 'none'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")
    response.header("Referrer-Policy","same-origin")
    response.header("X-Content-Type-Options","nosniff")
    response.header("X-Frame-Options","DENY")
    response.header("X-Robots-Tag","noindex, nofollow")
}
private fun HTML.moveShell(titleText:String,content:BODY.()->Unit) {
    lang="ru"
    head { title { +titleText }; meta(charset="utf-8"); meta(name="viewport",content="width=device-width, initial-scale=1") }
    body { h1 { +titleText }; p { +"Только проверка на телефоне. Расписание не изменяется." }; content() }
}
private fun JsonObject.strictText(name:String):String?=(this[name] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
private fun AssistantMoveRequest.toJson()=buildJsonObject {
    put("command_id",commandId); put("local_coach_id",localCoachId); put("training_id",trainingId)
    put("version",expected.version); put("updated_at",expected.updatedAt); put("old_start",expected.start.toString())
    put("duration_min",expected.durationMin); put("type_id",expected.typeId); put("location_id",expected.locationId)
    put("new_start",newStart.toString()); put("issued_at",issuedAt); put("expires_at",expiresAt)
}
private fun stateJson(state:String)=buildJsonObject{put("state",state)}

internal fun Route.assistantMoveValidation(database:Database,auth:Auth,access:AssistantAccess,now:()->Long,stage:AssistantMoveValidationStage) {
    val store=MoveValidationStore(access,auth,stage,now)
    val limit=RateLimit(30,now)
    fun key(call:ApplicationCall)=call.request.cookies[AssistantGrants.COOKIE]
    fun origin(call:ApplicationCall)=call.request.headers["Origin"]==access.origin
    suspend fun ApplicationCall.denied(){moveHeaders();respond(HttpStatusCode.Forbidden)}
    get(ROOT) {
        call.moveHeaders()
        if(!limit.allow("page"))return@get call.respond(HttpStatusCode.TooManyRequests)
        val data=database.assistantRead{c->
            val csrf=store.browserCsrf(c,key(call))?:return@assistantRead null
            csrf to store.candidates(c)
        }?:return@get call.denied()
        call.respondHtml {
            moveShell("Проверка переноса") {
                form(action="$ROOT/preview",method=FormMethod.post) {
                    input(InputType.hidden,name="csrf"){value=data.first}
                    label { htmlFor="training"; +"Выберите тренировку" }
                    select { id="training"; name="training"; required=true
                        for(row in data.second) option { value=row.id; +("${row.revision.start} · ${row.revision.durationMin} мин") }
                    }
                    label { htmlFor="new_start"; +"Новое время" }
                    input(InputType.text,name="new_start"){id="new_start";required=true;placeholder="2026-12-26T18:00";maxLength="16"}
                    button(type=ButtonType.submit){+"Проверить"}
                }
            }
        }
    }
    post("$ROOT/preview") {
        call.moveHeaders()
        if(!origin(call))return@post call.denied()
        if(!limit.allow("preview"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val form=runCatching{call.receiveParameters()}.getOrNull()?:return@post call.respond(HttpStatusCode.BadRequest)
        if(form.names()!=setOf("csrf","training","new_start") || form.names().any{form.getAll(it)?.size!=1})return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val training=form["training"]?.takeIf{safeId.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val target=runCatching{LocalDateTime.parse(form["new_start"].orEmpty())}.getOrNull()?:return@post call.respond(HttpStatusCode.BadRequest)
        val data=database.assistantRead{c->
            val revision=store.browser(c,key,form["csrf"])?:return@assistantRead null
            val row=store.source(c,training)?:return@assistantRead null
            val issued=now()
            val request=AssistantMoveRequest(UUID.randomUUID().toString(),row.localCoach,row.id,row.revision,target,issued,issued+AssistantMoveRules.MAX_TTL_MS)
            if(AssistantMoveRules.problem(request,issued,ClubTime.now(issued))!=null)return@assistantRead null
            val secret=store.newSecret()
            Preview(request,row.seq,revision,store.cookieHash(key),store.previewHash(secret)) to secret
        }?:return@post call.respond(HttpStatusCode.Conflict)
        store.remember(data.first)
        val request=data.first.request
        call.respondHtml {
            moveShell("Подтверждение проверки") {
                p { +("Было: "+request.expected.start+" · "+request.expected.durationMin+" мин. Стало: "+request.newStart) }
                p { +"Телефон проверит локальную ревизию, очередь, участников и ограничения. Это ещё не перенос." }
                form(action="$ROOT/confirm",method=FormMethod.post) {
                    input(InputType.hidden,name="csrf"){value=form["csrf"].orEmpty()}
                    input(InputType.hidden,name="command"){value=request.commandId}
                    input(InputType.hidden,name="preview"){value=data.second}
                    button(type=ButtonType.submit){+"Отправить на проверку"}
                }
            }
        }
    }
    post("$ROOT/confirm") {
        call.moveHeaders()
        if(!origin(call))return@post call.denied()
        if(!limit.allow("confirm"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val form=runCatching{call.receiveParameters()}.getOrNull()?:return@post call.respond(HttpStatusCode.BadRequest)
        if(form.names()!=setOf("csrf","command","preview")||form.names().any{form.getAll(it)?.size!=1})return@post call.respond(HttpStatusCode.BadRequest)
        val key=key(call)?:return@post call.denied()
        val id=form["command"]?.takeIf{safeId.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val secret=form["preview"]?.takeIf{AssistantAccess.KEY.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val state=database.tx{c->
            val rev=store.browser(c,key,form["csrf"],lock=true)?:return@tx null
            val cookieHash=store.cookieHash(key)
            val tokenHash=store.previewHash(secret)
            val existing=store.stored(c,id,lock=true)
            if(existing!=null){
                if(existing.grantRevision!=rev||!store.equal(existing.sessionHash,cookieHash)||!store.equal(existing.previewHash,tokenHash))
                    return@tx null
                return@tx existing.state // durable idempotency, same exact request only
            }
            val p=store.findPreview(id)?:return@tx null
            if(p.revision!=rev||!store.equal(p.sessionHash,cookieHash)||!store.equal(p.secretHash,tokenHash))return@tx null
            c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
            if(!store.exactSource(c,p.request,p.seq))return@tx null
            store.insert(c,p)
            "QUEUED"
        }?:return@post call.respond(HttpStatusCode.Conflict)
        call.respondHtml { moveShell("Запрос принят") { p { +(if(state=="QUEUED") "Ожидает проверки телефоном." else "Состояние проверки: $state") }; a(href=ROOT){+"Назад"} } }
    }
    post("$MOBILE/poll") {
        if(!limit.allow("mobile-poll"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val form=call.receiveObject()
        if(form.keys!=setOf("device_id","capability"))return@post call.respond(HttpStatusCode.BadRequest)
        val response=database.tx{c->
            val rev=store.mobile(c,call.bearer(),form.strictText("device_id"),form.strictText("capability"))?:return@tx null
            c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
            val row=store.next(c)?.let{store.stored(c,it,lock=true)}?:return@tx buildJsonObject{put("command",JsonNull)}
            val invalid=store.current(c,row,rev)
            if(invalid!=null){store.finish(c,row,invalid,invalid);return@tx buildJsonObject{put("command",JsonNull)}}
            buildJsonObject{put("command",row.request.toJson())}
        }?:return@post call.denied()
        call.respondJson(response)
    }
    post("$MOBILE/receipt") {
        if(!limit.allow("mobile-receipt"))return@post call.respond(HttpStatusCode.TooManyRequests)
        val form=call.receiveObject()
        if(form.keys!=setOf("device_id","capability","command_id","result"))return@post call.respond(HttpStatusCode.BadRequest)
        val id=form.strictText("command_id")?.takeIf{safeId.matches(it)}?:return@post call.respond(HttpStatusCode.BadRequest)
        val result=form.strictText("result")?.takeIf{it=="READY"||AssistantMoveRefusal.entries.any{r->r.name==it}}?:return@post call.respond(HttpStatusCode.BadRequest)
        val response=database.tx{c->
            val rev=store.mobile(c,call.bearer(),form.strictText("device_id"),form.strictText("capability"))?:return@tx null
            val row=store.stored(c,id,lock=true)?:return@tx null
            if(row.grantRevision!=rev||row.mobileSession!=stage.sessionId||row.device!=stage.deviceId)return@tx null
            if(row.state!="QUEUED")return@tx if(row.result==result)stateJson(row.state) else null
            c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
            val invalid=store.current(c,row,rev)
            val state=invalid?:if(result=="READY")"VALIDATED" else "CONFLICT"
            store.finish(c,row,state,result)
            stateJson(state)
        }?:return@post call.respond(HttpStatusCode.Conflict)
        call.respondJson(response)
    }
}
