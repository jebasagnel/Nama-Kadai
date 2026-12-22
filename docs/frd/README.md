# KadaiOrder — Page-Wise Functional Requirements Documents (FRD)

This directory contains page-by-page Functional Requirements Documents for **KadaiOrder** (`com.aistudio.kadaiorder.rkmpxq`, Firestore DB `ai-studio-android-kadaiord-a8630f90-3dda-4a7b-9856-6732bff7dac3`). Every FRD links directly to its corresponding page-wise test-case specification under [`../test-cases/`](../test-cases/README.md).

## Index of Pages & Flows

| # | Document | Primary Source Files | Matching Test Cases | Description |
| :--- | :--- | :--- | :--- | :--- |
| 01 | [Authentication & Cold-Start Unlock](01-auth-and-unlock.md) | `AuthScreen.kt`, `AuthGateway.kt`, `SessionGateViewModel.kt`, `AppShell.kt` | [`01-auth-and-unlock.md`](../test-cases/01-auth-and-unlock.md) | Unified Google Sign-In, cold-start unlock (Biometric/PIN), recovery, and release-locked `AuthGateway` (`PREVIEW_SANDBOX_AUTH = false`) |
| 02 | [Guided Onboarding Setup](02-guided-setup.md) | `GuidedSetupScreen.kt` | [`02-guided-setup.md`](../test-cases/02-guided-setup.md) | First-run restaurant profile, business-day cut-off, UPI/PIN setup, and starter categories/items/tables |
| 03 | [Home Dashboard](03-home-dashboard.md) | `HomeScreen.kt` | [`03-home-dashboard.md`](../test-cases/03-home-dashboard.md) | Adaptive KPIs, Hotel Mode live floor status vs. Quick Counter inline pill, draft banner, stale alerts, and floating dock clearance |
| 04 | [New Order & Menu Selection](04-new-order-and-menu.md) | `NewOrderScreen.kt` | [`04-new-order-and-menu.md`](../test-cases/04-new-order-and-menu.md) | 4-step Hotel flow vs. Quick Counter flow, `MenuListCard`s, Combos, Dietary marks, and sticky `BananaLeaf` cart bar |
| 05 | [Orders Queue & Link Seats](05-orders-and-link-seats.md) | `OrdersScreen.kt`, `OrderDetailPane.kt`, `CommonComponents.kt` | [`05-orders-and-link-seats.md`](../test-cases/05-orders-and-link-seats.md) | Active/Completed/Cancelled tabs, tablet split view, Link Seats multi-table billing, `AddItemsDialog`, and tokens |
| 06 | [Payment & Dynamic UPI QR Billing](06-payment-and-billing.md) | `PaymentScreen.kt`, `QrCodeUtils.kt`, `OrderReplaySyncEngine.kt`, `PendingOrderSyncWorker.kt` | [`06-payment-billing-and-sync.md`](../test-cases/06-payment-billing-and-sync.md) | Cash/UPI/Split billing, smart adjustments, Dynamic ZXing UPI QR, Room v3 instant settlement, and durable `WorkManager` replay |
| 07 | [Sales Analytics](07-sales-analytics.md) | `SalesScreen.kt`, `SalesReportExporter.kt`, `MainViewModel.kt` | [`07-sales-analytics.md`](../test-cases/07-sales-analytics.md) | Single-day & range KPIs (`tnum`, `vs prev`, `₹12.9k` bars), privacy mask, filter chips, WhatsApp summary, and RFC-4180 CSV export |
| 08 | [Settings, Security & Table Management](08-settings-and-tables.md) | `SettingsScreen.kt`, `SettingsPasscodeGate.kt`, `MenuAndTableSettingsPanes.kt`, `CategoryEditorSheet.kt`, `MenuImportExportDialogs.kt`, `ComboManagementPane.kt`, `AccountAndSecurityPanes.kt`, `StoreConfigAndBackupPanes.kt` | [`08-settings-menu-and-tables.md`](../test-cases/08-settings-menu-and-tables.md) | 15-min UID passcode gate, Table Management & Quick Mode toggles, AI Menu Import/Export, Combos, Backup/Restore v2, and `App & Lang` hub |
| 09 | [Widgets, Smart Shift Alerts & In-App Updates](09-widgets-alerts-and-updates.md) | `widget/*.kt`, `HomeWidgetsCard.kt`, `notifications/*.kt`, `AppUpdateConfig.kt`, `AppUpdateManager.kt`, `AppUpdateUi.kt` | [`09-widgets-alerts-and-updates.md`](../test-cases/09-widgets-alerts-and-updates.md) | 3 Jetpack Glance Home Screen Widgets, `@RemoteView`-safe previews, localized 2h Smart Shift Alerts, and 6-day update escalation |

## End-to-End Order Mode Flows

1. **Hotel / Table Management ON (Default)**
   - **Home / Orders / Sales / Settings (`+` CTA)** → `NewOrderScreen` Step 1 (Order Type) → Step 2 (Table & Seats + Optional Link Seats / Takeaway details) → Step 3 (Menu Search & `MenuListCard` Selection) → Step 4 (Review & Place Order) → Pending `ORDERED` queue → `OrderDetailPane` (Add items / Link Seats / Cancel / Take Payment) → `PaymentScreen` (`ROUTE_PAYMENT/{orderId}`) → Instant local Room v3 `COMPLETED` + durable `WorkManager` cloud replay.
2. **Retail / Quick Counter Mode (Table Management OFF)**
   - **Quick Pay-Now ON**: Lands directly on Step 3 (Menu Selection) → `Place Order →` saves `QuickCheckoutDraft` → `ROUTE_PAYMENT_QUICK` → immediate `COMPLETED` `TAKEAWAY` sale.
   - **Quick Pay-Now OFF (Eat-Then-Pay)**: Shows Order Type chooser first (skipping table picker) → creates tableless active `ORDERED` bills until settled or cancelled.
