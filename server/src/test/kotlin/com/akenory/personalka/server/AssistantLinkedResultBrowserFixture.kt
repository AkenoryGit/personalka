package com.akenory.personalka.server

import com.akenory.personalka.domain.result.SwimEvent
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.sql.Connection
import java.util.concurrent.atomic.AtomicBoolean

/** Disposable actual Chromium rendering/auth/CSRF proof, never part of main server runtime.
 * Classification is a synthetic fake; actual linked planner/worker has separate E2E proof. */
object AssistantLinkedResultBrowserFixture{
    @JvmStatic fun main(args:Array<String>){
        val env=System.getenv()
        require(env["TRENER_TEST_DB_URL"]=="jdbc:postgresql://127.0.0.1:5432/assistant_linked_browser_test")
        require(env["TRENER_TEST_DB_USER"]=="assistant_fixture")
        val owner="0193a1b2-0000-7000-8000-00000000000a"
        val access=requireNotNull(AssistantAccess.fromEnv("assistant.example.test",mapOf(
            "TRENER_ASSISTANT_ENABLED" to "true","TRENER_ASSISTANT_COACH_ID" to owner,"TRENER_ASSISTANT_MODE" to "durable_otp")))
        val db=Database.connect(TestDb.fresh())
        val auth=Auth(NoMailer,setOf("a@example.test"))
        val now=System::currentTimeMillis
        val grants=AssistantGrants(access,now)
        val cookie=runBlocking{db.tx{c->
            c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",owner,"a@example.test","Fixture")
            check(grants.save(c,auth.accounts,0,true,true))
            check(grants.saveCompetitionResultScope(c,auth.accounts,grants.status(c,auth.accounts).revision,true){true})
            requireNotNull(grants.open(c,auth.accounts,"a@example.test",grants.status(c,auth.accounts).revision))
        }}
        val accepted=AtomicBoolean(false)
        val confirmed=AtomicBoolean(false)
        val store=object:AssistantCompetitionResultBrowserStore{
            override fun browserCsrf(c:Connection,key:String?)=grants.csrf(c,auth.accounts,key)
            override fun previewBrowser(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserView?=error("composite preview required")
            override fun previewOutcome(c:Connection,key:String,csrf:String?,exactName:String,date:LocalDate,event:SwimEvent,timeCs:Int,title:String):AssistantCompetitionResultBrowserOutcome{
                check(c.isReadOnly)
                if(!sameText(browserCsrf(c,key),csrf))return AssistantCompetitionResultBrowserOutcome.Denied
                val refusal=AssistantCompetitionResultBrowserRefusal.entries.find{exactName=="Fixture "+it.name}
                if(refusal!=null)return AssistantCompetitionResultBrowserOutcome.Refused(refusal)
                if(exactName!="Fixture Unique")return AssistantCompetitionResultBrowserOutcome.Refused(AssistantCompetitionResultBrowserRefusal.CLIENT_NOT_FOUND)
                if(title!="Fixture canonical meet <tag>")return AssistantCompetitionResultBrowserOutcome.Refused(AssistantCompetitionResultBrowserRefusal.TITLE_CONFLICT)
                accepted.set(true)
                return AssistantCompetitionResultBrowserOutcome.Prepared(AssistantCompetitionResultBrowserView("fixture-linked-command","Fixture Unique <tag>",date,event,timeCs,
                    "Fixture canonical meet <tag>","a".repeat(43),AssistantCompetitionResultBrowserKind.LINKED_START))
            }
            private fun same(c:Connection,key:String,csrf:String?,id:String,secret:String)=
                accepted.get()&&sameText(browserCsrf(c,key),csrf)&&id=="fixture-linked-command"&&secret=="a".repeat(43)
            override fun confirmBrowser(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
                check(!c.isReadOnly)
                if(!same(c,key,csrf,id,secret))return null
                confirmed.set(true)
                return "QUEUED"
            }
            override fun browserStatus(c:Connection,key:String,csrf:String?,id:String,secret:String):String?{
                check(c.isReadOnly)
                return "QUEUED".takeIf{confirmed.get()&&same(c,key,csrf,id,secret)}
            }
        }
        val tmp=Path.of(requireNotNull(env["RUNNER_TEMP"])).toAbsolutePath().normalize()
        val cookieFile=tmp.resolve("fixture-linked-browser-cookie")
        Files.createFile(cookieFile,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
        try{
            Files.writeString(cookieFile,cookie)
            embeddedServer(Netty,port=8090,host="127.0.0.1"){routing{
                get("/health"){call.respondText("linked-fixture")}
                assistantCompetitionResultBrowserProof(db,access,now,store)
            }}.start(wait=true)
        }finally{Files.deleteIfExists(cookieFile)}
    }
}
