# Security Review & Credential Audit Summary

> **Last Reviewed:** `2026-12-25` · **Applies To:** `KadaiOrder v1.4.1` (`versionCode = 14`, `com.aistudio.kadaiorder.rkmpxq`) · **Docs Hub:** [`../README.md`](../README.md) · **PoC Walkthrough:** [`../../walkthrough.md`](../../walkthrough.md)

This review covers KadaiOrder across environment/secrets hygiene, route & Firestore access protection, input sanitization, rate limiting, dependencies, and signing/credential validity—without modifying production Firestore `/users/{userId}` rules, Google Sign-In/cold-start unlock, hotel/retail workflows, or signing keystores.

## 1. Environment Variables, Tokens & Key Audit (`2026-12-20`)
*No secret values are stored or printed in documentation, source code, XML resources, or Gradle files.*

| Item | Location | Status | Validity / Notes |
| --- | --- | --- | --- |
| `RELEASE_REPO_OWNER` / `RELEASE_REPO_NAME` | `.env` (gitignored) | **Present & Valid** | Resolves to `jebasagnel/kadaiorder-releases` (public HTTP 200 on `v1.4.1` ID `497356121`) |
| `RELEASE_READ_TOKEN` | `.env` (gitignored) | **Action Required (Clear)** | Excluded from `BuildConfig` (`""`) via `secrets.ignoreList` so public APKs carry zero tokens; clear in AI Studio Secrets since `kadaiorder-releases` is public (currently holds an expired/revoked `github_pat_` returning HTTP 401) |
| `RELEASE_PUBLISH_TOKEN` | AI Studio Secrets / GitHub | **Action Required (Rotate)** | Excluded from `BuildConfig` AND scanned by `publish_release.py` (`Leaked token entries = []` for `v1.4.1`); **rotate `kadaiorder-publisher` in GitHub** and save the rotated value in AI Studio Secrets |
| `GEMINI_API_KEY` | `.env.example` | Placeholder (unused) | App does not call Gemini API |
| Firebase config | `app/google-services.json` | **Present & Valid** | Project `gen-lang-client-0037765315`, pkg `com.aistudio.kadaiorder.rkmpxq`, API key & OAuth clients present, `debug.keystore` SHA-1 (`89:C4:FD:...:DB:C9`) registered |
| Signing keystore | `debug.keystore` / `debug.keystore.base64` | **Present & Valid** | Match each other; valid until **`2054-04-19`**; SHA-256 `99:42:A6:4A:EB:B5:B2:C7:0B:47:FC:0A:1C:10:BD:B8:4F:22:8E:72:37:12:3F:E3:26:7F:19:41:1A:3D:34:64` |
| Production upload key | `my-upload-key.jks` / `KEYSTORE_PATH` | External (unprovisioned in container) | Preserved intact in `app/build.gradle.kts`; `:app:packageRelease` requires upload keystore |
| Release `BuildConfig` | `app/build/generated/source/buildConfig/release/com/example/BuildConfig.java` | **Locked Down (`v1.4.1`)** | `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `VERSION_CODE = 14`, `VERSION_NAME = "1.4.1"`, `RELEASE_PUBLISH_TOKEN` absent, `RELEASE_READ_TOKEN = ""`; zero forbidden auth calls (`signInAnonymously`/`signInWithEmailAndPassword`) |

## 2. Route & Access Protection
- **Cloud Firestore (`firestore.rules`, deployed `2026-12-25`)**: Authenticated `isOwner(userId)` / `isOwner(shopId)` isolation and verified `allowedEmails()` checks across `/users/{userId}` and subcollections (`categories`, `items`, `tables`, `orders`), plus `/shops/{shopId}/tickets/{ticketId}`, `/shops/{shopId}/deltas/{deltaId}`, `/shops/{shopId}/config/kds` (`ShopKdsPolicy`), and `/shops/{shopId}/devices/{deviceKey}` (`ShopDeviceBinding`, enforcing `!(role == 'KITCHEN' && trustedCounter == true)`). Debug-only preview sandbox telemetry writes strictly to isolated write-only `/preview_audits/{sessionId}` (`allow read, delete: if false`, `env == "ai_studio_preview"`, `sessionId` matching `^preview_[a-zA-Z0-9_\-]+$`).
- **Fail-Closed Shared-Gmail Kitchen-Device Reinstall Protection (`KitchenDeviceSecurityPolicy.kt`, `KdsPrefs.kt`, `AppShell.kt`, `AuthScreen.kt`, `SettingsPasscodeGate.kt`, `MainViewModel.kt`)**:
  - Salted per-shop one-way SHA-256 device keys (`kdev_<32-hex>`, derived from `Settings.Secure.ANDROID_ID` without exposing raw hardware IDs) bind Kitchen handsets in Firestore so uninstalling/wiping `kadai_kds_prefs` and re-authenticating with the shop Gmail cannot revert a Kitchen handset into `COUNTER` mode.
  - Fresh sign-in forces server policy/binding verification (`preferServer = true`) and blocks behind `OfflineSecurityVerificationGate` if unreachable offline.
  - Locked Kitchen devices disable device fingerprint biometrics (`allowBiometricUnlock = false`), disable shared-Gmail Forgot-PIN resets (`allowForgotPinReset = false`), block deep links / widget jumps / draft auto-restore / Counter/Payment routes, require the 4-digit Owner PIN via `authorizeCounterRoleAfterPinVerified()` to exit to Counter, and keep Tablet `NavigationRail` Settings gated via `requestSelectTab`.
- **AuthGateway Isolation (`AuthGateway.kt`)**: Release APKs compile `BuildConfig.PREVIEW_SANDBOX_AUTH = false` and strictly bind `RealFirebaseAuthGateway` (Google Sign-In via `CredentialManager` + biometric/PIN cold-start unlock + UID-bound 15-minute `SettingsSessionManager`).
- **Payment Route & Mutation Guards**: `ROUTE_PAYMENT/{orderId}` validates `InputSanitizer.isValidDocumentId(orderId)`, `order.statusEnum == OrderStatus.ORDERED`, and `!isDedicatedKitchenMode`; logout clears Home Screen widgets via `KadaiWidgetUpdater.refreshAll`.
- **Backup Exclusions**: `backup_rules.xml` and `data_extraction_rules.xml` exclude `sharedpref`, `database`, `combos`, and `dietary` per-user files from Android Auto Backup and device-to-device transfer (with Kitchen-role persistence now anchored in cloud Firestore `ShopKdsPolicy`/`ShopDeviceBinding`).

## 3. Form Sanitization & Injection Protection
- No `WebView`, `Html.fromHtml`, raw SQLite queries, or shell commands. Dynamic UPI URIs use `Uri.Builder`; local combos/dietary/draft codecs use structured `JSONObject`/`JSONArray`; CSV exports neutralize spreadsheet formula injection (`SalesReportExporter.kt`).
- `InputSanitizer.kt` strips ASCII control chars and Unicode BiDi override/isolate controls, collapses excess whitespace, enforces max lengths, clamps quantities (`1..99`) and totals (`1..99_999_999` paise), and validates Firestore document IDs (`isValidDocumentId`).

## 4. Rate Limits, Replay Safety & Concurrency
- No custom backend HTTP APIs or CORS headers; direct official Firebase Auth & Cloud Firestore SDKs + read-only GitHub Releases HTTPS host allowlist (`GitHubHostValidator`).
- `PinAttemptLimiter.kt` enforces a 30-second monotonic cooldown after 5 consecutive wrong PIN attempts across Settings unlock, PIN change, and account deletion.
- `OrderReplaySyncEngine.kt` guards replay with a `Mutex` and caps `PERMISSION_DENIED` auth token refresh retries to **at most 1** per replay pass.
- In-flight double-tap guards protect order line mutations, item additions, cancellations, payment confirmation, and exit navigation.

## 5. Dependencies & Packages
- Every active `implementation` dependency in `gradle/libs.versions.toml` and `app/build.gradle.kts` is actively used (Compose BOM, Material 3, Navigation Compose, Lifecycle, Room v3, WorkManager `work-runtime-ktx`, Jetpack Glance `glance-appwidget`/`glance-material3`, Performance Metrics `JankStats`, Firebase Auth & Firestore, Credential Manager + Google ID, Biometric, ZXing Core, Kotlin Coroutines). Build plugin `com.google.devtools.ksp` updated to `2.3.6` (`2026-12-22`) to resolve the headless `AWT-EventQueue-0` NPE. Unused template libraries remain commented out.

## 6. Related Security Test Verification
See [`../test-cases/10-security-firestore-rules-and-navigation.md`](../test-cases/10-security-firestore-rules-and-navigation.md) and [`../../walkthrough.md`](../../walkthrough.md) for all mapped automated unit/Robolectric tests (`KitchenReinstallSecurityTest`, `AuthGatewayIsolationTest`, `SecurityAndAddItemsTest`, `HolisticAuditAndRegressionTest`) and Firestore emulator rules tests (`firestore.test.js`, 12 checks).
