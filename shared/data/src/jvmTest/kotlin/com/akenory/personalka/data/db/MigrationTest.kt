package com.akenory.personalka.data.db

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.akenory.personalka.data.db.entity.ClientAlias1cEntity
import com.akenory.personalka.data.db.entity.CompetitionEntity
import com.akenory.personalka.data.db.entity.CompetitionEntryEntity
import com.akenory.personalka.data.db.entity.CompetitionStartEntity
import com.akenory.personalka.data.money.pay
import com.akenory.personalka.data.money.scheme
import com.akenory.personalka.domain.model.Owner
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.SwimStyle
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/**
 * Переходы базы со старых версий: файл версии 1 (до шага 1.13в), 2 (до «За кого» у дежурства), 3 (до очереди
 * изменений), 4 (до таблиц денег, шаг 3.1), 5 (до отметок «Рассчитались», шаг 3.8) и 6 (до «Предупредить
 * об отпуске», шаг 3.12) — как на телефоне
 * до новой сборки — открываются нынешней версией без потерь. Таблицы старой версии строятся по её схеме
 * из `shared/data/schemas`, которую когда-то записал Room ([createVersion]).
 */
class MigrationTest {

    @Test
    fun version1GetsPlaceColorsAndTypeShades(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v1", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 1)
                // Места — в порядке тренера: ДБ первым, своё место «Ул» — третьим.
                raw.exec(place("p1", "ДБ", "Детский бассейн", sort = 0))
                raw.exec(place("p2", "ББ", "Большой бассейн", sort = 1))
                raw.exec(place("p3", "Ул", "Улица", sort = 2))
                raw.exec(type("t1", "ПТ", "PERSONAL", "blue"))
                raw.exec(type("t2", "Мини-группа", "GROUP", "lime"))
                raw.exec(type("t3", "Группа", "GROUP", "green"))
                raw.exec(type("t4", "Аквааэробика", "GROUP", "sky"))
                raw.exec(type("t5", "Тройка", "OTHER", "brown"))
            }

            val db = personalkaDatabase(path)
            try {
                val places = db.referenceDao().locations()
                assertEquals(listOf("ДБ" to "pink", "ББ" to "blue", "Ул" to "red"), places.map { it.shortName to it.color })
                assertEquals("Детский бассейн", places.first().name, "Остальное в месте не тронуто")

                val shades = db.referenceDao().trainingTypes().associate { it.name to it.shade }
                assertEquals(mapOf("ПТ" to 1, "Мини-группа" to 3, "Группа" to 4, "Аквааэробика" to 4, "Тройка" to 2), shades)
            } finally {
                db.close()
            }

