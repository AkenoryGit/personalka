package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.client.ClientName
import com.akenory.personalka.domain.competition.ClientStart
import com.akenory.personalka.domain.competition.CollectItem
import com.akenory.personalka.domain.competition.Collected
import com.akenory.personalka.domain.competition.Collecting
import com.akenory.personalka.domain.competition.Competition
import com.akenory.personalka.domain.competition.CompetitionRules
import com.akenory.personalka.domain.competition.EntryLine
import com.akenory.personalka.domain.competition.EntryRule
import com.akenory.personalka.domain.competition.EntryTime
import com.akenory.personalka.domain.competition.Participant
import com.akenory.personalka.domain.competition.StartResult
import com.akenory.personalka.domain.format.RuText.DASH
import com.akenory.personalka.domain.format.RuText.MINUS
import com.akenory.personalka.domain.format.RuText.NBSP
import com.akenory.personalka.domain.model.Sex
import com.akenory.personalka.domain.result.SwimEvent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Строки соревнований (ТЗ 5.21): список, карточка, подбор, старты и тексты «Поделиться». */
object CompetitionFormat {
    private const val DOT = " · "

    /** «сб 12.12.2026». */
    fun dateLong(date: LocalDate): String = DateFormat.weekdayShort(date.dayOfWeek) + NBSP + DateFormat.full(date)

    /** «Бассейн 50 м» в шапке — строчными: «бассейн 50 м». */
    fun pool(poolM: Int): String = "бассейн ${ResultFormat.meters(poolM)}"

    /** Шапка карточки: «сб 12.12.2026 · бассейн 50 м · Бассейн «Олимп»». */
    fun header(c: Competition): String = listOfNotNull(dateLong(c.date), pool(c.poolM), c.place).joinToString(DOT)

    /**
     * Строка списка: «сб 12.12 · 12 участников · не всё сдали 4» (другой год — «сб 12.12.2026»; в день соревнования —
     * «сегодня»; всё сдано — «всё сдали»; пунктов нет — без этой части; участников нет — «участников пока нет»).
     */
    fun listLine(c: Competition, participants: List<Participant>, today: LocalDate): String {
        val date = when {
            c.date == today -> TODAY
            c.date.year == today.year -> DateFormat.short(c.date)
            else -> dateLong(c.date)
        }
        if (participants.isEmpty()) return date + DOT + NO_PARTICIPANTS_SHORT
        val owing = CompetitionRules.owing(c.items, participants)
        return listOfNotNull(
            date,
            participants(participants.size),
            when {
                c.items.isEmpty() -> null
                owing == 0 -> ALL_HANDED_SHORT
                else -> "не всё сдали $owing"
            },
        ).joinToString(DOT)
    }

    /** «12 участников». */
    fun participants(n: Int): String = RuText.count(n, "участник", "участника", "участников")

    /** Чип пола в условии: «Мальчики», «Девочки», «Все». */
    fun ruleSex(sex: Sex?): String = when (sex) {
        Sex.MALE -> "Мальчики"
        Sex.FEMALE -> "Девочки"
        null -> "Все"
    }

    /** «Мальчики 2010–2015»; один год — «Мальчики 2012». */
    fun rule(rule: EntryRule): String =
        ruleSex(rule.sex) + " " + if (rule.yearFrom == rule.yearTo) "${rule.yearFrom}" else "${rule.yearFrom}$DASH${rule.yearTo}"

    /** Условия одной строкой: «Мальчики 2010–2015 · Девочки 2008–2013»; условий нет — `null`. */
    fun rules(rules: List<EntryRule>): String? = rules.takeIf { it.isNotEmpty() }?.joinToString(DOT, transform = ::rule)

    /** Пункт с суммой: «Взнос 1 500 ₽»; без суммы — «Справка». */
    fun item(item: CollectItem): String = item.title + (item.amount?.let { " " + MoneyFormat.rub(it) } ?: "")

    /** Чип «что не сдано»: «Взнос · не сдали 4» или «Взнос · все сдали». */
    fun missing(item: CollectItem, missing: Int): String = item.title + DOT + if (missing == 0) "все сдали" else "не сдали $missing"

    /** «Собрано 9 000 из 12 000 ₽». */
    fun collected(c: Collected): String = "Собрано ${MoneyFormat.amount(c.got)} из ${MoneyFormat.rub(c.total)}"

    /** Подпись списка в карточке: «Участники · 9». */
    fun participantsTitle(n: Int): String = "Участники · $n"

