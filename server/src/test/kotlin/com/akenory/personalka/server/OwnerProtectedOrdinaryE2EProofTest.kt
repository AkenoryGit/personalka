package com.akenory.personalka.server

import com.akenory.personalka.data.account.MemoryTokens
import com.akenory.personalka.data.assistant.AssistantMobileCredential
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
class OwnerProtectedOrdinaryE2EProofTest{
    @Test fun offlineBeforeProtectionThenReorderedSyncKeepsBothAndUnrelatedFlowAfterRestart()=testApplication{
        val database=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val auth=Auth(NoMailer,setOf("a@example.test"))
        var now=ClubTime.toMillis(LocalDateTime(2026,12,26,15,40));var clock1=now;var clock2=now
        val tokens=database.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",owner,"a@example.test","Fixture")
            listOf(auth.accounts.openSession(c,owner,"Fixture A1"),auth.accounts.openSession(c,owner,"Fixture A2"))
        }
        val sessions=database.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it)).second}}
        val devices=listOf("fixture-device-A1","fixture-device-A2");val epoch="fixture-protected-multiple"
        val lease=AssistantInstallationLeaseProof(owner)
        val registry=OwnerProtectedCasProof(owner,lease){now}
        val binding=AssistantInstallationBindingProof(owner)
        fun credential()=AssistantInstallationLeaseProof.Credential(UUID.randomUUID().toString(),Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)}))
        val keys=listOf(credential(),credential())
        fun hash(x:String)=MessageDigest.getInstance("SHA-256").digest(x.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        application{trener(database,auth=auth,sync=Sync{now},protectedCasProof=registry)}
        val client=createClient{followRedirects=false}
        val api=SyncApi(client){"https://localhost"}
        val file1=File.createTempFile("personalka-protected-one",".db").also{it.delete()}
        val file2=File.createTempFile("personalka-protected-two",".db").also{it.delete()}
        val db1=personalkaDatabase(file1.absolutePath);var db2=personalkaDatabase(file2.absolutePath)
        val prefs1=MemoryPrefs().apply{putString("sync.device",devices[0])};val prefs2=MemoryPrefs().apply{putString("sync.device",devices[1])}
        fun ordinary(db:com.akenory.personalka.data.db.PersonalkaDatabase,i:Int)=OwnerProtectedOrdinaryLedgerProof(db,api,client,{"https://localhost"},
            {AssistantMobileCredential(keys[i].installation,keys[i].secret)},{if(i==0)clock1 else clock2})
        val ledger1=ordinary(db1,0);var ledger2=ordinary(db2,1)
        fun sync(db:com.akenory.personalka.data.db.PersonalkaDatabase,i:Int,ledger:OwnerProtectedOrdinaryLedgerProof)=
            SyncRepository(db,api,MemoryTokens(tokens[i]),if(i==0)prefs1 else prefs2,owner={"a@example.test"},
                protectedProof=ProtectedPlanLedgerProof(db,client,canonicalClockProof=true){"https://localhost"},protectedOrdinary=ledger,protectedCalendar=CalendarRepository(db){if(i==0)clock1 else clock2}){if(i==0)clock1 else clock2}
        val sync1=sync(db1,0,ledger1);var sync2=sync(db2,1,ledger2)
        try{
            val settings=SettingsRepository(db1){clock1}
            settings.completeFirstRun(CoachName("Fixture","Coach"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val kid=ClientRepository(db1){clock1++}.create(ClientDraft("Fixture","Client"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            val cal1=CalendarRepository(db1){clock1};var cal2=CalendarRepository(db2){clock2}
            clock1+=1000
            val id=assertNotNull(assertIs<SaveResult.Saved>(cal1.forms.create(TrainingDraft(LocalDateTime(2026,12,26,16,0),pt,listOf(kid),null,place,50))).createdId)
            val ref=DiaryRowRef("training",id)
            now=clock1+1000;clock2=now
            assertTrue(sync1.connect());assertEquals(Attach.Done,sync2.attach())
            assertEquals(0,db1.syncDao().pending());assertEquals(0,db2.syncDao().pending())
            val rows=api.pull(tokens[0],SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
            val bases=rows.filter{it["entity"]!!.jsonPrimitive.content in setOf("training","participation","client")}.map{
                DiaryCanonicalBase(DiaryRowRef(it["entity"]!!.jsonPrimitive.content,it["id"]!!.jsonPrimitive.content),it["seq"]!!.jsonPrimitive.long,it["data"]!!.jsonObject)
            }
            val base=bases.single{it.ref==ref}
            database.tx{c->
                val requests=sessions.map{session->
                    c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id,reviewed_at) VALUES (?,?,now())",owner,session)
                    assertNotNull(c.queryOne("SELECT request_id::text FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?",owner,session){it.getString(1)})
                }
                val cursor=assertNotNull(c.queryOne("SELECT max(seq) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)})
                for(i in 0..1)assertTrue(binding.report(c,sessions[i],requests[i],keys[i].installation,hash(keys[i].secret),devices[i],cursor,0,"protected_v1"))
                for(i in 0..1){assertTrue(binding.approve(c,requests[i],assertNotNull(binding.roster(c).snapshot)));assertTrue(binding.bind(c,sessions[i],requests[i],keys[i]))}
            }
            assertTrue(ledger1.activate(epoch,bases));assertTrue(ledger2.activate(epoch,bases))
            // A2 offline edits started BEFORE assistant protection. Its original canonical base is still retained.
            clock2=now+86_400_000
            cal2.diaries.savePlan(id,"Offline first from faster clock")
            cal2.diaries.savePlan(id,"Offline second same clock")
            val local2=assertNotNull(db2.trainingDao().training(id))
            assertTrue(database.tx{registry.mark(it,"training",id,base.seq,epoch)})
            clock1=now-86_400_000
            cal1.diaries.savePlan(id,"Accepted from slower clock")
            assertTrue(sync1.sync());assertEquals(0,db1.syncDao().pending())
            val canonical1=assertNotNull(db1.trainingDao().training(id))
            assertEquals("Accepted from slower clock",canonical1.plan)
            assertEquals(now,canonical1.sync.updatedAt)
            // Unrelated ordinary new row from other device, same sync cycle as stale protected change.
            val unrelated=ClientRepository(db2){now}.create(ClientDraft("Fixture","Unrelated"))
            assertTrue(sync2.sync());assertEquals(1,sync2.state.value.protectedConflicts)
            assertEquals(1,db2.syncDao().pending());assertEquals(local2,db2.trainingDao().training(id))
            val conflict=assertNotNull(ledger2.conflict(ref))
            assertEquals(base.row,conflict.base);assertEquals("Offline second same clock",conflict.local?.get("plan")?.jsonPrimitive?.content)
            assertEquals("Accepted from slower clock",conflict.server?.get("plan")?.jsonPrimitive?.content)
            assertTrue(sync1.sync());assertNotNull(db1.clientDao().client(unrelated))
            db2.close();db2=personalkaDatabase(file2.absolutePath);ledger2=ordinary(db2,1);sync2=sync(db2,1,ledger2);cal2=CalendarRepository(db2){clock2}
            assertTrue(sync2.sync());assertEquals(1,sync2.state.value.protectedConflicts)
            assertEquals(local2,db2.trainingDao().training(id));assertEquals(conflict.base,assertNotNull(ledger2.conflict(ref)).base)
            // Same server millisecond, another legitimate A1 edit. A2 retains its losing local text + first base and sees latest server.
            cal1.diaries.savePlan(id,"Accepted second on same server millisecond")
            assertTrue(sync1.sync());assertEquals(now+1,db1.trainingDao().training(id)?.sync?.updatedAt)
            assertTrue(sync2.sync());val latest=assertNotNull(ledger2.conflict(ref))
            assertEquals("Accepted second on same server millisecond",latest.server?.get("plan")?.jsonPrimitive?.content)
            assertEquals("Offline second same clock",latest.local?.get("plan")?.jsonPrimitive?.content)
            assertEquals(base.row,latest.base);assertEquals(1,db2.syncDao().pending())
            assertEquals(0,db1.syncDao().pending())
            // Unprotected legacy tombstone still travels through original ordinary sync on both devices.
            now+=2000
            val deletion=buildJsonObject{put("entity","client");put("id",unrelated);put("version",0);put("updated_at",now+1000);put("deleted_at",now+1000);put("data",JsonObject(emptyMap()))}
            assertEquals("accepted",api.push(tokens[0],SyncRules.SCHEMA_VERSION,devices[0],listOf(deletion))["results"]!!.jsonArray.single().jsonObject["status"]!!.jsonPrimitive.content)
            assertTrue(sync1.sync());assertTrue(sync2.sync());assertNull(db1.clientDao().client(unrelated));assertNull(db2.clientDao().client(unrelated))
            assertEquals(1,db2.syncDao().pending())
            // Explicit narrow user keep-plan preview. A stale preview cannot change local data.
            val stalePreview=sync2.protectedPlanPreviews().single{it.trainingId==id}
            cal1.diaries.savePlan(id,"Third server plan after preview")
            assertTrue(sync1.sync());assertTrue(sync2.sync())
            assertFalse(sync2.confirmProtectedPlan(stalePreview));assertEquals(local2,db2.trainingDao().training(id))
            val confirmed=sync2.protectedPlanPreviews().single{it.trainingId==id}
            assertEquals("Offline second same clock",confirmed.localPlan);assertEquals("Third server plan after preview",confirmed.serverPlan)
            assertTrue(sync2.confirmProtectedPlan(confirmed))
            assertTrue(sync2.sync());assertEquals(0,db2.syncDao().pending());assertEquals(0,sync2.state.value.protectedConflicts)
            assertTrue(sync1.sync());assertEquals("Offline second same clock",db1.trainingDao().training(id)?.plan)
        }finally{
            db1.close();db2.close()
            for(file in listOf(file1,file2))listOf("","-wal","-shm","-journal").forEach{File(file.absolutePath+it).delete()}
        }
    }
}
