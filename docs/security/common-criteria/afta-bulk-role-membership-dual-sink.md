# Bulk user-role membership deletions in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, bulk user-role deletion subset. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent [SQL role-copy collection](afta-role-membership-copy-dual-sink.md) adds inserted-row evidence for the role-copy store and native replication path. The deletion results below retain their original scope; HTTP/rejected/concurrent copies and other lifecycle paths remain open.

## Returned SQL rows and explicit scope

`HibernateUserRoleStore.removeAllMemberships` previously deleted role pairs without a canonical assignment event. It now retains the original target DELETE predicate and returns role identities from the same statement, using PostgreSQL DELETE RETURNING or the H2 OLD TABLE equivalent. A LEFT JOIN resolves role UIDs without excluding deletion when lookup data is missing. Empty results and repeated deletes publish no change.

Each returned row stages one `RoleAssignmentMutationEvent.deletedSqlRow`, with user UID, affectedRows=1 and SQL_BULK_DELETE_RETURNED_ROW scope. The existing snapshot constructors cannot claim this SQL scope without a positive returned row count. The factory copies a known role UID into removedRoleUids, or records no known role UID with explicit unresolved lookup metadata. A missing lookup never becomes an invented role UID or an inferred empty membership set. No entity, name, authority, profile or credential is retained or serialized.

The shared collector preserves the separate initial-insert and existing-collection scopes. SQL records identify USER_UID_ARGUMENT and SQL_RETURNED_ROLE_UID or UNRESOLVED_SQL_RETURNED_ROLE_UID. The bulk method has no caller parameter: actorUid is absent, actorSource=NOT_SUPPLIED_BY_BULK_OPERATION, SYSTEM and initiatorVerified=false. Existing synchronous enclosing completion, identical canonical log/database JSON, global sink switches and REQUIRES_NEW persistence apply. Positive row evidence is not final authorization state; commit/rollback/unknown/read-only/savepoint/unverified outcomes remain distinct.

Implementation: [`c44366b85b`](https://github.com/PardasHealth/dhis2-core/commit/c44366b85b42ae228f2593903d4ebabc53dd726d). No schema, endpoint or authorization-policy change is required. Existing cache and role-copy behavior is retained.

| Code or check | Evidence |
| --- | --- |
| Same-statement deleted role rows and dialect selection | [Role store](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserRoleStore.java) |
| User-deletion path into bulk removal | [UserRoleDeletionHandler](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/UserRoleDeletionHandler.java) |
| Positive-row factory and immutable safe scope | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationEvent.java) |
| Both sinks and explicit lookup/caller sources | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationAuditListener.java) |
| Eight returned-row/no-op/failure/dialect controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/BulkRoleMembershipStoreTest.java) |
| 19 completion/sink/scope/lookup/privacy controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentMutationAuditTest.java) |
| 13 initial and 14 existing-collection compatibility cases | [Initial observer tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/InitialRoleAssignmentAuditTest.java), [collection tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentCollectionAuditTest.java) |
| Two real H2 role SQL cases plus two group compatibility cases | [Role H2 tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/BulkRoleMembershipH2Test.java), [group H2 tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/BulkGroupMembershipH2Test.java) |
| 108 PostgreSQL/file cases including four added role bulk cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-bulk-role-membership-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 166 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Four native PostgreSQL cases cover two role pairs removed through the direct store or user-service deletion, committed and rolled back. Independent SQL checks every pair and user existence; each audit row exactly matches the actual flushed UTF-8 file. Repeated no-op removal adds no records. The one hundred four prior native cases remain passing. Unit collaborators are mocked.

H2 role tests use real minimal-schema SQL/transactions with mocked Hibernate metadata/publisher. They include a deliberately missing role lookup, verifying that the deletion and its unresolved-identity event remain observable, rollback restores the rows and another user's pairs are unchanged. This is SQL compatibility, not canonical H2 sink collection, tamper-response acceptance or a full application schema. Existing H2 group SQL tests remain passing. CI selects and requires both new classes and existing suites; static checks do not claim hosted CI success.

Enable both global sinks, effective INFO and retained collection for the existing audit schema/file. Role copying, role-object/group-object deletion, collection recreation/removal, other SQL/ORM/import paths and external providers remain unverified. [Bulk user-group deletion](afta-bulk-group-membership-dual-sink.md), [existing role sets](afta-role-assignment-dual-sink.md) and [initial native role sets](afta-initial-role-assignment-dual-sink.md) remain separate bounded subsets.

Publication/audit failure can interrupt collection of remaining batch rows. An audit write after target completion cannot undo a committed deletion; Spring can log/suppress callback failures. No durable outbox, loss-free batch capture, replay, alert transport, fsync, crash-survival, production recovery or cluster invalidation guarantee is added. Twenty approved IDs have some bounded both-sink evidence, not twenty fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
