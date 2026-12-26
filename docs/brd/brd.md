# KadaiOrder — Business Requirements Document (BRD)

> **Product:** `KadaiOrder` (`com.aistudio.kadaiorder.rkmpxq`) · **Current Live Version:** `v1.4.1` (`versionCode = 14`, GitHub Release ID `497356121`, rules deployed) · **Last Updated:** `2026-12-25` · **Docs Hub:** [`../README.md`](../README.md)

---

## Document Control & Revision History

| Property | Value |
| --- | --- |
| **Document ID** | `KADAI-BRD-001` |
| **Product / App Name** | `KadaiOrder` |
| **Application ID** | `com.aistudio.kadaiorder.rkmpxq` (`namespace`: `com.example`) |
| **Current Published Baseline** | `v1.4.1` (`versionCode = 14`, GitHub Release ID `497356121`) |
| **Distribution Channel** | Isolated GitHub Releases (`jebasagnel/kadaiorder-releases`) + In-App Updater |
| **Governance Policy** | **Mandatory Living Document** — MUST be updated alongside FRDs, SRS, Test Cases, Security Review, and Release Logs on every new process, feature, fix, release, or architectural decision discussed in chat. |

### BRD Evolution Ledger (Initial Plan → `v1.4.0`)

| Date | Covered Version Transition | Scope Added to Business Baseline | Linked Artifacts |
| --- | --- | --- | --- |
| Prior (Baseline) | Plan → `v1.0.0` (`1`) | Initial hotel/counter POS plan: Google Sign-In + PIN/Biometric cold-start unlock, multi-device Firestore sync, Dining Tables & Link Seats, Menu & Combos, Dietary badges, Smart discounts (`₹`/`%`), Dynamic UPI QR, Analytics, 5-group Settings | [`srs.md`](../architecture/srs.md), [`FRD 01–08`](../frd/README.md) |
| `2026-12-11` | `v1.0.0` → `v1.1.0` (`2`) | Quick Counter (`Pay-Now` vs `Eat-Then-Pay`) operational clarity, ₹0 bill edge case, dynamic build version visibility | [`CHANGELOG.md#110`](../../CHANGELOG.md) |
| `2026-12-11` | `v1.1.0` → `v1.2.0` (`3`) | Sequential daily Dine-In tokens (`D-001`), file-based Backup/Restore v2, WhatsApp closing summary & formula-safe CSV export | [`RELEASE_HISTORY.md`](../releases/RELEASE_HISTORY.md) |
| `2026-12-13` – `2026-12-14` | `v1.2.0` → `v1.2.2` (`4`–`5`) | Every-2-hour localized Smart Shift Alerts & Isolated GitHub In-App Updater with 6-day grace escalation | [`FRD-09`](../frd/09-widgets-alerts-and-updates.md), [`RELEASING_UPDATES.md`](../releases/RELEASING_UPDATES.md) |
| `2026-12-14` | `v1.2.2` → `v1.2.4` (`6`–`7`) | Split Payment (Cash + UPI), Room v2/v3 draft & instant local settlement (`syncPending`), billing-safe update deferral | [`FRD-06`](../frd/06-payment-and-billing.md) |
| `2026-12-14` – `2026-12-15` | `v1.2.4` → `v1.2.7` (`8`–`10`) | Mobile-native polish, tabular numerals (`tnum`), `JankStats` frame stability, EN/Tanglish/Hinglish text fitting | [`CHANGELOG.md`](../../CHANGELOG.md) |
| `2026-12-18` | `v1.2.7` → `v1.3.0` (`11`) | 3 Jetpack Glance Home Screen Widgets, backfilled durable `WorkManager` sync replay, compile-time Release Auth Lockdown + debug sandbox audits | [`FRD-09`](../frd/09-widgets-alerts-and-updates.md), [`security-review.md`](../security/security-review.md) |
| `2026-12-20` | `v1.3.0` → `v1.3.1` (`12`) | Launcher widget preview fixes, Quick Bill compact label fix, strict pending-dot & logout clearing, true floating bottom bar, centralized `docs/` + page-wise test-case traceability & BRD | [`TRACEABILITY_LOG.md`](../test-cases/TRACEABILITY_LOG.md), [`VERSIONING.md`](../releases/VERSIONING.md) |
| `2026-12-22` | `v1.3.1` → `v1.4.0` (`13`) | **Sales crash fix + runtime safety hardening**, **Neutral Obsidian Dark Theme** (`Light \| Dark \| System`), **Unified `SlidingSegmentedControl` across dock/tabs/filters/payment/auth**, **KSP `2.3.6` fix**, **Home Floor Ergonomics**, **Actionable Empty Active Orders CTA**, and **Direct Table-to-Seat Selection Shortcut** | [`FRD-03`](../frd/03-home-dashboard.md), [`FRD-04`](../frd/04-new-order-and-menu.md), [`FRD-08`](../frd/08-settings-and-tables.md), [`TRACEABILITY_LOG.md`](../test-cases/TRACEABILITY_LOG.md) |
| `2026-12-25` | `v1.4.0` → `v1.4.1` (`14`) | **Kitchen Display Mode (KDS)** (1-tap Kitchen workflow, auto-lifecycle counter pill, unique Kitchen chime, partial stockout bill deduction, floating Take Order pills, Room `MIGRATION_3_4`) + **Fail-Closed Shared-Gmail Kitchen-Device Reinstall Security** (`ShopKdsPolicy`, `ShopDeviceBinding`, offline gate, biometric/forgot-PIN lockout, Kitchen route guards) | [`FRD-01`](../frd/01-auth-and-unlock.md), [`FRD-08`](../frd/08-settings-and-tables.md), [`security-review.md`](../security/security-review.md), [`TRACEABILITY_LOG.md`](../test-cases/TRACEABILITY_LOG.md) |

