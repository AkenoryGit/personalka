package com.akenory.personalka.data.sync

import androidx.room3.PooledConnection
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.assistant.AssistantCompetitionResultCreateLocalResult
import com.akenory.personalka.data.assistant.AssistantCompetitionResultCreateProof
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.domain.assistant.AssistantCompetitionResultCreateRequest
import kotlinx.serialization.json.*

/** Local ledger for a single server-reserved ABSENT result, not a generic write API. */
internal class ProtectedResultCreateLedger(private val db: PersonalkaDatabase, private val sha256: (String) -> String) {
    internal class Intent(val row: JsonObject) { override fun toString() = "ResultCreateIntent(redacted)" }
    internal class Receipt(val seq: Long, val updatedAt: Long, val digest: String) {
        override fun toString() = "ResultCreateReceipt(redacted)"
    }
    private data class Shadow(val epoch: String, val seq: Long, val row: JsonObject)
    private data class Pending(val epoch: String, val op: String?, val baseSeq: Long?, val row: JsonObject?, val state: String)
    private class Rollback : RuntimeException()
    private fun JsonObject.n(key: String) = (this[key] as? JsonPrimitive)?.takeUnless { it.isString }?.longOrNull
    private fun JsonObject.t(key: String) = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
    private fun parse(s: String) = Json.parseToJsonElement(s).jsonObject
    private fun digest(row: JsonObject) = sha256(JsonObject(row.entries.sortedBy { it.key }.associate { it.key to it.value }).toString())
    private fun expected(r: AssistantCompetitionResultCreateRequest) = buildJsonObject {
        put("id", r.resultId); put("coachId", r.localCoachId); put("createdAt", r.issuedAt)
        put("updatedAt", r.issuedAt); put("version", 1); put("deletedAt", JsonNull); put("clientId", r.clientId)
        put("date", r.date.toString()); put("style", r.event.style.name); put("distanceM", r.event.distanceM)
        put("poolM", r.event.poolM); put("timeCs", r.timeCs); put("kind", "COMPETITION")
        put("eventName", requireNotNull(r.eventName)); put("note", JsonNull)
    }

    private suspend fun PooledConnection.mode() = one("SELECT epoch FROM sync_cas_mode WHERE id='owner'") { it.getText(0) }
    private suspend fun PooledConnection.shadow(id: String) = one(
        "SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity='result' AND rowId=?", id
    ) { Shadow(it.getText(0),it.getLong(1),parse(it.getText(2))) }
    private suspend fun PooledConnection.pending(id: String) = one(
        "SELECT epoch,operationId,baseSeq,requestJson,state FROM sync_cas_pending WHERE entity='result' AND rowId=?",id
    ) {
        fun str(i:Int)=if(it.getColumnType(i)==androidx.sqlite.SQLITE_DATA_NULL)null else it.getText(i)
        Pending(it.getText(0),str(1),if(it.getColumnType(2)==androidx.sqlite.SQLITE_DATA_NULL)null else it.getLong(2),str(3)?.let(::parse),it.getText(4))
    }
    private suspend fun PooledConnection.outAt(id: String) =
        one("SELECT updatedAt FROM sync_outbox WHERE entity='result' AND rowId=?",id) { it.getLong(0) }

    /** Durable replay before ordinary sync: no new insertion, no reliance on local wall clock. */
    suspend fun prepared(r: AssistantCompetitionResultCreateRequest): Intent? = db.useWriterConnection { connection ->
        connection.immediateTransaction {
            val p=pending(r.resultId)?:return@immediateTransaction null
            val shadow=shadow(r.resultId)?:return@immediateTransaction null
            if (mode()!=r.epoch || p.epoch!=r.epoch || p.op!=r.commandId || p.baseSeq!=0L ||
                p.state!="CREATE_PREPARED" || p.row!=expected(r) || shadow.epoch!=r.epoch ||
                !SyncOutbox.pending(this,"result",r.resultId)) return@immediateTransaction null
            Intent(requireNotNull(p.row))
        }
    }

