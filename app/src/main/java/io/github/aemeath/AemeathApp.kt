package io.github.aemeath

import android.app.Application
import io.github.aemeath.playback.SoundController

class AemeathApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SoundController.init(this)
    }
}
