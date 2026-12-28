package com.akenory.personalka.domain.report1c

import com.akenory.personalka.domain.model.Owner
import com.akenory.personalka.domain.model.TrainingKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Выгрузка 1С нового вида, декабрь 2026 (ТЗ 8.2): 11 страниц, 316 строк, без колонки «Стоимость», дата и время в ячейке —
 * двумя строчками (у части строк — одной). ФИО тренера и клиентов заменены на придуманные, остальное — как выгрузила 1С.
 */
class Report1cDecemberFileTest {
    private val pdf = assertNotNull(javaClass.getResourceAsStream("/report1c/otchet-dekabr-2026.pdf")).readBytes()
    private val report = assertIs<Report1cRead.Read>(Report1cParser.parse(pdf)).report

    @Test
    fun allRowsMatchTotals() {
        assertEquals(11, PdfText.pages(pdf).size)
        assertEquals("Тренеров Иван Петрович", report.coach)
        assertEquals(LocalDate(2026, 12, 1) to LocalDate(2026, 12, 31), report.from to report.to)
        // «Итого: 316 316», «Пришло - 314, Отменило - 2», «Итого занятий: 127».
        assertEquals(316, report.rows.size)
        assertEquals(316, report.totalRows)
        assertEquals(314, report.rows.count { it.status == Status1c.CAME })
        assertEquals(2, report.rows.count { it.status == Status1c.CANCELLED })
        assertEquals(127, report.sessions)
        assertEquals(127, report.rows.distinctBy { if (it.service == Service1c.PERSONAL) it.at to it.client else it.at to it.serviceName }.size)
        assertTrue(report.rows.all { it.price == null && it.services == 1 && it.clients == 1 })
    }

    @Test
    fun dateInOneAndTwoLines() {
        val first = report.rows.filter { it.at.date == LocalDate(2026, 12, 1) }
        assertEquals(List(21) { 9 } + 11, first.map { it.at.hour })
        assertEquals(LocalDateTime(2026, 12, 27, 15, 0), report.rows.last().at)
        assertTrue(report.rows.zipWithNext().all { (a, b) -> a.at <= b.at })
    }

    @Test
    fun cellsAreWhole() {
        assertEquals(services.keys, report.rows.map { it.serviceName }.toSet())
        assertTrue(report.rows.all { it.client.split(' ').size == 3 })
        assertEquals(91, report.rows.map { it.client }.toSet().size)
    }

    /** Названия услуг те же, что в прежней выгрузке, — указанные раньше тип и место подходят, спрашивать заново не нужно. */
    private val services = mapOf(
        "Персональная тренировка. ББ" to ServiceTarget("pt", "bb"),
        "Персональная тренировка. Детский бассейн 45 минут" to ServiceTarget("pt", "db"),
        "Детская групповая тренировка в бассейне 50 минут" to ServiceTarget("group", "db"),
        "Мини-группа ББ" to ServiceTarget("mini", "bb"),
        "Сплит. ББ" to ServiceTarget("split", "bb"),
    )

    @Test
    fun reportMatchesSameTrainings() {
        val kinds = mapOf("pt" to TrainingKind.PERSONAL, "group" to TrainingKind.GROUP, "mini" to TrainingKind.GROUP, "split" to TrainingKind.SPLIT)
        val clients = report.rows.map { it.client }.distinctBy(Names1c::key).mapIndexed { i, name -> Client1c("c$i", assertNotNull(Reconcile1cRules.nameOf(name))) }
        val clientOf = Reconcile1cRules.names(report, emptyMap(), clients).mapValues { (_, v) -> assertIs<NameMatch.Found>(v.second).clientId }
        val visits = report.rows.mapIndexed { i, row ->
            val target = services.getValue(row.serviceName)
            AppVisit("t$i", clientOf.getValue(Names1c.key(row.client)), row.at, target.typeId, target.locationId, kinds.getValue(target.typeId), Owner.SELF, Reconcile1cRules.appStatus(row.status))
        }
        val result = Reconcile1cRules.compare(report, Reconcile1cRules.visitsToCheck(visits, report, LocalDateTime(2026, 12, 28, 12, 0)), clientOf, services)
        assertEquals(0, result.diffs.size)
        assertEquals(316, result.matched)
    }
}
