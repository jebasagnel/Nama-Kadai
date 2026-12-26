package com.example.kds

import androidx.annotation.Keep
import com.example.data.preferences.KdsConfig
import com.google.firebase.firestore.IgnoreExtraProperties
import java.security.MessageDigest

@Keep
@IgnoreExtraProperties
data class ShopKdsPolicy(
    val shopId: String = "",
    val kdsEnabled: Boolean = false,
    val ownerPinGuardEnabled: Boolean = false,
    val lockUnknownDevicesToKitchen: Boolean = true,
    val kitchenChimeEnabled: Boolean = true,
    val updatedAtMillis: Long = 0L,
    val updatedByDeviceKey: String = ""
)

@Keep
@IgnoreExtraProperties
data class ShopDeviceBinding(
    val deviceKey: String = "",
    val shopId: String = "",
    val role: String = DeviceRole.COUNTER.name,
    val trustedCounter: Boolean = false,
    val deviceLabel: String = "",
    val updatedAtMillis: Long = 0L
) {
    val deviceRoleEnum: DeviceRole
        get() = DeviceRole.fromRaw(role)
}

data class DevicePostAuthResolution(
    val effectiveKdsEnabled: Boolean,
    val effectiveRole: DeviceRole,
    val effectiveOwnerPinGuard: Boolean,
    val isCounterTrusted: Boolean,
    val isRestrictedKitchenLock: Boolean,
    val allowBiometricUnlock: Boolean,
    val allowForgotPinReset: Boolean,
    val forceOpenKitchenQueue: Boolean
)

object KitchenDeviceSecurityPolicy {

    private const val SALT_PREFIX = "kadai_kds_v1"
    private const val DEFAULT_EMULATOR_ANDROID_ID = "9774d56d682e549c"

