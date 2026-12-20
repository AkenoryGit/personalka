package com.akenory.personalka.data.training

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.clients.ClientReliability
import com.akenory.personalka.data.clients.adultOn
import com.akenory.personalka.data.clients.freedSlot
import com.akenory.personalka.data.clients.newClientEntity
import com.akenory.personalka.data.clients.recordFreed
import com.akenory.personalka.data.clients.similarClient
import com.akenory.personalka.data.clients.unarchiveClient
import com.akenory.personalka.data.clients.waitingLine
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.entity.ClientEntity
import com.akenory.personalka.data.db.entity.CoachSettingsEntity
import com.akenory.personalka.data.db.entity.GroupMemberEntity
import com.akenory.personalka.data.db.entity.ParticipationEntity
import com.akenory.personalka.data.db.entity.ScheduleBlockEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.data.groups.member
import com.akenory.personalka.data.groups.sharing
import com.akenory.personalka.data.groups.toSeriesTraining
import com.akenory.personalka.data.groups.with
import com.akenory.personalka.data.money.SalaryRepository
import com.akenory.personalka.data.money.SptRepository
import com.akenory.personalka.data.money.reconcileSpt
import com.akenory.personalka.data.restrictions.placed
import com.akenory.personalka.data.restrictions.placement
import com.akenory.personalka.data.restrictions.restrictions
import com.akenory.personalka.data.restrictions.restrictionsOf
import com.akenory.personalka.data.series.Recorder
import com.akenory.personalka.data.series.Undo
import com.akenory.personalka.data.series.restore
import com.akenory.personalka.data.series.toSeries
import com.akenory.personalka.data.series.write
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.client.ClientDraft
import com.akenory.personalka.domain.client.ClientName
import com.akenory.personalka.domain.client.ClientRules
import com.akenory.personalka.domain.client.Reliability
import com.akenory.personalka.domain.client.ReliabilityRules
import com.akenory.personalka.domain.format.CalendarFormat
import com.akenory.personalka.domain.format.ClientFormat
import com.akenory.personalka.domain.format.CoCoachingFormat
import com.akenory.personalka.domain.format.PeriodCancelFormat
import com.akenory.personalka.domain.format.SalaryFormat
import com.akenory.personalka.domain.format.TrainingCardFormat
import com.akenory.personalka.domain.format.ZoneFormat
import com.akenory.personalka.domain.group.GroupRules
import com.akenory.personalka.domain.model.ClientStatus
import com.akenory.personalka.domain.model.ConductedBy
import com.akenory.personalka.domain.model.Owner
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.money.CoCoachingRules
import com.akenory.personalka.domain.money.SalaryMonthRules
import com.akenory.personalka.domain.money.Sharing
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.RestrictionRules
import com.akenory.personalka.domain.series.Series
import com.akenory.personalka.domain.series.SeriesChanges
import com.akenory.personalka.domain.series.SeriesRules
import com.akenory.personalka.domain.training.CancelReasons
import com.akenory.personalka.domain.training.CancelRules
import com.akenory.personalka.domain.training.CarryChoice
import com.akenory.personalka.domain.training.CarryStep
import com.akenory.personalka.domain.training.ClientOutcome
import com.akenory.personalka.domain.training.DiaryRules
import com.akenory.personalka.domain.training.ParticipantState
import com.akenory.personalka.domain.training.PeriodCancelRules
import com.akenory.personalka.domain.training.PeriodSlot
import com.akenory.personalka.domain.training.PlanCarryRules
import com.akenory.personalka.domain.training.ReturnStep
import com.akenory.personalka.domain.training.StatusRules
import com.akenory.personalka.domain.training.StatusSettings
import com.akenory.personalka.domain.training.TrainingCardRules
import com.akenory.personalka.domain.training.TrainingState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/**
 * Клиент в карточке тренировки: «Носова Е.» и его итог (4.1); [guest] — ребёнок «на раз» в группе (5.4, 5.10);
 * [behavior] — поведение из дневника (5.7).
 */
data class CardClient(
    val id: String,
    val name: String,
    val state: ParticipantState,
    val outcome: ClientOutcome,
    val guest: Boolean = false,
    val behavior: String? = null,
    val erased: Boolean = false,
    /** Ребёнок коллеги в группе «Каждый своих» (4.8, шаг 5.3м): в строке подпись с именем коллеги. */
    val colleagueKid: Boolean = false,
    /** Фамилия и имя полностью — для «Поделиться» пришедшими (шаг 5.3п); удалённый — `null`. */
    val fullName: ClientName? = null,
)

/**
 * Кого можно добавить «на раз» (5.4): действующий клиент, которого нет в тренировке. [name] — «Белов Артём»,
 * как в выборе «В состав» (5.10); [adult] — взрослых в списке без поиска не показывают.
 */
/** Кого можно добавить «на раз»; [archived] — из архива (шаг 5.25): только в поиске, бледно, выбор возвращает. */
data class GuestChoice(val id: String, val name: ClientName, val birthDate: LocalDate?, val adult: Boolean, val archived: Boolean = false)

/**
 * Всё, что показывает карточка тренировки (ТЗ 5.4). [state] — для правил статусов и кнопок.
 *
 * @param title «Орлов М.», «Ковалёв / Ковалёва», «Сб 9:00 ББ (12)».
 * @param seriesWeekdays дни серии — «каждый вт и чт»; разовая — `null`.
 * @param warnings «Поверх запрета · …», «Поверх дежурства · …».
 * @param skippable «Пропустить дату серии»: будущая тренировка серии без отметок и списаний (4.4).
 * @param noDiary проведена, а дневник не заполнен — строка с оранжевой точкой.
 * @param keepsDiary дневник включён (3.2) и у типа есть его поля (3.3) — кнопка «Дневник» (5.4).
 * @param carriedTo у отменённой — куда перенесён её план (4.3): «План перенесён на вт 27.10».
 * @param sharing у группы с совместным ведением (3.2) — «Числится на» и «Проводим» (шаг 3.7г); иначе `null`.
 */