    // --- Срок сдачи и сбор (шаг 5.42) ---

    /** Под шапкой карточки: «Сдать до пт 08.01»; срока нет или собирать нечего — `null`. */
    fun dueLine(c: Competition): String? = c.due?.takeIf { c.items.isNotEmpty() }?.let { "$DUE ${DateFormat.short(it)}" }

    /** Подсказка под «Сдать до» в форме: за сколько дней напомнит «Главная». */
    fun dueNote(due: LocalDate?): String {
        val before = "за ${RuText.count(CompetitionRules.REMIND_DAYS, "день", "дня", "дней")}"
        return if (due == null) "Необязательно. Напомним на «Главной» $before до соревнования" else "Напомним на «Главной» $before до срока"
    }

    /**
     * «Собрать к Кубку города» — пункт «Нужно сделать» (5.2). Склоняются только знакомые слова («Кубок», «Первенство»,
     * «Турнир») и прилагательные перед ними; остальное — как записано: «Собрать на «X-Waters»».
     */
    fun collectTodo(name: String): String = toEvent(name)?.let { "Собрать к $it" } ?: "Собрать на «$name»"

    /**
     * Подпись пункта: «3 взноса и 1 справка · до пт 08.01». Пунктов больше двух — «3 взноса, 1 справка и др. · …»; свой
     * пункт не склонить — «взнос — 3, маска — 2 · …». Срока в форме нет — «старт сб 16.01».
     */
    fun collectNote(c: Collecting, today: LocalDate): String = missingShort(c.missing) + DOT + collectBy(c.competition, today)

    private fun missingShort(missing: List<Pair<CollectItem, Int>>): String {
        val shown = missing.take(2)
        val words = shown.map { (item, n) -> itemCount(item.title, n) }
        val parts = if (words.all { it != null }) words.filterNotNull() else shown.map { (item, n) -> "${lower(item.title)} — $n" }
        return when {
            missing.size > 2 -> parts.joinToString(", ") + " и др."
            words.all { it != null } -> parts.joinToString(" и ")
            else -> parts.joinToString(", ")
        }
    }

    /** До какого дня: «до пт 08.01», «до завтра», «сегодня последний день», «срок был пт 08.01»; срока нет — «старт сб 16.01». */
    private fun collectBy(c: Competition, today: LocalDate): String {
        val day = c.collectBy
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        return if (c.due == null) {
            "старт " + relative(day, today)
        } else {
            when {
                day < today -> "срок был ${DateFormat.short(day)}"
                day == today -> "сегодня последний день"
                day == tomorrow -> "до завтра"
                else -> "до ${DateFormat.short(day)}"
            }
        }
    }

    /** «сегодня», «завтра» или «сб 16.01». */
    private fun relative(day: LocalDate, today: LocalDate): String = when (day) {
        today -> TODAY
        today.plus(1, DateTimeUnit.DAY) -> TOMORROW
        else -> DateFormat.short(day)
    }

    /** «3 взноса», «1 справка от врача»; первое слово незнакомое — `null`. */
    private fun itemCount(title: String, n: Int): String? {
        val words = title.trim().split(' ').filter { it.isNotEmpty() }
        val forms = ITEM_FORMS[words.firstOrNull()?.lowercase()] ?: return null
        return (listOf(RuText.count(n, forms.one, forms.few, forms.many)) + words.drop(1)).joinToString(" ")
    }

    /** Название в дательном падеже: «Кубку города», «Открытому первенству области»; слово незнакомое — `null`. */
    private fun toEvent(name: String): String? {
        val words = name.trim().split(' ').filter { it.isNotEmpty() }
        val head = words.indexOfFirst { it.lowercase() in EVENT_DATIVE }
        if (head < 0 || head > MAX_ADJECTIVES) return null
        val adjectives = words.take(head).map { adjectiveDative(it) ?: return null }
        val noun = EVENT_DATIVE.getValue(words[head].lowercase())
        return (adjectives + like(words[head], noun) + words.drop(head + 1)).joinToString(" ")
    }

