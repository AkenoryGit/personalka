package com.akenory.personalka.server

import com.akenory.personalka.data.account.AccountApi
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.account.AccountResult
import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.prefs.MemoryPrefs
import io.ktor.client.request.get
import io.ktor.client.request.bearerAuth
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.*

class AssistantEnrollmentRequestProofTest {
    @Test fun onlyExactOwnerAndCurrentSessionCanRequestOrCancelWithoutFence()=testApplication {
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val other="0193a1b2-0000-7000-8000-00000000000b"
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val tokens=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test")){
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
                c.update("INSERT INTO coach_feature(coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",id)
            }
            listOf(auth.accounts.openSession(c,owner,"Synthetic one"),auth.accounts.openSession(c,owner,"Synthetic two"),auth.accounts.openSession(c,other,"Synthetic other"))
        }
        application { trener(database,auth=auth,assistantEnrollmentProof=AssistantEnrollmentRequestProof(owner)) }
        val api=AccountApi(client){"http://localhost"}
        suspend fun account(token:String):AccountRepository {
            val result=AccountRepository(api,MemoryTokens(token),MemoryPrefs(),"Fixture"){null}
            assertEquals(AccountResult.Done,result.refresh())
            return result
        }
        val a=account(tokens[0]); val b=account(tokens[1]); val otherAdmin=account(tokens[2])
        assertEquals(HttpStatusCode.Unauthorized,client.get("/api/v1/assistant-enrollment-proof").status)
        assertEquals(HttpStatusCode.NotFound,client.get("/api/v1/assistant-enrollment-proof"){bearerAuth(tokens[2])}.status)
        assertNull(otherAdmin.assistantEnrollment("request"))
        assertEquals(false,a.assistantEnrollment()?.pending)
        assertEquals(2,a.assistantEnrollment()?.activeSessions)
        assertEquals(true,a.assistantEnrollment("request")?.pending)
        assertEquals(true,a.assistantEnrollment("request")?.pending)
        assertEquals(false,b.assistantEnrollment()?.pending)
        assertEquals(true,b.assistantEnrollment("request")?.pending)
        assertEquals(false,a.assistantEnrollment("cancel")?.pending)
        assertEquals(true,b.assistantEnrollment()?.pending)
        assertEquals(1,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_enrollment_request"){it.getInt(1)}})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_fence"){it.getInt(1)}})
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_grant"){it.getInt(1)}})
        assertEquals(AccountResult.Done,b.logout())
        assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_enrollment_request"){it.getInt(1)}})
        assertNull(b.assistantEnrollment("request"))
    }
    @Test fun defaultRouteDoesNotExist()=testApplication {
        application{trener(Database.connect(TestDb.fresh()))}
        assertEquals(HttpStatusCode.NotFound,client.get("/api/v1/assistant-enrollment-proof").status)
    }
}
