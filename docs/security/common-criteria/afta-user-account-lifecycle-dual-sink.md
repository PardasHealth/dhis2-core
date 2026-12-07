# User-account lifecycle records in both required sinks

Updated: **6 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-016 and AE-018. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent [AE-016 SQL replication account creation](afta-account-sql-copy-dual-sink.md) adds positive-insert and enclosing completion evidence for native store/service paths. The original results below retain their own scope; HTTP/denied/partial-failure/concurrent replication and other creation paths remain open.

## Existing paths and implementation

User, role and group classes lack the annotation selected by the generic Hibernate audit listener. Existing user-service calls to `AuditLogUtil` are local diagnostics and do not establish corresponding database records. Their source-list Native capability labels therefore need collection evidence.

Direct user-service calls persist through `HibernateUserStore`. Metadata import writes through Hibernate directly, so store-only instrumentation would miss HTTP creation and inherited deletion. Separate events now cover both entry points. The existing metadata helper dispatches the same token events as before and adds user-only lifecycle events; other metadata types are untouched.

The user store instruments the most-general save overload and deletion after the parent accepts the call. ID zero identifies a new entity under the native user mapping. Saving an assigned entity does not emit another creation. Metadata import stages after its direct save/delete calls, excluding deletions rejected by the deletion manager. `NEW_ENTITY_SAVE` maps to AE-016; `DELETE_REQUEST` maps to AE-018. These describe native requests, not affected-row counts.

The immutable event contains subject/caller UIDs and operation. It retains no User/principal, password/hash, MFA seed, email, name, username or profile object. SYSTEM and `initiatorVerified=false` distinguish caller metadata from independent authentication proof. Missing UIDs remain explicitly unresolved; no profile/name fallback is used.

`UserAccountMutationAuditListener` synchronously registers enclosing Spring completion. COMMITTED, ROLLED_BACK and COMPLETION_UNKNOWN are distinct; read-only, savepoint rollback and missing-transaction cases have separate nonordinary outcomes. Under existing global sink switches, the collector writes `SECURITY_AUDIT_RECORD <JSON>` and identical JSON through `SecurityAuditPersistence` (`REQUIRES_NEW`). API/SECURITY, AE-016/AE-018 code, independent record UUID and UTC timestamps identify records. No schema or public endpoint changes are required.

Implementation: [`c1a600ef83`](https://github.com/PardasHealth/dhis2-core/commit/c1a600ef83c86408485445b3a45a21719162d0b5).

| Code or check | Evidence |
| --- | --- |
| Direct user-service producer and save overloads | [HibernateUserStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java) |
| Metadata-import producer and retained token dispatch | [DefaultObjectBundleService](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) |
| Immutable UID-only event | [UserAccountMutationEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountMutationEvent.java) |
| Completion outcomes and both canonical sinks | [UserAccountMutationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountMutationAuditListener.java) |
| 15 completion/privacy/sink/failure/dispatch cases | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccountMutationAuditTest.java) |
| 9 overload, repeated-save, ACL and immediate store-failure cases | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccountMutationStoreTest.java) |
| 29 PostgreSQL/file cases, including four added HTTP/direct-service account cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-user-account-lifecycle-dual-sink-2026-12-06.json) |

## Verification and remaining acceptance

**All 53 targeted tests passed with zero failures, errors or skips.** This is new producer/collector coverage, not an executable failing-parent baseline claim. Unit dependencies are mocked. Four added PostgreSQL cases use real HTTP metadata import/inherited deletion or direct service operations. They commit creation, repeat a save without another creation record, then commit or roll back deletion. SQL readback verifies target existence. Audit rows match actual flushed UTF-8 log contents; plaintext passwords, hashes and selected profile fields are absent. The twenty-five prior cases, including token dispatch through the shared helper, still pass. Committed fixtures are removed from the isolated database while preserving PostGIS reference data.

Enable `audit.logger=on` and `audit.database=on`, keep the collector at effective INFO, provision the existing audit schema and route records into the required retained collector. CI selects and requires both new unit classes and the root suite; static definition checks do not claim hosted CI success.

A failed audit write after target completion cannot undo a committed account operation; Spring can log/suppress completion-callback failures. Fixed diagnostics carry no private provider/codec cause. No durable outbox, replay, alert transport, fsync or crash-survival guarantee is added. Direct SQL, bulk paths, alternative assigned-ID insertion, all denied attempts, external identity providers, production recovery and distributed invalidation still need acceptance. COMMITTED describes the enclosing transaction, not independently verified row counts or all-client state.

AE-017 account modification now has [subsequent bounded coverage](afta-user-account-modification-dual-sink.md). Role/group CRUD AE-020/AE-021 also has [subsequent bounded coverage](afta-role-group-mutation-dual-sink.md). AE-019 disabled-flag changes also have [subsequent completion evidence](afta-account-status-completion-dual-sink.md). AE-022 assignments and AE-023 sharing require separate event-specific acceptance. Native capability source labels for these events are not upgraded by this lifecycle patch. Fifteen approved IDs have some bounded both-sink evidence; this is not fifteen fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
