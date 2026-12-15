# KadaiOrder — Software Requirements Specification (SRS)

Lightweight multi-device restaurant order management, seat occupancy, Cash/UPI billing, and daily sales analytics Android application built with Kotlin, Jetpack Compose, Material Design 3, Firebase Auth (Google Sign-In via Jetpack Credential Manager), and Cloud Firestore.

## 1. Application Identity & Configuration
- **App Name**: `KadaiOrder`
- **Application ID**: `com.aistudio.kadaiorder.rkmpxq` (`namespace`: `com.example`)
- **Android SDK Targets**: `minSdk 24`, `targetSdk 36`, `compileSdk 36.1`, Java 11
- **Firebase Project / Database**: `gen-lang-client-0037765315`, Cloud Firestore database `ai-studio-android-kadaiord-a8630f90-3dda-4a7b-9856-6732bff7dac3`
- **Permissions**: `INTERNET`, `ACCESS_NETWORK_STATE`, `USE_BIOMETRIC` (plus zero-permission Android Photo Picker `PickVisualMedia`)

## 2. Functional Requirements & Modules

### 2.1 Adaptive Navigation & Chrome
- **Compact Phones (`< 600.dp`)**: `ModalNavigationDrawer` + `TopAppBar` (with `SyncStatusPill` offline/syncing/synced indicator) + floating pill bottom dock (`FloatingPillBottomBar` in `KadaiChromeComponents.kt`) ordered left-to-right as Home (0), Orders (1, with live active-orders badge), centered Turmeric `+` New Order action (accessible across **Home**, **Orders**, **Sales**, and **Settings**), Sales (2), and Settings (3). The bottom dock hides only on full-screen order detail/payment views.
- **Medium / Tablets (`600.dp..1200.dp`)**: Persistent `NavigationRail` with app emblem, circular Turmeric `+` quick New Order button (`rail_new_order` across all primary tabs), and primary tabs (Log out is consolidated into **Settings → Account**).
- **Large Screens (`> 1200.dp`)**: `PermanentNavigationDrawer` (`280.dp`) with `+` New Order action (`drawer_new_order`) alongside content.
- **Directional Tab Transitions & Opaque Surfaces**: Activity `windowBackground` and `colorBackground` in `themes.xml` match `KolamWhite` (`#F8FAF7`), `defaultFocusHighlightEnabled = false` (`values-v26/themes.xml`, `MainActivity`, `AppShell`) prevents unintended outer focus outlines on click, every destination/tab root uses an opaque `Surface(color = MaterialTheme.colorScheme.background)`, and switching bottom tabs uses `AnimatedContent` with direction computed from `targetIndex` vs `currentIndex` (`220ms` `FastOutSlowInEasing` horizontal slide + `SizeTransform(clip = true)`), alongside 160ms horizontal detail pushes guarded with `launchSingleTop` and `Lifecycle.State.RESUMED`.
- **Reusable Chrome Primitives**: `KadaiPillSearchBar`, `KadaiSegmentedTabs` (with `drawBehind` animated pill), `SectionHeaderWithAction`, and `FloatingPillBottomBar` across Orders, New Order, Menu Settings, and Settings.

### 2.2 Authentication, Cold-Start Unlock & Protected Settings
- **Unified Login & Cold-Start Unlock (`AuthScreen.kt` & `AppShell.kt`)**:
  - Persists Firebase Auth across app restarts (never calls `signOut()` on close) to keep offline Firestore cache and `users/{uid}` sync intact.
  - Holds `SplashOverlay` briefly until Firebase Auth and returning security preferences resolve.
  - **First-Time Sign-In (`currentUser == null`)**: Language selector (English / Tanglish / Hinglish) and Google Sign-In via Jetpack `CredentialManager`.
  - **Returning Customer Unlock (`currentUser != null && !isSessionUnlocked`)**: Reuses the exact branded login card while hiding first-time language controls, displays the signed-in Gmail, and unlocks via `BiometricPrompt` (automatic prompt when fingerprint is enabled) or App Password/PIN, with `Switch Account / Sign Out` and Google re-verification password reset.
- **Protected Settings Session (`SettingsSessionManager`, `PinAttemptLimiter`)**:
  - Tracks Settings authorization per Firebase `uid` using monotonic `SystemClock.elapsedRealtime()` for a 15-minute window.
  - Passcodes use salted `PBKDF2WithHmacSHA256` (100,000 iterations, 16-byte `SecureRandom` salt, constant-time `MessageDigest.isEqual`) in `PinSecurity.kt`, protected by `PinAttemptLimiter` (30-second monotonic cooldown after 5 consecutive wrong passcode attempts).
  - Switching tabs preserves the active 15-minute window; timeout, account switch, or explicit logout immediately re-locks Settings.

