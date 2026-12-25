package app.aural.music.util

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaCodecList
import android.os.Build
import app.aural.music.model.AudioDecoderInfo
import java.util.Locale

object Formatters {

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatRemaining(positionMs: Long, durationMs: Long): String {
        val remaining = (durationMs - positionMs).coerceAtLeast(0L)
        return "-${formatDuration(remaining)}"
    }

    fun formatTotalDurationHuman(durationMs: Long): String {
        val totalMinutes = (durationMs / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours >= 24 -> "${hours / 24}d ${hours % 24}h"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (timestampMs <= 0L) return "Never"
        val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60 -> "Just now"
            diffSec < 3600 -> "${diffSec / 60}m ago"
            diffSec < 86_400 -> "${diffSec / 3600}h ago"
            diffSec < 604_800 -> "${diffSec / 86_400}d ago"
            else -> "${diffSec / 604_800}w ago"
        }
    }

    fun formatExtensionLabel(filePath: String, mimeType: String): String {
        val ext = filePath.substringAfterLast('.', "").uppercase(Locale.US)
        return when {
            ext in setOf("MP3", "FLAC", "WAV", "AAC", "OGG", "OPUS", "M4A", "ALAC", "WEBM") -> ext
            mimeType.contains("flac", true) -> "FLAC"
            mimeType.contains("mpeg", true) -> "MP3"
            mimeType.contains("opus", true) -> "OPUS"
            mimeType.contains("ogg", true) || mimeType.contains("vorbis", true) -> "OGG"
            mimeType.contains("wav", true) -> "WAV"
            mimeType.contains("mp4", true) || mimeType.contains("m4a", true) -> "M4A"
            mimeType.contains("aac", true) -> "AAC"
            else -> ext.ifBlank { "AUDIO" }
        }
    }

    fun getActiveAudioOutputName(context: Context): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return "Speaker"
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val priorityTypes = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AudioDeviceInfo.TYPE_BLE_HEADSET)
                add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
            }
            add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            add(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
            add(AudioDeviceInfo.TYPE_WIRED_HEADSET)
            add(AudioDeviceInfo.TYPE_USB_HEADSET)
            add(AudioDeviceInfo.TYPE_USB_DEVICE)
            add(AudioDeviceInfo.TYPE_HDMI)
        }
        for (type in priorityTypes) {
            val match = devices.firstOrNull { it.type == type }
            if (match != null) {
                val productName = match.productName?.toString()?.takeIf { it.isNotBlank() }
                return when (type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> productName ?: "Bluetooth"
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headphones"
                    AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> productName ?: "USB Audio"
                    AudioDeviceInfo.TYPE_HDMI -> "HDMI Audio"
                    else -> productName ?: "Wireless Audio"
                }
            }
        }
        return "Phone Speaker"
    }

    fun listSupportedAudioDecoders(): List<AudioDecoderInfo> {
        val targets = listOf(
            "audio/mpeg" to "MP3",
            "audio/flac" to "FLAC",
            "audio/raw" to "WAV / PCM",
            "audio/mp4a-latm" to "AAC / M4A",
            "audio/vorbis" to "OGG Vorbis",
            "audio/opus" to "Opus"
        )
        val codecs = try {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.filter { !it.isEncoder }
        } catch (_: Exception) {
            emptyList()
        }
        return targets.map { (mime, label) ->
            val match = codecs.firstOrNull { info ->
                info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
            }
            AudioDecoderInfo(
                mimeType = mime,
                label = label,
                supported = match != null,
                decoderName = match?.name ?: "Media3 software / unavailable"
            )
        }
    }
}
