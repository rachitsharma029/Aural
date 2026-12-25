package app.aural.music

import android.app.Application
import app.aural.music.data.AuralRepository
import app.aural.music.data.backup.BackupManager
import app.aural.music.data.db.AuralDatabase
import app.aural.music.data.metadata.MetadataEngine
import app.aural.music.data.prefs.AuralPreferences
import app.aural.music.data.scanner.MusicScanner
import app.aural.music.playback.AudioEffectsController
import app.aural.music.playback.VisualizerController
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class AppContainer(app: Application) {
    val database = AuralDatabase.getInstance(app)
    val dao = database.dao()
    val preferences = AuralPreferences(app)
    val repository = AuralRepository(dao)
    val scanner = MusicScanner(app, dao)
    val metadataEngine = MetadataEngine(app, dao)
    val backupManager = BackupManager(app, dao, preferences)
    val audioEffects = AudioEffectsController()
    val visualizer = VisualizerController(app)

    // Shared runtime signals between AuralMediaService and UI
    val sleepTimerRemainingMs = MutableStateFlow(0L)
    val sleepAtEndOfTrack = MutableStateFlow(false)
    val playbackErrors = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val audioSessionId = MutableStateFlow(0)
    val activeEqCapabilities = MutableStateFlow(audioEffects.lastState)
}

class AuralApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
