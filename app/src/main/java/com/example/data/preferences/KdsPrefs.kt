package com.example.data.preferences

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.example.kds.DeviceRole
import com.example.kds.KitchenDeviceSecurityPolicy
import java.util.UUID

data class KdsConfig(
    val kdsEnabled: Boolean = false,
    val deviceRole: DeviceRole = DeviceRole.COUNTER,
    val ownerPinGuardEnabled: Boolean = false,
    val kitchenChimeEnabled: Boolean = true,
    val kitchenHapticsEnabled: Boolean = false,
    val stockoutBannerEnabled: Boolean = true,
    val stockoutMutatesMenuActive: Boolean = false,
    val deviceId: String = ""
)

interface KdsPrefs {
    fun getConfig(uid: String): KdsConfig
    fun setKdsEnabled(uid: String, enabled: Boolean)
    fun setDeviceRole(uid: String, role: DeviceRole)
    fun setOwnerPinGuardEnabled(uid: String, enabled: Boolean)
    fun setKitchenChimeEnabled(uid: String, enabled: Boolean)
    fun setKitchenHapticsEnabled(uid: String, enabled: Boolean) {}
    fun setStockoutBannerEnabled(uid: String, enabled: Boolean)
    fun setStockoutMutatesMenuActive(uid: String, enabled: Boolean)
    fun getOrCreateDeviceId(): String
    fun getDeviceKey(uid: String): String = KitchenDeviceSecurityPolicy.deriveDeviceKey(uid, null, getOrCreateDeviceId())
    fun markCounterTrusted(uid: String, deviceKey: String) {}
    fun clearCounterTrust(uid: String) {}
    fun getTrustedCounterUid(): String? = null
    fun isCounterTrusted(uid: String, deviceKey: String): Boolean = false
}

class SharedPrefsKdsPrefs(
    context: Context
) : KdsPrefs {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getConfig(uid: String): KdsConfig {
        val deviceId = if (uid.isNotBlank()) getDeviceKey(uid) else getOrCreateDeviceId()
        if (uid.isBlank()) return KdsConfig(deviceId = deviceId)
        return KdsConfig(
            kdsEnabled = prefs.getBoolean(keyEnabled(uid), false),
            deviceRole = DeviceRole.fromRaw(prefs.getString(keyRole(uid), DeviceRole.COUNTER.name)),
            ownerPinGuardEnabled = prefs.getBoolean(keyOwnerPinGuard(uid), false),
            kitchenChimeEnabled = prefs.getBoolean(keyChime(uid), true),
            kitchenHapticsEnabled = prefs.getBoolean(keyHaptics(uid), false),
            stockoutBannerEnabled = prefs.getBoolean(keyStockoutBanner(uid), true),
            stockoutMutatesMenuActive = prefs.getBoolean(keyStockoutMutatesMenu(uid), false),
            deviceId = deviceId
        )
    }

    override fun setKdsEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyEnabled(uid), enabled).apply()
    }

    override fun setDeviceRole(uid: String, role: DeviceRole) {
        if (uid.isBlank()) return
        prefs.edit().putString(keyRole(uid), role.name).apply()
    }

    override fun setOwnerPinGuardEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyOwnerPinGuard(uid), enabled).apply()
    }

    override fun setKitchenChimeEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyChime(uid), enabled).apply()
    }

    override fun setKitchenHapticsEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyHaptics(uid), enabled).apply()
    }

    override fun setStockoutBannerEnabled(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyStockoutBanner(uid), enabled).apply()
    }

    override fun setStockoutMutatesMenuActive(uid: String, enabled: Boolean) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean(keyStockoutMutatesMenu(uid), enabled).apply()
    }

    override fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, "").orEmpty().trim()
        if (existing.isNotEmpty()) return existing
        val generated = "dev_" + UUID.randomUUID().toString().replace("-", "").take(16)
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    @SuppressLint("HardwareIds")
    override fun getDeviceKey(uid: String): String {
        val androidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()
        return KitchenDeviceSecurityPolicy.deriveDeviceKey(
            shopId = uid,
            androidId = androidId,
            fallbackUuidId = getOrCreateDeviceId()
        )
    }

    override fun markCounterTrusted(uid: String, deviceKey: String) {
        if (uid.isBlank() || deviceKey.isBlank()) return
        prefs.edit()
            .putString(keyTrustedCounterHash(uid), deviceKey)
            .putString(KEY_TRUSTED_COUNTER_UID, uid)
            .apply()
    }

    override fun clearCounterTrust(uid: String) {
        if (uid.isBlank()) return
        val editor = prefs.edit().remove(keyTrustedCounterHash(uid))
        if (prefs.getString(KEY_TRUSTED_COUNTER_UID, null) == uid) {
            editor.remove(KEY_TRUSTED_COUNTER_UID)
        }
        editor.apply()
    }

    override fun getTrustedCounterUid(): String? =
        prefs.getString(KEY_TRUSTED_COUNTER_UID, null)?.takeIf { it.isNotBlank() }

    override fun isCounterTrusted(uid: String, deviceKey: String): Boolean {
        if (uid.isBlank() || deviceKey.isBlank()) return false
        return prefs.getString(keyTrustedCounterHash(uid), null) == deviceKey
    }

    private fun keyEnabled(uid: String) = "kds_enabled_$uid"
    private fun keyRole(uid: String) = "kds_role_$uid"
    private fun keyOwnerPinGuard(uid: String) = "kds_owner_pin_guard_$uid"
    private fun keyChime(uid: String) = "kds_chime_enabled_$uid"
    private fun keyHaptics(uid: String) = "kds_haptics_enabled_$uid"
    private fun keyStockoutBanner(uid: String) = "kds_stockout_banner_$uid"
    private fun keyStockoutMutatesMenu(uid: String) = "kds_stockout_mutates_menu_$uid"
    private fun keyTrustedCounterHash(uid: String) = "kds_trusted_counter_hash_$uid"

    companion object {
        const val PREFS_NAME = "kadai_kds_prefs"
        private const val KEY_DEVICE_ID = "kds_device_id"
        private const val KEY_TRUSTED_COUNTER_UID = "kds_trusted_counter_uid"
    }
}

