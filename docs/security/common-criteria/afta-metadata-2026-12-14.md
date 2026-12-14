# Metadata audit completion and attribution

[Direct commit to work](https://github.com/PardasHealth/dhis2-core/commit/cf7b80c7cccf8524ed601115d96f3e7d72b623b5) · [paths, hashes, rerun and cases](evidence/afta-metadata-2026-12-14.json)

All listed criteria are HIGH and Partially Implemented. Approved metadata events require
both destinations. Generic audit configuration alone does not establish this event mapping.
In `org.hisp.dhis.security.MetadataChangeAudit`, register installs Hibernate post-commit
hooks for the selected mapped classes. onPostInsert, onPostUpdate and onPostDelete
and their CommitFailed variants call record. It excludes other entity types and records
only the metadata UID and type, without serializing the object.

| FAU_GEN.1.1 criterion | Hibernate target | Operations |
| --- | --- | --- |
| FAU_GEN.1.1-AC-046 | DataElement | create, update, delete |
| FAU_GEN.1.1-AC-047 | OrganisationUnit | create, update, delete |
| FAU_GEN.1.1-AC-048 | DataSet | create, update, delete |
| FAU_GEN.1.1-AC-049 | Program and ProgramStage | update |
| FAU_GEN.1.1-AC-050 | Indicator | create, update, delete |
| FAU_GEN.1.1-AC-051 | Dashboard | create, update, delete |
| FAU_GEN.1.1-AC-052 | ValidationRule | update |

FAU_GEN.1.2-AC-001 maps UTC occurredAt, eventId, operation, subjectUid and outcome
for this subset. A failed completion callback records COMMIT_NOT_CONFIRMED.
FAU_GEN.2.1-AC-001 records SYSTEM as recorder, separate from a thread principal UID
when available. Background identity can remain unresolved. The snapshot cannot prove
who initiated a job or establish final state across multiple changes.

MetadataChangeAuditTest.allowedActionsMatchBothDestinations checks callbacks, isolated
thread contexts, log capture and mock persistence. registersAllCompletionHooksOnce checks
registration with mock Hibernate groups. ignoresUnrelatedEntities checks scope. The
existing UserAccountStatusAuditTest ran alongside these cases. No migration or PR.
Existing dhis.conf audit.logger and audit.database switches apply. Native ORM completion,
non-ORM paths, real PostgreSQL delivery, full event attribution and [hosted CI](ci-2026-12-14.md)
remain open. Post-commit persistence failure can leave an incomplete audit trail.
