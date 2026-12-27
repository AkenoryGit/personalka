package com.akenory.personalka.server

import io.ktor.client.request.*
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.*
import java.util.Base64
import kotlin.test.*

/** No production identity, cookie, host or device. Exercise both supported mobile wire versions with MCP live. */
class McpManagedTest {
    private val owner="0193a1b2-0000-7000-8000-00000000000a"
    private val colleague="0193a1b2-0000-7000-8000-00000000000b"
    private val origin="https://assistant.example.test"
    private val resource="$origin/mcp"

    @Test fun dualConsentDoesNotAffectOrdinarySync()=testApplication {
        val db=Database.connect(TestDb.fresh())
        try {
            val now=System.currentTimeMillis()
            val access=assertNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
                "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
            val auth=Auth(NoMailer,setOf("a@example.test"))
            val (cookie,mobile)=db.tx { c ->
                for((id,email) in listOf(owner to "a@example.test",colleague to "b@example.test"))
                    c.update("INSERT INTO coach(id,email,display_name,password_hash,email_confirmed_at) VALUES(?,?,?,'fixture',now())",id,email,"Fixture")
                c.update("INSERT INTO coach_feature(coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",colleague)
                assertTrue(AssistantGrants(access,{now}).save(c,auth.accounts,0,true,true))
                AdminSessions(auth.accounts).open(c,owner) to auth.accounts.openSession(c,colleague,"Existing phone")
            }
            val cohort=assertNotNull(AssistantEnrollmentRequestProof(owner,bindingEnabled=true,workerEnabled=true,cohortEnabled=true).cohort)
            val lease=AssistantInstallationLeaseProof(owner)
            val registry=OwnerProtectedCasProof(owner,lease){now}
            val keys=DiaryPayloadKeys.fixture(ByteArray(32){7})
            val linked=AssistantLinkedCompetitionResultCreateStage(owner,cohort,lease,registry,keys)
            val stage=AssistantCompetitionResultCreateStage(owner,cohort,lease,registry,keys,linked)
            application { trener(db,auth=auth,assistant=access,sync=Sync{now},assistantCompetitionResultStage=stage,
                mcpClient=McpClientConfig.managed()) }
            val http=createClient { followRedirects=false }
            fun hidden(html:String,key:String)=assertNotNull(Regex("""name="$key" value="([^"]+)"""").find(html)).groupValues[1]
            suspend fun html(path:String)=http.get(path){header(HttpHeaders.Cookie,"adm=$cookie")}.bodyAsText()
            suspend fun form(path:String,fields:Parameters)=http.submitForm(path,fields){
                header(HttpHeaders.Cookie,"adm=$cookie");header("Origin",origin)
            }
            suspend fun toggle(provider:McpProvider,action:String) {
                val csrf=hidden(html(MCP_ADMIN),"csrf")
                assertEquals(HttpStatusCode.SeeOther,form(MCP_ADMIN,parameters{
                    append("action",action);append("provider",provider.name);append("csrf",csrf)
                }).status)
            }
            suspend fun register(provider:McpProvider,method:String="none")=http.post("/mcp/register"){
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    putJsonArray("redirect_uris"){provider.callbacks.forEach{add(it)}}
                    put("client_name","untrusted")
                    put("token_endpoint_auth_method",method)
                }.toString())
            }
            val chat=McpProvider.ChatGPT
            val claude=McpProvider.Claude
            assertEquals(HttpStatusCode.BadRequest,register(chat).status)
            assertContains(html("/admin"),"AI-помощники")
            assertFalse("AI-помощники" in html("/admin/coaches/$colleague"))
            assertContains(html("/admin/coaches/$owner"),"assistant-options")
            toggle(chat,"enable")
            assertEquals(HttpStatusCode.BadRequest,register(claude).status)
            toggle(claude,"enable")
            val registered=register(claude,"client_secret_basic")
            assertEquals(HttpStatusCode.Created,registered.status)
            val client=Json.parseToJsonElement(registered.bodyAsText()).jsonObject
            val verifier="v".repeat(50)
            val challenge=Base64.getUrlEncoder().withoutPadding().encodeToString(AssistantAccess.digest(verifier))
            suspend fun connect(id:String,redirect:String,secret:String?=null):String {
                val q=parameters {
                    append("state","test state");append("redirect_uri",redirect);append("client_id",id);append("resource",resource)
                    append("response_type","code");append("code_challenge",challenge);append("code_challenge_method","S256")
                }
                val path="$MCP_ADMIN/authorize"
                val page=html(path+"?"+q.formUrlEncode())
                assertFalse("untrusted" in page)
                assertFalse("Рабочий доступ</button>" in page)
                val response=form(path,parameters{
                    append("request",hidden(page,"request"));append("csrf",hidden(page,"csrf"));append("scope","read")
                })
                val callback=Url(assertNotNull(response.headers[HttpHeaders.Location]))
                assertEquals(origin,callback.parameters["iss"])
                assertEquals("test state",callback.parameters["state"])
                suspend fun exchange(s:String?,target:String)=http.submitForm("/mcp/token",parameters{
                    append("code",assertNotNull(callback.parameters["code"]));append("code_verifier",verifier)
                    append("resource",target);append("redirect_uri",redirect);append("grant_type","authorization_code")
                    if(s==null) append("client_id",id)
                }) { if(s!=null) basicAuth(id,s) }
                assertEquals(HttpStatusCode.BadRequest,exchange(secret,"$resource/other").status)
                if(secret!=null) assertEquals(HttpStatusCode.BadRequest,exchange("wrong",resource).status)
                val tokens=exchange(secret,resource)
                assertEquals(HttpStatusCode.OK,tokens.status)
                return Json.parseToJsonElement(tokens.bodyAsText()).jsonObject.text("access_token")
            }
            val a=connect(chat.metadata,chat.callbacks.first())
            val b=connect(client.text("client_id"),claude.callbacks.last(),client.text("client_secret"))
            suspend fun schedule(token:String)=http.post("/mcp"){
                bearerAuth(token);contentType(ContentType.Application.Json)
                setBody("""{"jsonrpc":"2.0","id":9,"method":"tools/call","params":{"name":"schedule_read","arguments":{"from":"2026-03-01","to":"2026-03-01"}}}""")
            }
            suspend fun ordinary(schema:Int,version:Int) {
                val device="0193a1b2-1111-7000-8000-000000000001"
                val id="0193a1b2-2222-7000-8000-000000000002"
                val push=http.post("/api/v1/sync/push"){
                    bearerAuth(mobile);contentType(ContentType.Application.Json)
                    setBody("""{"schema_version":$schema,"device_id":"$device","changes":[{"entity":"training","id":"$id","version":$version,"updated_at":${now-10000+version},"deleted_at":null,"data":{"id":"$id","start":"2026-03-01T10:00","durationMin":45,"comment":"own-$version"}}]}""")
                }
                assertEquals(HttpStatusCode.OK,push.status)
                assertContains(push.bodyAsText(),"accepted")
                val pull=http.get("/api/v1/sync/pull?since=0&schema_version=$schema"){bearerAuth(mobile)}
                assertEquals(HttpStatusCode.OK,pull.status)
                assertContains(pull.bodyAsText(),"own-$version")
                assertFalse(id in schedule(b).bodyAsText())
            }
            assertEquals(HttpStatusCode.OK,schedule(a).status)
            assertEquals(HttpStatusCode.OK,schedule(b).status)
            assertEquals(HttpStatusCode.Unauthorized,schedule(mobile).status)
            assertEquals(HttpStatusCode.Unauthorized,http.get("/api/v1/sync/pull?since=0&schema_version=30"){bearerAuth(a)}.status)
            ordinary(29,1)
            toggle(chat,"disable")
            assertEquals(HttpStatusCode.Unauthorized,schedule(a).status)
            assertEquals(HttpStatusCode.OK,schedule(b).status)
            ordinary(30,2)
            toggle(chat,"enable")
            assertEquals(HttpStatusCode.Unauthorized,schedule(a).status)
            toggle(claude,"disable")
            assertEquals(HttpStatusCode.Unauthorized,schedule(b).status)
            ordinary(29,3)
        } finally { db.close() }
    }
}