    /** «Открытый» → «Открытому», «Зимнее» → «Зимнему», «Весёлые» → «Весёлым»; не прилагательное — `null`. */
    private fun adjectiveDative(word: String): String? {
        val lower = word.lowercase()
        val hardBefore = lower.length > 2 && lower[lower.length - 3] in "гкх"
        val ending = when {
            lower.length < 4 -> return null
            lower.endsWith("ый") || lower.endsWith("ой") || lower.endsWith("ое") -> "ому"
            lower.endsWith("ий") -> if (hardBefore) "ому" else "ему"
            lower.endsWith("ее") -> "ему"
            lower.endsWith("ая") -> "ой"
            lower.endsWith("яя") -> "ей"
            lower.endsWith("ые") -> "ым"
            lower.endsWith("ие") -> "им"
            else -> return null
        }
        return word.dropLast(2) + ending
    }

    /** Слово [form] с большой буквы, если так написано [sample]. */
    private fun like(sample: String, form: String): String = if (sample.first().isUpperCase()) form.replaceFirstChar { it.uppercaseChar() } else form

    /** «Взнос» → «взнос»; «СПТ» и «QR-код» — как есть. */
    private fun lower(title: String): String = if (title.length > 1 && title[1].isUpperCase()) title else title.replaceFirstChar { it.lowercaseChar() }

    /** Заголовок отбора: «Не сдали взнос 1 500 ₽». */
    fun owingTitle(item: CollectItem): String = "$NOT_HANDED ${lower(item(item))}"

    /** Отбор пуст: «Взнос сдали все». */
    fun allHanded(item: CollectItem): String = "${item.title} сдали все"

    /** «Лебедев Артём: взнос сдан» — сообщение с «Отменить», когда строка ушла из отбора; пункт свой — «Лебедев Артём: сдано». */
    fun handed(name: ClientName, item: CollectItem): String {
        val word = ITEM_FORMS[item.title.trim().substringBefore(' ').lowercase()]
        return "${name.short}: " + if (word == null) "сдано" else "${lower(item.title)} ${word.missing}"
    }

    /** «Скопировать список» в отборе: «Кубок города · сб 16.01.2027», «Сдать до пт 08.01», «Не сдали взнос 1 500 ₽:» и имена. */
    fun owingText(c: Competition, item: CollectItem, participants: List<Participant>): String = buildString {
        append(shareHead(c, withPool = false))
        dueLine(c)?.let { append('\n').append(it) }
        append("\n\n").append(owingTitle(item)).append(':')
        participants.filter { item.id !in it.handedIn }.sortedWith(CompetitionRules.ORDER).forEach { append('\n').append(it.name.short) }
    }

    /** Строка в карточке клиента: «Кубок города · сб 16.01» («сегодня», «завтра»). */
    fun clientTitle(start: ClientStart, today: LocalDate): String = start.competition.name + DOT + relative(start.competition.date, today)

    /**
     * Что клиент ещё не сдал: «Не сдан взнос 1 500 ₽», «Не сданы: взнос 1 500 ₽, справка»; сдано всё — «Всё сдано» и
     * старты; собирать нечего — старты.
     */
    fun clientNote(start: ClientStart): String {
        val starts = start.participant.starts.takeIf { it.isNotEmpty() }?.joinToString(", ") { startShort(it.event, null) }
        if (start.competition.items.isEmpty()) return starts ?: NO_STARTS
        val owed = start.owed
        if (owed.isEmpty()) return listOfNotNull(ALL_DONE, starts).joinToString(DOT)
        val single = owed.singleOrNull() ?: return "Не сданы: " + owed.joinToString(", ") { lower(item(it)) }
        val word = ITEM_FORMS[single.title.trim().substringBefore(' ').lowercase()]
        return if (word == null) "Не сдано: ${lower(item(single))}" else "Не ${word.missing} ${lower(item(single))}"
    }

    /** Склонение пункта сбора: «1 взнос», «3 взноса», «5 взносов» и «сдан» по роду. */
    private class ItemForms(val one: String, val few: String, val many: String, val missing: String)

    private val ITEM_FORMS: Map<String, ItemForms> = listOf(
        ItemForms("взнос", "взноса", "взносов", "сдан"),
        ItemForms("справка", "справки", "справок", "сдана"),
        ItemForms("медсправка", "медсправки", "медсправок", "сдана"),
        ItemForms("заявление", "заявления", "заявлений", "сдано"),
        ItemForms("страховка", "страховки", "страховок", "сдана"),
        ItemForms("согласие", "согласия", "согласий", "сдано"),
        ItemForms("полис", "полиса", "полисов", "сдан"),
        ItemForms("анкета", "анкеты", "анкет", "сдана"),
        ItemForms("заявка", "заявки", "заявок", "сдана"),
        ItemForms("допуск", "допуска", "допусков", "сдан"),
        ItemForms("договор", "договора", "договоров", "сдан"),
        ItemForms("копия", "копии", "копий", "сдана"),
        ItemForms("фото", "фото", "фото", "сдано"),
    ).associateBy { it.one }