data class TrainingCard(
    val id: String,
    val state: TrainingState,
    val title: String,
    val typeShort: String,
    val placeShort: String,
    val groupId: String?,
    val seriesWeekdays: Set<DayOfWeek>?,
    val clients: List<CardClient>,
    val plan: String?,
    val fact: String?,
    val warnings: List<String>,
    val skippable: Boolean,
    val noDiary: Boolean,
    val settings: StatusSettings,
    val keepsDiary: Boolean = false,
    val carriedTo: LocalDate? = null,
    val sharing: CardSharing? = null,
    val birthdays: List<String> = emptyList(),
    /** Запланированная ПТ, сплит или мини-группа: у клиентов видна надёжность (шаг 3.14). */
    val reliable: Boolean = false,
    /** Надёжность клиентов по id; только у [reliable]. */
    val reliability: Map<String, Reliability> = emptyMap(),
    /** Группа «Каждый своих» с совместным ведением (шаг 5.3м): имя коллеги — для подписей «Лена» и «Чей». */
    val eachOwnColleague: String? = null,
    /** Строка оплаты «Каждый своих»: «мои 7 × 270 ₽ = 1 890 ₽ · Лены 5: отдаёте 1 262,25 ₽» (шаг 5.3м). */
    val payLine: String? = null,
    /** Название группы без числа детей — для «Поделиться» пришедшими (шаг 5.3п); без группы — название типа. */
    val groupName: String = "",
    /** Ключ цвета места (`Location.color`): шапка карточки этим цветом (шаг 5.11в). */
    val placeColor: String? = null,
    /** Второй цвет перехода места (шаг 5.14г): шапка — переливом, как блок в календаре. */
    val placeColor2: String = "",
) {
    /** Итог для метки статуса: у одного клиента — его итог («Отмена со списанием»), иначе — тренировки. */
    val outcome: ClientOutcome
        get() = clients.singleOrNull()?.takeIf { state.kind != TrainingKind.GROUP }?.outcome ?: when (state.status) {
            TrainingStatus.PLANNED -> ClientOutcome.PLANNED
            TrainingStatus.DONE -> ClientOutcome.DONE
            TrainingStatus.CANCELLED -> ClientOutcome.CANCELLED
        }

    fun client(id: String): CardClient? = clients.firstOrNull { it.id == id }
}

/**
 * «Числится на» и «Проводим» групповой тренировки (5.4, шаг 3.7г): [names] — имена всех коллег для строк,
 * [choices] — кого можно выбрать: действующие и уже выбранный, даже если он в архиве.
 */
data class CardSharing(val sharing: Sharing, val names: Map<String, String>, val choices: List<Pair<String, String>>)

/** Что отменит «Не будет на период»: [charged] — сколько из [count] со списанием (начинаются слишком скоро). */
data class PeriodPreview(val count: Int, val first: LocalDate?, val last: LocalDate?, val charged: Int) {
    companion object {
        val EMPTY = PeriodPreview(0, null, null, 0)
    }
}

/** Число действительно отменённых занятий и одно действие для возврата всего периода. */
data class PeriodCancellation(val count: Int, val message: String, val undo: Undo)

/**
 * Что вышло из действия карточки: [message] — для сообщения с «Отменить» (5.20). `null` у действия — ничего не сделано.
 * [carry] или [uncarry] — сначала вопрос о плане (4.3), сообщение — после ответа ([TrainingCardRepository.carry],
 * [TrainingCardRepository.uncarry]).
 */
data class CardResult(val message: String, val undo: Undo, val carry: CarryAsk? = null, val uncarry: UncarryAsk? = null)

/**
 * Вопрос «У следующей тренировки уже есть план» (4.3): [whom] — «Орлов М. · вт 27.10, 17:00», [moving] — план
 * отменённой, [existing] — план следующей [toId]; [charged] — отмена со списанием, для текста сообщения.
 */
data class CarryAsk(
    val fromId: String,
    val toId: String,
    val toDate: LocalDate,
    val whom: String,
    val moving: String,
    val existing: String,
    val charged: Boolean,
)

/**
 * Вопрос при «Вернуть»: перенесённый план у следующей [toId] правили (4.3). [carried] — что переносили, [current] —
 * план сейчас, [left] — что останется после «Убрать перенесённое».
 */
data class UncarryAsk(
    val toId: String,
    val toDate: LocalDate,
    val whom: String,
    val carried: String,
    val current: String,
    val left: String?,
)

/**
 * Карточка тренировки (ТЗ 5.4) и отмена (5.6): «Проведено», отметка детей, «Отменить» со списанием или без,
 * «Вернуть», «Удалить», «Пропустить дату серии» и закрытие прошедших в конце (4.1). Статусы считают правила
 * `shared/domain` ([StatusRules], [CancelRules]); здесь — чтение и запись с «Отменить».
 *
 * @param clock миллисекунды UTC; тесты подставляют свои часы.
 */
