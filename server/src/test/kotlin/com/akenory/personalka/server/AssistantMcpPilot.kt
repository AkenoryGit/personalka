package com.akenory.personalka.server

import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing
import kotlinx.serialization.json.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Base64
import kotlin.test.*

internal val pilotConfig = requireNotNull(McpClientConfig.fromEnv(mapOf(
    "TRENER_ASSISTANT_MCP" to "owner-pilot","TRENER_MCP_CLIENT_ID" to "fixture",
    "TRENER_MCP_REDIRECT_URI" to "https://agent.example.test/callback"
)))

private val ok=HttpStatusCode.OK
private val denied=HttpStatusCode.Forbidden
private suspend fun HttpResponse.json():JsonObject {
    assertEquals(ok,status)
    return Json.parseToJsonElement(bodyAsText()).jsonObject
}
private fun hidden(html:String,name:String)=requireNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]

internal suspend fun runMcpBatch(db:Database,auth:Auth,a:AssistantAccess,stage:AssistantLinkedCompetitionResultCreateStage,
    http:HttpClient,other:String,now:()->Long,interrupt:suspend ()->Unit,advance:suspend ()->String?,
    tick:(Long)->Unit,move:suspend ()->String?,editOffline:suspend ()->Unit,refresh:suspend ()->Unit) {
    val sessions=AdminSessions(auth.accounts)
    val (cookie,foreign)=db.tx { sessions.open(it,a.coachId) to sessions.open(it,other) }
    val origin=a.origin
    val resource="$origin/mcp"
    val authPath="/admin/mcp/authorize"
    suspend fun page(path:String,admin:String=cookie)=http.get(path){header(HttpHeaders.Cookie,"adm=$admin")}
    suspend fun form(path:String,body:Parameters,admin:String=cookie,source:String=origin)=http.submitForm(path,body) {
        header(HttpHeaders.Cookie,"adm=$admin");header("Origin",source)
    }
    val verifier="a".repeat(55)
    val challenge=Base64.getUrlEncoder().withoutPadding().encodeToString(AssistantAccess.digest(verifier))
    fun params(redirect:String=pilotConfig.redirect)=parameters {
        append("client_id","fixture");append("response_type","code");append("code_challenge",challenge)
        append("code_challenge_method","S256");append("redirect_uri",redirect)
        append("resource",resource);append("state","fixture-state")
    }
    suspend fun token(code:String,proof:String=verifier,res:String=resource)=http.submitForm("/mcp/token",parameters {
        append("client_id","fixture");append("grant_type","authorization_code");append("code_verifier",proof)
        append("redirect_uri",pilotConfig.redirect);append("resource",res);append("code",code)
    })
    suspend fun login(scope:String):JsonObject {
        val html=page(authPath+"?"+params().formUrlEncode()).bodyAsText()
        val f=parameters {
            append("csrf",hidden(html,"csrf"));append("request",hidden(html,"request"));append("scope",scope)
        }
        assertEquals(denied,form(authPath,f,foreign).status)
        assertEquals(denied,form(authPath,f,source="https://invalid.test").status)
        val response=form(authPath,f)
        assertEquals(HttpStatusCode.SeeOther,response.status)
        val redirect=Url(response.headers[HttpHeaders.Location]!!)
        assertEquals("fixture-state",redirect.parameters["state"])
        val code=redirect.parameters["code"]!!
        assertEquals(HttpStatusCode.BadRequest,token(code,"x".repeat(55)).status)
        assertEquals(HttpStatusCode.BadRequest,token(code,res="https://other.invalid/mcp").status)
        val result=token(code).json()
        assertEquals(HttpStatusCode.BadRequest,token(code).status)
        return result
    }
    assertEquals(resource,http.get("/.well-known/oauth-protected-resource/mcp").json().text("resource"))
    assertEquals(denied,page("/admin/mcp",foreign).status)
    assertFalse("name=\"request\"" in page(authPath+"?"+params("https://other.invalid/cb").formUrlEncode()).bodyAsText())
    assertEquals(HttpStatusCode.Unauthorized,http.post("/mcp").status)
    val ro=login("read")
    var bearer=ro.text("access_token")
    suspend fun rpc(name:String,q:JsonObject=JsonObject(emptyMap()),key:String=bearer,source:String=origin)=http.post("/mcp") {
        bearerAuth(key); header("Origin",source); header("MCP-Protocol-Version","2025-11-25")
        header(HttpHeaders.Accept,"application/json, text/event-stream")
        val body=buildJsonObject {
            put("id",1);put("jsonrpc","2.0");put("method",if(name=="list") "tools/list" else "tools/call")
            if(name!="list") putJsonObject("params"){put("name",name);put("arguments",q)}
        }
        setBody(TextContent(body.toString(),ContentType.Application.Json))
    }
    suspend fun tool(name:String,q:JsonObject):JsonObject {
        val reply=rpc(name,q).json()
        return reply.getValue("result").jsonObject.getValue("structuredContent").jsonObject
    }
    assertFalse("results_preview" in rpc("list").bodyAsText())
    assertTrue("error" in rpc("results_preview").json())
    assertEquals(denied,rpc("list",source="https://other.invalid").status)
    assertTrue("error" in rpc("delete_client").json())
    assertTrue("error" in rpc("competition_search",buildJsonObject{put("date","2025-09-10");put("coach_id",other)}).json())
    val date=buildJsonObject{put("date","2025-09-10")}
    db.tx{ c->
        c.update("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
            SELECT ?,entity,'unrelated-meet',version,updated_at,device_id,
              data || '{"name":"Unrelated","id":"unrelated-meet"}'::jsonb,nextval('sync_seq'),?
            FROM sync_row WHERE owner=? AND entity='competition'""",other,other,a.coachId)
    }
    val meet=tool("competition_search",date).getValue("events").jsonArray.single().jsonObject
    val roster=tool("competition_roster",meet).getValue("starts").jsonArray.map{it.jsonObject}
    assertEquals(3,roster.size)
    assertEquals(2,roster.map{it.text("client_id")}.distinct().size)
    val alien=JsonObject(meet+mapOf("competition_id" to JsonPrimitive("unrelated-meet"),"event_name" to JsonPrimitive("Unrelated")))
    assertEquals("EVENT_NOT_FOUND",tool("competition_roster",alien).text("error"))
    suspend fun rotate(work:JsonObject)=http.submitForm("/mcp/token",parameters {
        append("client_id","fixture");append("resource",resource);append("grant_type","refresh_token")
        append("refresh_token",work.text("refresh_token"))
    })
    suspend fun verifyRotation() {
        val replay=login("work")
        val renewed=rotate(replay).json()
        assertEquals(HttpStatusCode.Unauthorized,rpc("list",key=replay.text("access_token")).status)
        assertEquals(ok,rpc("list",key=renewed.text("access_token")).status)
        assertEquals(HttpStatusCode.BadRequest,rotate(replay).status)
        assertEquals(HttpStatusCode.Unauthorized,rpc("list",key=renewed.text("access_token")).status)
        assertEquals(HttpStatusCode.BadRequest,rotate(renewed).status)
    }
    verifyRotation()
    bearer=rotate(login("work")).json().text("access_token")
    fun item(style:String,time:Int,kind:String="INDIVIDUAL")=buildJsonObject {
        val start=roster.single{it.text("style")==style}
        for(k in listOf("client_id","start_id","style","name","distance_m")) put(k,start.getValue(k))
        put("kind",kind);put("time_cs",time)
    }
    val back=item("BACKSTROKE",3721)
    val free=item("FREESTYLE",3801)
    val fly=item("BUTTERFLY",3911)
    fun batch(key:String,vararg rows:JsonObject)=buildJsonObject {
        meet.forEach{(k,v)->put(k,v)};put("request_key",key);put("rows",JsonArray(rows.toList()))
    }
    fun ref(output:JsonObject)=buildJsonObject{put("batch_id",output.text("batch_id"))}
    fun states(output:JsonObject)=output.getValue("rows").jsonArray.map{it.jsonObject.text("outcome")}
    suspend fun status(output:JsonObject)=tool("results_status",ref(output))
    suspend fun approve(output:JsonObject,action:String="submit"):HttpStatusCode {
        val id=output.text("batch_id")
        val path="/admin/mcp/review?batch=$id"
        assertEquals(denied,page(path,foreign).status)
        val html=page(path).bodyAsText()
        assertTrue("Synthetic Athlete" in html && "Подтвердить" in html)
        fun fields(csrf:String)=parameters {append("action",action);append("csrf",csrf);append("batch",id)}
        assertEquals(denied,form("/admin/mcp",fields("bad")).status)
        val f=fields(hidden(html,"csrf"))
        assertEquals(denied,form("/admin/mcp",f,foreign).status)
        val responses=coroutineScope {
            List(2){async { form("/admin/mcp",f).status }}.map{it.await()}
        }
        assertEquals(1,responses.count{it==denied})
        return responses.single{it!=denied}
    }
    suspend fun validateImport() {
        val invalid=JsonObject(back+("time_cs" to JsonPrimitive("37.21")))
        assertTrue("error" in rpc("results_preview",batch("bad",invalid)).json())
        val wrong=JsonObject(back+("client_id" to JsonPrimitive(other)))
        val skipped=tool("results_preview",batch("skipped",back,back,wrong,item("FREESTYLE",1,"DQ"),
            item("BUTTERFLY",1,"DNS"),item("BACKSTROKE",1,"RELAY"),item("BACKSTROKE",1,"EXCLUDED")))
        assertEquals(listOf("CONFLICT","CONFLICT","CONFLICT","DQ","DNS","RELAY","EXCLUDED"),states(skipped))
        assertEquals(listOf("DUPLICATE","DUPLICATE"),states(tool("results_preview",batch("duplicate",back,back))))
        assertEquals(listOf("MISSING"),states(tool("results_preview",batch("unknown",wrong))))
        val unresolved=JsonObject(back - "client_id" - "start_id")
        assertEquals(listOf("MISSING"),states(tool("results_preview",batch("missing",unresolved))))
        val badYear=JsonObject(back+("birth_year" to JsonPrimitive(2013)))
        assertEquals(listOf("CONFLICT"),states(tool("results_preview",batch("year",badYear))))
        val unknownField=JsonObject(back+("place" to JsonPrimitive(1)))
        assertTrue("error" in rpc("results_preview",batch("rank",unknownField)).json())
        val expired=tool("results_preview",batch("expire",free))
        tick(301_000)
        assertEquals("EXPIRED",status(expired).text("state"))
        val cancelled=tool("results_preview",batch("cancel",back))
        assertEquals("CANCELLED",tool("results_cancel",ref(cancelled)).text("state"))
        assertEquals(denied,page("/admin/mcp/review?batch="+cancelled.text("batch_id")).status)
    }
    validateImport()
    suspend fun withdrawBeforePickup() {
        val timed=tool("results_preview",batch("delayed-timeout",back))
        assertEquals(ok,approve(timed,"defer"))
        db.tx { it.update("UPDATE assistant_mcp_batch SET deadline_ms=? WHERE id=?",now()-1,timed.text("batch_id")) }
        assertEquals(listOf("EXPIRED"),states(status(timed)))
        val waiting=tool("results_preview",batch("delayed-cancel",back))
        assertEquals(ok,approve(waiting,"defer"))
        assertEquals(listOf("WAITING"),states(status(waiting)))
        assertEquals(listOf("CANCELLED"),states(tool("results_cancel",ref(waiting))))
        assertNull(advance())
        val queued=tool("results_preview",batch("withdraw",back,free))
        assertEquals(ok,approve(queued))
        val id=queued.text("batch_id")
        val path="/admin/mcp/status?batch=$id"
        assertEquals(denied,page(path,foreign).status)
        val html=page(path).bodyAsText()
        assertTrue("Снять оставшиеся" in html)
        assertEquals(ok,form("/admin/mcp",parameters {
            append("csrf",hidden(html,"csrf"));append("action","withdraw");append("batch",id)
        }).status)
        assertEquals(listOf("REVOKED","REVOKED"),states(status(queued)))
        assertNull(advance())
    }
    withdrawBeforePickup()
    val body=batch("import",back,free,fly)
    val realSdk=System.getenv("PERSONALKA_MCP_SDK_TEST")=="1"
    val preview=if(realSdk) sdk(db,auth,a,stage,now,bearer,"results_preview",body) else tool("results_preview",body)
    assertEquals(listOf("MATCHED","MATCHED","MATCHED"),states(preview))
    assertEquals(preview,tool("results_preview",body))
    assertEquals(preview,tool("results_preview",JsonObject(body.entries.reversed().associate{it.toPair()})))
    suspend fun checkIsolation() {
        val second=login("work")
        assertTrue("UNKNOWN_BATCH" in rpc("results_status",ref(preview),second.text("access_token")).bodyAsText())
        val disconnect=http.submitForm("/mcp/revoke",parameters {
            append("client_id","fixture");append("token",second.text("access_token"))
        })
        assertEquals(ok,disconnect.status)
        assertEquals(HttpStatusCode.Unauthorized,rpc("list",key=second.text("access_token")).status)
        // An unready second installation blocks a previously valid confirmation.
        val extra=db.tx { c -> auth.accounts.openSession(c,a.coachId,"Offline synthetic device") }
        assertEquals(JsonPrimitive(false),status(preview)["all_devices_ready"])
        val csrf=hidden(page("/admin/mcp").bodyAsText(),"csrf")
        assertEquals(denied,form("/admin/mcp",parameters {
            append("csrf",csrf);append("action","submit");append("batch",preview.text("batch_id"))
        }).status)
        db.tx { c -> assertTrue(auth.accounts.closeSession(c,a.coachId,auth.accounts.session(c,extra)!!.second)) }
        assertEquals(JsonPrimitive(true),status(preview)["all_devices_ready"])
    }
    checkIsolation()
    assertEquals("KEY_CONFLICT",tool("results_preview",batch("import",back)).text("error"))
    assertNull(advance())
    // No fresh phone heartbeat. Owner approves a sealed proposal only, then leaves.
    db.tx{it.update("UPDATE assistant_linked_result_device_ready_proof SET reported_at=now()-interval '2 hours' WHERE coach_id=?",a.coachId)}
    assertEquals(JsonPrimitive(false),status(preview)["all_devices_ready"])
    assertEquals(ok,approve(preview,"defer"))
    tick(480_000)
    assertEquals(listOf("WAITING","WAITING","WAITING"),states(status(preview)))
    assertEquals(0,db.tx{c->c.queryOne("SELECT count(*) FROM assistant_linked_result_create_intent WHERE state='QUEUED'"){it.getInt(1)}})
    editOffline()
    // The next mobile cycle uploads the offline edit, refreshes readiness and picks up only the unchanged rows.
    assertFailsWith<IllegalStateException>{ interrupt() }
    val partial=states(status(preview))
    assertEquals("CONFLICT",partial.last())
    assertEquals(setOf("COMMITTED","QUEUED"),partial.take(2).toSet())
    assertEquals("ACKNOWLEDGED",advance())
    assertEquals("ACKNOWLEDGED",advance())
    val end=if(realSdk) sdk(db,auth,a,stage,now,bearer,"results_status",ref(preview)) else status(preview)
    assertEquals(listOf("ACKNOWLEDGED","ACKNOWLEDGED","CONFLICT"),states(end))
    assertEquals(2,end.getValue("rows").jsonArray.count{"receipt" in it.jsonObject})
    assertEquals(end,tool("results_preview",body))
    refresh()
    val changed=item("BACKSTROKE",3722)
    assertEquals(listOf("CONFLICT"),states(tool("results_preview",batch("not-overwrite",changed))))
    val retry=tool("results_preview",batch("retry",back,free,fly))
    assertEquals(listOf("ALREADY_PRESENT","ALREADY_PRESENT","MATCHED"),states(retry))
    assertEquals(ok,approve(retry))
    assertEquals("ACKNOWLEDGED",advance())
    assertNull(advance())
    assertEquals(listOf("ALREADY_PRESENT","ALREADY_PRESENT","ACKNOWLEDGED"),states(status(retry)))
    assertEquals(3,db.tx{it.queryOne("SELECT count(*) FROM assistant_linked_result_create_intent WHERE state='ACKNOWLEDGED' AND payload_cipher IS NULL"){r->r.getInt(1)}})
    assertEquals(0,db.tx{it.queryOne("SELECT count(*) FROM sync_row WHERE owner=? AND entity='result'",other){r->r.getInt(1)}})
    refresh()
    suspend fun exerciseMoves() {
        val days=buildJsonObject{put("from","2025-09-12");put("to","2025-09-12")}
        assertEquals(1,tool("attendance_summary",days).number("EXPECTED"))
        suspend fun lesson()=tool("schedule_read",days).getValue("slots").jsonArray.single().jsonObject
        val original=lesson()
        fun transfer(key:String,slot:JsonObject=original,start:String="2025-09-12T17:00")=buildJsonObject {
            put("request_key",key);put("training_id",slot.text("training_id"));put("source_seq",slot.text("source_seq"))
            put("old_start",slot.text("start"));put("new_start",start)
        }
        assertEquals(listOf("CONFLICT"),states(tool("move_preview",transfer("other-day",start="2025-09-13T17:00"))))
        val draft=tool("move_preview",transfer("move"))
        assertEquals(listOf("MATCHED"),states(draft))
        assertEquals(ok,approve(draft))
        assertEquals("ACKNOWLEDGED",move())
        assertEquals(listOf("ACKNOWLEDGED"),states(status(draft)))
        assertEquals("2025-09-12T17:00",lesson().text("start"))
        assertEquals(listOf("CONFLICT"),states(tool("move_preview",transfer("stale"))))
        refresh()
        val undo=tool("move_preview",transfer("undo",lesson(),original.text("start")))
        assertEquals(listOf("MATCHED"),states(undo))
        assertEquals(ok,approve(undo))
        assertEquals("ACKNOWLEDGED",move())
        assertEquals(original.text("start"),lesson().text("start"))
        refresh()
        val last=tool("move_preview",transfer("revoke",lesson()))
        assertEquals(listOf("MATCHED"),states(last))
        assertEquals(ok,approve(last))
        val adminPage=page("/admin/mcp").bodyAsText()
        assertEquals(ok,form("/admin/mcp",parameters{append("csrf",hidden(adminPage,"csrf"));append("action","stop")}).status)
        assertNull(move())
        val audit=page("/admin/mcp/status?batch="+preview.text("batch_id")).bodyAsText()
        assertTrue("подтверждено телефоном" in audit && "Расхождение" in audit)
        assertEquals("REVOKED",db.tx{c->c.queryOne("SELECT state FROM assistant_move_write_intent WHERE coach_id=? ORDER BY canonical_seq NULLS FIRST LIMIT 1",a.coachId){it.getString(1)}})
        assertEquals(HttpStatusCode.Unauthorized,rpc("list").status)
        assertEquals(HttpStatusCode.Unauthorized,rpc("list",key=ro.text("access_token")).status)
    }
    exerciseMoves()

}

/** A fresh real Netty process boundary for each SDK call. No server-local preview/session cache. */
private suspend fun sdk(db:Database,auth:Auth,a:AssistantAccess,stage:AssistantLinkedCompetitionResultCreateStage,
                        now:()->Long,bearer:String,tool:String,input:JsonObject):JsonObject {
    val server=embeddedServer(Netty,host="127.0.0.1",port=0) {
        routing { assistantMcp(db,auth,a,now,pilotConfig,stage) }
    }.start(wait=false)
    try {
        val port=server.engine.resolvedConnectors().single().port
        val process=ProcessBuilder("python3","src/test/python/mcp_pilot.py")
            .redirectError(ProcessBuilder.Redirect.INHERIT).start()
        process.outputStream.bufferedWriter().use { out ->
            out.write(buildJsonObject {
                put("port",port);put("token",bearer);put("tool",tool);put("input",input)
            }.toString())
        }
        if(!process.waitFor(30,java.util.concurrent.TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("MCP SDK timeout")
        }
        check(process.exitValue()==0) {"MCP SDK failure"}
        return Json.parseToJsonElement(process.inputStream.bufferedReader().readText()).jsonObject
    } finally { server.stop(100,1000) }
}
