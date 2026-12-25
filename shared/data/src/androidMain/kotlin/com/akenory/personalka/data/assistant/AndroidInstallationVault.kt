package com.akenory.personalka.data.assistant

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Device-local, independent from ordinary account tokens; app processes only. */
class AndroidInstallationVault(context: Context) : InstallationVault {
    private val app = context.applicationContext
    private val base = File(app.noBackupFilesDir, FILE)
    private val atomic = AtomicFile(base)
    private val aad = ("personalka-assistant-v1:" + app.packageName).toByteArray(Charsets.UTF_8)
    private val artifacts get() = listOf(base, File(base.path + ".bak"), File(base.path + ".new"))

    override fun hasRecord(): Boolean = synchronized(lock) { hasRecordLocked() }
    private fun hasRecordLocked(): Boolean = runCatching {
        artifacts.any { !Files.notExists(it.toPath(), LinkOption.NOFOLLOW_LINKS) }
    }.getOrDefault(true)

    override fun read(): String? = synchronized(lock) { readLocked() }
    private fun readLocked(): String? = runCatching {
        val key = existingKey() ?: return@runCatching null
        val sealed = atomic.openRead().use { input ->
            val buf = ByteArray(MAX_SEALED + 1)
            var size = 0
            while (size < buf.size) {
                val n = input.read(buf, size, buf.size - size)
                if (n < 0) break
                size += n
            }
            if (size !in (MAGIC.size + IV + TAG + 1)..MAX_SEALED) return@runCatching null
            buf.copyOf(size)
        }
        if (!sealed.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) return@runCatching null
        val cipher = Cipher.getInstance(AES)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, sealed, MAGIC.size, IV))
        cipher.updateAAD(aad)
        val offset = MAGIC.size + IV
        val plain = cipher.doFinal(sealed, offset, sealed.size - offset)
        try {
            if (plain.size !in 1..MAX_PLAIN) null else plain.decodeToString(throwOnInvalidSequence=true)
        } finally { plain.fill(0) }
    }.getOrNull()

    override fun write(value: String, expected:String?): Boolean = synchronized(lock) {
        if(expected==null){if(hasRecordLocked())return@synchronized false}
        else if(readLocked()!=expected)return@synchronized false
        val plain = value.toByteArray(Charsets.UTF_8)
        try {
            if (plain.size !in 1..MAX_PLAIN) return@synchronized false
            runCatching {
                val key = keyForWrite() ?: return@runCatching false
                val cipher = Cipher.getInstance(AES)
                cipher.init(Cipher.ENCRYPT_MODE, key)
                cipher.updateAAD(aad)
                val iv = cipher.iv
                if (iv.size != IV) return@runCatching false
                val sealed = MAGIC + iv + cipher.doFinal(plain)
                val out = atomic.startWrite()
                try {
                    out.write(sealed)
                    atomic.finishWrite(out)
                } catch (e: Exception) {
                    atomic.failWrite(out)
                    throw e
                }
                readLocked() == value
            }.getOrDefault(false)
        } finally { plain.fill(0) }
    }

    override fun clear(): Boolean = synchronized(lock) {
        val keyGone = runCatching {
            val store = store()
            if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
            !store.containsAlias(ALIAS)
        }.getOrDefault(false)
        val filesGone = runCatching { atomic.delete(); !hasRecordLocked() }.getOrDefault(false)
        keyGone && filesGone
    }

    override fun newSecret(): String {
        val bytes = ByteArray(32)
        return try { SecureRandom().nextBytes(bytes); Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP) }
        finally { bytes.fill(0) }
    }
    override fun newId(): String = UUID.randomUUID().toString()
    override fun fingerprint(secret: String): String {
        val raw = secret.toByteArray(Charsets.UTF_8)
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(raw)
            buildString(64) { for (b in digest) { val x = b.toInt() and 255; append(HEX[x ushr 4]); append(HEX[x and 15]) } }
        } finally { raw.fill(0) }
    }

    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun existingKey(): SecretKey? = store().getKey(ALIAS, null) as? SecretKey
    private fun keyForWrite(): SecretKey? {
        val old = store()
        if (old.containsAlias(ALIAS)) return old.getKey(ALIAS, null) as? SecretKey
        if (hasRecordLocked()) return null
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256).build())
        }.generateKey()
    }
    private companion object {
        val lock = Any()
        const val FILE = "assistant-installation-v1.bin"
        const val ALIAS = "personalka-assistant-installation-v1"
        const val AES = "AES/GCM/NoPadding"
        const val IV = 12
        const val TAG = 16
        const val MAX_PLAIN = 4096
        val MAGIC = byteArrayOf(0x50, 0x4b, 0x41, 0x01)
        val MAX_SEALED = MAGIC.size + IV + TAG + MAX_PLAIN
        const val HEX = "0123456789abcdef"
    }
}