---

## 1. Executive Summary & Business Vision

**KadaiOrder** is a lightweight, offline-resilient Android Point-of-Sale (POS), table occupancy, billing, and daily analytics application built for independent Indian restaurants, cafes, tiffin/mess counters, bakeries, and quick-service shops (*"Kadai"*).

Many small food businesses rely on paper slips or heavy desktop POS terminals that fail during internet drops, require steep staff training, or lock owners into proprietary hardware. KadaiOrder solves this on standard Android phones and tablets by combining:
1. **Zero-hardware onboarding:** Google Sign-In, 4-step store setup, AI-assisted flat menu import, and printable/on-screen dynamic UPI QR codes.
2. **Adaptable floor & counter operations:** Seamless switching between **Hotel / Table Management (Dine-In seats & shared linked bills)** and **Quick Counter (Direct Pay-Now or Eat-Then-Pay)**.
3. **Resilience in real shop conditions:** Instant local Room-first checkout during weak connectivity, automatic background cloud replay, draft cart preservation across restarts/updates, and multi-device Firestore sync.
4. **Owner control & cultural ergonomics:** Multilingual UX (**English**, **Tanglish**, **Hinglish**), a 15-minute passcode/biometric boundary protecting pricing/accounting settings, and calm **Kolam White / Banana Leaf / Turmeric / Filter Coffee** aesthetics.

---

## 2. Target Stakeholders & Operating Models

### 2.1 User Personas

