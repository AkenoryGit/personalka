package com.akenory.personalka.data.calendar

import androidx.room3.withWriteTransaction
import com.akenory.personalka.data.clients.ClientReliability
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.entity.ClientEntity
import com.akenory.personalka.data.db.entity.GroupEntity
import com.akenory.personalka.data.db.entity.LocationEntity
import com.akenory.personalka.data.db.entity.TrainingEntity
import com.akenory.personalka.data.db.entity.TrainingTypeEntity
import com.akenory.personalka.data.groups.sharing
import com.akenory.personalka.data.reminders.ReminderSettingsRepository
import com.akenory.personalka.data.restrictions.RestrictionRepository
import com.akenory.personalka.data.restrictions.placed
import com.akenory.personalka.data.restrictions.placement
import com.akenory.personalka.data.restrictions.recalcRestrictionFlags
import com.akenory.personalka.data.restrictions.toRestriction
import com.akenory.personalka.data.results.ResultRepository
import com.akenory.personalka.data.series.Undo
import com.akenory.personalka.data.training.DiaryRepository
import com.akenory.personalka.data.training.EditScope
import com.akenory.personalka.data.training.SaveResult
import com.akenory.personalka.data.training.TrainingCardRepository
import com.akenory.personalka.data.training.TrainingRepository
import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.calendar.BadgeFacts
import com.akenory.personalka.domain.calendar.CalendarBadge
import com.akenory.personalka.domain.calendar.CalendarBadges
import com.akenory.personalka.domain.calendar.CalendarDrag
import com.akenory.personalka.domain.calendar.CalendarViews
import com.akenory.personalka.domain.calendar.MoveProblem
import com.akenory.personalka.domain.calendar.ZoneKind
import com.akenory.personalka.domain.calendar.ZoneSpan
import com.akenory.personalka.domain.client.ClientName
import com.akenory.personalka.domain.client.ClientRules
import com.akenory.personalka.domain.client.Reliability
import com.akenory.personalka.domain.format.BlockWho
import com.akenory.personalka.domain.format.CalendarFormat
import com.akenory.personalka.domain.format.CoCoachingFormat
import com.akenory.personalka.domain.format.PersonalFormat
import com.akenory.personalka.domain.format.ZoneFormat
import com.akenory.personalka.domain.model.ParticipationStatus
import com.akenory.personalka.domain.model.Scope
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.model.TrainingStatus
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.PersonalAlert
import com.akenory.personalka.domain.restriction.PersonalRules
import com.akenory.personalka.domain.restriction.Restriction
import com.akenory.personalka.domain.restriction.RestrictionHit
import com.akenory.personalka.domain.restriction.RestrictionRules
import com.akenory.personalka.domain.restriction.WorkSchedule
import com.akenory.personalka.domain.training.DiaryRules
import com.akenory.personalka.domain.training.TrainingTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/**
 * Тренировка в календаре (5.3) — всё, что нужно блоку. [start] — время клуба.
 *
 * @param title «Иванов И.», «Петров / Сидоров», «Сб 9:00 ББ (12)» — в строках «Главной».
 * @param name имя в календаре — на блоке, в «Месяце» и «Списке»: «Иванов Иван», «Петров Пётр / Сидоров Олег».
 * @param typeShort короткое название типа — на блоке: «ПТ», «Груд».
 * @param typeName полное название типа — в строках «Месяца» и «Списка»: «Грудничковое · ДБ · 30 мин».
 * @param color ключ цвета места (`Location.color`): у каждой темы свои тона.
 * @param color2 второй цвет перехода места (`Location.color2`, шаг 5.13в): блок — переливом от [color] к нему.
 * @param shade оттенок типа (`TrainingType.shade`): 1 — светлый … 4 — тёмный; фон блока — цвет места этим оттенком.
 * @param badges значки по важности (`CalendarBadges`); сколько из них видно, решает высота блока.
 * @param marked проведена или в ней отмечены пришедшие: в будущее её не перенести (`CalendarDrag.problem`).
 * @param done проведена; [group] — групповая (тип GROUP): для «Главной» (5.2).
 * @param who кто ведёт группу — плашка на блоке и строка «Месяца» и «Списка» (шаги 3.9л, 3.9п): только с совместным
 *   ведением, у каждой неотменённой групповой, и у своей «один» тоже.
 */
