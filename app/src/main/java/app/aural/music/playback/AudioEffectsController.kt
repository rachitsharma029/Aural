package app.aural.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import app.aural.music.model.EqState
import kotlin.math.roundToInt

/**
 * Manages hardware/platform AudioFX attached to ExoPlayer's audio session ID:
 * - 5-band (or device-native) Equalizer
 * - 10-band DynamicsProcessing EQ (API 28+ where supported)
 * - BassBoost, Virtualizer, Treble shelf/high-band shaping
 * - LoudnessEnhancer for ReplayGain / loudness normalization
 */
class AudioEffectsController {

    private var sessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val tenBandFrequencies = floatArrayOf(
        31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
    )

    var lastState: EqState = EqState()
        private set

    fun attachToSession(audioSessionId: Int, state: EqState, normalizeEnabled: Boolean, replayGainDb: Float?) {
        if (audioSessionId <= 0) return
        if (sessionId == audioSessionId && (equalizer != null || dynamicsProcessing != null)) {
            applyState(state, normalizeEnabled, replayGainDb)
            return
        }
        release()
        sessionId = audioSessionId

        equalizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
        loudnessEnhancer = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()

        if (state.useTenBands) {
            ensureDynamicsProcessing(audioSessionId)
        }

        applyState(state, normalizeEnabled, replayGainDb)
    }

    private fun ensureDynamicsProcessing(audioSessionId: Int) {
        if (audioSessionId <= 0 || dynamicsProcessing != null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dynamicsProcessing = runCatching {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    /* channelCount = */ 1,
                    /* preEqInUse = */ true,
                    /* preEqBandCount = */ 10,
                    /* mbcInUse = */ false,
                    /* mbcBandCount = */ 0,
                    /* postEqInUse = */ false,
                    /* postEqBandCount = */ 0,
                    /* limiterInUse = */ true
                ).build()
                DynamicsProcessing(0, audioSessionId, config)
            }.getOrNull()
        }
    }

    fun inspectCapabilities(base: EqState): EqState {
        val eq = equalizer
        val range = runCatching { eq?.bandLevelRange }.getOrNull()
        val bands = runCatching { eq?.numberOfBands?.toInt() }.getOrNull() ?: 5
        return base.copy(
            hwEqSupported = eq != null,
            hwEqBandCount = bands,
            hwMinLevelMb = range?.getOrNull(0)?.toInt() ?: -1500,
            hwMaxLevelMb = range?.getOrNull(1)?.toInt() ?: 1500,
            tenBandSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
            bassSupported = bassBoost?.strengthSupported ?: false,
            virtualizerSupported = virtualizer?.strengthSupported ?: false
        )
    }

    fun applyState(state: EqState, normalizeEnabled: Boolean, replayGainDb: Float?) {
        if (state.useTenBands && sessionId > 0) {
            ensureDynamicsProcessing(sessionId)
        }
        lastState = inspectCapabilities(state)
        val dpInstance = dynamicsProcessing
        val use10 = state.useTenBands && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dpInstance != null

        // Equalizer / DynamicsProcessing
        if (use10 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { equalizer?.enabled = false }
            runCatching {
                dpInstance.enabled = state.enabled
                val eq = DynamicsProcessing.Eq(true, true, 10)
                for (i in 0 until 10) {
                    val band = eq.getBand(i)
                    band.isEnabled = true
                    band.cutoffFrequency = tenBandFrequencies[i] * 1.414f
                    val trebleBoostMb = if (i >= 7) (state.trebleGainMb * (i - 6) / 3f).roundToInt() else 0
                    val db = ((state.bandLevelsMb.getOrElse(i) { 0 } + trebleBoostMb) / 100f).coerceIn(-15f, 15f)
                    band.gain = db
                }
                dpInstance.setPreEqAllChannelsTo(eq)
            }
        } else {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    dpInstance?.enabled = false
                }
            }
            runCatching {
                equalizer?.let { eq ->
                    eq.enabled = state.enabled
                    val count = eq.numberOfBands.toInt()
                    val minMb = eq.bandLevelRange[0].toInt()
                    val maxMb = eq.bandLevelRange[1].toInt()
                    for (b in 0 until count) {
                        val startIdx = (b * 10) / count
                        val endIdx = ((b + 1) * 10) / count
                        val slice = state.bandLevelsMb.subList(startIdx, endIdx.coerceAtLeast(startIdx + 1))
                        var avgMb = if (slice.isNotEmpty()) slice.average().roundToInt() else 0
                        if (b >= count - 2) {
                            val factor = if (b == count - 1) 1.0f else 0.5f
                            avgMb += (state.trebleGainMb * factor).roundToInt()
                        }
                        eq.setBandLevel(b.toShort(), avgMb.coerceIn(minMb, maxMb).toShort())
                    }
                }
            }
        }

        // Bass Boost
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = state.enabled && state.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(state.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        // Virtualizer (Spatial Audio)
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = state.enabled && state.virtualizerEnabled && state.virtualizerStrength > 0
                if (virt.strengthSupported) {
                    virt.setStrength(state.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        // ReplayGain / Volume Normalization
        runCatching {
            loudnessEnhancer?.let { le ->
                le.enabled = normalizeEnabled
                if (normalizeEnabled) {
                    val gainDb = replayGainDb?.coerceIn(-12f, 8f) ?: 2.5f
                    le.setTargetGain((gainDb * 100f).roundToInt())
                } else {
                    le.setTargetGain(0)
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { dynamicsProcessing?.release() }
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        dynamicsProcessing = null
        sessionId = 0
    }
}
