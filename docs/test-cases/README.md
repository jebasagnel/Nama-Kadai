# KadaiOrder — Page-Wise Test Cases & Release Traceability

Master index for all automated and manual test cases in **KadaiOrder** (`com.aistudio.kadaiorder.rkmpxq`).

- **Current QA-Verified Version:** `v1.4.1` (`versionCode = 14`)
- **Last Verified Test Run (JVM + Robolectric):** **`2026-12-25 12:45 UTC`** — **25 suites / 173 tests / 0 failed / 0 errors / 0 skipped** (`./gradlew :app:testDebugUnitTest --console=plain`)
- **Firestore Emulator Rules Suite:** `firestore.test.js` — **12 test cases** *(requires local Firestore Emulator; `fetch failed` without emulator running)*
- **Traceability Log:** [`TRACEABILITY_LOG.md`](TRACEABILITY_LOG.md)

## Page-Wise Test Case Inventory

| # | Test Case Document | Matching FRD | Automated Test Files Covered (Primary Ownership) | Kotlin `@Test` | `firestore.test.js` | Manual Smoke Cases |
| --- | --- | --- | --- | ---: | ---: | ---: |
| 01 | [`01-auth-and-unlock.md`](01-auth-and-unlock.md) | [`FRD-01`](../frd/01-auth-and-unlock.md) | `AuthAndSessionTest` (11), `AuthGatewayIsolationTest` (8), `KitchenReinstallSecurityTest` (5), `ExampleRobolectricTest` (1) | 25 | 0 | 5 |
| 02 | [`02-guided-setup.md`](02-guided-setup.md) | [`FRD-02`](../frd/02-guided-setup.md) | `AuthAndSessionTest` (1) | 1 | 0 | 4 |
| 03 | [`03-home-dashboard.md`](03-home-dashboard.md) | [`FRD-03`](../frd/03-home-dashboard.md) | `OrderDraftAndUpdateContinuityTest` (4), `ThemeAndHomeFloorUxTest` (3), `AuthAndSessionTest` (2) | 9 | 0 | 8 |
| 04 | [`04-new-order-and-menu.md`](04-new-order-and-menu.md) | [`FRD-04`](../frd/04-new-order-and-menu.md) | `QuickCheckoutAndBillingTest` (6), `CombosFeatureTest` (4), `DietaryAndImportTest` (3), `ThemeAndHomeFloorUxTest` (1) | 14 | 0 | 5 |
| 05 | [`05-orders-and-link-seats.md`](05-orders-and-link-seats.md) | [`FRD-05`](../frd/05-orders-and-link-seats.md) | `KdsModeAndSyncTest` (13), `V12OperationalFeaturesTest` (3), `ExampleUnitTest` (2), `AuthAndSessionTest` (1), `QaRegressionSuiteTest` (1), `SecurityAndAddItemsTest` (1) | 21 | 0 | 4 |
| 06 | [`06-payment-billing-and-sync.md`](06-payment-billing-and-sync.md) | [`FRD-06`](../frd/06-payment-and-billing.md) | `PaymentAndModesRegressionTest` (6), `SplitPaymentAndSalesTest` (6), `PendingOrderReplayAndWorkerTest` (6), `RoomMigration3To4Test` (2), `ExampleUnitTest` (3), `QuickCheckoutAndBillingTest` (1), `HolisticAuditAndRegressionTest` (1) | 25 | 0 | 4 |
| 07 | [`07-sales-analytics.md`](07-sales-analytics.md) | [`FRD-07`](../frd/07-sales-analytics.md) | `MenuAndDateReliabilityTest` (3), `ExampleUnitTest` (3), `V12OperationalFeaturesTest` (1), `PaymentAndModesRegressionTest` (1), `QuickCheckoutAndBillingTest` (1), `HolisticAuditAndRegressionTest` (1), `QaRegressionSuiteTest` (1), `SlidingPillAndScreenSmokeTest` (5, covers Sales + cross-screen UI smoke) | 16 | 0 | 3 |
| 08 | [`08-settings-menu-and-tables.md`](08-settings-menu-and-tables.md) | [`FRD-08`](../frd/08-settings-and-tables.md) | `CategoryManagementAndSheetTest` (6), `MenuAndDateReliabilityTest` (4), `ThemeAndHomeFloorUxTest` (4), `V12OperationalFeaturesTest` (3), `QaRegressionSuiteTest` (2), `KitchenReinstallSecurityTest` (2), `DietaryAndImportTest` (1), `HolisticAuditAndRegressionTest` (1), `QuickCheckoutAndBillingTest` (1), `PaymentAndModesRegressionTest` (1), `ExampleRobolectricTest` (1) | 26 | 0 | 7 |
| 09 | [`09-widgets-alerts-and-updates.md`](09-widgets-alerts-and-updates.md) | [`FRD-09`](../frd/09-widgets-alerts-and-updates.md) | `AppUpdateUnitTest` (10), `KadaiWidgetSnapshotMapperTest` (6), `SmartShiftNotificationEngineTest` (6), `OrderDraftAndUpdateContinuityTest` (2) | 24 | 0 | 5 |
| 10 | [`10-security-firestore-rules-and-navigation.md`](10-security-firestore-rules-and-navigation.md) | [`Security Review`](../security/security-review.md) | `SecurityAndAddItemsTest` (4), `HolisticAuditAndRegressionTest` (3), `KitchenReinstallSecurityTest` (2), `AuthAndSessionTest` (1), `AuthGatewayIsolationTest` (1), `QaRegressionSuiteTest` (1), `firestore.test.js` (12) | 12 | 12 | 4 |
| **Total** | | | **All 25 Kotlin test files + `firestore.test.js`** | **173** | **12** | **49** |

## Mandatory Update & Traceability Policy (For Every Chat, Process, Feature & Release)
Whenever ANY new process, feature, bug fix, or release is completed:
1. Update the affected scope in [`../brd/brd.md`](../brd/brd.md), matching FRD (`../frd/01..09`), and [`../architecture/srs.md`](../architecture/srs.md).
2. Add or update every applicable test case inside the relevant page-wise file (`01`–`10`).
3. Every test case entry MUST include:
   - **TC ID** (e.g., `TC-PAY-001`)
   - **Date / Time** (`YYYY-MM-DD HH:MM UTC`)
   - **Current Version** (before change, e.g., `v1.3.0 (11)`)
   - **Version After Release** (target/shipped, e.g., `v1.3.1 (12)`)
   - **Type** (`Unit`, `Robolectric`, `Worker`, `Firestore Rules`, or `Manual`)
   - **Automated Ref** (exact test class & method name, or `Manual`)
   - **Status** (`PASS`, `FAIL`, `PENDING`, `MANUAL-REQUIRED`, or `EMULATOR-REQUIRED`)
   - **Evidence / Notes** (test run summary, commit/release ID, device observation)
4. Append a summarized run entry to [`TRACEABILITY_LOG.md`](TRACEABILITY_LOG.md).
5. Record the release metadata inside [`../releases/RELEASE_HISTORY.md`](../releases/RELEASE_HISTORY.md) and root [`../../CHANGELOG.md`](../../CHANGELOG.md).

## Standard Row Template (Copy for New Test Cases)
```markdown
| TC-AREA-NNN | Short title & expected behavior | Unit / Manual | `TestClass.kt` → `method name` | `2026-12-22 18:00 UTC` | `v1.4.0 (13)` | `v1.4.1 (14)` | `PASS` | Run summary / notes |
```
