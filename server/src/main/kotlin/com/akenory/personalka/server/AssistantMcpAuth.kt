package com.akenory.personalka.server

import io.ktor.http.*
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.html.*
import kotlinx.serialization.json.*
import java.net.URI
import java.security.SecureRandom
import java.sql.Connection
import java.util.Base64
import java.util.UUID

/** Hosted clients are individually enabled by the owner. The fixed client remains available for isolated tests. No caller-defined redirect or tenant. */
class McpClientConfig private constructor(val client: String, val redirect: String,val hosted:Boolean=false) {
    companion object {
        fun managed()=McpClientConfig("","",true)
        fun fromEnv(env: Map<String,String>): McpClientConfig? {
            if (env["TRENER_ASSISTANT_MCP"] != "owner-pilot") return null
            val client = env["TRENER_MCP_CLIENT_ID"]?.takeIf { it.matches(Regex("[a-zA-Z0-9._-]{1,100}")) } ?: return null
            val redirect = env["TRENER_MCP_REDIRECT_URI"] ?: return null
            val u = runCatching { URI(redirect) }.getOrNull() ?: return null
            if (u.host == null || u.userInfo != null || u.fragment != null || u.query != null || redirect.length > 512) return null
            if (u.scheme != "https" && !(u.scheme=="http" && u.host in setOf("127.0.0.1","localhost") && u.port in 1..65535)) return null
            return McpClientConfig(client,redirect)
        }
    }
}

internal const val MCP_ADMIN = "/admin/mcp"
internal class McpPrincipal(val id:String, val revision:Long, val work:Boolean,val move:Boolean=false)
internal fun Connection.syncLock() { queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))") {} }
internal fun ApplicationCall.mcpHeaders(authorization:Boolean=false) {
    response.header("Cache-Control","private, no-store")
    response.header("Referrer-Policy","same-origin")
    // A successful OAuth form POST redirects to the pinned client. No script, framing or base URLs.
    val forms=if(authorization) "" else "form-action 'self';"
    response.header("Content-Security-Policy","default-src 'none'; style-src 'self'; $forms frame-ancestors 'none'; base-uri 'none'")
    response.header("X-Content-Type-Options","nosniff")
}
internal fun HTML.mcpPage(label:String, block:BODY.()->Unit) {
    lang="ru"
    head {
        title { +label }
        meta(name="viewport",content="width=device-width, initial-scale=1")
        meta(name="robots",content="noindex, nofollow")
        link(rel="stylesheet",href="/admin/mcp/style.css")
    }
    body { h1 { +label }; block() }
}
internal fun FORM.hiddenValue(n:String,v:String) { input(InputType.hidden,name=n){ value=v } }
internal fun Parameters.singleFields() = names().all { getAll(it)?.size==1 }
internal fun mcpHash(value:String) = AssistantAccess.digest("mcp-v1|$value")
private val rng = SecureRandom()
internal fun mcpKey() = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(rng::nextBytes))

internal class McpAccess(val config:McpClientConfig,val access:AssistantAccess,private val auth:Auth,val now:()->Long) {
    val owner = access.coachId
    val resource = access.origin+"/mcp"
    private val grants = AssistantGrants(access,now)
    private val sessions = AdminSessions(auth.accounts)
    private class Consent(val client:McpClient,val redirect:String,val challenge:String,val state:String,val scope:String?,val deadline:Long,val rev:Long,val csrf:String)
    private val pending = linkedMapOf<String,Consent>()
    fun admin(c:Connection,call:ApplicationCall):AdminSession? =
        sessions.find(c,call.request.cookies[AdminSessions.COOKIE])?.takeIf {
            it.coach.id==owner && it.coach.admin && it.coach.confirmed && !it.coach.suspended
        }

