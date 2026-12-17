package com.musix.app

import com.google.common.truth.Truth.assertThat
import com.musix.app.data.remote.AppUpdateChecker
import com.musix.app.data.remote.UpdateCheckResult
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun parseUpdateResponse_returnsOptionalUpdate_whenLatestGreaterThanCurrent() {
        val checker = AppUpdateChecker(currentVersionCode = 1)
        val json = """
            {
              "latestVersionCode": 2,
              "latestVersionName": "1.0.1",
              "minSupportedVersionCode": 1,
              "downloadUrl": "https://example.com/musix-1.0.1.apk",
              "releaseNotes": "Faster book search"
            }
        """.trimIndent()

        val result = checker.parseUpdateResponse(json)
        assertThat(result).isInstanceOf(UpdateCheckResult.UpdateAvailable::class.java)
        val available = result as UpdateCheckResult.UpdateAvailable
        assertThat(available.isForced).isFalse()
        assertThat(available.info.latestVersionName).isEqualTo("1.0.1")
        assertThat(available.info.downloadUrl).isEqualTo("https://example.com/musix-1.0.1.apk")
        assertThat(available.info.releaseNotes).isEqualTo("Faster book search")
    }

    @Test
    fun parseUpdateResponse_returnsForcedUpdate_whenMinSupportedGreaterThanCurrent() {
        val checker = AppUpdateChecker(currentVersionCode = 1)
        val json = """
            {
              "latestVersionCode": 3,
              "latestVersionName": "1.1.0",
              "minSupportedVersionCode": 2,
              "downloadUrl": "https://example.com/musix-1.1.0.apk"
            }
        """.trimIndent()

        val result = checker.parseUpdateResponse(json)
        assertThat(result).isInstanceOf(UpdateCheckResult.UpdateAvailable::class.java)
        val available = result as UpdateCheckResult.UpdateAvailable
        assertThat(available.isForced).isTrue()
        assertThat(available.info.latestVersionName).isEqualTo("1.1.0")
    }

    @Test
    fun parseUpdateResponse_returnsUpToDate_whenCurrentMatchesOrUrlNotHttps() {
        val checker = AppUpdateChecker(currentVersionCode = 2)
        val upToDateJson = """
            {
              "latestVersionCode": 2,
              "minSupportedVersionCode": 2,
              "downloadUrl": "https://example.com/musix.apk"
            }
        """.trimIndent()
        assertThat(checker.parseUpdateResponse(upToDateJson)).isEqualTo(UpdateCheckResult.UpToDate)

        val insecureUrlJson = """
            {
              "latestVersionCode": 5,
              "minSupportedVersionCode": 4,
              "downloadUrl": "http://example.com/musix.apk"
            }
        """.trimIndent()
        assertThat(checker.parseUpdateResponse(insecureUrlJson)).isEqualTo(UpdateCheckResult.UpToDate)
    }
}
