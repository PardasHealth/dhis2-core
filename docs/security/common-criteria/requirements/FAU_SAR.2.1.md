# FAU_SAR.2.1 — Restrict audit review

Selected row 6. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Selected API/application controls exist, but the deployed audit-reader boundary has not been fully verified.

## Acceptance and residual risk

Test permitted and forbidden review through every API and direct database route; freeze grants and reviewer roles.

### FAU_SAR.2.1-AC-001 · HIGH · Partially Implemented

Test permitted and forbidden review through every API and direct database route; freeze grants and reviewer roles.

Selected Restrict audit review control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public List<Audit> query(`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
