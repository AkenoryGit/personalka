package com.akenory.personalka.android

import com.akenory.personalka.domain.about.UpdateCheck
import com.akenory.personalka.domain.about.UpdateRules
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/** Релиз latest-build пересоздаётся при каждой публикации. Проверяем именно APK телефона. */
internal data class PhoneUpdate(val build: Int, val size: Long, val sha256: String) {
    fun postponed(lastBuild: Int, since: Long, now: Long): Boolean =
        build == lastBuild && now - since in 0 until 24 * 60 * 60 * 1000L

    /** При замене релиза в процессе загрузки ссылка останется прежней, но хеш уже не совпадёт. */
    suspend fun copyVerified(input: InputStream, output: OutputStream, progress: (Int) -> Unit) {
        val hash = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            check(total <= size)
            hash.update(buffer, 0, count)
            output.write(buffer, 0, count)
            progress((100 * total / size).toInt())
        }
        check(total == size && hash.digest().toHexString() == sha256)
    }

    companion object {
        fun available(current: Int, response: String?): PhoneUpdate? {
            if (response == null) return null
            return runCatching {
                val release = Json.parseToJsonElement(response).jsonObject
                val result = UpdateRules.check(current, release.getValue("body").jsonPrimitive.content)
                if (result !is UpdateCheck.Available) return null
                val asset = release.getValue("assets").jsonArray.map { it.jsonObject }.single {
                    it["browser_download_url"]?.jsonPrimitive?.content == UpdateRules.APK_URL
                }
                if (asset["state"]?.jsonPrimitive?.content != "uploaded") return null
                val size = asset.getValue("size").jsonPrimitive.long
                val digest = asset.getValue("digest").jsonPrimitive.content
                if (size !in 1..Int.MAX_VALUE.toLong() || !digest.matches(Regex("sha256:[0-9a-f]{64}"))) return null
                PhoneUpdate(result.build, size, digest.substringAfter(':'))
            }.getOrNull()
        }
    }
}