data class CalendarTraining(
    val id: String,
    val start: LocalDateTime,
    val durationMin: Int,
    val title: String,
    val typeShort: String,
    val placeId: String,
    val placeShort: String,
    val color: String,
    val cancelled: Boolean,
    val badges: List<CalendarBadge> = emptyList(),
    val color2: String = "",
    val marked: Boolean = false,
    val shade: Int = ReferenceRules.SHADE_LIGHT,
    val typeName: String = typeShort,
    val done: Boolean = false,
    val group: Boolean = false,
    val name: String = title,
    val who: BlockWho? = null,
    /** Надёжность клиента запланированной ПТ или сплита (шаг 3.14а); «новый» и выключенная — `null`. */
    val reliability: Reliability? = null,
)

/** Что вышло из переноса тренировки (5.3). */
sealed interface MoveResult {
    /** Перенесено; [undo] — для «Отменить». */
    data class Moved(val undo: Undo) : MoveResult

    /**
     * Тренировка серии (4.4): ничего не записано, нужен ответ «Только эту — [date]» или «Эту и следующие»;
     * [question] — «Никитин А. · каждый вт и чт, 12:00. Новое время — 12:30–13:20.»
     */
    data class AskScope(val question: String, val date: LocalDate) : MoveResult

    /**
     * Новое время под запретом того же места (4.5): ничего не записано, нужно окно «Поставить всё равно?»
     * со строкой на каждый запрет — «Малый бассейн 17:00–18:30: групповая тренировка».
     */
    data class Confirm(val conflicts: List<String>) : MoveResult

    /** Не перенесено: [problem] — почему; `null` — тренировки уже нет или время не помещается в сутки. */
    data class Refused(val problem: MoveProblem?) : MoveResult
}

/**
 * Скопированная тренировка (5.3): тип, место, длительность и клиенты в порядке записи или группа. Её предлагает
 * «Вставить скопированную» в форме новой тренировки (5.5).
 */
data class TrainingCopy(
    val typeId: String,
    val locationId: String,
    val durationMin: Int,
    val clientIds: List<String>,
    val groupId: String?,
)

/**
 * Зона дня (5.3): дежурство или запрет в день [date], минуты суток [start]–[end] по часам клуба; конец 1440 — полночь.
 *
 * @param id id запрета или тренировки-дежурства.
 * @param placeId место: фильтр мест в шапке скрывает зоны других мест (шаг 1.12).
 * @param color ключ цвета места дежурства; у запрета пусто — штриховка нейтральная.
 * @param title заголовок окна по нажатию: «Запрет» или название типа дежурства.
 * @param text строка окна: «ДБ 17:00–18:00 — групповая тренировка».
 * @param label подпись на самой зоне: «ДБ · групповая тренировка», «Дежурство · ББ».
 * @param repeat как повторяется запрет — «Каждый вт и чт»; у дежурства пусто.
 * @param coverFor у дежурства — за кого тренер дежурит: «Александра»; своё дежурство и запрет — `null`.
 * @param editable окно зоны показывает «Изменить»: дежурство и свой запрет; запрет клуба меняет администратор (этап 2).
 */
