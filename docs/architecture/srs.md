# KadaiOrder — Software Requirements Specification (SRS)

> **Current Live Version:** `v1.4.1` (`versionCode = 14`, GitHub Release ID `497356121`) · **Last Verified:** `2026-12-25` · **Docs Hub:** [`../README.md`](../README.md)

Lightweight multi-device restaurant order management, Kitchen Display Mode (KDS), seat occupancy, Cash/UPI/Split billing, offline-first sync replay, Jetpack Glance widgets, Smart Shift Alerts, and daily sales analytics Android application built with Kotlin, Jetpack Compose, Material Design 3, Room v4, WorkManager, Firebase Auth (Google Sign-In via Jetpack Credential Manager), and Cloud Firestore.

## 1. Application Identity & Configuration
- **App Name**: `KadaiOrder`
- **Application ID**: `com.aistudio.kadaiorder.rkmpxq` (`namespace`: `com.example`)
- **Version**: `1.4.1` (`versionCode = 14`) — **LIVE** on `jebasagnel/kadaiorder-releases` (GitHub Release ID `497356121`) & Firestore rules deployed `2026-12-25`
- **Android SDK Targets**: `minSdk 24`, `targetSdk 36`, `compileSdk 36.1`, Java 11
- **Firebase Project / Database**: `gen-lang-client-0037765315`, Cloud Firestore database `ai-studio-android-kadaiord-a8630f90-3dda-4a7b-9856-6732bff7dac3`
- **Permissions**: `INTERNET`, `ACCESS_NETWORK_STATE`, `USE_BIOMETRIC`, `REQUEST_INSTALL_PACKAGES`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` (plus zero-permission Android Photo Picker `PickVisualMedia`)

## 2. Functional Requirements & Modules

### 2.1 Adaptive Navigation & Chrome
- **Compact Phones (`< 600.dp`)**: `ModalNavigationDrawer` + `TopAppBar` (with `SyncStatusPill` offline/syncing/synced indicator) + true floating pill bottom dock (`FloatingPillBottomBar` in `KadaiChromeComponents.kt`, overlaid at `Alignment.BottomCenter` over a transparent backing with `LocalFloatingBottomBarInset` / `FloatingBottomBarClearance = 96.dp`, `RoundedCornerShape(34.dp)`, soft `14.dp` elevation, `navigationBars` inset spacing, `#202327` dock base in Dark mode / crisp white in Light mode, reusing the shared **`SlidingTabIndicator`** driven by measured slot coordinates + `animateDpAsState` `Spring.DampingRatioNoBouncy` / `Spring.StiffnessMediumLow` gliding behind a stationary `zIndex(2f)` `54.dp` centered Turmeric `+` New Order action, `23.dp` icons, `11.sp` labels, and a bordered `18.dp` `tnum` **Orders** badge ring) ordered left-to-right as Home (0), Orders (1), `+`, Sales (2), and Settings (3). The bottom dock hides on full-screen order detail/payment views, and snackbars offset cleanly above the floating pill.
- **Medium / Tablets (`600.dp..1200.dp`)**: Persistent `NavigationRail` with app emblem, circular Turmeric `+` quick New Order button (`rail_new_order` across all primary tabs), and primary tabs (Log out is consolidated into **Settings → Account**).
- **Large Screens (`> 1200.dp`)**: `PermanentNavigationDrawer` (`280.dp`) with `+` New Order action (`drawer_new_order`) alongside content.
- **Directional Tab Transitions & Opaque Surfaces**: Activity `windowBackground` and `colorBackground` in `themes.xml` match `KolamWhite` (`#F8FAF7`), `defaultFocusHighlightEnabled = false` (`values-v26/themes.xml`, `MainActivity`, `AppShell`) prevents unintended outer focus outlines on click, every destination/tab root uses an opaque `Surface(color = MaterialTheme.colorScheme.background)`, and switching bottom tabs uses `AnimatedContent` with direction computed from `targetIndex` vs `currentIndex` (`220ms` `FastOutSlowInEasing` horizontal slide + `SizeTransform(clip = true)`), alongside 160ms horizontal detail pushes guarded with `launchSingleTop` and `Lifecycle.State.RESUMED`.
- **Reusable Chrome Primitives**: `KadaiPillSearchBar`, **`SlidingSegmentedControl` / `SlidingTabIndicator`** (`SlidingSegmentedControl.kt`, wrapped by `KadaiSegmentedTabs` — single damped-spring sliding pill, `animateColorAsState` text/icon tints, `48.dp` min touch targets, `1.dp` hairline border, dynamic equal-width & `scrollable` modes, optional icons, `Role.Tab` semantics — applied across Settings, Appearance, Orders, New Order Step 2 & menu categories, Menu/Categories, Combo builder categories, `AddItemsDialog`, Payment method / discount mode / UPI QR toggles, Sales period & secondary order-type/payment filters, Auth first-time language switcher, and `FloatingPillBottomBar`), `SectionHeaderWithAction`, and `FloatingPillBottomBar`.

