package io.github.aemeath

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.aemeath.playback.SoundController
import io.github.aemeath.ui.IntroScreen
import io.github.aemeath.ui.UpdateHost
import io.github.aemeath.ui.AemeathRoot
import io.github.aemeath.ui.AemeathTheme
import io.github.aemeath.ui.rememberIsDay

class MainActivity : ComponentActivity() {
    companion object {
        /** Lo envían el widget y el botón de Ajustes rápidos: abrir y empezar la última mezcla. */
        const val ACTION_PLAY = "io.github.aemeath.PLAY"
    }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val fromShortcut = intent?.action == ACTION_PLAY
        if (fromShortcut && savedInstanceState == null) SoundController.play()
        setContent {
            val day = rememberIsDay()
            // Desde el widget o los Ajustes rápidos no se muestra la animación de entrada
            var showIntro by rememberSaveable { mutableStateOf(!fromShortcut) }
            // Iconos de la barra de estado oscuros de día y claros de noche
            val lightBars = day && !showIntro
            LaunchedEffect(lightBars) {
                val style = if (lightBars) {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            AemeathTheme(day = day) {
                // La app se dibuja debajo; la intro se recoge encima y la revela
                Box(Modifier.fillMaxSize()) {
                    AemeathRoot()
                    if (showIntro) {
                        AemeathTheme(day = false) { IntroScreen(onFinished = { showIntro = false }) }
                    } else {
                        UpdateHost()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_PLAY) SoundController.play()
    }
}
