# Allowlisted security-setting writes in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-054, five-key native PUT subset. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent [actual-row deletion collection](afta-security-setting-deletes-dual-sink.md) adds deletion and empty-value PUT evidence for the same allowlist. The PUT results below retain their original scope; other settings and effective policy/cache/cluster behavior remain open.

## Accepted writes with keys, not values

`HibernateSystemSettingStore.put` uses native SQL, bypassing ordinary Hibernate audit callbacks. It now stages an API event only after an update or insert returns positive affected rows for one of five fixed keys:

- `minPasswordLength`
- `maxPasswordLength`
- `keyAccountRecovery`
- `keyLockMultipleFailedLogins`
- `keyCanGrantOwnUserAuthorityGroups`

The original update-then-insert SQL, service validation, authority checks and cache behavior are retained. The Spring-managed store obtains its publisher through ApplicationEventPublisherAware without changing its constructor. Standalone stores without a publisher retain their write behavior; that is not audited application acceptance.

`SecuritySettingMutationEvent` rejects arbitrary/confidential keys and nonpositive counts. It contains only the allowlisted key and SQL row count; it has no setting value, prior/current map, secret or credential field. `SecuritySettingMutationAuditListener` synchronously captures a native security-context UID before completion and records PUT_REQUEST with SQL_SETTING_PUT_RESULT scope, settingKey, affectedRows and separate transaction outcomes. SYSTEM and initiatorVerified=false distinguish contextual identity from independent attribution proof. No username/name, session identifier or opaque-provider data is read for attribution.

Canonical INFO log JSON and audit data match under existing global sink switches and REQUIRES_NEW persistence. Commit/rollback/unknown/read-only/savepoint/unverified outcomes remain separate. A repeated same-value write is still an accepted SQL write and gets a separate record; this is not a semantic before/after value delta or proof that policy propagated to all callers.

Implementation: [`223b617bc8`](https://github.com/PardasHealth/dhis2-core/commit/223b617bc87ca2f907452e04f1928f61a432827e). No schema, endpoint or authorization-policy change is required. Mockito is added only as a settings-module test dependency.

| Code or check | Evidence |
| --- | --- |
| Positive native setting-write producer | [Settings store](../../../dhis-2/dhis-services/dhis-service-setting/src/main/java/org/hisp/dhis/setting/hibernate/HibernateSystemSettingStore.java) |
| Fixed key/positive-row API event without values | [API event](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/setting/SecuritySettingMutationEvent.java) |
| Native actor snapshot and both canonical sinks | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SecuritySettingMutationAuditListener.java) |
| Existing validation and update/delete/cache paths | [Settings service](../../../dhis-2/dhis-services/dhis-service-setting/src/main/java/org/hisp/dhis/setting/DefaultSystemSettingsService.java) |
| 22 completion/sink/key/privacy/row-count controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/SecuritySettingMutationAuditTest.java) |
| 11 update/insert/no-row/failure/key-exclusion controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-setting/src/test/java/org/hisp/dhis/setting/hibernate/SecuritySettingMutationStoreTest.java) |
| 138 PostgreSQL/file cases including fifteen added setting cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-security-setting-writes-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 171 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Twelve native positive cases cover password-minimum and failed-login-locking keys through the service, single-key HTTP and bulk HTTP paths, committed and rolled back. Each repeats the write, exercising insert then update; mixed maps also write an excluded nonsecurity key. Independent SQL checks setting existence/value while every target audit row exactly matches the actual flushed UTF-8 file. Canonical payloads have no value/settings/password fields or nonsecurity marker. Three rejected key/value/authority requests produce no accepted-write records or target rows. This does not establish denial-event collection.

The previous 123 native cases remain passing. Unit query/config/transport/persistence collaborators are mocked. The native fixture explicitly clears existing global/thread-local settings caches for test isolation; it does not establish rollback/cache coherence or effective policy propagation. H2 was not rerun because the SQL statement is unchanged. CI selects and requires both new classes and the root suite; static definition checks do not claim hosted CI success.

Deletion, the other system/security settings, confidential credential settings, direct/external SQL and provider contexts remain unverified. This is not audit deployment-configuration modification under AE-003; server file/environment changes need separate acceptance. Enable both global sinks, effective INFO and retained collection for the existing audit schema/file. Real container behavior, cluster invalidation and production recovery remain open.

An event can observe a positive write before later work fails; read the enclosing outcome with its SQL-result scope. Publication/audit failure can leave completed writes without durable collection. An audit write after target completion cannot undo a committed setting write; Spring can log/suppress callback failures. No durable outbox, loss-free capture, replay, alert transport, fsync, crash survival, production recovery or cluster invalidation guarantee is added. **FAU_GEN.1.1 remains Partial evidence.** Twenty-one approved IDs now have some bounded both-sink evidence, not twenty-one fully accepted events.
