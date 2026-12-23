package com.pilgrimscan.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ResourceStringsContractTest {
    @Test
    fun givenStringResources_whenChecked_thenLauncherAppNameIsPilgrimAndKeysMatch() {
        val enMap = parseStringsXml("values/strings.xml")
        val ruMap = parseStringsXml("values-ru/strings.xml")

        assertEquals("Pilgrim", enMap["app_name"])
        assertEquals("Pilgrim", ruMap["app_name"])

        val missingInRu = enMap.keys.filter { it !in ruMap.keys }
        val missingInEn = ruMap.keys.filter { it !in enMap.keys }
        assertTrue("Missing in RU strings: $missingInRu", missingInRu.isEmpty())
        assertTrue("Missing in EN strings: $missingInEn", missingInEn.isEmpty())

        val bannedTerm = "\u044e\u0441\u0442\u0438\u0440\u043e\u0432\u043a"
        val hasBannedRu = ruMap.values.any { it.lowercase().contains(bannedTerm) }
        val hasBannedEn = enMap.values.any { it.lowercase().contains(bannedTerm) }
        assertFalse("Obsolete terminology remains in RU strings", hasBannedRu)
        assertFalse("Obsolete terminology remains in EN strings", hasBannedEn)
    }

    @Test
    fun givenUiPackage_whenChecked_thenLegacyBottomBarIsRemoved() {
        val uiDir =
            if (File("src/main/java/com/pilgrimscan/ui/components").exists()) {
                File("src/main/java/com/pilgrimscan/ui/components")
            } else {
                File("app/src/main/java/com/pilgrimscan/ui/components")
            }
        assertFalse(File(uiDir, "ScannerBottomBar.kt").exists())
        assertFalse(File(uiDir, "CameraCard.kt").exists())
        assertFalse(File(uiDir, "ScannerDeviceList.kt").exists())
    }

    private fun parseStringsXml(relativeSubPath: String): Map<String, String> {
        val baseDir = if (File("src/main/res").exists()) File("src/main/res") else File("app/src/main/res")
        val file = File(baseDir, relativeSubPath)
        assertTrue("Missing XML resource: ${file.absolutePath}", file.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            val key = node.attributes.getNamedItem("name")?.nodeValue
            if (key != null) {
                map[key] = node.textContent.orEmpty()
            }
        }
        return map
    }
}
