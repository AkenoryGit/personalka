package com.akenory.personalka.server

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.account.AccountRules
import com.akenory.personalka.domain.account.Feature
import java.security.SecureRandom
import java.sql.Connection
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Base64

/** Separate server-owned grant. Explicit scopes; no inherited app/admin permissions. */
internal class AssistantGrants(private val access: AssistantAccess, private val now: () -> Long, private val random: SecureRandom = SecureRandom()) {
    val ownerId get() = access.coachId
    val origin get() = access.origin
    private fun time() = OffsetDateTime.ofInstant(Instant.ofEpochMilli(now()), ZoneOffset.UTC)
    private fun token() = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
    private fun hash(coach: Coach, key: String) = AssistantAccess.digest("assistant-device:" + coach.id + "\u0000" + coach.email + "\u0000" + key)
    private fun csrfFor(key: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(AssistantAccess.digest("assistant-device-csrf:" + key))

    /** Account-level entitlement is still mandatory, not a way around ordinary suspension. */
    fun eligible(c: Connection, accounts: Accounts): Coach? {
        val owner = accounts.byId(c, ownerId)?.takeIf { it.admin && it.confirmed && !it.suspended } ?: return null
        return owner.takeIf { Feature.SERVER_COPY in AccountRules.open(accounts.grants(c, owner), ClubTime.today(now())) }
    }

    private fun policy(c: Connection, lock: Boolean = false): AssistantGrantPolicy =
        c.queryOne("SELECT enabled, schedule_read, revision,schedule_move_write,diary_read,diary_create,COALESCE((to_jsonb(g)->>'result_competition_create')::boolean,false),COALESCE((to_jsonb(g)->>'result_linked_create')::boolean,false) FROM assistant_grant g WHERE coach_id = ?" + if (lock) " FOR UPDATE" else "", ownerId) {
            AssistantGrantPolicy(it.getBoolean(1), it.getBoolean(2), it.getLong(3),it.getBoolean(4),it.getBoolean(5),it.getBoolean(6),it.getBoolean(7),it.getBoolean(8))
        } ?: AssistantGrantPolicy(false, false, 0,false,false,false,false,false)
    private fun ensure(c: Connection) {
        c.update("INSERT INTO assistant_grant (coach_id) VALUES (?) ON CONFLICT DO NOTHING", ownerId)
    }
    private fun audit(c: Connection, action: String) {
        c.update("INSERT INTO assistant_grant_audit (coach_id, action, at) VALUES (?, ?, ?)", ownerId, action, time())
    }
    private fun invalidate(c: Connection) {
        c.update("DELETE FROM assistant_device_session WHERE coach_id = ?", ownerId)
        c.update("UPDATE assistant_grant SET revision = revision + 1 WHERE coach_id = ?", ownerId)
    }

    /** GET page reads only, no implicit grant creation. No token, email, IP or private data in audit. */
    fun status(c: Connection, accounts: Accounts): AssistantGrantStatus {
        val p = policy(c)
        val eligible = eligible(c, accounts) != null
        val expiry = c.queryOne("SELECT expires_at FROM assistant_device_session WHERE coach_id = ? AND expires_at > ?", ownerId, time()) {
            it.getObject(1, OffsetDateTime::class.java)
        }
        val events = c.query("SELECT action, at FROM assistant_grant_audit WHERE coach_id = ? ORDER BY id DESC LIMIT 10", ownerId) {
            AssistantGrantEvent(it.getString(1), it.getObject(2, OffsetDateTime::class.java))
        }
        return AssistantGrantStatus(p.enabled, p.scheduleRead, p.revision, eligible, expiry.takeIf { p.allowed && eligible }, events,p.move,p.diaryRead&&p.diaryCreate,p.competitionResult,p.linkedResult)
    }

    /** Caller must verify admin session AND configured owner + same origin + CSRF. Stale revision cannot replay changes. */
    fun save(c: Connection, accounts: Accounts, expected: Long, enabled: Boolean, scheduleRead: Boolean): Boolean {
        ensure(c)
        val p = policy(c, lock = true)
        if (p.revision != expected || (enabled && scheduleRead && eligible(c, accounts) == null)) return false
        if (p.enabled == enabled && p.scheduleRead == scheduleRead && ((enabled&&scheduleRead)||(!p.move&&!p.diaryRead&&!p.diaryCreate&&!p.competitionResult&&!p.linkedResult))) return true
        invalidate(c)
        c.update("UPDATE assistant_grant SET enabled=?,schedule_read=?,schedule_move_write=CASE WHEN ? THEN schedule_move_write ELSE false END,diary_read=CASE WHEN ? THEN diary_read ELSE false END,diary_create=CASE WHEN ? THEN diary_create ELSE false END WHERE coach_id=?",enabled,scheduleRead,enabled&&scheduleRead,enabled&&scheduleRead,enabled&&scheduleRead,ownerId)
        // Clear the separately enabled result scope under the same row lock; profile-off is not permission retention.
        if (!(enabled && scheduleRead) && p.competitionResult)
            c.update("UPDATE assistant_grant SET result_competition_create=false WHERE coach_id=?",ownerId)
        if (!(enabled && scheduleRead) && p.linkedResult)
            c.update("UPDATE assistant_grant SET result_linked_create=false WHERE coach_id=?",ownerId)
        audit(c, if (enabled && scheduleRead) "grant_enabled" else "grant_disabled")
        return true
    }


    /** Independent narrow write scope, no inheritance from schedule.read. Only an explicit owner admin POST calls this.
     * Enabling requires exact current eligible owner and all-device cohort; narrowing stays possible during recovery. */
    fun saveWriteScopes(c:Connection,accounts:Accounts,expected:Long,move:Boolean,diary:Boolean,ready:()->Boolean):Boolean{
        ensure(c)
        val p=policy(c,lock=true)
        if(p.revision!=expected)return false
        val enabling=(move&&!p.move)||(diary&&!(p.diaryRead&&p.diaryCreate))
        if(enabling&&(!p.allowed||eligible(c,accounts)==null||!ready()))return false
        if(p.move==move&&p.diaryRead==diary&&p.diaryCreate==diary)return true
        invalidate(c)
        c.update("UPDATE assistant_grant SET schedule_move_write=?,diary_read=?,diary_create=? WHERE coach_id=?",move,diary,diary,ownerId)
        audit(c,"write_scopes_changed")
        return true
    }

    /** Separate result permission; owner admin and Origin/CSRF are checked by the explicitly mounted route.
     * Enabling requires all-device result-capable readiness; revocation stays possible without readiness. */
    fun saveCompetitionResultScope(c:Connection,accounts:Accounts,expected:Long,enabled:Boolean,ready:()->Boolean):Boolean {
        ensure(c)
        val p=policy(c,lock=true)
        if(p.revision!=expected)return false
        if(enabled&&!p.competitionResult&&(!p.allowed||eligible(c,accounts)==null||!ready()))return false
        if(p.competitionResult==enabled)return true
        invalidate(c)
        c.update("UPDATE assistant_grant SET result_competition_create=? WHERE coach_id=?",enabled,ownerId)
        audit(c,"write_scopes_changed")
        return true
    }

    /** Separate linked-start completion only, not inherited from the standalone result permission. */
    fun saveLinkedResultScope(c:Connection,accounts:Accounts,expected:Long,enabled:Boolean,ready:()->Boolean):Boolean {
        ensure(c)
        val p=policy(c,lock=true)
        if(p.revision!=expected)return false
        if(enabled&&!p.linkedResult&&(!p.allowed||eligible(c,accounts)==null||!ready()))return false
        if(p.linkedResult==enabled)return true
        invalidate(c)
        c.update("UPDATE assistant_grant SET result_linked_create=? WHERE coach_id=?",enabled,ownerId)
        audit(c,"write_scopes_changed")
        return true
    }

    fun revoke(c: Connection, expected: Long): Boolean {
        ensure(c)
        if (policy(c, lock = true).revision != expected) return false
        invalidate(c)
        audit(c, "device_revoked")
        return true
    }

    /** Revision binds OTP to a specific grant state (even disable → enable is a new revision). */
    fun otpRevision(c: Connection, accounts: Accounts): Pair<Coach, Long>? {
        val p = policy(c)
        if (!p.allowed) return null
        return eligible(c, accounts)?.let { it to p.revision }
    }

    /** One active device, absolute 30 days. New OTP rotates the token and invalidates earlier pending challenges. */
    fun open(c: Connection, accounts: Accounts, email: String, expected: Long): String? {
        val p = policy(c, lock = true)
        if (!p.allowed || p.revision != expected) return null
        val owner = eligible(c, accounts)?.takeIf { sameText(it.email, email) } ?: return null
        val key = token()
        val at = time()
        invalidate(c)
        c.update("INSERT INTO assistant_device_session (coach_id, token_hash, issued_at, expires_at) VALUES (?, ?, ?, ?)",
            ownerId, hash(owner, key), at, at.plusDays(DAYS.toLong()))
        audit(c, "device_paired")
        return key
    }

    /** Recheck grant and current owner on EVERY read, not cached in process. */
    fun csrf(c: Connection, accounts: Accounts, key: String?): String? {
        if (key == null || !AssistantAccess.KEY.matches(key)) return null
        val owner = eligible(c, accounts) ?: return null
        val found = c.queryOne(
            """SELECT 1 FROM assistant_device_session s JOIN assistant_grant g ON g.coach_id = s.coach_id
               WHERE s.coach_id = ? AND s.token_hash = ? AND s.expires_at > ? AND g.enabled AND g.schedule_read""",
            ownerId, hash(owner, key), time(),
        ) { it.getInt(1) } ?: return null
        return csrfFor(key).takeIf { found == 1 }
    }

    fun close(c: Connection, accounts: Accounts, key: String?, csrf: String?): Boolean {
        // Serialize with grant edits and token rotation; an old browser cannot revoke a replacement.
        policy(c, lock = true)
        if (!sameText(this.csrf(c, accounts, key), csrf)) return false
        invalidate(c)
        audit(c, "device_logout")
        return true
    }

    companion object {
        const val COOKIE = "assistant_device"
        const val DAYS = 30
        const val MAX_AGE = DAYS * 24 * 60 * 60
    }
}

private data class AssistantGrantPolicy(val enabled: Boolean, val scheduleRead: Boolean, val revision: Long,val move:Boolean,val diaryRead:Boolean,val diaryCreate:Boolean,val competitionResult:Boolean,val linkedResult:Boolean) {
    val allowed get() = enabled && scheduleRead
}
data class AssistantGrantEvent(val action: String, val at: OffsetDateTime)
data class AssistantGrantStatus(
    val enabled: Boolean, val scheduleRead: Boolean, val revision: Long, val eligible: Boolean,
    val expiresAt: OffsetDateTime?, val events: List<AssistantGrantEvent>,
    val move:Boolean=false,val diary:Boolean=false,val competitionResult:Boolean=false,val linkedResult:Boolean=false,
)
