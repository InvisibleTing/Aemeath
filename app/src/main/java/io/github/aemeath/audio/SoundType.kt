package io.github.aemeath.audio

/**
 * Catálogo de sonidos. [gain] iguala el volumen percibido entre sonidos
 * (calibrado para un RMS aproximado de 0.15 a volumen máximo).
 */
enum class SoundType(
    val label: String,
    val emoji: String,
    val gain: Float,
    val factory: () -> SoundGenerator,
) {
    RAIN("Lluvia", "🌧️", 1.3f, { Rain() }),
    THUNDER("Truenos lejanos", "⛈️", 2.0f, { Thunder() }),
    OCEAN("Olas del mar", "🌊", 1.4f, { Ocean() }),
    STREAM("Arroyo", "💧", 2.2f, { Stream() }),
    WIND("Viento", "🍃", 3.0f, { Wind() }),
    FIRE("Fogata", "🔥", 1.2f, { Fire() }),
    CRICKETS("Noche de grillos", "🦗", 0.5f, { Crickets() }),
    FAN("Ventilador", "🌀", 0.95f, { Fan() }),
    HEARTBEAT("Latido", "❤️", 0.5f, { Heartbeat() }),
    WHITE("Ruido blanco", "⚪", 0.25f, { WhiteNoise() }),
    PINK("Ruido rosa", "🌸", 0.8f, { PinkNoise() }),
    BROWN("Ruido marrón", "🟤", 0.75f, { BrownNoise() }),
}
