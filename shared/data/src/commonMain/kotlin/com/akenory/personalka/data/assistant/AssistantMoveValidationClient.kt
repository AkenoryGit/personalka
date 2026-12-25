package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.domain.assistant.AssistantMoveRequest
import com.akenory.personalka.domain.assistant.AssistantMoveRevision
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*

/** Validation receipt, NOT a committed move. No UI, scheduler or production caller is wired. */
data class AssistantMoveValidationReceipt(val commandId:String,val state:String)

/**
 * End-to-end staged transport: capability-limited command poll → true local domain simulation → typed receipt.
 * It never calls applyConfirmed or sync push, and may be retried after lost response without writing phone data.
 * Account/device enrollment and non-destructive conflict-aware commit are separate future gates.
 */
class AssistantMoveValidationClient(
    db: PersonalkaDatabase,
    calendar: CalendarRepository,
    private val http: HttpClient,
    private val baseUrl: suspend ()->String,
    clock: ()->Long,
) {
    private val engine=AssistantMoveProof(db,calendar,clock)
    private fun malformed():Nothing=throw AccountException(AccountException.SERVER,"Неверный ответ проверки переноса")
    private suspend fun call(token:String,device:String,path:String,extra:Map<String,JsonElement> = emptyMap()):JsonObject {
        val fields=mapOf("device_id" to JsonPrimitive(device),"capability" to JsonPrimitive("assistant_move_validation_v1"))+extra
        return serverCall{
            http.post(baseUrl().trimEnd('/')+"/api/v1/assistant/move-validation/"+path){
                bearerAuth(token);setBody(TextContent(JsonObject(fields).toString(),ContentType.Application.Json))
            }
        }
    }
    suspend fun validateNext(token:String,device:String):AssistantMoveValidationReceipt? {
        val polled=call(token,device,"poll")
        if(polled.keys!=setOf("command"))malformed()
        if(polled["command"]==JsonNull)return null
        val row=polled["command"] as? JsonObject ?:malformed()
        if(row.keys!=setOf("command_id","local_coach_id","training_id","version","updated_at","old_start","duration_min","type_id","location_id","new_start","issued_at","expires_at"))malformed()
        fun text(name:String)=(row[name] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull?:malformed()
        fun number(name:String)=(row[name] as? JsonPrimitive)?.takeIf{!it.isString}?.longOrNull?:malformed()
        fun int(name:String)=number(name).takeIf{it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()}?.toInt()?:malformed()
        fun time(name:String)=runCatching{LocalDateTime.parse(text(name))}.getOrElse{malformed()}
        val cmd=AssistantMoveRequest(text("command_id"),text("local_coach_id"),text("training_id"),
            AssistantMoveRevision(int("version"),number("updated_at"),time("old_start"),int("duration_min"),text("type_id"),text("location_id")),
            time("new_start"),number("issued_at"),number("expires_at"))
        val result=when(val proof=engine.preview(cmd)){
            is AssistantMoveLocalResult.Ready->"READY"
            is AssistantMoveLocalResult.Refused->proof.reason.name
            is AssistantMoveLocalResult.Applied->malformed() // impossible in validation, fail closed
        }
        val receipt=call(token,device,"receipt",mapOf("command_id" to JsonPrimitive(cmd.commandId),"result" to JsonPrimitive(result)))
        val state=(receipt["state"] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull?:malformed()
        if(receipt.keys!=setOf("state")||state !in setOf("VALIDATED","CONFLICT","EXPIRED","REVOKED"))malformed()
        return AssistantMoveValidationReceipt(cmd.commandId,state)
    }
}