    /** Server basis confirmed under reservation. Create row, ABSENT shadow and immutable intent/outbox atomically. */
    suspend fun create(r: AssistantCompetitionResultCreateRequest, clientSeq: Long, client: JsonObject): Intent? = try {
        db.withWriteTransaction {
            val valid=db.useWriterConnection { conn -> conn.immediateTransaction {
                mode()==r.epoch && clientSeq==r.clientSequence &&
                    client.t("id")==r.clientId && client.t("coachId")==r.localCoachId &&
                    client.n("version")==r.clientRevision.version.toLong() && client.n("updatedAt")==r.clientRevision.updatedAt &&
                    client["deletedAt"]==JsonNull && client.t("status")=="ACTIVE" &&
                    SyncOutbox.read(this,"client",r.clientId)==client &&
                    SyncOutbox.read(this,"result",r.resultId)==null && shadow(r.resultId)==null && pending(r.resultId)==null &&
                    one("SELECT COUNT(*) FROM sync_outbox") { it.getLong(0) }==0L &&
                    one("SELECT COUNT(*) FROM sync_cas_pending") { it.getLong(0) }==0L
            } }
            if (!valid) throw Rollback()
            // Server-issued timestamp is the exact create stamp, regardless of phone clock.
            if (AssistantCompetitionResultCreateProof(db) { r.issuedAt }.applyConfirmed(r) !is AssistantCompetitionResultCreateLocalResult.Applied)
                throw Rollback()
            db.useWriterConnection { conn -> conn.immediateTransaction {
                val row=SyncOutbox.read(this,"result",r.resultId)?:throw Rollback()
                if(row!=expected(r)||outAt(r.resultId)!=r.issuedAt)throw Rollback()
                run("INSERT INTO sync_cas_shadow(entity,rowId,epoch,seq,canonicalJson) VALUES('result',?,?,0,'{}')",r.resultId,r.epoch)
                installResultProtection(this)
                run("INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state) VALUES('result',?,?,0,'{}',?,?,'CREATE_PREPARED')",
                    r.resultId,r.epoch,r.commandId,row.toString())
                Intent(row)
            } }
        }
    } catch (_: Rollback) { null }

    /** Before first commit, do not send a command if a newer local UI edit is already visible. */
    suspend fun exactPending(r: AssistantCompetitionResultCreateRequest, intent: Intent): Boolean = db.useWriterConnection { conn ->
        conn.immediateTransaction {
            val p = pending(r.resultId)
            p?.state=="CREATE_PREPARED"&&p.op==r.commandId&&p.row==intent.row&&
                SyncOutbox.read(this,"result",r.resultId)==intent.row&&outAt(r.resultId)==r.issuedAt
        }
    }

    /** Receipt and canonical row/outbox cleanup commit atomically. Newer local data stays intact on conflict. */
    suspend fun acknowledge(r: AssistantCompetitionResultCreateRequest, intent: Intent, seq: Long, updatedAt: Long, canonical: JsonObject, canonicalDigest: String): Receipt? =
        db.useWriterConnection { conn -> conn.immediateTransaction {
            if(seq<=0||updatedAt<r.issuedAt||canonical!=JsonObject(expected(r)+("updatedAt" to JsonPrimitive(updatedAt)))||
                !canonicalDigest.matches(Regex("[0-9a-f]{64}"))||digest(canonical)!=canonicalDigest||intent.row!=expected(r))return@immediateTransaction null
            val p=pending(r.resultId)?:return@immediateTransaction null
            val s=shadow(r.resultId)?:return@immediateTransaction null
            if(mode()!=r.epoch||p.epoch!=r.epoch||p.op!=r.commandId||p.baseSeq!=0L||p.row!=intent.row||p.state!="CREATE_PREPARED"||
                s.epoch!=r.epoch||s.seq>seq||(s.seq==seq&&s.row!=canonical))return@immediateTransaction null
            run("UPDATE sync_cas_shadow SET seq=?,canonicalJson=? WHERE entity='result' AND rowId=? AND epoch=?",seq,canonical.toString(),r.resultId,r.epoch)
            if(SyncOutbox.read(this,"result",r.resultId)!=intent.row||outAt(r.resultId)!=r.issuedAt){
                run("UPDATE sync_cas_pending SET state='ACK_NEWER' WHERE entity='result' AND rowId=?",r.resultId)
                return@immediateTransaction null
            }
            val columns=SyncOutbox.columns(this,"result")
            if(canonical.keys!=columns)throw Rollback()
            SyncOutbox.write(this,"result",canonical,columns)
            if(SyncOutbox.read(this,"result",r.resultId)!=canonical)throw Rollback()
            SyncOutbox.forget(this,"result",r.resultId)
            run("INSERT INTO sync_cas_receipt(operationId,entity,rowId,epoch,seq,version,updatedAt) VALUES(?,'result',?,?,?,1,?)",
                r.commandId,r.resultId,r.epoch,seq,updatedAt)
            run("DELETE FROM sync_cas_pending WHERE entity='result' AND rowId=?",r.resultId)
            Receipt(seq,updatedAt,canonicalDigest)
        } }

