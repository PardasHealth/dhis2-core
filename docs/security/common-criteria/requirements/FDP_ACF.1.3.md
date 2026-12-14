# FDP_ACF.1.3 — Explicit access allowance

Selected row 18. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

ACL includes privileged/owner/sharing decision paths.

## Acceptance and residual risk

Identify permitted explicit overrides and test precedence without unintentionally bypassing object/data policy.

### FDP_ACF.1.3-AC-001 · HIGH · Partially Implemented

Identify permitted explicit overrides and test precedence without unintentionally bypassing object/data policy.

Selected Explicit access allowance control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canRead(UserDetails`
- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canManage(UserDetails`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
