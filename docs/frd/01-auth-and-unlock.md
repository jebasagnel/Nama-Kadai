# FRD-01: Authentication & Cold-Start Unlock

**Primary Files**: `app/src/main/java/com/example/ui/auth/AuthScreen.kt`, `app/src/main/java/com/example/security/SessionGateViewModel.kt`, `app/src/main/java/com/example/ui/navigation/AppShell.kt`

**Related Test Cases**: [`../test-cases/01-auth-and-unlock.md`](../test-cases/01-auth-and-unlock.md)

## 1. Purpose
Provide one unified, branded entry screen serving both **First-Time Google Sign-In** and **Cold-Start App Unlock** for returning owners while keeping the persisted Firebase Auth session (`FirebaseAuth.getInstance().currentUser`) and offline Firestore SQLite cache intact across app restarts.

## 2. Entry States & Cold-Start Logic
- **In-Memory Session Lock (`SessionGateViewModel`)**:
  - `isSessionUnlocked: StateFlow<Boolean>` starts `false` on every fresh OS process launch (non-persisted).
  - Splash overlay holds UI rendering briefly until Firebase Auth resolves `currentUser` and returning security flags (`settingsPinHash`, `biometricEnabled`) so authenticated content never flashes prematurely.
- **Account Scope Isolation (`AccountScopeTracker`)**:
  - Preserves local Firestore cache and pending offline writes when the same `uid` reopens the app.
  - Clears local Firestore persistence if a different `uid` logs in without a clean logout.

## 3. UI Modes (Unified Branded Layout)
1. **First-Time Sign-In (`currentUser == null`)**:
   - Displays hero banner (`hero_auth`), KadaiOrder emblem, language selector (**English**, **Tanglish**, **Hinglish**), and **Continue with Google** CTA (`CredentialManager` + `GetSignInWithGoogleOption`).
   - Suppresses automatic Credential Manager prompt if `AuthSessionCoordinator.shouldSkipAutoSignIn()` is active after an explicit logout.
2. **Returning Customer Unlock (`currentUser != null && !isSessionUnlocked`)**:
   - Reuses the exact branded login card and hero artwork while hiding first-time language controls.
   - Displays signed-in Gmail (`currentUser.email`) cleanly in the card.
   - Supports **Device Biometric / Screen Lock** (`BiometricPrompt` with `BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`), triggered automatically if biometric unlock is enabled, **App Password / PIN** verification (`PinSecurity` PBKDF2-HMAC-SHA256), and a primary **Verify with Google** button (`auth_verify_google_continue_button`) whenever neither biometric nor PIN is available.
   - Brand-new allowlisted accounts whose server check confirms no Firestore profile (`profileConfirmedMissing`) and no PIN yet, or newly allowlisted sessions retrying `PERMISSION_DENIED`, bypass the returning lock gate into `GuidedSetupScreen` or `ErrorStateHost` (`Try again` force-refreshes the Firebase ID token before re-subscribing).
   - **Forgot Password**: Re-authenticates via Google Sign-In matching the signed-in email (`isMatchingGoogleEmail`); upon verification, unlocks the session and sets `pendingPasswordResetPrompt = true` so the user can set a new passcode. *(Disabled when `allowForgotPinReset == false` on restricted Kitchen devices so shared-Gmail staff cannot reset the Owner PIN.)*
   - **Switch Account / Sign Out**: Signs out explicitly (`AuthSessionCoordinator.markExplicitLogout()`), clears settings authorization, and resets to First-Time Sign-In.
3. **Fail-Closed Kitchen-Device Reinstall Gate (`KitchenDeviceSecurityPolicy.kt`, `KdsPrefs.kt`, `AppShell.kt`)**:
   - Fresh Google Sign-In never unlocks `SessionGateViewModel` directly; `AppShell` invokes `fetchReturningUserSecurityPrefs(uid, deviceKey, preferServer = true)` where `deviceKey` (`kdev_<32-hex>`) is derived via salted SHA-256 of `Settings.Secure.ANDROID_ID` per shop UID.
   - If Firestore verification fails offline, `OfflineSecurityVerificationGate` (`security_verify_offline_card`) blocks app entry with **Retry verification** (`retry_verification_button`) and **Switch Account / Sign Out** (`offline_gate_switch_account_button`).
   - If the cloud device binding is `KITCHEN` or an unknown/wiped handset signs in under active KDS + Owner PIN lock (`lockUnknownDevicesToKitchen`), `resolvePostAuthDeviceState` locks the handset directly into `KitchenQueueScreen` (`DeviceRole.KITCHEN`), disables `BiometricPrompt` (`allowBiometricUnlock = false`) and Google forgot-PIN resets (`allowForgotPinReset = false`), displays `auth_owner_recovery_only_notice`, and requires the 4-digit Owner PIN (`authorizeCounterRoleAfterPinVerified()`) to unlock Counter mode.

## 4. Security & Privacy Rules
- **AuthGateway Isolation (`AuthGateway.kt`, `PreviewAuditTracker.kt`)**:
  - `RealFirebaseAuthGateway` is always bound in `release` builds (`BuildConfig.PREVIEW_SANDBOX_AUTH = false` at compile time), keeping published APKs strictly locked behind Google Sign-In and `isOwner(userId)` / `isAllowedEmail()` Firestore rules.
  - Debug-only preview builds (`BuildConfig.PREVIEW_SANDBOX_AUTH = true`) support `PreviewSandboxAuthGateway` to inspect unreleased UI without login, logging isolated write-only audit records strictly under `/preview_audits/{sessionId}` (`env = "ai_studio_preview"`) and never writing to live `/users/{userId}` data.
- **Widget Sign-Out Hygiene**: Explicit logout calls `KadaiWidgetUpdater.refreshAll(context.applicationContext)` after cache teardown so signed-out Home Screen widgets clear immediately.
- Never calls `FirebaseAuth.getInstance().signOut()` in `onCleared()` or app close.
- Email/provider PII and raw stack traces are redacted from release logs (`FirestoreErrorHandler`, `AuthScreen`).
