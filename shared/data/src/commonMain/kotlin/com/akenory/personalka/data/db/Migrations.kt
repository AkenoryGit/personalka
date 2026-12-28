package com.akenory.personalka.data.db

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import com.akenory.personalka.domain.model.TrainingKind
import com.akenory.personalka.domain.reference.ReferenceRules
import com.akenory.personalka.domain.sync.SyncRules

/** Переходы базы со старых версий: телефон с прежней сборкой открывает базу без потерь. */
internal val PersonalkaMigrations: Array<Migration> = arrayOf(Migration1To2, Migration2To3, Migration3To4, Migration4To5, Migration5To6, Migration6To7, Migration7To8, Migration8To9, Migration9To10, Migration10To11, Migration11To12, Migration12To13, Migration13To14, Migration14To15, Migration15To16, Migration16To17, Migration17To18, Migration18To19, Migration19To20, Migration20To21, Migration21To22, Migration22To23, Migration23To24, Migration24To25, Migration25To26, Migration26To27, Migration27To28, Migration28To29, Migration29To30, Migration30To31, Migration31To32, Migration32To33)

/**
 * Что сделать с базой старой версии перед первым переходом (ТЗ 10.2): копия всех таблиц ([connection] — база ещё
 * версии [from]). Ошибка внутри — переход не начинается: Room откатывает открытие, и база остаётся прежней версии.
 */
fun interface BeforeMigration {
    suspend fun copy(connection: SQLiteConnection, from: Int)
}

/**
 * Переходы, первый из которых сначала зовёт [before]. Room проходит путь от версии файла до нынешней одним открытием,
 * поэтому копия — одна, той версии, что была в телефоне.
 */
internal fun migrationsWithCopy(before: BeforeMigration?): Array<Migration> {
    if (before == null) return PersonalkaMigrations
    var copied = false
    return PersonalkaMigrations.map { inner ->
        object : Migration(inner.startVersion, inner.endVersion) {
            override suspend fun migrate(connection: SQLiteConnection) {
                if (!copied) {
                    before.copy(connection, startVersion)
                    copied = true
                }
                inner.migrate(connection)
            }
        }
    }.toTypedArray()
}

/**
 * Версия 2 (шаг 1.13в): цвет — у места, у типа — оттенок 1–4. Тренировки ББ синие, ДБ розовые, а ПТ, сплит
 * и группа в одном бассейне различаются светлым и тёмным оттенком (ТЗ 3.3, 5.3).
 *
 * Местам ББ, ДБ и Зал достаются синий, розовый и коричневый, остальным — по очереди свободные цвета палитры;
 * типам первого запуска — их оттенки, своим — по виду (`ReferenceRules.defaultShade`). Прежний цвет типа
 * удаляется: он больше нигде не показывается.
 */
internal object Migration1To2 : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `location` ADD COLUMN `color` TEXT NOT NULL DEFAULT '${ReferenceRules.FALLBACK_COLOR}'")
        val places = connection.rows("SELECT `id`, `shortName` FROM `location` ORDER BY `sort`, `id`")
        ReferenceRules.defaultPlaceColors(places.map { it[1] }).forEachIndexed { i, color ->
            connection.exec("UPDATE `location` SET `color` = ? WHERE `id` = ?", color, places[i][0])
        }

        connection.exec("ALTER TABLE `training_type` ADD COLUMN `shade` INTEGER NOT NULL DEFAULT ${ReferenceRules.SHADE_LIGHT}")
        connection.rows("SELECT `id`, `name`, `kind` FROM `training_type`").forEach { (id, name, kind) ->
            val parsed = TrainingKind.entries.firstOrNull { it.name == kind } ?: TrainingKind.OTHER
            connection.exec("UPDATE `training_type` SET `shade` = ? WHERE `id` = ?", ReferenceRules.defaultShade(name, parsed), id)
        }
        connection.exec("ALTER TABLE `training_type` DROP COLUMN `color`")
    }
}

/** Версия 3: у дежурства — за кого тренер дежурит (ТЗ 3.5, 5.5). Прежние дежурства — без пометки. */
internal object Migration2To3 : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `training` ADD COLUMN `coverFor` TEXT")
    }
}

/**
 * Версия 4 (шаг 2.10): очередь изменений для синхронизации (ТЗ 7.2, 3.8). Пустая: в режиме «Только телефон» отправлять
 * некуда, при подключении сервера в неё сразу ложится вся база. Триггеры, которые её пишут, ставятся при открытии
 * базы (`SyncOutbox.install`).
 */
