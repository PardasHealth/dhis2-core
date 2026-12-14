# FMT_SMR.1.1 — Maintain security roles

Selected row 44. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

User/ACL/controller paths consume security authorities and role assignments.

## Acceptance and residual risk

Document AFTA roles and authority mappings; verify role creation, modification and all protected actions.

### FMT_SMR.1.1-AC-001 · HIGH · Partially Implemented

Document AFTA roles and authority mappings; verify role creation, modification and all protected actions.

Selected Maintain security roles control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/user/UserController.java` — `class UserController`
- core `dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java` — `public boolean canManage(UserDetails`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