| Persona | Primary Responsibilities | Access Level & Protections |
| --- | --- | --- |
| **Shop Owner / Admin** | Initial onboarding, menu & combo pricing, dietary toggles, table floor configuration, UPI VPA/QR setup, business-day cut-off rules, smart shift alerts, daily/range sales & CSV/WhatsApp closing audits, store backup/restore, PIN/security, app updates | Google Sign-In (verified allowlist + `isOwner(userId)`), cold-start Biometric/PIN unlock, and 15-minute UID-scoped **Settings Passcode Gate** (`PinAttemptLimiter` brute-force protection) |
| **Counter / Floor Cashier & Waitstaff** | Taking dine-in/takeaway orders, seat allocation & multi-table seat linking, adding mid-meal items, collecting Cash / UPI / Split payments, tracking active & completed tokens (`D-###`, `T-###`) | Unlocked app session via Home, Orders, `+ New Order`, and Payment workflows; locked out of pricing, deletion, and backup controls without Settings authorization |
| **Kitchen / Cook Handset (`DeviceRole.KITCHEN`)** | Viewing active Kitchen queue tickets, 1-tap `Start` -> `Mark Ready` -> `Served` actions, item-level `Stockout` updates triggering instant bill deduction | Strictly locked to `KitchenQueueScreen` via cloud `ShopKdsPolicy` + per-device `ShopDeviceBinding` even across uninstall/data wipe; device biometrics & shared-Gmail forgot-PIN reset disabled; exiting to Counter requires 4-digit Owner PIN |

### 2.2 Supported Store Operating Modes

1. **Hotel / Table Management Mode (`tableManagementEnabled = true`, Default):**
   - Visualizes live floor tables & individual chairs, tracks free vs. occupied seats on **Home**, generates sequential daily Dine-In (`D-001`) and Takeaway (`T-001`) tokens, and allows **Link Seats** to merge multiple tables/chairs onto one shared bill.
2. **Quick Counter / Retail Mode (`tableManagementEnabled = false`):**
   - Hides dining table/seat selection and Link Seats UI completely.
   - **Sub-mode A — Quick Pay-Now (`quickPayNowEnabled = true`):** Jumps directly to the Menu grid and routes **Place Order →** straight to settlement with zero orphaned pending bills if cancelled.
   - **Sub-mode B — Eat-Then-Pay (`quickPayNowEnabled = false`):** Preserves Dine-In / Takeaway tagging without table assignment and holds tableless `ORDERED` bills until settled later.

---

## 3. Business Objectives & Success Metrics

| Objective ID | Business Goal | How KadaiOrder Delivers It | Verification & Guardrail |
| --- | --- | --- | --- |
| **BO-1** | **Sub-minute order & checkout turnaround** | Single-column menu cards with fixed-width steppers, sticky cart bar, quick cash chips, dynamic exact-amount UPI QR, and instant local Room settlement returning directly to **Home** | Offline Room v3 write (`syncPending = 1`) + `LocalOrderMergePolicy` |
| **BO-2** | **Zero revenue loss from connectivity drops or app crashes** | Room-persisted ongoing cart drafts (`MIGRATION_1_2`), local completed order queue (`MIGRATION_2_3`), and WorkManager exponential-backoff background replay | `OrderReplaySyncEngine`, `PendingOrderSyncWorker` |
| **BO-3** | **Accurate daily cash & digital reconciliation** | Strict business-day cut-off math (DST-safe + 1-tap lag recovery), explicit `CANCELLED` exclusion from revenue, accurate **Split (Cash + UPI)** tracking, WhatsApp closing report & formula-safe CSV export | `BusinessDayUtils`, `computeAnalyticsForRange`, `SalesReportExporter` |
| **BO-4** | **Multilingual staff accessibility** | Runtime **English**, **Tanglish**, and **Hinglish** copy tailored for concise mobile labels (`Bill` / `பில்` / `बिल`, `App & Lang`, `₹12.9k`) without clipping | String invariant tests (`AppUpdateUnitTest`, `KadaiWidgetSnapshotMapperTest`, `ExampleRobolectricTest`) |
| **BO-5** | **Zero-data-loss in-place app updates** | Preserved `applicationId`, consistent signing certificate SHA-256, non-destructive Room migrations (`DESTRUCTIVE_MIGRATION_ENABLED = false`), billing-safe update deferral, isolated GitHub updater with 6-day grace escalation | `UpdateInterruptionPolicy`, `scripts/publish_release.py`, signing verification |
| **BO-6** | **Strict production privacy & data isolation** | Per-owner & email-allowlisted Firestore rules, zero unauthenticated test writes to `/users/{userId}`, compile-time auth lockdown (`PREVIEW_SANDBOX_AUTH = false` in `release`), sensitive local stores excluded from Android Auto Backup | `AuthGatewayIsolationTest`, `firestore.test.js`, `backup_rules.xml` |

