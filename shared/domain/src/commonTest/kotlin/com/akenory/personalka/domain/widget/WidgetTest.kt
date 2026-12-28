package com.akenory.personalka.domain.widget

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.HomeFormat
import com.akenory.personalka.domain.money.Payout
import com.akenory.personalka.domain.money.PayoutKind
import com.akenory.personalka.domain.watch.WatchSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WidgetTest {
    private val sunday = LocalDate(2026, 11, 8)
    private val monday = LocalDate(2026, 11, 9)
    private val n = "\u00A0"

    private fun slot(id: String, date: LocalDate, h: Int, m: Int = 0, name: String? = "Никитин А.", marked: Boolean = false, color: String = "blue") =
        WidgetSlot(WatchSlot(id, LocalDateTime(date.year, date.month, date.day, h, m), 50, "ПТ", "ББ", name, group = false, marked = marked), color)

    private val money = WidgetMoney(
        monthName = "Ноябрь", month = "48${n}920$n₽", monthEnd = "к концу ≈${n}184${n}750$n₽", todayGain = "+1${n}840$n₽ сегодня",
        daySum = "+1${n}840$n₽", done = 304, planPercent = "30$n% плана", curve = listOf(0, 20, 45, 45, 120, 180, 230, 264),
        ahead = listOf(264, 500, 1000), planLevel = 868, heat = listOf(1, 2, 0, 4, 3, 2, 1), tier = 1, ptCount = 37, tierNext = 101,
        tierToNext = 64, hasTiers = true, paydayDate = LocalDate(2026, 11, 10), paydayAmount = "≈${n}103${n}980$n₽",
        laterDate = LocalDate(2026, 11, 25), laterAmount = "≈${n}13${n}547$n₽",
    )

    private fun day(vararg slots: WidgetSlot) = WidgetDay(sunday, slots.toList(), money, todo = 3)

    private fun at(h: Int, m: Int = 0, date: LocalDate = sunday) = LocalDateTime(date.year, date.month, date.day, h, m)

    private fun mascot(d: WidgetDay, now: LocalDateTime) = WidgetRules.view(d, now).mascot

    @Test
    fun codecKeepsEverything() {
        val d = day(slot("a", sunday, 11), slot("b", sunday, 12, name = null, color = "indigo"))
        assertEquals(d, WidgetCodec.decode(WidgetCodec.encode(d)))
        val noMoney = d.copy(money = null)
        assertEquals(noMoney, WidgetCodec.decode(WidgetCodec.encode(noMoney)))
        val noPlan = d.copy(money = WidgetMoney("Ноябрь", "0$n₽"))
        assertEquals(noPlan, WidgetCodec.decode(WidgetCodec.encode(noPlan)))
        assertNull(WidgetCodec.decode("w1\tx"))
    }

    @Test
    fun recordOfPreviousBuildIsRead() {
        // Обновление приложения: виджеты сначала рисуются из записи прежней сборки — сумма, план, ступень и выплата видны сразу.
        val fields = listOf(
            "Деньги · ноябрь", "Ноябрь", "Ступень 1 · до бонуса 64 ПТ", "1", "1 840 ₽", "будет ≈ 13 880 ₽", "2 ПТ · будет 12", "2 отмены",
            "48 920 ₽", "будет ≈ 184 750 ₽", "37 ПТ · будет 139", "", "304", "1000", "Хорошо идёте: к концу месяца ≈ 115 %",
            "прогноз 115 % плана", "0", "37 ПТ · ступень 1", "+1 840 ₽", "30$n% плана", "Прогноз 115 % — план переплывёте", "0", "37", "101",
            "64", "1", "2026-11-10", "≈ 103 980 ₽", "2026-10-25",
        )
        val slot = "a\t2026-11-08T11:00\t50\tПТ\tББ\tНикитин А.\t0\t0\tblue"
        // Сборка 0.1.647 — без поля «суммы скрыты», 0.1.888–0.1.900 — с ним.
        listOf(fields to false, fields + "0" to false, fields + "1" to true).forEach { (f, hidden) ->
            val d = assertNotNull(WidgetCodec.decode("g2\t2026-11-08\t3\n" + f.joinToString("\t") + "\n" + slot))
            assertEquals(
                WidgetMoney(
                    monthName = "Ноябрь", month = "48 920 ₽", daySum = "+1 840 ₽", done = 304, planPercent = "30$n% плана", tier = 1, ptCount = 37,
                    tierNext = 101, tierToNext = 64, hasTiers = true, paydayDate = LocalDate(2026, 11, 10), paydayAmount = "≈ 103 980 ₽", hidden = hidden,
                ),
                d.money,
            )
            assertEquals(listOf(slot("a", sunday, 11)), d.slots)
            assertEquals(3, d.todo)
        }
    }

    @Test
    fun runningTrainingCountsDownAndShowsNextRows() {
        val d = day(slot("p", sunday, 9), slot("a", sunday, 11), slot("b", sunday, 12, name = "Морозов Д."), slot("c", sunday, 13), slot("d", sunday, 14), slot("e", sunday, 20))
        val v = WidgetRules.view(d, at(11, 24))
        assertEquals(WidgetPhase.NOW, v.phase)
        assertEquals("Сейчас", v.label)
        assertEquals("до${n}11:50", v.whenText)
        assertEquals(480, v.progress)
        assertEquals(WidgetClock("осталось", null, at(11, 50), "ПТ · ББ · до${n}11:50", "в${n}12:00 Морозов Д."), v.clock)
        assertEquals(WidgetLane("СЕЙЧАС", "Никитин А.", "до${n}11:50", "ПТ · ББ", 480), v.lane)
        assertEquals(listOf("b", "c"), v.next.map { it.id })
        assertEquals("ещё 2 · последняя в${n}20:00", v.more)
        assertEquals(money, v.money)
        // Виджет выше — строк больше, «ещё» не нужно (шаг 5.9а).
        val tall = WidgetRules.view(d, at(11, 24), rows = 5)
        assertEquals(listOf("b", "c", "d", "e"), tall.next.map { it.id })
        assertNull(tall.more)
        assertEquals("последняя сегодня", WidgetRules.view(d, at(20, 10)).clock.bottom)
    }

    @Test
    fun beforeStartShowsTimeThenCountdown() {
        val d = day(slot("a", sunday, 7))
        val v = WidgetRules.view(d, at(6, 40))
        assertEquals(WidgetPhase.NEXT, v.phase)
        assertEquals(WidgetClock("следующая", "07:00", null, "ПТ · ББ", "сегодня 1"), v.clock)
        assertEquals("в${n}07:00", v.lane.pill)
        assertEquals(0, v.lane.progress)
        assertNull(v.progress)
        // Больше сегодня никого — так и сказано на месте следующих.
        assertEquals("последняя сегодня", v.more)
        // За 15 минут — отсчёт до начала.
        assertEquals(WidgetClock("до начала", null, at(7), "ПТ · ББ · в${n}07:00", "в${n}07:00"), WidgetRules.view(d, at(6, 45)).clock)
    }

    @Test
    fun eveningShowsTomorrow() {
        val d = day(slot("a", sunday, 19), slot("t1", monday, 7, name = "Смирнова И."), slot("t2", monday, 8), slot("t3", monday, 9), slot("t4", monday, 10))
        val v = WidgetRules.view(d, at(21, 5))
        assertEquals(WidgetPhase.DONE, v.phase)
        assertEquals("Сегодня всё", v.label)
        assertEquals("Смирнова И.", v.name)
        assertEquals(WidgetClock("завтра первая", "07:00", null, "ПТ · ББ", "завтра 4"), v.clock)
        assertEquals(WidgetLane("ЗАВТРА ПЕРВАЯ", "Смирнова И.", "в${n}07:00", "ПТ · ББ", 1000), v.lane)
        // Под первой завтрашней — остальные завтрашние.
        assertEquals(listOf("t2", "t3"), v.next.map { it.id })
        assertEquals("ещё 1 · последняя в${n}10:00", v.more)
        assertEquals(3, v.todo)
        // День не завтра: в подписи дата, числом — тренировки.
        val later = WidgetRules.view(day(slot("w", LocalDate(2026, 11, 10), 7)), at(21, 5))
        assertEquals("следующая вт${n}10.11", later.clock.note)
        assertEquals("1${n}тренировка", later.clock.bottom)
    }

    @Test
    fun nothingAhead() {
        val v = WidgetRules.view(day(), at(12))
        assertEquals(WidgetPhase.EMPTY, v.phase)
        assertEquals(WidgetClock("Выходной", null, null, "впереди тренировок нет", null), v.clock)
        assertEquals("ТРЕНИРОВОК НЕТ", v.lane.label)
        assertNull(v.strip)
        assertEquals("Сегодня всё", WidgetRules.view(day(slot("a", sunday, 9)), at(12)).clock.note)
    }

    @Test
    fun markedTrainingIsNotNowAndNoNameShowsType() {
        val d = day(slot("a", sunday, 11, marked = true), slot("b", sunday, 12, name = null))
        val v = WidgetRules.view(d, at(11, 30))
        assertEquals("b", v.id)
        assertEquals("ПТ", v.name)
    }

    @Test
    fun yesterdaysMoneyKeepsMonthOnly() {
        // iPhone до первого запуска утром: месяц верный, сегодняшнего ещё нет. В новом месяце денег нет вовсе.
        val v = WidgetRules.view(day(slot("t", monday, 9)), at(8, date = monday))
        assertEquals(money.month, v.money?.month)
        assertEquals(money.curve, v.money?.curve)
        assertNull(v.money?.todayGain)
        assertEquals(WidgetToday("Сегодня", "1${n}тренировка", null), v.today)
        assertNull(v.todo)
        assertNull(v.noMoney)
        val december = WidgetRules.view(WidgetDay(LocalDate(2026, 11, 30), emptyList(), money), LocalDateTime(2026, 12, 1, 8, 0))
        assertNull(december.money)
        assertEquals("Откройте Персоналку", december.noMoney)
        assertEquals("Зарплата ещё не настроена", WidgetRules.view(day().copy(money = null), at(12)).noMoney)
    }

    @Test
    fun dayAfterPaydayCountsToNextOne() {
        val payday = WidgetDay(LocalDate(2026, 11, 10), emptyList(), money)
        assertEquals(LocalDate(2026, 11, 10), WidgetRules.view(payday, LocalDateTime(2026, 11, 10, 20, 0)).money?.paydayDate)
        val next = WidgetRules.view(payday, LocalDateTime(2026, 11, 11, 7, 0)).money!!
        assertEquals("14" to "дней", WidgetRules.paydayDays(next.paydayDate!!, LocalDate(2026, 11, 11)))
        assertEquals("25.11 · ≈${n}13${n}547$n₽", WidgetRules.paydayLine(next))
        // Дальше выплат не видно — виджет не говорит «сегодня!» второй день подряд.
        val last = payday.copy(money = money.copy(laterDate = null, laterAmount = null))
        assertNull(WidgetRules.view(last, LocalDateTime(2026, 11, 11, 7, 0)).money?.paydayDate)
    }

    @Test
    fun lockScreenHasTimeAndCountButNoNames() {
        val d = day(slot("a", sunday, 11), slot("b", sunday, 12, name = "Морозов Д."), slot("t", monday, 7), slot("t2", monday, 8))
        fun lock(h: Int, m: Int = 0) = WidgetRules.view(d, at(h, m)).let { WidgetRules.lockTime(it) to WidgetRules.lockCount(it) }
        assertEquals("в${n}11:00" to "сегодня 2", lock(9))
        assertEquals("до${n}11:50" to "сегодня 2", lock(11, 24))
        assertEquals("пн${n}09.11${n}07:00" to "завтра 2", lock(13))
        assertEquals(null to null, WidgetRules.view(day(), at(12)).let { WidgetRules.lockTime(it) to WidgetRules.lockCount(it) })
    }

    @Test
    fun nextUpdateAtEdgesAndWhileRunning() {
        val d = day(slot("a", sunday, 11), slot("b", sunday, 13))
        assertEquals(at(10, 45), WidgetRules.nextUpdate(d, at(10)))
        assertEquals(at(11), WidgetRules.nextUpdate(d, at(10, 45)))
        // Идёт — раз в пять минут, на ровных минутах; перерыв — раз в пятнадцать.
        assertEquals(at(11, 25), WidgetRules.nextUpdate(d, at(11, 24)))
        assertEquals(at(11, 50), WidgetRules.nextUpdate(d, at(11, 45)))
        assertEquals(at(12), WidgetRules.nextUpdate(d, at(11, 50)))
        assertEquals(at(12, 45), WidgetRules.nextUpdate(d, at(12, 30)))
        // После последней и в выходной — раз в час: идёт солнце «Дня»; закат, вечер Тюли, полночь, утром — пять часов.
        assertEquals(at(15), WidgetRules.nextUpdate(d, at(14)))
        assertEquals(at(8), WidgetRules.nextUpdate(day(), at(7, 10)))
        assertEquals(at(20, 30), WidgetRules.nextUpdate(d, at(20)))
        assertEquals(at(21), WidgetRules.nextUpdate(d, at(20, 30)))
        assertEquals(at(0, date = monday), WidgetRules.nextUpdate(d, at(21)))
        assertEquals(at(5), WidgetRules.nextUpdate(d, at(0)))
    }

    @Test
    fun hiddenSumsKeepProgressAndShapes() {
        // Шаг 5.52: глаз у «Денег» прячет суммы и в виджетах; проценты, ступень, график и календарь остаются.
        val hidden = with(WidgetRules) { money.hideSums() }
        val shown = WidgetCodec.encode(WidgetDay(sunday, emptyList(), hidden)).lines()[1]
        assertFalse(listOf("1${n}840", "184", "48${n}920", "103").any { it in shown }, shown)
        assertEquals(HomeFormat.HIDDEN_SUM, hidden.month)
        assertEquals(HomeFormat.HIDDEN_SUM, hidden.daySum)
        assertNull(hidden.todayGain)
        assertEquals(money.planPercent, hidden.planPercent)
        assertEquals(money.curve, hidden.curve)
        assertEquals(money.heat, hidden.heat)
        // «До получки» — дата без суммы.
        assertEquals("10.11", WidgetRules.paydayLine(hidden))
        val done = WidgetDay(sunday, listOf(slot("a", sunday, 11)), hidden)
        assertEquals(done, WidgetCodec.decode(WidgetCodec.encode(done)))
    }

    @Test
    fun paydayIsNextPayoutDaySummed() {
        val payouts = listOf(
            Payout(PayoutKind.ADVANCE, LocalDate(2026, 10, 25), 1_354_650),
            Payout(PayoutKind.CARD_REST, LocalDate(2026, 11, 10), 4_113_300),
            Payout(PayoutKind.CASH, LocalDate(2026, 11, 10), 6_285_000),
            Payout(PayoutKind.ADVANCE, LocalDate(2026, 11, 25), 1_354_650),
        )
        val p = WidgetRules.payday(payouts, sunday)!!
        assertEquals(LocalDate(2026, 11, 10), p.date)
        assertEquals(10_398_300, p.amount)
        assertEquals(LocalDate(2026, 11, 25), WidgetRules.payday(payouts, LocalDate(2026, 11, 11))?.date)
        assertEquals("2" to "дня", WidgetRules.paydayDays(p.date, sunday))
        assertEquals("" to "сегодня!", WidgetRules.paydayDays(p.date, p.date))
        assertEquals("10.11 · ≈${n}103${n}980$n₽", WidgetRules.paydayLine(money))
    }

    @Test
    fun bonusStepsToNextTier() {
        assertEquals(WidgetBonus(366, "ещё 64${n}ПТ", "до бонуса", 1, top = false), WidgetRules.bonus(money))
        assertEquals("до ступени 3", WidgetRules.bonus(money.copy(tier = 2, ptCount = 126, tierNext = 141, tierToNext = 15))!!.small)
        assertEquals(WidgetBonus(1000, "Ступень 3", "максимум", 3, top = true), WidgetRules.bonus(money.copy(tier = 3, tierNext = null, tierToNext = null)))
        assertNull(WidgetRules.bonus(money.copy(hasTiers = false)))
    }

    @Test
    fun heatShowsBetterDaysDarker() {
        // Разовая премия (30 000 ₽) не делает обычные дни бледными; равные дни — все сильные; штраф и пустой день — без цвета.
        val usual = listOf(600_000L, 800_000, 1_000_000, 1_200_000, 0, 600_000, 1_000_000, 1_200_000, 1_100_000, 700_000, 3_000_000)
        assertEquals(listOf(1, 2, 3, 4, 0, 1, 3, 4, 4, 2, 4), WidgetRules.heat(usual))
        assertEquals(listOf(4, 4, 4), WidgetRules.heat(listOf(500_000L, 500_000, 500_000)))
        assertEquals(listOf(0, 0, 4), WidgetRules.heat(listOf(-50_000L, 0, 100_000)))
        assertEquals(listOf(0, 0), WidgetRules.heat(listOf(0L, 0)))
        assertEquals(emptyList(), WidgetRules.heat(emptyList()))
    }

    @Test
    fun mascotThroughTheDay() {
        val d = day(slot("a", sunday, 7), slot("b", sunday, 8, name = "Морозов Д."), slot("c", sunday, 12, name = "Дельфины"), slot("t", monday, 7))
        assertEquals(WidgetMascot(WidgetMood.SLEEP, "Отдыхаем", "первая в${n}07:00", "сегодня 3"), mascot(d, at(0, 30)))
        assertEquals(WidgetMascot(WidgetMood.HELLO, "Поехали!", "первая в${n}07:00 · Никитин А.", "сегодня 3"), mascot(d, at(6, 40)))
        assertEquals(WidgetMascot(WidgetMood.SOON, "Скоро!", "Никитин А. в${n}07:00", null, at(7)), mascot(d, at(6, 48)))
        assertEquals(WidgetMascot(WidgetMood.TRAIN, "Плывём!", "Никитин А. · до${n}07:50", "ещё 2 сегодня"), mascot(d, at(7, 10)))
        assertEquals("Скоро!", mascot(d, at(7, 55)).title)
        assertEquals(WidgetMascot(WidgetMood.REST, "Окно", "до${n}12:00 · Дельфины", "последняя сегодня"), mascot(d, at(9)))
        assertEquals(WidgetMascot(WidgetMood.SLEEP, "Отдыхаем", "завтра первая в${n}07:00", "завтра 1"), mascot(d, at(13)))
        assertEquals(WidgetMascot(WidgetMood.SLEEP, "Отдыхаем", "впереди тренировок нет", null), mascot(day(slot("a", sunday, 7)), at(9)))
    }

    @Test
    fun mascotOnDayOff() {
        val d = day(slot("t", monday, 7), slot("u", monday, 8))
        assertEquals(WidgetMascot(WidgetMood.REST, "Выходной", "завтра первая в${n}07:00", "завтра 2"), mascot(d, at(12)))
        assertEquals(WidgetMood.SLEEP, mascot(d, at(21)).mood)
        assertEquals(WidgetMascot(WidgetMood.REST, "Выходной", "впереди тренировок нет", null), mascot(day(), at(12)))
    }

    @Test
    fun mascotCelebratesPlan() {
        val won = money.copy(planDone = true, planPercent = "101$n% плана")
        val d = WidgetDay(sunday, listOf(slot("a", sunday, 7), slot("b", sunday, 12), slot("t", monday, 7)), won)
        // Выполнен раньше — днём обычный перерыв, вечером «План есть!».
        assertEquals("Окно", mascot(d, at(9)).title)
        assertEquals(WidgetMascot(WidgetMood.WIN, "План есть!", "ноябрь: 101$n%", "завтра в${n}07:00"), mascot(d, at(13)))
        // Выполнен сегодня — и в перерыве тоже.
        val today = d.copy(money = won.copy(planToday = true))
        assertEquals(WidgetMascot(WidgetMood.WIN, "План есть!", "ноябрь: 101$n%", "дальше в${n}12:00"), mascot(today, at(9)))
        assertEquals("Плывём!", mascot(today, at(12, 10)).title)
        assertEquals("можно выдохнуть", mascot(d.copy(slots = d.slots.take(2)), at(13)).pill)
        // Назавтра в выходной — просто выходной.
        assertEquals("Выходной", mascot(d.copy(slots = emptyList()), at(13)).title)
    }

    @Test
    fun todayShowsSumAndCount() {
        val d = day(slot("a", sunday, 7), slot("b", sunday, 8), slot("c", sunday, 9))
        fun today(m: WidgetMoney?, h: Int) = WidgetRules.view(d.copy(money = m), at(h, 55)).today
        assertEquals(WidgetToday("Сегодня", "+1${n}840$n₽", "1 из 3"), today(money, 7))
        assertEquals("впереди 3", today(money, 6).bottom)
        assertEquals("3 из 3 · всё!", today(money, 9).bottom)
        // Зарплата не настроена — вместо суммы число тренировок.
        assertEquals(WidgetToday("Сегодня", "3${n}тренировки", null), today(null, 6))
        assertEquals(WidgetToday("Сегодня", "3${n}тренировки", "1 из 3"), today(null, 7))
        assertEquals("Выходной", WidgetRules.view(WidgetDay(sunday, emptyList(), null), at(12)).today.big)
    }

    @Test
    fun stripIsWorkingDayWiderWhenNeeded() {
        val d = day(slot("a", sunday, 9, marked = true), slot("b", sunday, 11), slot("c", sunday, 12, color = "green"))
        val s = WidgetRules.view(d, at(11, 24)).strip!!
        assertEquals(listOf(7 * 60, 21 * 60, 11 * 60 + 24), listOf(s.from, s.to, s.now))
        assertEquals(WidgetMark("a", 540, 590, "blue", done = true, running = false), s.marks[0])
        assertEquals(WidgetMark("b", 660, 710, "blue", done = false, running = true), s.marks[1])
        assertEquals(WidgetMark("c", 720, 770, "green", done = false, running = false), s.marks[2])
        val wide = WidgetRules.view(day(slot("e", sunday, 6, 30), slot("l", sunday, 21, 15)), at(12)).strip!!
        assertEquals(listOf(6 * 60, 23 * 60), listOf(wide.from, wide.to))
    }

    @Test
    fun iphoneTimelineFollowsUpdates() {
        val d = day(slot("a", sunday, 11), slot("b", sunday, 13))
        val t = WidgetRules.timeline(d, at(11, 32))
        assertEquals(at(11, 32), t.first())
        assertEquals(listOf(35, 40, 45, 50).map { at(11, it) }, t.filter { it.hour == 11 && it.minute > 32 })
        assertTrue(at(12, 45) in t && at(13) in t && at(21) in t && at(0, date = monday) in t)
        assertTrue(LocalDateTime(2026, 11, 11, 0, 0) == t.last())
        assertEquals(t.sorted().distinct(), t)
        // Плотные дни помещаются все три; дальше сегодняшнего идущая сдвигается реже.
        val busy = WidgetDay(sunday, listOf(sunday, monday, LocalDate(2026, 11, 10)).flatMap { date -> (7..20).map { slot("$date$it", date, it) } }, money)
        val all = WidgetRules.timeline(busy, ClubTime.plusMinutes(at(0), 1))
        assertEquals(LocalDateTime(2026, 11, 11, 0, 0), all.last())
        assertTrue(all.size < WidgetRules.TIMELINE_MAX, "Кадров: ${all.size}")
        assertEquals(listOf(0, 15, 30, 45, 50), all.filter { it.date == monday && it.hour == 9 }.map { it.minute })
    }
}
