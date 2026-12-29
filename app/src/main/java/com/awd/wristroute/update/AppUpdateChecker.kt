package com.awd.wristroute.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val latestVersion: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val releaseNotes: String = ""
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: ReleaseUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult()
    data object NoReleasePublished : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Lightweight GitHub Releases update checker (zero extra dependencies).
 * Checks `releases/latest` on the official WristRoute repository and compares
 * semantic versions (e.g. `1.0.0` vs `v1.0.1`).
 */
object AppUpdateChecker {

    const val GITHUB_OWNER = "putuwahyu29"
    const val GITHUB_REPO = "wristroute"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val HOMEPAGE_URL = "https://huawrist.biz.id"
    const val AUTO_CHECK_INTERVAL_MS = 12L * 60 * 60 * 1000
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    private const val TIMEOUT_MS = 10_000

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val conn = (URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "WristRoute/$currentVersion (Android App)")
                }
                try {
                    val code = conn.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                        return@withContext UpdateCheckResult.NoReleasePublished
                    }
                    if (code !in 200..299) {
                        return@withContext UpdateCheckResult.Error("HTTP $code")
                    }
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseReleaseJson(body, currentVersion)
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.message ?: "Network error")
            }
        }

    internal fun parseReleaseJson(jsonBody: String, currentVersion: String): UpdateCheckResult {
        return runCatching {
            val obj = JSONObject(jsonBody)
            val tagName = obj.optString("tag_name", "").trim()
            if (tagName.isEmpty()) return UpdateCheckResult.NoReleasePublished

            val latestClean = normalizeVersion(tagName)
            val htmlUrl = obj.optString("html_url", GITHUB_RELEASES_URL).ifBlank { GITHUB_RELEASES_URL }
            val notes = obj.optString("body", "").trim()

            val assets = obj.optJSONArray("assets")
            var releaseApkUrl: String? = null
            var debugApkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "").lowercase()
                    val url = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                        ?: continue
                    if (!name.endsWith(".apk") || name.contains("wear")) continue
                    if (name.contains("release")) {
                        releaseApkUrl = url
                    } else if (debugApkUrl == null) {
                        debugApkUrl = url
                    }
                }
            }
            val bestApkUrl = releaseApkUrl ?: debugApkUrl

            if (compareSemanticVersions(latestClean, normalizeVersion(currentVersion)) > 0) {
                UpdateCheckResult.UpdateAvailable(
                    ReleaseUpdateInfo(
                        latestVersion = latestClean,
                        releaseUrl = htmlUrl,
                        apkDownloadUrl = bestApkUrl,
                        releaseNotes = notes
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = normalizeVersion(currentVersion),
                    latestVersion = latestClean
                )
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.message ?: "Parse error")
        }
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    /**
     * Compares two semantic version strings (e.g. "1.0.0" vs "1.2.0").
     * Returns positive if [a] > [b], negative if [a] < [b], or 0 if equal.
     */
    fun compareSemanticVersions(a: String, b: String): Int {
        val coreA = normalizeVersion(a).substringBefore('-').substringBefore('+')
        val coreB = normalizeVersion(b).substringBefore('-').substringBefore('+')
        val partsA = coreA.split('.').map { it.toIntOrNull() ?: 0 }
        val partsB = coreB.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size, 3)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        val preA = normalizeVersion(a).substringAfter('-', missingDelimiterValue = "")
        val preB = normalizeVersion(b).substringAfter('-', missingDelimiterValue = "")
        return when {
            preA.isEmpty() && preB.isNotEmpty() -> 1
            preA.isNotEmpty() && preB.isEmpty() -> -1
            else -> preA.compareTo(preB)
        }
    }
}
