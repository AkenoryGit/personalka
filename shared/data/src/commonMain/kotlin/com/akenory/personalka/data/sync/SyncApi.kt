package com.akenory.personalka.data.sync

import com.akenory.personalka.data.account.AccountException
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import com.akenory.personalka.data.assistant.assistantOrigin
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Адреса синхронизации на сервере (ТЗ 7.2, шаг 2.9): `POST /sync/push`, `GET /sync/pull`, `DELETE /account/data`.
 * [baseUrl] — тот же адрес, что у входа (`coach.server_url`). Сбой — [AccountException]: его код решает, повторять ли
 * (`offline`, `server_error`, `server_outdated`) или остановиться (`update_required`, `feature_closed`, `suspended`,
 * `unauthorized`); `full_sync` — получать всё с начала.
 */
data class ProtectedSyncHeaders(val device:String,val epoch:String)
class SyncApi(private val client: HttpClient,private val protectedHeaders:suspend ()->ProtectedSyncHeaders?, private val baseUrl: suspend () -> String) {
    constructor(client:HttpClient,baseUrl:suspend ()->String):this(client,{null},baseUrl)
    private fun HttpRequestBuilder.proof(value:ProtectedSyncHeaders?){
        value?.let{header("X-Personalka-Proof-Device",it.device);header("X-Personalka-Proof-Capability","single_executor_proof_v1");header("X-Personalka-Proof-Epoch",it.epoch)}
    }
    /** Пачка изменений `{entity, id, version, updated_at, deleted_at, data}`; ответ — `results` по каждому, по порядку. */
    suspend fun push(token: String, schemaVersion: Int, device: String, changes: List<JsonObject>): JsonObject {
        val body = JsonObject(
            mapOf(
                "schema_version" to JsonPrimitive(schemaVersion),
                "device_id" to JsonPrimitive(device),
                "changes" to JsonArray(changes),
            ),
        )
        val headers=protectedHeaders()
        return serverCall {
            client.post(url("/sync/push")) {
                bearerAuth(token);proof(headers)
                setBody(TextContent(body.toString(), ContentType.Application.Json))
            }
        }
    }

    /** Existing ordinary payload/proof headers, but exact HTTPS bound installation uses the secure client.
     * Only the new linked-safe owner path calls this; old/ordinary clients keep push() unchanged. */
    internal suspend fun pushLinked(token:String,schemaVersion:Int,device:String,changes:List<JsonObject>,
        origin:String,installation:AssistantMobileCredential,secure:HttpClient):JsonObject{
        check(assistantOrigin(baseUrl())==origin){"Protected ordinary origin changed"}
        val body=JsonObject(mapOf("schema_version" to JsonPrimitive(schemaVersion),"device_id" to JsonPrimitive(device),
            "changes" to JsonArray(changes)))
        val headers=protectedHeaders()
        return serverCall{secure.post(origin+"/api/v1/sync/push"){
            bearerAuth(token);proof(headers)
            header("X-Personalka-Linked-Ordinary-Capability","protected_linked_ordinary_v1")
            header("X-Personalka-Installation",installation.installation)
            header("X-Personalka-Installation-Secret",installation.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }

    /** Изменения после номера [since]: `changes`, `last_seq`, `has_more`. */
    suspend fun pull(token: String, schemaVersion: Int, since: Long, limit: Int, purged: Long? = null): JsonObject {
        val headers=protectedHeaders()
        return serverCall { client.get(url("/sync/pull")) {
            bearerAuth(token);proof(headers)
            parameter("since", since)
            parameter("limit", limit)
            if (purged != null) parameter("purged_seq", purged)
            parameter("schema_version", schemaVersion)
        } }
    }

    /** «Отключиться от сервера»: записи тренера на сервере стираются (1.5). */
    suspend fun deleteData(token: String) {
        serverCall { client.delete(url("/account/data")) { bearerAuth(token) } }
    }

    private suspend fun url(path: String) = baseUrl().trimEnd('/') + "/api/v1" + path

    companion object {
        const val UPDATE_REQUIRED = "update_required"
        const val SERVER_OUTDATED = "server_outdated"
        const val FULL_SYNC = "full_sync"
        const val LINKED_UPGRADE_REQUIRED = "linked_upgrade_required"
        const val FEATURE_CLOSED = "feature_closed"
        const val SUSPENDED = "suspended"
    }
}