    /** Названия соревнований в дательном падеже: «Кубок» → «Кубку». */
    private val EVENT_DATIVE: Map<String, String> = mapOf(
        "кубок" to "кубку",
        "первенство" to "первенству",
        "чемпионат" to "чемпионату",
        "турнир" to "турниру",
        "соревнования" to "соревнованиям",
        "соревнование" to "соревнованию",
        "старты" to "стартам",
        "старт" to "старту",
        "спартакиада" to "спартакиаде",
        "олимпиада" to "олимпиаде",
        "универсиада" to "универсиаде",
        "мемориал" to "мемориалу",
        "фестиваль" to "фестивалю",
        "праздник" to "празднику",
        "заплыв" to "заплыву",
        "заплывы" to "заплывам",
        "матч" to "матчу",
        "этап" to "этапу",
        "финал" to "финалу",
        "лига" to "лиге",
        "игры" to "играм",
    )

    /** Прилагательных перед названием, не больше: «Открытое зимнее первенство». */
    private const val MAX_ADJECTIVES = 2

    /** «Петров Лев, 2014»; года нет — «Петров Лев». */
    fun person(name: ClientName, birthYear: Int?): String = name.short + (birthYear?.let { ", $it" } ?: "")

    /** Коротко о старте в строке участника: «50 м вольный 36,40»; без времени — «50 м вольный». */
    fun startShort(event: SwimEvent, cs: Int?): String =
        ResultFormat.meters(event.distanceM) + " " + ResultFormat.styleChip(event.style).lowercase() + (cs?.let { " " + ResultFormat.time(it) } ?: "")

    /** Старты участника одной строкой; стартов нет — «Дистанция не выбрана». */
    fun starts(starts: List<Pair<SwimEvent, Int?>>): String =
        if (starts.isEmpty()) NO_STARTS else starts.joinToString(DOT) { (event, cs) -> startShort(event, cs) }

    /**
     * Подсказка под заявочным временем: «Лучшее: 38,12 · 10.10.2026» или «В бассейне 50 м результатов на этой
     * дистанции нет — введите время вручную».
     */
    fun entryHint(time: EntryTime, poolM: Int): String {
        val best = time.best ?: return "В бассейне ${ResultFormat.meters(poolM)} результатов на этой дистанции нет — введите время вручную"
        return "Лучшее: ${ResultFormat.time(best.timeCs)}$DOT${DateFormat.full(best.date)}"
    }

    /** Строка старта в окне участника: «заявка 38,12 · результат 37,05 · 2 место»; без заявочного — «без заявочного времени». */
    fun startLine(entryCs: Int?, resultCs: Int?, place: Int?): String = listOfNotNull(
        entryCs?.let { "заявка ${ResultFormat.time(it)}" } ?: NO_ENTRY,
        resultCs?.let { "результат ${ResultFormat.time(it)}" },
        place?.let { "$it место" },
    ).joinToString(DOT)

    /** Чего не хватает клиенту в «Не указан год или пол»: «нет даты рождения» или «пол не указан». */
    fun lacks(hasBirth: Boolean): String = if (hasBirth) NO_SEX else NO_BIRTH

    /** «Добавлен 1 участник», «Добавлено 3 участника». */
    fun added(n: Int): String = RuText.plural(n, "Добавлен", "Добавлено", "Добавлено") + " " + participants(n)

    /** Главная кнопка подбора: «Добавить 3»; никого не отмечено — «Добавить». */
    fun addButton(n: Int): String = if (n > 0) "$ADD_SHORT $n" else ADD_SHORT

    /** Раздел подбора: «Мальчики 2010–2015 · 7»; без условия — «Все клиенты · 40» или «Найдено · 2». */
    fun section(rule: EntryRule?, n: Int, search: Boolean): String =
        (rule?.let(::rule) ?: if (search) FOUND else ALL_CLIENTS) + DOT + n

    /** «Не указан год или пол · 3». */
    fun unknown(n: Int): String = UNKNOWN + DOT + n

    // --- Тексты «Поделиться» ---

    private fun shareHead(c: Competition, withPool: Boolean): String =
        listOfNotNull(c.name, dateLong(c.date), if (withPool) pool(c.poolM) else null).joinToString(DOT)

