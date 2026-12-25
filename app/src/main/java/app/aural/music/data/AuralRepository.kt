package app.aural.music.data

import app.aural.music.data.db.AuralDao
import app.aural.music.data.db.CustomEqPresetEntity
import app.aural.music.data.db.ExcludedFolderEntity
import app.aural.music.data.db.PlaylistEntity
import app.aural.music.data.db.SongEntity
import app.aural.music.data.db.SongOverrideEntity
import app.aural.music.data.db.SongStatEntity
import app.aural.music.model.AlbumGroup
import app.aural.music.model.ArtistGroup
import app.aural.music.model.EqPreset
import app.aural.music.model.FolderGroup
import app.aural.music.model.GenreGroup
import app.aural.music.model.LibraryStats
import app.aural.music.model.PlayHistoryEntry
import app.aural.music.model.Playlist
import app.aural.music.model.Song
import app.aural.music.model.SortDirection
import app.aural.music.model.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class AuralRepository(private val dao: AuralDao) {

    private data class RawLibrary(
        val songs: List<SongEntity>,
        val overrides: List<SongOverrideEntity>,
        val stats: List<SongStatEntity>,
        val excluded: List<ExcludedFolderEntity>
    )

    private val allSongsIncludingExcludedFlow: Flow<Pair<List<Song>, Set<String>>> = combine(
        dao.observeAllSongs(),
        dao.observeOverrides(),
        dao.observeStats(),
        dao.observeExcludedFolders()
    ) { songs, overrides, stats, excluded ->
        RawLibrary(songs, overrides, stats, excluded)
    }.map { raw ->
        val overrideMap = raw.overrides.associateBy { it.songId }
        val statMap = raw.stats.associateBy { it.songId }
        val excludedSet = raw.excluded.map { it.folderPath }.toSet()
        val mapped = raw.songs.map { entity ->
            val ov = overrideMap[entity.id]
            val st = statMap[entity.id]
            Song(
                id = entity.id,
                title = ov?.title?.takeIf { it.isNotBlank() } ?: entity.title,
                artist = ov?.artist?.takeIf { it.isNotBlank() } ?: entity.artist,
                album = ov?.album?.takeIf { it.isNotBlank() } ?: entity.album,
                albumId = entity.albumId,
                genre = ov?.genre?.takeIf { it.isNotBlank() } ?: entity.genre,
                year = ov?.year ?: entity.year,
                durationMs = entity.durationMs,
                trackNumber = entity.trackNumber,
                sizeBytes = entity.sizeBytes,
                bitrateKbps = entity.bitrateKbps,
                sampleRateHz = entity.sampleRateHz,
                mimeType = entity.mimeType,
                format = entity.format,
                contentUri = entity.contentUri,
                filePath = entity.filePath,
                folderPath = entity.folderPath,
                folderName = entity.folderName,
                dateAddedSec = entity.dateAddedSec,
                dateModifiedSec = entity.dateModifiedSec,
                artworkUri = entity.artworkUri,
                customArtworkPath = ov?.customArtworkPath,
                isFavorite = st?.isFavorite ?: false,
                playCount = st?.playCount ?: 0,
                lastPlayedMs = st?.lastPlayedMs ?: 0L,
                replayGainTrackDb = entity.replayGainTrackDb,
                replayGainAlbumDb = entity.replayGainAlbumDb
            )
        }
        mapped to excludedSet
    }

    val songsFlow: Flow<List<Song>> = allSongsIncludingExcludedFlow.map { (all, excluded) ->
        all.filter { it.folderPath !in excluded }
    }

    val allFoldersFlow: Flow<List<FolderGroup>> = allSongsIncludingExcludedFlow.map { (all, excluded) ->
        all.groupBy { it.folderPath }
            .map { (path, items) ->
                FolderGroup(
                    path = path,
                    name = items.firstOrNull()?.folderName ?: path.substringAfterLast('/'),
                    songCount = items.size,
                    totalSizeBytes = items.sumOf { it.sizeBytes },
                    isExcluded = path in excluded,
                    artworkUri = items.firstOrNull { it.displayArtworkUri != null }?.displayArtworkUri,
                    songs = items
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val playlistsFlow: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistSongs(),
        songsFlow
    ) { playlists, mappings, songs ->
        val byId = songs.associateBy { it.id }
        val grouped = mappings.groupBy { it.playlistId }
        playlists.map { pl ->
            val items = grouped[pl.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { byId[it.songId] }
            Playlist(
                id = pl.id,
                name = pl.name,
                description = pl.description,
                artworkPath = pl.artworkPath,
                songCount = items.size,
                totalDurationMs = items.sumOf { it.durationMs },
                createdAtMs = pl.createdAtMs,
                updatedAtMs = pl.updatedAtMs,
                songs = items
            )
        }
    }

    val historyFlow: Flow<List<PlayHistoryEntry>> = combine(
        dao.observeHistory(),
        songsFlow
    ) { history, songs ->
        val byId = songs.associateBy { it.id }
        history.mapNotNull { entry ->
            val song = byId[entry.songId] ?: return@mapNotNull null
            PlayHistoryEntry(id = entry.id, song = song, playedAtMs = entry.playedAtMs)
        }
    }

    val customEqPresetsFlow: Flow<List<EqPreset>> = dao.observeCustomEqPresets().map { list ->
        list.map { entity ->
            val bands = entity.bandsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
            EqPreset(
                id = entity.id,
                name = entity.name,
                bandsMb = if (bands.size == 10) bands else List(10) { i -> bands.getOrElse(i) { 0 } },
                isCustom = true
            )
        }
    }

    val excludedFoldersFlow: Flow<List<ExcludedFolderEntity>> = dao.observeExcludedFolders()

    fun albumsOf(songs: List<Song>): List<AlbumGroup> =
        songs.groupBy { it.album to it.artist }
            .map { (key, list) ->
                val sorted = list.sortedBy { it.trackNumber.takeIf { n -> n > 0 } ?: 999 }
                AlbumGroup(
                    albumId = sorted.first().albumId,
                    title = key.first,
                    artist = key.second,
                    year = sorted.maxOfOrNull { it.year } ?: 0,
                    songCount = sorted.size,
                    totalDurationMs = sorted.sumOf { it.durationMs },
                    artworkUri = sorted.firstOrNull { it.displayArtworkUri != null }?.displayArtworkUri,
                    songs = sorted
                )
            }
            .sortedBy { it.title.lowercase() }

    fun artistsOf(songs: List<Song>): List<ArtistGroup> =
        songs.groupBy { it.artist }
            .map { (artist, list) ->
                ArtistGroup(
                    name = artist,
                    songCount = list.size,
                    albumCount = list.map { it.album }.distinct().size,
                    totalDurationMs = list.sumOf { it.durationMs },
                    artworkUri = list.firstOrNull { it.displayArtworkUri != null }?.displayArtworkUri,
                    songs = list.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun genresOf(songs: List<Song>): List<GenreGroup> =
        songs.groupBy { it.genre }
            .map { (genre, list) ->
                GenreGroup(
                    name = genre,
                    songCount = list.size,
                    artworkUri = list.firstOrNull { it.displayArtworkUri != null }?.displayArtworkUri,
                    songs = list.sortedBy { it.title.lowercase() }
                )
            }
            .sortedByDescending { it.songCount }

    fun statsOf(songs: List<Song>, playlistsCount: Int): LibraryStats {
        val formats = songs.groupingBy { it.format }.eachCount()
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }
        return LibraryStats(
            totalSongs = songs.size,
            totalAlbums = songs.map { it.album to it.artist }.distinct().size,
            totalArtists = songs.map { it.artist }.distinct().size,
            totalGenres = songs.map { it.genre }.distinct().size,
            totalPlaylists = playlistsCount,
            totalDurationMs = songs.sumOf { it.durationMs },
            totalSizeBytes = songs.sumOf { it.sizeBytes },
            totalPlays = songs.sumOf { it.playCount },
            formatBreakdown = formats,
            topSongs = songs.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(10)
        )
    }

    suspend fun toggleFavorite(songId: Long): Boolean = dao.toggleFavorite(songId)
    suspend fun setFavorite(songId: Long, favorite: Boolean) = dao.setFavorite(songId, favorite)
    suspend fun recordPlay(songId: Long) = dao.recordPlay(songId)
    suspend fun clearHistory() = dao.clearHistory()

    suspend fun createPlaylist(name: String, description: String = "", artworkPath: String? = null, initialSongIds: List<Long> = emptyList()): Long {
        val id = dao.insertPlaylist(
            PlaylistEntity(name = name.trim(), description = description.trim(), artworkPath = artworkPath)
        )
        if (initialSongIds.isNotEmpty()) dao.addSongsToPlaylist(id, initialSongIds)
        return id
    }

    suspend fun updatePlaylist(id: Long, name: String, description: String, artworkPath: String?) {
        val current = dao.getPlaylistsOnce().firstOrNull { it.id == id } ?: return
        dao.updatePlaylist(
            current.copy(
                name = name.trim().ifBlank { current.name },
                description = description.trim(),
                artworkPath = artworkPath,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)
    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) = dao.addSongsToPlaylist(playlistId, songIds)
    suspend fun replacePlaylistSongs(playlistId: Long, songIds: List<Long>) = dao.replacePlaylistSongs(playlistId, songIds)

    suspend fun excludeFolder(path: String, name: String) =
        dao.excludeFolder(ExcludedFolderEntity(path, name))

    suspend fun includeFolder(path: String) = dao.includeFolder(path)

    suspend fun saveCustomEqPreset(name: String, bandsMb: List<Int>): EqPreset {
        val normalized = if (bandsMb.size == 10) bandsMb else List(10) { i -> bandsMb.getOrElse(i) { 0 } }
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        dao.upsertCustomEqPreset(CustomEqPresetEntity(id = id, name = name.trim(), bandsCsv = normalized.joinToString(",")))
        return EqPreset(id = id, name = name.trim(), bandsMb = normalized, isCustom = true)
    }

    suspend fun deleteCustomEqPreset(id: String) = dao.deleteCustomEqPreset(id)

    suspend fun getSongOnce(id: Long): Song? {
        val entity = dao.getSongById(id) ?: return null
        val ov = dao.getOverride(id)
        val st = dao.getStat(id)
        return Song(
            id = entity.id,
            title = ov?.title?.takeIf { it.isNotBlank() } ?: entity.title,
            artist = ov?.artist?.takeIf { it.isNotBlank() } ?: entity.artist,
            album = ov?.album?.takeIf { it.isNotBlank() } ?: entity.album,
            albumId = entity.albumId,
            genre = ov?.genre?.takeIf { it.isNotBlank() } ?: entity.genre,
            year = ov?.year ?: entity.year,
            durationMs = entity.durationMs,
            trackNumber = entity.trackNumber,
            sizeBytes = entity.sizeBytes,
            bitrateKbps = entity.bitrateKbps,
            sampleRateHz = entity.sampleRateHz,
            mimeType = entity.mimeType,
            format = entity.format,
            contentUri = entity.contentUri,
            filePath = entity.filePath,
            folderPath = entity.folderPath,
            folderName = entity.folderName,
            dateAddedSec = entity.dateAddedSec,
            dateModifiedSec = entity.dateModifiedSec,
            artworkUri = entity.artworkUri,
            customArtworkPath = ov?.customArtworkPath,
            isFavorite = st?.isFavorite ?: false,
            playCount = st?.playCount ?: 0,
            lastPlayedMs = st?.lastPlayedMs ?: 0L,
            replayGainTrackDb = entity.replayGainTrackDb,
            replayGainAlbumDb = entity.replayGainAlbumDb
        )
    }

    companion object {
        fun sortSongs(songs: List<Song>, option: SortOption, direction: SortDirection): List<Song> {
            val comparator: Comparator<Song> = when (option) {
                SortOption.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                SortOption.ARTIST -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                SortOption.ALBUM -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                    .thenBy { it.trackNumber }
                SortOption.DURATION -> compareBy { it.durationMs }
                SortOption.DATE_ADDED -> compareBy { it.dateAddedSec }
                SortOption.PLAY_COUNT -> compareBy { it.playCount }
            }
            return songs.sortedWith(if (direction == SortDirection.DESC) comparator.reversed() else comparator)
        }
    }
}
