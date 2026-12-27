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

/** Only synthetic accounts and the real ordinary HTTP entrypoint. No assistant scope or issue route. */
class OwnerResultReservationGuardTest {
    @Test fun resultAbsenceDuplicateAndCanonicalCorrectionStayGuardedWithIssueRoutesOff()=testApplication {
        val db=Database.connect(TestDb.fresh())
        val owner="0193a1b2-0000-7000-8000-00000000000a";val other="0193a1b2-0000-7000-8000-00000000000b"
        val auth=Auth(NoMailer,setOf("a@example.test","b@example.test"))
        val now=1_800_000_000_000L
        val tokens=db.tx{c->
            for((id,email) in listOf(owner to "a@example.test",other to "b@example.test")){
                c.update("INSERT INTO coach (id,email,display_name,password_hash,email_confirmed_at) VALUES (?,?,?,'fixture',now())",id,email,"Fixture")
                c.update("INSERT INTO coach_feature (coach_id,feature) VALUES (?,'server_copy') ON CONFLICT DO NOTHING",id)
            }
            listOf(auth.accounts.openSession(c,owner,"Fixture A1"),auth.accounts.openSession(c,owner,"Fixture A2"),auth.accounts.openSession(c,other,"Fixture B"))
        }
        val sessions=db.tx{c->tokens.map{assertNotNull(auth.accounts.session(c,it))}}
        val lease=AssistantInstallationLeaseProof(owner)
        val stage=OwnerProtectedCasProof(owner,lease){now}
        val binding=AssistantInstallationBindingProof(owner)
        val epoch="fixture-competition-epoch";val command="fixture-result-command"
        val row="0193a1b2-1000-7000-8000-000000000001"
        val duplicate="0193a1b2-1000-7000-8000-000000000002"
        val unrelated="0193a1b2-1000-7000-8000-000000000003"
        val blocked="0193a1b2-1000-7000-8000-000000000004"
        fun data(r:String,d:String="2026-12-26",time:Int=1975,v:Long=1,t:Long=now-1000)=buildJsonObject{
            put("id",r);put("coachId","fixture-local-coach");put("scope","SELF");put("version",v);put("updatedAt",t);put("deletedAt",JsonNull)
            put("clientId","fixture-client");put("date",d);put("style","FREESTYLE");put("distanceM",25);put("poolM",25)
            put("kind","COMPETITION");put("timeCs",time);put("eventName","Fixture meet");put("note",JsonNull)
        }
        fun change(d:JsonObject)=buildJsonObject{
            put("entity","result");put("id",d["id"]!!);put("version",d["version"]!!);put("updated_at",d["updatedAt"]!!);put("deleted_at",JsonNull);put("data",d)
        }
        // Real default guard composition, no write profile or test issue routes.
        application{trener(db,auth=auth,sync=Sync{now})}
        val client=createClient{followRedirects=false}
        suspend fun push(token:String,device:String,vararg rows:JsonObject):List<String>{
            val response=client.post("/api/v1/sync/push"){
                bearerAuth(token);setBody(TextContent(buildJsonObject{put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("changes",JsonArray(rows.toList()))}.toString(),ContentType.Application.Json))
            };assertEquals(HttpStatusCode.OK,response.status)
            return Json.parseToJsonElement(response.bodyAsText()).jsonObject["results"]!!.jsonArray.map{it.jsonObject["status"]!!.jsonPrimitive.content}
        }
        fun stored(c:java.sql.Connection,o:String,r:String)=c.queryOne("SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='result' AND id=?",o,r){
            it.getLong(1) to Json.parseToJsonElement(it.getString(2)).jsonObject
        }
        assertEquals(listOf("accepted"),push(tokens[0],"A1",change(data(unrelated,"2026-12-25"))))
        assertEquals(listOf("accepted"),push(tokens[2],"B1",change(data(row))))
        db.tx{c->
            assertFalse(stage.reserveResult(c,blocked,epoch,"fixture-other",data(blocked,"2026-12-25")))
            assertTrue(stage.reserveResult(c,row,epoch,command,data(row)))
            c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)
            c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES (?,?,'result',?,?)",owner,epoch,row,command)
            assertTrue(stage.reserveResult(c,row,epoch,command,data(row)))
            assertFalse(stage.reserveResult(c,duplicate,epoch,"fixture-other",data(duplicate,time=2100)))
        }
        // Delayed old client cannot fill the reserved id or create same conservative tuple.
        assertEquals(listOf("protected_conflict","protected_conflict","accepted"),push(tokens[1],"legacy-A2",change(data(row,time=2100)),change(data(duplicate,time=2100)),change(data(unrelated,"2026-12-25",2100,2,now))))
        assertEquals(listOf("accepted","accepted"),push(tokens[2],"B1",change(data(row,time=2100,v=2,t=now)),change(data(duplicate))))
        // Pending reservation itself guards account-data erase.
        assertEquals(HttpStatusCode.Conflict,client.delete("/api/v1/account/data"){bearerAuth(tokens[0])}.status)
        val keys=(0..1).map{AssistantInstallationLeaseProof.Credential(UUID.randomUUID().toString(),Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)}))}
        fun hash(x:String)=MessageDigest.getInstance("SHA-256").digest(x.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        // Test the core transaction contract; no real grant, command or issue route.
        val base=db.tx{c->
            assertNull(stored(c,owner,row));assertNull(stored(c,owner,duplicate));assertTrue(stage.canInsertResult(c,row,epoch,command,data(row)))
            assertFalse(stage.canInsertResult(c,row,epoch,command,data(row,"2026-12-27")))
            val canonical=data(row,t=now)
            val seq=assertNotNull(c.queryOne("""INSERT INTO sync_row(owner,entity,id,version,updated_at,device_id,data,seq,coach_id)
               VALUES(?,'result',?,1,?,'A1',?::jsonb,nextval('sync_seq'),?) RETURNING seq""",owner,row,now,canonical.toString(),owner){it.getLong(1)})
            assertTrue(stage.markInsertedResult(c,row,epoch,command,seq))
            assertFalse(stage.releaseUncommittedResult(c,row,epoch,command))
            assertFalse(stage.canInsertResult(c,row,epoch,command,data(row)))
            val requests=(0..1).map{i->
                c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id,reviewed_at) VALUES (?,?,now())",owner,sessions[i].second)
                assertNotNull(c.queryOne("SELECT request_id::text FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?",owner,sessions[i].second){it.getString(1)})
            }
            val cursor=assertNotNull(c.queryOne("SELECT max(seq) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)})
            for(i in 0..1)assertTrue(binding.report(c,sessions[i].second,requests[i],keys[i].installation,hash(keys[i].secret),"A"+(i+1),cursor,0,"protected_v1"))
            for(i in 0..1){assertTrue(binding.approve(c,requests[i],assertNotNull(binding.roster(c).snapshot)));assertTrue(binding.bind(c,sessions[i].second,requests[i],keys[i]))}
            seq
        }
        assertEquals(listOf("protected_conflict","protected_conflict"),push(tokens[1],"legacy-A2",change(data(row,time=2200)),change(data(duplicate,time=2200))))
        fun body(device:String,op:String,seq:Long,d:JsonObject,cap:String="protected_ordinary_cas_result_v1")=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("capability",cap);put("epoch",epoch);put("operation_id",op)
            put("entity","result");put("id",row);put("base_seq",seq);put("version",d["version"]!!);put("updated_at",d["updatedAt"]!!);put("data",d)
        }
        suspend fun cas(token:String,key:AssistantInstallationLeaseProof.Credential,b:JsonObject)=client.post("/api/v1/sync/protected-cas-proof/write"){
            bearerAuth(token);header("X-Personalka-Installation",key.installation);header("X-Personalka-Installation-Secret",key.secret)
            setBody(TextContent(b.toString(),ContentType.Application.Json))
        }
        val correction=data(row,time=1980,v=2,t=now-86_400_000)
        val request=body("A1","fixture-operation-01",base,correction)
        assertEquals(HttpStatusCode.BadRequest,cas(tokens[0],keys[0],body("A1","fixture-operation-01",base,correction,"protected_ordinary_cas_v1")).status)
        assertEquals(HttpStatusCode.Forbidden,cas(tokens[1],keys[0],request).status)
        assertEquals(HttpStatusCode.NotFound,cas(tokens[2],keys[0],request).status)
        // Exact lease row remains after canonical insert until local command acknowledgement.
        assertEquals("protected_conflict",Json.parseToJsonElement(cas(tokens[0],keys[0],request).bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        db.tx{c->assertEquals(1,c.update("DELETE FROM owner_sync_reserved_row WHERE coach_id=? AND entity='result' AND row_id=? AND command_id=?",owner,row,command))}
        val first=cas(tokens[0],keys[0],request);assertEquals(HttpStatusCode.OK,first.status)
        val receipt=Json.parseToJsonElement(first.bodyAsText()).jsonObject;assertEquals("accepted",receipt["status"]!!.jsonPrimitive.content)
        assertEquals(receipt,Json.parseToJsonElement(cas(tokens[0],keys[0],request).bodyAsText()).jsonObject)
        val acceptedSeq=receipt["seq"]!!.jsonPrimitive.long
        val ack=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id","A1");put("capability","protected_ordinary_cas_result_v1")
            put("epoch",epoch);put("operation_id","fixture-operation-01");put("entity","result");put("id",row)
            put("seq",acceptedSeq);put("version",receipt["version"]!!);put("updated_at",receipt["updated_at"]!!)
        }
        suspend fun acknowledge(b:JsonObject)=client.post("/api/v1/sync/protected-cas-proof/ack"){
            bearerAuth(tokens[0]);header("X-Personalka-Installation",keys[0].installation);header("X-Personalka-Installation-Secret",keys[0].secret)
            setBody(TextContent(b.toString(),ContentType.Application.Json))
        }
        assertEquals("protected_conflict",Json.parseToJsonElement(acknowledge(JsonObject(ack+("seq" to JsonPrimitive(acceptedSeq+1)))).bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        val actualAck=Json.parseToJsonElement(acknowledge(ack).bodyAsText()).jsonObject
        assertEquals("acknowledged",actualAck["status"]!!.jsonPrimitive.content)
        assertEquals(actualAck,Json.parseToJsonElement(acknowledge(ack).bodyAsText()).jsonObject)
        val stale=body("A2","fixture-operation-02",base,data(row,time=1990,v=2,t=now+86_400_000))
        assertEquals("protected_conflict",Json.parseToJsonElement(cas(tokens[1],keys[1],stale).bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        val structural=body("A2","fixture-operation-03",acceptedSeq,data(row,"2026-12-27",1990,3,now+86_400_000))
        assertEquals("protected_conflict",Json.parseToJsonElement(cas(tokens[1],keys[1],structural).bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        db.tx{c->
            assertEquals(1980,stored(c,owner,row)?.second?.get("timeCs")?.jsonPrimitive?.int)
            assertEquals(2100,stored(c,other,row)?.second?.get("timeCs")?.jsonPrimitive?.int)
            assertNull(stored(c,owner,duplicate))
        }
    }
}