    // Same lock order as linked reserve/commit. Grant changes invalidate every token and pending approval.
    fun policy(c:Connection):AssistantGrantStatus? {
        c.queryOne("SELECT revision FROM assistant_grant WHERE coach_id=? FOR UPDATE",owner) {}
        return grants.status(c,auth.accounts).takeIf { it.enabled && it.scheduleRead && it.eligible }
    }
    fun authenticate(c:Connection,token:String):McpPrincipal? {
        if(!AssistantAccess.KEY.matches(token)) return null
        val p=policy(c) ?: return null
        return c.queryOne("""SELECT id,scope,client_id,redirect_uri FROM assistant_mcp_connection
          WHERE coach_id=? AND access_hash=? AND grant_revision=? AND revoked_ms IS NULL AND access_until>?
            AND audience=?""",
            owner,mcpHash(token),p.revision,now(),resource) {
            if(resolve(c,it.getString(3))?.redirects?.contains(it.getString(4))!=true) null else McpPrincipal(it.getString(1),p.revision,it.getString(2)=="work",p.move && it.getString(2)=="work")
        }?.takeIf { !it.work || p.linkedResult }
    }

    fun discardConsents(provider:String?=null) = synchronized(pending) {
        pending.entries.removeIf { provider==null || it.value.client.name==provider }
    }
    private fun audience(q:Parameters)=q["resource"]==resource || (config.hosted && "resource" !in q)


    fun consent(client:McpClient,session:AdminSession,p:AssistantGrantStatus,q:Parameters):String? {
        if (!q.singleFields() || q["response_type"]!="code" || q["client_id"]!=client.id ||
            q["redirect_uri"] !in client.redirects || !audience(q) || q["code_challenge_method"]!="S256" ||
            q["scope"]?.split(" ")?.any { it !in listOf("read","work","offline_access") }==true) return null
        val state=q["state"]?.takeIf { it.length in 1..512 && !it.any(Char::isISOControl) } ?: return null
        val challenge=q["code_challenge"]?.takeIf(AssistantAccess.KEY::matches) ?: return null
        return synchronized(pending) {
            pending.entries.removeIf { it.value.deadline<=now() }
            if (pending.size>=32) return null
            mcpKey().also { pending[it]=Consent(client,requireNotNull(q["redirect_uri"]),challenge,state,q["scope"],now()+300_000,p.revision,session.csrf) }
        }
    }

    fun approve(c:Connection,session:AdminSession,f:Parameters):String? {
        val p=policy(c) ?: return null
        val request=synchronized(pending){pending.remove(f["request"])} ?: return null
        if (!sameText(request.csrf,session.csrf) || request.rev!=p.revision || request.deadline<=now()) return null
        if(resolve(c,request.client.id)?.redirects?.contains(request.redirect)!=true) return null
        val scope=f["scope"] ?: return null
        val suffix="&state="+request.state.encodeURLParameter()+"&iss="+access.origin.encodeURLParameter()
        if(scope=="deny") return request.redirect+"?error=access_denied"+suffix
        if(scope!="read" && !(scope=="work" && p.linkedResult && (request.scope==null || "work" in request.scope.split(" ")))) return null
        val code=mcpKey()
        c.update("""INSERT INTO assistant_mcp_connection
          (id,coach_id,client_id,redirect_uri,audience,grant_revision,scope,code_hash,challenge,created_ms,access_until)
          VALUES(?,?,?,?,?,?,?,?,?,?,?)""",UUID.randomUUID().toString(),owner,request.client.id,request.redirect,resource,
          p.revision,scope,mcpHash(code),request.challenge,now(),now()+60_000)
        return request.redirect+"?code="+code+suffix
    }

