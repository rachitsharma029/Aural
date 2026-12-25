package app.aural.music.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AuralDao {

    // Songs
    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE ASC")
    fun observeAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs")
    suspend fun getAllSongsOnce(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    suspend fun getSongById(id: Long): SongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongs(songs: List<SongEntity>)

    @Query("DELETE FROM songs WHERE id NOT IN (:validIds)")
    suspend fun deleteMissingSongs(validIds: List<Long>)

    @Query("DELETE FROM songs")
    suspend fun deleteAllSongs()

    @Transaction
    suspend fun replaceScannedSongs(songs: List<SongEntity>) {
        if (songs.isEmpty()) {
            deleteAllSongs()
        } else {
            // Chunk to stay under SQLite parameter limit (999)
            val validSet = songs.map { it.id }.toSet()
            val existingIds = getAllSongIds()
            val staleIds = existingIds.filter { it !in validSet }
            staleIds.chunked(500).forEach { chunk ->
                deleteSongsByIds(chunk)
            }
            songs.chunked(500).forEach { chunk ->
                upsertSongs(chunk)
            }
        }
    }

    @Query("SELECT id FROM songs")
    suspend fun getAllSongIds(): List<Long>

    @Query("DELETE FROM songs WHERE id IN (:ids)")
    suspend fun deleteSongsByIds(ids: List<Long>)

    @Query("UPDATE songs SET replayGainTrackDb = :trackDb, replayGainAlbumDb = :albumDb WHERE id = :songId")
    suspend fun updateReplayGain(songId: Long, trackDb: Float?, albumDb: Float?)

    // Overrides
    @Query("SELECT * FROM song_overrides")
    fun observeOverrides(): Flow<List<SongOverrideEntity>>

    @Query("SELECT * FROM song_overrides")
    suspend fun getOverridesOnce(): List<SongOverrideEntity>

    @Query("SELECT * FROM song_overrides WHERE songId = :songId LIMIT 1")
    suspend fun getOverride(songId: Long): SongOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: SongOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverrides(overrides: List<SongOverrideEntity>)

    // Stats (Favorites + Play Count)
    @Query("SELECT * FROM song_stats")
    fun observeStats(): Flow<List<SongStatEntity>>

    @Query("SELECT * FROM song_stats")
    suspend fun getStatsOnce(): List<SongStatEntity>

    @Query("SELECT * FROM song_stats WHERE songId = :songId LIMIT 1")
    suspend fun getStat(songId: Long): SongStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStat(stat: SongStatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(stats: List<SongStatEntity>)

    @Transaction
    suspend fun toggleFavorite(songId: Long): Boolean {
        val existing = getStat(songId)
        val newFav = !(existing?.isFavorite ?: false)
        upsertStat(
            (existing ?: SongStatEntity(songId = songId)).copy(isFavorite = newFav)
        )
        return newFav
    }

    @Transaction
    suspend fun setFavorite(songId: Long, favorite: Boolean) {
        val existing = getStat(songId)
        upsertStat((existing ?: SongStatEntity(songId = songId)).copy(isFavorite = favorite))
    }

    @Transaction
    suspend fun recordPlay(songId: Long, playedAtMs: Long = System.currentTimeMillis()) {
        val existing = getStat(songId)
        upsertStat(
            (existing ?: SongStatEntity(songId = songId)).copy(
                playCount = (existing?.playCount ?: 0) + 1,
                lastPlayedMs = playedAtMs
            )
        )
        insertHistoryEntry(PlayHistoryEntity(songId = songId, playedAtMs = playedAtMs))
        trimOldHistory()
    }

    // Play history
    @Query("SELECT * FROM play_history ORDER BY playedAtMs DESC LIMIT 200")
    fun observeHistory(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history ORDER BY playedAtMs DESC LIMIT 500")
    suspend fun getHistoryOnce(): List<PlayHistoryEntity>

    @Insert
    suspend fun insertHistoryEntry(entry: PlayHistoryEntity)

    @Insert
    suspend fun insertHistoryEntries(entries: List<PlayHistoryEntity>)

    @Query("DELETE FROM play_history WHERE id NOT IN (SELECT id FROM play_history ORDER BY playedAtMs DESC LIMIT 500)")
    suspend fun trimOldHistory()

    @Query("DELETE FROM play_history")
    suspend fun clearHistory()

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY updatedAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY updatedAtMs DESC")
    suspend fun getPlaylistsOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, position ASC")
    fun observeAllPlaylistSongs(): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, position ASC")
    suspend fun getAllPlaylistSongsOnce(): List<PlaylistSongEntity>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistSongs(playlistId: Long): List<PlaylistSongEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSongs(items: List<PlaylistSongEntity>)

    @Query("UPDATE playlists SET updatedAtMs = :now WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, now: Long = System.currentTimeMillis())

    @Transaction
    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        val existing = getPlaylistSongs(playlistId)
        val existingIds = existing.map { it.songId }.toSet()
        val toAdd = songIds.distinct().filter { it !in existingIds }
        if (toAdd.isEmpty()) return
        val startPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
        val rows = toAdd.mapIndexed { idx, songId ->
            PlaylistSongEntity(playlistId = playlistId, songId = songId, position = startPos + idx)
        }
        insertPlaylistSongs(rows)
        touchPlaylist(playlistId)
    }

    @Transaction
    suspend fun replacePlaylistSongs(playlistId: Long, songIds: List<Long>) {
        clearPlaylistSongs(playlistId)
        val rows = songIds.mapIndexed { idx, songId ->
            PlaylistSongEntity(playlistId = playlistId, songId = songId, position = idx)
        }
        if (rows.isNotEmpty()) insertPlaylistSongs(rows)
        touchPlaylist(playlistId)
    }

    // Excluded folders
    @Query("SELECT * FROM excluded_folders ORDER BY folderName COLLATE NOCASE ASC")
    fun observeExcludedFolders(): Flow<List<ExcludedFolderEntity>>

    @Query("SELECT * FROM excluded_folders")
    suspend fun getExcludedFoldersOnce(): List<ExcludedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun excludeFolder(folder: ExcludedFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun excludeFolders(folders: List<ExcludedFolderEntity>)

    @Query("DELETE FROM excluded_folders WHERE folderPath = :folderPath")
    suspend fun includeFolder(folderPath: String)

    // Lyrics overrides
    @Query("SELECT * FROM lyrics_overrides WHERE songId = :songId LIMIT 1")
    suspend fun getLyricsOverride(songId: Long): LyricsOverrideEntity?

    @Query("SELECT * FROM lyrics_overrides")
    suspend fun getAllLyricsOverridesOnce(): List<LyricsOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyricsOverride(entity: LyricsOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyricsOverrides(entities: List<LyricsOverrideEntity>)

    @Query("DELETE FROM lyrics_overrides WHERE songId = :songId")
    suspend fun deleteLyricsOverride(songId: Long)

    // Custom EQ presets
    @Query("SELECT * FROM custom_eq_presets ORDER BY createdAtMs ASC")
    fun observeCustomEqPresets(): Flow<List<CustomEqPresetEntity>>

    @Query("SELECT * FROM custom_eq_presets ORDER BY createdAtMs ASC")
    suspend fun getCustomEqPresetsOnce(): List<CustomEqPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomEqPreset(preset: CustomEqPresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomEqPresets(presets: List<CustomEqPresetEntity>)

    @Query("DELETE FROM custom_eq_presets WHERE id = :id")
    suspend fun deleteCustomEqPreset(id: String)
}
