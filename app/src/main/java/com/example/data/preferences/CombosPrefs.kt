package com.example.data.preferences

import android.content.Context

interface CombosPrefs {
    fun isEnabled(uid: String): Boolean
    fun setEnabled(uid: String, enabled: Boolean)
    fun clearForUser(uid: String) {}
}

class SharedPrefsCombosPrefs(
    context: Context
) : CombosPrefs {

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

    private fun keyFor(uid: String): String = "combos_enabled_$uid"

    companion object {
        const val PREFS_NAME = "kadai_combos_prefs"
        const val DEFAULT_ENABLED = false
    }
}
