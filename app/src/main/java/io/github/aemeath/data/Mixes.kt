package io.github.aemeath.data

import android.content.Context
import io.github.aemeath.audio.SoundType
import io.github.aemeath.audio.SoundType.BROWN
import io.github.aemeath.audio.SoundType.CAFE
import io.github.aemeath.audio.SoundType.CRICKETS
import io.github.aemeath.audio.SoundType.FAN
import io.github.aemeath.audio.SoundType.FIRE
import io.github.aemeath.audio.SoundType.HEARTBEAT
import io.github.aemeath.audio.SoundType.HIGHWAY
import io.github.aemeath.audio.SoundType.OCEAN
import io.github.aemeath.audio.SoundType.PINK
import io.github.aemeath.audio.SoundType.PURR
import io.github.aemeath.audio.SoundType.RAIN
import io.github.aemeath.audio.SoundType.ROOF_RAIN
import io.github.aemeath.audio.SoundType.STREAM
import io.github.aemeath.audio.SoundType.THUNDER
import io.github.aemeath.audio.SoundType.TRAIN
import io.github.aemeath.audio.SoundType.WIND
import org.json.JSONArray
import org.json.JSONObject

data class Mix(val name: String, val sounds: Map<SoundType, Float>)

val PRESET_MIXES = listOf(
    Mix("Noche lluviosa", mapOf(RAIN to 0.7f, THUNDER to 0.5f)),
    Mix("Cabaña junto al fuego", mapOf(FIRE to 0.7f, RAIN to 0.4f)),
    Mix("Playa de noche", mapOf(OCEAN to 0.8f, WIND to 0.3f)),
    Mix("Bosque tranquilo", mapOf(STREAM to 0.5f, CRICKETS to 0.4f, WIND to 0.25f)),
    Mix("Calma profunda", mapOf(BROWN to 0.7f)),
    Mix("Arrullo de bebé", mapOf(PINK to 0.5f, HEARTBEAT to 0.6f)),
    Mix("Ventilador y lluvia", mapOf(FAN to 0.6f, RAIN to 0.35f)),
    Mix("Viaje en tren de noche", mapOf(TRAIN to 0.7f, RAIN to 0.3f)),
    Mix("Tarde en el café", mapOf(CAFE to 0.6f, RAIN to 0.3f)),
    Mix("Ciudad bajo la lluvia", mapOf(HIGHWAY to 0.45f, ROOF_RAIN to 0.5f)),
    Mix("Siesta con gato", mapOf(PURR to 0.65f, FIRE to 0.3f)),
)

/** Guardado local sencillo con SharedPreferences + JSON (sin dependencias). */
class MixStore(context: Context) {
    private val prefs = context.getSharedPreferences("aemeath", Context.MODE_PRIVATE)

    fun loadLastSounds(): Map<SoundType, Float> =
        decodeSounds(prefs.getString(KEY_LAST, null))

    fun saveLastSounds(sounds: Map<SoundType, Float>) {
        prefs.edit().putString(KEY_LAST, encodeSounds(sounds).toString()).apply()
    }

    fun loadMixes(): List<Mix> {
        val raw = prefs.getString(KEY_MIXES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                Mix(o.getString("name"), decodeSounds(o.getJSONObject("sounds").toString()))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveMixes(mixes: List<Mix>) {
        val array = JSONArray()
        mixes.forEach { mix ->
            array.put(JSONObject().put("name", mix.name).put("sounds", encodeSounds(mix.sounds)))
        }
        prefs.edit().putString(KEY_MIXES, array.toString()).apply()
    }

    private fun encodeSounds(sounds: Map<SoundType, Float>): JSONObject {
        val o = JSONObject()
        sounds.forEach { (type, volume) -> o.put(type.name, volume.toDouble()) }
        return o
    }

    private fun decodeSounds(raw: String?): Map<SoundType, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(raw)
            val result = mutableMapOf<SoundType, Float>()
            for (key in o.keys()) {
                val type = SoundType.entries.firstOrNull { it.name == key } ?: continue
                result[type] = o.getDouble(key).toFloat()
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private companion object {
        const val KEY_LAST = "last_sounds"
        const val KEY_MIXES = "mixes"
    }
}
