package com.example.data.preferences

import android.content.Context

interface TableManagementPrefs {
    fun isEnabled(uid: String): Boolean
    fun setEnabled(uid: String, enabled: Boolean)
    fun isQuickPayNowEnabled(uid: String): Boolean = DEFAULT_QUICK_PAY_NOW
    fun setQuickPayNowEnabled(uid: String, enabled: Boolean) {}

    companion object {
        const val DEFAULT_QUICK_PAY_NOW = true
    }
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

    override fun isQuickPayNowEnabled(uid: String): Boolean {
        if (uid.isBlank()) return DEFAULT_QUICK_PAY_NOW
        return prefs.getBoolean(quickPayKeyFor(uid), DEFAULT_QUICK_PAY_NOW)
    }

    override fun setQuickPayNowEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(quickPayKeyFor(uid), enabled).apply()
    }

    private fun keyFor(uid: String): String = "table_mgmt_enabled_$uid"
    private fun quickPayKeyFor(uid: String): String = "quick_pay_now_enabled_$uid"

    companion object {
        const val PREFS_NAME = "kadai_table_management_prefs"
        const val DEFAULT_ENABLED = true
        const val DEFAULT_QUICK_PAY_NOW = true
    }
}
