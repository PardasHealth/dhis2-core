# Audit consumer processing-failure diagnostics

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-006. Required sinks: both logs and audit database. Status: Partial evidence.** This fixes unsafe failure diagnostics and verifies existing delivery recovery. It does not establish both-sink collection of the failure event.

## Problem and change

`AbstractAuditConsumer` logged the raw storage/provider exception and attached it as the cause of the exception sent to JMS error handling. SQL, audited values or credentials embedded in that exception could therefore reach ordinary diagnostics and downstream error handlers.

Generic processing exceptions now emit only:

```text
AUDIT_DELIVERY_FAILURE eventId=AE-006 scope=METADATA reason=PROCESSING_FAILURE action=FAIL_DELIVERY
```

The scope is the enum supplied by the receiving listener; it is not copied from an exception or an unvalidated payload. The consumer throws a fresh `IllegalStateException("Audit message processing failed")` with no cause or suppressed exception. Processing still fails visibly, so the existing broker rollback/redelivery/dead-letter behavior continues. No broker retry, quarantine or acknowledgment policy is changed. Invalid-payload parsing/encoding failures retain their separate sanitized marker.

Implementation: [`50456e4553`](https://github.com/PardasHealth/dhis2-core/commit/50456e45532aadc25287df74871c44e26ab0cb2e).

| Code or check | Evidence |
| --- | --- |
| Fixed marker and fresh processing exception | [AbstractAuditConsumer](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/AbstractAuditConsumer.java) |
| SQL/nested/suppressed and JMS-provider diagnostic checks | [2 privacy regressions](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/test/java/org/hisp/dhis/audit/AuditConsumerFailureDiagnosticsTest.java) |
| Storage failure still escapes; malformed payload is rejected | [2 existing failure controls](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/test/java/org/hisp/dhis/audit/AbstractAuditConsumerFailureTest.java) |
| Strict payload/valid data behavior | [8 validation cases](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/test/java/org/hisp/dhis/audit/AuditMessageValidationTest.java) |
| PostgreSQL permissions, connection recovery, real broker redelivery and dead-letter replay | [4 PostgreSQL/JMS cases](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/AuditStorageDeliveryRecoveryTest.java) |
| Exact commands, tested hashes and failing-parent reproduction | [Execution record](../evidence/afta-audit-consumer-failure-diagnostics-2026-12-05.json) |

## Verification

**All 16 targeted tests passed, with zero failures, errors or skips.** The same new two-case suite fails both cases against the reviewed parent's consumer, with zero errors/skips. That baseline retains the final test fixture and test-only SLF4J/Log4j binding; it does not claim the new tests existed in the parent. Evidence verifies the parent production hash and identical baseline/final test and binding hashes.

Privacy checks capture real Log4j events, verify the fixed ERROR marker has no throwable and inspect the propagated exception's stack for synthetic private values. The test module now declares a test-only logging binding so these checks exercise logging rather than a no-op facade. This does not change deployed logging dependencies.

The PostgreSQL/JMS suite verifies transient INSERT denial followed by redelivery and successful storage; sustained denial through five deliveries, dead-letter retention and replay after permissions recover; terminated connections and fresh-connection recovery; and append-only/denied-read controls. JMS error handlers now receive the generic cause-free processing failure. Direct service/repository failures retain their previous behavior. CI selects and requires the new suite; hosted CI success is not claimed.

## Collection limits and remaining work

The marker is local failure visibility, not a canonical `SECURITY_AUDIT_RECORD`. The consumer does not recursively try to store a failure record in the database that just rejected a write. No durable failure-event spool/outbox or alert delivery is added. A working logger, actual retained collector, recovery recording in the audit database and the full selected storage/processing failure set still need implementation and deployment evidence. These tests do not establish file/remote collection, crash durability or both-sink AE-006 acceptance.

### Related AE-003 configuration review

[DefaultDhisConfigurationProvider](../../../dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/DefaultDhisConfigurationProvider.java) loads `dhis.conf` during initialization and substitutes environment variables. `ConfigurationKey` defines the audit sinks, matrices and integrity settings; the audit matrix and consumers read them. Reading settings at startup does not establish an actor-attributed **audit configuration modification** event. The provider exposes mutable cached `Properties`, so this review does not claim all changes are external or that runtime configuration is immutable.

AE-003 remains open for applicable file/deployment and in-process mutations, actor/outcome attribution, effective-setting verification and matching collected records in both required sinks. A startup marker or difference between two snapshots alone does not establish who changed a setting. Do not serialize the configuration file or secret integrity key into audit evidence.

The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) and its both-sink selection remain authoritative. Seven other IDs have some bounded both-sink evidence, not full acceptance. **`FAU_GEN.1.1` remains Partial evidence.**

Subsequent [AE-003 configuration-boundary review](afta-audit-configuration-change-review.md) expands the related source analysis to actual mutable-property usage, cached versus per-event settings, initialization-only read registration, integrity and log routing. It adds no modification-event execution acceptance or implementation-count change.
