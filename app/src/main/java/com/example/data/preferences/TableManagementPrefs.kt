package com.example.data.preferences

import android.content.Context

interface TableManagementPrefs {
    fun isEnabled(uid: String): Boolean
    fun setEnabled(uid: String, enabled: Boolean)
}

class SharedPrefsTableManagementPrefs(
    context: Context
) : TableManagementPrefs {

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

    private fun keyFor(uid: String): String = "table_mgmt_enabled_$uid"

    companion object {
        const val PREFS_NAME = "kadai_table_management_prefs"
        const val DEFAULT_ENABLED = true
    }
}
