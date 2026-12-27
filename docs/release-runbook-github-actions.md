# KadaiOrder GitHub Actions Release Plan & Runbook

KadaiOrder uses two GitHub Actions workflows so `v1.4.2` transitions cleanly without touching app code and `v1.4.3+` builds, signs, and publishes automatically from source to `jebasagnel/kadaiorder-releases`:

1. **`v1.4.2` (Transition Release — Unchanged `.github/workflows/release.yml`):** Manually triggered (`workflow_dispatch`) inside `jebasagnel/kadaiorder-releases` using ephemeral `GITHUB_TOKEN` (`contents: write`) to publish staged `release-assets/kadaiorder-v1.4.2.apk` and `release-manifest.json`.
2. **`v1.4.3+` (Automated Source-to-Releases CI/CD — `.github/workflows/release-build-sign.yml`):** Runs in the Android source repository on `workflow_dispatch` (`tag`, `version_code`, `notes`) or `v*` tag push (excluding `v1.4.2`), builds `:app:assembleRelease`, signs with the direct-install keystore (`debug.keystore` / `androiddebugkey`), verifies cert continuity, generates `kadaiorder-<tag>.apk.sha256` and `release-manifest.json`, and publishes directly to `jebasagnel/kadaiorder-releases` using `secrets.RELEASES_REPO_TOKEN`.

---

## 1. Architecture Overview (`v1.4.2` vs `v1.4.3+`)

| Track | Workflow File | Trigger | Publishes To | Publish Auth |
|---|---|---|---|---|
| **`v1.4.2`** *(unchanged)* | `.github/workflows/release.yml` | `workflow_dispatch` | Same repo (`jebasagnel/kadaiorder-releases`) | `GITHUB_TOKEN` (`contents: write`) |
| **`v1.4.3+`** *(automated)* | `.github/workflows/release-build-sign.yml` | `workflow_dispatch` (`tag`, `version_code`, `notes`) or `push: tags: ['v*', '!v1.4.2']` | `jebasagnel/kadaiorder-releases` | `secrets.RELEASES_REPO_TOKEN` |
| **Phone Updates** | `AppUpdateManager.kt` | App startup / manual Settings check | Public `jebasagnel/kadaiorder-releases` | **Unauthenticated** (`RELEASE_READ_TOKEN = ""`) |

---

## 2. Required GitHub Actions Secrets (`v1.4.3+` Source Repository)

Add these **Repository secrets** under **GitHub → Settings → Secrets and variables → Actions → Repository secrets** in the Android source repository running `.github/workflows/release-build-sign.yml`:

| Secret / Variable | Type | Required | Value / Purpose |
|---|---|---|---|
| `ANDROID_KEYSTORE_BASE64` | **Secret** | Yes | Exact single-line Base64 string of `debug.keystore` (from `debug.keystore.base64`), matching cert SHA-256 `9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464`. |
| `ANDROID_KEYSTORE_PASSWORD` | **Secret** | Yes | `android` (matching `debug.keystore`). |
| `ANDROID_KEY_ALIAS` | **Secret** | Yes | `androiddebugkey` (matching `debug.keystore`). |
| `ANDROID_KEY_PASSWORD` | **Secret** | Yes | `android` (matching `debug.keystore`). |
| `RELEASES_REPO_TOKEN` | **Secret** | Yes | Fine-grained PAT scoped strictly to `jebasagnel/kadaiorder-releases` with `Contents: Read and write` for cross-repo release publishing from the source repo. *(Used only in CI on `ubuntu-latest`, never embedded in APK `BuildConfig` or `.env`.)* |
| `EXPECTED_RELEASE_CERT_SHA256` | **Variable** | Optional | Defaults to `9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464`. Override only if intentionally rotating the APK signing certificate. |

- **Keystore hygiene:** `ANDROID_KEYSTORE_BASE64` is decoded strictly to `$RUNNER_TEMP/release-signing.jks` (`chmod 600`) with `set +x` and deleted in `Cleanup temporary keystore` (`if: always()`).

