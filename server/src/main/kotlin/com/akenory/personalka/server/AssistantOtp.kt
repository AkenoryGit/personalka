package com.akenory.personalka.server

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Независимая OTP-сессия для ассистента, не связанная с MailCodes, coach_session или admin_session.
 * Один настроенный владелец, подписанная временная cookie + отдельное поле CSRF, код только в письме.
 * В памяти — HMAC кода/адреса, максимум три отправки за скользящий час. Перезапуск отзывает всё состояние,
 * включая квоту, поэтому включение/перезапуск — только контролируемая операция.
 */
internal class AssistantOtp(private val now: () -> Long, private val random: SecureRandom = SecureRandom()) {
    private val secret = ByteArray(32).also(random::nextBytes)
    private val sent = ArrayDeque<Long>()
    private val challenges = mutableMapOf<String, Challenge>()

    data class Prompt(val token: String, val csrf: String, val codeEntry: Boolean, val replaceCookie: Boolean)

    // Не data class: code/token не попадут в диагностический toString.
    class Issued internal constructor(
        val token: String,
        val code: String,
        internal val previous: String,
        internal val recipientHash: ByteArray,
    ) : SendResult

    sealed interface SendResult {
        data object Invalid : SendResult
        data object Limited : SendResult
    }

    sealed interface VerifyResult {
        data object Accepted : VerifyResult
        data object Expired : VerifyResult
        data class Wrong(val attemptsLeft: Int) : VerifyResult
    }

    private data class Token(val kind: String, val until: Long)
    private data class Challenge(val until: Long, val code: ByteArray, val recipient: ByteArray, var attempts: Int = 0)

    private fun hmac(text: String): ByteArray = Mac.getInstance("HmacSHA256").run {
        init(SecretKeySpec(secret, "HmacSHA256"))
        doFinal(text.toByteArray(Charsets.UTF_8))
    }
    private fun encode(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    private fun randomKey() = encode(ByteArray(32).also(random::nextBytes))
    private fun csrfFor(token: String) = encode(hmac("csrf:" + token))
    private fun lookup(token: String) = encode(hmac("challenge:" + token))
    private fun emailHash(email: String) = hmac("recipient:" + email)
    private fun codeHash(token: String, code: String) = hmac("code:" + token + ":" + code)

    private fun token(kind: String, ttl: Long): String {
        val body = kind + "." + (now() + ttl) + "." + randomKey()
        return body + "." + encode(hmac("cookie:" + body))
    }

    private fun inspect(raw: String?): Token? {
        if (raw == null || raw.length > 120) return null
        val parts = raw.split('.')
        if (parts.size != 4 || parts[0] !in setOf("p", "c")) return null
        val until = parts[1].toLongOrNull() ?: return null
        if (!AssistantAccess.KEY.matches(parts[2]) || !AssistantAccess.KEY.matches(parts[3])) return null
        val body = parts.take(3).joinToString(".")
        if (!sameText(parts[3], encode(hmac("cookie:" + body)))) return null
        // Token expiration is signed; a backward clock jump cannot extend its allowed lifetime.
        val ttl = if (parts[0] == "p") PREAUTH_MILLIS else CODE_MILLIS
        if (until <= now() || until - now() > ttl) return null
        return Token(parts[0], until)
    }

    private fun cleanup() {
        val time = now()
        challenges.entries.removeIf { it.value.until <= time }
        while (sent.isNotEmpty() && sent.first() <= time - HOUR_MILLIS) sent.removeFirst()
    }

    private fun liveChallenge(cookie: String?): Boolean =
        cookie != null && inspect(cookie)?.kind == "c" && challenges.containsKey(lookup(cookie))

    private fun validForm(cookie: String?, csrf: String?): Boolean {
        val t = inspect(cookie) ?: return false
        if (cookie == null || !sameText(csrfFor(cookie), csrf)) return false
        return t.kind == "p" || liveChallenge(cookie)
    }

    @Synchronized fun prompt(cookie: String?, fresh: Boolean = false): Prompt {
        cleanup()
        if (!fresh && cookie != null) {
            val t = inspect(cookie)
            if (t?.kind == "p" || liveChallenge(cookie)) return Prompt(cookie, csrfFor(cookie), t?.kind == "c", false)
        }
        val preauth = token("p", PREAUTH_MILLIS)
        return Prompt(preauth, csrfFor(preauth), false, true)
    }

    @Synchronized fun maySend(cookie: String?, csrf: String?): Boolean {
        cleanup()
        return validForm(cookie, csrf)
    }

    @Synchronized fun mayVerify(cookie: String?, csrf: String?): Boolean {
        cleanup()
        return liveChallenge(cookie) && cookie != null && sameText(csrfFor(cookie), csrf)
    }

    /** Reserve slot before calling Mailer; failure also consumes quota, avoiding retries that flood the mailer. */
    @Synchronized fun prepare(cookie: String?, csrf: String?, recipient: String): SendResult {
        cleanup()
        if (cookie == null || !validForm(cookie, csrf)) return SendResult.Invalid
        val time = now()
        if (sent.size >= MAX_PER_HOUR || sent.lastOrNull()?.let { time - it < COOLDOWN_MILLIS } == true) return SendResult.Limited
        sent.addLast(time)
        val challenge = token("c", CODE_MILLIS)
        val code = random.nextInt(1_000_000).toString().padStart(6, '0')
        return Issued(challenge, code, cookie, emailHash(recipient))
    }

    /** Only activate a challenge after the explicit send succeeded. Replacing a challenge invalidates old code. */
    @Synchronized fun activate(issued: Issued): Boolean {
        cleanup()
        val t = inspect(issued.token)?.takeIf { it.kind == "c" } ?: return false
        challenges.remove(lookup(issued.previous))
        challenges[lookup(issued.token)] = Challenge(t.until, codeHash(issued.token, issued.code), issued.recipientHash)
        return true
    }

    @Synchronized fun discard(cookie: String?) {
        if (cookie != null && inspect(cookie)?.kind == "c") challenges.remove(lookup(cookie))
    }

    @Synchronized fun verify(cookie: String?, csrf: String?, code: String, recipient: String): VerifyResult {
        cleanup()
        if (cookie == null || !liveChallenge(cookie) || !sameText(csrfFor(cookie), csrf)) return VerifyResult.Expired
        val key = lookup(cookie)
        val challenge = challenges[key] ?: return VerifyResult.Expired
        if (!MessageDigest.isEqual(challenge.recipient, emailHash(recipient))) {
            challenges.remove(key)
            return VerifyResult.Expired
        }
        if (!CODE.matches(code) || !MessageDigest.isEqual(challenge.code, codeHash(cookie, code))) {
            challenge.attempts++
            if (challenge.attempts >= MAX_ATTEMPTS) {
                challenges.remove(key)
                return VerifyResult.Expired
            }
            return VerifyResult.Wrong(MAX_ATTEMPTS - challenge.attempts)
        }
        challenges.remove(key)
        return VerifyResult.Accepted
    }

    companion object {
        const val COOKIE = "assistant_preauth"
        const val CODE_SECONDS = 5 * 60
        const val PREAUTH_SECONDS = 10 * 60
        const val MAX_ATTEMPTS = 5
        const val MAX_PER_HOUR = 3
        private val CODE = Regex("[0-9]{6}")
        private const val CODE_MILLIS = CODE_SECONDS * 1000L
        private const val PREAUTH_MILLIS = PREAUTH_SECONDS * 1000L
        private const val COOLDOWN_MILLIS = 60_000L
        private const val HOUR_MILLIS = 3_600_000L
    }
}