---

## 4. Product Scope & Chronological Evolution (Initial Plan → `v1.4.0`)

### Phase 0 — Initial Project Plan & Baseline (`v1.0.0`, `versionCode = 1`)
Established KadaiOrder's foundational business capabilities:
- **Account & Session Security:** Google Sign-In via `CredentialManager`, persisted auth state for offline cache continuity, unified cold-start lock (`AuthScreen`), salted `PBKDF2-HMAC-SHA256` Settings PIN (15-min UID-bound window), `PinAttemptLimiter` cooldown, `InputSanitizer`, and Firestore `isOwner(userId)` + `allowedEmails()` isolation.
- **Guided Onboarding:** 4-step initial setup capturing restaurant profile, business-day cut-off, optional UPI/PIN, and starter catalog/tables.
- **Core Ordering & Floor Management:** Interactive chair picker, **Link Seats** multi-table shared billing, **Veg / Non-Veg** FSSAI-style dietary indicators (with non-destructive master switch), optional **Menu Combos** builder, and flat-only **AI Menu Import** (`Item Name | Price` prompt + UTF-8/UTF-16 parser + inline duplicate resolution under `uncategorized`) + JSON/CSV catalog export + **`Edit Category` bottom sheet**.
- **Billing & Analytics:** Inline editable bill (`₹ Off` / `% Off`, `BigDecimal` `HALF_UP`), Cash change calculator, exact-amount Dynamic ZXing UPI QR + static backup QR toggle, Business-day analytics (single-day & custom date range), privacy mask (`₹ •••••`), stale-order alerts, and **Cancelled** order audit visibility.

### Phase 1 — Operational Flow Refinement (`v1.1.0`, `versionCode = 2` · `2026-12-11`)
- Clarified **Quick Counter (`Pay-Now` ON vs `Eat-Then-Pay` OFF)** navigation and backstack rules.
- Supported **100%-off `₹0`** bills safely and guarded invalid/empty `tableId` mutations and uncategorized-only menu checkouts.
- Reorganized Menu settings into **Items & Categories** vs **Catalog Preferences & Data**, fixed multilingual Order Review wrapping, and exposed `BuildConfig.VERSION_NAME` cleanly.

### Phase 2 — Daily Tokens, Backups & Closing Exports (`v1.2.0`, `versionCode = 3` · `2026-12-11`)
- Added sequential daily **Dine-In tokens (`D-001`..`D-9999`)** isolated from Takeaway (`T-001`) per `businessDate`.
- Upgraded store backups to **file-based JSON v2** (via Android SAF `CreateDocument` and `FileProvider`, eliminating ~1 MB Binder limits) with validated, deduplicated **Restore from backup** (including historical 2-step `ORDERED → COMPLETED/CANCELLED` batch compliance).
- Added Sales **Order Type** & **Payment Mode** filter chips feeding **WhatsApp Closing Summary** sharing and **RFC-4180 formula-neutralized CSV export**.

### Phase 3 — Proactive Shift Engagement & Self-Updating Distribution (`v1.2.1`–`v1.2.2`, `versionCode = 4..5` · `2026-12-13` to `2026-12-14`)
- **Smart Shift Notifications (`v1.2.1`):** Localized pre-open, opening, 2-hour shift pulse, unsettled-bill guard, pre-close, and day-end reminders resilient across reboots and timezone changes.
- **Isolated In-App Updater (`v1.2.2`):** Added isolated GitHub Releases checking (`jebasagnel/kadaiorder-releases`), explicit HTTP 401/403/404 diagnostics, SHA-256 verification, 6-day grace escalation to automatic background download + direct `FileProvider` PackageInstaller launch.