    /** «Заявка» (5.21): по дистанциям «Петров Лев, 2014 — 36,40», без времени — «без времени»; в конце — «Без дистанции: …». */
    fun entryText(c: Competition, lines: List<Pair<SwimEvent, List<EntryLine>>>, without: List<Participant>): String = buildString {
        append(shareHead(c, withPool = true))
        if (lines.isEmpty() && without.isEmpty()) {
            append("\n\n").append(NO_PARTICIPANTS)
            return@buildString
        }
        lines.forEach { (event, list) ->
            append("\n\n").append(ResultFormat.event(event))
            list.forEach { line ->
                append('\n').append(person(line.name, line.birthYear)).append(" — ")
                append(line.cs?.let(ResultFormat::time) ?: NO_TIME)
            }
        }
        if (without.isNotEmpty()) {
            append("\n\n").append(WITHOUT_STARTS).append(": ")
            append(without.joinToString(", ") { person(it.name, it.birthYear) })
        }
    }

    /** «Кто не сдал»: срок, по пунктам «Взнос 1 500 ₽ — Петров Лев, Орлова Ева»; всё сдано — «Все всё сдали». */
    fun debtText(c: Competition, participants: List<Participant>): String = buildString {
        append(shareHead(c, withPool = false))
        dueLine(c)?.takeIf { CompetitionRules.owing(c.items, participants) > 0 }?.let { append('\n').append(it) }
        if (participants.isEmpty()) {
            append("\n\n").append(NO_PARTICIPANTS)
            return@buildString
        }
        val sorted = participants.sortedWith(CompetitionRules.ORDER)
        val lines = c.items.mapNotNull { item ->
            val who = sorted.filter { item.id !in it.handedIn }
            if (who.isEmpty()) null else item(item) + " — " + who.joinToString(", ") { it.name.short }
        }
        if (lines.isEmpty()) {
            append("\n\n").append(ALL_HANDED)
        } else {
            append("\n\n").append(NOT_HANDED).append(':')
            lines.forEach { append('\n').append(it) }
        }
    }

    /** Строка итога старта: «50 м вольный стиль — 36,10, личный рекорд − 0,30, 2 место»; ничего нет — «результата нет». */
    fun resultLine(r: StartResult): String {
        val parts = listOfNotNull(
            r.resultCs?.let(ResultFormat::time),
            r.gain?.let { "личный рекорд $MINUS$NBSP${ResultFormat.time(it)}" },
            r.place?.let { "$it место" },
        )
        return ResultFormat.event(r.event) + " — " + if (parts.isEmpty()) NO_RESULT else parts.joinToString(", ")
    }

    /** «Итоги»: «Итоги · Кубок города · 12.12.2026», по участникам — имя и строки стартов. */
    fun resultsText(c: Competition, rows: List<Pair<Participant, List<StartResult>>>): String = buildString {
        append("Итоги").append(DOT).append(c.name).append(DOT).append(DateFormat.full(c.date))
        val withStarts = rows.filter { it.second.isNotEmpty() }
        if (withStarts.isEmpty()) {
            append("\n\n").append(NO_RESULTS)
            return@buildString
        }
        withStarts.forEach { (p, results) ->
            append("\n\n").append(p.name.short)
            results.forEach { append('\n').append(resultLine(it)) }
        }
    }

