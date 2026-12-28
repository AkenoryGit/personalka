package com.akenory.personalka.data.money

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.RateVersionEntity
import com.akenory.personalka.data.db.entity.TierSchemeVersionEntity
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.data.settings.draft
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.money.PayChanges
import com.akenory.personalka.domain.money.PayRate
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.RateChange
import com.akenory.personalka.domain.money.RateEdit
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.RateTable
import com.akenory.personalka.domain.money.RateTableType
import com.akenory.personalka.domain.money.SavedRate
import com.akenory.personalka.domain.money.TierDraft
import com.akenory.personalka.domain.money.TierRules
import com.akenory.personalka.domain.money.TierScheme
import com.akenory.personalka.domain.reference.ReferenceRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/**
 * «Ставки и ступени» (ТЗ 5.16, 3.3): версии ставок по типу и месту и версии ступеней. Что писать, решает
 * [RateRules]; здесь — только запись в базу одной транзакцией.
 *
 * @param clock миллисекунды UTC; тесты подставляют свои часы.
 */
class RatesRepository(private val db: PersonalkaDatabase, private val clock: () -> Long) {
    private val reference = db.referenceDao()
    private val coaches = db.coachDao()

    /** Все версии ставок по дате начала. */
    val rates: Flow<List<SavedRate>> = reference.observeRateVersions().map { list -> list.map { it.saved() } }

    /** Все версии ступеней по дате начала. */
    val tiers: Flow<List<TierScheme>> = reference.observeTierSchemeVersions().map { list -> list.map { it.scheme() } }

    /**
     * «Сохранить» в форме ставок типа [typeId]: [entered] — введённое по местам (`null` — поля пустые), [from] —
     * «Действуют с». [services] — услуга сетки клуба по месту (`club_service`); с шага 5.3а сетки нет и не передаётся.
     * Возвращает число записанных изменений: 0 — всё совпало с тем, что уже действует.
     */
    suspend fun saveRates(typeId: String, from: LocalDate, entered: Map<String?, RateAmounts?>, services: Map<String?, String> = emptyMap()): Int {
        val coach = coaches.currentCoach() ?: return 0
        val now = clock()
        val versions = reference.rateVersions(typeId)
        val changes = RateRules.changes(versions.map { it.saved() }, from, entered)
        val byId = versions.associateBy { it.id }
        db.withWriteTransaction {
            changes.forEach { change ->
                when (change) {
                    is RateChange.Add -> reference.upsertRateVersion(
                        RateVersionEntity(
                            id = Ids.newId(now),
                            sync = SyncFields.new(coach.id, now),
                            typeId = typeId,
                            locationId = change.placeId,
                            validFrom = from,
                            amountT1 = change.amounts.t1,
                            amountT2 = TierRules.legacyAmount(change.amounts.t1, change.amounts.bonuses, 2),
                            amountT3 = TierRules.legacyAmount(change.amounts.t1, change.amounts.bonuses, 3),
                            sptCloseBonus = change.amounts.sptBonus,
                            clubService = services[change.placeId],
                            bonuses = change.amounts.bonuses?.let(TierText::of),
                            bonusFromTiers = change.amounts.fromTiers,
                        ),
                    )
                    is RateChange.Replace -> byId[change.id]?.let { old ->
                        reference.upsertRateVersion(
                            old.copy(
                                sync = old.sync.touched(now),
                                amountT1 = change.amounts.t1,
                                amountT2 = TierRules.legacyAmount(change.amounts.t1, change.amounts.bonuses, 2),
                                amountT3 = TierRules.legacyAmount(change.amounts.t1, change.amounts.bonuses, 3),
                                sptCloseBonus = change.amounts.sptBonus,
                                bonuses = change.amounts.bonuses?.let(TierText::of),
                                bonusFromTiers = change.amounts.fromTiers,
                                // Суммы правил сам тренер: связь с сеткой клуба больше не верна.
                                clubService = services[old.locationId],
                            ),
                        )
                    }
                    is RateChange.Remove -> byId[change.id]?.let { reference.upsertRateVersion(it.copy(sync = it.sync.deleted(now))) }
                }
            }
        }
        return changes.size
    }

