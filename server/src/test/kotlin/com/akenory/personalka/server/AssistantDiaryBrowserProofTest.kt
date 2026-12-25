package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.assistant.AssistantDiaryWireProofClient
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.prefs.MemoryPrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.sync.*
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.assistant.DiaryRowRef
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.sync.SyncRules
import com.akenory.personalka.domain.training.TrainingDraft
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.header
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import kotlin.test.*

/** Real Ktor browser forms, encrypted opaque diary intent, actual Room + PostgreSQL end-to-end synthetic only. */
class AssistantDiaryBrowserProofTest{
    @Test fun ownExactSelectionExplicitPreviewEncryptedPayloadAndActualThreeRowSave()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val device="0193a1b2-1111-7000-8000-00000000001a";val epoch="fixture-diary-browser"
        val origin="https://assistant.example.test";val root="/assistant/diary-proof"
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40))
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val token=database.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test"))
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'unused',now())",id,email,"Fixture")
            auth.accounts.openSession(c,owner,"Fixture chosen phone")
        }
        val session=database.tx{assertNotNull(auth.accounts.session(it,token)).second}
        val grants=AssistantGrants(access,{now})
        val (cookie,csrf)=database.tx{c->
            assertTrue(grants.save(c,auth.accounts,0,true,true))
            c.update("UPDATE assistant_grant SET diary_read=true,diary_create=true,revision=revision+1 WHERE coach_id=?",owner)
            val k=assertNotNull(grants.open(c,auth.accounts,"a@example.test",2))
            "assistant_device="+k to assertNotNull(grants.csrf(c,auth.accounts,k))
        }
        val stage=AssistantDiaryWireStage(session,device,epoch)
        val client=createClient{
            followRedirects=false
            defaultRequest{
                header("X-Personalka-Proof-Device",device);header("X-Personalka-Proof-Capability","single_executor_proof_v1");header("X-Personalka-Proof-Epoch",epoch)
            }
        }
        application{trener(database,auth=auth,sync=Sync{now},assistant=access,syncFenceProof=OwnerSyncFenceProof(owner,mapOf(session to device),ordinarySession=session){now},
            assistantDiaryWire=stage)}
        val db=inMemoryPersonalkaDatabase()
        try{
            val settings=SettingsRepository(db){now}
            settings.completeFirstRun(CoachName("Тестов","Тест"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val calendar=CalendarRepository(db){now};calendar.reminders.saveDiary(true)
            val clients=ClientRepository(db){now++}
            val kid=clients.create(ClientDraft("Тестовый","Клиент"))
            val sameName=clients.create(ClientDraft("Тестовый","Клиент"))
            val unrelated=clients.create(ClientDraft("Посторонний","Клиент"))
            val unique=clients.create(ClientDraft("Однозначный","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            suspend fun create(id:String,time:LocalDateTime)=assertNotNull(assertIs<SaveResult.Saved>(calendar.forms.create(TrainingDraft(time,pt,listOf(id),null,place,50))).createdId)
            val uniqueFirst=create(unique,LocalDateTime(2026,12,26,10,0))
            val uniqueSecond=create(unique,LocalDateTime(2026,12,26,11,0))
            val uniqueNext=create(unique,LocalDateTime(2026,12,27,14,0))
            val lesson=create(kid,LocalDateTime(2026,12,26,12,0))
            val secondLesson=create(sameName,LocalDateTime(2026,12,26,13,0))
            create(unrelated,LocalDateTime(2026,12,26,14,0))
            val next=create(kid,LocalDateTime(2026,12,27,13,0))
            now+=1000;calendar.cards.closeEnded();now+=1000
            val participation=db.trainingDao().participationsOf(lesson).single().id
            val refs=listOf(DiaryRowRef("training",lesson),DiaryRowRef("participation",participation),DiaryRowRef("training",next))
            val ordinary=ProtectedPlanLedgerProof(db,client){"http://localhost"}
            val ledger=ProtectedDiaryLedgerProof(db)
            val api=SyncApi(client){"http://localhost"}
            val sync=SyncRepository(db,api,MemoryTokens(token),MemoryPrefs().apply{putString("sync.device",device)},owner={"a@example.test"},protectedProof=ordinary){now}
            assertTrue(sync.connect())
            val rows=api.pull(token,SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
            val bases=refs.map{ref->
                val row=rows.single{it["entity"]==JsonPrimitive(ref.entity)&&it["id"]==JsonPrimitive(ref.id)}
                DiaryCanonicalBase(ref,row["seq"]!!.jsonPrimitive.long,row["data"]!!.jsonObject)
            }
            assertTrue(ledger.enable(epoch,bases))
            database.tx{c->
                c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)
                // Same-name foreign synthetic rows deliberately plausible; owner filter must exclude them.
                c.update("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
                    SELECT ?,'client','foreign-client',version,updated_at,device_id,data||jsonb_build_object('id','foreign-client'),nextval('sync_seq'),?
                    FROM sync_row WHERE owner=? AND entity='client' AND id=?""",other,other,owner,kid)
                c.update("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
                    SELECT ?,'training','foreign-training',version,updated_at,device_id,data||jsonb_build_object('id','foreign-training'),nextval('sync_seq'),?
                    FROM sync_row WHERE owner=? AND entity='training' AND id=?""",other,other,owner,lesson)
                c.update("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
                    SELECT ?,'participation','foreign-participation',version,updated_at,device_id,
                      data||jsonb_build_object('id','foreign-participation','trainingId','foreign-training','clientId','foreign-client'),nextval('sync_seq'),?
                    FROM sync_row WHERE owner=? AND entity='participation' AND id=?""",other,other,owner,participation)
                c.update("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
                    SELECT ?,'training_type',id,version,updated_at,device_id,data,nextval('sync_seq'),?
                    FROM sync_row WHERE owner=? AND entity='training_type' AND id=? ON CONFLICT DO NOTHING""",other,other,owner,pt)
            }
            assertEquals(HttpStatusCode.Forbidden,client.get(root).status)
            fun hidden(html:String,name:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
            suspend fun search(name:String,src:String=origin)=client.submitForm("$root/select",parameters{
                append("csrf",csrf);append("client_name",name);append("day","2026-12-26")
            }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
            assertEquals(HttpStatusCode.Forbidden,search("Тестовый Клиент","https://wrong.example.test").status)
            val absent=search("Тестовый").bodyAsText()
            assertTrue("Занятие не найдено" in absent);assertFalse("Посторонний" in absent)
            // Same exact client, two actual completed lessons on one day: ask only time, explicitly select exact revision.
            val same=search("Однозначный Клиент")
            assertEquals(HttpStatusCode.OK,same.status);val times=same.bodyAsText()
            assertTrue("Выберите время занятия" in times)
            assertFalse("Однозначный Клиент" in times)
            assertTrue("$uniqueFirst:$unique" in times&&"$uniqueSecond:$unique" in times)
            assertTrue(Regex(">\\s*10:00\\s*</option>").containsMatchIn(times))
            assertTrue(Regex(">\\s*11:00\\s*</option>").containsMatchIn(times))
            assertEquals(3,Regex("<option").findAll(times).count()) // placeholder + two times
            assertTrue("disabled" in times&&"selected" in times)
            val chosenSelection=hidden(times,"selection")
            suspend fun timePreview(chosen:String)=client.submitForm("$root/preview",parameters{
                append("csrf",csrf);append("selection",chosenSelection);append("chosen",chosen)
                append("fact","Synthetic time-specific draft");append("behavior","Synthetic behavior");append("next_plan","Synthetic plan")
            }){header(HttpHeaders.Cookie,cookie);header("Origin",origin)}
            assertEquals(HttpStatusCode.Conflict,timePreview("").status) // never auto-select
            val exact=timePreview("$uniqueSecond:$unique")
            assertEquals(HttpStatusCode.OK,exact.status)
            val exactHtml=exact.bodyAsText()
            assertTrue("2026-12-26T11:00" in exactHtml&&"2026-12-27T14:00" in exactHtml)
            assertFalse("2026-12-26T10:00" in exactHtml)
            assertNull(db.trainingDao().training(uniqueFirst)?.fact);assertNull(db.trainingDao().training(uniqueSecond)?.fact)
            assertNull(db.trainingDao().training(uniqueNext)?.plan)
            // Change selected source seq after list creation; stale choice must require a new search, not auto-rebind.
            database.tx { it.update("UPDATE sync_row SET seq=nextval('sync_seq') WHERE owner=? AND entity='training' AND id=?",owner,uniqueSecond) }
            assertEquals(HttpStatusCode.Conflict,timePreview("$uniqueSecond:$unique").status)
            assertEquals(0,database.tx{it.queryOne("SELECT count(*) FROM assistant_diary_wire_proof_intent"){rs->rs.getInt(1)}})
            val found=search("Тестовый Клиент")
            assertEquals(HttpStatusCode.OK,found.status);val html=found.bodyAsText()
            assertTrue("$lesson:$kid" in html);assertTrue("$secondLesson:$sameName" in html)
            assertFalse("foreign-training" in html);assertFalse("Посторонний" in html)
            assertEquals(3,Regex("<option").findAll(html).count()) // placeholder + two same-name client choices
            val selection=hidden(html,"selection")
            val fact="Synthetic fact <tag>";val behavior="Synthetic behavior";val plan="Synthetic next plan"
            suspend fun preview(chosen:String,behaviorText:String=behavior,planText:String=plan)=client.submitForm("$root/preview",parameters{
                append("csrf",csrf);append("selection",selection);append("chosen",chosen);append("fact",fact);append("behavior",behaviorText);append("next_plan",planText)
            }){header(HttpHeaders.Cookie,cookie);header("Origin",origin)}
            assertEquals(HttpStatusCode.Conflict,preview("foreign-training:foreign-client").status)
            val only=preview("$lesson:$kid","","");assertEquals(HttpStatusCode.OK,only.status)
            assertEquals(2,Regex("Не изменяется").findAll(only.bodyAsText()).count())
            val fallback=preview("$secondLesson:$sameName","",plan);assertEquals(HttpStatusCode.OK,fallback.status)
            assertTrue("План до назначения следующего занятия" in fallback.bodyAsText())
            val pr=preview("$lesson:$kid");assertEquals(HttpStatusCode.OK,pr.status)
            val pv=pr.bodyAsText();assertTrue("Подтвердите дневник" in pv);assertTrue("2026-12-27T13:00" in pv)
            assertTrue("&lt;tag&gt;" in pv);assertFalse("<tag>" in pv)
            assertTrue(behavior in pv&&plan in pv);assertFalse("Посторонний" in pv)
            val id=hidden(pv,"command");val secret=hidden(pv,"preview")
            suspend fun count()=database.tx{it.queryOne("SELECT count(*) FROM assistant_diary_wire_proof_intent"){rs->rs.getInt(1)}}
            assertEquals(0,count());assertNull(db.trainingDao().training(lesson)?.fact)
            suspend fun confirm(src:String=origin)=client.submitForm("$root/confirm",parameters{
                append("csrf",csrf);append("command",id);append("preview",secret)
            }){header(HttpHeaders.Cookie,cookie);header("Origin",src)}
            assertEquals(HttpStatusCode.Forbidden,confirm("https://wrong.example.test").status);assertEquals(0,count())
            val queued=confirm();assertEquals(HttpStatusCode.OK,queued.status);assertTrue("Ожидает телефон" in queued.bodyAsText())
            assertEquals(HttpStatusCode.OK,confirm().status);assertEquals(1,count())
            val protected=database.tx{c->assertNotNull(c.queryOne("""SELECT fact IS NULL AND behavior IS NULL AND next_plan IS NULL,
                octet_length(payload_nonce),octet_length(payload_cipher),octet_length(browser_hash),octet_length(preview_hash)
                FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?""",owner,id){
                listOf(if(it.getBoolean(1))1 else 0,it.getInt(2),it.getInt(3),it.getInt(4),it.getInt(5))
            })}
            assertEquals(1,protected[0]);assertEquals(12,protected[1]);assertTrue(protected[2]>16);assertEquals(32,protected[3]);assertEquals(32,protected[4])
            assertNull(db.trainingDao().training(lesson)?.fact)
            now+=1000
            val worker=AssistantDiaryWireProofClient(db,calendar,sync,ledger,client,{"http://localhost"},{now})
            assertEquals("ACKNOWLEDGED",assertNotNull(worker.runNext(token,device,epoch)).state)
            assertEquals(fact,db.trainingDao().training(lesson)?.fact)
            assertEquals(behavior,db.trainingDao().participationsOf(lesson).single().behavior)
            assertEquals(plan,db.trainingDao().training(next)?.plan)
            assertNull(db.trainingDao().training(secondLesson)?.fact)
            assertTrue("Дневник сохранён и подтверждён телефоном" in confirm().bodyAsText())

            val retired=database.tx{c->assertNotNull(c.queryOne("""SELECT payload_nonce IS NULL AND payload_cipher IS NULL AND payload_retired_at>0,
                receipt::text,submitted_stamps::text FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?""",owner,id){
                Triple(it.getBoolean(1),Json.parseToJsonElement(it.getString(2)).jsonArray,Json.parseToJsonElement(it.getString(3)).jsonArray)
            })}
            assertTrue(retired.first)
            suspend fun replay(action:String,rows:JsonArray):JsonObject{
                val body=buildJsonObject{put("device_id",device);put("epoch",epoch);put("capability","assistant_diary_wire_proof_v1");put("command_id",id);put("rows",rows)}
                val r=client.post("/api/v1/assistant/diary-wire-proof/"+action){bearerAuth(token);setBody(TextContent(body.toString(),ContentType.Application.Json))}
                assertEquals(HttpStatusCode.OK,r.status);return Json.parseToJsonElement(r.bodyAsText()).jsonObject
            }
            assertEquals("ACKNOWLEDGED",replay("ack",retired.second)["state"]!!.jsonPrimitive.content)
            assertEquals("ACKNOWLEDGED",replay("commit",retired.third)["state"]!!.jsonPrimitive.content)
            assertEquals("CONFLICT",replay("ack",JsonArray(emptyList()))["state"]!!.jsonPrimitive.content)
            assertEquals("CONFLICT",replay("commit",JsonArray(emptyList()))["state"]!!.jsonPrimitive.content)
            assertEquals(0,db.syncDao().pending())
            database.tx{it.update("UPDATE assistant_grant SET diary_create=false,revision=revision+1 WHERE coach_id=?",owner)}
            assertEquals(HttpStatusCode.Forbidden,client.get(root){header(HttpHeaders.Cookie,cookie)}.status)
        }finally{db.close()}
    }

    @Test fun diaryBrowserAndMobileWriteAbsentByDefault()=testApplication{
        val db=Database.connect(TestDb.fresh());application{trener(db)}
        assertEquals(HttpStatusCode.NotFound,client.get("/assistant/diary-proof").status)
    }
}
