package eu.clearautomate.app.core.model

import java.time.DayOfWeek
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroCodecTest {
    private val work = CalendarRef("someone@example.com", "Work")

    private val everyTrigger = listOf(
        Blocks.calendarEvent to CalendarEventParams(CalendarPoint.BEFORE_START, leadMinutes = 30, includeAllDay = true),
        Blocks.timeDaily to DailyParams(600, setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)),
        Blocks.contactBirthday to BirthdayParams(540),
        Blocks.bluetoothDevice to BluetoothParams("00:11:22:33:44:55", "Car", connected = true),
        Blocks.wifiNetwork to WifiParams("Example", connected = false),
        Blocks.manual to ManualParams,
    )
    private val everyCondition = listOf(
        Blocks.ifTime to IfTimeParams(1320, 360, setOf(DayOfWeek.FRIDAY)),
        Blocks.ifCalendar to IfCalendarParams(listOf(work)),
        Blocks.ifLocation to IfLocationParams(present = true),
        Blocks.ifWifi to IfWifiParams("Example", connected = true),
        Blocks.ifDnd to IfDndParams(active = true),
        Blocks.ifMedia to IfMediaParams(playing = false),
    )
    private val everyAction = listOf(
        Blocks.dndOn to DndOnParams(DndUntil.EVENT_END, minutes = 90),
        Blocks.dndOff to DndOffParams,
        Blocks.appOpen to AppOpenParams("com.example.music", "Music"),
        Blocks.mediaControl to MediaControlParams(play = true, packageName = null),
        Blocks.notify to NotifyParams("Title", "Text", listOf(NotifyButton("Write", ButtonKind.MESSAGE, "Hi"))),
        Blocks.messagePrepare to MessageParams("Hello {{first_name}}"),
        Blocks.wait to WaitParams(5),
    )

    @Suppress("UNCHECKED_CAST")
    private fun refs(blocks: List<Pair<BlockDef<*>, Any>>) =
        blocks.map { (def, params) -> BlockRegistry.ref(def as BlockDef<Any>, params) }

    @Test fun everyBlockSurvivesEncodeAndDecode() {
        val macro = macroOf(refs(everyTrigger), refs(everyCondition), refs(everyAction), enabled = false)
        val decoded = (MacroCodec.decode(MacroCodec.encode(listOf(macro))) as DecodeResult.Ok).macros.single()
        assertEquals(macro, decoded)
        val blocks = everyTrigger + everyCondition + everyAction
        assertEquals(blocks.map { it.second }, (decoded.triggers + decoded.conditions + decoded.actions).map(BlockRegistry::decode))
        assertEquals("a block type is missing in this test", BlockRegistry.all.toSet(), blocks.map { it.first }.toSet())
    }

    private fun backupWith(type: String, version: Int, enabled: Boolean, params: String = """{"level":3}""") =
        """{"app":"clearautomate","format":1,"macros":[{"id":"m1","name":"Test","enabled":$enabled,
            "triggers":[{"type":"manual","version":1,"params":{}}],"conditions":[],
            "actions":[{"type":"$type","version":$version,"params":$params}]}]}"""

    private fun decodeOk(text: String) = (MacroCodec.decode(text) as DecodeResult.Ok).macros

    @Test fun unknownBlockIsKeptAndMacroIsDisabled() {
        val macros = decodeOk(backupWith("future.block", version = 1, enabled = true))
        assertEquals("future.block", macros[0].actions[0].type)
        assertEquals(JsonObject(mapOf("level" to JsonPrimitive(3))), macros[0].actions[0].params)
        assertFalse(macros[0].enabled)
        assertEquals(macros, decodeOk(MacroCodec.encode(macros)))
    }

    @Test fun newerVersionOfKnownBlockCountsAsUnknown() {
        val macro = decodeOk(backupWith("wait", version = 2, enabled = true, params = """{"seconds":5}""")).single()
        assertNull(BlockRegistry.decode(macro.actions[0]))
        assertEquals(listOf(Finding(BlockKind.ACTION, 0, Problem.UNKNOWN_BLOCK)), checkMacro(macro))
        assertFalse(macro.enabled)
        assertEquals(2, macro.actions[0].version)
    }

    @Test fun brokenParamsDoNotCrash() {
        val macro = decodeOk(backupWith("wait", version = 1, enabled = true, params = """{"seconds":"soon"}""")).single()
        assertNull(BlockRegistry.decode(macro.actions[0]))
        assertFalse(macro.enabled)
    }

    @Test fun validMacroStaysEnabled() {
        assertTrue(decodeOk(backupWith("wait", version = 1, enabled = true, params = """{"seconds":5}""")).single().enabled)
    }

    @Test fun backupOfANewerAppIsRead() {
        val text = backupWith("dnd.off", version = 1, enabled = true, params = "{}")
            .replace("\"format\":1", "\"format\":2,\"theme\":\"dark\"")
        assertEquals("dnd.off", decodeOk(text).single().actions.single().type)
    }

    @Test fun textThatIsNoBackupIsRejected() {
        val whole = MacroCodec.encode(listOf(macroOf()))
        val others = listOf("", "{}", "hello", "[]", "null", "\"clearautomate\"", whole.dropLast(5),
            whole.replace("clearautomate", "another app"), """{"app":"clearautomate","format":1,"macros":"none"}""",
            """{"app":["clearautomate"],"format":1,"macros":[]}""")
        for (text in others) assertSame(text, DecodeResult.NotABackup, MacroCodec.decode(text))
    }

    @Test fun macrosOfANewerFormatAreSwitchedOff() {
        val text = backupWith("dnd.off", version = 1, enabled = true, params = "{}").replace("\"format\":1", "\"format\":2")
        assertFalse(decodeOk(text).single().enabled)
    }

    @Test fun newerFormatIsReported() {
        val text = backupWith("dnd.off", version = 1, enabled = true, params = "{}")
        assertFalse((MacroCodec.decode(text) as DecodeResult.Ok).fromNewerVersion)
        assertTrue((MacroCodec.decode(text.replace("\"format\":1", "\"format\":2")) as DecodeResult.Ok).fromNewerVersion)
    }

    @Test fun oneUnreadableMacroDoesNotSpoilTheOthers() {
        val text = backupWith("dnd.off", version = 1, enabled = true, params = "{}").replace("\"macros\":[", "\"macros\":[{\"id\":5},")
        val result = MacroCodec.decode(text) as DecodeResult.Ok
        assertEquals(listOf("m1"), result.macros.map { it.id })
        assertEquals(1, result.unreadable)
    }
}
