package app.aural.music.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "songs",
    indices = [
        Index("folderPath"),
        Index("albumId"),
        Index("artist"),
        Index("genre")
    ]
)
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val year: Int,
    val durationMs: Long,
    val trackNumber: Int,
    val sizeBytes: Long,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val mimeType: String,
    val format: String,
    val contentUri: String,
    val filePath: String,
    val folderPath: String,
    val folderName: String,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val artworkUri: String?,
    val replayGainTrackDb: Float? = null,
    val replayGainAlbumDb: Float? = null
)

@Entity(tableName = "song_overrides")
data class SongOverrideEntity(
    @PrimaryKey val songId: Long,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val year: Int? = null,
    val customArtworkPath: String? = null
)

@Entity(tableName = "song_stats")
data class SongStatEntity(
    @PrimaryKey val songId: Long,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L
)

@Entity(
    tableName = "play_history",
    indices = [Index("songId"), Index("playedAtMs")]
)
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val songId: Long,
    val playedAtMs: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val artworkPath: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("songId")]
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: Long,
    val position: Int,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "excluded_folders")
data class ExcludedFolderEntity(
    @PrimaryKey val folderPath: String,
    val folderName: String,
    val excludedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "lyrics_overrides")
data class LyricsOverrideEntity(
    @PrimaryKey val songId: Long,
    val rawText: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_eq_presets")
data class CustomEqPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bandsCsv: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
