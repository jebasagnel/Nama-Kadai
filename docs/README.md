# KadaiOrder — Documentation Hub

Central index for all KadaiOrder technical, product, release, security, and test-case documentation.

- **App Name:** `KadaiOrder` (`com.aistudio.kadaiorder.rkmpxq`)
- **Current QA-Verified App Version:** **`v1.4.1`** (`versionCode = 14`, `firestore.rules` deployed `2026-12-25`; latest public APK on `jebasagnel/kadaiorder-releases`: `v1.4.0`, Release ID `493297662`)
- **Last Documentation Audit:** `2026-12-25`
- **Root Changelog:** [`../CHANGELOG.md`](../CHANGELOG.md)

## Folder Structure

```text
docs/
├── README.md                              # This master hub & navigation index
├── architecture/
│   └── srs.md                             # Full Software Requirements Specification (SRS)
├── brd/                                   # Business Requirements Document (BRD)
│   └── brd.md                             # Full BRD (initial project plan → v1.4.0) & governance
├── frd/                                   # Page-wise Functional Requirements Documents
│   ├── README.md
│   ├── 01-auth-and-unlock.md
│   ├── 02-guided-setup.md
│   ├── 03-home-dashboard.md
│   ├── 04-new-order-and-menu.md
│   ├── 05-orders-and-link-seats.md
│   ├── 06-payment-and-billing.md
│   ├── 07-sales-analytics.md
│   ├── 08-settings-and-tables.md
│   └── 09-widgets-alerts-and-updates.md
├── releases/                              # Versioning, release guide & artifact ledger
│   ├── VERSIONING.md
│   ├── RELEASING_UPDATES.md
│   └── RELEASE_HISTORY.md
├── security/                              # Security review & credential/key validity audit
│   └── security-review.md
└── test-cases/                            # Page-wise test cases & release traceability log
    ├── README.md
    ├── TRACEABILITY_LOG.md
    ├── 01-auth-and-unlock.md
    ├── 02-guided-setup.md
    ├── 03-home-dashboard.md
    ├── 04-new-order-and-menu.md
    ├── 05-orders-and-link-seats.md
    ├── 06-payment-billing-and-sync.md
    ├── 07-sales-analytics.md
    ├── 08-settings-menu-and-tables.md
    ├── 09-widgets-alerts-and-updates.md
    └── 10-security-firestore-rules-and-navigation.md
```

## Quick Navigation

| Area | Document | Description |
| --- | --- | --- |
| Business Requirements (BRD) | [`brd/brd.md`](brd/brd.md) | Executive vision, personas, evolution from initial plan → `v1.4.1`, BR matrix & living-doc governance |
| Architecture & SRS | [`architecture/srs.md`](architecture/srs.md) | Complete app spec, theme tokens, Firestore schema (`ShopKdsPolicy`, `ShopDeviceBinding`, `tickets`), Room v4, dependencies & build commands |
| Page-Wise FRDs | [`frd/README.md`](frd/README.md) | Detailed functional specs for screens `01`–`09` (including KDS, Widgets, Alerts & Updates) |
| Test Cases & Traceability | [`test-cases/README.md`](test-cases/README.md) | All 173 Kotlin `@Test` methods across 25 suites, 12 Firestore rules tests & manual smoke cases mapped by page |
| Release Traceability Log | [`test-cases/TRACEABILITY_LOG.md`](test-cases/TRACEABILITY_LOG.md) | Date/time, version before → after, test results & release status ledger |
| Versioning Policy | [`releases/VERSIONING.md`](releases/VERSIONING.md) | SemVer rules, release checklist & Git branch workflow |
| Publishing Guide | [`releases/RELEASING_UPDATES.md`](releases/RELEASING_UPDATES.md) | Automated `publish_release.py` flow, token expiry reminders & update escalation |
| Release History | [`releases/RELEASE_HISTORY.md`](releases/RELEASE_HISTORY.md) | Artifact sizes, SHA-256 checksums, signing cert fingerprints & GitHub release IDs |
| Security & Key Audit | [`security/security-review.md`](security/security-review.md) | Secrets, `.env`/Firebase/keystore audit, `AuthGateway` lockdown, KDS device-binding reinstall protection & [`../walkthrough.md`](../walkthrough.md) |
| Change History | [`../CHANGELOG.md`](../CHANGELOG.md) | Detailed per-version changelog (`v1.0.0` → `v1.4.1`) |

## Documentation Maintenance Rule (Every Chat, Process, Feature & Release)
Whenever a **new process, feature, bug fix, architectural change, or release** occurs in any chat session:
1. Update [`brd/brd.md`](brd/brd.md) if business goals, operating modes, user journeys, release ledger, or governance rules change.
2. Update the affected **FRD** in [`frd/`](frd/README.md) and [`architecture/srs.md`](architecture/srs.md) if screen behavior, schema, or architecture changed.
3. Record every applicable automated and manual test case in the matching page-wise file inside [`test-cases/`](test-cases/README.md), including **Date/Time**, **Current Version**, **Version After Release**, **TC ID**, **Test Method/File**, **Status**, and **Evidence/Notes**.
4. Append a release/verification entry to [`test-cases/TRACEABILITY_LOG.md`](test-cases/TRACEABILITY_LOG.md).
5. Update [`../CHANGELOG.md`](../CHANGELOG.md), [`releases/VERSIONING.md`](releases/VERSIONING.md), and [`releases/RELEASE_HISTORY.md`](releases/RELEASE_HISTORY.md) (and [`security/security-review.md`](security/security-review.md) if keys, auth, rules, or dependencies changed).
