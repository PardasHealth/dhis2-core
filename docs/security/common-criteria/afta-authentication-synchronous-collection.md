# Synchronous authentication audit collection

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-007, AE-008 and AE-009. Required sinks: both logs and audit database. Status: Partial evidence.** This hardens the [existing canonical authentication collector](afta-authentication-dual-sink.md).

## Gap and fix

`AuthenticationAuditListener` inherited Spring's default `supportsAsyncExecution()=true`. With an async application-event multicaster, publication could return while authentication success, failure or logout collection remained queued. Neither required sink had to be written before the publisher continued, and a storage failure could occur outside the publishing call.

The collector now overrides `supportsAsyncExecution()` to return `false`, keeping its own collection in the publishing thread. The existing independent database transaction and identical canonical log/database payload remain unchanged. Global executors, other listeners, configuration flags, logging levels and record fields are not changed.

Implementation: [`353eedbce7`](https://github.com/PardasHealth/dhis2-core/commit/353eedbce75378abee04f5123f9b67fdb1c92677).

| Code or check | Evidence |
| --- | --- |
| Canonical collector's synchronous override | [AuthenticationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationAuditListener.java) |
| Four new queued-executor controls and 13 existing cases | [17 unit checks](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/AuthenticationDualAuditTest.java) |
| Three queued-executor readbacks and seven existing HTTP/listener cases | [10 PostgreSQL/file checks](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, tested hashes and parent-baseline reproduction | [Execution record](../evidence/afta-authentication-synchronous-collection-2026-12-05.json) |

## Verification

**All 27 targeted tests passed, with zero failures, errors or skips.** The four new unit cases fail against the reviewed parent's collector, with zero errors/skips. That baseline retains the final test source and selects only the new queued-executor methods. Recorded hashes verify the parent production and identical baseline/final unit test versions.

Three unit cases configure a real Spring multicaster with a queue-only executor and verify success/failure/logout records are collected immediately without submitting queued work. The fourth rejects a database write and verifies a sanitized failure reaches the publisher under the default multicaster error policy.

Three added integration cases register the actual collector bean with a queued-executor multicaster, then read the PostgreSQL record and the matching flushed UTF-8 log-file payload before publication returns. They are isolated collector-dispatch tests, not a global async reconfiguration of the full HTTP application. The existing seven HTTP/listener/PostgreSQL cases remain passing. The two suites were already selected and required by CI; no workflow change was needed. Hosted CI success is not claimed.

## Remaining acceptance

A custom multicaster error handler may suppress listener exceptions; the synchronous override does not choose or prove a deployment-wide failure policy. Other application listeners can retain their own async behavior. Required sink flags, effective INFO levels, appenders, production collection, failure/recovery and all applicable provider paths still need verification.

No retry/outbox, durable failure-event store or crash guarantee is added. The same seven approved IDs retain some bounded both-sink evidence; this change adds no newly accepted event ID. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) remains the full scope. **`FAU_GEN.1.1` remains Partial evidence.**