### 2.3 Home Dashboard (`HomeScreen.kt`)
- **Streamlined KPI Row (2 KPIs)**:
  - **Active Orders** count (`kpi_active_orders`)
  - **Mode-Adaptive KPI 2**: **Seats Free** (`free of total`, `kpi_seats_free`) when Table Management is **ON**, or **Completed Today** (`kpi_completed_today`) when Table Management is **OFF**.
- **Mode-Adaptive Floor / Quick Counter Card**:
  - **Table Management ON**: Interactive **Live Floor Status** (`home_floor_table_*`) displaying per-table free vs occupied seat indicators and quick tap access to open/manage active bills or start a dine-in order for that table.
  - **Table Management OFF**: Clean **Quick Counter Mode** card (`home_quick_mode_card`) with one-tap **New Order** launch while preserving any existing active orders below.
- **Stale-Order Cutoff Alert & Active Orders Feed**: Displays `home_stale_orders_banner` when active orders remain open past the configured business-day cutoff (`BusinessDayUtils.isOrderPastBusinessDayCutoff`), alongside `OrderSummaryCard` rows featuring stale badges (`order_stale_badge_*`) and quick 48dp `Settle` actions (`order_quick_settle_*`).

### 2.4 Order Taking, Menu Redesign & Link Seats (`NewOrderScreen.kt`, `OrderDetailPane.kt`)
- **Dual-Mode Order Entry**:
  - **Table Management ON (Default — 4-Step Hotel Flow)**:
    1. Choose order type (**Dine-in** or **Takeaway**).
    2. Configure details with inline `KadaiSegmentedTabs` (`step2_switch_dine_in` / `step2_switch_takeaway`): interactive table grid + `InteractiveChairPicker` + guest stepper + optional customer name + **Link Seats** (`LinkSeatsBottomSheet`) for Dine-in, or auto-numbered `T-001` preview + customer name for Takeaway. Switching to Takeaway cleanly isolates Dine-in table/linked-seat state so Takeaway orders never inherit stale `tableId` values.
    3. Menu selection with `KadaiPillSearchBar`, `CircleShape` category filter chips, full-width single-column `MenuListCard`s, and sticky `BananaLeaf` bottom cart summary + `Review →` CTA.
    4. Preview / Review Order (`review_order_header_card`, single-column `ReviewOrderItemCard`s with `ItemThumbnail`, pill `- qty +` stepper, remove action, and sticky `BananaLeaf` + `Turmeric` `confirm_order_button` bottom bar) with atomic placement (`MainViewModel.placeOrder`) and seat-conflict resolution.
  - **Table Management OFF (Quick Counter / Retail Mode)**:
    - Opens directly on **Menu Selection** (`step = 3`), skipping table selection, Link Seats UI, and pending queue creation.
    - Tapping the sticky bottom `Place Order →` CTA stores an in-memory `QuickCheckoutDraft` and routes straight to `PaymentScreen` (`ROUTE_PAYMENT_QUICK`), settling the bill immediately as a completed `TAKEAWAY` order with zero orphaned pending bills if abandoned.
- **Single-Column `MenuListCard` / `ComboListCard` / `ReviewOrderItemCard` & Sticky Dark-Green Cart Bar**:
  - Uniform full-width elevated cards (`minHeight = 92.dp`, centered `LazyColumn` up to `700.dp`) featuring left `ItemThumbnail` + bold item title + category subtitle (or compact combo item breakdown `"1x Veg Fried Rice • 1x Mango Juice"` for combos) + price (and savings pill for combos), and a fixed-width right slot toggling cleanly between an outlined `+ ADD` pill (`menu_add_*`) and solid `BananaLeaf` `- qty +` pill (`tile_*_dec`, `tile_*_inc`, or `review_*_dec` / `review_*_inc` + delete) without layout height shifts.
  - **Toggle-Controlled Menu Combos (`NewOrderScreen.kt`, `ComboManagementPane.kt`)**: When **Enable Combos** is ON, displays a **`Combos`** category filter chip (`menu_chip_combos`) alongside user categories (`All`, `Combos`, `<categories>`) and includes active combos in `All`, `Combos`, and search results. Added combos enter the cart/bill as a single `OrderLine` (`categoryId = COMBOS_CATEGORY_ID`, `unitPricePaise = customPricePaise`, `comboBreakdown`) so Quick Counter mode, Table Management ON/OFF, editable bills, dynamic UPI QR, and Sales Analytics work seamlessly. Turning Combos OFF hides combo entry points while keeping saved combos and historical bills intact.
  - Rounded `BananaLeaf` sticky bottom cart bar (`sticky_cart_summary_bar` / `review_sticky_summary_bar`) displaying `"N items  |  ₹total"`, contextual subtitle (`Review before confirming` / `Direct to payment` / `Total · Table/Takeaway`), and `Turmeric` CTA button (`menu_review_button` / `confirm_order_button`).
