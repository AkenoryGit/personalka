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

/** Two real authenticated installations of A, legacy B. No production composition. */
class OwnerProtectedCasProofTest{
    @Test fun protectedRegistrySurvivesReservationAndRejectsLegacyAndStaleOfflineBase()=testApplication{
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
        val epoch="fixture-protected-row"
        val row="fixture-training";val unprotected="fixture-unrelated"
        fun data(id:String,plan:String,v:Long,t:Long)=buildJsonObject{
            put("id",id);put("coachId","fixture-local-coach");put("scope","SELF");put("version",v);put("updatedAt",t);put("deletedAt",JsonNull);put("plan",plan)
        }
        fun change(id:String,plan:String,v:Long,t:Long)=buildJsonObject{
            put("entity","training");put("id",id);put("version",v);put("updated_at",t);put("deleted_at",JsonNull);put("data",data(id,plan,v,t))
        }
        // Main guard-only composition: no assistant flag, owner setting, cohort or issue route.
        application{trener(db,auth=auth,sync=Sync{now})}
        val client=createClient{followRedirects=false}
        suspend fun push(token:String,device:String,vararg rows:JsonObject):JsonArray{
            val response=client.post("/api/v1/sync/push"){
                bearerAuth(token);setBody(TextContent(buildJsonObject{put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("changes",JsonArray(rows.toList()))}.toString(),ContentType.Application.Json))
            };assertEquals(HttpStatusCode.OK,response.status)
            return Json.parseToJsonElement(response.bodyAsText()).jsonObject["results"]!!.jsonArray
        }
        fun result(a:JsonArray,i:Int=0)=a[i].jsonObject["status"]!!.jsonPrimitive.content
        suspend fun stored(o:String,r:String)=db.tx{c->assertNotNull(c.queryOne("SELECT seq,data::text FROM sync_row WHERE owner=? AND entity='training' AND id=?",o,r){
            it.getLong(1) to Json.parseToJsonElement(it.getString(2)).jsonObject
        })}
        assertEquals("accepted",result(push(tokens[0],"A1",change(row,"base",1,now-1000))))
        assertEquals("accepted",result(push(tokens[2],"B1",change(row,"B base",1,now-1000))))
        val initial=stored(owner,row)
        fun credential()=AssistantInstallationLeaseProof.Credential(UUID.randomUUID().toString(),Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)}))
        val keys=listOf(credential(),credential())
        fun hash(x:String)=MessageDigest.getInstance("SHA-256").digest(x.toByteArray()).joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
        db.tx{c->
            val requests=(0..1).map{i->
                c.update("INSERT INTO assistant_enrollment_request(coach_id,session_id,reviewed_at) VALUES (?,?,now())",owner,sessions[i].second)
                assertNotNull(c.queryOne("SELECT request_id::text FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?",owner,sessions[i].second){it.getString(1)})
            }
            val cursor=assertNotNull(c.queryOne("SELECT max(seq) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)})
            for(i in 0..1)assertTrue(binding.report(c,sessions[i].second,requests[i],keys[i].installation,hash(keys[i].secret),"A"+(i+1),cursor,0,"protected_v1"))
            for(i in 0..1){assertTrue(binding.approve(c,requests[i],assertNotNull(binding.roster(c).snapshot)));assertTrue(binding.bind(c,sessions[i].second,requests[i],keys[i]))}
            assertTrue(stage.mark(c,"training",row,initial.first,epoch))
        }
        val mixed=push(tokens[1],"legacy-A2",change(row,"legacy stale",3,now+86_400_000),change(unprotected,"ordinary",1,now))
        assertEquals("protected_conflict",result(mixed));assertEquals("accepted",result(mixed,1))
        assertEquals(initial,stored(owner,row));assertEquals("ordinary",stored(owner,unprotected).second["plan"]!!.jsonPrimitive.content)
        assertEquals("accepted",result(push(tokens[2],"B1",change(row,"B ordinary",2,now))))
        assertEquals("B ordinary",stored(other,row).second["plan"]!!.jsonPrimitive.content)
        fun body(device:String,op:String,base:Long,plan:String,v:Long,t:Long)=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("capability","protected_ordinary_cas_v1");put("epoch",epoch)
            put("operation_id",op);put("entity","training");put("id",row);put("base_seq",base);put("version",v);put("updated_at",t);put("data",data(row,plan,v,t))
        }
        suspend fun cas(token:String,key:AssistantInstallationLeaseProof.Credential,body:JsonObject)=client.post("/api/v1/sync/protected-cas-proof/write"){
            bearerAuth(token);header("X-Personalka-Installation",key.installation);header("X-Personalka-Installation-Secret",key.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }
        val first=body("A1","fixture-operation-01",initial.first,"A1 local",2,now-86_400_000)
        assertEquals(HttpStatusCode.NotFound,cas(tokens[2],keys[0],first).status)
        assertEquals(HttpStatusCode.Forbidden,cas(tokens[1],keys[0],first).status)
        val response=cas(tokens[0],keys[0],first);assertEquals(HttpStatusCode.OK,response.status)
        val receipt=Json.parseToJsonElement(response.bodyAsText()).jsonObject
        assertEquals("accepted",receipt["status"]!!.jsonPrimitive.content);assertEquals(now,receipt["updated_at"]!!.jsonPrimitive.long)
        fun ackBody(seq:Long)=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id","A1");put("capability","protected_ordinary_cas_v1");put("epoch",epoch)
            put("operation_id","fixture-operation-01");put("entity","training");put("id",row);put("seq",seq)
            put("version",receipt["version"]!!.jsonPrimitive.long);put("updated_at",receipt["updated_at"]!!.jsonPrimitive.long)
        }
        suspend fun ack(token:String,key:AssistantInstallationLeaseProof.Credential,seq:Long)=client.post("/api/v1/sync/protected-cas-proof/ack"){
            bearerAuth(token);header("X-Personalka-Installation",key.installation);header("X-Personalka-Installation-Secret",key.secret)
            setBody(TextContent(ackBody(seq).toString(),ContentType.Application.Json))
        }
        val acceptedSeq=receipt["seq"]!!.jsonPrimitive.long
        suspend fun ackAt()=db.tx{c->c.queryOne("SELECT local_ack_at FROM owner_protected_ordinary_receipt_proof WHERE coach_id=? AND operation_id='fixture-operation-01'",owner){it.getObject(1) as? Long}}
        assertNull(ackAt());assertEquals(HttpStatusCode.Forbidden,ack(tokens[1],keys[0],acceptedSeq).status)
        assertEquals("protected_conflict",Json.parseToJsonElement(ack(tokens[0],keys[0],acceptedSeq+1).bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        assertNull(ackAt())
        val acceptedAck=ack(tokens[0],keys[0],acceptedSeq)
        assertEquals("acknowledged",Json.parseToJsonElement(acceptedAck.bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        val acknowledged=assertNotNull(ackAt());assertEquals(now,acknowledged)
        assertEquals(HttpStatusCode.OK,ack(tokens[0],keys[0],acceptedSeq).status);assertEquals(acknowledged,ackAt())
        val after=stored(owner,row)
        assertTrue(after.first>initial.first);assertEquals("A1 local",after.second["plan"]!!.jsonPrimitive.content)
        val stale=body("A2","fixture-operation-02",initial.first,"A2 two offline edits",3,now+86_400_000)
        val conflict=Json.parseToJsonElement(cas(tokens[1],keys[1],stale).bodyAsText()).jsonObject
        assertEquals("protected_conflict",conflict["status"]!!.jsonPrimitive.content);assertEquals(after.second,conflict["data"])
        assertEquals(after,stored(owner,row))
        db.tx{c->
            c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,epoch)
            c.update("INSERT INTO owner_sync_reserved_row(coach_id,epoch,entity,row_id,command_id) VALUES (?,?,?,?,?)",owner,epoch,"training",row,"fixture-command")
        }
        val fresh=body("A2","fixture-operation-03",after.first,"A2 reconciled",4,now+86_400_000)
        assertEquals("protected_conflict",Json.parseToJsonElement(cas(tokens[1],keys[1],fresh).bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        db.tx{c->c.update("DELETE FROM owner_sync_reserved_row WHERE coach_id=? AND entity='training' AND row_id=?",owner,row)}
        // Registry persists after assistant reservation release.
        assertEquals("protected_conflict",result(push(tokens[1],"legacy-A2",change(row,"legacy after release",4,now+86_400_000))))
        val next=Json.parseToJsonElement(cas(tokens[1],keys[1],fresh).bodyAsText()).jsonObject
        assertEquals("accepted",next["status"]!!.jsonPrimitive.content);assertEquals(3L,next["version"]!!.jsonPrimitive.long)
        assertTrue(next["updated_at"]!!.jsonPrimitive.long>now)
        val canonical=stored(owner,row);assertEquals("A2 reconciled",canonical.second["plan"]!!.jsonPrimitive.content)
        assertEquals(receipt,Json.parseToJsonElement(cas(tokens[0],keys[0],first).bodyAsText()).jsonObject)
        val wrongReplay=body("A1","fixture-operation-01",initial.first,"different",2,now-86_400_000)
        assertEquals("protected_conflict",Json.parseToJsonElement(cas(tokens[0],keys[0],wrongReplay).bodyAsText()).jsonObject["status"]!!.jsonPrimitive.content)
        assertEquals(canonical,stored(owner,row))
        val pull=Json.parseToJsonElement(client.get("/api/v1/sync/pull?since=0&schema_version="+SyncRules.SCHEMA_VERSION){bearerAuth(tokens[0])}.bodyAsText()).jsonObject
        assertEquals(epoch,pull["changes"]!!.jsonArray.single{it.jsonObject["id"]==JsonPrimitive(row)}.jsonObject["protected_epoch"]!!.jsonPrimitive.content)
        val otherPull=Json.parseToJsonElement(client.get("/api/v1/sync/pull?since=0&schema_version="+SyncRules.SCHEMA_VERSION){bearerAuth(tokens[2])}.bodyAsText()).jsonObject
        assertFalse(otherPull["changes"]!!.jsonArray.any{"protected_epoch" in it.jsonObject})
    }
}
