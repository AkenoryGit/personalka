package com.akenory.personalka.data.account

import com.akenory.personalka.domain.format.AccountFormat
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import com.akenory.personalka.data.assistant.assistantOrigin
import com.akenory.personalka.data.assistant.StoredAssistantInstallation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.contentOrNull

/**
 * Ошибка сервера или связи: [code] — из ответа (`wrong_code`, `email_not_confirmed`, ТЗ 7.1) или свой
 * ([OFFLINE], [SERVER]); [message] — текст для тренера, по-русски.
 */
class AccountException(
    val code: String,
    override val message: String,
    val status: Int? = null,
    val diagnostic: String? = null,
) : Exception(message) {
    companion object {
        const val OFFLINE = "offline"
        const val SERVER = "server_error"
        const val UNAUTHORIZED = "unauthorized"
        const val NOT_CONFIRMED = "email_not_confirmed"
    }
}

/**
 * Адреса входа на сервере (ТЗ 7.1, шаг 2.8): JSON деревом, как на сервере, без плагина сериализации.
 * [baseUrl] — адрес сервера тренера (`coach.server_url`, 1.5), читается перед каждым запросом: переезд сервера
 * не требует перезапуска. Любой сбой — [AccountException] с текстом для показа.
 */
class AccountApi(private val client: HttpClient,private val assistantClient:HttpClient?, private val baseUrl: suspend () -> String) {
    constructor(client:HttpClient,baseUrl:suspend ()->String):this(client,null,baseUrl)
    suspend fun register(email: String, password: String, name: String, coachId: String?): JsonObject =
        post("/auth/register", "email" to email, "password" to password, "display_name" to name, "coach_id" to coachId)

    suspend fun confirm(email: String, password: String, code: String, device: String): JsonObject =
        post("/auth/confirm", "email" to email, "password" to password, "code" to code, "device_name" to device)

    suspend fun login(email: String, password: String, device: String): JsonObject =
        post("/auth/login", "email" to email, "password" to password, "device_name" to device)

    suspend fun requestReset(email: String): JsonObject = post("/auth/reset/request", "email" to email)

    suspend fun reset(email: String, code: String, password: String, device: String): JsonObject =
        post("/auth/reset", "email" to email, "code" to code, "password" to password, "device_name" to device)

    suspend fun me(token: String): JsonObject = call { client.get(url("/me")) { bearerAuth(token) } }

    suspend fun assistantEnrollment(token: String, action: String? = null): JsonObject =
        if (action == null) call { client.get(url("/assistant-enrollment-proof")) { bearerAuth(token) } }
        else {
            require(action == "request" || action == "cancel")
            call { client.post(url("/assistant-enrollment-proof/$action")) { bearerAuth(token) } }
        }