- **Multi-Table Shared Bill (Link Seats — Table Management ON Only)**:
  - Active orders stay anchored to the primary table (`tableId`, `tableName`) while storing an optional backward-compatible `linkedSeats` list (`tableId`, `tableName`, `chairId`, `chairLabel`).
  - Users can multi-select free chairs from other tables via **Link Seats** either during order creation or inside an active `OrderDetailPane`.
  - Derived chair states mark linked chairs as occupied with an owner badge (e.g. `→ T1`); tapping a linked chair opens `LinkedChairActionDialog` to jump to the primary bill or unlink that chair.
  - Settling or cancelling the primary bill frees all primary and linked seats together.
  - Whenever **Table Management** is toggled **OFF**, all Link Table buttons, linked-seat chips/badges, sheets, and dialogs across Home, Orders, New Order, and Order Details are hidden/dismissed.

### 2.5 Orders & Payments (`OrdersScreen.kt`, `OrderDetailPane.kt`, `PaymentScreen.kt`, `LocalOrderMergePolicy.kt`, `OrderDraftDatabase.kt`)
- **Orders List & Detail**: Responsive two-pane tablet split (`VerticalDivider` + `0.45f / 0.55f`) and single-pane phone flow, pill `Active` / `Completed` / `Cancelled` segmented tabs (`orders_tab_cancelled` for cancelled-bill audit visibility without counting cancelled bills in sales totals), pill search bar, business-date picker (`orders_date_picker_button`) synchronized with the live `currentBusinessDate` rollover flow, stale-order cutoff banner (`orders_stale_banner`), cancelled-exclusion audit banner (`orders_cancelled_banner`), stale & cancelled card badges (`order_cancelled_badge_*`), and inline stale/cancelled status badges & notices inside `OrderDetailPane`.
- **Add-On Sheet (`AddItemsDialog` in `OrderDetailPane.kt`)**: Rounded card-and-pill modal featuring `KadaiPillSearchBar`, horizontal category filter chips (`All`, conditional `Combos` when Combos are enabled, and user categories), bounded scrolling `AddItemPickerCard` rows with thumbnails, `₹` `tnum` prices, non-crowding `- 0 +` pill steppers, selected count/total pill, empty-search feedback, and double-tap guards on order mutations (`isMutatingOrder` / `isSubmittingAdd`).
- **Payments, Split Billing & Instant Local-First Settlement (`PaymentScreen.kt`)**:
  - **Inline Bill Amount Override (`payment_edit_amount_button`, `payment_bill_amount_input`)**: Optional direct override of the final bill amount (`> ₹0` up to `₹999,999.99` / `99_999_999L` paise via `BusinessDayUtils.parseEditableBillRupeesToPaise`) with an `Adjusted` indicator and single-tap `Reset` (`payment_reset_amount_button`) back to calculated item subtotal.
  - **Cash, UPI & Split (Cash + UPI) with Dynamic UPI QR**: Cash change-to-return, exact-amount Dynamic UPI QR (`QrCodeUtils.buildUpiPaymentUri`), and a compact **Split** mode (`pay_method_split`) with one clamped **UPI Amount (`₹`)** input + live **`Cash: ₹{total - upiAmount}`** badge feeding the exact `upiAmount` into the UPI QR generator. `cashAmount` and `upiAmount` are persisted locally and sent to Firestore only for `SPLIT` payments so Cash and UPI settlements remain compatible with both older and updated `firestore.rules`.
  - **Instant Local Settlement & Direct Home Return**: Tapping **Confirm payment** persists settled orders locally in Room (`KadaiLocalDatabase` v3 via additive `MIGRATION_2_3`), merges settled totals and table seat releases immediately via `LocalOrderMergePolicy`, displays a confirmation snackbar, and navigates straight back to **Home** while Firestore sync runs asynchronously in the background (with an automatic auth token refresh retry and non-blocking handling of `PERMISSION_DENIED`/network failures). Route entry (`ROUTE_PAYMENT/{orderId}`) and settlement also validate document IDs and `ORDERED` state preconditions (`InputSanitizer`).

