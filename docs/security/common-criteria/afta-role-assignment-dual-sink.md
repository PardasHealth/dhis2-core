# Existing role-assignment deltas in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, existing role-set update subset. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent [initial native user role assignment collection](afta-initial-role-assignment-dual-sink.md) adds insert-action evidence. The review/results below retain their original scope; collection recreation/removal and other paths remain open.

## Collection observation and safe records

The [source review](afta-role-assignment-review.md) identified the owning `User.userRoles` collection and why entity CRUD/cache messages do not prove assignment auditing. `RoleAssignmentCollectionAuditListener` now registers once on the owning Hibernate factory's PRE_COLLECTION_UPDATE group. It selects only `User.userRoles`, compares the old set snapshot with current role UIDs, and copies sorted added/removed UID differences before Hibernate replaces the snapshot. Equal-size replacement is detected; unchanged identities produce no event. Initial assignment and collection recreation/removal are separate, unverified paths.

`RoleAssignmentMutationEvent` retains only user UID, contextual caller UID and immutable role UID delta lists. No entity, name, authority, password, profile or complete membership set is retained or serialized. Unsupported/missing snapshots emit a fixed diagnostic instead of inferring an empty set. Producer runtime failures are contained, preserving the existing mutation contract without claiming loss-free collection.

`RoleAssignmentMutationAuditListener` synchronously registers enclosing Spring completion and writes identical canonical JSON to `SECURITY_AUDIT_RECORD` and audit data. API/SECURITY, AE-022, USER_ROLE, ROLE_ASSIGNMENT_DELTA, record UUID and UTC timestamps identify records. `stateScope=PRE_COLLECTION_UPDATE_SNAPSHOT_DELTA` distinguishes a staged collection change from final database state. SYSTEM, `initiatorVerified=false` and explicit actor/target sources identify contextual attribution. Commit, rollback, unknown, read-only, savepoint rollback and missing-transaction outcomes remain distinct. Existing global sink switches and REQUIRES_NEW audit persistence apply.

Implementation: [`a588899104`](https://github.com/PardasHealth/dhis2-core/commit/a588899104d1f150d3350cdbeb0bc8ed3d4d3c43). No schema, endpoint or authorization-policy change is required.

| Code or check | Evidence |
| --- | --- |
| Owning collection selection and UID identity differences | [Collection producer](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentCollectionAuditListener.java) |
| Copied immutable role UID differences | [Delta event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationEvent.java) |
| Completion outcomes and both canonical sinks | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationAuditListener.java) |
| 14 snapshot/identity/privacy/registration/failure controls | [Collection tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentCollectionAuditTest.java) |
| 14 completion/sink/privacy/immutable-event controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/RoleAssignmentMutationAuditTest.java) |
| 96 PostgreSQL/file cases including 24 added role-assignment cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-role-assignment-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 124 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Unit collaborators are mocked. Twenty-four added native cases cover HTTP metadata patch, user-service update, detached merge and internal no-ACL update, each with add/remove/equal-size replacement and commit/rollback after explicit flush. SQL independently checks both affected role pairs. Every target audit row matches the actual flushed UTF-8 file. Private role/profile values and password hashes are absent. Same-identity and repeated flushes do not add records. The seventy-two prior native cases remain passing. CI selects and requires both new classes and the root suite; static definition checks do not claim hosted CI success.

A delta is a staged collection observation with an enclosing completion outcome. It is not a per-statement row count, globally final role state or proof of authorization propagation. Later flushes/actions can supersede a prior delta. Initial assignments, collection recreation/removal, owner deletion, bulk/direct SQL, external providers and other paths remain unverified. Existing [SQL group-membership evidence](afta-group-membership-dual-sink.md) remains a separate AE-022 subset.

Enable both global sinks, keep the collector at effective INFO and route the existing audit schema/file into the required retained collection. Audit-write failure after target completion cannot undo a committed change; Spring can log/suppress callback failures. No durable outbox, replay, alert transport, fsync, crash survival, production recovery or cluster invalidation guarantee is added. Twenty approved IDs have some bounded both-sink evidence, not twenty fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
