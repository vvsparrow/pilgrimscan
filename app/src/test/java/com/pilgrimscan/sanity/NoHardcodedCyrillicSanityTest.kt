package com.pilgrimscan.sanity

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NoHardcodedCyrillicSanityTest {
    private val cyrillicPattern = "[\\u0400-\\u04FF]".toRegex()

    @Test
    fun testNoCyrillicInKotlinSourceFiles() {
        val rootDir = if (File("src/main/java").exists()) File("src/main/java") else File("app/src/main/java")
        assertTrue(rootDir.exists())

        val violations = mutableListOf<String>()

        rootDir
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val lines = file.readLines()
                lines.forEachIndexed { index, line ->
                    if (cyrillicPattern.containsMatchIn(line)) {
                        violations.add("${file.name}:${index + 1} -> ${line.trim()}")
                    }
                }
            }

        assertTrue(
            "Hardcoded Cyrillic detected in Kotlin source code:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }
}