    const val TITLE = "Соревнования"
    const val MORE_NOTE = "Кто едет, что собрать, заявка и итоги"
    const val EMPTY_TITLE = "Соревнований пока нет"
    const val EMPTY_TEXT = "Добавьте соревнование — участников подберёте по году рождения и полу."
    const val EMPTY_ACTION = "Добавить соревнование"
    const val ADD = "Соревнование"
    const val UPCOMING = "Впереди"
    const val PAST = "Прошли"
    /** Пометка прошедшего соревнования: галочка в списке и метка в карточке (шаг 5.41а). */
    const val PAST_MARK = "Прошли"
    const val TODAY = "сегодня"
    private const val TOMORROW = "завтра"
    const val NEW_TITLE = "Новое соревнование"
    const val EDIT_TITLE = "Изменить"
    const val NAME = "Название"
    const val NAME_HINT = "Например, Кубок города"
    const val DATE = "Дата"
    const val POOL = "Бассейн"
    const val PLACE = "Место"
    const val PLACE_HINT = "Необязательно"
    const val RULES_TITLE = "Кто допускается"
    const val RULE_ADD = "Условие"
    const val RULES_NOTE = "Без условий подбор покажет всех клиентов."
    const val YEAR_FROM = "Год с"
    const val YEAR_TO = "по"
    const val ITEMS_TITLE = "Что собрать"
    val ITEM_PRESETS = listOf("Взнос", "Справка", "Заявление", "Страховка")
    const val ITEM_OWN = "Свой пункт"
    const val ITEM_TITLE = "Пункт"
    const val ITEM_AMOUNT = "Сумма, ₽"
    const val DUE = "Сдать до"
    const val DUE_EMPTY = "Без срока"
    const val DUE_CLEAR = "Убрать срок"
    const val ALL = "Все"
    const val COPY = "Скопировать список"
    const val COPIED = "Список скопирован"
    const val OPEN = "Открыть соревнование"
    private const val ALL_DONE = "Всё сдано"
    const val SAVE = "Сохранить"
    const val DELETE = "Удалить соревнование"
    const val DELETE_TITLE = "Удалить соревнование?"
    const val DELETE_TEXT = "Участники и отметки удалятся. Результаты в карточках клиентов останутся."
    const val DELETE_YES = "Удалить"
    const val CANCEL = "Отмена"
    const val DELETED = "Соревнование удалено"
    const val PICK = "Подобрать участников"
    const val PICK_TITLE = "Подбор участников"
    const val ARCHIVED = "Архивные"
    const val SEARCH = "Поиск по фамилии или имени"
    const val UNKNOWN = "Не указан год или пол"
    const val UNKNOWN_NOTE = "Нажмите на клиента, чтобы указать дату рождения и пол — они сохранятся в карточке."
    const val ALL_CLIENTS = "Все клиенты"
    const val FOUND = "Найдено"
    const val NOBODY = "Под условия никто не подходит"
    const val IN_LIST = "уже в списке"
    const val IN_ARCHIVE = "в архиве"
    const val ADD_SHORT = "Добавить"
    const val BIRTH_TITLE = "Год и пол"
    const val BIRTH = "Дата рождения"
    const val BIRTH_HINT = "ДД.ММ.ГГГГ"
    const val BIRTH_BAD = "Дата — ДД.ММ.ГГГГ, например 05.03.2014"
    const val SEX = "Пол"
    const val BOY = "Мальчик"
    const val GIRL = "Девочка"
    const val GUESS_LAST = "Предложен по фамилии"
    const val GUESS_MIDDLE = "Предложен по отчеству"
    const val NO_STARTS = "Дистанция не выбрана"
    const val START_TITLE = "Старт"
    const val NEW_START = "Новый старт"
    const val ADD_START = "Добавить старт"
    const val STARTS = "Старты"
    const val ITEMS = "Сдал"
    const val STYLE = "Стиль"
    const val DISTANCE = "Дистанция"
    const val ENTRY_TIME = "Заявочное время"
    const val RESULT = "Результат"
    const val RANK = "Место"
    const val RANK_HINT = "Число, например 2"
    const val RANK_BAD = "Место — числом от 1"
    const val START_SAVED = "Старт сохранён"
    const val START_DELETE = "Удалить старт"
    const val START_DELETED = "Старт удалён"
    const val REMOVE = "Убрать из соревнования"
    const val REMOVED = "Убран из соревнования"
    const val CLOSE = "Готово"
    const val SHARE = "Поделиться"
    const val SHARE_ENTRY = "Заявка"
    const val SHARE_DEBT = "Кто не сдал"
    const val SHARE_RESULTS = "Итоги"
    const val SHARE_ENTRY_NOTE = "Дистанции и заявочное время"
    const val SHARE_DEBT_NOTE = "Кто что ещё не сдал"
    const val SHARE_RESULTS_NOTE = "Время, личные рекорды и места"
    const val NO_PARTICIPANTS = "Участников пока нет"
    private const val NO_PARTICIPANTS_SHORT = "участников пока нет"
    const val NO_TIME = "без времени"
    const val NO_ENTRY = "без заявочного времени"
    const val NO_BIRTH = "нет даты рождения"
    const val NO_SEX = "пол не указан"
    const val NO_RESULT = "результата нет"
    const val NO_RESULTS = "Результатов пока нет"
    const val WITHOUT_STARTS = "Без дистанции"
    const val NOT_HANDED = "Не сдали"
    const val ALL_HANDED = "Все всё сдали"
    private const val ALL_HANDED_SHORT = "всё сдали"
}
