# FRD-06: Payment & Dynamic UPI QR Billing

**Primary Files**: `app/src/main/java/com/example/ui/orders/PaymentScreen.kt`, `app/src/main/java/com/example/data/local/LocalOrderMergePolicy.kt`, `app/src/main/java/com/example/data/local/OrderDraftDatabase.kt`, `app/src/main/java/com/example/util/QrCodeUtils.kt`, `app/src/main/java/com/example/util/BusinessDayUtils.kt`

## 1. Purpose
Collect **Cash**, **UPI**, or **Split (Cash + UPI)** payment for both standard active orders (`ROUTE_PAYMENT/{orderId}`) and direct Quick Counter checkouts (`ROUTE_PAYMENT_QUICK`), supporting an **inline editable final bill amount** with automatic change & UPI QR updates, instant local-first settlement, and immediate return to **Home**.

## 2. Entry Modes
1. **Standard Order Payment (`isQuickCheckout = false`)**: Loads the `ORDERED` document by `orderId`. Tapping **Confirm payment** validates amounts synchronously, persists the finalized `COMPLETED` order (including `cashAmount` / `upiAmount` breakdown) locally via Room (`KadaiLocalDatabase` v3, `MIGRATION_2_3`), overlays it onto `MainViewModel.uiState` via `LocalOrderMergePolicy` so Sales totals and Dine-In table seat occupancy update immediately, clears any ongoing draft, and navigates back to **Home**. Cloud writes (`updateOrderTotalBeforePayment` + `completeOrderPayment`) run asynchronously in the background.
2. **Quick Checkout Payment (`isQuickCheckout = true`)**: Loads persistent `QuickCheckoutDraft(lines, customerName)`. Navigating back returns to `NewOrderScreen` with item quantities intact and zero orphaned pending orders in Firestore. Tapping **Confirm payment** calls `completeQuickCheckoutPayment`, committing the `COMPLETED` `TAKEAWAY` sale locally first, clearing the draft, returning immediately to **Home**, and syncing to Firestore in the background.

## 3. Hero Total Card & Editable Final Bill Amount
- **Hero Display (`payment_hero_total`)**: Prominently displays the effective total in rupees (`BananaLeafSoft` container). When `effectiveTotalPaise != calculatedSubtotalPaise`, displays an **`Adjusted`** pill badge and the original `Calculated subtotal: ₹...` reference.
- **Inline Edit Mode (`payment_edit_amount_button`)**:
  - Tapping **Edit amount** opens `payment_bill_amount_input` (numeric decimal keyboard, max 6 integer digits + 2 decimals).
  - Parsed via `BusinessDayUtils.parseEditableBillRupeesToPaise(input)` allowing `₹0.01` (`1L` paise) up to `₹999,999.99` (`99_999_999L` paise).
  - Invalid values (empty, `0`, `0.00`, trailing `.`, `> ₹999,999.99`) display `errBillAmountInvalid`, disable **`Confirm payment`** (`payment_received_button`), and suppress dynamic QR rendering.
  - **Reset (`payment_reset_amount_button`)**: Restores `calculatedSubtotalPaise` immediately with a single tap.

## 4. Payment Methods (`Cash`, `UPI`, `Split`) & Dynamic UPI QR
- **Payment Toggle**: `pay_method_cash` (**Cash**) / `pay_method_upi` (**UPI**) / `pay_method_split` (**Split**).
- **Cash Mode**:
  - Input field (`cash_amount_received_input`) + quick exact/round denomination chips recalculating **Change to return** live against `effectiveTotalPaise`.
  - Records `(cashAmount = total, upiAmount = 0)` locally and omits split fields from Firestore writes for strict `firestore.rules` backward compatibility.
- **UPI Mode**:
  - Recomputes `QrCodeUtils.buildUpiPaymentUri(upiId, merchantName, effectiveTotalPaise, orderNote)` off the main thread (`Dispatchers.Default`) whenever `effectiveTotalPaise` changes (e.g., editing `₹150` → `₹140` updates `am=140.00` in real time) and renders `dynamic_upi_qr_image`.
  - Records `(cashAmount = 0, upiAmount = total)` locally and omits split fields from Firestore writes.
- **Split Mode (Cash + UPI)**:
  - Reveals a compact single-row bar with one clamped **UPI Amount (`₹`)** input (`0..total`) beside an auto-updating read-only **`Cash: ₹{total - upiAmount}`** badge.
  - Feeds `upiAmount` directly into the Dynamic UPI QR generator and writes `cashAmount`/`upiAmount` to Firestore only when `method == PaymentMethod.SPLIT`.
- **Shared QR Guards**: When edited/split UPI amount is invalid, hides the QR code behind `upi_invalid_amount_hint`; supports toggling between generated exact-amount QR (`upi_toggle_generated_qr`) and uploaded static backup QR (`upi_toggle_backup_qr`, `backup_upi_qr_image`, `pick_backup_qr_button`), plus inline quick Merchant UPI ID setup (`quick_upi_id_input`, `save_quick_upi_button`).

## 5. Fast Settlement, Background Sync & Direct Home Navigation
- Confirming payment never blocks on Firestore round-trips: if background sync encounters `PERMISSION_DENIED` (after one automatic `refreshAuthSession(forceTokenRefresh = true)` retry) or an offline/network error, the order stays safely `COMPLETED` locally in Room and pending sync, while surfacing a soft non-blocking notice once per session if rules reject the write.
- `ROUTE_PAYMENT_QUICK` and `ROUTE_PAYMENT` retain exit state cleanly across transitions, trigger the Home snackbar confirmation (`onPaymentRecordedMessage`), guard navigation with `isNavigatingAway` + `isExiting` locks and `popToShellSafely()` checks, and return the user directly to **Home** (`TopTab.HOME`).
