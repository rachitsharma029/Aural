package app.aural.music.data.backup

import android.content.Context
import android.net.Uri
import app.aural.music.data.db.AuralDao
import app.aural.music.data.db.CustomEqPresetEntity
import app.aural.music.data.db.ExcludedFolderEntity
import app.aural.music.data.db.LyricsOverrideEntity
import app.aural.music.data.db.PlayHistoryEntity
import app.aural.music.data.db.PlaylistEntity
import app.aural.music.data.db.SongOverrideEntity
import app.aural.music.data.db.SongStatEntity
import app.aural.music.data.prefs.AuralPreferences
import app.aural.music.model.Playlist
import app.aural.music.model.Song
import app.aural.music.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class BackupPlaylist(
    val name: String,
    val description: String = "",
    val songPaths: List<String> = emptyList(),
    val songIds: List<Long> = emptyList()
)

@Serializable
data class BackupStat(
    val filePath: String,
    val songId: Long,
    val isFavorite: Boolean,
    val playCount: Int,
    val lastPlayedMs: Long
)

@Serializable
data class BackupOverride(
    val filePath: String,
    val songId: Long,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val year: Int? = null
)

@Serializable
data class BackupLyrics(
    val filePath: String,
    val songId: Long,
    val rawText: String
)

@Serializable
data class BackupExcludedFolder(
    val folderPath: String,
    val folderName: String
)

@Serializable
data class BackupCustomEqPreset(
    val id: String,
    val name: String,
    val bandsCsv: String
)

