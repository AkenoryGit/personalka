package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.account.AccountApi
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.assistant.AssistantInstallationStore
import com.akenory.personalka.data.assistant.InstallationVault
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import com.akenory.personalka.data.assistant.AssistantWorkerLifecycle
import io.ktor.client.request.*
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.personalkaDatabase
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
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import kotlin.test.*

/** Real ordinary SyncRepository entrypoint, two on-disk Room installations, no blanket owner fence. */
class OwnerProtectedTypedCohortE2EProofTest{
    @Test fun dynamicCohortTypedMoveDiaryAndProtectedOfflineConflict()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val auth=Auth(NoMailer,setOf("a@example.test"))
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40));var clock1=now;var clock2=now
        val tokens=database.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",owner,"a@example.test","Fixture")
            listOf(auth.accounts.openSession(c,owner,"Fixture A1"),auth.accounts.openSession(c,owner,"Fixture A2"))
        }
        val sessions=database.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it)).second}}
        val devices=listOf("fixture-device-A1","fixture-device-A2")
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf("TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val enrollment=AssistantEnrollmentRequestProof(owner,bindingEnabled=true,workerEnabled=true,cohortEnabled=true)
        val binding=assertNotNull(enrollment.binding);val cohort=assertNotNull(enrollment.cohort)
        val grants=AssistantGrants(access,{now})
        val (cookie,csrf)=database.tx{c->
            assertTrue(grants.save(c,auth.accounts,0,true,true))
            c.update("UPDATE assistant_grant SET schedule_move_write=true,diary_read=true,diary_create=true,revision=revision+1 WHERE coach_id=?",owner)
            val rev=assertNotNull(c.queryOne("SELECT revision FROM assistant_grant WHERE coach_id=?",owner){it.getLong(1)})
            val key=assertNotNull(grants.open(c,auth.accounts,"a@example.test",rev))
            "assistant_device="+key to assertNotNull(grants.csrf(c,auth.accounts,key))
        }
        val lease=AssistantInstallationLeaseProof(owner)
        val registry=OwnerProtectedCasProof(owner,lease){now}
        class Vault:InstallationVault{
            private var value:String?=null
            override fun hasRecord()=value!=null
            override fun read()=value
            override fun write(value:String,expected:String?):Boolean{if(this.value!=expected)return false;this.value=value;return true}
            override fun clear():Boolean{value=null;return true}
            override fun newId()=UUID.randomUUID().toString()
            override fun newSecret()=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)})
            override fun fingerprint(secret:String)=MessageDigest.getInstance("SHA-256").digest(secret.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        }
        application{trener(database,auth=auth,sync=Sync{now},assistant=access,assistantEnrollmentProof=enrollment,protectedCasProof=registry,
            assistantTypedMove=AssistantTypedMoveStage(0,"","",canonicalClockProof=true,lease=lease,runtimePriming=true,cohort=cohort,registry=registry),
            assistantDiaryWire=AssistantDiaryWireStage(0,"","",canonicalClockProof=true,lease=lease,runtimePriming=true,cohort=cohort,registry=registry))}
        val client=createClient{followRedirects=false}
        val api=SyncApi(client){"https://localhost"}
        val file1=File.createTempFile("personalka-protected-one",".db").also{it.delete()}
        val file2=File.createTempFile("personalka-protected-two",".db").also{it.delete()}
        val db1=personalkaDatabase(file1.absolutePath);var db2=personalkaDatabase(file2.absolutePath)
        val prefs1=MemoryPrefs().apply{putString("sync.device",devices[0])};val prefs2=MemoryPrefs().apply{putString("sync.device",devices[1])}
        val accounts=(0..1).map{i->AccountRepository(AccountApi(client,client){"https://localhost"},MemoryTokens(tokens[i]),if(i==0)prefs1 else prefs2,"Fixture "+i,AssistantInstallationStore(Vault())){owner}}
        fun ordinary(db:com.akenory.personalka.data.db.PersonalkaDatabase,i:Int)=OwnerProtectedOrdinaryLedgerProof(db,api,client,{"https://localhost"},
            {token,origin->accounts[i].assistantOrdinaryCredential(token,origin)},{if(i==0)clock1 else clock2})
        val ledger1=ordinary(db1,0);var ledger2=ordinary(db2,1)
        fun sync(db:com.akenory.personalka.data.db.PersonalkaDatabase,i:Int,ledger:OwnerProtectedOrdinaryLedgerProof)=
            SyncRepository(db,api,MemoryTokens(tokens[i]),if(i==0)prefs1 else prefs2,owner={"a@example.test"},
                protectedProof=ProtectedPlanLedgerProof(db,client,canonicalClockProof=true){"https://localhost"},protectedOrdinary=ledger,protectedCalendar=CalendarRepository(db){if(i==0)clock1 else clock2}){if(i==0)clock1 else clock2}
        val sync1=sync(db1,0,ledger1);var sync2=sync(db2,1,ledger2)
        try{
            val settings=SettingsRepository(db1){clock1}
            settings.completeFirstRun(CoachName("Fixture","Coach"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val clients=ClientRepository(db1){clock1++}
            val kid=clients.create(ClientDraft("Fixture","Client"))
            val moveKid=clients.create(ClientDraft("Fixture","Move"))
            val diaryKid=clients.create(ClientDraft("Fixture","Diary"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            val cal1=CalendarRepository(db1){clock1};var cal2=CalendarRepository(db2){clock2}
            clock1+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(cal1.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            val moveId=assertNotNull(assertIs<SaveResult.Saved>(cal1.forms.create(TrainingDraft(LocalDateTime(2026,12,26,18,0),pt,listOf(moveKid),null,place,50))).createdId)
            val diaryId=assertNotNull(assertIs<SaveResult.Saved>(cal1.forms.create(TrainingDraft(LocalDateTime(2026,12,26,13,0),pt,listOf(diaryKid),null,place,50))).createdId)
            val nextId=assertNotNull(assertIs<SaveResult.Saved>(cal1.forms.create(TrainingDraft(LocalDateTime(2026,12,27,13,0),pt,listOf(diaryKid),null,place,50))).createdId)
            cal1.reminders.saveDiary(true);cal1.cards.closeEnded()
            val ref=DiaryRowRef("training",id)
            now=clock1+1000;clock2=now
            assertTrue(sync1.connect());assertEquals(Attach.Done,sync2.attach())
            assertEquals(0,db1.syncDao().pending());assertEquals(0,db2.syncDao().pending())
            // Reproduce historical real shape: old server rows lack only the two Room migration defaults.
            // Both current Room installations already have the exact physical defaults, pending is zero.
            val legacyDigest=database.tx{c->
                c.update("UPDATE sync_row SET data=data-'confirmedStart'-'coach' WHERE owner=? AND entity='participation' AND deleted_at IS NULL",owner)
                assertNotNull(c.queryOne("SELECT md5(string_agg(seq::text||':'||version||':'||updated_at||':'||data::text,',' ORDER BY id)) FROM sync_row WHERE owner=? AND entity='participation'",owner){it.getString(1)})
            }
            val foreign="0193a1b2-0000-7000-8000-00000000000b"
            val foreignToken=database.tx{c->
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",foreign,"b@example.test","Fixture B")
                c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",foreign)
                c.update("""INSERT INTO sync_row(owner,entity,id,version,updated_at,deleted_at,device_id,data,seq,coach_id)
                    SELECT ?,entity,id,version,updated_at,deleted_at,'fixture-B',data||jsonb_build_object('coachId',?::text),nextval('sync_seq'),?
                    FROM sync_row WHERE owner=? AND entity='participation' LIMIT 1""",foreign,foreign,foreign,owner)
                auth.accounts.openSession(c,foreign,"Fixture legacy B")
            }
            val rows=api.pull(tokens[0],SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
            val rawBefore=rows.filter{it["entity"]!!.jsonPrimitive.content=="participation"}
            assertTrue(rawBefore.isNotEmpty()&&rawBefore.all{val data=it["data"]!!.jsonObject;"coach" !in data&&"confirmedStart" !in data})

            val bases=rows.filter{it["entity"]!!.jsonPrimitive.content in setOf("training","participation","client")}.map{
                DiaryCanonicalBase(DiaryRowRef(it["entity"]!!.jsonPrimitive.content,it["id"]!!.jsonPrimitive.content),it["seq"]!!.jsonPrimitive.long,it["data"]!!.jsonObject)
            }
            val base=bases.single{it.ref==ref}
            val requests=accounts.map{account->account.refresh();assertNotNull(assertNotNull(account.assistantEnrollment("request")).requestId)}
            database.tx{c->requests.forEach{assertTrue(enrollment.reviewed(c,it))}}
            val syncs=listOf(sync1,sync2)
            for(i in 0..1)assertEquals("reported",assertNotNull(accounts[i].reportAssistantInstallation(assertNotNull(syncs[i].assistantReadiness()))).state)
            for(i in 0..1){
                database.tx{c->assertTrue(binding.approve(c,requests[i],assertNotNull(binding.roster(c).snapshot)))}
                assertEquals("bound",assertNotNull(accounts[i].bindAssistantInstallation(assertNotNull(syncs[i].assistantReadiness()))).state)
            }
            database.tx{c->assertTrue(cohort.prepare(c,requests[0],assertNotNull(binding.roster(c).snapshot)))}
            // Current and previous wire read only: projection applies to exact own cohort, never foreign B.
            for(schema in listOf(SyncRules.SCHEMA_VERSION,SyncRules.SCHEMA_VERSION-1)){
                val own=api.pull(tokens[0],schema,0,500)["changes"]!!.jsonArray.map{it.jsonObject}.filter{it["entity"]!!.jsonPrimitive.content=="participation"}
                assertEquals(rawBefore.size,own.size)
                for(projected in own){
                    val old=rawBefore.single{it["id"]==projected["id"]}
                    assertEquals(old.filterKeys{it!="data"},projected.filterKeys{it!="data"})
                    assertEquals(JsonObject(old["data"]!!.jsonObject+mapOf("coach" to JsonPrimitive("SELF"),"confirmedStart" to JsonNull)),projected["data"])
                }
                val b=api.pull(foreignToken,schema,0,500)["changes"]!!.jsonArray.map{it.jsonObject}.single{it["entity"]!!.jsonPrimitive.content=="participation"}["data"]!!.jsonObject
                assertTrue("coach" !in b&&"confirmedStart" !in b)
            }

            val epoch=assertNotNull(database.tx{cohort.status(it).epoch})
            // An unrecognized historical shape must not be silently normalized or activate local protection.
            val malformed=db1.trainingDao().participationsOf(id).single()
            database.tx{c->assertEquals(1,c.update("UPDATE sync_row SET data=data-'status' WHERE owner=? AND entity='participation' AND id=?",owner,malformed.id))}
            assertNull(sync1.prepareProtectedBaseline(epoch))
            assertNull(ledger1.activeEpoch())
            database.tx{c->assertEquals(1,c.update("UPDATE sync_row SET data=data||jsonb_build_object('status',?::text) WHERE owner=? AND entity='participation' AND id=?",malformed.status.name,owner,malformed.id))}
            for(i in 0..1){
                val status=assertNotNull(accounts[i].assistantCohort(devices[i]));assertEquals("PREPARING",status.state)
                val baseline=assertNotNull(syncs[i].prepareProtectedBaseline(epoch),"actual full passive baseline")
                assertEquals(epoch,baseline.epoch);assertEquals(bases.size,baseline.rows)
                assertEquals(i+1,assertNotNull(accounts[i].assistantCohort(devices[i],baseline)).ready)
                if(i==0)assertNull(database.tx{cohort.status(it).snapshot})
            }

            // Exact raw storage/revision/seq digest survives all pulls and both passive baselines.
            assertEquals(legacyDigest,database.tx{c->c.queryOne("SELECT md5(string_agg(seq::text||':'||version||':'||updated_at||':'||data::text,',' ORDER BY id)) FROM sync_row WHERE owner=? AND entity='participation'",owner){it.getString(1)}})
            database.tx{c->assertTrue(cohort.activate(c,assertNotNull(cohort.status(c).snapshot)))}
            // Synthetic ordinary CAS on an untouched historical participation, through real local outbox.
            val oldParticipation=db1.trainingDao().participationsOf(id).single()
            database.tx{c->
                val seq=assertNotNull(c.queryOne("SELECT seq FROM sync_row WHERE owner=? AND entity='participation' AND id=?",owner,oldParticipation.id){it.getLong(1)})
                assertTrue(registry.mark(c,"participation",oldParticipation.id,seq,epoch))
            }
            clock1+=1000
            db1.trainingDao().upsertParticipation(oldParticipation.copy(behavior="Synthetic ordinary CAS",sync=oldParticipation.sync.touched(clock1)))
            assertTrue(sync1.sync());assertEquals(0,db1.syncDao().pending())
            database.tx{c->
                val data=assertNotNull(c.queryOne("SELECT data::text FROM sync_row WHERE owner=? AND entity='participation' AND id=?",owner,oldParticipation.id){Json.parseToJsonElement(it.getString(1)).jsonObject})
                assertEquals("Synthetic ordinary CAS",data["behavior"]!!.jsonPrimitive.content)
                assertEquals(JsonPrimitive("SELF"),data["coach"]);assertEquals(JsonNull,data["confirmedStart"])
            }
            assertTrue(sync2.sync())

            assertTrue(assertNotNull(accounts[0].assistantWorkerPermit(devices[0])).multi)
            assertNull(accounts[1].assistantWorkerPermit(devices[1]))
            dynamicScenario(database,owner,auth,accounts[0],client,api,db1,db2,cal1,cal2,sync1,sync2,ledger2,registry,epoch,cookie,csrf,moveId,diaryId,diaryKid,nextId,{clock1},{now})
        }finally{
            db1.close();db2.close()
            for(file in listOf(file1,file2))listOf("","-wal","-shm","-journal").forEach{File(file.absolutePath+it).delete()}
        }
    }
    private suspend fun dynamicScenario(
        database:Database,owner:String,auth:Auth,account:AccountRepository,client:io.ktor.client.HttpClient,api:SyncApi,
        db1:com.akenory.personalka.data.db.PersonalkaDatabase,db2:com.akenory.personalka.data.db.PersonalkaDatabase,
        cal1:CalendarRepository,cal2:CalendarRepository,sync1:SyncRepository,sync2:SyncRepository,ledger2:OwnerProtectedOrdinaryLedgerProof,
        registry:OwnerProtectedCasProof,epoch:String,cookie:String,csrf:String,moveId:String,diaryId:String,diaryKid:String,nextId:String,
        clock1:()->Long,now:()->Long
    ){
            // Real dynamic assistant cohort: A2 begins offline edit before move reservation; A1 selected worker executes.
            cal2.diaries.savePlan(moveId,"A2 offline plan before assistant move")
            val localMove2=assertNotNull(db2.trainingDao().training(moveId))
            val origin="https://assistant.example.test"
            fun hidden(name:String,html:String)=assertNotNull(Regex("""name="$name" value="([^"]+)"""").find(html)).groupValues[1]
            suspend fun form(route:String,fields:Map<String,String>)=client.submitForm(route,parameters{fields.forEach{(k,v)->append(k,v)}}){
                header(HttpHeaders.Cookie,cookie);header("Origin",origin)
            }
            val moveRoot="/assistant/move-write-proof"
            val movePreview=form(moveRoot+"/preview",mapOf("csrf" to csrf,"training" to moveId,"new_start" to "2026-12-26T19:00"))
            assertEquals(HttpStatusCode.OK,movePreview.status)
            val moveHtml=movePreview.bodyAsText()
            val moveCommand=hidden("command",moveHtml)
            assertEquals(HttpStatusCode.OK,form(moveRoot+"/confirm",mapOf("csrf" to csrf,"command" to moveCommand,"preview" to hidden("preview",moveHtml))).status)
            fun worker()=AssistantWorkerLifecycle(account,db1,cal1,sync1,
                ProtectedPlanLedgerProof(db1,client,canonicalClockProof=true){"https://localhost"},ProtectedDiaryLedgerProof(db1,true),client){clock1()}
            assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,worker().runOnce())
            assertEquals(LocalDateTime(2026,12,26,19,0),db1.trainingDao().training(moveId)?.start)
            assertEquals("ACKNOWLEDGED",database.tx{c->c.queryOne("SELECT state FROM assistant_move_write_intent WHERE coach_id=? AND command_id=?",owner,moveCommand){it.getString(1)}})
            assertTrue(sync2.sync());assertEquals(1,sync2.state.value.protectedConflicts)
            assertEquals(localMove2,db2.trainingDao().training(moveId))
            val moveConflict=assertNotNull(ledger2.conflict(DiaryRowRef("training",moveId)))
            assertEquals("A2 offline plan before assistant move",moveConflict.local?.get("plan")?.jsonPrimitive?.content)
            assertEquals("2026-12-26T19:00",moveConflict.server?.get("start")?.jsonPrimitive?.content)
            assertEquals(epoch,database.tx{registry.protectedEpoch(it,owner,"training",moveId)})
            // Different linked diary dependencies still complete while A2 retains the unrelated protected move conflict.
            val diaryRoot="/assistant/diary-proof"
            val select=form(diaryRoot+"/select",mapOf("csrf" to csrf,"client_name" to "Fixture Diary","day" to "2026-12-26"))
            assertEquals(HttpStatusCode.OK,select.status)
            val diaryPreview=form(diaryRoot+"/preview",mapOf("csrf" to csrf,"selection" to hidden("selection",select.bodyAsText()),"chosen" to "$diaryId:$diaryKid",
                "fact" to "Cohort diary fact","behavior" to "Cohort diary behavior","next_plan" to "Cohort next plan"))
            assertEquals(HttpStatusCode.OK,diaryPreview.status)
            val diaryHtml=diaryPreview.bodyAsText();val diaryCommand=hidden("command",diaryHtml)
            assertEquals(HttpStatusCode.OK,form(diaryRoot+"/confirm",mapOf("csrf" to csrf,"command" to diaryCommand,"preview" to hidden("preview",diaryHtml))).status)
            assertEquals(AssistantWorkerLifecycle.State.ACKNOWLEDGED,worker().runOnce())
            assertEquals("ACKNOWLEDGED",database.tx{c->c.queryOne("SELECT state FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND command_id=?",owner,diaryCommand){it.getString(1)}})
            assertTrue(sync2.sync());assertEquals(1,sync2.state.value.protectedConflicts)
            assertEquals("Cohort diary fact",db2.trainingDao().training(diaryId)?.fact)
            assertEquals("Cohort diary behavior",db2.trainingDao().participationsOf(diaryId).single().behavior)
            assertEquals("Cohort next plan",db2.trainingDao().training(nextId)?.plan)
            assertEquals(localMove2,db2.trainingDao().training(moveId))
            assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM owner_sync_reserved_row WHERE coach_id=?",owner){it.getInt(1)}})
            assertEquals(0,database.tx{c->c.queryOne("SELECT count(*) FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getInt(1)}})
            // Closed command retains passive base and registry: selected phone ordinary local edit is exact CAS again.
            cal1.diaries.savePlan(moveId,"A1 after acknowledged move");assertTrue(sync1.sync())
            assertEquals("A1 after acknowledged move",db1.trainingDao().training(moveId)?.plan)
            assertTrue(sync2.sync());assertEquals("A1 after acknowledged move",ledger2.conflict(DiaryRowRef("training",moveId))?.server?.get("plan")?.jsonPrimitive?.content)
            val chosenPlan=sync2.protectedPlanPreviews().single{it.trainingId==moveId}
            assertEquals("A2 offline plan before assistant move",chosenPlan.localPlan)
            assertTrue(sync2.confirmProtectedPlan(chosenPlan));assertTrue(sync2.sync())
            assertEquals(0,db2.syncDao().pending());assertTrue(sync1.sync())
            assertEquals("A2 offline plan before assistant move",db1.trainingDao().training(moveId)?.plan)
            assertEquals(LocalDateTime(2026,12,26,19,0),db1.trainingDao().training(moveId)?.start)
            assertEquals(0,sync2.pendingProtectedReceiptAcknowledgements())
            assertTrue(database.tx{c->c.queryOne("SELECT count(*) FROM owner_protected_ordinary_receipt_proof WHERE coach_id=? AND local_ack_at IS NOT NULL",owner){it.getInt(1)}}!!>=2)
            val legacy=database.tx{c->auth.accounts.openSession(c,owner,"Fixture unknown old device")}
            assertEquals(HttpStatusCode.Forbidden,client.get(moveRoot){header(HttpHeaders.Cookie,cookie)}.status)
            fun oldChange(id:String)=buildJsonObject{put("entity","training");put("id",id);put("version",99);put("updated_at",now()+1000);put("deleted_at",JsonNull);put("data",buildJsonObject{put("id",id);put("comment","synthetic legacy")})}
            val legacyResults=api.push(legacy,SyncRules.SCHEMA_VERSION-1,"legacy-A3",listOf(oldChange(moveId),oldChange("legacy-unrelated")))["results"]!!.jsonArray
            assertEquals("protected_conflict",legacyResults[0].jsonObject["status"]!!.jsonPrimitive.content)
            assertEquals("accepted",legacyResults[1].jsonObject["status"]!!.jsonPrimitive.content)
            assertEquals("A2 offline plan before assistant move",database.tx{c->c.queryOne("SELECT data->>'plan' FROM sync_row WHERE owner=? AND entity='training' AND id=?",owner,moveId){it.getString(1)}})
    }
}