### 2.2 Authentication, Cold-Start Unlock & Protected Settings
- **Unified Login & Cold-Start Unlock (`AuthScreen.kt` & `AppShell.kt`)**:
  - Persists Firebase Auth across app restarts (never calls `signOut()` on close) to keep offline Firestore cache and `users/{uid}` sync intact.
  - Holds `SplashOverlay` briefly until Firebase Auth and returning security preferences resolve.
  - **First-Time Sign-In (`currentUser == null`)**: Language selector (English / Tanglish / Hinglish) and Google Sign-In via Jetpack `CredentialManager`. Upon sign-in, `AppShell` enforces fail-closed server verification (`fetchReturningUserSecurityPrefs(..., deviceKey, preferServer = true)`) before unlocking, surfacing `OfflineSecurityVerificationGate` if offline and locking wiped/reinstalled/unknown Kitchen devices straight into `KitchenQueueScreen` via `KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState`.
  - **Returning Customer Unlock (`currentUser != null && !isSessionUnlocked`)**: Reuses the exact branded login card while hiding first-time language controls, displays the signed-in Gmail, and unlocks via `BiometricPrompt` (disabled when restricted by Kitchen lock) or App Password/PIN, with `Switch Account / Sign Out` and Google re-verification password reset (restricted to trusted Counter devices).
- **Protected Settings Session (`SettingsSessionManager`, `PinAttemptLimiter`)**:
  - Tracks Settings authorization per Firebase `uid` using monotonic `SystemClock.elapsedRealtime()` for a 15-minute window.
  - Passcodes use salted `PBKDF2WithHmacSHA256` (100,000 iterations, 16-byte `SecureRandom` salt, constant-time `MessageDigest.isEqual`) in `PinSecurity.kt`, protected by `PinAttemptLimiter` (30-second monotonic cooldown after 5 consecutive wrong passcode attempts).
  - Switching tabs preserves the active 15-minute window; timeout, account switch, or explicit logout immediately re-locks Settings (and clears Home Screen widget state via `KadaiWidgetUpdater.refreshAll`).
- **Release Auth Lockdown & Preview Sandbox (`AuthGateway.kt`, `PreviewAuditTracker.kt`)**:
  - Production `release` builds compile with `BuildConfig.PREVIEW_SANDBOX_AUTH = false` and strictly bind `RealFirebaseAuthGateway` (Google Sign-In + `isAllowedEmail()` + `isOwner(userId)`).
  - Debug-only preview builds (`BuildConfig.PREVIEW_SANDBOX_AUTH = true`) can use `PreviewSandboxAuthGateway` to test screens without login, writing isolated audit events strictly under write-only `/preview_audits/{sessionId}` without ever writing to `/users/{userId}` live data.

### 2.3 Home Dashboard (`HomeScreen.kt`)
- **Streamlined KPI Row (2 KPIs)**:
  - **Active Orders** count (`kpi_active_orders`)
  - **Mode-Adaptive KPI 2**: **Seats Free** (`free of total`, `kpi_seats_free`) when Table Management is **ON**, or **Completed Today** (`kpi_completed_today`) when Table Management is **OFF**.
