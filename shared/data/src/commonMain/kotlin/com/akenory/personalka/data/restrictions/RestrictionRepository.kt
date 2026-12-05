package com.akenory.personalka.data.restrictions

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.ScheduleBlockEntity
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.format.TrainingFormat
import com.akenory.personalka.domain.format.ZoneFormat
import com.akenory.personalka.domain.model.Scope
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.Restriction
import com.akenory.personalka.domain.restriction.RestrictionDraft
import com.akenory.personalka.domain.restriction.RestrictionField
import com.akenory.personalka.domain.restriction.RestrictionFormRules
import com.akenory.personalka.domain.restriction.RestrictionRules
import com.akenory.personalka.domain.restriction.OverdueReminder
import com.akenory.personalka.domain.restriction.PersonalRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/**
 * «Отменить» после записи запрета (5.20): каким был каждый запрет до неё (id → запрет); `null` — его не было.
 * Новый запрет на несколько мест — несколько записей (шаг 1.13д).
 */
class RestrictionUndo internal constructor(internal val before: Map<String, ScheduleBlockEntity?>)

/** Что вышло из сохранения формы запрета. */
sealed interface RestrictionSaveResult {
    /** Записано; [message] — для сообщения с «Отменить». */
    data class Saved(val message: String, val undo: RestrictionUndo) : RestrictionSaveResult

    /** Ошибки под полями; пусто — запрета уже нет или он клуба. */
    data class Invalid(val problems: Map<RestrictionField, String>) : RestrictionSaveResult
}

/**
 * Свои запреты из формы (ТЗ 5.5, 4.5): создание, изменение, удаление и «Отменить». После любой записи флаг
 * «поверх запрета» у тренировок, которые ещё не начались, пересчитывается без окон (4.5). Запреты клуба
 * меняет только администратор (этап 2) — здесь они не меняются.
 *
 * @param clock миллисекунды UTC; тесты подставляют свои часы.
 */
class RestrictionRepository internal constructor(private val db: PersonalkaDatabase, private val clock: () -> Long) {
    private val schedule = db.scheduleDao()
    private val coaches = db.coachDao()
    private val reference = db.referenceDao()

    /** Свой запрет для формы изменения; `null` — его нет или он клуба. */
    suspend fun stored(id: String): RestrictionDraft? = own(id)?.let { RestrictionFormRules.draftOf(it.toRestriction()) }

