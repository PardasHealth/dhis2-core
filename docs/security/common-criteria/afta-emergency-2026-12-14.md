# Emergency access grant records

FAU_GEN.1.1-AC-035, FAU_GEN.1.2-AC-002 and FAU_GEN.2.1-AC-002 remain **Partially Implemented**.
[Implementation 0587705fac](https://github.com/PardasHealth/dhis2-core/commit/0587705facc5706674fb7998a91807f5f290ca27) on work. Direct push, no PR.

Under `dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/` in package
`org.hisp.dhis.tracker.acl`, DefaultTrackerOwnershipManager.java method
`grantTemporaryOwnership` publishes TrackerOwnershipTransferEvent.java after the
temporary grant and cache invalidation. The four-argument constructor excludes the
free-text reason. TrackerOwnershipTransferAuditListener.java methods
`onApplicationEvent` and `record` distinguish AE-035 from AE-036. The collector
reports enclosing transaction outcome, UTC time and native actor UID when available.
The system recorder does not prove initiator identity.

Enable both audit.logger and audit.database in dhis.conf. See
`dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/ConfigurationKey.java`.
Legacy per-type history remains independent. No new migration.
Under the corresponding src/test/java package, DefaultTrackerOwnershipManagerTest.java
method `shouldNotLogProgramOwnershipChangeWhenTrackedEntityTypeAuditDisabled`
checks publication with legacy logging off. TrackerOwnershipTransferAuditTest.java
method `emergencyGrantRecordsCallerAndCompletionInBothSinks` checks matching log and
mock persistence for commit and rollback. [30 passing cases](evidence/afta-emergency-2026-12-14.json)
include existing permanent-transfer tests. Subsequent [PostgreSQL and log-file verification](evidence/afta-review-2026-12-14.json)
at [64126de4b8](https://github.com/PardasHealth/dhis2-core/commit/64126de4b82a56937f08c8cdd4d414188a87142b) exercised real emergency grants.
In `dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/tracker/ownership/TrackerOwnershipTransferManagerTest.java`,
`explicitTransferHasMatchingCanonicalRecordsAndSqlState` checks matching log and database
records, entity and actor UIDs, private reason exclusion and unchanged permanent ownership
for both temporary-grant commit and rollback. Recovery and deployed settings remain open. A failed observer
can leave a diagnostic only. CI is tracked on the delivery SHA.
