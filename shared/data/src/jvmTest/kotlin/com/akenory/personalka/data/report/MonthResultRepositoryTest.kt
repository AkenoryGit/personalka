package com.akenory.personalka.data.report

import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.ResultEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.db.inMemoryPersonalkaDatabase
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.PaySchemeKind
import com.akenory.personalka.domain.model.ResultKind
import com.akenory.personalka.domain.model.SwimStyle
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.SalarySetupDraft
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.domain.reference.CoachName
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.reference.TypePresets
import com.akenory.personalka.domain.report.BusyDay
import com.akenory.personalka.domain.report.MonthResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Итог месяца из базы (ТЗ 5.22, шаг 5.55): тренировки, кто пришёл, рекорды и план одним ответом. */
class MonthResultRepositoryTest {
    private lateinit var db: PersonalkaDatabase
    private lateinit var settings: SettingsRepository
    private val now = 1_793_900_000_000L // начало ноября 2026
    private val today = LocalDate(2026, 11, 4)
    private val october = YearMonth(2026, 10)
    private var seq = 0

    @BeforeTest
    fun open() {
        db = inMemoryPersonalkaDatabase()
        settings = SettingsRepository(db) { now }
        runBlocking { settings.completeFirstRun(CoachName("Соколов", "Андрей", null), ReferenceRules.defaultPlaces, ReferenceRules.defaultTypes) }
    }

    @AfterTest
    fun close() {
        db.close()
    }

    private suspend fun typeId(short: String) = settings.types.first().single { it.shortName == short }.id

    private suspend fun placeId(short: String) = settings.places.first().single { it.shortName == short }.id

    private suspend fun sync() = SyncFields.new(db.coachDao().currentCoach()!!.id, now)

    /** Тренировка [day]; [who] — клиенты и пришли ли. */
    private suspend fun training(type: String, day: LocalDate, status: TrainingStatus, vararg who: Pair<String, ParticipationStatus>, minutes: Int = 50) {
        val id = "t${seq++}"
        db.trainingDao().upsertTraining(TrainingEntity(id, sync(), type, placeId("ББ"), LocalDateTime(day.year, day.month, day.day, 9 + seq % 8, 0), minutes, status = status))
        who.forEach { (client, p) -> db.trainingDao().upsertParticipation(ParticipationEntity("p$id$client", sync(), id, client, p)) }
    }

    private suspend fun result(client: String, date: LocalDate, cs: Int) =
        db.trainingDao().upsertResult(ResultEntity("r${seq++}", sync(), client, date, SwimStyle.FREESTYLE, 50, 25, cs, ResultKind.TRAINING))

    private fun d(day: Int, month: Int = 10) = LocalDate(2026, month, day)

    @Test
    fun octoberFromDatabase(): Unit = runBlocking {
        val pt = typeId("ПТ")
        val came = ParticipationStatus.ATTENDED
        settings.salary.finish(
            SalarySetupDraft(
                scheme = PaySchemeKind.FULL_OFFICIAL, advance = 0, schemeFrom = YearMonth(2026, 1),
                rates = mapOf(pt to mapOf(placeId("ББ") to RateAmounts(1_000_00, null))), tiers = TierDraft(true, 101, 151, setOf(pt)),
            ),
            d(1),
        )
        settings.months.savePlan(october, 2_000_00)
        // Выезд с оплатой напрямую: в кассе клуба его нет, а в итоге месяца он есть.
        val visit = settings.addType(TypePresets.of(TrainingKind.PERSONAL).copy(name = "Выезд", shortName = "Выезд", durationMin = 60, paidDirect = true))
        training(pt, d(3), TrainingStatus.DONE, "a" to came)
        training(pt, d(17), TrainingStatus.DONE, "a" to came)
        training(pt, d(17), TrainingStatus.DONE, "b" to came)
        training(visit, d(20), TrainingStatus.DONE, "c" to came, minutes = 60)
        // Не считаются: отмена, соседние месяцы и клиент, который не пришёл.
        training(pt, d(21), TrainingStatus.CANCELLED, "x" to ParticipationStatus.CANCELLED)
        training(pt, d(30, 9), TrainingStatus.DONE, "y" to came)
        training(pt, d(1, 11), TrainingStatus.DONE, "z" to came)
        result("a", d(20, 9), 4200)
        result("a", d(17), 4100)
        result("b", d(17), 3900)
        result("a", d(2, 11), 4000)

        val expected = MonthResult(october, trainings = 4, planPercent = 150, clients = 3, minutes = 210, records = 1, busiest = BusyDay(d(17), 2), waiting = 0)
        assertEquals(expected, settings.reports.monthResult(october, today).first())
        val month = settings.months.month(october, today).first()
        assertTrue(month.hasResult(today))
        // В самом октябре итога ещё нет.
        assertFalse(month.hasResult(d(31)))

        // Осталась тренировка без отметки — «Главная» ждёт.
        training(pt, d(29), TrainingStatus.PLANNED, "b" to ParticipationStatus.EXPECTED)
        val waiting = settings.reports.monthResult(october, today).first()
        assertEquals(1, waiting.waiting)
        assertFalse(waiting.ready)
        assertEquals(4, waiting.trainings)
    }

    @Test
    fun emptyMonthHasNothingToShow(): Unit = runBlocking {
        val r = settings.reports.monthResult(october, today).first()
        assertFalse(r.any)
        assertFalse(settings.months.month(october, today).first().hasResult(today))
    }
}
