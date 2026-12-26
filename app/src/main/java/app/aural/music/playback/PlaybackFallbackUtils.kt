package app.aural.music.playback

enum class PlaybackSourceStage {
    PRIMARY_URI,
    MEDIASTORE_EXTERNAL_URI,
    FILE_URI,
    MEDIA_PLAYER_FALLBACK,
    EXHAUSTED
}

/**
 * Pure state-transition helper deciding the next playback fallback source
 * when ExoPlayer fails or stalls on a track. Prevents infinite retry loops.
 */
object PlaybackFallbackUtils {

    fun nextStage(
        current: PlaybackSourceStage,
        hasMediaStoreId: Boolean,
        mediaStoreUriDiffers: Boolean,
        hasReadableFilePath: Boolean
    ): PlaybackSourceStage {
        return when (current) {
            PlaybackSourceStage.PRIMARY_URI -> when {
                hasMediaStoreId && mediaStoreUriDiffers -> PlaybackSourceStage.MEDIASTORE_EXTERNAL_URI
                hasReadableFilePath -> PlaybackSourceStage.FILE_URI
                else -> PlaybackSourceStage.MEDIA_PLAYER_FALLBACK
            }
            PlaybackSourceStage.MEDIASTORE_EXTERNAL_URI -> when {
                hasReadableFilePath -> PlaybackSourceStage.FILE_URI
                else -> PlaybackSourceStage.MEDIA_PLAYER_FALLBACK
            }
            PlaybackSourceStage.FILE_URI -> PlaybackSourceStage.MEDIA_PLAYER_FALLBACK
            PlaybackSourceStage.MEDIA_PLAYER_FALLBACK -> PlaybackSourceStage.EXHAUSTED
            PlaybackSourceStage.EXHAUSTED -> PlaybackSourceStage.EXHAUSTED
        }
    }

    fun formatDiagnostic(
        engine: String,
        stateLabel: String,
        playWhenReady: Boolean,
        suppressionReason: Int,
        errorDetail: String? = null,
        format: String? = null
    ): String {
        val parts = mutableListOf<String>()
        parts.add(engine)
        parts.add(stateLabel)
        if (!playWhenReady) parts.add("pwr=false")
        if (suppressionReason != 0) parts.add("sup=$suppressionReason")
        if (!format.isNullOrBlank()) parts.add(format)
        if (!errorDetail.isNullOrBlank()) parts.add(errorDetail)
        return parts.joinToString(" · ")
    }

    fun exoStateLabel(state: Int): String = when (state) {
        1 -> "IDLE"
        2 -> "BUFFERING"
        3 -> "READY"
        4 -> "ENDED"
        else -> "STATE_$state"
    }
}
