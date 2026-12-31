package app.aural.music.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
data class Song(
    val id: Long,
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
    val customArtworkPath: String? = null,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val replayGainTrackDb: Float? = null,
    val replayGainAlbumDb: Float? = null
) {
    val displayArtworkUri: String?
        get() = customArtworkPath?.let { "file://$it" } ?: artworkUri
}

@Immutable
data class AlbumGroup(
    val albumId: Long,
    val title: String,
    val artist: String,
    val year: Int,
    val songCount: Int,
    val totalDurationMs: Long,
    val artworkUri: String?,
    val songs: List<Song>
)

@Immutable
data class ArtistGroup(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
    val totalDurationMs: Long,
    val artworkUri: String?,
    val songs: List<Song>
)

@Immutable
data class GenreGroup(
    val name: String,
    val songCount: Int,
    val artworkUri: String?,
    val songs: List<Song>
)

@Immutable
data class FolderGroup(
    val path: String,
    val name: String,
    val songCount: Int,
    val totalSizeBytes: Long,
    val isExcluded: Boolean,
    val artworkUri: String?,
    val songs: List<Song>
)

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val description: String,
    val artworkPath: String?,
    val songCount: Int,
    val totalDurationMs: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val songs: List<Song> = emptyList()
)

@Immutable
data class SmartPlaylistSummary(
    val id: String,
    val title: String,
    val subtitle: String,
    val songCount: Int,
    val artworkUri: String?
)

@Immutable
data class PlayHistoryEntry(
    val id: Long,
    val song: Song,
    val playedAtMs: Long
)

@Immutable
data class DuplicateGroup(
    val key: String,
    val reason: String,
    val songs: List<Song>
)

@Immutable
data class LibraryStats(
    val totalSongs: Int = 0,
    val totalAlbums: Int = 0,
    val totalArtists: Int = 0,
    val totalGenres: Int = 0,
    val totalPlaylists: Int = 0,
    val totalDurationMs: Long = 0L,
    val totalSizeBytes: Long = 0L,
    val totalPlays: Int = 0,
    val formatBreakdown: List<Pair<String, Int>> = emptyList(),
    val topSongs: List<Song> = emptyList()
)

@Immutable
data class AudioDecoderInfo(
    val mimeType: String,
    val label: String,
    val supported: Boolean,
    val decoderName: String
)

@Immutable
data class LyricsLine(
    val timeMs: Long,
    val text: String
)

@Immutable
data class LyricsData(
    val songId: Long,
    val isSynced: Boolean,
    val lines: List<LyricsLine>,
    val rawText: String,
    val source: String // "Embedded", "Local .lrc", "Manual"
)

