package com.pilgrimscan.feat.export

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ReportStringsParityTest {

    @Test
    fun givenXmlResources_whenChecked_thenAllReportKeysExistInBothLocales() {
        val enKeys = extractStringKeys("values/strings.xml")
        val ruKeys = extractStringKeys("values-ru/strings.xml")

        val reportKeys = enKeys.filter { it.startsWith("report_") || it.startsWith("export_") }
        assertTrue("Report keys must not be empty", reportKeys.isNotEmpty())

        val missingInRu = reportKeys.filter { it !in ruKeys }
        assertTrue("Keys missing in values-ru/strings.xml: $missingInRu", missingInRu.isEmpty())

        val missingInEn = ruKeys.filter { (it.startsWith("report_") || it.startsWith("export_")) && it !in enKeys }
        assertTrue("Keys missing in values/strings.xml: $missingInEn", missingInEn.isEmpty())
    }

    private fun extractStringKeys(relativeSubPath: String): Set<String> {
        val baseDir = if (File("src/main/res").exists()) File("src/main/res") else File("app/src/main/res")
        val file = File(baseDir, relativeSubPath)
        assertTrue("XML resource file not found at ${file.absolutePath}", file.exists())
        val db = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val doc = db.parse(file)
        val stringNodes = doc.getElementsByTagName("string")
        val keys = mutableSetOf<String>()
        for (i in 0 until stringNodes.length) {
            val item = stringNodes.item(i)
            val name = item.attributes.getNamedItem("name")?.nodeValue
            if (name != null) keys.add(name)
        }
        return keys
    }
}
