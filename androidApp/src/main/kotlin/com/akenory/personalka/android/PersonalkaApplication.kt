package com.akenory.personalka.android

import android.app.Application
import android.content.res.Configuration
import com.akenory.personalka.BuildConfig
import com.akenory.personalka.data.account.AccountRepository
import com.akenory.personalka.data.account.androidAccount
import com.akenory.personalka.data.account.payTypes
import com.akenory.personalka.data.backup.BackupRepository
import com.akenory.personalka.data.backup.UpdateCopies
import com.akenory.personalka.data.backup.fileBackupFolder
import com.akenory.personalka.data.backup.safBackupFolder
import com.akenory.personalka.data.cabinet.CabinetRepository
import com.akenory.personalka.data.cabinet.androidCabinets
import com.akenory.personalka.data.calendar.CalendarRepository
import com.akenory.personalka.data.clients.ClientRepository
import com.akenory.personalka.data.db.PersonalkaDatabase
import com.akenory.personalka.data.db.personalkaDatabase
import com.akenory.personalka.data.groups.GroupRepository
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.data.prefs.MoneyPrivacy
import com.akenory.personalka.data.prefs.devicePrefs
import com.akenory.personalka.data.settings.SettingsRepository
import com.akenory.personalka.data.sync.SyncRepository
import com.akenory.personalka.data.sync.SyncRunner
import com.akenory.personalka.data.sync.androidSync
import com.akenory.personalka.ui.reminders.Reminders
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import com.akenory.personalka.domain.about.CrashLogRules

/**
 * Приложение: одна база на всё время жизни процесса. Окно пересоздаётся при смене темы, база — нет.
 * Открывается при первом обращении, сама база создаётся Room в фоне при первом запросе. Если база в телефоне
 * прежней версии, перед переходом Room зовёт копию (ТЗ 10.2): к тому времени база уже собрана, и копия берёт её.
 */
class PersonalkaApplication : Application() {
    val database: PersonalkaDatabase by lazy {
        personalkaDatabase(this) { connection, from -> backup.beforeMigration(connection, from) }
    }
    // Виды оплаты — по возможности аккаунта из админки (27.10.2026): аккаунт читает базу через settings только в
    // своих запросах, поэтому ленивые поля друг друга не ждут.
    val settings: SettingsRepository by lazy { SettingsRepository(database, account.payTypes(System::currentTimeMillis), System::currentTimeMillis) }
    val clients: ClientRepository by lazy { ClientRepository(database, System::currentTimeMillis) }
    val groups: GroupRepository by lazy { GroupRepository(database, System::currentTimeMillis) }
    val calendar: CalendarRepository by lazy { CalendarRepository(database, account.payTypes(System::currentTimeMillis), System::currentTimeMillis) }

    /** Настройки этого телефона: масштаб календаря, папка и ключ копий. */
    val prefs: DevicePrefs by lazy { devicePrefs(this) }

    /** Скрыты ли суммы (шаг 5.52): один глаз на экраны, виджеты и часы. */
    val privacy: MoneyPrivacy by lazy { MoneyPrivacy(prefs) }

    /**
     * Резервная копия (шаг 1.15): папка — выбранная тренером через системный диалог; копии перед обновлением базы
     * (2.7б) — ещё и в личной папке приложения.
     */
    val backup: BackupRepository by lazy {
        val updates = UpdateCopies(fileBackupFolder(), File(filesDir, "update-backups").path)
        BackupRepository(database, prefs, safBackupFolder(this), updates, account.payTypes(System::currentTimeMillis), System::currentTimeMillis)
    }

    /** Аккаунт на сервере (шаг 2.8а): id тренера и адрес сервера — из базы, токен — в Android Keystore. */
    val account: AccountRepository by lazy {
        androidAccount(
            this,
            prefs,
            coachId = { settings.coach.first()?.id },
            serverUrl = { settings.coach.first()?.serverUrl },
        )
    }

    /**
     * Синхронизация (шаг 2.10а): адрес сервера — из базы, токен и аккаунт — те же, что у [account]. Обмен, пока процесс жив, —
     * [syncRunner]; при закрытом приложении — [SyncJob].
     */
    val sync: SyncRepository by lazy { androidSync(this, database, prefs, owner = { account.account.value?.email }) { settings.coach.first()?.serverUrl } }
    val syncRunner: SyncRunner by lazy { SyncRunner(sync) }

