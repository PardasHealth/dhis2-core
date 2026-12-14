# FTA_SSL.3.1 — End inactive sessions

Selected row 54. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Session configuration and management provide candidates for inactivity termination.

## Acceptance and residual risk

Select the inactivity interval and prove termination at the boundary, refresh behavior and old-cookie rejection on each backend/node.

### FTA_SSL.3.1-AC-001 · HIGH · Partially Implemented

Select the inactivity interval and prove termination at the boundary, refresh behavior and old-cookie rejection on each backend/node.

Selected End inactive sessions control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/SessionController.java` — `class SessionController`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