internal object Migration3To4 : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `sync_outbox` (`entity` TEXT NOT NULL, `rowId` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`entity`, `rowId`))",
        )
    }
}

/**
 * Версия 5 (шаг 3.1): деньги (ТЗ 3.6) — коллеги и их схемы, данные месяцев, доплаты и удержания, итоги прошлых месяцев;
 * у ставки — услуга сетки клуба, по которой она заполнена (ТЗ 3.3). Новые таблицы пустые, прежние записи не меняются:
 * у прежних ставок услуги нет — они свои. Таблицы — точно такие, какие строит Room (схема `5.json`).
 */
internal object Migration4To5 : Migration(4, 5) {
    private const val SYNC = "`coachId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
        "`version` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`)"

    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `rate_version` ADD COLUMN `clubService` TEXT")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `colleague` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `linkedCoachId` TEXT, " +
                "`archived` INTEGER NOT NULL, $SYNC)",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_colleague_coachId` ON `colleague` (`coachId`)")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `colleague_scheme_version` (`id` TEXT NOT NULL, `colleagueId` TEXT NOT NULL, " +
                "`validFrom` TEXT NOT NULL, `kind` TEXT NOT NULL, $SYNC)",
        )
        connection.exec(
            "CREATE INDEX IF NOT EXISTS `index_colleague_scheme_version_colleagueId_validFrom` ON `colleague_scheme_version` " +
                "(`colleagueId`, `validFrom`)",
        )
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `month_record` (`id` TEXT NOT NULL, `month` TEXT NOT NULL, `planAmount` INTEGER, " +
                "`advanceActual` INTEGER, `closed` INTEGER NOT NULL, $SYNC)",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_month_record_month` ON `month_record` (`month`)")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `month_adjustment` (`id` TEXT NOT NULL, `month` TEXT NOT NULL, `amount` INTEGER NOT NULL, " +
                "`comment` TEXT NOT NULL, `inClubAccrual` INTEGER NOT NULL, $SYNC)",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_month_adjustment_month` ON `month_adjustment` (`month`)")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `archived_month` (`id` TEXT NOT NULL, `month` TEXT NOT NULL, `earned` INTEGER NOT NULL, " +
                "`tax` INTEGER NOT NULL, `received` INTEGER NOT NULL, `plan` INTEGER, `ptCount` INTEGER NOT NULL, " +
                "`splitCount` INTEGER NOT NULL, `groupChildren` INTEGER NOT NULL, `dutyMinutes` INTEGER NOT NULL, $SYNC)",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_archived_month_month` ON `archived_month` (`month`)")
    }
}

/**
 * Версия 6 (шаг 3.8): отметки «Рассчитались» с коллегами за месяц (ТЗ 4.11, 5.12). Новая таблица пустая, прежние
 * записи не меняются. Таблица — точно такая, какую строит Room (схема `6.json`).
 */
internal object Migration5To6 : Migration(5, 6) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `colleague_settlement` (`id` TEXT NOT NULL, `month` TEXT NOT NULL, " +
                "`colleagueId` TEXT NOT NULL, `amount` INTEGER NOT NULL, `coachId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, `version` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_colleague_settlement_month` ON `colleague_settlement` (`month`)")
    }
}

/**
 * Версия 7 (шаг 3.12): кого предупредить об отпуске (ТЗ 5.16). Новая таблица пустая, прежние записи не меняются.
 * Таблица — точно такая, какую строит Room (схема `7.json`).
 */
