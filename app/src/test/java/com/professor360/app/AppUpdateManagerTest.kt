package com.professor360.app

import com.professor360.app.core.update.AppUpdateChecker
import org.junit.Assert.*
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun parsesGithubVersionManifestAndDetectsNewerBuild() {
        val raw = """
            {
              "versionCode": 3,
              "versionName": "1.0.2",
              "apkUrl": "https://raw.githubusercontent.com/NoorMohamedHalith/P360/main/apk/Professor360-v1.0.0.apk",
              "notes": "Hotfix release",
              "mandatory": false
            }
        """.trimIndent()
        val manifest = AppUpdateChecker.parseManifest(raw)
        assertEquals(3, manifest.versionCode)
        assertEquals("1.0.2", manifest.versionName)
        assertTrue(AppUpdateChecker.isRemoteNewer(manifest, currentVersionCode = 2))
        assertFalse(AppUpdateChecker.isRemoteNewer(manifest, currentVersionCode = 3))
        assertFalse(AppUpdateChecker.isRemoteNewer(manifest.copy(apkUrl = ""), currentVersionCode = 1))
    }
}
