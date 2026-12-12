package com.example.data.preferences

import android.content.Context
import com.example.data.model.DietaryType
import com.example.security.InputSanitizer
import com.example.util.MenuCatalogExporter
import com.example.util.SimpleJsonParser
import java.io.File

interface DietaryStore {
    fun loadDietaryMap(uid: String): Map<String, DietaryType>
    fun saveDietaryMap(uid: String, map: Map<String, DietaryType>)
    fun clearForUser(uid: String)
}

object DietaryJsonCodec {
    private const val MAX_STORED_ENTRIES = 2500

    fun encode(map: Map<String, DietaryType>): String {
        val sb = StringBuilder()
        sb.append('{')
        var written = 0
        for ((rawId, type) in map) {
            if (written >= MAX_STORED_ENTRIES) break
            val cleanId = InputSanitizer.sanitizeText(rawId, 128)
            if (InputSanitizer.isValidDocumentId(cleanId)) {
                if (written > 0) sb.append(',')
                sb.append(MenuCatalogExporter.quoteJson(cleanId))
                sb.append(':')
                sb.append(MenuCatalogExporter.quoteJson(type.wireValue))
                written++
            }
        }
        sb.append('}')
        return sb.toString()
    }

    fun decode(rawJson: String): Map<String, DietaryType> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyMap()
        return runCatching {
            val parsed = SimpleJsonParser(trimmed).parse() as? Map<*, *> ?: return emptyMap()
            val result = LinkedHashMap<String, DietaryType>()
            var count = 0
            for ((rawKeyAny, rawValue) in parsed) {
                if (count >= MAX_STORED_ENTRIES) break
                val rawKey = rawKeyAny as? String ?: continue
                val cleanKey = InputSanitizer.sanitizeText(rawKey, 128)
                if (!InputSanitizer.isValidDocumentId(cleanKey)) continue
                val type = DietaryType.fromRaw(rawValue)
                result[cleanKey] = type
                count++
            }
            result
        }.getOrElse { emptyMap() }
    }
}

class FileDietaryStore(
    context: Context
) : DietaryStore {

    private val baseDir: File = File(context.applicationContext.filesDir, "dietary")
    private val lock = Any()

    override fun loadDietaryMap(uid: String): Map<String, DietaryType> {
        if (uid.isBlank()) return emptyMap()
        return synchronized(lock) {
            val file = fileFor(uid)
            if (!file.exists()) return emptyMap()
            val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
            DietaryJsonCodec.decode(text)
        }
    }

    override fun saveDietaryMap(uid: String, map: Map<String, DietaryType>) {
        if (uid.isBlank()) return
        synchronized(lock) {
            if (!baseDir.exists()) {
                baseDir.mkdirs()
            }
            val target = fileFor(uid)
            val tmp = File(baseDir, "${target.name}.tmp")
            val encoded = DietaryJsonCodec.encode(map)
            tmp.writeText(encoded, Charsets.UTF_8)
            if (target.exists() && !tmp.renameTo(target)) {
                target.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            } else if (!target.exists() && !tmp.renameTo(target)) {
                target.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    override fun clearForUser(uid: String) {
        if (uid.isBlank()) return
        synchronized(lock) {
            runCatching { fileFor(uid).delete() }
        }
    }

    private fun fileFor(uid: String): File {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(baseDir, "kadai_dietary_$safeUid.json")
    }
}

interface DietaryDisplayPrefs {
    fun isEnabled(uid: String): Boolean
    fun setEnabled(uid: String, enabled: Boolean)
    fun clearForUser(uid: String) {}

    companion object {
        const val DEFAULT_ENABLED = true
    }
}

class SharedPrefsDietaryDisplayPrefs(
    context: Context
) : DietaryDisplayPrefs {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun isEnabled(uid: String): Boolean {
        if (uid.isBlank()) return DEFAULT_ENABLED
        return prefs.getBoolean(keyFor(uid), DEFAULT_ENABLED)
    }

    override fun setEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyFor(uid), enabled).apply()
    }

    override fun clearForUser(uid: String) {
        if (uid.isBlank()) return
        prefs.edit().remove(keyFor(uid)).apply()
    }

    private fun keyFor(uid: String): String = "dietary_badges_enabled_$uid"

    companion object {
        const val PREFS_NAME = "kadai_dietary_prefs"
        const val DEFAULT_ENABLED = DietaryDisplayPrefs.DEFAULT_ENABLED
    }
}
