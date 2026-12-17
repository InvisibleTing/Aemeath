package io.github.aemeath

import android.app.Application
import io.github.aemeath.data.SleepDiary
import io.github.aemeath.playback.SoundController

class AemeathApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SleepDiary.init(this)
        SoundController.init(this)
    }
}
