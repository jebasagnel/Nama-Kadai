# Test Execution & Release Traceability Log

Chronological audit trail linking every KadaiOrder release to the exact date/time, pre-release version, post-release version, test suites executed, statuses, and artifact evidence.

> **Honesty Rule:** Never mark `EMULATOR-REQUIRED` or `MANUAL-REQUIRED` checks as `PASS` unless they were actually executed and verified in that environment.

---

## `v1.4.2` (`versionCode = 15`)

| Field | Value |
| --- | --- |
| **Date / Time** | `2026-12-26 00:30 PST` (`2026-12-26 08:30 UTC`) |
| **Current Version (Before Release)** | `v1.4.1` (`versionCode = 14`) |
| **Target Version (Unchanged)** | **`v1.4.2`** (`versionCode = 15`) |
| **Release Status** | **UNPUBLISHED** (Hard-QA Audit Passed; no GitHub Release or Play Store upload run) |
| **Unit & Robolectric Tests** | **`PASS`** — `./gradlew :app:testDebugUnitTest --console=plain` → **26 suites, 188 tests, 0 failed, 0 errors, 0 skipped** (includes 6 new hard-QA regression tests in `KitchenAlertsAndHapticsTest.kt` verifying `OUT_OF_STOCK` re-add stays on bill without reconciler strip, `resolveConflictWithTable` KDS ticket emit, first-seen `rev >= 2` `ADD_ON` alert + `reset()`, `SERVED` clearing stale `needsAck`/deltas, duplicate `lineKey` aggregation, and `360dp` narrow-phone `TopAppBar` layout/touch targets) |
| **Compilation & Debug APK** | **`PASS`** — `compile_applet` and `./gradlew :app:assembleDebug` succeeded; `res/raw/kitchen_soft_chime.wav` (`34,442` bytes) confirmed packaged inside `app-debug.apk` |
| **Firestore Rules Emulator** | **`PASS`** — `firebase emulators:exec --only firestore 'FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js'` → **12 tests, 12 passed, 0 failed, 0 skipped** (live rules already deployed in `v1.4.2`) |
| **Key Changes Verified** | Mid-meal & post-`SERVED` add-on reopening with `+N` badge, `OUT_OF_STOCK` re-add mutex race fix + authoritative Room re-read, `resolveConflictWithTable` KDS ticket emit, `kitchenAlertTracker.reset()` on listener restart, first-seen `rev >= 2` `ADD_ON` alerts, stale `needsAck`/delta cleanup on `SERVED`, duplicate `lineKey` aggregation, leak-safe `MediaPlayer` + balanced soft chime (`kitchen_soft_chime.wav`, `0.85f` foreground volume, `kadai_kitchen_orders_soft_channel`), stacked `360dp`-safe Kitchen `TopAppBar`, minimal `>= 48.dp` Light/Dark & haptics toggles (haptics default `false`), Owner-only cloud sound toggle in Settings, and Retail / Quick-Pay, Room v4, and offline sync untouched |
| **Affected Test Case Files** | [`08-settings-menu-and-tables.md`](08-settings-menu-and-tables.md), [`09-widgets-alerts-and-updates.md`](09-widgets-alerts-and-updates.md), [`10-security-firestore-rules-and-navigation.md`](10-security-firestore-rules-and-navigation.md) |
| **Not Run Yet** | Release APK build/R8 shrink/signing and GitHub/Play publishing (`PENDING` explicit release request); physical multi-phone notification loudness, vibration, and concurrent offline conflict check (`MANUAL-REQUIRED`) |

---

## `v1.4.1` (`versionCode = 14`)

