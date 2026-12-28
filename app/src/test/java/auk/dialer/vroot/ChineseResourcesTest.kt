package auk.dialer.vroot

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class ChineseResourcesTest {
    private val placeholder = Regex("""%(?:\d+\$)?[\d.]*[A-Za-z%]|\\n""")

    private fun resources(folder: String, file: String): Map<String, Element> {
        val factory = DocumentBuilderFactory.newInstance()
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        val root = factory.newDocumentBuilder().parse(File("src/main/res/$folder/$file")).documentElement
        return (0 until root.childNodes.length)
            .mapNotNull { root.childNodes.item(it) as? Element }
            .filter { it.getAttribute("translatable") != "false" }
            .associateBy { it.getAttribute("name") }
    }

    // Chinese only uses the plural category "other". Array order matters for the colour picker.
    private fun texts(element: Element): List<String> {
        if (element.tagName == "string") return listOf(element.textContent)
        val items = element.getElementsByTagName("item")
        return (0 until items.length).map { items.item(it) as Element }
            .filter { element.tagName != "plurals" || it.getAttribute("quantity") == "other" }
            .map { it.textContent }
    }

    @Test fun simplifiedChinese() = verifyLanguage("values-zh-rCN")
    @Test fun traditionalChinese() = verifyLanguage("values-b+zh+Hant")

    private fun verifyLanguage(folder: String) {
        for (file in listOf("strings.xml", "strings_debug.xml")) {
            val original = resources("values", file)
            val chinese = resources(folder, file)
            assertEquals(file, original.keys, chinese.keys)
            for ((name, source) in original) {
                val translated = chinese.getValue(name)
                assertEquals(name, source.tagName, translated.tagName)
                val values = texts(translated)
                assertTrue(name, values.isNotEmpty() && values.none { it.isBlank() })
                fun arguments(text: String) = placeholder.findAll(text).map { it.value }.sorted().toList()
                assertEquals(name, texts(source).map(::arguments), values.map(::arguments))
            }
        }
    }
}
