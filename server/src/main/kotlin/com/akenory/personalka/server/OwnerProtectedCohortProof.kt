package com.akenory.personalka.server

import java.security.MessageDigest
import java.sql.Connection
import java.util.UUID

/** Explicit synthetic prepare -> durable local base report -> owner approval. No blanket ordinary sync fence.
 * Unknown/old/new sessions deny new assistant commands; ordinary registry remains safe. Pause never deletes a receipt/lock. */
class OwnerProtectedCohortProof internal constructor(private val owner:String,private val binding:AssistantInstallationBindingProof,private val lease:AssistantInstallationLeaseProof){
    data class Selection(val epoch:String,val session:Long,val installation:String,val device:String)
    data class Status(val state:String,val epoch:String?,val active:Int,val bound:Int,val ready:Int,val snapshot:String?,val cursor:Long,val rows:Int,val selectedRequest:String?)
    private data class Bound(val session:Long,val request:String,val installation:String,val device:String)
    private data class Cohort(val epoch:String,val state:String,val session:Long,val installation:String,val device:String)
    private data class Baseline(val cursor:Long,val rows:Int,val hash:ByteArray)
    private data class Report(val session:Long,val installation:String,val device:String,val epoch:String,val cursor:Long,val hash:ByteArray,val reportId:String,val fresh:Boolean)
    private val id=Regex("[A-Za-z0-9_-]{1,64}")
    private val hex=Regex("[0-9a-f]{64}")
    private fun hash(s:String)=MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
    private fun encoded(b:ByteArray)=b.joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
    private fun bytes(s:String)=if(hex.matches(s))ByteArray(32){s.substring(it*2,it*2+2).toInt(16).toByte()}else null
    private fun equal(a:ByteArray?,b:ByteArray?)=a!=null&&b!=null&&MessageDigest.isEqual(a,b)
    private fun lock(c:Connection){
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        c.update("INSERT INTO assistant_execution_epoch_proof(coach_id) VALUES (?) ON CONFLICT DO NOTHING",owner)
        c.queryOne("SELECT epoch FROM assistant_execution_epoch_proof WHERE coach_id=? FOR UPDATE",owner){it.getLong(1)}
    }
    private fun live(c:Connection)=c.query("SELECT id FROM coach_session WHERE coach_id=? AND expires_at>now() ORDER BY id",owner){it.getLong(1)}
    private fun bound(c:Connection)=c.query("""SELECT s.id,r.request_id::text,i.installation_id,i.device_id FROM coach_session s
        JOIN assistant_installation_proof i ON i.session_id=s.id AND i.coach_id=s.coach_id AND NOT i.revoked AND i.device_id IS NOT NULL AND i.request_id IS NOT NULL
        JOIN assistant_enrollment_request r ON r.coach_id=s.coach_id AND r.session_id=s.id AND r.request_id=i.request_id AND r.bound_at IS NOT NULL
        WHERE s.coach_id=? AND s.expires_at>now() ORDER BY s.id""",owner){Bound(it.getLong(1),it.getString(2),it.getString(3),it.getString(4))}
    private fun cohort(c:Connection)=c.queryOne("SELECT epoch,state,selected_session_id,selected_installation_id,selected_device_id FROM owner_protected_cohort_proof WHERE coach_id=?",owner){
        Cohort(it.getString(1),it.getString(2),it.getLong(3),it.getString(4),it.getString(5))
    }
    private fun baseline(c:Connection):Baseline{
        val seq=c.queryOne("SELECT COALESCE(max(seq),0) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)}?:0
        val purged=c.queryOne("SELECT value FROM server_info WHERE key='sync_purged_seq'"){it.getString(1).toLong()}?:0
        val cursor=maxOf(seq,purged)
        val rows=c.query("""SELECT entity,id,seq FROM sync_row WHERE owner=? AND entity IN ('training','participation','client')
            AND deleted_at IS NULL AND (data->>'scope') IS DISTINCT FROM 'CLUB' ORDER BY entity,id""",owner){
            val entity=it.getString(1);val row=it.getString(2);val seq=it.getLong(3)
            require(id.matches(row)&&seq>0);"$entity:$row:$seq"
        }
        return Baseline(cursor,rows.size,hash(cursor.toString()+"|"+rows.joinToString("|")))
    }
    private fun reports(c:Connection)=c.query("""SELECT session_id,installation_id,device_id,epoch,cursor,baseline_hash,report_id::text,reported_at>now()-interval '5 minutes'
        FROM owner_protected_device_ready_proof WHERE coach_id=? ORDER BY session_id""",owner){
        Report(it.getLong(1),it.getString(2),it.getString(3),it.getString(4),it.getLong(5),it.getBytes(6),it.getString(7),it.getBoolean(8))
    }
    private fun unresolved(c:Connection)=c.queryOne("SELECT 1 FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){true}==true
    private fun ownedReport(r:Report,b:Bound,epoch:String)=r.session==b.session&&r.installation==b.installation&&r.device==b.device&&r.epoch==epoch
    fun status(c:Connection):Status{
        val active=live(c);val all=bound(c);val cohort=cohort(c);val base=baseline(c);val reports=reports(c)
        val ready=if(cohort==null)emptyList()else all.mapNotNull{b->reports.singleOrNull{r->
            ownedReport(r,b,cohort.epoch)&&(if(cohort.state=="PREPARING")r.fresh&&r.cursor==base.cursor&&equal(r.hash,base.hash)else true)
        }}
        val selected=cohort?.let{chosen->all.singleOrNull{it.session==chosen.session&&it.installation==chosen.installation&&it.device==chosen.device}}
        val snapshot=if(cohort?.state=="PREPARING"&&active.isNotEmpty()&&all.size==active.size&&ready.size==active.size&&selected!=null&&!unresolved(c))
            encoded(hash(cohort.epoch+"|"+base.cursor+"|"+encoded(base.hash)+"|"+ready.joinToString("|"){listOf(it.session,it.installation,it.device,it.reportId).joinToString(":")}))else null
        return Status(cohort?.state?:"OFF",cohort?.epoch,active.size,all.size,ready.size,snapshot,base.cursor,base.rows,selected?.request)
    }
    /** First owner decision: prepare only. No fence/permission/command. */
    fun prepare(c:Connection,request:String,snapshot:String):Boolean{
        val expected=bytes(snapshot)?:return false
        lock(c)
        if(cohort(c)!=null||unresolved(c))return false
        val roster=binding.roster(c)
        if(!equal(expected,roster.snapshot?.let(::bytes)))return false
        val all=bound(c)
        if(all.size!=live(c).size||all.isEmpty())return false
        val selected=all.singleOrNull{it.request==request}?:return false
        val epoch="multi_"+UUID.randomUUID()
        return c.update("INSERT INTO owner_protected_cohort_proof(coach_id,epoch,state,selected_session_id,selected_installation_id,selected_device_id) VALUES (?,?,'PREPARING',?,?,?)",
            owner,epoch,selected.session,selected.installation,selected.device)==1
    }
    fun authorized(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,request:String,device:String):Boolean=
        lease.boundDevice(c,coach,session,credential,device)&&bound(c).any{it.session==session&&it.request==request&&it.installation==credential?.installation&&it.device==device}
    fun report(c:Connection,coach:Coach,session:Long,credential:AssistantInstallationLeaseProof.Credential?,request:String,device:String,epoch:String,cursor:Long,digest:String,pending:Long,capability:String):Boolean{
        val hash=bytes(digest)?:return false
        if(pending!=0L||capability!="protected_multi_v1"||credential==null)return false
        lock(c)
        val cohort=cohort(c)?:return false
        if(cohort.state!="PREPARING"||cohort.epoch!=epoch||!authorized(c,coach,session,credential,request,device))return false
        val base=baseline(c)
        if(cursor!=base.cursor||!equal(hash,base.hash))return false
        return c.update("""INSERT INTO owner_protected_device_ready_proof(coach_id,session_id,installation_id,device_id,epoch,cursor,baseline_hash,report_id)
            VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(coach_id,session_id) DO UPDATE SET installation_id=excluded.installation_id,device_id=excluded.device_id,epoch=excluded.epoch,
            cursor=excluded.cursor,baseline_hash=excluded.baseline_hash,report_id=excluded.report_id,reported_at=now()""",
            owner,session,credential.installation,device,epoch,cursor,hash,UUID.randomUUID())==1
    }
    /** Second explicit owner decision. This epoch row gates commands only, not the ordinary sync route. */
    fun activate(c:Connection,snapshot:String):Boolean{
        val expected=bytes(snapshot)?:return false
        lock(c)
        val status=status(c);val cohort=cohort(c)?:return false
        if(cohort.state!="PREPARING"||!equal(expected,status.snapshot?.let(::bytes))||unresolved(c))return false
        if(c.queryOne("SELECT 1 FROM owner_sync_fence WHERE coach_id=?",owner){true}==true)return false
        c.update("INSERT INTO owner_sync_fence(coach_id,epoch) VALUES (?,?)",owner,cohort.epoch)
        return c.update("UPDATE owner_protected_cohort_proof SET state='ACTIVE',activated_at=now() WHERE coach_id=? AND state='PREPARING'",owner)==1
    }
    fun pause(c:Connection):Boolean{
        lock(c)
        return c.update("UPDATE owner_protected_cohort_proof SET state='PAUSED' WHERE coach_id=? AND state IN ('PREPARING','ACTIVE')",owner)==1
    }
    private fun allCovered(c:Connection,cohort:Cohort):Boolean{
        val live=live(c);val all=bound(c);val reports=reports(c)
        return live.isNotEmpty()&&all.size==live.size&&all.all{b->reports.any{ownedReport(it,b,cohort.epoch)}}
    }
    /** Unknown session pauses NEW commands by failing admission, without closing it or touching ordinary records. */
    fun selection(c:Connection):Selection?{
        val cohort=cohort(c)?:return null
        if(cohort.state!="ACTIVE"||!allCovered(c,cohort)||!bound(c).any{it.session==cohort.session&&it.installation==cohort.installation&&it.device==cohort.device})return null
        if(c.queryOne("SELECT epoch FROM owner_sync_fence WHERE coach_id=?",owner){it.getString(1)}!=cohort.epoch)return null
        return Selection(cohort.epoch,cohort.session,cohort.installation,cohort.device)
    }
    fun commandEpoch(c:Connection,session:Long,device:String,installation:String?=null):String?=
        selection(c)?.takeIf{it.session==session&&it.device==device&&(installation==null||it.installation==installation)}?.epoch
    fun workerPermit(c:Connection,coach:Coach,session:Long,request:String,device:String,credential:AssistantInstallationLeaseProof.Credential):String?{
        lock(c)
        if(!authorized(c,coach,session,credential,request,device))return null
        val outstanding=c.queryOne("SELECT installation_id FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getString(1)}
        if(outstanding!=null&&outstanding!=credential.installation)return null
        return commandEpoch(c,session,device,credential.installation)
    }
}
