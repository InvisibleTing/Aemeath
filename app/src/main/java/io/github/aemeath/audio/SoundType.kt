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
    // Lluvia y tormenta
    RAIN("Lluvia", "🌧️", 1.55f, { Rain() }),
    ROOF_RAIN("Lluvia en el techo", "🏠", 1.35f, { RoofRain() }),
    THUNDER("Truenos lejanos", "⛈️", 1.7f, { Thunder() }),

    // Naturaleza
    OCEAN("Olas del mar", "🌊", 1.4f, { Ocean() }),
    STREAM("Arroyo", "💧", 2.2f, { Stream() }),
    WIND("Viento", "🍃", 3.0f, { Wind() }),
    FIRE("Fogata", "🔥", 1.2f, { Fire() }),
    CRICKETS("Noche de grillos", "🦗", 0.5f, { Crickets() }),

    // Ciudad y casa
    TRAIN("Tren nocturno", "🚆", 1.25f, { Train() }),
    HIGHWAY("Autopista", "🛣️", 2.8f, { Highway() }),
    MARKET("Mercado", "🧺", 2.2f, { Market() }),
    CAFE("Cafetería", "☕", 2.25f, { Cafe() }),
    PURR("Gato ronroneando", "🐈", 2.9f, { Purr() }),
    FAN("Ventilador", "🌀", 0.95f, { Fan() }),
    HEARTBEAT("Latido", "❤️", 0.5f, { Heartbeat() }),

    // Ruidos de color
    WHITE("Ruido blanco", "⚪", 0.25f, { WhiteNoise() }),
    PINK("Ruido rosa", "🌸", 0.8f, { PinkNoise() }),
    BROWN("Ruido marrón", "🟤", 0.75f, { BrownNoise() }),
}
