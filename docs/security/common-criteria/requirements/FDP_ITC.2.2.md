# FDP_ITC.2.2 — Bind imported security attributes

Selected row 22. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Tracker SharingMapper and metadata checks process sharing attributes.

## Acceptance and residual risk

Test that security attributes stay associated with the correct imported objects, including malformed and substituted attributes.

### FDP_ITC.2.2-AC-001 · HIGH · Partially Implemented

Test that security attributes stay associated with the correct imported objects, including malformed and substituted attributes.

Selected Bind imported security attributes control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/imports/preheat/mappers/SharingMapper.java` — `interface SharingMapper`
- core `dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/validation/SecurityCheck.java` — `public class SecurityCheck`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
