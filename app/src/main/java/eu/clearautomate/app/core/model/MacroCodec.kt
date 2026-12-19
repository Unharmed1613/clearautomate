package eu.clearautomate.app.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

sealed interface DecodeResult {
    data class Ok(
        val macros: List<Macro>,
        /** Written by a newer app: something may be missing, so all macros are switched off. */
        val fromNewerVersion: Boolean = false,
        /** Macros that could not be read at all. */
        val unreadable: Int = 0,
    ) : DecodeResult

    data object NotABackup : DecodeResult
}

/** The backup file. Files of newer app versions are read as far as possible. */
object MacroCodec {
    private const val APP = "clearautomate"
    private const val FORMAT = 1
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    @Serializable
    private data class Backup(val app: String, val format: Int, val macros: List<JsonElement>)

    fun encode(macros: List<Macro>): String = json.encodeToString(
        Backup.serializer(), Backup(APP, FORMAT, macros.map { json.encodeToJsonElement(Macro.serializer(), it) }))

    /** Macros this version cannot run come back switched off, with all their blocks. */
    fun decode(text: String): DecodeResult {
        val backup = try {
            json.decodeFromString(Backup.serializer(), text)
        } catch (_: IllegalArgumentException) { // includes SerializationException
            return DecodeResult.NotABackup
        }
        if (backup.app != APP) return DecodeResult.NotABackup
        val newer = backup.format > FORMAT
        val macros = backup.macros.mapNotNull(::decodeMacro)
            .map { it.copy(enabled = it.enabled && !newer && checkMacro(it).isEmpty()) }
        return DecodeResult.Ok(macros, newer, unreadable = backup.macros.size - macros.size)
    }

    private fun decodeMacro(element: JsonElement): Macro? = try {
        json.decodeFromJsonElement(Macro.serializer(), element)
    } catch (_: IllegalArgumentException) { // includes SerializationException
        null
    }
}
