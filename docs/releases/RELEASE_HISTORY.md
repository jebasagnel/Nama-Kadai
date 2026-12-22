# Release History & Artifact Ledger

Authoritative record of KadaiOrder releases with pre-release/post-release version transitions, APK integrity metadata, signing verification, and links to test-case traceability records. Detailed change notes live in root [`../../CHANGELOG.md`](../../CHANGELOG.md).

## Traceability Table

| Release Tag | Date (UTC) | Version Before → After | `versionCode` Before → After | Release Status | GitHub ID | APK Size (bytes) | APK SHA-256 | Signing Cert SHA-256 | Test Traceability |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **`v1.3.1`** | `2026-12-20` | `1.3.0` → **`1.3.1`** | `11` → **`12`** | **LIVE** (`/releases/latest`) | `489991009` | `5,492,686` | `9333bc94c98c4bb468cf1b79a8c6cc2c257b2c591306cdf156b0a6666e35ff98` | `9942a64a...a3d3464` | [`TRACEABILITY_LOG.md#v131`](../test-cases/TRACEABILITY_LOG.md#v131--versioncode-12) |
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
- Full signing certificate SHA-256 across `v1.2.7`, `v1.3.0`, and `v1.3.1`: `9942a64aebb5b2c70b47fc0a1c10bdb84f228e7237123fe3267f19411a3d3464` (guarantees zero-data-loss in-place updates).
- `applicationId` unchanged: `com.aistudio.kadaiorder.rkmpxq`.
- Room database version unchanged at `3` (`DESTRUCTIVE_MIGRATION_ENABLED = false`, additive `MIGRATION_1_2` & `MIGRATION_2_3`).
- `v1.3.1` published BuildConfig: `DEBUG = false`, `PREVIEW_SANDBOX_AUTH = false`, `RELEASE_PUBLISH_TOKEN` excluded via `secrets.ignoreList`.
- *(Note on `v1.3.1` embedded `RELEASE_READ_TOKEN`)*: Because `.env` dropped briefly during the release build timeout, `RELEASE_READ_TOKEN` in the built `v1.3.1` APK fell back to the placeholder string (cleanly stripped to `""` by `ReleaseSourceConfig.sanitizeField`). The public release repository returns HTTP 200 without auth, so in-app updates work normally. Rebuild with `.env` intact if the release repository is ever switched to private.
