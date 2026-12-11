# KadaiOrder — Page-Wise Functional Requirements Documents (FRD)

This directory contains page-by-page Functional Requirements Documents for **KadaiOrder** (`com.aistudio.kadaiorder.rkmpxq`, Firestore DB `ai-studio-android-kadaiord-a8630f90-3dda-4a7b-9856-6732bff7dac3`).

## Index of Pages & Flows

| # | Document | Primary Source Files | Description |
| :--- | :--- | :--- | :--- |
| 01 | [Authentication & Cold-Start Unlock](01-auth-and-unlock.md) | `AuthScreen.kt`, `SessionGateViewModel.kt`, `AppShell.kt` | Unified branded Google Sign-In, cold-start session unlock (Biometric / App Password), and Google re-verification recovery |
| 02 | [Guided Onboarding Setup](02-guided-setup.md) | `GuidedSetupScreen.kt` | First-run restaurant profile, business-day cut-off, UPI/PIN setup, and starter categories/items/tables |
| 03 | [Home Dashboard](03-home-dashboard.md) | `HomeScreen.kt` | Adaptive KPIs, Hotel Mode live floor status vs. Quick Counter Mode banner, stale-order cutoff alerts, and active orders feed |
| 04 | [New Order & Menu Selection](04-new-order-and-menu.md) | `NewOrderScreen.kt` | 4-step Hotel flow vs. Table Management OFF direct-to-menu Quick Counter flow, full-width `MenuListCard`s, and sticky `BananaLeaf` cart bar |
| 05 | [Orders Queue & Link Seats](05-orders-and-link-seats.md) | `OrdersScreen.kt`, `OrderDetailPane.kt`, `CommonComponents.kt` | Active & Completed order management, tablet split view, Link Seats multi-table shared billing, and order edits |
| 06 | [Payment & Dynamic UPI QR Billing](06-payment-and-billing.md) | `PaymentScreen.kt`, `QrCodeUtils.kt` | Cash change calculator, inline editable final bill amount, dynamic ZXing UPI QR regeneration, backup QR toggle, and Quick Checkout settlement |
| 07 | [Sales Analytics](07-sales-analytics.md) | `SalesScreen.kt`, `MainViewModel.kt` | Single-day & custom-range revenue KPIs, privacy visibility mask, payment/order splits, daily chart, category & item breakdowns |
| 08 | [Settings, Security & Table Management](08-settings-and-tables.md) | `SettingsScreen.kt`, `SettingsPasscodeGate.kt`, `MenuAndTableSettingsPanes.kt`, `AccountAndSecurityPanes.kt`, `StoreConfigAndBackupPanes.kt` | 15-minute UID-scoped passcode gate, Table Management On/Off toggle, Menu/Table CRUD, UPI config, Backup verification, and Account controls |

## End-to-End Order Mode Flows

1. **Hotel / Table Management ON (Default)**
   - **Home / Orders / Sales / Settings (`+` CTA)** → `NewOrderScreen` Step 1 (Order Type) → Step 2 (Table & Seats + Optional Link Seats / Takeaway details) → Step 3 (Menu Search & `MenuListCard` Selection) → Step 4 (Review & Place Order) → Pending `ORDERED` queue → `OrderDetailPane` (Add items / Link Seats / Cancel / Take Payment) → `PaymentScreen` (`ROUTE_PAYMENT/{orderId}`) → `COMPLETED`.
2. **Retail / Quick Counter Mode (Table Management OFF)**
   - **Home / Orders / Sales / Settings (`+` CTA)** → `NewOrderScreen` lands directly on Step 3 (Menu Search & `MenuListCard` Selection) → Tapping `Place Order →` saves `QuickCheckoutDraft` and routes directly to `PaymentScreen` (`ROUTE_PAYMENT_QUICK`) → `completeQuickCheckoutPayment` records completed `TAKEAWAY` sale immediately with optional edited bill amount.