- **Mode-Adaptive Floor / Quick Counter Indicator**:
  - **Table Management ON**: Interactive **Live Floor Status** (`home_floor_table_*`, `home_floor_dots_*`) displaying compact mini seat-dot strips (green primary, amber linked, outlined free, capped at 8), free/full counts, and live bill total & elapsed minutes (`₹420 · 18m` / `N bills · ₹X`, 60s ticker when dine-in bills are active). Tapping an occupied table opens `OrderDetailPane`; tapping a free table opens `NewOrderScreen` directly at **Step 2 (Table & Available Seat Selection)** pre-selected and scrolled to that table (after prompting if a conflicting cart draft exists).
  - **Table Management OFF**: Compact inline mode pill (`home_quick_mode_pill`: `Quick: Pay-Now` or `Quick: Eat-Then-Pay`) beside the **Active orders** header while preserving any existing active orders below.
- **Unfinished Draft Banner, Actionable Empty Card & Stale-Order Alert**: Surfaces Resume/Discard banner for persisted Room order drafts, provides an inline `+ New order` CTA (`home_empty_new_order_button`) inside the empty active orders card, displays `home_stale_orders_banner` for open orders past business-day cutoff (`BusinessDayUtils.isOrderPastBusinessDayCutoff`), and renders `OrderSummaryCard` rows with stale badges (`order_stale_badge_*`) and quick 48dp `Settle` actions (`order_quick_settle_*`).
- **Floating Bottom Dock Clearance**: Applies `LocalFloatingBottomBarInset.current` (`96.dp`) bottom scroll clearance on compact phones.

### 2.4 Order Taking, Menu Redesign & Link Seats (`NewOrderScreen.kt`, `OrderDetailPane.kt`)
- **Dual-Mode Order Entry**:
  - **Table Management ON (Default — 4-Step Hotel Flow)**: Order Type → Table/Seats (+ optional Link Seats) or Takeaway details (`T-001` / `D-001`) → Single-column Menu Selection → Review & Place Order. Supports optional `preselectTableId` route argument (`new_order?preselectTableId={preselectTableId}`) from free floor tiles to jump past Step 1 directly into **Step 2 (Table & Available Seat Selection)** scrolled/pre-selected to that table (`step2_selected_table_header`, dynamic chair picker, `How many people?` stepper, and `Link seats from other tables`), then proceeding cleanly to Menu (`Step 3`) on **`Continue`**.
  - **Table Management OFF (Two-Mode Quick Counter Flow)**: `Quick Pay-Now ON` skips Steps 1–2 directly to Menu → `Place Order →` (`ROUTE_PAYMENT_QUICK`); `Quick Pay-Now OFF` (Eat-Then-Pay) shows Order Type chooser first (skipping table picker) and creates tableless active `ORDERED` bills.
- **Single-Column `MenuListCard` / `ComboListCard` / `ReviewOrderItemCard` & Sticky Dark-Green Cart Bar**: Uniform elevated cards with `ItemThumbnail`, optional FSSAI-style `DietaryMark`, fixed-width right action slot (`+ ADD` / `− qty +`), toggle-controlled Menu Combos (`Enable Combos`, default OFF), and sticky `BananaLeaf` + `Turmeric` summary bar.
- **Multi-Table Shared Bill (Link Seats — Table Management ON Only)**: Backward-compatible `linkedSeats` anchored to primary table; unified occupancy badges (`→ T#`), action dialogs, and atomic settlement/cancellation release. Completely hidden when Table Management is OFF.

### 2.5 Orders & Payments (`OrdersScreen.kt`, `OrderDetailPane.kt`, `PaymentScreen.kt`, `LocalOrderMergePolicy.kt`, `OrderDraftDatabase.kt`, `OrderReplaySyncEngine.kt`, `PendingOrderSyncWorker.kt`)
- **Orders List & Detail**: Responsive tablet split (`0.45f / 0.55f`) and single-pane phone flow, `Active` / `Completed` / `Cancelled` segmented tabs (`orders_tab_cancelled` excluded from sales totals), pill search bar, reactive business-date picker, stale-order & cancelled-exclusion audit banners, and rounded `AddItemsDialog` with category/combo filtering and double-tap guards.
- **Payments, Smart Adjustments & Split Billing (`PaymentScreen.kt`)**:
  - Inline editable final bill (`₹ Off` / `% Off` + direct final bill input, `BigDecimal` `HALF_UP` rounding, `₹0` 100%-off notice, single-tap reset).
  - **Cash**, **UPI** (exact-amount Dynamic ZXing QR + backup static QR toggle), and **Split (Cash + UPI)** (clamped UPI input + live Cash balance badge feeding exact `upiAmount` into the QR; `cashAmount`/`upiAmount` written to Firestore strictly for `SPLIT` payments).
