# Job configuration requests in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-055, entity/metadata CRUD subset. Required sinks: both logs and audit database. Status: Partial evidence.**

## Safe identity and accepted requests

Job configuration persistence uses both inherited stores and direct Hibernate metadata import. The shared store helper, now named publishAdministrativeMutation, dispatches JobConfiguration to a dedicated event while preserving existing role/group handling and ACL/write behavior. Save/update/merge/internal-update/delete retain their existing entry points. The metadata bundle independently dispatches direct create/update/delete after its accepted Hibernate calls; this avoids the store-bypass gap.

`JobConfigurationMutationEvent` contains only job UID, contextual caller UID and NEW_ENTITY_SAVE, UPDATE_REQUEST or DELETE_REQUEST. It does not retain a job object, type/parameter map, name, cron expression, queue, progress, message, file content or credential. An assigned-ID save is an update request rather than another creation. `JobConfigurationMutationAuditListener` records AE-055 with ACCEPTED_JOB_CONFIGURATION_REQUEST scope, target/caller sources, safe operation/completion metadata and UTC times. SYSTEM and initiatorVerified=false distinguish contextual identity from independent attribution proof.

Synchronous enclosing completion writes identical canonical log/database JSON under existing global sink switches and REQUIRES_NEW persistence. Commit/rollback/unknown/read-only/savepoint/unverified outcomes remain separate. Accepted entity requests are not field deltas, per-statement affected counts, final scheduler state or execution/failure records under AE-056.

Implementation: [`0cd6c5feb9`](https://github.com/PardasHealth/dhis2-core/commit/0cd6c5feb9d934350d050fa3a97287c548b34040). No schema, endpoint, scheduling or authorization-policy change is required.

| Code or check | Evidence |
| --- | --- |
| Native inherited store dispatch and existing ACL paths | [Administrative store helper](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java) |
| Separate direct-Hibernate metadata path | [Metadata bundle](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) |
| UID/op-only immutable event | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobConfigurationMutationEvent.java) |
| Dedicated AE-055 collector and both sinks | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobConfigurationMutationAuditListener.java) |
| 16 completion/sink/scope/privacy controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/JobConfigurationMutationAuditTest.java) |
| 18 accepted/denied/failure/internal-path controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/JobConfigurationMutationStoreTest.java) |
| 18 existing role/group collector and 35 store compatibility cases | [Access collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccessMutationAuditTest.java), [access store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/UserAccessMutationStoreTest.java) |
| 162 PostgreSQL/file cases including eight added job cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-job-configuration-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 249 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Native PostgreSQL cases cover disabled TEST jobs through both service and HTTP metadata CRUD: committed creation, update/delete commit/rollback, plus separate creation commit/rollback. Independent SQL checks name/existence changes while every target audit row exactly matches the actual flushed UTF-8 file. Canonical records exclude names, cron fields and a private job-parameter marker. The previous 154 native cases remain passing. Existing role/group collector/store compatibility passes after shared dispatch changes.

Unit Hibernate/ACL/config/transport/persistence collaborators are mocked. The fixture does not start the scheduler and uses disabled jobs; actual execution/failure is separate AE-056 acceptance. H2 was not rerun because SQL is unchanged. CI selects and requires both new classes and the root suite; static definition checks do not claim hosted CI success.

Stateless/native SQL, schedule/queue controls, other configuration paths, system/default/once-only jobs, denied/partial-failure and provider attribution, real scheduler/container behavior, cache/cluster propagation and production recovery remain unverified. Enable both global sinks, effective INFO and retained collection for the existing audit schema/file.

An event can observe an accepted entity write request before a later flush/work item fails; read the enclosing outcome with its request scope. Publication/audit failure can leave completed writes without durable collection. An audit write after target completion cannot undo a committed configuration change; Spring can log/suppress callback failures. No durable outbox, loss-free capture, replay, alert transport, fsync, crash survival, production recovery or cluster invalidation guarantee is added. **FAU_GEN.1.1 remains Partial evidence.** Twenty-two approved IDs now have some bounded both-sink evidence, not full acceptance.
