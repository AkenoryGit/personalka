package com.akenory.personalka.server

import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.util.Base64
import java.security.SecureRandom
import kotlin.test.*
import kotlinx.serialization.json.*

class DiaryPayloadKeysProofTest{
    @Test fun protectedFileRotationRetainsOldUnreadPayloadAndFailsClosedWithoutOldKey(){
        val file=Files.createTempFile("synthetic-diary-keys",".json",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
        val a=ByteArray(32).also{SecureRandom().nextBytes(it)};val b=ByteArray(32).also{SecureRandom().nextBytes(it)}
        fun encoded(k:ByteArray)=Base64.getEncoder().encodeToString(k)
        fun write(active:String,old:Boolean){Files.writeString(file,buildJsonObject{put("active",active);put("keys",buildJsonObject{if(old)put("old",encoded(a));put("new",encoded(b))})}.toString())}
        try{
            write("old",true)
            val first=DiaryPayloadKeys.fromProtectedFile(file);assertTrue(first.persistent)
            val aad="synthetic exact binding".toByteArray();val plain="fabricated diary".toByteArray()
            val sealed=first.seal(aad,plain)
            assertEquals("old",sealed.keyId);assertFalse(sealed.cipher.contentEquals(plain))
            write("new",true)
            val rotated=DiaryPayloadKeys.fromProtectedFile(file)
            assertTrue(rotated.canRead("old"));assertContentEquals(plain,rotated.open(aad,sealed.keyId,sealed.nonce,sealed.cipher))
            assertEquals("new",rotated.seal(aad,plain).keyId)
            assertFails{rotated.open(aad,"new",sealed.nonce,sealed.cipher)}
            write("new",false)
            val without=DiaryPayloadKeys.fromProtectedFile(file);assertFalse(without.canRead("old"));assertFails{without.open(aad,sealed.keyId,sealed.nonce,sealed.cipher)}
            Files.setPosixFilePermissions(file,PosixFilePermissions.fromString("rw-r--r--"))
            assertFails{DiaryPayloadKeys.fromProtectedFile(file)}
        }finally{a.fill(0);b.fill(0);Files.deleteIfExists(file)}
    }
}
