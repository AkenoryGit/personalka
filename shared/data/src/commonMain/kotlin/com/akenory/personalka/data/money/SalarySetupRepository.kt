package com.akenory.personalka.data.money

import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.data.db.entity.CoachSettingsEntity
import com.akenory.personalka.data.db.entity.PaySchemeVersionEntity
import com.akenory.personalka.domain.Ids
import com.akenory.personalka.domain.money.PayScheme
import com.akenory.personalka.domain.money.RateAmounts
import com.akenory.personalka.domain.money.RateRules
import com.akenory.personalka.domain.money.SalarySetupDraft
import com.akenory.personalka.domain.money.SalarySetupRules
import com.akenory.personalka.domain.money.SavedScheme
import com.akenory.personalka.domain.money.VersionEdit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/**
 * Схема выплат версиями (ТЗ 3.2) и мастер «Настроить зарплату» (5.18). Категории тренера нет (шаг 5.3а): прежние
 * версии категории остаются в базе, но нигде не читаются. Что писать, решает
 * [SalarySetupRules]; ставки и ступени пишет [RatesRepository].
 *
 * @param clock миллисекунды UTC; тесты подставляют свои часы.
 */
class SalarySetupRepository(private val db: PersonalkaDatabase, private val rates: RatesRepository, private val clock: () -> Long) {
    private val coaches = db.coachDao()

    /** Версии схемы выплат по дате начала. */
    val schemes: Flow<List<SavedScheme>> = coaches.observePaySchemeVersions().map { list -> list.map { SavedScheme(it.id, it.payScheme()) } }

    /** «Совместное ведение групп» (3.2): включает раздел «Коллеги» и доли в группах. */
    val coCoaching: Flow<Boolean> = coaches.observeSettings().map { it?.coCoachingEnabled == true }

    /**
     * «Готово» в мастере (5.18): ставки (по правилам формы ставок — внесённое раньше не дублируется), ступени и
     * схема с днями выплат (с выбранного месяца, до него — «Вся сумма», с 1 января — [SalarySetupRules.start]).
     * Схема пишется последней: пока её нет, мастер открывается снова, и прерванная запись повторяется без двойных
     * версий. Связи со «сеткой клуба» (`club_service`) мастер больше не пишет: сетки нет (шаг 5.3а).
     */
    suspend fun finish(draft: SalarySetupDraft, today: LocalDate) {
        val start = SalarySetupRules.start(today)
        draft.rates.forEach { (typeId, byPlace) ->
            if (byPlace.isEmpty()) return@forEach
            val hasRates = db.referenceDao().rateVersions(typeId).isNotEmpty()
            rates.saveRates(typeId, RateRules.defaultFrom(hasRates, today), LinkedHashMap<String?, RateAmounts?>(byPlace))
        }
        val tiers = db.referenceDao().tierSchemeVersions()
        val month = SalarySetupRules.tierMonth(tiers.isNotEmpty(), today)
        val current = tiers.map { it.scheme() }.let { RateRules.tierDraft(it, month, draft.tiers.ptTypeIds) }
        if (tiers.isEmpty() || current != draft.tiers) rates.saveTiers(month, draft.tiers)
        SalarySetupRules.wizardSchemes(start, draft.scheme, draft.advance, draft.schemeFrom, draft.salaryDay, draft.advanceDay)
            .forEach { (month, scheme) -> saveScheme(month, scheme) }
    }

    /**
     * Схема выплат с месяца [month] (4.11): версия с 1-го числа. Совпала с действующей (вид, аванс, дни выплат) —
     * ничего; версия того же месяца — правится.
     */
    suspend fun saveScheme(month: YearMonth, scheme: PayScheme) {
        val coach = coaches.currentCoach() ?: return
        val now = clock()
        val from = SalarySetupRules.schemeFrom(month)
        val versions = coaches.paySchemeVersions()
        val same: (PaySchemeVersionEntity) -> Boolean = { SalarySetupRules.sameScheme(it.payScheme(), scheme) }
        when (SalarySetupRules.edit(versions, from, { it.validFrom }, same)) {
            VersionEdit.NONE -> Unit
            VersionEdit.REPLACE -> versions.last { it.validFrom == from }.let {
                coaches.upsertPaySchemeVersion(it.copy(sync = it.sync.touched(now)).with(scheme))
            }
            VersionEdit.ADD -> coaches.upsertPaySchemeVersion(
                PaySchemeVersionEntity(id = Ids.newId(now), sync = SyncFields.new(coach.id, now), validFrom = from, kind = scheme.kind, officialShareBp = 0)
                    .with(scheme),
            )
        }
    }

    /** Выключатель «Совместное ведение групп» в «Профиле» — пишется сразу. */
    suspend fun saveCoCoaching(enabled: Boolean) = saveSettings({ it.coCoachingEnabled == enabled }) { it.copy(coCoachingEnabled = enabled) }

    /** «Неполный час дежурства — как полный» (шаг 5.44): деньги всех месяцев пересчитываются сразу. */
    val dutyRoundUp: Flow<Boolean> = coaches.observeSettings().map { it?.dutyRoundUp == true }

    /** «Дежурства на „Главной“» (шаг 5.44): строка часов и заработка от дежурств в «Деньгах». */
    val dutyOnHome: Flow<Boolean> = coaches.observeSettings().map { it?.dutyOnHome == true }

    /** Выключатель «Неполный час дежурства — как полный» в «Профиле» — пишется сразу. */
    suspend fun saveDutyRoundUp(enabled: Boolean) = saveSettings({ it.dutyRoundUp == enabled }) { it.copy(dutyRoundUp = enabled) }

    /** Выключатель «Дежурства на „Главной“» в «Профиле» — пишется сразу. */
    suspend fun saveDutyOnHome(enabled: Boolean) = saveSettings({ it.dutyOnHome == enabled }) { it.copy(dutyOnHome = enabled) }

    /** Выключатель настроек тренера: уже так — ничего не пишется. */
    private suspend fun saveSettings(same: (CoachSettingsEntity) -> Boolean, change: (CoachSettingsEntity) -> CoachSettingsEntity) {
        val coach = coaches.currentCoach() ?: return
        val settings = coaches.settings(coach.id) ?: return
        if (same(settings)) return
        coaches.upsertSettings(change(settings).copy(sync = settings.sync.touched(clock())))
    }
}

private fun PaySchemeVersionEntity.with(s: PayScheme) = copy(
    kind = s.kind,
    officialShareBp = s.officialShareBp,
    ndflRateBp = s.ndflBp,
    advanceDay = s.advanceDay,
    advanceDefault = s.advanceDefault,
    salaryDay = s.salaryDay,
)

/** Версия схемы из базы — во вход выплат (4.11). */
fun PaySchemeVersionEntity.payScheme(): PayScheme =
    PayScheme(validFrom, kind, officialShareBp, ndflRateBp, advanceDay, advanceDefault, salaryDay)
