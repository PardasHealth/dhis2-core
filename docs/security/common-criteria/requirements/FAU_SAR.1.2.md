# FAU_SAR.1.2 — Understand audit records

Selected row 5. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Audit query mapping exposes structured records. Tracked-entity audit review now forwards page bounds and returns matching pager metadata; explicit unpaged requests omit the pager/count, and an omitted optional entity filter no longer throws. Controller tests preserve entity/user/operation/date/field selections.

## Acceptance and residual risk

Confirm the AFTA readability requirement and demonstrate reviewer interpretation of required fields in the delivered review interface.

### FAU_SAR.1.2-AC-001 · HIGH · Implemented

Confirm the AFTA readability requirement and demonstrate reviewer interpretation of required fields in the delivered review interface.

Selected Understand audit records control. The remaining acceptance evidence is essential to verify enforcement.

[Common security review](../FAU_VERIFICATION.md#common-security-review) [Review projection](../afta-audit-review-paging.md)

Local source and test evidence — [security-review-2026-12-19](../evidence/afta-security-review-2026-12-19.json)

- **Existing control** — Entry projects UTC time, event, recorder, actor and subject UIDs, operation, outcome and record ID.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Confirm delivered UI rendering with actual reviewer roles.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Obtain evaluator readability criteria and reviewer interpretation.
- **Implementation blocker** — None for implementation.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public List<Audit> query(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AuditController.java` — `public RootNode getTrackedEntityAudit(`

### Changes and checks

- [`efc1529382`](https://github.com/PardasHealth/dhis2-core/commit/efc15293821dcd9469160173abf8fcae3a02a05a) [afta-audit-review-paging.md](../afta-audit-review-paging.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
