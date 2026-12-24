package io.github.aemeath

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import io.github.aemeath.glass.backdrop.BackdropErrors
import io.github.aemeath.data.AppSettings
import io.github.aemeath.data.SleepDiary
import io.github.aemeath.playback.PlayerWidget
import io.github.aemeath.playback.SoundController

class AemeathApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        // Si el cristal líquido falla al dibujarse, se apaga con un aviso en vez de cerrar la app
        BackdropErrors.handler = { _ ->
            Handler(Looper.getMainLooper()).post {
                if (AppSettings.glass.value) {
                    AppSettings.disableGlassAfterError()
                    Toast.makeText(this, "El cristal líquido falló en este teléfono y se apagó", Toast.LENGTH_LONG).show()
                }
            }
        }
        if (AppSettings.glassAutoOff) {
            Toast.makeText(this, "La app se cerró con el cristal líquido puesto, así que se apagó", Toast.LENGTH_LONG).show()
        }
        SleepDiary.init(this)
        SoundController.init(this)
        // Al arrancar nada suena: deja el widget al día por si se quedó en "Sonando"
        PlayerWidget.updateAll(this)
    }
}
