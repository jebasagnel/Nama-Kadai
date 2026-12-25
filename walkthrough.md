# Security Summary

**Target:** `KadaiOrder` (`com.aistudio.kadaiorder.rkmpxq`, `v1.4.1` / `versionCode = 14`)  
**Issue Remediated:** Shared-Gmail Kitchen-Device Reinstall / Data-Wipe Authorization Bypass & Associated Lockout Gaps  
**Status:** **Fixed, Deployed (`firestore.rules`), and Verified (`173/173` tests across `25` suites pass)**

### Root Cause
In KadaiOrder, a shop owner may sign in with the same Google account (`uid == shopId`) on multiple handsets: **Phone 1** (Counter/Owner) and **Phone 2** (Kitchen Display), toggling Kitchen Display Mode + `DeviceRole.KITCHEN` on Phone 2 and handing Phone 2 to the cook. Previously:
1. `DeviceRole`, `kdsEnabled`, and `ownerPinGuardEnabled` were stored solely inside `SharedPrefsKdsPrefs` (`kadai_kds_prefs`), which Android Auto Backup excludes (`backup_rules.xml`, `data_extraction_rules.xml`).
2. Uninstalling or clearing app data on Phone 2 wiped `kadai_kds_prefs`. Reinstalling and signing back in with the same shared shop Gmail caused Phone 2 to default to `DeviceRole.COUNTER`, unlocking Home, Orders, Billing, Sales, and Settings without requiring the Owner PIN.
3. Four secondary bypass vectors also existed on a locked/restricted Kitchen handset:
   - **Biometric Unlock Bypass:** `BiometricPrompt` unlocked `AuthScreen` and `SettingsPasscodeGate` using any fingerprint enrolled on Phone 2 (the cook's handset).
   - **Shared-Gmail Forgot-PIN Reset:** Re-authenticating with the shared Gmail via "Forgot password / passcode" reset the Settings PIN from Phone 2.
   - **Offline Fail-Open Unlock:** Network failure or server cache miss during returning-user verification could skip the policy check or retain unlocked routes.
   - **Route / Intent Leaks:** Widget deep links, app shortcuts, ongoing cart draft auto-restore (`ROUTE_NEW_ORDER`), `ROUTE_PAYMENT_QUICK`, `ROUTE_PAYMENT`, and Tablet `NavigationRail` Settings could leak Counter routes or bypass PIN checks.

### Implemented Fix (Defense-in-Depth, Fail-Closed)
1. **Per-Shop Cloud KDS Policy & Device Binding (`KitchenDeviceSecurityPolicy.kt`, `KdsPrefs.kt`, `firestore.rules`, `firebase-blueprint.json`, `RestaurantRepository.kt`):**
   - Added salted one-way device key derivation `KitchenDeviceSecurityPolicy.deriveDeviceKey(shopId, androidId, fallbackUuidId)` producing `kdev_<32-hex>` (never exposes raw `ANDROID_ID`; uses `Settings.Secure.ANDROID_ID` on API 26+ so device identity survives app uninstall/reinstall).
   - Added Firestore schemas & deployed security rules for `/shops/{shopId}/config/kds` (`ShopKdsPolicy`) and `/shops/{shopId}/devices/{deviceKey}` (`ShopDeviceBinding`) enforcing `isOwner(shopId)`, bounded strings/enums, server timestamps, and the invariant `!(role == 'KITCHEN' && trustedCounter == true)`.
   - `MainViewModel.setDeviceRole(DeviceRole.KITCHEN)` automatically binds the handset in Firestore with `role = "KITCHEN", trustedCounter = false`, clears local counter trust, enables `ownerPinGuardEnabled = true` whenever a Settings PIN is configured, and locks Settings.
   - Exiting Kitchen Mode (`OwnerPinGuardDialog`) invokes `MainViewModel.authorizeCounterRoleAfterPinVerified()` only after verifying the salted PBKDF2 4-digit Owner PIN.

2. **Fail-Closed Post-Auth Gate (`AppShell.kt`):**
   - Removed direct `sessionGateViewModel.unlockSession()` on fresh sign-in in `AuthScreen(returningAccount = null)` (`AppShell.kt`), forcing `fetchReturningUserSecurityPrefs(userId, deviceKey, preferServer = true)` to verify `/users/{uid}`, `/shops/{uid}/config/kds`, and `/shops/{uid}/devices/{deviceKey}` from Firestore server before entering the app.
   - Rendered `OfflineSecurityVerificationGate` (`security_verify_offline_card`, Retry + Switch Account) whenever server verification fails offline—never failing open.
   - `KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(...)` forces `DeviceRole.KITCHEN` and `forceOpenKitchenQueue = true` whenever either cloud binding is `KITCHEN`, local config is `KITCHEN`, or an unknown/reinstalled device signs into a shop where active KDS + PIN lock (`lockUnknownDevicesToKitchen`) is enabled without trusted counter proof.

3. **Biometric, Forgot-PIN & Route Isolation (`AuthScreen.kt`, `SettingsPasscodeGate.kt`, `AppShell.kt`, `MainViewModel.kt`, `KdsSettingsPane.kt`):**
   - When `allowBiometricUnlock == false` or `allowForgotPinReset == false`, `AuthScreen` and `SettingsPasscodeGate` hide all fingerprint prompts/buttons and Forgot-PIN / Verify-with-Google recovery buttons, displaying localized owner-only PIN recovery notices (`auth_owner_recovery_only_notice`, `settings_owner_recovery_only_notice`).
   - `AuthenticatedNavRoot` blocks deep links (`deepLinkTab`), widgets (`widgetRoute`), draft auto-restore, `ROUTE_NEW_ORDER_PATTERN`, `ROUTE_PAYMENT_QUICK`, and `ROUTE_PAYMENT` whenever `isDedicatedKitchenMode` is active, popping safely back to `ROUTE_SHELL` (`KitchenQueueScreen`).
   - Wired Tablet `NavigationRail` Settings item through `requestSelectTab(TopTab.SETTINGS)`.

---

## PoC Verification

### Reinstall / Data-Wipe Attack Scenario Verification
1. **Setup (Owner Counter Phone 1):** Owner enables Settings PIN (`PBKDF2`), enables Kitchen Display Mode + Owner PIN Guardrail, and remains `COUNTER` (`ShopKdsPolicy.kdsEnabled = true`, `ownerPinGuardEnabled = true`, `lockUnknownDevicesToKitchen = true`; Phone 1 bound as `COUNTER`, `trustedCounter = true`).
2. **Provision Kitchen Handset (Phone 2):** Owner signs into same shop Gmail on Phone 2, switches Phone 2 to `DeviceRole.KITCHEN` -> writes `/shops/{shopId}/devices/{kdev_phone2}` with `role = "KITCHEN", trustedCounter = false`.
3. **Exploit Attempt (Uninstall / Clear Data on Phone 2):** All `kadai_kds_prefs` files on Phone 2 are wiped; Phone 2 launches fresh, user taps **Continue with Google** using the same shop Gmail.
   - **Observed Behavior:** `AppShell` invokes `fetchReturningUserSecurityPrefs(..., deviceKey = kdev_phone2, preferServer = true)` -> `KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(...)` returns `effectiveRole = KITCHEN`, `forceOpenKitchenQueue = true`, `allowBiometricUnlock = false`, `allowForgotPinReset = false` -> Phone 2 enters locked `KitchenQueueScreen` directly with zero access to Counter, Orders, Billing, Sales, or Settings.
4. **Secondary Bypass Checks:**
   - Attempting **Counter** exit triggers `OwnerPinGuardDialog` requiring the 4-digit Owner PIN (verified via `authorizeCounterRoleAfterPinVerified()` only on success).
   - `AuthScreen` & `SettingsPasscodeGate` on a restricted Kitchen device hide `auth_forgot_password_button`, `auth_use_fingerprint_button`, `auth_fingerprint_unlock_button`, `auth_verify_google_continue_button`, `forgot_passcode_button`, and `unlock_settings_fingerprint_button` (verified via Robolectric Compose UI tests).
   - Offline server fetch failure triggers `OfflineSecurityVerificationGate` instead of unlocking Counter access.

### Automated Command Results
| Verification Command / Action | Result | Details |
| --- | --- | --- |
| `rpc_action(fax.DeployRules)` | **PASS** | Updated `firestore.rules` deployed cleanly to live Firebase project `gen-lang-client-0037765315`. |
| `./gradlew :app:testDebugUnitTest --console=plain` | **PASS** | **`25` suites, `173` tests, `0` failed, `0` errors, `0` skipped** (includes 9 new security/UI checks in `KitchenReinstallSecurityTest.kt`). |
| `compile_applet` | **PASS** | Applet compiled cleanly with zero Kotlin errors. |
| `./gradlew :app:assembleDebug --console=plain` | **PASS** | Built debug APK (`app/build/outputs/apk/debug/app-debug.apk`, `24,232,946` bytes). |
| `./gradlew :app:assembleRelease --console=plain` | **Partial (Signing Key External)** | `compileReleaseKotlin`, `minifyReleaseWithR8`, `optimizeReleaseResources`, `lintVitalAnalyzeRelease`, and `lintVitalRelease` all **PASSED**; `:app:packageRelease` requires external `my-upload-key.jks` (`KEYSTORE_PATH`). `BuildConfig.java` verified: `VERSION_CODE = 14`, `VERSION_NAME = "1.4.1"`, `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `RELEASE_READ_TOKEN = ""`. |
| `grep -rnE "signInAnonymously\|signInWithEmailAndPassword" app/src/main/` | **PASS** | `NO_FORBIDDEN_AUTH_CALLS` (zero matches). |
| `node --test firestore.test.js` | **EMULATOR-REQUIRED** | `0/12` executed in container because no local Firestore Emulator (`127.0.0.1:8080`) is running (`TypeError: fetch failed`); run against local Firebase Emulator Suite to exercise all 12 rules assertions including `ShopKdsPolicy` and `ShopDeviceBinding`. |
