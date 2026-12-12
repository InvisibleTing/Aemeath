package io.github.aemeath.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import io.github.aemeath.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Una versión publicada en GitHub Releases. */
data class ReleaseInfo(
    val versionCode: Int,
    val name: String,
    val notes: String,
    val apkUrl: String?,
)

/**
 * Actualizaciones automáticas desde las "Releases" del repositorio público.
 * Cada versión se publica con la etiqueta v1.0.N, donde N es el número de compilación.
 */
object Updater {
    private val api = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases"

    val currentVersion: Int get() = BuildConfig.VERSION_CODE
    val currentName: String get() = BuildConfig.VERSION_NAME

    /** La versión más reciente publicada, o null si no hay conexión. */
    suspend fun latest(): ReleaseInfo? = fetch("$api/latest")

    /** Las notas de una versión concreta (para el informe de novedades). */
    suspend fun release(versionName: String): ReleaseInfo? = fetch("$api/tags/v$versionName")

    private suspend fun fetch(url: String): ReleaseInfo? = withContext(Dispatchers.IO) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            if (conn.responseCode != 200) return@withContext null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name")
            val assets = json.optJSONArray("assets")
            var apk: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.getString("name").endsWith(".apk")) {
                        apk = a.getString("browser_download_url")
                        break
                    }
                }
            }
            ReleaseInfo(
                versionCode = tag.substringAfterLast('.').toIntOrNull() ?: 0,
                name = tag.removePrefix("v"),
                notes = json.optString("body").trim(),
                apkUrl = apk,
            )
        } catch (e: Exception) {
            null
        }
    }

    /** Descarga el APK informando el progreso (0..1). */
    suspend fun download(context: Context, url: String, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "aemeath-update.apk")
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        done += n
                        if (total > 0) {
                            val p = done.toFloat() / total
                            withContext(Dispatchers.Main) { onProgress(p) }
                        }
                    }
                }
            }
            file
        }

    /**
     * Abre el instalador de Android. La primera vez Android pide permiso para
     * instalar apps desde Aemeath: en ese caso abre los ajustes y devuelve false.
     */
    fun install(context: Context, file: File): Boolean {
        val pm = context.packageManager
        if (!pm.canRequestPackageInstalls()) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return true
    }
}
