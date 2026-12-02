# KadaiOrder

Lightweight multi-device restaurant management Android app built with Kotlin, Jetpack Compose, Material 3, Firebase Auth (Google Sign-In via Jetpack Credential Manager), and Cloud Firestore.

## Features
- **Home KPI Dashboard**: Live active order count, free/total seat count, today's completed orders, and **Sales Today** with an instant eye visibility toggle (`₹ •••••` privacy mask).
- **Order Taking**: Step-by-step Dine-In (interactive table & chair picker) and Takeaway (`T-001`) flows, inline search, category chips, and seat-conflict resolution.
- **Orders & Payments**: Two-pane tablet / single-pane phone layout for active & completed orders, Cash change calculator, and UPI payments with a toggle between **Dynamic Generated UPI QR** and an uploaded **Backup QR Image**.
- **Sales Analytics**: Daily and custom date-range KPIs, 7-day/period bar chart, Top Categories and Top Items breakdowns, plus Cash vs UPI and Dine-In vs Takeaway splits.
- **Multi-Language**: English, Tanglish (`தங்கிலீஷ்`), and Hinglish (`हिंग्लिश`).

## Authentication & Security Architecture
- **Separated Sessions**:
  - **Application Login Session**: Powered by Firebase Auth + Google Sign-In (`CredentialManager`). Switching to Chrome/WhatsApp or sleeping the phone keeps the active app login intact; explicit logout clears all temporary auth state and forces interactive login on the next sign-in.
  - **Protected Settings Session (15-Minute Monotonic Window)**: `SettingsSessionManager` tracks protected Settings unlock timestamps via `SystemClock.elapsedRealtime()` and binds authorization strictly to the active Firebase `uid`. Leaving Settings or switching tabs preserves the remaining 15-minute window; elapsed >= 15 min, account switch, or logout immediately locks Settings.
- **Passcode & Biometrics**:
  - Settings passcodes are salted with 16-byte `SecureRandom` and derived with `PBKDF2WithHmacSHA256` (100,000 iterations) in `PinSecurity.kt`, verified in constant time via `MessageDigest.isEqual` (with transparent upgrade of legacy SHA-256 hashes).
  - Supports Android `BiometricPrompt` fingerprint unlock with passcode fallback and Google re-authentication passcode reset.
  - No `SharedPreferences` secrets; `backup_rules.xml` and `data_extraction_rules.xml` exclude local prefs and databases; PII and detailed error JSONs are redacted from release logs.

## Performance & Display Optimization
- Configures the highest available `Display.Mode` refresh rate at active resolution in `MainActivity.kt` (adapting smoothly from 60 Hz devices up to 90/120+ Hz panels).
- Async off-main-thread Base64 & ZXing QR decoding (`Dispatchers.Default`) backed by a 12 MB byte-bounded `LruCache` in `ImageUtils.kt`.
- Single-pass sales aggregation in `MainViewModel.computeAnalyticsForRange`, `derivedStateOf` cart tracking in `NewOrderScreen.kt`, and typed Lazy layouts across screens.

## Build & Verification
```bash
# Run JVM unit & authentication session tests
gradle :app:testDebugUnitTest

# Build debug APK
gradle :app:assembleDebug
```