    /**
     * Produces a privacy-preserving, one-way per-shop device binding key (`kdev_<32-hex>`).
     * Uses `Settings.Secure.ANDROID_ID` (which survives app uninstall/reinstall on API 26+)
     * salted with the shop UID so raw hardware identifiers are never stored or leaked.
     */
    fun deriveDeviceKey(
        shopId: String,
        androidId: String?,
        fallbackUuidId: String
    ): String {
        val cleanShop = shopId.trim().ifBlank { "default_shop" }
        val sanitizedAndroidId = androidId?.trim().orEmpty()
            .takeIf { it.isNotBlank() && !it.equals(DEFAULT_EMULATOR_ANDROID_ID, ignoreCase = true) }
        val stableMaterial = sanitizedAndroidId ?: fallbackUuidId.trim().ifBlank { "dev_fallback" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$SALT_PREFIX:$cleanShop:$stableMaterial".toByteArray(Charsets.UTF_8))
        val hex = buildString(64) {
            for (b in digest) {
                val v = b.toInt() and 0xFF
                append(HEX_CHARS[v ushr 4])
                append(HEX_CHARS[v and 0x0F])
            }
        }
        return "kdev_${hex.take(32)}"
    }

    /**
     * Fail-closed resolver executed before unlocking any authenticated session or starting Counter UI:
     * 1. Explicit cloud `KITCHEN` binding forces `DeviceRole.KITCHEN` & Kitchen Queue lock even after reinstall.
     * 2. Active shop `kdsEnabled` + (`ownerPinGuardEnabled` or `lockUnknownDevicesToKitchen`) with configured
     *    Owner PIN forces unknown / wiped / untrusted devices into `DeviceRole.KITCHEN`.
     * 3. Whenever restricted to Kitchen / untrusted under KDS lock, biometrics (cook's device fingerprint)
     *    and shared-Gmail forgot-PIN reset are disabled so only the 4-digit Owner PIN can unlock Counter access.
     */
    fun resolvePostAuthDeviceState(
        localConfig: KdsConfig,
        localTrustedCounterUid: String?,
        currentUid: String,
        cloudPolicy: ShopKdsPolicy?,
        cloudDevice: ShopDeviceBinding?,
        hasConfiguredPin: Boolean
    ): DevicePostAuthResolution {
        val cloudKdsEnabled = cloudPolicy?.kdsEnabled == true
        val effectiveKdsEnabled = localConfig.kdsEnabled || cloudKdsEnabled || (cloudDevice?.deviceRoleEnum == DeviceRole.KITCHEN)
        val cloudPinGuard = cloudPolicy?.ownerPinGuardEnabled == true
        val cloudLockUnknown = cloudPolicy?.lockUnknownDevicesToKitchen == true

        val isLocallyTrusted = currentUid.isNotBlank() &&
            localTrustedCounterUid == currentUid &&
            localConfig.deviceRole == DeviceRole.COUNTER

        val isCloudBoundKitchen = cloudDevice?.deviceRoleEnum == DeviceRole.KITCHEN
        val isCloudTrustedCounter = cloudDevice?.deviceRoleEnum == DeviceRole.COUNTER && cloudDevice.trustedCounter

        // Explicit cloud KITCHEN binding always wins (blocks stale local state or reinstall wipes).
        if (isCloudBoundKitchen) {
            val requirePin = hasConfiguredPin &&
                (cloudPinGuard || localConfig.ownerPinGuardEnabled || cloudKdsEnabled || isCloudBoundKitchen)
            return DevicePostAuthResolution(
                effectiveKdsEnabled = true,
                effectiveRole = DeviceRole.KITCHEN,
                effectiveOwnerPinGuard = requirePin,
                isCounterTrusted = false,
                isRestrictedKitchenLock = true,
                allowBiometricUnlock = false,
                allowForgotPinReset = false,
                forceOpenKitchenQueue = true
            )
        }

        val isLocallyKitchenLocked = localConfig.kdsEnabled && localConfig.deviceRole == DeviceRole.KITCHEN
        if (isLocallyKitchenLocked) {
            val requirePin = hasConfiguredPin && (localConfig.ownerPinGuardEnabled || cloudPinGuard)
            return DevicePostAuthResolution(
                effectiveKdsEnabled = true,
                effectiveRole = DeviceRole.KITCHEN,
                effectiveOwnerPinGuard = requirePin,
                isCounterTrusted = false,
                isRestrictedKitchenLock = true,
                allowBiometricUnlock = false,
                allowForgotPinReset = false,
                forceOpenKitchenQueue = true
            )
        }

        // Fail-closed: unknown / reinstalled handset signing into a shop where KDS + Owner PIN lock is active.
        val isUntrustedUnderCloudKdsLock = cloudKdsEnabled &&
            hasConfiguredPin &&
            (cloudPinGuard && cloudLockUnknown) &&
            !isCloudTrustedCounter &&
            !isLocallyTrusted

        if (isUntrustedUnderCloudKdsLock) {
            return DevicePostAuthResolution(
                effectiveKdsEnabled = true,
                effectiveRole = DeviceRole.KITCHEN,
                effectiveOwnerPinGuard = true,
                isCounterTrusted = false,
                isRestrictedKitchenLock = true,
                allowBiometricUnlock = false,
                allowForgotPinReset = false,
                forceOpenKitchenQueue = true
            )
        }

        val trustedCounter = isCloudTrustedCounter || isLocallyTrusted || !cloudKdsEnabled || !cloudPinGuard
        return DevicePostAuthResolution(
            effectiveKdsEnabled = effectiveKdsEnabled,
            effectiveRole = DeviceRole.COUNTER,
            effectiveOwnerPinGuard = localConfig.ownerPinGuardEnabled || cloudPinGuard,
            isCounterTrusted = trustedCounter,
            isRestrictedKitchenLock = false,
            allowBiometricUnlock = trustedCounter,
            allowForgotPinReset = trustedCounter,
            forceOpenKitchenQueue = false
        )
    }

    private const val HEX_CHARS = "0123456789abcdef"
}
