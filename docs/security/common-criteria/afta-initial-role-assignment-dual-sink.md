# Initial user role assignments in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, initial native user role-set subset. Required sinks: both logs and audit database. Status: Partial evidence.**

## Insert action observation

[Existing role-set delta collection](afta-role-assignment-dual-sink.md) covered updates, leaving initial assignment separate. `InitialRoleAssignmentAuditListener` now registers once on the owning Hibernate factory's PRE_INSERT group. It selects a User insert, resolves the `userRoles` position in the persister's action state, and copies sorted role UIDs only. It does not infer a previous empty set from collection recreation or read credentials/profile fields. Empty sets generate no assignment event; unsupported state produces a fixed diagnostic. The observer returns false and does not veto the existing user insert, including on runtime audit-observation failure.

`RoleAssignmentMutationEvent` now carries explicit StateScope; its existing constructor preserves PRE_COLLECTION_UPDATE_SNAPSHOT_DELTA. Initial insert records use PRE_ENTITY_INSERT_ROLE_SET. The shared `RoleAssignmentMutationAuditListener` records this scope in both canonical payload and searchable audit attributes, with distinct insert/collection actor and target sources. Only immutable UID lists, subject/caller UIDs, safe operation/completion metadata and UTC times are serialized. SYSTEM and initiatorVerified=false distinguish contextual identity from independent attribution proof.

The existing synchronous enclosing Spring completion handling, global sink switches, identical log/database JSON and REQUIRES_NEW persistence apply. A staged role set is not a per-statement affected-row count, completed creation or final authorization state. Rollback, unknown, read-only, savepoint rollback and missing-transaction outcomes retain their separate labels.

Implementation: [`3c467a4dea`](https://github.com/PardasHealth/dhis2-core/commit/3c467a4dea6555fee86ffdcce4bfbb912006c0ff). No schema, endpoint or authorization-policy change is required.

| Code or check | Evidence |
| --- | --- |
| New-user insert action selection and role UID copy | [Initial role observer](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/InitialRoleAssignmentAuditListener.java) |
| Explicit immutable snapshot scope | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationEvent.java) |
| Both sinks and searchable scope | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationAuditListener.java) |
| 13 insert state/privacy/registration/failure controls | [Initial observer tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/InitialRoleAssignmentAuditTest.java) |
| 15 completion/sink/scope controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentMutationAuditTest.java) |
| 14 existing collection compatibility controls | [Collection tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentCollectionAuditTest.java) |
| 100 PostgreSQL/file cases including four added insert-assignment cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-initial-role-assignment-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 142 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Unit collaborators are mocked. Four native cases cover HTTP metadata creation and direct user creation, committed and rolled back. SQL independently checks user existence and every initial role pair; every target audit row matches the actual flushed UTF-8 file. Repeated assigned-ID saves do not generate another insert-assignment event. Private names, email and password hashes are absent. The ninety-six prior native cases remain passing. Existing-update and initial-insert records are explicitly selected by stateScope in the fixture, preserving distinct event semantics.

CI selects and requires the new class and existing suites; static definition checks do not claim hosted CI success. Enable both global sinks, effective INFO and retained collection for the existing audit schema/file. Other creation/import paths, collection recreation/removal, owner deletion, group ORM assignments, bulk/direct SQL and external providers remain unverified. The [SQL group-membership subset](afta-group-membership-dual-sink.md) remains separate.

An audit write after target completion cannot undo a committed user creation; Spring can log/suppress callback failures. No durable outbox, replay, alert transport, fsync, crash-survival, production recovery or cluster invalidation guarantee is added. Twenty approved IDs have some bounded both-sink evidence, not twenty fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
