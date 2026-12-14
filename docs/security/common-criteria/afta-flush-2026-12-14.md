# FAU_GEN.1.1 committed tracker writes

[Direct commit to work](https://github.com/PardasHealth/dhis2-core/commit/6baf023adea8f5f3f284055c59c87fd14b967670) · [Repository paths, commands, test cases and hashes](evidence/afta-flush-2026-12-14.json)

All rows are HIGH and Partially Implemented. Approved audit events require matching
log and database records. Import statistics can include work discarded after staging.
For creates and updates, the security record therefore counts entries in successfully
flushed JDBC batches. A count describes batch operations, not distinct patients or the
number of affected SQL rows.

| Criteria | Trigger | Evidence boundary |
| --- | --- | --- |
| FAU_GEN.1.1-AC-025, FAU_GEN.1.1-AC-026 | Tracked entity CREATE, UPDATE | Real imports of one_te.json followed by one_te_with_one_attribute.json |
| FAU_GEN.1.1-AC-027 | Tracked entity DELETE | Report after transaction commit, distinct from [request observation](afta-tracker-2026-12-14.md) |
| FAU_GEN.1.1-AC-030 | Attribute CREATE, UPDATE, DELETE | Real addition on entity update. Replacement and removal still need live triggers. |
| FAU_GEN.1.1-AC-031, FAU_GEN.1.1-AC-032 | Enrollment CREATE, UPDATE, DELETE | Simulated counts in real transactions |
| FAU_GEN.1.1-AC-033, FAU_GEN.1.1-AC-034 | Event CREATE, UPDATE, DELETE | Simulated counts in real transactions |

Under `org.hisp.dhis.tracker.imports.bundle.persister`, `EntityWriteBatch.flush` counts
staged entries after writers return. `AbstractTrackerPersister.persist` returns the
counts in `TrackerPersister.PersistResult`. In the parent package,
`DefaultTrackerBundleService.commit` calls `org.hisp.dhis.tracker.audit.TrackerAccessAudit.recordWrites`.
The service's `delete` calls `recordDeletions` using the existing deletion report.
Both defer output to `afterCommit` with primitive counts and actor metadata.
No new migration. The existing dhis.conf switches audit.logger and audit.database
apply independently. A sink failure after commit can still leave incomplete evidence.

In `org.hisp.dhis.tracker.audit`, `DefaultTrackedEntityAuditServiceTest.trackerAccessMatchesDatabaseAndLogWithoutPatientData`
checks rollback, ignored counts, matching UID, event code, actor and payload, and exclusion of fixture identifiers and values.
The first trial combined UID and code filters, which match either condition. Final assertions
look up UID alone and check code independently. See the linked report for regression results.
Real deletion, enrollment and event endpoint verification, additional import paths,
production collection and [hosted CI](ci-2026-12-14.md) remain open. No PR.
