# FAU_SAR.1.1 — Read audit records

Selected row 4. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

JdbcAuditRepository.query provides a record retrieval path. Tracked-entity audit review now forwards page bounds and returns matching pager metadata; explicit unpaged requests omit the pager/count, and an omitted optional entity filter no longer throws. Controller tests preserve entity/user/operation/date/field selections.

## Acceptance and residual risk

Identify authorized reviewer roles and prove all selected records can be retrieved through authorized interfaces.

### FAU_SAR.1.1-AC-001 · HIGH · Implemented

Identify authorized reviewer roles and prove all selected records can be retrieved through authorized interfaces.

Selected Read audit records control. The remaining acceptance evidence is essential to verify enforcement.

[Common security review](../FAU_VERIFICATION.md#common-security-review) [Local review](../afta-fau-local-2026-12-16.md) [Levels review](../afta-levels-2026-12-14.md) Bound approval audit review to permitted levels before executing the query.

Local source and test evidence — [fau-local-2026-12-16](../evidence/afta-fau-local-2026-12-16.json), [levels-2026-12-14](../evidence/afta-levels-2026-12-14.json), [local-review-2026-12-16](../evidence/afta-local-review-2026-12-16.json), [security-review-2026-12-19](../evidence/afta-security-review-2026-12-19.json)

- **Existing control** — SecurityAuditReview restricts the 62-code trail to ALL and audits the read.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify all producer formats in a full application HTTP run.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Approve reviewer roles and direct grants.
- **Implementation blocker** — None for implementation.

### FAU_SAR.1.1-AC-002 · HIGH · Implemented

Apply paging to readable tracked-entity audit records.

Hidden entries must not displace authorized records.

[Implementation and local tests](../afta-review-2026-12-14.md)

Local source and test evidence — [review-2026-12-14](../evidence/afta-review-2026-12-14.json)

- **Existing control** — Shared readableQuery applies visibility before paging and count
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for readable page and count fixtures.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify deployed tracker sharing and reviewer assignments.
- **Implementation blocker** — None for implementation.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public List<Audit> query(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AuditController.java` — `public RootNode getTrackedEntityAudit(`

### Changes and checks

- [`efc1529382`](https://github.com/PardasHealth/dhis2-core/commit/efc15293821dcd9469160173abf8fcae3a02a05a) [afta-audit-review-paging.md](../afta-audit-review-paging.md)
- [`64126de4b8`](https://github.com/PardasHealth/dhis2-core/commit/64126de4b82a56937f08c8cdd4d414188a87142b) [afta-review-2026-12-14.md](../afta-review-2026-12-14.md)
- [`242a3649e5`](https://github.com/PardasHealth/dhis2-core/commit/242a3649e57da3264d4aaf218a5f6a67c5553d7f) [afta-levels-2026-12-14.md](../afta-levels-2026-12-14.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
