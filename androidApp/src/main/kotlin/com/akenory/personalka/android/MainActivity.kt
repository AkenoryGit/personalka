package com.akenory.personalka.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.akenory.personalka.BuildConfig
import com.akenory.personalka.data.prefs.DevicePrefs
import com.akenory.personalka.domain.about.AppTheme
import com.akenory.personalka.domain.format.CabinetLinkFormat
import com.akenory.personalka.ui.App
import com.akenory.personalka.ui.clients.CabinetTools
import com.akenory.personalka.ui.clients.LocalMaxMessenger
import com.akenory.personalka.ui.components.LocalTilt
import com.akenory.personalka.ui.components.ProvideAvatarPhotos
import com.akenory.personalka.ui.reminders.AppLink
import com.akenory.personalka.ui.settings.BackupTools
import com.akenory.personalka.ui.settings.CrashReport
import com.akenory.personalka.ui.settings.SyncTools
import com.akenory.personalka.ui.theme.PersonalkaTheme
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    /** Наклон телефона для блика на «Деньгах» (шаг 5.12д). */
    private val tilt by lazy { AndroidTilt(applicationContext, lifecycle) }
    private val updates by viewModels<UpdatePromptModel>()
    private val about by lazy { AndroidAbout(applicationContext, (application as PersonalkaApplication).crashLogFile) }

    /** Нажатое уведомление (шаг 2.5): приложение открывает нужный экран и сбрасывает ссылку. */
    private var link by mutableStateOf<AppLink?>(null)

    /** Первый показ окна — обмен уже идёт с запуска приложения; дальше каждый возврат — обмен сразу (7.2, п. 4). */
    private var shown = false

    /** Текст ошибки, на которой закрылся прошлый запуск: сначала он, потом приложение. */
    private var crash by mutableStateOf<String?>(null)

    /** Окна файлов: сюда же приходит отчёт 1С, присланный через «Поделиться» (шаг 4.2б). */
    private var files: AndroidFiles? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Экран во весь размер, значки строки состояния — по теме телефона, как и тема приложения.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Сложение и разложение Fold окно не пересоздаёт (configChanges в манифесте): Compose просто
        // перекладывает экран под новую ширину, открытый раздел и прокрутка остаются на месте.
        val app = application as PersonalkaApplication
        val files = AndroidFiles(this)
        this.files = files
        val backup = BackupTools(app.backup, files)
        val sync = SyncTools(app.sync, app.syncRunner::now)
        val cabinets = CabinetTools(app.cabinets, ::share, ::copy, app.sync) { url, onClose, modifier -> AndroidBrowser(url, onClose, modifier) }
        val voice = if (AndroidVoice.availableOn(this)) AndroidVoice(this) else null
        val photos = AndroidPhotos(this)
        val max = AndroidMax(this)
        val notifications = AndroidNotifications(this, app.prefs, app::remindersChanged)
        // Пересоздание окна при смене темы не открывает уведомление второй раз.
        if (savedInstanceState == null) link = linkOf(intent)
        crash = runCatching { app.crashFile.takeIf { it.exists() }?.readText() }.getOrNull()
        setContent {
            val report = crash
            if (report != null) {
                // Окно ошибки — в теме, выбранной в «О приложении» (шаг 5.33).
                val theme = AppTheme.of(app.prefs.string(DevicePrefs.APP_THEME))
                val dark = theme.isDark(isSystemInDarkTheme())
                LaunchedEffect(dark) { systemBars(dark) }
                CrashReport(report, ::copy, dark) {
                    app.keepCrash(report)
                    app.crashFile.delete()
                    crash = null
                }
            } else {
                Main(app, backup, sync, cabinets, voice, photos, max, notifications)
                if (BuildConfig.DEBUG && updates.update != null) {
                    val theme = AppTheme.of(app.prefs.string(DevicePrefs.APP_THEME))
                    PersonalkaTheme(dark = theme.isDark(isSystemInDarkTheme())) { UpdatePrompt(updates) }
                }
            }
        }
    }

    /** Само приложение: окно ошибки прошлого запуска закрыто или его не было. */
    @Composable
    private fun Main(
        app: PersonalkaApplication,
        backup: BackupTools,
        sync: SyncTools,
        cabinets: CabinetTools,
        voice: AndroidVoice?,
        photos: AndroidPhotos,
        max: AndroidMax,
        notifications: AndroidNotifications,
    ) {
        // Разрешение на уведомления (Android 13+) — один раз, когда первый запуск пройден: сводка включена сразу.
        LaunchedEffect(Unit) {
            app.settings.coach.first { it != null }
            notifications.askOnce()
        }
        ProvideAvatarPhotos(photos, app.clients.ids, app.cabinets.consents) {
            CompositionLocalProvider(LocalMaxMessenger provides max, LocalTilt provides tilt) {
                App(
                    versionName = BuildConfig.VERSION_NAME,
                    settings = app.settings,
                    clients = app.clients,
                    groups = app.groups,
                    calendar = app.calendar,
                    prefs = app.prefs,
                    backup = backup,
                    account = app.account,
                    sync = sync,
                    cabinets = cabinets,
                    shareText = ::share,
                    voice = voice,
                    reminders = app.reminders,
                    notifications = notifications,
                    link = link,
                    onLink = { link = null },
                    backHandler = { enabled, onBack -> BackHandler(enabled = enabled, onBack = onBack) },
                    watch = app.watch,
                    about = about,
                    onTheme = { _, dark -> systemBars(dark) },
                )
            }
        }
    }

    /**
     * Значки строки состояния и навигации — под тему приложения, а не телефона (шаг 5.33): тёмная тема в светлом
     * телефоне — светлые значки. Подложка кнопок навигации — та же, что у `enableEdgeToEdge()` по умолчанию.
     */
    private fun systemBars(dark: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
        )
    }

    override fun onStart() {
        super.onStart()
        if (BuildConfig.DEBUG) updates.onEntry(about)
        if (shown) (application as PersonalkaApplication).syncRunner.now()
        shown = true
        (application as PersonalkaApplication).assistantWorker.start(lifecycleScope)
    }

    override fun onStop(){
        (application as PersonalkaApplication).assistantWorker.stop()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        link = linkOf(intent)
    }

    /** «Отправить» ссылку кабинета (5.9): системное «Поделиться» — мессенджер выбирает тренер. */
    private fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, null))
    }

    /** «Скопировать» — тот же текст, что у «Отправить»: ссылка и код. */
    private fun copy(text: String) {
        val clipboard = getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(CabinetLinkFormat.BUTTON, text))
    }

    private companion object {
        /** Подложка кнопок навигации, как в `androidx.activity.EdgeToEdge`. */
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }

    /** Уведомление — его экран; присланный PDF — «Сверки» с загрузкой отчёта. */
    private fun linkOf(intent: Intent?): AppLink? =
        if (files?.receive(intent) == true) AppLink.Report1c else AppLink.parse(intent?.getStringExtra(AndroidReminders.EXTRA_LINK))
}
