# Changelog

All notable changes to KadaiOrder are documented here. See [`docs/releases/VERSIONING.md`](docs/releases/VERSIONING.md) for the versioning scheme, release checklist, and Git branch convention (`release/vX.Y.Z`), and [`docs/test-cases/TRACEABILITY_LOG.md`](docs/test-cases/TRACEABILITY_LOG.md) for full test traceability.

## [1.4.3] (versionCode 16) — 2026-12-27 · **STAGED** (Ready for GitHub Release)
- **Per-Device Kitchen Mode Widget Security & New Kitchen Queue Widget (`widget/`, `KitchenDatabaseEntities.kt`, `HomeWidgetsCard.kt`, `MainViewModel.kt`, `AppShell.kt`)**:
  - Added fail-closed financial redaction inside `KadaiWidgetDataReader` and `KadaiWidgetSnapshotMapper`: whenever `kdsEnabled && deviceRole == DeviceRole.KITCHEN` locally on a device, `totalSalesPaise`, `cashSalesPaise`, `upiSalesPaise`, `completedOrdersCount`, `openBillsCount`, and `activeBills` are zeroed out regardless of shared Gmail account.
  - Updated `SalesPulseWidget`, `ActiveFloorWidget`, and `QuickBillWidget` to switch to a locked Kitchen shortcut (`KadaiWidgetRoutes.ROUTE_KITCHEN`) when `isKitchenLocked` is true, and triggered immediate `AppWidgetManager` refreshes across KDM enables, role switches, security resolution, and active Kitchen ticket state changes.
  - Added **Kitchen Queue (`4×2`)** (`KitchenQueueWidget`, `KitchenQueueWidgetReceiver`, `kitchen_queue_widget_info.xml`, `preview_kitchen_queue_widget.xml`) showing live `NEW` / `PREP` / `READY` ticket counts and oldest waiting ticket timer for the active business shift.
- **Quick-Pay / Retail Mode Isolation (`MainViewModel.kt`, `AppShell.kt`, `SettingsScreen.kt`, `HomeWidgetsCard.kt`)**:
  - Hidden KDS settings row, top-bar Kitchen button, deep-link Kitchen peek, and Kitchen Queue widget pinning when `tableManagementEnabled` is false, and guarded KDS ticket emission/settlement checks behind `tableManagementEnabled`.
- **Minimalism UI Cleanup (`HomeScreen.kt`, `SettingsScreen.kt`)**:
  - Removed the duplicate empty-state `"New Order"` button (`home_empty_new_order_button`) and redundant `"View all"` link (`home_view_all_orders`) on Home, and removed the top `All | Store | App` filter bar and duplicate Smart Alerts / App Updates cards from `SettingsMenuList`.
- **Verification & Staged Release Bundle (`github-release-v1.4.3-bundle/`)**:
  - Bumped to **`1.4.3` (`versionCode = 16`)** with Room v5 (`DESTRUCTIVE_MIGRATION_ENABLED = false`, `MIGRATIONS.size == 4`) and `debug.keystore` signing continuity preserved (`9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464`).
  - Passed full `./gradlew :app:testDebugUnitTest`, `:app:lintVitalRelease`, `:app:assembleRelease` (`5,711,970` bytes, `SHA-256: 287a1550e1d1942313d1af2944797a421b361eb94ae44cfe2abf49e6a38815cd`, zero token hits), and `compile_applet`.

## [1.4.2] (versionCode 15) — 2026-12-25 · **UNPUBLISHED** (Pre-Release Verified)
- **Mid-Meal & Post-`SERVED` Add-On Items Synced to Kitchen (`KdsStateMachine.kt`, `MainViewModel.kt`, `KitchenQueueScreen.kt`, `AppStrings.kt`)**:
  - Updated `KdsStateMachine.computeOrderDelta` to reopen `SERVED` tickets (only `CANCELLED` remains terminal) when items are added mid-meal or after initial service: increasing quantity bumps `DONE` lines back to `QUEUED` (keeping `COOKING` intact), reopens `SERVED` to `NEW` for new kitchen work or `READY` for `NEEDS_ACK` removals, and `markItemOutOfStockOrCancel` transitions directly to `READY` when remaining cookable items are all `DONE`.
  - Guarded `MainViewModel.updateOrderLines` with a mutex to emit add-on deltas (or create a kitchen ticket if missing) and displayed localized `+N new` badges (`kdsItemAddOnNew`) on `KitchenQueueScreen`.
- **Kitchen Notifications, Owner-Only Alert Sound Toggle & Minimal Haptics (`KitchenOrderAlertTracker.kt`, `KitchenDeviceSecurityPolicy.kt`, `SmartShiftNotificationHelper.kt`, `KitchenAlertControlsBar.kt`, `KdsSettingsPane.kt`, `KitchenQueueScreen.kt`, `KadaiMotionAndFeedback.kt`, `KdsPrefs.kt`, `AppShell.kt`, `firestore.rules`, `firebase-blueprint.json`, `AndroidManifest.xml`)**:
  - Added `KitchenOrderAlertTracker` and `SmartShiftNotificationHelper.showKitchenOrderNotification` (`CHANNEL_KITCHEN_ORDERS`, silent `CHANNEL_KITCHEN_ORDERS_SILENT`, `DEEP_LINK_KITCHEN = "KITCHEN"`) so Kitchen phones receive system notifications for new orders and mid-meal/post-`SERVED` add-ons without startup/reinstall backlog spam or self-echoes, and without double-chiming between foreground and background.
  - Added `kitchenChimeEnabled` to `ShopKdsPolicy` (`/shops/{shopId}/config/kds`), `firestore.rules`, and `firebase-blueprint.json`, syncing cloud alert sound controlled from Owner/Counter Settings (`DeviceRole.COUNTER`).
  - Added `VIBRATE` permission, per-device `kitchenHapticsEnabled` preference **defaulting to `false` (off)**, `triggerKitchenOrderVibration`, and a minimal `>= 48.dp` Kitchen top-bar haptics icon toggle (`kds_haptics_toggle_button`) plus `kds_haptics_switch` in Settings → KDS, with full English, Tanglish, and Hinglish string parity.
- **Pre-Release UI Polish & Scope Guardrails (`KitchenAlertControlsBar.kt`, `KitchenQueueScreen.kt`, `AppIcons.kt`, `SmartShiftNotificationHelper.kt`, `res/raw/kitchen_soft_chime.wav`, `KdsPrefs.kt`)**:
  - Added a minimal `>= 48.dp` Light/Dark theme icon toggle (`kds_theme_toggle_button`) in the Kitchen top bar (using `AppThemeController` + existing localized `themeModeLight`/`themeModeDark` labels) with zero extra text or cards.
  - Replaced the harsh default system notification ringtone with a bundled gentle two-note chime (`res/raw/kitchen_soft_chime.wav`, ~34 KB, soft E5→A5 attack/decay at low peak) across both foreground `playKitchenChimeSafely` (`MediaPlayer` at reduced volume with 1.2s anti-overlap debounce) and the migrated `kadai_kitchen_orders_soft_channel` notification channel (deleting the legacy default-sound channel on API 26+).
  - Removed redundant sound/haptics status chips (`kds_chime_owner_status`, `kds_haptics_status_chip`) from the main Kitchen screen so only minimal controls (`kds_theme_toggle_button`, `kds_haptics_toggle_button`, lightweight Counter/Kitchen switch, and Android 13+ notification permission prompt when missing) appear on screen; configurable options remain in Settings.
  - Preserved independent Counter/Kitchen switching on demand without adding dedicated chef roles, extra permission locks, or new PIN walls; Retail / Quick-Pay, Room v4, and offline sync remain untouched.
- **Hard-QA Pre-Publish Audit Fixes (`MainViewModel.kt`, `KdsCoordinator.kt`, `KitchenOrderAlertTracker.kt`, `KdsStateMachine.kt`, `KitchenQueueScreen.kt`, `KitchenAlertsAndHapticsTest.kt`)**:
  - **Prevented `OUT_OF_STOCK` re-add race**: held `kdsReconciliationMutex` across both `repository.updateOrderLines` and `emitOrderLineDelta` (and added `KdsCoordinator.getTicketByOrderId` so `reconcileOrderWithKitchenTicket` re-reads authoritative Room state instead of using a stale snapshot); also emitted `createOrder` KDS tickets inside the mutex.
  - **Fixed missing Kitchen ticket on seat-conflict resolution**: `resolveConflictWithTable` now emits a KDS ticket inside the mutex when KDS is enabled.
  - **Fixed alert tracking & lifecycle edge cases**: called `kitchenAlertTracker.reset()` when KDS listeners restart, alerted `ADD_ON` for first-seen active tickets arriving at `rev >= 2` with unread deltas, cleared stale `needsAck`/`deltaPendingQty`/`updatedNoteHighlight` on `-> SERVED`, and aggregated duplicate `lineKey` quantities on ticket creation and order deltas.
  - **Hardened soft chime & narrow-phone top bar**: released `MediaPlayer` if setup/prepare throws, tuned foreground soft chime volume (`0.85f`) to match the gentle notification channel, and stacked `shopTitle` above `KITCHEN` with single-line `Switch` button clipping guards so controls fit cleanly on `360dp` phones.