    fun exchange(c:Connection,f:Parameters,batches:McpBatches,header:String?):JsonObject? {
        if(!audience(f)) return null
        val refresh = f["grant_type"]=="refresh_token"
        val proof=if(refresh) f["refresh_token"] else f["code"]
        if(proof==null || !AssistantAccess.KEY.matches(proof)) return null
        val p=policy(c) ?: return null
        val client=clientAuth(c,f,header) ?: return null
        if(refresh) {
            c.update("DELETE FROM assistant_mcp_spent_refresh WHERE coach_id=? AND expires_ms<=?",owner,now())
            val reused=c.queryOne("""SELECT h.connection_id FROM assistant_mcp_spent_refresh h JOIN assistant_mcp_connection x
                ON x.id=h.connection_id AND x.coach_id=h.coach_id
                WHERE h.coach_id=? AND h.fingerprint=? AND x.client_id=?""",owner,mcpHash(proof),client.id){it.getString(1)}
            if(reused!=null) {
                // Both holders of a replayed refresh token are untrusted. Revoke this family only.
                batches.revoke(c,reused)
                return null
            }
        }
        val column=if(refresh) "refresh_hash" else "code_hash"
        val (id,scope,challenge)=c.queryOne("""SELECT id,scope,challenge,redirect_uri FROM assistant_mcp_connection
          WHERE coach_id=? AND client_id=? AND audience=? AND grant_revision=? AND revoked_ms IS NULL
          AND $column=? AND created_ms>? FOR UPDATE""",owner,client.id,resource,p.revision,mcpHash(proof),
          now()-(if(refresh) 30L*86_400_000 else 60_000L)) {
            val redirect=it.getString(4)
            if(redirect !in client.redirects || (!refresh && redirect!=f["redirect_uri"])) null else
                Triple(it.getString(1),it.getString(2),it.getString(3))
        } ?: return null
        if(scope=="work" && !p.linkedResult || refresh && f["scope"]?.let{it!=scope}==true) return null
        if(!refresh) {
            if(f["grant_type"]!="authorization_code") return null
            val verifier=f["code_verifier"]?.takeIf { it.matches(Regex("[A-Za-z0-9._~-]{43,128}")) } ?: return null
            if(!sameText(challenge,Base64.getUrlEncoder().withoutPadding().encodeToString(AssistantAccess.digest(verifier)))) return null
        }
        if(refresh) c.update("""INSERT INTO assistant_mcp_spent_refresh(fingerprint,coach_id,connection_id,expires_ms)
            SELECT refresh_hash,coach_id,id,created_ms+2592000000 FROM assistant_mcp_connection WHERE coach_id=? AND id=?""",owner,id)
        val token=mcpKey()
        val renew=mcpKey()
        c.update("""UPDATE assistant_mcp_connection SET access_hash=?,refresh_hash=?,code_hash=NULL,access_until=?
            WHERE coach_id=? AND id=?""",mcpHash(token),mcpHash(renew),now()+900_000,owner,id)
        return buildJsonObject {
            put("access_token",token); put("token_type","Bearer"); put("expires_in",900)
            put("refresh_token",renew); put("scope",scope)
        }
    }
}

