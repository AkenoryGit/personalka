package com.akenory.personalka.domain.calendar

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.format.CalendarSearchFormat
import com.akenory.personalka.domain.format.DateFormat
import com.akenory.personalka.domain.restriction.BlockKind
import com.akenory.personalka.domain.restriction.PersonalRules
import com.akenory.personalka.domain.restriction.Restriction
import com.akenory.personalka.domain.restriction.RestrictionRules
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Чип экрана поиска (ТЗ 5.3, шаг 5.48): что искать. Выбранный запоминается на телефоне по [code]. */
enum class SearchFilter(val code: String) {
    ALL("all"),
    TRAININGS("trainings"),
    TASKS("tasks"),
    ;

    val trainings: Boolean get() = this != TASKS
    val tasks: Boolean get() = this != TRAININGS

    companion object {
        fun parse(code: String?): SearchFilter = entries.firstOrNull { it.code == code } ?: ALL
    }
}

/** Что нашлось: тренировка, личное дело или напоминание. */
enum class SearchKind { TRAINING, TASK, REMINDER }

/**
 * Тренировка, как её видит поиск (шаг 5.48а): всё, по чему ищется, уже словами. Дежурств среди них нет, текста дневника
 * тоже — дневник не ищется (решение Дмитрия 04.12.2026).
 *
 * @param clients записанные клиенты, «Орлов Артём»; у группы — дети тренировки.
 * @param members состав группы на день тренировки — тоже ищется: «Орлова Мария в составе».
 */
data class SearchableTraining(
    val id: String,
    val start: LocalDateTime,
    val durationMin: Int,
    val typeShort: String,
    val typeName: String,
    val placeShort: String,
    val placeName: String,
    val color: String = "",
    val color2: String = "",
    val clients: List<String> = emptyList(),
    val groupName: String? = null,
    val members: List<String> = emptyList(),
    val cancelled: Boolean = false,
)

/**
 * Строка списка поиска. [start] и [end] — минуты суток по часам клуба; [title] и [line] — готовые слова, найденное
 * в них подсвечивается ([SearchText.ranges]). У тренировки [color], [color2] и [placeShort] — квадратик места.
 */
data class SearchHit(
    val kind: SearchKind,
    val id: String,
    val date: LocalDate,
    val start: Int,
    val end: Int,
    val title: String,
    val line: String,
    val placeShort: String = "",
    val color: String = "",
    val color2: String = "",
    val cancelled: Boolean = false,
    val repeating: Boolean = false,
) {
    val key: String get() = "$kind/$id/$date"
}

/** День списка: [title] — «Сегодня, пт 04.12», «вт 08.12». */
data class SearchDay(val date: LocalDate, val title: String, val hits: List<SearchHit>)

/**
 * Что показать (ТЗ 5.3): [ahead] — с сегодняшнего дня вперёд по порядку, [past] — от вчера назад. [complete] — впереди
 * дальше ничего нет: только тогда пишется «впереди N»; иначе список подгружается при прокрутке.
 */
data class SearchResult(val ahead: List<SearchDay>, val past: List<SearchDay>, val complete: Boolean) {
    val aheadCount: Int get() = ahead.sumOf { it.hits.size }
    val pastCount: Int get() = past.sumOf { it.hits.size }
    val isEmpty: Boolean get() = ahead.isEmpty() && past.isEmpty()

    companion object {
        val EMPTY = SearchResult(emptyList(), emptyList(), complete = true)
    }
}

/**
 * Сравнение слов поиска (ТЗ 5.3): без учёта регистра и «ё/е», совпадение с начала слова или внутри. Несколько слов —
 * каждое должно найтись (в любом поле). Буквы сравниваются по одной, поэтому места совпадений в приведённом тексте —
 * те же, что в исходном: по ним подсвечивается найденное.
 */
object SearchText {
    fun normalize(text: String): String = buildString(text.length) { text.forEach { append(fold(it)) } }

    /** Слова запроса, уже приведённые; пусто — слова нет. */
    fun words(query: String): List<String> = normalize(query).split(' ', '\t', '\n', RU_NBSP).filter { it.isNotEmpty() }.distinct()

    /** Каждое слово есть хотя бы в одном из [fields]. */
    fun matchesAll(words: List<String>, fields: List<String>): Boolean {
        val normalized = fields.map(::normalize)
        return words.all { word -> normalized.any { it.contains(word) } }
    }

    fun contains(text: String, word: String): Boolean = normalize(text).contains(word)

    /** Что подсветить в [text]: все совпадения всех [words], по порядку, пересекающиеся — слиты. */
    fun ranges(text: String, words: List<String>): List<IntRange> {
        if (words.isEmpty() || text.isEmpty()) return emptyList()
        val normalized = normalize(text)
        val found = words.flatMap { word ->
            generateSequence(normalized.indexOf(word).takeIf { it >= 0 }) { from ->
                normalized.indexOf(word, from + 1).takeIf { it >= 0 }
            }.map { it until it + word.length }.toList()
        }.sortedBy { it.first }
        val merged = ArrayList<IntRange>()
        found.forEach { range ->
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
            } else {
                merged += range
            }
        }
        return merged
    }

    private fun fold(c: Char): Char = c.lowercaseChar().let { if (it == 'ё') 'е' else it }

    private const val RU_NBSP = ' '
}

