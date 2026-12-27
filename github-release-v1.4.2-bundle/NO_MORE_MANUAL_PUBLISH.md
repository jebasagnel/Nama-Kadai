# KadaiOrder CI/CD Cutover Checklist (No More Manual Publishing)

Follow these 4 steps once to publish **v1.4.2 (`versionCode = 15`)** and switch future releases (`v1.4.3+`) permanently to automated GitHub Actions builds publishing into `jebasagnel/kadaiorder-releases`.

---

## Step 1 — One-Time Publish for `v1.4.2`
Pick **either** option:

- **Option A (Fastest — GitHub Web UI):**
  1. Open `https://github.com/jebasagnel/kadaiorder-releases/releases/new`.
  2. Set **Tag** to `v1.4.2` and **Release title** to `KadaiOrder v1.4.2`.
  3. Paste `RELEASE_NOTES_v1.4.2.md` into **Describe this release**.
  4. Attach `kadaiorder-v1.4.2.apk` and `release-manifest.json` from this bundle (if `kadaiorder-v1.4.2.apk` is omitted in a text-only ZIP export, copy the exact binary from `build/release-staging/kadaiorder-v1.4.2.apk` and verify against `kadaiorder-v1.4.2.apk.sha256`).
  5. Check **Set as the latest release** and click **Publish release**.

- **Option B (GitHub Actions via `workflows/release.yml`):**
  1. Commit `workflows/release.yml` as `.github/workflows/release.yml` and place `kadaiorder-v1.4.2.apk` + `release-manifest.json` under `release-assets/` in `jebasagnel/kadaiorder-releases`.
  2. Run **Actions → Publish KadaiOrder Release → Run workflow** with `tag=v1.4.2` and `expected_sha256=4381989b008f15abc7f96f03cea3e0e3e66ab1b7b84a0548e78b3b43c278f472`.

Verify `https://api.github.com/repos/jebasagnel/kadaiorder-releases/releases/latest` shows `tag_name: "v1.4.2"` and both attached assets.

---

## Step 2 — Delete Old AI Studio PAT Secrets
`v1.4.0+` phone updates are completely unauthenticated (`BuildConfig.RELEASE_READ_TOKEN = ""`):
1. Confirm shop devices are running `v1.4.0` (`versionCode = 13`) or newer.
2. Delete **`RELEASE_PUBLISH_TOKEN`** and **`RELEASE_READ_TOKEN`** from **AI Studio Secrets** (and clear local `.env` token lines if present).
3. Revoke all old fine-grained PATs in **GitHub → Settings → Developer settings → Personal access tokens**.

---

## Step 3 — Add GitHub Actions Secrets (`v1.4.3+`)
In the Android source repository running `.github/workflows/release-build-sign.yml` → **Settings → Secrets and variables → Actions → Repository secrets**, add:

1. `ANDROID_KEYSTORE_BASE64` — single-line Base64 text from `debug.keystore.base64` (cert SHA-256 `9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464`).
2. `ANDROID_KEYSTORE_PASSWORD` — `android`
3. `ANDROID_KEY_ALIAS` — `androiddebugkey`
4. `ANDROID_KEY_PASSWORD` — `android`
5. `RELEASES_REPO_TOKEN` — fine-grained PAT scoped strictly to `jebasagnel/kadaiorder-releases` (`Contents: Read and write`) so `.github/workflows/release-build-sign.yml` can publish releases directly into `jebasagnel/kadaiorder-releases`.

Commit `workflows/release-build-sign.yml` as `.github/workflows/release-build-sign.yml` in the source repository.

---

## Step 4 — Future Releases (`v1.4.3+`): Tag Push or `workflow_dispatch`
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts` (plus docs/changelog) and commit.
2. Either push a semver tag (`git tag -a v1.4.3 -m "KadaiOrder v1.4.3" && git push origin v1.4.3`) or run **Actions → Build, Sign & Publish KadaiOrder Release (v1.4.3+) → Run workflow** with `tag`, optional `version_code`, and optional `notes`.
3. GitHub Actions validates the signing certificate, builds `:app:assembleRelease`, verifies `apksigner` cert continuity, generates `kadaiorder-<tag>.apk.sha256` + `release-manifest.json`, and publishes directly to `jebasagnel/kadaiorder-releases` with **zero manual APK uploads**.
