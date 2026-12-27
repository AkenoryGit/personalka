package com.akenory.personalka.data.sync

import androidx.room3.PooledConnection
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.assistant.AssistantLinkedCompetitionResultCreateLocalResult
import com.akenory.personalka.data.assistant.AssistantLinkedCompetitionResultCreateProof
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.domain.assistant.*
import kotlinx.serialization.json.*

/** A two-row typed command only: existing start + absent linked result. Existing local ledger schema is reused. */
internal class ProtectedLinkedCompetitionResultLedger(private val db:PersonalkaDatabase,private val sha256:(String)->String){
    internal class Intent(val rows:JsonObject){override fun toString()="LinkedResultIntent(redacted)"}
    internal data class Stamp(val ref:DiaryRowRef,val seq:Long,val version:Long,val updatedAt:Long){
        override fun toString()="LinkedResultStamp(redacted)"
    }
    internal class Receipt(val stamps:List<Stamp>,val digest:String){override fun toString()="LinkedResultReceipt(redacted)"}
    private data class Shadow(val epoch:String,val seq:Long,val row:JsonObject)
    private data class Pending(val epoch:String,val op:String?,val baseSeq:Long?,val base:JsonObject?,val row:JsonObject?,val state:String)
    private class Rollback:RuntimeException()
    private fun JsonObject.n(k:String)=(this[k]as?JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
    private fun JsonObject.t(k:String)=(this[k]as?JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
    private fun parse(s:String)=Json.parseToJsonElement(s).jsonObject
    private fun start(r:AssistantLinkedCompetitionResultCreateRequest)=DiaryRowRef("competition_start",r.startId)
    private fun result(r:AssistantLinkedCompetitionResultCreateRequest)=DiaryRowRef("result",r.resultId)
    private fun refs(r:AssistantLinkedCompetitionResultCreateRequest)=listOf(start(r),result(r))
    private fun dependency(r:AssistantLinkedCompetitionResultCreateRequest)=mapOf(
        DiaryRowRef("client",r.clientId) to (r.clientSequence to r.clientRevision),
        DiaryRowRef("competition",r.competitionId) to (r.competitionSequence to r.competitionRevision),
        DiaryRowRef("competition_entry",r.entryId) to (r.entrySequence to r.entryRevision),
        start(r) to (r.startSequence to r.startRevision))
    private fun baseSeq(r:AssistantLinkedCompetitionResultCreateRequest,ref:DiaryRowRef)=if(ref==start(r))r.startSequence else 0L
    private fun version(r:AssistantLinkedCompetitionResultCreateRequest,ref:DiaryRowRef)=if(ref==start(r))r.startRevision.version.toLong()+1 else 1L
    private fun receiptKey(r:AssistantLinkedCompetitionResultCreateRequest,ref:DiaryRowRef)="linked:"+r.commandId+":"+ref.entity
    private fun digest(rows:JsonObject)=sha256(JsonObject(rows.entries.sortedBy{it.key}.associate{(k,v)->
        k to JsonObject(v.jsonObject.entries.sortedBy{it.key}.associate{it.key to it.value})
    }).toString())
    private fun expectedResult(r:AssistantLinkedCompetitionResultCreateRequest)=buildJsonObject{
        put("id",r.resultId);put("coachId",r.localCoachId);put("createdAt",r.issuedAt);put("updatedAt",r.issuedAt)
        put("version",1);put("deletedAt",JsonNull);put("clientId",r.clientId);put("date",r.date.toString())
        put("style",r.event.style.name);put("distanceM",r.event.distanceM);put("poolM",r.event.poolM)
        put("timeCs",r.timeCs);put("kind","COMPETITION");put("eventName",r.eventName);put("note",JsonNull)
    }
    private fun expectedStart(r:AssistantLinkedCompetitionResultCreateRequest,base:JsonObject)=JsonObject(base+mapOf(
        "updatedAt" to JsonPrimitive(r.issuedAt),"version" to JsonPrimitive(r.startRevision.version.toLong()+1),
        "resultCs" to JsonPrimitive(r.timeCs),"resultId" to JsonPrimitive(r.resultId)))
    private fun expectedRows(r:AssistantLinkedCompetitionResultCreateRequest,base:JsonObject)=JsonObject(mapOf(
        "competition_start" to expectedStart(r,base),"result" to expectedResult(r)))
    private fun validStartBase(r:AssistantLinkedCompetitionResultCreateRequest,base:JsonObject)=
        base.t("id")==r.startId&&base.t("coachId")==r.localCoachId&&base.t("competitionId")==r.competitionId&&
            base.t("entryId")==r.entryId&&base.t("clientId")==r.clientId&&base.t("style")==r.event.style.name&&
            base.n("distanceM")==r.event.distanceM.toLong()&&base.n("version")==r.startRevision.version.toLong()&&
            base.n("updatedAt")==r.startRevision.updatedAt&&base["deletedAt"]==JsonNull&&base["resultId"]==JsonNull&&base["resultCs"]==JsonNull
    private fun completedStart(r:AssistantLinkedCompetitionResultCreateRequest,row:JsonObject)=
        row.t("id")==r.startId&&row.t("coachId")==r.localCoachId&&row.t("competitionId")==r.competitionId&&
            row.t("entryId")==r.entryId&&row.t("clientId")==r.clientId&&row.t("style")==r.event.style.name&&
            row.n("distanceM")==r.event.distanceM.toLong()&&row["deletedAt"]==JsonNull&&row.t("resultId")==r.resultId&&
            row.n("resultCs")==r.timeCs.toLong()&&row.n("version")==r.startRevision.version.toLong()+1

    private suspend fun PooledConnection.mode()=one("SELECT epoch FROM sync_cas_mode WHERE id='owner'"){it.getText(0)}
    private suspend fun PooledConnection.shadow(ref:DiaryRowRef)=one("SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",ref.entity,ref.id){
        Shadow(it.getText(0),it.getLong(1),parse(it.getText(2)))
    }
    private suspend fun PooledConnection.pending(ref:DiaryRowRef)=one("SELECT epoch,operationId,baseSeq,baseJson,requestJson,state FROM sync_cas_pending WHERE entity=? AND rowId=?",ref.entity,ref.id){
        fun str(i:Int)=if(it.getColumnType(i)==androidx.sqlite.SQLITE_DATA_NULL)null else it.getText(i)
        Pending(it.getText(0),str(1),if(it.getColumnType(2)==androidx.sqlite.SQLITE_DATA_NULL)null else it.getLong(2),
            str(3)?.let(::parse),str(4)?.let(::parse),it.getText(5))
    }
    private suspend fun PooledConnection.outAt(ref:DiaryRowRef)=one("SELECT updatedAt FROM sync_outbox WHERE entity=? AND rowId=?",ref.entity,ref.id){it.getLong(0)}
    private suspend fun PooledConnection.insertShadow(ref:DiaryRowRef,epoch:String,seq:Long,row:JsonObject){
        run("INSERT INTO sync_cas_shadow(entity,rowId,epoch,seq,canonicalJson) VALUES(?,?,?,?,?)",ref.entity,ref.id,epoch,seq,row.toString())
    }

    /** Exact immutable pair from persisted command after crash; incoming canonical does not alter pending. */
    suspend fun prepared(r:AssistantLinkedCompetitionResultCreateRequest):Intent?=db.useWriterConnection{conn->conn.immediateTransaction{
        if(mode()!=r.epoch)return@immediateTransaction null
        val base=pending(start(r))?.base?:return@immediateTransaction null
        if(!validStartBase(r,base))return@immediateTransaction null
        val rows=expectedRows(r,base)
        for(ref in refs(r)){
            val p=pending(ref)?:return@immediateTransaction null
            val s=shadow(ref)?:return@immediateTransaction null
            val expectedBase=if(ref==start(r))base else JsonObject(emptyMap())
            if(p.epoch!=r.epoch||p.op!=r.commandId||p.baseSeq!=baseSeq(r,ref)||p.base!=expectedBase||
                p.state!="LINKED_PREPARED"||p.row!=rows[ref.entity]||s.epoch!=r.epoch||s.seq<baseSeq(r,ref)||
                (s.seq==baseSeq(r,ref)&&s.row!=expectedBase)||!SyncOutbox.pending(this,ref.entity,ref.id))
                return@immediateTransaction null
        }
        Intent(rows)
    }}

    /** Canonical bases + both protected shadows + actual repository writes + immutable intents in one transaction. */
    suspend fun create(r:AssistantLinkedCompetitionResultCreateRequest,bases:List<DiaryCanonicalBase>):Intent?=try{
        db.withWriteTransaction{
            val base:JsonObject= db.useWriterConnection{conn->conn.immediateTransaction<JsonObject?>{
                val wanted=dependency(r)
                if(mode()!=r.epoch||bases.size!=wanted.size||bases.map{it.ref}.toSet()!=wanted.keys||
                    one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=0L||
                    one("SELECT COUNT(*) FROM sync_cas_pending"){it.getLong(0)}!=0L||
                    SyncOutbox.read(this,"result",r.resultId)!=null||shadow(result(r))!=null)return@immediateTransaction null
                for(b in bases){
                    val expected=wanted.getValue(b.ref)
                    if(b.seq!=expected.first||b.row.t("id")!=b.ref.id||b.row.t("coachId")!=r.localCoachId||
                        b.row.n("version")!=expected.second.version.toLong()||b.row.n("updatedAt")!=expected.second.updatedAt||
                        b.row["deletedAt"]!=JsonNull||SyncOutbox.read(this,b.ref.entity,b.ref.id)!=b.row)return@immediateTransaction null
                }
                val startBase=bases.single{it.ref==start(r)}.row
                if(!validStartBase(r,startBase))return@immediateTransaction null
                val old=shadow(start(r))
                if(old!=null&&(old.epoch!=r.epoch||old.seq!=r.startSequence||old.row!=startBase))return@immediateTransaction null
                if(old==null)insertShadow(start(r),r.epoch,r.startSequence,startBase)
                insertShadow(result(r),r.epoch,0,JsonObject(emptyMap()))
                installResultProtection(this);installCompetitionStartProtection(this)
                startBase
            }}?:throw Rollback()
            // Server-issued clock, actual linked competition result transaction, no standalone result creation.
            if(AssistantLinkedCompetitionResultCreateProof(db){r.issuedAt}.applyConfirmed(r) !is AssistantLinkedCompetitionResultCreateLocalResult.Applied)
                throw Rollback()
            db.useWriterConnection{conn->conn.immediateTransaction{
                val rows=expectedRows(r,base)
                for(ref in refs(r)){
                    val row=SyncOutbox.read(this,ref.entity,ref.id)?:throw Rollback()
                    val p=pending(ref)?:throw Rollback()
                    val baseRow=if(ref==start(r))base else JsonObject(emptyMap())
                    if(row!=rows[ref.entity]||outAt(ref)!=r.issuedAt||p.epoch!=r.epoch||
                        p.state!="PENDING"||p.op!=null||p.row!=null||p.baseSeq!=baseSeq(r,ref)||p.base!=baseRow)throw Rollback()
                }
                for(ref in refs(r))run("UPDATE sync_cas_pending SET operationId=?,requestJson=?,state='LINKED_PREPARED' WHERE entity=? AND rowId=?",
                    r.commandId,rows.getValue(ref.entity).toString(),ref.entity,ref.id)
                Intent(rows)
            }}
        }
    }catch(_:Rollback){null}

    suspend fun exactPending(r:AssistantLinkedCompetitionResultCreateRequest,intent:Intent):Boolean=db.useWriterConnection{conn->conn.immediateTransaction{
        refs(r).all{ref->
            val p=pending(ref)
            p?.state=="LINKED_PREPARED"&&p.op==r.commandId&&p.row==intent.rows[ref.entity]&&
                SyncOutbox.read(this,ref.entity,ref.id)==intent.rows[ref.entity]&&outAt(ref)==r.issuedAt
        }
    }}

    /** All receipt rows validated before either is cleared; newer local UI edit retains both. */
    suspend fun acknowledge(r:AssistantLinkedCompetitionResultCreateRequest,intent:Intent,stamps:List<Stamp>,canonical:JsonObject,canonicalDigest:String):Receipt?=
        db.useWriterConnection{conn->conn.immediateTransaction{
            if(mode()!=r.epoch||stamps.size!=2||stamps.map{it.ref}.toSet()!=refs(r).toSet()||
                canonical.keys!=setOf("competition_start","result")||!canonicalDigest.matches(Regex("[0-9a-f]{64}"))||digest(canonical)!=canonicalDigest)
                return@immediateTransaction null
            val base=pending(start(r))?.base?:return@immediateTransaction null
            if(!validStartBase(r,base)||intent.rows!=expectedRows(r,base))return@immediateTransaction null
            for(ref in refs(r)){
                val a=stamps.single{it.ref==ref};val p=pending(ref)?:return@immediateTransaction null;val s=shadow(ref)?:return@immediateTransaction null
                val submitted=intent.rows.getValue(ref.entity).jsonObject
                val expected=JsonObject(submitted+("updatedAt" to JsonPrimitive(a.updatedAt)))
                val baseRow=if(ref==start(r))base else JsonObject(emptyMap())
                if(a.seq<=baseSeq(r,ref)||a.version!=version(r,ref)||a.updatedAt<r.issuedAt||canonical[ref.entity]!=expected||
                    p.epoch!=r.epoch||p.op!=r.commandId||p.baseSeq!=baseSeq(r,ref)||p.base!=baseRow||p.row!=submitted||p.state!="LINKED_PREPARED"||
                    s.epoch!=r.epoch||s.seq>a.seq||(s.seq==a.seq&&s.row!=expected))return@immediateTransaction null
            }
            val exact=refs(r).all{SyncOutbox.read(this,it.entity,it.id)==intent.rows[it.entity]&&outAt(it)==r.issuedAt}
            for(ref in refs(r)){
                val a=stamps.single{it.ref==ref}
                val row=canonical.getValue(ref.entity).jsonObject
                run("UPDATE sync_cas_shadow SET seq=?,canonicalJson=? WHERE entity=? AND rowId=? AND epoch=?",a.seq,row.toString(),ref.entity,ref.id,r.epoch)
                if(!exact){
                    run("UPDATE sync_cas_pending SET state='ACK_NEWER' WHERE entity=? AND rowId=?",ref.entity,ref.id)
                    continue
                }
                val columns=SyncOutbox.columns(this,ref.entity)
                if(row.keys!=columns)throw Rollback()
                SyncOutbox.write(this,ref.entity,row,columns)
                if(SyncOutbox.read(this,ref.entity,ref.id)!=row)throw Rollback()
                SyncOutbox.forget(this,ref.entity,ref.id)
                run("INSERT INTO sync_cas_receipt(operationId,entity,rowId,epoch,seq,version,updatedAt) VALUES(?,?,?,?,?,?,?)",
                    receiptKey(r,ref),ref.entity,ref.id,r.epoch,a.seq,a.version,a.updatedAt)
                run("DELETE FROM sync_cas_pending WHERE entity=? AND rowId=?",ref.entity,ref.id)
            }
            if(exact)Receipt(stamps,canonicalDigest)else null
        }}

    /** Durable receipt replay only after both exact canonical local rows and no pending/outbox. */
    suspend fun acceptedReceipt(r:AssistantLinkedCompetitionResultCreateRequest):Receipt?=db.useWriterConnection{conn->conn.immediateTransaction{
        if(mode()!=r.epoch)return@immediateTransaction null
        val stamps=mutableListOf<Stamp>();val rows=mutableMapOf<String,JsonElement>()
        for(ref in refs(r)){
            if(pending(ref)!=null||SyncOutbox.pending(this,ref.entity,ref.id))return@immediateTransaction null
            val s=shadow(ref)?:return@immediateTransaction null
            if(s.epoch!=r.epoch||SyncOutbox.read(this,ref.entity,ref.id)!=s.row)return@immediateTransaction null
            val a=one("SELECT seq,version,updatedAt FROM sync_cas_receipt WHERE operationId=? AND entity=? AND rowId=? AND epoch=?",
                receiptKey(r,ref),ref.entity,ref.id,r.epoch){Stamp(ref,it.getLong(0),it.getLong(1),it.getLong(2))}
                ?:return@immediateTransaction null
            if(a.seq!=s.seq||a.version!=version(r,ref)||a.updatedAt!=s.row.n("updatedAt"))return@immediateTransaction null
            if(ref==start(r)){
                if(!completedStart(r,s.row))return@immediateTransaction null
            }else if(s.row!=JsonObject(expectedResult(r)+("updatedAt" to JsonPrimitive(a.updatedAt))))return@immediateTransaction null
            stamps+=a;rows[ref.entity]=s.row
        }
        Receipt(stamps,digest(JsonObject(rows)))
    }}

    private suspend fun PooledConnection.run(sql:String,vararg args:Any?){
        usePrepared(sql){s->args.forEachIndexed{i,v->s.param(i+1,v)};while(s.step())Unit}
    }
    private suspend fun <T>PooledConnection.one(sql:String,vararg args:Any?,read:(androidx.sqlite.SQLiteStatement)->T):T?=
        usePrepared(sql){s->args.forEachIndexed{i,v->s.param(i+1,v)};if(s.step())read(s)else null}
    private fun androidx.sqlite.SQLiteStatement.param(i:Int,v:Any?){when(v){null->bindNull(i);is Long->bindLong(i,v);is Int->bindLong(i,v.toLong());else->bindText(i,v.toString())}}
}

/** Fixed triggers only for shadowed linked starts. Unprotected ordinary starts unchanged. */
internal suspend fun installCompetitionStartProtection(connection:PooledConnection)=with(connection){
    for((event,key)in listOf("INSERT" to "NEW.id","UPDATE" to "NEW.id","DELETE" to "OLD.id")){
        usePrepared("""CREATE TRIGGER IF NOT EXISTS proof_cas_competition_start_${event.lowercase()} AFTER $event ON competition_start BEGIN
            INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state)
            SELECT 'competition_start',$key,m.epoch,s.seq,s.canonicalJson,NULL,NULL,'PENDING'
            FROM sync_cas_mode m JOIN sync_cas_shadow s ON s.entity='competition_start' AND s.rowId=$key AND s.epoch=m.epoch
            WHERE m.id='owner' AND NOT EXISTS(SELECT 1 FROM sync_cas_pending WHERE entity='competition_start' AND rowId=$key);
            END"""){s->while(s.step())Unit}
    }
}
internal suspend fun hasCompetitionStartShadow(connection:PooledConnection,id:String):Boolean=
    connection.usePrepared("SELECT 1 FROM sync_cas_shadow WHERE entity='competition_start' AND rowId=?"){s->s.bindText(1,id);s.step()}

internal suspend fun hasGuardedCompetitionPending(connection:PooledConnection,entity:String,id:String):Boolean=
    connection.usePrepared("SELECT 1 FROM sync_cas_pending WHERE entity=? AND rowId=?"){s->
        s.bindText(1,entity);s.bindText(2,id);s.step()
    }
