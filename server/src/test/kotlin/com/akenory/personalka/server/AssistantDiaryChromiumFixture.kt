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
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.atomic.AtomicLong

/** CI-only Chromium harness with actual Kotlin mobile Room worker. No SMTP, no nonfixture database or identities. */
object AssistantDiaryChromiumFixture {
    @JvmStatic fun main(args:Array<String>){
        val env=System.getenv()
        require(env["TRENER_DB_URL"]=="jdbc:postgresql://127.0.0.1:5432/assistant_diary_browser_test")
        require(env["TRENER_DB_USER"]=="assistant_fixture")
        require(env["TRENER_DOMAIN"]=="assistant.example.test"&&env["TRENER_HOST"]=="127.0.0.1"&&env["TRENER_PORT"]=="8090")
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val other="0193a1b2-0000-7000-8000-00000000000b"
        require(env["TRENER_ASSISTANT_COACH_ID"]==owner)
        val device="0193a1b2-1111-7000-8000-00000000001a"
        val epoch="fixture-diary-chromium"
        val config=ServerConfig.fromEnv(env)
        val access=requireNotNull(AssistantAccess.fromEnv(config.domain,env));require(access.mode==AssistantMode.DURABLE_OTP)
        val temp=Path.of(requireNotNull(env["RUNNER_TEMP"])).toAbsolutePath().normalize()
        val capture=Path.of(requireNotNull(env["ASSISTANT_OTP_CAPTURE"])).toAbsolutePath().normalize()
        require(capture.parent==temp&&capture.fileName.toString()=="assistant-diary-browser-code")
        val mailer=object:Mailer{
            override suspend fun send(to:String,subject:String,text:String){
                require(to=="a@example.test")
                val code=requireNotNull(Regex("[0-9]{6}").find(text)?.value)
                val admin=subject.startsWith("Код входа в админку:")
                if(!admin)require(!subject.contains(code))
                val part=Files.createTempFile(temp,"assistant-otp-",".tmp",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
                try{
                    Files.writeString(part,code)
                    Files.move(part,if(admin)temp.resolve("assistant-diary-browser-admin-code")else capture,
                        StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
                }finally{Files.deleteIfExists(part)}
            }
        }
        val serverDb=Database.connect(config)
        val auth=Auth(mailer,setOf("a@example.test"))
        val clock=AtomicLong(ClubTime.toMillis(LocalDateTime(2026,12,26,15,40)))
        val tokenAndSession=runBlocking{serverDb.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test")){
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",id,email,"Fixture",Passwords().hash("Fixture-only-password-123"))
                c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",id)
            }
            // Diary scope synthetic only; owner browser must still enable master+schedule read via actual admin.
            c.update("INSERT INTO assistant_grant(coach_id,diary_read,diary_create) VALUES(?,true,true)",owner)
            val token=auth.accounts.openSession(c,owner,"Fixture mobile")
            token to requireNotNull(auth.accounts.session(c,token)).second
        }}
        val (token,session)=tokenAndSession
        val stage=AssistantDiaryWireStage(session,device,epoch)
        val engine=embeddedServer(Netty,port=config.port,host=config.host){
            trener(serverDb,auth=auth,sync=Sync{clock.get()},assistant=access,
                syncFenceProof=OwnerSyncFenceProof(owner,mapOf(session to device),ordinarySession=session){clock.get()},assistantDiaryWire=stage)
        }.start(wait=false)
        val local=inMemoryPersonalkaDatabase()
        val client=HttpClient(CIO){
            defaultRequest{
                header("X-Personalka-Proof-Device",device);header("X-Personalka-Proof-Capability","single_executor_proof_v1");header("X-Personalka-Proof-Epoch",epoch)
            }
        }
        try{runBlocking{
            val settings=SettingsRepository(local){clock.get()}
            settings.completeFirstRun(CoachName("Fixture","Coach"),ReferenceRules.defaultPlaces,ReferenceRules.defaultTypes)
            val calendar=CalendarRepository(local){clock.get()}
            calendar.reminders.saveDiary(true)
            val kid=ClientRepository(local){clock.incrementAndGet()}.create(ClientDraft("Тестовый","Клиент"))
            val pt=settings.types.first().single{it.shortName=="ПТ"}.id
            val place=settings.places.first().single{it.shortName=="ББ"}.id
            val source=(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,26,13,0),pt,listOf(kid),null,place,50)) as SaveResult.Saved).createdId!!
            val next=(calendar.forms.create(TrainingDraft(LocalDateTime(2026,12,27,13,0),pt,listOf(kid),null,place,50)) as SaveResult.Saved).createdId!!
            clock.addAndGet(1000);calendar.cards.closeEnded();clock.addAndGet(1000)
            val p=local.trainingDao().participationsOf(source).single().id
            val api=SyncApi(client){"http://127.0.0.1:8090"}
            val ordinary=ProtectedPlanLedgerProof(local,client){"http://127.0.0.1:8090"}
            val ledger=ProtectedDiaryLedgerProof(local)
            val sync=SyncRepository(local,api,MemoryTokens(token),MemoryPrefs().apply{putString("sync.device",device)},owner={"a@example.test"},protectedProof=ordinary){clock.get()}
            check(sync.connect())
            val rows=api.pull(token,SyncRules.SCHEMA_VERSION,0,500)["changes"]!!.jsonArray.map{it.jsonObject}
            val bases=listOf(DiaryRowRef("training",source),DiaryRowRef("participation",p),DiaryRowRef("training",next)).map{ref->
                val row=rows.single{it["entity"]==JsonPrimitive(ref.entity)&&it["id"]==JsonPrimitive(ref.id)}
                DiaryCanonicalBase(ref,row["seq"]!!.jsonPrimitive.long,row["data"]!!.jsonObject)
            }
            check(ledger.enable(epoch,bases))
            serverDb.tx{it.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)}
            Files.writeString(temp.resolve("assistant-diary-browser-ready"),"ready")
            val worker=AssistantDiaryWireProofClient(local,calendar,sync,ledger,client,{"http://127.0.0.1:8090"},{clock.get()})
            while(true){
                val waiting=serverDb.tx{c->c.queryOne("SELECT count(*) FROM assistant_diary_wire_proof_intent WHERE coach_id=? AND state IN ('QUEUED','RESERVED','COMMITTED')",owner){it.getInt(1)}?:0}
                if(waiting>0){
                    clock.addAndGet(1000)
                    val outcome=worker.runNext(token,device,epoch)
                    check(outcome?.state=="ACKNOWLEDGED"){"synthetic worker did not acknowledge"}
                    check(local.syncDao().pending()==0)
                    check(local.trainingDao().training(source)?.fact=="Synthetic browser fact")
                    check(local.trainingDao().participationsOf(source).single().behavior=="Synthetic browser behavior")
                    check(local.trainingDao().training(next)?.plan=="Synthetic browser plan")
                    Files.writeString(temp.resolve("assistant-diary-browser-done"),"acknowledged")
                }else delay(250)
            }
        }}finally{client.close();local.close();engine.stop(1000,2000)}
    }
}