### 2.6 Sales Analytics (`SalesScreen.kt`)
- **Live Business-Day Rollover & Sync (`BusinessDayUtils.kt`, `MainViewModel.kt`)**: Uses dynamic device-timezone/UTC formatters, rounded UTC calendar day arithmetic (`roundToInt()`), `effectiveOrderBusinessDate` fallback (`paidAt` / `createdAt` when `businessDate` is missing/malformed), and a reactive `currentBusinessDate` `StateFlow` refreshed every 30s so `Today` / `Yesterday` views auto-advance across midnight or cutoff rollovers without a 1-day stale cache lag. Displays the active business day + cutoff time (`sales_business_day_label`).
- Single-day (`Today`, `Yesterday`, `Pick date`) and `Custom range` (`From` / `To`) filtering.
- Off-main-thread single-pass aggregation (`MainViewModel.computeAnalyticsForRange` on `Dispatchers.Default`) counting **only `OrderStatus.COMPLETED`** orders and finalized `totalPaise` (including edited bills and accurate Split `cashAmount`/`upiAmount` rollups into **Cash vs UPI** and the **Day-End WhatsApp Summary**; `CANCELLED` and `ORDERED` bills are strictly excluded).
- Period KPI grid (uniform `IntrinsicSize.Max` row height, `MaterialTheme.shapes.large` cards) with eye visibility privacy toggle (`sales_visibility_toggle` / `₹ •••••` mask) on the **Total sales** card and automatic omission of redundant zero-delta rows (`delta == 0 && previous == 0`).
- **Cash vs UPI** and **Dine-in vs Takeaway** split cards positioned immediately below the KPI grid, followed by the interactive bar chart, **Sales by category** donut/bar chart, and **Items sold** breakdown.

### 2.7 Settings & Guided Setup (`SettingsScreen.kt`, `MenuAndTableSettingsPanes.kt`, `MenuImportExportDialogs.kt`, `AccountAndSecurityPanes.kt`, `GuidedSetupScreen.kt`)
- Grouped & filterable Settings menu (`All`, `Store`, `Account` `KadaiSegmentedTabs`) with live `Store & operations` and `Account & system` section headers, full-width `SettingsRowCard` rows for **Menu** (`settings_row_menu`) and **Tables and seats** (`settings_row_tables`), and icon-badged rows with live status subtitles.
- **Menu Management Tools (`MenuSettingsPane` — strictly scoped inside Settings → Menu)**:
  - **AI Menu Import (`menu_import_open_button`, `MenuImportDialog`, `MenuImportParser`)**: Copyable flat-list `Item Name | Price` AI prompt (`AI_MENU_EXTRACTION_PROMPT`), multi-line `OutlinedTextField` + one-tap `Paste` button (`menu_import_paste_button`) + live detected count indicator (`menu_import_live_count_text`) or zero-permission SAF `OpenDocument` upload (max 512 KB on `Dispatchers.IO`), flat-only parsing with `\r\n`/`\r`/Unicode line-ending normalization, flattened single-line pair splitting (multiple `Name | Price` or `Name - Price` entries collapsed on one line), and deterministic sanitization (`sanitizeMenuItemName` strips `/`, `@`, `.`, `₹`, `$`, `*`, `#`, commas, quotes, and brackets while keeping `[A-Za-z0-9 ]` such as `"Chicken 65"`; `parsePriceInputToPaise` cleans `₹`/`Rs`/`INR`/`/-` and rejects invalid/zero/negative/`NaN` prices), zero silent item loss (all rows appear in an unclipped scrollable `LazyColumn` preview with `Total Detected • Ready • Duplicates • Needs Fix` summary, `Check Name` / `Check Price` / `Ready` / `Duplicate` / `Skipped` badges, inline Name/Price editing + one-tap `Auto-Rename` / `Skip` / `Remove All Duplicates` / per-row delete, pluralized `Import 1 Item` / `Import Y Items` CTA, and chunked `WriteBatch` commit via `RestaurantRepository.importMenuCatalogBatch` into a single existing or `General` category without altering Firestore rules).
  - **Bulk Category Move (`menu_bulk_move_toggle_button`, `BulkMoveCategoryDialog`)**: Multi-select checkboxes on **Settings → Menu → Items** with inline target category creation and chunked batch update (`['categoryId', 'updatedAt']` only, matching `firestore.rules`).
  - **Menu Catalog Export (`menu_export_open_button`, `MenuExportDialog`, `MenuCatalogExporter`)**: Exports current categories and items as JSON (re-importable) or CSV via Android Share (`Intent.ACTION_SEND`) or SAF `CreateDocument`.