    /** Ссылки кабинетов (шаг 2.13): тот же сервер и токен, что у [account]; токены ссылок — в Android Keystore. */
    val cabinets: CabinetRepository by lazy { androidCabinets(this, database) { settings.coach.first()?.serverUrl } }

    /** Напоминания (шаг 2.5): проверка по будильнику ([ReminderReceiver]) и время следующей. */
    val reminders: Reminders by lazy { Reminders(calendar, clients, backup, prefs, System::currentTimeMillis, settings.months) }

    /**
     * Текст последней ошибки, на которой приложение закрылось: окно при следующем запуске показывает его, чтобы тренер
     * прислал разработчику (на телефоне журнала не достать).
     */
    /** Часы Galaxy Watch (шаг 5.3т): расписание, деньги дня и дела — на ячейки циферблата и плитку. */
    val watch: WatchBridge by lazy { WatchBridge(this, this, prefs) }

    /** Виджеты на экране телефона (шаг 5.9). */
    val widgets: WidgetBridge by lazy { WidgetBridge(this, this, prefs) }

    val crashFile: File get() = File(filesDir, "last-crash.txt")

    /** Журнал ошибок для «О приложении» (шаг 5.33): последние ошибки, которые тренер уже видел в окне при запуске. */
    val crashLogFile: File get() = File(filesDir, "crash-log.txt")

    /** Ошибку из окна при запуске — в журнал ([CrashLogRules]: последние пять). */
    fun keepCrash(report: String) {
        runCatching { crashLogFile.writeText(CrashLogRules.add(crashLogFile.takeIf { it.exists() }?.readText(), report)) }
    }

    /** Сбой фоновой работы (обмен, будильник) записывается и не роняет приложение — иначе оно падало бы при каждом запуске. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, e -> saveCrash(e) })

    private fun saveCrash(e: Throwable) {
        runCatching {
            crashFile.writeText("Версия ${BuildConfig.VERSION_NAME} · ${java.util.Date()}\n\n${e.stackTraceToString()}".take(CRASH_MAX))
        }
    }

    override fun onCreate() {
        super.onCreate()
        val system = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            saveCrash(e)
            system?.uncaughtException(thread, e)
        }
        AndroidReminders.createChannels(this)
        // Пока процесс жив, будильник следует за настройками и тренировками: новая тренировка сразу получает
        // своё «Дневник сразу», выключенная сводка снимает будильник.
        scope.launch {
            reminders.nextCheck().collect { AndroidReminders.schedule(this@PersonalkaApplication, it) }
        }
        // Обмен с сервером (7.2, п. 4): сразу при запуске, через 5 секунд после правки, раз в 15 минут; фоновая задача
        // стоит, пока сервер подключён.
        syncRunner.start(scope)
        // Часы (шаг 5.3т): пока процесс жив, правки и обмен с сервером сразу доходят до часов.
        watch.start(scope)
        // Виджеты (шаг 5.9): правки сразу видны на экране телефона.
        widgets.start(scope)
        scope.launch {
            sync.state.map { it.connected }.distinctUntilChanged().collect { SyncJob.schedule(this@PersonalkaApplication, it) }
        }
    }

    /** Fold сложили или разложили, на Android 10–11 сменилась тема — виджеты под новый вид. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scope.launch { Widgets.updateAll(this@PersonalkaApplication) }
    }

    private companion object {
        const val CRASH_MAX = 20_000
    }

    /**
     * Будильник или система просят обновить виджеты: сразу нарисовать из сохранённого, потом пересчитать из базы и сообщить
     * [done] (`goAsync`). [asked] — их система ждёт, даже если с прошлого раза ничего не изменилось.
     */
    fun refreshWidgets(asked: IntArray = IntArray(0), done: () -> Unit) {
        scope.launch {
            try {
                Widgets.updateAll(this@PersonalkaApplication, asked)
                widgets.refresh()
            } finally {
                done()
            }
        }
    }

    /** Размер виджета [id] поменяли: перерисовать сохранённое. */
    fun drawWidget(id: Int, done: () -> Unit) {
        scope.launch {
            try {
                Widgets.updateAll(this@PersonalkaApplication, intArrayOf(id))
            } finally {
                done()
            }
        }
    }

    /** «План на день», «Идущая тренировка» и разрешение не видны в базе — будильники переставляются по просьбе экрана. */
    fun remindersChanged() {
        scope.launch {
            Widgets.updateAll(this@PersonalkaApplication)
            AndroidReminders.schedule(this@PersonalkaApplication, reminders.nextCheck().first())
        }
    }
}