class TrainingCardRepository internal constructor(
    private val db: PersonalkaDatabase,
    // Виды оплаты аккаунта — для строки оплаты «Каждый своих» тем же расчётом, что «Зарплата» (шаг 5.3м).
    payTypes: Flow<Boolean> = flowOf(true),
    private val clock: () -> Long,
) {
    private val salary by lazy { SalaryRepository(db, clock, payTypes) }
    private val trainings = db.trainingDao()
    private val clients = db.clientDao()
    private val reference = db.referenceDao()
    private val coaches = db.coachDao()
    private val schedule = db.scheduleDao()

    /** СПТ (4.9, шаг 3.7а): вопрос на первой оплаченной ПТ и «Купил блок со скидкой» в карточке. */
    val spt: SptRepository = SptRepository(db, clock)

    /** Надёжность клиентов (шаг 3.14) у запланированной тренировки. */
    val reliability: ClientReliability = ClientReliability(db)

    /**
     * Сверенные месяцы (4.1, «Месяц сверен» в «Зарплате»): правка тренировки такого месяца в карточке сначала
     * спрашивает «Изменится зарплата за закрытый месяц».
     */
    val closedMonths: Flow<Set<YearMonth>> = db.moneyDao().observeMonthRecords()
        .map { records -> SalaryMonthRules.closedMonths(records.map { it.month to it.closed }) }

    /** Карточка; `null` — тренировки нет (удалили). Обновляется сама после каждого действия. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun card(id: String): Flow<TrainingCard?> = trainings.observeTraining(id).flatMapLatest { t ->
        if (t == null || t.sync.deletedAt != null) return@flatMapLatest flowOf(null)
        val dayStart = LocalDateTime(t.start.date, LocalTime(0, 0))
        val dayEnd = LocalDateTime(t.start.date.plus(1, DateTimeUnit.DAY), LocalTime(0, 0))
        combine(
            trainings.observeParticipationsOf(id),
            clients.observeAllClients(),
            reference.observeTrainingTypes(),
            reference.observeLocations(),
            combine(
                coaches.observeSettings(),
                schedule.observeBlocks(),
                trainings.observeTrainingsBetween(dayStart, dayEnd),
                t.groupId?.let { clients.observeMembersOf(it) } ?: flowOf(emptyList()),
                { s, b, d, m -> CardExtras(s, b, d, m) },
            ),
        ) { people, all, types, places, (settingsRow, blocks, sameDay, members) ->
            val typeById = types.associateBy { it.id }
            val type = typeById[t.typeId]
            val kind = type?.kind ?: TrainingKind.OTHER
            val placeById = places.associateBy { it.id }
            val placeShort = placeById[t.locationId]?.shortName.orEmpty()
            val ordered = people.ordered()
            val state = t.toState(type, ordered)
            val names = all.associateBy { it.id }
            val guests = if (t.groupId == null) emptySet() else GroupRules.guests(ordered.map { it.clientId }, members.map { it.member() }, t.start.date).toSet()
            // Дети группы — по алфавиту, как в составе (5.10): новый ребёнок встаёт на своё место, а не в конец.
            // Удалённый полностью (5.9) остаётся в прошедшей тренировке без имени — строкой «Удалённый клиент» в конце,
            // чтобы состав сходился со счётом детей и зарплатой и ошибочную отметку можно было убрать.
            val inOrder = if (t.groupId == null) ordered else ordered.sortedWith(
                compareBy(nullsLast()) { p -> names[p.clientId]?.let { ClientRules.sortKey(ClientName(it.lastName, it.firstName, it.middleName)) } },
            )
            val cardClients = inOrder.map { p ->
                val c = names[p.clientId]
                CardClient(
                    id = p.clientId,
                    name = c?.let { ClientName(it.lastName, it.firstName).short } ?: TrainingCardFormat.ERASED_CLIENT,
                    state = p.toState(),
                    outcome = ClientOutcome.of(t.status, p.status),
                    guest = p.clientId in guests,
                    behavior = p.behavior?.takeIf { it.isNotBlank() },
                    erased = c == null,
                    colleagueKid = p.coach == Owner.COLLEAGUE,
                    fullName = c?.let { ClientName(it.lastName, it.firstName, it.middleName) },
                )
            }
            val group = t.groupId?.let { clients.group(it) }
            val waiting = if (t.status == TrainingStatus.CANCELLED) ordered.size else state.participants.count { !it.isCancelled }
            val series = t.seriesId?.let { schedule.series(it) }?.takeIf { it.sync.deletedAt == null }
            val clubNow = ClubTime.now(clock())
            val warnings = if (t.status == TrainingStatus.CANCELLED || kind == TrainingKind.DUTY) {
                emptyList()
            } else {
                val placement = t.placement(isDuty = false)
                val restricted = RestrictionRules.hits(placement, restrictionsOf(blocks, settingsRow)).map { hit ->
                    val where = if (hit.restriction.allPlaces && hit.restriction.kind == BlockKind.RESTRICTION) ZoneFormat.ALL_PLACES else ZoneFormat.place(hit.restriction) { placeShort }
                    TrainingCardFormat.overRestriction(ZoneFormat.restriction(where, hit.restriction.startMinute, hit.restriction.endMinute, hit.restriction.reason))
                }
                val duties = sameDay.filter { typeById[it.typeId]?.kind == TrainingKind.DUTY && it.sync.deletedAt == null }
                val overDuty = RestrictionRules.dutyOverlaps(placement, duties.map { it.placed(isDuty = true) }).map { d ->
                    val from = ClubTime.minuteOfDay(d.placement.start)
                    TrainingCardFormat.overDuty(placeById[d.placement.locationId]?.shortName.orEmpty(), from, minOf(from + d.placement.durationMin, ClubTime.MINUTES_PER_DAY))
                }
                restricted + overDuty
            }
            val cardShare = if (kind == TrainingKind.GROUP && t.status != TrainingStatus.CANCELLED && settingsRow?.coCoachingEnabled == true) cardSharing(t.sharing()) else null
            TrainingCard(
                id = t.id,
                state = state,
                title = CalendarFormat.title(
                    clients = ordered.mapNotNull { p -> names[p.clientId]?.let { ClientName(it.lastName, it.firstName, it.middleName) } },
                    groupName = group?.name,
                    groupSize = waiting,
                    typeName = type?.name.orEmpty(),
                ),
                typeShort = type?.shortName.orEmpty(),
                placeShort = placeShort,
                placeColor = placeById[t.locationId]?.color,
                placeColor2 = placeById[t.locationId]?.color2.orEmpty(),
                groupName = group?.name ?: type?.name.orEmpty(),
                groupId = t.groupId,
                seriesWeekdays = series?.weekdays,
                clients = cardClients,
                plan = t.plan?.takeIf { it.isNotBlank() },
                fact = t.fact?.takeIf { it.isNotBlank() },
                warnings = warnings,
                skippable = series != null && t.toSeriesTraining(ordered).changeableAt(clubNow),
                noDiary = DiaryRules.missing(t.status, settingsRow?.diaryEnabled ?: false, type?.diaryFact == true, t.fact),
                settings = settingsRow.statusSettings(),
                keepsDiary = (settingsRow?.diaryEnabled ?: false) && type != null &&
                    DiaryRules.fields(kind, type.diaryPlan, type.diaryFact, type.diaryBehavior).any,
                carriedTo = if (t.status == TrainingStatus.CANCELLED) trainings.trainingsCarriedFrom(t.id).firstOrNull()?.start?.date else null,
                sharing = cardShare,
                eachOwnColleague = cardShare?.takeIf { it.sharing.conductedBy == ConductedBy.EACH_OWN }?.let { cs ->
                    cs.sharing.colleague?.let { cs.names[it] } ?: SalaryFormat.COLLEAGUE
                },
                // Именинники (шаг 3.9р): «Ковалёв А. · 9 лет» — у отменённой тренировки строки нет, как и торта на блоке.
                birthdays = if (t.status == TrainingStatus.CANCELLED) emptyList() else inOrder.mapNotNull { p ->
                    val c = names[p.clientId]
                    val birth = c?.birthDate?.takeIf { !p.toState().isCancelled && ClientRules.isBirthday(it, t.start.date) }
                    birth?.let { ClientFormat.birthday(ClientName(c.lastName, c.firstName).short, it, t.start.date) }
                },
                reliable = t.status == TrainingStatus.PLANNED &&
                    (kind == TrainingKind.GROUP || ReliabilityRules.counts(kind, type?.name.orEmpty(), type?.shortName.orEmpty())),
            )
        }.combine(combine(reliability.enabled, reliability.observe(), reliability.observeGroups(), ::Triple)) { card, (on, all, groups) ->
            // Надёжность (шаг 3.14) — у запланированной ПТ и сплита; у группы и мини-группы — как ребёнок ходит
            // именно в эту группу (шаг 3.14б). Выключена в настройках (шаг 3.14а) — её нет.
            val people = card.clients.filter { !it.erased }
            val group = card.groupId
            when {
                !card.reliable || !on -> card
                card.state.kind == TrainingKind.GROUP ->
                    if (group == null) card else card.copy(reliability = people.associate { it.id to (groups[group to it.id] ?: Reliability.NONE) })
                else -> card.copy(reliability = people.associate { it.id to (all[it.id] ?: Reliability.NONE) })
            }
        }.flatMapLatest { card ->
            // «Каждый своих» (шаг 5.3м): строка оплаты — тем же расчётом месяца, что «Зарплата».
            val colleague = card.eachOwnColleague
            if (colleague == null) {
                flowOf(card)
            } else {
                salary.month(card.state.start.date.yearMonth, ClubTime.today(clock())).map { m ->
                    val pay = m.view.pay.trainings.firstOrNull { it.trainingId == card.id }
                    card.copy(payLine = pay?.let { CoCoachingFormat.eachOwnPay(it, t.owner == Owner.SELF, colleague) })
                }
            }
        }
    }

    /**
     * Кого можно добавить «на раз» в тренировку [id] (5.4): действующие клиенты, которых в ней нет (отменённые
     * в ней — тоже есть: их возвращает «Вернуть» в строке). Список без поиска и поиск — в карточке.
     */
    fun guestChoices(id: String): Flow<List<GuestChoice>> = combine(
        trainings.observeParticipationsOf(id),
        clients.observeAllClients(),
    ) { people, all ->
        val inside = people.map { it.clientId }.toSet()
        val today = ClubTime.today(clock())
        all.filter { (it.status == ClientStatus.ACTIVE || it.status == ClientStatus.ARCHIVED) && it.id !in inside }
            .map { GuestChoice(it.id, ClientName(it.lastName, it.firstName, it.middleName), it.birthDate, it.adultOn(today), it.status == ClientStatus.ARCHIVED) }
    }

    /**
     * «Добавить на раз» (5.4, 5.10): ребёнок только в этой тренировке группы, состав не меняется. Отмечать уже
     * можно — сразу «пришёл» ([TrainingCardRules.guestStatus]). `null` — нельзя: группа отменена или он уже в ней.
     */
    suspend fun addGuest(id: String, clientId: String, coach: Owner = Owner.SELF): CardResult? = addGuest(id, coach) { _, _ -> clientId }

    /** То же с новым клиентом — «Новый клиент: Белов Артём»: клиент заводится по фамилии и имени (5.8). */
    suspend fun addNewGuest(id: String, lastName: String, firstName: String, coach: Owner = Owner.SELF): CardResult? {
        val last = lastName.trim()
        val first = firstName.trim()
        if (last.isEmpty() || first.isEmpty()) return null
        return addGuest(id, coach) { coachId, now ->
            val client = newClientEntity(coachId, now, ClientDraft(last, first, sex = ClientRules.guessSex(null, last)?.sex))
            clients.upsertClient(client)
            client.id
        }
    }

    /** Похожий на нового ребёнка «на раз» (5.8, шаг 3.9о) — среди всех клиентов, и в архиве. */
    suspend fun similarGuest(lastName: String, firstName: String): ClientEntity? =
        db.similarClient(ClientName(lastName.trim(), firstName.trim()))

    /** Клиент для окна «Похожий клиент уже есть». */
    fun client(clientId: String): Flow<ClientEntity?> = clients.observeClient(clientId)

    /** «Да, выбрать» у похожего: архивный возвращается в действующие и добавляется «на раз», как [addGuest]. */
    suspend fun addSimilarGuest(id: String, clientId: String, coach: Owner = Owner.SELF): CardResult? {
        db.unarchiveClient(clientId, clock())
        return addGuest(id, clientId, coach)
    }

    /**
     * «Убрать» ребёнка «на раз» — добавили по ошибке (5.4). Детей из состава так не убрать: их отменяют или правят
     * состав группы (5.10).
     */
    suspend fun removeGuest(id: String, clientId: String): CardResult? {
        val now = clock()
        var result: CardResult? = null
        db.withWriteTransaction {
            val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val groupId = t.groupId ?: return@withWriteTransaction
            val people = trainings.participationsOf(id).ordered()
            val row = people.firstOrNull { it.clientId == clientId } ?: return@withWriteTransaction
            val state = t.toState(reference.trainingType(t.typeId), people)
            val guest = clientId in GroupRules.guests(people.map { it.clientId }, clients.membersOf(groupId).map { it.member() }, t.start.date)
            if (!TrainingCardRules.canRemoveGuest(state, guest)) return@withWriteTransaction
            val recorder = Recorder(db, now)
            recorder.saveParticipations(id, listOf(row.copy(sync = row.sync.deleted(now))))
            result = CardResult(TrainingCardFormat.guestRemoved(clientName(clientId)), recorder.undo())
        }
        return result
    }

    /** Добавить «на раз» того, кого вернёт [who] (`null` — никого); [who] зовётся, только если добавить можно. */
    private suspend fun addGuest(id: String, whose: Owner, who: suspend (coachId: String, now: Long) -> String?): CardResult? {
        val now = clock()
        var result: CardResult? = null
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val people = trainings.participationsOf(id).ordered()
            val state = t.toState(reference.trainingType(t.typeId), people)
            if (t.groupId == null || !TrainingCardRules.canAddGuest(state)) return@withWriteTransaction
            val clientId = who(coach.id, now) ?: return@withWriteTransaction
            if (people.any { it.clientId == clientId }) return@withWriteTransaction
            val recorder = Recorder(db, now)
            recorder.addParticipant(t, clientId, TrainingCardRules.guestStatus(state, ClubTime.now(now)))
            // «Чей» у ребёнка «на раз» в группе «Каждый своих» (шаг 5.3м): по умолчанию мой.
            if (whose != Owner.SELF) {
                trainings.participationRow(t.id, clientId)?.let { trainings.upsertParticipation(it.copy(coach = whose)) }
            }
            result = CardResult(TrainingCardFormat.guestAdded(clientName(clientId)), recorder.undo())
        }
        return result
    }

    /** «Проведено», у группы — «Все пришли» (4.1). `null` — уже нельзя: тренировку изменили. */
    suspend fun markDone(id: String): CardResult? = change(id) { state, now, _ ->
        if (!StatusRules.canMarkDone(state, now)) null else StatusRules.markDone(state, now) to TrainingCardFormat.MARKED_DONE
    }

    /**
     * «Снять «Проведено»» (4.1): обратно в «Запланировано». Списание, зарплата, кабинет и дело СПТ считаются
     * от статусов — откатываются сами; изменение уходит на сервер с обычной синхронизацией.
     */
    suspend fun unmarkDone(id: String): CardResult? = change(id) { state, now, settings ->
        if (!StatusRules.canUnmarkDone(state, now, settings)) null else StatusRules.unmarkDone(state, now, settings) to TrainingCardFormat.UNMARKED_DONE
    }

    /** Нажатие на ребёнка в группе (5.4): «пришёл» ⇄ «ещё не отмечен», в проведённой — ⇄ «не пришёл». */
    suspend fun toggleAttendance(id: String, clientId: String): Boolean = change(id) { state, now, _ ->
        if (!TrainingCardRules.canToggle(state, now) || state.participants.none { it.clientId == clientId }) null
        else StatusRules.toggleAttendance(state, clientId, now) to ""
    } != null

    /**
     * Отмена (5.6): [clientIds] пусто — «Всю тренировку», иначе этих клиентов; [notifiedAt] — «Когда предупредили»,
     * [charged] — переключатель «Со списанием», если тренер его трогал. Отменена вся тренировка — её план
     * переходит на следующую (4.3): молча, с вопросом ([CardResult.carry]) или в отложенный план.
     */
    suspend fun cancel(
        id: String,
        clientIds: List<String>,
        reason: String?,
        notifiedAt: LocalDateTime,
        charged: Boolean? = null,
    ): CardResult? = change(id, follow = ::carryOnCancel) { state, _, settings ->
        if (state.status == TrainingStatus.CANCELLED) return@change null
        val open = CancelRules.open(state)
        if (clientIds.any { it !in open }) return@change null
        val next = CancelRules.apply(state, clientIds, reason, notifiedAt, settings, charged)
        val message = if (clientIds.isEmpty() || next.status == TrainingStatus.CANCELLED) {
            TrainingCardFormat.cancelled(state.start, next.participants.any { it.status == ParticipationStatus.CANCELLED_CHARGED })
        } else {
            TrainingCardFormat.cancelledFor(clientIds.map { clientName(it) })
        }
        next to message
    }

    /**
     * Ответ на вопрос «У следующей уже есть план» после [cancelled]: «Добавить», «Заменить» или «Оставить как есть».
     * «Отменить» в сообщении вернёт и отмену, и перенос.
     */
    suspend fun carry(cancelled: CardResult, choice: CarryChoice): CardResult {
        val ask = cancelled.carry ?: return cancelled
        val now = clock()
        var result = CardResult(cancelled.message, cancelled.undo)
        if (choice == CarryChoice.KEEP) return result
        db.withWriteTransaction {
            val target = trainings.training(ask.toId)?.takeIf { it.sync.deletedAt == null && it.status == TrainingStatus.PLANNED } ?: return@withWriteTransaction
            val recorder = Recorder(db, now)
            recorder.saveTraining(
                target.copy(
                    plan = PlanCarryRules.carried(choice, ask.moving, target.plan),
                    planCarriedFromId = ask.fromId,
                    planCarriedText = ask.moving,
                    sync = target.sync.touched(now),
                ),
            )
            result = CardResult(TrainingCardFormat.cancelledCarried(ask.charged, target.start.date), cancelled.undo + recorder.undo())
        }
        return result
    }

    /** Ответ на вопрос при «Вернуть»: [remove] — «Убрать перенесённое», иначе «Оставить как есть». */
    suspend fun uncarry(returned: CardResult, remove: Boolean): CardResult {
        val ask = returned.uncarry ?: return returned
        val now = clock()
        var result = CardResult(TrainingCardFormat.RETURNED, returned.undo)
        db.withWriteTransaction {
            val target = trainings.training(ask.toId)?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val recorder = Recorder(db, now)
            recorder.saveTraining(
                target.copy(
                    plan = if (remove) ask.left else target.plan,
                    planCarriedFromId = null,
                    planCarriedText = null,
                    sync = target.sync.touched(now),
                ),
            )
            val message = if (remove) TrainingCardFormat.returnedUncarried(target.start.date) else TrainingCardFormat.RETURNED
            result = CardResult(message, returned.undo + recorder.undo())
        }
        return result
    }

    /** «Вернуть» у отменённой (4.1): до конца — «Запланировано», после — «Проведено»; группа ждёт отметки. */
    suspend fun restore(id: String): CardResult? = change(id, follow = ::uncarryOnReturn) { state, now, _ ->
        if (!StatusRules.canReturn(state)) null else StatusRules.returnTraining(state, now) to TrainingCardFormat.RETURNED
    }

    /** «Вернуть» одного отменённого клиента сплита или группы. */
    suspend fun restoreClient(id: String, clientId: String): CardResult? = change(id, follow = ::uncarryOnReturn) { state, now, _ ->
        if (state.participants.none { it.clientId == clientId } || !TrainingCardRules.canReturnClient(state, clientId)) null
        else StatusRules.returnClient(state, clientId, now) to TrainingCardFormat.returnClient(clientName(clientId))
    }

    /**
     * «Удалить» (5.4): любую, и проведённую тоже (шаг 5.3в) — она уходит из зарплаты, истории клиента и кабинета;
     * «Отменить» в сообщении возвращает её. Тренировка серии оставляет свою дату пропущенной — продление серии
     * её не вернёт (4.4).
     */
    suspend fun delete(id: String): CardResult? {
        val now = clock()
        var result: CardResult? = null
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val recorder = Recorder(db, now)
            recorder.deleteTraining(id)
            val series = t.seriesId?.let { schedule.series(it) }?.takeIf { it.sync.deletedAt == null }
            if (series != null && !t.seriesDetached && t.start.date !in series.skipDates) {
                val stored = series.toSeries(seriesClientIds(series.id))
                recorder.saveSeries(stored.copy(skipDates = stored.skipDates + t.start.date), coach.id)
            }
            // Дежурство удаляется из окна зоны (5.3, шаг 5.3р) — сообщение его словами.
            val duty = reference.trainingType(t.typeId)?.kind == TrainingKind.DUTY
            result = CardResult(if (duty) ZoneFormat.DUTY_DELETED else TrainingCardFormat.DELETED, recorder.alignedUndo(db, now))
            result?.let { db.recordFreed(it.undo, now) }
            db.reconcileSpt(now)
        }
        return result
    }

    /** «Пропустить дату серии» (4.4): тренировка удаляется, план переходит на следующую тренировку серии. */
    suspend fun skipDate(id: String): CardResult? {
        val now = clock()
        val clubNow = ClubTime.now(now)
        var result: CardResult? = null
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val series = t.seriesId?.let { schedule.series(it) }?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val training = t.toSeriesTraining(trainings.participationsOf(id))
            if (!training.changeableAt(clubNow)) return@withWriteTransaction
            val stored = series.toSeries(seriesClientIds(series.id))
            val all = trainings.trainingsOfSeries(series.id).map { it.toSeriesTraining(trainings.participationsOf(it.id)) }
            val changes = SeriesRules.skip(stored, training, all, clubNow)
            val duties = reference.trainingTypes().filter { it.kind == TrainingKind.DUTY }.map { it.id }.toSet()
            val recorder = Recorder(db, now)
            recorder.write(db, changes, coach.id, now, db.restrictions(), stored.pattern) { it in duties }
            result = CardResult(TrainingCardFormat.skipped(t.start.date), recorder.alignedUndo(db, now))
            result?.let { db.recordFreed(it.undo, now) }
        }
        return result
    }

    /**
     * «Удалить → Эту и все следующие» (5.4, 4.4): серия заканчивается накануне, эта и все следующие тренировки
     * серии удаляются, их планы — в отложенный план клиента или группы. Прошлое и начатое не меняется.
     */
    suspend fun deleteFollowing(id: String): CardResult? {
        val now = clock()
        val clubNow = ClubTime.now(now)
        var result: CardResult? = null
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val (stored, changes) = followingChanges(id, clubNow) ?: return@withWriteTransaction
            val duty = trainings.training(id)?.let { reference.trainingType(it.typeId) }?.kind == TrainingKind.DUTY
            val duties = reference.trainingTypes().filter { it.kind == TrainingKind.DUTY }.map { it.id }.toSet()
            val recorder = Recorder(db, now)
            recorder.write(db, changes, coach.id, now, db.restrictions(), stored.pattern) { it in duties }
            val from = changes.deleted.minOf { it.date }
            val message = if (duty) ZoneFormat.dutiesDeleted(changes.deleted.size, from)
                else TrainingCardFormat.deletedFollowing(changes.deleted.size, from)
            result = CardResult(message, recorder.alignedUndo(db, now))
            result?.let { db.recordFreed(it.undo, now) }
            db.reconcileSpt(now)
        }
        return result
    }

    /** Сколько тренировок удалит «Эту и все следующие» — для подтверждения; нельзя — `null`. */
    suspend fun followingCount(id: String): Int? =
        followingChanges(id, ClubTime.now(clock()))?.second?.deleted?.size?.takeIf { it > 0 }

    private suspend fun followingChanges(id: String, clubNow: LocalDateTime): Pair<Series, SeriesChanges>? {
        val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null } ?: return null
        val series = t.seriesId?.let { schedule.series(it) }?.takeIf { it.sync.deletedAt == null } ?: return null
        val training = t.toSeriesTraining(trainings.participationsOf(id))
        if (!training.changeableAt(clubNow)) return null
        val stored = series.toSeries(seriesClientIds(series.id))
        val all = trainings.trainingsOfSeries(series.id).map { it.toSeriesTraining(trainings.participationsOf(it.id)) }
        val changes = SeriesRules.deleteFollowing(stored, training, all, clubNow)
        return if (changes.deleted.isEmpty()) null else stored to changes
    }

    /**
     * Строка «Это время ждут: Петров К. (разово)» для панели отмены и подтверждения удаления (4.16, 5.6): кто ждёт
     * время тренировки [id], если её отменят или удалят. Никто не ждёт, прошла или дежурство — `null`.
     */
    suspend fun waitingLine(id: String): String? {
        val now = ClubTime.now(clock())
        val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null && it.status == TrainingStatus.PLANNED && it.start > now } ?: return null
        if (reference.trainingType(t.typeId)?.kind == TrainingKind.DUTY) return null
        return db.waitingLine(listOf(t.freedSlot()), now) { it.id == id }
    }

    /**
     * «Числится на» и «Проводим» групповой тренировки (5.4, шаг 3.7г): пишется в тренировку и идёт в расчёт (4.8).
     * То же, что было, — `null`. Статусы и участия не меняются.
     */
    suspend fun setSharing(id: String, sharing: Sharing): CardResult? {
        val now = clock()
        var result: CardResult? = null
        db.withWriteTransaction {
            val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val next = CoCoachingRules.normalize(sharing)
            if (next == CoCoachingRules.normalize(t.sharing())) return@withWriteTransaction
            val recorder = Recorder(db, now)
            recorder.saveTraining(t.with(next).copy(sync = t.sync.touched(now)))
            result = CardResult(TrainingCardFormat.SHARING_SAVED, recorder.undo())
        }
        return result
    }

    private suspend fun cardSharing(sharing: Sharing): CardSharing {
        val colleagues = db.moneyDao().colleagues().sortedBy { ClientRules.key(it.name) }
        val picked = setOfNotNull(sharing.ownerColleagueId, sharing.colleagueId)
        return CardSharing(
            sharing = sharing,
            names = colleagues.associate { it.id to it.name },
            choices = colleagues.filter { !it.archived || it.id in picked }.map { it.id to it.name },
        )
    }

    /** «Отменить» в сообщении: всё как было до действия. */
    suspend fun undo(undo: Undo) {
        val now = clock()
        db.withWriteTransaction {
            db.restore(undo, now)
            db.reconcileSpt(now)
        }
    }

    // --- Не будет на период (4.2а, шаг 5.3у) ---

    /** Серии для периода дальше горизонта; своё «скопированное» ему не нужно. */
    private val forms by lazy { TrainingRepository(db, clock, MutableStateFlow(null)) }

    /** Тренировки клиента [clientId], которые отменит период, по началу; уже отменённые для него — нет. */
    private suspend fun periodPicks(clientId: String, from: LocalDate, to: LocalDate, now: LocalDateTime, types: Map<String, TrainingTypeEntity>): List<TrainingEntity> {
        val list = trainings.trainingsOfClient(clientId).filter { it.start.date in from..to }
        val slots = list.map { t ->
            val mine = trainings.participationsOf(t.id).firstOrNull { it.clientId == clientId && it.sync.deletedAt == null }
            PeriodSlot(t.id, t.start, types[t.typeId]?.kind ?: TrainingKind.OTHER, t.status, mine == null || mine.toState().isCancelled)
        }
        val ids = PeriodCancelRules.picks(slots, from, to, now).map { it.id }
        val byId = list.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    /**
     * Что отменит период — до записи: сколько тренировок, первая и последняя дата, сколько из них со списанием.
     * Серии сначала продлеваются до [to] (4.4): летний отпуск лежит дальше 8 недель календаря.
     */
    suspend fun periodPreview(clientId: String, from: LocalDate, to: LocalDate): PeriodPreview {
        forms.extendSeries(until = to)
        val clubNow = ClubTime.now(clock())
        val coach = coaches.currentCoach() ?: return PeriodPreview.EMPTY
        val settings = coaches.settings(coach.id).statusSettings()
        val types = reference.trainingTypes().associateBy { it.id }
        val picks = periodPicks(clientId, from, to, clubNow, types)
        if (picks.isEmpty()) return PeriodPreview.EMPTY
        val charged = picks.count { t ->
            val state = t.toState(types[t.typeId], trainings.participationsOf(t.id).ordered())
            StatusRules.cancelClients(state, listOf(clientId), CancelReasons.TRIP, clubNow, settings).participant(clientId).status ==
                ParticipationStatus.CANCELLED_CHARGED
        }
        return PeriodPreview(picks.size, picks.first().start.date, picks.last().start.date, charged)
    }

    /**
     * «Не будет на период»: каждую тренировку клиента с [from] по [to] — отменить для него, с одной причиной, как из
     * карточки (предупредили сейчас). Отменённая целиком отдаёт план следующей после периода: у той есть свой —
     * дописывается с новой строки (вопрос на каждую здесь не задать). «Отменить» в сообщении возвращает всё.
     */
    suspend fun cancelPeriod(clientId: String, from: LocalDate, to: LocalDate, reason: String?): PeriodCancellation? {
        forms.extendSeries(until = to)
        val now = clock()
        val clubNow = ClubTime.now(now)
        var result: PeriodCancellation? = null
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val settings = coaches.settings(coach.id).statusSettings()
            val types = reference.trainingTypes().associateBy { it.id }
            val picks = periodPicks(clientId, from, to, clubNow, types)
            if (picks.isEmpty()) return@withWriteTransaction
            val recorder = Recorder(db, now)
            val whole = mutableListOf<TrainingEntity>()
            for (t in picks) {
                val people = trainings.participationsOf(t.id).ordered()
                val next = StatusRules.cancelClients(t.toState(types[t.typeId], people), listOf(clientId), reason, clubNow, settings)
                save(t, people, next, now, recorder)
                if (next.status == TrainingStatus.CANCELLED) whole += t
            }
            // Планы — после всех отмен: следующая для каждой — уже после периода.
            for (t in whole) carryAfterPeriod(t, types[t.typeId]?.kind ?: TrainingKind.OTHER, recorder, now)
            db.reconcileSpt(now)
            val done = PeriodCancellation(picks.size, PeriodCancelFormat.done(picks.size, from, to), recorder.undo())
            db.recordFreed(done.undo, now)
            result = done
        }
        return result
    }

    private suspend fun carryAfterPeriod(t: TrainingEntity, kind: TrainingKind, recorder: Recorder, now: Long) {
        val plan = t.plan?.takeIf { it.isNotBlank() } ?: return
        val people = trainings.participationsOf(t.id).ordered().map { it.clientId }
        val target = db.nextTraining(t, kind, people.toSet())
        when (PlanCarryRules.onCancel(plan, target != null, target?.plan)) {
            CarryStep.NONE -> Unit
            CarryStep.MOVE, CarryStep.ASK -> {
                target!!
                val text = PlanCarryRules.carried(CarryChoice.ADD, plan, target.plan)
                recorder.saveTraining(target.copy(plan = text, planCarriedFromId = t.id, planCarriedText = plan, sync = target.sync.touched(now)))
            }
            CarryStep.PENDING -> {
                val groupId = t.groupId
                if (groupId != null) recorder.addGroupPendingPlan(groupId, plan) else people.forEach { recorder.addPendingPlan(it, plan) }
            }
        }
    }

    /**
     * Закрытие в конце (4.1): ПТ, сплит и СПТ — «Проведено», если это включено в настройках; группа с отмеченными —
     * «Проведено», неотмеченные — «не пришёл»; дежурство — «Проведено». Вызывается при открытии приложения и каждую
     * минуту; повторный вызов ничего не меняет. Заодно дела СПТ сверяются с проведёнными СПТ (4.9, шаг 3.7а) — и после
     * правки тренировки в форме. Возвращает, сколько закрыто.
     */
    suspend fun closeEnded(): Int {
        val now = clock()
        val clubNow = ClubTime.now(now)
        var count = 0
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val settings = coaches.settings(coach.id).statusSettings()
            val types = reference.trainingTypes().associateBy { it.id }
            for (t in trainings.plannedBefore(clubNow, TrainingStatus.PLANNED)) {
                val people = trainings.participationsOf(t.id).ordered()
                val state = t.toState(types[t.typeId], people)
                val closed = StatusRules.closeAtEnd(state, clubNow, settings)
                if (closed == state) continue
                save(t, people, closed, now)
                count++
            }
            // Проведённая СПТ — дело «ждём покупку блока» (4.9, п. 1); вернули или перенесли — дело за ней.
            db.reconcileSpt(now)
        }
        return count
    }

    /**
     * Действие над одной тренировкой: [action] получает её состояние, «сейчас» и настройки и отвечает новым
     * состоянием и текстом сообщения; `null` — действие недоступно, ничего не пишется. [follow] — что ещё сделать
     * в той же записи (перенос плана); `null` от него — обычное сообщение.
     */
    private suspend fun change(
        id: String,
        follow: (suspend (TrainingEntity, TrainingState, Recorder, String) -> CardResult?)? = null,
        action: suspend (TrainingState, LocalDateTime, StatusSettings) -> Pair<TrainingState, String>?,
    ): CardResult? {
        val now = clock()
        var result: CardResult? = null
        db.withWriteTransaction {
            val coach = coaches.currentCoach() ?: return@withWriteTransaction
            val t = trainings.training(id)?.takeIf { it.sync.deletedAt == null } ?: return@withWriteTransaction
            val people = trainings.participationsOf(id).ordered()
            val (next, message) = action(t.toState(reference.trainingType(t.typeId), people), ClubTime.now(now), coaches.settings(coach.id).statusSettings())
                ?: return@withWriteTransaction
            val recorder = Recorder(db, now)
            save(t, people, next, now, recorder)
            result = follow?.invoke(t, next, recorder, message) ?: CardResult(message, recorder.undo())
            db.reconcileSpt(now)
            // Отменили — время освободилось: кто его ждёт из листа ожидания (4.16).
            result?.let { db.recordFreed(it.undo, now) }
        }
        return result
    }

    /** Новое состояние — в базу: статус, причина и время отметки тренировки, участия — только изменившиеся. */
    private suspend fun save(t: TrainingEntity, people: List<ParticipationEntity>, next: TrainingState, now: Long, recorder: Recorder = Recorder(db, now)) {
        val doneAt = next.doneAt?.let { ClubTime.toMillis(it) }
        if (t.status != next.status || t.cancelReason != next.cancelReason || t.doneAt != doneAt) {
            recorder.saveTraining(t.copy(status = next.status, cancelReason = next.cancelReason, doneAt = doneAt, sync = t.sync.touched(now)))
        }
        val byClient = next.participants.associateBy { it.clientId }
        val changed = people.mapNotNull { p ->
            val s = byClient[p.clientId] ?: return@mapNotNull null
            if (s == p.toState()) return@mapNotNull null
            p.copy(status = s.status, cancelReason = s.cancelReason, notifiedAt = s.notifiedAt, chargeOverridden = s.chargeOverridden, sync = p.sync.touched(now))
        }
        if (changed.isNotEmpty()) recorder.saveParticipations(t.id, changed)
    }

    /**
     * Перенос плана, когда тренировка [t] стала отменённой (4.3): у следующей план пуст — молча; есть план — вопрос
     * без записи; следующей нет — в отложенный план группы или каждого клиента. План отменённой остаётся у неё.
     */
    private suspend fun carryOnCancel(t: TrainingEntity, next: TrainingState, recorder: Recorder, message: String): CardResult? {
        if (t.status == TrainingStatus.CANCELLED || next.status != TrainingStatus.CANCELLED) return null
        val plan = t.plan?.takeIf { it.isNotBlank() } ?: return null
        val kind = reference.trainingType(t.typeId)?.kind ?: TrainingKind.OTHER
        // Отменены все — следующую ищем для всех, кто был записан.
        val people = trainings.participationsOf(t.id).ordered().map { it.clientId }
        val target = db.nextTraining(t, kind, people.toSet())
        val charged = next.participants.any { it.status == ParticipationStatus.CANCELLED_CHARGED }
        val now = clock()
        return when (PlanCarryRules.onCancel(plan, target != null, target?.plan)) {
            CarryStep.NONE -> null
            CarryStep.MOVE -> {
                target!!
                recorder.saveTraining(target.copy(plan = plan, planCarriedFromId = t.id, planCarriedText = plan, sync = target.sync.touched(now)))
                CardResult(TrainingCardFormat.cancelledCarried(charged, target.start.date), recorder.undo())
            }
            CarryStep.ASK -> {
                target!!
                val ask = CarryAsk(t.id, target.id, target.start.date, TrainingCardFormat.carryWhom(titleOf(target), target.start), plan, target.plan.orEmpty(), charged)
                CardResult(message, recorder.undo(), carry = ask)
            }
            CarryStep.PENDING -> {
                val groupId = t.groupId
                if (groupId != null) recorder.addGroupPendingPlan(groupId, plan) else people.forEach { recorder.addPendingPlan(it, plan) }
                CardResult(TrainingCardFormat.cancelledPending(charged), recorder.undo())
            }
        }
    }

    /**
     * Откат переноса, когда отменённую [t] вернули (4.3): перенесённый текст не меняли — уходит из следующей молча,
     * правили — вопрос ([CardResult.uncarry]). План ждал в отложенном — убирается оттуда, если он там ещё есть.
     */
    private suspend fun uncarryOnReturn(t: TrainingEntity, next: TrainingState, recorder: Recorder, message: String): CardResult? {
        if (t.status != TrainingStatus.CANCELLED || next.status == TrainingStatus.CANCELLED) return null
        val now = clock()
        val target = trainings.trainingsCarriedFrom(t.id).firstOrNull()
        if (target == null) {
            val plan = t.plan?.takeIf { it.isNotBlank() } ?: return null
            val groupId = t.groupId
            if (groupId != null) {
                val left = PlanCarryRules.onReturn(plan, clients.group(groupId)?.pendingPlan) as? ReturnStep.Remove ?: return null
                recorder.setGroupPendingPlan(groupId, left.left)
            } else {
                trainings.participationsOf(t.id).forEach { p ->
                    val left = PlanCarryRules.onReturn(plan, clients.client(p.clientId)?.pendingPlan) as? ReturnStep.Remove ?: return@forEach
                    recorder.setPendingPlan(p.clientId, left.left)
                }
            }
            return null
        }
        val carried = target.planCarriedText.orEmpty()
        return when (val step = PlanCarryRules.onReturn(carried, target.plan)) {
            ReturnStep.Nothing -> {
                recorder.saveTraining(target.copy(planCarriedFromId = null, planCarriedText = null, sync = target.sync.touched(now)))
                null
            }
            is ReturnStep.Remove -> {
                recorder.saveTraining(target.copy(plan = step.left, planCarriedFromId = null, planCarriedText = null, sync = target.sync.touched(now)))
                CardResult(TrainingCardFormat.returnedUncarried(target.start.date), recorder.undo())
            }
            is ReturnStep.Ask -> {
                val ask = UncarryAsk(target.id, target.start.date, TrainingCardFormat.carryWhom(titleOf(target), target.start), carried, target.plan.orEmpty(), step.left)
                CardResult(message, recorder.undo(), uncarry = ask)
            }
        }
    }

    /** Имя тренировки, как в календаре: «Орлов М.», «Сб 9:00 ББ (12)». */
    private suspend fun titleOf(t: TrainingEntity): String {
        val open = trainings.participationsOf(t.id).ordered().filter { !it.cancelled }
        return CalendarFormat.title(
            clients = open.mapNotNull { p -> clients.client(p.clientId)?.let { ClientName(it.lastName, it.firstName, it.middleName) } },
            groupName = t.groupId?.let { clients.group(it) }?.name,
            groupSize = open.size,
            typeName = reference.trainingType(t.typeId)?.name.orEmpty(),
        )
    }

    // Полностью «Фамилия Имя» (5.10а): у братьев и сестёр в одной группе «Фамилия И.» совпадает.
    private suspend fun clientName(id: String): String =
        clients.client(id)?.let { ClientName(it.lastName, it.firstName).short } ?: TrainingCardFormat.ERASED_CLIENT

    private suspend fun seriesClientIds(seriesId: String): List<String> =
        schedule.seriesClients(seriesId).sortedWith(compareBy({ it.sync.createdAt }, { it.id })).map { it.clientId }
}

