# FRD-03: Home Dashboard

**Primary File**: `app/src/main/java/com/example/ui/home/HomeScreen.kt`

**Related Test Cases**: [`../test-cases/03-home-dashboard.md`](../test-cases/03-home-dashboard.md)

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
  - Displays horizontal/grid table cards showing compact mini seat-dot strips (`home_floor_dots_{tableId}`, green primary, amber linked, outlined free, capped neatly at 8 for large tables), free/full labels, and live running bill total & elapsed minutes (`₹420 · 18m` for 1 active bill via 60s clock ticker, or `N bills · ₹X` for multi-bill tables; fallback `"free of total seats"` when vacant) via `computeFloorTileSummary`.
  - Tapping an occupied table opens `OrderDetailPane`; tapping a free table opens `NewOrderScreen` directly at **Step 2 (Table & Available Seat Selection)** pre-selected and scrolled to that table (`onOpenTableNewOrder`) so staff can dynamically pick available seats and link other tables. If an `OngoingOrderDraft` with cart items exists for Takeaway or a different table (`shouldPromptSwitchTableDraft`), an explicit confirmation dialog (`home_switch_table_confirm` / `home_switch_table_stay`) asks before discarding the draft.
- **Table Management OFF — Minimal Inline Mode Pill (`home_quick_mode_pill`)**:
  - Hides table/seat floor cards and displays only a compact inline pill (`Quick: Pay-Now` or `Quick: Eat-Then-Pay`) beside the **Active orders** header (`SectionHeaderWithAction`), keeping Home focused on KPIs and live orders.
  - Any Eat-Then-Pay `TAKEAWAY` orders or previously opened dine-in orders continue to appear cleanly below until settled or cancelled.

## 5. Stale-Order Cutoff Banner, Empty State & Active Orders Feed
- **Stale Banner (`home_stale_orders_banner`)**: Appears when one or more `ORDERED` bills belong to an earlier business day (`BusinessDayUtils.isOrderPastBusinessDayCutoff`), allowing one-tap jump to inspect/settle them.
- **Actionable Empty Active Orders Card (`home_empty_active`)**: Displays an inline `48.dp` secondary CTA button (`home_empty_new_order_button`, `+ New order`) directly inside the empty-state card calling `onOpenNewOrder` cleanly across both modes.
- **Active Orders List**: Uses shared `OrderSummaryCard` (`order_card_{id}`) showing `order_stale_badge_{id}` when past cutoff and a 48dp `Settle` quick-action button (`order_quick_settle_*`) that opens `PaymentScreen` directly.
- **Floating Bottom Dock Clearance**: On compact phones, `FloatingPillBottomBar` floats transparently over the bottom edge; `HomeScreen` applies `LocalFloatingBottomBarInset.current` (`FloatingBottomBarClearance = 96.dp`) bottom scroll padding so the last order card scrolls cleanly above the pill.
