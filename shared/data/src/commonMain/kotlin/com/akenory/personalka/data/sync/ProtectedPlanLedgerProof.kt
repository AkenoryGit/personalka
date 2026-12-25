package com.akenory.personalka.data.sync

import androidx.room3.PooledConnection
import androidx.room3.useWriterConnection
import androidx.room3.immediateTransaction
import androidx.sqlite.SQLITE_DATA_NULL
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.domain.sync.SyncRules
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.*

/**
 * Isolated local ledger proof, one existing training.plan, no production caller.
 * Local schema only (sync_* never synced/exported). Legacy sync must be fenced on server.
 * Explicit synthetic activation installs SQLite triggers; they retain first base and operation across restarts.
 */
class ProtectedPlanLedgerProof(
    private val db:PersonalkaDatabase,private val client:HttpClient,private val canonicalClockProof:Boolean=false,private val url:suspend ()->String,
) {
    class Intent internal constructor(internal val id:String,internal val epoch:String,internal val seq:Long,
        internal val operation:String,internal val snapshot:JsonObject)
    class Reply internal constructor(internal val operation:String,val accepted:Boolean,val seq:Long?,
        internal val version:Long?,internal val updated:Long?)
    enum class Ack { CLEARED, PRESERVED_NEWER, CONFLICT, REPLAY, REFUSED }
    enum class Pull { CURRENT, APPLIED, CONFLICT, AWAITING_RECEIPT, REFUSED }
    class ConflictView internal constructor(val basePlan:String?,val localPlan:String?,val serverPlan:String?,val canonicalSeq:Long,val state:String)
    private data class Pending(val epoch:String,val seq:Long?,val base:String?,val op:String?,val request:String?,val state:String)

    /** Only clean synthetic initial canonical snapshot with exact full row/seq. Unknown legacy pending is not adopted. */
    suspend fun enable(id:String,seq:Long,epoch:String,canonical:JsonObject):Boolean=db.useWriterConnection { connection ->
        connection.immediateTransaction {
            if(seq<=0||epoch.isBlank()||SyncOutbox.read(this,"training",id)!=canonical||
                one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=0L||
                one("SELECT COUNT(*) FROM sync_cas_mode"){it.getLong(0)}!=0L)return@immediateTransaction false
            run("INSERT INTO sync_cas_mode(id,epoch) VALUES('owner',?)",epoch)
            run("INSERT INTO sync_cas_shadow(entity,rowId,epoch,seq,canonicalJson) VALUES('training',?,?,?,?)",id,epoch,seq,canonical.toString())
            // Separate fixed triggers. WHERE NOT EXISTS (not INSERT OR IGNORE) preserves first base even for outer OR REPLACE.
            for((event,key) in listOf("INSERT" to "NEW.id","UPDATE" to "NEW.id","DELETE" to "OLD.id")){
                run("""CREATE TRIGGER IF NOT EXISTS proof_cas_training_${event.lowercase()} AFTER $event ON training BEGIN
                    INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state)
                    SELECT 'training',$key,m.epoch,s.seq,s.canonicalJson,NULL,NULL,'PENDING'
                    FROM sync_cas_mode m JOIN sync_cas_shadow s ON s.entity='training' AND s.rowId=$key AND s.epoch=m.epoch
                    WHERE m.id='owner' AND NOT EXISTS(SELECT 1 FROM sync_cas_pending WHERE entity='training' AND rowId=$key);
                    END""")
            }
            true
        }
    }

    /** After exact server admission, arm ordinary sync locally without a row shadow. Existing pending data prevents first arm.
     * Same epoch survives process restart; no replacement or clear is available from the worker. */
    suspend fun arm(epoch:String):Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        if(!epoch.matches(Regex("[A-Za-z0-9_-]{1,128}")))return@immediateTransaction false
        val current=one("SELECT epoch FROM sync_cas_mode WHERE id='owner'"){it.getText(0)}
        if(current!=null)return@immediateTransaction current==epoch
        if(one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=0L||
            one("SELECT COUNT(*) FROM sync_cas_pending"){it.getLong(0)}!=0L)return@immediateTransaction false
        run("INSERT INTO sync_cas_mode(id,epoch) VALUES('owner',?)",epoch);true
    }}
    suspend fun armedEpoch():String?=db.useWriterConnection{connection->connection.immediateTransaction{
        one("SELECT epoch FROM sync_cas_mode WHERE id='owner'"){it.getText(0)}
    }}
    /** Exact canonical basis obtained after server reservation; atomically reject any newer local changes. */
    internal suspend fun primeReserved(id:String,seq:Long,epoch:String,canonical:JsonObject):Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        if(seq<=0||one("SELECT epoch FROM sync_cas_mode WHERE id='owner'"){it.getText(0)}!=epoch||
            one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=0L||pending(id)!=null||
            SyncOutbox.read(this,"training",id)!=canonical)return@immediateTransaction false
        val old=shadow(id)
        if(old!=null)return@immediateTransaction old.epoch==epoch&&old.seq==seq&&old.row==canonical
        run("INSERT INTO sync_cas_shadow(entity,rowId,epoch,seq,canonicalJson) VALUES('training',?,?,?,?)",id,epoch,seq,canonical.toString())
        for((event,key) in listOf("INSERT" to "NEW.id","UPDATE" to "NEW.id","DELETE" to "OLD.id")){
            run("""CREATE TRIGGER IF NOT EXISTS proof_cas_training_${event.lowercase()} AFTER $event ON training BEGIN
                INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state)
                SELECT 'training',$key,m.epoch,s.seq,s.canonicalJson,NULL,NULL,'PENDING'
                FROM sync_cas_mode m JOIN sync_cas_shadow s ON s.entity='training' AND s.rowId=$key AND s.epoch=m.epoch
                WHERE m.id='owner' AND NOT EXISTS(SELECT 1 FROM sync_cas_pending WHERE entity='training' AND rowId=$key);
                END""")
        };true
    }}

    private suspend fun PooledConnection.pending(id:String):Pending?=one(
        "SELECT epoch,baseSeq,baseJson,operationId,requestJson,state FROM sync_cas_pending WHERE entity='training' AND rowId=?",id){
        Pending(it.getText(0),if(it.getColumnType(1)==SQLITE_DATA_NULL) null else it.getLong(1),if(it.getColumnType(2)==SQLITE_DATA_NULL)null else it.getText(2),
            if(it.getColumnType(3)==SQLITE_DATA_NULL)null else it.getText(3),if(it.getColumnType(4)==SQLITE_DATA_NULL)null else it.getText(4),it.getText(5))
    }
    private fun JsonObject.n(key:String)=(this[key] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
    private fun JsonObject.text(key:String)=(this[key] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
    private fun parse(s:String)=Json.parseToJsonElement(s).jsonObject

    /** First prepare persists immutable request; restart/retry returns exact previous operation even if newer local edit. */
    suspend fun prepare(id:String,newOperation:String):Intent?=prepareField(id,newOperation,"plan",null,null,null,null)

    /** Only actual guarded domain start change for this exact queued command. No arbitrary row payload. */
    internal suspend fun prepareMove(id:String,command:String,oldStart:String,newStart:String,seq:Long,epoch:String):Intent?=
        prepareField(id,command,"start",oldStart,newStart,seq,epoch)

    private suspend fun prepareField(id:String,newOperation:String,field:String,old:String?,desired:String?,expectedSeq:Long?,expectedEpoch:String?):Intent?=
        db.useWriterConnection{connection->connection.immediateTransaction {
            val p=pending(id)?:return@immediateTransaction null
            val baseSeq=p.seq?:return@immediateTransaction null
            val base=p.base?.let(::parse)?:return@immediateTransaction null
            if(expectedSeq!=null&&(baseSeq!=expectedSeq||p.epoch!=expectedEpoch||base.text(field)!=old))return@immediateTransaction null
            if(p.state=="PREPARED"&&p.op!=null&&p.request!=null){
                val snapshot=parse(p.request)
                if(expectedSeq!=null&&(p.op!=newOperation||snapshot.text(field)!=desired))return@immediateTransaction null
                return@immediateTransaction Intent(id,p.epoch,baseSeq,p.op,snapshot)
            }
            if(p.state!="PENDING"||!newOperation.matches(Regex("[A-Za-z0-9_-]{16,64}")))return@immediateTransaction null
            if(one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=1L||!SyncOutbox.pending(this,"training",id))return@immediateTransaction null
            val row=SyncOutbox.read(this,"training",id)?:return@immediateTransaction null
            val excluded=setOf(field,"version","updatedAt")
            val v=base.n("version")?:return@immediateTransaction null
            val t=base.n("updatedAt")?:return@immediateTransaction null
            if(row.text(field).isNullOrBlank()||row[field]==base[field]||row.n("version")!=v+1||
                (if(canonicalClockProof)(row.n("updatedAt")?:0L)<=0L else (row.n("updatedAt")?:0L)<=t)||row.filterKeys{it !in excluded}!=base.filterKeys{it !in excluded}||
                (expectedSeq!=null&&row.text(field)!=desired))return@immediateTransaction null
            run("UPDATE sync_cas_pending SET operationId=?,requestJson=?,state='PREPARED' WHERE entity='training' AND rowId=?",newOperation,row.toString(),id)
            Intent(id,p.epoch,baseSeq,newOperation,row)
        }}

    internal suspend fun acceptedReceipt(id:String,epoch:String,operation:String):Reply?=db.useWriterConnection{connection->connection.immediateTransaction{
        if(pending(id)!=null||SyncOutbox.pending(this,"training",id))return@immediateTransaction null
        val shadow=shadow(id)?:return@immediateTransaction null
        if(shadow.epoch!=epoch||SyncOutbox.read(this,"training",id)!=shadow.row)return@immediateTransaction null
        val receipt=one("SELECT seq,version,updatedAt FROM sync_cas_receipt WHERE operationId=? AND entity='training' AND rowId=? AND epoch=?",
            operation,id,epoch){listOf(it.getLong(0),it.getLong(1),it.getLong(2))}?:return@immediateTransaction null
        if(receipt[0]!=shadow.seq)return@immediateTransaction null
        Reply(operation,true,receipt[0],receipt[1],receipt[2])
    }}

    /** Only after server confirmed release: exact canonical local row, no pending. New local edits keep shadow protected. */
    internal suspend fun retire(id:String,epoch:String,seq:Long,retain:Boolean=false):Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        if(pending(id)!=null||SyncOutbox.pending(this,"training",id))return@immediateTransaction false
        val shadow=shadow(id)?:return@immediateTransaction true
        if(shadow.epoch!=epoch||shadow.seq!=seq||SyncOutbox.read(this,"training",id)!=shadow.row)return@immediateTransaction false
        if(!retain)run("DELETE FROM sync_cas_shadow WHERE entity='training' AND rowId=? AND epoch=? AND seq=?",id,epoch,seq)
        true
    }}

    /** Ordinary mobile proof API; assistant token never used. Network failures retain persisted request. */
    suspend fun send(token:String,device:String,i:Intent):Reply {
        val version=requireNotNull(i.snapshot.n("version"))
        val updated=requireNotNull(i.snapshot.n("updatedAt"))
        val body=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("capability","owner_cas_plan_proof_v1")
            put("epoch",i.epoch);put("operation_id",i.operation);put("training_id",i.id);put("base_seq",i.seq)
            put("version",version);put("updated_at",updated);put("plan",requireNotNull(i.snapshot.text("plan")))
        }
        val answer=serverCall{client.post(url().trimEnd('/')+"/api/v1/sync/cas-proof/plan"){
            bearerAuth(token);setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
        if(answer["status"]==JsonPrimitive("conflict"))return Reply(i.operation,false,null,null,null)
        val seq=answer.n("seq")
        if(answer["status"]!=JsonPrimitive("accepted")||answer.text("operation_id")!=i.operation||
            seq==null||seq<=i.seq||answer.n("version")!=version||(if(canonicalClockProof)(answer.n("updated_at")?:0L)<=0L else answer.n("updated_at")!=updated))
            throw IllegalStateException("CAS protocol response")
        return Reply(i.operation,true,seq,version,requireNotNull(answer.n("updated_at")))
    }

    /** Receipt, shadow and exact outbox removal are one transaction. Losing/newer intents stay; no automatic rebase. */
    suspend fun acknowledge(i:Intent,r:Reply):Ack=db.useWriterConnection { connection->
        connection.immediateTransaction {
            if(r.operation!=i.operation)return@immediateTransaction Ack.REFUSED
            val recorded=one("SELECT seq,version,updatedAt FROM sync_cas_receipt WHERE operationId=? AND entity='training' AND rowId=? AND epoch=?",
                i.operation,i.id,i.epoch){listOf(it.getLong(0),it.getLong(1),it.getLong(2))}
            if(recorded!=null)return@immediateTransaction if(r.accepted&&recorded==listOf(r.seq,r.version,r.updated))Ack.REPLAY else Ack.REFUSED
            val p=pending(i.id)?:return@immediateTransaction Ack.REFUSED
            if(p.state!="PREPARED"||p.epoch!=i.epoch||p.seq!=i.seq||p.op!=i.operation||p.request?.let(::parse)!=i.snapshot)
                return@immediateTransaction Ack.REFUSED
            if(!r.accepted){
                run("UPDATE sync_cas_pending SET state='CONFLICT' WHERE entity='training' AND rowId=?",i.id)
                return@immediateTransaction Ack.CONFLICT
            }
            val seq=r.seq?:return@immediateTransaction Ack.REFUSED
            val version=r.version?:return@immediateTransaction Ack.REFUSED
            val updated=r.updated?:return@immediateTransaction Ack.REFUSED
            if(seq<=i.seq||version!=i.snapshot.n("version")||(if(canonicalClockProof)updated<=0 else updated!=i.snapshot.n("updatedAt")))return@immediateTransaction Ack.REFUSED
            val canonical=if(canonicalClockProof)JsonObject(i.snapshot+mapOf("updatedAt" to JsonPrimitive(updated))) else i.snapshot
            val observed=shadow(i.id)?:return@immediateTransaction Ack.REFUSED
            if(observed.epoch!=i.epoch||(observed.seq==seq&&observed.row!=canonical))return@immediateTransaction Ack.REFUSED
            run("INSERT INTO sync_cas_receipt(operationId,entity,rowId,epoch,seq,version,updatedAt) VALUES(?,'training',?,?,?,?,?)",
                i.operation,i.id,i.epoch,seq,version,updated)
            run("UPDATE sync_cas_shadow SET seq=?,canonicalJson=? WHERE entity='training' AND rowId=? AND epoch=? AND seq<=?",
                seq,canonical.toString(),i.id,i.epoch,seq)
            val actual=SyncOutbox.read(this,"training",i.id)
            val out=one("SELECT updatedAt FROM sync_outbox WHERE entity='training' AND rowId=?",i.id){it.getLong(0)}
            if(actual==i.snapshot && out==i.snapshot.n("updatedAt") && (!canonicalClockProof||observed.seq<=seq)){
                if(canonicalClockProof&&actual!=canonical){
                    val columns=SyncOutbox.columns(this,"training")
                    if(canonical.keys!=columns)error("canonical receipt columns")
                    SyncOutbox.write(this,"training",canonical,columns)
                    if(SyncOutbox.read(this,"training",i.id)!=canonical)error("canonical receipt apply")
                    SyncOutbox.forget(this,"training",i.id)
                }else run("DELETE FROM sync_outbox WHERE entity='training' AND rowId=? AND updatedAt=?",i.id,updated)
                run("DELETE FROM sync_cas_pending WHERE entity='training' AND rowId=?",i.id)
                Ack.CLEARED
            }else{
                run("UPDATE sync_cas_pending SET state='ACK_NEWER' WHERE entity='training' AND rowId=?",i.id)
                Ack.PRESERVED_NEWER
            }
        }
    }


    private data class Shadow(val epoch:String,val seq:Long,val row:JsonObject)
    private suspend fun PooledConnection.shadow(id:String):Shadow?=one(
        "SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity='training' AND rowId=?",id){
        Shadow(it.getText(0),it.getLong(1),parse(it.getText(2)))
    }
    private suspend fun PooledConnection.updateShadow(id:String,epoch:String,seq:Long,row:JsonObject){
        run("UPDATE sync_cas_shadow SET seq=?,canonicalJson=? WHERE entity='training' AND rowId=? AND epoch=?",seq,row.toString(),id,epoch)
    }

    /** Exact canonical pull proof for one existing own training. Never uses legacy LWW or clears pre-existing pending. */
    suspend fun pull(token:String,device:String,id:String):Pull {
        val priorResult:Shadow?=db.useWriterConnection { connection -> connection.immediateTransaction { shadow(id) } }
        val prior=priorResult?:return Pull.REFUSED
        val body=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("capability","owner_cas_plan_proof_v1")
            put("epoch",prior.epoch);put("training_id",id)
        }
        val answer=serverCall{client.post(url().trimEnd('/')+"/api/v1/sync/cas-proof/read"){
            bearerAuth(token);setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
        if(answer["status"]!=JsonPrimitive("canonical"))return Pull.REFUSED
        val incoming=answer["data"] as? JsonObject?:return Pull.REFUSED
        val seq=answer.n("seq")?:return Pull.REFUSED
        if(seq<=0||incoming.text("id")!=id||incoming.n("version")==null||incoming.n("updatedAt")==null||
            incoming["deletedAt"] !in listOf(null,JsonNull)||incoming.text("scope")=="CLUB"||
            incoming.text("owner")!="SELF"||incoming.text("conductedBy")!="SELF"||incoming.text("status")!="PLANNED")return Pull.REFUSED
        return db.useWriterConnection{connection->connection.immediateTransaction{observeCanonical(id,prior.epoch,seq,incoming)}}
    }

    /** Test-only hook into actual ordinary receive transaction. A protected row never reaches LWW. */
    internal suspend fun observeOrdinary(connection:PooledConnection,change:JsonObject):Boolean=with(connection){
        val entity=change.text("entity")?:return@with false
        val id=change.text("id")?:return@with false
        if(entity=="participation")return@with observeAuxiliary("participation",id,change,setOf("behavior","version","updatedAt"))
        if(entity=="client")return@with observeAuxiliary("client",id,change,setOf("pendingPlan","version","updatedAt"))
        if(entity!="training")return@with false
        val prior=shadow(id)?:return@with false
        val data=change["data"] as? JsonObject?:throw IllegalStateException("protected incoming missing")
        val seq=change.n("seq")?:throw IllegalStateException("protected incoming seq")
        if(change.n("version")!=data.n("version")||change.n("updated_at")!=data.n("updatedAt")||
            change["deleted_at"]!=JsonNull||!validCanonical(id,seq,data))
            throw IllegalStateException("protected incoming invalid")
        if(observeCanonical(id,prior.epoch,seq,data)==Pull.REFUSED)
            throw IllegalStateException("protected incoming conflict")
        true
    }


    /** Actual protected ordinary pull for the diary participation row. No LWW or pending deletion. */
    private suspend fun PooledConnection.observeAuxiliary(entity:String,id:String,change:JsonObject,allowed:Set<String>):Boolean{
        val old=one("SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",entity,id){
            Shadow(it.getText(0),it.getLong(1),parse(it.getText(2)))
        }?:return false
        val canonical=change["data"] as? JsonObject?:error("protected participation unavailable")
        val seq=change.n("seq")?:error("protected participation seq")
        if(canonical.text("id")!=id||canonical.text("coachId")!=old.row.text("coachId")||change["deleted_at"]!=JsonNull||
            canonical["deletedAt"] !in listOf(null,JsonNull)||change.n("version")!=canonical.n("version")||
            change.n("updated_at")!=canonical.n("updatedAt")||seq<old.seq||
            (seq==old.seq&&canonical!=old.row)||(seq>old.seq&&(canonical.n("version")?:0L)<=(old.row.n("version")?:Long.MAX_VALUE)))
            error("protected participation revision")
        val queued=SyncOutbox.pending(this,entity,id)
        val state=one("SELECT state FROM sync_cas_pending WHERE entity=? AND rowId=?",entity,id){it.getText(0)}
        if(queued||state!=null){
            if(!queued||state==null)error("protected participation pending")
            if(seq>old.seq){
                run("UPDATE sync_cas_shadow SET seq=?,canonicalJson=? WHERE entity=? AND rowId=?",seq,canonical.toString(),entity,id)
                if(state=="PENDING")run("UPDATE sync_cas_pending SET state='CONFLICT' WHERE entity=? AND rowId=?",entity,id)
            }
            return true
        }
        val local=SyncOutbox.read(this,entity,id)?:error("protected participation missing")
        if(local.filterKeys{it !in allowed}!=canonical.filterKeys{it !in allowed})error("protected participation change")
        if(local!=canonical){
            val columns=SyncOutbox.columns(this,entity)
            if(canonical.keys!=columns)error("protected participation columns")
            SyncOutbox.write(this,entity,canonical,columns)
            if(SyncOutbox.read(this,entity,id)!=canonical)error("protected participation apply")
            SyncOutbox.forget(this,entity,id)
            run("DELETE FROM sync_cas_pending WHERE entity=? AND rowId=?",entity,id)
        }
        run("UPDATE sync_cas_shadow SET seq=?,canonicalJson=? WHERE entity=? AND rowId=?",seq,canonical.toString(),entity,id)
        return true
    }

    internal suspend fun active():Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        one("SELECT COUNT(*) FROM sync_cas_mode"){it.getLong(0)}==1L
    }}

    private fun validCanonical(id:String,seq:Long,incoming:JsonObject):Boolean =
        seq>0&&incoming.text("id")==id&&incoming.n("version")!=null&&incoming.n("updatedAt")!=null&&
        incoming["deletedAt"] in listOf(null,JsonNull)&&incoming.text("scope")!="CLUB"&&
        incoming.text("owner")=="SELF"&&incoming.text("conductedBy")=="SELF"&&incoming.text("status") in setOf("PLANNED","DONE")

    private suspend fun PooledConnection.observeCanonical(id:String,epoch:String,seq:Long,incoming:JsonObject):Pull{
            val old=shadow(id)?:return Pull.REFUSED
            if(old.epoch!=epoch||seq<old.seq||(seq==old.seq&&incoming!=old.row)||
                (seq>old.seq&&((incoming.n("version")?:0L)<=(old.row.n("version")?:Long.MAX_VALUE)||
                (incoming.n("updatedAt")?:0L)<(old.row.n("updatedAt")?:Long.MAX_VALUE))))return Pull.REFUSED
            val p=pending(id)
            val queued=SyncOutbox.pending(this,"training",id)
            val local=SyncOutbox.read(this,"training",id)?:return Pull.REFUSED
            if(p!=null||queued){
                // If shadow advanced due an accepted-but-unacknowledged operation, replay its durable receipt first.
                val pendingRow=p?:return Pull.REFUSED
                if(pendingRow.epoch!=old.epoch||!queued)return Pull.REFUSED
                if(seq>old.seq)updateShadow(id,old.epoch,seq,incoming)
                if(pendingRow.state=="PREPARED")return Pull.AWAITING_RECEIPT
                if(pendingRow.state in setOf("CONFLICT","ACK_NEWER"))return Pull.CONFLICT
                if(seq==pendingRow.seq)return Pull.CURRENT
                run("UPDATE sync_cas_pending SET state='CONFLICT' WHERE entity='training' AND rowId=?",id)
                return Pull.CONFLICT
            }
            // Only clean plan-only change in proof; no tombstone, create, arbitrary row changes or domain side effects.
            val allowed=setOf("plan","fact","start","planCarriedFromId","planCarriedText","version","updatedAt")
            if(local.filterKeys{it !in allowed}!=incoming.filterKeys{it !in allowed})return Pull.REFUSED
            if(local==incoming){
                updateShadow(id,old.epoch,seq,incoming)
                return Pull.CURRENT
            }
            val columns=SyncOutbox.columns(this,"training")
            if(incoming.keys!=columns)return Pull.REFUSED
            SyncOutbox.write(this,"training",incoming,columns)
            if(SyncOutbox.read(this,"training",id)!=incoming)throw IllegalStateException("canonical apply mismatch")
            // No pending existed before; only remove entries generated by this very canonical write in the same transaction.
            SyncOutbox.forget(this,"training",id)
            run("DELETE FROM sync_cas_pending WHERE entity='training' AND rowId=?",id)
            updateShadow(id,old.epoch,seq,incoming)
            return Pull.APPLIED

    }

    /** Local-only conflict summary for future explicit user resolution. Never sends private text elsewhere. */
    suspend fun conflictView(id:String):ConflictView?=db.useWriterConnection{connection->connection.immediateTransaction{
        val p=pending(id)?:return@immediateTransaction null
        if(p.state !in setOf("CONFLICT","ACK_NEWER"))return@immediateTransaction null
        val base=p.base?.let(::parse)?:return@immediateTransaction null
        val local=SyncOutbox.read(this,"training",id)?:return@immediateTransaction null
        val canonical=shadow(id)?:return@immediateTransaction null
        ConflictView(base.text("plan"),local.text("plan"),canonical.row.text("plan"),canonical.seq,p.state)
    }}

    /** Narrow, non-content status for test and eventual reconciliation UI. */
    suspend fun state(id:String):String?=db.useWriterConnection{connection->connection.immediateTransaction{pending(id)?.state}}
    private suspend fun PooledConnection.run(sql:String,vararg args:Any?){
        usePrepared(sql){s->args.forEachIndexed{idx,v->s.param(idx+1,v)};while(s.step())Unit}
    }
    private suspend fun <T>PooledConnection.one(sql:String,vararg args:Any?,read:(androidx.sqlite.SQLiteStatement)->T):T?=
        usePrepared(sql){s->args.forEachIndexed{idx,v->s.param(idx+1,v)};if(s.step())read(s)else null}
    private fun androidx.sqlite.SQLiteStatement.param(i:Int,v:Any?){when(v){null->bindNull(i);is Long->bindLong(i,v);is Int->bindLong(i,v.toLong());else->bindText(i,v.toString())}}
}
