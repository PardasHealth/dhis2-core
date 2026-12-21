# FDP_ACF.1.2 — Access-control decision rules

Selected row 17. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

ACL read/write paths implement selected access decisions. The PAT IP constraint now uses the servlet remote address instead of client-supplied X-Forwarded-For; filter tests reject header spoofing and preserve ordinary allow/deny and method-constraint behavior. Trusted proxy configuration remains a deployment prerequisite.

## Acceptance and residual risk

Write the selected allow/deny policy and prove its enforcement for metadata, data and tracker actions.

### FDP_ACF.1.2-AC-001 · HIGH · Partially Implemented

Write the selected allow/deny policy and prove its enforcement for metadata, data and tracker actions.

Selected Access-control decision rules control. The remaining acceptance evidence is essential to verify enforcement.

[Local review](../afta-local-review-2026-12-16.md)

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canRead(UserDetails`
- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canWrite(UserDetails`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java` — `private void validateIp(`

### Changes and checks

- [`e703588430`](https://github.com/PardasHealth/dhis2-core/commit/e7035884301d1ade648bf5424f560c539df128e2) [afta-token-ip-constraints.md](../afta-token-ip-constraints.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
