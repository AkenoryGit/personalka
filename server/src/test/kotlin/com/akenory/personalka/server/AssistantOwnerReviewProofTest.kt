package com.akenory.personalka.server

import com.akenory.personalka.data.account.AccountApi
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.account.AccountResult
import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.prefs.MemoryPrefs
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import io.ktor.server.testing.testApplication
import kotlin.test.*

/** Real admin password/fake mail OTP/CSRF/origin + ordinary mobile request; recognition alone cannot activate. */
class AssistantOwnerReviewProofTest {
    @Test fun ownAdminRecognizesExactLiveRequestButCannotActivate()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val mailer=RecordingMailer();val password="Synthetic-password-123"
        val passwords=Passwords(memoryKb=1024,iterations=1)
        val auth=Auth(mailer,setOf("a@example.test","b@example.test"),passwords)
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val token=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",id,email,"Fixture",passwords.hash(password))
            auth.accounts.openSession(c,owner,"Synthetic owned installation").also{auth.accounts.openSession(c,other,"Synthetic other admin")}
        }
        val coachSession=database.tx{assertNotNull(auth.accounts.session(it,token))}
        val stage=AssistantEnrollmentRequestProof(owner)
        val lease=AssistantInstallationLeaseProof(owner,reviewRequired=true)
        application{trener(database,auth=auth,assistant=access,assistantEnrollmentProof=stage)}
        val client=createClient{followRedirects=false}
        val api=AccountApi(client){"http://localhost"}
        val account=AccountRepository(api,MemoryTokens(token),MemoryPrefs(),"Fixture"){null}
        assertEquals(AccountResult.Done,account.refresh())
        assertEquals(true,account.assistantEnrollment("request")?.pending)
        assertEquals(false,account.assistantEnrollment()?.reviewed)
        assertNull(database.tx{lease.enroll(it,coachSession.first,coachSession.second,true)})
        assertEquals(HttpStatusCode.OK,client.submitForm("/admin/login",parameters{append("email","a@example.test");append("password",password)}).status)
        val logged=client.submitForm("/admin/code",parameters{append("email","a@example.test");append("code",mailer.lastCode())})
        assertEquals(HttpStatusCode.SeeOther,logged.status)
        val cookie=assertNotNull(logged.headers[HttpHeaders.SetCookie]).substringBefore(';')
        val ownPage="/admin/coaches/$owner";val review="$ownPage/assistant-device-review-proof"
        suspend fun page(id:String)=client.get("/admin/coaches/$id"){header(HttpHeaders.Cookie,cookie)}.bodyAsText()
        val html=page(owner)
        assertTrue("Запросы устройств помощника" in html&&"Synthetic owned installation" in html)
        assertFalse("Synthetic other admin" in html);assertFalse("Запросы устройств помощника" in page(other))
        fun hidden(name:String,h:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(h)).groupValues[1]
        val csrf=hidden("csrf",html);val requestId=hidden("request_id",html)
        suspend fun review(id:String=requestId,src:String="https://assistant.example.test",code:String=csrf,path:String=review,authenticated:Boolean=true)=
            client.submitForm(path,parameters{append("csrf",code);append("request_id",id)}){
                if(authenticated)header(HttpHeaders.Cookie,cookie);header("Origin",src)
            }
        assertEquals(HttpStatusCode.Forbidden,review(src="https://wrong.example.test").status)
        assertEquals(HttpStatusCode.Forbidden,review(code="wrong").status)
        assertEquals(HttpStatusCode.Forbidden,review(path="/admin/coaches/$other/assistant-device-review-proof").status)
        assertEquals(HttpStatusCode.Forbidden,review(authenticated=false).status)
        assertEquals(HttpStatusCode.SeeOther,review().status)
        assertEquals(HttpStatusCode.SeeOther,review().status)
        assertEquals(true,account.assistantEnrollment()?.reviewed)
        assertTrue("Запрос опознан. Изменения через помощника выключены." in page(owner))
        assertNull(database.tx{lease.enroll(it,coachSession.first,coachSession.second,false)})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_installation_proof"){it.getInt(1)}})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_fence"){it.getInt(1)}})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_grant"){it.getInt(1)}})
        assertEquals(false,account.assistantEnrollment("cancel")?.pending)
        assertEquals(true,account.assistantEnrollment("request")?.pending)
        assertEquals(false,account.assistantEnrollment()?.reviewed)
        assertEquals(HttpStatusCode.Forbidden,review().status) // stale exact request id cannot approve replacement
        assertNotEquals(requestId,hidden("request_id",page(owner)))
    }
}
