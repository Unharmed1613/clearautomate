package eu.clearautomate.app.core.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

enum class BlockKind { TRIGGER, CONDITION, ACTION }

class BlockDef<P : Any>(
    /** Stored with every macro, never change it. */
    val type: String,
    val version: Int,
    val kind: BlockKind,
    val serializer: KSerializer<P>,
    /** For triggers: what the event carries. */
    val provides: EventKind = EventKind.NONE,
    /** What every trigger of the macro must provide for this block to work. */
    val needs: (P) -> EventKind = { EventKind.NONE },
    val isValid: (P) -> Boolean = { true },
    val migrate: (from: Int, JsonObject) -> JsonObject = { _, json -> json },
)

object BlockRegistry {
    // Defaults are written out, so changing one later does not change existing macros.
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    val all: List<BlockDef<*>> = with(Blocks) {
        listOf(
            calendarEvent, timeDaily, contactBirthday, bluetoothDevice, wifiNetwork, manual,
            ifTime, ifCalendar, ifLocation, ifWifi, ifDnd, ifMedia,
            dndOn, dndOff, appOpen, mediaControl, notify, messagePrepare, wait,
        )
    }

    private val byType = all.associateBy { it.type }

    fun find(type: String): BlockDef<*>? = byType[type]

    fun <P : Any> ref(def: BlockDef<P>, params: P): BlockRef =
        BlockRef(def.type, def.version, json.encodeToJsonElement(def.serializer, params).jsonObject)

    /** Null = unknown type, newer version or broken params. */
    fun decode(ref: BlockRef): Any? = find(ref.type)?.let { decode(it, ref) }

    internal fun <P : Any> decode(def: BlockDef<P>, ref: BlockRef): P? {
        if (ref.version !in 1..def.version) return null
        return try {
            val params = if (ref.version < def.version) def.migrate(ref.version, ref.params) else ref.params
            json.decodeFromJsonElement(def.serializer, params)
        } catch (_: IllegalArgumentException) { // includes SerializationException
            null
        }
    }
}
