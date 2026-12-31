package app.aural.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import app.aural.music.MainActivity
import app.aural.music.R
import app.aural.music.data.db.AuralDatabase
import app.aural.music.playback.AuralMediaService
import app.aural.music.util.ArtworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class WidgetTrackRow(val id: Long, val title: String, val artist: String)

object AuralWidgetActions {
    const val ACTION_WIDGET_CMD = "app.aural.music.WIDGET_ACTION"
    const val EXTRA_CMD = "cmd"
    const val EXTRA_SONG_ID = "song_id"
    const val CMD_PLAY_PAUSE = "play_pause"
    const val CMD_PREV = "prev"
    const val CMD_NEXT = "next"
    const val CMD_TOGGLE_FAV = "toggle_fav"
    const val CMD_PLAY_SONG = "play_song"

    private const val PREFS_NAME = "aural_widget_state"
    private const val KEY_SONG_ID = "song_id"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "is_playing"
    private const val KEY_FAV = "is_fav"
    private const val KEY_ART_URI = "art_uri"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun saveAndPushState(
        context: Context,
        songId: Long,
        title: String,
        artist: String,
        artworkUri: String?,
        isPlaying: Boolean,
        isFavorite: Boolean
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_SONG_ID, songId)
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putString(KEY_ART_URI, artworkUri ?: "")
            .putBoolean(KEY_PLAYING, isPlaying)
            .putBoolean(KEY_FAV, isFavorite)
            .apply()

