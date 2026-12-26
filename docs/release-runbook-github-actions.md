# KadaiOrder GitHub Actions Release Runbook

KadaiOrder publishes direct APK updates to the public `jebasagnel/kadaiorder-releases` repository using a **zero-rotation `GITHUB_TOKEN` GitHub Actions workflow** (`.github/workflows/release.yml`). Long-lived GitHub PATs (`RELEASE_PUBLISH_TOKEN` and `RELEASE_READ_TOKEN`) are permanently retired from normal release operations.

---

## 1. Single-Flow Architecture

```text
Developer / Build Workspace
  └── Stages APK + release-manifest.json into `release-assets/` in `jebasagnel/kadaiorder-releases`
        │
        ▼  (workflow_dispatch on GitHub Actions)
.github/workflows/release.yml
  ├── Uses ephemeral `GITHUB_TOKEN` (`permissions: contents: write` on publish job only)
  ├── Verifies `sha256sum -c` against `expected_sha256` & validates `release-manifest.json`
  ├── Publishes release via `softprops/action-gh-release@v3`
  └── Verifies public GitHub release URL & both attached asset names
        │
        ▼  (unauthenticated HTTPS GET)
KadaiOrder Android App (`AppUpdateManager.kt`)
  └── Checks `/repos/jebasagnel/kadaiorder-releases/releases/latest` with NO `Authorization` header
  └── Downloads APK via `browser_download_url` and checks ZIP magic bytes + SHA-256
```

- **Publishing:** Authorized solely by GitHub Actions' ephemeral per-run `GITHUB_TOKEN` (`contents: write` scoped strictly to the `publish` job; top-level permissions are `contents: read`).
- **Phone update checks & downloads:** `app/build.gradle.kts` sets `BuildConfig.RELEASE_READ_TOKEN = ""` and ignores both `RELEASE_PUBLISH_TOKEN` and `RELEASE_READ_TOKEN` via `secrets.ignoreList`. Phones query public `jebasagnel/kadaiorder-releases` unauthenticated with zero `Authorization` headers.

---

## 2. Repository Staging Layout (`jebasagnel/kadaiorder-releases`)

Before dispatching `.github/workflows/release.yml`, place the verified release artifacts inside `release-assets/` in `jebasagnel/kadaiorder-releases`:

```text
jebasagnel/kadaiorder-releases/
├── .github/
│   └── workflows/
│       └── release.yml
└── release-assets/
    ├── kadaiorder-v1.4.2.apk
    └── release-manifest.json
```

**Matching workspace staging path in this project:**
- APK: `build/release-staging/kadaiorder-v1.4.2.apk`
- Manifest: `build/release-staging/release-manifest.json`

Verify local SHA-256 before copying into `jebasagnel/kadaiorder-releases/release-assets/`:

```bash
sha256sum build/release-staging/kadaiorder-v1.4.2.apk
```

For `v1.4.2` (`versionCode = 15`), expected SHA-256 is:
`4381989b008f15abc7f96f03cea3e0e3e66ab1b7b84a0548e78b3b43c278f472`

---

## 3. Running a Release (GitHub UI or `gh`)

1. Ensure `.github/workflows/release.yml`, `release-assets/kadaiorder-<tag>.apk`, and `release-assets/release-manifest.json` are committed to `jebasagnel/kadaiorder-releases`.
2. Open **Actions → Publish KadaiOrder Release → Run workflow** on `jebasagnel/kadaiorder-releases`:
   - **`tag`**: e.g., `v1.4.2`
   - **`expected_sha256`**: exact 64-character hex SHA-256 of `kadaiorder-v1.4.2.apk`
3. Wait for all steps to pass:
   - `Validate staged assets and APK SHA-256`: fails fast before publishing if files are missing, `release-manifest.json` is malformed or has a conflicting `sha256`, or `sha256sum -c` fails.
   - `Publish GitHub Release`: uploads both assets with `fail_on_unmatched_files: true` and `generate_release_notes: true`.
   - `Verify published release metadata & attached assets`: queries the public GitHub API (`unauthenticated`) and confirms both `kadaiorder-<tag>.apk` and `release-manifest.json` are attached.

---

## 4. Concurrency, Rerun Safety & Rollback

- **Concurrency protection:**
  `concurrency.group: release-${{ github.repository }}-${{ inputs.tag }}` with `cancel-in-progress: false` ensures two dispatches for the same tag run sequentially instead of racing or leaving partial assets.
- **Safe reruns:**
  `softprops/action-gh-release@v3` is idempotent for a given `tag_name`—re-running a workflow for the same tag updates the release and replaces matching assets atomically without creating duplicate releases.
- **Rollback procedure:**
  - **Preferred (forward-safe) rollback:** Trigger `.github/workflows/release.yml` with the last known-good APK built with a bumped `versionCode`, OR delete the broken GitHub Release tag (`vX.Y.Z`) and edit/mark the prior stable release (`v1.4.1`) as **Latest release** in GitHub Releases → Edit.
  - Because `AppUpdateRepository` verifies APK ZIP magic headers, `sha256`, and Android signing certificate continuity (`9942a64a...a3d3464`), broken uploads are rejected client-side before installation.

---

## 5. Checklist: When It Is Safe to Delete `RELEASE_PUBLISH_TOKEN` and `RELEASE_READ_TOKEN`

Complete every check below before deleting secrets from **AI Studio Secrets** and revoking PATs in **GitHub Settings → Developer settings → Personal access tokens**:

- [x] **In-app update audit confirmed unauthenticated (`v1.4.0+`)**: `app/build.gradle.kts` compiles `BuildConfig.RELEASE_READ_TOKEN = ""` and ignores both tokens in `secrets.ignoreList`; `AppUpdateManager.kt` omits the `Authorization` header when `token.isBlank()` and downloads via public `browser_download_url`.
- [x] **`.github/workflows/release.yml` created** using built-in `GITHUB_TOKEN` (`contents: write` job permission only, zero PATs).
- [ ] **First GitHub Actions release (`v1.4.2`) published & verified live** by running `.github/workflows/release.yml` on `jebasagnel/kadaiorder-releases` and confirming unauthenticated `/releases/latest` returns `kadaiorder-v1.4.2.apk` + `release-manifest.json`.
- [ ] **Verify any pre-`v1.4.0` client phones (if any remain in service):** Only `v1.4.0` (`versionCode = 13`) and newer are guaranteed tokenless in `BuildConfig`. Check installed shop phones are on `v1.4.0+` (or already ignoring the old revoked token) before deleting any legacy PAT if an older private-build client still had a valid token cached. *(If the old PAT is already expired/revoked with HTTP 401, revoking/deleting it causes zero extra breakage.)*
- [ ] **Delete `RELEASE_PUBLISH_TOKEN` and `RELEASE_READ_TOKEN`** from AI Studio **Secrets**, remove `.env` (or clear token lines locally), and revoke any leftover PATs in GitHub.
