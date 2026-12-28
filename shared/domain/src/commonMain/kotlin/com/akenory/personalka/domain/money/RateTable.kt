package com.akenory.personalka.domain.money

import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.TrainingKind
import kotlinx.datetime.LocalDate

/** Клетка таблицы ставок (шаг 5.51): вид и место (`null` — любое место); [spt] — доплата за покупку блока СПТ. */
data class RateCell(val typeId: String, val placeId: String?, val spt: Boolean = false)

/** Вид тренировки в таблице ставок. */
data class RateTableType(val id: String, val name: String, val kind: TrainingKind, val unit: PayUnit, val tierDependent: Boolean)

/** Строка таблицы: вид, для доплаты СПТ — вторая строка того же вида. [wide] — одна клетка на все места (дежурство). */
data class RateRow(val type: RateTableType, val spt: Boolean, val cells: List<RateCell>) {
    val wide: Boolean get() = !RateRules.perPlace(type.kind)
}

/** Правка одной ставки: версия с [from]; [amounts] пусто — убрать её. [before] — что действовало до правки. */
data class RateEdit(val typeId: String, val placeId: String?, val from: LocalDate, val amounts: RateAmounts?, val before: RateAmounts?) {
    /** Меняет уже вписанное: деньги прошлых тренировок пересчитаются. Заполненный пробел — нет. */
    val changesMoney: Boolean get() = before != null
}

/** Получает ли вид бонус за количество ПТ: общий из ступеней, свой или никакой. */
enum class BonusState { GETS, OWN, NONE }

/** Таблица «вид × место» (ТЗ 5.16, шаг 5.51): клетки, их суммы и что записать по введённому. */
object RateTable {
    /** Столбцы: места и, если у какого-то вида есть ставка «любое место», — ещё один. */
    fun columns(places: List<String>, types: List<RateTableType>, saved: List<SavedRate>): List<String?> {
        val perPlace = types.filter { RateRules.perPlace(it.kind) }.map { it.id }.toSet()
        val any = saved.any { it.rate.typeId in perPlace && it.rate.locationId == null }
        return places + if (any || places.isEmpty()) listOf(null) else emptyList()
    }

    fun rows(types: List<RateTableType>, columns: List<String?>): List<RateRow> = types.flatMap { type ->
        val slots = if (RateRules.perPlace(type.kind)) columns else listOf(null)
        listOfNotNull(
            RateRow(type, false, slots.map { RateCell(type.id, it) }),
            if (type.kind == TrainingKind.SPT) RateRow(type, true, slots.map { RateCell(type.id, it, spt = true) }) else null,
        )
    }

    private fun own(saved: List<SavedRate>, typeId: String) = saved.filter { it.rate.typeId == typeId }

    /** Сумма клетки на [date]. */
    fun value(saved: List<SavedRate>, cell: RateCell, date: LocalDate): Long? =
        RateRules.activeAt(own(saved, cell.typeId), cell.placeId, date)?.amounts?.pick(cell.spt)

    /** Сумма клетки накануне [date]: в новых условиях она стоит рядом с новой. */
    fun previous(saved: List<SavedRate>, cell: RateCell, date: LocalDate): Long? =
        RateRules.before(own(saved, cell.typeId), cell.placeId, date)?.amounts?.pick(cell.spt)

    private fun RateAmounts.pick(spt: Boolean): Long? = if (spt) sptBonus else t1

    /**
     * С какого дня действует ставка, вписанная в пустую клетку: с начала этого года или с самой ранней ставки, если
     * она раньше, — тогда её получат и уже записанные тренировки.
     */
    fun gapFrom(saved: List<SavedRate>, today: LocalDate): LocalDate =
        (saved.map { it.rate.validFrom } + LocalDate(today.year, 1, 1)).min()

    /** Клетка той же строки с суммой — для «Как в ББ: 530»: в пустую клетку чаще всего вписывают то же самое. */
    fun sample(row: RateRow, cell: RateCell, value: (RateCell) -> Long?): Pair<RateCell, Long>? {
        val mine = value(cell)
        return row.cells.filter { it != cell }.firstNotNullOfOrNull { c -> value(c)?.takeIf { it != mine }?.let { c to it } }
    }

    /**
     * Что записать по введённому [drafts] (клетка — текст поля). [date] пусто — правка действующих ставок: сумма меняется
     * в той версии, что действует сегодня, пустая клетка получает ставку с [gapFrom]. [date] — новые условия с этого дня:
     * пустое поле значит «как раньше». Надбавка остаётся прежней, у новой клетки — как у соседней того же вида.
     */
    fun edits(saved: List<SavedRate>, types: List<RateTableType>, drafts: Map<RateCell, String>, today: LocalDate, date: LocalDate? = null): List<RateEdit> =
        drafts.keys.map { it.typeId to it.placeId }.distinct().mapNotNull { (typeId, placeId) ->
            val own = own(saved, typeId)
            val current = RateRules.activeAt(own, placeId, date ?: today)
            val base = drafts[RateCell(typeId, placeId)]
            val block = drafts[RateCell(typeId, placeId, spt = true)]
            val before = date?.let { RateRules.before(own, placeId, it) }?.amounts
            val t1 = if (base == null) current?.amounts?.t1 else RateRules.money(base) ?: before?.t1.takeIf { base.isBlank() }
            val spt = if (block == null) current?.amounts?.sptBonus else RateRules.money(block) ?: before?.sptBonus.takeIf { block.isBlank() }
            val from = date ?: current?.rate?.validFrom ?: gapFrom(saved, today)
            val amounts = t1?.let {
                RateRules.normalized(RateAmounts(it, if (current != null) current.amounts.bonuses else newBonuses(own, types.first { t -> t.id == typeId }, date ?: today), spt))
            }
            when {
                amounts == null && current == null -> null
                amounts != null && current != null && RateRules.same(current.amounts, amounts) -> null
                else -> RateEdit(typeId, placeId, from, amounts, current?.amounts)
            }
        }