/**
 * Поиск по календарю и «Мои дела» (ТЗ 5.3, шаг 5.48а): какие тренировки и дела подходят под слово, их строки и дни.
 * Повторяющееся — каждый день отдельной строкой; тренировки серии и так лежат по одной на день.
 */
object CalendarSearch {
    /** Насколько вперёд список открывается и насколько подгружается при прокрутке, дней. */
    const val AHEAD_DAYS = 60

    /** Прошедшее у повторяющихся дел и напоминаний — не дальше года назад: иначе ежедневное засыпает «Прошло». */
    const val PAST_DAYS = 365

    /** Тренировка, если подходит под [words] (пусто — не подходит: без слова тренировки не показываются). */
    fun training(t: SearchableTraining, words: List<String>): SearchHit? {
        if (words.isEmpty()) return null
        val people = (t.clients + t.members).distinct()
        val fields = people + listOfNotNull(t.groupName, t.typeShort, t.typeName, t.placeShort, t.placeName)
        if (!SearchText.matchesAll(words, fields)) return null
        val title = CalendarSearchFormat.trainingTitle(t.typeShort.ifEmpty { t.typeName }, t.clients, t.groupName)
        val place = t.placeName.ifEmpty { t.placeShort }
        // Слово, которого не видно ни в названии, ни в месте, — значит, это ребёнок группы: «Орлова Мария в составе».
        val shown = listOf(title, place, t.typeName, t.placeShort)
        val hidden = words.filter { word -> shown.none { SearchText.contains(it, word) } }
        val member = if (hidden.isEmpty()) null else people.firstOrNull { name -> hidden.any { SearchText.contains(name, it) } }
        val from = ClubTime.minuteOfDay(t.start)
        val to = minOf(from + t.durationMin, ClubTime.MINUTES_PER_DAY)
        return SearchHit(
            kind = SearchKind.TRAINING,
            id = t.id,
            date = t.start.date,
            start = from,
            end = to,
            title = title,
            line = CalendarSearchFormat.trainingLine(from, to, member?.let(CalendarSearchFormat::member) ?: place),
            placeShort = t.placeShort,
            color = t.color,
            color2 = t.color2,
            cancelled = t.cancelled,
        )
    }

    /**
     * Свои дела и напоминания, подходящие под [words] (пусто — все: «Мои дела»), по дням с [from] по [to] не включая.
     * Запреты и рабочий график здесь не ищутся — только [BlockKind.PERSONAL] и [BlockKind.REMINDER].
     */
    fun tasks(blocks: List<Restriction>, words: List<String>, from: LocalDate, to: LocalDate): List<SearchHit> {
        val matched = blocks.filter { it.personal && (words.isEmpty() || SearchText.matchesAll(words, listOf(it.reason))) }
        if (matched.isEmpty() || from >= to) return emptyList()
        return generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it < to }
            .flatMap { date -> RestrictionRules.on(matched, date).asSequence() }
            .map { hit ->
                val r = hit.restriction
                val reminder = r.kind == BlockKind.REMINDER
                SearchHit(
                    kind = if (reminder) SearchKind.REMINDER else SearchKind.TASK,
                    id = r.id,
                    date = hit.date,
                    start = r.startMinute,
                    end = if (reminder) minOf(r.startMinute + PersonalRules.REMINDER_SPAN, ClubTime.MINUTES_PER_DAY) else r.endMinute,
                    title = r.reason,
                    line = if (reminder) CalendarSearchFormat.REMINDER_LINE else CalendarSearchFormat.taskLine(r.endMinute),
                    repeating = !r.isOneOff,
                )
            }
            .toList()
    }

    /** Есть ли у дел из [blocks], подходящих под [words], дни с [date] и позже: тогда список ещё подгрузится. */
    fun tasksGoOn(blocks: List<Restriction>, words: List<String>, date: LocalDate): Boolean =
        blocks.any { r ->
            r.personal && (words.isEmpty() || SearchText.matchesAll(words, listOf(r.reason))) &&
                if (r.isOneOff) r.date != null && r.date >= date else r.validTo == null || r.validTo >= date
        }

    /** С какого дня искать прошедшие дела и напоминания. */
    fun pastFrom(today: LocalDate): LocalDate = today.minus(PAST_DAYS, DateTimeUnit.DAY)

    /**
     * Строки по дням (ТЗ 5.3): впереди — с [today] до [until] не включая, по дням и времени; прошедшее — от вчера назад,
     * в дне — по времени. На одно время дела — после тренировок.
     */
    fun result(hits: List<SearchHit>, today: LocalDate, until: LocalDate, complete: Boolean): SearchResult {
        val order = compareBy<SearchHit>({ it.start }, { it.kind.ordinal }, { it.title }, { it.id })
        fun days(list: List<SearchHit>, descending: Boolean): List<SearchDay> {
            val byDay = list.groupBy { it.date }
            val dates = if (descending) byDay.keys.sortedDescending() else byDay.keys.sorted()
            return dates.map { date -> SearchDay(date, CalendarSearchFormat.dayTitle(date, today), byDay.getValue(date).sortedWith(order)) }
        }
        return SearchResult(
            ahead = days(hits.filter { it.date >= today && it.date < until }, descending = false),
            past = days(hits.filter { it.date < today }, descending = true),
            complete = complete,
        )
    }

    /** Время строки дела справа: «19:00». */
    fun time(hit: SearchHit): String = DateFormat.minuteOfDay(hit.start)
}
