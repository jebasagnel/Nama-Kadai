# Publishing In-App APK Updates (Isolated Release Repository)

KadaiOrder checks for new APK updates exclusively from an **isolated GitHub release repository** configured via AI Studio Secrets / `.env` (separate from your active development source repository).

## 1. One-Time Isolated Repository & Secrets Setup
1. Create a **separate GitHub repository** solely for signed APK releases (for example, `your-org/kadaiorder-releases`, private or public). **Never upload APKs to your active development source repo** if you want the binary distribution isolated.
2. If the release repository is **private**, create a GitHub **Fine-Grained Personal Access Token**:
   - **Repository access:** Only select repositories -> select **only** `kadaiorder-releases`.
   - **Permissions:** `Contents: Read-only` (and `Metadata: Read-only`). No write permissions, no access to any other repo.
3. Open **Secrets** in AI Studio (or local `.env`, gitignored) and set:
   - `RELEASE_REPO_OWNER=<github_owner_or_org>`
   - `RELEASE_REPO_NAME=<isolated_release_repo_name>`
   - `RELEASE_READ_TOKEN=<fine_grained_read_only_token>` *(leave blank only if the release repo is public)*

> If these values are left blank/unconfigured, the app remains safe and silently skips startup update checks without showing errors or blocking login/billing.

## 2. Building a Compatible Zero-Data-Loss APK
To ensure Android installs updates **on top of the existing app** without losing login session, offline Firestore cache, combos, dietary tags, or local backups:
1. Keep the exact same **`applicationId`** (`com.aistudio.kadaiorder.rkmpxq`).
2. Sign every release APK with the **exact same release keystore** used for the installed build.
3. Bump **`versionCode`** (must be strictly higher than the installed `versionCode`) and update **`versionName`** in `app/build.gradle.kts` (e.g. `versionCode = 4`, `versionName = "1.3.0"`).
4. Build the release APK (`./gradlew :app:assembleRelease`) and optionally compute its SHA-256 checksum (`sha256sum app-release.apk`).

## 3. Publishing a New Release on the Isolated Repo
1. Open `https://github.com/<RELEASE_REPO_OWNER>/<RELEASE_REPO_NAME>/releases/new`.
2. Set a tag (e.g., `v1.3.0` or `v1.3.0+4`) and **make sure "Set as the latest release" is checked** (do not mark as Draft or Pre-release).
3. Attach the signed **`.apk`** file (prefer filenames without `debug`, e.g., `kadaiorder-v1.3.0.apk`).
4. Provide version metadata using **either** option below:
   - **Option A (Recommended): Attach `release-manifest.json`** alongside the `.apk`:
     ```json
     {
       "latestVersionCode": 4,
       "latestVersionName": "1.3.0",
       "releaseNotes": "• Added faster receipt sharing\n• Bug fixes and stability improvements",
       "sha256": "<optional_64_char_hex_sha256>"
     }
     ```
   - **Option B: Put metadata directly in the Release Description**:
     ```text
     versionCode: 4
     sha256: <optional_64_char_hex_sha256>
     • Added faster receipt sharing
     • Bug fixes and stability improvements
     ```
     *(The `versionCode:` and `sha256:` lines are automatically stripped from the user-facing "What's new" notes.)*
5. Click **Publish release**.

## 4. End-to-End Behaviour in KadaiOrder
- **Silent startup check:** On session start (once per session, only when online), KadaiOrder checks `/repos/{owner}/{repo}/releases/latest` inside `try/catch` timeouts. Network errors or rate limits fail silently.
- **Manual check:** Staff can also check anytime under **Settings -> Shop Profile, Security & App -> Language & App** (or **About**) via **Check for Updates**.
- **In-app download & install:** Tapping **Install Update** streams the `.apk` directly into `cacheDir/updates/` (stripping `Authorization` headers across GitHub CDN redirects), verifies the APK header (`PK`) and optional SHA-256, checks `REQUEST_INSTALL_PACKAGES` (`canRequestPackageInstalls()`), guides the user to **Allow app installs** if not yet granted (and auto-resumes when they return), and hands a `FileProvider` `content://` URI straight to Android's package installer—with **no browser redirect**.
