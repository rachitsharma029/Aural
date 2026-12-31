package app.aural.music.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.aural.music.model.AccentPreset
import app.aural.music.model.AppFontPreset
import app.aural.music.model.AppIconStyle
import app.aural.music.model.BlurIntensity
import app.aural.music.model.EqState
import app.aural.music.model.RepeatModeOption
import app.aural.music.model.SortDirection
import app.aural.music.model.SortOption
import app.aural.music.model.ThemeMode
import app.aural.music.model.UserSettings
import app.aural.music.model.VisualizerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.auralDataStore: DataStore<Preferences> by preferencesDataStore(name = "aural_prefs")

@Serializable
data class SavedPlaybackState(
    val queueIds: List<Long> = emptyList(),
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF
)

class AuralPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
        val FONT_PRESET = stringPreferencesKey("font_preset")
        val BLUR_INTENSITY = stringPreferencesKey("blur_intensity")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val GLOW_ENABLED = booleanPreferencesKey("glow_enabled")
        val AMOLED_WIDGETS = booleanPreferencesKey("amoled_widgets")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val SHUFFLE_DEFAULT = booleanPreferencesKey("shuffle_default")
        val REPEAT_DEFAULT = stringPreferencesKey("repeat_default")
        val RESUME_LAST = booleanPreferencesKey("resume_last")
        val GAPLESS = booleanPreferencesKey("gapless")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val NORMALIZATION = booleanPreferencesKey("volume_normalization")
        val PAUSE_DISCONNECT = booleanPreferencesKey("pause_on_disconnect")
        val SKIP_CORRUPTED = booleanPreferencesKey("skip_corrupted")
        val AUTO_SCAN = booleanPreferencesKey("auto_scan")
        val MIN_DURATION_SEC = intPreferencesKey("min_duration_sec")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SORT_DIRECTION = stringPreferencesKey("sort_direction")

        // Equalizer / AudioFX
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_TEN_BAND = booleanPreferencesKey("eq_ten_band")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val EQ_PRESET_ID = stringPreferencesKey("eq_preset_id")
        val BASS_STRENGTH = intPreferencesKey("bass_strength")
        val TREBLE_GAIN_MB = intPreferencesKey("treble_gain_mb")
        val VIRT_ENABLED = booleanPreferencesKey("virt_enabled")
        val VIRT_STRENGTH = intPreferencesKey("virt_strength")

        // Playback recovery
        val SAVED_QUEUE_IDS = stringPreferencesKey("saved_queue_ids")
        val SAVED_INDEX = intPreferencesKey("saved_index")
        val SAVED_POSITION = longPreferencesKey("saved_position")
        val SAVED_SHUFFLE = booleanPreferencesKey("saved_shuffle")
        val SAVED_REPEAT = stringPreferencesKey("saved_repeat")
    }

    val settingsFlow: Flow<UserSettings> = context.auralDataStore.data.map { prefs ->
        UserSettings(
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.AMOLED),
            accentPreset = enumOrDefault(prefs[Keys.ACCENT_PRESET], AccentPreset.RED),
            appIconStyle = enumOrDefault(prefs[Keys.APP_ICON_STYLE], AppIconStyle.BLACK),
            fontPreset = enumOrDefault(prefs[Keys.FONT_PRESET], AppFontPreset.INTER),
            blurIntensity = enumOrDefault(prefs[Keys.BLUR_INTENSITY], BlurIntensity.LOW),
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            glowEffectsEnabled = prefs[Keys.GLOW_ENABLED] ?: false,
            amoledWidgets = prefs[Keys.AMOLED_WIDGETS] ?: true,
            profileName = prefs[Keys.PROFILE_NAME]?.takeIf { it.isNotBlank() } ?: "Listener",
            profileAvatarPath = prefs[Keys.PROFILE_AVATAR_PATH]?.takeIf { it.isNotBlank() },
            visualizerStyle = enumOrDefault(prefs[Keys.VISUALIZER_STYLE], VisualizerStyle.SPECTRUM),
            shuffleDefault = prefs[Keys.SHUFFLE_DEFAULT] ?: false,
            repeatDefault = enumOrDefault(prefs[Keys.REPEAT_DEFAULT], RepeatModeOption.OFF),
            resumeLastOnLaunch = prefs[Keys.RESUME_LAST] ?: true,
            gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
            crossfadeSeconds = (prefs[Keys.CROSSFADE_SEC] ?: 0).coerceIn(0, 12),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            volumeNormalization = prefs[Keys.NORMALIZATION] ?: false,
            pauseOnDisconnect = prefs[Keys.PAUSE_DISCONNECT] ?: true,
            skipCorruptedTracks = prefs[Keys.SKIP_CORRUPTED] ?: true,
            autoScanOnStart = prefs[Keys.AUTO_SCAN] ?: true,
            minDurationSeconds = (prefs[Keys.MIN_DURATION_SEC] ?: 10).coerceIn(0, 120),
            sortOption = enumOrDefault(prefs[Keys.SORT_OPTION], SortOption.TITLE),
            sortDirection = enumOrDefault(prefs[Keys.SORT_DIRECTION], SortDirection.ASC)
        )
    }

    val eqStateFlow: Flow<EqState> = context.auralDataStore.data.map { prefs ->
        val bands = prefs[Keys.EQ_BANDS_CSV]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.take(10)
            ?.let { if (it.size == 10) it else List(10) { i -> it.getOrElse(i) { 0 } } }
            ?: List(10) { 0 }
        EqState(
            enabled = prefs[Keys.EQ_ENABLED] ?: false,
            useTenBands = prefs[Keys.EQ_TEN_BAND] ?: false,
            bandLevelsMb = bands,
            activePresetId = prefs[Keys.EQ_PRESET_ID] ?: "flat",
            bassBoostStrength = (prefs[Keys.BASS_STRENGTH] ?: 0).coerceIn(0, 1000),
            trebleGainMb = (prefs[Keys.TREBLE_GAIN_MB] ?: 0).coerceIn(-1000, 1000),
            virtualizerEnabled = prefs[Keys.VIRT_ENABLED] ?: false,
            virtualizerStrength = (prefs[Keys.VIRT_STRENGTH] ?: 0).coerceIn(0, 1000)
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()
    suspend fun getEqStateOnce(): EqState = eqStateFlow.first()

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val current = getSettingsOnce()
        writeSettings(transform(current))
    }

    suspend fun writeSettings(s: UserSettings) {
        context.auralDataStore.edit { p ->
            p[Keys.THEME_MODE] = s.themeMode.name
            p[Keys.ACCENT_PRESET] = s.accentPreset.name
            p[Keys.APP_ICON_STYLE] = s.appIconStyle.name
            p[Keys.FONT_PRESET] = s.fontPreset.name
            p[Keys.BLUR_INTENSITY] = s.blurIntensity.name
            p[Keys.ANIMATIONS_ENABLED] = s.animationsEnabled
            p[Keys.HAPTICS_ENABLED] = s.hapticsEnabled
            p[Keys.GLOW_ENABLED] = s.glowEffectsEnabled
            p[Keys.AMOLED_WIDGETS] = s.amoledWidgets
            p[Keys.PROFILE_NAME] = s.profileName
            p[Keys.PROFILE_AVATAR_PATH] = s.profileAvatarPath.orEmpty()
            p[Keys.VISUALIZER_STYLE] = s.visualizerStyle.name
            p[Keys.SHUFFLE_DEFAULT] = s.shuffleDefault
            p[Keys.REPEAT_DEFAULT] = s.repeatDefault.name
            p[Keys.RESUME_LAST] = s.resumeLastOnLaunch
            p[Keys.GAPLESS] = s.gaplessPlayback
            p[Keys.CROSSFADE_SEC] = s.crossfadeSeconds
            p[Keys.PLAYBACK_SPEED] = s.playbackSpeed
            p[Keys.NORMALIZATION] = s.volumeNormalization
            p[Keys.PAUSE_DISCONNECT] = s.pauseOnDisconnect
            p[Keys.SKIP_CORRUPTED] = s.skipCorruptedTracks
            p[Keys.AUTO_SCAN] = s.autoScanOnStart
            p[Keys.MIN_DURATION_SEC] = s.minDurationSeconds
            p[Keys.SORT_OPTION] = s.sortOption.name
            p[Keys.SORT_DIRECTION] = s.sortDirection.name
        }
    }

    suspend fun updateEq(transform: (EqState) -> EqState) {
        val next = transform(getEqStateOnce())
        writeEq(next)
    }

    suspend fun writeEq(eq: EqState) {
        context.auralDataStore.edit { p ->
            p[Keys.EQ_ENABLED] = eq.enabled
            p[Keys.EQ_TEN_BAND] = eq.useTenBands
            p[Keys.EQ_BANDS_CSV] = eq.bandLevelsMb.joinToString(",")
            p[Keys.EQ_PRESET_ID] = eq.activePresetId
            p[Keys.BASS_STRENGTH] = eq.bassBoostStrength
            p[Keys.TREBLE_GAIN_MB] = eq.trebleGainMb
            p[Keys.VIRT_ENABLED] = eq.virtualizerEnabled
            p[Keys.VIRT_STRENGTH] = eq.virtualizerStrength
        }
    }

    suspend fun savePlaybackState(state: SavedPlaybackState) {
        context.auralDataStore.edit { p ->
            p[Keys.SAVED_QUEUE_IDS] = state.queueIds.take(500).joinToString(",")
            p[Keys.SAVED_INDEX] = state.currentIndex
            p[Keys.SAVED_POSITION] = state.positionMs
            p[Keys.SAVED_SHUFFLE] = state.shuffleEnabled
            p[Keys.SAVED_REPEAT] = state.repeatMode.name
        }
    }

    suspend fun getSavedPlaybackState(): SavedPlaybackState {
        val prefs = context.auralDataStore.data.first()
        val ids = prefs[Keys.SAVED_QUEUE_IDS]
            ?.split(",")
            ?.mapNotNull { it.trim().toLongOrNull() }
            ?: emptyList()
        return SavedPlaybackState(
            queueIds = ids,
            currentIndex = prefs[Keys.SAVED_INDEX] ?: 0,
            positionMs = prefs[Keys.SAVED_POSITION] ?: 0L,
            shuffleEnabled = prefs[Keys.SAVED_SHUFFLE] ?: false,
            repeatMode = enumOrDefault(prefs[Keys.SAVED_REPEAT], RepeatModeOption.OFF)
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
        if (name == null) return fallback
        return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
    }
}
