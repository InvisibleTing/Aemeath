package io.github.aemeath.audio

/** Grupos en los que se muestran los sonidos en la pantalla de inicio. */
enum class SoundCategory(val label: String) {
    STORM("Lluvia y tormenta"),
    NATURE("Naturaleza"),
    CALM("Calma"),
    CITY("Ciudad y casa"),
    NOISE("Ruidos de color"),
}

/**
 * Catálogo de sonidos. [gain] iguala el volumen percibido entre sonidos
 * (calibrado para un RMS aproximado de 0.15 a volumen máximo).
 */
enum class SoundType(
    val label: String,
    val emoji: String,
    val category: SoundCategory,
    val gain: Float,
    val factory: () -> SoundGenerator,
) {
    RAIN("Lluvia", "🌧️", SoundCategory.STORM, 1.55f, { Rain() }),
    ROOF_RAIN("Lluvia en el techo", "🏠", SoundCategory.STORM, 1.35f, { RoofRain() }),
    THUNDER("Truenos lejanos", "⛈️", SoundCategory.STORM, 1.7f, { Thunder() }),

    OCEAN("Olas del mar", "🌊", SoundCategory.NATURE, 1.4f, { Ocean() }),
    STREAM("Arroyo", "💧", SoundCategory.NATURE, 2.2f, { Stream() }),
    WIND("Viento", "🍃", SoundCategory.NATURE, 3.0f, { Wind() }),
    FIRE("Fogata", "🔥", SoundCategory.NATURE, 1.2f, { Fire() }),
    CRICKETS("Noche de grillos", "🦗", SoundCategory.NATURE, 0.5f, { Crickets() }),
    BIRDS("Pájaros al amanecer", "🐦", SoundCategory.NATURE, 2.15f, { Birds() }),

    BOWL("Cuenco tibetano", "🔔", SoundCategory.CALM, 0.5f, { SingingBowl() }),
    CHIMES("Campanas de viento", "🎐", SoundCategory.CALM, 0.95f, { WindChimes() }),
    PURR("Gato ronroneando", "🐈", SoundCategory.CALM, 2.9f, { Purr() }),
    HEARTBEAT("Latido", "❤️", SoundCategory.CALM, 0.5f, { Heartbeat() }),

    TRAIN("Tren nocturno", "🚆", SoundCategory.CITY, 1.25f, { Train() }),
    HIGHWAY("Autopista", "🛣️", SoundCategory.CITY, 2.8f, { Highway() }),
    MARKET("Mercado", "🧺", SoundCategory.CITY, 2.2f, { Market() }),
    CAFE("Cafetería", "☕", SoundCategory.CITY, 2.25f, { Cafe() }),
    CLOCK("Reloj de pared", "🕰️", SoundCategory.CITY, 4.0f, { WallClock() }),
    FAN("Ventilador", "🌀", SoundCategory.CITY, 0.95f, { Fan() }),

    WHITE("Ruido blanco", "⚪", SoundCategory.NOISE, 0.25f, { WhiteNoise() }),
    PINK("Ruido rosa", "🌸", SoundCategory.NOISE, 0.8f, { PinkNoise() }),
    BROWN("Ruido marrón", "🟤", SoundCategory.NOISE, 0.75f, { BrownNoise() }),
}
