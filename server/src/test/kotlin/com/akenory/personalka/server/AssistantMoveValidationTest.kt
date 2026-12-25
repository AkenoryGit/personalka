package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.assistant.AssistantMoveValidationClient
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.sync.SyncApi
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.training.TrainingDraft
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.header
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.parameters
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import kotlin.test.*

/** Actual Ktor/PostgreSQL and actual mobile Room + ordinary initial SyncRepository + typed validation client.
 * All A/B accounts and records are synthetic. No browser or mobile mutation of a schedule by the stage.
 */
class AssistantMoveValidationTest {
    private val a="0193a1b2-0000-7000-8000-00000000000a"
    private val b="0193a1b2-0000-7000-8000-00000000000b"
    private val origin="https://assistant.example.test"
    private var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))
    private val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
        "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to a,"TRENER_ASSISTANT_MODE" to "durable_otp")))
    private fun hidden(html:String,name:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
    private val root="/assistant/move-validation"
    private data class Browser(val cookie:String,val csrf:String)
    private data class Preview(val id:String,val secret:String)
    private suspend fun HttpClient.preview(browser:Browser,id:String,target:String,source:String=origin)=
        submitForm("$root/preview",parameters { append("csrf",browser.csrf);append("training",id);append("new_start",target) }) {
            header(HttpHeaders.Cookie,browser.cookie);header("Origin",source)
        }
    private suspend fun HttpClient.confirm(browser:Browser,p:Preview,source:String=origin)=
        submitForm("$root/confirm",parameters { append("csrf",browser.csrf);append("command",p.id);append("preview",p.secret) }) {
            header(HttpHeaders.Cookie,browser.cookie);header("Origin",source)
        }
    private suspend fun HttpClient.mobile(token:String,device:String,path:String,extra:Map<String,JsonElement> = emptyMap(),cap:String="assistant_move_validation_v1")=
        post("/api/v1/assistant/move-validation/$path") {
            bearerAuth(token);setBody(TextContent(JsonObject(mapOf("device_id" to JsonPrimitive(device),"capability" to JsonPrimitive(cap))+extra).toString(),ContentType.Application.Json))
        }

    @Test fun trueCrossClientPreviewConfirmPollReceiptWithoutAnyScheduleWrite()=testApplication {
        val database=Database.connect(TestDb.fresh())
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val tokens=database.tx{c->
            for((id,email) in listOf(a to "a@example.test",b to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
            listOf(auth.accounts.openSession(c,a,"Fixture A phone"),auth.accounts.openSession(c,a,"Fixture A other"),auth.accounts.openSession(c,b,"Fixture B phone"))
        }
        val sessionId=database.tx{assertNotNull(auth.accounts.session(it,tokens[0])).second}
        val grants=AssistantGrants(access,{now})
        val browser=database.tx{c->
            assertTrue(grants.save(c,auth.accounts,0,true,true))
            // Explicit synthetic-only capability seed. Not an admin UI action; production main never registers this stage.
            c.update("UPDATE assistant_grant SET schedule_move_validation=true,revision=revision+1 WHERE coach_id=?",a)
            val key=assertNotNull(grants.open(c,auth.accounts,"a@example.test",2))
            Browser("assistant_device="+key,assertNotNull(grants.csrf(c,auth.accounts,key)))
        }
        val phone=inMemoryPersonalkaDatabase()
        try {
            val settings=SettingsRepository(phone){now}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val calendar=CalendarRepository(phone){now}
            val kid=ClientRepository(phone){now++}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            now+=1000
            val first=assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50)))
            val second=assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,19,0),pt,listOf(kid),null,place,50)))
            val id=assertNotNull(first.createdId)
            val id2=assertNotNull(second.createdId)
            val client=createClient{followRedirects=false}
            val sync=SyncRepository(phone,SyncApi(client){"http://localhost"},MemoryTokens(tokens[0]),MemoryPrefs(),owner={"a@example.test"}){now}
            val device=sync.device
            application{trener(database,auth=auth,sync=Sync{now},assistant=access,assistantValidation=AssistantMoveValidationStage(sessionId,device))}
            now+=1000
            assertTrue(sync.connect(),"actual mobile initial sync")
            assertEquals(0,phone.syncDao().pending())
            val before=assertNotNull(phone.trainingDao().training(id))
            val people=phone.trainingDao().participationsOf(id)
            val serverBefore=database.tx{c->assertNotNull(c.queryOne("SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='training' AND id=?",a,id){it.getLong(1) to it.getString(2)})}
            database.tx{c->
                // Same-id foreign row; owner filters must never list or change it.
                c.update("""INSERT INTO sync_row (owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
                    SELECT ?,'training',id,version,updated_at,device_id,data,nextval('sync_seq'),? FROM sync_row WHERE owner=? AND entity='training' AND id=?""",b,b,a,id)
            }
            val listing=client.get(root){header(HttpHeaders.Cookie,browser.cookie)}
            assertEquals(HttpStatusCode.OK,listing.status)
            assertFalse("Тестовый" in listing.bodyAsText())
            assertEquals(HttpStatusCode.Forbidden,client.preview(browser,id,"2026-12-26T17:00","https://evil.example.test").status)
            fun count(c:java.sql.Connection)=c.queryOne("SELECT count(*) FROM assistant_move_intent"){it.getInt(1)}
            val preview=client.preview(browser,id,"2026-12-26T17:00")
            assertEquals(HttpStatusCode.OK,preview.status)
            val html=preview.bodyAsText()
            assertTrue("Это ещё не перенос" in html)
            assertEquals(0,database.tx{count(it)})
            val p=Preview(hidden(html,"command"),hidden(html,"preview"))
            assertEquals(HttpStatusCode.Conflict,client.confirm(browser,p.copy(secret="x".repeat(43))).status)
            assertEquals(HttpStatusCode.OK,client.confirm(browser,p).status)
            assertEquals(HttpStatusCode.OK,client.confirm(browser,p).status) // same confirmed intent, one DB row
            assertEquals(1,database.tx{count(it)})
            assertEquals(HttpStatusCode.Forbidden,client.mobile(tokens[1],device,"poll").status)
            assertEquals(HttpStatusCode.Forbidden,client.mobile(tokens[2],device,"poll").status)
            assertEquals(HttpStatusCode.Forbidden,client.mobile(tokens[0],"other-device","poll").status)
            assertEquals(HttpStatusCode.Forbidden,client.mobile(tokens[0],device,"poll",cap="old").status)
            val mobile=AssistantMoveValidationClient(phone,calendar,client,{"http://localhost"}){now}
            val receipt=assertNotNull(mobile.validateNext(tokens[0],device))
            assertEquals(p.id,receipt.commandId)
            assertEquals("VALIDATED",receipt.state)
            assertEquals(before,phone.trainingDao().training(id))
            assertEquals(people,phone.trainingDao().participationsOf(id))
            assertEquals(0,phone.syncDao().pending())
            assertEquals(serverBefore,database.tx{c->c.queryOne("SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='training' AND id=?",a,id){it.getLong(1) to it.getString(2)}})
            assertNull(mobile.validateNext(tokens[0],device))
            val same=client.mobile(tokens[0],device,"receipt", mapOf("command_id" to JsonPrimitive(p.id),"result" to JsonPrimitive("READY")))
            assertEquals(HttpStatusCode.OK,same.status)
            assertEquals(HttpStatusCode.Conflict,client.mobile(tokens[0],device,"receipt",mapOf("command_id" to JsonPrimitive(p.id),"result" to JsonPrimitive("LOCAL_PENDING"))).status)
            // Second command: a newer offline local edit remains pending; validation must not clear or overwrite it.
            val p2response=client.preview(browser,id2,"2026-12-26T20:00")
            assertEquals(HttpStatusCode.OK,p2response.status)
            val p2html=p2response.bodyAsText()
            val p2=Preview(hidden(p2html,"command"),hidden(p2html,"preview"))
            assertEquals(HttpStatusCode.OK,client.confirm(browser,p2).status)
            val old2=assertNotNull(phone.trainingDao().training(id2))
            now+=1000
            val changed=old2.copy(plan="Несинхронизированная правка",sync=old2.sync.touched(now))
            phone.trainingDao().upsertTraining(changed)
            val rejected=assertNotNull(mobile.validateNext(tokens[0],device))
            assertEquals("CONFLICT",rejected.state)
            assertEquals(changed,phone.trainingDao().training(id2))
            assertEquals(id2,phone.syncDao().next(2).single().rowId)
            // Receipt must recheck server revision, even if an untrusted client reports READY.
            val p3html=client.preview(browser,id2,"2026-12-26T20:30").bodyAsText()
            val p3=Preview(hidden(p3html,"command"),hidden(p3html,"preview"))
            assertEquals(HttpStatusCode.OK,client.confirm(browser,p3).status)
            assertEquals(HttpStatusCode.OK,client.mobile(tokens[0],device,"poll").status)
            // Synthetic concurrent sync revision, not an assistant operation.
            database.tx { it.update("UPDATE sync_row SET seq=nextval('sync_seq') WHERE owner=? AND entity='training' AND id=?",a,id2) }
            val staleReceipt=client.mobile(tokens[0],device,"receipt",mapOf("command_id" to JsonPrimitive(p3.id),"result" to JsonPrimitive("READY")))
            assertEquals(HttpStatusCode.OK,staleReceipt.status)
            assertTrue("CONFLICT" in staleReceipt.bodyAsText())
            val p4html=client.preview(browser,id2,"2026-12-26T21:00").bodyAsText()
            val p4=Preview(hidden(p4html,"command"),hidden(p4html,"preview"))
            database.tx { it.update("UPDATE sync_row SET seq=nextval('sync_seq') WHERE owner=? AND entity='training' AND id=?",a,id2) }
            assertEquals(HttpStatusCode.Conflict,client.confirm(browser,p4).status)
            assertEquals(3,database.tx{count(it)})
            assertEquals(changed,phone.trainingDao().training(id2))
            assertEquals(id2,phone.syncDao().next(2).single().rowId)
            // Revocation prevents future access to validation inbox.
            database.tx { assertTrue(grants.revoke(it,3)) }
            assertEquals(HttpStatusCode.Forbidden,client.get(root){header(HttpHeaders.Cookie,browser.cookie)}.status)
        } finally {phone.close()}
    }

    @Test fun noStageRoutesInOrdinaryProductionComposition()=testApplication {
        val database=Database.connect(TestDb.fresh())
        application{trener(database,assistant=access)}
        assertEquals(HttpStatusCode.NotFound,client.get(root).status)
        assertEquals(HttpStatusCode.NotFound,client.post("/api/v1/assistant/move-validation/poll").status)
    }
}
