# FMT_SMR.1.2 — Associate users with roles

Selected row 45. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

User management and UserDetails represent user authority/role state.

## Acceptance and residual risk

Verify authorized assignment/removal, self-escalation denial and propagation to every subject/provider.

### FMT_SMR.1.2-AC-001 · HIGH · Partially Implemented

Verify authorized assignment/removal, self-escalation denial and propagation to every subject/provider.

Selected Associate users with roles control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/user/UserController.java` — `class UserController`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/user/UserDetailsImpl.java` — `class UserDetailsImpl`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
