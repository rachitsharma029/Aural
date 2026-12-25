package app.aural.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.RemoteViews
import app.aural.music.MainActivity
import app.aural.music.R
import app.aural.music.playback.AuralMediaService
import app.aural.music.util.ArtworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object AuralWidgetActions {
    const val ACTION_WIDGET_CMD = "app.aural.music.WIDGET_ACTION"
    const val EXTRA_CMD = "cmd"
    const val CMD_PLAY_PAUSE = "play_pause"
    const val CMD_PREV = "prev"
    const val CMD_NEXT = "next"

    private const val PREFS_NAME = "aural_widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "is_playing"
    private const val KEY_ART_URI = "art_uri"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun saveAndPushState(
        context: Context,
        title: String,
        artist: String,
        artworkUri: String?,
        isPlaying: Boolean
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putString(KEY_ART_URI, artworkUri ?: "")
            .putBoolean(KEY_PLAYING, isPlaying)
            .apply()

        scope.launch {
            val bitmap = ArtworkUtils.loadRoundedBitmapForWidget(context, artworkUri, sizePx = 192, cornerRadiusPx = 30f)
            updateAllWidgets(context, title, artist, isPlaying, bitmap)
        }
    }

    fun refreshFromCache(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, null).orEmpty()
        val artist = prefs.getString(KEY_ARTIST, null).orEmpty()
        val isPlaying = prefs.getBoolean(KEY_PLAYING, false)
        val artUri = prefs.getString(KEY_ART_URI, null)?.takeIf { it.isNotBlank() }
        scope.launch {
            val bitmap = ArtworkUtils.loadRoundedBitmapForWidget(context, artUri, sizePx = 192, cornerRadiusPx = 30f)
            updateAllWidgets(context, title, artist, isPlaying, bitmap)
        }
    }

    private fun updateAllWidgets(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        artwork: Bitmap?
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val compactIds = manager.getAppWidgetIds(ComponentName(context, AuralWidgetCompactProvider::class.java))
        val fullIds = manager.getAppWidgetIds(ComponentName(context, AuralWidgetFullProvider::class.java))

        compactIds.forEach { id ->
            manager.updateAppWidget(id, buildViews(context, R.layout.widget_aural_compact, title, artist, isPlaying, artwork))
        }
        fullIds.forEach { id ->
            manager.updateAppWidget(id, buildViews(context, R.layout.widget_aural_full, title, artist, isPlaying, artwork))
        }
    }

    private fun buildViews(
        context: Context,
        layoutRes: Int,
        title: String,
        artist: String,
        isPlaying: Boolean,
        artwork: Bitmap?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutRes)
        views.setTextViewText(R.id.widget_title, title.ifBlank { context.getString(R.string.widget_no_track) })
        views.setTextViewText(R.id.widget_artist, artist.ifBlank { context.getString(R.string.widget_tap_open) })
        views.setImageViewResource(
            R.id.widget_play_pause,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )
        if (artwork != null) {
            views.setImageViewBitmap(R.id.widget_art, artwork)
        } else {
            views.setImageViewResource(R.id.widget_art, R.drawable.ic_music_note_art)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_now_playing", true)
        }
        val openPending = PendingIntent.getActivity(
            context,
            10,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)
        views.setOnClickPendingIntent(R.id.widget_prev, controlPendingIntent(context, CMD_PREV, 11))
        views.setOnClickPendingIntent(R.id.widget_play_pause, controlPendingIntent(context, CMD_PLAY_PAUSE, 12))
        views.setOnClickPendingIntent(R.id.widget_next, controlPendingIntent(context, CMD_NEXT, 13))
        return views
    }

    private fun controlPendingIntent(context: Context, cmd: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, AuralWidgetCompactProvider::class.java).apply {
            action = ACTION_WIDGET_CMD
            putExtra(EXTRA_CMD, cmd)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun dispatchCommand(context: Context, cmd: String) {
        val serviceIntent = Intent(context, AuralMediaService::class.java).apply {
            action = ACTION_WIDGET_CMD
            putExtra(EXTRA_CMD, cmd)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (_: Exception) {
            runCatching { context.startService(serviceIntent) }
        }
    }
}

open class BaseAuralWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        AuralWidgetActions.refreshFromCache(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AuralWidgetActions.ACTION_WIDGET_CMD) {
            val cmd = intent.getStringExtra(AuralWidgetActions.EXTRA_CMD) ?: return
            AuralWidgetActions.dispatchCommand(context, cmd)
        }
    }
}

class AuralWidgetCompactProvider : BaseAuralWidgetProvider()
class AuralWidgetFullProvider : BaseAuralWidgetProvider()
