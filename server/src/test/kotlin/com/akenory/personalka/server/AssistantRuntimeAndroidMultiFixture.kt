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

/** Disposable two-online-phone fixture. All owner decisions use actual browser admin, actual mobile report/bind. */
object AssistantRuntimeAndroidMultiFixture{
    @JvmStatic fun main(args:Array<String>){
        val env=System.getenv()
        require(env["TRENER_DB_URL"]=="jdbc:postgresql://127.0.0.1:5432/assistant_multi_android_test")
        require(env["TRENER_DB_USER"]=="assistant_fixture")
        require(env["TRENER_DOMAIN"]=="assistant.example.test"&&env["TRENER_HOST"]=="127.0.0.1"&&env["TRENER_PORT"]=="8090")
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        require(env["TRENER_ASSISTANT_COACH_ID"]==owner)
        val config=ServerConfig.fromEnv(env)
        val access=requireNotNull(AssistantAccess.fromEnv(config.domain,env));require(access.mode==AssistantMode.DURABLE_OTP)
        val temp=Path.of(requireNotNull(env["RUNNER_TEMP"])).toAbsolutePath().normalize()
        val mailer=object:Mailer{
            override suspend fun send(to:String,subject:String,text:String){
                require(to=="a@example.test")
                val code=requireNotNull(Regex("[0-9]{6}").find(text)?.value)
                val target=temp.resolve(if(subject.startsWith("Код входа в админку:"))"assistant-multi-admin-code"else "assistant-multi-browser-code")
                val part=Files.createTempFile(temp,"assistant-multi-otp-",".tmp",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
                try{Files.writeString(part,code);Files.move(part,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)}finally{Files.deleteIfExists(part)}
            }
        }
        val db=Database.connect(config)
        val passwords=Passwords();val auth=Auth(mailer,setOf("a@example.test"),passwords)
        val grants=AssistantGrants(access,System::currentTimeMillis)
        val enrollment=AssistantEnrollmentRequestProof(owner,bindingEnabled=true,workerEnabled=true,cohortEnabled=true)
        val cohort=requireNotNull(enrollment.cohort)
        val lease=AssistantInstallationLeaseProof(owner)
        val registry=OwnerProtectedCasProof(owner,lease,System::currentTimeMillis)
        runBlocking{db.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",owner,"a@example.test","Fixture",passwords.hash("Fixture-only-password-123"))
            c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",owner)
            check(grants.save(c,auth.accounts,0,true,true))
            c.update("UPDATE assistant_grant SET schedule_move_write=true,diary_read=true,diary_create=true,revision=revision+1 WHERE coach_id=?",owner)
        }}
        val engine=embeddedServer(Netty,port=config.port,host=config.host){
            trener(db,auth=auth,assistant=access,assistantEnrollmentProof=enrollment,protectedCasProof=registry,
                assistantTypedMove=AssistantTypedMoveStage(0,"","",canonicalClockProof=true,lease=lease,runtimePriming=true,cohort=cohort,registry=registry),
                assistantDiaryWire=AssistantDiaryWireStage(0,"","",canonicalClockProof=true,lease=lease,runtimePriming=true,cohort=cohort,registry=registry))
        }.start(wait=false)
        try{runBlocking{
            Files.writeString(temp.resolve("assistant-multi-ready"),"ready")
            val marker=temp.resolve("assistant-multi-params")
            while(true){
                if(!Files.exists(marker)){
                    val params=db.tx{c->
                        val bound=c.query("""SELECT r.request_id::text FROM assistant_enrollment_request r JOIN coach_session s ON s.id=r.session_id AND s.coach_id=r.coach_id
                            JOIN assistant_installation_proof i ON i.session_id=s.id AND i.coach_id=s.coach_id AND NOT i.revoked AND i.request_id=r.request_id
                            WHERE r.coach_id=? AND r.bound_at IS NOT NULL AND s.expires_at>now() ORDER BY s.id""",owner){it.getString(1)}
                        if(bound.size!=2)return@tx null
                        val planned=c.query("SELECT data->>'start' FROM sync_row WHERE owner=? AND entity='training' AND data->>'status'='PLANNED' AND deleted_at IS NULL ORDER BY data->>'start'",owner){it.getString(1)}
                        val done=c.query("SELECT data->>'start' FROM sync_row WHERE owner=? AND entity='training' AND data->>'status'='DONE' AND deleted_at IS NULL",owner){it.getString(1)}
                        check(planned.size==2&&done.size==1)
                        val target=ClubTime.now(ClubTime.toMillis(LocalDateTime.parse(planned.first()))+30*60_000L).toString()
                        buildJsonObject{put("selectedRequest",bound.first());put("moveOld",planned.first());put("moveNew",target);put("guardTarget",ClubTime.now(ClubTime.toMillis(LocalDateTime.parse(target))+30*60_000L).toString());put("diaryDate",done.single().substring(0,10));put("diaryNext",planned.last())}
                    }
                    if(params!=null)Files.writeString(marker,params.toString())
                }
                delay(300)
            }
        }}finally{engine.stop(1000,2000)}
    }
}
