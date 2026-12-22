# FRD-04: New Order & Menu Selection

**Primary File**: `app/src/main/java/com/example/ui/orders/NewOrderScreen.kt`

**Related Test Cases**: [`../test-cases/04-new-order-and-menu.md`](../test-cases/04-new-order-and-menu.md)

## 1. Purpose
Create new orders fast across both **Table Management ON** (full Dine-in/Takeaway table & seat workflow) and **Table Management OFF** (zero-friction Quick Counter direct menu-to-payment workflow).

## 2. Mode Routing & Entry Behavior
- **Table Management ON (4-Step Flow + Direct Floor Entry)**:
  - **Standard Flow**: Step 1 chooses **Dine-in** or **Takeaway** → Step 2 selects table/chairs (or Takeaway `T-001`) → Step 3 Menu → Step 4 Review & Place Order.
  - **Direct Table-to-Seat Selection Shortcut (`preselectTableId` via `new_order?preselectTableId={id}`)**: Tapping a free floor tile on **Home** calls `resolveDirectTablePreselect` to bypass Step 1 and land directly on **Step 2 (Table & Available Seat Selection)** scrolled to that exact table (`step2_selected_table_header`, `orderType = DINE_IN`, 1st free chair pre-highlighted, `peopleCount = 1`) when no conflicting cart draft exists. Staff can dynamically tap chairs or adjust `How many people?`, link extra seats via **Link seats from other tables**, and tap **Continue** to proceed to Step 3 (Menu). Back from Step 2 returns to Step 1 (`GO_TO_STEP_1`); Back from Step 3 returns to Step 2 (`GO_TO_STEP_2`) when empty or prompts Discard (`SHOW_DISCARD_DIALOG`) when items are in cart.
  - **Step 2**: Inline `KadaiSegmentedTabs` (`step2_switch_dine_in` / `step2_switch_takeaway`).
    - *Dine-in*: Select primary table (`table_card_{id}`), guest count (`dinein_customer_name` optional), optional **Link Seats** (`link_seats_button` → `LinkSeatsBottomSheet`), or clear multi-table merge (`clear_merge_button`), then tap `dinein_continue_button`.
    - *Takeaway*: Shows auto-generated `T-001` preview and optional customer name (`takeaway_customer_name`), then tap `takeaway_continue_button`. Switching to Takeaway cleanly isolates/resets Dine-in table & linked-seat state so Takeaway orders never inherit stale `tableId` values.
  - **Step 3**: Menu Selection (`menu_selected_table_context` shown when `DINE_IN` table is selected).
  - **Step 4 (Preview / Review Order)**: Centered single-column layout (`maxWidth = 700.dp`) matching the Menu card and sticky bar design:
    - Top **Order Context Header Card** (`review_order_header_card`) showing Dine-in/Takeaway icon badge, Table/Takeaway title, guest count & optional customer name, item-count badge, and linked-seat tags (when Table Management is ON).
    - Single-column `ReviewOrderItemCard` list (`review_card_{itemId}`) with left `ItemThumbnail`, bold item name, category + unit price calculation, bold `BananaLeaf` line total, solid `BananaLeaf` `- qty +` pill stepper (`review_{itemId}_dec`, `review_{itemId}_inc`), and 48dp remove action (`review_{itemId}_remove`).
    - Sticky rounded bottom bar (`review_sticky_summary_bar`, `bananaLeafHeader`) displaying `"N items  |  ₹total"` + context subtitle and warm-yellow `Turmeric` CTA (`confirm_order_button`: **`Confirm Order →`** with `onTurmeric` ink) executing atomic `MainViewModel.placeOrder` with seat-conflict resolution.