    private fun newBonuses(own: List<SavedRate>, type: RateTableType, date: LocalDate): List<Long?>? {
        if (!type.tierDependent) return emptyList()
        val sibling = own.map { it.rate.locationId }.distinct().firstNotNullOfOrNull { RateRules.activeAt(own, it, date) }
        return if (sibling != null) sibling.amounts.bonuses else null
    }

    /** Ошибки клеток: не число, доплата без ставки, пустая клетка там, где раньше действовала другая сумма. */
    fun problems(saved: List<SavedRate>, drafts: Map<RateCell, String>, today: LocalDate, date: LocalDate? = null): Map<RateCell, String> = buildMap {
        drafts.forEach { (cell, text) ->
            val own = own(saved, cell.typeId)
            val current = RateRules.activeAt(own, cell.placeId, date ?: today)
            val base = drafts[RateCell(cell.typeId, cell.placeId)]
            val problem = RateRules.moneyProblem(text) ?: when {
                text.isNotBlank() && cell.spt && if (base == null) current == null else base.isBlank() -> NEEDS_BASE
                text.isBlank() && !cell.spt && date == null && current != null -> when {
                    RateRules.emptyProblem(own, cell.placeId, current.rate.validFrom) != null -> HAD_RATE
                    current.amounts.sptBonus != null && drafts[cell.copy(spt = true)]?.isBlank() != true -> NEEDS_BASE
                    else -> null
                }
                else -> null
            }
            if (problem != null) put(cell, problem)
        }
    }

    private const val NEEDS_BASE = "У доплаты за блок должна быть и ставка за тренировку"
    private const val HAD_RATE = "Раньше здесь была другая ставка — впишите новую сумму, пустой клетку не оставить"

    /** Клетка тренировки без ставки: у дежурства — одна на все места. */
    fun missingCells(lines: List<BreakdownLine>, types: List<RateTableType>): Map<RateCell, Int> =
        lines.filter { it.missing && it.typeId != null }.mapNotNull { line ->
            val type = types.firstOrNull { it.id == line.typeId } ?: return@mapNotNull null
            RateCell(type.id, line.locationId.takeIf { RateRules.perPlace(type.kind) }) to line.count
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }

    // --- «Получает бонус» ---

    private fun affected(own: List<SavedRate>, from: LocalDate): List<SavedRate> {
        val active = own.map { it.rate.locationId }.distinct().mapNotNull { RateRules.activeAt(own, it, from) }
        return active + own.filter { it.rate.validFrom > from }
    }

    /** Получает ли вид бонус с месяца, который начинается [from]. Ставок ещё нет — по отметке вида. */
    fun bonusState(saved: List<SavedRate>, type: RateTableType, from: LocalDate): BonusState {
        if (!type.tierDependent) return BonusState.NONE
        val versions = affected(own(saved, type.id), from)
        return when {
            versions.isEmpty() || versions.any { it.amounts.fromTiers } -> BonusState.GETS
            versions.any { v -> v.amounts.bonuses.orEmpty().any { it != null } } -> BonusState.OWN
            else -> BonusState.NONE
        }
    }

    /**
     * Включить или выключить общий бонус вида с [from]: меняются версии, действующие с этого дня и позже; месяцы до него
     * остаются как были. Если вид раньше бонуса не получал вовсе, прежние надбавки его ставок гасятся: они не
     * действовали и не должны ожить вместе с отметкой.
     */
    fun bonusEdits(saved: List<SavedRate>, type: RateTableType, from: LocalDate, gets: Boolean): List<RateEdit> {
        val own = own(saved, type.id).sortedBy { it.rate.validFrom }
        val silenced = if (gets && !type.tierDependent) {
            own.filter { it.rate.validFrom < from && it.amounts.bonuses?.any { b -> b != null } != false }
                .map { RateEdit(type.id, it.rate.locationId, it.rate.validFrom, it.amounts.copy(bonuses = emptyList()), it.amounts) }
        } else {
            emptyList()
        }
        val bonuses: List<Long?>? = if (gets) null else emptyList()
        val changed = affected(own, from).sortedBy { it.rate.validFrom }.map {
            RateEdit(type.id, it.rate.locationId, maxOf(it.rate.validFrom, from), it.amounts.copy(bonuses = bonuses), it.amounts)
        }.filter { !type.tierDependent || !RateRules.same(it.amounts!!, it.before!!) }
        return silenced + changed
    }
}