- **Table Management On/Off Toggle (`TableManagementPrefs`)**: Placed inside **Tables and seats** (`TablesSettingsPane`: `tables_pane_toggle_card`, `tables_pane_table_management_switch`) so table-related controls stay grouped together, persisted per signed-in UID in `SharedPreferences` (default: `ON`), with live mode reflected in the Settings `Tables and seats` row subtitle.
- **Account Pane**: Consolidated signed-in Gmail card (`settings_account_email_card`), account profile controls, **Log out** (`settings_logout_button` with unsynced pending-writes confirmation guard), and account deletion.
- Full CRUD for Menu Categories, Menu Items (with dirty/attempted-save validation & optional 300px compressed Base64 photos), Dining Tables & Seats (with active-usage protection), **Menu Combos** (per-UID `Enable Combos` toggle defaulting OFF in `CombosPrefs`, `ManageCombosPane` + 2-step cross-category `ComboBuilderDialog` persisted locally per UID via `FileComboStore` with item snapshot sync badges and `combos` backup exclusion), Merchant UPI ID/QR, Business Day cut-off time (applied from next business day, with non-blocking `business_day_daytime_warning` notice when configured between 6:00 AM and 11:59 PM), Language switching, and Cloud Backup status/sync verification/localized store backup export. Input text/document IDs are sanitized and bounded via `InputSanitizer` before Firestore writes, URI building, and local combo storage.

### 2.8 Performance, Metadata Isolation & JankStats Telemetry (`MainViewModel.kt`, `JankStatsUtils.kt`)
- **Firestore Metadata Isolation**: `MainViewModel` separates `_hasPendingWrites` and `_isProfileFromCache` into dedicated `StateFlow<Boolean>`s and applies `.distinctUntilChanged()` on `uiState` (`RestaurantSnapshot`) so cache/pending-write metadata flips update only the `TopAppBar` `SyncStatusPill` and `BackupSettingsPane` without recomposing lists or grids.
- **JankStats Instrumentation**: `MainActivity` tracks frame jank via `androidx.metrics:metrics-performance:1.0.0` (`JankStats`) during `onResume`/`onPause`, while `JankStatsUtils.kt` attaches `Screen` and `Scroll` performance state metadata across screens, lists, and grids.

### 2.9 Page-Wise Functional Requirements Documents (FRD)
Detailed per-page specifications are maintained under [`docs/frd/`](docs/frd/README.md):
- [01 — Authentication & Cold-Start Unlock](docs/frd/01-auth-and-unlock.md)
- [02 — Guided Onboarding Setup](docs/frd/02-guided-setup.md)
- [03 — Home Dashboard](docs/frd/03-home-dashboard.md)
- [04 — New Order & Menu Selection](docs/frd/04-new-order-and-menu.md)
- [05 — Orders Queue & Link Seats](docs/frd/05-orders-and-link-seats.md)
- [06 — Payment & Dynamic UPI QR Billing](docs/frd/06-payment-and-billing.md)
- [07 — Sales Analytics](docs/frd/07-sales-analytics.md)
- [08 — Settings, Security & Table Management](docs/frd/08-settings-and-tables.md)

## 3. Theme & Color System (`ui/theme/Color.kt`, `Theme.kt`, `Shape.kt`, `res/values/themes.xml`)
- **Background**: `KolamWhite` (`#F8FAF7`) — matched in XML (`colors.xml` / `themes.xml`) via `@color/kolam_white`
- **Cards & Elevated Containers**: `SurfaceWhite` (`#FFFFFF`), `SurfaceMuted` (`#EEF2EF`), borders `Steel` (`#DDE3E1`)
- **Primary Brand**: `BananaLeaf` (`#1E6B45`), `BananaLeafDark` (`#154E32`), `BananaLeafSoft` (`#E6F2EC`)
- **Secondary / Primary CTAs**: `Turmeric` (`#F2B01E`), `TurmericDark` (`#D99A10`), `TurmericSoft` (`#FFF5DB`)
- **Typography Ink**: `FilterCoffee` (`#3B2A20`), `FilterCoffeeMuted` (`#6B584C`)
- **Error / Destructive**: `Chilli` (`#C23B2E`), `ChilliSoft` (`#FCECEA`)
- **Shapes (`KadaiShapes`)**: `extraSmall` `6.dp`, `small` `10.dp`, `medium` `14.dp`, `large` `20.dp`, `extraLarge` `28.dp`

