# Test Cases — 07: Sales Analytics, Business Day Rollover & Exports

- **Related FRD:** [`../frd/07-sales-analytics.md`](../frd/07-sales-analytics.md)
- **Automated Coverage:** 12 Kotlin `@Test` methods (`MenuAndDateReliabilityTest.kt` [3], `ExampleUnitTest.kt` [3], `V12OperationalFeaturesTest.kt` [1], `PaymentAndModesRegressionTest.kt` [1], `QuickCheckoutAndBillingTest.kt` [1], `HolisticAuditAndRegressionTest.kt` [1], `QaRegressionSuiteTest.kt` [1], `SlidingPillAndScreenSmokeTest.kt` [1]) + 3 Manual Smoke Checks
- **Last Verified Run:** `2026-12-22 17:54 UTC` · Version `v1.3.1 (12)` → `v1.4.0 (13)` · **`PASS` (12/12)**

## Automated Test Cases

| TC ID | Scenario / Assertion | Type | Automated Test (`File` → `Method`) | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-SALES-001` | Late closing counts 12:30 AM inside previous business day | Unit | `ExampleUnitTest.kt` → `late closing counts 12_30 AM inside previous business day` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-002` | Orders after closing cutoff belong to new business day | Unit | `ExampleUnitTest.kt` → `after closing cutoff belongs to new business day` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-003` | Date range helpers return inclusive span and bounded list | Unit | `ExampleUnitTest.kt` → `date range helpers return inclusive span and bounded list` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-004` | `daysCountInclusive` & `shiftBusinessDate` stay exact across DST transitions | Unit | `MenuAndDateReliabilityTest.kt` → `DATE-MATH daysCountInclusive and shiftBusinessDate remain exact across DST timezone transitions` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | UTC-isolated calendar math |
| `TC-SALES-005` | `effectiveOrderBusinessDate` handles malformed strings, timestamp fallback, and daytime warnings | Unit | `MenuAndDateReliabilityTest.kt` → `DATE-CUTOFF effectiveOrderBusinessDate handles malformed strings, timestamp fallback, and daytime warnings` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-006` | Snapshot separates `cancelledOrders` from active & completed orders | Unit | `MenuAndDateReliabilityTest.kt` → `CANCELLED-AUDIT snapshot separates cancelledOrders from active and completed orders` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-007` | PM cutoff 1-day lag reproduces and recovers instantly while protecting midnight shifts | Unit | `QaRegressionSuiteTest.kt` → `DATE-LAG reproduces PM cutoff 1-day shift and verifies instant recovery while protecting midnight shifts` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-008` | Midnight and 2 AM cutoff bucket late-night quick orders and exclude cancelled orders | Unit | `HolisticAuditAndRegressionTest.kt` → `ROLLOVER-ANALYTICS midnight and 2AM cutoff bucket late-night quick orders and exclude cancelled orders` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-009` | Quick-mode completed today KPIs exclude cancelled/active orders & honor edited totals | Unit | `QuickCheckoutAndBillingTest.kt` → `QUICK-MODE completed today KPIs exclude cancelled and active orders while honoring edited bill totals` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-010` | Quick-sales item quantity & direct billing summary match completed orders only | Unit | `PaymentAndModesRegressionTest.kt` → `QUICK-SALES item quantity and direct billing summary match completed orders and ignore cancelled or active` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `134/134` Gradle run |
| `TC-SALES-011` | Sales report filters, WhatsApp summary & CSV formula neutralization work together | Unit | `V12OperationalFeaturesTest.kt` → `salesReportFiltersSummaryAndCsvFormulaNeutralizationWorkTogether` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `PASS` | RFC-4180 + formula-safe CSV |
| `TC-SALES-012` | `SalesScreen` renders in Light & Obsidian Dark modes and switches every period, order-type & payment sliding pill with zero nested-scroll crash | Robolectric | `SlidingPillAndScreenSmokeTest.kt` → `salesScreenRendersAndHandlesAllSlidingPillsWithoutCrashInLightAndDark` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `PASS` | Regression guard for `enableHorizontalScroll = false` fix (`147/147` run) |

## Manual Device Smoke Checks

| TC ID | Scenario / Expected Result | Type | Automated Ref | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-SALES-M01` | Last 7 days bar chart displays compact `₹12.9k` labels, `vs prev`, and `tnum` without overlap | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify EN/TA/HI on narrow phone |
| `TC-SALES-M02` | Privacy eye toggle masks/unmasks `Total sales` (`₹ •••••`) cleanly | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
| `TC-SALES-M03` | Bottom scroll padding clears the floating bottom dock (`96.dp`) on `Items sold` card | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Updated in `v1.3.1` |