- **Instant Local-First Settlement, Kitchen Display Sync (KDS) & Durable Background Replay**:
  - Room v4 (`KadaiLocalDatabase`, `DESTRUCTIVE_MIGRATION_ENABLED = false`, additive `MIGRATION_1_2`, `MIGRATION_2_3`, and `MIGRATION_3_4` creating `kitchen_tickets` & `kitchen_deltas`) persists drafts, Kitchen Display state/deltas, and settled `COMPLETED` orders (`syncPending = 1`) instantaneously; `LocalOrderMergePolicy` merges settled totals and frees Dine-In seats immediately before returning to **Home**.
  - `KdsCoordinator`, `KdsStateMachine`, `KitchenTicketSyncEngine`, `KitchenChimePlayer`, and partial stockout recalculation (`recalculateAdjustedOrderTotals`) power dual-device Counter/Kitchen workflows, automatic status badges, unique chimes, and immediate out-of-stock item bill deductions (`₹400 -> ₹200`).
  - `OrderReplaySyncEngine` + `PendingOrderSyncWorker` (`WorkManager`, `UNIQUE_WORK_NAME = "kadai_pending_order_sync"`, `NetworkType.CONNECTED`, `BackoffPolicy.EXPONENTIAL`, `ExistingWorkPolicy.KEEP`, `DEFAULT_BATCH_SIZE = 20`, `MAX_BATCHES_PER_RUN = 5`) replays pending orders idempotently with at most one `refreshAuthSession(forceTokenRefresh = true)` retry on `PERMISSION_DENIED`.

### 2.6 Sales Analytics (`SalesScreen.kt`, `SalesReportExporter.kt`)
- Reactive business-day rollover (`currentBusinessDate`, 30s ticks, DST-safe UTC day math, `effectiveOrderBusinessDate` fallback, 1-tap date-lag fix banner).
- Single-day (`Today`, `Yesterday`, `Pick date`) and `Custom range` (`From` / `To`) filters + Order Type (`All`, `Dine-In`, `Takeaway`) and Payment Mode (`Cash`, `UPI`) chips wired into single-pass `computeAnalyticsForRange` on `Dispatchers.Default`.
- Only `OrderStatus.COMPLETED` bills counted (with accurate Split `cashAmount`/`upiAmount` rollups); `CANCELLED` and `ORDERED` excluded.
- KPI grid (`tnum`, `vs prev`, privacy mask toggle `₹ •••••`, zero-delta omission), `Cash vs UPI` & `Dine-in vs Takeaway` split cards (or `Quick Billing Summary` when Table Management is OFF), compact bar labels (`₹12.9k`), category & item breakdowns, **WhatsApp closing summary** share, and **RFC-4180 CSV export** with formula-injection neutralization.

### 2.7 Settings & Guided Setup (`SettingsScreen.kt`, `MenuAndTableSettingsPanes.kt`, `MenuImportExportDialogs.kt`, `CategoryEditorSheet.kt`, `AccountAndSecurityPanes.kt`, `GuidedSetupScreen.kt`)
- Filterable 5-group Settings hub (`All`, `Store`, `Account` tabs): **Menu & Catalog** (flat-only AI Menu Import, Export JSON/CSV, Uncategorized bulk import, `EditCategoryBottomSheet`, Veg/Non-Veg `DietaryDisplayPrefs` toggle, Combos), **Tables & Order Flow** (`TableManagementPrefs` + `quickPayNowEnabled` + Dining Tables CRUD), **Billing & Business Day** (UPI/QR + default adjustment mode + cutoff), **Data, Backup & Sync** (v2 file-based backup & validated deduplicated restore via SAF/`FileProvider`), and **Shop Profile, Security & App** (`Profile | Security | App & Lang` tabs with Gmail card, Log out + widget clear, Delete Account, **Appearance (`Light | Dark | System`)** selector via `ThemePrefs`/`AppThemeController`, Home Screen Widgets pin card, App Updates, and clean `BuildConfig.VERSION_NAME`).

