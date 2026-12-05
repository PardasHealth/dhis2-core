# Password restore records at transaction completion

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-012. Required sinks: both logs and audit database. Status: Partial evidence.** This adds bounded collection for internal recovery/invitation restores, building on the [empty-input outcome safeguard](afta-password-restore-empty-input.md).

## Producer and transaction boundary

After proof validation and empty-input rejection, `DefaultUserService.restore` publishes immutable `PasswordRestoreEvent` metadata before it mutates the user or calls the encoder/store. The signal contains only the owning publisher, target UID and restore type; it carries no password, restore token, hash or User object. It is emitted only for internal-password restores. Rejected proofs, external-authentication restores and other password-change methods remain outside this producer.

`PasswordRestoreAuditListener` accepts only its owning context's signal and opts out of async dispatch so it can observe the publishing transaction. It snapshots sink switches and the transaction's read-only flag. With an active Spring transaction/synchronization, it waits for `afterCompletion`; it does not write a success record while the restore is merely staged.

| Observation | Canonical outcome and meaning |
| --- | --- |
| Enclosing transaction committed without a read-only/savepoint warning | `COMMITTED` reports that transaction boundary |
| Enclosing transaction rolled back | `ROLLED_BACK` describes a staged attempt, not a persisted password change |
| A savepoint rollback was observed before an outer commit | `SAVEPOINT_ROLLBACK_OBSERVED`; no ordinary committed-change confirmation |
| Read-only context reported a commit | `COMMITTED_READ_ONLY_CONTEXT`; not ordinary change confirmation |
| Completion status unknown | `COMPLETION_UNKNOWN` |
| No active observable transaction | `TRANSACTION_UNVERIFIED` |

Any observed savepoint rollback conservatively downgrades confirmation, even if a later child savepoint was unrelated to this operation. `completionScope=ENCLOSING_SPRING_TRANSACTION` makes the observed boundary explicit. The collector does not re-read production passwords/hashes to independently attest physical state.

## Record and sinks

The canonical payload contains AE-012, a record UUID, collection/completion `occurredAt`, source `stagedAt`, SYSTEM actor, `initiatorVerified=false`, `INTERNAL_PASSWORD_RESTORE` operation, restore type, outcome and transaction-observation flags. A present target UID is labelled `RESTORE_ARGUMENT_UID`; a missing target is explicitly unresolved. This identifies the service action and staged target, not an authenticated initiator. UTC timestamps use the system clock and do not establish trusted time.

The identical JSON goes to `SECURITY_AUDIT_RECORD <JSON>` and the existing audit table when each selected global sink is enabled. Database records use API scope, SECURITY type, AE-012 as code, record UUID as UID, the collector class as klass, SYSTEM as creator and selected outcome/correlation attributes. Existing `SecurityAuditPersistence` uses `REQUIRES_NEW` after completion. No migration, password policy or public endpoint is added; canonical collection bypasses the business matrix/JMS.

Implementation: [`48df07a919`](https://github.com/PardasHealth/dhis2-core/commit/48df07a91964b536bea1a10cd10f278db5cdc4d5).

| Code or check | Evidence |
| --- | --- |
| Validated internal producer before mutation | [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java) |
| Credential-free stage metadata | [PasswordRestoreEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PasswordRestoreEvent.java) |
| Synchronous completion registration and canonical collection | [PasswordRestoreAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PasswordRestoreAuditListener.java) |
| 9 producer/outcome and 13 transaction/sink/privacy controls | [Producer tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/user/PasswordRestoreOutcomeTest.java), [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/PasswordRestoreAuditTest.java) |
| 8 controlled PostgreSQL target-store/file cases | [Transaction fixture](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/PasswordRestorePostgresTest.java) |
| 15 production-root PostgreSQL cases, including real Hibernate rollback collection | [Native-store and authentication tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, tested source/report/log hashes | [Execution record](../evidence/afta-password-restore-dual-sink-2026-12-05.json) |

## Verification

**All 45 targeted tests passed, with zero failures, errors or skips.** This is a new signal/collector feature with controlled tests, not a claimed executable failing-parent baseline. The earlier empty-input defect retains its own historical failing-parent evidence.

Unit cases verify metadata publication before mutation, no signal for rejected/external restores, and a stage signal before store failure. Collector cases verify deferred completion, commit/rollback/unknown/read-only/no-transaction/savepoint classifications, context isolation, sink flags, async safety and sanitized serialization/storage failures.

The eight-case PostgreSQL fixture uses the real service, Spring transaction proxy, completion collector and existing audit repository/schema. Its target UserStore is a **controlled SQL adapter over a fixture table**, and its PasswordManager adapter delegates to real BCrypt at test cost. It is not the production Hibernate user store or deployment algorithm configuration. Actual flushed UTF-8 files are read back and matched with audit rows. Cases cover recovery/invitation commits, rollback, nested savepoint rollback followed by outer commit, target-store failure, rejected audit storage, async registration and rejected inputs.

The web fixture uses the **production Hibernate user store**. Its new case stages a valid restore, verifies no record before completion, rolls back the native transaction and observes matching ROLLED_BACK audit/file records afterward. Existing real proof/password persistence controls and authentication cases remain passing. Test cleanup also removes restore audit rows left by prior rollback callbacks. Native ORM committed flows, all providers and production collection still need acceptance. CI selects and requires the new collector/transaction suites alongside existing producer/native-store tests; hosted CI success is not claimed.

## Failure and remaining acceptance

A password transaction can commit while subsequent audit storage fails. The controlled rejection test verifies that the target password changes and proof is consumed while the audit table has no restore record; a fixed failure marker remains visible. Spring can report/suppress an `afterCompletion` exception, so a returned service result is not proof of both-sink delivery. No target rollback, durable outbox, automatic replay or crash guarantee is added. Partial log-only delivery is not accepted as both sinks.

Enable `audit.logger=on` and `audit.database=on`, keep `org.hisp.dhis.security.PasswordRestoreAuditListener` at effective INFO and route its records into the required retained collector. Provision the existing audit schema/permissions. File flush readback is not fsync, process-crash survival, a production collector or a complete provider sequence.

Complete self-service/administrator password-change paths, external realms, rejected-proof/failure cases not entering this producer, production Hibernate committed-flow evidence, actual collectors and failure recovery remain open. Ten approved IDs now have some bounded both-sink evidence; that is not ten fully accepted events. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) remains the full scope. **`FAU_GEN.1.1` remains Partial evidence.**
