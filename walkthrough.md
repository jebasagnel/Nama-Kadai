# Security Summary

This review covers KadaiOrder (`com.aistudio.kadaiorder.rkmpxq`) across all five requested security areas while leaving existing Firestore security rules (`firestore.rules`), `allowedEmails()` checks, Google Sign-In/cold-start unlock, hotel/retail workflows, Table Management mode, and Combos behavior unchanged.

## 1. Environment Variables & Secrets
- **Finding**: No secret keys or credentials are hardcoded in Kotlin source, XML resources, or Gradle files. `.gitignore` already excludes `.env`, `local.properties`, and `debug.keystore`.
- **Verification**: Audited `BuildConfig` usage (`BuildConfig.DEBUG` only) and `app/build.gradle.kts`; unused `.env.example` keeps only a template placeholder (`GEMINI_API_KEY=your_api_key_here`).
- **Action Taken**: Verified clean; no code change needed.

## 2. Route & Access Protection
- **Finding**: Cloud access in `firestore.rules` already enforces authenticated `isOwner(userId)` isolation and verified `allowedEmails()` checks. App navigation (`AppShell.kt`) gates user data behind Firebase Auth, biometric/passcode cold-start unlock, and the UID-bound 15-minute `SettingsSessionManager` window.
- **Hardening Applied**:
  - Guarded `ROUTE_PAYMENT/{orderId}` entry in `AppShell.kt` (`InputSanitizer.isValidDocumentId(orderId)` and `order?.statusEnum == OrderStatus.ORDERED`) so completed or malformed order IDs cannot reopen billing while keeping live receipt confirmation intact during active checkout.
  - Added explicit `order.statusEnum == OrderStatus.ORDERED` preconditions in `MainViewModel.completePayment` and `RestaurantRepository` payment/cancel operations.
  - Added `<exclude domain="file" path="combos" />` in `backup_rules.xml` and `data_extraction_rules.xml` alongside `sharedpref`/`database` exclusions so per-user local files are not leaked via Android Auto Backup or device-to-device transfer.

## 3. Form Sanitization & Injection Protection
- **Finding**: The app does not use `WebView`, HTML rendering (`Html.fromHtml`), raw SQLite queries, or shell commands; dynamic UPI URIs use `Uri.Builder`, and local combos use structured `JSONObject`/`JSONArray`.
- **Hardening Applied**:
  - Created `InputSanitizer.kt` to strip ASCII control characters (`0x0000..0x001F`, `0x007F`), Unicode bidirectional override/isolate controls (`U+202A..U+202E`, `U+2066..U+2069`, `U+200E`, `U+200F`), collapse excess whitespace, enforce max lengths, and validate Firestore document IDs (`isValidDocumentId` rejects blank, `/`, `\`, `.`, `..`, oversized, or control-character IDs).
  - Applied `InputSanitizer` and numeric/quantity bounds (`1..99` line quantity, `1..99_999_999` paise total, `take(100)` line limit) across `OrderLine.toMap()`, `ComboStore.kt` (`ComboJsonCodec.decode`), `QrCodeUtils.buildUpiPaymentUri`, `RestaurantRepository.kt`, and `MainViewModel.kt`.

## 4. Rate Limits, API Endpoints & CORS
- **Finding**: KadaiOrder does not expose or call any custom HTTP backend endpoints, REST/Retrofit/Ktor APIs, or CORS headers; it communicates directly through the official Firebase Auth and Cloud Firestore Android SDKs.
- **Hardening Applied**:
  - Added `PinAttemptLimiter.kt` (monotonic `elapsedRealtimeMs` cooldown locking for 30 seconds after 5 consecutive wrong PIN entries) in `SettingsPasscodeGate.kt` and `AccountAndSecurityPanes.kt` (Settings unlock, PIN change, and account deletion PIN prompt), resetting on valid unlock or Google re-verification reset.
  - Added in-flight double-tap submission guards (`isMutatingOrder` and `isSubmittingAdd`) in `OrderDetailPane.kt` so rapid taps cannot send duplicate Firestore updates or cancellations.

## 5. Dependencies & Packages
- **Finding**: Reviewed `gradle/libs.versions.toml` and `app/build.gradle.kts`. Every active `implementation` dependency is verified as used in production code (Compose BOM, Material 3, Navigation Compose, Lifecycle, Performance Metrics `JankStats`, Firebase Auth & Firestore, Credential Manager + Google ID, Biometric, ZXing Core, Kotlin Coroutines). Unused template libraries remain commented out, and build plugins remain unchanged for stability.

---

## PoC Verification

1. **Control & BiDi Character Sanitization (`InputSanitizer` & `OrderLine.toMap`)**:
   - **Check**: Supplied text containing null bytes (`\u0000`), bell (`\u0007`), and right-to-left override (`\u202E`) plus negative price and `999` quantity.
   - **Result**: Verified via `SecurityAndAddItemsTest` that dangerous characters are stripped cleanly, whitespace is normalized, price clamps to non-negative bounds, and quantity clamps to `1..99`.
2. **Document ID Boundary Check (`InputSanitizer.isValidDocumentId`)**:
   - **Check**: Supplied empty IDs, `.`, `..`, path separators (`users/123`, `users\123`), oversized strings (129+ chars), and control/BiDi IDs.
   - **Result**: Verified all malformed IDs are rejected before repository writes/routes while standard IDs (`order_123-abc`) pass.
3. **PIN Brute-Force Lockout (`PinAttemptLimiter`)**:
   - **Check**: Simulated 5 consecutive failed PIN attempts using an injectable monotonic clock.
   - **Result**: Verified attempts 1–4 allow retry, attempt 5 triggers a 30-second lockout (`remainingCooldownSeconds()` counts down cleanly), and unlocking or resetting restores immediate access.
4. **Add Items Modal Category & Search Filtering (`filterAddItemsCatalog`)**:
   - **Check**: Tested `All`, category-specific chips, `Combos` chip with Combos ON/OFF, and keyword search across items and combos.
   - **Result**: Verified exact filtering behavior and localized button/empty-state strings in `SecurityAndAddItemsTest` and `ExampleRobolectricTest`.
