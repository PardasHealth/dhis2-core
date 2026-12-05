# Audit-context lifecycle records

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Status: Partial evidence.** This adds verified local lifecycle records for the application context hosting audit components. It does not prove that the entire audit facility is operational or that its records are durably collected.

Current follow-up: [AE-001/AE-002 canonical collection in both sinks](afta-lifecycle-dual-sink.md) adds typed synchronous publication, database persistence and actual log-file/PostgreSQL verification. The local-marker implementation and original execution below remain historical context.

The [audit-generation survey](afta-audit-generation-survey.md) had no dedicated lifecycle acceptance evidence. The new component listens to the owning Spring application's context events and writes to `org.hisp.dhis.artemis.audit.AuditLifecycleListener` at INFO through the existing logging configuration. It runs before ordinary shutdown listeners, and the close event is recorded before context bean destruction.

| Actual boundary | Record | Meaning |
| --- | --- | --- |
| `ContextRefreshedEvent` | `START`, `READY` | Context refresh completed; not a broker/sink health assertion |
| `ContextStartedEvent` after a stop | `START`, `READY` | Context lifecycle restarted |
| `ContextStoppedEvent` | `STOP`, `STOPPED` | Spring lifecycle stop returned; not an audit-delivery drain guarantee |
| `ContextClosedEvent` while active | `STOP`, `STOP_REQUESTED` | Close notification before teardown; completed shutdown is not asserted |

Each record includes `facility=APPLICATION_AUDIT_CONTEXT`, `actor=SYSTEM`, a per-listener UUID, the event's timestamp rendered in UTC and its boundary/outcome. No context ID/display name, user credentials or audit payload is read into the record. The UUID correlates one context's records, including stop/restart cycles; it is not a permanent node ID. A synchronized state transition prevents duplicate START/STOP messages. Child events that propagate into a parent are ignored by that parent's listener; separately instrumented contexts have separate IDs.

Example shape (values are illustrative):

```text
AUDIT_LIFECYCLE event=START facility=APPLICATION_AUDIT_CONTEXT actor=SYSTEM instanceId=<uuid> timestamp=<UTC-instant> boundary=ContextRefreshedEvent outcome=READY
AUDIT_LIFECYCLE event=STOP facility=APPLICATION_AUDIT_CONTEXT actor=SYSTEM instanceId=<same-uuid> timestamp=<UTC-instant> boundary=ContextClosedEvent outcome=STOP_REQUESTED
```

The original diagnostic markers do not depend on the in-memory buffer, JMS or database. Typed boundary signals now also support canonical collection through the service layer before destruction, using independent database transactions and the configured global sinks. They follow the existing INFO logger/appender policy independently of `audit.logger`/`audit.database`, which select business audit sinks. No patient data or business audit payload is added to this category. This patch does not change logging levels, invent a failure/shutdown guarantee, impose a new startup failure policy or migrate the database.

Implementation: [`b3e67893b2`](https://github.com/PardasHealth/dhis2-core/commit/b3e67893b2b3f06196964fd0c189ca1787e60abc).

| Code or check | Evidence |
| --- | --- |
| Own-context lifecycle handling, correlation, state transitions and early order | [AuditLifecycleListener](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditLifecycleListener.java) |
| Actual Spring refresh/start/stop/close, failure, hierarchy, destruction and log-level controls | [10 lifecycle tests](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/AuditLifecycleListenerTest.java) |
| Existing locale selection and configuration/dispatch controls | [Locale tests](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixLocalePolicyTest.java), [configuration tests](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurerTest.java), [manager test](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/AuditManagerTest.java) |
| Exact commands, tested hashes and report hashes | [Execution record](../evidence/afta-audit-context-lifecycle-2026-12-05.json) |

**All 37 targeted tests passed: 10 lifecycle, 15 locale, 11 configuration and 1 manager case**, with zero failures, errors or skips. The lifecycle tests use real `AnnotationConfigApplicationContext` instances and capture actual Log4j output. They verify correlated timestamped records, stop/restart transitions, duplicate notifications, parent/child isolation, distinct context IDs, failed refresh without false readiness, close-before-start, record-before-bean-destruction, exclusion of supplied context names and INFO-level suppression. CI selects and requires all four suites; hosted CI success is not claimed. This is a new component, so no executable before-fix baseline or failing-before claim is recorded.

Deployment acceptance must retain this logger at INFO, verify its appenders/collector and preserve the lifecycle records according to the selected policy. Filtering, disabled logging, storage exhaustion, asynchronous appender loss, failed startup, SIGKILL and power loss remain outside this local emission guarantee. Monitoring must detect missing/abnormal lifecycle sequences; a close request does not prove final shutdown or delivery drain. The event timestamp uses the system clock and does not establish trusted time.

The user has now approved [62 events](afta-fau-gen-1-1-approved-events.md) and required both logs and audit-database collection. [Canonical lifecycle collection](afta-lifecycle-dual-sink.md) now verifies controlled file-log and PostgreSQL records for AE-001/AE-002. Full audit-facility semantics, production collection and required security-action coverage remain open. Tests do not start a production DHIS2 server, broker or database or demonstrate deployment retention, crash recovery or multiple nodes. **Row 1 remains Partial evidence; no full AFTA requirement is closed.**
