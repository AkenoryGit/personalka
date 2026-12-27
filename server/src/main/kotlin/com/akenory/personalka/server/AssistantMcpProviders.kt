package com.akenory.personalka.server

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.sql.Connection
import java.util.Base64

/** Fixed HTTPS destinations only. Never fetch client-supplied URLs or trust a client_name. */
internal enum class McpProvider(val metadata:String,val callbacks:List<String>,val settings:String) {
    ChatGPT("https://chatgpt.com/oauth/client.json",
        listOf("https://chatgpt.com/connector_platform_oauth_redirect"),"https://chatgpt.com/#settings/Connectors"),
    Claude("https://claude.ai/oauth/mcp-oauth-client-metadata",
        listOf("https://claude.ai/api/mcp/auth_callback","https://claude.com/api/mcp/auth_callback"),
        "https://claude.ai/settings/connectors");

    companion object {
        fun forRedirect(uri:String)=entries.singleOrNull { uri in it.callbacks }
    }
}

internal fun McpAccess.providers(c:Connection)=c.query(
    "SELECT provider FROM assistant_mcp_provider WHERE coach_id=?",owner
){ McpProvider.valueOf(it.getString(1)) }

internal class McpClient(val id:String,val name:String,val redirects:List<String>,val method:String="none",val hash:ByteArray?=null)

internal fun McpAccess.resolve(c:Connection,id:String?):McpClient? {
    if(id==null || id.length>256) return null
    if(!config.hosted) return if(id==config.client) McpClient(id,id,listOf(config.redirect)) else null
    val enabled=providers(c)
    enabled.singleOrNull { it.metadata==id }?.let { return McpClient(id,it.name,it.callbacks) }
    return c.queryOne("""SELECT provider,redirect_uris,method,secret_hash FROM assistant_mcp_registration
        WHERE id=? AND coach_id=?""",id,owner){r->
        McpClient(id,r.getString(1),r.getString(2).split(" "),r.getString(3),r.getBytes(4))
    }?.takeIf { client -> enabled.any { it.name==client.name && it.callbacks.containsAll(client.redirects) } }
}

internal fun McpAccess.clientAuth(c:Connection,f:Parameters,auth:String?):McpClient? {
    if(!f.singleFields()) return null
    val basic=if(auth!=null) {
        if(!auth.startsWith("Basic ",true) || auth.length>1024 || "client_secret" in f) return null
        val plain=runCatching { Base64.getDecoder().decode(auth.substring(6)).decodeToString() }.getOrNull() ?: return null
        if(':' !in plain) return null
        plain.substringBefore(':') to plain.substringAfter(':')
    } else null
    val client=resolve(c,basic?.first ?: f["client_id"]) ?: return null
    if(f["client_id"]?.let{it!=client.id}==true) return null
    val method=when {
        basic!=null -> "client_secret_basic"
        "client_secret" in f -> "client_secret_post"
        else -> "none"
    }
    if(method!=client.method) return null
    if(method!="none" && !MessageDigest.isEqual(client.hash,mcpHash(basic?.second ?: f["client_secret"] ?: return null))) return null
    return client
}

private fun McpAccess.register(c:Connection,q:JsonObject):JsonObject? {
    val uris=(q["redirect_uris"] as? JsonArray)?.map { (it as? JsonPrimitive)?.contentOrNull ?: return null } ?: return null
    val provider=McpProvider.entries.singleOrNull{uris.isNotEmpty() && it.callbacks.containsAll(uris)} ?: return null
    if(uris.size>2 || uris.distinct().size!=uris.size) return null
    val method=if("token_endpoint_auth_method" in q) q.text("token_endpoint_auth_method") else "none"
    if(method !in setOf("none","client_secret_post","client_secret_basic")) return null
    if(q["response_types"]?.let { it!=JsonArray(listOf(JsonPrimitive("code"))) }==true) return null
    if("grant_types" in q) {
        val grants=q["grant_types"] as? JsonArray ?: return null
        if(JsonPrimitive("authorization_code") !in grants || grants.any{it !is JsonPrimitive || it.content !in setOf("authorization_code","refresh_token")}) return null
    }
    if(policy(c)==null || provider !in providers(c)) return null
    if(c.queryOne("SELECT count(*) FROM assistant_mcp_registration WHERE coach_id=? AND provider=?",owner,provider.name){it.getInt(1)}!!>=256) return null
    val secret=if(method=="none") null else mcpKey()
    val id=mcpKey()
    val at=now()
    c.update("""INSERT INTO assistant_mcp_registration(id,coach_id,provider,redirect_uris,method,secret_hash,created_ms)
        VALUES(?,?,?,?,?,?,?)""",id,owner,provider.name,uris.joinToString(" "),method,secret?.let(::mcpHash),at)
    return buildJsonObject {
        put("client_id",id);put("client_id_issued_at",at/1000);put("client_name",provider.name)
        put("redirect_uris",q.getValue("redirect_uris"));put("token_endpoint_auth_method",method)
        if(secret!=null) { put("client_secret",secret); put("client_secret_expires_at",0) }
        putJsonArray("grant_types"){add("authorization_code");add("refresh_token")}
        putJsonArray("response_types"){add("code")}
    }
}

internal fun Route.mcpRegistration(db:Database,a:McpAccess) {
    val limit=RateLimit(12,a.now)
    post("/mcp/register") {
        call.mcpHeaders()
        if(!limit.allow("register")) return@post call.respond(HttpStatusCode.TooManyRequests)
        if(!call.request.contentType().match(ContentType.Application.Json)) return@post call.respond(HttpStatusCode.UnsupportedMediaType)
        val bytes=call.receiveChannel().readRemaining(16385).readByteArray()
        if(bytes.size>16384) return@post call.respond(HttpStatusCode.PayloadTooLarge)
        val text=bytes.decodeToString()
        val q=if(boundedNesting(text)) runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() else null
        val result=q?.let{ db.tx { c -> a.register(c,it) } }
        if(result==null) call.respondJson(buildJsonObject {put("error","invalid_client_metadata")},HttpStatusCode.BadRequest)
        else call.respondJson(result,HttpStatusCode.Created)
    }
}
