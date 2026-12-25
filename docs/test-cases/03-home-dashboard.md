# Test Cases — 03: Home Dashboard & Floating Navigation Dock

- **Related FRD:** [`../frd/03-home-dashboard.md`](../frd/03-home-dashboard.md)
- **Automated Coverage:** 9 Kotlin `@Test` methods (`OrderDraftAndUpdateContinuityTest.kt` [4], `ThemeAndHomeFloorUxTest.kt` [3], `AuthAndSessionTest.kt` [2]) + 8 Manual Smoke Checks
- **Last Verified Run:** `2026-12-22 17:54 UTC` · Version `v1.3.1 (12)` → `v1.4.0 (13)` · **`PASS` (9/9 + Robolectric `HomeScreen` & dock smoke)**

## Automated Test Cases

| TC ID | Scenario / Assertion | Type | Automated Test (`File` → `Method`) | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-HOME-001` | `BusinessDayUtils` & `RestaurantSnapshot` seat and total computations remain exact | Unit | `AuthAndSessionTest.kt` → `BusinessDayUtils and RestaurantSnapshot seat & total computations remain exact` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Powers Home KPI cards |
| `TC-HOME-002` | `BusinessDayUtils` detects active orders past business-day cutoff with `createdAt` fallback | Unit | `AuthAndSessionTest.kt` → `STALE-ORDER BusinessDayUtils detects active orders past business-day cutoff with createdAt fallback` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Powers `home_stale_orders_banner` |
| `TC-HOME-003` | Order draft codec & entity round-trip sanitize invalid IDs and clamp quantities | Unit | `OrderDraftAndUpdateContinuityTest.kt` → `draft codec and entity round trip sanitize invalid ids and clamp quantities` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Powers Home Resume Draft banner |
| `TC-HOME-004` | Draft repository persists across instance restarts with destructive migration disabled | Robolectric | `OrderDraftAndUpdateContinuityTest.kt` → `draft repository persists across instance restarts and disables destructive migration` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Room v3 `DESTRUCTIVE_MIGRATION_ENABLED = false` |
| `TC-HOME-005` | Meaningful draft detection ignores empty quick-mode landing and detects real drafts | Unit | `OrderDraftAndUpdateContinuityTest.kt` → `meaningful draft detection ignores empty quick-mode landing and detects real drafts` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Prevents false Home banners |
| `TC-HOME-006` | Localized draft restore and queued update strings exist across EN / Tanglish / Hinglish | Unit | `OrderDraftAndUpdateContinuityTest.kt` → `localized draft restore and queued update strings exist across all languages` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Included in `141/141` Gradle run |
| `TC-HOME-007` | `computeFloorTileSummary` handles free, single, multi-bill, linked-seat, takeaway, and completed orders accurately | Unit | `ThemeAndHomeFloorUxTest.kt` → `computeFloorTileSummaryHandlesFreeSingleMultipleAndLinkedOrders` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `PASS` | Included in `147/147` Gradle run |
| `TC-HOME-008` | `shouldPromptSwitchTableDraft` fires only when unfinished cart has items for another table or Takeaway | Unit | `ThemeAndHomeFloorUxTest.kt` → `switchTableDraftPromptOnlyFiresForCartItemsOnDifferentContext` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `PASS` | Protects active cart before table jump |
| `TC-HOME-009` | Localized floor bill/minute summary strings (`₹420 · 18m`, `2 bills · ₹680`) and shortcut label format cleanly | Unit | `ThemeAndHomeFloorUxTest.kt` → `localizedFloorSummaryStringsFormatCleanly` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `PASS` | Verified in `147/147` Gradle run |

## Manual Device Smoke Checks (`v1.4.0`)

| TC ID | Scenario / Expected Result | Type | Automated Ref | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-HOME-M01` | Floating bottom bar shows NO opaque white strip behind pill; content scrolls cleanly beneath with soft elevation | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Updated in `v1.3.1` (`KadaiChromeComponents.kt`, `AppShell.kt`) |
| `TC-HOME-M02` | Bottom scroll clearance (`LocalFloatingBottomBarInset` = `96.dp`) prevents last card from hiding behind dock | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on Home, Orders, Sales & Settings |
| `TC-HOME-M03` | `54.dp` centered Turmeric `+` button stays stationary above sliding green active-tab pill (`bottom_nav_sliding_pill`) & bordered `18.dp` `tnum` **Orders** badge ring stays crisp | Manual | `TC-SET-023` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `MANUAL-REQUIRED` | Verify `Home → Sales → Settings` slide on physical device |
| `TC-HOME-M04` | Table Mgmt ON shows Live Floor Status & `Seats free`; Table Mgmt OFF shows `Completed today` & inline mode pill | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify both modes |
| `TC-HOME-M05` | Unfinished draft banner resumes/discards cart accurately after force-close and app update | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify across `v1.3.0` → `v1.3.1` update |
| `TC-HOME-M06` | `LiveFloorTableTile` renders compact seat dots (primary green, linked amber, free outline, `+N` overflow > 8) and `tnum` bill/elapsed mins summary cleanly | Manual | `TC-HOME-007` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `MANUAL-REQUIRED` | Check Light & Obsidian Dark on physical device |
| `TC-HOME-M07` | Tapping a free floor tile launches Step 2 (Table & Available Seat Selection) for that chosen table when safe, or shows `home_switch_table_confirm` / `home_switch_table_stay` dialog when conflicting cart draft exists | Manual | `TC-HOME-008` | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `MANUAL-REQUIRED` | Check empty, same-table, and conflicting draft cases |
| `TC-HOME-M08` | Empty active orders card renders `home_empty_new_order_button` (`48.dp` `+ New order`) and opens New Order flow reliably | Manual | — | `2026-12-22 17:54` | `v1.3.1 (12)` | `v1.4.0 (13)` | `MANUAL-REQUIRED` | Check EN / Tanglish / Hinglish wrapping |
