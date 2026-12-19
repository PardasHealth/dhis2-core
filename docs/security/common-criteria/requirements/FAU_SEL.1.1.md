# FAU_SEL.1.1 — Select events to audit

Selected row 8. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

AuditMatrixConfigurer selects event types by configured audit scope.

## Acceptance and residual risk

Match the required subject/object/event selection attributes; scope/type selection alone does not prove all AFTA options.

### FAU_SEL.1.1-AC-001 · HIGH · Partially Implemented

Match the required subject/object/event selection attributes; scope/type selection alone does not prove all AFTA options.

Selected Select events to audit control. The remaining acceptance evidence is essential to verify enforcement.

[Selection validation](../afta-fau-selection-2026-12-18.md) One read per scope and explicit disablement with sanitized diagnostics.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurer.java` — `public Map<AuditScope, Set<AuditType>> configure(`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
