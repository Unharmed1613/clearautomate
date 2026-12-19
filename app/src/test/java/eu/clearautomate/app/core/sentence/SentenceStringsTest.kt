package eu.clearautomate.app.core.sentence

import eu.clearautomate.app.core.model.BlockRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceStringsTest {
    private val languages = mapOf("values" to SentenceStrings("values").all, "values-de" to SentenceStrings("values-de").all)

    /** Variants per block; "" = one phrase for all parameters. */
    private val variants = mapOf(
        "calendar.event" to listOf("before#one", "before#other", "start", "end"),
        "time.daily" to listOf("", "days"),
        "contact.birthday" to listOf(""),
        "bluetooth.device" to listOf("connected", "disconnected"),
        "wifi.network" to listOf("connected", "disconnected"),
        "manual" to listOf(""),
        "if.time" to listOf("", "days", "allday"),
        "if.calendar" to listOf(""),
        "if.location" to listOf("present", "missing"),
        "if.wifi" to listOf("connected", "disconnected"),
        "if.dnd" to listOf("on", "off"),
        "if.media" to listOf("playing", "silent"),
        "dnd.on" to listOf("event_end", "duration#one", "duration#other", "manual"),
        "dnd.off" to listOf(""),
        "app.open" to listOf(""),
        "media.control" to listOf("play", "pause"),
        "notify" to listOf(""),
        "message.prepare" to listOf(""),
        "wait" to listOf("#one", "#other"),
    )

    private val phraseNames = variants.flatMap { (type, names) ->
        names.map { "sentence_" + type.replace('.', '_') + if (it.isEmpty() || it.startsWith("#")) it else "_$it" }
    }

    @Test fun everyBlockTypeHasPhrasesInBothLanguages() {
        assertEquals(BlockRegistry.all.map { it.type }.toSet(), variants.keys)
        for ((language, strings) in languages) {
            assertEquals(language, emptyList<String>(), phraseNames.filter { strings[it].isNullOrBlank() })
        }
    }

    @Test fun everyPhraseHasATappablePart() {
        for ((language, strings) in languages) for (name in phraseNames) {
            assertTrue("$language $name", Regex("""[^{}]*(\{[^{}]+}[^{}]*)+""").matches(strings.getValue(name)))
        }
    }

    @Test fun bothLanguagesHaveTheSameStringsAndArguments() {
        fun arguments(strings: Map<String, String>) =
            strings.mapValues { (_, text) -> Regex("""%\d\\${'$'}[sd]""").findAll(text).map { it.value }.toSet() }
        assertEquals(arguments(languages.getValue("values")), arguments(languages.getValue("values-de")))
    }
}
