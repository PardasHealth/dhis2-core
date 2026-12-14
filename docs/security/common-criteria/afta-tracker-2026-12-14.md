# FAU_GEN.1.1 tracker access

[Direct work commit](https://github.com/PardasHealth/dhis2-core/commit/c8b4d88ffe) · [Commands, source paths, hashes and test cases](evidence/afta-tracker-2026-12-14.json)

In package `org.hisp.dhis.tracker.audit`, `DefaultTrackedEntityAuditService.addTrackedEntityAudit`
calls `TrackerAccessAudit.record` before per-type history filtering. The approved events require
matching log and audit database records. All three are HIGH and Partially Implemented.

| Criterion | Observation | Remaining risk |
| --- | --- | --- |
| FAU_GEN.1.1-AC-027 | DELETE request | Later mutation can fail. Confirm committed deletion independently. |
| FAU_GEN.1.1-AC-028 | READ batch | Verify caller coverage and actual delivery. |
| FAU_GEN.1.1-AC-029 | SEARCH page including zero results | Check all search entry points and pagination. |

Existing dhis.conf audit.logger and audit.database switches apply independently.
No migration change. SecurityAuditPersistence uses the existing audit table.
TrackerAccessAuditTest covers switches and failures. DefaultTrackedEntityAuditServiceTest.trackerAccessMatchesDatabaseAndLogWithoutPatientData
checks matching records without patient identifiers. The four suites passed locally
(10 unit and 5 integration tests). No PR. [Hosted CI remains blocked](ci-2026-12-14.md).
