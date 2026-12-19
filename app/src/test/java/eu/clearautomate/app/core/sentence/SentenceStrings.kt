package eu.clearautomate.app.core.sentence

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** The app's sentence strings, read from the resource files. Plurals appear as "name#one" and "name#other". */
class SentenceStrings(folder: String) {
    val all: Map<String, String> = buildMap {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/$folder/strings.xml")).documentElement
        for (element in root.children()) {
            val name = element.getAttribute("name")
            if (!name.startsWith("sentence_")) continue
            if (element.tagName == "plurals") {
                for (item in element.children()) put("$name#${item.getAttribute("quantity")}", item.textContent)
            } else {
                put(name, element.textContent.removeSurrounding("\""))
            }
        }
    }

    operator fun get(name: String) = all.getValue(name)

    fun count(name: String, n: Int) = this[if (n == 1) "$name#one" else "$name#other"]

    val connectors = Connectors(
        sentence = this["sentence_full"],
        sentenceWithIf = this["sentence_full_if"],
        sentenceWithOrIf = this["sentence_full_or_if"],
        or = this["sentence_or"],
        and = this["sentence_and"],
        comma = this["sentence_comma"],
        more = { phraseText(count("sentence_more", it), it) },
    )

    private fun Element.children() = (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }
}
