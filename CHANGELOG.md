# Changelog

## Unreleased / Audit & Hardening Release

### Authentication & Security
- Separated **Application Login Session** (persistent Firebase Auth across app switches) from **Protected Settings Authorization** (UID-bound 15-minute monotonic `elapsedRealtime()` window via `SettingsSessionManager`).
- Retired intrusive whole-app background lock (`AppLockOverlay` and `BackgroundLockGuard`) and removed `appLockEnabled` toggles across UI, models, repository, and schema docs.
- Added `AuthSessionCoordinator` so explicit logout clears Settings authorization, disables one-tap auto-login (`setAutoSelectEnabled(false)`), and forces fresh interactive + Settings auth even when re-logging into the same Gmail account.
- Upgraded Settings passcode hashing from unsalted SHA-256 to salted **PBKDF2-HMAC-SHA256** (`v2:100000:<saltHex>:<hashHex>`) with constant-time verification and automatic silent upgrade of legacy hashes.
- Redacted email/provider PII and debug payloads from release logs (`FirestoreErrorHandler.kt`, `AuthScreen.kt`) and excluded `sharedpref`/`database` domains in `backup_rules.xml` and `data_extraction_rules.xml`.

### UX & Performance
- Added an accessible eye visibility toggle on the Home **Sales Today** KPI card (`home_sales_visibility_toggle`) to mask/unmask revenue (`₹ •••••`).
- Added high-refresh-rate `Display.Mode` negotiation in `MainActivity.kt` (adapting from 60 Hz up to device max FPS).
- Moved Base64 image & dynamic UPI QR generation off the UI thread (`Dispatchers.Default`), replaced `ImageUtils` cache with a 12 MB byte-sized `LruCache`, fixed `NewOrderScreen` `derivedStateOf` cart tracking, optimized `computeAnalyticsForRange` to single-pass, and tightened navigation transitions.

### Modularity, Tests & Documentation
- Split `OrdersAndPaymentScreens.kt` (1,260 lines) into `OrdersScreen.kt`, `OrderDetailPane.kt`, and `PaymentScreen.kt`.
- Split `SettingsScreen.kt` (1,866 lines) into `SettingsScreen.kt`, `SettingsPasscodeGate.kt`, `AccountAndSecurityPanes.kt`, `MenuAndTableSettingsPanes.kt`, and `StoreConfigAndBackupPanes.kt`.
- Added offline unit test suite `AuthAndSessionTest.kt` (`AUTH-01`..`AUTH-18` + snapshot/business day regressions) and updated `ExampleRobolectricTest.kt` for offline JVM test execution.
- Added `README.md` and `CHANGELOG.md`.
