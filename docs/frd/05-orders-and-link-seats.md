# FRD-05: Orders Queue & Link Seats

**Primary Files**: `app/src/main/java/com/example/ui/orders/OrdersScreen.kt`, `app/src/main/java/com/example/ui/orders/OrderDetailPane.kt`, `app/src/main/java/com/example/ui/components/CommonComponents.kt`

**Related Test Cases**: [`../test-cases/05-orders-and-link-seats.md`](../test-cases/05-orders-and-link-seats.md)

## 1. Purpose
Manage open `ORDERED` kitchen/table bills, browse `COMPLETED` orders by business date, and audit `CANCELLED` orders (excluded from sales analytics), including multi-table shared billing (**Link Seats**), mid-order item additions, and bill cancellation.

## 2. Adaptive Layout
- **Compact Phones**: Single-pane Orders list; selecting an order pushes `ROUTE_ORDER_DETAIL/{orderId}`.
- **Tablets / Expanded Screens**: Two-pane split (`0.45f / 0.55f` separated by `VerticalDivider`), keeping list and `OrderDetailPane` visible side-by-side.

## 3. Orders List Controls
- Top `KadaiSegmentedTabs` switching **Active** (`ORDERED`), **Completed** (`COMPLETED`), and **Cancelled** (`CANCELLED`, `orders_tab_cancelled`) orders.
- `KadaiPillSearchBar` filtering by table name, customer name, takeaway code, or linked-seat table names (when Table Management is ON).
- **Completed** & **Cancelled** tabs include a reactive Business Date selector (`orders_date_picker_button`) synced to `MainViewModel.currentBusinessDate` using `BusinessDayUtils.effectiveOrderBusinessDate(order, profile)`, plus a visible `orders_cancelled_banner` confirming cancelled orders are excluded from sales totals.
- **Stale-Order Cutoff Banner (`orders_stale_banner`)**: Flags active orders carried over past the business-day cut-off time.
- Each `OrderSummaryCard` (`order_card_{id}`) displays `order_stale_badge_{id}` when stale, `order_cancelled_badge_{id}` (`Cancelled` pill) when cancelled, a compact combo item breakdown summary whenever the order contains combo lines, and a 48dp quick `Settle` CTA (`order_quick_settle_{id}`) opening `PaymentScreen`.

## 4. Order Detail (`OrderDetailPane`) & Link Seats Mode Guard
- Displays table/takeaway header, accurate status badge (`order_detail_status_badge`: `Ordered`, `Completed`, or `Cancelled` in `ChilliSoft`), customer name, item lines with unit/line totals (plus compact `comboBreakdown` subtitles below combo names, preserved even if Combos are later toggled OFF), subtotal, cancelled exclusion notice when voided, and inline `order_detail_stale_warning` when past cutoff.
- **Add Items (`detail_add_items_button`, `AddItemsDialog`)**: Opens a rounded card-and-pill add-on modal (`add_items_dialog`) featuring `KadaiPillSearchBar` (`add_items_search_input`), horizontal category filter chips (`All` `add_items_chip_all`, conditional `Combos` `add_items_chip_combos` when Combos are enabled, and user categories `add_items_chip_{catId}`), bounded scrolling `AddItemPickerCard` rows with thumbnails, compact green/red `DietaryMark` square-with-dot indicators beside dish names, formatted `₹` prices, non-crowding `- 0 +` pill steppers, live selected count/total badge, empty-state message (`add_items_empty_state`), and double-tap guards on `updateOrderLines` / `cancelOrder`.
- **Link Seats (`detail_link_seats_button` — Table Management ON only)**:
  - Opens `LinkSeatsBottomSheet` listing all free chairs grouped by other dining tables (`link_table_item_{tableId}`, `link_chair_{chairId}`, `link_seats_cancel_button`, `link_seats_apply_button`).
  - Anchors bill to primary `tableId` while persisting optional backward-compatible `linkedSeats` (`tableId`, `tableName`, `chairId`, `chairLabel`) and merged `seatAllocations`.
  - Linked chairs on other tables render as Occupied with a `→ T#` primary-table badge; tapping an occupied linked chair opens `LinkedChairActionDialog` (`linked_chair_open_bill`, `linked_chair_unlink_seat`).
  - **When Table Management is OFF**: All Link Table controls (`detail_link_seats_button`, linked-seat/merged-table chips, `OrderSummaryCard` linked-seat metadata badges on Home and Orders, `LinkSeatsBottomSheet`, and `LinkedChairActionDialog`) are hidden and dismissed cleanly.
- **Cancel Order (`cancel_order_button`)**: Confirms cancellation (with in-flight double-tap guard) and releases primary + linked seats atomically.
- **Take Payment (`take_payment_button`)**: Navigates to `ROUTE_PAYMENT/{orderId}`.