    suspend fun bindingOrigin():String?=assistantOrigin(baseUrl())
    private suspend fun bindingClient(record:StoredAssistantInstallation):HttpClient{
        if(bindingOrigin()!=record.origin||assistantClient==null)throw AccountException(AccountException.SERVER,"Привязка требует защищённого соединения")
        return assistantClient
    }
    suspend fun reportInstallation(token:String,record:StoredAssistantInstallation,fingerprint:String,device:String,cursor:Long):JsonObject{
        val secure=bindingClient(record)
        val body=kotlinx.serialization.json.buildJsonObject{
            put("request_id",JsonPrimitive(record.requestId));put("installation_id",JsonPrimitive(record.installation));put("credential_hash",JsonPrimitive(fingerprint))
            put("device_id",JsonPrimitive(device));put("cursor",JsonPrimitive(cursor));put("pending",JsonPrimitive(0));put("capability",JsonPrimitive("protected_v1"))
        }
        return call{secure.post(record.origin+"/api/v1/assistant-enrollment-proof/report"){
            bearerAuth(token);setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }
    suspend fun bindInstallation(token:String,record:StoredAssistantInstallation):JsonObject{
        val secure=bindingClient(record)
        val body=JsonObject(mapOf("request_id" to JsonPrimitive(record.requestId)))
        return call{secure.post(record.origin+"/api/v1/assistant-enrollment-proof/bind"){
            bearerAuth(token);header("X-Personalka-Installation",record.installation);header("X-Personalka-Installation-Secret",record.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }

    suspend fun cohort(token:String,record:StoredAssistantInstallation,device:String,report:Map<String,JsonPrimitive>?=null):JsonObject{
        val secure=bindingClient(record)
        val body=JsonObject(mapOf("request_id" to JsonPrimitive(record.requestId),"device_id" to JsonPrimitive(device))+(report?:emptyMap()))
        val action=if(report==null)"status"else "report"
        return call{secure.post(record.origin+"/api/v1/assistant-enrollment-proof/cohort/"+action){
            bearerAuth(token);header("X-Personalka-Installation",record.installation);header("X-Personalka-Installation-Secret",record.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }
    /** Separate opt-in result capability; older server returns 404, never changes legacy worker shape. */
    suspend fun resultPermit(token:String,record:StoredAssistantInstallation,device:String,epoch:String):JsonObject{
        val secure=bindingClient(record)
        val body=buildJsonObject{put("device_id",device);put("epoch",epoch);put("capability","assistant_competition_result_create_v1")}
        return call{secure.post(record.origin+"/api/v1/assistant/competition-result-create/permit"){
            bearerAuth(token);header("X-Personalka-Installation",record.installation);header("X-Personalka-Installation-Secret",record.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }
    /** Separate linked capability; old server 404 does not change move/diary/card permit shapes. */
    suspend fun linkedResultPermit(token:String,record:StoredAssistantInstallation,device:String,epoch:String):JsonObject{
        val secure=bindingClient(record)
        val body=buildJsonObject{put("device_id",device);put("epoch",epoch);put("capability","assistant_linked_competition_result_create_v1")}
        return call{secure.post(record.origin+"/api/v1/assistant/linked-competition-result-create/permit"){
            bearerAuth(token);header("X-Personalka-Installation",record.installation);header("X-Personalka-Installation-Secret",record.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }
    suspend fun workerPermit(token:String,record:StoredAssistantInstallation,device:String):JsonObject{
        val secure=bindingClient(record)
        val body=JsonObject(mapOf("request_id" to JsonPrimitive(record.requestId),"device_id" to JsonPrimitive(device)))
        return call{secure.post(record.origin+"/api/v1/assistant-enrollment-proof/worker"){
            bearerAuth(token);header("X-Personalka-Installation",record.installation);header("X-Personalka-Installation-Secret",record.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }

    suspend fun logout(token: String) {
        call { client.post(url("/auth/logout")) { bearerAuth(token) } }
    }

    suspend fun closeSession(token: String, id: Long) {
        call { client.delete(url("/me/sessions/$id")) { bearerAuth(token) } }
    }

    private suspend fun url(path: String) = baseUrl().trimEnd('/') + "/api/v1" + path

    private suspend fun post(path: String, vararg fields: Pair<String, String?>): JsonObject {
        val body = JsonObject(fields.filter { it.second != null }.associate { (k, v) -> k to JsonPrimitive(v) })
        return call { client.post(url(path)) { setBody(TextContent(body.toString(), ContentType.Application.Json)) } }
    }

    private suspend fun call(request: suspend () -> HttpResponse): JsonObject = serverCall(request)

    companion object {
        /** Сервер по умолчанию — домен Дмитрия (1.5). */
        const val DEFAULT_URL = "https://trener.planovo-app.ru"
    }
}

/**
 * Запрос к серверу «Персоналки»: ответ — JSON-объект; ошибка — [AccountException] с кодом и текстом сервера, без связи —
 * [AccountException.OFFLINE], чужой ответ — [AccountException.SERVER]. Общий для входа и синхронизации (2.10).
 */
internal suspend fun serverCall(request: suspend () -> HttpResponse): JsonObject {
    val response = try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw networkError(e, "REQUEST")
    }
    val text = try {
        response.bodyAsText()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw networkError(e, "BODY", response.status.value)
    }
    val json = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
    val status = response.status.value
    if (response.status.isSuccess()) return json ?: throw AccountException(AccountException.SERVER, AccountFormat.SERVER_ERROR, status, "JSON")
    // Ответ не от «Персоналки» (Caddy, страница ошибки) — без кода: общий текст.
    val code = json?.string("code")
    val message = json?.string("message")
    throw if (code != null && message != null) AccountException(code, message, status)
    else AccountException(AccountException.SERVER, AccountFormat.SERVER_ERROR, status, "RESPONSE")
}

// Не включаем в диагностику адреса, заголовки, токены и текст ответа.
private fun networkError(e: Exception, stage: String, status: Int? = null): AccountException {
    val type = e::class.simpleName.orEmpty()
    val kind = when {
        "Timeout" in type -> "TIMEOUT"
        "UnknownHost" in type -> "DNS"
        "SSL" in type || "Certificate" in type -> "TLS"
        "Connect" in type -> "CONNECT"
        "Socket" in type || "EOF" in type -> "RESET"
        else -> "IO"
    }
    return AccountException(AccountException.OFFLINE, AccountFormat.OFFLINE, status, "$stage-$kind")
}

internal fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
