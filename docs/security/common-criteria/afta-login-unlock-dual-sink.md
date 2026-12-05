# Observed login-counter unlock records in both required sinks

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-011. Required sinks: both logs and audit database. Status: Partial evidence.** This records an explicit successful-login reset only when it atomically removes a previously locked local counter. It does not record passive expiry as an observed unlock.

## Trigger and atomic observation

The existing `registerSuccessfulLogin` clears the failed-login counter. A separate read followed by invalidation could race: two callers might both read a locked value and each claim an unlock, or a stale read could describe a value another operation already removed.

`Cache.invalidateAndGet` now returns exactly the value removed in one atomic operation. An absent entry returns empty, without the configured cache default. LocalCache uses its per-key entry processor; Redis uses one GET/DEL Lua operation and the existing key/value serialization; NoOpCache returns empty because it stores no counter. The default method explicitly rejects unsupported custom providers, as the existing atomic-update API does. Counter-cache extensions must implement the new operation before using this observed reset path.

With its owning Spring publisher, `DefaultUserService.registerSuccessfulLogin` uses that result and publishes `LoginUnlockEvent` only when the removed value was at or above the existing threshold of 4. Missing or below-threshold entries produce no unlock record. Concurrent clears have one winner. A standalone service without a publisher retains its original invalidation behavior and creates no audit event. Blocking policy, default enablement, threshold and expiry are not changed.

## Canonical collection and record

`LoginCounterEvent` provides immutable shared transition metadata for lockout and unlock signals. The existing `LoginLockoutAuditListener` now accepts that base type, filters to its own context and keeps synchronous collection. The AE-010 record contract is preserved. AE-011 uses the same canonical logger and existing `SecurityAuditPersistence` `REQUIRES_NEW` database transaction.

The AE-011 payload includes a correlation UUID, UTC event time, SYSTEM actor, `LOCAL_LOGIN_FAILURE_COUNTER` facility, UNLOCKED outcome, previous failed-attempt count, threshold, logical `failedAttempts=0` after removal and `resetReason=SUCCESSFUL_LOGIN_COUNTER_RESET`. That reason identifies the service entrypoint; it is not proof of an authenticated initiator. The account identifier remains explicitly `identitySource=COUNTER_KEY`, `identityVerified=false`, with no native subject UID, credentials or exception details.

Log/database payloads are identical. Database records retain API scope, SECURITY type, AE-011 as code, record UUID as UID and the existing collector class as klass. No migration or public unlock endpoint is added.

Implementation: [`d065908047`](https://github.com/PardasHealth/dhis2-core/commit/d0659080476bd0ff5e9f1e5d5ce04935195e0867).

| Code or check | Evidence |
| --- | --- |
| Atomic removal contract / local implementation | [Cache](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/Cache.java), [LocalCache](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/LocalCache.java) |
| Redis atomic GET/DEL and configured decoding | [RedisCache](../../../dhis-2/dhis-support/dhis-support-system/src/main/java/org/hisp/dhis/cache/RedisCache.java) |
| Observed reset and conditional publication | [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java) |
| Immutable transition / unlock signal | [LoginCounterEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginCounterEvent.java), [LoginUnlockEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginUnlockEvent.java) |
| Shared synchronous collector | [LoginLockoutAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginLockoutAuditListener.java) |
| 7 local/no-op cache controls | [Atomic cache tests](../../../dhis-2/dhis-api/src/test/java/org/hisp/dhis/cache/AtomicCacheUpdateTest.java) |
| 13 producer and 9 collector controls | [Counter tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/user/UserFailureCounterConcurrencyTest.java), [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/LoginLockoutAuditTest.java) |
| 9 real Redis cases | [Redis tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/cache/RedisAtomicCacheUpdateTest.java) |
| 9 PostgreSQL/file cases and 10 authentication compatibility cases | [Counter PostgreSQL tests](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/LoginLockoutPostgresTest.java), [Authentication tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands and tested source/report/log hashes | [Execution record](../evidence/afta-login-unlock-dual-sink-2026-12-05.json) |

## Verification

**All 57 targeted tests passed, with zero failures, errors or skips.** These are new feature and compatibility checks, not a claimed executable failing-parent baseline for APIs/signals absent from the parent.

Local/no-op and producer controls verify no invented default-value removal, one concurrent winner, no unlock for absent/below-threshold values, and no unlock when removal fails. Existing lockout, counter, reset and sink controls remain passing. Collector cases verify the AE-011 previous/cleared counts, explicit unverified identity, identical canonical payloads and synchronous dispatch for both transition types.

The Redis suite verifies serialized counter removal, one winner across independent clients, an in-flight update retry starting from the post-reset default instead of resurrecting the removed count, and visible failure when removed bytes cannot yield a decoded value. Existing update/expiry controls remain passing. The Lua operation uses existing Redis scripting support rather than adding a GETDEL-version dependency.

The PostgreSQL fixture uses the real local-cache counter/service path and transaction proxy, with unrelated user-service collaborators mocked. Readback compares actual flushed UTF-8 files with persisted payloads. It now checks lock/reset/relock, concurrent clears, synchronous unlock collection, caller rollback and rejected unlock writes alongside the existing lockout cases. The ten authentication HTTP/listener cases verify root-context compatibility. All six suites were already selected and required by CI; no workflow change was needed. Hosted CI success is not claimed.

## Failure and remaining acceptance

Counter removal precedes audit publication/storage. A rejected write leaves the counter cleared, emits a fixed failure marker and propagates a sanitized delivery error; it does not establish both-sink success or restore the old counter. A later reset of the absent key does not replay the failed event. Redis decoding can also fail after removal. No atomic cache/database transaction, durable outbox, automatic replay or crash/cluster ordering guarantee is added.

Enable the applicable blocking policy and both existing audit sink switches; keep `org.hisp.dhis.security.LoginLockoutAuditListener` at effective INFO and route its records into the required retained collector. Provision the existing audit schema/permissions. These tests establish controlled file readback, not fsync, process-crash survival, a production collector or a complete provider authentication sequence.

The native counter currently expires after 15 minutes from a write through `DefaultCacheProvider`. Passive expiry, provider/platform/admin unlocks, actual deployment collection, delivery recovery and complete cross-node semantics still need separate implementation/acceptance. An AE-011 service-reset record must not be used as evidence that those other unlock paths are covered. Other authentication listeners keep their existing scheduling policy.

Nine approved IDs now have some bounded both-sink evidence: AE-001/002, AE-004/005, AE-007/008/009, AE-010 and AE-011. This is not nine fully accepted events. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) remains the full scope. **`FAU_GEN.1.1` remains Partial evidence.**