@Serializable
data class AuralBackupPayload(
    val schemaVersion: Int = 1,
    val appVersion: String = "2.2.0",
    val exportedAtMs: Long = System.currentTimeMillis(),
    val settings: UserSettings = UserSettings(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val stats: List<BackupStat> = emptyList(),
    val overrides: List<BackupOverride> = emptyList(),
    val lyrics: List<BackupLyrics> = emptyList(),
    val excludedFolders: List<BackupExcludedFolder> = emptyList(),
    val customEqPresets: List<BackupCustomEqPreset> = emptyList()
)

object M3uCodec {

    fun exportM3u(songs: List<Song>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        for (song in songs) {
            val sec = (song.durationMs / 1000L).coerceAtLeast(-1L)
            sb.appendLine("#EXTINF:$sec,${song.artist} - ${song.title}")
            sb.appendLine(song.filePath)
        }
        return sb.toString()
    }

    fun parseM3uPaths(content: String): List<String> {
        return content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()
    }

    fun matchSongsFromM3u(m3uContent: String, library: List<Song>): List<Song> {
        val paths = parseM3uPaths(m3uContent)
        if (paths.isEmpty() || library.isEmpty()) return emptyList()
        val byExactPath = library.associateBy { it.filePath.lowercase() }
        val byFileName = library.groupBy { File(it.filePath).name.lowercase() }
        val matched = mutableListOf<Song>()
        val seenIds = mutableSetOf<Long>()

        for (raw in paths) {
            val normalized = raw.replace('\\', '/').lowercase()
            val fileName = normalized.substringAfterLast('/')
            val song = byExactPath[normalized]
                ?: byFileName[fileName]?.firstOrNull()
                ?: continue
            if (seenIds.add(song.id)) {
                matched.add(song)
            }
        }
        return matched
    }
}

class BackupManager(
    private val context: Context,
    private val dao: AuralDao,
    private val preferences: AuralPreferences
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportBackupToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val songsById = dao.getAllSongsOnce().associateBy { it.id }
            val playlists = dao.getPlaylistsOnce().map { pl ->
                val items = dao.getPlaylistSongs(pl.id)
                BackupPlaylist(
                    name = pl.name,
                    description = pl.description,
                    songIds = items.map { it.songId },
                    songPaths = items.mapNotNull { songsById[it.songId]?.filePath }
                )
            }
            val payload = AuralBackupPayload(
                settings = preferences.getSettingsOnce(),
                playlists = playlists,
                stats = dao.getStatsOnce().map {
                    BackupStat(
                        filePath = songsById[it.songId]?.filePath.orEmpty(),
                        songId = it.songId,
                        isFavorite = it.isFavorite,
                        playCount = it.playCount,
                        lastPlayedMs = it.lastPlayedMs
                    )
                },
                overrides = dao.getOverridesOnce().map {
                    BackupOverride(
                        filePath = songsById[it.songId]?.filePath.orEmpty(),
                        songId = it.songId,
                        title = it.title,
                        artist = it.artist,
                        album = it.album,
                        genre = it.genre,
                        year = it.year
                    )
                },
                lyrics = dao.getAllLyricsOverridesOnce().map {
                    BackupLyrics(
                        filePath = songsById[it.songId]?.filePath.orEmpty(),
                        songId = it.songId,
                        rawText = it.rawText
                    )
                },
                excludedFolders = dao.getExcludedFoldersOnce().map {
                    BackupExcludedFolder(it.folderPath, it.folderName)
                },
                customEqPresets = dao.getCustomEqPresetsOnce().map {
                    BackupCustomEqPreset(it.id, it.name, it.bandsCsv)
                }
            )
            val text = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file.")
            "Exported ${playlists.size} playlists, ${payload.stats.size} track stats & settings."
        }
    }

    suspend fun importBackupFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: error("Unable to read backup file.")
            val payload = json.decodeFromString<AuralBackupPayload>(raw)
            val library = dao.getAllSongsOnce()
            val byPath = library.associateBy { it.filePath }
            val byId = library.associateBy { it.id }

            fun resolveId(filePath: String, fallbackId: Long): Long? {
                return byPath[filePath]?.id ?: byId[fallbackId]?.id
            }

            preferences.writeSettings(payload.settings)

            val stats = payload.stats.mapNotNull { st ->
                val resolved = resolveId(st.filePath, st.songId) ?: return@mapNotNull null
                SongStatEntity(resolved, st.isFavorite, st.playCount, st.lastPlayedMs)
            }
            if (stats.isNotEmpty()) dao.upsertStats(stats)

            val overrides = payload.overrides.mapNotNull { ov ->
                val resolved = resolveId(ov.filePath, ov.songId) ?: return@mapNotNull null
                SongOverrideEntity(resolved, ov.title, ov.artist, ov.album, ov.genre, ov.year)
            }
            if (overrides.isNotEmpty()) dao.upsertOverrides(overrides)

            val lyrics = payload.lyrics.mapNotNull { ly ->
                val resolved = resolveId(ly.filePath, ly.songId) ?: return@mapNotNull null
                LyricsOverrideEntity(resolved, ly.rawText)
            }
            if (lyrics.isNotEmpty()) dao.upsertLyricsOverrides(lyrics)

            if (payload.excludedFolders.isNotEmpty()) {
                dao.excludeFolders(payload.excludedFolders.map { ExcludedFolderEntity(it.folderPath, it.folderName) })
            }
            if (payload.customEqPresets.isNotEmpty()) {
                dao.upsertCustomEqPresets(payload.customEqPresets.map { CustomEqPresetEntity(it.id, it.name, it.bandsCsv) })
            }

            var restoredPlaylists = 0
            for (bp in payload.playlists) {
                val ids = buildList {
                    bp.songPaths.forEach { p -> byPath[p]?.id?.let(this::add) }
                    if (isEmpty()) bp.songIds.forEach { id -> byId[id]?.id?.let(this::add) }
                }.distinct()
                val plId = dao.insertPlaylist(PlaylistEntity(name = bp.name, description = bp.description))
                dao.replacePlaylistSongs(plId, ids)
                restoredPlaylists++
            }
            "Restored settings, $restoredPlaylists playlists & ${stats.size} song records."
        }
    }

    suspend fun exportPlaylistM3u(playlist: Playlist, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val m3u = M3uCodec.exportM3u(playlist.songs)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(m3u.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file.")
            "Exported \"${playlist.name}\" (${playlist.songs.size} tracks)."
        }
    }

    suspend fun importPlaylistM3u(uri: Uri, defaultName: String, library: List<Song>): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: error("Unable to read M3U file.")
            val matched = M3uCodec.matchSongsFromM3u(content, library)
            val plId = dao.insertPlaylist(
                PlaylistEntity(name = defaultName.ifBlank { "Imported Playlist" })
            )
            dao.replacePlaylistSongs(plId, matched.map { it.id })
            "Imported \"${defaultName.ifBlank { "Imported Playlist" }}\" (${matched.size} matched tracks)."
        }
    }

    fun serializeBackup(payload: AuralBackupPayload): String = json.encodeToString(payload)
    fun deserializeBackup(raw: String): AuralBackupPayload = json.decodeFromString(raw)
}
