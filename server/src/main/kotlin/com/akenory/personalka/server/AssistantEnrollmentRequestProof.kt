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

/** Synthetic injection only: a request cannot issue a grant, lease or fence. No model-specific identifiers. */
class AssistantEnrollmentRequestProof(val owner: String) {
    fun reviewed(c:java.sql.Connection,requestId:String):Boolean {
        if(!requestId.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")))return false
        return c.update("""UPDATE assistant_enrollment_request r SET reviewed_at=COALESCE(reviewed_at,now())
            WHERE r.coach_id=? AND r.request_id=?::uuid AND EXISTS(SELECT 1 FROM coach_session s WHERE s.id=r.session_id AND s.coach_id=r.coach_id AND s.expires_at>now())""",owner,requestId)==1
    }
    fun requests(c:java.sql.Connection):List<AssistantEnrollmentReview> = c.query("""SELECT r.request_id::text,s.device_name,r.requested_at,r.reviewed_at
        FROM assistant_enrollment_request r JOIN coach_session s ON s.id=r.session_id AND s.coach_id=r.coach_id
        WHERE r.coach_id=? AND s.expires_at>now() ORDER BY r.requested_at,r.request_id""",owner){
        AssistantEnrollmentReview(it.getString(1),it.getString(2),it.getObject(3,java.time.OffsetDateTime::class.java),it.getObject(4,java.time.OffsetDateTime::class.java))
    }
}
data class AssistantEnrollmentReview(val requestId:String,val deviceName:String,val requestedAt:java.time.OffsetDateTime,val reviewedAt:java.time.OffsetDateTime?)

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
                "cancel" -> c.update("DELETE FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?", coach.id, session)
            }
            val pending = c.queryOne("SELECT reviewed_at IS NOT NULL FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?", coach.id, session){it.getBoolean(1)}
            val sessions = c.queryOne("SELECT count(*) FROM coach_session WHERE coach_id=? AND expires_at>now()", coach.id){it.getInt(1)} ?: 0
            buildJsonObject {
                put("state",when(pending){true->"reviewed";false->"pending";null->"not_requested"})
                put("active_sessions",sessions)
                put("execution_enabled",false)
            }
        }
        response.header("Cache-Control", "no-store")
        respondJson(answer)
    }
    get("/api/v1/assistant-enrollment-proof") { call.enrollment(null) }
    post("/api/v1/assistant-enrollment-proof/request") { call.enrollment("request") }
    post("/api/v1/assistant-enrollment-proof/cancel") { call.enrollment("cancel") }
}