data class CalendarZone(
    val id: String,
    val kind: ZoneKind,
    val date: LocalDate,
    val start: Int,
    val end: Int,
    val placeId: String,
    val placeShort: String,
    val color: String,
    val title: String,
    val text: String,
    val label: String,
    val repeat: String?,
    val editable: Boolean = true,
    val coverFor: String? = null,
    /** Дежурство уже «Проведено» — удаление спрашивает «Удалить прошедшее дежурство?» (шаг 5.3р). */
    val done: Boolean = false,
    /** Запрет повторяется — удаление спрашивает «Только этот день / Этот и все следующие» (шаг 5.3р). */
    val repeating: Boolean = false,
    /** Причина запрета — для общей подписи запретов одного времени (шаг 5.3ю); у дежурства пусто. */
    val reason: String = "",
    /** Личное дело, на которое можно ставить тренировки (шаг 5.10е): рисуется бледнее, время не занято. */
    val free: Boolean = false,
    /** Второй цвет перехода личного дела (шаг 5.14е): заливка — переливом от [color]. */
    val color2: String = "",
    /** Заметка дела или напоминания (шаг 5.49а): в окне по нажатию. */
    val note: String = "",
    /** Напоминание в этот день отмечено «Сделано» (шаг 5.49а). */
    val marked: Boolean = false,
) {
    /** Запрет на все места (шаг 5.3ю): виден при любом фильтре места. */
    val allPlaces: Boolean get() = kind == ZoneKind.RESTRICTION && placeId == Restriction.ALL_PLACES

    /** Видна ли зона при фильтре места [placeId] (пусто — все места). */
    fun shownIn(placeId: String?): Boolean =
        placeId == null || allPlaces || this.placeId == placeId || kind == ZoneKind.PERSONAL || kind == ZoneKind.TRAVEL || kind == ZoneKind.REMINDER

    val span: ZoneSpan get() = ZoneSpan(id, kind, start, end)

    /** Запись в таблице запретов: у дороги — её дело (шаг 5.10е). */
    val blockId: String get() = id.substringBefore(TRAVEL_MARK)

    /** Вид записи в таблице запретов — для слов окон и сообщений (шаг 5.47): у дороги — дело. */
    val blockKind: BlockKind
        get() = when (kind) {
            ZoneKind.PERSONAL, ZoneKind.TRAVEL -> BlockKind.PERSONAL
            ZoneKind.REMINDER -> BlockKind.REMINDER
            else -> BlockKind.RESTRICTION
        }

    companion object {
        /** Метка дороги в id зоны: «id|до», «id|после» — две зоны одного дела. */
        const val TRAVEL_MARK = '|'

        /**
         * Личное дело в его день (шаг 5.10е): [color] — цвет личных дел из настроек. Дорога — отдельные зоны
         * [ZoneKind.TRAVEL] до и после ([travel]), если дело занимает время.
         */
        fun personal(hit: RestrictionHit, color: String, color2: String = ""): List<CalendarZone> {
            val r = hit.restriction
            val repeat = if (r.monthly) null else ZoneFormat.repeat(r.weekdays, r.validTo)
            if (r.kind == BlockKind.REMINDER) {
                // Шаг 5.49а: окно — название, день и время, заметка; отмеченное «Сделано» — с галочкой на полосе.
                val marked = hit.date in r.doneDates
                val label = PersonalFormat.reminderLabel(r.startMinute, r.reason)
                return listOf(
                    CalendarZone(
                        id = r.id, kind = ZoneKind.REMINDER, date = hit.date, start = r.startMinute,
                        end = minOf(r.startMinute + PersonalRules.REMINDER_SPAN, ClubTime.MINUTES_PER_DAY),
                        placeId = Restriction.ALL_PLACES, placeShort = "", color = color,
                        title = r.reason, text = PersonalFormat.reminderWhen(hit.date, r.startTime),
                        label = if (marked) PersonalFormat.CHECK + label else label, repeat = repeat,
                        repeating = !r.isOneOff, reason = r.reason, note = r.note, marked = marked,
                    ),
                )
            }
            val main = CalendarZone(
                id = r.id, kind = ZoneKind.PERSONAL, date = hit.date, start = r.startMinute, end = r.endMinute,
                placeId = Restriction.ALL_PLACES, placeShort = "", color = color, color2 = color2,
                title = PersonalFormat.EDIT_TASK_TITLE,
                text = PersonalFormat.taskText(r.reason, r.startMinute, r.endMinute, if (r.blocksTrainings) r.travelMinutes else 0),
                label = if (r.blocksTrainings) r.reason else PersonalFormat.freeLabel(r.reason),
                repeat = repeat, repeating = !r.isOneOff, reason = r.reason, free = !r.blocksTrainings, note = r.note,
            )
            val travel = if (r.blocksTrainings) r.travelMinutes else 0
            if (travel <= 0) return listOf(main)
            fun road(part: String, from: Int, to: Int) = main.copy(
                id = r.id + TRAVEL_MARK + part, kind = ZoneKind.TRAVEL, start = from, end = to,
                label = PersonalFormat.travelLabel(travel),
            )
            return listOfNotNull(
                road("before", (r.startMinute - travel).coerceAtLeast(0), r.startMinute).takeIf { r.startMinute > 0 },
                main,
                road("after", r.endMinute, (r.endMinute + travel).coerceAtMost(ClubTime.MINUTES_PER_DAY)).takeIf { r.endMinute < ClubTime.MINUTES_PER_DAY },
            )
        }

        /**
         * Запрет в его день. [placeShort] — «ББ» или «Все места»; [color] — ключ цвета места, у «Все места» пусто:
         * штриховка запрета — цвета места, у «Все места» — цвета текста (шаг 5.3ю).
         */
        fun restriction(hit: RestrictionHit, placeShort: String, color: String = "", editable: Boolean = true): CalendarZone {
            val r = hit.restriction
            return CalendarZone(
                id = r.id,
                kind = ZoneKind.RESTRICTION,
                date = hit.date,
                start = r.startMinute,
                end = r.endMinute,
                placeId = hit.locationId,
                placeShort = placeShort,
                color = color,
                title = ZoneFormat.RESTRICTION,
                text = ZoneFormat.restriction(placeShort, r.startMinute, r.endMinute, r.reason),
                label = ZoneFormat.restrictionLabel(placeShort, r.reason),
                repeat = ZoneFormat.repeat(r.weekdays, r.validTo),
                editable = editable,
                repeating = !r.isOneOff,
                reason = r.reason,
            )
        }

        /** Дежурство с [start] на [minutes] минут; через полночь — до конца дня. [coverFor] — за кого дежурство. */
        fun duty(
            id: String,
            start: LocalDateTime,
            minutes: Int,
            typeName: String,
            placeId: String,
            placeShort: String,
            color: String,
            coverFor: String? = null,
            done: Boolean = false,
            color2: String = "",
        ): CalendarZone {
            val from = ClubTime.minuteOfDay(start)
            val to = minOf(from + minutes, ClubTime.MINUTES_PER_DAY)
            return CalendarZone(
                id = id,
                kind = ZoneKind.DUTY,
                date = start.date,
                start = from,
                end = to,
                placeId = placeId,
                placeShort = placeShort,
                color = color,
                title = typeName,
                text = ZoneFormat.duty(placeShort, from, to, typeName, coverFor),
                label = ZoneFormat.dutyLabel(typeName, placeShort, coverFor),
                repeat = null,
                coverFor = coverFor,
                done = done,
                color2 = color2,
            )
        }
    }
}

