package app.aural.music.data.metadata

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import app.aural.music.data.db.AuralDao
import app.aural.music.data.db.LyricsOverrideEntity
import app.aural.music.data.db.SongOverrideEntity
import app.aural.music.lyrics.LrcParser
import app.aural.music.model.LyricsData
import app.aural.music.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.images.StandardArtwork
import java.io.File
import java.io.FileOutputStream

data class MetadataEditResult(
    val savedLocally: Boolean,
    val wroteToFile: Boolean,
    val message: String
)

class MetadataEngine(
    private val context: Context,
    private val dao: AuralDao
) {
    private val replayGainRegex = Regex("""([+-]?\d+(?:\.\d+)?)\s*dB""", RegexOption.IGNORE_CASE)

    /**
     * Reads lyrics priority:
     * 1) Manual / saved override in Room
     * 2) Sibling local `.lrc` file
     * 3) Embedded audio tag lyrics via JAudioTagger
     */
    suspend fun loadLyricsForSong(song: Song): LyricsData = withContext(Dispatchers.IO) {
        // 1) Manual override
        dao.getLyricsOverride(song.id)?.let { override ->
            val raw = override.rawText
            if (raw.isNotBlank()) {
                val synced = LrcParser.isSyncedLrc(raw)
                return@withContext LyricsData(
                    songId = song.id,
                    isSynced = synced,
                    lines = if (synced) LrcParser.parseSynced(raw) else LrcParser.parsePlain(raw),
                    rawText = raw,
                    source = "Manual"
                )
            }
        }

        // 2) Sibling .lrc file
        LrcParser.findSiblingLrcFile(song.filePath)?.let { lrcFile ->
            val raw = runCatching { lrcFile.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
            if (raw.isNotBlank()) {
                val synced = LrcParser.isSyncedLrc(raw)
                return@withContext LyricsData(
                    songId = song.id,
                    isSynced = synced,
                    lines = if (synced) LrcParser.parseSynced(raw) else LrcParser.parsePlain(raw),
                    rawText = raw,
                    source = "Local .lrc"
                )
            }
        }

        // 3) Embedded tag lyrics
        val embedded = readEmbeddedLyrics(song.filePath)
        if (!embedded.isNullOrBlank()) {
            val synced = LrcParser.isSyncedLrc(embedded)
            return@withContext LyricsData(
                songId = song.id,
                isSynced = synced,
                lines = if (synced) LrcParser.parseSynced(embedded) else LrcParser.parsePlain(embedded),
                rawText = embedded,
                source = "Embedded"
            )
        }

        LyricsData(
            songId = song.id,
            isSynced = false,
            lines = emptyList(),
            rawText = "",
            source = "None"
        )
    }

    suspend fun saveLyrics(song: Song, rawLyrics: String): MetadataEditResult = withContext(Dispatchers.IO) {
        val trimmed = rawLyrics.trim()
        if (trimmed.isEmpty()) {
            dao.deleteLyricsOverride(song.id)
            return@withContext MetadataEditResult(true, false, "Cleared saved lyrics.")
        }
        dao.upsertLyricsOverride(LyricsOverrideEntity(songId = song.id, rawText = trimmed))

        var wroteToFile = false
        try {
            val file = File(song.filePath)
            if (file.exists() && file.canWrite()) {
                val audioFile = AudioFileIO.read(file)
                val tag = audioFile.tagOrCreateAndSetDefault
                tag.setField(FieldKey.LYRICS, trimmed)
                audioFile.commit()
                wroteToFile = true
            }
        } catch (_: Exception) {
            wroteToFile = false
        }

        // Also offer writing sibling .lrc if file tag couldn't be written and text is synced
        if (!wroteToFile && LrcParser.isSyncedLrc(trimmed)) {
            runCatching {
                val audioFile = File(song.filePath)
                val sidecar = File(audioFile.parentFile, "${audioFile.nameWithoutExtension}.lrc")
                if (sidecar.parentFile?.canWrite() == true) {
                    sidecar.writeText(trimmed, Charsets.UTF_8)
                    wroteToFile = true
                }
            }
        }

        val msg = if (wroteToFile) "Lyrics saved to library and file." else "Lyrics saved locally in Aural."
        MetadataEditResult(true, wroteToFile, msg)
    }

    suspend fun saveMetadata(
        song: Song,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        newArtworkUri: Uri?
    ): MetadataEditResult = withContext(Dispatchers.IO) {
        var customArtPath: String? = song.customArtworkPath
        var artBytes: ByteArray? = null

        if (newArtworkUri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(newArtworkUri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    artBytes = bytes
                    val artDir = File(context.filesDir, "custom_artwork").apply { mkdirs() }
                    val target = File(artDir, "song_${song.id}_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(target).use { it.write(bytes) }
                    customArtPath = target.absolutePath
                }
            } catch (_: Exception) {
                // Keep prior artwork if copy fails
            }
        }

        // Always persist local override so Scoped Storage restrictions never break editing
        dao.upsertOverride(
            SongOverrideEntity(
                songId = song.id,
                title = title.trim().ifBlank { song.title },
                artist = artist.trim().ifBlank { song.artist },
                album = album.trim().ifBlank { song.album },
                genre = genre.trim().ifBlank { song.genre },
                year = year.coerceAtLeast(0),
                customArtworkPath = customArtPath
            )
        )

        // Attempt direct file tag write via JAudioTagger
        var wroteToFile = false
        try {
            val file = File(song.filePath)
            if (file.exists() && file.canWrite()) {
                val audioFile = AudioFileIO.read(file)
                val tag = audioFile.tagOrCreateAndSetDefault
                tag.setField(FieldKey.TITLE, title.trim())
                tag.setField(FieldKey.ARTIST, artist.trim())
                tag.setField(FieldKey.ALBUM, album.trim())
                tag.setField(FieldKey.GENRE, genre.trim())
                if (year > 0) tag.setField(FieldKey.YEAR, year.toString())
                if (artBytes != null) {
                    val artwork = StandardArtwork().apply {
                        binaryData = artBytes
                        mimeType = "image/jpeg"
                        pictureType = 3 // Front cover
                    }
                    tag.deleteArtworkField()
                    tag.setField(artwork)
                }
                audioFile.commit()
                MediaScannerConnection.scanFile(context, arrayOf(song.filePath), null, null)
                wroteToFile = true
            }
        } catch (_: Exception) {
            wroteToFile = false
        }

        val message = if (wroteToFile) {
            "Tags updated in audio file and library."
        } else {
            "Saved in Aural (file storage is read-only under Scoped Storage)."
        }
        MetadataEditResult(savedLocally = true, wroteToFile = wroteToFile, message = message)
    }

    suspend fun extractReplayGainIfNeeded(song: Song): Pair<Float?, Float?> = withContext(Dispatchers.IO) {
        if (song.replayGainTrackDb != null || song.replayGainAlbumDb != null) {
            return@withContext song.replayGainTrackDb to song.replayGainAlbumDb
        }
        try {
            val file = File(song.filePath)
            if (!file.exists() || !file.canRead()) return@withContext null to null
            val audioFile = AudioFileIO.read(file)
            val tag = audioFile.tag ?: return@withContext null to null
            val trackRaw = listOf("REPLAYGAIN_TRACK_GAIN", "replaygain_track_gain")
                .firstNotNullOfOrNull { runCatching { tag.getFirst(it) }.getOrNull()?.takeIf(String::isNotBlank) }
            val albumRaw = listOf("REPLAYGAIN_ALBUM_GAIN", "replaygain_album_gain")
                .firstNotNullOfOrNull { runCatching { tag.getFirst(it) }.getOrNull()?.takeIf(String::isNotBlank) }
            val trackDb = parseReplayGainDb(trackRaw)
            val albumDb = parseReplayGainDb(albumRaw)
            if (trackDb != null || albumDb != null) {
                dao.updateReplayGain(song.id, trackDb, albumDb)
            }
            trackDb to albumDb
        } catch (_: Exception) {
            null to null
        }
    }

    fun parseReplayGainDb(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        val match = replayGainRegex.find(raw)?.groupValues?.getOrNull(1)
            ?: raw.trim().split(" ").firstOrNull()
        return match?.toFloatOrNull()?.coerceIn(-24f, 18f)
    }

    private fun readEmbeddedLyrics(filePath: String): String? {
        return try {
            val file = File(filePath)
            if (!file.exists() || !file.canRead()) return null
            val audioFile = AudioFileIO.read(file)
            val tag = audioFile.tag ?: return null
            runCatching { tag.getFirst(FieldKey.LYRICS) }.getOrNull()?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
