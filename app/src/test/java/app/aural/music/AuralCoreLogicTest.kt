package app.aural.music

import app.aural.music.data.AuralRepository
import app.aural.music.data.backup.AuralBackupPayload
import app.aural.music.data.backup.BackupPlaylist
import app.aural.music.data.backup.M3uCodec
import app.aural.music.duplicates.DuplicateDetector
import app.aural.music.model.Song
import app.aural.music.model.SortDirection
import app.aural.music.model.SortOption
import app.aural.music.util.Formatters
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuralCoreLogicTest {

    private fun fakeSong(
        id: Long,
        title: String,
        artist: String = "Artist",
        album: String = "Album",
        durationMs: Long = 180_000L,
        playCount: Int = 0,
        path: String = "/storage/emulated/0/Music/$id.flac"
    ) = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = id,
        genre = "Electronic",
        year = 2026,
        durationMs = durationMs,
        trackNumber = id.toInt(),
        sizeBytes = 25_000_000L,
        bitrateKbps = 960,
        sampleRateHz = 44100,
        mimeType = "audio/flac",
        format = "FLAC",
        contentUri = "content://media/external/audio/media/$id",
        filePath = path,
        folderPath = "/storage/emulated/0/Music",
        folderName = "Music",
        dateAddedSec = id * 100L,
        dateModifiedSec = id * 100L,
        artworkUri = null,
        playCount = playCount
    )

    @Test
    fun detectsNormalizedMetadataDuplicates() {
        val s1 = fakeSong(1, "Midnight Drive (Remastered)", "Synthwave", durationMs = 200_000L)
        val s2 = fakeSong(2, "Midnight Drive", "Synthwave", durationMs = 201_200L)
        val s3 = fakeSong(3, "Midnight Drive", "Synthwave", durationMs = 260_000L) // Different edit
        val groups = DuplicateDetector.detect(listOf(s1, s2, s3), computeHashes = false)
        assertEquals(1, groups.size)
        assertEquals(setOf(1L, 2L), groups.first().songs.map { it.id }.toSet())
    }

    @Test
    fun m3uExportAndImportRoundTrip() {
        val songs = listOf(
            fakeSong(1, "Alpha", path = "/music/alpha.mp3"),
            fakeSong(2, "Beta", path = "/music/beta.flac")
        )
        val m3u = M3uCodec.exportM3u(songs)
        assertTrue(m3u.startsWith("#EXTM3U"))
        val matched = M3uCodec.matchSongsFromM3u(m3u, songs)
        assertEquals(listOf(1L, 2L), matched.map { it.id })
    }

    @Test
    fun backupJsonRoundTripPreservesPlaylistsAndVersion() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val payload = AuralBackupPayload(
            appVersion = "1.0.0",
            playlists = listOf(BackupPlaylist(name = "Night Drive", songPaths = listOf("/music/1.flac")))
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<AuralBackupPayload>(encoded)
        assertEquals("1.0.0", decoded.appVersion)
        assertEquals(1, decoded.playlists.size)
        assertEquals("Night Drive", decoded.playlists.first().name)
    }

    @Test
    fun sortingAndFormattersWorkCorrectly() {
        val songs = listOf(
            fakeSong(1, "Zulu", playCount = 3, durationMs = 95_000L),
            fakeSong(2, "Alpha", playCount = 12, durationMs = 210_000L),
            fakeSong(3, "Echo", playCount = 7, durationMs = 150_000L)
        )
        assertEquals(listOf("Alpha", "Echo", "Zulu"), AuralRepository.sortSongs(songs, SortOption.TITLE, SortDirection.ASC).map { it.title })
        assertEquals(listOf(12, 7, 3), AuralRepository.sortSongs(songs, SortOption.PLAY_COUNT, SortDirection.DESC).map { it.playCount })
        assertEquals("3:30", Formatters.formatDuration(210_000L))
        assertEquals("-1:30", Formatters.formatRemaining(120_000L, 210_000L))
        assertEquals("1.0 MB", Formatters.formatFileSize(1_048_576L))
    }
}
