# FDP_ETC.2.1 — Access policy on export

Selected row 24. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Metadata export validation restricts unfiltered export to authorized users/authority.

## Acceptance and residual risk

Prove object/data export checks for all selected formats, scopes and recipients, including restricted users.

### FDP_ETC.2.1-AC-001 · HIGH · Partially Implemented

Prove object/data export checks for all selected formats, scopes and recipients, including restricted users.

Selected Access policy on export control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/DefaultMetadataExportService.java` — `public void validate(`
- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canRead(UserDetails`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
