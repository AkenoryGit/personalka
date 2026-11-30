package com.akenory.personalka.domain.format

import com.akenory.personalka.domain.client.ScheduleLine
import com.akenory.personalka.domain.group.Absence
import com.akenory.personalka.domain.group.AbsenceSettings
import com.akenory.personalka.domain.group.GroupAbsence
import com.akenory.personalka.domain.model.Sex

/** Строки о группах: список, карточка, состав (5.10). */
object GroupFormat {
    /** Посещаемость ребёнка для диктора (шаг 5.14а): «Ходит 71 %, из последних 5 пришёл на 4». */
    fun visits(percent: Int, last: Int, came: Int): String = "Ходит $percent\u00A0%, из последних $last пришёл на $came"

    private const val DOT = " · "

    /** «1 группа», «2 группы», «5 групп». */
    fun groups(count: Int): String = RuText.count(count, "группа", "группы", "групп")

    /** «1 ребёнок», «3 ребёнка», «12 детей». */
    fun children(count: Int): String = RuText.count(count, "ребёнок", "ребёнка", "детей")

    /**
     * Строка группы в списке: дни и время, место, сколько детей — «Сб 09:00 · ББ · 12 детей».
     * Без серии — «без расписания».
     */
    fun subtitle(schedule: List<ScheduleLine>, placeShort: String?, count: Int): String {
        val days = schedule.sortedWith(compareBy({ line -> DateFormat.WEEK.indexOfFirst { it in line.weekdays } }, { it.start }))
            .joinToString("; ") { ClientFormat.daysTime(it) }
            .ifEmpty { "без расписания" }
        return listOfNotNull(days, placeShort, children(count)).joinToString(DOT)
    }

    /** Нажатие на ребёнка в составе (шаг 3.9т): состав — просто список, без дат. */
    const val LEAVE = "Убрать из группы"
    const val LEAVE_NOTE = "Прошедшие тренировки его помнят, в следующих его больше не ждут."

    /** Сообщение с «Отменить»: «Белова Ева убрана из группы». */
    fun left(name: String, sex: Sex?): String = RuText.bySex(sex, "$name убран из группы", "$name убрана из группы", "$name — не в группе")

    /** Блок карточки группы и пункт «Нужно сделать» (шаг 3.9у): дети, которые давно не ходят. */
    const val ABSENT_TODO = "Не ходят в группу"
    const val ARCHIVE = "В архив"
    const val KEEP = "Оставить"

    /** «Не ходят 30 дней»: с шага 5.46 срок — из настроек тренера. */
    fun absentDays(days: Int): String = "Не ходят " + RuText.count(days, "день", "дня", "дней")

    /**
     * Заголовок блока: есть те, кто ходит редко (шаг 3.14б), — «Не ходят или ходят редко»; спрашивать только о редких
     * (шаг 5.46) — «Ходят редко»; иначе — «Не ходят 30 дней».
     */
    fun absentTitle(list: List<Absence>, settings: AbsenceSettings = AbsenceSettings()): String = when {
        !settings.absent -> "Ходят редко"
        list.any { it.rarePercent != null } -> "Не ходят или ходят редко"
        else -> absentDays(settings.days)
    }

    /** «не была с 19.09», «ни разу не был»; ходит редко — «ходит на 40 % занятий из 20». */
    fun absentSince(absence: Absence, sex: Sex?): String {
        absence.rarePercent?.let { p ->
            return "ходит на $p${RuText.NBSP}% занятий из ${RuText.digits(absence.rareTotal.toLong())}"
        }
        val verb = RuText.bySex(sex, "не был", "не была", "не был(а)")
        return if (absence.attendedEver) "$verb с ${DateFormat.dayMonth(absence.since)}" else "ни разу $verb"
    }

    /** После «Оставить»: [keeps] — сколько раз уже оставили (с этим нажатием), [days] — через сколько спросит (шаг 5.46). */
    fun kept(keeps: Int, days: Int = GroupAbsence.DAYS): String =
        if (keeps >= GroupAbsence.KEEPS) "Оставили. Больше не спрошу" else "Оставили. Спрошу ещё раз через " + RuText.count(days, "день", "дня", "дней")

    /** Подпись пункта «Нужно сделать»: «Белова Ева (Сб 9:00 ББ), Гусев Борис (Вт 18:00 ДБ) и ещё 1». */
    fun absentNote(names: List<String>): String = when {
        names.size <= 2 -> names.joinToString(", ")
        else -> names.take(2).joinToString(", ") + " и ещё ${names.size - 2}"
    }

    /** Посещаемость проведённой: «пришли 5 из 12». */
    fun attended(attended: Int, total: Int): String = "пришли $attended из $total"

    /** Дети «на раз»: «1 на раз». */
    fun guests(count: Int): String = "$count на раз"

    // --- Удаление группы (5.10, шаг 5.3с) ---

    const val DELETE = "Удалить группу"
    const val DELETE_TITLE = "Удалить группу?"
    const val DELETE_KEEP = "Не удалять"
    const val DELETED = "Группа удалена"
    const val ENDED = "Группа закончилась: расписания больше нет"
    const val END = "Удалить расписание, историю оставить"
    const val DELETE_ALL = "Удалить вместе с историей"
    const val DELETE_ALL_TITLE = "Удалить и прошедшие тренировки?"
    const val DELETE_ALL_CONFIRM = "Удалить всё"

    /**
     * Что удалится у группы без истории: «Удалятся „Сб 9:00 ББ“, её расписание и 8 тренировок без отметок.»
     * Тренировок нет — «Удалятся „Сб 9:00 ББ“ и её состав.»
     */
    fun deleteText(name: String, other: Int): String =
        if (other == 0) "Удалятся «$name» и её состав." else
            "Удалятся «$name», её расписание и ${RuText.count(other, "тренировка", "тренировки", "тренировок")} без отметок."

    /** У группы есть история: «Прошедших тренировок с отметками: 12. Они в истории детей и в зарплате. …» */
    fun historyText(held: Int): String =
        "Прошедших тренировок с отметками: ${RuText.digits(held.toLong())}. Они в истории детей и в зарплате. " +
            "Можно удалить только расписание и будущие тренировки — группа уйдёт в «Закончились», история останется."

    /** Второе окно «Удалить вместе с историей». */
    fun deleteAllText(held: Int): String =
        "Прошедшие тренировки (${RuText.digits(held.toLong())}) уйдут из истории детей, кабинетов родителей, отчётов " +
            "и зарплаты. Вернуть их будет нельзя."
}
