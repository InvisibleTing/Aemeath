package io.github.aemeath.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.aemeath.MainActivity
import io.github.aemeath.R

/**
 * Widget de la pantalla de inicio: muestra lo que suena y un botón para reproducir o pausar.
 * Reproducir abre la app (Android no deja iniciar el sonido en segundo plano desde un widget);
 * pausar funciona sin abrirla.
 */
class PlayerWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_PAUSE) {
            SoundController.pause()
            updateAll(context)
        }
    }

    companion object {
        private const val ACTION_PAUSE = "io.github.aemeath.WIDGET_PAUSE"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        fun updateAll(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, PlayerWidget::class.java))
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context))
            } catch (_: Exception) {
                // Sin widgets o el sistema no responde: no es importante
            }
        }

        private fun views(context: Context): RemoteViews {
            val playing = SoundController.isPlaying.value
            val sounds = SoundController.sounds.value
            val names = sounds.keys.joinToString(", ") { it.label }
            val v = RemoteViews(context.packageName, R.layout.widget_player)
            v.setTextViewText(
                R.id.widget_status,
                when {
                    sounds.isEmpty() -> "Toca para elegir sonidos"
                    playing -> "Sonando · $names"
                    else -> "En pausa · $names"
                },
            )
            v.setImageViewResource(R.id.widget_button, if (playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
            v.setContentDescription(R.id.widget_button, if (playing) "Pausar" else "Reproducir")

            val openApp = PendingIntent.getActivity(context, 10, Intent(context, MainActivity::class.java), FLAGS)
            v.setOnClickPendingIntent(R.id.widget_root, openApp)

            val button = if (playing) {
                PendingIntent.getBroadcast(context, 11, Intent(context, PlayerWidget::class.java).setAction(ACTION_PAUSE), FLAGS)
            } else {
                PendingIntent.getActivity(
                    context, 12,
                    Intent(context, MainActivity::class.java)
                        .setAction(MainActivity.ACTION_PLAY)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    FLAGS,
                )
            }
            v.setOnClickPendingIntent(R.id.widget_button, button)
            return v
        }
    }
}
