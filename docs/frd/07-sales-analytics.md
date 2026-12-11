# FRD-07: Sales Analytics

**Primary File**: `app/src/main/java/com/example/ui/sales/SalesScreen.kt`

## 1. Purpose
Deliver fast, single-pass daily and multi-day revenue analytics computed off the main thread (`Dispatchers.Default`) strictly from settled `COMPLETED` orders (excluding active `ORDERED` and voided `CANCELLED` bills, using `effectiveOrderBusinessDate` and each order's finalized `totalPaise`).

## 2. Period Filters & Live Business-Day Clock Sync
- **Single Day**: `Today` (`sales_chip_today`), `Yesterday` (`sales_chip_yesterday`), `Pick date` (`sales_chip_pick_date`).
- **Custom Range**: `Custom range` (`sales_chip_custom_range`) with `From` (`sales_range_from_button`) and `To` (`sales_range_to_button`) selectors up to 31 days (using UTC-isolated calendar arithmetic to prevent DST 23h off-by-one truncation).
- **Reactive Date Sync**: Observes `MainViewModel.currentBusinessDate` (refreshed on foreground resume & 30s ticks) so `Today` and default 7-day range bounds auto-advance across midnight/cutoff rollovers, displays the active business day & cutoff label (`sales_business_day_label`), and renders an inline 1-tap fix banner (`sales_date_lag_warning_card` / `sales_fix_date_lag_button`) whenever an account has a shifted daytime/PM cutoff (`BusinessDayUtils.isTodayLaggingCalendarDate`).

## 3. KPIs, Splits & Charts
- **Period KPI Grid (`IntrinsicSize.Max` uniform row height, `MaterialTheme.shapes.large`)**:
  - **Total sales** (includes accessible eye toggle `sales_visibility_toggle` masking/unmasking currency as `₹ •••••`).
  - **Orders completed**, **Guests served** (Dine-in), and **Average bill**.
  - Period-over-period delta comparisons automatically omit redundant zero-delta labels (`delta == 0 && previous == 0`).
- **Breakdown Split Cards** (positioned directly below the KPI grid):
  - **Cash vs UPI** revenue & order counts.
  - **Dine-in vs Takeaway** revenue & order counts (Quick Counter checkouts count under Takeaway).
- **Visualizations**:
  - Interactive daily bar chart (7-day trailing for single day, or selected range days).
  - **Sales by category** (`sales_category_graph_card`) horizontal/donut chart.
  - **Items sold** (`sales_items_graph_card`) ranked breakdown.
