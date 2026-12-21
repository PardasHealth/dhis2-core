# FAU_SEL.1.1 — Select events to audit

Selected row 8. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

AuditMatrixConfigurer selects event types by configured audit scope.

## Acceptance and residual risk

Match the required subject/object/event selection attributes; scope/type selection alone does not prove all AFTA options.

### FAU_SEL.1.1-AC-001 · HIGH · Implemented

Match the required subject/object/event selection attributes; scope/type selection alone does not prove all AFTA options.

Selected Select events to audit control. The remaining acceptance evidence is essential to verify enforcement.

[Subject and object selectors](../FAU_VERIFICATION.md#optional-read-selection) [Selection validation](../afta-fau-selection-2026-12-18.md) One read per scope and explicit disablement with sanitized diagnostics.

Local source and test evidence — [fau-selection-2026-12-18](../evidence/afta-fau-selection-2026-12-18.json), [selection-2026-12-19](../evidence/afta-selection-2026-12-19.json)

- **Existing control** — AuditMatrix scope, event type and optional READ subject and object selectors.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for the selected READ filters and security bypass.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm selected subject and object attributes.
- **Implementation blocker** — None for implementation.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurer.java` — `public Map<AuditScope, Set<AuditType>> configure(`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
