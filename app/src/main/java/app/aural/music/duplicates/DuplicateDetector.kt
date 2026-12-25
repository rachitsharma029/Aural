package app.aural.music.duplicates

import app.aural.music.model.DuplicateGroup
import app.aural.music.model.Song
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.math.abs

object DuplicateDetector {

    /**
     * Identifies duplicate audio files using:
     * 1) Fast partial content hash + exact file size (for exact binary copies)
     * 2) Normalized title + artist + duration within 2 seconds (for re-encoded / copied tracks)
     */
    fun detect(songs: List<Song>, computeHashes: Boolean = true): List<DuplicateGroup> {
        if (songs.size < 2) return emptyList()
        val groups = mutableListOf<DuplicateGroup>()
        val assignedSongIds = mutableSetOf<Long>()

        // Pass 1: Same exact file size + partial hash (first 64KB + last 64KB)
        if (computeHashes) {
            val bySize = songs.filter { it.sizeBytes > 0L }.groupBy { it.sizeBytes }.filterValues { it.size > 1 }
            for ((size, candidates) in bySize) {
                val byHash = candidates.groupBy { partialHash(it.filePath, size) }
                for ((hash, matches) in byHash) {
                    if (hash != null && matches.size > 1) {
                        groups.add(
                            DuplicateGroup(
                                key = "hash:$hash:$size",
                                reason = "Exact file match",
                                songs = matches.sortedByDescending { it.bitrateKbps }
                            )
                        )
                        matches.forEach { assignedSongIds.add(it.id) }
                    }
                }
            }
        }

        // Pass 2: Normalized title + artist + approximate duration (±2000ms)
        val remaining = songs.filter { it.id !in assignedSongIds }
        val byNormalizedTag = remaining.groupBy {
            "${normalize(it.title)}|${normalize(it.artist)}"
        }.filterKeys { !it.startsWith("|") }

        for ((tagKey, candidates) in byNormalizedTag) {
            if (candidates.size < 2) continue
            val clusters = mutableListOf<MutableList<Song>>()
            for (song in candidates.sortedBy { it.durationMs }) {
                val matchingCluster = clusters.firstOrNull { cluster ->
                    abs(cluster.first().durationMs - song.durationMs) <= 2_000L
                }
                if (matchingCluster != null) {
                    matchingCluster.add(song)
                } else {
                    clusters.add(mutableListOf(song))
                }
            }
            for ((index, cluster) in clusters.withIndex()) {
                if (cluster.size > 1) {
                    groups.add(
                        DuplicateGroup(
                            key = "meta:$tagKey:$index",
                            reason = "Same title, artist & duration",
                            songs = cluster.sortedByDescending { it.sizeBytes }
                        )
                    )
                }
            }
        }

        return groups.sortedByDescending { it.songs.size }
    }

    internal fun normalize(value: String): String {
        return value.lowercase()
            .replace(Regex("""\([^)]*\)|\[[^]]*]"""), "")
            .replace(Regex("""[^a-z0-9]"""), "")
            .trim()
    }

    private fun partialHash(path: String, totalSize: Long): String? {
        return try {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return null
            val digest = MessageDigest.getInstance("SHA-256")
            val chunkSize = 65_536
            FileInputStream(file).use { stream ->
                val head = ByteArray(minOf(chunkSize.toLong(), totalSize).toInt())
                val readHead = stream.read(head)
                if (readHead > 0) digest.update(head, 0, readHead)
                if (totalSize > chunkSize * 2L) {
                    stream.channel.position(totalSize - chunkSize)
                    val tail = ByteArray(chunkSize)
                    val readTail = stream.read(tail)
                    if (readTail > 0) digest.update(tail, 0, readTail)
                }
            }
            digest.digest().take(12).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }
}