    /** Правки таблицы ставок (шаг 5.51): каждая — в свою версию, по порядку дат. Возвращает число записанных изменений. */
    suspend fun saveEdits(edits: List<RateEdit>): Int = edits
        .groupBy { it.typeId to it.from }.entries.sortedBy { it.key.second }
        .sumOf { (key, list) -> saveRates(key.first, key.second, list.associate { it.placeId to it.amounts }) }

    /** «Получают бонус» с [from] (шаг 5.51): отметка вида и надбавка его ставок. Месяцы до [from] не меняются. */
    suspend fun saveBonus(typeId: String, from: LocalDate, gets: Boolean) {
        val type = reference.trainingType(typeId) ?: return
        val saved = reference.rateVersions(typeId).map { it.saved() }
        val table = RateTableType(type.id, type.name, type.kind, type.payUnit, type.tierDependent)
        saveEdits(RateTable.bonusEdits(saved, table, from, gets))
        // Отметка вида общая на все даты: включается вместе с бонусом, выключается, только пока ставок нет.
        val flag = gets || (type.tierDependent && saved.isNotEmpty())
        if (flag != type.tierDependent) reference.upsertTrainingType(type.copy(sync = type.sync.touched(clock()), tierDependent = flag))
    }

    /**
     * Ступени с месяца [month] (ТЗ 3.3): версия с 1-го числа; версия с этой датой уже есть — правится она.
     * Порядок «Считать как ПТ» — порядок [ptTypeIds], повторов нет. Пороги и надбавка — списком (шаг 5.50), первые два
     * порога — ещё и в `t2From`/`t3From` для телефонов на прежней сборке.
     */
    suspend fun saveTiers(month: YearMonth, draft: TierDraft) {
        val coach = coaches.currentCoach() ?: return
        val now = clock()
        val from = RateRules.tierFrom(month)
        val same = reference.tierSchemeVersions().lastOrNull { it.validFrom == from }
        val ids = draft.ptTypeIds.toList()
        val t2 = draft.thresholds.firstOrNull() ?: TierRules.T2_FROM
        val t3 = draft.thresholds.getOrNull(1) ?: NO_TIER_3
        val thresholds = draft.thresholds.joinToString(",")
        val bonuses = TierText.of(draft.bonuses)
        reference.upsertTierSchemeVersion(
            same?.copy(
                sync = same.sync.touched(now),
                enabled = draft.enabled,
                t2From = t2,
                t3From = t3,
                ptTypeIds = ids,
                thresholds = thresholds,
                bonuses = bonuses,
            ) ?: TierSchemeVersionEntity(
                id = Ids.newId(now),
                sync = SyncFields.new(coach.id, now),
                validFrom = from,
                enabled = draft.enabled,
                t2From = t2,
                t3From = t3,
                ptTypeIds = ids,
                thresholds = thresholds,
                bonuses = bonuses,
            ),
        )
    }

    /**
     * Перенести изменение оплаты [from] на [to] (ТЗ 5.16, шаг 5.50): все версии ставок и ступеней этой даты — вместе.
     * Нельзя ([PayChanges.moveProblem]) — ничего не пишется и `null`; иначе — id перенесённых для «Отменить».
     */
    suspend fun moveChange(from: LocalDate, to: LocalDate): ChangeIds? {
        if (from == to) return ChangeIds(emptyList(), emptyList())
        val rates = reference.allRateVersions()
        val tiers = reference.tierSchemeVersions()
        if (PayChanges.moveProblem(from, to, rates.map { it.saved() }, tiers.map { it.scheme() }) != null) return null
        val ids = ChangeIds(rates.filter { it.validFrom == from }.map { it.id }, tiers.filter { it.validFrom == from }.map { it.id })
        moveTo(ids, to)
        return ids
    }

    /** Версии [ids] — на дату [to]: перенос изменения и «Отменить» после него. */
    suspend fun moveTo(ids: ChangeIds, to: LocalDate) {
        val now = clock()
        db.withWriteTransaction {
            reference.rateVersionsByIds(ids.rates).filter { it.sync.deletedAt == null }
                .forEach { reference.upsertRateVersion(it.copy(sync = it.sync.touched(now), validFrom = to)) }
            reference.tierSchemeVersionsByIds(ids.tiers).filter { it.sync.deletedAt == null }
                .forEach { reference.upsertTierSchemeVersion(it.copy(sync = it.sync.touched(now), validFrom = to)) }
        }
    }

