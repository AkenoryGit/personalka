package com.akenory.personalka.data.sync

import androidx.room3.PooledConnection
import androidx.room3.useWriterConnection
import androidx.room3.immediateTransaction
import androidx.sqlite.SQLITE_DATA_NULL
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.domain.assistant.*
import kotlinx.serialization.json.*

/** Synthetic mobile-only base priming from previously verified canonical sync, not assistant payload. */
class DiaryCanonicalBase(val ref:DiaryRowRef,val seq:Long,val row:JsonObject)
internal data class DiaryWireStamp(val ref:DiaryRowRef,val seq:Long,val version:Long,val updated:Long)

/** Isolated three-row ledger proof on existing local sync_cas_* schema. No production caller. */
class ProtectedDiaryLedgerProof(private val db:PersonalkaDatabase,private val canonicalClockProof:Boolean=false){
    internal class Row(val ref:DiaryRowRef,val baseSeq:Long,val snapshot:JsonObject)
    internal class Bundle(val command:String,val epoch:String,val rows:List<Row>)
    enum class Ack { CLEARED, PRESERVED_NEWER, CONFLICT, REFUSED }
    private data class Pending(val epoch:String,val seq:Long?,val base:String?,val op:String?,val request:String?,val state:String)
    private fun refs(r:AssistantDiaryRequest)=r.dependencyRefs()
    private fun JsonObject.n(k:String)=(this[k] as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
    private fun JsonObject.text(k:String)=(this[k] as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
    private fun parse(s:String)=Json.parseToJsonElement(s).jsonObject
    private fun receiptKey(command:String,ref:DiaryRowRef)=command+":"+ref.entity+":"+ref.id
    internal fun Bundle.stamps()=rows.map{row->DiaryWireStamp(row.ref,row.baseSeq,requireNotNull(row.snapshot.n("version")),requireNotNull(row.snapshot.n("updatedAt")))}

    /** Explicit clean synthetic enrollment/three known canonical bases, installs fixed triggers for reserved row kinds only. */
    suspend fun enable(epoch:String,bases:List<DiaryCanonicalBase>):Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        if(epoch.isBlank()||bases.size !in 2..3||bases.map{it.ref}.toSet().size!=bases.size||bases.count{it.ref.entity=="training"} !in 1..2||
            bases.count{it.ref.entity=="participation"}!=1||bases.any{it.ref.entity !in setOf("training","participation","client")}||bases.any{it.seq<=0||SyncOutbox.read(this,it.ref.entity,it.ref.id)!=it.row}||
            one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=0L||one("SELECT COUNT(*) FROM sync_cas_mode"){it.getLong(0)}!=0L)return@immediateTransaction false
        run("INSERT INTO sync_cas_mode(id,epoch) VALUES('owner',?)",epoch)
        for(b in bases)run("INSERT INTO sync_cas_shadow(entity,rowId,epoch,seq,canonicalJson) VALUES(?,?,?,?,?)",b.ref.entity,b.ref.id,epoch,b.seq,b.row.toString())
        for(entity in listOf("training","participation","client"))for((event,key) in listOf("INSERT" to "NEW.id","UPDATE" to "NEW.id","DELETE" to "OLD.id")){
            run("""CREATE TRIGGER IF NOT EXISTS proof_cas_${entity}_${event.lowercase()} AFTER $event ON $entity BEGIN
                INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state)
                SELECT '$entity',$key,m.epoch,s.seq,s.canonicalJson,NULL,NULL,'PENDING'
                FROM sync_cas_mode m JOIN sync_cas_shadow s ON s.entity='$entity' AND s.rowId=$key AND s.epoch=m.epoch
                WHERE m.id='owner' AND NOT EXISTS(SELECT 1 FROM sync_cas_pending WHERE entity='$entity' AND rowId=$key);
                END""")
        }
        true
    }}
    internal suspend fun primeReserved(epoch:String,bases:List<DiaryCanonicalBase>):Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        if(epoch.isBlank()||bases.size !in 2..3||bases.map{it.ref}.toSet().size!=bases.size||bases.count{it.ref.entity=="training"} !in 1..2||
            bases.count{it.ref.entity=="participation"}!=1||bases.any{it.ref.entity !in setOf("training","participation","client")}||bases.any{it.seq<=0||SyncOutbox.read(this,it.ref.entity,it.ref.id)!=it.row}||
            one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=0L||one("SELECT epoch FROM sync_cas_mode WHERE id='owner'"){it.getText(0)}!=epoch||one("SELECT COUNT(*) FROM sync_cas_pending"){it.getLong(0)}!=0L)return@immediateTransaction false
        for(b in bases){
            val old=one("SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",b.ref.entity,b.ref.id){Triple(it.getText(0),it.getLong(1),parse(it.getText(2)))}
            if(old!=null&&old!=Triple(epoch,b.seq,b.row))return@immediateTransaction false
        }
        for(b in bases)run("INSERT INTO sync_cas_shadow(entity,rowId,epoch,seq,canonicalJson) VALUES(?,?,?,?,?) ON CONFLICT(entity,rowId) DO NOTHING",b.ref.entity,b.ref.id,epoch,b.seq,b.row.toString())
        for(entity in listOf("training","participation","client"))for((event,key) in listOf("INSERT" to "NEW.id","UPDATE" to "NEW.id","DELETE" to "OLD.id")){
            run("""CREATE TRIGGER IF NOT EXISTS proof_cas_${entity}_${event.lowercase()} AFTER $event ON $entity BEGIN
                INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state)
                SELECT '$entity',$key,m.epoch,s.seq,s.canonicalJson,NULL,NULL,'PENDING'
                FROM sync_cas_mode m JOIN sync_cas_shadow s ON s.entity='$entity' AND s.rowId=$key AND s.epoch=m.epoch
                WHERE m.id='owner' AND NOT EXISTS(SELECT 1 FROM sync_cas_pending WHERE entity='$entity' AND rowId=$key);
                END""")
        }
        true
    }}
    private suspend fun PooledConnection.pending(ref:DiaryRowRef):Pending?=one(
        "SELECT epoch,baseSeq,baseJson,operationId,requestJson,state FROM sync_cas_pending WHERE entity=? AND rowId=?",ref.entity,ref.id){
        fun str(i:Int)=if(it.getColumnType(i)==SQLITE_DATA_NULL)null else it.getText(i)
        Pending(it.getText(0),if(it.getColumnType(1)==SQLITE_DATA_NULL)null else it.getLong(1),str(2),str(3),str(4),it.getText(5))
    }
    private fun matches(r:AssistantDiaryRequest,ref:DiaryRowRef,base:JsonObject,row:JsonObject):Boolean{
        val fields=when(ref){DiaryRowRef("training",r.trainingId)->setOf("fact");DiaryRowRef("participation",r.participationId)->setOf("behavior");else->if(ref.entity=="client")setOf("pendingPlan")else setOf("plan","planCarriedFromId","planCarriedText")}
        val expectedVersion=r.revisionOf(ref).version.toLong()
        val expectedUpdated=r.revisionOf(ref).updatedAt
        if(base.n("version")!=expectedVersion||base.n("updatedAt")!=expectedUpdated||row.n("version")!=expectedVersion+1||
            (if(canonicalClockProof)(row.n("updatedAt")?:0L)<=0 else (row.n("updatedAt")?:0L)<=expectedUpdated)||row.filterKeys{it !in fields+setOf("version","updatedAt")}!=base.filterKeys{it !in fields+setOf("version","updatedAt")})return false
        return when(ref){
            DiaryRowRef("training",r.trainingId)->row.text("fact")==r.fact
            DiaryRowRef("participation",r.participationId)->row.text("behavior")==r.behavior
            else->if(ref.entity=="client")row.text("pendingPlan")==r.nextPlan else row.text("plan")==r.nextPlan&&row.text("planCarriedFromId")==r.trainingId&&row.text("planCarriedText")==r.nextPlan
        }
    }

    /** All three pending snapshots prepared atomically, or exact durable replay. */
    internal suspend fun prepare(r:AssistantDiaryRequest,epoch:String,seqs:Map<DiaryRowRef,Long>):Bundle?=db.useWriterConnection{connection->connection.immediateTransaction{
        if(seqs.keys!=refs(r).toSet())return@immediateTransaction null
        val rows=mutableListOf<Row>()
        var replay:Boolean?=null
        for(ref in r.writeRefs()){
            val p=pending(ref)?:return@immediateTransaction null
            val base=p.base?.let(::parse)?:return@immediateTransaction null
            val seq=p.seq?:return@immediateTransaction null
            if(p.epoch!=epoch||seq!=seqs[ref]||!SyncOutbox.pending(this,ref.entity,ref.id))return@immediateTransaction null
            val isReplay=p.state=="PREPARED"
            if(replay!=null&&replay!=isReplay)return@immediateTransaction null
            replay=isReplay
            val snapshot=if(isReplay){
                if(p.op!=r.commandId)return@immediateTransaction null
                p.request?.let(::parse)?:return@immediateTransaction null
            }else{
                if(p.state!="PENDING")return@immediateTransaction null
                SyncOutbox.read(this,ref.entity,ref.id)?:return@immediateTransaction null
            }
            if(!matches(r,ref,base,snapshot))return@immediateTransaction null
            rows+=Row(ref,seq,snapshot)
        }
        if(replay!=true){
            if(one("SELECT COUNT(*) FROM sync_outbox"){it.getLong(0)}!=rows.size.toLong())return@immediateTransaction null
            for(row in rows)run("UPDATE sync_cas_pending SET operationId=?,requestJson=?,state='PREPARED' WHERE entity=? AND rowId=?",
                r.commandId,row.snapshot.toString(),row.ref.entity,row.ref.id)
        }
        Bundle(r.commandId,epoch,rows)
    }}

    internal suspend fun conflict(bundle:Bundle):Unit=db.useWriterConnection{connection->connection.immediateTransaction{
        if(bundle.rows.all{row->pending(row.ref)?.let{it.op==bundle.command&&it.epoch==bundle.epoch&&it.state=="PREPARED"}==true})
            for(row in bundle.rows)run("UPDATE sync_cas_pending SET state='CONFLICT' WHERE entity=? AND rowId=?",row.ref.entity,row.ref.id)
    }}

    /** All receipt rows checked before first cleanup. If any newer local edit, preserve ALL linked pending rows. */
    internal suspend fun acknowledge(bundle:Bundle,receipt:List<DiaryWireStamp>):Ack=db.useWriterConnection{connection->connection.immediateTransaction{
        if(receipt.size!=bundle.rows.size||receipt.map{it.ref}.toSet()!=bundle.rows.map{it.ref}.toSet())return@immediateTransaction Ack.REFUSED
        for(row in bundle.rows){
            val p=pending(row.ref)?:return@immediateTransaction Ack.REFUSED
            val a=receipt.single{it.ref==row.ref}
            if(p.op!=bundle.command||p.epoch!=bundle.epoch||p.seq!=row.baseSeq||p.request?.let(::parse)!=row.snapshot||p.state!="PREPARED"||
                a.seq<=row.baseSeq||a.version!=row.snapshot.n("version")||(if(canonicalClockProof)a.updated<=0 else a.updated!=row.snapshot.n("updatedAt")))return@immediateTransaction Ack.REFUSED
            val shadow=one("SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",row.ref.entity,row.ref.id){
                Triple(it.getText(0),it.getLong(1),parse(it.getText(2)))
            }?:return@immediateTransaction Ack.REFUSED
            val canonical=if(canonicalClockProof)JsonObject(row.snapshot+mapOf("updatedAt" to JsonPrimitive(a.updated)))else row.snapshot
            if(shadow.first!=bundle.epoch||(shadow.second==a.seq&&shadow.third!=canonical))return@immediateTransaction Ack.REFUSED
        }
        var exact=true
        for(row in bundle.rows){
            val a=receipt.single{it.ref==row.ref}
            val local=SyncOutbox.read(this,row.ref.entity,row.ref.id)
            val out=one("SELECT updatedAt FROM sync_outbox WHERE entity=? AND rowId=?",row.ref.entity,row.ref.id){it.getLong(0)}
            val observedSeq=one("SELECT seq FROM sync_cas_shadow WHERE entity=? AND rowId=?",row.ref.entity,row.ref.id){it.getLong(0)}?:return@immediateTransaction Ack.REFUSED
            if(local!=row.snapshot||out!=row.snapshot.n("updatedAt")||(canonicalClockProof&&observedSeq>a.seq))exact=false
        }
        for(row in bundle.rows){
            val a=receipt.single{it.ref==row.ref}
            run("INSERT INTO sync_cas_receipt(operationId,entity,rowId,epoch,seq,version,updatedAt) VALUES(?,?,?,?,?,?,?)",
                receiptKey(bundle.command,row.ref),row.ref.entity,row.ref.id,bundle.epoch,a.seq,a.version,a.updated)
            run("UPDATE sync_cas_shadow SET seq=?,canonicalJson=? WHERE entity=? AND rowId=? AND epoch=? AND seq<=?",
                a.seq,(if(canonicalClockProof)JsonObject(row.snapshot+mapOf("updatedAt" to JsonPrimitive(a.updated)))else row.snapshot).toString(),row.ref.entity,row.ref.id,bundle.epoch,a.seq)
            if(exact){
                if(canonicalClockProof&&a.updated!=row.snapshot.n("updatedAt")){
                    val canonical=JsonObject(row.snapshot+mapOf("updatedAt" to JsonPrimitive(a.updated)))
                    val columns=SyncOutbox.columns(this,row.ref.entity)
                    if(canonical.keys!=columns)error("diary canonical receipt columns")
                    SyncOutbox.write(this,row.ref.entity,canonical,columns)
                    if(SyncOutbox.read(this,row.ref.entity,row.ref.id)!=canonical)error("diary canonical receipt apply")
                    SyncOutbox.forget(this,row.ref.entity,row.ref.id)
                }else run("DELETE FROM sync_outbox WHERE entity=? AND rowId=? AND updatedAt=?",row.ref.entity,row.ref.id,a.updated)
                run("DELETE FROM sync_cas_pending WHERE entity=? AND rowId=?",row.ref.entity,row.ref.id)
            }else run("UPDATE sync_cas_pending SET state='ACK_NEWER' WHERE entity=? AND rowId=?",row.ref.entity,row.ref.id)
        }
        if(exact)Ack.CLEARED else Ack.PRESERVED_NEWER
    }}

    internal suspend fun acceptedReceipt(r:AssistantDiaryRequest,epoch:String):List<DiaryWireStamp>?=db.useWriterConnection{connection->connection.immediateTransaction{
        val result=mutableListOf<DiaryWireStamp>()
        for(ref in r.writeRefs()){
            if(pending(ref)!=null||SyncOutbox.pending(this,ref.entity,ref.id))return@immediateTransaction null
            val shadow=one("SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",ref.entity,ref.id){
                Triple(it.getText(0),it.getLong(1),parse(it.getText(2)))
            }?:return@immediateTransaction null
            if(shadow.first!=epoch||SyncOutbox.read(this,ref.entity,ref.id)!=shadow.third)return@immediateTransaction null
            val a=one("SELECT seq,version,updatedAt FROM sync_cas_receipt WHERE operationId=? AND entity=? AND rowId=? AND epoch=?",
                receiptKey(r.commandId,ref),ref.entity,ref.id,epoch){DiaryWireStamp(ref,it.getLong(0),it.getLong(1),it.getLong(2))}?:return@immediateTransaction null
            if(a.seq!=shadow.second)return@immediateTransaction null
            result+=a
        }
        result
    }}

    internal suspend fun retire(r:AssistantDiaryRequest,epoch:String,receipt:List<DiaryWireStamp>,retain:Boolean=false):Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        for(a in receipt){
            if(pending(a.ref)!=null||SyncOutbox.pending(this,a.ref.entity,a.ref.id))return@immediateTransaction false
            val shadow=one("SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",a.ref.entity,a.ref.id){
                Triple(it.getText(0),it.getLong(1),parse(it.getText(2)))
            }?:return@immediateTransaction false
            if(shadow.first!=epoch||shadow.second!=a.seq||SyncOutbox.read(this,a.ref.entity,a.ref.id)!=shadow.third)return@immediateTransaction false
        }
        if(receipt.map{it.ref}.toSet()!=r.writeRefs().toSet())return@immediateTransaction false
        for(ref in refs(r).filter{it !in r.writeRefs()}){
            if(pending(ref)!=null||SyncOutbox.pending(this,ref.entity,ref.id))return@immediateTransaction false
            val shadow=one("SELECT epoch,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",ref.entity,ref.id){it.getText(0) to parse(it.getText(1))}?:return@immediateTransaction false
            if(shadow.first!=epoch||SyncOutbox.read(this,ref.entity,ref.id)!=shadow.second)return@immediateTransaction false
        }
        if(!retain)for(ref in refs(r))run("DELETE FROM sync_cas_shadow WHERE entity=? AND rowId=? AND epoch=?",ref.entity,ref.id,epoch)
        true
    }}

    private suspend fun PooledConnection.run(sql:String,vararg args:Any?){
        usePrepared(sql){s->args.forEachIndexed{i,v->s.param(i+1,v)};while(s.step())Unit}
    }
    private suspend fun <T>PooledConnection.one(sql:String,vararg args:Any?,read:(androidx.sqlite.SQLiteStatement)->T):T?=
        usePrepared(sql){s->args.forEachIndexed{i,v->s.param(i+1,v)};if(s.step())read(s)else null}
    private fun androidx.sqlite.SQLiteStatement.param(i:Int,v:Any?){when(v){null->bindNull(i);is Long->bindLong(i,v);is Int->bindLong(i,v.toLong());else->bindText(i,v.toString())}}
}
