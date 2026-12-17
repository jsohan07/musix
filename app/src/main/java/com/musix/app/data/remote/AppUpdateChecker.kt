package com.musix.app.data.remote

import com.musix.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Metadata describing the latest published Musix release from a hosted version.json manifest.
 */
data class AppUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val minSupportedVersionCode: Int,
    val downloadUrl: String,
    val releaseNotes: String
)

sealed class UpdateCheckResult {
    data object UpToDate : UpdateCheckResult()
    data class UpdateAvailable(
        val info: AppUpdateInfo,
        val isForced: Boolean
    ) : UpdateCheckResult()
}

/**
 * Lightweight HTTPS version.json checker for optional or required update prompts
 * when distributing APKs outside Google Play (or pointing to Google Play once published).
 */
open class AppUpdateChecker(
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE
) {
    companion object {
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 10_000
        private const val MAX_REDIRECTS = 3
        private const val USER_AGENT = "MusixAndroid/1.0"
    }

    open suspend fun checkForUpdate(manifestUrl: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val trimmedUrl = manifestUrl.trim()
        if (!trimmedUrl.startsWith("https://")) {
            return@withContext UpdateCheckResult.UpToDate
        }
        val jsonBody = fetchManifest(trimmedUrl)
        parseUpdateResponse(jsonBody)
    }

    internal fun parseUpdateResponse(jsonBody: String): UpdateCheckResult {
        val root = JSONObject(jsonBody)
        val latestVersionCode = root.optInt("latestVersionCode", 0)
        val latestVersionName = root.optString("latestVersionName").trim()
        val minSupportedVersionCode = root.optInt("minSupportedVersionCode", 0)
        val downloadUrl = root.optString("downloadUrl").trim()
        val releaseNotes = root.optString("releaseNotes").trim()

        if (!downloadUrl.startsWith("https://")) {
            return UpdateCheckResult.UpToDate
        }

        val isForced = minSupportedVersionCode > currentVersionCode
        val hasNewerVersion = latestVersionCode > currentVersionCode
        if (!isForced && !hasNewerVersion) {
            return UpdateCheckResult.UpToDate
        }

        val resolvedVersionName = latestVersionName.ifBlank { latestVersionCode.toString() }
        val resolvedNotes = releaseNotes.ifBlank {
            "A newer version of Musix is available."
        }

        return UpdateCheckResult.UpdateAvailable(
            info = AppUpdateInfo(
                latestVersionCode = latestVersionCode,
                latestVersionName = resolvedVersionName,
                minSupportedVersionCode = minSupportedVersionCode,
                downloadUrl = downloadUrl,
                releaseNotes = resolvedNotes
            ),
            isForced = isForced
        )
    }

    private fun fetchManifest(urlString: String): String {
        var currentUrl = urlString
        repeat(MAX_REDIRECTS + 1) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect missing Location header")
                    currentUrl = URL(URL(currentUrl), location).toString()
                } else if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code from update manifest")
                } else {
                    return connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                }
            } finally {
                connection.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects while checking for updates")
    }
}