@Serializable
enum class SortOption(val label: String) {
    TITLE("Name"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration"),
    DATE_ADDED("Date Added"),
    PLAY_COUNT("Play Count")
}

@Serializable
enum class SortDirection(val label: String) {
    ASC("Ascending"),
    DESC("Descending")
}

@Serializable
enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

@Serializable
enum class ThemeMode(val label: String) {
    AMOLED("AMOLED"),
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

@Serializable
enum class AccentPreset(val label: String, val colorHex: Long) {
    RED("Red", 0xFFFF1F3D),
    ORANGE("Amber", 0xFFFF6B35),
    PURPLE("Violet", 0xFFBF5AF2),
    BLUE("Azure", 0xFF0A84FF),
    CYAN("Cyan", 0xFF32D2E6),
    GREEN("Emerald", 0xFF30D158),
    PINK("Rose", 0xFFFF4F8B),
    DYNAMIC("Artwork", 0xFFFF1F3D),
    MATERIAL_YOU("Material You", 0xFF6750A4)
}

@Serializable
enum class AppIconStyle(
    val label: String,
    val bgHex: Long,
    val barHex: Long,
    val componentClass: String
) {
    BLACK("Black", 0xFF0C0C0F, 0xFFFF1F3D, "app.aural.music.MainActivity"),
    RED("Red", 0xFFE00920, 0xFFFFFFFF, "app.aural.music.MainActivityAliasRed"),
    ORANGE("Amber", 0xFFFF6B35, 0xFFFFFFFF, "app.aural.music.MainActivityAliasOrange"),
    PURPLE("Violet", 0xFFBF5AF2, 0xFFFFFFFF, "app.aural.music.MainActivityAliasPurple"),
    BLUE("Azure", 0xFF0A84FF, 0xFFFFFFFF, "app.aural.music.MainActivityAliasBlue"),
    CYAN("Cyan", 0xFF16B8CC, 0xFFFFFFFF, "app.aural.music.MainActivityAliasCyan"),
    GREEN("Emerald", 0xFF30D158, 0xFFFFFFFF, "app.aural.music.MainActivityAliasGreen")
}

@Serializable
enum class AppFontPreset(val label: String, val subtitle: String) {
    INTER("Inter", "Balanced bold sans"),
    OUTFIT("Outfit", "Smooth geometric"),
    SPACE_GROTESK("Grotesk", "Sharp tech style"),
    PLUS_JAKARTA("Jakarta", "Modern rounded"),
    SORA("Sora", "Sleek futuristic"),
    JETBRAINS_MONO("Mono", "Crisp monospace"),
    SYSTEM("System", "Device default")
}

@Serializable
enum class BlurIntensity(val label: String, val radiusDp: Float, val glassAlpha: Float) {
    LOW("Low", 10f, 0.14f),
    MEDIUM("Medium", 22f, 0.20f),
    HIGH("High", 38f, 0.28f)
}

@Serializable
enum class VisualizerStyle(val label: String) {
    SPECTRUM("Spectrum"),
    WAVEFORM("Waveform"),
    DOT_MATRIX("Dot Matrix"),
    OFF("Off")
}

@Serializable
enum class LibraryTab(val label: String) {
    ALL_SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FOLDERS("Folders"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists")
}

@Serializable
data class EqPreset(
    val id: String,
    val name: String,
    val bandsMb: List<Int>, // Millibels, 10 normalized bands (-1500..1500)
    val isCustom: Boolean = false
) {
    companion object {
        val BUILT_IN: List<EqPreset> = listOf(
            EqPreset("flat", "Flat", listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)),
            EqPreset("rock", "Rock", listOf(450, 350, 200, 50, -100, -50, 150, 300, 400, 450)),
            EqPreset("pop", "Pop", listOf(-100, 150, 350, 400, 250, 50, -100, -150, 150, 250)),
            EqPreset("jazz", "Jazz", listOf(300, 250, 150, 100, -100, -100, 0, 150, 250, 350)),
            EqPreset("classical", "Classical", listOf(350, 250, 150, 50, -100, -100, 0, 150, 300, 400)),
            EqPreset("bass", "Bass Heavy", listOf(750, 650, 450, 250, 50, 0, 0, 50, 100, 150)),
            EqPreset("vocal", "Vocal", listOf(-250, -150, 50, 300, 450, 450, 300, 100, -50, -150))
        )
    }
}

@Immutable
data class EqState(
    val enabled: Boolean = false,
    val useTenBands: Boolean = false,
    val bandLevelsMb: List<Int> = List(10) { 0 },
    val activePresetId: String = "flat",
    val bassBoostStrength: Int = 0,     // 0..1000
    val trebleGainMb: Int = 0,          // -1000..1000
    val virtualizerEnabled: Boolean = false,
    val virtualizerStrength: Int = 0,   // 0..1000
    val hwEqSupported: Boolean = true,
    val hwEqBandCount: Int = 5,
    val hwMinLevelMb: Int = -1500,
    val hwMaxLevelMb: Int = 1500,
    val tenBandSupported: Boolean = false,
    val bassSupported: Boolean = true,
    val virtualizerSupported: Boolean = true
)

@Immutable
@Serializable
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val accentPreset: AccentPreset = AccentPreset.RED,
    val appIconStyle: AppIconStyle = AppIconStyle.BLACK,
    val fontPreset: AppFontPreset = AppFontPreset.INTER,
    val blurIntensity: BlurIntensity = BlurIntensity.LOW,
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val glowEffectsEnabled: Boolean = false,
    val amoledWidgets: Boolean = true,
    val profileName: String = "Listener",
    val profileAvatarPath: String? = null,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SPECTRUM,
    val shuffleDefault: Boolean = false,
    val repeatDefault: RepeatModeOption = RepeatModeOption.OFF,
    val resumeLastOnLaunch: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val volumeNormalization: Boolean = false,
    val pauseOnDisconnect: Boolean = true,
    val skipCorruptedTracks: Boolean = true,
    val autoScanOnStart: Boolean = true,
    val minDurationSeconds: Int = 10,
    val sortOption: SortOption = SortOption.TITLE,
    val sortDirection: SortDirection = SortDirection.ASC
)