internal fun Route.mcpAuth(db:Database,a:McpAccess,batches:McpBatches) {
    val origin=a.access.origin
    val limit=RateLimit(40,a.now)
    val scopes=JsonArray(listOf(JsonPrimitive("read"),JsonPrimitive("work")))
    if(a.config.hosted) mcpRegistration(db,a)
    for(path in listOf("/.well-known/oauth-protected-resource/mcp","/.well-known/oauth-protected-resource")) get(path) {
        call.respondJson(buildJsonObject {
            put("resource",a.resource); putJsonArray("authorization_servers"){add(origin)}
            put("scopes_supported",scopes)
        })
    }
    get("/.well-known/oauth-authorization-server") {
        call.respondJson(buildJsonObject {
            put("issuer",origin); put("authorization_endpoint",origin+MCP_ADMIN+"/authorize")
            put("token_endpoint","$origin/mcp/token"); put("revocation_endpoint","$origin/mcp/revoke")
            putJsonArray("response_types_supported"){add("code")}
            putJsonArray("grant_types_supported"){add("authorization_code");add("refresh_token")}
            put("authorization_response_iss_parameter_supported",true)
            if(a.config.hosted) put("registration_endpoint","$origin/mcp/register")
            putJsonArray("token_endpoint_auth_methods_supported"){
                add("none")
                if(a.config.hosted){add("client_secret_post");add("client_secret_basic")}
            }
            putJsonArray("code_challenge_methods_supported"){add("S256")}
            put("scopes_supported",scopes)
        })
    }
    get("$MCP_ADMIN/authorize") {
        call.mcpHeaders(authorization=true)
        if(!limit.allow("consent")) return@get call.respond(HttpStatusCode.TooManyRequests)
        val q=call.request.queryParameters
        val view=db.tx { c ->
            val session=a.admin(c,call) ?: return@tx null
            val p=a.policy(c) ?: return@tx null
            val client=a.resolve(c,q["client_id"]) ?: return@tx null
            val request=a.consent(client,session,p,q) ?: return@tx null
            Triple(session.csrf,request,p.linkedResult && q["scope"]?.split(" ")?.contains("work")!=false) to client.name
        }
        call.respondHtml {
            mcpPage("Подключить помощника") {
                if(view==null) {
                    p { +"Проверьте параметры подключения и разрешение помощника. Войдите в админку владельца, затем обновите эту страницу." }
                    a(href="/admin",target="_blank"){+"Войти в админку"}
                    p { a(href="$MCP_ADMIN/authorize?"+q.formUrlEncode()){+"Продолжить подключение"} }
                    return@mcpPage
                }
                val (approval,label)=view
                h2 { +label }
                p { +("Возврат в "+q["redirect_uri"]) }
                p { +"Чтение расписания, сводки посещаемости, соревнований, имён участников, годов рождения и результатов. Подключайте только доверенный сервис." }
                p { +"Рабочий доступ позволяет предложить импорт в существующие старты и при наличии права переноса передвинуть разовую персональную тренировку в пределах дня. Каждая операция требует отдельного подтверждения здесь. Отключение в /admin/mcp." }
                form(action="$MCP_ADMIN/authorize",method=FormMethod.post) {
                    hiddenValue("csrf",approval.first);hiddenValue("request",approval.second)
                    button(name="scope"){value="read";+"Только чтение"}
                    if(approval.third) button(name="scope"){value="work";+"Рабочий доступ"}
                    button(name="scope"){value="deny";+"Отказать"}
                }
            }
        }
    }
    post("$MCP_ADMIN/authorize") {
        call.mcpHeaders(authorization=true)
        if(call.request.headers["Origin"]!=origin) return@post call.respond(HttpStatusCode.Forbidden)
        val f=call.receiveParameters()
        val redirect=db.tx { c ->
            val session=a.admin(c,call) ?: return@tx null
            if(!f.singleFields() || !sameText(session.csrf,f["csrf"])) return@tx null
            a.approve(c,session,f)
        } ?: return@post call.respond(HttpStatusCode.Forbidden)
        call.response.header(HttpHeaders.Location,redirect)
        call.respond(HttpStatusCode.SeeOther)
    }
    post("/mcp/token") {
        call.mcpHeaders()
        if(!limit.allow("token")) return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters()
        val result=db.tx { a.exchange(it,f,batches,call.request.headers[HttpHeaders.Authorization]) }
        if(result==null) call.respondJson(buildJsonObject{put("error","invalid_grant")},HttpStatusCode.BadRequest)
        else call.respondJson(result)
    }
    post("/mcp/revoke") {
        call.mcpHeaders()
        if(!limit.allow("revoke")) return@post call.respond(HttpStatusCode.TooManyRequests)
        val f=call.receiveParameters()
        val token=f["token"]?.takeIf(AssistantAccess.KEY::matches)
        if(token!=null && f.singleFields()) db.tx { c ->
            a.policy(c)
            val client=a.clientAuth(c,f,call.request.headers[HttpHeaders.Authorization]) ?: return@tx
            val id=c.queryOne("""SELECT id FROM assistant_mcp_connection WHERE coach_id=? AND client_id=? AND
                (access_hash=? OR refresh_hash=?)""",a.owner,client.id,mcpHash(token),mcpHash(token)){it.getString(1)}
            if(id!=null) batches.revoke(c,id)
        }
        call.respond(HttpStatusCode.OK)
    }
}
