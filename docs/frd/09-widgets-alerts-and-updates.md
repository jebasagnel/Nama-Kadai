# FRD-09: Home Screen Widgets, Smart Shift Alerts & In-App Updates

**Primary Files**:
- **Widgets**: `app/src/main/java/com/example/widget/*.kt`, `app/src/main/java/com/example/ui/components/HomeWidgetsCard.kt`, `app/src/main/res/xml/*_widget_info.xml`, `app/src/main/res/layout/preview_*_widget.xml`
- **Smart Shift Alerts**: `app/src/main/java/com/example/notifications/*.kt`, `app/src/main/java/com/example/ui/components/SmartAlertsUi.kt`
- **In-App Updates**: `app/src/main/java/com/example/util/AppUpdateConfig.kt`, `app/src/main/java/com/example/update/AppUpdateManager.kt`, `app/src/main/java/com/example/ui/components/AppUpdateUi.kt`, `scripts/publish_release.py`

**Related Test Cases**: [`../test-cases/09-widgets-alerts-and-updates.md`](../test-cases/09-widgets-alerts-and-updates.md)

## 1. Jetpack Glance Home Screen Widgets (Isolated `widget/` Package)
- **Three User-Pullable Widgets** (registered via `GlanceAppWidgetReceiver` in `AndroidManifest.xml`, Light & Dark aware matching `KolamWhite`, `BananaLeaf`, `Turmeric`, `FilterCoffee`, `tnum` numerals):
  1. **Quick Bill (`2×1`, `QuickBillWidget`)**: Instant launch into New Order or Tables floor. Uses compact localized primary labels (`Bill` / `பில்` / `बिल`) on narrow widths, showing brand icon at `>= 200.dp` and title text at `>= 260.dp` to prevent `+ ...` ellipsis truncation.
  2. **Today's Pulse (`2×2`, `SalesPulseWidget`)**: Displays today's sales total, Cash vs UPI split (including Split order breakdowns), completed order count, and privacy mask toggle (`••••`).
  3. **Active Floor (`4×2`, `ActiveFloorWidget`)**: Displays up to 3 open bills while preserving total open count. Sync-pending turmeric indicator dot (`R.drawable.widget_turmeric_dot`) renders **strictly** when `isSignedIn && pendingSyncCount > 0` (omitted when zero or signed out).
- **Offline Room Cache Only**: `provideGlance` reads local Room only (`MAX_WIDGET_QUERY_LIMIT = 500`, prefs fast-path for `QuickBillWidget`) — zero network/Firestore calls during widget composition.
- **Picker Preview Compatibility (`v1.3.1` fix)**: All `preview_*_widget.xml` layouts use strictly `@RemoteView`-safe tags (`<FrameLayout>`, `<LinearLayout>`, `<TextView>`, `<ImageView>`) — forbidding `<View>` and `<Space>` — with no static `"pending"` preview badges.
- **Lifecycle Hygiene & Pinning**: `KadaiWidgetUpdater.refreshAll` coalesces updates and skips work when zero widgets are pinned; explicit logout clears widget state immediately. Optional one-tap `requestPinAppWidget` buttons live in **Settings → Shop Profile, Security & App → App & Lang**.

## 2. Smart Shift Notifications (`notifications/`)
- Localized across English, Tanglish, and Hinglish via `SmartShiftNotificationEngine`.
- Default shift cadence (`12:00 PM`–`10:00 PM` or custom business hours, including cross-midnight shifts): pre-open, opening, 2-hour shift pulse (suppressed outside active hours), unsettled-order guard (every 60m only when open bills exist), pre-close, and day-end wrap.
- Uses `POST_NOTIFICATIONS` (runtime permission on Android 13+) and `RECEIVE_BOOT_COMPLETED` (`BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`) to reschedule alarms safely.
- Controlled inside `SmartAlertsSettingsCard`; disabling smart alerts cancels scheduling and suppresses notifications.

## 3. In-App APK Updates (`jebasagnel/kadaiorder-releases`)
- **Host & Config Safety**: `ReleaseSourceConfig` sanitizes placeholders and path injection, defaults cleanly to `jebasagnel/kadaiorder-releases`, and omits `Authorization` headers when `RELEASE_READ_TOKEN` is blank/placeholder. `GitHubHostValidator` allows only official GitHub HTTPS endpoints.
- **Parser Rules**: Prefers `release-manifest.json` and non-debug `.apk` assets; rejects drafts, prereleases, missing APKs, and untrusted hosts; falls back to `versionCode:` / `sha256:` lines in the release body (stripped from user-facing notes). HTTP 401/403/404/429 return explicit diagnostic errors rather than `"You're up to date"`.
- **6-Day Escalation & Billing Safety**: Days 0–5 show a snoozable grace dialog (24h cooldown) + daily localized reminder notification; Day 6+ triggers auto-download + Android PackageInstaller launch. `UpdateInterruptionPolicy` strictly defers dialogs and installer launches whenever cart editing, payment/UPI QR, bill settlement, or order dialogs are active.
- **Direct Install**: Downloads into `cacheDir/updates/`, verifies `PK\x03\x04` header + SHA-256, checks `REQUEST_INSTALL_PACKAGES`, and launches via `FileProvider` `content://` URI.
