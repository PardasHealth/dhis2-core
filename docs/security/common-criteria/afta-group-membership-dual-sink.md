# SQL group-membership records in both required sinks

Updated: **7 December 2026**. Tests completed: **6 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-022, group-membership SQL subset. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent work adds [existing role-set delta collection](afta-role-assignment-dual-sink.md). The scope and test results below describe the SQL group-membership fix; its role-assignment limitation is historical, with the remaining role paths detailed in the later trace.

Subsequent [bulk user-group deletion collection](afta-bulk-group-membership-dual-sink.md) addresses the removeAllMemberships path and its user-deletion handler. The single-pair results below retain their original scope; other assignment/cascade paths remain open.

## Positive pair changes and scope

`HibernateUserGroupStore.addMember/removeMember` bypass Hibernate collection events with UID-based SQL. These methods now stage an immutable event only when the statement reports a positive affected-row count. Duplicate adds, absent removals and missing pair rows remain no-ops without an assignment-change record. Existing SQL and boolean return behavior are retained.

Staging precedes the existing cache eviction and last-updated metadata work. If that later work throws, the already observed SQL statement remains available to the completion observer. This does not claim that a nontransactional statement can be undone or that every cache update succeeded.

`GroupMembershipMutationEvent` contains one user UID, one group UID, the existing lastUpdatedBy caller UID, ADD_MEMBER/REMOVE_MEMBER and affected-row count. No user/group object, name, credential, profile or full member list is retained or serialized. SYSTEM, `initiatorVerified=false` and the explicit argument source distinguish contextual attribution from independent authentication proof.

`GroupMembershipMutationAuditListener` synchronously observes the enclosing Spring transaction and writes `SECURITY_AUDIT_RECORD <JSON>` plus identical audit-database JSON under existing global sink switches. COMMITTED, ROLLED_BACK and COMPLETION_UNKNOWN are distinct; read-only, savepoint rollback and missing-transaction cases remain separately labeled. API/SECURITY, AE-022 code, record UUID, USER_GROUP membership kind and UTC timestamps identify records. Persistence uses existing `SecurityAuditPersistence` (`REQUIRES_NEW`). No schema, endpoint or authorization-policy change is required.

Implementation: [`72380663bc`](https://github.com/PardasHealth/dhis2-core/commit/72380663bc85c79c25e8521fdfb9a3b6b041a036).

| Code or check | Evidence |
| --- | --- |
| Positive SQL add/remove producers before cache/timestamp work | [HibernateUserGroupStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserGroupStore.java) |
| Immutable pair/caller UID and row-count event | [GroupMembershipMutationEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/GroupMembershipMutationEvent.java) |
| Completion outcomes and both canonical sinks | [GroupMembershipMutationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/GroupMembershipMutationAuditListener.java) |
| 17 snapshot/row-count/privacy/completion/sink/failure controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/GroupMembershipMutationAuditTest.java) |
| 12 SQL count/failure/cache/timestamp controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/GroupMembershipMutationStoreTest.java) |
| 72 PostgreSQL/file cases, including ten new membership cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-group-membership-dual-sink-2026-12-06.json) |

## Verification and remaining acceptance

**All 101 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Unit collaborators are mocked. Ten added native cases cover add-to-groups service, replacement service and direct store pair changes, committed and rolled back. Each operation is repeated to verify that no-op additions/removals do not produce another change record. SQL independently checks membership existence. Every target audit row matches actual flushed UTF-8 file contents; user/group names are absent. The sixty-two prior native cases remain passing. Tests finished before the environment restarted; existing reports/logs were checked before recording this evidence on 7 December.

Removal fixtures establish their starting membership through ORM creation, then clear the cache before reading it in a fresh transaction. This is setup, not proof that ORM collection writes generate AE-022. No new HTTP assignment fixture is claimed. Role assignments, ORM membership updates, bulk/removeAllMemberships/cascade deletion and other SQL/external paths remain unverified.

CI selects and requires both new classes and the root suite; static definition checks do not claim hosted CI success. Enable both global sinks, keep the collector at effective INFO, provision the existing audit schema and route records into the required retained collector.

A failed audit write after target completion cannot undo a committed membership change; Spring can log/suppress callback failures. Fixed diagnostics carry no private provider/codec cause. No durable outbox, replay, alert transport, fsync, crash-survival or production recovery guarantee is added. Existing SQL cache eviction is retained; immediate visibility on every cluster node is not established by this patch.

Twenty approved IDs have some bounded both-sink evidence; this is not twenty fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
