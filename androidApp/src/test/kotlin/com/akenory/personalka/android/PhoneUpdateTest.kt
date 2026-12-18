package com.akenory.personalka.android

import com.akenory.personalka.domain.about.UpdateRules
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class PhoneUpdateTest {
    private val hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    private val apk = """{"browser_download_url":"${UpdateRules.APK_URL}","state":"uploaded","size":3,"digest":"sha256:$hash"}"""
    private val watch = apk.replace("personalka.apk", "personalka-watch.apk")
    private val release = """{"body":"Сборка 607 (версия 0.1.607)","assets":[$watch,$apk]}"""
    private val update = PhoneUpdate(607, 3, hash)

    @Test
    fun onlyNewerPhoneApk() {
        assertEquals(update, PhoneUpdate.available(606, release))
        assertNull(PhoneUpdate.available(607, release))
        assertNull(PhoneUpdate.available(608, release))
        assertNull(PhoneUpdate.available(606, release.replace(",$apk", "")))
        assertNull(PhoneUpdate.available(606, release.replace("github.com", "example.org")))
    }

    @Test
    fun offlineOrIncompleteReleaseIsSilent() {
        val invalid = listOf(
            null, "{", """{"message":"rate limit"}""",
            release.replace(hash, "bad"),
            release.replace("uploaded", "open"),
            release.replace("size", "missing"),
        )
        for (response in invalid) assertNull(PhoneUpdate.available(606, response))
    }

    @Test
    fun postponeOnlyThisVersionForOneDay() {
        val day = 86_400_000L
        assertTrue(update.postponed(607, 100, 100 + day - 1))
        assertFalse(update.postponed(607, 100, 100 + day))
        assertFalse(update.postponed(606, 100, 101))
        assertFalse(update.postponed(607, 100, 99))
    }

    @Test
    fun checksSizeAndShaBeforeInstall() = runBlocking {
        val output = ByteArrayOutputStream()
        var percent = 0
        update.copyVerified("abc".byteInputStream(), output) { percent = it }
        assertEquals("abc", output.toString())
        assertEquals(100, percent)
        for (invalid in listOf("ab", "abcd", "xyz")) {
            assertFailsWith<IllegalStateException> {
                update.copyVerified(invalid.byteInputStream(), ByteArrayOutputStream()) {}
            }
        }
    }
}
