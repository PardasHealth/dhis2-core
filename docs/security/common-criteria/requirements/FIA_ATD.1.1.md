# FIA_ATD.1.1 — User security attributes

Selected row 31. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

UserDetails and fresh PAT authentication expose current user/security state.

## Acceptance and residual risk

Define the complete AFTA attribute list and prove maintenance/freshness for password, token, SSO and interactive sessions.

### FIA_ATD.1.1-AC-001 · HIGH · Partially Implemented

Define the complete AFTA attribute list and prove maintenance/freshness for password, token, SSO and interactive sessions.

Selected User security attributes control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/user/UserDetailsImpl.java` — `class UserDetailsImpl`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
