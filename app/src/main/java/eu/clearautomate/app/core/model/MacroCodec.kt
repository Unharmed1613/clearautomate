package eu.clearautomate.app.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

sealed interface DecodeResult {
    data class Ok(val macros: List<Macro>) : DecodeResult
    data object NotABackup : DecodeResult
}

/** The backup file. Files of newer app versions are read as far as possible. */
object MacroCodec {
    private const val APP = "clearautomate"
    private const val FORMAT = 1
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    @Serializable
    private data class Backup(val app: String, val format: Int, val macros: List<Macro>)

    fun encode(macros: List<Macro>): String = json.encodeToString(Backup.serializer(), Backup(APP, FORMAT, macros))

    /** Macros this version cannot run come back switched off, with all their blocks. */
    fun decode(text: String): DecodeResult {
        val backup = try {
            json.decodeFromString(Backup.serializer(), text)
        } catch (_: IllegalArgumentException) { // includes SerializationException
            return DecodeResult.NotABackup
        }
        if (backup.app != APP) return DecodeResult.NotABackup
        return DecodeResult.Ok(backup.macros.map { if (it.enabled && checkMacro(it).isNotEmpty()) it.copy(enabled = false) else it })
    }
}
