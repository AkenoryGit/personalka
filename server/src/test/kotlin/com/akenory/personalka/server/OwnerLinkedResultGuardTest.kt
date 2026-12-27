package com.akenory.personalka.server

import com.akenory.personalka.domain.sync.SyncRules
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import kotlin.test.*

/** Synthetic server guard/ordinary HTTP proof only; no linked issue, grant or production data. */
class OwnerLinkedResultGuardTest {
    @Test fun exactLinkedReservationProtectsStartResultAndOnlyStructuralParents()=testApplication {
        val db=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val now=1_800_000_000_000L
        val tokens=db.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test")){
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",id,email,"Fixture")
                c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",id)
            }
            listOf(auth.accounts.openSession(c,owner,"Fixture A"),auth.accounts.openSession(c,other,"Fixture B"))
        }
        val lease=AssistantInstallationLeaseProof(owner)
        val guard=OwnerProtectedCasProof(owner,lease){now}
        val binding=AssistantInstallationBindingProof(owner)
        val epoch="fixture-linked-epoch";val command="fixture-linked-command"
        val resultId="0193a1b2-1000-7000-8000-000000000001"
        val dupId="0193a1b2-1000-7000-8000-000000000002"
        val cardId="0193a1b2-1000-7000-8000-000000000003"
        val cardDup="0193a1b2-1000-7000-8000-000000000004"
        fun row(id:String,v:Int=1,t:Long=now-1000,content:JsonObjectBuilder.()->Unit)=buildJsonObject{
            put("id",id);put("coachId","fixture-local");put("createdAt",now-1000);put("version",v);put("updatedAt",t);put("deletedAt",JsonNull);content()
        }
        val co=row("c"){put("name","Fixture meet");put("date","2026-12-26");put("poolM",25);put("items","")}
        val entry=row("e"){put("competitionId","c");put("clientId","kid");put("handedIn","")}
        val kid=row("kid"){put("status","ACTIVE");put("firstName","Fixture")}
        fun start(id:String="s",result:String?=null,clientId:String="kid",compId:String="c",entryId:String="e",v:Int=1,t:Long=now-1000)=row(id,v,t){
            put("competitionId",compId);put("entryId",entryId);put("clientId",clientId);put("style","FREESTYLE");put("distanceM",25)
            put("entryCs",2000);put("resultCs",result?.let{JsonPrimitive(1975)}?:JsonNull);put("resultId",result?.let(::JsonPrimitive)?:JsonNull);put("place",JsonNull)
        }
        fun result(id:String,kidId:String="kid",date:String="2026-12-26",time:Int=1975,t:Long=now)=row(id,1,t){
            put("clientId",kidId);put("date",date);put("style","FREESTYLE");put("distanceM",25);put("poolM",25)
            put("kind","COMPETITION");put("timeCs",time);put("eventName","Fixture meet");put("note",JsonNull)
        }
        fun change(entity:String,d:JsonObject,deleted:Long?=null)=buildJsonObject{
            put("entity",entity);put("id",d["id"]!!);put("version",d["version"]!!);put("updated_at",d["updatedAt"]!!)
            put("deleted_at",deleted?.let(::JsonPrimitive)?:JsonNull);put("data",d)
        }
        application{trener(db,auth=auth,sync=Sync{now})}
        val client=createClient{followRedirects=false}
        suspend fun push(token:String,device:String,vararg rows:JsonObject):List<String>{
            val response=client.post("/api/v1/sync/push"){
                bearerAuth(token);setBody(TextContent(buildJsonObject{put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("changes",JsonArray(rows.toList()))}.toString(),ContentType.Application.Json))
            };assertEquals(HttpStatusCode.OK,response.status)
            return Json.parseToJsonElement(response.bodyAsText()).jsonObject["results"]!!.jsonArray.map{it.jsonObject["status"]!!.jsonPrimitive.content}
        }
        fun seq(c:java.sql.Connection,e:String,id:String)=assertNotNull(c.queryOne(
            "SELECT seq FROM sync_row WHERE owner=? AND entity=? AND id=?",owner,e,id){it.getLong(1)})
        fun refs(c:java.sql.Connection)=OwnerProtectedCasProof.LinkedRefs("s",seq(c,"competition_start","s"),"e",seq(c,"competition_entry","e"),"c",seq(c,"competition","c"),"kid",seq(c,"client","kid"))
        val initial=listOf(change("competition",co),change("competition_entry",entry),change("client",kid),change("competition_start",start()))
        assertEquals(List(4){"accepted"},push(tokens[0],"A",*initial.toTypedArray()))
        assertEquals(List(4){"accepted"},push(tokens[1],"B",*initial.toTypedArray()))
        val first=db.tx{c->
            val r=refs(c)
            assertFalse(guard.reserveResult(c,resultId,epoch,command,result(resultId))) // detached cannot bypass exact live start
            assertTrue(guard.reserveLinkedResult(c,r,resultId,epoch,command,result(resultId)))
            assertTrue(guard.reserveLinkedResult(c,r,resultId,epoch,command,result(resultId)))
            assertFalse(guard.canInsertResult(c,resultId,epoch,command,result(resultId)))
            assertFalse(guard.releaseUncommittedResult(c,resultId,epoch,command))
            r
        }
        assertEquals(listOf("protected_conflict","protected_conflict"),push(tokens[0],"legacy-A",change("competition_start",start(result=dupId,v=2,t=now)),change("result",result(dupId))))
        assertEquals(listOf("accepted","accepted"),push(tokens[1],"B",change("competition_start",start(result=dupId,v=2,t=now)),change("result",result(dupId))))
        val benign=JsonObject(entry+mapOf("handedIn" to JsonPrimitive("ticket"),"version" to JsonPrimitive(2),"updatedAt" to JsonPrimitive(now)))
        assertEquals(listOf("accepted"),push(tokens[0],"A",change("competition_entry",benign)))
        val base=db.tx{c->
            assertFalse(guard.canInsertLinkedResult(c,first,resultId,epoch,command,result(resultId)))
            assertTrue(guard.releaseUncommittedLinkedResult(c,"s",resultId,epoch,command))
            assertTrue(guard.reserveLinkedResult(c,refs(c),resultId,epoch,command,result(resultId)))
            refs(c)
        }
        val (startSeq,resultSeq)=db.tx{c->
            assertTrue(guard.canInsertLinkedResult(c,base,resultId,epoch,command,result(resultId)))
            assertFalse(guard.canInsertLinkedResult(c,base,resultId,epoch,command,result(resultId,time=1990)))
            // Simulate the typed transaction using exact rows; public ordinary sync cannot do it.
            val a=assertNotNull(auth.accounts.session(c,tokens[0])).first
            val sr=start(result=resultId,v=2,t=now);val rr=result(resultId)
            val out=Sync{now}.push(c,a,"A",listOf(Change("result",resultId,1,now,null,rr),Change("competition_start","s",2,now,null,sr)))
            assertTrue(out.all{it.first==PushResult.ACCEPTED})
            val sseq=assertNotNull(out[1].second);val rseq=assertNotNull(out[0].second)
            assertFalse(guard.markInsertedResult(c,resultId,epoch,command,rseq))
            assertTrue(guard.markInsertedLinkedResult(c,base,resultId,epoch,command,sseq,rseq))
            assertFalse(guard.releaseUncommittedLinkedResult(c,"s",resultId,epoch,command))
            sseq to rseq
        }
        val rename=JsonObject(co+mapOf("name" to JsonPrimitive("Changed"),"version" to JsonPrimitive(2),"updatedAt" to JsonPrimitive(now)))
        val safeCo=JsonObject(co+mapOf("items" to JsonPrimitive("changed"),"version" to JsonPrimitive(2),"updatedAt" to JsonPrimitive(now)))
        val hand=JsonObject(benign+mapOf("handedIn" to JsonPrimitive("ticket cap"),"version" to JsonPrimitive(3),"updatedAt" to JsonPrimitive(now+1)))
        val deletedKid=JsonObject(kid+mapOf("deletedAt" to JsonPrimitive(now),"version" to JsonPrimitive(2),"updatedAt" to JsonPrimitive(now)))
        assertEquals(listOf("protected_conflict","accepted","accepted","protected_conflict","protected_conflict"),
            push(tokens[0],"legacy-A",change("competition",rename),change("competition",safeCo),change("competition_entry",hand),change("client",deletedKid,now),change("competition_start",start(v=3,t=now+1))))
        assertEquals(listOf("accepted"),push(tokens[1],"B",change("competition",rename)))
        val key=AssistantInstallationLeaseProof.Credential(UUID.randomUUID().toString(),Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)}))
        val session=db.tx{c->
            val ss=assertNotNull(auth.accounts.session(c,tokens[0])).second
            c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id,reviewed_at) VALUES (?,?,now())",owner,ss)
            val req=assertNotNull(c.queryOne("SELECT request_id::text FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?",owner,ss){it.getString(1)})
            val hash=MessageDigest.getInstance("SHA-256").digest(key.secret.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
            val cursor=assertNotNull(c.queryOne("SELECT max(seq) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)})
            assertTrue(binding.report(c,ss,req,key.installation,hash,"A",cursor,0,"protected_v1"))
            assertTrue(binding.approve(c,req,assertNotNull(binding.roster(c).snapshot)));assertTrue(binding.bind(c,ss,req,key));ss
        }
        assertTrue(session>0)
        val correction=JsonObject(result(resultId)+mapOf("timeCs" to JsonPrimitive(1980),"version" to JsonPrimitive(2),"updatedAt" to JsonPrimitive(now+1)))
        val body=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id","A");put("capability","protected_ordinary_cas_result_v1")
            put("epoch",epoch);put("operation_id","fixture-linked-correction");put("entity","result");put("id",resultId);put("base_seq",resultSeq)
            put("version",2);put("updated_at",now+1);put("data",correction)
        }
        val reply=client.post("/api/v1/sync/protected-cas-proof/write"){
            bearerAuth(tokens[0]);header("X-Personalka-Installation",key.installation);header("X-Personalka-Installation-Secret",key.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }
        assertEquals(HttpStatusCode.OK,reply.status)
        assertEquals("protected_conflict",Json.parseToJsonElement(reply.bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        db.tx{c->assertEquals(startSeq,seq(c,"competition_start","s"));assertEquals(resultSeq,seq(c,"result",resultId))}
        // A pre-existing protected standalone card result must not produce a dangling manual start link.
        val co2=JsonObject(co+mapOf("id" to JsonPrimitive("c2"),"date" to JsonPrimitive("2026-12-25")))
        val e2=JsonObject(entry+mapOf("id" to JsonPrimitive("e2"),"competitionId" to JsonPrimitive("c2")))
        assertEquals(listOf("accepted","accepted"),push(tokens[0],"A",change("competition",co2),change("competition_entry",e2)))
        db.tx{c->
            val rr=result(cardId,date="2026-12-25")
            assertTrue(guard.reserveResult(c,cardId,epoch,"fixture-card-command",rr))
            val a=assertNotNull(auth.accounts.session(c,tokens[0])).first
            val seq=assertNotNull(Sync{now}.push(c,a,"A",listOf(Change("result",cardId,1,now,null,rr))).single().second)
            assertTrue(guard.markInsertedResult(c,cardId,epoch,"fixture-card-command",seq))
        }
        assertEquals(listOf("accepted"),push(tokens[0],"A",change("competition_start",start("s2",compId="c2",entryId="e2"))))
        assertEquals(listOf("protected_conflict","protected_conflict"),push(tokens[0],"A",
            change("competition_start",start("s2",cardDup,compId="c2",entryId="e2",v=2,t=now)),
            change("result",result(cardDup,date="2026-12-25"))))
    }
}