    /** Удалить изменение оплаты [date]: снова действуют прежние версии. Возвращает id удалённых для «Отменить». */
    suspend fun deleteChange(date: LocalDate): ChangeIds {
        val now = clock()
        val rates = reference.allRateVersions().filter { it.validFrom == date }
        val tiers = reference.tierSchemeVersions().filter { it.validFrom == date }
        db.withWriteTransaction {
            rates.forEach { reference.upsertRateVersion(it.copy(sync = it.sync.deleted(now))) }
            tiers.forEach { reference.upsertTierSchemeVersion(it.copy(sync = it.sync.deleted(now))) }
        }
        return ChangeIds(rates.map { it.id }, tiers.map { it.id })
    }

    /** «Отменить» после удаления изменения: версии [ids] снова действуют. */
    suspend fun restore(ids: ChangeIds) {
        val now = clock()
        db.withWriteTransaction {
            reference.rateVersionsByIds(ids.rates).filter { it.sync.deletedAt != null }
                .forEach { reference.upsertRateVersion(it.copy(sync = it.sync.restored(now))) }
            reference.tierSchemeVersionsByIds(ids.tiers).filter { it.sync.deletedAt != null }
                .forEach { reference.upsertTierSchemeVersion(it.copy(sync = it.sync.restored(now))) }
        }
    }

    companion object {
        /** Ступени 3 нет — порог для телефона на прежней сборке, которого не достичь. */
        private const val NO_TIER_3 = 100_000

        /**
         * Тип «ПТ» для «Надбавок как у ПТ»: тот же, в который превращается сплит при одном клиенте
         * (`ReferenceRules.splitFallback`); архивные не берутся.
         */
        fun ptTypeId(types: List<TrainingTypeEntity>): String? {
            val active = types.filter { !it.archived }
            return ReferenceRules.splitFallback(active.map { it.draft() })?.let { active[it].id }
        }
    }
}

/**
 * Версия ставки из базы — во вход расчёта (3.2) и формы ставок. Надбавка (шаг 5.50): «как в ступенях», своя списком
 * или — у записи до версии 30 — разница сумм ступеней 2 и 3 с базой.
 */
fun RateVersionEntity.pay(): PayRate {
    val own = when {
        bonusFromTiers -> null
        bonuses != null -> TierText.bonuses(bonuses)
        else -> TierRules.legacyBonuses(amountT1, amountT2, amountT3)
    }
    return PayRate(typeId, locationId, validFrom, amountT1, own, sptCloseBonus)
}

private fun RateVersionEntity.saved(): SavedRate = SavedRate(id, pay())

/** Версия ступеней из базы — во вход расчёта (4.6): пороги списком, у записи до версии 30 — `t2From` и `t3From`. */
fun TierSchemeVersionEntity.scheme(): TierScheme = TierScheme(
    validFrom = validFrom,
    enabled = enabled,
    thresholds = thresholds?.let(TierText::thresholds)?.takeIf { it.isNotEmpty() } ?: listOf(t2From, t3From),
    ptTypeIds = ptTypeIds.toSet(),
    bonuses = bonuses?.let(TierText::bonuses).orEmpty(),
)

/** Списки ступеней в базе (версия 30): числа через запятую, пустое место — `null`. */
internal object TierText {
    fun of(list: List<Long?>): String = list.joinToString(",") { it?.toString().orEmpty() }

    fun bonuses(text: String): List<Long?> =
        if (text.isBlank()) emptyList() else text.split(",").map { it.trim().toLongOrNull() }.dropLastWhile { it == null }

    fun thresholds(text: String): List<Int> = text.split(",").mapNotNull { it.trim().toIntOrNull() }
}

/** Id версий ставок и ступеней одного изменения оплаты — для «Отменить» после переноса и удаления (шаг 5.50). */
data class ChangeIds(val rates: List<String>, val tiers: List<String>)
