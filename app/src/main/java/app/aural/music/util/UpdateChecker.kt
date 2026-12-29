package app.aural.music.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

object AuralLinks {
    const val DEV_HANDLE = "@rachitsharma029"
    const val GITHUB_REPO_URL = "https://github.com/rachitsharma029/Aural"
    const val RELEASES_URL = "https://github.com/rachitsharma029/Aural/releases/latest"
    const val LATEST_API_URL = "https://api.github.com/repos/rachitsharma029/Aural/releases/latest"
    const val INSTAGRAM_URL = "https://instagram.com/rachitsharma029"
    const val BUY_ME_A_CHAI_URL = "https://buymeachai.ezee.li/rachitsharma029"
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseName: String,
        val notes: String,
        val downloadUrl: String,
        val releaseUrl: String
    ) : UpdateCheckResult

    data class UpToDate(val currentVersion: String) : UpdateCheckResult

    data class Error(val message: String, val releaseUrl: String = AuralLinks.RELEASES_URL) : UpdateCheckResult
}

object UpdateChecker {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(AuralLinks.LATEST_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Aural-Android/$currentVersion")
                }

                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error(
                        message = if (code == 404) "No releases published yet." else "Server returned HTTP $code."
                    )
                }

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                parseLatestReleaseResponse(body, currentVersion)
            } catch (e: Exception) {
                UpdateCheckResult.Error(
                    message = "Couldn't check for updates. Check your internet connection."
                )
            } finally {
                conn?.disconnect()
            }
        }

    internal fun parseLatestReleaseResponse(rawJson: String, currentVersion: String): UpdateCheckResult {
        return try {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val tagName = root["tag_name"]?.jsonPrimitive?.content.orEmpty()
            val releaseName = root["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: tagName
            val releaseNotes = root["body"]?.jsonPrimitive?.content.orEmpty().trim()
            val htmlUrl = root["html_url"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                ?: AuralLinks.RELEASES_URL

            val apkAssetUrl = root["assets"]?.jsonArray
                ?.mapNotNull { it.jsonObject["browser_download_url"]?.jsonPrimitive?.content }
                ?.firstOrNull { it.endsWith(".apk", ignoreCase = true) }

            val normalizedLatest = normalizeVersion(tagName)
            val normalizedCurrent = normalizeVersion(currentVersion)

            if (normalizedLatest.isNotBlank() && isNewerVersion(normalizedLatest, normalizedCurrent)) {
                UpdateCheckResult.UpdateAvailable(
                    currentVersion = normalizedCurrent.ifBlank { currentVersion },
                    latestVersion = normalizedLatest,
                    releaseName = releaseName,
                    notes = releaseNotes,
                    downloadUrl = apkAssetUrl ?: htmlUrl,
                    releaseUrl = htmlUrl
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion = normalizedCurrent.ifBlank { currentVersion })
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Unexpected response from GitHub releases.")
        }
    }

    internal fun normalizeVersion(version: String): String {
        return version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    internal fun isNewerVersion(candidate: String, current: String): Boolean {
        val cParts = normalizeVersion(candidate).split(".").map { it.toIntOrNull() ?: 0 }
        val curParts = normalizeVersion(current).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
