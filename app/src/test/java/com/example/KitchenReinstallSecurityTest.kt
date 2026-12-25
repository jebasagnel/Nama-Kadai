package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.preferences.KdsConfig
import com.example.data.preferences.SharedPrefsKdsPrefs
import com.example.i18n.AppStrings
import com.example.kds.CapabilityGate
import com.example.kds.DeviceRole
import com.example.kds.KitchenDeviceSecurityPolicy
import com.example.kds.PinProtectedTarget
import com.example.kds.ShopDeviceBinding
import com.example.kds.ShopKdsPolicy
import com.example.security.PinSecurity
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.ReturningAuthAccount
import com.example.ui.settings.SettingsPasscodeGate
import com.example.ui.theme.KadaiOrderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KitchenReinstallSecurityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `reinstalled phone with wiped local prefs but cloud KITCHEN binding fails closed to KITCHEN`() {
        val freshWipedLocalConfig = KdsConfig(
            kdsEnabled = false,
            deviceRole = DeviceRole.COUNTER,
            ownerPinGuardEnabled = false,
            deviceId = "kdev_kitchen_phone_2"
        )
        val cloudPolicy = ShopKdsPolicy(
            shopId = "shop_uid_1",
            kdsEnabled = true,
            ownerPinGuardEnabled = true,
            lockUnknownDevicesToKitchen = true
        )
        val cloudDevice = ShopDeviceBinding(
            deviceKey = "kdev_kitchen_phone_2",
            shopId = "shop_uid_1",
            role = DeviceRole.KITCHEN.name,
            trustedCounter = false
        )

        val resolution = KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(
            localConfig = freshWipedLocalConfig,
            localTrustedCounterUid = null,
            currentUid = "shop_uid_1",
            cloudPolicy = cloudPolicy,
            cloudDevice = cloudDevice,
            hasConfiguredPin = true
        )

        assertTrue(resolution.effectiveKdsEnabled)
        assertEquals(DeviceRole.KITCHEN, resolution.effectiveRole)
        assertTrue(resolution.effectiveOwnerPinGuard)
        assertFalse(resolution.isCounterTrusted)
        assertTrue(resolution.isRestrictedKitchenLock)
        assertFalse(resolution.allowBiometricUnlock)
        assertFalse(resolution.allowForgotPinReset)
        assertTrue(resolution.forceOpenKitchenQueue)
    }

    @Test
    fun `unknown factory-reset handset signing in with shared Gmail under active KDS policy fails closed to KITCHEN`() {
        val freshUnknownLocalConfig = KdsConfig(
            kdsEnabled = false,
            deviceRole = DeviceRole.COUNTER,
            ownerPinGuardEnabled = false,
            deviceId = "kdev_new_unknown_phone"
        )
        val cloudPolicy = ShopKdsPolicy(
            shopId = "shop_uid_1",
            kdsEnabled = true,
            ownerPinGuardEnabled = true,
            lockUnknownDevicesToKitchen = true
        )

        val resolution = KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(
            localConfig = freshUnknownLocalConfig,
            localTrustedCounterUid = null,
            currentUid = "shop_uid_1",
            cloudPolicy = cloudPolicy,
            cloudDevice = null,
            hasConfiguredPin = true
        )

        assertEquals(DeviceRole.KITCHEN, resolution.effectiveRole)
        assertTrue(resolution.effectiveOwnerPinGuard)
        assertFalse(resolution.allowBiometricUnlock)
        assertFalse(resolution.allowForgotPinReset)
        assertTrue(resolution.forceOpenKitchenQueue)
    }

    @Test
    fun `authorized owner Counter device retains COUNTER role and biometric or recovery rights`() {
        val ownerLocalConfig = KdsConfig(
            kdsEnabled = true,
            deviceRole = DeviceRole.COUNTER,
            ownerPinGuardEnabled = true,
            deviceId = "kdev_owner_phone_1"
        )
        val cloudPolicy = ShopKdsPolicy(
            shopId = "shop_uid_1",
            kdsEnabled = true,
            ownerPinGuardEnabled = true,
            lockUnknownDevicesToKitchen = true
        )
        val cloudDevice = ShopDeviceBinding(
            deviceKey = "kdev_owner_phone_1",
            shopId = "shop_uid_1",
            role = DeviceRole.COUNTER.name,
            trustedCounter = true
        )

        val resolution = KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(
            localConfig = ownerLocalConfig,
            localTrustedCounterUid = "shop_uid_1",
            currentUid = "shop_uid_1",
            cloudPolicy = cloudPolicy,
            cloudDevice = cloudDevice,
            hasConfiguredPin = true
        )

        assertEquals(DeviceRole.COUNTER, resolution.effectiveRole)
        assertTrue(resolution.isCounterTrusted)
        assertFalse(resolution.isRestrictedKitchenLock)
        assertTrue(resolution.allowBiometricUnlock)
        assertTrue(resolution.allowForgotPinReset)
        assertFalse(resolution.forceOpenKitchenQueue)
    }

    @Test
    fun `deriveDeviceKey produces per-shop salted hash and never leaks raw android id`() {
        val rawAndroidId = "a1b2c3d4e5f60708"
        val keyShop1 = KitchenDeviceSecurityPolicy.deriveDeviceKey("shop_A", rawAndroidId, "dev_fb")
        val keyShop1Again = KitchenDeviceSecurityPolicy.deriveDeviceKey("shop_A", rawAndroidId, "dev_fb")
        val keyShop2 = KitchenDeviceSecurityPolicy.deriveDeviceKey("shop_B", rawAndroidId, "dev_fb")
        val emulatorFallbackKey = KitchenDeviceSecurityPolicy.deriveDeviceKey(
            "shop_A",
            "9774d56d682e549c",
            "dev_custom_fallback"
        )

        assertEquals(keyShop1, keyShop1Again)
        assertNotEquals(keyShop1, keyShop2)
        assertTrue(keyShop1.startsWith("kdev_"))
        assertEquals(37, keyShop1.length)
        assertFalse(keyShop1.contains(rawAndroidId))
        assertTrue(emulatorFallbackKey.startsWith("kdev_"))
        assertFalse(emulatorFallbackKey.contains("9774d56d682e549c"))
    }

    @Test
    fun `CapabilityGate contract keeps PIN optional when ownerPinGuardEnabled is false`() {
        assertFalse(
            CapabilityGate.requiresOwnerPin(
                ownerPinGuardEnabled = false,
                hasConfiguredPin = true,
                target = PinProtectedTarget.EXIT_KITCHEN_MODE
            )
        )
        assertTrue(
            CapabilityGate.requiresOwnerPin(
                ownerPinGuardEnabled = true,
                hasConfiguredPin = true,
                target = PinProtectedTarget.EXIT_KITCHEN_MODE
            )
        )
    }

    @Test
    fun `SharedPrefsKdsPrefs tracks and clears per-uid counter trust`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SharedPrefsKdsPrefs(context)
        val uid = "uid_trust_test"
        val key = prefs.getDeviceKey(uid)

        assertFalse(prefs.isCounterTrusted(uid, key))
        prefs.markCounterTrusted(uid, key)
        assertTrue(prefs.isCounterTrusted(uid, key))
        assertEquals(uid, prefs.getTrustedCounterUid())

        prefs.clearCounterTrust(uid)
        assertFalse(prefs.isCounterTrusted(uid, key))
        assertEquals(null, prefs.getTrustedCounterUid())
    }

    @Test
    fun `AuthScreen hides biometrics and forgot password when kitchen device lock disables recovery`() {
        composeTestRule.setContent {
            KadaiOrderTheme {
                AuthScreen(
                    selectedLanguage = AppLanguage.ENGLISH,
                    onLanguageSelected = {},
                    onAuthSuccess = {},
                    returningAccount = ReturningAuthAccount(
                        uid = "shop_uid_1",
                        email = "owner@kadai.test",
                        settingsPinHash = PinSecurity.hashPin("1234"),
                        biometricEnabled = true,
                        allowBiometricUnlock = false,
                        allowForgotPinReset = false
                    ),
                    isSplashVisible = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("auth_owner_recovery_only_notice")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_forgot_password_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("auth_use_fingerprint_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("auth_fingerprint_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("auth_verify_google_continue_button").assertDoesNotExist()
    }

    @Test
    fun `SettingsPasscodeGate hides biometrics and forgot PIN when restricted`() {
        composeTestRule.setContent {
            KadaiOrderTheme {
                SettingsPasscodeGate(
                    hasExistingPin = true,
                    expectedPinHash = PinSecurity.hashPin("2468"),
                    biometricEnabled = true,
                    strings = AppStrings.get(AppLanguage.ENGLISH),
                    onVerifyPin = { false },
                    onSetNewPin = {},
                    onUnlockSuccess = {},
                    allowBiometricUnlock = false,
                    allowForgotPinReset = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_owner_recovery_only_notice")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("forgot_passcode_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("unlock_settings_fingerprint_button").assertDoesNotExist()
    }

    @Test
    fun `all 7 new reinstall security strings are localized across EN TA HI`() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.get(lang)
            assertTrue(s.kdsPinRecoveryOwnerOnlyNote.isNotBlank())
            assertTrue(s.kdsReinstallProtectionActiveTitle.isNotBlank())
            assertTrue(s.kdsReinstallProtectionActiveSubtitle.isNotBlank())
            assertTrue(s.kdsReinstallProtectionNeedsPinSubtitle.isNotBlank())
            assertTrue(s.securityVerifyOfflineTitle.isNotBlank())
            assertTrue(s.securityVerifyOfflineBody.isNotBlank())
            assertTrue(s.retryVerificationButton.isNotBlank())
        }
    }
}