### 2.8 Home Screen Widgets, Smart Shift Alerts & In-App Updates
- **Jetpack Glance Home Screen Widgets (`widget/`, `res/xml/*_widget_info.xml`, `res/layout/preview_*_widget.xml`, `HomeWidgetsCard.kt`)**: **Quick Bill (`2×1`, compact `Bill`/`பில்`/`बिल` labels)**, **Today's Pulse (`2×2`, privacy mask toggle)**, and **Active Floor (`4×2`, capped at 3 open bills, turmeric dot strictly gated on `isSignedIn && pendingSyncCount > 0`)**. Read cached Room only (`LIMIT 500`), `@RemoteView`-safe XML previews, coalesced battery-friendly refreshes (skipping when unpinned), cleared on logout.
- **Smart Shift Notifications (`notifications/`)**: Localized every-2-hour shift pulse, pre-open, opening, unsettled-bill guard, pre-close, and day-end alerts (EN / Tanglish / Hinglish), rescheduled on `BOOT_COMPLETED`, `TIME_SET`, and `TIMEZONE_CHANGED`.
- **In-App Updates (`AppUpdateConfig.kt`, `AppUpdateManager.kt`, `AppUpdateUi.kt`, `scripts/publish_release.py`)**: Isolated GitHub Releases updater (`jebasagnel/kadaiorder-releases` fallback default), 6-day grace escalation with daily localized reminders, billing-safe deferral during active checkout, `FileProvider` + `REQUEST_INSTALL_PACKAGES` direct APK install with SHA-256 verification.

### 2.9 Performance, Metadata Isolation & JankStats Telemetry (`MainViewModel.kt`, `JankStatsUtils.kt`)
- Isolated `_hasPendingWrites` and `_isProfileFromCache` flows with `.distinctUntilChanged()` on `uiState`.
- `androidx.metrics:metrics-performance:1.0.0` (`JankStats`) screen and scroll state tracking across primary views.

### 2.10 Linked Documentation Subfolders
- **Business Requirements (BRD)**: [`../brd/brd.md`](../brd/brd.md)
- **Page-Wise FRDs**: [`../frd/README.md`](../frd/README.md) (`01` through `09`)
- **Page-Wise Test Cases & Traceability**: [`../test-cases/README.md`](../test-cases/README.md) (`01` through `10` + `TRACEABILITY_LOG.md`)
- **Releases & Versioning**: [`../releases/VERSIONING.md`](../releases/VERSIONING.md), [`../releases/RELEASING_UPDATES.md`](../releases/RELEASING_UPDATES.md), [`../releases/RELEASE_HISTORY.md`](../releases/RELEASE_HISTORY.md)
- **Security Review**: [`../security/security-review.md`](../security/security-review.md)

## 3. Theme & Color System (`ui/theme/Color.kt`, `Theme.kt`, `Shape.kt`, `data/preferences/ThemePrefs.kt`, `res/values/themes.xml`)
- **Theme Mode Preference (`AppThemeMode`)**: `LIGHT` (default), `DARK` (Neutral Obsidian Dark), `SYSTEM` — persisted via `SharedPrefsThemePrefs` (`kadai_theme_prefs`) and observed reactively via `AppThemeController.themeMode`, syncing system status/navigation bar icon brightness via `WindowCompat.getInsetsController`.
- **Light Palette (`LightKadaiColors`)**: `KolamWhite` (`#F8FAF7`), `SurfaceWhite` (`#FFFFFF`), `SurfaceMuted` (`#EEF2EF`), `Steel` (`#DDE3E1`), `BananaLeaf` (`#1E6B45`), `BananaLeafHeader` (`#1E6B45`), `OnBananaLeaf` (`#FFFFFF`), `Turmeric` (`#F2B01E`), `OnTurmeric` (`#3B2A20`), `FilterCoffee` (`#3B2A20`), `Chilli` (`#C23B2E`).
- **Neutral Obsidian Dark Palette (`DarkKadaiColors` — synced with Glance Widget Dark Tokens)**: `KolamDark` (`#0E0F11`), `SurfaceDark` (`#17191C`), `SurfaceMutedDark` (`#202327`), `SteelDark` (`#2C3036`), `BananaLeafNight` (`#47B07B`), `BananaLeafHeaderNight` (`#194B32`), `OnBananaLeafNight` (`#0A2416`), `BananaLeafSoftNight` (`#153325`), `TurmericNight` (`#F4BD3E`), `OnTurmericNight` (`#141517`), `TurmericSoftNight` (`#332910`), `FilterCoffeeLightInk` (`#F4F5F7`), `FilterCoffeeMutedLightInk` (`#9CA3AF`), `ChilliNight` (`#F27A6E`), `ChilliSoftNight` (`#3A1818`).
- **Shapes (`KadaiShapes`)**: `extraSmall` `6.dp`, `small` `10.dp`, `medium` `14.dp`, `large` `20.dp`, `extraLarge` `28.dp`

