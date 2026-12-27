package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.sql.Connection
import kotlin.test.*

/** Real Ktor browser and admin form proof, synthetic store only until concrete queue integration.
 * Local disposable schema column mirrors the future V28 migration; no production route/migration is registered. */
class AssistantCompetitionResultBrowserProofTest{
    @Test fun exactFormSeparateOwnerGrantRevisionAndReadOnlyStatus()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val other="0193a1b2-0000-7000-8000-00000000000b"
        val origin="https://assistant.example.test"
        val now=ClubTime.toMillis(LocalDateTime(2025,9,11,15,0))
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val grants=AssistantGrants(access,{now})
        val adminSessions=AdminSessions(auth.accounts)
        val adminTokens=database.tx{c->
            // Only synthetic disposable test schema; central integration owns V28.
            c.update("ALTER TABLE assistant_grant ADD COLUMN IF NOT EXISTS result_competition_create BOOLEAN NOT NULL DEFAULT false")
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
            assertTrue(grants.save(c,auth.accounts,0,true,true))
            assertTrue(grants.saveWriteScopes(c,auth.accounts,1,true,true){true})
            assertFalse(grants.status(c,auth.accounts).competitionResult)
            listOf(adminSessions.open(c,owner),adminSessions.open(c,other))
        }
        var ready=false
        var previewCalls=0
        var creates=0
        var probes=0
        var accepted:AssistantCompetitionResultBrowserView?=null
        var acceptedKey:String?=null
        var acceptedRevision:Long?=null
        var queued=false
        var state="QUEUED"
        val store=object:AssistantCompetitionResultBrowserStore{
            override fun browserCsrf(c:Connection,key:String?):String?{
                val st=grants.status(c,auth.accounts)
                return if(st.competitionResult&&st.eligible&&ready)grants.csrf(c,auth.accounts,key)else null
            }
            override fun previewBrowser(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserView?{
                assertTrue(c.isReadOnly)
                if(!sameText(browserCsrf(c,key),csrf)||exactName!="Fixture Unique")return null
                previewCalls++
                val v=AssistantCompetitionResultBrowserView("fixture-command","Fixture Unique <tag>",date,event,timeCs,title,"a".repeat(43))
                accepted=v;acceptedKey=key;acceptedRevision=grants.status(c,auth.accounts).revision
                return v
            }
            private fun same(c:Connection,key:String,csrf:String?,id:String,secret:String)=
                sameText(browserCsrf(c,key),csrf)&&acceptedKey==key&&acceptedRevision==grants.status(c,auth.accounts).revision&&accepted?.commandId==id&&accepted?.secret==secret
            override fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
                assertFalse(c.isReadOnly)
                if(!same(c,key,csrf,id,secret))return null
                if(!queued){queued=true;creates++}
                return state
            }
            override fun browserStatus(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
                assertTrue(c.isReadOnly)
                probes++
                return state.takeIf{queued&&same(c,key,csrf,id,secret)}
            }
        }
        application{routing{
            assistantCompetitionResultGrantProof(database,auth,access,{now}){ready}
            assistantCompetitionResultBrowserProof(database,access,{now},store)
        }}
        val client=createClient{followRedirects=false}
        val ownAdmin="adm="+adminTokens[0];val foreignAdmin="adm="+adminTokens[1]
        val adminPath="/admin/coaches/"+owner+RESULT_SCOPE_SUFFIX
        val adminCsrf=database.tx{c->assertNotNull(adminSessions.find(c,adminTokens[0])).csrf}
        suspend fun grantStatus()=database.tx{grants.status(it,auth.accounts)}
        suspend fun grant(revision:Long,enable:Boolean=true,cookie:String=ownAdmin,csrf:String=adminCsrf,src:String=origin,path:String=adminPath)=
            client.submitForm(path,parameters{
                append("csrf",csrf);append("revision",revision.toString())
                if(enable)append("result_competition_create","on")
            }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
        val before=grantStatus()
        assertTrue(before.move&&before.diary);assertFalse(before.competitionResult)
        val oldBrowser=database.tx{c->assertNotNull(grants.open(c,auth.accounts,"a@example.test",before.revision))}
        val grantRev=grantStatus().revision
        assertEquals(HttpStatusCode.Forbidden,client.get(adminPath){header(HttpHeaders.Cookie,foreignAdmin)}.status)
        assertEquals(HttpStatusCode.Forbidden,client.get("/admin/coaches/"+other+RESULT_SCOPE_SUFFIX){header(HttpHeaders.Cookie,ownAdmin)}.status)
        val unready=client.get(adminPath){header(HttpHeaders.Cookie,ownAdmin)}
        assertEquals(HttpStatusCode.OK,unready.status);assertFalse("name=\"result_competition_create\"" in unready.bodyAsText())
        assertEquals(HttpStatusCode.Forbidden,grant(grantRev).status)
        assertEquals(HttpStatusCode.Forbidden,client.get(RESULT_BROWSER_ROOT){header(HttpHeaders.Cookie,"assistant_device="+oldBrowser)}.status)
        ready=true
        assertEquals(HttpStatusCode.Forbidden,grant(grantRev,src="https://wrong.example.test").status)
        assertEquals(HttpStatusCode.Forbidden,grant(grantRev,cookie=foreignAdmin).status)
        assertEquals(HttpStatusCode.Forbidden,grant(grantRev,csrf="invalid").status)
        val capable=client.get(adminPath){header(HttpHeaders.Cookie,ownAdmin)}
        assertEquals(HttpStatusCode.OK,capable.status);assertTrue("name=\"result_competition_create\"" in capable.bodyAsText())
        assertEquals(HttpStatusCode.SeeOther,grant(grantRev).status)
        assertEquals(HttpStatusCode.Forbidden,grant(grantRev).status) // stale admin form
        val enabled=grantStatus()
        assertTrue(enabled.competitionResult&&enabled.move&&enabled.diary&&enabled.scheduleRead)
        assertEquals(grantRev+1,enabled.revision)
        assertNull(database.tx{c->grants.csrf(c,auth.accounts,oldBrowser)})
        val key=database.tx{c->assertNotNull(grants.open(c,auth.accounts,"a@example.test",enabled.revision))}
        val cookie="assistant_device="+key
        val csrf=database.tx{c->assertNotNull(grants.csrf(c,auth.accounts,key))}
        val page=client.get(RESULT_BROWSER_ROOT){header(HttpHeaders.Cookie,cookie)}
        assertEquals(HttpStatusCode.OK,page.status)
        assertTrue(page.headers[HttpHeaders.CacheControl]?.contains("no-store")==true)
        assertEquals("same-origin",page.headers["Referrer-Policy"])
        assertTrue(page.headers["Content-Security-Policy"]?.contains("frame-ancestors 'none'")==true)
        assertFalse("Fixture Unique" in page.bodyAsText())
        val draft=mapOf("csrf" to csrf,"client_name" to "Fixture Unique","day" to "2025-09-10","style" to "BACKSTROKE",
            "distance_m" to "50","pool_m" to "25","time_cs" to "3721","event_name" to "Fixture meet <tag>")
        suspend fun preview(override:Map<String,String> = emptyMap(),src:String=origin,withDuplicate:Boolean=false)=
            client.submitForm(RESULT_BROWSER_ROOT+"/preview",parameters{
                for((k,v) in draft+override)append(k,v)
                if(withDuplicate)append("time_cs","1300")
            }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
        assertEquals(HttpStatusCode.Forbidden,preview(src="https://wrong.example.test").status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("event_name" to "")).status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("pool_m" to "33")).status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("style" to "MEDLEY")).status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("day" to "2025-09-12")).status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("time_cs" to "37.21")).status)
        assertEquals(HttpStatusCode.BadRequest,preview(withDuplicate=true).status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("client_id" to "foreign-id")).status)
        assertEquals(HttpStatusCode.Conflict,preview(mapOf("client_name" to "Ambiguous")).status)
        assertEquals(0,previewCalls)
        val pv=preview();assertEquals(HttpStatusCode.OK,pv.status)
        val html=pv.bodyAsText()
        assertTrue("Fixture Unique &lt;tag&gt;" in html&&"Fixture meet &lt;tag&gt;" in html&&"37,21" in html)
        assertFalse("<tag>" in html)
        assertEquals(1,previewCalls);assertEquals(0,creates)
        fun hidden(name:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
        val command=hidden("command");val secret=hidden("preview")
        suspend fun action(path:String,src:String=origin,preview:String=secret,extra:Boolean=false)=
            client.submitForm(RESULT_BROWSER_ROOT+"/"+path,parameters{
                append("csrf",csrf);append("command",command);append("preview",preview)
                if(extra)append("time_cs","1300")
            }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
        assertEquals(HttpStatusCode.Conflict,action("status").status);assertEquals(0,creates);assertEquals(1,probes)
        assertEquals(HttpStatusCode.Forbidden,action("confirm",src="https://wrong.example.test").status)
        assertEquals(HttpStatusCode.BadRequest,action("confirm",extra=true).status)
        assertEquals(HttpStatusCode.Conflict,action("confirm",preview="b".repeat(43)).status)
        val confirmed=action("confirm");assertEquals(HttpStatusCode.OK,confirmed.status)
        assertTrue("Запрос ожидает выбранный телефон" in confirmed.bodyAsText());assertEquals(1,creates)
        assertEquals(HttpStatusCode.OK,action("confirm").status);assertEquals(1,creates)
        state="COMMITTED"
        val saved=action("status");assertTrue("ожидает подтверждение телефона" in saved.bodyAsText());assertEquals(1,creates)
        state="ACKNOWLEDGED"
        assertTrue("Результат сохранён и подтверждён телефоном" in action("status").bodyAsText())
        ready=false
        val rev=grantStatus().revision
        assertEquals(HttpStatusCode.SeeOther,grant(rev,enable=false).status) // revocation works even not ready
        val revoked=grantStatus();assertFalse(revoked.competitionResult);assertTrue(revoked.move&&revoked.diary)
        assertEquals(HttpStatusCode.Forbidden,client.get(RESULT_BROWSER_ROOT){header(HttpHeaders.Cookie,cookie)}.status)
        ready=true
        assertEquals(HttpStatusCode.SeeOther,grant(revoked.revision).status)
        val master=grantStatus()
        database.tx{c->assertTrue(grants.save(c,auth.accounts,master.revision,true,false))}
        val disabled=grantStatus()
        assertFalse(disabled.competitionResult||disabled.move||disabled.diary||disabled.scheduleRead)
    }

    @Test fun linkedPreviewRefusalsAndCanonicalIdentityWithoutMutations()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val origin="https://assistant.example.test"
        val now=ClubTime.toMillis(LocalDateTime(2025,9,11,15,0))
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val auth=Auth(NoMailer,setOf("a@example.test"))
        val grants=AssistantGrants(access,{now})
        val (key,csrf)=database.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",owner,"a@example.test","Fixture")
            assertTrue(grants.save(c,auth.accounts,0,true,true))
            assertTrue(grants.saveCompetitionResultScope(c,auth.accounts,grants.status(c,auth.accounts).revision,true){true})
            val rev=grants.status(c,auth.accounts).revision
            val key=assertNotNull(grants.open(c,auth.accounts,"a@example.test",rev))
            key to assertNotNull(grants.csrf(c,auth.accounts,key))
        }
        var reason:AssistantCompetitionResultBrowserRefusal?=null
        var mismatch=false
        var calls=0
        var writes=0
        var confirmed=false
        var accepted=false
        val fakeStore=object:AssistantCompetitionResultBrowserStore{
            override fun browserCsrf(c:Connection,key:String?)=grants.csrf(c,auth.accounts,key)
            override fun previewBrowser(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserView?=error("composite preview must be used")
            override fun previewOutcome(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserOutcome{
                assertTrue(c.isReadOnly)
                if(!sameText(browserCsrf(c,key),csrf))return AssistantCompetitionResultBrowserOutcome.Denied
                calls++
                reason?.let{return AssistantCompetitionResultBrowserOutcome.Refused(it)}
                accepted=!mismatch
                return AssistantCompetitionResultBrowserOutcome.Prepared(AssistantCompetitionResultBrowserView(
                    "fixture-linked-command","Synthetic Athlete <test>",date,event,timeCs,
                    if(mismatch)"Other canonical title" else "Fixture linked meet <test>","a".repeat(43),AssistantCompetitionResultBrowserKind.LINKED_START))
            }
            override fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
                assertFalse(c.isReadOnly)
                if(!accepted||!sameText(browserCsrf(c,key),csrf)||id!="fixture-linked-command"||secret!="a".repeat(43))return null
                if(!confirmed){confirmed=true;writes++}
                return "QUEUED"
            }
            override fun browserStatus(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
                assertTrue(c.isReadOnly)
                return "QUEUED".takeIf{confirmed&&sameText(browserCsrf(c,key),csrf)&&id=="fixture-linked-command"&&secret=="a".repeat(43)}
            }
        }
        application{routing{assistantCompetitionResultBrowserProof(database,access,{now},fakeStore)}}
        val browser=createClient{followRedirects=false}
        val cookie="assistant_device="+key
        val draft=mapOf("csrf" to csrf,"client_name" to "Synthetic Athlete","day" to "2025-09-10","style" to "BACKSTROKE",
            "distance_m" to "50","pool_m" to "25","time_cs" to "3721","event_name" to "Fixture linked meet <test>")
        suspend fun preview(override:Map<String,String> = emptyMap(),src:String=origin,authCookie:String=cookie)=
            browser.submitForm(RESULT_BROWSER_ROOT+"/preview",parameters{
                for((k,v) in draft+override)append(k,v)
            }){header(HttpHeaders.Cookie,authCookie);header("Origin",src)}
        assertEquals(HttpStatusCode.Forbidden,preview(mapOf("csrf" to "wrong")).status)
        assertEquals(HttpStatusCode.Forbidden,preview(authCookie="assistant_device="+"b".repeat(43)).status)
        assertEquals(HttpStatusCode.Forbidden,preview(src="null").status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("rank" to "1")).status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("start_id" to "foreign-id")).status)
        assertEquals(HttpStatusCode.BadRequest,preview(mapOf("place" to "1")).status)
        assertEquals(0,calls)
        val reasons=mapOf(
            AssistantCompetitionResultBrowserRefusal.STALE_READINESS to "Готовность устройств устарела",
            AssistantCompetitionResultBrowserRefusal.CLIENT_NOT_FOUND to "Активный клиент с таким точным именем не найден",
            AssistantCompetitionResultBrowserRefusal.CLIENT_AMBIGUOUS to "Несколько ваших активных клиентов",
            AssistantCompetitionResultBrowserRefusal.RESULT_DUPLICATE to "уже существует",
            AssistantCompetitionResultBrowserRefusal.START_AMBIGUOUS to "несколько подходящих стартов",
            AssistantCompetitionResultBrowserRefusal.START_INCONSISTENT to "не согласованы",
            AssistantCompetitionResultBrowserRefusal.LINKED_UNAVAILABLE to "пока недоступна",
            AssistantCompetitionResultBrowserRefusal.LINKED_PERMISSION_REQUIRED to "разрешить отдельное право",
            AssistantCompetitionResultBrowserRefusal.STANDALONE_PERMISSION_REQUIRED to "требуется соответствующее право",
            AssistantCompetitionResultBrowserRefusal.TITLE_CONFLICT to "Название не совпадает",
            AssistantCompetitionResultBrowserRefusal.DATA_CONFLICT to "Не удалось безопасно подготовить"
        )
        for((classification,expected)in reasons){
            reason=classification
            val refused=preview()
            assertEquals(HttpStatusCode.Conflict,refused.status)
            val text=refused.bodyAsText()
            assertTrue(expected in text)
            assertTrue("Ничего не сохранено." in text)
            assertFalse("Synthetic Athlete" in text||"Fixture linked meet" in text||"name=\"command\"" in text)
        }
        assertEquals(reasons.size,calls);assertEquals(0,writes)
        reason=null
        mismatch=true
        val wrongTitle=preview()
        assertEquals(HttpStatusCode.Conflict,wrongTitle.status);assertFalse("Other canonical title" in wrongTitle.bodyAsText())
        mismatch=false
        val prepared=preview()
        assertEquals(HttpStatusCode.OK,prepared.status)
        val html=prepared.bodyAsText()
        assertTrue("Подтвердите результат связанного старта" in html)
        assertTrue("Подтвердить время связанного старта" in html)
        assertTrue("Synthetic Athlete &lt;test&gt;" in html&&"Fixture linked meet &lt;test&gt;" in html&&"37,21" in html)
        assertFalse("<test>" in html||"name=\"start_id\"" in html||"name=\"rank\"" in html)
        assertEquals(0,writes)
        fun hidden(name:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
        suspend fun action(path:String,src:String=origin,extra:Map<String,String> = emptyMap())=
            browser.submitForm(RESULT_BROWSER_ROOT+"/"+path,parameters{
                for((k,v) in mapOf("csrf" to csrf,"command" to hidden("command"),"preview" to hidden("preview"))+extra)append(k,v)
            }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
        assertEquals(HttpStatusCode.Conflict,action("status").status)
        assertEquals(HttpStatusCode.Forbidden,action("confirm",src="null").status)
        assertEquals(HttpStatusCode.BadRequest,action("confirm",extra=mapOf("start_id" to "foreign-id")).status)
        assertEquals(0,writes)
        assertEquals(HttpStatusCode.OK,action("confirm").status)
        assertEquals(HttpStatusCode.OK,action("confirm").status)
        assertEquals(HttpStatusCode.OK,action("status").status)
        assertEquals(1,writes)
    }

    @Test fun linkedAdminGrantIsDistinctAndRevocableWhenReadinessStale()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val other="0193a1b2-0000-7000-8000-00000000000b"
        val origin="https://assistant.example.test"
        val now=ClubTime.toMillis(LocalDateTime(2025,9,11,15,0))
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val grants=AssistantGrants(access,{now})
        val sessions=AdminSessions(auth.accounts)
        val tokens=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",id,email,"Fixture")
            assertTrue(grants.save(c,auth.accounts,0,true,true))
            assertTrue(grants.saveCompetitionResultScope(c,auth.accounts,grants.status(c,auth.accounts).revision,true){true})
            listOf(sessions.open(c,owner),sessions.open(c,other))
        }
        var linked=false
        var ready=false
        var calls=0
        application{routing{
            assistantLinkedCompetitionResultGrantProof(database,auth,access,{now},{ready},{linked}){c,revision,enable->
                assertFalse(c.isReadOnly)
                assertEquals(grants.status(c,auth.accounts).revision,revision)
                linked=enable;calls++;true
            }
        }}
        val browser=createClient{followRedirects=false}
        val own="adm="+tokens[0]
        val foreign="adm="+tokens[1]
        val csrf=database.tx{c->assertNotNull(sessions.find(c,tokens[0])).csrf}
        val revision=database.tx{c->grants.status(c,auth.accounts).revision}
        val path="/admin/coaches/"+owner+LINKED_RESULT_SCOPE_SUFFIX
        suspend fun submit(enable:Boolean=true,cookie:String=own,source:String=origin,csrfField:String=csrf,rev:Long=revision,extra:Map<String,String> = emptyMap())=
            browser.submitForm(path,parameters{
                append("csrf",csrfField);append("revision",rev.toString())
                if(enable)append("result_linked_create","on")
                for((k,v) in extra)append(k,v)
            }){header(HttpHeaders.Cookie,cookie);header("Origin",source)}
        assertEquals(HttpStatusCode.Forbidden,browser.get(path){header(HttpHeaders.Cookie,foreign)}.status)
        assertEquals(HttpStatusCode.Forbidden,browser.get("/admin/coaches/"+other+LINKED_RESULT_SCOPE_SUFFIX){header(HttpHeaders.Cookie,own)}.status)
        val blocked=browser.get(path){header(HttpHeaders.Cookie,own)}
        assertEquals(HttpStatusCode.OK,blocked.status);assertFalse("name=\"result_linked_create\"" in blocked.bodyAsText())
        assertEquals(HttpStatusCode.Forbidden,submit().status)
        ready=true
        assertEquals(HttpStatusCode.Forbidden,submit(cookie=foreign).status)
        assertEquals(HttpStatusCode.Forbidden,submit(source="null").status)
        assertEquals(HttpStatusCode.Forbidden,submit(csrfField="bad").status)
        assertEquals(HttpStatusCode.Forbidden,submit(rev=revision-1).status)
        assertEquals(HttpStatusCode.BadRequest,submit(extra=mapOf("result_competition_create" to "on")).status)
        val form=browser.get(path){header(HttpHeaders.Cookie,own)}.bodyAsText()
        assertTrue("name=\"result_linked_create\"" in form)
        assertTrue("Разрешить запись результата существующего старта (без прав на список/соревнование)" in form)
        assertFalse("name=\"result_competition_create\"" in form)
        assertEquals(0,calls)
        assertEquals(HttpStatusCode.SeeOther,submit().status)
        assertTrue(linked)
        ready=false
        assertTrue("name=\"result_linked_create\"" in browser.get(path){header(HttpHeaders.Cookie,own)}.bodyAsText())
        assertEquals(HttpStatusCode.SeeOther,submit(false).status)
        assertFalse(linked);assertEquals(2,calls)
        assertTrue(database.tx{c->grants.status(c,auth.accounts).competitionResult})
    }

    @Test fun resultRoutesAbsentByDefault()=testApplication{
        val database=Database.connect(TestDb.fresh());application{trener(database)}
        assertEquals(HttpStatusCode.NotFound,client.get(RESULT_BROWSER_ROOT).status)
        assertEquals(HttpStatusCode.NotFound,client.get("/admin/coaches/fixture"+RESULT_SCOPE_SUFFIX).status)
        assertEquals(HttpStatusCode.NotFound,client.get("/admin/coaches/fixture"+LINKED_RESULT_SCOPE_SUFFIX).status)
    }
}
