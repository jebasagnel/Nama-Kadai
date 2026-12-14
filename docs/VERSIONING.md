# Versioning & Release Branch Guide

KadaiOrder uses **Semantic Versioning** (`MAJOR.MINOR.PATCH`) for `versionName` paired with a strictly increasing integer `versionCode` for Android / Google Play compatibility.

## Current Version

| Field | Value | Source |
| --- | --- | --- |
| `versionName` | `1.2.2` | `app/build.gradle.kts` |
| `versionCode` | `5` | `app/build.gradle.kts` |
| In-App Display | `1.2.2` | `AccountAndSecurityPanes.kt` (reads `BuildConfig.VERSION_NAME`) |
| Release Branch | `release/v1.2.2` | GitHub / local Git repo |

## Version Number Rules

- **`MAJOR` (`X.0.0`)**: Breaking schema/storage changes or complete workflow redesigns.
- **`MINOR` (`1.X.0`)**: Main feature updates or notable user-facing improvements (backward-compatible).
- **`PATCH` (`1.1.X`)**: Small bug fixes, UI polish, or localization/copy tweaks.
- **`versionCode`**: Always increment by **+1** (`1 → 2 → 3 → ...`) on every release build uploaded or shared as an APK/AAB, regardless of whether the change is major, minor, or patch.

## Release Checklist (Every Main Update)

1. **Bump Gradle version** in `app/build.gradle.kts` inside `android.defaultConfig`:
   - Increment `versionCode` by `1`.
   - Update `versionName` to the next `MAJOR.MINOR.PATCH`.
   - Settings automatically displays `versionName` via `BuildConfig.VERSION_NAME` (keeping `versionCode` internal for Android/Play upgrades).
2. **Update `CHANGELOG.md`**:
   - Add a new dated section at the top: `## [X.Y.Z] (versionCode N) — YYYY-MM-DD · Branch: release/vX.Y.Z`.
   - Group user-facing additions, fixes, and verification notes concisely.
3. **Update the Release Ledger** table below with the new row.
4. **Verify build**: Run unit tests and compile the Android app before publishing.
5. **Cut a dedicated Git branch** (and optional tag) for that version in your connected GitHub repository.

## Release Ledger

| Version | `versionCode` | Date | Git Branch | Highlights |
| --- | --- | --- | --- | --- |
| `1.2.2` | `5` | 2026-12-14 | `release/v1.2.2` | Empty `RELEASE_READ_TOKEN` cloud-build fallback (`browser_download_url` + clean HTTP 401/403/404 diagnostics), 6-day update grace dialog & daily EN/TA/HI reminder notifications, and Day 6+ auto-download/PackageInstaller prompt. |
| `1.2.1` | `4` | 2026-12-13 | `release/v1.2.1` | Every-2-hour personalized Smart Shift Notifications (pre-open, opening, shift pulse, unsettled-bill guard, pre-close, day-end) across English, Tanglish, and Hinglish. |
| `1.2.0` | `3` | 2026-12-11 | `release/v1.2.0` | Sequential daily Dine-In tokens (`D-001`), file-based store backup & validated deduplicated restore (v2 schema with order lines, combos, dietary tags), sales Order Type/Payment filter chips, WhatsApp day-end summary sharing, and RFC-4180 CSV export. |
| `1.1.0` | `2` | 2026-12-11 | `release/v1.1.0` | Quick / Eat-Then-Pay order flow fix (Table Management OFF), Order Review multilingual wrapping fix, ₹0 bill & empty `tableId` audit fixes, Menu & Catalog hub split, dynamic `BuildConfig` version display. |
| `1.0.0` | `1` | Prior | `release/v1.0.0` | Initial release & baseline milestones (Google Sign-In/PIN unlock, Table Management & Link Seats, Menu Combos, flat-only AI Menu Import, uncategorized imports, Veg/Non-Veg markers & toggle, Smart Bill Adjustments, Consolidated 5-category Settings, Quick-mode analytics, backup/sync). |

## Per-Version Git Branch Workflow

> **Note on AI Studio Workspace:** This cloud build workspace does not contain an active `.git` repository, so branches cannot be created directly from inside the agent session. After pushing to GitHub from the AI Studio settings menu (or exporting the ZIP locally), create one branch per version using:

```bash
# Ensure main has the latest synced update
git checkout main
git pull origin main

# Create and publish the dedicated branch for v1.1.0
git checkout -b release/v1.1.0
git push -u origin release/v1.1.0

# Optional: create an immutable annotated tag
git tag -a v1.1.0 -m "KadaiOrder v1.1.0 (versionCode 2)"
git push origin v1.1.0
```

For future releases (for example `1.2.0`), repeat the same pattern using `release/v1.2.0`.
