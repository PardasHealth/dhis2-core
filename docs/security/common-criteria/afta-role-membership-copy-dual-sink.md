# SQL role-membership copies in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, SQL role-copy subset. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent [AE-016 SQL replication account creation](afta-account-sql-copy-dual-sink.md) adds positive-insert and enclosing completion evidence for native store/service paths. The original results below retain their own scope; HTTP/denied/partial-failure/concurrent replication and other creation paths remain open.

Subsequent [HTTP replication verification](afta-http-replication-verification.md) adds real-security-chain commit/rollback and rejected-request controls for the existing producers. The original implementation results below retain their own scope; group-bearing, post-write failure/concurrent and production acceptance remain open.

## Inserted rows, source and target

`HibernateUserRoleStore.copyRoleMemberships` previously copied role pairs without a canonical assignment event. It now retains the original INSERT SELECT, NOT EXISTS guard and parameter order, returning only inserted role rows from the same statement. PostgreSQL uses INSERT RETURNING; H2 uses FINAL TABLE. A LEFT JOIN resolves role UIDs without losing positive row evidence when lookup data is missing. Duplicate/self/empty-source copies produce no change event.

Each returned row stages `RoleAssignmentMutationEvent.copiedSqlRow`, preserving a source user UID separately from the target subject UID, affectedRows=1 and SQL_COPY_RETURNED_ROW scope. The role UID is copied into addedRoleUids, or explicitly marked unresolved when unavailable; removedRoleUids stays empty. The snapshot constructors cannot claim SQL scope without a positive returned row count. No user/role object, name, authority, profile, password or full membership set is retained or serialized.

The shared collector records sourceSubjectUid and SOURCE_USER_UID_ARGUMENT, target USER_UID_ARGUMENT and a known/unresolved SQL role source. Source identity is not actor identity. The method has no caller parameter: actorUid is absent, actorSource=NOT_SUPPLIED_BY_BULK_OPERATION, SYSTEM and initiatorVerified=false. Existing initial, collection-update and SQL-deletion scopes remain distinct. Synchronous enclosing completion writes identical canonical log/database JSON under existing global sink switches and REQUIRES_NEW persistence. Commit/rollback/unknown/read-only/savepoint/unverified outcomes remain separate; row insertion is not final authorization propagation.

Implementation: [`41cd025e84`](https://github.com/PardasHealth/dhis2-core/commit/41cd025e840e73a841cd79edaedbe1cc6df95b00). No schema, endpoint or authorization-policy change is required. Existing cache and duplicate-guard behavior is retained.

| Code or check | Evidence |
| --- | --- |
| Same-statement inserted role rows and dialect selection | [Role store](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserRoleStore.java) |
| Native replication service path | [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java) |
| Positive-row factory and immutable safe scope | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationEvent.java) |
| Both sinks and explicit source/target/lookup/caller metadata | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationAuditListener.java) |
| 16 copy/deletion returned-row/no-op/failure/dialect controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/BulkRoleMembershipStoreTest.java) |
| 23 completion/sink/scope/source/lookup/privacy controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentMutationAuditTest.java) |
| 13 initial and 14 collection compatibility cases | [Initial tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/InitialRoleAssignmentAuditTest.java), [collection tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentCollectionAuditTest.java) |
| Two real H2 role-copy cases plus four bulk-deletion compatibility cases | [Copy H2 tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/RoleMembershipCopyH2Test.java) |
| 112 PostgreSQL/file cases including four added copy cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-role-membership-copy-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 184 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Four native PostgreSQL cases cover direct store copying into a partly populated target and native user-service replication into a new account, committed and rolled back. Independent SQL checks every source/target role pair and target existence; each audit row exactly matches the actual flushed UTF-8 file. Repeated and self-copy controls add no records. The one hundred eight prior native cases remain passing. Unit collaborators are mocked.

H2 copy tests use real minimal-schema SQL/transactions with mocked Hibernate metadata/publisher. They cover a missing role lookup, existing target pairs, duplicate/self/missing-source copies, rollback and unaffected source/other users. This proves SQL compatibility, not canonical H2 collection, tamper response or a full application schema. Four prior H2 deletion cases remain passing. CI selects and requires the new H2 class and existing suites; static checks do not claim hosted CI success.

**Replication role records do not establish replication account-creation coverage.** The service separately calls [HibernateUserStore.insertUserCopy](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java), a raw SQL account insert. At the role-copy snapshot, AE-016 canonical generation/collection for that insert was unverified. Subsequent [SQL account-copy evidence](afta-account-sql-copy-dual-sink.md) adds the separate producer and native store/service checks; the role-copy patch itself did not add it. Ancillary replication actions and group copying are separate acceptance work.

Enable both global sinks, effective INFO and retained collection for the existing audit schema/file. HTTP replication, rejected/concurrent copies, collection recreation/removal, role/group-object deletion and other SQL/ORM/import/external paths remain unverified. Source/target UID arguments do not establish initiator attribution or downstream permission propagation.

Publication/audit failure can interrupt remaining batch collection. An audit write after target completion cannot undo a committed copy; Spring can log/suppress callback failures. No durable outbox, loss-free batch capture, replay, alert transport, fsync, crash-survival, production recovery or cluster invalidation guarantee is added. Twenty approved IDs have some bounded both-sink evidence, not twenty fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
