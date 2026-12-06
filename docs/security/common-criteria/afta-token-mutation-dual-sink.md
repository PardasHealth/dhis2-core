# Token mutation records in both required sinks

Updated: **6 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-014. Required sinks: both logs and audit database. Status: Partial evidence.**

## Gap and implementation

`ApiToken` has no `@Auditable` annotation, so generic Hibernate listeners skip its creation/deletion. HTTP creation and inherited deletion use metadata import, which calls Hibernate directly. Instrumenting only the token service or store would miss those HTTP entry points. The first integration run caught that omission; the final implementation covers both paths.

`DefaultObjectBundleService` publishes token-only events after its direct Hibernate save/delete calls, excluding deletions rejected by the deletion manager. `HibernateApiTokenStore` separately stages events for direct service entry points. Save overloads delegate to the instrumented most-general overload. ID zero identifies a new entity under the native token mapping; saving an assigned entity does not emit another creation. Operations `NEW_ENTITY_SAVE` and `DELETE_REQUEST` describe observed native calls rather than asserting affected-row counts.

The immutable event contains the token metadata UID, native caller UID snapshot and operation. It retains no token object, owner object, bearer plaintext, stored key, token code or restriction attributes. SYSTEM remains the canonical actor with `initiatorVerified=false`; a caller UID is contextual metadata, not independently verified authentication.

`ApiTokenMutationAuditListener` is a synchronous owning-context component, registering completion while the publishing transaction is active. It records COMMITTED, ROLLED_BACK or COMPLETION_UNKNOWN. Read-only committed contexts and any observed savepoint rollback have separate conservative outcomes; absent transactions are TRANSACTION_UNVERIFIED. Completion refers to the enclosing Spring transaction, not a row count or all remote clients/caches.

Existing global sink switches control `SECURITY_AUDIT_RECORD <JSON>` and identical JSON stored through `SecurityAuditPersistence` (`REQUIRES_NEW`). API/SECURITY, AE-014 code, independent record UUID and UTC timestamps identify each record. No migration or endpoint is added. The business matrix/JMS path is unchanged.

Implementation: [`cdc0bd9ea7`](https://github.com/PardasHealth/dhis2-core/commit/cdc0bd9ea7450b995ce746872a280a6aa75df061).

| Code or check | Evidence |
| --- | --- |
| Direct-service producer | [HibernateApiTokenStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/apikey/HibernateApiTokenStore.java) |
| Metadata-import producer after direct Hibernate calls | [DefaultObjectBundleService](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) |
| Metadata-only event | [ApiTokenMutationEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/ApiTokenMutationEvent.java) |
| Completion outcomes and both canonical sinks | [ApiTokenMutationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/ApiTokenMutationAuditListener.java) |
| 15 completion/privacy/sink/failure/dispatch cases | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/ApiTokenMutationAuditTest.java) |
| 9 overload, repeated-save, ACL and immediate store-failure cases | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/ApiTokenMutationStoreTest.java) |
| 21 PostgreSQL/file cases, including four added HTTP/service token cases | [Root integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-token-mutation-dual-sink-2026-12-06.json) |

## Verification and limits

**All 45 targeted tests passed with zero failures, errors or skips.** This is new producer/collector coverage, not an executable failing-parent baseline claim. Unit persistence is mocked. Four added PostgreSQL cases use real HTTP metadata-import creation/inherited deletion or direct service operations. They commit creation, repeat a save without creating a duplicate audit event, then commit or roll back deletion. SQL readback checks target existence. Each canonical audit row matches the actual flushed UTF-8 log file; plaintext bearer material, stored keys and the fixture token code are absent. Existing seventeen authentication, password-restore and session cases remain passing. Committed fixtures are removed from the isolated test database after assertions.

Enable `audit.logger=on` and `audit.database=on`, keep the collector at effective INFO and route its records into the required retained collector. Provision the existing audit schema and permissions. CI selects and requires both new unit classes and the existing root suite; static definition checks do not claim hosted CI success.

An audit failure after target completion cannot undo a committed token mutation; Spring can log/suppress completion-callback exceptions. Sanitized failures carry no private provider/codec cause. No durable outbox, replay, alert transport, fsync or crash-survival guarantee is added. Direct SQL, bulk paths, alternative assigned-ID insertion, all denied attempts, production configuration/recovery and multi-node invalidation remain open. COMMITTED must not be interpreted as verified immediate revocation across every client/cache.

Twelve approved IDs now have some bounded both-sink evidence; none is declared fully accepted by that count. **FAU_GEN.1.1 remains Partial evidence.**
