# FIA_PMG_EXT.1.1 — Extended password management

Selected row 32. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

DefaultPasswordValidationService chains password-quality/history checks.

## Acceptance and residual risk

Obtain FIA_PMG_EXT.1.1 text, selections and parameters. Existing length/character/history controls do not establish compliance with an unknown extension.

[Local regression evidence](../ci-2026-12-14.md) — PasswordValidationRuleTest, PasswordValidationServiceTest

### FIA_PMG_EXT.1.1-AC-001 · HIGH · Blocked

Obtain FIA_PMG_EXT.1.1 text, selections and parameters. Existing length/character/history controls do not establish compliance with an unknown extension.

Selected Extended password management control. Normative definition needed before security behavior can be verified.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultPasswordValidationService.java` — `class DefaultPasswordValidationService`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
