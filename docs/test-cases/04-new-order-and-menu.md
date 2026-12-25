# Test Cases — 04: New Order, Menu Selection, Combos & Dietary Markers

- **Related FRD:** [`../frd/04-new-order-and-menu.md`](../frd/04-new-order-and-menu.md)
- **Automated Coverage:** 14 Kotlin `@Test` methods (`QuickCheckoutAndBillingTest.kt` [6], `CombosFeatureTest.kt` [4], `DietaryAndImportTest.kt` [3], `ThemeAndHomeFloorUxTest.kt` [1]) + 5 Manual Smoke Checks
- **Last Verified Run:** `2026-12-22 17:54 UTC` · Version `v1.3.1 (12)` → `v1.4.0 (13)` · **`PASS` (14/14)**

## Automated Test Cases

| TC ID | Scenario / Assertion | Type | Automated Test (`File` → `Method`) | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-NEW-001` | `QuickCheckoutDraft` calculates item count and subtotal accurately | Unit | `QuickCheckoutAndBillingTest.kt` → `QUICK-CHECKOUT QuickCheckoutDraft calculates item count and subtotal accurately` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-002` | Preview Order cart adjustments, removal, and empty-cart guard recalculate totals accurately | Unit | `QuickCheckoutAndBillingTest.kt` → `PREVIEW-ORDER cart adjustments, item removal, and empty-cart guard recalculate totals accurately` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-003` | Table OFF + Quick Pay-Now ON skips order type & table screens straight to items | Unit | `QuickCheckoutAndBillingTest.kt` → `QUICK-FLOW table OFF with quick pay-now ON skips order type and table screens directly to items` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-004` | Table OFF + Quick Pay-Now OFF shows order type first and skips table picker | Unit | `QuickCheckoutAndBillingTest.kt` → `QUICK-FLOW table OFF with quick pay-now OFF shows order type first and skips table picker` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-005` | Table ON preserves standard order type → table picker → items flow | Unit | `QuickCheckoutAndBillingTest.kt` → `QUICK-FLOW table ON preserves standard order type to table picker to items flow` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-006` | Tableless dine-in order has no table allocations and lists cleanly in active orders | Unit | `QuickCheckoutAndBillingTest.kt` → `QUICK-FLOW tableless dine-in order has no table allocations and lists cleanly in active orders` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-007` | `CombosPrefs` defaults OFF, isolates per UID, and preserves saved combos when disabled | Unit | `CombosFeatureTest.kt` → `COMBOS-TOGGLE CombosPrefs defaults OFF, isolates per UID, and preserves saved combos when disabled` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-008` | Cross-category combo computes individual total, savings, and breakdown accurately | Unit | `CombosFeatureTest.kt` → `COMBOS-PRICING cross-category combo computes individual total, savings, and breakdown accurately` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-009` | `evaluateSyncStatus` detects item updates & removals safely while keeping snapshot intact | Unit | `CombosFeatureTest.kt` → `COMBOS-SYNC evaluateSyncStatus detects item updates and removals safely while keeping snapshot intact` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-010` | `OrderLine` mapping carries combo breakdown cleanly without affecting normal items | Unit | `CombosFeatureTest.kt` → `COMBOS-BILLING OrderLine mapping carries breakdown cleanly without affecting normal menu items` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-011` | `DietaryType.fromRaw` and `MenuItem` safely default to `VEG` and recognize `NON_VEG` variants | Unit | `DietaryAndImportTest.kt` → `DietaryType fromRaw and MenuItem safely default to VEG while recognizing NON_VEG variants` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-012` | `DietaryJsonCodec` round-trips valid mappings and skips invalid document IDs | Unit | `DietaryAndImportTest.kt` → `DietaryJsonCodec round-trips valid item mappings and skips invalid document ids` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-013` | `ItemEditorFormState` preserves category and `dietaryType` defaults cleanly | Unit | `DietaryAndImportTest.kt` → `ItemEditorFormState preserves category and dietaryType defaults cleanly` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-NEW-014` | `resolveDirectTablePreselect` lands on Step 2 seat view for chosen table with 1st free chair, ignores Quick Mode/full tables, and keeps Back reversible | Unit | `ThemeAndHomeFloorUxTest.kt` → `directTablePreselectOpensStep2SeatSelectionForChosenTable` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `PASS` | Included in `147/147` Gradle run |

## Manual Device Smoke Checks

| TC ID | Scenario / Expected Result | Type | Automated Ref | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-NEW-M01` | Switching Dine-In → Takeaway clears stale table/linked-seat state before Review | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
| `TC-NEW-M02` | `+ ADD` ↔ `− qty +` pill swap causes zero card height/width jitter | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
| `TC-NEW-M03` | Tamil & Hindi long dish names wrap cleanly inside `ReviewOrderItemCard` & sticky bar | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify EN/TA/HI |
| `TC-NEW-M04` | Turning `Veg / Non-Veg Badges` OFF hides dots on Menu without deleting saved tags | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify toggle round-trip |
| `TC-NEW-M05` | Entering via Home floor tile opens Step 2 scrolled to chosen table with `step2_selected_table_header`, dynamic available chairs, seat stepper & `Link seats from other tables`, before proceeding to Menu on `Continue` | Manual | `TC-NEW-014` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `MANUAL-REQUIRED` | Verify on physical device |
