# Versioning & Release Branch Guide

KadaiOrder uses **Semantic Versioning** (`MAJOR.MINOR.PATCH`) for `versionName` paired with a strictly increasing integer `versionCode` for Android / Google Play compatibility.

## Current Version Status

| Field | Value | Source |
| --- | --- | --- |
| `versionName` | `1.4.1` | `app/build.gradle.kts` |
| `versionCode` | `14` | `app/build.gradle.kts` |
| In-App Display | `1.4.1` | `AccountAndSecurityPanes.kt` (reads `BuildConfig.VERSION_NAME`) |
| Release Branch Target | `release/v1.4.1` | Push/branch via AI Studio GitHub action (no local `.git` in container) |
| Release Status | **LIVE** (`/releases/latest`, ID `497356121`) | `173/173` tests pass, rules deployed; Direct GitHub APK `5,656,530` bytes (`SHA-256: 5a7b3972...183a8e`, cert `9942a64a...a3d3464`) |
| APK Verification | `5,656,530` bytes (`kadaiorder-v1.4.1.apk`) | Release R8/LintVital/`BuildConfig` verified; `PK\x03\x04` & SHA-256 matched on public download |

## Version Number Rules

- **`MAJOR` (`X.0.0`)**: Breaking schema/storage changes or complete workflow redesigns.
- **`MINOR` (`1.X.0`)**: Main feature updates or notable user-facing improvements (backward-compatible).
- **`PATCH` (`1.3.X`)**: Small bug fixes, UI polish, or localization/copy tweaks.
- **`versionCode`**: Always increment by **+1** on every release build uploaded or shared as an APK/AAB, regardless of whether the change is major, minor, or patch.

## Mandatory Release & Documentation Checklist (Every Update)

1. **Bump Gradle version** in `app/build.gradle.kts` inside `android.defaultConfig` (`versionCode += 1`, update `versionName`) and matching `BuildConfig` test assertions.
2. **Update Root `CHANGELOG.md`**: Add a dated entry `## [X.Y.Z] (versionCode N) — YYYY-MM-DD · Branch: release/vX.Y.Z`.
3. **Update Relevant Docs under `docs/`**:
   - Update [`../brd/brd.md`](../brd/brd.md) (Evolution Ledger, scope/constraints if business behavior changed), affected FRD(s) in `docs/frd/`, and `docs/architecture/srs.md` if architecture/requirements changed.
   - Add/update **affected test cases** in the matching page-wise file(s) under `docs/test-cases/01..10-*.md` (recording Date/Time, Previous Version, Version After Release, Test ID, Status, and Evidence).
   - Append the release execution record to [`../test-cases/TRACEABILITY_LOG.md`](../test-cases/TRACEABILITY_LOG.md).
   - Update [`RELEASE_HISTORY.md`](RELEASE_HISTORY.md) and the table below.
4. **Verify build & tests**: Run `./gradlew :app:testDebugUnitTest`, `lint`, and release `BuildConfig`/signature checks before publishing.
5. **Publish & verify live**: Publish to `jebasagnel/kadaiorder-releases` via `scripts/publish_release.py` and verify unauthenticated `/releases/latest` download matches SHA-256 and `PK\x03\x04`.
6. **Cut a dedicated Git branch** (and optional tag) for that version in your connected GitHub repository.

## Release Ledger

See [`RELEASE_HISTORY.md`](RELEASE_HISTORY.md) for the complete version-by-version release metadata, checksums, and linked test traceability.