### Phase 4 — Split Billing, Cart Continuity & Offline-First Settlement (`v1.2.3`–`v1.2.4`, `versionCode = 6..7` · `2026-12-14`)
- **Split Payment (`Cash + UPI`):** Single-row UPI input + auto Cash balance badge feeding exact `upiAmount` to the dynamic UPI QR and recording split fields (`cashAmount`, `upiAmount`) cleanly in Firestore, Sales, Receipts, and Backups.
- **Room Cart Drafts & Update Safety (`v1.2.3`):** Persisted in-progress carts across restarts/updates (`MIGRATION_1_2`) and deferred update prompts/installers whenever active billing or QR display is open.
- **Instant Local-First Settlement (`v1.2.4`):** Fixed `PERMISSION_DENIED` on Cash/UPI settlements (writing split fields strictly on `SPLIT`), introduced Room `OrderRecordEntity` (`MIGRATION_2_3`) + `LocalOrderMergePolicy` so checkout updates totals/frees seats immediately offline (`syncPending = 1`) and returns straight to **Home**.

### Phase 5 — Design Engineering, High-Refresh Smoothness & Multilingual Fit (`v1.2.5`–`v1.2.7`, `versionCode = 8..10` · `2026-12-14` to `2026-12-15`)
- Applied `0.97f` tactile press feedback, tabular numerals (`tnum`), `JankStats` performance telemetry, metadata isolation (`hasPendingWrites`, `isProfileFromCache`), and compact bar/header formatting (`App & Lang`, `₹12.9k`, `vs prev`) across EN / Tanglish / Hinglish.

