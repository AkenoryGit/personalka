package com.akenory.personalka.data.sync

import androidx.room3.PooledConnection
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import com.akenory.personalka.data.db.PersonalkaDatabase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Многостраничная копия до завершения загрузки живёт во временной таблице единственного
 * пишущего соединения Room. Между запросами не держим транзакцию и не копим деревья JSON в куче.
 * В рабочую базу все страницы попадают вместе, поэтому появление тренера не прервёт загрузку.
 */
internal class RestoreBuffer(private val db: PersonalkaDatabase) {
    private var count = 0

    suspend fun append(page: JsonObject) {
        db.useWriterConnection { connection ->
            if (count == 0) {
                connection.dropBuffer()
                connection.usePrepared("CREATE TEMP TABLE restore_pages (body TEXT NOT NULL)") { it.step() }
            }
            connection.usePrepared("INSERT INTO temp.restore_pages VALUES (?)") {
                it.bindText(1, page.toString())
                it.step()
            }
            count++
        }
    }

    suspend fun commit(last: JsonObject, applyPage: suspend (PooledConnection, JsonObject) -> Unit) {
        db.useWriterConnection { connection ->
            connection.immediateTransaction {
                SyncOutbox.clearAll(this)
                // Room сериализует usePrepared: закрываем SELECT до записи строк страницы.
                for (id in 1..count) {
                    val body = usePrepared("SELECT body FROM temp.restore_pages WHERE rowid = ?") {
                        it.bindLong(1, id.toLong())
                        check(it.step())
                        it.getText(0)
                    }
                    applyPage(this, Json.parseToJsonElement(body).jsonObject)
                }
                applyPage(this, last)
            }
        }
    }

    suspend fun clear() {
        if (count == 0) return
        withContext(NonCancellable) {
            db.useWriterConnection { it.dropBuffer() }
            count = 0
        }
    }

    private suspend fun PooledConnection.dropBuffer() {
        usePrepared("DROP TABLE IF EXISTS temp.restore_pages") { it.step() }
    }
}