| Field | Value |
| --- | --- |
| **Date / Time** | `2026-12-25 12:45 UTC` (QA/Rules) · `2026-12-25 13:32 UTC` (GitHub Release published & live verified) |
| **Current Version (Before Release)** | `v1.4.0` (`versionCode = 13`) |
| **Version After Release** | **`v1.4.1`** (`versionCode = 14`) |
| **Release Status** | **LIVE** on `jebasagnel/kadaiorder-releases` (GitHub Release ID `497356121`, `/releases/latest`) |
| **APK & Config Integrity** | Direct GitHub Release APK `5,656,530` bytes · SHA-256 `5a7b39720465c49a714127a2e6cba7095b6454fdd4277510290b66216a183a8e` · Cert SHA-256 `9942a64a...a3d3464` · Public unauthenticated download `PK\x03\x04` & SHA-256 match · Debug APK `24,232,946` bytes · Release `BuildConfig.java`: `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `VERSION_CODE = 14`, `VERSION_NAME = "1.4.1"`, `RELEASE_READ_TOKEN = ""`, `RELEASE_PUBLISH_TOKEN` absent (`Leaked token entries = []`), `NO_FORBIDDEN_AUTH_CALLS` |
| **Unit & Robolectric Tests** | **`PASS`** — `./gradlew :app:testDebugUnitTest --console=plain` → **25 suites, 173 tests, 0 failed, 0 errors, 0 skipped** (includes 13 KDS tests in `KdsModeAndSyncTest.kt`, 2 Room v4 migration tests in `RoomMigration3To4Test.kt`, and 9 reinstall-security unit/Compose UI tests in `KitchenReinstallSecurityTest.kt`) |
| **Compilation & Lint Check** | **`PASS`** — `compile_applet`, `./gradlew :app:assembleDebug`, `:app:assembleRelease`, `:app:minifyReleaseWithR8`, and `:app:lintVitalRelease` all passed cleanly |
| **Firestore Rules Deploy** | **`PASS`** — `rpc_action(fax.DeployRules)` deployed `/shops/{shopId}/config/kds` and `/shops/{shopId}/devices/{deviceKey}` rules to `gen-lang-client-0037765315` |
| **Key Changes Verified** | Kitchen Display Mode (`KdsCoordinator`, 1-tap Kitchen workflow, chef-status pill, unique synthesized Kitchen chime, partial stockout bill deduction, floating Take Order pills, Room v4 `MIGRATION_3_4`) + **Fail-Closed Shared-Gmail Kitchen-Device Reinstall Security** (`KitchenDeviceSecurityPolicy`, salted `kdev_<32-hex>` binding, server policy verification before unlock, `OfflineSecurityVerificationGate`, biometric & forgot-PIN lockout, deep-link/widget/draft-restore/Payment/Rail route guards, [`../../walkthrough.md`](../../walkthrough.md)) |
| **Affected Test Case Files** | [`01-auth-and-unlock.md`](01-auth-and-unlock.md), [`08-settings-menu-and-tables.md`](08-settings-menu-and-tables.md), [`10-security-firestore-rules-and-navigation.md`](10-security-firestore-rules-and-navigation.md) |
| **Not Run in Cloud Container** | `firestore.test.js` (`EMULATOR-REQUIRED` — 12 tests; `fetch failed` without local Firestore Emulator); physical multi-phone Google Sign-In reinstall & Play upload key signing (`MANUAL-REQUIRED` — `TC-AUTH-M05`) |

---

## `v1.4.0` (`versionCode = 13`)

| Field | Value |
| --- | --- |
| **Date / Time** | Initial publish `2026-12-22 18:04 UTC` · Clean token-free asset rebuilt, tested & replaced `2026-12-22 21:36 PST (2026-12-23 05:36 UTC)` |
| **Current Version (Before Release)** | `v1.3.1` (`versionCode = 12`) |
| **Version After Release** | **`v1.4.0`** (`versionCode = 13`) |
| **Release Status** | **LIVE** on `jebasagnel/kadaiorder-releases` (GitHub Release ID `493297662`, clean asset replaced) |
| **APK Integrity** | `5,525,454` bytes · SHA-256 `b2a00e4cbef35186ded95cea67fcbf783cd3428a2963e07b14305a44ee745d79` · Cert SHA-256 `9942a64a...a3d3464` · Public unauthenticated download `PK\x03\x04`, SHA-256 match & **`LIVE_TOKEN_HITS = []`** verified |
| **Unit & Robolectric Tests** | **`PASS`** — `./gradlew :app:testDebugUnitTest --console=plain` → **22 suites, 147 tests, 0 failed, 0 errors, 0 skipped** (re-run after `RELEASE_READ_TOKEN = ""` hardening) |
| **Compilation Check** | **`PASS`** — `:app:assembleRelease` succeeded cleanly with KSP `2.3.6` |
| **Release `BuildConfig` Check** | **`PASS`** — `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `VERSION_CODE = 13`, `VERSION_NAME = "1.4.0"`, `RELEASE_PUBLISH_TOKEN` absent, `RELEASE_READ_TOKEN = ""` (excluded via `secrets.ignoreList`), fail-closed ZIP/DEX token scanner added to `scripts/publish_release.py` |
| **Key Changes Verified** | **Fixed Sales tab crash** (`enableHorizontalScroll = false` in `sales_secondary_filter_row`), **Defensive Compose crash guards**, **Unified `SlidingSegmentedControl` / `SlidingTabIndicator`**, **Neutral Obsidian Dark Theme**, **KSP `2.3.6` fix**, Home Live Floor + Direct Table-to-Seat Selection Step 2 shortcut, **Excluded `RELEASE_READ_TOKEN` from public APK** |
| **Affected Test Case Files** | [`03-home-dashboard.md`](03-home-dashboard.md), [`04-new-order-and-menu.md`](04-new-order-and-menu.md), [`07-sales-analytics.md`](07-sales-analytics.md), [`08-settings-menu-and-tables.md`](08-settings-menu-and-tables.md) |
| **Not Run in Cloud Container** | `firestore.test.js` (`EMULATOR-REQUIRED` — 10 tests); physical device dark-mode contrast / `1.3x` font-scale / sliding visual inspection (`MANUAL-REQUIRED` — `TC-HOME-M03`, `TC-HOME-M06..M08`, `TC-NEW-M05`, `TC-SET-M06`, `TC-SET-M07`) |
| **Notes** | Initial `v1.4.0` APK (`4bc5a1ae...`) was replaced because `.env` reused the write/admin token in `RELEASE_READ_TOKEN`; **rotate that token in GitHub** and separate/clear `RELEASE_READ_TOKEN` in AI Studio Secrets. Zero changes to Room schema v3, checkout/split math, UPI QR, `PendingOrderSyncWorker`, navigation routes, `AuthGateway`, `signingConfigs`, or release guards. |

