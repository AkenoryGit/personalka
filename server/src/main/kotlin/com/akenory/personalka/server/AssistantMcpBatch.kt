package com.akenory.personalka.server

import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.sql.Connection
import java.util.UUID

internal class McpRefusal(val reason:String):RuntimeException()
internal fun refuseMcp(reason:String):Nothing = throw McpRefusal(reason)
internal fun JsonObject.number(field:String) = getValue(field).jsonPrimitive.int
private fun canonical(value:JsonElement):JsonElement=when(value) {
    is JsonObject -> JsonObject(value.toSortedMap().mapValues{canonical(it.value)})
    is JsonArray -> JsonArray(value.map(::canonical))
    else -> value
}
private fun digestText(s:String) = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(mcpHash(s))

/** One short-lived sealed review, then only row numbers, decisions and references to existing receipts. */
internal class McpBatches(
    private val a:McpAccess,private val stage:AssistantLinkedCompetitionResultCreateStage,
    private val store:AssistantLinkedCompetitionResultCreateStore,private val moves:McpMoves?,
) {
    val canMove get()=moves!=null
    private val owner=a.owner
    private val now=a.now
    private val planner=AssistantLinkedCompetitionResultPlanning(owner,now)
    private fun aad(id:String,user:String)="mcp-results-1|$owner|$user|$id".toByteArray()

    fun events(c:Connection,date:String)=buildJsonObject {
        val events=c.query("""SELECT id,data->>'name',data->>'poolM' FROM sync_row
            WHERE owner=? AND entity='competition' AND deleted_at IS NULL AND data->>'date'=?
            ORDER BY id LIMIT 51""",owner,date){ rs ->
            buildJsonObject {
                put("competition_id",rs.getString(1)); put("event_name",rs.getString(2))
                put("pool_m",rs.getString(3)?.toIntOrNull());put("date",date)
            }
        }
        put("events",JsonArray(events.take(50)));put("truncated",events.size>50)
    }

    private fun roster(c:Connection,q:JsonObject):List<JsonObject> {
        val id=q.text("competition_id")
        if(c.queryOne("""SELECT 1 FROM sync_row WHERE owner=? AND entity='competition' AND id=? AND deleted_at IS NULL
          AND data->>'date'=? AND data->>'poolM'=? AND data->>'name'=?""",
                owner,id,q.text("date"),q.number("pool_m").toString(),q.text("event_name")){true}!=true) refuseMcp("EVENT_NOT_FOUND")
        val rows=c.query("""SELECT s.id,s.data->>'clientId',s.data->>'style',s.data->>'distanceM',
          concat_ws(' ',u.data->>'lastName',u.data->>'firstName',nullif(u.data->>'middleName','')),
          left(u.data->>'birthDate',4),s.data->>'resultCs',s.data->>'resultId',r.data->>'timeCs'
          FROM sync_row s JOIN sync_row u ON u.owner=s.owner AND u.entity='client' AND u.id=s.data->>'clientId'
            AND u.deleted_at IS NULL AND u.data->>'status'='ACTIVE' AND u.data->>'scope' IS DISTINCT FROM 'CLUB'
          JOIN sync_row e ON e.owner=s.owner AND e.entity='competition_entry' AND e.id=s.data->>'entryId'
            AND e.deleted_at IS NULL AND e.data->>'clientId'=u.id AND e.data->>'competitionId'=s.data->>'competitionId'
          LEFT JOIN sync_row r ON r.owner=s.owner AND r.entity='result' AND r.id=s.data->>'resultId'
            AND r.deleted_at IS NULL AND r.data->>'clientId'=u.id AND r.data->>'kind'='COMPETITION'
            AND r.data->>'style'=s.data->>'style' AND r.data->>'distanceM'=s.data->>'distanceM'
            AND r.data->>'poolM'=? AND r.data->>'date'=? AND r.data->>'eventName'=?
          WHERE s.owner=? AND s.entity='competition_start' AND s.deleted_at IS NULL AND s.data->>'competitionId'=?
          ORDER BY s.id LIMIT 501""",q.number("pool_m").toString(),q.text("date"),q.text("event_name"),owner,id){r->
            buildJsonObject {
                put("start_id",r.getString(1));put("client_id",r.getString(2));put("style",r.getString(3))
                put("distance_m",r.getString(4)?.toIntOrNull());put("name",r.getString(5))
                put("birth_year",r.getString(6)?.toIntOrNull());put("time_cs",r.getString(7)?.toIntOrNull())
                put("inconsistent",if(r.getString(8)==null) r.getString(7)!=null else r.getString(9)==null || r.getString(9)!=r.getString(7))
            }
        }
        if(rows.size>500) refuseMcp("ROSTER_TOO_LARGE")
        return rows
    }
    fun list(c:Connection,q:JsonObject)=buildJsonObject { put("starts",JsonArray(roster(c,q))) }

    private class Decision(val status:String,val plan:AssistantLinkedCompetitionResultPlanning.Plan?=null,val move:McpMoveCandidate?=null) {
        fun stamp():String {
            if(move!=null) return digestText(move.stamp)
            val p=plan ?: return status
            return digestText(p.bases.toSortedMap().entries.joinToString("|"){(k,b)->"$k:${b.id}:${b.seq}:${b.revision.version}:${b.revision.updatedAt}"})
        }
    }

    private fun decide(c:Connection,p:McpPrincipal,q:JsonObject,t:OwnerProtectedCohortProof.Selection):List<Decision> {
        if("training_id" in q) {
            val move=if(p.move) moves?.plan(c,q,p) else null
            return listOf(if(move==null) Decision("CONFLICT") else Decision("MATCHED",move=move))
        }
        val roster=roster(c,q)
        val rows=q.getValue("rows").jsonArray.map{ it.jsonObject }
        val grouped=rows.groupBy{it.text("start_id")}
        return rows.map { row ->
            val start=row.text("start_id")
            val candidates=grouped.getValue(start)
            val kind=row.text("kind")
            if(kind!="INDIVIDUAL") return@map Decision(kind)
            if(start.isEmpty() || "client_id" !in row) return@map Decision("MISSING")
            if(candidates.size>1) return@map Decision(if(candidates.distinct().size==1)"DUPLICATE" else "CONFLICT")
            val athlete=roster.singleOrNull { it.text("start_id")==start && it.text("client_id")==row.text("client_id") }
                ?: return@map Decision("MISSING")
            if(listOf("style","distance_m","name").any{row[it]!=athlete[it]} ||
                ("birth_year" in row && row["birth_year"]!=athlete["birth_year"]) ||
                athlete["inconsistent"]==JsonPrimitive(true)) return@map Decision("CONFLICT")
            if(athlete["time_cs"]!=JsonNull)
                return@map Decision(if(athlete["time_cs"]==row["time_cs"])"ALREADY_PRESENT" else "CONFLICT")
            if(c.queryOne("""SELECT 1 FROM assistant_linked_result_create_intent WHERE coach_id=? AND start_id=?
                AND state IN ('QUEUED','RESERVED','COMMITTED') LIMIT 1""",owner,start){true}==true) return@map Decision("IN_PROGRESS")
            val event=SwimEvent(SwimStyle.valueOf(row.text("style")),row.number("distance_m"),q.number("pool_m"))
            val result=planner.plan(c,athlete.text("name"),LocalDate.parse(q.text("date")),event,row.number("time_cs"),q.text("event_name"),t.epoch)
            when(result) {
                is AssistantLinkedCompetitionResultPlanning.Outcome.Ready -> {
                    val r=result.plan.request
                    if(r.startId==start && r.clientId==row.text("client_id") && r.competitionId==q.text("competition_id"))
                        Decision("MATCHED",result.plan) else Decision("CONFLICT")
                }
                is AssistantLinkedCompetitionResultPlanning.Outcome.Refused ->
                    Decision(if(result.reason.name.endsWith("AMBIGUOUS")) "AMBIGUOUS" else "CONFLICT")
            }
        }
    }

    private fun target(t:OwnerProtectedCohortProof.Selection)=digestText("${t.epoch}|${t.session}|${t.installation}|${t.device}")
    fun expire(c:Connection) {
        c.update("""UPDATE assistant_mcp_batch SET state='EXPIRED',cipher=NULL,nonce=NULL,decided_ms=?
            WHERE coach_id=? AND state IN ('PREVIEW','WAITING') AND deadline_ms<=?""",now(),owner,now())
    }

    fun preview(c:Connection,p:McpPrincipal,q:JsonObject):JsonObject {
        c.syncLock()
        expire(c)
        val key=q.text("request_key")
        val hash=mcpHash(canonical(q).toString())
        c.queryOne("SELECT id,request_hash FROM assistant_mcp_batch WHERE coach_id=? AND connection_id=? AND request_key=?",
            owner,p.id,key){it.getString(1) to it.getBytes(2)}?.let { (id,original) ->
            if(!MessageDigest.isEqual(original,hash)) refuseMcp("KEY_CONFLICT")
            return status(c,p,id)
        }
        if(c.queryOne("SELECT count(*) FROM assistant_mcp_batch WHERE coach_id=? AND state='PREVIEW'",owner){it.getInt(1)}!!>=32)
            refuseMcp("TOO_MANY_DRAFTS")
        val t=stage.cohort.selection(c) ?: refuseMcp("NO_DEVICE")
        val decisions=decide(c,p,q,t)
        val id=UUID.randomUUID().toString()
        val plain=buildJsonObject {
            put("query",q);put("target",target(t))
            decisions.singleOrNull()?.move?.let { put("lesson",it.lesson) }
            putJsonArray("stamps"){decisions.forEach{add(it.stamp())}}
        }.toString().toByteArray()
        val enc=try { stage.keys.seal(aad(id,p.id),plain) } finally { plain.fill(0) }
        val at=now()
        c.update("""INSERT INTO assistant_mcp_batch(id,coach_id,connection_id,request_key,request_hash,
            created_ms,deadline_ms,state,key_id,nonce,cipher) VALUES(?,?,?,?,?,?,?,'PREVIEW',?,?,?)""",
            id,owner,p.id,key,hash,at,at+300_000,enc.keyId,enc.nonce,enc.cipher)
        decisions.forEachIndexed { index,d ->
            c.update("INSERT INTO assistant_mcp_row(batch_id,line,outcome) VALUES(?,?,?)",id,index+1,d.status)
        }
        return status(c,p,id)
    }

    fun status(c:Connection,p:McpPrincipal,id:String)=statusForConnection(c,p.id,id)

    private fun statusForConnection(c:Connection,connection:String,id:String):JsonObject {
        expire(c)
        val (state,deadline)=c.queryOne("""SELECT state,deadline_ms FROM assistant_mcp_batch
            WHERE coach_id=? AND connection_id=? AND id=?""",owner,connection,id){it.getString(1) to it.getLong(2)}
            ?: refuseMcp("UNKNOWN_BATCH")
        val rows=c.query("""SELECT r.line,r.outcome,coalesce(i.state,m.state),i.receipt::text,i.acknowledged_at,m.canonical_seq,m.canonical_version,m.canonical_updated_at FROM assistant_mcp_row r
            LEFT JOIN assistant_linked_result_create_intent i ON i.command_id=r.command_id AND i.coach_id=?
            LEFT JOIN assistant_move_write_intent m ON m.command_id=r.move_id AND m.coach_id=?
            WHERE r.batch_id=? ORDER BY r.line""",owner,owner,id){ rs ->
            buildJsonObject {
                put("line",rs.getInt(1))
                val current=rs.getString(3) ?: rs.getString(2).let { if(it=="MATCHED" && state!="PREVIEW") state else it }
                put("outcome",current)
                if(current=="ACKNOWLEDGED" && rs.getObject(6)!=null) {
                    putJsonObject("receipt"){put("seq",rs.getLong(6));put("version",rs.getLong(7));put("updated_at",rs.getLong(8))}
                } else if(current=="ACKNOWLEDGED") {
                    val receipt=Json.parseToJsonElement(rs.getString(4)).jsonObject
                    put("receipt",JsonObject(receipt.filterKeys{it in setOf("start_id","result_id","start_seq","result_seq","updated_at")}))
                    put("phone_ack_ms",rs.getLong(5))
                }
            }
        }
        return buildJsonObject {
            put("batch_id",id);put("state",state);put("rows",JsonArray(rows))
            put("acknowledged",rows.count{it.text("outcome")=="ACKNOWLEDGED"})
            put("pending",rows.count{it.text("outcome") in setOf("WAITING","QUEUED","RESERVED","COMMITTED")})
            if(state=="WAITING" || state=="PREVIEW") put("expires_ms",deadline)
            if(state=="PREVIEW") {
                put("review_url",a.access.origin+MCP_ADMIN+"/review?batch="+id)
                put("all_devices_ready",stage.ready(c))
            }
        }
    }

    class Review(val connection:String,val revision:Long,val data:JsonObject,val move:Boolean,val label:String,val outcomes:List<String>)
    fun review(c:Connection,id:String,state:String="PREVIEW"):Review? {
        val p=a.policy(c)?.takeIf{it.linkedResult} ?: return null
        c.syncLock()
        expire(c)
        val (user,data,label)=c.queryOne("""SELECT b.connection_id,b.key_id,b.nonce,b.cipher,x.client_id,x.redirect_uri FROM assistant_mcp_batch b
            JOIN assistant_mcp_connection x ON x.id=b.connection_id AND x.coach_id=b.coach_id
            WHERE b.id=? AND b.coach_id=? AND b.state=? AND x.grant_revision=? AND x.scope='work'
            AND x.revoked_ms IS NULL AND x.audience=? AND x.created_ms>?""",
            id,owner,state,p.revision,a.resource,now()-30L*86_400_000){rs->
            val client=a.resolve(c,rs.getString(5)) ?: return@queryOne null
            if(rs.getString(6) !in client.redirects) return@queryOne null
            val user=rs.getString(1)
            val plain=stage.keys.open(aad(id,user),rs.getString(2),rs.getBytes(3),rs.getBytes(4))
            Triple(user,try { Json.parseToJsonElement(plain.decodeToString()).jsonObject } finally { plain.fill(0) },client.name)
        } ?: return null
        return Review(user,p.revision,data,p.move,label,c.query("SELECT outcome FROM assistant_mcp_row WHERE batch_id=? ORDER BY line",id){it.getString(1)})
    }

    /** Only a separate owner POST may defer a sealed result proposal. No device intent or lock yet. */
    fun defer(c:Connection,id:String,r:Review):Boolean {
        if("training_id" in r.data.getValue("query").jsonObject || "MATCHED" !in r.outcomes) return false
        val t=stage.cohort.selection(c) ?: return false
        if(target(t)!=r.data.text("target")) return false
        val at=now()
        return c.update("""UPDATE assistant_mcp_batch SET state='WAITING',decided_ms=?,deadline_ms=?
            WHERE id=? AND coach_id=? AND state='PREVIEW' AND deadline_ms>?
            AND NOT EXISTS(SELECT 1 FROM assistant_mcp_batch WHERE coach_id=? AND state='WAITING')""",
            at,at+86_400_000,id,owner,at,owner)==1
    }

    /** Called under grant + sync locks by the authenticated installation, only when its ordinary queue is empty. */
    fun resume(c:Connection,session:Long,installation:String,device:String):Boolean {
        val id=c.queryOne("SELECT id FROM assistant_mcp_batch WHERE coach_id=? AND state='WAITING'",owner){it.getString(1)}
            ?: return false
        expire(c)
        val t=stage.cohort.selection(c) ?: return false
        if(t.session!=session || t.installation!=installation || t.device!=device || !stage.ready(c)) return false
        val checkpoint=c.setSavepoint()
        try {
            val review=review(c,id,"WAITING")
            if(review!=null && "training_id" !in review.data.getValue("query").jsonObject &&
                target(t)==review.data.text("target") && submit(c,id,review,"WAITING")) return true
        } catch (_:Exception) {
            // A stale event, rotated key or other invalid draft must not break ordinary mobile polling.
            c.rollback(checkpoint)
        } finally { c.releaseSavepoint(checkpoint) }
        c.update("""UPDATE assistant_mcp_batch SET state='CONFLICT',cipher=NULL,nonce=NULL
            WHERE id=? AND coach_id=? AND state='WAITING'""",id,owner)
        return false
    }

    /** Recompute the approved set, never promote skipped rows. */
    fun submit(c:Connection,id:String,r:Review,state:String="PREVIEW"):Boolean {
        val t=stage.cohort.selection(c) ?: return false
        if(!stage.ready(c) || target(t)!=r.data.text("target")) return false
        // Do not stack another full batch on a foreground device already working through one.
        if(c.queryOne("""SELECT count(*) FROM assistant_linked_result_create_intent WHERE coach_id=?
            AND state IN ('QUEUED','RESERVED','COMMITTED')""",owner){it.getInt(1)}!! + r.outcomes.count{it=="MATCHED"}>20) return false
        val decisions=try {
            decide(c,McpPrincipal(r.connection,r.revision,true,r.move),r.data.getValue("query").jsonObject,t)
        } catch (_:McpRefusal) {
            // The entire event may have been renamed or removed after review.
            List(r.outcomes.size){Decision("CONFLICT")}
        }
        val stamps=r.data.getValue("stamps").jsonArray
        for((i,d) in decisions.withIndex()) {
            if(r.outcomes[i]!="MATCHED") continue
            val plan=d.plan
            if((plan==null && d.move==null) || stamps[i]!=JsonPrimitive(d.stamp())) {
                c.update("UPDATE assistant_mcp_row SET outcome='CONFLICT' WHERE batch_id=? AND line=?",id,i+1)
                continue
            }
            if(d.move!=null) {
                val command=d.move.enqueue(id)
                c.update("UPDATE assistant_mcp_row SET outcome='QUEUED',move_id=? WHERE batch_id=? AND line=?",command,id,i+1)
                continue
            }
            requireNotNull(plan)
            store.enqueue(c,plan,r.revision,t,mcpHash(r.connection),mcpHash(id))
            c.update("UPDATE assistant_mcp_row SET outcome='QUEUED',command_id=? WHERE batch_id=? AND line=?",plan.request.commandId,id,i+1)
        }
        check(c.update("""UPDATE assistant_mcp_batch SET state='SUBMITTED',decided_ms=?,cipher=NULL,nonce=NULL
            WHERE id=? AND coach_id=? AND state=? AND deadline_ms>?""",now(),id,owner,state,now())==1)
        return true
    }

    /** Owner audit survives token rotation and disconnect. Never expose this path to a bearer. */
    fun ownerStatus(c:Connection,id:String,withdraw:Boolean=false):JsonObject? {
        a.policy(c)
        c.syncLock()
        expire(c)
        val user=c.queryOne("SELECT connection_id FROM assistant_mcp_batch WHERE coach_id=? AND id=?",owner,id){it.getString(1)}
            ?: return null
        if(withdraw) stop(c,user,id,"CANCELLED")
        return statusForConnection(c,user,id)
    }

    // Only unreserved work is retractable. Never clear a lease or erase an offline/committed pair.
    fun cancel(c:Connection,p:McpPrincipal,id:String):JsonObject {
        c.syncLock()
        expire(c)
        stop(c,p.id,id,"CANCELLED")
        return status(c,p,id)
    }
    fun revoke(c:Connection,connection:String?=null) {
        c.syncLock()
        if(connection==null) a.discardConsents()
        c.query("""UPDATE assistant_mcp_connection SET revoked_ms=?,code_hash=NULL,access_hash=NULL,refresh_hash=NULL
            WHERE coach_id=? AND revoked_ms IS NULL AND (?::text IS NULL OR id=?) RETURNING id""",
            now(),owner,connection,connection){it.getString(1)}.forEach { stop(c,it,null,"REVOKED") }
    }
    private fun stop(c:Connection,user:String,id:String?,reason:String) {
        c.update("""UPDATE assistant_move_write_intent i SET state='REVOKED'
            FROM assistant_mcp_row r JOIN assistant_mcp_batch b ON b.id=r.batch_id
            WHERE i.coach_id=? AND b.coach_id=i.coach_id AND b.connection_id=? AND (?::text IS NULL OR b.id=?)
            AND r.move_id=i.command_id AND i.state='QUEUED'""",owner,user,id,id)
        c.update("""UPDATE assistant_linked_result_create_intent i SET state='REVOKED'
            FROM assistant_mcp_row r JOIN assistant_mcp_batch b ON b.id=r.batch_id
            WHERE i.coach_id=? AND b.coach_id=i.coach_id AND b.connection_id=? AND (?::text IS NULL OR b.id=?)
            AND r.command_id=i.command_id AND i.state='QUEUED'""",owner,user,id,id)
        c.update("""UPDATE assistant_mcp_batch SET state=?,cipher=NULL,nonce=NULL,decided_ms=?
            WHERE coach_id=? AND connection_id=? AND (?::text IS NULL OR id=?) AND state IN ('PREVIEW','WAITING','SUBMITTED')""",
            reason,now(),owner,user,id,id)
    }
}
