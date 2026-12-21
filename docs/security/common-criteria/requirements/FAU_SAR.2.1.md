# FAU_SAR.2.1 — Restrict audit review

Selected row 6. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Selected API/application controls exist, but the deployed audit-reader boundary has not been fully verified.

## Acceptance and residual risk

Test permitted and forbidden review through every API and direct database route; freeze grants and reviewer roles.

### FAU_SAR.2.1-AC-001 · HIGH · Implemented

Test permitted and forbidden review through every API and direct database route; freeze grants and reviewer roles.

Selected Restrict audit review control. The remaining acceptance evidence is essential to verify enforcement.

[Common security review](../FAU_VERIFICATION.md#common-security-review) [Stable paging](../afta-fau-paging-2026-12-18.md) [Local review](../afta-fau-local-2026-12-16.md) [Levels review](../afta-levels-2026-12-14.md) Bound approval audit review to permitted levels before executing the query.

Local source and test evidence — [fau-local-2026-12-16](../evidence/afta-fau-local-2026-12-16.json), [fau-paging-2026-12-18](../evidence/afta-fau-paging-2026-12-18.json), [levels-2026-12-14](../evidence/afta-levels-2026-12-14.json), [local-review-2026-12-16](../evidence/afta-local-review-2026-12-16.json), [security-review-2026-12-19](../evidence/afta-security-review-2026-12-19.json)

- **Existing control** — Controller and service enforce ALL before querying the common trail.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise the deployed interceptor and database grants.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Provision least-privilege database roles and validate direct access.
- **Implementation blocker** — None for implementation.

### FAU_SAR.2.1-AC-002 · HIGH · Implemented

Restrict audit counts and returned records to readable tracked entities.

Pager totals can disclose restricted activity.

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

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public List<Audit> query(`

### Changes and checks

- [`64126de4b8`](https://github.com/PardasHealth/dhis2-core/commit/64126de4b82a56937f08c8cdd4d414188a87142b) [afta-review-2026-12-14.md](../afta-review-2026-12-14.md)
- [`242a3649e5`](https://github.com/PardasHealth/dhis2-core/commit/242a3649e57da3264d4aaf218a5f6a67c5553d7f) [afta-levels-2026-12-14.md](../afta-levels-2026-12-14.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
