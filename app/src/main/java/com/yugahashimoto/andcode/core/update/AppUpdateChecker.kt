package com.yugahashimoto.andcode.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionName: String,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

/**
 * Checks GitHub Releases for a newer MAHDI CODE build off the main thread with bounded timeouts.
 * Never throws on network or parse errors so app startup stays instant and crash-free.
 */
object AppUpdateChecker {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/zxcvbnm0099/and-code-mahdi/releases/latest"
    const val PERMANENT_DOWNLOAD_URL = "https://github.com/zxcvbnm0099/and-code-mahdi/releases/latest/download/code-mahdi.apk"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private val VERSION_REGEX = Regex("""v?(\d+)\.(\d+)\.(\d+)""")
    private val _manualCheckRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val manualCheckRequests: SharedFlow<Unit> = _manualCheckRequests.asSharedFlow()

    fun requestManualCheck() {
        _manualCheckRequests.tryEmit(Unit)
    }

    suspend fun checkForUpdate(currentVersion: String): AppReleaseInfo? =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection =
                    (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "MAHDI-CODE/$currentVersion")
                    }
                try {
                    if (connection.responseCode !in 200..299) return@runCatching null
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val release = parseReleaseJson(body) ?: return@runCatching null
                    if (isNewerVersion(release.versionName, currentVersion)) release else null
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }

    internal fun parseReleaseJson(raw: String): AppReleaseInfo? {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val title = obj.optString("name").orEmpty().trim()
        val tagName = obj.optString("tag_name").orEmpty().trim()
        val version = extractVersion(title) ?: extractVersion(tagName) ?: return null
        val notes = obj.optString("body").orEmpty().trim()
        val assets = obj.optJSONArray("assets")
        val apkAsset =
            assets?.let { list ->
                (0 until list.length())
                    .mapNotNull { idx -> list.optJSONObject(idx) }
                    .firstOrNull { it.optString("name") == "code-mahdi.apk" }
            }
        val downloadUrl = apkAsset?.optString("browser_download_url")?.ifBlank { PERMANENT_DOWNLOAD_URL } ?: PERMANENT_DOWNLOAD_URL
        val sizeBytes = apkAsset?.optLong("size", 0L) ?: 0L
        return AppReleaseInfo(
            versionName = version,
            title = title.ifBlank { "MAHDI CODE v$version" },
            notes = notes,
            downloadUrl = downloadUrl,
            sizeBytes = sizeBytes,
        )
    }

    internal fun extractVersion(text: String): String? {
        val match = VERSION_REGEX.find(text) ?: return null
        val (major, minor, patch) = match.destructured
        return "$major.$minor.$patch"
    }

    internal fun isNewerVersion(
        remoteVersion: String,
        currentVersion: String,
    ): Boolean {
        val remote = parseSemver(remoteVersion) ?: return false
        val current = parseSemver(currentVersion) ?: return false
        for (i in 0..2) {
            if (remote[i] != current[i]) return remote[i] > current[i]
        }
        return false
    }

    private fun parseSemver(version: String): List<Int>? {
        val match = VERSION_REGEX.find(version) ?: return null
        return match.groupValues.drop(1).map { it.toIntOrNull() ?: 0 }
    }
}
