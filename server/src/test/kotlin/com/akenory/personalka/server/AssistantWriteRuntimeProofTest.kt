package com.akenory.personalka.server

import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import io.ktor.server.testing.testApplication
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom
import java.util.Base64
import kotlinx.serialization.json.*
import kotlin.test.*

/** Real admin profile: default closed, exact owner, explicit scoped mode and no self-grant/stale/foreign writes. */
class AssistantWriteRuntimeProofTest{
    @Test fun profileIsExplicitAndOnlyOwnAdminMayNarrowOrEnableAfterCohort()=testApplication{
        val config=TestDb.fresh().copy(domain="assistant.example.test",adminEmails=setOf("a@example.test"))
        val database=Database.connect(config)
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val mailer=RecordingMailer();val password="Synthetic-password-123"
        val passwords=Passwords(memoryKb=1024,iterations=1)
        val auth=Auth(mailer,setOf("a@example.test","b@example.test"),passwords)
        fun access(id:String)=requireNotNull(AssistantAccess.fromEnv(config.domain,mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to id,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val a=access(owner);val now=System::currentTimeMillis
        database.tx{c->for((id,email) in listOf(owner to "a@example.test",other to "b@example.test")){
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",id,email,"Fixture",passwords.hash(password))
            c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",id)
        }}
        assertNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,emptyMap()))
        assertFails{AssistantWriteRuntime.prepare(database,auth,access(other),config,now,mapOf(AssistantWriteRuntime.PROFILE to "enrollment"))}
        assertFails{AssistantWriteRuntime.prepare(database,auth,a,config.copy(adminEmails=setOf("a@example.test","b@example.test")),now,mapOf(AssistantWriteRuntime.PROFILE to "enrollment"))}
        assertFails{AssistantWriteRuntime.prepare(database,auth,a,config,now,mapOf(AssistantWriteRuntime.PROFILE to "scoped"))}
        val enrollment=assertNotNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,mapOf(AssistantWriteRuntime.PROFILE to "enrollment")))
        assertFalse(enrollment.scopesAvailable);assertNull(enrollment.move);assertNull(enrollment.diary);assertNull(enrollment.result)
        assertFalse(enrollment.enrollment.workerEnabled)
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_grant"){it.getInt(1)}})
        val file=Files.createTempFile("synthetic-profile-key",".json",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
        val key=ByteArray(32).also{SecureRandom().nextBytes(it)}
        try{
            Files.writeString(file,buildJsonObject{put("active","synthetic");put("keys",buildJsonObject{put("synthetic",Base64.getEncoder().encodeToString(key))})}.toString())
            val runtime=assertNotNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,mapOf(AssistantWriteRuntime.PROFILE to "scoped",AssistantWriteRuntime.KEY_FILE to file.toString())))
            assertTrue(runtime.scopesAvailable);assertNotNull(runtime.move);assertNotNull(runtime.diary);assertNull(runtime.result)
            val resultEnv=mapOf(AssistantWriteRuntime.PROFILE to "scoped",AssistantWriteRuntime.KEY_FILE to file.toString(),AssistantWriteRuntime.RESULT_PROFILE to "enabled")
            val resultRuntime=assertNotNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,resultEnv))
            assertNotNull(resultRuntime.result);assertNull(resultRuntime.result?.linked);assertFalse(database.tx{resultRuntime.resultReady(it,auth.accounts)})
            val linkedRuntime=assertNotNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,resultEnv+(AssistantWriteRuntime.LINKED_RESULT_PROFILE to "enabled")))
            assertNotNull(linkedRuntime.result?.linked)
            val linkedOnlyFlag=assertNotNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,(resultEnv-AssistantWriteRuntime.RESULT_PROFILE)+(AssistantWriteRuntime.LINKED_RESULT_PROFILE to "enabled")))
            assertNull(linkedOnlyFlag.result)
            val invalidLinked=assertNotNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,resultEnv+(AssistantWriteRuntime.LINKED_RESULT_PROFILE to "invalid")))
            assertNotNull(invalidLinked.result);assertNull(invalidLinked.result?.linked)
            val invalidResult=assertNotNull(AssistantWriteRuntime.prepare(database,auth,a,config,now,resultEnv+(AssistantWriteRuntime.RESULT_PROFILE to "unknown")))
            assertTrue(invalidResult.scopesAvailable);assertNull(invalidResult.result)
            assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_grant"){it.getInt(1)}})
            assertFalse(database.tx{runtime.ready(it,auth.accounts)})
            val grants=AssistantGrants(a,now)
            database.tx{c->assertTrue(grants.save(c,auth.accounts,0,true,true))}
            val rev=database.tx{grants.status(it,auth.accounts).revision}
            application{trener(database,auth=auth,assistant=a,assistantWriteRuntime=runtime)}
            val client=createClient{followRedirects=false}
            suspend fun login(email:String):String{
                assertEquals(HttpStatusCode.OK,client.submitForm("/admin/login",parameters{append("email",email);append("password",password)}).status)
                val response=client.submitForm("/admin/code",parameters{append("email",email);append("code",mailer.lastCode())})
                assertEquals(HttpStatusCode.SeeOther,response.status)
                return assertNotNull(response.headers[HttpHeaders.SetCookie]).substringBefore(';')
            }
            val cookie=login("a@example.test");val foreign=login("b@example.test")
            suspend fun page(id:String,key:String)=client.get("/admin/coaches/$id"){header(HttpHeaders.Cookie,key)}.bodyAsText()
            val html=page(owner,cookie)
            assertFalse("Настроить право записи результата" in html)
            assertEquals(HttpStatusCode.NotFound,client.get("/assistant/competition-result-proof").status)
            assertTrue("Сохранить права изменений" in html);assertFalse("Сохранить права изменений" in page(other,cookie));assertFalse("Сохранить права изменений" in page(owner,foreign))
            fun csrf(h:String)=assertNotNull(Regex("""name="csrf" value="([^"]+)"""").find(h)).groupValues[1]
            suspend fun scopes(id:String=owner,keyCookie:String?=cookie,origin:String="https://assistant.example.test",code:String=csrf(html),revision:Long=rev)=
                client.submitForm("/admin/coaches/$id/assistant-write-scopes",parameters{append("csrf",code);append("revision",revision.toString());append("schedule_move","on");append("diary_create","on")}){
                    keyCookie?.let{header(HttpHeaders.Cookie,it)};header("Origin",origin)
                }
            assertEquals(HttpStatusCode.Forbidden,scopes(origin="https://foreign.example.test").status)
            assertEquals(HttpStatusCode.Forbidden,scopes(code="wrong").status)
            assertEquals(HttpStatusCode.Forbidden,scopes(keyCookie=null).status)
            assertEquals(HttpStatusCode.Forbidden,scopes(id=other).status)
            assertEquals(HttpStatusCode.Forbidden,scopes(keyCookie=foreign,code=csrf(page(other,foreign))).status)
            assertEquals(HttpStatusCode.Forbidden,scopes(revision=rev+1).status)
            assertEquals(HttpStatusCode.Forbidden,scopes().status) // no checked cohort yet
            database.tx{c->
                val status=grants.status(c,auth.accounts)
                assertEquals(rev,status.revision);assertTrue(status.scheduleRead);assertFalse(status.move);assertFalse(status.diary)
                // Narrow domain grant behavior only; actual ready cohort and actual positive admin POST exercised in online E2E.
                assertTrue(grants.saveWriteScopes(c,auth.accounts,rev,true,true){true})
                val after=grants.status(c,auth.accounts);assertTrue(after.move&&after.diary&&after.scheduleRead)
                assertTrue(grants.saveWriteScopes(c,auth.accounts,after.revision,true,false){false})
                val narrowed=grants.status(c,auth.accounts);assertTrue(narrowed.move&&!narrowed.diary&&narrowed.scheduleRead)
                assertTrue(grants.saveCompetitionResultScope(c,auth.accounts,narrowed.revision,true){true})
                val resultOnly=grants.status(c,auth.accounts);assertTrue(resultOnly.competitionResult);assertFalse(resultOnly.linkedResult)
                assertFalse(grants.saveLinkedResultScope(c,auth.accounts,resultOnly.revision,true){false})
                assertTrue(grants.saveLinkedResultScope(c,auth.accounts,resultOnly.revision,true){true})
                val both=grants.status(c,auth.accounts);assertTrue(both.competitionResult&&both.linkedResult)
                assertTrue(grants.save(c,auth.accounts,both.revision,false,false))
                val off=grants.status(c,auth.accounts);assertFalse(off.move||off.diary||off.scheduleRead||off.competitionResult||off.linkedResult)
                assertTrue(grants.save(c,auth.accounts,off.revision,true,true))
                val readOnly=grants.status(c,auth.accounts);assertTrue(readOnly.scheduleRead&&!readOnly.move&&!readOnly.diary)
                assertEquals(0,c.queryOne("SELECT count(*) FROM assistant_grant WHERE coach_id=?",other){it.getInt(1)})
            }
        }finally{key.fill(0);Files.deleteIfExists(file)}
    }
}
