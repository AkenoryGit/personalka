package com.akenory.personalka.data.sync

import androidx.room3.PooledConnection
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.account.serverCall
import com.akenory.personalka.data.assistant.AssistantMobileCredential
import com.akenory.personalka.data.assistant.assistantOrigin
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.assistant.DiaryRowRef
import com.akenory.personalka.domain.sync.SyncRules
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.*
import kotlinx.coroutines.CancellationException

/** Owner opt-in proof, never created by ordinary production platform factories. Passive canonical bases exist
 * before local edits; same Room outbox/trigger ledger protects first base and immutable operation. No automatic rebase. */
class OwnerProtectedOrdinaryLedgerProof(
    private val db:PersonalkaDatabase,private val api:SyncApi,private val secure:HttpClient,private val url:suspend ()->String,
    private val credential:suspend (String,String)->AssistantMobileCredential?,private val clock:()->Long,
){
    private val entities=setOf("training","participation","client","result","competition_start")
    // These are structural dependencies, not ordinary CAS targets.
    private val guardOnlyEntities=setOf("competition","competition_entry")
    private data class Shadow(val epoch:String,val seq:Long,val row:JsonObject)
    private data class Pending(val ref:DiaryRowRef,val epoch:String,val seq:Long?,val base:JsonObject?,val op:String?,val request:JsonObject?,val state:String)
    private data class Intent(val pending:Pending,val op:String,val snapshot:JsonObject)
    private sealed interface Prepared{
        data object Empty:Prepared
        data object Skipped:Prepared
        data class Ready(val intent:Intent):Prepared
    }
    class Conflict internal constructor(val ref:DiaryRowRef,val base:JsonObject?,val local:JsonObject?,val server:JsonObject?,val seq:Long?,val state:String){
        override fun toString()="ProtectedConflict(redacted)"
    }
    private fun JsonObject.n(k:String)=(this[k]as? JsonPrimitive)?.takeUnless{it.isString}?.longOrNull
    private fun JsonObject.text(k:String)=(this[k]as? JsonPrimitive)?.takeIf{it.isString}?.contentOrNull
    private fun parse(s:String)=Json.parseToJsonElement(s).jsonObject
    private fun eligible(ref:DiaryRowRef,row:JsonObject)=ref.entity in entities&&row.text("id")==ref.id&&row.text("scope")!="CLUB"&&row["deletedAt"] in listOf(null,JsonNull)&&
        (ref.entity!="result"||(row.text("kind")=="COMPETITION"&&row.n("timeCs")?.let{it in 1L..599999L}==true))&&
        (ref.entity!="competition_start"||(listOf("competitionId","entryId","clientId","style").all{!row.text(it).isNullOrBlank()}&&
            row.n("distanceM")?.let{it>0}==true&&((row["resultId"]==JsonNull&&row["resultCs"]==JsonNull)||
                (!row.text("resultId").isNullOrBlank()&&row.n("resultCs")?.let{it in 1L..599999L}==true))))
    private fun onlyResultTime(base:JsonObject,snapshot:JsonObject)=
        base.keys==snapshot.keys&&snapshot.n("timeCs")?.let{it in 1L..599999L}==true&&base.n("timeCs")!=snapshot.n("timeCs")&&
            base.n("version")?.let{snapshot.n("version")==it+1}==true&&snapshot.n("updatedAt")?.let{it>0}==true&&
            base.filterKeys{it !in setOf("timeCs","version","updatedAt")}==snapshot.filterKeys{it !in setOf("timeCs","version","updatedAt")}
    /** Linked result corrections are a future atomic two-row command, never standalone time CAS. */
    private suspend fun PooledConnection.isLinkedResult(id:String):Boolean=
        one("SELECT 1 FROM competition_start WHERE resultId=? LIMIT 1",id){true}==true||
            one("SELECT 1 FROM sync_cas_shadow WHERE entity='competition_start' AND json_extract(canonicalJson,?)=? LIMIT 1","$.resultId",id){true}==true
    private suspend fun PooledConnection.isGuardedCompetitionDependency(ref:DiaryRowRef):Boolean{
        val key=when(ref.entity){"competition"->"competitionId";"competition_entry"->"entryId";else->return false}
        // Fixed JSON key, exact bound id, only local protected start shadow rows.
        return one("SELECT 1 FROM sync_cas_shadow WHERE entity='competition_start' AND json_extract(canonicalJson,?)=? LIMIT 1","$."+key,ref.id){true}==true
    }
    private suspend fun PooledConnection.mode()=one("SELECT epoch FROM sync_cas_mode WHERE id='owner'"){it.getText(0)}?.takeIf{it.startsWith("multi_")}
    suspend fun activeEpoch():String?=db.useWriterConnection{connection->connection.immediateTransaction{mode()}}
    suspend fun authorized(token:String):Boolean{
        val origin=assistantOrigin(url())?:return false
        return credential(token,origin)!=null
    }
    private suspend fun PooledConnection.shadow(ref:DiaryRowRef)=one("SELECT epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity=? AND rowId=?",ref.entity,ref.id){Shadow(it.getText(0),it.getLong(1),parse(it.getText(2)))}
    private suspend fun PooledConnection.pending(ref:DiaryRowRef)=one("SELECT epoch,baseSeq,baseJson,operationId,requestJson,state FROM sync_cas_pending WHERE entity=? AND rowId=?",ref.entity,ref.id){
        fun str(i:Int)=if(it.getColumnType(i)==androidx.sqlite.SQLITE_DATA_NULL)null else it.getText(i)
        Pending(ref,it.getText(0),if(it.getColumnType(1)==androidx.sqlite.SQLITE_DATA_NULL)null else it.getLong(1),str(2)?.let(::parse),str(3),str(4)?.let(::parse),it.getText(5))
    }
    /** Explicit clean full baseline from actual ordinary pull. Existing pending/unknown bases are never adopted or wiped. */
    suspend fun activate(epoch:String,bases:List<DiaryCanonicalBase>):Boolean=activateDetailed(epoch,bases)==null

    /** Redacted failure category only; the transaction admits exactly the same rows as before. */
    internal suspend fun activateDetailed(epoch:String,bases:List<DiaryCanonicalBase>):AssistantBaselineFailure?=db.useWriterConnection{connection->connection.immediateTransaction{
        val existing=one("SELECT epoch FROM sync_cas_mode WHERE id='owner'"){it.getText(0)}
        if(!epoch.startsWith("multi_")||bases.map{it.ref}.toSet().size!=bases.size||(existing!=null&&existing!=epoch))
            return@immediateTransaction AssistantBaselineFailure.LOCAL_MODE
        if(one("SELECT count(*) FROM sync_outbox"){it.getLong(0)}!=0L||one("SELECT count(*) FROM sync_cas_pending"){it.getLong(0)}!=0L)
            return@immediateTransaction AssistantBaselineFailure.PENDING
        for(b in bases){
            if(b.seq<=0||!eligible(b.ref,b.row))return@immediateTransaction AssistantBaselineFailure.WIRE_SHAPE
            val local=SyncOutbox.read(this,b.ref.entity,b.ref.id)?:return@immediateTransaction AssistantBaselineFailure.LOCAL_MISSING
            if(local.keys!=b.row.keys)return@immediateTransaction AssistantBaselineFailure.LOCAL_SHAPE
            if(local!=b.row)return@immediateTransaction AssistantBaselineFailure.LOCAL_VALUES
        }
        for(b in bases){val old=shadow(b.ref);if(old!=null&&(old.epoch!=epoch||old.seq>b.seq||(old.seq==b.seq&&old.row!=b.row)))return@immediateTransaction AssistantBaselineFailure.LOCAL_SHADOW}
        if(existing==null)run("INSERT INTO sync_cas_mode(id,epoch) VALUES('owner',?)",epoch)
        for(b in bases)updateShadow(b.ref,epoch,b.seq,b.row)
        for(entity in entities)for((event,key) in listOf("INSERT" to "NEW.id","UPDATE" to "NEW.id","DELETE" to "OLD.id")){
            run("""CREATE TRIGGER IF NOT EXISTS proof_cas_${entity}_${event.lowercase()} AFTER $event ON $entity BEGIN
                INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state)
                SELECT '$entity',$key,m.epoch,s.seq,s.canonicalJson,NULL,NULL,'PENDING'
                FROM sync_cas_mode m JOIN sync_cas_shadow s ON s.entity='$entity' AND s.rowId=$key AND s.epoch=m.epoch
                WHERE m.id='owner' AND NOT EXISTS(SELECT 1 FROM sync_cas_pending WHERE entity='$entity' AND rowId=$key);
                END""")
        }
        null
    }}
    /** Separate result-registry gate. Only exact clean local readbacks can prime missing result shadows.
     * Does not rewrite result data, replace existing bases or alter the original cohort baseline digest. */
    internal suspend fun primeProtectedResults(epoch:String,bases:List<DiaryCanonicalBase>):Boolean=
        db.useWriterConnection{connection->connection.immediateTransaction{
            if(mode()!=epoch||bases.size>20000||bases.map{it.ref}.toSet().size!=bases.size||
                one("SELECT count(*) FROM sync_outbox"){it.getLong(0)}!=0L||
                one("SELECT count(*) FROM sync_cas_pending"){it.getLong(0)}!=0L||
                bases.any{it.ref.entity!="result"||it.seq<=0||!eligible(it.ref,it.row)||SyncOutbox.read(this,it.ref.entity,it.ref.id)!=it.row})
                return@immediateTransaction false
            val known=usePrepared("SELECT rowId FROM sync_cas_shadow WHERE entity='result'"){s->buildSet{while(s.step())add(s.getText(0))}}
            if(!bases.map{it.ref.id}.toSet().containsAll(known))return@immediateTransaction false
            for(b in bases){
                val old=shadow(b.ref)
                if(old!=null&&(old.epoch!=epoch||old.seq!=b.seq||old.row!=b.row))return@immediateTransaction false
            }
            installResultProtection(this)
            for(b in bases)if(shadow(b.ref)==null)updateShadow(b.ref,epoch,b.seq,b.row)
            true
        }}

    /** Re-check cached readiness using only exact durable shadows/local rows, no network or new writes. */
    internal suspend fun matchesProtectedResultStamp(epoch:String,cursor:Long,count:Int,stamp:String):Boolean=
        db.useWriterConnection{connection->connection.immediateTransaction{
            if(mode()!=epoch||one("SELECT count(*) FROM sync_outbox"){it.getLong(0)}!=0L||
                one("SELECT count(*) FROM sync_cas_pending"){it.getLong(0)}!=0L)return@immediateTransaction false
            val rows=usePrepared("SELECT rowId,epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity='result' ORDER BY rowId LIMIT 20001"){s->
                buildList{while(s.step())add(DiaryRowRef("result",s.getText(0)) to Shadow(s.getText(1),s.getLong(2),parse(s.getText(3))))}
            }
            if(rows.size!=count)return@immediateTransaction false
            for((ref,shadow) in rows){
                if(shadow.epoch!=epoch||shadow.seq<=0||!eligible(ref,shadow.row)||SyncOutbox.read(this,ref.entity,ref.id)!=shadow.row)
                    return@immediateTransaction false
            }
            val actual=cursor.toString()+"|"+rows.joinToString("|"){"${it.first.id}:${it.second.seq}"}
            actual==stamp
        }}

    /** Separate linked capability registry. All linked starts must agree with their exact live protected result. */
    private fun linkedRegistryValid(bases:List<DiaryCanonicalBase>):Boolean{
        val results=bases.filter{it.ref.entity=="result"}.associateBy{it.ref.id}
        val starts=bases.filter{it.ref.entity=="competition_start"}
        val linked=mutableSetOf<String>()
        for(s in starts){
            val resultId=s.row.text("resultId")?:return false
            val result=results[resultId]?.row?:return false
            if(!linked.add(resultId)||s.row.n("resultCs")!=result.n("timeCs")||
                listOf("coachId","clientId","style").any{s.row.text(it)!=result.text(it)}||
                s.row.n("distanceM")!=result.n("distanceM"))return false
        }
        return true
    }

    private suspend fun PooledConnection.linkedRegistryComplete(bases:List<DiaryCanonicalBase>):Boolean{
        val links=bases.filter{it.ref.entity=="competition_start"}.mapNotNull{it.row.text("resultId")}.toSet()
        val localLinks=usePrepared("SELECT DISTINCT resultId FROM competition_start WHERE resultId IS NOT NULL LIMIT 20001"){s->
            buildSet{while(s.step())add(s.getText(0))}}
        val shadowLinks=usePrepared("SELECT canonicalJson FROM sync_cas_shadow WHERE entity='competition_start' LIMIT 20001"){s->
            buildSet{while(s.step()){val link=parse(s.getText(0)).text("resultId");if(link!=null)add(link)}}}
        if(localLinks.size>20000||shadowLinks.size>20000)return false
        return bases.filter{it.ref.entity=="result"}.all{it.ref.id in links||(it.ref.id !in localLinks&&it.ref.id !in shadowLinks)}
    }

    internal suspend fun primeProtectedLinkedResults(epoch:String,bases:List<DiaryCanonicalBase>):Boolean=
        db.useWriterConnection{connection->connection.immediateTransaction{
            if(mode()!=epoch||bases.size>20000||bases.map{it.ref}.toSet().size!=bases.size||
                one("SELECT count(*) FROM sync_outbox"){it.getLong(0)}!=0L||
                one("SELECT count(*) FROM sync_cas_pending"){it.getLong(0)}!=0L||
                bases.any{it.ref.entity !in setOf("result","competition_start")||it.seq<=0||!eligible(it.ref,it.row)||
                    SyncOutbox.read(this,it.ref.entity,it.ref.id)!=it.row}||!linkedRegistryValid(bases)||!linkedRegistryComplete(bases))return@immediateTransaction false
            val known=usePrepared("SELECT entity,rowId FROM sync_cas_shadow WHERE entity IN ('result','competition_start')"){s->
                buildSet{while(s.step())add(DiaryRowRef(s.getText(0),s.getText(1)))}}
            if(!bases.map{it.ref}.toSet().containsAll(known))return@immediateTransaction false
            for(b in bases){
                val old=shadow(b.ref)
                if(old!=null&&(old.epoch!=epoch||old.seq!=b.seq||old.row!=b.row))return@immediateTransaction false
            }
            installResultProtection(this);installCompetitionStartProtection(this)
            for(b in bases)if(shadow(b.ref)==null)updateShadow(b.ref,epoch,b.seq,b.row)
            true
        }}

    internal suspend fun matchesProtectedLinkedResultStamp(epoch:String,cursor:Long,count:Int,stamp:String):Boolean=
        db.useWriterConnection{connection->connection.immediateTransaction{
            if(mode()!=epoch||one("SELECT count(*) FROM sync_outbox"){it.getLong(0)}!=0L||
                one("SELECT count(*) FROM sync_cas_pending"){it.getLong(0)}!=0L)return@immediateTransaction false
            val rows=usePrepared("SELECT entity,rowId,epoch,seq,canonicalJson FROM sync_cas_shadow WHERE entity IN ('result','competition_start') ORDER BY entity,rowId LIMIT 20001"){s->
                buildList{while(s.step())add(DiaryRowRef(s.getText(0),s.getText(1)) to Shadow(s.getText(2),s.getLong(3),parse(s.getText(4))))}}
            if(rows.size!=count)return@immediateTransaction false
            for((ref,shadow) in rows){
                if(shadow.epoch!=epoch||shadow.seq<=0||!eligible(ref,shadow.row)||SyncOutbox.read(this,ref.entity,ref.id)!=shadow.row)
                    return@immediateTransaction false
            }
            val bases=rows.map{DiaryCanonicalBase(it.first,it.second.seq,it.second.row)}
            if(!linkedRegistryValid(bases)||!linkedRegistryComplete(bases))return@immediateTransaction false
            val actual=cursor.toString()+"|"+rows.joinToString("|"){"${it.first.entity}:${it.first.id}:${it.second.seq}"}
            actual==stamp
        }}

    private suspend fun PooledConnection.updateShadow(ref:DiaryRowRef,epoch:String,seq:Long,row:JsonObject){
        run("""INSERT INTO sync_cas_shadow(entity,rowId,epoch,seq,canonicalJson) VALUES(?,?,?,?,?)
            ON CONFLICT(entity,rowId) DO UPDATE SET epoch=excluded.epoch,seq=excluded.seq,canonicalJson=excluded.canonicalJson""",
            ref.entity,ref.id,epoch,seq,row.toString())
    }
    private suspend fun PooledConnection.mark(ref:DiaryRowRef,state:String){run("UPDATE sync_cas_pending SET state=? WHERE entity=? AND rowId=?",state,ref.entity,ref.id)}
    private suspend fun prepare():Prepared=db.useWriterConnection{connection->connection.immediateTransaction{
        val ref=one("""SELECT entity,rowId FROM sync_cas_pending WHERE state='PENDING' OR (state='PREPARED' AND substr(operationId,1,4)='ord_')
            ORDER BY entity,rowId LIMIT 1"""){DiaryRowRef(it.getText(0),it.getText(1))}?:return@immediateTransaction Prepared.Empty
        val p=pending(ref)?:return@immediateTransaction Prepared.Empty
        val row=SyncOutbox.read(this,ref.entity,ref.id)
        if(ref.entity=="competition_start"||ref.entity in guardOnlyEntities||(ref.entity=="result"&&isLinkedResult(ref.id))){
            mark(ref,"CONFLICT");return@immediateTransaction Prepared.Skipped
        }
        if(p.seq==null||p.base==null||p.epoch!=mode()||!SyncOutbox.pending(this,ref.entity,ref.id)){
            mark(ref,"CONFLICT");return@immediateTransaction Prepared.Skipped
        }
        if(p.state=="PREPARED"){
            val op=p.op?:error("ordinary receipt identity unavailable")
            val snapshot=p.request?:error("ordinary immutable request unavailable")
            if(ref.entity=="result"&&!onlyResultTime(requireNotNull(p.base),snapshot)){
                mark(ref,"CONFLICT");return@immediateTransaction Prepared.Skipped
            }
            return@immediateTransaction Prepared.Ready(Intent(p,op,snapshot))
        }
        val snapshot=if(row==null){
            val out=one("SELECT updatedAt FROM sync_outbox WHERE entity=? AND rowId=?",ref.entity,ref.id){it.getLong(0)}
                ?:error("ordinary delete outbox unavailable")
            val at=maxOf(clock(),out)
            buildJsonObject{put("id",ref.id);put("version",0);put("updatedAt",at);put("deletedAt",at);put("__hardDelete",true);put("__outboxAt",out)}
        }else{
            if(row.text("id")!=ref.id){mark(ref,"CONFLICT");return@immediateTransaction Prepared.Skipped}
            row
        }
        if(ref.entity=="result"&&!onlyResultTime(requireNotNull(p.base),snapshot)){
            mark(ref,"CONFLICT");return@immediateTransaction Prepared.Skipped
        }
        val op="ord_"+Ids.newId(clock())
        run("UPDATE sync_cas_pending SET operationId=?,requestJson=?,state='PREPARED' WHERE entity=? AND rowId=?",op,snapshot.toString(),ref.entity,ref.id)
        Prepared.Ready(Intent(p,op,snapshot))
    }}
    private fun change(i:Intent)=buildJsonObject{
        put("entity",i.pending.ref.entity);put("id",i.pending.ref.id);put("version",requireNotNull(i.snapshot.n("version")))
        put("updated_at",requireNotNull(i.snapshot.n("updatedAt")));put("deleted_at",i.snapshot["deletedAt"]?:JsonNull);put("data",if(i.snapshot["__hardDelete"]==JsonPrimitive(true))JsonObject(emptyMap())else i.snapshot)
    }
    /** Existing persisted legacy/downgrade structural pending is not silently uploaded as a partial cascade.
     * Exact linked command intent may remain pending; benign parent metadata is unaffected.
     * Unknown old-returning-device recovery still requires explicit server admission/reconciliation. */
    internal suspend fun linkedOrdinaryPendingSafe():Boolean=db.useWriterConnection{connection->connection.immediateTransaction{
        if(mode()==null)return@immediateTransaction true
        val starts=usePrepared("SELECT rowId,canonicalJson FROM sync_cas_shadow WHERE entity='competition_start' LIMIT 20001"){s->
            buildList{while(s.step())add(DiaryRowRef("competition_start",s.getText(0)) to parse(s.getText(1)))}}
        if(starts.size>20000)return@immediateTransaction false
        if(starts.isEmpty())return@immediateTransaction true
        // A protected keep-client changed together with a deleted client can be an old merge. Refuse all pending
        // rather than applying the unrelated-looking half. Current guarded repo never generates this merge.
        val clientOutbox=usePrepared("SELECT rowId FROM sync_outbox WHERE entity='client'"){s->buildList{while(s.step())add(s.getText(0))}}
        val anyDeletedClient=clientOutbox.any{id->
            val row=SyncOutbox.read(this,"client",id)
            row==null||row["deletedAt"]!=JsonNull
        }
        for((ref,canonicalStart) in starts){
            val p=pending(ref)
            val linkedStart=if(p?.state=="LINKED_PREPARED")p.request?:return@immediateTransaction false else canonicalStart
            val resultId=linkedStart.text("resultId")?:return@immediateTransaction false
            val resultRef=DiaryRowRef("result",resultId)
            val resultPending=pending(resultRef)
            val startQueued=SyncOutbox.pending(this,ref.entity,ref.id)
            val resultQueued=SyncOutbox.pending(this,resultRef.entity,resultRef.id)
            if(startQueued||resultQueued||p!=null||resultPending!=null){
                // Only exact immutable in-flight pair is eligible to remain while ordinary sync runs.
                if(!startQueued||!resultQueued||p?.state!="LINKED_PREPARED"||resultPending?.state!="LINKED_PREPARED"||
                    p.op==null||p.op!=resultPending.op||p.request!=SyncOutbox.read(this,ref.entity,ref.id)||
                    resultPending.request!=SyncOutbox.read(this,resultRef.entity,resultRef.id))return@immediateTransaction false
            }
            val resultRow=if(resultPending?.state=="LINKED_PREPARED")resultPending.request else shadow(resultRef)?.row
            val competitionId=linkedStart.text("competitionId")?:return@immediateTransaction false
            val entryId=linkedStart.text("entryId")?:return@immediateTransaction false
            val clientId=linkedStart.text("clientId")?:return@immediateTransaction false
            val cmpRef=DiaryRowRef("competition",competitionId)
            if(SyncOutbox.pending(this,cmpRef.entity,cmpRef.id)||pending(cmpRef)!=null){
                val local=SyncOutbox.read(this,cmpRef.entity,cmpRef.id)?:return@immediateTransaction false
                val result=resultRow?:return@immediateTransaction false
                if(pending(cmpRef)!=null||local["deletedAt"]!=JsonNull||local.text("name")!=result.text("eventName")||
                    local.text("date")!=result.text("date")||local.n("poolM")!=result.n("poolM"))return@immediateTransaction false
            }
            val entryRef=DiaryRowRef("competition_entry",entryId)
            if(SyncOutbox.pending(this,entryRef.entity,entryRef.id)||pending(entryRef)!=null){
                val local=SyncOutbox.read(this,entryRef.entity,entryRef.id)?:return@immediateTransaction false
                if(pending(entryRef)!=null||local["deletedAt"]!=JsonNull||local.text("competitionId")!=competitionId||local.text("clientId")!=clientId)
                    return@immediateTransaction false
            }
            if(clientId in clientOutbox){
                val local=SyncOutbox.read(this,"client",clientId)?:return@immediateTransaction false
                if(local["deletedAt"]!=JsonNull||anyDeletedClient)return@immediateTransaction false
            }
        }
        true
    }}

    /** New linked-safe active multi owner ordinary upload: exact same bound HTTPS installation credential. */
    internal suspend fun pushOrdinary(token:String,device:String,changes:List<JsonObject>):JsonObject{
        val origin=assistantOrigin(url())?:error("protected ordinary origin unavailable")
        val key=credential(token,origin)?:error("protected ordinary installation unavailable")
        return api.pushLinked(token,SyncRules.SCHEMA_VERSION,device,changes,origin,key,secure)
    }

    private suspend fun cas(token:String,device:String,i:Intent):JsonObject{
        val origin=assistantOrigin(url())?:error("protected ordinary origin unavailable")
        val key=credential(token,origin)?:error("protected ordinary installation unavailable")
        val body=buildJsonObject{
            put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("capability",if(i.pending.ref.entity=="result")"protected_ordinary_cas_result_v1" else "protected_ordinary_cas_v1")
            put("epoch",i.pending.epoch);put("operation_id",i.op);put("entity",i.pending.ref.entity);put("id",i.pending.ref.id)
            put("base_seq",requireNotNull(i.pending.seq));put("version",requireNotNull(i.snapshot.n("version")));put("updated_at",requireNotNull(i.snapshot.n("updatedAt")));put("data",i.snapshot)
        }
        return serverCall{secure.post(origin+"/api/v1/sync/protected-cas-proof/write"){
            bearerAuth(token);header("X-Personalka-Linked-Ordinary-Capability","protected_linked_ordinary_v1")
            header("X-Personalka-Installation",key.installation);header("X-Personalka-Installation-Secret",key.secret)
            setBody(TextContent(body.toString(),ContentType.Application.Json))
        }}
    }

    private data class LocalReceiptAck(val ref:DiaryRowRef,val epoch:String,val op:String,val seq:Long,val version:Long,val updated:Long)
    private suspend fun PooledConnection.ensureReceiptAcks(){
        run("""CREATE TABLE IF NOT EXISTS sync_cas_receipt_ack(entity TEXT NOT NULL,rowId TEXT NOT NULL,epoch TEXT NOT NULL,operationId TEXT NOT NULL PRIMARY KEY,seq INTEGER NOT NULL,version INTEGER NOT NULL,updatedAt INTEGER NOT NULL)""")
    }
    suspend fun pendingReceiptAcknowledgements():Int=db.useWriterConnection{connection->connection.immediateTransaction{
        ensureReceiptAcks();one("SELECT count(*) FROM sync_cas_receipt_ack"){it.getInt(0)}?:0
    }}
    private suspend fun nextReceiptAck():LocalReceiptAck?=db.useWriterConnection{connection->connection.immediateTransaction{
        ensureReceiptAcks()
        val epoch=mode()?:return@immediateTransaction null
        one("SELECT entity,rowId,epoch,operationId,seq,version,updatedAt FROM sync_cas_receipt_ack WHERE epoch=? ORDER BY seq LIMIT 1",epoch){
            LocalReceiptAck(DiaryRowRef(it.getText(0),it.getText(1)),it.getText(2),it.getText(3),it.getLong(4),it.getLong(5),it.getLong(6))
        }
    }}
    /** A crash/network loss after local canonical transaction cannot erase the pending ACK.
     * Older guard binaries may not understand ACK yet: keep metadata locally and continue ordinary sync. */
    private suspend fun sendReceiptAcks(token:String,device:String){
        repeat(30){
            val a=nextReceiptAck()?:return
            val origin=assistantOrigin(url())?:return
            val key=credential(token,origin)?:return
            val body=buildJsonObject{
                put("schema_version",SyncRules.SCHEMA_VERSION);put("device_id",device);put("capability",if(a.ref.entity=="result")"protected_ordinary_cas_result_v1" else "protected_ordinary_cas_v1");put("epoch",a.epoch)
                put("operation_id",a.op);put("entity",a.ref.entity);put("id",a.ref.id);put("seq",a.seq);put("version",a.version);put("updated_at",a.updated)
            }
            val result=try{serverCall{secure.post(origin+"/api/v1/sync/protected-cas-proof/ack"){
                bearerAuth(token);header("X-Personalka-Linked-Ordinary-Capability","protected_linked_ordinary_v1")
            header("X-Personalka-Installation",key.installation);header("X-Personalka-Installation-Secret",key.secret)
                setBody(TextContent(body.toString(),ContentType.Application.Json))
            }}}catch(e:CancellationException){throw e}catch(_:Exception){return}
            if(result.keys!=setOf("status","operation_id","seq")||result.text("status")!="acknowledged"||result.text("operation_id")!=a.op||result.n("seq")!=a.seq)return
            db.useWriterConnection{connection->connection.immediateTransaction{
                run("DELETE FROM sync_cas_receipt_ack WHERE operationId=? AND entity=? AND rowId=? AND epoch=? AND seq=? AND version=? AND updatedAt=?",a.op,a.ref.entity,a.ref.id,a.epoch,a.seq,a.version,a.updated)
            }}
        }
    }
    /** Existing ordinary push first, so unprotected owner rows retain original LWW. Protected result never clears pending.
     * Exact immutable snapshot then attempts CAS. Other pending rows continue even when one is in conflict. */
    internal suspend fun flush(token:String,device:String){
        if(activeEpoch()==null)return
        if(!authorized(token))error("protected ordinary binding unavailable")
        sendReceiptAcks(token,device)
        repeat(100){
            when(val work=prepare()){
                Prepared.Empty->return
                Prepared.Skipped->Unit
                is Prepared.Ready->{
                    val i=work.intent
                    if(i.pending.ref.entity=="result"){
                        // Protected result corrections never go through generic push.
                        val response=cas(token,device,i)
                        when(response.text("status")){
                            "accepted"->{
                                if(response.text("operation_id")!=i.op)error("result CAS receipt mismatch")
                                val seq=response.n("seq")?:error("result CAS sequence")
                                val version=response.n("version")?:error("result CAS version")
                                val updated=response.n("updated_at")?:error("result CAS time")
                                if(seq<=requireNotNull(i.pending.seq)||version!=(i.pending.base?.n("version")?:error("result base version"))+1||
                                    updated<=(i.pending.base?.n("updatedAt")?:error("result base time")))error("result CAS receipt invalid")
                                ack(i,seq,JsonObject(i.snapshot+mapOf("version" to JsonPrimitive(version),"updatedAt" to JsonPrimitive(updated))),true)
                                sendReceiptAcks(token,device)
                            }
                            "protected_conflict"->conflict(i,response)
                            else->error("result CAS status")
                        }
                        return@repeat
                    }
                    val result=(pushOrdinary(token,device,listOf(change(i)))["results"]as? JsonArray)?.singleOrNull()as? JsonObject
                        ?:error("ordinary protected response unavailable")
                    if(result.text("entity")!=i.pending.ref.entity||result.text("id")!=i.pending.ref.id||result.n("version")!=i.snapshot.n("version"))error("ordinary protected response mismatch")
                    when(result.text("status")){
                        "protected_conflict"->{
                            if(!eligible(i.pending.ref,i.snapshot)){conflict(i,buildJsonObject{put("status","protected_conflict")});return@repeat}
                            val response=cas(token,device,i)
                            when(response.text("status")){
                                "accepted"->{
                                    if(response.text("operation_id")!=i.op)error("ordinary CAS receipt mismatch")
                                    val seq=response.n("seq")?:error("ordinary CAS sequence")
                                    val version=response.n("version")?:error("ordinary CAS version")
                                    val updated=response.n("updated_at")?:error("ordinary CAS time")
                                    if(seq<=requireNotNull(i.pending.seq)||version!=(i.pending.base?.n("version")?:error("ordinary base version"))+1||updated<=(i.pending.base?.n("updatedAt")?:error("ordinary base time")))error("ordinary CAS receipt invalid")
                                    ack(i,seq,JsonObject(i.snapshot+mapOf("version" to JsonPrimitive(version),"updatedAt" to JsonPrimitive(updated))),true)
                                    sendReceiptAcks(token,device)
                                }
                                "protected_conflict"->conflict(i,response)
                                else->error("ordinary CAS status")
                            }
                        }
                        "accepted"->ack(i,result.n("seq")?:error("ordinary sequence"),i.snapshot.takeIf{eligible(i.pending.ref,it)},false)
                        "stale","club_only"->ack(i,null,null,false)
                        else->error("ordinary protected status")
                    }
                }
            }
        }
        // Bounded cycle; further eligible rows remain queued for the next ordinary sync.
    }
    private suspend fun ack(i:Intent,seq:Long?,canonical:JsonObject?,cas:Boolean)=db.useWriterConnection{connection->connection.immediateTransaction{
        val ref=i.pending.ref;val p=pending(ref)?:error("ordinary pending unavailable")
        if(p.state!="PREPARED"||p.op!=i.op||p.request!=i.snapshot||p.seq!=i.pending.seq)error("ordinary pending changed")
        val old=shadow(ref)?:error("ordinary shadow unavailable")
        if(seq!=null&&canonical!=null&&seq>=old.seq){
            if(seq==old.seq&&old.row!=canonical)error("ordinary canonical mismatch")
            updateShadow(ref,p.epoch,seq,canonical)
        }
        val local=SyncOutbox.read(this,ref.entity,ref.id)
        val out=one("SELECT updatedAt FROM sync_outbox WHERE entity=? AND rowId=?",ref.entity,ref.id){it.getLong(0)}
        val exact=if(i.snapshot["__hardDelete"]==JsonPrimitive(true))local==null&&out==i.snapshot.n("__outboxAt") else local==i.snapshot&&out==i.snapshot.n("updatedAt")
        if(!exact||(seq!=null&&old.seq>seq)){
            mark(ref,"ACK_NEWER");return@immediateTransaction
        }
        if(cas&&canonical!=null){
            val columns=SyncOutbox.columns(this,ref.entity)
            if(canonical.keys!=columns)error("ordinary canonical columns")
            SyncOutbox.write(this,ref.entity,canonical,columns)
            if(SyncOutbox.read(this,ref.entity,ref.id)!=canonical)error("ordinary canonical write")
            // Commit receipt acknowledgement metadata atomically with the exact canonical local readback.
            ensureReceiptAcks()
            run("INSERT INTO sync_cas_receipt_ack(entity,rowId,epoch,operationId,seq,version,updatedAt) VALUES(?,?,?,?,?,?,?)",ref.entity,ref.id,p.epoch,i.op,requireNotNull(seq),requireNotNull(canonical.n("version")),requireNotNull(canonical.n("updatedAt")))
        }
        SyncOutbox.forget(this,ref.entity,ref.id)
        run("DELETE FROM sync_cas_pending WHERE entity=? AND rowId=?",ref.entity,ref.id)
        if(!eligible(ref,i.snapshot))run("DELETE FROM sync_cas_shadow WHERE entity=? AND rowId=?",ref.entity,ref.id)
    }}
    private suspend fun conflict(i:Intent,response:JsonObject)=db.useWriterConnection{connection->connection.immediateTransaction{
        val ref=i.pending.ref;val p=pending(ref)?:error("ordinary conflict pending unavailable")
        if(p.op!=i.op||p.request!=i.snapshot)error("ordinary conflict identity")
        val seq=response.n("seq");val data=response["data"]as? JsonObject;val old=shadow(ref)
        if(seq!=null&&data!=null&&eligible(ref,data)&&old!=null&&seq>=old.seq){
            if(seq==old.seq&&data!=old.row)error("ordinary conflict canonical mismatch")
            updateShadow(ref,p.epoch,seq,data)
        }
        mark(ref,"CONFLICT")
    }}
    /** Unknown base is never invented. Retain the row and allow ordinary unrelated push/pull to continue. */
    internal suspend fun unknownConflict(connection:PooledConnection,entity:String,rowId:String):Boolean=with(connection){
        val epoch=mode()?:return@with false
        if(entity !in entities+guardOnlyEntities||!SyncOutbox.pending(this,entity,rowId))return@with false
        run("INSERT INTO sync_cas_pending(entity,rowId,epoch,baseSeq,baseJson,operationId,requestJson,state) VALUES(?,?,?,NULL,NULL,NULL,NULL,'CONFLICT') ON CONFLICT(entity,rowId) DO NOTHING",entity,rowId,epoch)
        true
    }
    internal suspend fun observe(connection:PooledConnection,change:JsonObject):Boolean=with(connection){
        val epoch=mode()?:return@with false
        val entity=change.text("entity")?.takeIf{it in entities+guardOnlyEntities}?:return@with false
        val ref=DiaryRowRef(entity,change.text("id")?:return@with false)
        if(entity in guardOnlyEntities){
            if(pending(ref)!=null)return@with true
            if(SyncOutbox.pending(this,entity,ref.id)&&isGuardedCompetitionDependency(ref)){
                unknownConflict(this,entity,ref.id);return@with true
            }
            return@with false
        }
        val raw=change["data"]as? JsonObject?:return@with false
        val seq=change.n("seq")?:return@with false
        val old=shadow(ref);val protected=change.text("protected_epoch")
        val p=pending(ref);val queued=SyncOutbox.pending(this,ref.entity,ref.id)
        if(protected==null){
            if(entity=="result"||entity=="competition_start"){
                // A reserved start may still appear as its original unprotected canonical base before commit.
                if(entity=="competition_start"&&p?.state=="LINKED_PREPARED"&&old!=null&&
                    seq<=old.seq&&(seq<old.seq||old.row==raw))return@with true
                if(old!=null||p!=null)error("protected result/start became unprotected")
                return@with false
            }
            if(old==null)return@with (p!=null)
            // Unprotected rows retain the existing LWW pull behavior, including tombstones. Only keep a first
            // base if a local pending edit is still in flight; otherwise ordinary apply/rememberClean re-primes it.
            if(p==null&&!queued){run("DELETE FROM sync_cas_shadow WHERE entity=? AND rowId=?",ref.entity,ref.id);return@with false}
            if(p==null)unknownConflict(this,ref.entity,ref.id)
            if(seq>old.seq)updateShadow(ref,epoch,seq,raw)
            return@with true
        }
        if(!eligible(ref,raw)||seq<=0||raw.n("version")!=change.n("version")||
            (protected!=null&&(protected!=epoch||raw.n("updatedAt")!=change.n("updated_at"))))error("protected incoming revision")
        if(entity=="result"||entity=="competition_start"){
            if(entity=="result")installResultProtection(this)else installCompetitionStartProtection(this)
            // Canonical receipt may be newer than a replayed ordinary page; never regress it.
            if(old!=null&&seq<old.seq)return@with true
        }
        if(old!=null&&(seq<old.seq||(seq==old.seq&&old.row!=raw)))error("protected incoming sequence")
        if(p!=null||queued){
            if(p==null)unknownConflict(this,ref.entity,ref.id)
            if(old==null||seq>old.seq)updateShadow(ref,epoch,seq,raw)
            if(p?.state=="PENDING"&&(p.seq!=seq||p.base!=raw))mark(ref,"CONFLICT")
            // PREPARED waits for exact immutable receipt replay; conflicting/local newer edits remain.
            return@with true
        }
        val local=SyncOutbox.read(this,ref.entity,ref.id)
        if(local!=raw){
            val columns=SyncOutbox.columns(this,ref.entity)
            if(raw.keys!=columns||(local!=null&&local.text("coachId")!=raw.text("coachId")))error("protected incoming columns")
            SyncOutbox.write(this,ref.entity,raw,columns)
            if(SyncOutbox.read(this,ref.entity,ref.id)!=raw)error("protected incoming write")
            SyncOutbox.forget(this,ref.entity,ref.id)
            run("DELETE FROM sync_cas_pending WHERE entity=? AND rowId=?",ref.entity,ref.id)
        }
        updateShadow(ref,epoch,seq,raw);true
    }
    internal suspend fun rememberClean(connection:PooledConnection,change:JsonObject)=with(connection){
        val epoch=mode()?:return@with
        val entity=change.text("entity")?.takeIf{it in entities&&it !in setOf("result","competition_start")}?:return@with
        val ref=DiaryRowRef(entity,change.text("id")?:return@with)
        val row=change["data"]as? JsonObject?:return@with
        val seq=change.n("seq")?:return@with
        if(seq>0&&eligible(ref,row)&&!SyncOutbox.pending(this,ref.entity,ref.id)&&SyncOutbox.read(this,ref.entity,ref.id)==row)
            updateShadow(ref,epoch,seq,row)
    }
    suspend fun conflictCount():Int=db.useWriterConnection{connection->connection.immediateTransaction{
        one("SELECT count(*) FROM sync_cas_pending WHERE state IN ('CONFLICT','ACK_NEWER')"){it.getInt(0)}?:0
    }}
    suspend fun conflict(ref:DiaryRowRef):Conflict?=db.useWriterConnection{connection->connection.immediateTransaction{
        val p=pending(ref)?.takeIf{it.state in setOf("CONFLICT","ACK_NEWER")}?:return@immediateTransaction null
        val server=shadow(ref)
        Conflict(ref,p.base,SyncOutbox.read(this,ref.entity,ref.id),server?.row,server?.seq,p.state)
    }}
    class PlanConflictPreview internal constructor(
        val trainingId:String,val trainingStart:String?,val originalPlan:String?,val localPlan:String,val serverPlan:String?,val serverSeq:Long,
        internal val base:JsonObject,internal val local:JsonObject,internal val server:JsonObject,
    ){override fun toString()="PlanConflictPreview(redacted)"}
    private fun onlyPlanChange(base:JsonObject,local:JsonObject)=base.keys==local.keys&&
        base.filterKeys{it !in setOf("plan","version","updatedAt")}==local.filterKeys{it !in setOf("plan","version","updatedAt")}
    /** Explicit single-field user choice only. Unsupported/multi-field/delete conflicts keep all data for later reconciliation. */
    suspend fun previewKeepPlan(trainingId:String):PlanConflictPreview?=db.useWriterConnection{connection->connection.immediateTransaction{
        val ref=DiaryRowRef("training",trainingId)
        val p=pending(ref)?.takeIf{it.state in setOf("CONFLICT","ACK_NEWER")}?:return@immediateTransaction null
        val base=p.base?:return@immediateTransaction null
        val local=SyncOutbox.read(this,ref.entity,ref.id)?:return@immediateTransaction null
        val server=shadow(ref)?:return@immediateTransaction null
        val desired=local.text("plan")?.takeIf{it.isNotBlank()}?:return@immediateTransaction null
        if(!onlyPlanChange(base,local)||desired==base.text("plan")||desired==server.row.text("plan")||
            !eligible(ref,server.row)||server.row.text("owner")!="SELF"||server.row.text("conductedBy")!="SELF"||
            server.row.text("status")!="PLANNED")return@immediateTransaction null
        PlanConflictPreview(trainingId,server.row.text("start"),base.text("plan"),desired,server.row.text("plan"),server.seq,base,local,server.row)
    }}
    suspend fun planPreviews():List<PlanConflictPreview>{
        val ids=db.useWriterConnection{connection->connection.immediateTransaction{
            usePrepared("SELECT rowId FROM sync_cas_pending WHERE entity='training' AND state IN ('CONFLICT','ACK_NEWER') ORDER BY rowId LIMIT 20"){s->
                buildList{while(s.step())add(s.getText(0))}
            }
        }}
        return ids.mapNotNull{previewKeepPlan(it)}
    }
    private class ResolveRollback:RuntimeException()
    /** No generic row write from assistant. Confirmed plan value is applied through actual ordinary domain repository,
     * against latest exact canonical row. First base is replaced only because the owner explicitly chose the plan.
     * Other local fields cannot be discarded (preview only supports plan-only conflict). */
    suspend fun confirmKeepPlan(preview:PlanConflictPreview,calendar:CalendarRepository):Boolean=try{
        db.withWriteTransaction{
            val ref=DiaryRowRef("training",preview.trainingId)
            val valid=db.useWriterConnection{connection->connection.immediateTransaction{
                val p=pending(ref)?:return@immediateTransaction false
                val server=shadow(ref)?:return@immediateTransaction false
                val local=SyncOutbox.read(this,ref.entity,ref.id)?:return@immediateTransaction false
                if(p.state !in setOf("CONFLICT","ACK_NEWER")||p.base!=preview.base||local!=preview.local||
                    server.seq!=preview.serverSeq||server.row!=preview.server||!onlyPlanChange(preview.base,local))return@immediateTransaction false
                val columns=SyncOutbox.columns(this,ref.entity)
                if(server.row.keys!=columns)return@immediateTransaction false
                SyncOutbox.write(this,ref.entity,server.row,columns)
                if(SyncOutbox.read(this,ref.entity,ref.id)!=server.row)throw ResolveRollback()
                SyncOutbox.forget(this,ref.entity,ref.id)
                run("DELETE FROM sync_cas_pending WHERE entity=? AND rowId=?",ref.entity,ref.id)
                true
            }}
            if(!valid)throw ResolveRollback()
            calendar.diaries.savePlan(preview.trainingId,preview.localPlan)
            val saved=db.useWriterConnection{connection->connection.immediateTransaction{
                val p=pending(ref)?:return@immediateTransaction false
                val local=SyncOutbox.read(this,ref.entity,ref.id)?:return@immediateTransaction false
                p.state=="PENDING"&&p.seq==preview.serverSeq&&p.base==preview.server&&local.text("plan")==preview.localPlan&&
                    onlyPlanChange(preview.server,local)&&SyncOutbox.pending(this,ref.entity,ref.id)
            }}
            if(!saved)throw ResolveRollback()
            true
        }
    }catch(_:ResolveRollback){false}
    private suspend fun PooledConnection.run(sql:String,vararg args:Any?){
        usePrepared(sql){s->args.forEachIndexed{idx,v->s.param(idx+1,v)};while(s.step())Unit}
    }
    private suspend fun <T>PooledConnection.one(sql:String,vararg args:Any?,read:(androidx.sqlite.SQLiteStatement)->T):T?=
        usePrepared(sql){s->args.forEachIndexed{idx,v->s.param(idx+1,v)};if(s.step())read(s)else null}
    private fun androidx.sqlite.SQLiteStatement.param(i:Int,v:Any?){when(v){null->bindNull(i);is Long->bindLong(i,v);is Int->bindLong(i,v.toLong());else->bindText(i,v.toString())}}
}