---

## `v1.3.1` (`versionCode = 12`)

| Field | Value |
| --- | --- |
| **Date / Time** | Build & tests verified `2026-12-19 02:34 PST (10:34 UTC)` · APK published & live verified `2026-12-20 04:13 PST (12:13 UTC)` |
| **Current Version (Before Release)** | `v1.3.0` (`versionCode = 11`) |
| **Version After Release** | **`v1.3.1`** (`versionCode = 12`) — *superseded by `v1.4.0`* |
| **Release Status** | Published on `jebasagnel/kadaiorder-releases` (GitHub Release ID `489991009`), superseded by `v1.4.0` |
| **APK Integrity** | `5,492,686` bytes · SHA-256 `9333bc94c98c4bb468cf1b79a8c6cc2c257b2c591306cdf156b0a6666e35ff98` · Cert SHA-256 `9942a64a...a3d3464` |
| **Unit & Robolectric Tests** | **`PASS`** — `./gradlew :app:testDebugUnitTest` → **20 suites, 134 tests, 0 failed, 0 skipped** |
| **Android Lint & Compilation** | **`PASS`** — `lint_applet` (0 errors) & `compile_applet` succeeded |
| **Release `BuildConfig` Check** | **`PASS`** — `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `VERSION_CODE = 12`, `VERSION_NAME = "1.3.1"`, `RELEASE_PUBLISH_TOKEN` absent |
| **Key / Credential Audit (`2026-12-20 12:15 UTC`)** | **`PASS`** — `.env` tokens valid (expire `2027-03-15`), `google-services.json` SHA-1 matched, `debug.keystore` valid until `2054-04-19` |
| **Key Changes Verified** | Widget picker `<View>` → `<FrameLayout>` fix (`Can't load widget`), Quick Bill compact `Bill`/`பில்`/`बिल` label fix, static `pending` badge removal + strict `pendingSyncCount > 0` gate, logout widget clear, true floating bottom bar (`LocalFloatingBottomBarInset`, `54.dp` `+`, bordered `tnum` Orders badge) |
| **Affected Test Case Files** | [`01-auth-and-unlock.md`](01-auth-and-unlock.md), [`03-home-dashboard.md`](03-home-dashboard.md), [`09-widgets-alerts-and-updates.md`](09-widgets-alerts-and-updates.md), [`10-security-firestore-rules-and-navigation.md`](10-security-firestore-rules-and-navigation.md) |
| **Not Run in Cloud Container** | `firestore.test.js` (`EMULATOR-REQUIRED` — 10 tests); physical launcher widget drag/pin & bottom-bar visual check (`MANUAL-REQUIRED`) |
| **Notes** | KSP `2.3.5` logged harmless headless `AWT-EventQueue-0` NPE (Issue #2763); did not fail compilation/tests or affect app runtime. Release `BuildConfig.RELEASE_READ_TOKEN` fell back to placeholder after a brief `.env` drop on timeout; harmless on public repo (HTTP 200 without auth). |

---

## `v1.3.0` (`versionCode = 11`)

| Field | Value |
| --- | --- |
| **Date / Time** | `2026-12-18` (UTC) |
| **Current Version (Before Release)** | `v1.2.7` (`versionCode = 10`) |
| **Version After Release** | `v1.3.0` (`versionCode = 11`) — *superseded by `v1.3.1`* |
| **Release Status** | Published (`487808035`), later superseded by `v1.3.1` |
| **APK Integrity** | `5,493,302` bytes · SHA-256 `69f9428c991c3962498feebbd7ee9fec7509953dda5184ac415dbb082458dc33` · Cert SHA-256 `9942a64a...a3d3464` |
| **Key Changes Verified** | 3 Jetpack Glance Home Screen Widgets (`QuickBillWidget`, `SalesPulseWidget`, `ActiveFloorWidget`), `AuthGateway` lockdown + `preview_audits` isolation, backfilled `PendingOrderSyncWorker` / `OrderReplaySyncEngine` durable replay |
| **Affected Test Case Files** | [`01-auth-and-unlock.md`](01-auth-and-unlock.md), [`06-payment-billing-and-sync.md`](06-payment-billing-and-sync.md), [`09-widgets-alerts-and-updates.md`](09-widgets-alerts-and-updates.md), [`10-security-firestore-rules-and-navigation.md`](10-security-firestore-rules-and-navigation.md) |
| **Status** | **`PASS`** (superseded by `v1.3.1` widget picker fixes) |

---

## Historical Release Coverage (`v1.0.0`–`v1.2.7`)

All existing automated unit/Robolectric tests created across `v1.0.0` through `v1.2.7` are preserved in the repo and executed as part of the `v1.3.1` **`134/134 PASS`** regression run.

| Version Transition | Date | Primary Feature Area | Automated Test Suite(s) Added / Updated | Status (Verified in `v1.3.1` Run) |
| --- | --- | --- | --- | --- |
| `1.2.6` → `1.2.7` (`9` → `10`) | `2026-12-15` | EN/TA/HI text fitting, `App & Lang`, `₹12.9k` bar labels, `vs prev`, `tnum` | `KadaiWidgetSnapshotMapperTest`, `AppUpdateUnitTest`, `SmartShiftNotificationEngineTest` (string length & formatting checks) | `PASS` (re-verified in `134/134`) |
| `1.2.5` → `1.2.6` (`8` → `9`) | `2026-12-14` | Tactile press feedback, `tnum`, Compose phase optimization | Existing regression suite | `PASS` (re-verified in `134/134`) |
| `1.2.4` → `1.2.5` (`7` → `8`) | `2026-12-14` | UI/UX polish across Home, Chair picker, Payment, Sales, Settings | Existing regression suite | `PASS` (re-verified in `134/134`) |
| `1.2.3` → `1.2.4` (`6` → `7`) | `2026-12-14` | Cash/UPI `PERMISSION_DENIED` fix, Room v3 local settlement, durable `syncPending` replay | `PendingOrderReplayAndWorkerTest` (5), `SplitPaymentAndSalesTest` (local merge) | `PASS` (re-verified in `134/134`) |
| `1.2.2` → `1.2.3` (`5` → `6`) | `2026-12-14` | Split Payment (Cash + UPI), Draft persistence (`MIGRATION_1_2`), update deferral | `SplitPaymentAndSalesTest` (6), `OrderDraftAndUpdateContinuityTest` (6) | `PASS` (re-verified in `134/134`) |
| `1.2.1` → `1.2.2` (`4` → `5`) | `2026-12-14` | Cloud-build updater fallback, HTTP 401/403/404 diagnostics, 6-day escalation | `AppUpdateUnitTest` (10) | `PASS` (re-verified in `134/134`) |
| `1.2.0` → `1.2.1` (`3` → `4`) | `2026-12-13` | Every-2-hour localized Smart Shift Notifications | `SmartShiftNotificationEngineTest` (6) | `PASS` (re-verified in `134/134`) |
| `1.1.0` → `1.2.0` (`2` → `3`) | `2026-12-11` | Dine-In tokens (`D-001`), Backup/Restore v2, Sales filters, WA summary, CSV | `V12OperationalFeaturesTest` (7) | `PASS` (re-verified in `134/134`) |
| `1.0.0` → `1.1.0` (`1` → `2`) | `2026-12-11` | Quick/Eat-Then-Pay flow fix, Review wrapping, ₹0 bill guard, Menu hub split | `QuickCheckoutAndBillingTest` (9), `QaRegressionSuiteTest` (5) | `PASS` (re-verified in `134/134`) |
| Baseline → `1.0.0` (`0` → `1`) | Prior | Auth/PIN/Session, Table Mgmt, Link Seats, Combos, AI Import, Dietary, Security, Analytics | `AuthAndSessionTest` (16), `CategoryManagementAndSheetTest` (6), `CombosFeatureTest` (4), `DietaryAndImportTest` (4), `ExampleRobolectricTest` (2), `ExampleUnitTest` (8), `HolisticAuditAndRegressionTest` (6), `MenuAndDateReliabilityTest` (7), `PaymentAndModesRegressionTest` (8), `SecurityAndAddItemsTest` (5) | `PASS` (re-verified in `134/134`) |
| All rules changes | Ongoing | Firestore security rules (owner isolation, allowlist, split, preview_audits) | `firestore.test.js` (10) | `EMULATOR-REQUIRED` |
