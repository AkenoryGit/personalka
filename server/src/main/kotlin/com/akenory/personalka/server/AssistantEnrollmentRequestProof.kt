package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.account.AccountRules
import com.akenory.personalka.domain.account.Feature
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.response.header
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

/** Synthetic injection only: a request cannot issue a grant, lease or fence. No model-specific identifiers. */
class AssistantEnrollmentRequestProof(val owner: String,bindingEnabled:Boolean=false,val workerEnabled:Boolean=false,cohortEnabled:Boolean=false) {
    val binding=if(bindingEnabled)AssistantInstallationBindingProof(owner)else null
    val cohort=if(cohortEnabled)OwnerProtectedCohortProof(owner,requireNotNull(binding),AssistantInstallationLeaseProof(owner))else null
    fun reviewed(c:java.sql.Connection,requestId:String):Boolean {
        if(!requestId.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")))return false
        return c.update("""UPDATE assistant_enrollment_request r SET reviewed_at=COALESCE(reviewed_at,now())
            WHERE r.coach_id=? AND r.request_id=?::uuid AND EXISTS(SELECT 1 FROM coach_session s WHERE s.id=r.session_id AND s.coach_id=r.coach_id AND s.expires_at>now())""",owner,requestId)==1
    }
    fun requests(c:java.sql.Connection):List<AssistantEnrollmentReview> = c.query("""SELECT r.request_id::text,s.device_name,r.requested_at,r.reviewed_at,r.session_id
        FROM assistant_enrollment_request r JOIN coach_session s ON s.id=r.session_id AND s.coach_id=r.coach_id
        WHERE r.coach_id=? AND s.expires_at>now() ORDER BY r.requested_at,r.request_id""",owner){
        AssistantEnrollmentReview(it.getString(1),it.getString(2),it.getObject(3,java.time.OffsetDateTime::class.java),it.getObject(4,java.time.OffsetDateTime::class.java),binding?.status(c,it.getLong(5))?.state)
    }
}
data class AssistantEnrollmentReview(val requestId:String,val deviceName:String,val requestedAt:java.time.OffsetDateTime,val reviewedAt:java.time.OffsetDateTime?,val bindingState:String?=null)

fun Route.assistantEnrollmentRequest(database: Database, auth: Auth, now: () -> Long, stage: AssistantEnrollmentRequestProof) {
    suspend fun ApplicationCall.enrollment(action: String?) {
        val token = bearer() ?: throw Errors.unauthorized()
        val answer = database.tx { c ->
            val (coach, session) = auth.accounts.session(c, token) ?: throw Errors.unauthorized()
            if (coach.id != stage.owner || !coach.admin || !coach.confirmed || coach.suspended ||
                Feature.SERVER_COPY !in AccountRules.open(auth.accounts.grants(c, coach), ClubTime.today(now())))
                throw ApiException(HttpStatusCode.NotFound, "not_found", "Раздел недоступен")
            // Existing ordinary session is already hashed on the server and required for this request.
            // Session closure/logout/reinstall removes or invalidates it. No execution credential is issued.
            when (action) {
                "request" -> c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id) VALUES (?,?) ON CONFLICT DO NOTHING", coach.id, session)
                "cancel" -> if(stage.binding!=null){if(!stage.binding.cancel(c,session))throw ApiException(HttpStatusCode.Conflict,"installation_active","Сначала отзовите доступ и завершите восстановление")}else c.update("DELETE FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?", coach.id, session)
            }
            val pending = c.queryOne("SELECT reviewed_at IS NOT NULL FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?", coach.id, session){it.getBoolean(1)}
            val sessions = c.queryOne("SELECT count(*) FROM coach_session WHERE coach_id=? AND expires_at>now()", coach.id){it.getInt(1)} ?: 0
            buildJsonObject {
                val binding=stage.binding?.status(c,session)
                put("state",binding?.state?:when(pending){true->"reviewed";false->"pending";null->"not_requested"})
                put("active_sessions",sessions)
                if(binding!=null){put("request_id",binding.requestId);put("ready_sessions",binding.ready);put("installation_id",binding.installation)}
                put("execution_enabled",false)
            }
        }
        response.header("Cache-Control", "no-store")
        respondJson(answer)
    }
    get("/api/v1/assistant-enrollment-proof") { call.enrollment(null) }
    post("/api/v1/assistant-enrollment-proof/request") { call.enrollment("request") }
    post("/api/v1/assistant-enrollment-proof/cancel") { call.enrollment("cancel") }
    val binding=stage.binding?:return
    suspend fun ApplicationCall.bindingAction(action:String){
        val token=bearer()?:throw Errors.unauthorized()
        val body=receiveObject()
        fun number(key:String)=(body[key]as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?:-1L
        val expected=if(action=="report")setOf("request_id","installation_id","credential_hash","device_id","cursor","pending","capability")else setOf("request_id")
        if(body.keys!=expected)throw Errors.badRequest("Неверная команда подключения")
        val responseBody=database.tx{c->
            val (coach,session)=auth.accounts.session(c,token)?:throw Errors.unauthorized()
            if(coach.id!=stage.owner||!coach.admin||!coach.confirmed||coach.suspended||
                Feature.SERVER_COPY !in AccountRules.open(auth.accounts.grants(c,coach),ClubTime.today(now())))
                throw ApiException(HttpStatusCode.NotFound,"not_found","Раздел недоступен")
            val ok=when(action){
                "report"->binding.report(c,session,body.text("request_id"),body.text("installation_id"),body.text("credential_hash"),body.text("device_id"),number("cursor"),number("pending"),body.text("capability"))
                "bind"->installationProofCredential()?.let{binding.bind(c,session,body.text("request_id"),it)}==true
                else->false
            }
            if(!ok)throw ApiException(HttpStatusCode.Conflict,"installation_preflight","Подключение не подтверждено; проверьте запрос и синхронизацию")
            val status=binding.status(c,session)
            buildJsonObject{put("state",status.state);put("request_id",status.requestId);put("installation_id",status.installation)
                put("active_sessions",status.active);put("ready_sessions",status.ready);put("execution_enabled",false)}
        }
        response.header("Cache-Control","no-store")
        respondJson(responseBody)
    }
    post("/api/v1/assistant-enrollment-proof/report") { call.bindingAction("report") }
    post("/api/v1/assistant-enrollment-proof/bind") { call.bindingAction("bind") }
    if(stage.workerEnabled)post("/api/v1/assistant-enrollment-proof/worker"){
        val token=call.bearer()?:throw Errors.unauthorized()
        val body=call.receiveObject()
        if(body.keys!=setOf("request_id","device_id"))throw Errors.badRequest("Неверная команда")
        val credential=call.installationProofCredential()?:throw Errors.unauthorized()
        val permit=database.tx{c->
            val (coach,session)=auth.accounts.session(c,token)?:throw Errors.unauthorized()
            if(coach.id!=stage.owner||!coach.admin||!coach.confirmed||coach.suspended||
                Feature.SERVER_COPY !in AccountRules.open(auth.accounts.grants(c,coach),ClubTime.today(now())))
                throw ApiException(HttpStatusCode.NotFound,"not_found","Раздел недоступен")
            val epoch=if(stage.cohort!=null)stage.cohort.workerPermit(c,coach,session,body.text("request_id"),body.text("device_id"),credential) else binding.workerPermit(c,session,body.text("request_id"),body.text("device_id"),credential)
            if(epoch==null)return@tx null
            val kinds=c.queryOne("SELECT schedule_move_write,diary_read AND diary_create FROM assistant_grant WHERE coach_id=? AND enabled AND schedule_read",stage.owner){
                listOfNotNull("move".takeIf{_->it.getBoolean(1)},"diary".takeIf{_->it.getBoolean(2)})
            }?.takeIf{it.isNotEmpty()}?:return@tx null
            epoch to kinds
        }?:throw ApiException(HttpStatusCode.Conflict,"worker_not_admitted","Изменения не разрешены; проверьте подключение и другие устройства")
        call.response.header("Cache-Control","no-store")
        call.respondJson(buildJsonObject{put("epoch",permit.first);put("installation_id",credential.installation);put("device_id",body.text("device_id"));put("kinds",kotlinx.serialization.json.JsonArray(permit.second.map{JsonPrimitive(it)}));if(stage.cohort!=null)put("mode","multi")})
    }
    val cohort=stage.cohort
    if(cohort!=null)for(action in listOf("status","report"))post("/api/v1/assistant-enrollment-proof/cohort/$action"){
        val token=call.bearer()?:throw Errors.unauthorized()
        val body=call.receiveObject()
        val expected=setOf("request_id","device_id")+(if(action=="report")setOf("epoch","cursor","digest","pending","capability")else emptySet())
        if(body.keys!=expected)throw Errors.badRequest("Неверная команда")
        val key=call.installationProofCredential()?:throw Errors.unauthorized()
        fun number(k:String)=(body[k]as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull?:-1L
        val status=database.tx{c->
            val (coach,session)=auth.accounts.session(c,token)?:throw Errors.unauthorized()
            if(coach.id!=stage.owner||!coach.admin||!coach.confirmed||coach.suspended||
                Feature.SERVER_COPY !in AccountRules.open(auth.accounts.grants(c,coach),ClubTime.today(now())))
                throw ApiException(HttpStatusCode.NotFound,"not_found","Раздел недоступен")
            if(!cohort.authorized(c,coach,session,key,body.text("request_id"),body.text("device_id")))throw Errors.unauthorized()
            if(action=="report"&&!cohort.report(c,coach,session,key,body.text("request_id"),body.text("device_id"),body.text("epoch"),number("cursor"),body.text("digest"),number("pending"),body.text("capability")))
                throw ApiException(HttpStatusCode.Conflict,"cohort_preflight","Проверьте синхронизацию всех устройств")
            cohort.status(c)
        }
        call.response.header("Cache-Control","no-store")
        call.respondJson(buildJsonObject{put("state",status.state);put("epoch",status.epoch);put("active",status.active);put("bound",status.bound);put("ready",status.ready);put("cursor",status.cursor);put("rows",status.rows)})
    }

}