    /**
     * Новый запрет ([id] пусто) или изменение своего; пропущенные дни прежнего остаются. Новый на несколько мест
     * ([RestrictionDraft.placeIds]) — по запрету на каждое место, одной записью и одним «Отменить»; «Все места» —
     * одна запись с местом `Restriction.ALL_PLACES` (шаг 5.3ю).
     */
    suspend fun save(id: String?, draft: RestrictionDraft): RestrictionSaveResult {
        val problems = RestrictionFormRules.problems(draft)
        if (problems.isNotEmpty()) return RestrictionSaveResult.Invalid(problems)
        val now = clock()
        var result: RestrictionSaveResult = RestrictionSaveResult.Invalid(emptyMap())
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val before = id?.let { own(it) ?: return@withWriteTransaction }
            // Изменение — одно место; новый — каждое выбранное.
            val places = if (before != null) listOfNotNull(draft.locationId) else draft.placeIds
            val undo = mutableMapOf<String, ScheduleBlockEntity?>()
            places.forEachIndexed { index, placeId ->
                val newId = before?.id ?: Ids.newId(now + index)
                val r = RestrictionFormRules.toRestriction(newId, draft.copy(locationId = placeId), before?.skipDates?.toSet().orEmpty())
                val entity = ScheduleBlockEntity(
                    id = newId,
                    sync = before?.sync?.touched(now) ?: SyncFields.new(coach.id, now),
                    scope = Scope.COACH,
                    locationId = r.locationId,
                    reason = r.reason,
                    weekdays = r.weekdays,
                    date = r.date,
                    startTime = r.startTime,
                    endTime = r.endTime,
                    validFrom = r.validFrom,
                    validTo = r.validTo,
                    skipDates = r.skipDates.sorted(),
                    kind = r.kind,
                    travelMinutes = r.travelMinutes,
                    blocksTrainings = r.blocksTrainings,
                    monthly = r.monthly,
                    notifyMinutes = r.notifyMinutes,
                    note = r.note,
                    doneDates = before?.doneDates.orEmpty(),
                )
                schedule.upsertBlock(entity)
                undo[newId] = before
            }
            db.recalcRestrictionFlags(now)
            val message = when {
                draft.kind == BlockKind.PERSONAL -> PersonalFormat.TASK_SAVED
                draft.kind == BlockKind.REMINDER -> PersonalFormat.REMINDER_SAVED
                before == null -> TrainingFormat.restrictionsCreated(places.size)
                else -> TrainingFormat.RESTRICTION_SAVED
            }
            result = RestrictionSaveResult.Saved(message, RestrictionUndo(undo))
        }
        return result
    }

    /**
     * Изменение одного дня повторяющегося ([RestrictionFormRules.scoped], шаг 5.23): прежний — с пропуском дня или
     * кончается накануне [date], новый — разовый или повторяется с [date]. Одно «Отменить» на обе записи.
     */
    suspend fun saveScoped(id: String, draft: RestrictionDraft, date: LocalDate, onlyThis: Boolean): RestrictionSaveResult {
        val problems = RestrictionFormRules.problems(draft)
        if (problems.isNotEmpty()) return RestrictionSaveResult.Invalid(problems)
        val now = clock()
        var result: RestrictionSaveResult = RestrictionSaveResult.Invalid(emptyMap())
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val before = own(id) ?: return@withWriteTransaction
            val (kept, next) = RestrictionFormRules.scoped(before.toRestriction(), draft, date, onlyThis)
            schedule.upsertBlock(
                if (kept == null) {
                    before.copy(sync = before.sync.deleted(now))
                } else {
                    before.copy(validTo = kept.validTo, skipDates = kept.skipDates.sorted(), sync = before.sync.touched(now))
                },
            )
            val newId = Ids.newId(now)
            val r = RestrictionFormRules.toRestriction(newId, next)
            schedule.upsertBlock(
                ScheduleBlockEntity(
                    id = newId,
                    sync = SyncFields.new(coach.id, now),
                    scope = Scope.COACH,
                    locationId = r.locationId,
                    reason = r.reason,
                    weekdays = r.weekdays,
                    date = r.date,
                    startTime = r.startTime,
                    endTime = r.endTime,
                    validFrom = r.validFrom,
                    validTo = r.validTo,
                    skipDates = emptyList(),
                    kind = r.kind,
                    travelMinutes = r.travelMinutes,
                    blocksTrainings = r.blocksTrainings,
                    monthly = r.monthly,
                    notifyMinutes = r.notifyMinutes,
                    note = r.note,
                ),
            )
            db.recalcRestrictionFlags(now)
            val message = when (draft.kind) {
                BlockKind.PERSONAL -> PersonalFormat.TASK_SAVED
                BlockKind.REMINDER -> PersonalFormat.REMINDER_SAVED
                else -> TrainingFormat.RESTRICTION_SAVED
            }
            result = RestrictionSaveResult.Saved(message, RestrictionUndo(mapOf(id to before, newId to null)))
        }
        return result
    }

    /**
     * «Удалить запрет / дело / напоминание» целиком: мягкое удаление своего. Возвращает сообщение по виду записи
     * («Напоминание удалено», шаг 5.47) и «Отменить»; `null` — его уже нет или он клуба.
     */
    suspend fun delete(id: String): Pair<String, RestrictionUndo>? {
        val now = clock()
        var result: Pair<String, RestrictionUndo>? = null
        db.withWriteTransaction {
            val before = own(id) ?: return@withWriteTransaction
            schedule.upsertBlock(before.copy(sync = before.sync.deleted(now)))
            db.recalcRestrictionFlags(now)
            result = ZoneFormat.deleted(before.kind) to RestrictionUndo(mapOf(id to before))
        }
        return result
    }

    /**
     * «Удалить → Только этот день» у своего повторяющегося запрета, дела или напоминания (шаги 5.3р, 5.47): в [date]
     * его нет — день в пропущенных, флаг «поверх запрета» пересчитан, уведомления в этот день не будет. Возвращает
     * сообщение («Напоминания не будет вс 29.11») и «Отменить»; `null` — записи уже нет или она клуба.
     */
    suspend fun skipDay(id: String, date: LocalDate): Pair<String, RestrictionUndo>? {
        val now = clock()
        var result: Pair<String, RestrictionUndo>? = null
        db.withWriteTransaction {
            val before = own(id) ?: return@withWriteTransaction
            val skips = (before.skipDates + date).distinct().sorted()
            schedule.upsertBlock(before.copy(skipDates = skips, sync = before.sync.touched(now)))
            db.recalcRestrictionFlags(now)
            result = ZoneFormat.skipped(before.kind, date) to RestrictionUndo(mapOf(id to before))
        }
        return result
    }

    /**
     * «Удалить → Этот и все следующие» (5.3, шаги 5.3р, 5.47): свой запрет, дело или напоминание действует до дня
     * перед [date]. До [date] не было ни разу или запись разовая — удаляется целиком. Возвращает сообщение по виду
     * записи и «Отменить»; `null` — записи уже нет или она клуба.
     */
    suspend fun endBefore(id: String, date: LocalDate): Pair<String, RestrictionUndo>? {
        val now = clock()
        var result: Pair<String, RestrictionUndo>? = null
        db.withWriteTransaction {
            val before = own(id) ?: return@withWriteTransaction
            val cut = RestrictionRules.endBefore(before.toRestriction(), date)
            val after = if (cut == null) {
                before.copy(sync = before.sync.deleted(now))
            } else {
                before.copy(validTo = cut.validTo, skipDates = cut.skipDates.sorted(), sync = before.sync.touched(now))
            }
            schedule.upsertBlock(after)
            db.recalcRestrictionFlags(now)
            val message = if (cut == null) ZoneFormat.deleted(before.kind) else ZoneFormat.deletedFrom(before.kind, date)
            result = message to RestrictionUndo(mapOf(id to before))
        }
        return result
    }

    /**
     * «Сделано» у напоминания в день [date] (шаг 5.49а) или снять отметку ([done] `false`). Отметка — день в
     * `doneDates`: у повторяющегося каждый день отмечается сам. Возвращает сообщение и «Отменить»; `null` — напоминания
     * нет, это не напоминание или отметка уже такая.
     */
    suspend fun markDone(id: String, date: LocalDate, done: Boolean = true): Pair<String, RestrictionUndo>? {
        val now = clock()
        var result: Pair<String, RestrictionUndo>? = null
        db.withWriteTransaction {
            val before = own(id)?.takeIf { it.kind == BlockKind.REMINDER } ?: return@withWriteTransaction
            if ((date in before.doneDates) == done) return@withWriteTransaction
            val dates = if (done) (before.doneDates + date).distinct().sorted() else before.doneDates - date
            schedule.upsertBlock(before.copy(doneDates = dates, sync = before.sync.touched(now)))
            result = PersonalFormat.marked(done) to RestrictionUndo(mapOf(id to before))
        }
        return result
    }

    /**
     * «Перенести» напоминание дня [date] на [to] (шаг 5.49а): разовое переезжает; у повторяющегося этот день
     * пропускается, а на [to] появляется разовое с тем же названием, заметкой и уведомлением. Одно «Отменить».
     */
    suspend fun postpone(id: String, date: LocalDate, to: LocalDateTime): Pair<String, RestrictionUndo>? {
        val now = clock()
        var result: Pair<String, RestrictionUndo>? = null
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val before = own(id)?.takeIf { it.kind == BlockKind.REMINDER } ?: return@withWriteTransaction
            val draft = RestrictionFormRules.postponed(before.toRestriction(), to)
            val undo = mutableMapOf<String, ScheduleBlockEntity?>(id to before)
            if (before.weekdays.isEmpty() && !before.monthly) {
                schedule.upsertBlock(
                    before.copy(
                        date = draft.date, validFrom = draft.date, startTime = draft.start, endTime = draft.end,
                        doneDates = emptyList(), sync = before.sync.touched(now),
                    ),
                )
            } else {
                schedule.upsertBlock(before.copy(skipDates = (before.skipDates + date).distinct().sorted(), sync = before.sync.touched(now)))
                val newId = Ids.newId(now)
                val r = RestrictionFormRules.toRestriction(newId, draft)
                schedule.upsertBlock(
                    ScheduleBlockEntity(
                        id = newId,
                        sync = SyncFields.new(coach.id, now),
                        scope = Scope.COACH,
                        locationId = r.locationId,
                        reason = r.reason,
                        date = r.date,
                        startTime = r.startTime,
                        endTime = r.endTime,
                        validFrom = r.validFrom,
                        kind = r.kind,
                        blocksTrainings = r.blocksTrainings,
                        notifyMinutes = r.notifyMinutes,
                        note = r.note,
                    ),
                )
                undo[newId] = null
            }
            result = PersonalFormat.postponed(to) to RestrictionUndo(undo)
        }
        return result
    }

    /**
     * Напоминания без отметки на минуту [now] (шаг 5.49а): «Нужно сделать» и точки в календаре. «Личное» выключено —
     * их нет, как и в календаре.
     */
    fun overdue(now: LocalDateTime): Flow<List<OverdueReminder>> =
        combine(schedule.observeBlocks(), coaches.observeSettings()) { blocks, settings ->
            if (settings?.personalEnabled != true) {
                emptyList()
            } else {
                val reminders = blocks.filter { it.kind == BlockKind.REMINDER && it.sync.deletedAt == null }.map { it.toRestriction() }
                PersonalRules.overdue(reminders, now, settings.remindersMarkedFrom)
            }
        }

    /** «Отменить»: запреты как были до записи — новые удаляются, изменённый и удалённый возвращаются. */
    suspend fun undo(undo: RestrictionUndo) {
        val now = clock()
        db.withWriteTransaction {
            undo.before.forEach { (id, before) ->
                val current = schedule.block(id) ?: return@forEach
                val restored = if (before == null) {
                    current.copy(sync = current.sync.deleted(now))
                } else {
                    // Запись — новой версией: для синхронизации это ещё одно изменение.
                    before.copy(sync = current.sync.touched(now).copy(deletedAt = before.sync.deletedAt))
                }
                schedule.upsertBlock(restored)
            }
            db.recalcRestrictionFlags(now)
        }
    }

    /**
     * Склейка запретов «на все места», записанных до шага 5.3ю по одному на место (`RestrictionRules.allPlacesMerges`):
     * один становится «Все места», остальные мягко удаляются — изменения уходят на сервер, как обычная правка.
     * Вызывается при открытии приложения; повторный вызов ничего не меняет. Возвращает, сколько запретов вышло.
     */
    suspend fun mergeAllPlaces(): Int {
        val now = clock()
        var merged = 0
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val places = reference.locations().filter { !it.archived }.map { it.id }.toSet()
            val own = schedule.blocks().filter { it.scope == Scope.COACH && it.sync.coachId == coach.id && it.kind == BlockKind.RESTRICTION }
            val byId = own.associateBy { it.id }
            val merges = RestrictionRules.allPlacesMerges(own.map { it.toRestriction() }, places)
            merges.forEach { merge ->
                val keep = byId.getValue(merge.keep)
                schedule.upsertBlock(keep.copy(locationId = Restriction.ALL_PLACES, sync = keep.sync.touched(now)))
                merge.drop.forEach { id ->
                    val drop = byId.getValue(id)
                    schedule.upsertBlock(drop.copy(sync = drop.sync.deleted(now)))
                }
            }
            if (merges.isNotEmpty()) db.recalcRestrictionFlags(now)
            merged = merges.size
        }
        return merged
    }

    private suspend fun own(id: String): ScheduleBlockEntity? =
        schedule.block(id)?.takeIf { it.sync.deletedAt == null && it.scope == Scope.COACH }
}