---

## 3. Automated `v1.4.3+` Build, Manifest & Cross-Repo Publish Pipeline

1. **Input & tag validation:** Resolves tag from `inputs.tag` (`workflow_dispatch`) or `github.ref_name` (`v*` tag push), rejects `v1.4.2`, checks semver format, validates optional `version_code`, and verifies `RELEASES_REPO_TOKEN` and all 4 `ANDROID_*` signing secrets before launching Gradle.
2. **Pre-build signing-key mismatch check:** Runs `keytool -list -v` on `ANDROID_KEY_ALIAS` and aborts before compiling if its SHA-256 differs from `EXPECTED_RELEASE_CERT_SHA256` (`9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464`).
3. **Gradle Release Build (`:app:assembleRelease`):** Builds R8-minified/shrunk release APK on JDK 21 + Android SDK with injected signing properties (`PREVIEW_SANDBOX_AUTH = false`, `DEBUG = false`, `RELEASE_READ_TOKEN = ""`).
4. **Post-build signature check, checksum & manifest:**
   - Runs `apksigner verify --print-certs` on `app-release.apk` and confirms cert SHA-256 continuity.
   - Enforces `versionName` / tag parity (and optional `inputs.version_code` parity) against `output-metadata.json`.
   - Stages `dist/kadaiorder-<tag>.apk`, writes + verifies `dist/kadaiorder-<tag>.apk.sha256` (`sha256sum -c`), and writes `dist/release-manifest.json` and `dist/release-body.md` (using `inputs.notes` when supplied, or tag/git commit notes).
5. **Cross-repo publish to `jebasagnel/kadaiorder-releases`:** Runs `softprops/action-gh-release@v3` with `repository: jebasagnel/kadaiorder-releases` and `token: ${{ secrets.RELEASES_REPO_TOKEN }}`, attaching `kadaiorder-<tag>.apk`, `kadaiorder-<tag>.apk.sha256`, and `release-manifest.json`.
6. **Post-publish verification:** Queries `https://api.github.com/repos/jebasagnel/kadaiorder-releases/releases/tags/<tag>` and asserts all 3 release assets are attached.

---

## 4. `v1.4.2` Staged Upload Steps (Unchanged `.github/workflows/release.yml`)

1. Place `github-release-v1.4.2-bundle/kadaiorder-v1.4.2.apk` (SHA-256 `4381989b008f15abc7f96f03cea3e0e3e66ab1b7b84a0548e78b3b43c278f472`) and `release-manifest.json` under `release-assets/` in `jebasagnel/kadaiorder-releases`.
2. Dispatch **Actions → Publish KadaiOrder Release → Run workflow** with `tag=v1.4.2` and `expected_sha256=4381989b008f15abc7f96f03cea3e0e3e66ab1b7b84a0548e78b3b43c278f472` (or attach directly in GitHub Releases UI).

---

## 5. Checklist: Cutting Over From AI Studio Local PAT Publishing

- [x] **In-app update audit confirmed unauthenticated (`v1.4.0+`)**: `BuildConfig.RELEASE_READ_TOKEN = ""` and `AppUpdateManager.kt` sends zero `Authorization` headers.
- [x] **Workflows configured**: `.github/workflows/release.yml` (`v1.4.2` unchanged) and `.github/workflows/release-build-sign.yml` (`v1.4.3+` automated build, sign, manifest + sha256, cross-repo publish via `secrets.RELEASES_REPO_TOKEN`).
- [ ] **Publish `v1.4.2`** once using `github-release-v1.4.2-bundle/`.
- [ ] **Add the 5 GitHub Actions secrets** (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, `RELEASES_REPO_TOKEN`) in the source repo.
- [ ] **Delete `RELEASE_PUBLISH_TOKEN` and `RELEASE_READ_TOKEN`** from AI Studio Secrets / `.env` once all active shop phones are on `v1.4.0+`.
