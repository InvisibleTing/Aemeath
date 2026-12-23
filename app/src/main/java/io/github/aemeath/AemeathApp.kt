package io.github.aemeath

import android.app.Application
import io.github.aemeath.data.AppSettings
import io.github.aemeath.data.SleepDiary
import io.github.aemeath.playback.PlayerWidget
import io.github.aemeath.playback.SoundController

class AemeathApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        SleepDiary.init(this)
        SoundController.init(this)
        // Al arrancar nada suena: deja el widget al día por si se quedó en "Sonando"
        PlayerWidget.updateAll(this)
    }
}
