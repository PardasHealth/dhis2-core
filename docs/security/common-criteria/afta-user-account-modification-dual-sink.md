# User-account modification records in both required sinks

Updated: **6 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-017. Required sinks: both logs and audit database. Status: Partial evidence.**

## Producers and record meaning

The existing account collector covered creation/deletion. It now maps `UPDATE_REQUEST` to AE-017 and retains AE-016/AE-018 mappings. `HibernateUserStore` stages safe metadata after accepted ordinary/explicit-caller updates and merges. The final base `updateNoAcl` method has a User-only producer, preserving its existing bypass and the behavior of other metadata types. Metadata import stages after its direct Hibernate update, covering HTTP patch without relying on store dispatch.

The shared metadata helper uses explicit CREATE/UPDATE/DELETE types. Token metadata updates return without emitting creation or revocation; token create/delete and user account lifecycle behavior remain supported.

Events contain only subject/caller UIDs and operation. SYSTEM and `initiatorVerified=false` distinguish contextual caller metadata from independent proof. No User/principal, password/hash, MFA seed, email, name, username or profile values are serialized. `UPDATE_REQUEST` describes the accepted native call; it does not assert an affected-row count, field-level delta or that a profile field changed. Internal bookkeeping and no-op update calls can also be recorded.

The synchronous collector observes the enclosing Spring transaction and writes `SECURITY_AUDIT_RECORD <JSON>` plus identical audit-database JSON under existing global sink switches. COMMITTED, ROLLED_BACK and COMPLETION_UNKNOWN remain distinct. Read-only, savepoint rollback and missing-transaction outcomes retain their separate labels. Persistence uses existing `SecurityAuditPersistence` (`REQUIRES_NEW`); API/SECURITY, AE-017 code, record UUID and UTC timestamps identify records. No schema or public endpoint changes are required.

Implementation: [`77d0932625`](https://github.com/PardasHealth/dhis2-core/commit/77d09326255f0dc3f2c7835eece4d05040c5f0ab).

| Code or check | Evidence |
| --- | --- |
| Ordinary/explicit-caller update and merge producers | [HibernateUserStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java) |
| Existing internal bypass, guarded to User objects | [HibernateIdentifiableObjectStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java) |
| Metadata-import update and explicit token classification | [DefaultObjectBundleService](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) |
| AE-016/AE-017/AE-018 completion mapping | [UserAccountMutationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountMutationAuditListener.java) |
| 16 mapping/privacy/completion/sink/failure/dispatch cases | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccountMutationAuditTest.java) |
| 20 store-entry-point, guard, failure and other-metadata controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccountMutationStoreTest.java) |
| 38 PostgreSQL/file cases, including eight profile update cases and a token metadata regression | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-user-account-modification-dual-sink-2026-12-06.json) |

## Verification and remaining acceptance

**All 74 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Unit dependencies are mocked. Eight added native cases cover HTTP patch, service update, detached merge and internal no-ACL update, each committed and rolled back. SQL checks the persisted first name independently of the staged request. Every target AE-017 row matches actual flushed UTF-8 log contents; profile values and credential hashes are absent. An added real HTTP token version patch commits its new value while producing only its prior creation record, with no false lifecycle event. The twenty-nine prior cases remain passing. Fixtures use an isolated PostgreSQL container and preserve PostGIS reference data during cleanup.

CI already selects and requires these suites; static YAML/selector checks are not hosted CI results. Enable both global sinks, keep the collector at effective INFO, provision the existing audit schema and route records into the required retained collector.

A failed audit write after target completion cannot undo a committed update; Spring can log/suppress callback failures. Fixed diagnostics carry no private provider/codec cause. No durable outbox, replay, alert transport, fsync or crash-survival guarantee is added. Direct SQL, bulk operations, external providers, production collection/recovery and distributed invalidation still need acceptance. Role/group CRUD now has [subsequent bounded coverage](afta-role-group-mutation-dual-sink.md). Disabled-flag changes AE-019 now have [separate Hibernate completion evidence](afta-account-status-completion-dual-sink.md). Explicit assignments AE-022 and sharing AE-023 require separate event-specific acceptance; a general update request does not verify those semantics.

Sixteen approved IDs have some bounded both-sink evidence; this is not sixteen fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
