package eu.clearautomate.app.core.sentence

import eu.clearautomate.app.core.model.BlockKind
import org.junit.Assert.assertEquals
import org.junit.Test

class SentenceTest {
    private val german = SentenceStrings("values-de")
    private val english = SentenceStrings("values")

    private fun phrases(kind: BlockKind, vararg texts: String) = texts.mapIndexed { index, text -> Phrase(text, kind, index) }
    private fun List<Part>.text() = joinToString("") { it.text }

    private fun example(strings: SentenceStrings, device: String, maxActions: Int = Int.MAX_VALUE) = buildSentence(
        phrases(BlockKind.TRIGGER, phraseText(strings["sentence_bluetooth_device_connected"], device)),
        phrases(BlockKind.CONDITION, strings["sentence_if_media_silent"]),
        phrases(BlockKind.ACTION, phraseText(strings["sentence_app_open"], "Spotify"),
            phraseText(strings.count("sentence_wait", 5), 5), strings["sentence_media_control_play"]),
        strings.connectors, maxActions)

    private fun steps(count: Int, maxActions: Int) = buildSentence(
        phrases(BlockKind.TRIGGER, german["sentence_manual"]), emptyList(),
        phrases(BlockKind.ACTION, *Array(count) { phraseText(german["sentence_app_open"], "App ${it + 1}") }),
        german.connectors, maxActions).text()

    @Test fun germanExample() = assertEquals(
        "Wenn sich Autoradio verbindet und keine Musik läuft, Spotify öffnen, 5 Sekunden warten und Musik abspielen.",
        example(german, "Autoradio").text())

    @Test fun englishExample() = assertEquals(
        "When Car stereo connects and no music is playing, open Spotify, wait 5 seconds and play music.",
        example(english, "Car stereo").text())

    @Test fun tappablePartsPointToTheirBlock() = assertEquals(
        listOf(
            Part("Autoradio", BlockKind.TRIGGER, 0), Part("keine Musik läuft", BlockKind.CONDITION, 0),
            Part("Spotify", BlockKind.ACTION, 0), Part("5 Sekunden", BlockKind.ACTION, 1),
            Part("Musik abspielen", BlockKind.ACTION, 2),
        ),
        example(german, "Autoradio").filter { it.kind != null })

    @Test fun twoTriggersAreJoinedWithOr() {
        val parts = buildSentence(
            phrases(BlockKind.TRIGGER, phraseText(german["sentence_bluetooth_device_connected"], "Autoradio"), german["sentence_manual"]),
            emptyList(), phrases(BlockKind.ACTION, german["sentence_dnd_off"]), german.connectors)
        assertEquals("Wenn sich Autoradio verbindet oder du es von Hand startest, „Nicht stören“ ausschalten.", parts.text())
    }

    @Test fun longMacroEndsWithRemainingSteps() = assertEquals(
        "Wenn du es von Hand startest, App 1 öffnen, App 2 öffnen und 6 weitere Schritte.", steps(8, maxActions = 2))

    @Test fun oneRemainingStepIsSingular() = assertEquals(
        "Wenn du es von Hand startest, App 1 öffnen, App 2 öffnen und 1 weiterer Schritt.", steps(3, maxActions = 2))

    @Test fun atLeastOneActionIsShown() = assertEquals(
        "Wenn du es von Hand startest, App 1 öffnen und 2 weitere Schritte.", steps(3, maxActions = 0))

    @Test fun bracesInADeviceNameStayText() {
        for (name in listOf("Car {2}", "}{", "a\\b", "50 %1\$s")) {
            val parts = example(german, name)
            assertEquals(Part(name, BlockKind.TRIGGER, 0), parts.first { it.kind != null })
            assertEquals(5, parts.count { it.kind != null })
        }
    }

    @Test fun unfinishedMacroHasNoSentence() {
        val trigger = phrases(BlockKind.TRIGGER, german["sentence_manual"])
        val action = phrases(BlockKind.ACTION, german["sentence_dnd_off"])
        assertEquals(emptyList<Part>(), buildSentence(trigger, emptyList(), emptyList(), german.connectors))
        assertEquals(emptyList<Part>(), buildSentence(emptyList(), emptyList(), action, german.connectors))
    }

    @Test fun conditionsOfSeveralTriggersClearlyApplyToAll() {
        fun sentence(strings: SentenceStrings, device: String) = buildSentence(
            phrases(BlockKind.TRIGGER, phraseText(strings["sentence_bluetooth_device_connected"], device), strings["sentence_manual"]),
            phrases(BlockKind.CONDITION, strings["sentence_if_media_silent"]),
            phrases(BlockKind.ACTION, strings["sentence_media_control_play"]), strings.connectors).text()
        assertEquals("Wenn sich Autoradio verbindet oder du es von Hand startest, aber nur wenn keine Musik läuft: Musik abspielen.",
            sentence(german, "Autoradio"))
        assertEquals("When Car stereo connects or you start it by hand, but only if no music is playing: play music.",
            sentence(english, "Car stereo"))
    }
}
