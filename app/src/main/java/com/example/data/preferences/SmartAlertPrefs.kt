package com.example.data.preferences

import android.content.Context
import com.example.data.model.AppLanguage

data class SmartAlertConfig(
    val enabled: Boolean = DEFAULT_ENABLED,
    val openingMinutes: Int = DEFAULT_OPENING_MINUTES,
    val closingMinutes: Int = DEFAULT_CLOSING_MINUTES
) {
    companion object {
        const val DEFAULT_ENABLED = true
        const val DEFAULT_OPENING_MINUTES = 12 * 60 // 12:00 PM
        const val DEFAULT_CLOSING_MINUTES = 22 * 60 // 10:00 PM
    }
}

data class SmartAlertShopMetrics(
    val shopName: String = "",
    val ownerName: String = "",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val businessDate: String = "",
    val businessDayEndMinutes: Int = 0,
    val todayOrdersCount: Int = 0,
    val openBillsCount: Int = 0,
    val activeTokensSummary: String = "",
    val menuItemsCount: Int = 0,
    val activeCombosCount: Int = 0,
    val updatedAtMs: Long = 0L
)

interface SmartAlertPrefs {
    fun getConfig(uid: String): SmartAlertConfig
    fun setConfig(uid: String, config: SmartAlertConfig)
    fun getActiveUid(): String
    fun setActiveUid(uid: String)
    fun getMetrics(uid: String): SmartAlertShopMetrics
    fun saveMetrics(uid: String, metrics: SmartAlertShopMetrics)
    fun getLastFiredSlotKey(uid: String): String
    fun setLastFiredSlotKey(uid: String, slotKey: String)
    fun getLastGuardFiredAtMs(uid: String): Long
    fun setLastGuardFiredAtMs(uid: String, timestampMs: Long)
}

class SharedPrefsSmartAlertPrefs(
    context: Context
) : SmartAlertPrefs {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getConfig(uid: String): SmartAlertConfig {
        if (uid.isBlank()) return SmartAlertConfig()
        val enabled = prefs.getBoolean("enabled_$uid", SmartAlertConfig.DEFAULT_ENABLED)
        val openMin = prefs.getInt("open_min_$uid", SmartAlertConfig.DEFAULT_OPENING_MINUTES)
            .coerceIn(0, 1439)
        val closeMin = prefs.getInt("close_min_$uid", SmartAlertConfig.DEFAULT_CLOSING_MINUTES)
            .coerceIn(0, 1439)
        return SmartAlertConfig(
            enabled = enabled,
            openingMinutes = openMin,
            closingMinutes = closeMin
        )
    }

    override fun setConfig(uid: String, config: SmartAlertConfig) {
        if (uid.isBlank()) return
        prefs.edit()
            .putBoolean("enabled_$uid", config.enabled)
            .putInt("open_min_$uid", config.openingMinutes.coerceIn(0, 1439))
            .putInt("close_min_$uid", config.closingMinutes.coerceIn(0, 1439))
            .putString(KEY_ACTIVE_UID, uid)
            .apply()
    }

    override fun getActiveUid(): String =
        prefs.getString(KEY_ACTIVE_UID, "").orEmpty()

    override fun setActiveUid(uid: String) {
        prefs.edit().putString(KEY_ACTIVE_UID, uid).apply()
    }

    override fun getMetrics(uid: String): SmartAlertShopMetrics {
        if (uid.isBlank()) return SmartAlertShopMetrics()
        return SmartAlertShopMetrics(
            shopName = prefs.getString("m_shop_$uid", "").orEmpty(),
            ownerName = prefs.getString("m_owner_$uid", "").orEmpty(),
            language = AppLanguage.fromRaw(prefs.getString("m_lang_$uid", AppLanguage.ENGLISH.name)),
            businessDate = prefs.getString("m_bizdate_$uid", "").orEmpty(),
            businessDayEndMinutes = prefs.getInt("m_cutoff_$uid", 0).coerceIn(0, 1439),
            todayOrdersCount = prefs.getInt("m_orders_$uid", 0).coerceAtLeast(0),
            openBillsCount = prefs.getInt("m_open_$uid", 0).coerceAtLeast(0),
            activeTokensSummary = prefs.getString("m_tokens_$uid", "").orEmpty(),
            menuItemsCount = prefs.getInt("m_items_$uid", 0).coerceAtLeast(0),
            activeCombosCount = prefs.getInt("m_combos_$uid", 0).coerceAtLeast(0),
            updatedAtMs = prefs.getLong("m_updated_$uid", 0L).coerceAtLeast(0L)
        )
    }

    override fun saveMetrics(uid: String, metrics: SmartAlertShopMetrics) {
        if (uid.isBlank()) return
        prefs.edit()
            .putString(KEY_ACTIVE_UID, uid)
            .putString("m_shop_$uid", metrics.shopName.take(80))
            .putString("m_owner_$uid", metrics.ownerName.take(60))
            .putString("m_lang_$uid", metrics.language.name)
            .putString("m_bizdate_$uid", metrics.businessDate.take(16))
            .putInt("m_cutoff_$uid", metrics.businessDayEndMinutes.coerceIn(0, 1439))
            .putInt("m_orders_$uid", metrics.todayOrdersCount.coerceAtLeast(0))
            .putInt("m_open_$uid", metrics.openBillsCount.coerceAtLeast(0))
            .putString("m_tokens_$uid", metrics.activeTokensSummary.take(120))
            .putInt("m_items_$uid", metrics.menuItemsCount.coerceAtLeast(0))
            .putInt("m_combos_$uid", metrics.activeCombosCount.coerceAtLeast(0))
            .putLong("m_updated_$uid", metrics.updatedAtMs)
            .apply()
    }

    override fun getLastFiredSlotKey(uid: String): String {
        if (uid.isBlank()) return ""
        return prefs.getString("last_slot_$uid", "").orEmpty()
    }

    override fun setLastFiredSlotKey(uid: String, slotKey: String) {
        if (uid.isBlank()) return
        prefs.edit().putString("last_slot_$uid", slotKey).apply()
    }

    override fun getLastGuardFiredAtMs(uid: String): Long {
        if (uid.isBlank()) return 0L
        return prefs.getLong("last_guard_$uid", 0L)
    }

    override fun setLastGuardFiredAtMs(uid: String, timestampMs: Long) {
        if (uid.isBlank()) return
        prefs.edit().putLong("last_guard_$uid", timestampMs).apply()
    }

    companion object {
        const val PREFS_NAME = "kadai_smart_alerts_prefs"
        private const val KEY_ACTIVE_UID = "active_uid"
    }
}
