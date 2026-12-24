package io.github.aemeath.data

import android.content.Context
import android.net.Uri
import io.github.aemeath.BuildConfig
import io.github.aemeath.audio.SoundType
import io.github.aemeath.playback.SoundController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Resultado de restaurar un respaldo. */
data class RestoreResult(val nights: Int, val mixes: Int)

/**
 * Respaldo en un archivo JSON: diario de sueño, mezclas guardadas y ajustes.
 * Lo guardas donde quieras (Drive, Descargas…) y lo restauras en otro teléfono.
 */
object Backup {
    private const val FORMAT = "aemeath-backup"

    fun suggestedName(): String =
        "aemeath-respaldo-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date()) + ".json"

    suspend fun export(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val nights = JSONArray()
        SleepDiary.nights.value.forEach { n ->
            nights.put(
                JSONObject()
                    .put("bed", n.bedtime).put("wake", n.wake).put("lat", n.latencyMin)
                    .put("wakes", n.awakenings).put("rating", n.rating)
                    .put("sounds", JSONArray(n.sounds)).put("score", n.score),
            )
        }
        val mixes = JSONArray()
        SoundController.savedMixes.value.forEach { m ->
            val sounds = JSONObject()
            m.sounds.forEach { (type, volume) -> sounds.put(type.name, volume.toDouble()) }
            mixes.put(JSONObject().put("name", m.name).put("sounds", sounds))
        }
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", 1)
            .put("app", BuildConfig.VERSION_NAME)
            .put("created", System.currentTimeMillis())
            .put("nights", nights)
            .put("mixes", mixes)
            .put("settings", JSONObject().put("glass", AppSettings.glass.value).put("seasonal", AppSettings.seasonal.value).put("theme", AppSettings.themeMode.value.name))
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("No se pudo abrir el archivo")
        out.bufferedWriter().use { it.write(root.toString(2)) }
    }

    /** Lee el archivo y lo une a lo que ya tienes (no borra nada). */
    suspend fun restore(context: Context, uri: Uri): RestoreResult {
        val root = withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo abrir el archivo")
            JSONObject(input.bufferedReader().use { it.readText() })
        }
        require(root.optString("format") == FORMAT) { "Este archivo no es un respaldo de Aemeath" }

        val nightsJson = root.optJSONArray("nights") ?: JSONArray()
        val nights = (0 until nightsJson.length()).mapNotNull { i ->
            try {
                val o = nightsJson.getJSONObject(i)
                val s = o.optJSONArray("sounds")
                SleepNight(
                    bedtime = o.getLong("bed"),
                    wake = o.getLong("wake"),
                    latencyMin = o.optInt("lat"),
                    awakenings = o.optInt("wakes"),
                    rating = o.optInt("rating", 3),
                    sounds = if (s == null) emptyList() else (0 until s.length()).map { s.getString(it) },
                    score = o.optInt("score"),
                )
            } catch (e: Exception) {
                null
            }
        }

        val mixesJson = root.optJSONArray("mixes") ?: JSONArray()
        val mixes = (0 until mixesJson.length()).mapNotNull { i ->
            try {
                val o = mixesJson.getJSONObject(i)
                val soundsObj = o.getJSONObject("sounds")
                val sounds = mutableMapOf<SoundType, Float>()
                for (key in soundsObj.keys()) {
                    val type = SoundType.entries.firstOrNull { it.name == key } ?: continue
                    sounds[type] = soundsObj.getDouble(key).toFloat()
                }
                if (sounds.isEmpty()) null else Mix(o.getString("name"), sounds)
            } catch (e: Exception) {
                null
            }
        }

        root.optJSONObject("settings")?.let { s ->
            if (s.has("glass")) AppSettings.setGlass(s.getBoolean("glass"))
            if (s.has("theme")) ThemeMode.entries.firstOrNull { it.name == s.getString("theme") }?.let { AppSettings.setThemeMode(it) }
            if (s.has("seasonal")) AppSettings.setSeasonal(s.getBoolean("seasonal"))
        }
        val addedNights = SleepDiary.importNights(nights)
        val addedMixes = SoundController.importMixes(mixes)
        return RestoreResult(addedNights, addedMixes)
    }
}
