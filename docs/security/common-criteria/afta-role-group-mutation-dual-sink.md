# Role and group mutation records in both required sinks

Updated: **6 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-020 and AE-021. Required sinks: both logs and audit database. Status: Partial evidence.**

## Producer scope and safe projection

Role and group source labels describe Native capability, not verified collected history. The shared identifiable-object store now stages role/group events after accepted save, update, merge, internal no-ACL and deletion requests. Save distinguishes native ID zero from assigned-ID update. The metadata-import helper separately covers its direct Hibernate create/update/delete calls. Existing account and token dispatch remain supported; unrelated metadata does not become role/group history.

`UserAccessMutationEvent` contains USER_ROLE/USER_GROUP kind, subject/caller UIDs and operation only. NEW_ENTITY_SAVE, UPDATE_REQUEST and DELETE_REQUEST identify observed native calls. No role/group object, name, authority list, member list, principal or profile is retained or serialized. SYSTEM and `initiatorVerified=false` distinguish contextual caller UID snapshots from independent authentication proof.

`UserAccessMutationAuditListener` runs synchronously in its owning context and observes enclosing Spring transaction completion. USER_ROLE maps to AE-020 and USER_GROUP to AE-021. COMMITTED, ROLLED_BACK and COMPLETION_UNKNOWN are distinct; read-only, savepoint rollback and missing-transaction outcomes remain separately labeled. These are native request/transaction observations, not affected-row counts, field deltas or proof of completed downstream session invalidation.

Under existing global sink switches, the collector writes `SECURITY_AUDIT_RECORD <JSON>` and identical JSON through `SecurityAuditPersistence` (`REQUIRES_NEW`). API/SECURITY, AE-020/AE-021 code, record UUID, kind/operation attributes and UTC timestamps identify records. No schema, endpoint or authorization-policy change is required. Existing internal bypass behavior is preserved.

Implementation: [`6b1aba46de`](https://github.com/PardasHealth/dhis2-core/commit/6b1aba46de0a098322d36eb0f780ed4f3cba2261).

| Code or check | Evidence |
| --- | --- |
| Store entry points and kind-only selection | [HibernateIdentifiableObjectStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java) |
| Metadata-import producer and retained user/token dispatch | [DefaultObjectBundleService](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) |
| Immutable kind/UID/operation event | [UserAccessMutationEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccessMutationEvent.java) |
| Completion outcomes and both canonical sinks | [UserAccessMutationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccessMutationAuditListener.java) |
| 18 kind/mapping/privacy/completion/sink/failure/dispatch cases | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccessMutationAuditTest.java) |
| 35 entry-point, guard, failure and unrelated-metadata controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccessMutationStoreTest.java) |
| 36 existing account unit cases | Existing account collector/store suites in the execution record |
| 46 PostgreSQL/file cases, including eight added role/group CRUD cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-role-group-mutation-dual-sink-2026-12-06.json) |

## Verification and remaining acceptance

**All 135 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Unit dependencies are mocked. Eight native PostgreSQL cases cover role/group HTTP or service creation, modification and deletion. Creation commits, while modification and deletion each commit or roll back. SQL independently checks persisted names and target existence. Each canonical row matches actual flushed UTF-8 file contents; names and authority values are absent. Existing thirty-eight native cases and thirty-six account unit cases remain passing. Totals belong to this execution and overlap earlier evidence.

Store merge/no-ACL variants have controlled unit evidence. Direct SQL, bulk paths, external providers and every collection-only update still require acceptance. No native all-path claim is made. Explicit user-role/group assignment AE-022 and sharing AE-023 remain separate event semantics; general CRUD requests do not establish their completeness.

CI selects and requires both new classes plus the existing compatibility/root suites; static YAML/selector checks are not hosted CI results. Enable both global sinks, keep the collector at effective INFO, provision the existing audit schema and route records into the required retained collector.

A failed audit write after target completion cannot undo a committed role/group operation; Spring can log/suppress callback failures. Fixed diagnostics carry no private provider/codec cause. No durable outbox, replay, alert transport, fsync or crash-survival guarantee is added. Production collection/recovery and downstream session invalidation still need verification.

Eighteen approved IDs have some bounded both-sink evidence; this is not eighteen fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