internal object Migration6To7 : Migration(6, 7) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `vacation_notice` (`id` TEXT NOT NULL, `vacationFrom` TEXT NOT NULL, " +
                "`vacationTo` TEXT NOT NULL, `clientId` TEXT NOT NULL, `dates` TEXT NOT NULL, `notifiedAt` INTEGER, " +
                "`coachId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `version` INTEGER NOT NULL, " +
                "`deletedAt` INTEGER, PRIMARY KEY(`id`))",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_vacation_notice_vacationTo` ON `vacation_notice` (`vacationTo`)")
    }
}

/**
 * Версия 8 (шаг 3.9в): отметка «Дежурства сверены» в записи месяца (ТЗ 5.14, 3.6) — часы, на которых сверили.
 * У прежних месяцев отметки нет.
 */
internal object Migration7To8 : Migration(7, 8) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `month_record` ADD COLUMN `dutiesCheckedMin` INTEGER")
    }
}

/** Версия 9 (шаг 3.9е): свой цвет дежурства у типа (ТЗ 3.3, 5.3); у прежних типов его нет — цвет места. */
internal object Migration8To9 : Migration(8, 9) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `training_type` ADD COLUMN `dutyColor` TEXT")
    }
}

/** Версия 10 (шаг 3.9н): «Убрать из списка» «Без записи» у клиента (ТЗ 4.15); у прежних клиентов — пусто. */
internal object Migration9To10 : Migration(9, 10) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `client` ADD COLUMN `followupDismissedAt` INTEGER")
    }
}

/**
 * Версия 11 (шаг 4.2а): сверка с 1С (ТЗ 3.7, 8) — услуги, имена, сверки и их пункты. Новые таблицы пустые, прежние
 * записи не меняются. Таблицы — точно такие, какие строит Room (схема `11.json`).
 */
internal object Migration10To11 : Migration(10, 11) {
    private const val SYNC = "`coachId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
        "`version` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))"

    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `service_mapping_1c` (`id` TEXT NOT NULL, `name1c` TEXT NOT NULL, `typeId` TEXT NOT NULL, " +
                "`locationId` TEXT NOT NULL, $SYNC",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_service_mapping_1c_name1c` ON `service_mapping_1c` (`name1c`)")
        connection.exec("CREATE TABLE IF NOT EXISTS `client_alias_1c` (`id` TEXT NOT NULL, `nameKey` TEXT NOT NULL, `clientId` TEXT NOT NULL, $SYNC")
        connection.exec("CREATE INDEX IF NOT EXISTS `index_client_alias_1c_nameKey` ON `client_alias_1c` (`nameKey`)")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `reconciliation` (`id` TEXT NOT NULL, `fileName` TEXT NOT NULL, `periodFrom` TEXT NOT NULL, " +
                "`periodTo` TEXT NOT NULL, `generatedAt` TEXT, `coachName1c` TEXT, `rowsTotal` INTEGER NOT NULL, `matched` INTEGER NOT NULL, " +
                "`checkedUntil` TEXT NOT NULL, $SYNC",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_reconciliation_periodFrom_periodTo` ON `reconciliation` (`periodFrom`, `periodTo`)")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `reconciliation_item` (`id` TEXT NOT NULL, `reconciliationId` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`itemKey` TEXT NOT NULL, `at` TEXT NOT NULL, `trainingId` TEXT, `clientId` TEXT, `statusDiffers` INTEGER NOT NULL, " +
                "`serviceDiffers` INTEGER NOT NULL, `rowAt` TEXT, `rowServiceName` TEXT, `rowClient` TEXT, `rowStatus` TEXT, " +
                "`resolution` TEXT NOT NULL, `resolvedAt` INTEGER, $SYNC",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_reconciliation_item_reconciliationId` ON `reconciliation_item` (`reconciliationId`)")
        connection.exec("CREATE INDEX IF NOT EXISTS `index_reconciliation_item_resolution` ON `reconciliation_item` (`resolution`)")
    }
}

/**
 * Версия 12 (шаг 3.9у): «Оставить» на вопрос «Не ходит 30 дней» у места в составе группы (ТЗ 5.10). Составы
 * не меняются: у прежних записей — ни разу не оставляли.
 */
internal object Migration11To12 : Migration(11, 12) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `group_member` ADD COLUMN `absenceKeptOn` TEXT")
        connection.exec("ALTER TABLE `group_member` ADD COLUMN `absenceKeeps` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * Версия 13 (шаг 3.9х): «Напомнить с» и «Скрыть до этого дня» у записи листа ожидания (4.16). Прежние записи — без
 * дня: видны и ждут, как раньше.
 */
internal object Migration12To13 : Migration(12, 13) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `wait_entry` ADD COLUMN `remindFrom` TEXT")
        connection.exec("ALTER TABLE `wait_entry` ADD COLUMN `hideUntilRemind` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * Версия 14 (шаг 3.14а): выключатель «Надёжность клиентов» в настройках тренера (4.18). У прежних — включена: ею уже
 * пользуются.
 */
internal object Migration13To14 : Migration(13, 14) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `reliabilityEnabled` INTEGER NOT NULL DEFAULT 1")
    }
}

/**
 * Версия 15 (шаг 3.16): «Придёт» у участия — на какое начало тренировки клиент подтвердил приход («Уточнить, придёт ли»).
 */
internal object Migration14To15 : Migration(14, 15) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `participation` ADD COLUMN `confirmedStart` TEXT")
    }
}

/**
 * Версия 16 (шаг 5.3л): чей ребёнок — у места в составе группы и у участия, для групп «Каждый своих» (4.8). Прежние
 * дети — мои: так их и считали.
 */
internal object Migration15To16 : Migration(15, 16) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `group_member` ADD COLUMN `coach` TEXT NOT NULL DEFAULT 'SELF'")
        connection.exec("ALTER TABLE `participation` ADD COLUMN `coach` TEXT NOT NULL DEFAULT 'SELF'")
    }
}

/**
 * Версия 17 (шаг 5.3с): у типа отметка «Клиент платит мне напрямую». Прежние типы — через кассу клуба, как и были.
 */
internal object Migration16To17 : Migration(16, 17) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `training_type` ADD COLUMN `paidDirect` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * Версия 18 (шаг 5.3ч): в настройках «Дневник групп в кабинете». Выключен — план и факт групп родители не видят;
 * так и у прежних тренеров: до этого шага они были видны, но решение Дмитрия — по умолчанию скрыть.
 */
internal object Migration17To18 : Migration(17, 18) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `cabinetGroupDiary` INTEGER NOT NULL DEFAULT 0")
    }
}

/** 18 → 19 (шаг 5.3э): «Разобрано» у сверки с 1С. Сверки и пункты остаются, все — не разобранные. */
internal object Migration18To19 : Migration(18, 19) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `reconciliation` ADD COLUMN `reviewedAt` INTEGER")
    }
}

/** 19 → 20 (шаг 5.10в): «В прогнозе» у типа. Все прежние типы — в прогнозе, как и считалось до этого шага. */
internal object Migration19To20 : Migration(19, 20) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `training_type` ADD COLUMN `inForecast` INTEGER NOT NULL DEFAULT 1")
    }
}

/**
 * 20 → 21 (шаги 5.10д–5.10ж): рабочий график, личные дела и напоминания. График выключен, личное выключено —
 * у прежних тренеров всё работает, как до этого шага; прежние записи таблицы запретов — запреты.
 */
internal object Migration20To21 : Migration(20, 21) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `workSchedule` TEXT")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `personalEnabled` INTEGER NOT NULL DEFAULT 0")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `personalColor` TEXT NOT NULL DEFAULT 'mustard'")
        connection.exec("ALTER TABLE `schedule_block` ADD COLUMN `kind` TEXT NOT NULL DEFAULT 'RESTRICTION'")
        connection.exec("ALTER TABLE `schedule_block` ADD COLUMN `travelMinutes` INTEGER NOT NULL DEFAULT 0")
        connection.exec("ALTER TABLE `schedule_block` ADD COLUMN `blocksTrainings` INTEGER NOT NULL DEFAULT 1")
        connection.exec("ALTER TABLE `schedule_block` ADD COLUMN `monthly` INTEGER NOT NULL DEFAULT 0")
        connection.exec("ALTER TABLE `schedule_block` ADD COLUMN `notifyMinutes` INTEGER")
    }
}

/**
 * 21 → 22 (шаг 5.13в): второй цвет места — переход цвета. Пусто у всех прежних мест: переход подбирается
 * по прежнему цвету (`ReferenceRules.gradientPartner`), сам цвет места не меняется.
 */
internal object Migration21To22 : Migration(21, 22) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `location` ADD COLUMN `color2` TEXT NOT NULL DEFAULT ''")
    }
}

/** 22 → 23 (шаг 5.14е): второй цвет перехода личных дел. Пусто — переход подобран по прежнему цвету, как у мест. */
internal object Migration22To23 : Migration(22, 23) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `personalColor2` TEXT NOT NULL DEFAULT ''")
    }
}

/** 23 → 24 (шаг 5.16): второй цвет перехода у своего цвета дежурства. Пусто — подобранный к первому, как у мест. */
internal object Migration23To24 : Migration(23, 24) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `training_type` ADD COLUMN `dutyColor2` TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * 24 → 25 (шаг 5.37): «Уточнить, придёт ли» — выключатель и порог в настройках тренера. Включено и ниже 75 % —
 * у прежних тренеров всё как до этого шага.
 */
internal object Migration24To25 : Migration(24, 25) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `confirmEnabled` INTEGER NOT NULL DEFAULT 1")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `confirmBelow` INTEGER NOT NULL DEFAULT 75")
    }
}

/**
 * 25 → 26 (шаг 5.38): соревнования (ТЗ 5.21) — соревнования, участники и старты. Новые таблицы пустые; триггеры
 * очереди изменений ставятся при открытии базы ([SyncOutbox]).
 */
internal object Migration25To26 : Migration(25, 26) {
    private const val SYNC = "`coachId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
        "`version` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))"

    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `competition` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                "`poolM` INTEGER NOT NULL, `place` TEXT, `rules` TEXT NOT NULL, `items` TEXT NOT NULL, $SYNC",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_competition_date` ON `competition` (`date`)")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `competition_entry` (`id` TEXT NOT NULL, `competitionId` TEXT NOT NULL, " +
                "`clientId` TEXT NOT NULL, `handedIn` TEXT NOT NULL, $SYNC",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_competition_entry_competitionId` ON `competition_entry` (`competitionId`)")
        connection.exec("CREATE INDEX IF NOT EXISTS `index_competition_entry_clientId` ON `competition_entry` (`clientId`)")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `competition_start` (`id` TEXT NOT NULL, `competitionId` TEXT NOT NULL, " +
                "`entryId` TEXT NOT NULL, `clientId` TEXT NOT NULL, `style` TEXT NOT NULL, `distanceM` INTEGER NOT NULL, " +
                "`entryCs` INTEGER, `resultCs` INTEGER, `place` INTEGER, `resultId` TEXT, $SYNC",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_competition_start_entryId` ON `competition_start` (`entryId`)")
        connection.exec("CREATE INDEX IF NOT EXISTS `index_competition_start_competitionId` ON `competition_start` (`competitionId`)")
        connection.exec("CREATE INDEX IF NOT EXISTS `index_competition_start_clientId` ON `competition_start` (`clientId`)")
    }
}

/**
 * 26 → 27 (шаг 5.44): дежурства — «Неполный час — как полный» и строка на «Главной». Оба выключены: деньги и
 * «Главная» у прежних тренеров не меняются.
 */
internal object Migration26To27 : Migration(26, 27) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `dutyRoundUp` INTEGER NOT NULL DEFAULT 0")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `dutyOnHome` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * 27 → 28 (шаг 5.46): «Не ходят в группу» — свои выключатели, срок и порог у каждого тренера. Срок 30 дней и порог 50 %,
 * как было. «Ходят редко» до шага спрашивали только при включённой надёжности — у прежних тренеров так и остаётся.
 */
internal object Migration27To28 : Migration(27, 28) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `groupAbsentEnabled` INTEGER NOT NULL DEFAULT 1")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `groupAbsentDays` INTEGER NOT NULL DEFAULT 30")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `groupRareEnabled` INTEGER NOT NULL DEFAULT 1")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `groupRareBelow` INTEGER NOT NULL DEFAULT 50")
        connection.exec("UPDATE `coach_settings` SET `groupRareEnabled` = `reliabilityEnabled`")
    }
}

/**
 * Версия 29 (шаг 5.49а): заметка к делу и напоминанию, дни «Сделано» у напоминания; неотмеченные напоминания идут в
 * «Нужно сделать» только с дня обновления (по часам клуба, UTC+5) — прежние без отметок остаются историей.
 */
internal object Migration28To29 : Migration(28, 29) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `schedule_block` ADD COLUMN `note` TEXT NOT NULL DEFAULT ''")
        connection.exec("ALTER TABLE `schedule_block` ADD COLUMN `doneDates` TEXT NOT NULL DEFAULT ''")
        connection.exec("ALTER TABLE `coach_settings` ADD COLUMN `remindersMarkedFrom` TEXT")
        connection.exec("UPDATE `coach_settings` SET `remindersMarkedFrom` = date('now', '+5 hours')")
    }
}

/**
 * Версия 30 (шаг 5.50): ступеней сколько угодно и надбавка. У ступеней — пороги и надбавка списком, у ставки — своя
 * надбавка списком и «как в ступенях». Прежние записи не трогаются: пусто — читаются по `t2From`/`t3From` и
 * `amountT2`/`amountT3`, так что прошлые месяцы считаются как раньше.
 */
internal object Migration29To30 : Migration(29, 30) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `rate_version` ADD COLUMN `bonuses` TEXT")
        connection.exec("ALTER TABLE `rate_version` ADD COLUMN `bonusFromTiers` INTEGER NOT NULL DEFAULT 0")
        connection.exec("ALTER TABLE `tier_scheme_version` ADD COLUMN `thresholds` TEXT")
        connection.exec("ALTER TABLE `tier_scheme_version` ADD COLUMN `bonuses` TEXT")
    }
}

/**
 * Версия 31: таблицы «защищённого режима» прежнего помощника. Была только в сборках для проверки; в выпущенные версии
 * не вошла. Переход остаётся, чтобы путь от версии 30 к 32 и от 31 к 32 был один ([Migration31To32]).
 */
internal object Migration30To31 : Migration(30, 31) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("CREATE TABLE IF NOT EXISTS `sync_cas_mode` (`id` TEXT NOT NULL, `epoch` TEXT NOT NULL, PRIMARY KEY(`id`))")
        connection.exec("CREATE TABLE IF NOT EXISTS `sync_cas_shadow` (`entity` TEXT NOT NULL, `rowId` TEXT NOT NULL, `epoch` TEXT NOT NULL, `seq` INTEGER NOT NULL, `canonicalJson` TEXT NOT NULL, PRIMARY KEY(`entity`, `rowId`))")
        connection.exec("CREATE TABLE IF NOT EXISTS `sync_cas_pending` (`entity` TEXT NOT NULL, `rowId` TEXT NOT NULL, `epoch` TEXT NOT NULL, `baseSeq` INTEGER, `baseJson` TEXT, `operationId` TEXT, `requestJson` TEXT, `state` TEXT NOT NULL, PRIMARY KEY(`entity`, `rowId`))")
        connection.exec("CREATE TABLE IF NOT EXISTS `sync_cas_receipt` (`operationId` TEXT NOT NULL, `entity` TEXT NOT NULL, `rowId` TEXT NOT NULL, `epoch` TEXT NOT NULL, `seq` INTEGER NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`operationId`))")
    }
}

/**
 * Версия 32: «защищённый режим» убран, телефон снова обменивается обычной очередью (7.2). Ничего из записей тренера не
 * стирается: правка, которая ждала отправки в прежней очереди режима, переходит в обычную, если её там ещё нет.
 * Триггеры режима убираются до таблиц: оставшийся триггер на стёртую таблицу не дал бы записать ни одной правки.
 */
internal object Migration31To32 : Migration(31, 32) {
    override suspend fun migrate(connection: SQLiteConnection) {
        val tables = connection.rows("SELECT name FROM sqlite_master WHERE type = 'table'").map { it[0] }.toSet()
        connection.rows("SELECT name FROM sqlite_master WHERE type = 'trigger' AND sql LIKE '%sync_cas_%'").forEach { (name) ->
            connection.exec("DROP TRIGGER `$name`")
        }
        if ("sync_cas_pending" in tables && "sync_outbox" in tables) {
            connection.rows("SELECT DISTINCT entity FROM sync_cas_pending").map { it[0] }
                .filter { it in SyncRules.ENTITIES && it in tables }
                .forEach { entity ->
                    connection.exec(
                        "INSERT OR IGNORE INTO sync_outbox (entity, rowId, updatedAt) SELECT '$entity', t.id, t.updatedAt FROM `$entity` t " +
                            "JOIN sync_cas_pending p ON p.entity = '$entity' AND p.rowId = t.id",
                    )
                }
        }
        tables.filter { it.startsWith("sync_cas_") }.forEach { connection.exec("DROP TABLE `$it`") }
    }
}

/**
 * Версия 33 (шаг 5.42): «Сдать до» у соревнования. Столбец необязательный, у прежних соревнований пуст; телефоны прежних
 * версий его не присылают — своё значение при этом остаётся (`SyncOutbox.write`).
 */
internal object Migration32To33 : Migration(32, 33) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `competition` ADD COLUMN `dueDate` TEXT")
    }
}

/** Выполнить [sql] с параметрами по порядку: строки и целые числа. */
private fun SQLiteConnection.exec(sql: String, vararg args: Any) {
    val statement = prepare(sql)
    try {
        args.forEachIndexed { i, value ->
            when (value) {
                is Int -> statement.bindLong(i + 1, value.toLong())
                is Long -> statement.bindLong(i + 1, value)
                else -> statement.bindText(i + 1, value.toString())
            }
        }
        while (statement.step()) Unit
    } finally {
        statement.close()
    }
}

/** Строки ответа текстом: столбец за столбцом. */
private fun SQLiteConnection.rows(sql: String): List<List<String>> {
    val statement = prepare(sql)
    try {
        val result = mutableListOf<List<String>>()
        while (statement.step()) {
            result += (0 until statement.getColumnCount()).map { statement.getText(it) }
        }
        return result
    } finally {
        statement.close()
    }
}