            BundledSQLiteDriver().open(path).useConnection { raw ->
                assertEquals(PersonalkaDatabase.VERSION.toLong(), raw.long("PRAGMA user_version"))
                assertEquals(0L, raw.long("SELECT COUNT(*) FROM pragma_table_info('training_type') WHERE name = 'color'"), "Цвет вида удалён")
            }
        } finally {
            listOf("", "-wal", "-shm", "-journal").forEach { File(path + it).delete() }
        }
    }

    @Test
    fun version2KeepsDutiesWithoutCoverFor(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v2", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 2)
                raw.exec(
                    "INSERT INTO training (id, typeId, locationId, start, durationMin, seriesId, seriesDetached, groupId, status, plan, fact, " +
                        "owner, ownerColleagueId, conductedBy, colleagueId, splitHalf, cancelReason, overRestriction, planCarriedFromId, " +
                        "planCarriedText, doneAt, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('d1', 't1', 'p1', '2026-10-20T11:00', 240, NULL, 0, NULL, 'PLANNED', NULL, NULL, " +
                        "'SELF', NULL, 'SELF', NULL, 0, NULL, 0, NULL, NULL, NULL, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val duty = db.trainingDao().training("d1")!!
                assertEquals(240, duty.durationMin, "Дежурство не тронуто")
                assertNull(duty.coverFor, "Прежние дежурства — свои")
                db.trainingDao().upsertTraining(duty.copy(coverFor = "Александра"))
                assertEquals("Александра", db.trainingDao().training("d1")!!.coverFor)
            } finally {
                db.close()
            }

            BundledSQLiteDriver().open(path).useConnection { raw ->
                assertEquals(PersonalkaDatabase.VERSION.toLong(), raw.long("PRAGMA user_version"))
            }
        } finally {
            listOf("", "-wal", "-shm", "-journal").forEach { File(path + it).delete() }
        }
    }

    @Test
    fun version3GetsAnEmptyQueueThatFillsWithEdits(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v3", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 3)
                raw.exec(place("p1", "ББ", "Большой бассейн", sort = 0).replace("archived, ", "archived, color, ").replace("0, 'c1'", "0, 'blue', 'c1'"))
            }

            val db = personalkaDatabase(path)
            try {
                assertEquals(0, db.syncDao().pending(), "Прежние записи в очередь не ложатся: отправлять некуда")
                val place = db.referenceDao().locations().single()
                db.referenceDao().upsertLocation(place.copy(name = "Большой", sync = place.sync.touched(2)))
                assertEquals(1, db.syncDao().pending(), "Правка после перехода — в очереди")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version4KeepsEverythingAndGetsMoneyTables(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v4", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База этапов 1–2: место, тип, ставка, клиент, тренировка с участием, дневник и правка в очереди.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 4)
                raw.exec(place("p1", "ББ", "Большой бассейн", sort = 0).replace("archived, ", "archived, color, ").replace("0, 'c1'", "0, 'blue', 'c1'"))
                raw.exec(
                    "INSERT INTO training_type (id, name, shortName, kind, shade, defaultDurationMin, maxClients, payUnit, countsTowardPt, " +
                        "tierDependent, diaryPlan, diaryFact, diaryBehavior, splitFallbackTypeId, archived, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('t1', 'Персональная', 'ПТ', 'PERSONAL', 1, 50, 1, 'PER_SESSION', 1, 1, 1, 1, 1, NULL, 0, 'c1', 1, 1, 1, NULL)",
                )
                raw.exec(
                    "INSERT INTO rate_version (id, typeId, locationId, validFrom, amountT1, amountT2, amountT3, sptCloseBonus, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('r1', 't1', 'p1', '2026-01-01', 92000, 96000, 100000, NULL, 'c1', 1, 1, 1, NULL)",
                )
                raw.exec(
                    "INSERT INTO training (id, typeId, locationId, start, durationMin, seriesId, seriesDetached, groupId, status, plan, fact, " +
                        "owner, ownerColleagueId, conductedBy, colleagueId, splitHalf, cancelReason, overRestriction, planCarriedFromId, " +
                        "planCarriedText, doneAt, coverFor, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('x1', 't1', 'p1', '2026-10-20T17:00', 50, NULL, 0, NULL, 'DONE', 'Кроль 4×25', 'Проплыл', " +
                        "'SELF', NULL, 'SELF', NULL, 0, NULL, 0, NULL, NULL, 2, NULL, 'c1', 1, 2, 2, NULL)",
                )
                raw.exec("INSERT INTO sync_outbox (entity, rowId, updatedAt) VALUES ('training', 'x1', 2)")
            }

            val db = personalkaDatabase(path)
            try {
                val rate = db.referenceDao().rateVersions("t1").single()
                assertEquals(listOf(92000L, 96000L, 100000L), listOf(rate.amountT1, rate.amountT2, rate.amountT3), "Ставка не тронута")
                assertNull(rate.clubService, "Прежние ставки — свои, без услуги сетки")
                val training = db.trainingDao().training("x1")!!
                assertEquals("Кроль 4×25" to "Проплыл", training.plan to training.fact, "Дневник не тронут")
                assertEquals(1, db.syncDao().pending(), "Очередь изменений не потеряна")
                assertEquals("Большой бассейн", db.referenceDao().locations().single().name)

                val money = db.moneyDao()
                assertTrue(money.colleagues().isEmpty() && money.monthRecords().isEmpty() && money.archivedMonths().isEmpty(), "Новые таблицы пустые")
                money.upsertColleague(Samples.colleague("Лена"))
                assertEquals(2, db.syncDao().pending(), "Новые таблицы пишут в очередь изменений")
            } finally {
                db.close()
            }

            BundledSQLiteDriver().open(path).useConnection { raw ->
                assertEquals(PersonalkaDatabase.VERSION.toLong(), raw.long("PRAGMA user_version"))
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version5KeepsMoneyAndGetsSettlements(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v5", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.1–3.7: коллега и доплата месяца.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 5)
                raw.exec(
                    "INSERT INTO colleague (id, name, linkedCoachId, archived, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('lena', 'Лена', NULL, 0, 'c1', 1, 1, 1, NULL)",
                )
                raw.exec(
                    "INSERT INTO month_adjustment (id, month, amount, comment, inClubAccrual, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('a1', '2026-10', 120000, 'Соревнования', 1, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val money = db.moneyDao()
                assertEquals("Лена", money.colleague("lena")!!.name, "Коллега не тронут")
                assertEquals(120000L, money.adjustments(YearMonth(2026, 10)).single().amount, "Доплата не тронута")
                assertNull(money.settlement(YearMonth(2026, 10), "lena"), "Отметок «Рассчитались» ещё нет")
                money.upsertSettlement(Samples.settlement("lena", 88358))
                assertEquals(88358L, money.settlement(YearMonth(2026, 10), "lena")!!.amount)
                assertEquals(1, db.syncDao().pending(), "Новая таблица пишет в очередь изменений")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version6KeepsSettlementsAndGetsVacationNotices(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v6", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.8–3.9: отметка «Рассчитались».
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 6)
                raw.exec(
                    "INSERT INTO colleague_settlement (id, month, colleagueId, amount, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('s1', '2026-10', 'lena', 88358, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                assertEquals(88358L, db.moneyDao().settlement(YearMonth(2026, 10), "lena")!!.amount, "Отметка не тронута")
                val schedule = db.scheduleDao()
                val today = LocalDate(2026, 10, 26)
                assertEquals(emptyList(), schedule.observeOpenVacationNotices(today).first(), "Предупреждать ещё некого")
                schedule.upsertVacationNotice(Samples.vacationNotice("orlova", LocalDate(2026, 11, 2), LocalDate(2026, 11, 8)))
                assertEquals(listOf(LocalDate(2026, 11, 3)), schedule.observeOpenVacationNotices(today).first().single().dates)
                assertEquals(1, db.syncDao().pending(), "Новая таблица пишет в очередь изменений")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version7KeepsMonthAndGetsDutyCheck(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v7", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.8–3.12: октябрь сверен, план задан.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 7)
                raw.exec(
                    "INSERT INTO month_record (id, month, planAmount, advanceActual, closed, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('m1', '2026-10', 21000000, NULL, 1, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val money = db.moneyDao()
                val record = money.monthRecord(YearMonth(2026, 10))!!
                assertEquals(21000000L to true, record.planAmount to record.closed, "План и «Месяц сверен» не тронуты")
                assertNull(record.dutiesCheckedMin, "Дежурства прежних месяцев не сверены")
                money.upsertMonthRecord(record.copy(dutiesCheckedMin = 1440))
                assertEquals(1440, money.monthRecord(YearMonth(2026, 10))!!.dutiesCheckedMin)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version8KeepsTypesAndGetsDutyColor(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v8", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.9в–3.9д: дежурство красится цветом места.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 8)
                raw.exec(
                    "INSERT INTO training_type (id, name, shortName, kind, shade, defaultDurationMin, maxClients, payUnit, countsTowardPt, " +
                        "tierDependent, diaryPlan, diaryFact, diaryBehavior, splitFallbackTypeId, archived, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('t1', 'Дежурство', 'Деж', 'DUTY', 1, 240, 0, 'PER_HOUR', 0, 0, 0, 0, 0, NULL, 0, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val reference = db.referenceDao()
                val duty = reference.trainingType("t1")!!
                assertEquals("Дежурство" to 240, duty.name to duty.defaultDurationMin, "Вид не тронут")
                assertNull(duty.dutyColor, "У прежнего дежурства своего цвета нет — цвет места")
                reference.upsertTrainingType(duty.copy(dutyColor = "slate"))
                assertEquals("slate", reference.trainingType("t1")!!.dutyColor)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version9KeepsClientsAndGetsDismissed(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v9", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.9е–3.9м: убрать из «Не записаны дальше» можно было только в архив.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 9)
                raw.exec(
                    "INSERT INTO client (id, lastName, firstName, middleName, birthDate, isAdult, sex, contactName, contactPhone, mediaUrl, " +
                        "privateNote, name1c, cabinetEnabled, consentAt, consentSource, followupContactedAt, followupPausedUntil, followupPauseNote, " +
                        "pendingPlan, status, source, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('k1', 'Белова', 'Аня', NULL, NULL, 0, NULL, NULL, NULL, NULL, NULL, NULL, 0, NULL, NULL, " +
                        "NULL, '2026-11-01', 'отпуск', NULL, 'ACTIVE', 'MANUAL', 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val clients = db.clientDao()
                val client = clients.client("k1")!!
                assertEquals("Белова" to "отпуск", client.lastName to client.followupPauseNote, "Клиент не тронут")
                assertNull(client.followupDismissedAt, "Прежнего клиента из списка не убирали")
                clients.upsertClient(client.copy(followupDismissedAt = 5L))
                assertEquals(5L, clients.client("k1")!!.followupDismissedAt)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version10KeepsClientsAndGetsReport1c(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v10", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.9н–4.2: сверки с 1С ещё нет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 10)
                raw.exec(
                    "INSERT INTO client (id, lastName, firstName, middleName, birthDate, isAdult, sex, contactName, contactPhone, mediaUrl, " +
                        "privateNote, name1c, cabinetEnabled, consentAt, consentSource, followupContactedAt, followupPausedUntil, followupPauseNote, " +
                        "pendingPlan, status, source, followupDismissedAt, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('k1', 'Белова', 'Аня', NULL, NULL, 0, NULL, NULL, NULL, NULL, NULL, NULL, 0, NULL, NULL, " +
                        "NULL, NULL, NULL, NULL, 'ACTIVE', 'MANUAL', NULL, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                assertEquals("Белова", db.clientDao().client("k1")!!.lastName, "Клиент не тронут")
                val report = db.report1cDao()
                assertTrue(report.services().isEmpty() && report.aliases().isEmpty(), "Услуг и имён 1С ещё нет")
                report.upsertAlias(ClientAlias1cEntity("a1", SyncFields.new("c1", 1), "белова аня", "k1"))
                assertEquals("k1", report.aliases().single().clientId)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version11KeepsGroupMembersAndGetsKeeps(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v11", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 4.2а–3.9т: состав групп без «Оставить».
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 11)
                raw.exec(
                    "INSERT INTO group_member (id, groupId, clientId, fromDate, toDate, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('m1', 'g1', 'k1', '2026-09-01', NULL, 'c1', 1, 1, 1, NULL), " +
                        "('m2', 'g1', 'k2', '2026-09-01', '2026-10-15', 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val members = db.clientDao().membersOf("g1").sortedBy { it.id }
                assertEquals(listOf("k1" to null, "k2" to LocalDate(2026, 10, 15)), members.map { it.clientId to it.toDate }, "Состав не тронут")
                assertEquals(listOf(0, 0), members.map { it.absenceKeeps }, "Прежних ни разу не оставляли")
                assertNull(members.first().absenceKeptOn)
                db.clientDao().upsertGroupMember(members.first().copy(absenceKeptOn = LocalDate(2026, 10, 27), absenceKeeps = 1))
                assertEquals(1, db.clientDao().groupMember("m1")!!.absenceKeeps)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version12KeepsWaitEntriesAndGetsRemindFrom(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v12", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.9у–3.9ф: у листа ожидания нет «Напомнить с».
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 12)
                raw.exec(
                    "INSERT INTO wait_entry (id, clientId, wantsSeries, wantsOneOff, days, timeRanges, locationId, typeId, until, note, contactedAt, " +
                        "matchOneOff, matchSlot, matchDate, status, closedAt, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('w1', 'k1', 1, 0, '', '', NULL, 't1', NULL, 'вт, чт на 8', NULL, 0, NULL, NULL, 'WAITING', NULL, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val clients = db.clientDao()
                val entry = clients.waitEntry("w1")!!
                assertEquals("вт, чт на 8", entry.note, "Запись не тронута")
                assertNull(entry.remindFrom, "Прежние записи — без дня: ждут, как раньше")
                assertFalse(entry.hideUntilRemind)
                clients.upsertWaitEntry(entry.copy(remindFrom = LocalDate(2026, 11, 10), hideUntilRemind = true))
                assertEquals(LocalDate(2026, 11, 10), clients.waitEntry("w1")!!.remindFrom)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version13KeepsSettingsAndGetsReliabilityOn(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v13", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.9х–3.14: выключателя надёжности нет, а сама она уже видна.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 13)
                raw.exec(
                    "INSERT INTO coach_settings (id, cancelNoticeMinutes, diaryEnabled, digestEnabled, digestTime, instantDiary, instantGroup, " +
                        "followupEnabled, followupDays, cabinetsEnabled, coCoachingEnabled, workDayStart, workDayEnd, dragStepMinutes, " +
                        "seriesHorizonWeeks, upcomingInCard, autoDonePersonal, weekViewDays, backupFolderUri, backupFrequency, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('s1', 90, 1, 1, '21:00', 0, 0, 1, 14, 0, 0, '07:00', '23:00', 15, 8, 4, 1, 3, NULL, 'DAILY', 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val settings = db.coachDao().observeSettings().first()!!
                assertEquals(90, settings.cancelNoticeMinutes, "Настройки не тронуты")
                assertTrue(settings.reliabilityEnabled, "У прежних надёжность включена")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version14KeepsParticipationsUnconfirmed(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v14", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.14а–3.15а: «Придёт» у участия ещё нет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 14)
                raw.exec(
                    "INSERT INTO participation (id, trainingId, clientId, status, behavior, cancelReason, notifiedAt, chargeOverridden, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('p1', 't1', 'k1', 'EXPECTED', NULL, NULL, NULL, 0, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val p = db.trainingDao().participation("p1")!!
                assertEquals("k1", p.clientId, "Участие не тронуто")
                assertNull(p.confirmedStart, "Никто ещё не подтверждал приход")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version15KeepsGroupsAndChildrenAreMine(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v15", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 3.16–5.3к: «Каждый своих» ещё нет — чей ребёнок, не хранится.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 15)
                raw.exec(
                    "INSERT INTO group_member (id, groupId, clientId, fromDate, toDate, absenceKeptOn, absenceKeeps, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('m1', 'g1', 'k1', '2026-09-01', NULL, NULL, 0, 'c1', 1, 1, 1, NULL)",
                )
                raw.exec(
                    "INSERT INTO participation (id, trainingId, clientId, status, behavior, cancelReason, notifiedAt, chargeOverridden, confirmedStart, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('p1', 't1', 'k1', 'ATTENDED', NULL, NULL, NULL, 0, NULL, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val member = db.clientDao().groupMember("m1")!!
                assertEquals("k1", member.clientId, "Состав не тронут")
                assertEquals(Owner.SELF, member.coach, "Прежние дети в группе — мои")
                val p = db.trainingDao().participation("p1")!!
                assertEquals(ParticipationStatus.ATTENDED, p.status, "Участие не тронуто")
                assertEquals(Owner.SELF, p.coach, "Прежние участия — мои")
                db.clientDao().upsertGroupMember(member.copy(coach = Owner.COLLEAGUE))
                assertEquals(Owner.COLLEAGUE, db.clientDao().groupMember("m1")!!.coach, "Ребёнка коллеги можно отметить")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version16TypesArePaidThroughClub(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v16", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 5.3л–5.3р: оплаты напрямую ещё нет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 16)
                raw.exec(
                    "INSERT INTO training_type (id, name, shortName, kind, shade, defaultDurationMin, maxClients, payUnit, countsTowardPt, " +
                        "tierDependent, diaryPlan, diaryFact, diaryBehavior, splitFallbackTypeId, archived, dutyColor, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('t1', 'Персональная', 'ПТ', 'PERSONAL', 1, 50, 1, 'PER_SESSION', 1, 1, 1, 1, 1, NULL, 0, NULL, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val type = db.referenceDao().trainingType("t1")!!
                assertEquals("ПТ", type.shortName, "Вид не тронут")
                assertFalse(type.paidDirect, "Прежние виды — через кассу клуба")
                db.referenceDao().upsertTrainingType(type.copy(paidDirect = true))
                assertTrue(db.referenceDao().trainingType("t1")!!.paidDirect)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version18KeepsReconciliationsNotReviewed(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v18", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 5.3ч–5.3ы: «Разобрано» у сверки с 1С нет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 18)
                raw.exec(
                    "INSERT INTO reconciliation (id, fileName, periodFrom, periodTo, generatedAt, coachName1c, rowsTotal, matched, checkedUntil, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('r1', 'report.pdf', '2026-10-01', '2026-10-25', NULL, NULL, 10, 8, '2026-10-25T10:00', 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val rec = db.report1cDao().reconciliation("r1")!!
                assertEquals(8, rec.matched, "Сверка на месте")
                assertNull(rec.reviewedAt, "Не разобрана — расхождения на «Главной», как были")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version17HidesGroupDiaryInCabinets(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v17", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 5.3с–5.3ц: выключателя «Дневник групп в кабинете» нет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 17)
                raw.exec(
                    "INSERT INTO coach_settings (id, cancelNoticeMinutes, diaryEnabled, digestEnabled, digestTime, instantDiary, instantGroup, " +
                        "followupEnabled, followupDays, cabinetsEnabled, coCoachingEnabled, reliabilityEnabled, workDayStart, workDayEnd, dragStepMinutes, " +
                        "seriesHorizonWeeks, upcomingInCard, autoDonePersonal, weekViewDays, backupFolderUri, backupFrequency, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('s1', 90, 1, 1, '21:00', 0, 0, 1, 14, 1, 0, 1, '07:00', '23:00', 15, 8, 4, 1, 3, NULL, 'DAILY', 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val settings = db.coachDao().observeSettings().first()!!
                assertTrue(settings.cabinetsEnabled, "Настройки не тронуты")
                assertFalse(settings.cabinetGroupDiary, "План и факт групп в кабинете выключены")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version20RestrictionsStayRestrictions(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v20", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 5.10в–5.10г: личных дел и графика нет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 20)
                raw.exec(
                    "INSERT INTO schedule_block (id, scope, locationId, reason, weekdays, date, startTime, endTime, validFrom, validTo, skipDates, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('b1', 'COACH', '*', 'Групповая', '', '2026-10-20', '17:00', '18:00', '2026-10-20', NULL, '', 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val block = db.scheduleDao().block("b1")!!
                assertEquals("Групповая", block.reason, "Запрет не тронут")
                assertEquals(com.akenory.personalka.domain.restriction.BlockKind.RESTRICTION, block.kind)
                assertTrue(block.blocksTrainings)
                assertEquals(0, block.travelMinutes)
                assertEquals(null, block.notifyMinutes)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version19TypesStayInForecast(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v19", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 5.3э–5.10б: отметки «В прогнозе» у типа нет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 19)
                raw.exec(
                    "INSERT INTO training_type (id, name, shortName, kind, shade, defaultDurationMin, maxClients, payUnit, countsTowardPt, " +
                        "tierDependent, diaryPlan, diaryFact, diaryBehavior, splitFallbackTypeId, archived, dutyColor, paidDirect, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('t1', 'Группа', 'Гр', 'GROUP', 1, 45, NULL, 'PER_CLIENT', 0, 0, 1, 1, 0, NULL, 0, NULL, 0, 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val type = db.referenceDao().trainingType("t1")!!
                assertEquals("Гр", type.shortName, "Вид не тронут")
                assertTrue(type.inForecast, "Прежние виды — в прогнозе, как было")
                db.referenceDao().upsertTrainingType(type.copy(inForecast = false))
                assertFalse(db.referenceDao().trainingType("t1")!!.inForecast)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version21PlacesKeepColorAndGetAutoGradient(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v21", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шагов 5.10д–5.12е: у места один цвет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 21)
                raw.exec(
                    "INSERT INTO location (id, scope, name, shortName, sort, archived, color, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('p1', 'COACH', 'Большой бассейн', 'ББ', 0, 0, 'blue', 'c1', 1, 1, 1, NULL)",
                )
            }

            val db = personalkaDatabase(path)
            try {
                val place = db.referenceDao().location("p1")!!
                assertEquals("blue", place.color, "Цвет места не тронут")
                assertEquals("", place.color2, "Второго цвета нет — переход подбирается по прежнему")
                assertEquals("blue" to "teal", com.akenory.personalka.domain.reference.ReferenceRules.gradient(place.color, place.color2), "Синий — «Лагуна»")
                db.referenceDao().upsertLocation(place.copy(color2 = "violet"))
                assertEquals("violet", db.referenceDao().location("p1")!!.color2)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version22PersonalColorGetsAutoGradient(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v22", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.13: у личных дел один цвет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 22)
                raw.exec(
                    "INSERT INTO coach_settings (id, cancelNoticeMinutes, diaryEnabled, digestEnabled, digestTime, instantDiary, instantGroup, " +
                        "followupEnabled, followupDays, cabinetsEnabled, cabinetGroupDiary, coCoachingEnabled, reliabilityEnabled, workDayStart, " +
                        "workDayEnd, dragStepMinutes, seriesHorizonWeeks, upcomingInCard, autoDonePersonal, weekViewDays, backupFolderUri, " +
                        "backupFrequency, workSchedule, personalEnabled, personalColor, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('s1', 60, 0, 0, '21:00', 0, 0, 0, 30, 0, 0, 0, 1, '07:00', '23:00', 15, 8, 1, 1, 3, NULL, 'DAILY', NULL, 1, 'pink', " +
                        "'c1', 1, 1, 1, NULL)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val settings = db.coachDao().settings("c1")!!
                assertEquals("pink", settings.personalColor, "Цвет личных дел не тронут")
                assertEquals("", settings.personalColor2, "Второго цвета нет — переход подбирается")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version23DutyTypesGetAutoGradient(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v23", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.14: у своего цвета дежурства один цвет.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 23)
                raw.exec(
                    "INSERT INTO training_type (id, name, shortName, kind, shade, defaultDurationMin, maxClients, payUnit, countsTowardPt, " +
                        "tierDependent, diaryPlan, diaryFact, diaryBehavior, splitFallbackTypeId, archived, dutyColor, paidDirect, inForecast, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('t1', 'Дежурство', 'Деж', 'DUTY', 1, 60, NULL, 'PER_HOUR', 0, 0, 0, 0, 0, NULL, 0, 'green', 0, 1, 'c1', 1, 1, 1, NULL)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val type = db.referenceDao().trainingType("t1")!!
                assertEquals("green", type.dutyColor, "Свой цвет дежурства не тронут")
                assertEquals("", type.dutyColor2, "Второго цвета нет — переход подбирается")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version24AsksToConfirmBelow75AsBefore(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v24", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.16: порога «Уточнить, придёт ли» нет — спрашивали всегда ниже 75 %.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 24)
                raw.exec(
                    "INSERT INTO coach_settings (id, cancelNoticeMinutes, diaryEnabled, digestEnabled, digestTime, instantDiary, instantGroup, " +
                        "followupEnabled, followupDays, cabinetsEnabled, cabinetGroupDiary, coCoachingEnabled, reliabilityEnabled, workDayStart, " +
                        "workDayEnd, dragStepMinutes, seriesHorizonWeeks, upcomingInCard, autoDonePersonal, weekViewDays, backupFolderUri, " +
                        "backupFrequency, workSchedule, personalEnabled, personalColor, personalColor2, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('s1', 60, 0, 0, '21:00', 0, 0, 0, 30, 0, 0, 0, 1, '07:00', '23:00', 15, 8, 1, 1, 3, NULL, 'DAILY', NULL, 1, 'pink', '', " +
                        "'c1', 1, 1, 1, NULL)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val settings = db.coachDao().settings("c1")!!
                assertTrue(settings.confirmEnabled, "«Уточнить, придёт ли» включено, как было")
                assertEquals(75, settings.confirmBelow)
                assertEquals("pink", settings.personalColor, "Остальные настройки не тронуты")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version25GetsEmptyCompetitionTables(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v25", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.37: соревнований нет; результаты клиента остаются как были.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 25)
                raw.exec(
                    "INSERT INTO result (id, clientId, date, style, distanceM, poolM, timeCs, kind, eventName, note, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('r1', 'k1', '2026-10-10', 'FREESTYLE', 50, 50, 3812, 'TRAINING', NULL, NULL, 'c1', 1, 1, 1, NULL)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val dao = db.competitionDao()
                assertTrue(dao.observeCompetitions().first().isEmpty(), "Соревнований после перехода нет")
                assertEquals(listOf(3812), dao.observeResults().first().map { it.timeCs }, "Результаты не тронуты")
                dao.upsertCompetition(
                    CompetitionEntity("m1", SyncFields.new("c1", 2), "Кубок города", LocalDate(2026, 12, 12), 50, rules = "M 2010 2015"),
                )
                dao.upsertEntry(CompetitionEntryEntity("e1", SyncFields.new("c1", 2), "m1", "k1"))
                dao.upsertStart(CompetitionStartEntity("s1", SyncFields.new("c1", 2), "m1", "e1", "k1", SwimStyle.FREESTYLE, 50))
                assertEquals("M 2010 2015", dao.competition("m1")?.rules)
                assertEquals(1, dao.observeStarts().first().size)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version26DutiesStayByMinutesAndOffHome(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v26", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.38: дежурства оплачивались по минутам, строки на «Главной» не было.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 26)
                raw.exec(
                    "INSERT INTO coach_settings (id, cancelNoticeMinutes, diaryEnabled, digestEnabled, digestTime, instantDiary, instantGroup, " +
                        "followupEnabled, followupDays, cabinetsEnabled, cabinetGroupDiary, coCoachingEnabled, reliabilityEnabled, confirmEnabled, " +
                        "confirmBelow, workDayStart, workDayEnd, dragStepMinutes, seriesHorizonWeeks, upcomingInCard, autoDonePersonal, weekViewDays, " +
                        "backupFolderUri, backupFrequency, workSchedule, personalEnabled, personalColor, personalColor2, coachId, createdAt, updatedAt, " +
                        "version, deletedAt) " +
                        "VALUES ('s1', 60, 0, 0, '21:00', 0, 0, 0, 30, 0, 0, 1, 1, 1, 50, '07:00', '23:00', 15, 8, 1, 1, 3, NULL, 'DAILY', NULL, 1, " +
                        "'pink', '', 'c1', 1, 1, 1, NULL)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val settings = db.coachDao().settings("c1")!!
                assertFalse(settings.dutyRoundUp, "Дежурства — по минутам, как было")
                assertFalse(settings.dutyOnHome, "Строки дежурств на «Главной» нет, как было")
                assertEquals(50, settings.confirmBelow, "Остальные настройки не тронуты")
                assertTrue(settings.coCoachingEnabled)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version27KeepsGroupQuestionsAsBefore(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v27", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.44: «Не ходят 30 дней» спрашивали всегда, «ходят редко» (ниже 50 %) — только с надёжностью.
            // Два тренера: у одного надёжность включена, у другого выключена.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 27)
                for ((id, coach, reliability) in listOf(Triple("s1", "c1", 1), Triple("s2", "c2", 0))) {
                    raw.exec(
                        "INSERT INTO coach_settings (id, cancelNoticeMinutes, diaryEnabled, digestEnabled, digestTime, instantDiary, instantGroup, " +
                            "followupEnabled, followupDays, cabinetsEnabled, cabinetGroupDiary, coCoachingEnabled, dutyRoundUp, dutyOnHome, " +
                            "reliabilityEnabled, confirmEnabled, confirmBelow, workDayStart, workDayEnd, dragStepMinutes, seriesHorizonWeeks, " +
                            "upcomingInCard, autoDonePersonal, weekViewDays, backupFolderUri, backupFrequency, workSchedule, personalEnabled, " +
                            "personalColor, personalColor2, coachId, createdAt, updatedAt, version, deletedAt) " +
                            "VALUES ('$id', 60, 0, 0, '21:00', 0, 0, 0, 30, 0, 0, 1, 1, 0, $reliability, 1, 50, '07:00', '23:00', 15, 8, 1, 1, 3, " +
                            "NULL, 'DAILY', NULL, 1, 'pink', '', '$coach', 1, 1, 1, NULL)",
                    )
                }
            }
            val db = personalkaDatabase(path)
            try {
                val on = db.coachDao().settings("c1")!!
                assertTrue(on.groupAbsentEnabled, "«Не ходят в группу» включено, как было")
                assertEquals(30, on.groupAbsentDays)
                assertTrue(on.groupRareEnabled, "С надёжностью «ходят редко» спрашивали — спрашивают и дальше")
                assertEquals(50, on.groupRareBelow)
                assertTrue(on.dutyRoundUp, "Остальные настройки не тронуты")
                val off = db.coachDao().settings("c2")!!
                assertFalse(off.groupRareEnabled, "Без надёжности «ходят редко» не спрашивали — так и остаётся")
                assertTrue(off.groupAbsentEnabled)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version28RemindersMarkedFromUpdateDay(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v28", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.48: у напоминаний ни заметки, ни отметок.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 28)
                raw.exec(
                    "INSERT INTO coach_settings (id, cancelNoticeMinutes, diaryEnabled, digestEnabled, digestTime, instantDiary, instantGroup, " +
                        "followupEnabled, followupDays, cabinetsEnabled, cabinetGroupDiary, coCoachingEnabled, dutyRoundUp, dutyOnHome, " +
                        "reliabilityEnabled, confirmEnabled, confirmBelow, groupAbsentEnabled, groupAbsentDays, groupRareEnabled, groupRareBelow, " +
                        "workDayStart, workDayEnd, dragStepMinutes, seriesHorizonWeeks, " +
                        "upcomingInCard, autoDonePersonal, weekViewDays, backupFolderUri, backupFrequency, workSchedule, personalEnabled, " +
                        "personalColor, personalColor2, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('s1', 60, 0, 0, '21:00', 0, 0, 0, 30, 0, 0, 1, 1, 0, 1, 1, 50, 1, 30, 1, 50, '07:00', '23:00', 15, 8, 1, 1, 3, " +
                        "NULL, 'DAILY', NULL, 1, 'pink', '', 'c1', 1, 1, 1, NULL)",
                )
                raw.exec(
                    "INSERT INTO schedule_block (id, scope, locationId, reason, weekdays, date, startTime, endTime, validFrom, validTo, skipDates, " +
                        "kind, travelMinutes, blocksTrainings, monthly, notifyMinutes, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('r1', 'COACH', '*', 'Оплатить аренду', '1,2,3,4,5,6,7', NULL, '09:00', '09:15', '2026-11-01', NULL, '', " +
                        "'REMINDER', 0, 1, 0, 0, 'c1', 1, 1, 1, NULL)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val block = db.scheduleDao().block("r1")!!
                assertEquals("", block.note, "Заметки нет")
                assertTrue(block.doneDates.isEmpty(), "Отметок нет")
                val from = db.coachDao().settings("c1")!!.remindersMarkedFrom
                assertNotNull(from, "Неотмеченные — только с дня обновления, старые не высыпают списком")
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version29RatesKeepTheirTierAmounts(): Unit = runBlocking {
        val file = File.createTempFile("personalka-v29", ".db")
        file.delete()
        val path = file.absolutePath
        try {
            // База шага 5.49: суммы ступеней 1–3 у ставки и пороги ступеней 2 и 3.
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 29)
                raw.exec(
                    "INSERT INTO rate_version (id, typeId, locationId, validFrom, amountT1, amountT2, amountT3, sptCloseBonus, clubService, " +
                        "coachId, createdAt, updatedAt, version, deletedAt) VALUES " +
                        "('r1', 'pt', 'bb', '2026-01-01', 92000, 96000, 100000, NULL, NULL, 'c1', 1, 1, 1, NULL), " +
                        "('r2', 'spt', 'bb', '2026-01-01', 20000, NULL, NULL, 14000, NULL, 'c1', 1, 1, 1, NULL)",
                )
                raw.exec(
                    "INSERT INTO tier_scheme_version (id, validFrom, enabled, t2From, t3From, ptTypeIds, coachId, createdAt, updatedAt, version, deletedAt) " +
                        "VALUES ('t1', '2026-01-01', 1, 101, 151, 'pt,split', 'c1', 1, 1, 1, NULL)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val rates = db.referenceDao().allRateVersions().associateBy { it.id }
                val pt = rates.getValue("r1")
                assertNull(pt.bonuses, "Своей надбавки списком нет — она из сумм ступеней")
                assertFalse(pt.bonusFromTiers)
                val pay = pt.pay()
                assertEquals(listOf<Long?>(4000, 8000), pay.bonuses, "920 / 960 / 1 000 — своя надбавка +40, +80")
                assertEquals(100000, pay.amount(4), "Ступени 4 у прежней ставки нет — как ступень 3")
                assertEquals(emptyList(), rates.getValue("r2").pay().bonuses)
                assertEquals(14000, rates.getValue("r2").pay().sptCloseBonus)
                val scheme = db.referenceDao().tierSchemeVersions().single().scheme()
                assertEquals(listOf(101, 151), scheme.thresholds)
                assertEquals(emptyList(), scheme.bonuses)
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun version30KeepsQueueAndGetsNoProtectedTables(): Unit = runBlocking {
        val path = File.createTempFile("personalka-v30", ".db").also { it.delete() }.absolutePath
        try {
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 30)
                raw.exec("INSERT INTO sync_outbox (entity, rowId, updatedAt) VALUES ('training', 'waiting', 123)")
            }
            val db = personalkaDatabase(path)
            try {
                assertEquals(listOf("waiting" to 123L), db.syncDao().next(10).map { it.rowId to it.updatedAt })
            } finally {
                db.close()
            }
            BundledSQLiteDriver().open(path).useConnection { raw ->
                assertEquals(0L, raw.long("SELECT COUNT(*) FROM sqlite_master WHERE name LIKE 'sync_cas_%'"))
            }
        } finally {
            deleteDatabase(path)
        }
    }

    /** Телефон из проверочной сборки с включённым «защищённым режимом»: записи на месте, неотправленное — в обычной очереди. */
    @Test
    fun version31LeavesProtectedModeWithoutLosingUnsentEdits(): Unit = runBlocking {
        val path = File.createTempFile("personalka-v31", ".db").also { it.delete() }.absolutePath
        try {
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 31)
                for ((id, name, at) in listOf(Triple("k1", "Борис", 500), Triple("k2", "Пётр", 600), Triple("k3", "Иван", 700))) {
                    raw.exec("INSERT INTO client (id, lastName, firstName, isAdult, cabinetEnabled, status, source, coachId, createdAt, updatedAt, version) VALUES ('$id', 'Клёнов', '$name', 1, 1, 'ACTIVE', 'MANUAL', 'c1', 1, $at, 1)")
                }
                raw.exec("INSERT INTO sync_cas_mode (id, epoch) VALUES ('owner', 'e1')")
                raw.exec("CREATE TABLE sync_cas_receipt_ack (entity TEXT NOT NULL, rowId TEXT NOT NULL)")
                // k1 ждёт только в очереди режима, k2 — в обеих, k3 уже ушёл; строка «нет такой» — запись стёрта.
                for (id in listOf("k1", "k2", "gone")) {
                    raw.exec("INSERT INTO sync_cas_pending (entity, rowId, epoch, state) VALUES ('client', '$id', 'e1', 'PENDING')")
                }
                raw.exec("INSERT INTO sync_outbox (entity, rowId, updatedAt) VALUES ('client', 'k2', 601)")
                raw.exec(
                    "CREATE TRIGGER proof_cas_client_update AFTER UPDATE ON client BEGIN " +
                        "INSERT OR REPLACE INTO sync_cas_pending (entity, rowId, epoch, state) VALUES ('client', NEW.id, 'e1', 'PENDING'); END",
                )
            }
            val db = personalkaDatabase(path)
            try {
                assertEquals(setOf("k1" to 500L, "k2" to 601L), db.syncDao().next(10).map { it.rowId to it.updatedAt }.toSet())
                val k3 = db.clientDao().client("k3")!!
                assertEquals("Иван", k3.firstName)
                db.clientDao().upsertClient(k3.copy(firstName = "Ваня", sync = k3.sync.touched(800)))
                assertEquals(3, db.syncDao().pending(), "Правка после перехода пишется и встаёт в обычную очередь")
            } finally {
                db.close()
            }
            BundledSQLiteDriver().open(path).useConnection { raw ->
                assertEquals(0L, raw.long("SELECT COUNT(*) FROM sqlite_master WHERE sql LIKE '%sync_cas_%'"))
            }
        } finally {
            deleteDatabase(path)
        }
    }

    /** Шаг 5.42: «Сдать до» у соревнования — прежние остаются без срока, поле пишется и читается. */
    @Test
    fun version32GetsCollectDeadline(): Unit = runBlocking {
        val path = File.createTempFile("personalka-v32", ".db").also { it.delete() }.absolutePath
        try {
            BundledSQLiteDriver().open(path).useConnection { raw ->
                createVersion(raw, 32)
                raw.exec(
                    "INSERT INTO competition (id, name, date, poolM, place, rules, items, coachId, createdAt, updatedAt, version) " +
                        "VALUES ('s1', 'Кубок города', '2026-12-12', 50, 'Олимп', 'M 2010 2015', 'fee\tВзнос\t150000', 'c1', 1, 500, 1)",
                )
            }
            val db = personalkaDatabase(path)
            try {
                val row = db.competitionDao().competition("s1")!!
                assertEquals("Кубок города", row.name)
                assertEquals("fee\tВзнос\t150000", row.items)
                assertNull(row.dueDate)
                assertEquals(0, db.syncDao().pending(), "Переход сам ничего не отправляет")
                db.competitionDao().upsertCompetition(row.copy(dueDate = LocalDate(2026, 12, 4), sync = row.sync.touched(900)))
                assertEquals(LocalDate(2026, 12, 4), db.competitionDao().competition("s1")!!.dueDate)
                assertEquals(1, db.syncDao().pending())
            } finally {
                db.close()
            }
        } finally {
            deleteDatabase(path)
        }
    }

    @Test
    fun newDatabaseIsVersion33() {
        assertEquals(33, PersonalkaDatabase.VERSION)
        assertTrue((1..16).all { schemaFile(it).exists() }, "Схемы версий 1–16 хранятся: по ним строятся переходы")
    }
}
