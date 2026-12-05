# Audit-context lifecycle collection in both required sinks

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-001 and AE-002. Required sinks: both logs and audit database. Status: Partial evidence.** This extends the [original context markers](afta-audit-context-lifecycle.md) with canonical collection and controlled file/PostgreSQL evidence. It does not redefine a context boundary as proof that the entire audit facility is healthy.

| Approved ID | Observed boundary | Canonical outcome and limit |
| --- | --- | --- |
| AE-001 | Own `ContextRefreshedEvent` or a start after stop | `READY` describes that context boundary; not all producer/broker/sink availability |
| AE-002 | Own `ContextStoppedEvent` | `STOPPED` describes Spring lifecycle stop returning; not a delivery-drain guarantee |
| AE-002 | Own `ContextClosedEvent` while active | `STOP_REQUESTED` before bean destruction; not completed shutdown |

## Implementation

`AuditLifecycleListener` retains the existing diagnostic marker and now publishes an immutable `AuditContextLifecycleEvent`. The signal contains only the owning context reference and selected lifecycle metadata. `AuditLifecycleRecordListener` in the service layer accepts only its own context's signal and generates `SECURITY_AUDIT_RECORD <JSON>`, plus an existing-table audit record when the respective global sinks are enabled. This keeps the Artemis module independent of the service implementation and avoids a circular dependency.

The canonical payload contains the AE ID, a per-transition record UUID, the producer's per-context UUID, original event timestamp in UTC, fixed SYSTEM actor, `APPLICATION_AUDIT_CONTEXT` facility, boundary and outcome. Log and database payloads are identical. Database records use API scope, SECURITY type, the AE ID as code, record UUID as UID and collector class as klass. Attributes retain correlation and outcome fields. The context ID/display name and the whole context/event object are not serialized.

Both listeners return `false` from `supportsAsyncExecution()`. This prevents a configured async multicaster from queuing either publication or collection beyond teardown. The producer's existing high ordering and transition lock remain in place. Duplicate notifications do not create extra transitions; propagated child events do not create parent records. Separately instrumented contexts retain separate context IDs.

Database writes reuse `SecurityAuditPersistence` and its `REQUIRES_NEW` transaction. Canonical records bypass the business audit matrix, JMS and the optional in-memory buffer. They are written before context bean destruction while database services remain available. No database migration or appender setting is changed.

Implementation: [`9c56669c69`](https://github.com/PardasHealth/dhis2-core/commit/9c56669c69f3ad406d90a4516ac29c7268e44bb6).

| Code or check | Evidence |
| --- | --- |
| Own-context transition production and synchronous publication | [AuditLifecycleListener](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditLifecycleListener.java) |
| Immutable boundary metadata | [AuditContextLifecycleEvent](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditContextLifecycleEvent.java) |
| Canonical collector and synchronous delivery | [AuditLifecycleRecordListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuditLifecycleRecordListener.java) |
| Existing independent transaction | [SecurityAuditPersistence](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SecurityAuditPersistence.java) |
| 7 collector, hierarchy, sink/failure and async controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/AuditLifecycleRecordTest.java) |
| 7 actual PostgreSQL/file-log lifecycle cases | [Lifecycle PostgreSQL tests](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/AuditLifecyclePostgresTest.java) |
| Authentication startup fixture and persisted-file compatibility | [7 HTTP/PostgreSQL checks](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, hashes and reproducible development regression | [Execution record](../evidence/afta-lifecycle-dual-sink-2026-12-05.json) |

## Verification

**All 60 targeted tests passed, with zero failures, errors or skips:** 7 collector, 10 existing lifecycle and 13 authentication unit cases; 7 lifecycle PostgreSQL cases; 7 authentication HTTP/PostgreSQL cases; and 16 existing H2 login-controller cases. Test totals overlap earlier executions and are not unique-test counts across the project.

The lifecycle PostgreSQL suite uses real Spring contexts, the transaction proxy, existing audit service/repository and the project's existing audit-table migration. A UTF-8 Log4j file appender writes temporary files with immediate flush. The tests read the files back and compare the payloads with persisted rows, including close-before-destruction, restart, parent/child isolation, rollback and async-multicaster cases. A PostgreSQL constraint rejection proves that a failed startup write yields visible fixed diagnostics without a database record or false both-sink success. Disabled-sink behavior is retained.

The queued-executor development regression failed before both listeners opted out of async execution: persistence was still absent when the lifecycle boundary returned. It can be reproduced from the final source by removing only those two override methods. The evidence records the intermediate source hashes, failed one-case report and exact reproduction scope; it is not presented as an executable baseline against the original parent commit, where the collector did not exist.

The authentication PostgreSQL fixture now provisions its audit schema before context readiness. Its existing seven HTTP/listener checks also read actual log files. Existing authentication field/sink and H2 login behavior remain compatible. CI selects and requires all six suites; hosted CI success is not claimed.

## Deployment and remaining acceptance

Enable `audit.logger=on` and `audit.database=on`. Keep `org.hisp.dhis.security.AuditLifecycleRecordListener` at effective INFO and route its canonical records to the required retained collector. Provision the existing audit schema and permissions. Original Artemis diagnostic markers are separate from these canonical records and do not substitute for database collection.

File readback in a disposable fixture is not proof of fsync, process-crash survival, a production collector or retention. A context ready/stop boundary does not attest all audit components, completed shutdown, delivery drain or abrupt termination. System-clock timestamps do not establish trusted time.

Serialization/storage failures use fixed markers and sanitized exceptions. A log record may exist when database storage fails. Spring may continue closing after reporting a listener failure; no retry queue is added and the failed delivery is not both-sink acceptance. Deployment must verify effective logging, failure/recovery, normal/abnormal lifecycle behavior and the required facility boundary.

The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) remains the full work scope. AE-001/AE-002 now have bounded both-sink collection evidence, alongside the [AE-007/008/009 evidence](afta-authentication-dual-sink.md). **Full per-event/provider/deployment acceptance remains open and `FAU_GEN.1.1` remains Partial evidence.**
