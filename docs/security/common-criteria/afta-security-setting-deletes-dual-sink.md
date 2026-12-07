# Security setting deletion records in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-054, five-key deletion subset. Required sinks: both logs and audit database. Status: Partial evidence.**

## Actual deleted names and preserved counts

The [five-key PUT producer](afta-security-setting-writes-dual-sink.md) left deletion separate. `HibernateSystemSettingStore.delete` now retains the original target predicate while returning actual deleted names in the same statement. PostgreSQL uses DELETE RETURNING; H2 uses OLD TABLE. The returned integer remains the total deleted-row count, including excluded nonsecurity rows, preserving the service's count-based invalidation decision. Missing requested keys, repeated deletes and empty sets produce no change observations.

Each allowlisted returned name stages one event with DELETE, affectedRows=1 and SQL_SETTING_DELETE_RETURNED_ROW scope. Nonallowlisted returned names still count as deleted but never become canonical targets. The API event preserves default PUT_REQUEST construction; the shared collector preserves the separate PUT result scope and existing sink/completion controls. Key and native-context UID metadata are captured without setting values, prior/current maps, secrets or arbitrary keys. SYSTEM and initiatorVerified=false retain contextual-attribution limits.

Synchronous enclosing completion writes identical canonical log/database JSON under existing global sink switches and REQUIRES_NEW persistence. Commit/rollback/unknown/read-only/savepoint/unverified outcomes remain separate. Deleting a stored row is not proof that every runtime caller restored its default policy or that caches were synchronized.

Implementation: [`9513200908`](https://github.com/PardasHealth/dhis2-core/commit/951320090851db644dd2dcd6e1dc10c1fa886b79). No schema, endpoint or authorization-policy change is required. The allowlist remains minPasswordLength, maxPasswordLength, keyAccountRecovery, keyLockMultipleFailedLogins and keyCanGrantOwnUserAuthorityGroups.

| Code or check | Evidence |
| --- | --- |
| Actual deleted names and preserved integer count | [Settings store](../../../dhis-2/dhis-services/dhis-service-setting/src/main/java/org/hisp/dhis/setting/hibernate/HibernateSystemSettingStore.java) |
| Separate DELETE and default PUT_REQUEST API event | [Event](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/setting/SecuritySettingMutationEvent.java) |
| Own-context/native-UID completion and both sinks | [Collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SecuritySettingMutationAuditListener.java) |
| Service deletion, empty-value PUT and cache decisions | [Settings service](../../../dhis-2/dhis-services/dhis-service-setting/src/main/java/org/hisp/dhis/setting/DefaultSystemSettingsService.java) |
| 25 completion/sink/scope/key/privacy controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/SecuritySettingMutationAuditTest.java) |
| 19 update/insert/delete/count/no-op/failure/filter controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-setting/src/test/java/org/hisp/dhis/setting/hibernate/SecuritySettingMutationStoreTest.java) |
| Two real mapped Hibernate/H2 deletion cases | [H2 tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/SecuritySettingDeleteH2Test.java) |
| 154 PostgreSQL/file cases including sixteen added deletion cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-security-setting-deletes-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 200 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Sixteen native PostgreSQL cases cover password-minimum and failed-login-locking keys through service delete, service empty-value PUT, single-key HTTP DELETE and bulk HTTP DELETE, committed and rolled back. Requests repeat deletion and, where applicable, include an excluded nonsecurity key and absent allowlisted key. Only the actually removed security key has a deletion record. Independent SQL checks row existence/restoration and excluded-row behavior; the audit payload exactly matches the actual flushed UTF-8 file and contains no values or excluded marker. The previous 138 native cases remain passing.

H2 tests use the real mapped SystemSetting Hibernate session/factory, real SQL and transactions with a mocked publisher. They verify the total count, key filtering, absent/repeated/empty requests, rollback and an unaffected row. This is SQL/ORM compatibility, not canonical sink delivery in a full H2 application. Unit query/config/transport/persistence collaborators are mocked. CI selects and requires the new H2 class and existing suites; static definition checks do not claim hosted CI success.

The native fixture clears existing global/thread-local settings caches for isolation. Effective policy restoration, rollback/global/thread/query-cache coherence, clustered invalidation and real-container behavior remain unverified. Other/credential settings, direct/external SQL, provider attribution and audit file/environment configuration (AE-003) remain separate acceptance work. Enable both global sinks, effective INFO and retained collection for the existing audit schema/file.

Publication/audit failure can interrupt remaining row collection. An audit write after target completion cannot undo a committed deletion; Spring can log/suppress callback failures. No durable outbox, loss-free batch capture, replay, alert transport, fsync, crash survival, production recovery or cluster invalidation guarantee is added. **FAU_GEN.1.1 remains Partial evidence.** Twenty-one approved IDs have some bounded both-sink evidence, not full acceptance.
