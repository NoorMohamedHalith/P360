package com.professor360.app

import com.professor360.app.core.update.AppUpdateChecker
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdateManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parsesGithubReleaseManifestAndValidatesTrustedHttpsUrls() {
        val raw = """
            {
              "versionCode": 5,
              "versionName": "1.0.4",
              "packageName": "com.professor360.app",
              "apkUrl": "https://github.com/NoorMohamedHalith/P360/releases/download/v1.0.4/Professor360-v1.0.4.apk",
              "sha256": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
              "fileSize": 2103012,
              "releaseDate": "2026-12-03T17:45:00Z",
              "releaseNotes": "Bug fixes and dark mode contrast updates",
              "mandatory": false
            }
        """.trimIndent()
        val manifest = AppUpdateChecker.parseManifest(raw)
        assertEquals(5, manifest.versionCode)
        assertEquals("1.0.4", manifest.versionName)
        assertEquals("Bug fixes and dark mode contrast updates", manifest.effectiveNotes)

        assertTrue(AppUpdateChecker.isRemoteNewer(manifest, currentVersionCode = 4, expectedPackageName = "com.professor360.app"))
        assertFalse(AppUpdateChecker.isRemoteNewer(manifest, currentVersionCode = 5, expectedPackageName = "com.professor360.app"))
        assertFalse(AppUpdateChecker.isRemoteNewer(manifest.copy(packageName = "com.evil.other"), currentVersionCode = 1))
        assertFalse(AppUpdateChecker.isRemoteNewer(manifest.copy(apkUrl = "http://github.com/NoorMohamedHalith/P360/a.apk"), currentVersionCode = 1))
        assertFalse(AppUpdateChecker.isRemoteNewer(manifest.copy(apkUrl = "https://untrusted.example.com/a.apk"), currentVersionCode = 1))
    }

    @Test
    fun computesAndVerifiesSha256ChecksumAccurately() {
        val sampleFile = tempFolder.newFile("sample.apk")
        sampleFile.writeBytes("PK-test-professor360".toByteArray())
        val actualHash = AppUpdateChecker.computeFileSha256(sampleFile)

        assertEquals(64, actualHash.length)
        assertTrue(AppUpdateChecker.verifySha256(sampleFile, actualHash))
        assertTrue(AppUpdateChecker.verifySha256(sampleFile, actualHash.uppercase()))
        assertFalse(AppUpdateChecker.verifySha256(sampleFile, "0".repeat(64)))
        assertFalse(AppUpdateChecker.verifySha256(sampleFile, "invalid-short-hash"))
    }
}
