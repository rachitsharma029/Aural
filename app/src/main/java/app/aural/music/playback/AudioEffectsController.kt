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
 * Manages hardware/platform AudioFX lazily:
 * Only attaches effects to ExoPlayer's audio session when explicitly enabled,
 * so default playback stays direct and never gets silenced by OEM audio HAL quirks.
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

    var lastState: EqState = EqState(
        hwEqSupported = true,
        tenBandSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
        bassSupported = true,
        virtualizerSupported = true
    )
        private set

    fun attachToSession(audioSessionId: Int, state: EqState, normalizeEnabled: Boolean, replayGainDb: Float?) {
        if (audioSessionId <= 0) return
        if (sessionId != audioSessionId) {
            release()
            sessionId = audioSessionId
        }
        applyState(state, normalizeEnabled, replayGainDb)
    }

    private fun ensureEqEffects(audioSessionId: Int, useTenBands: Boolean) {
        if (audioSessionId <= 0) return
        if (useTenBands && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (dynamicsProcessing == null) {
                dynamicsProcessing = runCatching {
                    val config = DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        1,
                        true, 10,
                        false, 0,
                        false, 0,
                        true
                    ).build()
                    DynamicsProcessing(0, audioSessionId, config)
                }.getOrNull()
            }
        } else if (equalizer == null) {
            equalizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        }
        if (bassBoost == null) {
            bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        }
        if (virtualizer == null) {
            virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
        }
    }

    private fun releaseEqEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { dynamicsProcessing?.release() }
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        dynamicsProcessing = null
    }

    fun inspectCapabilities(base: EqState): EqState {
        val eq = equalizer
        val range = runCatching { eq?.bandLevelRange }.getOrNull()
        val bands = runCatching { eq?.numberOfBands?.toInt() }.getOrNull() ?: 5
        return base.copy(
            hwEqSupported = true,
            hwEqBandCount = bands,
            hwMinLevelMb = range?.getOrNull(0)?.toInt() ?: -1500,
            hwMaxLevelMb = range?.getOrNull(1)?.toInt() ?: 1500,
            tenBandSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
            bassSupported = bassBoost?.strengthSupported ?: true,
            virtualizerSupported = virtualizer?.strengthSupported ?: true
        )
    }

    fun applyState(state: EqState, normalizeEnabled: Boolean, replayGainDb: Float?) {
        if (!state.enabled) {
            releaseEqEffects()
        } else if (sessionId > 0) {
            ensureEqEffects(sessionId, state.useTenBands)
            val dpInstance = dynamicsProcessing
            val use10 = state.useTenBands && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dpInstance != null

            if (use10 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { equalizer?.enabled = false }
                runCatching {
                    dpInstance.enabled = true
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
                        eq.enabled = true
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

            runCatching {
                bassBoost?.let { bb ->
                    bb.enabled = state.bassBoostStrength > 0
                    if (bb.strengthSupported) {
                        bb.setStrength(state.bassBoostStrength.coerceIn(0, 1000).toShort())
                    }
                }
            }

            runCatching {
                virtualizer?.let { virt ->
                    virt.enabled = state.virtualizerEnabled && state.virtualizerStrength > 0
                    if (virt.strengthSupported) {
                        virt.setStrength(state.virtualizerStrength.coerceIn(0, 1000).toShort())
                    }
                }
            }
        }

        // LoudnessEnhancer attached strictly when normalization is enabled
        if (!normalizeEnabled) {
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
        } else if (sessionId > 0) {
            if (loudnessEnhancer == null) {
                loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
            }
            runCatching {
                loudnessEnhancer?.let { le ->
                    le.enabled = true
                    val gainDb = replayGainDb?.coerceIn(-12f, 8f) ?: 2.5f
                    le.setTargetGain((gainDb * 100f).roundToInt())
                }
            }
        }

        lastState = inspectCapabilities(state)
    }

    fun release() {
        releaseEqEffects()
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        sessionId = 0
    }
}
