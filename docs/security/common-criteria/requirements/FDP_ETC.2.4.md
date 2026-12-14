# FDP_ETC.2.4 — Additional export rules

Selected row 26. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Export validation and object access paths are implementation candidates.

## Acceptance and residual risk

Obtain the selected additional AFTA rules; test each rule and attribute/recipient combination. The candidate paths do not establish those rules yet.

### FDP_ETC.2.4-AC-001 · HIGH · Partially Implemented

Obtain the selected additional AFTA rules; test each rule and attribute/recipient combination. The candidate paths do not establish those rules yet.

Selected Additional export rules control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/DefaultMetadataExportService.java` — `public void validate(`
- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canRead(UserDetails`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
