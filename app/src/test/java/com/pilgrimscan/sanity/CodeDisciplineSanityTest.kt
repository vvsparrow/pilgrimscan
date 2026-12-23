package com.pilgrimscan.sanity

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CodeDisciplineSanityTest {
    private val wildcardImportPattern = "^import .*\\.\\*$".toRegex()
    private val legacyColors =
        listOf(
            "ObsidianBackground",
            "CardSurface",
            "CardBorder",
            "PilgrimEmerald",
            "InputBackground",
            "TextPrimary",
            "TextSecondary",
            "ErrorCrimson",
            "WarningAmber",
        )

    @Test
    fun testFileLineCountAndNoWildcardsAcrossSources() {
        val mainDir = resolveDir("src/main/java", "app/src/main/java")
        val testDir = resolveDir("src/test/java", "app/src/test/java")
        val violations = mutableListOf<String>()

        listOf(mainDir, testDir).forEach { root ->
            root
                .walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { file ->
                    val lines = file.readLines()
                    if (lines.size > 180) {
                        violations.add("${file.name}: ${lines.size} lines (> 180)")
                    }
                    lines.forEachIndexed { idx, line ->
                        if (wildcardImportPattern.matches(line.trim())) {
                            violations.add("${file.name}:${idx + 1} wildcard import: ${line.trim()}")
                        }
                        if (file.name != "CodeDisciplineSanityTest.kt") {
                            legacyColors.forEach { legacy ->
                                if (Regex("\\b$legacy\\b").containsMatchIn(line)) {
                                    violations.add("${file.name}:${idx + 1} legacy color: $legacy")
                                }
                            }
                        }
                    }
                }
        }

        assertTrue("Code discipline violations:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun testZeroCommentsInMainKotlinSources() {
        val mainDir = resolveDir("src/main/java", "app/src/main/java")
        val violations = mutableListOf<String>()

        mainDir
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                findCommentLines(file.readText()).forEach { lineNumber ->
                    violations.add("${file.name}:$lineNumber comment detected")
                }
            }

        assertTrue("Comments found in main Kotlin sources:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    private fun findCommentLines(source: String): List<Int> {
        val linesWithComments = mutableListOf<Int>()
        var i = 0
        var line = 1
        var inLineString = false
        var inRawString = false
        var inChar = false

        while (i < source.length) {
            val c = source[i]
            if (c == '\n') {
                line++
                i++
                continue
            }
            when {
                inRawString -> {
                    if (source.startsWith("\"\"\"", i)) {
                        inRawString = false
                        i += 3
                    } else {
                        i++
                    }
                }
                inLineString -> {
                    if (c == '\\' && i + 1 < source.length) {
                        i += 2
                    } else if (c == '"') {
                        inLineString = false
                        i++
                    } else {
                        i++
                    }
                }
                inChar -> {
                    if (c == '\\' && i + 1 < source.length) {
                        i += 2
                    } else if (c == '\'') {
                        inChar = false
                        i++
                    } else {
                        i++
                    }
                }
                source.startsWith("\"\"\"", i) -> {
                    inRawString = true
                    i += 3
                }
                c == '"' -> {
                    inLineString = true
                    i++
                }
                c == '\'' -> {
                    inChar = true
                    i++
                }
                source.startsWith("//", i) -> {
                    linesWithComments.add(line)
                    while (i < source.length && source[i] != '\n') i++
                }
                source.startsWith("/*", i) -> {
                    linesWithComments.add(line)
                    i += 2
                    while (i < source.length && !source.startsWith("*/", i)) {
                        if (source[i] == '\n') line++
                        i++
                    }
                    i = (i + 2).coerceAtMost(source.length)
                }
                else -> i++
            }
        }
        return linesWithComments
    }

    private fun resolveDir(localPath: String, rootPath: String): File {
        val local = File(localPath)
        val target = if (local.exists()) local else File(rootPath)
        assertTrue("Missing directory: $rootPath", target.exists())
        return target
    }
}
