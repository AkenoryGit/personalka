package com.akenory.personalka.server

import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Connection
import java.util.Base64
import java.util.UUID

/**
 * Synthetic state machine only. Not a route or live admin action. One unresolved executor per owner,
 * not per hardware model. A lease is NOT sufficient to mutate a row: typed CAS, reservation, grant
 * revision and local durable receipt are separate required checks before integration.
 */
class AssistantInstallationLeaseProof(private val owner: String, private val random: SecureRandom = SecureRandom(),private val reviewRequired:Boolean=false) {
    data class Credential(val installation: String, val secret: String) {
        override fun toString() = "Credential(redacted)"
    }
    data class Lease(val command: String, val installation: String, val epoch: Long, val acknowledged: Boolean)
    private fun hash(secret: String) = MessageDigest.getInstance("SHA-256").digest(secret.toByteArray(Charsets.UTF_8))
    private fun lock(c: Connection) {
        c.update("INSERT INTO assistant_execution_epoch_proof(coach_id) VALUES (?) ON CONFLICT DO NOTHING",owner)
        c.queryOne("SELECT epoch FROM assistant_execution_epoch_proof WHERE coach_id=? FOR UPDATE",owner){it.getLong(1)}
    }
    private fun ownSession(c:Connection,coach:Coach,session:Long):Boolean =
        coach.id==owner && coach.admin && coach.confirmed && !coach.suspended &&
        c.queryOne("SELECT 1 FROM coach_session WHERE id=? AND coach_id=? AND expires_at>now()",session,owner){true}==true

    /** Exact preflight approval supplied only by test, never inferred from session count/pending hint. */
    fun enroll(c: Connection, coach: Coach, session: Long, explicitlyReconciled: Boolean): Credential? {
        if(!explicitlyReconciled || !ownSession(c,coach,session)) return null
        lock(c)
        if(c.queryOne("SELECT 1 FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?"+if(reviewRequired)" AND reviewed_at IS NOT NULL"else "",owner,session){true}!=true) return null
        if(c.queryOne("SELECT 1 FROM assistant_installation_proof WHERE session_id=?",session){true}==true) return null
        if(unresolved(c)!=null) return null
        val id=UUID.randomUUID().toString()
        val secret=Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
        c.update("INSERT INTO assistant_installation_proof(coach_id,installation_id,session_id,secret_hash,capability) VALUES (?,?,?,?,'protected_v1')",owner,id,session,hash(secret))
        c.update("DELETE FROM assistant_enrollment_request WHERE coach_id=? AND session_id=?",owner,session)
        return Credential(id,secret)
    }
    private fun authorized(c:Connection,coach:Coach,session:Long,credential:Credential,capability:String):Boolean {
        if(!ownSession(c,coach,session) || capability!="protected_v1" || credential.secret.length!=43) return false
        val stored=c.queryOne("SELECT secret_hash FROM assistant_installation_proof WHERE coach_id=? AND installation_id=? AND session_id=? AND capability=? AND NOT revoked",
            owner,credential.installation,session,capability){it.getBytes(1)} ?: return false
        return MessageDigest.isEqual(stored,hash(credential.secret))
    }
    /** Existing authenticated installation; no lease is created by a status/poll/commit. */
    fun live(c:Connection,coach:Coach,session:Long,credential:Credential?):Boolean =
        credential!=null&&authorized(c,coach,session,credential,"protected_v1")
    /** Runtime synthetic gate: exact V22 bound device and one live session. Does not close or invalidate other sessions. */
    fun boundDevice(c:Connection,coach:Coach,session:Long,credential:Credential?,device:String):Boolean{
        if(!live(c,coach,session,credential)||credential==null)return false
        return c.queryOne("SELECT 1 FROM assistant_installation_proof WHERE coach_id=? AND installation_id=? AND session_id=? AND device_id=? AND request_id IS NOT NULL AND NOT revoked",
            owner,credential.installation,session,device){true}==true
    }
    fun runtimeLive(c:Connection,coach:Coach,session:Long,credential:Credential?,device:String):Boolean=
        boundDevice(c,coach,session,credential,device)&&c.queryOne("SELECT count(*) FROM coach_session WHERE coach_id=? AND expires_at>now()",owner){it.getInt(1)}==1
    fun owned(c:Connection,coach:Coach,session:Long,credential:Credential?,command:String):Lease?{
        if(!ownSession(c,coach,session)||credential==null)return null
        lock(c)
        if(!authorized(c,coach,session,credential,"protected_v1"))return null
        return find(c,command)?.takeIf{it.installation==credential.installation}
    }
    private fun find(c:Connection,command:String):Lease?=
        c.queryOne("SELECT command_id,installation_id,epoch,acknowledged FROM assistant_execution_lease_proof WHERE coach_id=? AND command_id=?",owner,command){
            Lease(it.getString(1),it.getString(2),it.getLong(3),it.getBoolean(4))
        }
    private fun unresolved(c:Connection):Lease?=
        c.queryOne("SELECT command_id,installation_id,epoch,acknowledged FROM assistant_execution_lease_proof WHERE coach_id=? AND NOT acknowledged",owner){
            Lease(it.getString(1),it.getString(2),it.getLong(3),it.getBoolean(4))
        }
    fun claim(c:Connection,coach:Coach,session:Long,credential:Credential,capability:String,command:String):Lease? {
        if(!ownSession(c,coach,session) || command.length !in 1..100) return null
        lock(c)
        if(!authorized(c,coach,session,credential,capability))return null
        find(c,command)?.let{return it.takeIf{it.installation==credential.installation}}
        if(unresolved(c)!=null)return null
        val epoch=c.queryOne("UPDATE assistant_execution_epoch_proof SET epoch=epoch+1 WHERE coach_id=? RETURNING epoch",owner){it.getLong(1)}!!
        c.update("INSERT INTO assistant_execution_lease_proof(coach_id,command_id,installation_id,epoch) VALUES (?,?,?,?)",owner,command,credential.installation,epoch)
        return find(c,command)
    }
    /** A real caller must check exact domain receipt and row read-back in same transaction. This is test-only. */
    fun acknowledge(c:Connection,coach:Coach,session:Long,credential:Credential,capability:String,lease:Lease,receiptVerified:Boolean):Boolean {
        if(!receiptVerified || !ownSession(c,coach,session))return false
        lock(c)
        if(!authorized(c,coach,session,credential,capability))return false
        val actual=find(c,lease.command)?:return false
        if(actual.epoch!=lease.epoch || actual.installation!=credential.installation || lease.installation!=credential.installation)return false
        if(actual.acknowledged)return true
        return c.update("UPDATE assistant_execution_lease_proof SET acknowledged=true WHERE coach_id=? AND command_id=? AND epoch=? AND NOT acknowledged",owner,lease.command,lease.epoch)==1
    }
    /** Revocation leaves unresolved lease in place. Recovery cannot reassign uncertain changes. */
    fun revoke(c:Connection,coach:Coach,session:Long,credential:Credential):Boolean{
        if(!ownSession(c,coach,session))return false
        lock(c)
        if(!authorized(c,coach,session,credential,"protected_v1"))return false
        return c.update("UPDATE assistant_installation_proof SET revoked=true WHERE coach_id=? AND installation_id=?",owner,credential.installation)==1
    }
}
