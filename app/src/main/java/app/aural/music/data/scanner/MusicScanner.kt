package app.aural.music.data.scanner

import android.content.ContentUris
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import app.aural.music.data.db.AuralDao
import app.aural.music.data.db.SongEntity
import app.aural.music.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class ScanResult(
    val scannedCount: Int,
    val elapsedMs: Long,
    val errorMessage: String? = null
)

class MusicScanner(
    private val context: Context,
    private val dao: AuralDao
) {
    private val supportedExtensions = setOf(
        "mp3", "flac", "wav", "aac", "ogg", "opus", "m4a", "alac", "oga", "wma"
    )

    private val albumArtBaseUri: Uri = Uri.parse("content://media/external/audio/albumart")

    suspend fun scanDeviceMusic(minDurationSeconds: Int = 10): ScanResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        try {
            val minDurationMs = minDurationSeconds.coerceAtLeast(0) * 1000L
            val genreBySongId = loadGenreMapLegacyIfNeeded()

            val projection = buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
                add(MediaStore.Audio.Media.ALBUM_ID)
                add(MediaStore.Audio.Media.YEAR)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.TRACK)
                add(MediaStore.Audio.Media.SIZE)
                add(MediaStore.Audio.Media.MIME_TYPE)
                add(MediaStore.Audio.Media.DATA)
                add(MediaStore.Audio.Media.DATE_ADDED)
                add(MediaStore.Audio.Media.DATE_MODIFIED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.Audio.Media.GENRE)
                    add(MediaStore.Audio.Media.BITRATE)
                }
            }.toTypedArray()

            val selection = "${MediaStore.Audio.Media.DURATION} >= ? AND (${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%')"
            val excludedSystemFragments = listOf("/Ringtones/", "/Alarms/", "/Notifications/", "/WhatsApp Voice Notes/", "/Telegram Audio/")
            val selectionArgs = arrayOf(minDurationMs.toString())
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            // Preserve any previously extracted ReplayGain values
            val existingReplayGain = dao.getAllSongsOnce().associate {
                it.id to (it.replayGainTrackDb to it.replayGainAlbumDb)
            }

            val scanned = mutableListOf<SongEntity>()
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1

                while (cursor.moveToNext()) {
                    val filePath = cursor.getString(dataCol) ?: continue
                    if (excludedSystemFragments.any { filePath.contains(it, ignoreCase = true) }) continue
                    val ext = filePath.substringAfterLast('.', "").lowercase(Locale.US)
                    val mimeType = cursor.getString(mimeCol) ?: "audio/*"
                    if (ext !in supportedExtensions && !mimeType.startsWith("audio/")) continue

                    val sizeBytes = cursor.getLong(sizeCol)
                    if (sizeBytes <= 0L) continue

                    val id = cursor.getLong(idCol)
                    val durationMs = cursor.getLong(durationCol)
                    val albumId = cursor.getLong(albumIdCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: File(filePath).nameWithoutExtension
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Unknown Album" else rawAlbum

                    val rawGenre = if (genreCol >= 0) cursor.getString(genreCol) else null
                    val genre = rawGenre?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: genreBySongId[id]
                        ?: "Unknown Genre"

                    val rawBitrateBps = if (bitrateCol >= 0 && !cursor.isNull(bitrateCol)) cursor.getInt(bitrateCol) else 0
                    val estimatedBitrateKbps = when {
                        rawBitrateBps > 0 -> rawBitrateBps / 1000
                        durationMs > 0 -> ((sizeBytes * 8L) / durationMs).toInt()
                        else -> 0
                    }

                    val parentFile = File(filePath).parentFile
                    val folderPath = parentFile?.absolutePath ?: "/"
                    val folderName = parentFile?.name?.ifBlank { "Storage" } ?: "Storage"
                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                    } else null
                    val rg = existingReplayGain[id]

                    scanned.add(
                        SongEntity(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            genre = genre,
                            year = cursor.getInt(yearCol).coerceAtLeast(0),
                            durationMs = durationMs,
                            trackNumber = cursor.getInt(trackCol) % 1000,
                            sizeBytes = sizeBytes,
                            bitrateKbps = estimatedBitrateKbps,
                            sampleRateHz = 0,
                            mimeType = mimeType,
                            format = Formatters.formatExtensionLabel(filePath, mimeType),
                            contentUri = contentUri,
                            filePath = filePath,
                            folderPath = folderPath,
                            folderName = folderName,
                            dateAddedSec = cursor.getLong(addedCol),
                            dateModifiedSec = cursor.getLong(modCol),
                            artworkUri = artworkUri,
                            replayGainTrackDb = rg?.first,
                            replayGainAlbumDb = rg?.second
                        )
                    )
                }
            }

            dao.replaceScannedSongs(scanned)
            ScanResult(
                scannedCount = scanned.size,
                elapsedMs = System.currentTimeMillis() - started
            )
        } catch (e: SecurityException) {
            ScanResult(0, System.currentTimeMillis() - started, "Storage permission is required to scan music.")
        } catch (e: Exception) {
            ScanResult(0, System.currentTimeMillis() - started, e.message ?: "Scan failed.")
        }
    }

    fun triggerSystemMediaScan(paths: List<String>) {
        val valid = paths.filter { it.isNotBlank() }.toTypedArray()
        if (valid.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, valid, null, null)
        }
    }

    private fun loadGenreMapLegacyIfNeeded(): Map<Long, String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return emptyMap()
        val map = mutableMapOf<Long, String>()
        return try {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            context.contentResolver.query(
                genresUri,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                while (cursor.moveToNext()) {
                    val genreId = cursor.getLong(idCol)
                    val genreName = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    context.contentResolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null,
                        null,
                        null
                    )?.use { mc ->
                        val audioIdCol = mc.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        while (mc.moveToNext()) {
                            map.putIfAbsent(mc.getLong(audioIdCol), genreName)
                        }
                    }
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
