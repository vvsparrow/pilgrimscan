package com.pilgrimscan.sanity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReleaseProGuardContractTest {
    @Test
    fun testProGuardRulesFollowMinimalKeepContract() {
        val proguardFile = resolveFile("proguard-rules.pro", "app/proguard-rules.pro")
        val content = proguardFile.readText()
        val lines = proguardFile.readLines()

        assertFalse("Dead package rule found", content.contains("ru.pilgrimcloud.scan"))
        assertFalse("Blanket Media3 wildcard rule found", content.contains("androidx.media3.exoplayer.rtsp.** { *; }"))
        assertFalse("Blanket Media3 core wildcard rule found", content.contains("androidx.media3.exoplayer.** { *; }"))
        assertFalse("Blanket discovery model keep found", content.contains("feat.discovery.model.** { *; }"))
        assertFalse("Blanket provision model keep found", content.contains("feat.provision.model.** { *; }"))
        assertFalse("Blanket cloud model keep found", content.contains("feat.cloud.model.** { *; }"))
        assertTrue("Missing android.util.Log stripping rule", content.contains("-assumenosideeffects class android.util.Log"))
        assertTrue("Comments not allowed in proguard-rules.pro", lines.none { it.trimStart().startsWith("#") })
    }

    @Test
    fun testBuildGradleReleaseHardeningContract() {
        val gradleFile = resolveFile("build.gradle.kts", "app/build.gradle.kts")
        val content = gradleFile.readText()

        assertTrue("dependenciesInfo.includeInApk must be false", content.contains("includeInApk = false"))
        assertTrue("dependenciesInfo.includeInBundle must be false", content.contains("includeInBundle = false"))
        assertTrue("isMinifyEnabled must be true", content.contains("isMinifyEnabled = true"))
        assertTrue("isShrinkResources must be true", content.contains("isShrinkResources = true"))
        assertTrue(
            "logging-interceptor must be isolated to debugImplementation",
            content.contains("debugImplementation(\"com.squareup.okhttp3:logging-interceptor:"),
        )
        assertFalse(
            "logging-interceptor must not be in release implementation",
            content.contains("implementation(\"com.squareup.okhttp3:logging-interceptor:"),
        )
    }

    private fun resolveFile(localPath: String, rootPath: String): File {
        val local = File(localPath)
        val target = if (local.exists()) local else File(rootPath)
        assertTrue("Missing file: $rootPath", target.exists())
        return target
    }
}
