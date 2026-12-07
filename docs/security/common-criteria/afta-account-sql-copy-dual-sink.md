# SQL replication account creation in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-016, SQL replication creation subset. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent [HTTP replication verification](afta-http-replication-verification.md) adds real-security-chain commit/rollback and rejected-request controls for the existing producers. The original implementation results below retain their own scope; group-bearing, post-write failure/concurrent and production acceptance remain open.

## Positive SQL result and separate completion

The [role-copy review and evidence](afta-role-membership-copy-dual-sink.md) identified a separate raw-SQL account-creation gap. `HibernateUserStore.insertUserCopy` now stages an immutable event only after the existing INSERT returns a positive affected-row count, before the caller continues replication. The SQL, arguments and integer return behavior are retained. Missing-source/zero-row results and failed prerequisite lookups or SQL do not stage creation observations.

`UserAccountMutationEvent.copiedSqlRows` contains source user UID, new target UID, existing acting-user UID argument and positive row count. The ordinary constructor cannot claim SQL_COPY_INSERT without positive count evidence. No username, encoded password, MFA value, restore proof, profile or User object is retained or serialized. Existing ORM creation, update and deletion operations retain their original semantics.

`UserAccountMutationAuditListener` maps SQL_COPY_INSERT to AE-016, with stateScope=SQL_COPY_INSERT_RESULT, source/new-user/acting-user argument labels and searchable source/scope audit attributes. SYSTEM and initiatorVerified=false distinguish contextual UID arguments from independent actor authentication. Existing synchronous enclosing completion, identical canonical log/database JSON, global sink switches and REQUIRES_NEW persistence apply. Positive SQL result is not completed replication; commit/rollback/unknown/read-only/savepoint/unverified outcomes remain separate.

Implementation: [`3035dd731f`](https://github.com/PardasHealth/dhis2-core/commit/3035dd731f9b81ff65d94539602691761e1280f5). No schema, endpoint or authorization-policy change is required.

| Code or check | Evidence |
| --- | --- |
| Positive native account-copy SQL result producer | [User store](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java) |
| Native replication service and caller count check | [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java) |
| Safe positive-row factory and operation guard | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountMutationEvent.java) |
| AE-016, both sinks and explicit sources/scope | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountMutationAuditListener.java) |
| 22 completion/sink/scope/row-count/privacy controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccountMutationAuditTest.java) |
| 26 creation/update/delete/copy-result/failure controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccountMutationStoreTest.java) |
| 116 PostgreSQL/file cases including four added account-copy cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-account-sql-copy-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 164 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Four native PostgreSQL cases cover direct SQL-store copying and native user-service replication, committed and rolled back. Independent SQL checks target existence, absent missing-source target and unchanged source password; each target audit row exactly matches the actual flushed UTF-8 file. Missing-source zero-row copies generate no creation record. A repeated assigned-ID save on the replica does not create another creation event. Source and target password hashes, profile values, email and replica username are absent. The one hundred twelve prior native cases remain passing. Unit collaborators are mocked. H2 was not rerun because the SQL statement is unchanged; this phase adds no H2 application claim.

CI already selects and requires both extended unit classes and the root PostgreSQL class; static validation does not claim hosted CI success. Enable both global sinks, effective INFO and retained collection for the existing audit schema/file. [Role-copy AE-022 evidence](afta-role-membership-copy-dual-sink.md) remains separate. HTTP replication, denied/partial-failure/concurrent flows, ancillary replication actions, other creation/import/ORM/SQL/external paths and production recovery remain unverified.

An event can observe a positive insert before later replication work fails; the enclosing outcome must be read with its SQL-result scope. Publication/audit failure can leave a completed target without durable collection. An audit write after target completion cannot undo a committed copy; Spring can log/suppress callback failures. No durable outbox, loss-free capture, replay, alert transport, fsync, crash-survival, production recovery or cluster invalidation guarantee is added. Twenty approved IDs have some bounded both-sink evidence, not twenty fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