| Version | `versionCode` | Date | Git Branch | Status | Highlights |
| --- | --- | --- | --- | --- | --- |
| `1.4.1` | `14` | 2026-12-25 | `release/v1.4.1` | **LIVE** (ID `497356121`) | Added Kitchen Display Mode (KDS auto-lifecycle, 1-tap Kitchen workflow, unique Kitchen chime, partial stockout bill deduction, floating Take Order pills, Room `MIGRATION_3_4`) AND fail-closed shared-Gmail Kitchen-device reinstall protection (`ShopKdsPolicy`, `ShopDeviceBinding`, offline gate, biometric/forgot-PIN lockout, Kitchen route guards). `173/173` tests pass. |
| `1.4.0` | `13` | 2026-12-22 | `release/v1.4.0` | Superseded by `1.4.1` (ID `493297662`) | Fixed Sales screen nested-scroll crash + hardened date picker/dialog/`!!` guards, added Neutral Obsidian Dark Mode (`Light \| Dark \| System`), unified spring-animated `SlidingSegmentedControl` across dock/tabs/filters/categories/payment/auth, Home Live Floor seat dots + live bill summary + direct Step 2 table booking + actionable empty orders CTA, and upgraded KSP `2.3.6`. |
| `1.3.1` | `12` | 2026-12-20 | `release/v1.3.1` | Superseded by `1.4.0` (ID `489991009`) | Fixed launcher widget picker `"Can't load widget"` preview crashes (`<View>` → `<FrameLayout>`), eliminated Quick Bill `+ ...` truncation, removed static pending-sync preview badge & gated dot strictly on `pendingSyncCount > 0`, cleared widgets on logout, and refined true floating bottom navigation bar (`LocalFloatingBottomBarInset`, `54.dp` `+`, bordered `tnum` Orders badge). |
| `1.3.0` | `11` | 2026-12-18 | `release/v1.3.0` | Superseded by `1.3.1` (ID `487808035`) | Added three Jetpack Glance Home Screen Widgets (`Quick Bill`, `Today's Pulse`, `Active Floor`) with light/dark XML previews, bounded Room caching, coalesced updates, optional Settings pin controls, and strict debug-only preview sandbox isolation (`PREVIEW_SANDBOX_AUTH = false` in release). *(Also ships backfilled `PendingOrderSyncWorker` / `OrderReplaySyncEngine` durable replay for `syncPending = 1` orders.)* |
| `1.2.7` | `10` | 2026-12-15 | `release/v1.2.7` | Superseded | Text-fitting, truncation fixes, and layout spacing polish across Settings, Shop Profile, and Sales screens across English, Tanglish, and Hinglish. |
| `1.2.6` | `9` | 2026-12-14 | `release/v1.2.6` | Superseded | Mobile-native design engineering enhancements: tactile press feedback, zero layout shifts with tabular numbers, and Compose phase optimization. |
| `1.2.5` | `8` | 2026-12-14 | `release/v1.2.5` | Superseded | UI/UX polish pass across Home, New Order chair picker, Split/Cash/UPI payments, Sales filter scrollbars, and Settings. |
| `1.2.4` | `7` | 2026-12-14 | `release/v1.2.4` | Superseded | Fixed `PERMISSION_DENIED` on Cash/UPI/Split Confirm Payment, added instant Room v3 local-first settlement (`LocalOrderMergePolicy`, `MIGRATION_2_3`), and immediate return to Home. |
| `1.2.3` | `6` | 2026-12-14 | `release/v1.2.3` | Superseded | Split Payment (Cash + UPI) with exact-amount Dynamic UPI QR, Room disk persistence for draft carts (`MIGRATION_1_2`), and billing-safe update deferral. |
| `1.2.2` | `5` | 2026-12-14 | `release/v1.2.2` | Superseded | Cloud-build updater resilience, HTTP 401/403/404 diagnostics, 6-day grace escalation & daily localized reminders, Day 6+ auto-download/installer. |
| `1.2.1` | `4` | 2026-12-13 | `release/v1.2.1` | Superseded | Every-2-hour personalized Smart Shift Notifications across English, Tanglish, and Hinglish. |
| `1.2.0` | `3` | 2026-12-11 | `release/v1.2.0` | Superseded | Sequential daily Dine-In tokens (`D-001`), file-based store backup/restore (v2 schema), sales filter chips, WhatsApp summary share, RFC-4180 CSV export. |
| `1.1.0` | `2` | 2026-12-11 | `release/v1.1.0` | Superseded | Quick / Eat-Then-Pay order flow fix, Order Review multilingual wrapping fix, ₹0 bill & empty `tableId` audit fixes, Menu hub split, dynamic `BuildConfig` version display. |
| `1.0.0` | `1` | Prior | `release/v1.0.0` | Baseline | Initial release & baseline milestones (Google Sign-In/PIN unlock, Table Management & Link Seats, Menu Combos, AI Menu Import, Veg/Non-Veg markers, Smart Bill Adjustments, 5-category Settings, Quick-mode analytics). |

## Per-Version Git Branch Workflow

> **Note on AI Studio Workspace:** This cloud build workspace does not contain an active `.git` repository, so branches cannot be created directly from inside the agent session. After pushing to GitHub from the AI Studio settings menu (or exporting the ZIP locally), create one branch per version using:

```bash
git checkout main
git pull origin main
git checkout -b release/v1.4.1
git push -u origin release/v1.4.1
git tag -a v1.4.1 -m "KadaiOrder v1.4.1 (versionCode 14)"
git push origin v1.4.1
```

For future releases (for example `1.4.2`), repeat using `release/v1.4.2`.
