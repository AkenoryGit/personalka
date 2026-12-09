package com.akenory.personalka.data.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.akenory.personalka.data.db.SyncFields
import com.akenory.personalka.domain.model.CoachCategory
import com.akenory.personalka.domain.model.PayUnit
import com.akenory.personalka.domain.model.Scope
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.reference.ReferenceRules
import kotlinx.datetime.LocalDate

// ТЗ 3.3. Справочники и ставки. Ставки — копейки (920 ₽ = 92 000).

/** Место: «Большой бассейн», «ББ». */
@Entity(tableName = "location", indices = [Index("coachId")])
data class LocationEntity(
    @PrimaryKey val id: String,
    @Embedded val sync: SyncFields,
    val scope: Scope,
    val name: String,
    /** До 4 символов: «ББ», «ДБ», «Зал». */
    val shortName: String,
    val sort: Int = 0,
    val archived: Boolean = false,
    /**
     * Ключ цвета из палитры 16 цветов (`blue`, `pink`…), не ARGB: у каждой темы свои тона. Тренировки места
     * красятся этим цветом, оттенок выбирает тип (версия 2 базы, шаг 1.13в).
     */
    val color: String = ReferenceRules.FALLBACK_COLOR,
    /**
     * Второй цвет перехода (версия 22, шаг 5.13в): блоки места — переливом от [color] к нему. Пусто — переход
     * по прежнему цвету (`ReferenceRules.gradientPartner`), равен [color] — один цвет без перехода.
     */
    val color2: String = "",
)

/** Тип тренировки: «Персональная», «ПТ». */
@Entity(tableName = "training_type", indices = [Index("coachId")])
data class TrainingTypeEntity(
    @PrimaryKey val id: String,
    @Embedded val sync: SyncFields,
    val name: String,
    val shortName: String,
    val kind: TrainingKind,
    /**
     * Оттенок цвета места, которым красится тренировка этого типа: 1 — светлый … 4 — тёмный. До версии 2 базы
     * у типа был свой цвет (`color`); с шага 1.13в цвет — у места.
     */
    val shade: Int = ReferenceRules.SHADE_LIGHT,
    val defaultDurationMin: Int = 50,
    /** 1 для PERSONAL и SPT, 2 для SPLIT, пусто для GROUP, 0 для DUTY. */
    val maxClients: Int?,
    val payUnit: PayUnit,
    /** Отметка «Считать как ПТ» при создании; действующий список — в [TierSchemeVersionEntity.ptTypeIds]. */
    val countsTowardPt: Boolean,
    val tierDependent: Boolean,
    val diaryPlan: Boolean = true,
    val diaryFact: Boolean = true,
    /** У групп поведение выключено. */
    val diaryBehavior: Boolean = true,
    /** Только SPLIT: в какой тип превращается при одном клиенте. */
    val splitFallbackTypeId: String? = null,
    val archived: Boolean = false,
    /** Только DUTY: свой цвет дежурства в календаре — ключ палитры, как у места; пусто — цвет места (шаг 3.9е). */
    val dutyColor: String? = null,
    /** Второй цвет перехода своего цвета дежурства (версия 24, шаг 5.16): пусто — подобранный к [dutyColor]. */
    val dutyColor2: String = "",
    /**
     * Клиент платит тренеру напрямую, не через кассу клуба (шаг 5.3с, версия 17): выезды к клиенту и т. п. Такие
     * тренировки — отдельный заработок: без ступени, налога, начисления клуба и сверки с 1С. Цена — в «Ставках».
     */
    @ColumnInfo(defaultValue = "0") val paidDirect: Boolean = false,
    /**
     * Запланированные тренировки типа входят в «будет» дня и месяца (шаг 5.10в, версия 20). Снята — в «будет» только
     * проведённые и отмеченные; план и ступени — по полному прогнозу. Меняется в «Настройки → Зарплата».
     */
    @ColumnInfo(defaultValue = "1") val inForecast: Boolean = true,
)

/** Ставка тренера, версия с даты. Пустое место — для любого места (дежурство). */
@Entity(tableName = "rate_version", indices = [Index("typeId", "locationId", "validFrom")])
data class RateVersionEntity(
    @PrimaryKey val id: String,
    @Embedded val sync: SyncFields,
    val typeId: String,
    val locationId: String?,
    val validFrom: LocalDate,
    /** Ступень 1 или единственная ставка, копейки; с шага 5.50 — базовая ставка, к ней прибавляется надбавка ступени. */
    val amountT1: Long,
    /**
     * Ступени 2 и 3 суммой; пусто, если тип не зависит от ступени. С версии 30 пишутся для телефонов на прежней сборке
     * (база + своя надбавка), а читается [bonuses]; у записей до версии 30 своя надбавка — их разница с базой.
     */
    val amountT2: Long? = null,
    val amountT3: Long? = null,
    /** Только SPT: доплата за закрытие (140 ₽). */
    val sptCloseBonus: Long? = null,
    /**
     * Услуга сетки клуба ([ClubRateGridEntity.service]), по которой заполнена ставка: связь «мой тип × место = услуга
     * сетки» (ТЗ 3.3), чтобы при смене категории или сетки предложить новые версии. Пусто — ставка своя (версия 5).
     */
    val clubService: String? = null,
    /**
     * Своя надбавка к базе на ступенях 2, 3, … в копейках через запятую, пустое место — как ступень ниже: «4000,8000»
     * (шаг 5.50, версия 30). `null` — запись прежней версии: надбавка из [amountT2] и [amountT3].
     */
    val bonuses: String? = null,
    /** Надбавка «как в ступенях»: из версии ступеней месяца, [bonuses] не читается (версия 30). */
    @ColumnInfo(defaultValue = "0") val bonusFromTiers: Boolean = false,
)

/** Строка сетки ставок клуба (данные клуба, scope = CLUB): шаблон для ставок тренера. */
@Entity(tableName = "club_rate_grid", indices = [Index("validFrom", "category")])
data class ClubRateGridEntity(
    @PrimaryKey val id: String,
    @Embedded val sync: SyncFields,
    val validFrom: LocalDate,
    val category: CoachCategory,
    /** Услуга: «Персональная», «Сплит», «Грудничковое плавание»… */
    val service: String,
    val locationShort: String,
    val unit: PayUnit,
    val amountT1: Long,
    val amountT2: Long? = null,
    val amountT3: Long? = null,
)

/** Ступени (бонусы), версия с 1-го числа месяца. Выключенная схема — всегда ступень 1. */
@Entity(tableName = "tier_scheme_version", indices = [Index("coachId", "validFrom")])
data class TierSchemeVersionEntity(
    @PrimaryKey val id: String,
    @Embedded val sync: SyncFields,
    val validFrom: LocalDate,
    val enabled: Boolean = true,
    /** Пороги ступеней 2 и 3; с версии 30 — первые два из [thresholds], для телефонов на прежней сборке. */
    val t2From: Int = 101,
    val t3From: Int = 151,
    /** Типы, которые считаются как ПТ, — по версиям, чтобы правка не пересчитывала прошлые месяцы. */
    val ptTypeIds: List<String>,
    /** Пороги ступеней 2, 3, … через запятую: «101,141,176,201» (шаг 5.50, версия 30). `null` — [t2From] и [t3From]. */
    val thresholds: String? = null,
    /** Надбавка на ступенях 2, 3, … в копейках через запятую — для ставок «как в ступенях» (версия 30). */
    val bonuses: String? = null,
)
