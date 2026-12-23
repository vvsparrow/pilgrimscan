package com.pilgrimscan.build

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BinarySizeAssertionTest {
    @Test
    fun testReleaseApkSizeConstraint() {
        val releaseDir =
            if (File("build/outputs/apk/release").exists()) {
                File("build/outputs/apk/release")
            } else {
                File("app/build/outputs/apk/release")
            }

        val apkFile = releaseDir.listFiles()?.firstOrNull { it.extension == "apk" }
        val requireApk = System.getenv("PILGRIM_REQUIRE_RELEASE_APK") == "true"
        if (requireApk) {
            assertNotNull("Release APK missing in ${releaseDir.path}", apkFile)
        }
        if (apkFile != null) {
            val maxBytes = 7_864_320L
            val actualBytes = apkFile.length()
            assertTrue(
                "Release APK size exceeds 7.5 MiB ceiling: $actualBytes bytes",
                actualBytes <= maxBytes,
            )
        }
    }
}
