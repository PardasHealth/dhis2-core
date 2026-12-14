# FRU_FLT.1.1 — Fault tolerance

Selected row 52. Gap / evidence not established. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Audit retry/dead-letter recovery provides limited subsystem evidence, not a selected whole-application fault-tolerance guarantee. A concurrent-admission follow-up makes the optional audit buffer capacity and duplicate checks atomic with processing/requeue; overflow still publishes directly and failures propagate without evicting buffered records. Local concurrency/recovery tests do not establish full fault tolerance. Missing or blank audit destinations now fail publication instead of returning success; the optional scheduler retains the event and a local test delivers it after mapping repair. No live reload or durable delivery guarantee is established. Audit object serialization failure now aborts direct/buffered publication rather than returning a null payload. A fixed error marker excludes serializer exception details; actual audit coverage and whole-application fault policy remain open.

## Acceptance and residual risk

Define required degraded functions/fault classes; demonstrate service/data behavior under the chosen database, broker, disk and node failures.

### FRU_FLT.1.1-AC-001 · HIGH · Blocked

Define required degraded functions/fault classes; demonstrate service/data behavior under the chosen database, broker, disk and node failures.

Selected Fault tolerance control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/AbstractAuditConsumer.java` — `class AbstractAuditConsumer`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditScheduler.java` — `class AuditScheduler`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditProducerSupplier.java` — `public void publish(`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/legacy/DefaultAuditObjectFactory.java` — `private String toJson(`

### Changes and checks

- [`7318e85b9d`](https://github.com/PardasHealth/dhis2-core/commit/7318e85b9d628c29d25705c96d0414e5264b948c) [afta-audit-buffer-capacity.md](../afta-audit-buffer-capacity.md)
- [`376bd531a2`](https://github.com/PardasHealth/dhis2-core/commit/376bd531a2103e6ed0da6a98e1b74c36b11d130b) [afta-audit-destination-failure.md](../afta-audit-destination-failure.md)
- [`532ef82f92`](https://github.com/PardasHealth/dhis2-core/commit/532ef82f92eae405f042099435ef7102095e2269) [afta-audit-payload-failure.md](../afta-audit-payload-failure.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
