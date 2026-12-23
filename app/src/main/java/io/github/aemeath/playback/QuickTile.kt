package io.github.aemeath.playback

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.aemeath.MainActivity

/**
 * Botón en los Ajustes rápidos (el panel que bajas desde arriba).
 * Si suena, lo pausa. Si no, abre la app y empieza tu última mezcla.
 */
class QuickTile : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        if (SoundController.isPlaying.value) {
            SoundController.pause()
            render()
            return
        }
        val intent = Intent(this, MainActivity::class.java)
            .setAction(MainActivity.ACTION_PLAY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 20, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        } else {
            startActivityAndCollapseLegacy(intent)
        }
    }

    @Suppress("DEPRECATION")
    private fun startActivityAndCollapseLegacy(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    private fun render() {
        val tile = qsTile ?: return
        val playing = SoundController.isPlaying.value
        tile.state = if (playing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Aemeath"
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = if (playing) "Sonando" else "En pausa"
        tile.updateTile()
    }

    companion object {
        fun refresh(context: Context) {
            try {
                requestListeningState(context, ComponentName(context, QuickTile::class.java))
            } catch (_: Exception) {
                // El botón no está agregado al panel
            }
        }
    }
}
