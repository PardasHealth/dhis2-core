# FTA_SSL.4.1 — User-initiated logout

Selected row 55. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The security chain configures logout and removal of session cookies.

## Acceptance and residual risk

Verify server-side invalidation, old-cookie replay rejection, CSRF-aware browser logout and any federated/session backend behavior.

### FTA_SSL.4.1-AC-001 · HIGH · Partially Implemented

Verify server-side invalidation, old-cookie replay rejection, CSRF-aware browser logout and any federated/session backend behavior.

Selected User-initiated logout control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/SessionController.java` — `class SessionController`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
