# Test Cases — 02: Guided Onboarding Setup

- **Related FRD:** [`../frd/02-guided-setup.md`](../frd/02-guided-setup.md)
- **Automated Coverage:** 1 Kotlin `@Test` method (`AuthAndSessionTest.kt` [1]) + 4 Manual Smoke Checks *(cross-ref: `QaRegressionSuiteTest.kt` allowlist onboarding in [`10-security-firestore-rules-and-navigation.md`](10-security-firestore-rules-and-navigation.md))*
- **Last Verified Run:** `2026-12-19 10:34 UTC` · Version `v1.3.0 (11)` → `v1.3.1 (12)` · **`PASS` (1/1)**

## Automated Test Cases

| TC ID | Scenario / Assertion | Type | Automated Test (`File` → `Method`) | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-SETUP-001` | Premature item-form validation errors stay hidden until field interaction or `attemptedSave` | Unit | `AuthAndSessionTest.kt` → `ITEM-FORM premature validation errors stay hidden until field interaction or attemptedSave` | `2026-12-19 10:34` | `v1.3.0 (11)` | `v1.3.1 (12)` | `PASS` | Shared by Guided Setup starter item dialog & Settings Menu |

## Manual Device Smoke Checks

| TC ID | Scenario / Expected Result | Type | Automated Ref | Date / Time (UTC) | Current Ver | Ver After Release | Status | Notes / Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `TC-SETUP-M01` | Brand-new allowlisted Google account enters `GuidedSetupScreen` automatically (`profile == null`) | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify with fresh test email |
| `TC-SETUP-M02` | Skip button (`setup_skip_button`) sets `setupCompleted = true` and opens Home cleanly | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
| `TC-SETUP-M03` | Setting PM/daytime cutoff displays inline warning and allows midnight reset before finishing | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
| `TC-SETUP-M04` | Creating starter category, item, and table persists under `/users/{uid}` and finishes onboarding | Manual | — | `2026-12-20 12:15` | `v1.3.0 (11)` | `v1.3.1 (12)` | `MANUAL-REQUIRED` | Verify on physical device |
