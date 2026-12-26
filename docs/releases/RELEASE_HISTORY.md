# Release History & Artifact Ledger

Authoritative record of KadaiOrder releases with pre-release/post-release version transitions, APK integrity metadata, signing verification, and links to test-case traceability records. Detailed change notes live in root [`../../CHANGELOG.md`](../../CHANGELOG.md).

## Traceability Table

| Release Tag | Date (UTC) | Version Before → After | `versionCode` Before → After | Release Status | GitHub ID | APK Size (bytes) | APK SHA-256 | Signing Cert SHA-256 | Test Traceability |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **`v1.4.2`** | `2026-12-25` | `1.4.1` → **`1.4.2`** | `14` → **`15`** | **UNPUBLISHED** (Pre-Release Verified) | — | — | — | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#v142`](../test-cases/TRACEABILITY_LOG.md#v142-versioncode--15) |
| **`v1.4.1`** | `2026-12-25` | `1.4.0` → **`1.4.1`** | `13` → **`14`** | **LIVE** (`/releases/latest`) | `497356121` | `5,656,530` | `5a7b39720465c49a714127a2e6cba7095b6454fdd4277510290b66216a183a8e` | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#v141`](../test-cases/TRACEABILITY_LOG.md#v141-versioncode--14) |
| **`v1.4.0`** | `2026-12-23` | `1.3.1` → **`1.4.0`** | `12` → **`13`** | Superseded by `v1.4.1` | `493297662` | `5,525,454` | `b2a00e4cbef35186ded95cea67fcbf783cd3428a2963e07b14305a44ee745d79` | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#v140`](../test-cases/TRACEABILITY_LOG.md#v140-versioncode--13) |
| **`v1.3.1`** | `2026-12-20` | `1.3.0` → **`1.3.1`** | `11` → **`12`** | Superseded by `v1.4.0` | `489991009` | `5,492,686` | `9333bc94c98c4bb468cf1b79a8c6cc2c257b2c591306cdf156b0a6666e35ff98` | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#v131`](../test-cases/TRACEABILITY_LOG.md#v131-versioncode--12) |
| **`v1.3.0`** | `2026-12-18` | `1.2.7` → **`1.3.0`** | `10` → **`11`** | Superseded by `v1.3.1` | `487808035` | `5,493,302` | `69f9428c991c3962498feebbd7ee9fec7509953dda5184ac415dbb082458dc33` | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#v130`](../test-cases/TRACEABILITY_LOG.md#v130--versioncode-11) |
| `v1.2.7` | `2026-12-15` | `1.2.6` → `1.2.7` | `9` → `10` | Superseded | *Prior release* | — | — | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.2.6` | `2026-12-14` | `1.2.5` → `1.2.6` | `8` → `9` | Superseded | *Prior release* | — | — | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.2.5` | `2026-12-14` | `1.2.4` → `1.2.5` | `7` → `8` | Superseded | *Prior release* | — | — | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.2.4` | `2026-12-14` | `1.2.3` → `1.2.4` | `6` → `7` | Superseded | *Prior release* | — | — | — | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.2.3` | `2026-12-14` | `1.2.2` → `1.2.3` | `5` → `6` | Superseded | *Prior release* | — | — | — | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.2.2` | `2026-12-14` | `1.2.1` → `1.2.2` | `4` → `5` | Superseded | *Prior release* | — | — | — | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.2.1` | `2026-12-13` | `1.2.0` → `1.2.1` | `3` → `4` | Superseded | *Prior release* | — | — | — | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.2.0` | `2026-12-11` | `1.1.0` → `1.2.0` | `2` → `3` | Superseded | *Prior release* | — | — | — | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.1.0` | `2026-12-11` | `1.0.0` → `1.1.0` | `1` → `2` | Superseded | *Prior release* | — | — | — | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |
| `v1.0.0` | Prior | Baseline → `1.0.0` | `0` → `1` | Baseline | *Initial* | — | — | — | [`TRACEABILITY_LOG.md#historical`](../test-cases/TRACEABILITY_LOG.md#historical-release-coverage-v100v127) |

## Key Release Compatibility Facts
- Full signing certificate SHA-256 across `v1.2.7`–`v1.4.0` (and `v1.4.1` debug builds): `9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464`. *(Release `signingConfig` in `app/build.gradle.kts` now points to external `KEYSTORE_PATH` / `my-upload-key.jks`, preserving user upload signing outside the container.)*
- `applicationId` unchanged: `com.aistudio.kadaiorder.rkmpxq`.
- Room database upgraded non-destructively to version `4` (`DESTRUCTIVE_MIGRATION_ENABLED = false`, additive `MIGRATION_1_2`, `MIGRATION_2_3`, and `MIGRATION_3_4` adding `kitchen_tickets` and `kitchen_deltas` for Kitchen Display Mode offline sync).
- `v1.4.1` Release `BuildConfig`: `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `VERSION_CODE = 14`, `VERSION_NAME = "1.4.1"`, `RELEASE_PUBLISH_TOKEN` absent, `RELEASE_READ_TOKEN = ""` (excluded via `secrets.ignoreList`).
- *(Prior remediation note)*: Initial `v1.4.0` APK (`4bc5a1ae...`) was replaced with token-free `b2a00e4c...`; remember to rotate old tokens if reusing the release repository.