### Phase 6 — Home Screen Widgets, Replay Audit & Release Lockdown (`v1.3.0`, `versionCode = 11` · `2026-12-18`)
- Launched three offline Room-cached Jetpack Glance widgets (**Quick Bill `2×1`**, **Today's Pulse `2×2`**, **Active Floor `4×2`**) with dark/light `GlanceTheme`, XML picker previews, coalesced battery-friendly refreshes, and Settings `requestPinAppWidget` shortcuts.
- Formalized **`AuthGateway` release lockdown** (`PREVIEW_SANDBOX_AUTH = false` in `release`, write-only debug `preview_audits` telemetry) and recorded **Durable WorkManager Replay (`PendingOrderSyncWorker` / `OrderReplaySyncEngine`)**.

### Phase 7 — Widget Picker Reliability, Floating Chrome & Living Docs (`v1.3.1`, `versionCode = 12` · `2026-12-20`)
- Eliminated Android launcher `"Can't load widget"` failures by replacing unsupported `<View>` preview tags with `@RemoteView`-safe `<FrameLayout>` containers.
- Fixed Quick Bill (`2×1`) `+ ...` truncation using compact localized `Bill` / `பில்` / `बिल` labels; removed static `pending` preview text; strictly gated the Active Floor turmeric dot on `isSignedIn && pendingSyncCount > 0`; and cleared widgets cleanly on logout.
- Upgraded compact navigation to a true **floating pill bottom bar** (`LocalFloatingBottomBarInset = 96.dp`, `navigationBars` insets, `54.dp` Turmeric `+`, bordered `tnum` Orders badge).
- Reorganized all specs into structured `docs/` subfolders with complete page-wise test cases (`134` Kotlin `@Test` + `10` Firestore rules + `41` manual checks), full release traceability, and this living BRD.

### Phase 8 — Stability Fixes, Obsidian Dark Mode, Unified Sliding Pills & Floor Ergonomics (`v1.4.0`, `versionCode = 13` · `2026-12-22`, Current Live)
- **Neutral Obsidian Dark Theme:** Added `Light | Dark | System` selector in **Settings → Shop Profile, Security & App → App & Lang**, backed by `ThemePrefs` (`SharedPrefsThemePrefs`, default `LIGHT`) and neutral charcoal/obsidian palette (`#0E0F11`, `#17191C`, `#202327`, `#2C3036`, `#47B07B`/`#153325`, `#F4BD3E`/`#332910`, `#F4F5F7`/`#9CA3AF`) synchronized with Glance widget night tokens, preserving contrast via `onBananaLeaf`, `bananaLeafHeader`, and `onTurmeric`.
- **Unified Sliding Pill Component (`SlidingSegmentedControl` / `SlidingTabIndicator`):** Built one shared Compose indicator using measured slot coordinates, `animateDpAsState` (`Spring.DampingRatioNoBouncy`, `Spring.StiffnessMediumLow`), `animateColorAsState` text/icon tints, `1.dp` hairline border, `48.dp` min touch targets, and optional icons/scrollable layout. Migrated the floating bottom bar (`zIndex(2f)` stationary center `+`), all 6 `KadaiSegmentedTabs` bars (`Profile | Security | App & Lang`, `Light | Dark | System`, `All | Store | Account`, `Items | Categories`, `Active | Completed | Cancelled`, `Dine-In | Takeaway`), and every remaining `FilterChip` selector (`₹ Off | % Off`, `Cash | UPI | Split`, `Generated QR | Backup QR`, Sales period & order-type/payment filters, Auth language switcher, and menu/`AddItemsDialog`/combo category rows). Zero `FilterChip` pop/swap selectors remain in `ui/`.
- **Home Floor & Empty-State Ergonomics (`HomeScreen`):** Added compact color-coded mini seat-dot indicators (occupied green, linked amber, free outlined, capped neatly) and live bill total / elapsed minutes (`₹420 · 18m` or `N bills · ₹X`) onto floor tiles, plus an inline `+ New order` CTA (`home_empty_new_order_button`) inside the empty active orders card.
- **Direct Table-to-Seat Selection Shortcut (`HomeScreen` → `NewOrderScreen` Step 2):** Tapping a free floor tile launches `NewOrderScreen` directly at **Step 2 (Table & Seat Selection)** with that exact table highlighted/scrolled into view, displaying its available seats (`InteractiveChairPicker`), dynamic guest/seat stepper, and **Link seats from other tables**, with an explicit confirmation guard before discarding a conflicting cart draft (`shouldPromptSwitchTableDraft`).

### Phase 9 — Kitchen Display Mode (KDS), Stockout Billing Math & Shared-Gmail Reinstall Lock (`v1.4.1`, `versionCode = 14` · `2026-12-25`, QA-Verified)
- **Kitchen Display Mode (`KdsCoordinator`, `KdsStateMachine`, `KitchenQueueScreen`, `KitchenChimePlayer`, `KadaiLocalDatabase` v4 `MIGRATION_3_4`):** Dual-role `Counter` / `Kitchen` workflow with 1-tap Kitchen ticket progression, subtle live chef-status pill on Counter active orders, synthesized multi-note new-order chime, stockout suppression & alerts, partial stockout bill recalculation (`totalPaise` updated automatically and full bill cancelled when zero items remain), and uniform KadaiOrder palette & floating Take Order pills.
- **Shared-Gmail Kitchen-Device Reinstall Protection (`KitchenDeviceSecurityPolicy`, `KdsPrefs`, `firestore.rules`, `AppShell`, `AuthScreen`, `SettingsPasscodeGate`):** Anchors device roles in Firestore (`/shops/{shopId}/config/kds`, `/shops/{shopId}/devices/{deviceKey}`) keyed by salted per-shop SHA-256 device identity (`kdev_<32-hex>`), verifies server policy before unlocking fresh/reinstalled sign-ins (failing closed behind `OfflineSecurityVerificationGate` if unreachable offline), locks Kitchen handsets directly into `KitchenQueueScreen`, disables biometrics & shared-Gmail forgot-PIN resets on locked Kitchen phones, and gates all Counter routes, deep links, widget jumps, and draft auto-restore.

---

## 5. Business Requirements Traceability Matrix

| BR ID | Business Capability | Core Business Rules | Engineering / FRD Reference | Verification & Test Cases |
| --- | --- | --- | --- | --- |
| **BR-01** | **Secure Owner Access & Cold-Start Unlock** | Persistent Firebase session for offline cache; cold-start Biometric/PIN unlock; `release` builds locked to `RealFirebaseAuthGateway` | [`FRD-01`](../frd/01-auth-and-unlock.md), [`security-review.md`](../security/security-review.md) | [`01-auth-and-unlock.md`](../test-cases/01-auth-and-unlock.md) |
| **BR-02** | **Rapid Shop Onboarding** | 4-step initial setup (Profile, Business-Day Cut-Off, UPI/PIN, Menu/Tables) with daytime cut-off warning | [`FRD-02`](../frd/02-guided-setup.md) | [`02-guided-setup.md`](../test-cases/02-guided-setup.md) |
| **BR-03** | **Real-Time Store Pulse (Home)** | Mode-adaptive KPIs (`Active Orders` + `Seats Free` or `Completed Today`), live floor status, draft resume/discard, stale bill banner | [`FRD-03`](../frd/03-home-dashboard.md) | [`03-home-dashboard.md`](../test-cases/03-home-dashboard.md) |
| **BR-04** | **Flexible Order Entry & Menu Catalog** | Dual Hotel/Quick flows, single-column menu cards, optional Combos & Dietary badges, sticky cart bar | [`FRD-04`](../frd/04-new-order-and-menu.md) | [`04-new-order-and-menu.md`](../test-cases/04-new-order-and-menu.md) |
| **BR-05** | **Queue, Seat Linking & Order Edits** | Active/Completed/Cancelled tabs, daily `D-###`/`T-###` tokens, `AddItemsDialog`, Link Seats multi-table occupancy | [`FRD-05`](../frd/05-orders-and-link-seats.md) | [`05-orders-and-link-seats.md`](../test-cases/05-orders-and-link-seats.md) |
| **BR-06** | **Instant Local Settlement & Cloud Replay** | Editable final bill (`₹`/`%`), Cash/UPI/Split payment, exact ZXing QR, Room v3 instant finish (`syncPending = 1`) + `WorkManager` replay | [`FRD-06`](../frd/06-payment-and-billing.md) | [`06-payment-billing-and-sync.md`](../test-cases/06-payment-billing-and-sync.md) |
| **BR-07** | **Daily Reconciliation & Exports** | Reactive DST-safe business date, `COMPLETED`-only revenue rollups, privacy mask, WhatsApp summary & safe CSV export | [`FRD-07`](../frd/07-sales-analytics.md) | [`07-sales-analytics.md`](../test-cases/07-sales-analytics.md) |
| **BR-08** | **Protected Back-Office Settings** | 15-min UID PIN gate, flat AI Menu Import, Edit Category sheet, Table Mode toggles, v2 JSON Backup/Restore, EN/TA/HI switcher | [`FRD-08`](../frd/08-settings-and-tables.md) | [`08-settings-menu-and-tables.md`](../test-cases/08-settings-menu-and-tables.md) |
| **BR-09** | **Home Widgets, Shift Alerts & Updates** | Offline Room-backed 2×1/2×2/4×2 Glance widgets, 2h shift reminders, isolated GitHub APK updater with 6-day grace escalation | [`FRD-09`](../frd/09-widgets-alerts-and-updates.md), [`RELEASING_UPDATES.md`](../releases/RELEASING_UPDATES.md) | [`09-widgets-alerts-and-updates.md`](../test-cases/09-widgets-alerts-and-updates.md) |
| **BR-10** | **Data Privacy, Rules & Navigation Safety** | Zero-trust Firestore rules, sanitized inputs, PIN cooldowns, non-poppable root shell, backup exclusion of local secrets/stores | [`security-review.md`](../security/security-review.md), [`srs.md`](../architecture/srs.md) | [`10-security-firestore-rules-and-navigation.md`](../test-cases/10-security-firestore-rules-and-navigation.md) |

---

## 6. Business Constraints, Guardrails & Operational Risks

1. **Upgrade & Schema Continuity:**
   - Never change `applicationId` (`com.aistudio.kadaiorder.rkmpxq`) or signing certificate (`9942a64a...a3d3464`) across updates.
   - Preserve Room schema `v4` (`DESTRUCTIVE_MIGRATION_ENABLED = false`, non-destructive `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`) unless a deliberate non-destructive migration (`MIGRATION_4_5`) is authored and tested.
2. **Financial & Rules Integrity:**
   - Never alter checkout/split `BigDecimal` rounding or break `firestore.rules` terminal immutability (`ORDERED -> COMPLETED | CANCELLED`).
   - Excluded statuses (`CANCELLED`, `ORDERED`) must never inflate realized Sales KPIs or closing reports.
3. **Environment & Credential Lifecycle:**
   - `.env` tokens (`RELEASE_READ_TOKEN`, `RELEASE_PUBLISH_TOKEN`) expire **`2027-03-15 05:08:27 UTC`** and must be rotated before expiry.
   - `debug.keystore` expires **`2054-04-19`**; Google Play public distribution requires dedicated upload keystore configuration when leaving AI Studio distribution.
4. **Known Operational Nuances:**
   - If the isolated release repository (`jebasagnel/kadaiorder-releases`) is switched from public to private, rebuild a release APK with `.env` `RELEASE_READ_TOKEN` intact so closed-repo clients remain authenticated.
   - Emulator rules tests (`firestore.test.js`, 10 checks) and physical launcher widget/device checks require local emulator / Android device verification outside headless cloud builds.

---

## 7. Mandatory Living-Documentation Governance Rule

> **Standing Workspace Rule:** For **every new process, feature, bug fix, release, security change, or engineering decision** discussed or implemented in any chat session, the relevant documentation under `docs/` and root `CHANGELOG.md` **MUST** be updated in the same work cycle—no documentation may remain stale across turns.

### Change-to-Document Update Matrix

| Type of Change / Chat Task | Documents That MUST Be Updated |
| --- | --- |
| **New business goal, scope change, mode, or user workflow** | [`docs/brd/brd.md`](brd.md) + affected [`docs/frd/*.md`](../frd/README.md) + [`docs/architecture/srs.md`](../architecture/srs.md) |
| **Feature or UI/UX change on any screen or widget** | Affected [`docs/frd/01..09-*.md`](../frd/README.md) + [`docs/test-cases/01..10-*.md`](../test-cases/README.md) + [`docs/architecture/srs.md`](../architecture/srs.md) (if module/chrome changed) |
| **Bug fix or regression patch** | Affected [`docs/test-cases/01..10-*.md`](../test-cases/README.md) (new/updated TC row with Date/Time, Version Before → After, Status, Evidence) + affected FRD if behavior clarified |
| **Auth, Firestore rules, secrets, keys, permissions, or dependencies** | [`docs/security/security-review.md`](../security/security-review.md) + [`docs/test-cases/10-security-firestore-rules-and-navigation.md`](../test-cases/10-security-firestore-rules-and-navigation.md) + [`docs/architecture/srs.md`](../architecture/srs.md) |
| **Version bump or public/preview APK release** | [`CHANGELOG.md`](../../CHANGELOG.md) + [`docs/releases/VERSIONING.md`](../releases/VERSIONING.md) + [`docs/releases/RELEASE_HISTORY.md`](../releases/RELEASE_HISTORY.md) + [`docs/test-cases/TRACEABILITY_LOG.md`](../test-cases/TRACEABILITY_LOG.md) + [`docs/brd/brd.md`](brd.md) (Revision Ledger) |
