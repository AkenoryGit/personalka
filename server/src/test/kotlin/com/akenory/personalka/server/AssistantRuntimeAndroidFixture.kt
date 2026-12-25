package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions

/** Disposable online Android proof. Starts enrollment-only, then exact bound fixture session after synthetic review.
 * No production config, SMTP, actual identities, or direct mobile worker invocation on server. */
object AssistantRuntimeAndroidFixture{
    @JvmStatic fun main(args:Array<String>){
        val env=System.getenv()
        require(env["TRENER_DB_URL"]=="jdbc:postgresql://127.0.0.1:5432/assistant_runtime_android_test")
        require(env["TRENER_DB_USER"]=="assistant_fixture")
        require(env["TRENER_DOMAIN"]=="assistant.example.test"&&env["TRENER_HOST"]=="127.0.0.1"&&env["TRENER_PORT"]=="8090")
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        require(env["TRENER_ASSISTANT_COACH_ID"]==owner)
        val config=ServerConfig.fromEnv(env)
        val access=requireNotNull(AssistantAccess.fromEnv(config.domain,env));require(access.mode==AssistantMode.DURABLE_OTP)
        val temp=Path.of(requireNotNull(env["RUNNER_TEMP"])).toAbsolutePath().normalize()
        val capture=temp.resolve("assistant-runtime-code")
        val mailer=object:Mailer{
            override suspend fun send(to:String,subject:String,text:String){
                require(to=="a@example.test")
                val code=requireNotNull(Regex("[0-9]{6}").find(text)?.value)
                val part=Files.createTempFile(temp,"assistant-runtime-otp-",".tmp",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
                try{Files.writeString(part,code);Files.move(part,capture,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)}finally{Files.deleteIfExists(part)}
            }
        }
        var db=Database.connect(config)
        val passwords=Passwords()
        val auth=Auth(mailer,setOf("a@example.test"),passwords)
        val grants=AssistantGrants(access,System::currentTimeMillis)
        val enrollment=AssistantEnrollmentRequestProof(owner,bindingEnabled=true)
        runBlocking{db.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",owner,"a@example.test","Fixture",passwords.hash("Fixture-only-password-123"))
            c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",owner)
            check(grants.save(c,auth.accounts,0,true,true))
            c.update("UPDATE assistant_grant SET schedule_move_write=true,diary_read=true,diary_create=true,revision=revision+1 WHERE coach_id=?",owner)
        }}
        var engine=embeddedServer(Netty,port=config.port,host=config.host){
            trener(db,auth=auth,assistant=access,assistantEnrollmentProof=enrollment)
        }.start(wait=false)
        try{runBlocking{
            Files.writeString(temp.resolve("assistant-runtime-ready"),"ready")
            val binding=requireNotNull(enrollment.binding)
            val deadline=System.currentTimeMillis()+600_000
            var selected:Pair<Long,String>?=null
            while(selected==null&&System.currentTimeMillis()<deadline){
                selected=db.tx{c->
                    val requests=enrollment.requests(c)
                    if(requests.size==1){
                        val r=requests.single()
                        if(r.reviewedAt==null)check(enrollment.reviewed(c,r.requestId))
                        val roster=binding.roster(c)
                        if(r.bindingState=="reported"&&roster.snapshot!=null)check(binding.approve(c,r.requestId,roster.snapshot))
                    }
                    c.queryOne("""SELECT session_id,device_id FROM assistant_installation_proof WHERE coach_id=? AND request_id IS NOT NULL AND NOT revoked
                        AND session_id IS NOT NULL AND (SELECT count(*) FROM coach_session WHERE coach_id=? AND expires_at>now())=1""",owner,owner){it.getLong(1) to it.getString(2)}
                }
                if(selected==null)delay(300)
            }
            val (session,device)=requireNotNull(selected){"fixture binding timed out"}
            val epoch="fixture-runtime-android"
            val lease=AssistantInstallationLeaseProof(owner,reviewRequired=true)
            val params=db.tx{c->
                val planned=c.query("SELECT data->>'start' FROM sync_row WHERE owner=? AND entity='training' AND data->>'status'='PLANNED' AND deleted_at IS NULL ORDER BY data->>'start'",owner){it.getString(1)}
                val done=c.query("SELECT data->>'start' FROM sync_row WHERE owner=? AND entity='training' AND data->>'status'='DONE' AND deleted_at IS NULL",owner){it.getString(1)}
                check(planned.size==2&&done.size==1)
                val target=ClubTime.now(ClubTime.toMillis(LocalDateTime.parse(planned.first()))+30*60_000L).toString()
                buildJsonObject{put("moveOld",planned.first());put("moveNew",target);put("diaryDate",done.single().substring(0,10));put("diaryNext",planned.last())}
            }
            val phoneBound=temp.resolve("assistant-runtime-phone-bound")
            val bindDeadline=System.currentTimeMillis()+45_000
            while(!Files.exists(phoneBound)&&System.currentTimeMillis()<bindDeadline)delay(200)
            check(Files.exists(phoneBound)){"fixture local vault bind not confirmed"}
            // Explicit synthetic fence only after exact binding. No actual user account or real data.
            engine.stop(1000,2000)
            db=Database.connect(config)
            db.tx{c->c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)}
            engine=embeddedServer(Netty,port=config.port,host=config.host){
                trener(db,auth=auth,assistant=access,
                    assistantEnrollmentProof=AssistantEnrollmentRequestProof(owner,bindingEnabled=true,workerEnabled=true),
                    syncFenceProof=OwnerSyncFenceProof(owner,mapOf(session to device),ordinarySession=session,canonicalClockProof=true,now=System::currentTimeMillis),
                    assistantTypedMove=AssistantTypedMoveStage(session,device,epoch,canonicalClockProof=true,lease=lease,runtimePriming=true),
                    assistantDiaryWire=AssistantDiaryWireStage(session,device,epoch,canonicalClockProof=true,lease=lease,runtimePriming=true))
            }.start(wait=false)
            Files.writeString(temp.resolve("assistant-runtime-active"),params.toString())
            while(true)delay(1000)
        }}finally{engine.stop(1000,2000)}
    }
}
