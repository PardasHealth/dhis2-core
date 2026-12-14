# FPT_STM.1.1 — Reliable time

Selected row 49. Gap / evidence not established. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The user service and audit repository consume application/JVM time. This is not evidence that the time source is reliable. The optional in-memory audit buffer now measures elapsed time with System.nanoTime and orders entries by actual expiry, avoiding wall-clock adjustment delays and newer-entry head blocking. This bounded fix does not establish trusted UTC or complete clock policy.

## Acceptance and residual risk

Document clock authority, synchronization, access control and allowed drift; test rollback, skew and failure for audit/session/token behavior.

### FPT_STM.1.1-AC-001 · HIGH · Blocked

Document clock authority, synchronization, access control and allowed drift; test rollback, skew and failure for audit/session/token behavior.

Selected Reliable time control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public void setLastLogin(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public List<Audit> query(`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/QueuedAudit.java` — `public long getDelay(`

### Changes and checks

- [`b8898fc224`](https://github.com/PardasHealth/dhis2-core/commit/b8898fc224ef730cbf45329812e3e96c96633e54) [afta-audit-monotonic-delay.md](../afta-audit-monotonic-delay.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
