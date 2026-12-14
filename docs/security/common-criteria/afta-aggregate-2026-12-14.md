# FAU_GEN.1.1 · aggregate operations

HIGH · [direct work commit](https://github.com/PardasHealth/dhis2-core/commit/7ecf336bd4ac8c6908819fc8783ddb2291e89525) · [paths, hashes, local cases and rerun](evidence/afta-aggregate-2026-12-14.json)

Approved aggregate actions require log and database records. Under `org.hisp.dhis`,
`datavalue.AggregateDataAudit.onActivity` listens for transaction commit and uses
SecurityAuditPersistence and the existing dhis.conf audit.logger and audit.database switches.
No migration or PR. Only actor and operation metadata, no keys, values or comments.

| Criterion | Producer | Boundary |
| --- | --- | --- |
| FAU_GEN.1.1-AC-038, FAU_GEN.1.1-AC-039 | datavalue.hibernate.HibernateDataEntryStore.upsertValues | Blocked. INSERT ON CONFLICT returns a combined affected count. Establish a concurrency-safe action signal before classifying individual writes. |
| FAU_GEN.1.1-AC-040 | datavalue.hibernate.HibernateDataEntryStore.deleteScope and upsertValues via publishDeletion | Partially Implemented. Counts rows affected by soft-delete SQL, including already deleted rows. |
| FAU_GEN.1.1-AC-041 | datavalue.hibernate.HibernateDataExportStore.exportValue | Partially Implemented. Successful single-value reads only. Streams, bulk access and missing actor evidence remain open. |
| FAU_GEN.1.1-AC-042 | dataapproval.DefaultDataApprovalService.audit | Partially Implemented. APPROVE and ACCEPT. No assumption that reversal is rejection. |
| FAU_GEN.1.1-AC-043 | dataapproval.DefaultDataApprovalService.audit | Partially Implemented. UNAPPROVE and UNACCEPT remain distinct. |

datavalue.AggregateDataAuditTest.recordsOnlyAffectedRows and recordsExactOperation
compare log and mock persistence, including destination switches. publishesOnlyOnCommit
uses Spring transaction synchronization to exercise commit and rollback. Real SQL producers,
actor attribution, native paired readback and [hosted CI](ci-2026-12-14.md) remain open.
