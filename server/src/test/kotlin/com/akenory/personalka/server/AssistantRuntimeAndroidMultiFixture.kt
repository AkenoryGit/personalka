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
import java.security.SecureRandom
import java.util.Base64

/** Disposable two-online-phone fixture. All owner decisions use actual browser admin, actual mobile report/bind. */
object AssistantRuntimeAndroidMultiFixture{
    @JvmStatic fun main(args:Array<String>){
        val env=System.getenv()
        require(env["TRENER_DB_URL"]=="jdbc:postgresql://127.0.0.1:5432/assistant_multi_android_test")
        require(env["TRENER_DB_USER"]=="assistant_fixture")
        require(env["TRENER_DOMAIN"]=="assistant.example.test"&&env["TRENER_HOST"]=="127.0.0.1"&&env["TRENER_PORT"]=="8090")
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val linkedFixture=env["ASSISTANT_LINKED_RESULT_FIXTURE"]=="yes"
        require(env["ASSISTANT_LINKED_RESULT_FIXTURE"]==null||linkedFixture)
        require(!linkedFixture||env["ASSISTANT_RESULT_FIXTURE"]=="yes")
        require(env["TRENER_ASSISTANT_COACH_ID"]==owner)
        val config=ServerConfig.fromEnv(env).copy(adminEmails=setOf("a@example.test"))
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
        runBlocking{db.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",owner,"a@example.test","Fixture",passwords.hash("Fixture-only-password-123"))
            c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",owner)
            val other="0193a1b2-0000-7000-8000-00000000000b"
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,?,now())",other,"b@example.test","Fixture B",passwords.hash("Fixture-only-password-123"))
            c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",other)
            if(linkedFixture){
                // Only synthetic unrelated-owner data, never read by owner A. Exact digest is checked by workflow.
                val stamp=System.currentTimeMillis()
                val bClient="0193a1b2-0000-7000-8000-0000000000b1"
                val bResult="0193a1b2-0000-7000-8000-0000000000b2"
                fun common(id:String)=buildJsonObject{put("id",id);put("coachId",other);put("version",1);put("createdAt",stamp);put("updatedAt",stamp);put("deletedAt",JsonNull)}
                val client=JsonObject(common(bClient)+buildJsonObject{put("lastName","Runtime");put("firstName","Diary");put("status","ACTIVE")})
                val result=JsonObject(common(bResult)+buildJsonObject{put("clientId",bClient);put("date","2025-09-10");put("style","BACKSTROKE");put("distanceM",50);put("poolM",25);put("timeCs",4411);put("kind","COMPETITION");put("eventName","Fixture B independent meet");put("note",JsonNull)})
                for((entity,id,data)in listOf(Triple("client",bClient,client),Triple("result",bResult,result))){
                    check(c.update("INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id) VALUES(?,?,?,1,?,'fixture-b',?::jsonb,nextval('sync_seq'),?)",other,entity,id,stamp,data.toString(),other)==1)
                }
            }
            check(grants.save(c,auth.accounts,0,true,true))
        }}

        // Exercise the real scoped runtime, with the separate result flag only in this synthetic fixture.
        val resultFixture=env["ASSISTANT_RESULT_FIXTURE"]=="yes"
        require(env["ASSISTANT_RESULT_FIXTURE"]==null||resultFixture)
        val keyFile=Files.createTempFile(temp,"assistant-multi-key-",".json",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
        val key=ByteArray(32).also{SecureRandom().nextBytes(it)}
        try{
            Files.writeString(keyFile,buildJsonObject{put("active","fixture-online");put("keys",buildJsonObject{put("fixture-online",Base64.getEncoder().encodeToString(key))})}.toString())
        }finally{key.fill(0)}
        val flags=mapOf(AssistantWriteRuntime.PROFILE to "scoped",AssistantWriteRuntime.KEY_FILE to keyFile.toString())+
            (if(resultFixture)mapOf(AssistantWriteRuntime.RESULT_PROFILE to "enabled")else emptyMap())+
            (if(linkedFixture)mapOf("TRENER_ASSISTANT_LINKED_RESULT_PROFILE" to "enabled")else emptyMap())
        val runtime=requireNotNull(runBlocking{AssistantWriteRuntime.prepare(db,auth,access,config,System::currentTimeMillis,flags)})
        check((runtime.result!=null)==resultFixture)
        val engine=embeddedServer(Netty,port=config.port,host=config.host){
            trener(db,auth=auth,assistant=access,assistantWriteRuntime=runtime,mcpClient=if(linkedFixture)McpClientConfig.managed() else null)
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
        }}finally{engine.stop(1000,2000);keyFile?.let{Files.deleteIfExists(it)}}
    }
}
