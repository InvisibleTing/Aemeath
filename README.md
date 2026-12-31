# 🌙 Aemeath

App Android **gratuita y de código abierto** con sonidos relajantes para ayudarte a conciliar el sueño.
Sin anuncios, sin cuentas, sin internet y sin rastreo.

> Aemeath es una ayuda para relajarse. No sustituye la atención médica: si el insomnio es frecuente, consulta a un profesional de la salud.

## Funciones

- **22 sonidos** generados en tiempo real, en 5 categorías: lluvia y tormenta, naturaleza (con pájaros), calma (cuenco tibetano, campanas de viento, gato ronroneando, latido), ciudad y casa (tren, autopista, mercado, cafetería, reloj, ventilador) y ruidos de color.
- **Diario de sueño**: registra tus noches, las califica de 0 a 100 y muestra estadísticas por semana, mes y año. Todo se queda en tu teléfono.
- **Mezclador**: combina varios sonidos, cada uno con su propio volumen.
- **Temporizador** (15 min a 2 h) con **desvanecimiento suave** al final.
- **Mezclas guardadas** y 7 mezclas sugeridas.
- **Respiración guiada**: 4-7-8, caja y coherente, con animación.
- **Modo reposo**: pantalla negra con reloj tenue y brillo al mínimo.
- Sigue sonando con la **pantalla apagada** y se controla desde la notificación.
- **Botón en Ajustes rápidos y widget** para reproducir o pausar sin abrir la app.
- **Ajustes**: cristal líquido, decoración de temporada, guía de batería, respaldo del diario y mezclas, informe técnico y búsqueda de actualizaciones.
- **Modo día y noche** (automático según la hora) y **cristal líquido** en Android 13 o superior.
- Tema oscuro pensado para la noche.

### ¿Por qué los sonidos se generan por código?

No hay archivos de audio: cada sonido se sintetiza muestra por muestra (ruido filtrado, envolventes y eventos aleatorios). Así:

- el APK pesa muy poco;
- los sonidos **nunca se repiten** ni tienen el "salto" típico de los bucles;
- no hay problemas de licencias con grabaciones de terceros.

## Descargar

Ve a **Releases** (a la derecha en la página del repositorio) y descarga el `Aemeath-1.0.N.apk` más reciente.
Una vez instalada, la app se actualiza sola: al abrirla te avisa si hay una versión nueva,
te muestra lo que trae y se instala con un toque.

## Cómo se publican las versiones

Para publicar cambios basta con **subir el zip del proyecto** a la raíz del repositorio
(Add file → Upload files), escribiendo en el mensaje qué cambió. También funciona con `git push`.

Cada vez, GitHub Actions:

1. Compile el APK firmado con la clave del proyecto.
2. Publique la versión `v1.0.N` en Releases, con un informe de novedades.
3. Las apps instaladas detecten la nueva versión al abrirse.

El informe de novedades se arma con:

- lo que escribas en `NOVEDADES.md` (si lo cambiaste desde la versión anterior), y
- los mensajes de cada commit (`git commit -m "Añadí el sonido de tren"`).

### Configuración inicial (una sola vez)

Las actualizaciones necesitan que todas las versiones estén firmadas con la misma clave.
En Codespaces, antes del primer `git push`, ejecuta:

```bash
bash configurar_firma.sh
```

Crea la clave, la guarda como secreto del repositorio (`KEYSTORE_BASE64` y `KEYSTORE_PASSWORD`)
y deja una copia en `aemeath-firma.jks` y `aemeath-firma-clave.txt`, que no se suben a GitHub.
**Guárdalas en un lugar seguro.**

### Compilar en tu computadora

```bash
./gradlew assembleRelease
```

Sin la clave, el APK local se firma con la clave de depuración (sirve para probar, no para actualizar).

Requisitos: JDK 17 y Android SDK 35. Android 8.0 (API 26) o superior en el teléfono.

## Estructura

```
app/src/main/java/io/github/aemeath/
├── audio/
│   ├── Dsp.kt            Filtros biquad y modulación aleatoria suave
│   ├── Generators.kt     Síntesis de cada sonido
│   ├── SoundType.kt      Catálogo (nombre, emoji, ganancia)
│   └── MixerEngine.kt    Mezclador en tiempo real con AudioTrack
├── playback/
│   ├── SoundController.kt   Estado, temporizador y mezclas
│   └── SleepSoundService.kt Servicio en primer plano y notificación
├── data/
│   ├── Mixes.kt          Mezclas sugeridas y guardado local
│   └── Updater.kt        Actualizaciones desde GitHub Releases
└── ui/                   Pantallas en Jetpack Compose
```

## Añadir un sonido nuevo

1. Crea una clase en `Generators.kt` que herede de `SoundGenerator` e implemente `next()`.
2. Añádela al catálogo en `SoundType.kt` con su nombre, emoji y ganancia.

¡Listo! Aparece sola en la pantalla de sonidos.

## Ideas para próximas versiones

- Historias y meditaciones narradas en español
- Diario de sueño
- Alarma suave al despertar
- Mosaico de ajustes rápidos y widget
- Más idiomas

Las contribuciones son bienvenidas: abre un *issue* o un *pull request*.

## Licencia

[MIT](LICENSE)


## Créditos

- Cristal líquido: biblioteca [Backdrop](https://github.com/Kyant0/backdrop) de Kyant0 (Apache 2.0), incluida como código en `app/src/main/java/io/github/aemeath/glass`. Licencia en `third_party/`.
- Letras: Pinyon Script, EB Garamond y Montserrat (SIL Open Font License). Licencias en `third_party/`.
- Iconos: [Material Icons](https://github.com/google/material-design-icons) de Google, estilo redondeado (Apache 2.0).
