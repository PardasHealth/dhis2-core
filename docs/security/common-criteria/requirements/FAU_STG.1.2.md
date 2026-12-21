# FAU_STG.1.2 — Audit storage numbering

Selected row 10. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Audit persistence, retry and query boundaries are identifiable, but the checklist storage labels do not align with the supplied 2026 numbering.

## Acceptance and residual risk

Obtain the AFTA edition/text before comparing deletion/modification protection, threshold action and full-storage behavior. Separately verify retention, restricted deletion/modification, alerts and the agreed full-storage policy.

### FAU_STG.1.2-AC-001 · HIGH · Implemented

Obtain the AFTA edition/text before comparing deletion/modification protection, threshold action and full-storage behavior. Separately verify retention, restricted deletion/modification, alerts and the agreed full-storage policy.

Selected Audit storage numbering control. Normative definition needed before security behavior can be verified.

[Trusted relay](../FAU_RELAY.md) [Test evidence](../FAU_VERIFICATION.md) [ISO and AFTA cross-reference](../FAU_ISO_AFTA.md) Literal numbering verified. Original mapping and ST operations remain open.

- **Existing control** — Bounded deletion selectors and authenticated audit record integrity
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify unauthorized direct updates and deletes with production-equivalent grants.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Resolve AFTA numbering, retention and direct database and file permissions.
- **Implementation blocker** — None for implementation.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public void delete(AuditQuery`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/config/ArtemisConfig.java` — `class ArtemisConfig`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditScheduler.java` — `class AuditScheduler`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
