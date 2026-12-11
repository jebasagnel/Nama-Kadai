# FRD-03: Home Dashboard

**Primary File**: `app/src/main/java/com/example/ui/home/HomeScreen.kt`

## 1. Purpose
Provide an instant operational overview adapted to whether **Table Management** is **ON** (Restaurant / Hotel mode) or **OFF** (Quick Counter / Retail mode), along with stale-order warnings and fast bill settlement.

## 2. Header & Chrome Integration
- Top search/lookup bar (`home_search_input`) filters active orders by table name, customer name, or takeaway code.
- Top-right/inline quick `+` New Order action triggers the same New Order flow as the bottom bar (`onNewOrderClick`).

## 3. KPI Row (2 Uniform Cards)
1. **KPI 1 — Active Orders (`kpi_active_orders`)**: Count of open `ORDERED` bills across both modes. Tapping navigates to the Orders tab.
2. **KPI 2 (Mode-Adaptive)**:
   - **Table Management ON**: **Seats Free (`kpi_seats_free`)** displaying `"free of total"` seats. Tapping opens Settings → Tables & Seats.
   - **Table Management OFF**: **Completed Today (`kpi_completed_today`)** displaying count of today's completed bills (with subtitle `"Orders billed"`). Tapping navigates to the Sales tab.

## 4. Mode-Specific Operational Section
- **Table Management ON — Live Floor Status (`home_floor_table_{tableId}`)**:
  - Displays horizontal/grid table cards showing occupied vs. total seats (derived live from `activeOrders`, including `linkedSeats`).
  - Tapping a table with a single active order opens that `OrderDetailPane`; tapping a free table or multi-order table navigates cleanly to start or inspect orders.
- **Table Management OFF — Quick Counter Mode Card (`home_quick_mode_card`)**:
  - Hides table/seat floor cards and displays a clean summary card explaining direct menu-to-payment billing with a direct **New Order** CTA (`onNewOrderClick`).
  - Any previously opened active orders (created before toggling OFF) continue to appear safely below until settled or cancelled.

## 5. Stale-Order Cutoff Banner & Active Orders Feed
- **Stale Banner (`home_stale_orders_banner`)**: Appears when one or more `ORDERED` bills belong to an earlier business day (`BusinessDayUtils.isOrderPastBusinessDayCutoff`), allowing one-tap jump to inspect/settle them.
- **Active Orders List**: Uses shared `OrderSummaryCard` (`order_card_{id}`) showing `order_stale_badge_{id}` when past cutoff and a 48dp `Settle` quick-action button (`order_quick_settle_{id}`) that opens `PaymentScreen` directly.
