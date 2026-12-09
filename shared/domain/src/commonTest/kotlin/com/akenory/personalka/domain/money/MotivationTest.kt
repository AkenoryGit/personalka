package com.akenory.personalka.domain.money

import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.ParticipationStatus.ATTENDED
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Новая мотивация клуба с 01.02.2027 (шаг 5.50, ТЗ 3.3, 4.6): ступеней сколько угодно, ставка — база и надбавка
 * «как в ступенях» или своя. Примеры 31–36 ТЗ 12. Ставки — пример «Мастер-тренер» из документа клуба.
 */
class MotivationTest {
    private val pt = PayType("pt", TrainingKind.PERSONAL, PayUnit.PER_SESSION, countsTowardPt = true, tierDependent = true)
    private val split = PayType("split", TrainingKind.SPLIT, PayUnit.PER_SESSION, true, true, splitFallbackTypeId = "pt")
    private val infant = PayType("infant", TrainingKind.PERSONAL, PayUnit.PER_SESSION, true, true)
    private val types = listOf(pt, split, infant)
    private val counted = setOf("pt", "split", "infant")

    private fun rub(r: Int): Long = r * 100L
    private fun d(m: Int, day: Int, y: Int = 2027) = LocalDate(y, m, day)

    private val january = YearMonth(2027, 1)
    private val february = YearMonth(2027, 2)

    // До 01.02.2027: ставки из базы до версии 30 — суммы ступеней 920 / 960 / 1 000, пороги 101 и 151.
    private val oldRates = listOf(PayRate("pt", "bb", d(1, 1, 2026), rub(920), rub(960), rub(1000)))
    private val oldTiers = TierScheme(d(1, 1, 2026), ptTypeIds = counted)

    // С 01.02.2027: пороги 101 · 141 · 176 · 201, надбавка +40 · +70 · +90 · +110, ставки «как в ступенях».
    private val newTiers = TierScheme(d(2, 1), thresholds = listOf(101, 141, 176, 201), ptTypeIds = counted, bonuses = listOf(rub(40), rub(70), rub(90), rub(110)))
    private fun base(type: String, place: String, amount: Int, from: LocalDate = d(2, 1)) = PayRate(type, place, from, rub(amount), bonuses = null)
    private val newRates = listOf(
        base("pt", "bb", 1080),
        base("pt", "db", 970),
        base("infant", "db", 790),
        base("split", "bb", 1820),
    )

    private var seq = 0
    private fun t(type: String, place: String, date: LocalDate, vararg clients: ParticipationStatus = arrayOf(ATTENDED)) =
        PayTraining("t${seq++}", type, place, LocalDateTime(date.year, date.month, date.day, 10, 0), 50, TrainingStatus.DONE, clients.toList(), false)

    private fun many(count: Int, type: String = "pt", place: String = "bb", date: LocalDate = d(2, 15)) = List(count) { t(type, place, date) }

    private fun month(m: YearMonth, trainings: List<PayTraining>, rates: List<PayRate> = oldRates + newRates) =
        PayRules.month(m, trainings, types, rates, listOf(oldTiers, newTiers))

    @Test
    fun example31_150PtIsTier3WithBonus70() {
        val m = month(february, many(150))
        assertEquals(3, m.tier)
        assertEquals(rub(172_500), m.earned)
    }

    @Test
    fun example32_100PtIsTier1WithoutBonus() {
        val m = month(february, many(100))
        assertEquals(1, m.tier)
        assertEquals(rub(108_000), m.earned)
    }

    @Test
    fun example33_tier5BonusOnEveryCountedTraining() {
        val trainings = many(130) + many(40, place = "db") + many(20, "infant", "db") +
            List(15) { t("split", "bb", d(2, 15), ATTENDED, ATTENDED) }
        val m = month(february, trainings)
        assertEquals(205, m.ptCount)
        assertEquals(5, m.tier)
        assertEquals(rub(244_850), m.earned)
    }

