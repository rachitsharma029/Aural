package app.aural.music.lyrics

import app.aural.music.model.LyricsLine
import java.io.File
import java.util.Locale

object LrcParser {

    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val metadataTagRegex = Regex("""^\[[a-zA-Z]{2,}:.*]$""")

    /**
     * Parses synchronized LRC text into sorted [LyricsLine] entries.
     * Supports multiple timestamps per line, e.g. `[00:12.00][01:05.50]Chorus line`.
     */
    fun parseSynced(raw: String): List<LyricsLine> {
        if (raw.isBlank()) return emptyList()
        val result = mutableListOf<LyricsLine>()
        for (rawLine in raw.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val matches = timestampRegex.findAll(line).toList()
            if (matches.isEmpty()) {
                if (metadataTagRegex.matches(line)) continue
                continue
            }
            val text = line.substring(matches.last().range.last + 1).trim()
            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: continue
                val seconds = match.groupValues[2].toLongOrNull() ?: continue
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = (minutes * 60_000L) + (seconds * 1_000L) + millis
                result.add(LyricsLine(timeMs = totalMs, text = text.ifEmpty { "♪" }))
            }
        }
        return result.sortedBy { it.timeMs }
    }

    fun isSyncedLrc(raw: String): Boolean {
        return raw.lineSequence().any { timestampRegex.containsMatchIn(it) }
    }

    fun parsePlain(raw: String): List<LyricsLine> {
        return raw.lineSequence()
            .map { it.trim() }
            .filter { !metadataTagRegex.matches(it) }
            .map { LyricsLine(timeMs = -1L, text = it) }
            .toList()
    }

    fun findActiveLineIndex(lines: List<LyricsLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    fun formatTimestamp(timeMs: Long): String {
        val safe = timeMs.coerceAtLeast(0L)
        val minutes = safe / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val centis = (safe % 1_000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, centis)
    }

    fun findSiblingLrcFile(audioFilePath: String): File? {
        if (audioFilePath.isBlank()) return null
        val audioFile = File(audioFilePath)
        val parent = audioFile.parentFile ?: return null
        val baseName = audioFile.nameWithoutExtension
        val candidates = listOf(
            File(parent, "$baseName.lrc"),
            File(parent, "$baseName.LRC"),
            File(parent, "Lyrics/$baseName.lrc")
        )
        return candidates.firstOrNull { it.exists() && it.isFile && it.canRead() }
    }
}
