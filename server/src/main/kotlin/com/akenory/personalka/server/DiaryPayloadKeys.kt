package com.akenory.personalka.server

import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributes
import java.nio.file.attribute.PosixFilePermission
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Versioned encrypted command payload. Fixture keys are not production credentials.
 * Future activation must explicitly supply protected file keys; no implicit persistent fallback. */
internal class DiaryPayloadKeys private constructor(
    private val active:String,keys:Map<String,ByteArray>,private val legacy:String?,val persistent:Boolean
){
    private val keys=keys.mapValues{(_,key)->key.copyOf()}
    private val random=SecureRandom()
    init{
        require(active in keys&&keys.size in 1..16&&keys.keys.all{it.matches(ID)}&&keys.values.all{it.size==32})
        require(legacy==null||legacy in keys)
    }
    class Sealed(val keyId:String,val nonce:ByteArray,val cipher:ByteArray){override fun toString()="DiaryPayload(redacted)"}
    fun canRead(keyId:String?)=(keyId?:legacy)?.let{it in keys}==true
    private fun aad(base:ByteArray,keyId:String?):ByteArray=if(keyId==null)base else base+("|key:"+keyId).toByteArray(Charsets.UTF_8)
    fun seal(base:ByteArray,plain:ByteArray):Sealed{
        val nonce=ByteArray(12).also(random::nextBytes)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(keys.getValue(active),"AES"),GCMParameterSpec(128,nonce));cipher.updateAAD(aad(base,active))
        return Sealed(active,nonce,cipher.doFinal(plain))
    }
    fun open(base:ByteArray,keyId:String?,nonce:ByteArray?,encrypted:ByteArray?):ByteArray=try{
        require(nonce?.size==12&&encrypted!=null)
        val key=keys.getValue(keyId?:requireNotNull(legacy))
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(key,"AES"),GCMParameterSpec(128,nonce));cipher.updateAAD(aad(base,keyId))
        cipher.doFinal(encrypted)
    }catch(_:Exception){error("encrypted diary payload unavailable")}
    companion object{
        private val ID=Regex("[A-Za-z0-9_-]{1,48}")
        fun fixture(key:ByteArray)=DiaryPayloadKeys("fixture-v1",mapOf("fixture-v1" to key),"fixture-v1",false)
        /** Strict POSIX service-owned mode, no symlink, bounded file. Never include a key/path/raw parsing exception in logs. */
        fun fromProtectedFile(file:Path):DiaryPayloadKeys=try{
            require(Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)&&Files.size(file) in 1..16384)
            val perms=Files.getPosixFilePermissions(file,LinkOption.NOFOLLOW_LINKS)
            require(PosixFilePermission.OWNER_READ in perms&&perms.all{it in setOf(PosixFilePermission.OWNER_READ,PosixFilePermission.OWNER_WRITE)})
            require(Files.getOwner(file,LinkOption.NOFOLLOW_LINKS).name==System.getProperty("user.name"))
            val before=Files.readAttributes(file,BasicFileAttributes::class.java,LinkOption.NOFOLLOW_LINKS).fileKey()
            val bytes=Files.newInputStream(file,StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS).use{it.readNBytes(16385)}
            require(bytes.size in 1..16384&&before==Files.readAttributes(file,BasicFileAttributes::class.java,LinkOption.NOFOLLOW_LINKS).fileKey())
            try{
                val obj=Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject
                require(obj.keys==setOf("active","keys")||obj.keys==setOf("active","keys","legacy"))
                val active=requireNotNull(obj["active"]?.jsonPrimitive?.contentOrNull)
                val legacy=obj["legacy"]?.jsonPrimitive?.contentOrNull
                val decoded=obj["keys"]!!.jsonObject.mapValues{(_,v)->Base64.getDecoder().decode(v.jsonPrimitive.content)}
                try{DiaryPayloadKeys(active,decoded,legacy,true)}finally{decoded.values.forEach{it.fill(0)}}
            }finally{bytes.fill(0)}
        }catch(_:Exception){error("protected diary key file unavailable or invalid")}
    }
}