- **Table Management OFF (Two-Mode Quick Flow)**:
  - Skips Steps 1 & 2 completely (ignoring `preselectTableId`); opens directly at **Step 3 (Menu Selection)** and hides/disables all Link Table controls (`link_seats_button`, `LinkSeatsBottomSheet`, `LinkedChairActionDialog`).
  - **Mode A — Quick Billing (`Pay-Now`, default `quickPayNowEnabled = true`)**:
    - Sticky bottom CTA (`menu_review_button` labeled **`Place Order →`**) stores `QuickCheckoutDraft(lines, customerName)` in `MainViewModel` and navigates directly to `ROUTE_PAYMENT_QUICK` (`PaymentScreen`), returning cleanly to Home on **`Done`**.
  - **Mode B — Eat-Then-Pay (`Pay-Later`, `quickPayNowEnabled = false`)**:
    - Sticky bottom CTA (`menu_review_button` labeled **`Review →`**) opens **Step 4 (Review Order)** configured for table-free `Takeaway / Counter` checkout (with optional `review_takeaway_customer_name` input and zero dine-in table/seat tags).
    - **`Confirm Order →`** (`confirm_order_button`) saves a real `ORDERED` `OrderType.TAKEAWAY` bill onto **Home / Active Orders**, allowing staff to add items or settle/pay later via `OrderDetailPane`.

## 3. Menu Selection Layout (`Step 3`) & Toggle-Controlled Combos
- **Top Controls**:
  - Optional `menu_selected_table_context` table pill (when Dine-In table is assigned).
  - `KadaiPillSearchBar` filtering active, non-archived menu items (and active combos matching combo name or included item names when Combos are ON) in real time.
  - Horizontal `CircleShape` category filter chips (`All`, optional **`Combos`** chip `menu_chip_combos` when **Enable Combos** is ON, plus configured user categories). Turning **Enable Combos** OFF hides the `Combos` chip and combo catalog entries without affecting saved combos or open bills.
- **Single-Column Full-Width `MenuListCard` / `ComboListCard` List**:
  - Centered `LazyColumn` (`maxWidth = 700.dp`) with `minHeight = 92.dp` white elevated cards (`menu_tile_{id}`, `Steel` border or highlighted `BananaLeaf` border when `qty > 0`).
  - Left column: `ItemThumbnail` (`56.dp` real photo or initial monogram), top-aligned FSSAI-style `DietaryMark` square-with-dot icon (green `BananaLeaf` for Veg / red `Chilli` for Non-Veg on `MenuListCard`s, safely defaulting older items to Veg with zero `"VEG"`/`"NON-VEG"` text labels), bold dish/combo name (`titleMedium` with `Modifier.weight(1f)`), category or compact combo breakdown subtitle (`"1x Veg Fried Rice • 1x Mango Juice"`), formatted rupee price (`₹...`), and optional savings pill on combos.
  - Right fixed-width action slot (`width = 114.dp`) — zero layout height/width shift when toggling state:
    - `qty == 0`: Outlined rounded pill **`+ ADD`** (`menu_add_{id}`).
    - `qty > 0`: Solid `BananaLeaf` pill stepper **`− qty +`** (`tile_{id}_dec`, `tile_{id}_inc`).
- **Combo Cart & Preview Line Representation**:
  - Added combos become a single `OrderLine` (`categoryId = COMBOS_CATEGORY_ID`, `unitPricePaise = customPricePaise`, `comboBreakdown`), rendering the compact included-item breakdown below the combo name in **Preview Order** (`ReviewOrderItemCard`) and routing seamlessly through Quick Counter Payment or standard Dine-in/Takeaway placement.

## 4. Sticky Dark-Green Cart Summary Bar (`sticky_cart_summary_bar`)
- Fixed bottom rounded `BananaLeaf` (`#1E6B45`) summary card (`RoundedCornerShape(18.dp)`), shown across both Step 3 and Step 4:
  - **Step 3 Left**: Bold white summary `"N items  |  ₹total"` and muted light-green subtitle (`"Review before confirming"` when Table Management ON; `"Direct to payment"` when OFF).
  - **Step 3 Right**: High-contrast `Turmeric` (`#F2B01E`) rounded button (`menu_review_button`, min height `48.dp`) with dark `FilterCoffee` text: **`Review →`** (Table Management ON) or **`Place Order →`** (Table Management OFF).
