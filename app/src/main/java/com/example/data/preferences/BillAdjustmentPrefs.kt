package com.example.data.preferences

import android.content.Context

enum class BillAdjustmentMode(val wireValue: String) {
    AMOUNT("amount"),
    PERCENT("percent");

    companion object {
        fun fromWire(raw: String?): BillAdjustmentMode =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: AMOUNT
    }
}

interface BillAdjustmentPrefs {
    fun getMode(uid: String): BillAdjustmentMode
    fun setMode(uid: String, mode: BillAdjustmentMode)
    fun clearForUser(uid: String) {}
}

class SharedPrefsBillAdjustmentPrefs(
    context: Context
) : BillAdjustmentPrefs {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getMode(uid: String): BillAdjustmentMode {
        if (uid.isBlank()) return DEFAULT_MODE
        return BillAdjustmentMode.fromWire(prefs.getString(keyFor(uid), DEFAULT_MODE.wireValue))
    }

    override fun setMode(uid: String, mode: BillAdjustmentMode) {
        if (uid.isBlank()) return
        prefs.edit().putString(keyFor(uid), mode.wireValue).apply()
    }

    override fun clearForUser(uid: String) {
        if (uid.isBlank()) return
        prefs.edit().remove(keyFor(uid)).apply()
    }

    private fun keyFor(uid: String): String = "bill_adjust_mode_$uid"

    companion object {
        const val PREFS_NAME = "kadai_bill_adjustment_prefs"
        val DEFAULT_MODE = BillAdjustmentMode.AMOUNT
    }
}