## 4. Cloud Firestore Schema & Security Rules (`firebase-blueprint.json`, `firestore.rules`)
- `/users/{userId}` — `RestaurantProfile`
- `/users/{userId}/categories/{categoryId}` — `MenuCategory`
- `/users/{userId}/items/{itemId}` — `MenuItem`
- `/users/{userId}/tables/{tableId}` — `DiningTable`
- `/users/{userId}/orders/{orderId}` — `RestaurantOrder` (includes optional `seatAllocations` and `linkedSeats`)
- **Security Rules (`firestore.rules`)**: Per-owner isolation via `isOwner(userId)` across `/users/{userId}` and all subcollections, strict field/state validation, and a centralized `allowedEmails()` / `isAllowedEmail()` helper with Firebase Console Rules publishing instructions (preserving existing access when empty and enforcing verified lowercase email matching once populated).

## 5. Packages & Dependencies Used

### Build & Gradle Plugins (`gradle/libs.versions.toml`, `app/build.gradle.kts`)
- **Android Gradle Plugin (`com.android.application`)**: `9.1.1`
- **Kotlin Compose Compiler Plugin (`org.jetbrains.kotlin.plugin.compose`)**: `2.4.21`
- **KSP (`com.google.devtools.ksp`)**: `2.3.5`
- **Google Services (`com.google.gms.google-services`)**: `4.5.0`
- **Secrets Gradle Plugin (`com.google.android.libraries.mapsplatform.secrets-gradle-plugin`)**: `2.0.1`

### Active Runtime Libraries (`implementation`)
- **Jetpack Compose BOM**: `androidx.compose:compose-bom:2024.09.00`
  - `androidx.compose.ui:ui`
  - `androidx.compose.ui:ui-graphics`
  - `androidx.compose.material3:material3`
  - `androidx.compose.material:material-icons-core`
- **AndroidX Core, Activity, Performance & Lifecycle**:
  - `androidx.core:core-ktx:1.18.0`
  - `androidx.activity:activity-compose:1.10.1`
  - `androidx.lifecycle:lifecycle-runtime-ktx:2.8.7`
  - `androidx.lifecycle:lifecycle-runtime-compose:2.8.7`
  - `androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7`
  - `androidx.navigation:navigation-compose:2.8.9`
  - `androidx.room:room-runtime:2.7.0`
  - `androidx.room:room-ktx:2.7.0` (`androidx.room:room-compiler:2.7.0` via KSP)
  - `androidx.metrics:metrics-performance:1.0.0` (`JankStats`)
- **Firebase BOM**: `com.google.firebase:firebase-bom:35.1.0`
  - `com.google.firebase:firebase-auth`
  - `com.google.firebase:firebase-firestore`
- **Google Sign-In & Credential Manager**:
  - `androidx.credentials:credentials:1.5.0`
  - `androidx.credentials:credentials-play-services-auth:1.5.0`
  - `com.google.android.libraries.identity.googleid:googleid:1.1.1`
- **Biometrics, QR & Concurrency**:
  - `androidx.biometric:biometric:1.1.0`
  - `com.google.zxing:core:3.5.3`
  - `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2`
  - `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2`

### Testing & Debug Tooling (`testImplementation` / `debugImplementation` / `androidTestImplementation`)
- **Unit & Compose Tests**: `junit:junit:4.13.2`, `org.robolectric:robolectric:4.16.1`, `org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2`, `androidx.test:core:1.6.1`, `androidx.test.ext:junit:1.3.0`, `androidx.compose.ui:ui-test-junit4`
- **Debug Inspection**: `androidx.compose.ui:ui-tooling`, `androidx.compose.ui:ui-test-manifest`
- **Android Test Runner**: `androidx.test:runner:1.6.2`, `androidx.test.espresso:espresso-core:3.7.0`

## 6. Build & Verification
```bash
# Run JVM unit & authentication session tests
gradle :app:testDebugUnitTest

# Build debug APK
gradle :app:assembleDebug
```
