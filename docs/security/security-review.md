# Security Review & Credential Audit Summary

> **Last Reviewed:** `2026-12-20` · **Applies To:** `KadaiOrder v1.3.1` (`versionCode = 12`, `com.aistudio.kadaiorder.rkmpxq`) · **Docs Hub:** [`../README.md`](../README.md)

This review covers KadaiOrder across environment/secrets hygiene, route & Firestore access protection, input sanitization, rate limiting, dependencies, and signing/credential validity—without modifying production Firestore `/users/{userId}` rules, Google Sign-In/cold-start unlock, hotel/retail workflows, or signing keystores.

## 1. Environment Variables, Tokens & Key Audit (`2026-12-20`)
*No secret values are stored or printed in documentation, source code, XML resources, or Gradle files.*

| Item | Location | Status | Validity / Notes |
| --- | --- | --- | --- |
| `RELEASE_REPO_OWNER` / `RELEASE_REPO_NAME` | `.env` (gitignored) | **Present & Valid** | Resolves to `jebasagnel/kadaiorder-releases` (public HTTP 200 on `v1.3.1`) |
| `RELEASE_READ_TOKEN` | `.env` (gitignored) | **Present & Valid** | HTTP 200 on `/releases/latest`, expires **`2027-03-15 05:08:27 UTC`** |
| `RELEASE_PUBLISH_TOKEN` | `.env` (gitignored) | **Present & Valid** | HTTP 200 with push/admin permissions, expires **`2027-03-15 05:08:27 UTC`**; excluded from `BuildConfig` via `secrets.ignoreList` |
| `GEMINI_API_KEY` | `.env.example` | Placeholder (unused) | App does not call Gemini API |
| Firebase config | `app/google-services.json` | **Present & Valid** | Project `gen-lang-client-0037765315`, pkg `com.aistudio.kadaiorder.rkmpxq`, API key & OAuth clients present, `debug.keystore` SHA-1 (`89:C4:FD:...:DB:C9`) registered |
| Signing keystore | `debug.keystore` / `debug.keystore.base64` | **Present & Valid** | Match each other; valid until **`2054-04-19`**; SHA-256 `99:42:A6:4A:EB:B5:B2:C7:0B:47:FC:0A:1C:10:BD:B8:4F:22:8E:72:37:12:3F:E3:26:7F:19:41:1A:3D:34:64` |
| Production upload key | `my-upload-key.jks` / `KEYSTORE_PATH` | Not configured | Expected for current AI Studio distribution signing |
| Release `BuildConfig` | `app/build/generated/.../BuildConfig.java` | **Locked Down** | `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `RELEASE_PUBLISH_TOKEN` absent *(note: embedded `RELEASE_READ_TOKEN` fell back to placeholder during the `v1.3.1` timeout; harmless while repo is public)* |

## 2. Route & Access Protection
- **Cloud Firestore (`firestore.rules`)**: Authenticated `isOwner(userId)` isolation and verified `allowedEmails()` checks across `/users/{userId}` and subcollections (`categories`, `items`, `tables`, `orders`). Debug-only preview sandbox telemetry writes strictly to isolated write-only `/preview_audits/{sessionId}` (`allow read, delete: if false`, `env == "ai_studio_preview"`, `sessionId` matching `^preview_[a-zA-Z0-9_\-]+$`).
- **AuthGateway Isolation (`AuthGateway.kt`)**: Release APKs compile `BuildConfig.PREVIEW_SANDBOX_AUTH = false` and strictly bind `RealFirebaseAuthGateway` (Google Sign-In via `CredentialManager` + biometric/PIN cold-start unlock + UID-bound 15-minute `SettingsSessionManager`).
- **Payment Route & Mutation Guards**: `ROUTE_PAYMENT/{orderId}` validates `InputSanitizer.isValidDocumentId(orderId)` and `order.statusEnum == OrderStatus.ORDERED`; logout clears Home Screen widgets via `KadaiWidgetUpdater.refreshAll`.
- **Backup Exclusions**: `backup_rules.xml` and `data_extraction_rules.xml` exclude `sharedpref`, `database`, `combos`, and `dietary` per-user files from Android Auto Backup and device-to-device transfer.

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
See [`../test-cases/10-security-firestore-rules-and-navigation.md`](../test-cases/10-security-firestore-rules-and-navigation.md) for all mapped automated unit tests (`AuthGatewayIsolationTest`, `SecurityAndAddItemsTest`, `HolisticAuditAndRegressionTest`) and Firestore emulator rules tests (`firestore.test.js`).