/** Место в фильтре календаря (5.3): «ББ» на чипе, «Большой бассейн» в списке. */
/** [color] — ключ цвета места из палитры (шаг 5.12а: квадратики и время в «Свободных слотах»). */
data class CalendarPlace(val id: String, val shortName: String, val name: String, val color: String? = null, val color2: String = "")

/** Часы работы из настроек — часы сетки (3.2); по умолчанию — часы клуба 07:00–23:00. */
data class WorkHours(val start: LocalTime = LocalTime(7, 0), val end: LocalTime = LocalTime(23, 0))

/**
 * Календарь (ТЗ 5.3): тренировки дней с именами клиентов, типом, местом и значками; дежурства и запреты — зоны
 * под тренировками; часы сетки и шаг перетаскивания; перенос, «Копировать» и «Пропустить этот день».
 * Создание и изменение тренировок (5.5) — [forms]: календарь и форма пишут через одно и то же.
 *
 * @param clock миллисекунды UTC; тесты подставляют свои часы.
 */
class CalendarRepository(
    private val db: PersonalkaDatabase,
    // Виды оплаты аккаунта: для строки оплаты «Каждый своих» в карточке (шаг 5.3м).
    private val payTypes: Flow<Boolean> = flowOf(true),
    private val clock: () -> Long,
) {
    internal fun withTrustedAssistantClock(clock:()->Long)=CalendarRepository(db,payTypes,clock)
    private val trainings = db.trainingDao()
    private val clients = db.clientDao()
    private val reference = db.referenceDao()
    private val coaches = db.coachDao()
    private val schedule = db.scheduleDao()
    private val reliability = ClientReliability(db)

    val workHours: Flow<WorkHours> = coaches.observeSettings().map { settings ->
        if (settings == null) WorkHours() else WorkHours(settings.workDayStart, settings.workDayEnd)
    }

    /** Шаг перетаскивания из настроек (3.2): 5, 10, 15 или 30 минут. */
    val dragStep: Flow<Int> = coaches.observeSettings().map { it?.dragStepMinutes ?: CalendarDrag.STEP_DEFAULT }

    /** Дней в разложенном виде из настроек (3.2): вид разложенного экрана, пока тренер не выбрал другой. */
    val weekViewDays: Flow<Int> = coaches.observeSettings().map { it?.weekViewDays ?: CalendarViews.DAY_COUNTS.first() }

    /** Места для фильтра в шапке (5.3) — действующие, в порядке тренера; архивные не фильтруются отдельно. */
    val places: Flow<List<CalendarPlace>> = reference.observeLocations().map { list ->
        list.filter { !it.archived }.map { CalendarPlace(it.id, it.shortName, it.name, it.color, it.color2) }
    }

    private val copiedState = MutableStateFlow<TrainingCopy?>(null)

    /** Последняя скопированная тренировка; живёт, пока приложение открыто. */
    val copied: StateFlow<TrainingCopy?> = copiedState.asStateFlow()

    /** Форма тренировки и дежурства (5.5): создание, изменение, продление серий. */
    val forms: TrainingRepository = TrainingRepository(db, clock, copied)

    /** Карточка тренировки (5.4) и отмена (5.6): «Проведено», отметка детей, «Вернуть», «Удалить». */
    val cards: TrainingCardRepository = TrainingCardRepository(db, payTypes, clock)

    /** Дневник (5.7): поля по типу, черновик при каждом вводе, «План на следующую», «Следующая без дневника». */
    val diaries: DiaryRepository = DiaryRepository(db, clock)

    /** «Добавить результат» в карточке тренировки (5.11): день и клиенты подставлены. */
    val results: ResultRepository = ResultRepository(db, clock)

    /** Форма запрета (5.5): свои запреты, «Удалить запрет» и «Отменить». */
    val restrictions: RestrictionRepository = RestrictionRepository(db, clock)

    /** Поиск по календарю и «Мои дела» (5.3, шаг 5.48а). */
    val search: CalendarSearchRepository = CalendarSearchRepository(db)

    /** Свободные слоты (4.13, 5.13). */
    val slots: FreeSlotRepository = FreeSlotRepository(db)

    /** Раздел «Календарь» в настройках (5.16): часы, шаг, горизонт серий, «Отпуск», списки запретов и дежурств. */
    val settings: CalendarSettingsRepository = CalendarSettingsRepository(db, clock, forms)

    /** «Дневник и напоминания» в настройках (5.16, 5.19): дневник, автоотметка, сводка, мгновенные напоминания. */
    val reminders: ReminderSettingsRepository = ReminderSettingsRepository(db, clock)

    /**
     * Тренировки, которые начинаются в дни с [from] по [to] не включая, по времени; отменённые тоже.
     * Дежурств среди них нет: в календаре они не блоки, а зоны ([zones]).
     */
    fun trainings(from: LocalDate, to: LocalDate): Flow<List<CalendarTraining>> {
        val start = LocalDateTime(from, LocalTime(0, 0))
        val end = LocalDateTime(to, LocalTime(0, 0))
        val names = combine(
            reference.observeTrainingTypes(),
            reference.observeLocations(),
            clients.observeGroups(),
            clients.observeAllClients(),
            db.moneyDao().observeColleagues(),
        ) { types, places, groups, people, colleagues ->
            Names(
                types.associateBy { it.id },
                places.associateBy { it.id },
                groups.associateBy { it.id },
                people.associateBy { it.id },
                colleagues.associate { it.id to it.name },
            )
        }
        return combine(
            trainings.observeTrainingsBetween(start, end),
            trainings.observeParticipationsBetween(start, end),
            names,
            coaches.observeSettings(),
            reliability.observe(),
        ) { list, participations, n, settings, reliable ->
            val byTraining = participations.groupBy { it.trainingId }
            val diaryEnabled = settings?.diaryEnabled ?: false
            val coCoaching = settings?.coCoachingEnabled == true
            // Дежурства — не блоки, но по ним видно, какая тренировка стоит поверх дежурства.
            val duties = list.filter { n.types[it.typeId]?.kind == TrainingKind.DUTY }.map { it.placed(isDuty = true) }
            list.mapNotNull { t ->
                val type = n.types[t.typeId]
                if (type?.kind == TrainingKind.DUTY) return@mapNotNull null
                // Клиенты — в порядке, в котором их добавляли: «Петров / Сидоров» не меняется местами.
                val people = byTraining[t.id].orEmpty().sortedWith(compareBy({ it.sync.createdAt }, { it.id }))
                val cancelled = t.status == TrainingStatus.CANCELLED
                // Детей группы в скобках — тех, кого ждут; у отменённой — всех, кто был записан.
                val waiting = if (cancelled) people.size else people.count { it.status != ParticipationStatus.CANCELLED && it.status != ParticipationStatus.CANCELLED_CHARGED }
                val badges = CalendarBadges.of(
                    BadgeFacts(
                        cancelled = cancelled,
                        charged = people.any { it.status == ParticipationStatus.CANCELLED_CHARGED },
                        overRestriction = t.overRestriction,
                        noDiary = DiaryRules.missing(t.status, diaryEnabled, type?.diaryFact == true, t.fact),
                        // Торт (шаг 3.9р): именинник среди тех, кого ждут; отменивший себя — не в счёт.
                        birthday = people.any { p ->
                            p.status != ParticipationStatus.CANCELLED && p.status != ParticipationStatus.CANCELLED_CHARGED &&
                                n.clients[p.clientId]?.birthDate?.let { ClientRules.isBirthday(it, t.start.date) } == true
                        },
                        overDuty = RestrictionRules.dutyOverlaps(t.placement(isDuty = false), duties).isNotEmpty(),
                        done = t.status == TrainingStatus.DONE,
                    ),
                )
                val marked = t.status == TrainingStatus.DONE || people.any { it.status == ParticipationStatus.ATTENDED }
                val names = people.mapNotNull { n.clients[it.clientId]?.name() }
                val groupName = t.groupId?.let { n.groups[it]?.name }
                t.toCalendar(
                    title = CalendarFormat.title(names, groupName, waiting, type?.name.orEmpty()),
                    name = CalendarFormat.blockName(names, groupName, waiting, type?.name.orEmpty()),
                    type = type,
                    place = n.places[t.locationId],
                    badges = badges,
                    marked = marked,
                    // Как строка «Проводим» карточки (5.4): выключено или отменена — не видно.
                    who = if (coCoaching && !cancelled && type?.kind == TrainingKind.GROUP) CoCoachingFormat.blockWho(t.sharing(), n.colleagues) else null,
                    // Надёжность на блоке (шаг 3.14а): запланированная ПТ или сплит — самая низкая из ждущих клиентов.
                    reliability = if (t.status != TrainingStatus.PLANNED || type == null || type.kind !in BLOCK_RELIABILITY) {
                        null
                    } else {
                        people.filter { it.status == ParticipationStatus.EXPECTED }
                            .mapNotNull { reliable[it.clientId] }
                            .filter { it.percent != null }
                            .minByOrNull { it.percent!! }
                    },
                )
            }
        }
    }

    /**
     * Тренировки для «Главной» (5.2): от самой ранней запланированной (группы без отметки) или с [today] — и на
     * [HOME_DAYS] дней вперёд, где ищется «Ближайшая», если до неё далеко.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun homeTrainings(today: LocalDate): Flow<List<CalendarTraining>> =
        trainings.observeEarliestPlanned(TrainingStatus.PLANNED)
            .map { earliest -> earliest?.date?.takeIf { it < today } ?: today }
            .distinctUntilChanged()
            .flatMapLatest { from -> trainings(from, today.plus(HOME_DAYS, DateTimeUnit.DAY)) }

    /**
     * Зоны дней с [from] по [to] не включая (5.3): дежурства, кроме отменённых, и запреты — свои и клуба, во всех
     * местах. Дежурство, которое переходит за полночь, — до конца своего дня.
     */
    fun zones(from: LocalDate, to: LocalDate): Flow<List<CalendarZone>> {
        val start = LocalDateTime(from, LocalTime(0, 0))
        val end = LocalDateTime(to, LocalTime(0, 0))
        return combine(
            schedule.observeBlocks(),
            trainings.observeTrainingsBetween(start, end),
            reference.observeTrainingTypes(),
            reference.observeLocations(),
            coaches.observeSettings(),
        ) { blocks, list, types, places, settings ->
            val typeById = types.associateBy { it.id }
            val placeById = places.associateBy { it.id }
            val duties = list.mapNotNull { t ->
                val type = typeById[t.typeId]?.takeIf { it.kind == TrainingKind.DUTY } ?: return@mapNotNull null
                if (t.status == TrainingStatus.CANCELLED) return@mapNotNull null
                val place = placeById[t.locationId]
                // Свой цвет дежурства (шаг 3.9е) — чтобы заливка не сливалась с тренировками того же места.
                val color = type.dutyColor ?: place?.color.orEmpty()
                // Шаг 5.16: заливка — переходом: своего цвета дежурства или цветов места.
                val color2 = if (type.dutyColor != null) type.dutyColor2 else place?.color2.orEmpty()
                CalendarZone.duty(
                    t.id, t.start, t.durationMin, type.name, t.locationId, place?.shortName.orEmpty(), color, t.coverFor,
                    done = t.status == TrainingStatus.DONE, color2 = color2,
                )
            }
            val restrictions = blocks.filter { it.kind == BlockKind.RESTRICTION }.map { it.toRestriction() }
            // Личные дела и напоминания (шаги 5.10е, 5.10ж) — только когда включены в настройках.
            val personal = if (settings?.personalEnabled == true) {
                blocks.filter { it.kind == BlockKind.PERSONAL || it.kind == BlockKind.REMINDER }.map { it.toRestriction() }
            } else {
                emptyList()
            }
            val personalColor = settings?.personalColor ?: PersonalRules.COLOR_DEFAULT
            val personalColor2 = settings?.personalColor2.orEmpty()
            val own = blocks.filter { it.scope == Scope.COACH }.map { it.id }.toSet()
            val days = generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it < to }.toList()
            val mine = days.flatMap { date -> RestrictionRules.on(personal, date) }.flatMap { CalendarZone.personal(it, personalColor, personalColor2) }
            val hatched = days.asSequence()
                .flatMap { date -> RestrictionRules.on(restrictions, date) }
                .map { hit ->
                    CalendarZone.restriction(
                        hit,
                        ZoneFormat.restrictionPlace(hit.locationId) { placeById[it]?.shortName },
                        color = placeById[hit.locationId]?.color.orEmpty(),
                        editable = hit.restriction.id in own,
                    )
                }
                .toList()
            duties + hatched + mine
        }
    }

    /**
     * Время вне рабочего графика (шаг 5.10д) — приглушённый фон сетки: по дням, минуты от полуночи. График выключен —
     * пусто.
     */
    val offHours: Flow<(LocalDate) -> List<IntRange>> = coaches.observeSettings().map { settings ->
        val schedule = WorkSchedule.decode(settings?.workSchedule)
        val fn: (LocalDate) -> List<IntRange> = { date ->
            if (schedule == null) {
                emptyList()
            } else {
                val hours = schedule.on(date.dayOfWeek)
                if (hours == null) {
                    listOf(0 until ClubTime.MINUTES_PER_DAY)
                } else {
                    listOfNotNull(
                        (0 until hours.startMinute).takeIf { hours.startMinute > 0 },
                        (hours.endMinute until ClubTime.MINUTES_PER_DAY).takeIf { hours.endMinute < ClubTime.MINUTES_PER_DAY },
                    )
                }
            }
        }
        fn
    }

    /**
     * Личные дела и напоминания с уведомлением (шаг 5.10ж): моменты уведомлений с [from] по [to]. Личное выключено —
     * пусто.
     */
    fun observePersonalAlerts(from: LocalDate, to: LocalDate): Flow<List<PersonalAlert>> =
        combine(schedule.observeBlocks(), coaches.observeSettings()) { blocks, settings ->
            if (settings?.personalEnabled != true) {
                emptyList()
            } else {
                PersonalRules.alerts(blocks.filter { it.kind == BlockKind.PERSONAL || it.kind == BlockKind.REMINDER }.map { it.toRestriction() }, from, to)
            }
        }

    /** То же одним чтением — для проверки по будильнику. */
    suspend fun personalAlerts(from: LocalDate, to: LocalDate): List<PersonalAlert> {
        val settings = coaches.currentCoach()?.let { coaches.settings(it.id) }
        if (settings?.personalEnabled != true) return emptyList()
        val blocks = schedule.blocks().filter { it.kind == BlockKind.PERSONAL || it.kind == BlockKind.REMINDER }.map { it.toRestriction() }
        return PersonalRules.alerts(blocks, from, to)
    }

    /**
     * «Пропустить этот день» у запрета (5.3): в [date] запрет не действует, флаг «поверх запрета» у тренировок,
     * которые ещё не начались, пересчитывается без окон (4.5). Повторное нажатие ничего не меняет.
     */
    suspend fun skipRestrictionDay(restrictionId: String, date: LocalDate) = changeSkips(restrictionId) { it + date }

    /** «Отменить» после «Пропустить этот день»: в [date] запрет снова действует. */
    suspend fun unskipRestrictionDay(restrictionId: String, date: LocalDate) = changeSkips(restrictionId) { it - date }

    /**
     * Перенос перетаскиванием на [start] (5.3): длительность и место прежние; статус, план и отметки остаются —
     * перенос не отмена (4.2). Проведённую нельзя унести в будущее, отменённую — никуда.
     *
     * Ответы, которых ещё нет, возвращаются без записи, как в форме (5.5): у тренировки серии —
     * [MoveResult.AskScope], «Только эту» или «Эту и следующие» — тот же вызов со [scope] (4.4); под запретом
     * того же места — [MoveResult.Confirm], «Поставить» — тот же вызов с [confirmed]. Флаг «поверх запрета»
     * пишется вместе с временем (4.5).
     */
    suspend fun move(id: String, start: LocalDateTime, confirmed: Boolean = false, scope: EditScope? = null): MoveResult {
        val now = clock()
        val t = trainings.training(id)
        if (t == null || t.sync.deletedAt != null || TrainingTime.problem(start, t.durationMin) != null) return MoveResult.Refused(null)
        val participations = trainings.participationsOf(id)
        val marked = t.status == TrainingStatus.DONE || participations.any { it.status == ParticipationStatus.ATTENDED }
        CalendarDrag.problem(t.status, marked, start, ClubTime.now(now))?.let { return MoveResult.Refused(it) }
        val stored = forms.stored(id) ?: return MoveResult.Refused(null)
        return when (val result = forms.update(id, stored.draft.copy(start = start), scope, confirmed, checkFields = false)) {
            is SaveResult.Saved -> MoveResult.Moved(result.undo)
            is SaveResult.AskScope -> MoveResult.AskScope(result.question, result.date)
            is SaveResult.Confirm -> MoveResult.Confirm(result.conflicts)
            is SaveResult.Invalid -> MoveResult.Refused(null)
        }
    }

    /** «Отменить» после переноса: всё как было — время, флаг, серия и её пропуски. */
    suspend fun undoMove(undo: Undo) = forms.undo(undo)

    /**
     * «Копировать» в меню тренировки (5.3): запоминает тип, место, длительность и клиентов — у группы саму группу.
     * `false` — тренировки уже нет.
     */
    suspend fun copy(id: String): Boolean {
        val t = trainings.training(id)
        if (t == null || t.sync.deletedAt != null) return false
        val clientIds = if (t.groupId != null) {
            emptyList()
        } else {
            trainings.participationsOf(id).sortedWith(compareBy({ it.sync.createdAt }, { it.id })).map { it.clientId }
        }
        copiedState.value = TrainingCopy(t.typeId, t.locationId, t.durationMin, clientIds, t.groupId)
        return true
    }

    private suspend fun changeSkips(restrictionId: String, change: (Set<LocalDate>) -> Set<LocalDate>) {
        db.withWriteTransaction {
            val block = schedule.block(restrictionId)
            if (block == null || block.sync.deletedAt != null) return@withWriteTransaction
            val skips = change(block.skipDates.toSet()).sorted()
            if (skips == block.skipDates.sorted()) return@withWriteTransaction
            val now = clock()
            schedule.upsertBlock(block.copy(skipDates = skips, sync = block.sync.touched(now)))
            db.recalcRestrictionFlags(now)
        }
    }

    companion object {
        /** Насколько вперёд «Главная» ищет «Ближайшую»: дальше — «Впереди тренировок нет». */
        const val HOME_DAYS = 62
    }

    private class Names(
        val types: Map<String, TrainingTypeEntity>,
        val places: Map<String, LocationEntity>,
        val groups: Map<String, GroupEntity>,
        val clients: Map<String, ClientEntity>,
        val colleagues: Map<String, String>,
    )
}