    @Test
    fun example34_legacyRateKeepsItsOwnBonus() {
        // Ставка ПТ · ББ осталась прежней (920 / 960 / 1 000): своей надбавки ступени 4 нет — как ступень 3.
        val m = month(february, many(180), oldRates)
        assertEquals(4, m.tier)
        assertEquals(rub(180_000), m.earned)
        // Январь — по порогам 101 и 151: примеры 1–4 без изменений.
        assertEquals(rub(92_000), month(january, many(100, date = d(1, 15)), oldRates).earned)
        assertEquals(rub(96_960), month(january, many(101, date = d(1, 15)), oldRates).earned)
        assertEquals(rub(151_000), month(january, many(151, date = d(1, 15)), oldRates).earned)
    }

    @Test
    fun example35_laterChangeOverlaysFromItsDay() {
        val rates = oldRates + newRates + base("split", "bb", 1900, d(2, 10))
        val types = types.associateBy { it.id }
        assertEquals(rub(1820), PayRules.pay(t("split", "bb", d(2, 9), ATTENDED, ATTENDED), types, rates, 1).amount)
        assertEquals(rub(1900), PayRules.pay(t("split", "bb", d(2, 10), ATTENDED, ATTENDED), types, rates, 1).amount)
        assertEquals(rub(1080), PayRules.pay(t("pt", "bb", d(2, 10)), types, rates, 1).amount)
    }

    @Test
    fun example36_januaryOldFebruaryNew() {
        val jan = month(january, many(120, date = d(1, 20)))
        assertEquals(2, jan.tier)
        assertEquals(rub(115_200), jan.earned)
        val feb = month(february, many(120))
        assertEquals(2, feb.tier)
        assertEquals(rub(134_400), feb.earned)
    }

    @Test
    fun ownBonusBesideTiers() {
        // Своя надбавка у одной ставки, остальные «как в ступенях»: пустое место — как ступень ниже.
        val own = PayRate("pt", "gym", d(2, 1), rub(1000), listOf(rub(50), null, rub(150)))
        assertEquals(rub(1000), own.amount(1, newTiers.bonuses))
        assertEquals(rub(1050), own.amount(2, newTiers.bonuses))
        assertEquals(rub(1050), own.amount(3, newTiers.bonuses))
        assertEquals(rub(1150), own.amount(4, newTiers.bonuses))
        assertEquals(rub(1150), own.amount(5, newTiers.bonuses))
        assertEquals(rub(1190), base("pt", "bb", 1080).amount(5, newTiers.bonuses))
        // Ступени выключены — надбавки «как в ступенях» нет, и весь месяц — ступень 1.
        assertEquals(emptyList(), newTiers.copy(enabled = false).activeBonuses)
        assertEquals(1, PayRules.tier(newTiers.copy(enabled = false), 250))
    }

    @Test
    fun tierOfAnyNumberOfThresholds() {
        val five = listOf(101, 141, 176, 201)
        assertEquals(1, TierRules.tierOf(five, 100))
        assertEquals(2, TierRules.tierOf(five, 101))
        assertEquals(3, TierRules.tierOf(five, 141))
        assertEquals(4, TierRules.tierOf(five, 200))
        assertEquals(5, TierRules.tierOf(five, 201))
        assertEquals(2, TierRules.tierOf(listOf(80), 500))
        // Суммы ступеней из базы до версии 30 — своя надбавка.
        assertEquals(listOf<Long?>(rub(40), rub(80)), TierRules.legacyBonuses(rub(920), rub(960), rub(1000)))
        assertEquals(listOf<Long?>(rub(30)), TierRules.legacyBonuses(rub(830), rub(860), null))
        assertEquals(emptyList(), TierRules.legacyBonuses(rub(200), null, null))
        // Для телефона на прежней сборке — суммы ступеней 2 и 3.
        assertEquals(rub(1000), TierRules.legacyAmount(rub(920), listOf(rub(40), rub(80)), 3))
        assertEquals(null, TierRules.legacyAmount(rub(1080), null, 2))
    }
}
