package com.akenory.personalka.server

import java.security.MessageDigest
import java.sql.Connection
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Explicit synthetic injection only. Report/approve/bind never creates grant, fence or worker.
 * Ordinary sync server cannot certify absence of unsent edits, so a report is short-lived readiness
 * evidence from a capable exact current installation, not authority to erase/disable any device.
 */
class AssistantInstallationBindingProof(private val owner:String) {
    companion object {
        const val CAPABILITY="protected_v1"
        val uuid=Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
        private val hex=Regex("[0-9a-f]{64}")
        private val device=Regex("[A-Za-z0-9_-]{1,64}")
        private val secret=Regex("[A-Za-z0-9_-]{43}")
        private fun bytes(v:String)=if(hex.matches(v))ByteArray(32){v.substring(it*2,it*2+2).toInt(16).toByte()}else null
        private fun hash(v:String)=MessageDigest.getInstance("SHA-256").digest(v.toByteArray(Charsets.UTF_8))
        private fun equal(a:ByteArray?,b:ByteArray?)=a!=null&&b!=null&&MessageDigest.isEqual(a,b)
        private fun encoded(bytes:ByteArray)=bytes.joinToString(""){(it.toInt()and 255).toString(16).padStart(2,'0')}
    }
    data class Status(val state:String,val requestId:String?,val active:Int,val ready:Int,val installation:String?)
    data class Roster(val active:Int,val ready:Int,val snapshot:String?)
    private class Report(
        val session:Long,val request:String,val id:String?,val device:String?,val hash:ByteArray?,val cursor:Long?,
        val reportId:String?,val reviewed:Boolean,val fresh:Boolean,val approved:ByteArray?,val bound:Boolean,
    )
    private class Install(val id:String,val session:Long?,val device:String?,val request:String?,val hash:ByteArray,val revoked:Boolean)
    private fun lock(c:Connection){
        c.queryOne("SELECT pg_advisory_xact_lock(hashtext('sync'))"){}
        c.update("INSERT INTO assistant_execution_epoch_proof(coach_id) VALUES (?) ON CONFLICT DO NOTHING",owner)
        c.queryOne("SELECT epoch FROM assistant_execution_epoch_proof WHERE coach_id=? FOR UPDATE",owner){it.getLong(1)}
    }
    private fun currentCursor(c:Connection):Long{
        val seq=c.queryOne("SELECT COALESCE(max(seq),0) FROM sync_row WHERE owner IN (?,?)",owner,Sync.CLUB){it.getLong(1)}?:0
        val purged=c.queryOne("SELECT value FROM server_info WHERE key='sync_purged_seq'"){it.getString(1).toLong()}?:0
        return maxOf(seq,purged)
    }
    private fun reportRow(c:Connection,session:Long):Report?=c.queryOne("""SELECT r.session_id,r.request_id::text,r.installation_id,r.device_id,r.credential_hash,r.reported_cursor,
        r.report_id::text,r.reviewed_at IS NOT NULL,r.reported_at>now()-interval '5 minutes',r.approved_snapshot,r.bound_at IS NOT NULL
        FROM assistant_enrollment_request r JOIN coach_session s ON s.id=r.session_id AND s.coach_id=r.coach_id
        WHERE r.coach_id=? AND r.session_id=? AND s.expires_at>now()""",owner,session){rs->
        Report(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getBytes(5),(rs.getObject(6)as? Number)?.toLong(),
            rs.getString(7),rs.getBoolean(8),rs.getBoolean(9),rs.getBytes(10),rs.getBoolean(11))
    }
    private fun install(c:Connection,id:String):Install?=c.queryOne("""SELECT installation_id,session_id,device_id,request_id::text,secret_hash,revoked
        FROM assistant_installation_proof WHERE coach_id=? AND installation_id=?""",owner,id){rs->
        Install(rs.getString(1),(rs.getObject(2)as? Number)?.toLong(),rs.getString(3),rs.getString(4),rs.getBytes(5),rs.getBoolean(6))
    }
    private fun unresolved(c:Connection):Boolean=
        c.queryOne("SELECT 1 FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){true}==true
    private fun unresolvedFor(c:Connection,id:String):Boolean=
        c.queryOne("SELECT 1 FROM assistant_execution_lease_proof WHERE coach_id=? AND installation_id=? AND NOT acknowledged",owner,id){true}==true
    private fun activeSessions(c:Connection)=c.query("SELECT id FROM coach_session WHERE coach_id=? AND expires_at>now() ORDER BY id",owner){it.getLong(1)}
    private fun ready(c:Connection,r:Report,cursor:Long):Boolean{
        if(!r.reviewed||!r.fresh||r.cursor!=cursor||r.id==null||r.device==null||r.hash==null||r.reportId==null)return false
        if(r.bound){
            val current=install(c,r.id)?:return false
            if(current.revoked||current.session!=r.session||current.request!=r.request||current.device!=r.device||!equal(current.hash,r.hash))return false
        }
        return true
    }
    fun roster(c:Connection):Roster {
        val cursor=currentCursor(c)
        val sessions=activeSessions(c)
        val reports=sessions.mapNotNull{reportRow(c,it)}.filter{ready(c,it,cursor)}
        val snapshot=if(sessions.isNotEmpty()&&reports.size==sessions.size&&!unresolved(c)){
            // Fixed field order, separators only over constrained IDs/hex. No raw device secret or user identity returned.
            val body=cursor.toString()+"|"+reports.joinToString("|"){r->listOf(r.session,r.request,r.id,r.device,r.reportId,encoded(requireNotNull(r.hash))).joinToString(":")}
            encoded(hash(body))
        }else null
        return Roster(sessions.size,reports.size,snapshot)
    }
    fun status(c:Connection,session:Long):Status{
        val row=reportRow(c,session)
        val roster=roster(c)
        val state=when{
            row==null->"not_requested"
            row.bound->{
                val current=row.id?.let{install(c,it)}
                if(current!=null&&!current.revoked&&current.session==session&&current.request==row.request)"bound"
                else if(row.id?.let{unresolvedFor(c,it)}==true)"recovery_required"else "revoked"
            }
            row.approved!=null&&bytes(roster.snapshot.orEmpty())?.let{equal(row.approved,it)}==true->"approved"
            ready(c,row,currentCursor(c))->"reported"
            row.reviewed->"reviewed"
            else->"pending"
        }
        return Status(state,row?.request,roster.active,roster.ready,row?.id)
    }
    fun report(c:Connection,session:Long,request:String,installation:String,hashHex:String,deviceId:String,cursor:Long,pending:Long,cap:String):Boolean{
        val digest=bytes(hashHex)?:return false
        if(!uuid.matches(request)||!uuid.matches(installation)||!device.matches(deviceId)||cap!=CAPABILITY||pending!=0L||cursor<0)return false
        lock(c)
        val r=reportRow(c,session)?:return false
        if(r.request!=request||!r.reviewed||cursor!=currentCursor(c))return false
        if(r.id!=null&&(r.id!=installation||r.device!=deviceId||!equal(r.hash,digest)))return false // never silently rotate binding
        val existing=install(c,installation)
        if(existing!=null&&(existing.revoked||existing.session!=session||existing.request!=request||existing.device!=deviceId||!equal(existing.hash,digest)))return false
        // New report version invalidates every still-unbound approval by changing roster digest. Already bound device is not silently revoked.
        return c.update("""UPDATE assistant_enrollment_request SET installation_id=?,credential_hash=?,device_id=?,reported_cursor=?,reported_at=now(),
            report_id=?,approved_snapshot=NULL,approved_at=NULL WHERE coach_id=? AND session_id=? AND request_id=?::uuid""",
            installation,digest,deviceId,cursor,UUID.randomUUID(),owner,session,request)==1
    }
    fun approve(c:Connection,request:String,expectedSnapshot:String):Boolean{
        if(!uuid.matches(request))return false
        val expected=bytes(expectedSnapshot)?:return false
        lock(c)
        val roster=roster(c)
        if(!equal(expected,roster.snapshot?.let(::bytes)))return false
        // Exact selected request, no write rights gained; no issue without a current reviewed report from every session.
        return c.update("""UPDATE assistant_enrollment_request SET approved_snapshot=?,approved_at=now()
            WHERE coach_id=? AND request_id=?::uuid AND reviewed_at IS NOT NULL AND reported_at>now()-interval '5 minutes' AND bound_at IS NULL AND EXISTS(SELECT 1 FROM coach_session s WHERE s.id=assistant_enrollment_request.session_id AND s.coach_id=assistant_enrollment_request.coach_id AND s.expires_at>now())""",
            expected,owner,request)==1
    }
    fun bind(c:Connection,session:Long,request:String,credential:AssistantInstallationLeaseProof.Credential):Boolean{
        if(!uuid.matches(request)||!uuid.matches(credential.installation)||!secret.matches(credential.secret))return false
        val digest=hash(credential.secret)
        lock(c)
        val r=reportRow(c,session)?:return false
        if(r.request!=request||r.id!=credential.installation||r.device==null||!equal(r.hash,digest))return false
        val existing=install(c,credential.installation)
        if(existing!=null)return r.bound&&!existing.revoked&&existing.session==session&&existing.request==request&&existing.device==r.device&&equal(existing.hash,digest)
        val expected=roster(c).snapshot?.let(::bytes)
        if(r.bound||!equal(r.approved,expected)||unresolved(c))return false
        if(c.queryOne("SELECT 1 FROM assistant_installation_proof WHERE session_id=?",session){true}==true)return false
        c.update("""INSERT INTO assistant_installation_proof(coach_id,installation_id,session_id,secret_hash,capability,device_id,request_id)
            VALUES (?,?,?,?,?,?,?::uuid)""",owner,credential.installation,session,digest,CAPABILITY,r.device,request)
        c.update("UPDATE assistant_enrollment_request SET bound_at=now() WHERE coach_id=? AND session_id=? AND request_id=?::uuid",owner,session,request)
        return true
    }
    /** Synthetic single-session runtime admission; never creates a fence, grant or lease. A second live session
     * only denies worker admission. Ordinary session/login/sync are unchanged by this method. */
    fun workerPermit(c:Connection,session:Long,request:String,deviceId:String,credential:AssistantInstallationLeaseProof.Credential):String?{
        if(!uuid.matches(request)||!uuid.matches(credential.installation)||!secret.matches(credential.secret)||!device.matches(deviceId))return null
        lock(c)
        if(activeSessions(c)!=listOf(session))return null
        val row=reportRow(c,session)?:return null
        val installation=install(c,credential.installation)?:return null
        if(!row.bound||row.request!=request||row.id!=credential.installation||row.device!=deviceId||
            installation.revoked||installation.session!=session||installation.request!=request||installation.device!=deviceId||
            !equal(installation.hash,hash(credential.secret)))return null
        val outstanding=c.queryOne("SELECT installation_id FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){it.getString(1)}
        if(outstanding!=null&&outstanding!=credential.installation)return null
        return c.queryOne("SELECT epoch FROM owner_sync_fence WHERE coach_id=?",owner){it.getString(1)}?.takeIf{it.matches(Regex("[A-Za-z0-9_-]{1,128}"))}
    }
    fun revoke(c:Connection,request:String):Boolean{
        if(!uuid.matches(request))return false
        lock(c)
        val id=c.queryOne("SELECT installation_id FROM assistant_installation_proof WHERE coach_id=? AND request_id=?::uuid",owner,request){it.getString(1)}?:return false
        // Revocation is immediate. Do not delete an unresolved lease; null session only after confirmed no pending command on install.
        c.update("UPDATE assistant_installation_proof SET revoked=true"+(if(unresolvedFor(c,id))""else ",session_id=NULL")+" WHERE coach_id=? AND installation_id=?",owner,id)
        return true
    }
    fun cancel(c:Connection,session:Long):Boolean{
        lock(c)
        val r=reportRow(c,session)?:return true
        if(r.bound){
            val i=r.id?.let{install(c,it)}?:return false
            if(!i.revoked||unresolvedFor(c,i.id))return false
        }
        c.update("DELETE FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?",owner,session)
        return true
    }
}
