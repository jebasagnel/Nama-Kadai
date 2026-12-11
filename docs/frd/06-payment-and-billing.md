# FRD-06: Payment & Dynamic UPI QR Billing

**Primary Files**: `app/src/main/java/com/example/ui/orders/PaymentScreen.kt`, `app/src/main/java/com/example/util/QrCodeUtils.kt`, `app/src/main/java/com/example/util/BusinessDayUtils.kt`

## 1. Purpose
Collect **Cash** or **UPI** payment for both standard active orders (`ROUTE_PAYMENT/{orderId}`) and direct Quick Counter checkouts (`ROUTE_PAYMENT_QUICK`), supporting an **inline editable final bill amount** with automatic change & UPI QR updates.

## 2. Entry Modes
1. **Standard Order Payment (`isQuickCheckout = false`)**: Loads the `ORDERED` document by `orderId`. If the final bill amount was edited before payment, `MainViewModel.completePayment` persists `['lines', 'totalPaise', 'updatedAt']` while `status == 'ORDERED'` via `updateOrderTotalBeforePayment`, then runs `completeOrderPayment` (`ORDERED -> COMPLETED`), freeing all primary and linked seats.
2. **Quick Checkout Payment (`isQuickCheckout = true`)**: Loads in-memory `QuickCheckoutDraft(lines, customerName)`. Navigating back returns to `NewOrderScreen` with item quantities intact and zero orphaned pending orders in Firestore. Tapping `Payment Received` calls `completeQuickCheckoutPayment`, creating and immediately completing a `TAKEAWAY` order with the final `effectiveTotalPaise`.

## 3. Hero Total Card & Editable Final Bill Amount
- **Hero Display (`payment_hero_total`)**: Prominently displays the effective total in rupees (`BananaLeafSoft` container). When `effectiveTotalPaise != calculatedSubtotalPaise`, displays an **`Adjusted`** pill badge and the original `Calculated subtotal: ₹...` reference.
- **Inline Edit Mode (`payment_edit_amount_button`)**:
  - Tapping **Edit amount** opens `payment_bill_amount_input` (numeric decimal keyboard, max 6 integer digits + 2 decimals).
  - Parsed via `BusinessDayUtils.parseEditableBillRupeesToPaise(input)` allowing `₹0.01` (`1L` paise) up to `₹999,999.99` (`99_999_999L` paise).
  - Invalid values (empty, `0`, `0.00`, trailing `.`, `> ₹999,999.99`) display `errBillAmountInvalid`, disable **`Payment Received`** (`payment_received_button`), and suppress dynamic QR rendering.
  - **Reset (`payment_reset_amount_button`)**: Restores `calculatedSubtotalPaise` immediately with a single tap.

## 4. Payment Methods & Dynamic UPI QR
- **Payment Toggle**: `pay_method_cash` (**Cash**) / `pay_method_upi` (**UPI**).
- **Cash Mode**:
  - Input field (`cash_amount_received_input`) + quick exact/round denomination chips recalculating **Change to return** live against `effectiveTotalPaise`.
- **UPI Mode**:
  - Recomputes `QrCodeUtils.buildUpiPaymentUri(upiId, merchantName, effectiveTotalPaise, orderNote)` off the main thread (`Dispatchers.Default`) whenever `effectiveTotalPaise` changes (e.g., editing `₹150` → `₹140` updates `am=140.00` in real time) and renders `dynamic_upi_qr_image`.
  - When edited amount input is invalid, hides the QR code behind `upi_invalid_amount_hint` to prevent scanning stale payment amounts.
  - Supports toggling between generated exact-amount QR (`upi_toggle_generated_qr`) and uploaded static backup QR (`upi_toggle_backup_qr`, `backup_upi_qr_image`, `pick_backup_qr_button`), plus inline quick Merchant UPI ID setup (`quick_upi_id_input`, `save_quick_upi_button`).

## 5. Confirmation State (`payment_done_button`)
- Shows celebratory completion card with settled final rupee amount (`completedAmountPaise`).
- `ROUTE_PAYMENT_QUICK` and `ROUTE_PAYMENT` retain the active draft/order across exit slide transitions and guard `Back` / `Done` with single-tap `isNavigatingAway` + `isExiting` locks and `popToShellSafely()` / `popBackStackSafely()` checks so `ROUTE_SHELL` can never be popped or blanked out during or after checkout completion.
