package com.akenory.personalka.android

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.akenory.personalka.domain.about.UpdateRules
import com.akenory.personalka.domain.format.AboutFormat
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Проверка и загрузка переживают смену темы. При сворачивании приложения установщик сам не откроется. */
internal class UpdatePromptModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PersonalkaApplication
    private val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private var nextCheck = 0L
    private var job: Job? = null
    var update by mutableStateOf<PhoneUpdate?>(null)
        private set
    var progress by mutableStateOf<Int?>(null)
        private set
    var ready by mutableStateOf<File?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun onEntry(about: AndroidAbout) {
        val now = SystemClock.elapsedRealtime()
        if (update != null || job?.isActive == true || now < nextCheck) return
        // Быстрые переключения между приложениями не расходуют лимит GitHub.
        nextCheck = now + 60_000
        job = viewModelScope.launch {
            val response = about.release() ?: return@launch
            val latest = PhoneUpdate.available(about.build, response) ?: return@launch
            if (!latest.postponed(prefs.getInt("build", 0), prefs.getLong("later", 0), System.currentTimeMillis())) {
                update = latest
            }
        }
    }

    fun later() {
        val current = update ?: return
        job?.cancel()
        prefs.edit {
            putInt("build", current.build)
            putLong("later", System.currentTimeMillis())
        }
        update = null
        progress = null
        ready = null
        error = null
    }

    fun download() {
        val current = update ?: return
        if (progress != null) return
        progress = 0
        error = null
        job = viewModelScope.launch {
            try {
                ready = withContext(Dispatchers.IO) {
                    downloadApk(app, current) { if (update == current) progress = it }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Не удалось скачать или проверить обновление. Попробуйте ещё раз."
            } finally {
                progress = null
            }
        }
    }

    fun install(context: Context) {
        val file = ready ?: return
        if (!file.isFile) {
            ready = null
            error = "Android очистил временный файл. Скачайте обновление ещё раз."
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            // Установщик — своей задачей. Внутри нашей Android при обновлении убирает экран приложения из-под него, и
            // «Открыть» возвращает на рабочий стол (Android 13, шаг 5.59).
            context.startActivity(
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            later()
        } catch (_: RuntimeException) {
            error = "Не удалось открыть установщик. Можно скачать APK через «Ещё → О приложении»."
        }
    }

    fun permissionDenied() {
        error = "Android не разрешил установку. Разрешите её для «Персоналки» или скачайте APK через «Ещё → О приложении»."
    }
}

private suspend fun downloadApk(context: Context, update: PhoneUpdate, progress: (Int) -> Unit): File {
    val directory = File(context.cacheDir, "updates")
    directory.mkdirs()
    val file = File.createTempFile("personalka-", ".apk", directory)
    val connection = URL(UpdateRules.APK_URL).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.useCaches = false
        check(connection.responseCode == HttpURLConnection.HTTP_OK && connection.url.protocol == "https")
        connection.inputStream.use { input ->
            file.outputStream().use { output -> update.copyVerified(input, output, progress) }
        }
        @Suppress("DEPRECATION")
        val apk = context.packageManager.getPackageArchiveInfo(file.path, 0)
        check(apk != null && apk.packageName == context.packageName && apk.longVersionCode == update.build.toLong())
        directory.listFiles()?.filter { it != file }?.forEach { it.delete() }
        return file
    } catch (failure: Exception) {
        file.delete()
        throw failure
    } finally {
        connection.disconnect()
    }
}

@Composable
internal fun UpdatePrompt(model: UpdatePromptModel) {
    val update = model.update ?: return
    val context = LocalContext.current
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (context.packageManager.canRequestPackageInstalls()) model.install(context) else model.permissionDenied()
    }
    val progress = model.progress
    val ready = model.ready != null
    val needsPermission = ready && !context.packageManager.canRequestPackageInstalls()
    AlertDialog(
        onDismissRequest = model::later,
        title = { Text(AboutFormat.available(update.build)) },
        text = {
            Text(
                model.error ?: when {
                    progress != null -> "Скачиваем обновление… $progress %"
                    needsPermission -> "Файл проверен. В настройках Android разрешите установку из этого источника для «Персоналки» и вернитесь сюда."
                    ready -> "Файл проверен. Подтвердите обновление в окне Android. Данные сохранятся."
                    else -> "Скачать обновление с GitHub (${(update.size + 999_999) / 1_000_000} МБ)? Данные сохранятся."
                },
            )
        },
        confirmButton = {
            when {
                progress != null -> Unit
                !ready -> TextButton(onClick = model::download) { Text(AboutFormat.DOWNLOAD) }
                needsPermission -> TextButton(onClick = {
                    try {
                        settings.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()))
                    } catch (_: RuntimeException) {
                        model.permissionDenied()
                    }
                }) { Text("В настройки") }
                else -> TextButton(onClick = { model.install(context) }) { Text("Установить") }
            }
        },
        dismissButton = {
            TextButton(onClick = model::later) { Text(if (progress == null) "Позже" else "Отменить") }
        },
    )
}
