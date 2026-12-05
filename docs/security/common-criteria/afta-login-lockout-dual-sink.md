# Login-lockout threshold records in both required sinks

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-010. Required sinks: both logs and audit database. Status: Partial evidence.** This implements collection for the existing local login-failure counter transition, not every provider's account-lockout mechanism.

Current follow-up: [observed explicit unlock collection](afta-login-unlock-dual-sink.md) adds atomic local/Redis remove-and-return and shared counter-transition metadata. The AE-010 record contract is preserved; the original implementation/execution below remain historical.

## Trigger and implementation

`DefaultUserService.registerFailedLogin` already updates the configured counter atomically and `isLocked` treats a count of **4 or more** as locked. It now publishes one immutable `LoginLockoutEvent` when the committed update result equals the existing `LOGIN_MAX_FAILED_ATTEMPTS` threshold. Publication is outside the retryable update callback, so cache-conflict retries do not publish provisional or duplicate transitions. Later counts above the threshold do not create another record. An existing successful-login reset permits another future threshold transition.

The producer receives its owning Spring publisher through `ApplicationEventPublisherAware`, without changing its constructor. Standalone instances with no publisher retain their original counter behavior. `LoginLockoutAuditListener` accepts only its own context's event and opts out of async dispatch. It emits `SECURITY_AUDIT_RECORD <JSON>` and uses the existing `SecurityAuditPersistence` `REQUIRES_NEW` transaction for the identical database payload when each global sink is enabled.

The record contains AE-010, a correlation UUID, UTC event time, fixed SYSTEM actor, `LOCAL_LOGIN_FAILURE_COUNTER` facility, counter identifier, committed count, threshold and LOCKED outcome. The identifier is explicitly labelled `identitySource=COUNTER_KEY`, `identityVerified=false`; no native subject UID or authenticated initiator is invented. Credentials and authentication exception details are not read. Database records use API scope, SECURITY type, AE-010 as code, record UUID as UID and collector class as klass. No migration or authentication-policy change is added.

Implementation: [`82ee622663`](https://github.com/PardasHealth/dhis2-core/commit/82ee62266351e2e32f3ba64379f558680ed80b24).

| Code or check | Evidence |
| --- | --- |
| Committed threshold detection and original reset/lock behavior | [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java) |
| Immutable selected metadata | [LoginLockoutEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginLockoutEvent.java) |
| Synchronous canonical collector | [LoginLockoutAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginLockoutAuditListener.java) |
| 9 threshold, concurrency, callback-retry and existing counter controls | [Counter tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/user/UserFailureCounterConcurrencyTest.java) |
| 7 payload, context, sink/failure and async controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/LoginLockoutAuditTest.java) |
| 6 production counter/collector PostgreSQL and actual log-file cases | [Lockout PostgreSQL tests](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/LoginLockoutPostgresTest.java) |
| 10 existing authentication HTTP/listener/PostgreSQL cases | [Compatibility tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, tested source/report/log hashes | [Execution record](../evidence/afta-login-lockout-dual-sink-2026-12-05.json) |

## Verification

**All 32 targeted tests passed, with zero failures, errors or skips.** These are new feature and compatibility checks; no executable failing-parent baseline is claimed for a signal/collector that did not exist in the parent.

Unit cases verify one event on threshold crossing, no extra event above it, reset/relock, concurrent crossing, no event on failed atomic update, and no publication inside a callback invoked twice before its committed result. Existing login, recovery, MFA-disable, blocking-disabled and reset controls remain passing. Collector cases verify the unverified-identity label, identical canonical payloads, context isolation, sink flags, visible sanitized storage failures and async safety.

The PostgreSQL fixture uses real Spring ownership and transaction proxies, the real `DefaultUserService` counter path with a real local cache, existing audit service/repository/schema and a flushed UTF-8 file appender. Unrelated user-service collaborators are mocked; this is not a full provider authentication test. Six cases verify threshold timing and one record, reset/relock, concurrent crossing, caller rollback survival, async collection and rejected database storage. File contents are read back and matched with persisted payloads. The existing ten authentication HTTP/listener cases verify root-context compatibility. CI selects and requires the new collector/PostgreSQL suites and the existing counter suite; hosted CI success is not claimed.

## Failure and deployment limits

Enable the existing failed-login blocking policy when applicable, plus `audit.logger=on` and `audit.database=on`. Keep `org.hisp.dhis.security.LoginLockoutAuditListener` at effective INFO and route its records into the required retained collector. Provision the existing audit schema and permissions. This implementation changes no threshold, default enablement, cache expiry or authentication rule.

The cache update commits before audit publication. A rejected audit write leaves the counter locked, emits a fixed failure marker and propagates a sanitized exception. It does not roll back the cache or establish both-sink success. Later failures above the threshold do not replay the lost record. No durable outbox, automatic retry or atomic cache/database transaction is added; recovery and crash/cluster guarantees remain open.

SYSTEM describes the automatic counter action; the counter key can be an attempted account identifier and is not proof that a native account exists or the initiator is authenticated. Provider/platform lockouts, recovery/MFA-disable counters, passive expiry, distributed-cache/multiple-node delivery and actual production collection need separate verification. This synchronous collector does not change the scheduling of other authentication listeners. AE-011 unlock records are still open.

Eight approved IDs now have some bounded both-sink evidence: AE-001/002, AE-004/005, AE-007/008/009 and AE-010. This is not eight fully accepted events. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) remains the full scope. **`FAU_GEN.1.1` remains Partial evidence.**
