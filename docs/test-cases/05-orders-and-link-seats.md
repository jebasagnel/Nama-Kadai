# Test Cases — 05: Orders Queue, Tokens, Add Items & Link Seats

- **Related FRD:** [`../frd/05-orders-and-link-seats.md`](../frd/05-orders-and-link-seats.md)
- **Automated Coverage:** 8 Kotlin `@Test` methods (`V12OperationalFeaturesTest.kt` [3], `ExampleUnitTest.kt` [2], `AuthAndSessionTest.kt` [1], `QaRegressionSuiteTest.kt` [1], `SecurityAndAddItemsTest.kt` [1]) + 4 Manual Smoke Checks
- **Last Verified Run:** `2026-12-19 10:34 UTC` · Version `v1.3.0 (11)` → `v1.3.1 (12)` · **`PASS` (8/8)**

## Automated Test Cases

| TC ID | Scenario / Assertion | Type | Automated Test (`File` → `Method`) | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-ORD-001` | Dine-in token (`D-001`, `D-002`) increments per business date and ignores Takeaway | Unit | `V12OperationalFeaturesTest.kt` → `dineInTokenIncrementsPerBusinessDateAndIgnoresTakeaway` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-ORD-002` | Dine-in token caps at `9999` to obey Firestore rules bounds | Unit | `V12OperationalFeaturesTest.kt` → `dineInTokenCapsAt9999ForFirestoreRules` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-ORD-003` | `displayOrderTitle` formats tableless, assigned, legacy, and Takeaway orders | Unit | `V12OperationalFeaturesTest.kt` → `displayOrderTitleFormatsTablelessAssignedLegacyAndTakeawayOrders` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-ORD-004` | `shortTableBadge` formats numbered and named tables cleanly | Unit | `ExampleUnitTest.kt` → `shortTableBadge formats numbered and named tables cleanly` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-ORD-005` | Linked seats occupy target chairs with primary badge and free together on settle/cancel | Unit | `ExampleUnitTest.kt` → `linked seats occupy target chairs with primary badge and free together on settle or cancel` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-ORD-006` | Merged table allocations track per-table occupied seats; legacy single-table stays compatible | Unit | `AuthAndSessionTest.kt` → `MERGE-01 merged table allocations track per-table occupied seats and keep legacy single-table orders compatible` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-ORD-007` | Eat-Then-Pay active takeaway orders stay queued under Home & Orders until settled | Unit | `QaRegressionSuiteTest.kt` → `EAT-THEN-PAY active takeaway orders stay queued under Home and Orders until settled` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-ORD-008` | `filterAddItemsCatalog` filters by All, category, Combos toggle, and search query | Unit | `SecurityAndAddItemsTest.kt` → `ADD-ITEMS filterAddItemsCatalog filters by All, category, Combos toggle, and search query` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |

## Manual Device Smoke Checks

| TC ID | Scenario / Expected Result | Type | Automated Ref | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-ORD-M01` | Tablet two-pane split (`0.45f / 0.55f`) keeps list and `OrderDetailPane` side-by-side cleanly | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on tablet / wide window |
| `TC-ORD-M02` | Cancelled tab shows red `Cancelled` badge + exclusion banner without inflating Sales totals | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
| `TC-ORD-M03` | Double-tapping `Add items` / `Cancel` never sends duplicate mutations | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
| `TC-ORD-M04` | Turning Table Management OFF hides all Link Seats buttons, badges, and sheets | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify both modes |