- **Verification & Status (`KitchenAlertsAndHapticsTest.kt`, `KdsModeAndSyncTest.kt`, `firestore.test.js`)**:
  - Kept version at **`1.4.2` (`versionCode = 15`)** with zero version bump.
  - Verified live `firestore.rules` (**`12/12` Firestore emulator rules checks passed**), clean `compile_applet`, clean `:app:assembleDebug` with `res/raw/kitchen_soft_chime.wav` confirmed packaged inside the APK (`34,442` bytes), and **`188/188` unit & Robolectric tests across `26` suites (`0 failed, 0 errors, 0 skipped`)**.
  - **Not yet published** to GitHub Releases or Play Store — held for final pre-release verification.

## [1.4.1] (versionCode 14) — 2026-12-25 · Branch: `release/v1.4.1` · **LIVE** (GitHub Release ID `497356121`)
- **Fail-Closed Shared-Gmail Kitchen-Device Reinstall Security (`KitchenDeviceSecurityPolicy.kt`, `KdsPrefs.kt`, `firestore.rules`, `firebase-blueprint.json`, `RestaurantRepository.kt`, `MainViewModel.kt`, `AppShell.kt`, `AuthScreen.kt`, `SettingsPasscodeGate.kt`, `KdsSettingsPane.kt`, `AppStrings.kt`)**:
  - Added salted per-shop SHA-256 device identity derivation (`KitchenDeviceSecurityPolicy.deriveDeviceKey` -> `kdev_<32-hex>` derived from `Settings.Secure.ANDROID_ID` on API 26+ without leaking raw hardware IDs) paired with Firestore cloud policy `/shops/{shopId}/config/kds` (`ShopKdsPolicy`) and device binding `/shops/{shopId}/devices/{deviceKey}` (`ShopDeviceBinding`, enforcing `isOwner(shopId)` and `!(role == 'KITCHEN' && trustedCounter == true)`).
  - Removed unverified direct session unlocks on fresh sign-in in `AppShell.kt`, requiring server verification (`fetchReturningUserSecurityPrefs(..., deviceKey, preferServer = true)`) and failing closed behind `OfflineSecurityVerificationGate` (`security_verify_offline_card`, Retry + Switch Account) if offline/unreachable.
  - Applied `KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(...)` so any wiped/reinstalled Kitchen phone or unknown device signing into a shop with active KDS + Owner PIN lock is forced directly into `DeviceRole.KITCHEN` (`KitchenQueueScreen`) with all Counter/Orders/Billing/Sales/Settings routes, widget routes, deep links, draft auto-restore, and Tablet `NavigationRail` Settings gated off.
  - Disabled device biometric unlock (`BiometricPrompt`) and shared-Gmail "Forgot password / passcode" resets (`allowBiometricUnlock = false`, `allowForgotPinReset = false`) on locked Kitchen handsets across `AuthScreen` and `SettingsPasscodeGate`, displaying localized owner-recovery notices (`auth_owner_recovery_only_notice`, `settings_owner_recovery_only_notice`).
  - Exiting Kitchen Mode through `OwnerPinGuardDialog` now promotes to Counter strictly via `MainViewModel.authorizeCounterRoleAfterPinVerified()`, while entering `DeviceRole.KITCHEN` auto-enables `ownerPinGuardEnabled` when a Settings PIN exists, clears local counter trust, and locks Settings.
  - Deployed updated `firestore.rules` via `DeployRules` RPC to live project `gen-lang-client-0037765315`.
- **Kitchen Display Mode (KDS), Auto-Lifecycle, Partial Stockout Bill Recalculation & Unique Chime (`KdsCoordinator.kt`, `KdsStateMachine.kt`, `KitchenTicketSyncEngine.kt`, `KitchenQueueScreen.kt`, `KitchenChimePlayer.kt`, `MainViewModel.kt`, `OrderDetailPane.kt`, `OrdersScreen.kt`, `KadaiLocalDatabase.kt` v4 `MIGRATION_3_4`)**:
  - Added dual-role Kitchen Display Mode (`Counter` vs `Kitchen` with 4-digit Owner PIN guardrail), 1-tap Kitchen workflow (`Start / Accept` -> `Mark Ready` -> `Served / Undo` + item-level `Stockout`), subtle chef-status counter pill without manual status micromanagement, stockout item suppression & counter warning banner, and automatic server-less synthesized multi-note **Kitchen Chime** for new orders (`KitchenChimePlayer.kt`).
  - Fixed partial item cancellation / stockout billing math (`recalculateAdjustedOrderTotals`) so cancelling an out-of-stock item from an active order immediately deducts its line amount from `totalPaise` across Orders, Order Detail, and PaymentScreen (`₹400 -> ₹200`), and cancels the entire bill cleanly when all items cancel (`0` remaining).
  - Applied KadaiOrder palette cohesion and floating pill Take-Order action across Kitchen & Counter screens (`FloatingPillBottomBar` + uniform floating Take Order pills).