        scope.launch {
            val bitmap = ArtworkUtils.loadRoundedBitmapForWidget(context, artworkUri, sizePx = 384, cornerRadiusPx = 56f)
            val (recents, favs) = loadQuickLists(context)
            updateAllWidgets(context, title, artist, isPlaying, isFavorite, bitmap, recents, favs)
        }
    }

    fun refreshFromCache(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, null).orEmpty()
        val artist = prefs.getString(KEY_ARTIST, null).orEmpty()
        val isPlaying = prefs.getBoolean(KEY_PLAYING, false)
        val isFav = prefs.getBoolean(KEY_FAV, false)
        val artUri = prefs.getString(KEY_ART_URI, null)?.takeIf { it.isNotBlank() }
        scope.launch {
            val bitmap = ArtworkUtils.loadRoundedBitmapForWidget(context, artUri, sizePx = 384, cornerRadiusPx = 56f)
            val (recents, favs) = loadQuickLists(context)
            updateAllWidgets(context, title, artist, isPlaying, isFav, bitmap, recents, favs)
        }
    }

    private suspend fun loadQuickLists(context: Context): Pair<List<WidgetTrackRow>, List<WidgetTrackRow>> {
        return runCatching {
            val dao = AuralDatabase.getInstance(context).dao()
            val songs = dao.getAllSongsOnce().associateBy { it.id }
            val stats = dao.getStatsOnce()
            val recents = stats.filter { it.lastPlayedMs > 0L }
                .sortedByDescending { it.lastPlayedMs }
                .mapNotNull { st -> songs[st.songId]?.let { WidgetTrackRow(it.id, it.title, it.artist) } }
                .take(3)
            val favs = stats.filter { it.isFavorite }
                .sortedByDescending { it.playCount }
                .mapNotNull { st -> songs[st.songId]?.let { WidgetTrackRow(it.id, it.title, it.artist) } }
                .take(3)
            recents to favs
        }.getOrDefault(emptyList<WidgetTrackRow>() to emptyList())
    }

    private fun updateAllWidgets(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        isFavorite: Boolean,
        artwork: Bitmap?,
        recents: List<WidgetTrackRow>,
        favs: List<WidgetTrackRow>
    ) {
        val manager = AppWidgetManager.getInstance(context)

        manager.getAppWidgetIds(ComponentName(context, AuralWidgetCompactProvider::class.java)).forEach { id ->
            manager.updateAppWidget(id, buildPlayerViews(context, R.layout.widget_aural_compact, title, artist, isPlaying, isFavorite, artwork, null))
        }
        manager.getAppWidgetIds(ComponentName(context, AuralWidgetFullProvider::class.java)).forEach { id ->
            manager.updateAppWidget(id, buildPlayerViews(context, R.layout.widget_aural_full, title, artist, isPlaying, isFavorite, artwork, null))
        }
        manager.getAppWidgetIds(ComponentName(context, AuralWidgetLargeProvider::class.java)).forEach { id ->
            manager.updateAppWidget(id, buildPlayerViews(context, R.layout.widget_aural_large, title, artist, isPlaying, isFavorite, artwork, recents))
        }
        manager.getAppWidgetIds(ComponentName(context, AuralWidgetRecentProvider::class.java)).forEach { id ->
            manager.updateAppWidget(id, buildListViews(context, context.getString(R.string.widget_recent_header), recents, 400))
        }
        manager.getAppWidgetIds(ComponentName(context, AuralWidgetFavoritesProvider::class.java)).forEach { id ->
            manager.updateAppWidget(id, buildListViews(context, context.getString(R.string.widget_favorites_header), favs, 500))
        }
    }

    private fun buildPlayerViews(
        context: Context,
        layoutRes: Int,
        title: String,
        artist: String,
        isPlaying: Boolean,
        isFavorite: Boolean,
        artwork: Bitmap?,
        extraTracks: List<WidgetTrackRow>?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutRes)
        views.setTextViewText(R.id.widget_title, title.ifBlank { context.getString(R.string.widget_no_track) })
        views.setTextViewText(R.id.widget_artist, artist.ifBlank { context.getString(R.string.widget_tap_open) })
        views.setImageViewResource(
            R.id.widget_play_pause,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )
        if (artwork != null) views.setImageViewBitmap(R.id.widget_art, artwork)
        else views.setImageViewResource(R.id.widget_art, R.drawable.ic_music_note_art)

        if (layoutRes == R.layout.widget_aural_full || layoutRes == R.layout.widget_aural_large) {
            views.setImageViewResource(
                R.id.widget_fav,
                if (isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline
            )
            views.setOnClickPendingIntent(R.id.widget_fav, controlPendingIntent(context, CMD_TOGGLE_FAV, 14))
        }

        val openPending = openAppPendingIntent(context, 10)
        views.setOnClickPendingIntent(R.id.widget_root, openPending)
        views.setOnClickPendingIntent(R.id.widget_prev, controlPendingIntent(context, CMD_PREV, 11))
        views.setOnClickPendingIntent(R.id.widget_play_pause, controlPendingIntent(context, CMD_PLAY_PAUSE, 12))
        views.setOnClickPendingIntent(R.id.widget_next, controlPendingIntent(context, CMD_NEXT, 13))

        if (extraTracks != null) {
            bindTrackRows(context, views, extraTracks, 300)
        }
        return views
    }

    private fun buildListViews(
        context: Context,
        headerText: String,
        tracks: List<WidgetTrackRow>,
        reqBase: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aural_list)
        views.setTextViewText(R.id.widget_header, headerText)
        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, reqBase))
        bindTrackRows(context, views, tracks, reqBase + 10)
        return views
    }

    private fun bindTrackRows(
        context: Context,
        views: RemoteViews,
        tracks: List<WidgetTrackRow>,
        reqBase: Int
    ) {
        val rowIds = listOf(R.id.widget_item_1, R.id.widget_item_2, R.id.widget_item_3)
        val titleIds = listOf(R.id.widget_item_1_title, R.id.widget_item_2_title, R.id.widget_item_3_title)
        val artistIds = listOf(R.id.widget_item_1_artist, R.id.widget_item_2_artist, R.id.widget_item_3_artist)

        if (tracks.isEmpty()) {
            views.setViewVisibility(rowIds[0], View.VISIBLE)
            views.setTextViewText(titleIds[0], context.getString(R.string.widget_empty_list))
            views.setTextViewText(artistIds[0], "")
            views.setOnClickPendingIntent(rowIds[0], openAppPendingIntent(context, reqBase))
            views.setViewVisibility(rowIds[1], View.INVISIBLE)
            views.setViewVisibility(rowIds[2], View.INVISIBLE)
            return
        }

        for (i in 0 until 3) {
            val track = tracks.getOrNull(i)
            if (track != null) {
                views.setViewVisibility(rowIds[i], View.VISIBLE)
                views.setTextViewText(titleIds[i], track.title)
                views.setTextViewText(artistIds[i], track.artist)
                val playIntent = Intent(context, AuralWidgetCompactProvider::class.java).apply {
                    action = ACTION_WIDGET_CMD
                    putExtra(EXTRA_CMD, CMD_PLAY_SONG)
                    putExtra(EXTRA_SONG_ID, track.id)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    reqBase + i,
                    playIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(rowIds[i], pi)
            } else {
                views.setViewVisibility(rowIds[i], View.INVISIBLE)
            }
        }
    }

    private fun openAppPendingIntent(context: Context, reqCode: Int): PendingIntent {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_now_playing", true)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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

    fun dispatchCommand(context: Context, cmd: String, songId: Long = -1L) {
        val serviceIntent = Intent(context, AuralMediaService::class.java).apply {
            action = ACTION_WIDGET_CMD
            putExtra(EXTRA_CMD, cmd)
            if (songId > 0L) putExtra(EXTRA_SONG_ID, songId)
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
            val songId = intent.getLongExtra(AuralWidgetActions.EXTRA_SONG_ID, -1L)
            AuralWidgetActions.dispatchCommand(context, cmd, songId)
        }
    }
}

class AuralWidgetCompactProvider : BaseAuralWidgetProvider()
class AuralWidgetFullProvider : BaseAuralWidgetProvider()
class AuralWidgetLargeProvider : BaseAuralWidgetProvider()
class AuralWidgetRecentProvider : BaseAuralWidgetProvider()
class AuralWidgetFavoritesProvider : BaseAuralWidgetProvider()
