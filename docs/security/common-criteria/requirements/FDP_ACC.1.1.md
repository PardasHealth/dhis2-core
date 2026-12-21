# FDP_ACC.1.1 — Access-control policy boundary

Selected row 15. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

ACL and metadata import checks enforce access for selected objects and actions.

## Acceptance and residual risk

Enumerate AFTA subjects, objects and operations; map all entry points and denied operations without side effects.

### FDP_ACC.1.1-AC-001 · HIGH · Partially Implemented

Enumerate AFTA subjects, objects and operations; map all entry points and denied operations without side effects.

Selected Access-control policy boundary control. The remaining acceptance evidence is essential to verify enforcement.

[Local review](../afta-local-review-2026-12-16.md)

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canRead(UserDetails`
- core `dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/validation/SecurityCheck.java` — `public class SecurityCheck`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