    /** After crash post-commit, ACK only if exact durable receipt, canonical row and no newer local pending. */
    suspend fun acceptedReceipt(r: AssistantCompetitionResultCreateRequest): Receipt? = db.useWriterConnection { conn ->
        conn.immediateTransaction {
            if(mode()!=r.epoch||pending(r.resultId)!=null||SyncOutbox.pending(this,"result",r.resultId))return@immediateTransaction null
            val s=shadow(r.resultId)?:return@immediateTransaction null
            if(s.epoch!=r.epoch||SyncOutbox.read(this,"result",r.resultId)!=s.row)return@immediateTransaction null
            val receipt=one("SELECT seq,version,updatedAt FROM sync_cas_receipt WHERE operationId=? AND entity='result' AND rowId=? AND epoch=?",
                r.commandId,r.resultId,r.epoch){Triple(it.getLong(0),it.getLong(1),it.getLong(2))}?:return@immediateTransaction null
            val canonical=JsonObject(expected(r)+("updatedAt" to JsonPrimitive(receipt.third)))
            if(receipt.first!=s.seq||receipt.second!=1L||s.row!=canonical)return@immediateTransaction null
            Receipt(receipt.first,receipt.third,digest(canonical))
        }
    }
    private suspend fun PooledConnection.run(sql:String,vararg args:Any?){
        usePrepared(sql){s->args.forEachIndexed{i,v->s.param(i+1,v)};while(s.step())Unit}
    }
    private suspend fun <T>PooledConnection.one(sql:String,vararg args:Any?,read:(androidx.sqlite.SQLiteStatement)->T):T?=
        usePrepared(sql){s->args.forEachIndexed{i,v->s.param(i+1,v)};if(s.step())read(s)else null}
    private fun androidx.sqlite.SQLiteStatement.param(i:Int,v:Any?){when(v){null->bindNull(i);is Long->bindLong(i,v);is Int->bindLong(i,v.toLong());else->bindText(i,v.toString())}}
}

/** Fixed local triggers for protected results, no effect on unshadowed results or ordinary owners. */
internal suspend fun installResultProtection(connection: PooledConnection) = with(connection) {
    for ((event,key) in listOf("INSERT" to "NEW.id","UPDATE" to "NEW.id","DELETE" to "OLD.id")) {
        usePrepared("""CREATE TRIGGER IF NOT EXISTS proof_cas_result_${event.lowercase()} AFTER $event ON result BEGIN
            INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state)
            SELECT 'result',$key,m.epoch,s.seq,s.canonicalJson,NULL,NULL,'PENDING'
            FROM sync_cas_mode m JOIN sync_cas_shadow s ON s.entity='result' AND s.rowId=$key AND s.epoch=m.epoch
            WHERE m.id='owner' AND NOT EXISTS(SELECT 1 FROM sync_cas_pending WHERE entity='result' AND rowId=$key);
            END""") { s -> while(s.step()) Unit }
    }
}

internal suspend fun hasResultShadow(connection: PooledConnection, id: String): Boolean =
    connection.usePrepared("SELECT 1 FROM sync_cas_shadow WHERE entity='result' AND rowId=?") { s ->
        s.bindText(1,id); s.step()
    }
