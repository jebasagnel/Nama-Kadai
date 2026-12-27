## KadaiOrder v1.4.2 (versionCode 15)

### What's New
- **Mid-Meal & Post-`SERVED` Add-Ons:** Adding items to an open dine-in/takeaway order or after a ticket was already marked `SERVED` cleanly reopens the Kitchen ticket (`NEW` / `PREPARING`) with localized `+N new` badges while keeping Kitchen history uncluttered once served.
- **Kitchen Order Notifications & Gentle Chime:** Kitchen devices receive notifications for incoming orders and add-ons (skipping startup/reinstall backlogs and self-echoes without double-chiming in foreground), backed by a soft bundled chime (`kitchen_soft_chime.wav`) and an Owner/Counter-only sound toggle synced via Firestore.
- **Minimal Kitchen Controls:** Added a minimal Light/Dark theme icon toggle and a per-device haptics toggle (defaulting OFF) to the Kitchen top bar, plus a cleaner stacked header for compact `360dp` phones without extra status cards.
- **Hard-QA Reliability Fixes:** Prevents race conditions when Counter re-adds an item marked out of stock, ensures resolving a table seat conflict still emits a Kitchen ticket, resets alert baselines cleanly on listener restarts, alerts for first-seen `rev >= 2` add-on tickets, clears stale `ACK` badges on `SERVED`, and aggregates duplicate line keys.

### Verification & Checksums
- **Version:** `1.4.2` (`versionCode`: `15`)
- **APK File:** `kadaiorder-v1.4.2.apk` (`5,707,666` bytes)
- **APK SHA-256:** `4381989b008f15abc7f96f03cea3e0e3e66ab1b7b84a0548e78b3b43c278f472`
- **Signing Certificate SHA-256:** `9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464`

latestVersionCode: 15
sha256: 4381989b008f15abc7f96f03cea3e0e3e66ab1b7b84a0548e78b3b43c278f472
