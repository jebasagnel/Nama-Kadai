# FRD-07: Sales Analytics

**Primary File**: `app/src/main/java/com/example/ui/sales/SalesScreen.kt`

**Related Test Cases**: [`../test-cases/07-sales-analytics.md`](../test-cases/07-sales-analytics.md)

## 1. Purpose
Deliver fast, single-pass daily and multi-day revenue analytics computed off the main thread (`Dispatchers.Default`) strictly from settled `COMPLETED` orders (excluding active `ORDERED` and voided `CANCELLED` bills, using `effectiveOrderBusinessDate` and each order's finalized `totalPaise`).

## 2. Period Filters & Live Business-Day Clock Sync
- **Single Day**: `Today` (`sales_chip_today`), `Yesterday` (`sales_chip_yesterday`), `Pick date` (`sales_chip_pick_date`).
- **Custom Range**: `Custom range` (`sales_chip_custom_range`) with `From` (`sales_range_from_button`) and `To` (`sales_range_to_button`) selectors up to 31 days (using UTC-isolated calendar arithmetic to prevent DST 23h off-by-one truncation).
- **Reactive Date Sync**: Observes `MainViewModel.currentBusinessDate` (refreshed on foreground resume & 30s ticks) so `Today` and default 7-day range bounds auto-advance across midnight/cutoff rollovers, displays the active business day & cutoff label (`sales_business_day_label`), and renders an inline 1-tap fix banner (`sales_date_lag_warning_card` / `sales_fix_date_lag_button`) whenever an account has a shifted daytime/PM cutoff (`BusinessDayUtils.isTodayLaggingCalendarDate`).

## 3. KPIs, Splits & Charts
- **Order Type & Payment Filter Chips**: Filter KPIs, charts, top items, and exports via `All` / `Dine-In` / `Takeaway` and `Cash` / `UPI` chips wired into `computeAnalyticsForRange`.
- **Period KPI Grid (`IntrinsicSize.Max` uniform row height, `MaterialTheme.shapes.large`)**:
  - **Total sales** (includes accessible eye toggle `sales_visibility_toggle` masking/unmasking currency as `₹ •••••`).
  - **Orders completed**, **Guests served** (Dine-in) or **Items sold** (Quick Mode), and **Average bill**.
  - Enforces tabular numerals (`tnum`), shortened comparison labels (`vs prev`), and automatically omits redundant zero-delta labels (`delta == 0 && previous == 0`).
- **Breakdown Split Cards** (positioned directly below the KPI grid):
  - **Cash vs UPI** revenue & order counts (including accurate Split `cashAmount`/`upiAmount` rollups).
  - **Dine-in vs Takeaway** revenue & order counts (Quick Counter checkouts count under Takeaway).
- **Visualizations & Exports (`SalesReportExporter.kt`)**:
  - Interactive daily bar chart with compact value labels (e.g., `₹12.9k`) across 7-day trailing or selected range days.
  - **Sales by category** (`sales_category_graph_card`) horizontal/donut chart and **Items sold** (`sales_items_graph_card`) ranked breakdown.
  - One-tap **Share summary** (formatted WhatsApp closing report) and **Export CSV** (SAF `CreateDocument` or `FileProvider` share with RFC-4180 escaping and formula-injection neutralization).
  - Applies `LocalFloatingBottomBarInset.current` bottom scroll clearance above the floating navigation dock.
