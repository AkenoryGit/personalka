package com.akenory.personalka.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akenory.personalka.data.assistant.AndroidInstallationVault
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore

@RunWith(AndroidJUnit4::class)
class InstallationVaultInstrumentedTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val file get() = File(context.noBackupFilesDir, "assistant-installation-v1.bin")
    private val marker get() = File(context.noBackupFilesDir, "assistant-vault-fixture-hash")
    private fun fixture(): AndroidInstallationVault {
        assertTrue("Only a newly created disposable synthetic emulator may run these destructive fixture tests",
            InstrumentationRegistry.getArguments().getString("isolated_fixture") == "yes" &&
            android.os.Build.FINGERPRINT.contains("generic"))
        return AndroidInstallationVault(context)
    }
    @Test fun roundTripCorruptionAndKeyLoss() {
        val v = fixture()
        assertFalse("Refusing to overwrite a preexisting vault", v.hasRecord())
        try {
            val secret = v.newSecret(); val id = v.newId()
            assertTrue("secure random secret format", secret.matches(Regex("[A-Za-z0-9_-]{43}")))
            assertTrue("canonical UUID", id.matches(Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")))
            assertTrue("distinct secrets", v.newSecret() != secret)
            assertTrue("wire fingerprint format", v.fingerprint(secret).matches(Regex("[0-9a-f]{64}")))
            val value = "synthetic-v1:$id:$secret"
            assertTrue("verified write", v.write(value,null))
            val original = file.readBytes()
            assertTrue("stored under no-backup", file.parentFile?.canonicalFile == context.noBackupFilesDir.canonicalFile)
            assertTrue("first readback", AndroidInstallationVault(context).read() == value)
            assertFalse("plaintext unexpectedly present", String(original, Charsets.ISO_8859_1).contains(secret))
            assertFalse(v.write("other",null));assertFalse(v.write("other","wrong expected"))
            assertTrue("second write", v.write(value,value)); assertFalse("provider IV should differ", original.contentEquals(file.readBytes()))
            val intact = file.readBytes()
            val tampered = intact.clone(); tampered[tampered.lastIndex] = (tampered.last().toInt() xor 1).toByte(); file.writeBytes(tampered)
            assertTrue("unreadable record remains present", v.hasRecord()); assertNull(v.read())
            assertFalse("must not overwrite corrupt binding", v.write("other",value));assertFalse(v.write("other",null)); assertTrue(v.hasRecord())
            file.writeBytes(intact)
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            ks.deleteEntry("personalka-assistant-installation-v1")
            assertTrue("restored ciphertext without key is present", v.hasRecord()); assertNull(v.read())
            assertFalse("must not regenerate missing key over ciphertext", v.write("other",value));assertFalse(v.write("other",null))
            assertTrue("explicit clear", v.clear()); assertFalse(v.hasRecord()); assertNull(v.read())
        } finally { assertTrue("fixture cleanup", v.clear()) }
    }
    @Test fun concurrentCompareAndSwap() {
        val v = fixture()
        assertFalse("Refusing to overwrite preexisting vault", v.hasRecord())
        val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
        try {
            fun race(expected: String?): String {
                val gate = java.util.concurrent.CountDownLatch(1)
                val a = "synthetic-v1:" + v.newId() + ":" + v.newSecret()
                val b = "synthetic-v1:" + v.newId() + ":" + v.newSecret()
                val one = pool.submit<Boolean> { gate.await(); AndroidInstallationVault(context).write(a, expected) }
                val two = pool.submit<Boolean> { gate.await(); AndroidInstallationVault(context).write(b, expected) }
                gate.countDown()
                val x = one.get(30, java.util.concurrent.TimeUnit.SECONDS)
                val y = two.get(30, java.util.concurrent.TimeUnit.SECONDS)
                assertTrue("Only one different record can win a CAS", x.xor(y))
                val winner = if (x) a else b
                assertTrue("Exact persisted CAS winner", v.read() == winner)
                return winner
            }
            val first = race(null)
            race(first)
        } finally { pool.shutdownNow(); assertTrue("fixture cleanup", v.clear()) }
    }
    @Test fun restartFixture() {
        val v = fixture()
        when (InstrumentationRegistry.getArguments().getString("stage")) {
            "seed" -> {
                assertFalse("Refusing to overwrite preexisting fixture", v.hasRecord())
                assertFalse(marker.exists())
                val value = "synthetic-v1:" + v.newId() + ":" + v.newSecret()
                try {
                    assertTrue(v.write(value,null)); assertTrue(v.read() == value)
                    marker.writeText(v.fingerprint(value))
                } catch (e: Throwable) { v.clear(); marker.delete(); throw e }
            }
            "read" -> try {
                assertTrue("record survived process exit", v.hasRecord())
                val value = v.read(); assertNotNull("vault survived process exit", value)
                assertTrue("exact opaque record survived restart", v.fingerprint(value!!) == marker.readText())
            } finally { assertTrue("fixture cleanup", v.clear()); marker.delete() }
            else -> fail("Explicit synthetic seed/read stage required")
        }
    }
}