- **Tests, Security Walkthrough & Build Verification (`KitchenReinstallSecurityTest.kt`, `KdsModeAndSyncTest.kt`, `RoomMigration3To4Test.kt`, `walkthrough.md`)**:
  - Verified **`173/173` unit & Robolectric tests across `25` suites (`0 failed, 0 errors, 0 skipped`)**, clean `compile_applet`, clean `:app:assembleDebug` (`24,232,946` bytes), clean Direct GitHub Release APK (`5,656,530` bytes, `SHA-256: 5a7b39720465c49a714127a2e6cba7095b6454fdd4277510290b66216a183a8e`, signing cert `9942a64a...a3d3464`), clean `:app:lintVitalRelease` & `:app:minifyReleaseWithR8`, locked release `BuildConfig` (`VERSION_CODE = 14`, `VERSION_NAME = "1.4.1"`, `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `RELEASE_READ_TOKEN = ""`), zero forbidden auth calls (`NO_FORBIDDEN_AUTH_CALLS`), live unauthenticated GitHub `/releases/latest` verification (`ID 497356121`), and documented PoC verification in `walkthrough.md`. *(Play Store AAB signing still uses external `my-upload-key.jks`; `firestore.test.js` has 12 checks requiring local Firebase Emulator).*

## [1.4.0] (versionCode 13) — 2026-12-22 · Branch: `release/v1.4.0` · Superseded by `v1.4.1` (GitHub Release ID `493297662`)
- **Sales Screen Crash Fix & Defensive Runtime Hardening (`SalesScreen.kt`, `SlidingSegmentedControl.kt`, `KadaiChromeComponents.kt`, `OrdersScreen.kt`, `NewOrderScreen.kt`, `AppShell.kt`, `PaymentScreen.kt`, `StoreConfigAndBackupPanes.kt`, `CommonComponents.kt`)**:
  - Fixed an instant crash when opening the **Sales** tab caused by nested `horizontalScroll` inside `sales_secondary_filter_row` by introducing `enableHorizontalScroll = false` on inner `SlidingSegmentedControl` bars (`salesOrderType`, `salesPaymentFilter`).
  - Added guarded `localPositionOf` bounds checks (`runCatching`, finite/non-negative checks, `pillWidth.coerceAtLeast(0.dp)`, conditional `retainAll`) inside `SlidingSegmentedControl` and `FloatingPillBottomBar`.
  - Hardened `OrdersScreen.showDatePicker` to unwrap the hosting `Activity` safely and guard finishing/destroyed/non-Activity contexts, and eliminated delegated `!!` assertions across `NewOrderScreen`, `AppShell`, `PaymentScreen`, `StoreConfigAndBackupPanes`, and `CommonComponents`.
- **Unified Spring-Animated Sliding Pills (`SlidingSegmentedControl.kt`, `KadaiChromeComponents.kt`, `SalesScreen.kt`, `PaymentScreen.kt`, `NewOrderScreen.kt`, `OrderDetailPane.kt`, `StoreConfigAndBackupPanes.kt`, `ComboManagementPane.kt`, `AuthScreen.kt`)**:
  - Added one shared `SlidingSegmentedControl` / `SlidingTabIndicator` component (`Spring.DampingRatioNoBouncy`, `Spring.StiffnessMediumLow`, `animateDpAsState` + `animateColorAsState`, `1.dp` hairline border, `48.dp` min touch targets, `Role.Tab` semantics).
  - Migrated `FloatingPillBottomBar` (with stationary `zIndex(2f)` Turmeric `+` dock button), all `KadaiSegmentedTabs` bars (`Profile | Security | App & Lang`, `Light | Dark | System`, etc.), and every remaining `FilterChip` control across Sales, Payment (`Cash | UPI | Split`, `₹ Off | % Off`, QR toggle), Menu/AddItems/Combo categories, and Auth language selection. Zero `FilterChip` pop/swap selectors remain in `ui/`.
- **Neutral Obsidian Dark Mode (`Color.kt`, `Theme.kt`, `ThemePrefs.kt`, `KadaiWidgetTheme.kt`, night widget XML)**:
  - Replaced warm-brown dark tokens with sleek neutral charcoal/obsidian tokens (`#0E0F11` canvas, `#17191C` card, `#202327` muted/dock, `#2C3036` hairline border, `#47B07B`/`#153325` BananaLeaf, `#F4BD3E`/`#332910` Turmeric, `#F4F5F7`/`#9CA3AF` text hierarchy), synced with Glance widget night colors. Preserved `LIGHT` default and renamed the `Settings → App & Lang` option label to `Dark`.
- **Home Live Floor, Direct Table-to-Seat Booking & KSP `2.3.6` (`HomeScreen.kt`, `NewOrderScreen.kt`, `libs.versions.toml`)**:
  - Added compact mini seat-dot indicators and live bill/elapsed-minute summaries (`₹420 · 18m`, `2 bills · ₹680`) to floor tiles, plus an actionable empty Active Orders `+ New order` button (`home_empty_new_order_button`).
  - Tapping a free floor tile now opens **New Order Step 2 (Table & Available Seat Selection)** dynamically focused on the chosen table with a conflicting-cart confirmation guard (`shouldPromptSwitchTableDraft`).
  - Upgraded KSP from `2.3.5` to `2.3.6` to eliminate headless `AWT-EventQueue-0` `NullPointerException` build errors.
- **Security Hardening (`app/build.gradle.kts`, `scripts/publish_release.py`)**:
  - Excluded `RELEASE_READ_TOKEN` from `BuildConfig` via `secrets.ignoreList` (defaulting to `""` for the public release repo) so credentials can never be embedded inside a public APK, and added a fail-closed ZIP/DEX token leak scanner inside `scripts/publish_release.py`.
- **Tests & Verification (`SlidingPillAndScreenSmokeTest.kt`, `ThemeAndHomeFloorUxTest.kt`)**:
  - Added real Robolectric Compose UI smoke tests covering `SalesScreen` (Light/Dark + clicking every pill), `FloatingPillBottomBar`, `SlidingSegmentedControl` (empty/OOB/nested/shrink/`1.3x` font scale), `HomeScreen`, `OrdersScreen`, and `showDatePicker`.
  - Verified **`147/147` JVM/Robolectric tests (`22 suites, 0 failed, 0 skipped`)**, clean `compile_applet`, locked release `BuildConfig` (`DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `RELEASE_PUBLISH_TOKEN` absent, `RELEASE_READ_TOKEN = ""`), zero token bytes in APK (`TOKEN_HITS: []`), matching signing cert SHA-256 (`9942a64a...a3d3464`), and live public download (`5,525,454` bytes, replaced SHA-256 `b2a00e4cbef35186ded95cea67fcbf783cd3428a2963e07b14305a44ee745d79`).

## [1.3.1] (versionCode 12) — 2026-12-20 · Branch: `release/v1.3.1` (GitHub Release ID `489991009`)
- **Glance Home Screen Widget Picker & Layout Fixes (`preview_*_widget.xml`, `QuickBillWidget.kt`, `ActiveFloorWidget.kt`, `strings.xml`, `KadaiWidgetModels.kt`)**:
  - Replaced unsupported `<View>` spacer/dot tags with `@RemoteView`-safe `<FrameLayout>` / drawable resources across `preview_sales_pulse_widget.xml` and `preview_active_floor_widget.xml`, eliminating **"Can't load widget"** failures in the Android Widgets picker.
  - Reflowed `QuickBillWidget` (`2×1`) compact pill sizing and localized short action labels (`Bill` / `பில்` / `बिल`, showing icon/title only when wider) to eliminate `+ ...` truncation.
  - Removed the static/always-shown pending-sync pill from `preview_active_floor_widget.xml`, gated the `ActiveFloorWidget` turmeric sync dot strictly behind `isSignedIn && pendingSyncCount > 0`, and triggered `KadaiWidgetUpdater.refreshAll` on explicit logout so signed-out widgets clear immediately.
- **True Floating Bottom Navigation Bar (`KadaiChromeComponents.kt`, `AppShell.kt`, `HomeScreen.kt`, `OrdersScreen.kt`, `SalesScreen.kt`, `SettingsScreen.kt`)**:
  - Removed the fixed opaque white bottom backing strip behind `FloatingPillBottomBar` and overlaid the pill above scrollable content with `LocalFloatingBottomBarInset` (`FloatingBottomBarClearance = 96.dp`) and `navigationBars` inset awareness, positioning snackbars above the dock.
  - Refined pill presence and proportions (`RoundedCornerShape(34.dp)`, soft `14.dp` elevation, `54.dp` centered Turmeric `+` button, `23.dp` icons, `11.sp` labels, and a bordered `18.dp` `tnum` **Orders** badge ring).
- **Tests & Traceability (`KadaiWidgetSnapshotMapperTest.kt`, `docs/test-cases/`)**:
  - Added regression checks forbidding `<View>`/`<Space>` and static `pending` text in `preview_*_widget.xml`, removing `widget_preview_pending_sync`, verifying `ActiveFloorWidget` strictly gates the pending dot, and capping `compactNewOrderLabel` length. Verified `134/134` JVM/Robolectric tests, clean lint, and live public download (`5,492,686` bytes, SHA-256 `9333bc94c98c4bb468cf1b79a8c6cc2c257b2c591306cdf156b0a6666e35ff98`).

## [1.3.0] (versionCode 11) — 2026-12-18 · Branch: `release/v1.3.0`
- **Jetpack Glance Home Screen Widgets (`widget/`, `res/xml/*_widget_info.xml`, `res/layout/preview_*_widget.xml`, `HomeWidgetsCard.kt`)**:
  - Added three user-pullable minimalist home screen widgets matching KadaiOrder's Light & Dark themes (`KolamWhite`, `BananaLeaf`, `Turmeric`, `FilterCoffee`): **Quick Bill (`2×1`)**, **Today's Pulse (`2×2` with privacy mask toggle)**, and **Active Floor (`4×2` capped at 3 open bills + `syncPending` badge)**.
  - Added day/night-aware native `previewLayout` resources, optional one-tap `requestPinAppWidget` controls inside **Settings → Shop Profile, Security & App → App & Lang**, bounded Room cache queries (`LIMIT 500`, prefs-only fast path for `QuickBillWidget`), and coalesced/battery-friendly widget refreshes that skip work when zero widgets are pinned.
- **Release Auth Lockdown & Preview Diagnostics (`AuthGateway.kt`, `PreviewAuditTracker.kt`, `firestore.rules`)**:
  - Kept published `release` APKs strictly gated behind Google Sign-In (`PREVIEW_SANDBOX_AUTH = false` at compile time, `isAllowedEmail()` + `isOwner(userId)` rules untouched) while isolating debug preview sandbox sessions and write-only `preview_audits` telemetry.
- **Backfilled Record — Durable Background Replay for `syncPending = 1` Orders (`OrderReplaySyncEngine.kt`, `PendingOrderSyncWorker.kt`, `PendingOrderSyncScheduler`, `PendingOrderReplayAndWorkerTest.kt`)**:
  - *Completed prior to `v1.3.0` (following `v1.2.4`)*: Added mutex-guarded, idempotent Firestore replay for locally settled `syncPending = 1` Room orders in bounded batches (`DEFAULT_BATCH_SIZE = 20`, `MAX_BATCHES_PER_RUN = 5`) with `LocalOrderMergePolicy` as merge authority and at most one `refreshAuthSession(forceTokenRefresh = true)` retry per pass on `PERMISSION_DENIED`.
  - Scheduled via `WorkManager` (`UNIQUE_WORK_NAME = "kadai_pending_order_sync"`, `NetworkType.CONNECTED`, `BackoffPolicy.EXPONENTIAL`, `ExistingWorkPolicy.KEEP`), triggered safely on foreground resume, pending-sync settlements, and connectivity restoration, and leaving `syncPending = 1` untouched on offline/unauthorized outcomes.

## [1.2.7] (versionCode 10) — 2026-12-15 · Branch: `release/v1.2.7`
- **Text-Fitting, Multi-Language & Layout Sizing Polish (`AppStrings.kt`, `SettingsScreen.kt`, `KadaiChromeComponents.kt`, `AccountAndSecurityPanes.kt`, `SalesScreen.kt`)**:
  - **Settings Screen**: Tightened Billing & Business Day and Smart Shift Alerts subtitles across English, Tanglish, and Hinglish, added clean bullet spacing (`•`) on item/table summaries, and allowed 2-line subtitle wrapping so text never truncates before trailing chevrons.
  - **Shop Profile & Security Hub**: Shortened the 3rd tab label (`App & Lang` / `ஆப் & மொழி` / `ऐप & भाषा`), scaled horizontal tab padding dynamically in `KadaiSegmentedTabs`, and added vertical spacing between the mobile number note and Save button.
  - **Sales Analytics**: Added compact bar value formatting (`₹12.9k`) on the Last 7 days chart, shortened comparison labels (`vs prev`), applied tabular numerals (`tnum`) across totals and counts, and added trailing scroll padding to filter chip rows and bottom list clearance.

## [1.2.6] (versionCode 9) — 2026-12-14 · Branch: `release/v1.2.6`
- **Mobile-Native Design Engineering & Layout Stability (`HomeScreen.kt`, `PaymentScreen.kt`, `InteractiveChairPicker.kt`, `SalesScreen.kt`)**:
  - Implemented tactile micro-interactions with immediate `0.97f` press feedback across primary CTAs, table/chair tiles, and quantity steppers.
  - Enforced tabular number typography (`fontFeatureSettings = "tnum"`) across currency displays, timers, and KPI figures to eliminate layout jitter.
  - Optimized Compose rendering phases and deferred state reads to layout/draw phases for sustained high-frame-rate rendering (60Hz / 90Hz / 120Hz+).

## [1.2.5] (versionCode 8) — 2026-12-14 · Branch: `release/v1.2.5`
- **UI/UX Polish & Material 3 Refinement (`HomeScreen.kt`, `NewOrderScreen.kt`, `PaymentScreen.kt`, `SalesScreen.kt`, `SettingsScreen.kt`)**:
  - Applied comprehensive design engineering polish across Home KPI dashboard, interactive Dine-In chair picker, Cash/UPI/Split payment settlement, Sales analytics horizontal filter scrolling, and grouped Settings.
  - Hardened Compose runtime performance with stable keys, `derivedStateOf` tracking, and high-refresh-rate smoothness across physical devices.

## [1.2.4] (versionCode 7) — 2026-12-14 · Branch: `release/v1.2.4`
- **Cash, UPI & Split Payment `PERMISSION_DENIED` Fix (`RestaurantRepository.kt`, `MainViewModel.kt`)**:
  - Removed unconditional `cashAmount` and `upiAmount` writes on standard `ORDERED` order creation and on **Cash** / **UPI** settlements so Cash and UPI payments remain 100% compatible with deployed `firestore.rules`; `cashAmount` and `upiAmount` are now sent only for **Split** payments.
  - Guarded cloud sync during payment confirmation so `PERMISSION_DENIED` (with an automatic `refreshAuthSession(forceTokenRefresh = true)` retry) or offline/network failures never block or fail local bill settlement, surfacing only a non-blocking once-per-session sync warning when cloud sync is rejected.
- **Instant Local-First Settlement & Fast Return to Home (`LocalOrderMergePolicy.kt`, `OrderDraftDatabase.kt`, `MainViewModel.kt`, `PaymentScreen.kt`, `AppShell.kt`)**:
  - Added Room `OrderRecordEntity` expansion with non-destructive additive `MIGRATION_2_3` (`KadaiLocalDatabase` v3, `DESTRUCTIVE_MIGRATION_ENABLED = false`) and `LocalOrderMergePolicy` so settled orders, Cash/UPI/Split totals, released Dine-In seats, and Sales updates apply instantaneously on-device while Firestore sync completes asynchronously in the background.
  - Updated **Confirm payment** across Cash, UPI, and Split checkouts to show a brief confirmation snackbar and navigate immediately back to **Home**.

## [1.2.3] (versionCode 6) — 2026-12-14 · Branch: `release/v1.2.3`
- **Split Payment (Cash + UPI) (`PaymentScreen.kt`, `Models.kt`, `MainViewModel.kt`, `SalesReportExporter.kt`, `StoreBackupCodec.kt`, `OrderDetailPane.kt`, `CommonComponents.kt`, `AppStrings.kt`)**:
  - Added a 3rd **Split** chip next to Cash and UPI on bill settlement with a compact single-row bar: one clamped **UPI Amount (`₹`)** input and an auto-updating **Cash** balance badge (`total - upiAmount`), feeding the exact `upiAmount` into the Dynamic UPI QR generator.
  - Stored `cashAmount` and `upiAmount` across Firestore (`firestore.rules` updated cleanly), Room local DB, and store backups, rolled split payments accurately into **Sales** totals and the **Day-End WhatsApp Summary**, and printed `Split: ₹X UPI + ₹Y Cash` on digital receipts and order cards across English, Tanglish, and Hinglish.
- **Ongoing Order Draft Persistence & Non-Destructive Update Continuity (`KadaiLocalDatabase.kt`, `OrderDraftRepository.kt`, `UpdateInterruptionPolicy.kt`, `MainViewModel.kt`, `AppUpdateUi.kt`, `HomeScreen.kt`)**:
  - Automatically saved ongoing draft orders (items, quantities, Dine-In tables/seats, order type, customer name) to local Room storage so active carts survive app restarts and in-place updates, with a Resume / Discard banner on Home.
  - Deferred update prompts and automatic installer launches whenever billing, cart editing, or UPI QR settlement is active, and kept `DESTRUCTIVE_MIGRATION_ENABLED = false` with additive `MIGRATION_1_2` (`applicationId` and signing key preserved).

## [1.2.2] (versionCode 5) — 2026-12-14 · Branch: `release/v1.2.2`
- **Cloud-Build In-App Updater Resilience (`AppUpdateConfig.kt`, `AppUpdateManager.kt`, `AppUpdatePrefs.kt`)**:
  - Added fallback repository defaults (`jebasagnel/kadaiorder-releases`) and omitted the `Authorization` header cleanly when `RELEASE_READ_TOKEN` is blank on cloud builds, preferring `browser_download_url` for asset downloads.
  - Added clear diagnostic HTTP 401/403/404 status messages so missing tokens or private-repo errors never masquerade as `"You're up to date"`.
- **6-Day Update Escalation & Daily Localized Reminders (`MainViewModel.kt`, `AppUpdateUi.kt`, `SmartShiftNotificationHelper.kt`, `SmartShiftNotificationReceiver.kt`, `AppStrings.kt`)**:
  - Tracked `firstSeenUpdateAtMs` and `targetVersionCode` per release; Days 0–5 show an in-app grace dialog (**Update Now** / **Remind Me Later**) and send a daily localized reminder notification (English, Tanglish, Hinglish).
  - Day 6+ triggers automatic background APK download when online and opens Android's PackageInstaller immediately, backed by a persistent **Update Ready to Install** screen keeping all shop data, orders, tables, backups, and login session intact.

## [1.2.1] (versionCode 4) — 2026-12-13 · Branch: `release/v1.2.1`
- **Every-2-Hour Smart Shift Notifications (`SmartShiftNotificationEngine.kt`, `SmartShiftNotificationHelper.kt`, `SmartShiftNotificationReceiver.kt`, `SmartShiftAlarmScheduler.kt`, `SmartAlertsUi.kt`)**:
  - Added personalized pre-open, opening, 2-hour shift pulse, unsettled-bill guard, pre-close, and day-end reminders localized across English, Tanglish, and Hinglish.

## [1.2.0] (versionCode 3) — 2026-12-11 · Branch: `release/v1.2.0`
- **Sequential Daily Dine-In Tokens** (`Models.kt`, `MainViewModel.kt`, `NewOrderScreen.kt`, `CommonComponents.kt`, `OrderDetailPane.kt`, `PaymentScreen.kt`):
  - Generated daily sequential Dine-In tokens (`D-001`, `D-002`, ...) scoped strictly to `businessDate` and isolated from Takeaway tokens (`T-001`), capped at `9999` and formatted with `Locale.US` using existing `takeawayNumber`/`takeawayCode` fields (zero Firestore schema or rule changes).
  - Displayed Dine-In tokens consistently across Order Review preview, Home & History order summary cards (`D-001`, `D-001 · Customer`, or `Table 1 · D-001`), Order Detail header, and Payment/UPI screens while keeping legacy empty-token orders backward-compatible and searchable.
- **File-Based Store Backup & Validated Restore** (`file_paths.xml`, `AndroidManifest.xml`, `ExportFileUtils.kt`, `StoreBackupCodec.kt`, `RestaurantRepository.kt`, `MainViewModel.kt`, `StoreConfigAndBackupPanes.kt`):
  - Replaced raw `Intent.EXTRA_TEXT` JSON sharing (which hits Android's ~1 MB Binder limit on large histories) with zero-permission SAF file saving (`CreateDocument`) and `FileProvider` cache-file sharing.
  - Upgraded backup JSON to schema v2 containing full order `lines` (with `comboBreakdown`), `seatAllocations`, `linkedSeats`, `combos`, `dietaryByItemId`, safe `profile` metadata, and current app `preferences`, while remaining backward-compatible with v1 backup imports.
  - Added **Restore from backup** (`OpenDocument`) with bounded 15 MB UTF-8 reading, schema/record validation, deduplication (skipping duplicate IDs/names and invalid rows cleanly), a confirmation preview dialog showing new vs. skipped counts, and Firestore-rules-compliant chunked batch restore using two-step `ORDERED → COMPLETED/CANCELLED` transitions for historical orders.
- **Sales Filters, WhatsApp Closing Summary & CSV Export** (`SalesReportExporter.kt`, `SalesScreen.kt`, `AppStrings.kt`):
  - Added Order Type (`All`, `Dine-In`, `Takeaway`) and Payment Mode (`Cash`, `UPI`) filter chips wired into the same `computeAnalyticsForRange` source of truth used by on-screen KPIs, charts, top items, and exports.
  - Added one-tap **Share summary** producing a formatted closing report for WhatsApp/messaging apps (date or custom range, active filters, total sales, order count, average bill, discounts when applied, Cash/UPI split, Dine-In/Takeaway split with daily token ranges, and top 5 items).
  - Added **Export CSV** dialog offering both **Save CSV file** (`CreateDocument`) and **Share CSV file** (`FileProvider`) with RFC-4180 escaping and spreadsheet formula-injection neutralization on text columns.
- **Button Typography & Version Cleanup** (`Type.kt`, `AccountAndSecurityPanes.kt`, `app/build.gradle.kts`, `docs/VERSIONING.md`, `CHANGELOG.md`):
  - Kept clean version display via `BuildConfig.VERSION_NAME` (`1.2.0`, with no parenthesized build-code suffix) and applied single-line non-wrapping button padding across all new backup and sales export actions.
  - Localized new backup/restore and sales export labels across English, Tamil, and Hindi.

## [1.1.0] (versionCode 2) — 2026-12-11 · Branch: `release/v1.1.0`
- **Quick / Fast Order Flow (Table Management OFF)** (`NewOrderScreen.kt`, `CommonComponents.kt`, `OrderDetailPane.kt`, `OrdersScreen.kt`, `PaymentScreen.kt`):
  - Fixed Quick Pay-Now ON (Direct-to-Bill) vs. OFF (Eat-Then-Pay) routing so OFF displays the Dine-In / Takeaway chooser first, skips the table/seat picker, preserves the selected order type through Review and active orders, and cleanly navigates back (`Review → Items → Order Type → Exit`).
  - Added clear Dine-In / Takeaway card labels, localized fallback titles for tableless orders across detail and payment screens, and search matching for the localized Dine-In label.
- **Order Review Wrapping & Spacing Polish** (`NewOrderScreen.kt`):
  - Expanded the top order header subtitle to full width with natural word wrapping and increased line height (`19.sp`) beside a non-wrapping item-count pill across English, Hindi, and Tamil.
  - Reflowed `ReviewOrderItemCard` into two clean rows so long item titles, combo breakdowns, and unit price metadata are never crushed by stepper controls, and guarded customer input labels and the confirm CTA against cramped wrapping.
- **Reliability & Data-Integrity Audit Fixes** (`RestaurantRepository.kt`, `MainViewModel.kt`, `NewOrderScreen.kt`, `PaymentScreen.kt`):
  - Preserved 100%-off `₹0` final bills during Quick Checkout (`allowZeroTotal = true`) and pre-payment total updates (`coerceIn(0L, 99_999_999L)`).
  - Guarded Firestore table document lookups against empty/invalid `tableId` values in `reassignOrderTable`, `updateLinkedSeats`, `completeOrderPayment`, and `cancelOrder`.
  - Allowed placing orders when active items exist solely from uncategorized bulk imports (`hasValidMenu`).
  - Added in-flight double-tap guards on order confirmation and payment submission.
- **Menu & Catalog Organization** (`MenuCatalogHubAndPrefsPane.kt`, `MenuItemsAndCategoriesPane.kt`):
  - Split Menu & Catalog into a hub linking to dedicated **Items & Categories** and **Catalog Preferences & Data** screens.
- **App Versioning & Release Docs** (`app/build.gradle.kts`, `AccountAndSecurityPanes.kt`, `docs/VERSIONING.md`, `CHANGELOG.md`):
  - Bumped `versionCode` from `1` to `2` and `versionName` from `"1.0"` to `"1.1.0"`.
  - Bound Settings app version displays directly to `BuildConfig.VERSION_NAME` and `BuildConfig.VERSION_CODE`.
  - Added `docs/VERSIONING.md` defining Semantic Versioning rules, release history, and per-version Git branch naming (`release/vX.Y.Z`).

## [1.0.0] (versionCode 1) — Baseline / Prior Milestones
### Dietary Toggle, Smart Bill Adjustments, Consolidated Settings & Quick Analytics
- **Veg / Non-Veg Dietary Badges Toggle (`DietaryDisplayPrefs` in `DietaryStore.kt`, `MainViewModel.kt`, `AppShell.kt`, `MenuAndTableSettingsPanes.kt`, `CommonComponents.kt`, `MenuImportExportDialogs.kt`, `NewOrderScreen.kt`, `OrderDetailPane.kt`, `GuidedSetupScreen.kt`, `AppStrings.kt`)**:
  - Added per-UID `Veg / Non-Veg Badges` switch (`menu_dietary_badges_switch`, default `ON`) inside **Settings → Menu & Catalog** without deleting stored `DietaryStore` tags when turned OFF.
  - Hid `DietaryTypeSelector` in Add/Edit Item and Menu Import Preview and hid `DietaryMark` icons on New Order, Add Items, Menu Settings, and Guided Setup cards when OFF; updated `searchMenuHint` from `"Search dishes"` to `"Search items"` across English, Tanglish, and Hinglish.
- **Smart Final Payment Adjustment (`BillAdjustmentUtils.kt`, `BillAdjustmentPrefs.kt`, `PaymentScreen.kt`, `MainViewModel.kt`)**:
  - Added compact `₹ Off` / `% Off` selector chips (`payment_adjust_mode_amount` / `payment_adjust_mode_percent`) with BigDecimal `HALF_UP` percentage math, synchronized bidirectional `Discount` & `Final bill (₹)` fields, inline `0–100%` / `> subtotal` / empty-input validation, ₹0 100%-off UPI notice (`upi_zero_bill_notice`), and per-UID last-used mode memory.
- **Consolidated 5-Category Settings Hub (`SettingsScreen.kt`, `MenuAndTableSettingsPanes.kt`, `StoreConfigAndBackupPanes.kt`, `AccountAndSecurityPanes.kt`)**:
  - Reorganized the 10-row Settings list into 5 domain groups: **Menu & Catalog**, **Tables & Order Flow** (highlighting Quick Order Pay-Now/Eat-Then-Pay and collapsing Dining Tables when Table Management is OFF), **Billing & Business Day** (UPI/QR + Default Bill Adjustment + Business Day cutoff), **Data, Backup & Sync**, and **Shop Profile, Security & App** (`Profile | Security | Language & App` tabs + Delete Account).
- **Quick-Mode Sales & Analytics Cards (`SalesScreen.kt`)**:
  - Replaced `"Guests served"` and `"Dine-in vs Takeaway"` with **`Items sold`** (`sales_kpi_items_sold`) and **`Quick Billing Summary`** (`sales_quick_summary_card`, showing `Direct & Counter Bills`, `Items / Order`, and active Quick mode pill) whenever `tableManagementEnabled == false`, leaving Dine-in analytics and `DailyAnalytics` math unchanged.
- **Tests (`PaymentAndModesRegressionTest.kt`, `ExampleRobolectricTest.kt`)**:
  - Added regression coverage for small/fractional percentage discounts, bidirectional final-total edits, mode switching, boundary/₹0 inputs, `BillAdjustmentPrefs`, `DietaryDisplayPrefs` `ON → OFF → ON` tag preservation, quick-mode item counts, and EN/TA/HI string invariants.

## Prior / Two-Mode Quick Flow, Date Lag Recovery & Allowlist Onboarding Fix
- **Two-Mode Quick Flow When Table Management Is OFF (`TableManagementPrefs.kt`, `MainViewModel.kt`, `MenuAndTableSettingsPanes.kt`, `SettingsScreen.kt`, `NewOrderScreen.kt`, `HomeScreen.kt`, `KadaiChromeComponents.kt`, `AppShell.kt`, `AppStrings.kt`)**:
  - Added per-UID `quickPayNowEnabled` setting (default `true`) inside **Settings → Tables & Seats** (`tables_pane_quick_pay_card` / `tables_pane_quick_pay_switch`), grouped cleanly alongside the Table Management toggle rather than top-level overview settings.
  - **Mode A (`Quick Pay-Now` ON)**: Item selection (`Place Order →`) routes directly to `PaymentScreen` (`ROUTE_PAYMENT_QUICK`) and `Done` returns cleanly to Home with zero orphaned pending bills.
  - **Mode B (`Quick Pay-Now` OFF / Eat-Then-Pay)**: Item selection (`Review →`) opens a table-free **Takeaway / Counter** Review Order screen (with optional customer name `review_takeaway_customer_name`), saving a real `ORDERED` `OrderType.TAKEAWAY` bill to Home & Active Orders so staff can add items or settle payment later via `OrderDetailPane`.
  - Replaced the bulky full-width green `home_quick_mode_card` on `HomeScreen` with a compact inline mode badge (`home_quick_mode_pill`) inside the `Active Orders` header row.
- **1-Day Business-Day Date Lag Diagnosis & Recovery (`BusinessDayUtils.kt`, `MainViewModel.kt`, `GuidedSetupScreen.kt`, `StoreConfigAndBackupPanes.kt`, `SalesScreen.kt`, `NewOrderScreen.kt`)**:
  - Identified root cause on affected existing accounts: storing a PM/daytime `businessDayEndMinutes` (`>= 360`, e.g., `10:00 PM` / `11:00 PM`) subtracts that duration from timestamps, shifting today's orders and today's filtered view back to yesterday's calendar date while leaving unaffected accounts untouched.
  - Added `isTodayLaggingCalendarDate` and `shouldApplyBusinessDayChangeImmediately` so switching back from a daytime/PM cutoff (`>= 360`) to midnight/early-morning (`< 360`) applies immediately (clearing stale `pendingBusinessDayEffectiveDate`), added daytime warning + 1-tap reset in Guided Setup Step 2, Business Day Settings, and Sales Analytics, replaced frozen `remember(snapshot.profile)` dates in `NewOrderScreen` with reactive `currentBusinessDate`, and synced `SalesScreen` default 7-day range start.
- **Firebase Email Allowlist & Returning Lock Recovery (`RestaurantRepository.kt`, `MainViewModel.kt`, `AppShell.kt`, `AuthScreen.kt`)**:
  - Upgraded `MainViewModel.retry()` to force-refresh the Firebase ID token (`refreshAuthSession(forceTokenRefresh = true)`) before re-subscribing to Firestore and surfaced an explicit `PERMISSION_DENIED` guidance message showing the signed-in email.
  - Added `profileConfirmedMissing` / `permissionDenied` server signals in `fetchReturningUserSecurityPrefs` so brand-new allowlisted users with no profile/PIN unlock cleanly into `GuidedSetupScreen` / `ErrorStateHost`, and added a `"Verify with Google"` primary button (`auth_verify_google_continue_button`) in `AuthScreen` when biometric & PIN are unavailable.
- **QA Tests & Docs (`QaRegressionSuiteTest.kt`, `ExampleRobolectricTest.kt`, FRDs `01`, `03`, `04`, `07`, `08`)**:
  - Added `QaRegressionSuiteTest.kt` and expanded `ExampleRobolectricTest.kt` across English, Tanglish, and Hinglish.

## Prior / Uncategorized Bulk Import & Veg / Non-Veg Dietary Markers
- **Uncategorized Bulk Import vs. Single-Item Category Flow (`RestaurantRepository.kt`, `MenuAndTableSettingsPanes.kt`, `GuidedSetupScreen.kt`)**:
  - Updated `importMenuCatalogBatch` so bulk menu imports (AI prompt/paste or file upload) never auto-create `"General"` or assign arbitrary existing categories; imported dishes save cleanly under `UNASSIGNED_CATEGORY_ID = "uncategorized"` inside **Items** so owners assign them intentionally afterward via **Edit Category → `+ Add`**.
  - Kept the existing category selector and inline new-category creation flow intact inside single-item **Add / Edit Item** (`ItemEditorDialog`).
- **Veg / Non-Veg Dietary Markers (`DietaryType`, `DietaryStore.kt`, `CommonComponents.kt`, `MenuImportExport.kt`, `MenuImportExportDialogs.kt`, `NewOrderScreen.kt`, `OrderDetailPane.kt`, `AppStrings.kt`)**:
  - Added `DietaryType` (`veg` | `non-veg`, safely defaulting to `veg` when omitted) backed per Firebase UID by atomic `FileDietaryStore` (`filesDir/dietary`, excluded from Android backup rules in `backup_rules.xml` & `data_extraction_rules.xml`) so `firestore.rules` and schema keys stay 100% untouched.
  - Added `DietaryTypeSelector` inside `ItemEditorDialog` (single-item create/edit), compact per-row Veg/Non-Veg toggles inside `MenuImportDialog` preview cards, and optional JSON/CSV `dietaryType` export & round-trip parsing.
  - Added the FSSAI-style rounded square-with-dot `DietaryMark` (`BananaLeaf` green for Veg, `Chilli` red for Non-Veg) top-aligned beside item titles on **New Order** (`MenuListCard`), **Add items** (`AddItemPickerCard`), and menu management rows with zero text badges and zero layout/button shifting.
- **Tests & Docs (`DietaryAndImportTest.kt`, `MenuAndDateReliabilityTest.kt`, `ExampleRobolectricTest.kt`, FRDs `04`, `05`, `08`)**:
  - Added unit tests for `DietaryType.fromRaw` safe defaults, `DietaryJsonCodec`, `ItemEditorFormState` category/dietary preservation, JSON/CSV `dietaryType` round-trips, uncategorized import → `EditCategory` assignment, and English/Tanglish/Hinglish labels.

## Prior / Category Management, Edit Category Bottom Sheet & QA Audit
- **Upgraded Category Management & "Edit Category" Bottom Sheet (`CategoryEditorSheet.kt`, `MenuAndTableSettingsPanes.kt`, `CommonComponents.kt`, `RestaurantRepository.kt`, `MainViewModel.kt`, `Models.kt`, `AppStrings.kt`)**:
  - Kept the `Menu → Categories` tab layout (`Enable Combos`, `Manage Combos`, `Items | Categories`, `Category name + Add`, reorder arrows, edit pencil, delete trash) and added subtle item-count subtitles (`3 items` / `1 item` / `0 items`) on each category row.
  - Replaced the plain `AlertDialog` for editing categories with a rounded `ModalBottomSheet` (`EditCategoryBottomSheet`, `edit_category_bottom_sheet`) featuring the category name field with duplicate/empty validation, **`Assigned Items (X)`** list with per-item `×` removal buttons (unassigning items via `UNASSIGNED_CATEGORY_ID = "uncategorized"` so items remain in the master menu and existing combos stay intact while obeying `firestore.rules`), and an inline **`+ Add`** picker view (`edit_category_picker_view`) with `Search items...` that lists only non-archived, non-combo items not already assigned to the category.
  - Staged rename, item additions, and item removals inside `EditCategoryDraftState` so **`Cancel`** discards all unsaved changes and **`Save`** (`BananaLeaf` CTA) atomically commits category rename + delta item assignments via `WriteBatch` (`saveCategoryWithAssignments`); removed cluttered bulk-move toolbars/checkboxes from the Items tab while displaying any uncategorized items cleanly in a trailing localized section and in `ItemEditorDialog`.
- **Quick Checkout `Done` Blank-Screen Fix & Backstack Safety (`AppShell.kt`, `PaymentScreen.kt`, `NewOrderScreen.kt`)**:
  - Hardened `NavController.popBackStackSafely()` and added `NavController.popToShellSafely()` backed by testable `shouldPopBackStackSafely` / `shouldPopToShellSafely` predicates so `ROUTE_SHELL` (`startDestination`) can never be popped off `NavHost` even under `LaunchedEffect` races or rapid double-taps.
  - Retained `quickCheckoutDraft` and `activeOrder` locally inside `ROUTE_PAYMENT_QUICK` and `ROUTE_PAYMENT` across exit slide animations, moved `clearQuickCheckoutDraft()` strictly after capturing exit state and defensively in `ROUTE_SHELL`, and added single-tap exit guards (`isExiting`, `isNavigatingAway`, `isNavigatingToQuickPay`) on `PaymentScreen` `Done`/`Back` and `NewOrderScreen` `Place Order →`.
- **Menu Import Multi-Item Parsing & One-by-One Insertion (`MenuImportExport.kt`, `MenuImportExportDialogs.kt`, `MenuAndTableSettingsPanes.kt`, `AppStrings.kt`)**:
  - Replaced brittle regex coverage fallback with `parseMultiPipeSegments` + `splitLeadingPriceAndNextName` so flattened single-line pastes with outer `|` pipes, currency suffixes (`INR`/`Rs`), or invalid prices alongside valid entries detect all N items without collapsing to 1 item; added thousands-comma price disambiguation (`Mutton Biryani - ₹1,250` vs CSV), nested JSON category flattening, and UTF-16LE/BE/UTF-8 BOM file decoding (`decodeImportBytes`).
  - Offloaded live detected count to `Dispatchers.Default` (`produceState`), added per-row **`Insert`** (`menu_import_row_insert_*`) for one-by-one insertion with optimistic duplicate revalidation alongside bulk `Remove All Duplicates` and batch `Import N Items`, and localized new strings across English, Tanglish, and Hinglish.
- **Holistic Test Suite (`HolisticAuditAndRegressionTest.kt`, `MenuAndDateReliabilityTest.kt`, `ExampleRobolectricTest.kt`)**:
  - Added tests for backstack pop safety, tab slide directions, outer-pipe/suffix-currency/mixed-invalid/100-item imports, thousands-comma vs CSV, nested JSON flattening, UTF-16 BOM decoding, one-by-one + duplicate removal workflows, dynamic UPI QR formatting, midnight/cutoff rollover + cancelled exclusion, and PIN lockout/sanitizer bounds.

## Prior / Date Sync Fix, Cancelled Orders Audit, AI Menu Import & Catalog Tools
- **Business-Day Date Sync & DST-Safe Calendar Math (`BusinessDayUtils.kt`, `MainViewModel.kt`, `AppShell.kt`, `HomeScreen.kt`, `OrdersScreen.kt`, `SalesScreen.kt`, `StoreConfigAndBackupPanes.kt`)**:
  - Replaced stale `SimpleDateFormat` static instances and frozen `remember(snapshot.profile)` date caches with a reactive `MainViewModel.currentBusinessDate` `StateFlow` refreshed on session start, app foreground resume, and 30-second foreground ticks so `Home`, `Orders`, and `Sales` automatically roll over across midnight/cutoff boundaries.
  - Isolated pure `yyyy-MM-dd` ISO calendar arithmetic (`shiftBusinessDate`, `daysCountInclusive`, `datesBetween`, `formatDisplayDate`) to UTC with `roundToInt()` (preventing 23-hour DST off-by-one truncation) while instantiating local `TimeZone.getDefault()` formatters dynamically for timestamps and cutoff calculations.
  - Updated `effectiveOrderBusinessDate` to validate `yyyy-MM-dd` format and fall back to `paidAt` / `createdAt` timestamps across `Home`, `Orders`, and `SalesScreen` (`computeAnalyticsForRange`), added an active business-day label (`sales_business_day_label`) in Sales, and added a non-blocking daytime cutoff warning banner (`business_day_daytime_warning`) in Business Day Settings.
- **Cancelled Orders Audit Visibility (`OrdersScreen.kt`, `OrderDetailPane.kt`, `CommonComponents.kt`, `MainViewModel.kt`)**:
  - Added `RestaurantSnapshot.cancelledOrders` and a 3rd **`Cancelled`** segmented tab (`orders_tab_cancelled`) in `OrdersScreen` with date filtering and an explicit `cancelledExcludedBanner` (`orders_cancelled_banner`).
  - Fixed `OrderDetailPane` (`order_detail_status_badge`) and `OrderSummaryCard` (`order_cancelled_badge_*`) to display red **`Cancelled`** badges and exclusion notices rather than `"Completed"` while leaving `firestore.rules` and `OrderStatus.COMPLETED`-only sales queries untouched.
- **Flat-Only AI Menu Import, Bulk Category Move & Menu Catalog Export (Strictly inside `Settings → Menu`)**:
  - Created `MenuImportExport.kt`, `MenuImportExportDialogs.kt`, and chunked `WriteBatch` repository operations (`importMenuCatalogBatch`, `bulkMoveItemsCategory`) cleanly respecting `firestore.rules`.
  - Refactored **Import** (`MenuImportDialog`, `MenuImportParser`) into a strictly **flat-only** `Name` + `Price` pipeline (no category splitting/grouping) with deterministic sanitization (`sanitizeMenuItemName` preserving alphanumeric names like `Chicken 65` while stripping `/`, `@`, `.`, `₹`, `$`, `*`, `#`, commas, quotes, slashes, brackets; `parsePriceInputToPaise` normalizing noisy prices like `₹60/-` and `60.00 -> 60` / `60.50 -> 60.5` and rejecting `0`/negative/`NaN`), multi-line/CRLF/Unicode newline normalization + flattened single-line multi-entry pair splitting (`flattenedPipePairRegex` / `flattenedSepPairRegex` fixing the 1-item collapse bug), one-tap `Paste` button + live detected counter, keyboard dismissal on preview entry, unclipped `LazyColumn` preview with `Total Detected • Ready • Duplicates • Needs Fix` summary, inline Name/Price editing + `Auto-Rename` + `Skip` + `Remove All Duplicates` + per-row delete, pluralized `Import 1 Item` / `Import Y Items` CTA, and an updated `Item Name | Price` copyable AI prompt (`AI_MENU_EXTRACTION_PROMPT`).
  - Added **Bulk move** (`menu_bulk_move_toggle_button`, `BulkMoveCategoryDialog`): multi-select mode in **Settings → Menu → Items** with `Select all` / `Clear` and batch `categoryId` updates without modifying single-item `ItemEditorDialog`.
  - Added **Export** (`MenuExportDialog`): re-importable `JSON` or spreadsheet `CSV` catalog export via Share (`Intent.ACTION_SEND`) or SAF `CreateDocument` (`Save file`).
- **Tests & Docs**:
  - Updated `MenuAndDateReliabilityTest.kt` (DST math, cutoff fallback, cancelled split, 10-item multi-line/CRLF/flattened single-line paste parsing, `Chicken 65`, noisy prices `₹60/-` / `60.00`, special chars/quotes/`*`/`#`, duplicate rename, and inline preview edits), expanded `ExampleRobolectricTest.kt` across English/Tanglish/Hinglish, and updated SRS `README.md` + FRDs (`05`, `07`, `08`).

## Prior / Add Items Modal Redesign, Security Hardening & CTA Polish
- **Redesigned `"Add items"` Add-On Sheet (`OrderDetailPane.kt`)**:
  - Replaced plain `AlertDialog` with a rounded `Dialog` card (`add_items_dialog`) featuring `KadaiPillSearchBar`, horizontal category filter chips (`All`, conditional `Combos` when Combos are enabled, and menu categories), bounded scrolling `AddItemPickerCard` rows (`ItemThumbnail`, category/combo breakdown, `₹` `tnum` pricing, non-crowding `- 0 +` pill steppers), live selected count & rupee summary pill, localized empty-search state, and in-flight double-tap guards on order line updates, item additions, and order cancellation.
- **Security Audit & Non-Breaking Hardening**:
  - Added `InputSanitizer.kt` (control & Unicode BiDi character stripping, length bounds, and Firestore document ID traversal validation) across `Models.kt`, `ComboStore.kt`, `QrCodeUtils.kt`, `RestaurantRepository.kt`, and `MainViewModel.kt`.
  - Added `PinAttemptLimiter.kt` (30-second monotonic cooldown after 5 consecutive wrong PIN attempts) in `SettingsPasscodeGate.kt` and `AccountAndSecurityPanes.kt`.
  - Guarded `ROUTE_PAYMENT/{orderId}` entry (`AppShell.kt`) and payment/cancel repository operations with document ID + `OrderStatus.ORDERED` checks.
  - Excluded local `combos` directory from Android backup/device-transfer rules (`backup_rules.xml`, `data_extraction_rules.xml`) and verified dependencies, environment config, and `firestore.rules` remain intact.
- **UI Copy & Documentation**:
  - Replaced hardcoded `"Export JSON Backup"` with localized `exportStoreBackup` (`"Export store backup"`) and refined confirmation/sync/delete CTAs across English, Tanglish, and Hinglish (`AppStrings.kt`, `StoreConfigAndBackupPanes.kt`).
  - Added `SecurityAndAddItemsTest.kt`, expanded `ExampleRobolectricTest.kt`, created `walkthrough.md`, and updated SRS `README.md` + FRDs (`05`, `08`).

## Prior / Toggle-Controlled Menu Combos
- **Toggle-Controlled Menu Combos (`Enable Combos`, default OFF)**:
  - Added `Enable Combos` switch (`menu_enable_combos_switch`) inside **Settings → Menu** (`MenuAndTableSettingsPanes.kt`), persisted per Firebase UID in `CombosPrefs` / `SharedPrefsCombosPrefs`.
  - When OFF, `Manage Combos` and the `Combos` ordering chip/catalog entries are hidden without deleting saved combos or breaking historical/active bills.
- **Manage Combos & 2-Step Cross-Category Combo Builder (`ComboManagementPane.kt`, `ComboModels.kt`, `ComboStore.kt`)**:
  - Added `ManageCombosPane` to create, edit, toggle active/inactive, or delete combos stored per UID via atomic `FileComboStore` (`ComboJsonCodec`) without altering existing `items`/`categories` Firestore schemas or `firestore.rules`.
  - Step 1 lets owners filter across user categories (strictly excluding `Combos` to avoid nesting) and adjust item quantities; Step 2 shows **Individual Items Total**, calculated savings badge, editable **Custom Combo Price**, **Combo Name** validation, optional **Combo Image** picker (`PickVisualMedia`), and snapshots included items with `"Item updated"` / `"Item removed"` detection badges.
- **Ordering, Preview & Bills Integration (`NewOrderScreen.kt`, `OrderDetailPane.kt`, `CommonComponents.kt`, `Models.kt`)**:
  - Added conditional `"Combos"` category chip (`menu_chip_combos`) and uniform single-column `ComboListCard`s showing combo breakdown and bundle price.
  - Carried `comboBreakdown` on `OrderLine` (omitted from `toMap()` for normal items) across Preview Order, Active Orders (`OrderSummaryCard`), `OrderDetailPane` (`AddItemsDialog` + line rows), Quick Checkout, Editable Bill/Dynamic UPI QR payment, and Sales Analytics.
  - Added `CombosFeatureTest.kt`, localization checks across English/Tanglish/Hinglish in `ExampleRobolectricTest.kt`, and updated SRS `README.md` + FRDs (`04`, `05`, `08`).

## Prior / Preview Order Redesign, Grouped Table Toggle & Quick-Mode Link Guards

### Preview Order Screen Redesign
- Redesigned Step 4 **Review / Preview Order** in `NewOrderScreen.kt` to match the single-column `MenuListCard` and sticky `BananaLeaf` + `Turmeric` action bar layout:
  - Added top **Order Context Summary Card** (`review_order_header_card`) showing Dine-in/Takeaway badge, table or takeaway target, guest count, optional customer name, item count badge, and linked-seat chips (when Table Management is ON).
  - Replaced plain cart rows with `ReviewOrderItemCard`s (`review_card_*`) featuring `ItemThumbnail`, category + unit-price breakdown, bold `BananaLeaf` line totals, solid `BananaLeaf` pill steppers (`review_*_dec`, `review_*_inc`), and 48dp remove buttons (`review_*_remove`).
  - Replaced the bottom white footer with a rounded `BananaLeaf` sticky summary card (`review_sticky_summary_bar`) and warm-yellow `Turmeric` **`Confirm Order →`** button (`confirm_order_button`).

### Table Management Toggle & Link Table Visibility Guards
- Removed the Table Management switch card from the general Settings list (`SettingsScreen.kt`) and kept the styled **Table Management** toggle grouped inside **Tables and seats** (`MenuAndTableSettingsPanes.kt` `tables_pane_toggle_card` / `tables_pane_table_management_switch`), while reflecting ON/OFF mode in the Settings `Tables and seats` row subtitle.
- Added consistent `tableManagementEnabled` visibility guards across `OrderDetailPane.kt`, `OrdersScreen.kt`, `HomeScreen.kt`, `CommonComponents.kt` (`OrderSummaryCard`), and `NewOrderScreen.kt` so all "Link Seats / Link Table" buttons, badges, search matches, sheets, and dialogs are completely hidden whenever Table Management is OFF.

## Prior / Table Management Mode, Quick Checkout, Editable Bill & Menu Card Redesign

### Table Management Mode & Direct Quick Checkout
- Added per-UID **Table Management** toggle (`TableManagementPrefs` / `SharedPrefsTableManagementPrefs`, default `ON`) in **Tables and seats** (`tables_pane_table_management_switch`).
- **When ON (Default)**: Preserved 100% of the existing hotel dine-in/takeaway table selection, seat allocation, Link Seats, active order queue, and billing workflows.
- **When OFF (Quick Counter / Retail Mode)**: New Order opens directly on **Menu Selection** (`step = 3`) and tapping the sticky bottom **`Place Order →`** CTA navigates directly via `QuickCheckoutDraft` (`ROUTE_PAYMENT_QUICK`) to `PaymentScreen` for immediate settlement as a completed `TAKEAWAY` order with zero orphaned pending orders if abandoned.
- Adapted **Home** KPI 2 to show **Completed today** (`kpi_completed_today`) and replaced live table floor cards with a **Quick counter mode** card (`home_quick_mode_card`) when Table Management is OFF.

### Editable Final Bill Amount & Dynamic UPI QR Code
- Added inline **Edit amount** editor (`payment_edit_amount_button`, `payment_bill_amount_input`, `payment_reset_amount_button`) on `PaymentScreen` with `Adjusted` badge and calculated item subtotal reference (`BusinessDayUtils.parseEditableBillRupeesToPaise`, bounded `> ₹0` to `₹999,999.99`).
- Recomputed Cash change-to-return and exact-amount ZXing UPI QR (`QrCodeUtils.buildUpiPaymentUri`) immediately as the final bill changes; invalid amounts disable `payment_received_button` and suppress QR display (`upi_invalid_amount_hint`).
- Updated `RestaurantRepository.createOrder` and added `updateOrderTotalBeforePayment` so standard active orders persist edited `totalPaise` while `ORDERED` before `ORDERED -> COMPLETED` settlement under `firestore.rules`.

### New Order Menu Cards & Sticky Dark-Green Cart Bar
- Replaced the uneven 2-column `MenuTile` grid with uniform single-column full-width elevated `MenuListCard`s (`minHeight = 92.dp`) in a centered `LazyColumn`, with a fixed-width (`112.dp`) action slot toggling cleanly between an outlined `+ ADD` pill (`menu_add_*`) and solid `BananaLeaf` `- qty +` pill (`tile_*_dec`, `tile_*_inc`) without layout shifts.
- Replaced the bottom bar with a rounded `BananaLeaf` sticky cart summary bar (`sticky_cart_summary_bar`) displaying `"N items  |  ₹total"`, contextual mode subtitle, and a high-contrast `Turmeric` CTA (`Review →` / `Place Order →`).

### Tests & Documentation
- Added `QuickCheckoutAndBillingTest.kt`, expanded `ExampleRobolectricTest.kt` for all 16 new `AppStrings` keys across English/Tanglish/Hinglish, and added `firestore.test.js` verification for pre-payment `totalPaise` edits + `COMPLETED` transitions.
- Created page-wise FRDs under `docs/frd/` (`01-auth-and-unlock.md` through `08-settings-and-tables.md`) and updated SRS `README.md`.

## Prior / Firestore Allowlist Organization, Bottom-Bar Navigation & Performance

### Firestore Security Rules
- Grouped approved Google Sign-In email checking cleanly into `allowedEmails()` and `isAllowedEmail()` inside `firestore.rules`, integrated into `isOwner(userId)` with step-by-step Firebase Console Rules publishing instructions while keeping all existing access, paths, subcollections, and validation rules unchanged.
- Added emulator rules test in `firestore.test.js` verifying preserved owner access when empty and case-insensitive verified email allowlist enforcement when populated.

### Bottom-Bar Navigation & Directional Transitions
- Kept the centered Turmeric `+` New Order button visible in `FloatingPillBottomBar` (as well as `NavigationRail` and `PermanentNavigationDrawer`) across **Home (0)**, **Orders (1)**, **Sales (2)**, and **Settings (3)** so tapping `+` opens the New Order flow directly from any primary tab.
- Replaced abrupt tab switching in `AppShell.kt` with `AnimatedContent` directional horizontal sliding (`220ms` `FastOutSlowInEasing`, `SizeTransform(clip = true)`) computed from `targetIndex` vs. `currentIndex`.
- Disabled Android O+ `defaultFocusHighlightEnabled` (`res/values-v26/themes.xml`, `MainActivity.kt`, `AppShell.kt`) to prevent an unintended outer green focus border from appearing around the page on click while preserving the bottom bar active pill styling.

### Performance, Transitions & JankStats
- Matched `themes.xml` `android:windowBackground` and `android:colorBackground` to `KolamWhite` (`@color/kolam_white`) and ensured opaque `Surface` backgrounds across screens to eliminate navigation flickers.
- Added `androidx.metrics:metrics-performance:1.0.0` (`JankStats`) instrumentation in `MainActivity.kt` and `JankStatsUtils.kt` (`TrackScreenJankState`, `TrackScrollJankState`, `TrackGridScrollJankState`).
- Isolated Firestore `hasPendingWrites` and `isProfileFromCache` metadata flows in `MainViewModel.kt` with `.distinctUntilChanged()` on `uiState`, scoped `collectAsStateWithLifecycle()` to child hosts in `AppShell.kt` and `SettingsScreen.kt`, and switched `KadaiChromeComponents.kt` animated tab pills to `Modifier.drawBehind`.

### Navigation, Layout & Stale-Order Cutoff
- Added TopAppBar `SyncStatusPill`, removed rail/drawer Log out, and consolidated the signed-in Gmail card + **Log out** button inside **Settings → Account**.
- Streamlined **Home** to 2 KPIs (`Active orders`, `Seats free`) + interactive **Live floor status** cards + stale-order cutoff banner and `Settle` quick actions.
- Added `BusinessDayUtils.effectiveOrderBusinessDate` and `isOrderPastBusinessDayCutoff` to flag open orders left past the business-day cutoff on Home, Orders, and `OrderDetailPane`.
- Refined **Sales** (`Total sales` visibility toggle, omitted zero-delta rows, elevated **Cash vs UPI** & **Dine-in vs Takeaway** splits below KPIs, uniform `IntrinsicSize.Max` row height & `large` card shapes) and **Settings** (full-width **Menu** & **Tables and seats** `SettingsRowCard`s).

## Prior / UI Streamlining, Link Seats & Audit Release

### UI Streamlining & Navigation
- Added shared chrome primitives in `KadaiChromeComponents.kt`: `KadaiPillSearchBar`, `KadaiSegmentedTabs`, `SectionHeaderWithAction`, and `FloatingPillBottomBar`.
- Added floating pill bottom dock on compact phones (`< 600.dp`) with live Active Orders badge and centered Turmeric `+` New Order action (hidden inside full-screen order details), plus circular `+` New Order button on tablet `NavigationRail`.
- Added Home top order lookup (`home_search_input`) + quick `+` action, 2×2 icon-badged KPI cards, pill `New order` CTA, and `View all` orders shortcut.
- Updated `OrdersScreen`, `NewOrderScreen`, `SalesScreen`, `SettingsScreen`, and `MenuAndTableSettingsPanes` with pill search bars, pill segmented tabs, `Store`/`Account` settings filter + section group headers, live status subtitles, and two-pane `VerticalDivider` alignment.
- Prevented stale `selectedTable` / `linkedSeats` / `tableId` state from leaking into Takeaway orders when switching order type in Step 2.

### Multi-Table Shared Bill (Link Seats)
- Added backward-compatible `linkedSeats` support on `RestaurantOrder` (`tableId`, `tableName`, `chairId`, `chairLabel`).
- Added **Link Seats** multi-table free-chair picker sheet and `→ T#` occupancy badges on linked chairs, with tap-to-open-bill / unlink actions and unified bill settlement/cancellation.

### Authentication & Security
- Unified branded Login & Cold-Start Unlock screen (`AuthScreen.kt` + `AppShell.kt`) preserving Firebase Auth persistence, biometric prompt, passcode fallback, and Google account re-verification reset.
- Separated **Application Login Session** from **Protected Settings Authorization** (UID-bound 15-minute monotonic `elapsedRealtime()` window via `SettingsSessionManager`).
- Upgraded Settings passcode hashing to salted **PBKDF2-HMAC-SHA256** (`v2:100000:<saltHex>:<hashHex>`) with constant-time verification and automatic silent upgrade of legacy hashes.
- Redacted email/provider PII and debug payloads from release logs (`FirestoreErrorHandler.kt`, `AuthScreen.kt`) and excluded `sharedpref`/`database` domains in `backup_rules.xml` and `data_extraction_rules.xml`.

### UX & Performance
- Added an accessible eye visibility toggle on the Home **Sales Today** KPI card (`home_sales_visibility_toggle`) to mask/unmask revenue (`₹ •••••`).
- Added high-refresh-rate `Display.Mode` negotiation in `MainActivity.kt` (adapting from 60 Hz up to device max FPS).
- Moved Base64 image & dynamic UPI QR generation off the UI thread (`Dispatchers.Default`), replaced `ImageUtils` cache with a 12 MB byte-sized `LruCache`, fixed `NewOrderScreen` `derivedStateOf` cart tracking, optimized `computeAnalyticsForRange` to single-pass, and tightened navigation transitions (160ms horizontal slide, `EnterTransition.None`/`ExitTransition.None` for tabs, opaque `Surface` roots).

### Modularity, Tests & Documentation
- Split `OrdersAndPaymentScreens.kt` into `OrdersScreen.kt`, `OrderDetailPane.kt`, and `PaymentScreen.kt`.
- Split `SettingsScreen.kt` into `SettingsScreen.kt`, `SettingsPasscodeGate.kt`, `AccountAndSecurityPanes.kt`, `MenuAndTableSettingsPanes.kt`, and `StoreConfigAndBackupPanes.kt`.
- Added offline unit test suite `AuthAndSessionTest.kt` and updated `ExampleRobolectricTest.kt`.
- Maintained SRS `README.md` (with full functional spec & active package inventory) and `CHANGELOG.md`.
