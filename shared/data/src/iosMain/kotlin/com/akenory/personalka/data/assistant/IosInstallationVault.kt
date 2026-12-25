package com.akenory.personalka.data.assistant

import com.akenory.personalka.data.backup.toByteArray
import com.akenory.personalka.data.backup.toNSData
import kotlinx.cinterop.*
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import platform.CoreCrypto.CC_SHA256
import platform.CoreFoundation.*
import platform.Foundation.*
import platform.Security.*

/** Passcode-protected, not backed up or synced. Foreground/unlocked pilot only; no fallback to weaker accessibility. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, ExperimentalEncodingApi::class)
class IosInstallationVault : InstallationVault {
    private companion object {
        const val SERVICE = "personalka-assistant-installation-v1"
        const val ACCOUNT = "credential"
        const val MARKER = "personalka-assistant-installation-v1"
        val LOCK=NSLock()
    }
    private inline fun <T> guarded(block: () -> T): T {
        LOCK.lock()
        return try { block() } finally { LOCK.unlock() }
    }
    private enum class MarkerState { ABSENT, READY, UNKNOWN }
    private val files get() = NSFileManager.defaultManager
    private fun root(): String? = files.URLForDirectory(NSApplicationSupportDirectory, NSUserDomainMask, null, true, null)?.path
    private fun markerPath(): String? = root()?.let { "$it/$MARKER" }
    private fun markerState(): MarkerState {
        val base = root() ?: return MarkerState.UNKNOWN
        val names = files.contentsOfDirectoryAtPath(base, null) ?: return MarkerState.UNKNOWN
        if (!names.contains(MARKER)) return MarkerState.ABSENT
        val url = NSURL.fileURLWithPath("$base/$MARKER")
        val dirKey=requireNotNull(NSURLIsDirectoryKey)
        val backupKey=requireNotNull(NSURLIsExcludedFromBackupKey)
        val values = url.resourceValuesForKeys(listOf(dirKey, backupKey), null) ?: return MarkerState.UNKNOWN
        fun yes(key: String) = when (val v = values[key]) { is NSNumber -> v.boolValue; is Boolean -> v; else -> false }
        return if (yes(dirKey) && yes(backupKey)) MarkerState.READY else MarkerState.UNKNOWN
    }
    private fun createMarker(): Boolean {
        val path = markerPath() ?: return false
        if (markerState() != MarkerState.ABSENT) return false
        if (!files.createDirectoryAtPath(path, false, null, null)) return false
        val url = NSURL.fileURLWithPath(path)
        return url.setResourceValue(NSNumber.numberWithBool(true), requireNotNull(NSURLIsExcludedFromBackupKey), null) && markerState() == MarkerState.READY
    }
    private fun query(includeSync: Boolean = false): CFMutableDictionaryRef {
        val dict = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)!!
        CFDictionaryAddValue(dict, kSecClass, kSecClassGenericPassword)
        val s = CFBridgingRetain(NSString.create(string = SERVICE))
        val a = CFBridgingRetain(NSString.create(string = ACCOUNT))
        CFDictionaryAddValue(dict, kSecAttrService, s)
        CFDictionaryAddValue(dict, kSecAttrAccount, a)
        CFRelease(s); CFRelease(a)
        CFDictionaryAddValue(dict, kSecAttrSynchronizable, if (includeSync) kSecAttrSynchronizableAny else kCFBooleanFalse)
        return dict
    }
    private class Read(val status: Int, val value: String?) { override fun toString() = "Read(redacted)" }
    private fun presence():Int {
        val dict=query(includeSync=true)
        return try{SecItemCopyMatching(dict,null)}finally{CFRelease(dict)}
    }
    private fun keychainRead(): Read = memScoped {
        val dict = query()
        CFDictionaryAddValue(dict, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(dict, kSecMatchLimit, kSecMatchLimitOne)
        val result = alloc<CFTypeRefVar>(); result.value = null
        val status = try { SecItemCopyMatching(dict, result.ptr) } finally { CFRelease(dict) }
        if (status != errSecSuccess) return@memScoped Read(status, null)
        val data = CFBridgingRelease(result.value) as? NSData
        val value = data?.let { runCatching { it.toByteArray().decodeToString(throwOnInvalidSequence = true) }.getOrNull() }
        Read(status, value)
    }
    private fun readUnlocked(): String? = if (markerState() == MarkerState.READY) keychainRead().value else null
    override fun read(): String? = guarded { runCatching{readUnlocked()}.getOrNull() }
    override fun hasRecord(): Boolean = guarded {
        runCatching{markerState() != MarkerState.ABSENT || presence() != errSecItemNotFound}.getOrDefault(true)
    }
    override fun write(value: String,expected:String?): Boolean = guarded {
        runCatching {
            val state = markerState()
            val old = keychainRead()
            val fresh = expected==null&&state == MarkerState.ABSENT && old.status == errSecItemNotFound && presence()==errSecItemNotFound
            val existing = expected!=null&&state == MarkerState.READY && old.status == errSecSuccess && old.value == expected
            if (!fresh && !existing) return@runCatching false
            val dict = query()
            val data = CFBridgingRetain(value.encodeToByteArray().toNSData())
            val status = try {
                if (fresh) {
                    CFDictionaryAddValue(dict, kSecValueData, data)
                    CFDictionaryAddValue(dict, kSecAttrAccessible, kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly)
                    SecItemAdd(dict, null)
                } else {
                    val attrs = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)!!
                    try {
                        CFDictionaryAddValue(attrs, kSecValueData, data)
                        CFDictionaryAddValue(attrs, kSecAttrAccessible, kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly)
                        SecItemUpdate(dict, attrs)
                    } finally { CFRelease(attrs) }
                }
            } finally { CFRelease(data); CFRelease(dict) }
            if (status != errSecSuccess) return@runCatching false
            if (fresh && !createMarker()) return@runCatching false
            readUnlocked() == value
        }.getOrDefault(false)
    }
    override fun clear(): Boolean = guarded {
        runCatching{
            val path = markerPath()
            if (path != null && markerState() != MarkerState.ABSENT) files.removeItemAtPath(path, null)
            val dict = query(includeSync = true)
            val status = try { SecItemDelete(dict) } finally { CFRelease(dict) }
            (status == errSecSuccess || status == errSecItemNotFound) &&
                markerState() == MarkerState.ABSENT && presence() == errSecItemNotFound
        }.getOrDefault(false)
    }
    override fun newId(): String = NSUUID().UUIDString.lowercase()
    override fun newSecret(): String {
        val bytes = ByteArray(32)
        try {
            val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, bytes.size.convert(), it.addressOf(0)) }
            check(status == errSecSuccess) { "Secure random unavailable" }
            return Base64.UrlSafe.encode(bytes).trimEnd('=')
        } finally { bytes.fill(0) }
    }
    override fun fingerprint(secret: String): String {
        require(secret.isNotEmpty())
        val input = secret.encodeToByteArray()
        val out = ByteArray(32)
        try {
            input.usePinned { src -> out.usePinned { dst ->
                check(CC_SHA256(src.addressOf(0), input.size.toUInt(), dst.addressOf(0).reinterpret<UByteVar>()) != null) { "Hash unavailable" }
            } }
            val hex = "0123456789abcdef"
            return buildString(64) { for (b in out) { val n = b.toInt() and 255; append(hex[n ushr 4]); append(hex[n and 15]) } }
        } finally { input.fill(0); out.fill(0) }
    }
}
