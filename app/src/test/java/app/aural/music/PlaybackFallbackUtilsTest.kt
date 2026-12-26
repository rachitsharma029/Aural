package app.aural.music

import app.aural.music.playback.PlaybackFallbackUtils
import app.aural.music.playback.PlaybackSourceStage
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackFallbackUtilsTest {

    @Test
    fun `fallback progresses through MediaStore, File, MediaPlayer, and Exhausted without loops`() {
        val s1 = PlaybackFallbackUtils.nextStage(
            current = PlaybackSourceStage.PRIMARY_URI,
            hasMediaStoreId = true,
            mediaStoreUriDiffers = true,
            hasReadableFilePath = true
        )
        assertEquals(PlaybackSourceStage.MEDIASTORE_EXTERNAL_URI, s1)

        val s2 = PlaybackFallbackUtils.nextStage(
            current = s1,
            hasMediaStoreId = true,
            mediaStoreUriDiffers = true,
            hasReadableFilePath = true
        )
        assertEquals(PlaybackSourceStage.FILE_URI, s2)

        val s3 = PlaybackFallbackUtils.nextStage(
            current = s2,
            hasMediaStoreId = true,
            mediaStoreUriDiffers = true,
            hasReadableFilePath = true
        )
        assertEquals(PlaybackSourceStage.MEDIA_PLAYER_FALLBACK, s3)

        val s4 = PlaybackFallbackUtils.nextStage(
            current = s3,
            hasMediaStoreId = true,
            mediaStoreUriDiffers = true,
            hasReadableFilePath = true
        )
        assertEquals(PlaybackSourceStage.EXHAUSTED, s4)

        val s5 = PlaybackFallbackUtils.nextStage(
            current = s4,
            hasMediaStoreId = true,
            mediaStoreUriDiffers = true,
            hasReadableFilePath = true
        )
        assertEquals(PlaybackSourceStage.EXHAUSTED, s5)
    }

    @Test
    fun `fallback skips MediaStore when URI matches and skips missing file`() {
        val s1 = PlaybackFallbackUtils.nextStage(
            current = PlaybackSourceStage.PRIMARY_URI,
            hasMediaStoreId = true,
            mediaStoreUriDiffers = false,
            hasReadableFilePath = false
        )
        assertEquals(PlaybackSourceStage.MEDIA_PLAYER_FALLBACK, s1)
    }

    @Test
    fun `diagnostic formatting includes state, suppression, format, and error`() {
        val diag = PlaybackFallbackUtils.formatDiagnostic(
            engine = "ExoPlayer",
            stateLabel = PlaybackFallbackUtils.exoStateLabel(2),
            playWhenReady = true,
            suppressionReason = 1,
            errorDetail = "stalled at 0ms",
            format = "MP3"
        )
        assertEquals("ExoPlayer · BUFFERING · sup=1 · MP3 · stalled at 0ms", diag)
    }
}
