# FMT_MSA.1.1 — Restrict security-attribute changes

Selected row 41. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Sharing management and ACL management checks control selected changes.

## Acceptance and residual risk

Specify who may read/set/change/delete each selected attribute and prove each rule with positive and negative tests.

### FMT_MSA.1.1-AC-001 · HIGH · Partially Implemented

Specify who may read/set/change/delete each selected attribute and prove each rule with positive and negative tests.

Selected Restrict security-attribute changes control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/sharing/DefaultSharingService.java` — `class DefaultSharingService`
- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canManage(UserDetails`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
