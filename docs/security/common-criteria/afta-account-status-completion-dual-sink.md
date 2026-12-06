# Account disabled-flag completion records in both required sinks

Updated: **6 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-019. Required sinks: both logs and audit database. Status: Partial evidence.**

## Observed flag changes and completion

A general account update request does not prove an enable/disable change. `UserAccountStatusAuditListener` registers once on each owning factory's Hibernate POST_COMMIT_UPDATE listener group. It selects User persisters and observes update-action snapshots, independently of the legacy business-audit matrix/test-profile registration. Existing global sink switches control collection.

The disabled property must appear in the explicit dirty-property list, and both old/new state arrays must contain different Boolean values at that property index. Only those Booleans and the entity metadata UID are copied. Current `User.isDisabled()` is not used to reconstruct missing evidence. Missing snapshots produce a fixed diagnostic and no inferred change event. Other entity kinds and unchanged/unrelated properties are ignored.

True maps to DISABLE_UPDATE and false to ENABLE_UPDATE. Hibernate's success callback records COMMITTED. Its failure callback records COMMIT_NOT_CONFIRMED, because that callback alone cannot distinguish rollback from uncertainty. `completionScope=HIBERNATE_UPDATE_COMPLETION` and `stateScope=HIBERNATE_ACTION_SNAPSHOTS` describe the evidence boundary. Multiple flushes can yield multiple action observations; later writes can supersede an earlier snapshot.

An authenticated native thread UID at callback time is optional contextual metadata. Anonymous/opaque/missing principals remain unresolved without names or target-owner fallback. SYSTEM and `initiatorVerified=false` avoid claiming independent initiator verification. No User/principal object, password/hash, MFA secret or profile value is serialized; unrelated old/new state values are not copied into records.

The collector writes `SECURITY_AUDIT_RECORD <JSON>` and identical JSON through existing `SecurityAuditPersistence` (`REQUIRES_NEW`). API/SECURITY, AE-019 code, independent record UUID, selected UID/outcome attributes and UTC timestamps identify records. Registration and callbacks require no public endpoint or schema changes.

Implementation: [`d54b83553c`](https://github.com/PardasHealth/dhis2-core/commit/d54b83553cc31eb373ffed32379df07e4564d957).

| Code or check | Evidence |
| --- | --- |
| Factory registration, snapshot projection, completion and canonical sinks | [UserAccountStatusAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountStatusAuditListener.java) |
| 26 registration/kind/snapshot/privacy/sink/failure controls | [Unit tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccountStatusAuditTest.java) |
| 62 PostgreSQL/file cases, including sixteen enable/disable cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-account-status-completion-dual-sink-2026-12-06.json) |

## Verification and remaining acceptance

**All 88 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Unit collaborators are mocked. Sixteen native cases cover both flag directions through HTTP patch, service update, detached merge and internal no-ACL paths, committed and rolled back after explicit flush. SQL independently verifies the persisted disabled flag. Each target row matches actual flushed UTF-8 log contents; credentials and selected profile values are absent. Initial flag values are set before insertion, and creation does not produce a status update event. The previous forty-six native cases remain passing.

For HTTP fixtures, the test-managed transaction ends after MockMvc clears request context; the fixture reinstates the known admin context before completion. This models the intended callback context but does not prove every production context propagation policy. Failure-callback rows remain COMMIT_NOT_CONFIRMED even where the controlled SQL readback proves rollback; the collector does not infer a stronger outcome globally.

CI selects and requires the new unit class and existing root suite; static definition checks do not claim hosted CI success. Enable both global sinks, keep the collector at effective INFO, provision the existing audit schema and route records into the required retained collector.

Completion is irreversible. Runtime observer/configuration/serialization/storage failures are contained and reported with fixed markers, preserving Hibernate completion without private causes. A failed audit write is not both-sink success and cannot undo a committed account change. No durable outbox, replay, alert transport, fsync, crash-survival or production recovery guarantee is added.

Direct SQL/bulk account-disabling jobs, external providers, rejected/pre-flush actions, missing old-state/dirty evidence, multiple action/transaction histories and all downstream authorization/cache effects still need acceptance. Nineteen approved IDs have some bounded both-sink evidence; this is not nineteen fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