/** Что ещё нужно карточке, кроме тренировки: настройки, запреты, тренировки того же дня, состав группы. */
private data class CardExtras(
    val settings: CoachSettingsEntity?,
    val blocks: List<ScheduleBlockEntity>,
    val sameDay: List<TrainingEntity>,
    val members: List<GroupMemberEntity>,
)

private fun List<ParticipationEntity>.ordered(): List<ParticipationEntity> = sortedWith(compareBy({ it.sync.createdAt }, { it.id }))

private fun ParticipationEntity.toState(): ParticipantState = ParticipantState(clientId, status, cancelReason, notifiedAt, chargeOverridden)

private fun TrainingEntity.toState(type: TrainingTypeEntity?, people: List<ParticipationEntity>): TrainingState = TrainingState(
    kind = type?.kind ?: TrainingKind.OTHER,
    start = start,
    durationMin = durationMin,
    status = status,
    cancelReason = cancelReason,
    participants = people.map { it.toState() },
    doneAt = doneAt?.let { ClubTime.now(it) },
    miniGroup = type != null && type.kind == TrainingKind.GROUP && ReliabilityRules.isMiniGroup(type.name, type.shortName),
)

private fun CoachSettingsEntity?.statusSettings(): StatusSettings =
    if (this == null) StatusSettings() else StatusSettings(cancelNoticeMinutes, autoDonePersonal)
