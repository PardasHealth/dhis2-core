# Aggregate audit readback · FAU_GEN.1.1

This extends the [stream milestone](afta-fau-local-2026-12-16.md) at
[58944525d3](https://github.com/PardasHealth/dhis2-core/commit/58944525d3107feea2b5a1aa57b314b145b49b3a).
GitHub reported no workflow runs for that SHA. No criterion is closed.

[Paths, hashes, cases and rerun command](evidence/afta-fau-paired-2026-12-16.json)
cover the producers below and the shared AggregateDataAudit.onActivity listener.
AuditLifecyclePostgresTest.aggregateActivityReachesBothSinksOnlyAfterCommit
replaces the original single STREAM_READ case. Each case uses an isolated audit
table, a Spring transaction, SecurityAuditPersistence and a file appender.

| HIGH criterion | Producer | Activity and expected outcome |
| --- | --- | --- |
| FAU_GEN.1.1-AC-040 | HibernateDataEntryStore.publishDeletion | SOFT_DELETE, COMMITTED, affected row count |
| FAU_GEN.1.1-AC-041 | HibernateDataExportStore.exportValue and auditReads | READ and STREAM_READ, OBSERVED, no total for streams |
| FAU_GEN.1.1-AC-042 | DefaultDataApprovalService.audit | APPROVE and ACCEPT, COMMITTED |
| FAU_GEN.1.1-AC-043 | DefaultDataApprovalService.audit | UNAPPROVE and UNACCEPT, COMMITTED |

The fixture publishes activities directly. It verifies rollback silence, absence
of early log output, exactly one committed row and matching file payload, actor,
time presence, event and record identifiers, operation, target and outcome.
It does not exercise the original producer transactions or prove clock accuracy,
actor provenance, deployed log collection, or an explicit rejection action.
The original [producer review](afta-aggregate-2026-12-14.md) remains applicable.

All 14 cases passed with no skips, errors or failures on 16 December 2026.