private fun ClientEntity.name() = ClientName(lastName, firstName, middleName)

private fun TrainingEntity.toCalendar(
    title: String,
    name: String,
    type: TrainingTypeEntity?,
    place: LocationEntity?,
    badges: List<CalendarBadge>,
    marked: Boolean,
    who: BlockWho?,
    reliability: Reliability?,
) = CalendarTraining(
    id = id,
    start = start,
    durationMin = durationMin,
    title = title,
    name = name,
    typeShort = type?.shortName.orEmpty(),
    typeName = type?.name.orEmpty(),
    placeId = locationId,
    placeShort = place?.shortName.orEmpty(),
    color = place?.color.orEmpty(),
    color2 = place?.color2.orEmpty(),
    shade = type?.shade ?: ReferenceRules.SHADE_LIGHT,
    cancelled = status == TrainingStatus.CANCELLED,
    badges = badges,
    marked = marked,
    done = status == TrainingStatus.DONE,
    group = type?.kind == TrainingKind.GROUP,
    who = who,
    reliability = reliability,
)

/** На блоке календаря надёжность — у ПТ и сплита; у мини-группы она в строке каждого ребёнка карточки. */
private val BLOCK_RELIABILITY = setOf(TrainingKind.PERSONAL, TrainingKind.SPLIT)

/**
 * Подписи запретов одного дня, которые идут в одно время с одной причиной в разных местах (шаг 5.3ю): одна подпись
 * «ББ, ДБ · причина» на первом, у остальных подписи нет — иначе подписи лежат друг на друге и видна только верхняя.
 * Вызывается на уже отфильтрованных по месту зонах дня, чтобы подпись не осталась на скрытом месте.
 */
fun List<CalendarZone>.joinRestrictionLabels(): List<CalendarZone> {
    val groups = filter { it.kind == ZoneKind.RESTRICTION && !it.allPlaces }.groupBy { Triple(it.start, it.end, it.reason.trim()) }
    if (groups.values.none { it.size > 1 }) return this
    val label = HashMap<Pair<ZoneKind, String>, String>()
    groups.values.filter { it.size > 1 }.forEach { same ->
        same.forEachIndexed { index, zone ->
            label[zone.kind to zone.id] = if (index == 0) ZoneFormat.restrictionLabel(same.map { it.placeShort }.distinct(), zone.reason) else ""
        }
    }
    return map { zone -> label[zone.kind to zone.id]?.let { zone.copy(label = it) } ?: zone }
}
