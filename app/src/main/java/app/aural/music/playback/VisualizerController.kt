package app.aural.music.playback

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.ln

data class VisualizerFrame(
    val spectrum: FloatArray = FloatArray(32),
    val waveform: FloatArray = FloatArray(48),
    val isLiveCapture: Boolean = false
)

class VisualizerController(private val context: Context) {

    private var visualizer: Visualizer? = null
    private val _frame = MutableStateFlow(VisualizerFrame())
    val frame: StateFlow<VisualizerFrame> = _frame.asStateFlow()

    private val smoothSpectrum = FloatArray(32)
    private val smoothWave = FloatArray(48)

    fun attach(audioSessionId: Int, active: Boolean) {
        if (!active || audioSessionId <= 0) {
            release()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            release()
            return
        }
        if (visualizer != null) return

        runCatching {
            val sizeRange = Visualizer.getCaptureSizeRange()
            val captureSize = sizeRange[1].coerceAtMost(256).coerceAtLeast(sizeRange[0])
            Visualizer(audioSessionId).apply {
                this.captureSize = captureSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            vis: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null || waveform.isEmpty()) return
                            val step = waveform.size.toFloat() / smoothWave.size
                            for (i in smoothWave.indices) {
                                val sample = ((waveform[(i * step).toInt().coerceIn(waveform.indices)].toInt() and 0xFF) - 128) / 128f
                                smoothWave[i] = smoothWave[i] * 0.45f + sample * 0.55f
                            }
                            _frame.value = VisualizerFrame(
                                spectrum = smoothSpectrum.copyOf(),
                                waveform = smoothWave.copyOf(),
                                isLiveCapture = true
                            )
                        }

                        override fun onFftDataCapture(
                            vis: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || fft.size < 4) return
                            val bins = fft.size / 2
                            val barCount = smoothSpectrum.size
                            for (i in 0 until barCount) {
                                val startBin = ((i.toFloat() / barCount) * (i.toFloat() / barCount) * bins).toInt().coerceIn(1, bins - 1)
                                val endBin = (((i + 1).toFloat() / barCount) * ((i + 1).toFloat() / barCount) * bins).toInt()
                                    .coerceIn(startBin + 1, bins)
                                var maxMag = 0f
                                for (b in startBin until endBin) {
                                    val re = fft[b * 2].toFloat()
                                    val im = fft[b * 2 + 1].toFloat()
                                    val mag = hypot(re, im)
                                    if (mag > maxMag) maxMag = mag
                                }
                                val normalized = (ln(1f + maxMag) / 4.2f).coerceIn(0f, 1f)
                                smoothSpectrum[i] = (smoothSpectrum[i] * 0.58f + normalized * 0.42f).coerceIn(0f, 1f)
                            }
                            _frame.value = VisualizerFrame(
                                spectrum = smoothSpectrum.copyOf(),
                                waveform = smoothWave.copyOf(),
                                isLiveCapture = true
                            )
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    /* waveform = */ true,
                    /* fft = */ true
                )
                enabled = true
            }
        }.onSuccess {
            visualizer = it
        }.onFailure {
            release()
        }
    }

    fun release() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        _frame.value = _frame.value.copy(isLiveCapture = false)
    }
}