## 4. Cloud Firestore Schema & Security Rules (`firebase-blueprint.json`, `firestore.rules`)
- `/users/{userId}` — `RestaurantProfile`
- `/users/{userId}/categories/{categoryId}` — `MenuCategory`
- `/users/{userId}/items/{itemId}` — `MenuItem`
- `/users/{userId}/tables/{tableId}` — `DiningTable`
- `/users/{userId}/orders/{orderId}` — `RestaurantOrder` (optional `seatAllocations`, `linkedSeats`, and split-only `cashAmount`/`upiAmount`)
- `/shops/{shopId}/tickets/{ticketId}` and `/shops/{shopId}/deltas/{deltaId}` — KDS Kitchen tickets and stockout/item delta events (`isOwner(shopId)`)
- `/shops/{shopId}/config/kds` — `ShopKdsPolicy` (`kdsEnabled`, `ownerPinGuardEnabled`, `lockUnknownDevicesToKitchen`, `updatedByDeviceKey`)
- `/shops/{shopId}/devices/{deviceKey}` — `ShopDeviceBinding` keyed by salted SHA-256 `kdev_<32-hex>` (`role`, `trustedCounter`, enforcing `!(role == 'KITCHEN' && trustedCounter == true)`)
- `/preview_audits/{sessionId}` and `/preview_audits/{sessionId}/events/{eventId}` — Isolated write-only AI Studio Preview Sandbox audit trail (`allow read, delete: if false`, `env == "ai_studio_preview"`, `sessionId` matching `^preview_[a-zA-Z0-9_\-]+$`, never touches live `/users/{userId}` data)
- **Security Rules (`firestore.rules`, deployed `2026-12-25`)**: Per-owner isolation via `isOwner(userId)` / `isOwner(shopId)` across `/users/{userId}`, `/shops/{shopId}`, and all subcollections, strict field/state validation, and centralized `allowedEmails()` / `isAllowedEmail()` helper.

## 5. Packages & Dependencies Used
- **Build & Gradle Plugins (`gradle/libs.versions.toml`, `app/build.gradle.kts`)**: AGP `9.1.1`, Kotlin Compose `2.4.21`, KSP `2.3.6` *(upgraded from `2.3.5` to resolve headless `AWT-EventQueue-0` NPE / KSP Issue #2763)*, Google Services `4.5.0`, Secrets Gradle Plugin `2.0.1`
- **Active Runtime Libraries**: Compose BOM `2024.09.00` (`ui`, `ui-graphics`, `material3`, `material-icons-core`), `core-ktx:1.18.0`, `activity-compose:1.10.1`, `lifecycle-*:2.8.7`, `navigation-compose:2.8.9`, `room-runtime`/`room-ktx`/`room-compiler`:`2.7.0`, `metrics-performance:1.0.0`, `work-runtime-ktx:2.10.1`, `glance-appwidget`/`glance-material3`:`1.1.1`, Firebase BOM `35.1.0` (`firebase-auth`, `firebase-firestore`), `credentials`/`credentials-play-services-auth`:`1.5.0`, `googleid:1.1.1`, `biometric:1.1.0`, `zxing:core:3.5.3`, `kotlinx-coroutines-core`/`android`:`1.10.2`
- **Testing & Debug Tooling**: `junit:4.13.2`, `robolectric:4.16.1`, `kotlinx-coroutines-test:1.10.2`, `work-testing:2.10.1`, `androidx.test:core:1.6.1`, `androidx.test.ext:junit:1.3.0`, `ui-test-junit4`, `ui-tooling`, `ui-test-manifest`, `runner:1.6.2`, `espresso-core:3.7.0`

## 6. Build & Verification
```bash
# Run JVM & Robolectric unit tests (173 tests across 25 suites)
./gradlew :app:testDebugUnitTest --console=plain

# Build debug APK
./gradlew :app:assembleDebug
```
