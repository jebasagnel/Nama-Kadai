# Publishing In-App APK Updates (Isolated Release Repository)

KadaiOrder checks for new APK updates exclusively from an **isolated GitHub release repository** configured via AI Studio Secrets / `.env` (separate from your active development source repository).

## 1. One-Time Isolated Repository & Secrets Setup
1. Create a **separate GitHub repository** solely for signed APK releases (for example, `jebasagnel/kadaiorder-releases`, private or public). **Never upload APKs to your active development source repo** if you want the binary distribution isolated.
2. If the release repository is **private**, create a GitHub **Fine-Grained Personal Access Token**:
   - **Repository access:** Only select repositories → select **only** `kadaiorder-releases`.
   - **Permissions:** `Contents: Read-only` (and `Metadata: Read-only`) for `RELEASE_READ_TOKEN`; `Contents: Read and write` for `RELEASE_PUBLISH_TOKEN` (used only by `scripts/publish_release.py`, excluded from APK `BuildConfig`).
3. Open **Secrets** in AI Studio (or local `.env`, gitignored) and set:
   - `RELEASE_REPO_OWNER=<github_owner_or_org>`
   - `RELEASE_REPO_NAME=<isolated_release_repo_name>`
   - `RELEASE_READ_TOKEN=<fine_grained_read_only_token>` *(leave blank only if the release repo is public)*
   - `RELEASE_PUBLISH_TOKEN=<fine_grained_publish_token>` *(excluded via `secrets.ignoreList`)*

> **Token Expiry Reminder (Verified `2026-12-20`):** Both `RELEASE_READ_TOKEN` and `RELEASE_PUBLISH_TOKEN` are valid and expire **`2027-03-15 05:08:27 UTC`**. Rotate them in GitHub & AI Studio Secrets before that date.

## 2. Building a Compatible Zero-Data-Loss APK
To ensure Android installs updates **on top of the existing app** without losing login session, offline Firestore cache, combos, dietary tags, or local backups:
1. Keep the exact same **`applicationId`** (`com.aistudio.kadaiorder.rkmpxq`).
2. Sign every release APK with the **exact same signing certificate** used for installed builds (`v1.2.7`, `v1.3.0`, `v1.3.1` — SHA-256 `99:42:A6:4A:EB:B5:B2:C7:0B:47:FC:0A:1C:10:BD:B8:4F:22:8E:72:37:12:3F:E3:26:7F:19:41:1A:3D:34:64`, verified via `apksigner verify --print-certs`).
3. Bump **`versionCode`** (strictly higher than installed) and update **`versionName`** in `app/build.gradle.kts` (current live: `versionCode = 12`, `versionName = "1.3.1"`).
4. Verify release `BuildConfig.java` contains `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, and zero `RELEASE_PUBLISH_TOKEN`.
5. Build the release APK (`./gradlew :app:assembleRelease`) and compute its SHA-256 checksum (`sha256sum app-release.apk`).
   - *Note on headless build output:* Upgraded KSP to `2.3.6` (`gradle/libs.versions.toml`) to resolve the `2.3.5` headless `AWT-EventQueue-0` `NullPointerException` (`BinaryFileTypeDecompilers`, Google KSP Issue #2763).
   - *Note on AI Studio build timeouts:* Long release builds can temporarily clear `.env` if the exec stream times out. Run `scripts/publish_release.py` in a separate short step once the APK is staged so `.env` is always present.

## 3. Publishing a New Release on the Isolated Repo
### Automated (Recommended): `scripts/publish_release.py`
Stage the signed APK and `build/release-staging/release-manifest.json`, and run:
```bash
python3 scripts/publish_release.py \
  --apk build/release-staging/kadaiorder-v1.3.1.apk \
  --manifest build/release-staging/release-manifest.json
```
The script computes and writes the APK's 64-character hex `sha256` into `release-manifest.json`, creates or updates the GitHub release (`make_latest = true`, `draft = false`, `prerelease = false`), replaces matching APK/manifest assets, and verifies `/releases/latest`.

### Manual GitHub Web Upload
1. Open `https://github.com/<RELEASE_REPO_OWNER>/<RELEASE_REPO_NAME>/releases/new`.
2. Set a tag (e.g., `v1.3.1`) and check **"Set as the latest release"** (not Draft or Pre-release).
3. Attach the signed **`.apk`** file (prefer filenames without `debug`, e.g., `kadaiorder-v1.3.1.apk`).
4. Attach **`release-manifest.json`**:
   ```json
   {
     "latestVersionCode": 12,
     "latestVersionName": "1.3.1",
     "releaseNotes": "• Fixed widget picker previews and Quick Bill label\n• Refined floating bottom navigation bar",
     "sha256": "9333bc94c98c4bb468cf1b79a8c6cc2c257b2c591306cdf156b0a6666e35ff98"
   }
   ```
   *(Or include `latestVersionCode:` and `sha256:` lines inside the Release Description; they are stripped from user-facing notes.)*
5. Click **Publish release** and verify unauthenticated `GET /repos/<owner>/<repo>/releases/latest` (retry with `Cache-Control: no-cache` if CDN momentarily caches the prior tag).

## 4. End-to-End Behaviour in KadaiOrder
- **Silent startup check & fallback defaults:** Checks `/repos/{owner}/{repo}/releases/latest` once per session when online (defaulting to `jebasagnel/kadaiorder-releases` if env vars are unset; omits `Authorization` header cleanly when `RELEASE_READ_TOKEN` is blank/placeholder on public repos). HTTP 401/403/404/429 return explicit diagnostic messages instead of reporting `"You're up to date"`.
- **6-day grace escalation & billing safety:** Days 0–5 show an in-app grace dialog (**Update Now** / **Remind Me Later**) and send a daily localized reminder notification (EN / Tanglish / Hinglish). Day 6+ triggers automatic background APK download when online and opens Android's PackageInstaller (deferred whenever billing, cart editing, or UPI QR settlement is active).
- **Manual check:** **Settings → Shop Profile, Security & App → App & Lang → Check for Updates** (`AppUpdatesSettingsCard`).
- **Direct APK install:** Streams into `cacheDir/updates/` (stripping `Authorization` across GitHub CDN redirects), verifies `PK\x03\x04` header and SHA-256, checks `REQUEST_INSTALL_PACKAGES`, and launches Android's package installer via `FileProvider` `content://` URI with **no browser redirect**.

## 5. Related Docs
- [`VERSIONING.md`](VERSIONING.md) — Semantic Versioning & release checklist
- [`RELEASE_HISTORY.md`](RELEASE_HISTORY.md) — Published release artifacts & verification history
- [`../test-cases/09-widgets-alerts-and-updates.md`](../test-cases/09-widgets-alerts-and-updates.md) — In-App Updater test cases
