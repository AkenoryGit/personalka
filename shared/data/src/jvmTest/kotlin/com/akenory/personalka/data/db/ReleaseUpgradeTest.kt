package com.akenory.personalka.data.db

import androidx.sqlite.SQLITE_DATA_NULL
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.akenory.personalka.data.money.SalaryRepository
import com.akenory.personalka.domain.ClubTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Обновление выпущенной версии 0.1.647 (база версии 30) на настоящем файле её базы: `release-30.db.gz` записал код той
 * версии (`release-30.kt.txt`), данные придуманы и есть во всех таблицах. После обновления каждая запись и очередь на
 * отправку — те же до знака, а суммы месяцев — те же, что считала 0.1.647 (`release-30.txt`).
 *
 * Тот же файл ставит на виртуальный телефон `.github/scripts/upgrade-check.py`.
 */
class ReleaseUpgradeTest {
    private val now = LocalDateTime(2026, 12, 28, 15, 40)

    @Test
    fun release30KeepsEveryRowQueueAndAmount(): Unit = runBlocking {
        val path = File.createTempFile("personalka-release-30", ".db").absolutePath
        try {
            resource("/release-30.db.gz").let(::GZIPInputStream).use { from -> File(path).outputStream().use { from.copyTo(it) } }
            val before = BundledSQLiteDriver().open(path).useConnection { raw ->
                assertEquals(30L, raw.long("PRAGMA user_version"))
                raw.tables().associateWith { raw.table(it) }
            }
            val data = before.filterKeys { it != "sync_outbox" }
            assertTrue(data.values.all { it.isNotEmpty() }, "Пустые таблицы не проверить: ${data.filterValues { it.isEmpty() }.keys}")
            assertTrue(before.getValue("sync_outbox").size > 800, "Есть что отправлять")

            val db = personalkaDatabase(path)
            try {
                val expected = resource("/release-30.txt").bufferedReader().readLines().filter { it.isNotBlank() }
                assertEquals(expected, figures(db))
            } finally {
                db.close()
            }

            BundledSQLiteDriver().open(path).useConnection { raw ->
                assertEquals(PersonalkaDatabase.VERSION.toLong(), raw.long("PRAGMA user_version"))
                assertEquals("ok", raw.table("pragma_integrity_check()").single().values.single())
                for ((table, rows) in before) {
                    val after = raw.table(table)
                    assertEquals(rows.size, after.size, "Записей в $table")
                    // Новые столбцы пусты, прежние — те же.
                    rows.zip(after).forEach { (was, now) -> assertEquals(was, now.filterKeys { it in was }, table) }
                }
            }
        } finally {
            listOf("", "-wal", "-shm", "-journal", ".lck").forEach { File(path + it).delete() }
        }
    }

    /** Те же строки, что записала 0.1.647. */
    private suspend fun figures(db: PersonalkaDatabase): List<String> {
        val salary = SalaryRepository(db, clock = { ClubTime.toMillis(now) })
        return listOf(YearMonth(2026, 10), YearMonth(2026, 11), YearMonth(2026, 12), YearMonth(2027, 1)).map { month ->
            val data = salary.month(month, now.date).first()
            val v = data.view
            "$month: ${v.totals}; прогноз ${v.forecastPayout}; план ${v.plan}; отмен ${v.monthCancelled}; тренировок ${data.trainings.size}; " +
                "аванс ${v.advanceActual}; закрыт ${v.closed}; дежурства ${data.duties.rows.size}; доплаты ${data.adjustments.sumOf { it.amount }}"
        }
    }

    private fun resource(name: String) = checkNotNull(ReleaseUpgradeTest::class.java.getResourceAsStream(name)) { "Нет файла $name" }

    /** Таблицы с записями — без служебных таблиц Room и SQLite. */
    private fun SQLiteConnection.tables(): List<String> =
        table("(SELECT name FROM sqlite_master WHERE type = 'table')").mapNotNull { it["name"] }
            .filter { it != "room_master_table" && it != "android_metadata" && !it.startsWith("sqlite_") }

    /** Все строки [table] по порядку записи: столбец → значение текстом. */
    private fun SQLiteConnection.table(table: String): List<Map<String, String?>> {
        val statement = prepare("SELECT * FROM $table")
        try {
            val names = statement.getColumnNames()
            return buildList {
                while (statement.step()) {
                    add(names.withIndex().associate { (i, name) -> name to if (statement.getColumnType(i) == SQLITE_DATA_NULL) null else statement.getText(i) })
                }
            }
        } finally {
            statement.close()
        }
    }
}
