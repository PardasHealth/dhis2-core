# FMT_SMF.1.1 — Provide security management functions

Selected row 43. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

User, session and configuration controllers expose security management operations.

## Acceptance and residual risk

Obtain the required management-function inventory and link every selected function to authorization and acceptance tests.

### FMT_SMF.1.1-AC-001 · HIGH · Partially Implemented

Obtain the required management-function inventory and link every selected function to authorization and acceptance tests.

Selected Provide security management functions control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/user/UserController.java` — `class UserController`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/SessionController.java` — `class SessionController`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/ConfigurationController.java` — `class ConfigurationController`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
