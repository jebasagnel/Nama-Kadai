package com.example.data.preferences

import android.content.Context
import com.example.data.model.ComboIncludedItem
import com.example.data.model.MenuCombo
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

interface ComboStore {
    fun loadCombos(uid: String): List<MenuCombo>
    fun saveCombos(uid: String, combos: List<MenuCombo>)
    fun clearForUser(uid: String)
}

object ComboJsonCodec {
    fun encode(combos: List<MenuCombo>): String {
        val arr = JSONArray()
        combos.forEach { combo ->
            val itemsArr = JSONArray()
            combo.includedItems.forEach { inc ->
                itemsArr.put(
                    JSONObject().apply {
                        put("itemId", inc.itemId)
                        put("itemName", inc.itemName)
                        put("quantity", inc.quantity)
                        put("unitPricePaise", inc.unitPricePaise)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", combo.id)
                    put("name", combo.name)
                    put("customPricePaise", combo.customPricePaise)
                    put("active", combo.active)
                    put("photoBase64", combo.photoBase64)
                    put("includedItems", itemsArr)
                    put("createdAtMillis", combo.createdAtMillis)
                    put("updatedAtMillis", combo.updatedAtMillis)
                }
            )
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<MenuCombo> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = JSONArray(trimmed)
            val comboLimit = arr.length().coerceAtMost(500)
            buildList(comboLimit) {
                for (i in 0 until comboLimit) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = com.example.security.InputSanitizer.sanitizeText(obj.optString("id", ""), 128)
                    val name = com.example.security.InputSanitizer.sanitizeText(obj.optString("name", ""), 60)
                    if (!com.example.security.InputSanitizer.isValidDocumentId(id) || name.isEmpty()) continue
                    val itemsArr = obj.optJSONArray("includedItems") ?: JSONArray()
                    val itemLimit = itemsArr.length().coerceAtMost(100)
                    val included = buildList(itemLimit) {
                        for (j in 0 until itemLimit) {
                            val incObj = itemsArr.optJSONObject(j) ?: continue
                            val itemId = com.example.security.InputSanitizer.sanitizeText(incObj.optString("itemId", ""), 128)
                            val itemName = com.example.security.InputSanitizer.sanitizeText(incObj.optString("itemName", ""), 60)
                            val qty = incObj.optInt("quantity", 1).coerceIn(1, 99)
                            val unitPrice = incObj.optLong("unitPricePaise", 0L).coerceIn(0L, 9_999_999L)
                            if (itemId.isNotEmpty() && itemName.isNotEmpty()) {
                                add(
                                    ComboIncludedItem(
                                        itemId = itemId,
                                        itemName = itemName,
                                        quantity = qty,
                                        unitPricePaise = unitPrice
                                    )
                                )
                            }
                        }
                    }
                    add(
                        MenuCombo(
                            id = id,
                            name = name,
                            customPricePaise = obj.optLong("customPricePaise", 0L).coerceIn(1L, 9_999_999L),
                            active = obj.optBoolean("active", true),
                            photoBase64 = obj.optString("photoBase64", ""),
                            includedItems = included,
                            createdAtMillis = obj.optLong("createdAtMillis", 0L),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }
}

class FileComboStore(
    context: Context
) : ComboStore {

    private val baseDir: File = File(context.applicationContext.filesDir, "combos")
    private val lock = Any()

    override fun loadCombos(uid: String): List<MenuCombo> {
        if (uid.isBlank()) return emptyList()
        return synchronized(lock) {
            val file = fileFor(uid)
            if (!file.exists()) return emptyList()
            val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
            ComboJsonCodec.decode(text)
        }
    }

    override fun saveCombos(uid: String, combos: List<MenuCombo>) {
        if (uid.isBlank()) return
        synchronized(lock) {
            if (!baseDir.exists()) {
                baseDir.mkdirs()
            }
            val target = fileFor(uid)
            val tmp = File(baseDir, "${target.name}.tmp")
            val encoded = ComboJsonCodec.encode(combos)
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
        return File(baseDir, "kadai_combos_$safeUid.json")
    }
}
