# FIA_UAU.1.1 — Actions allowed before login

Selected row 33. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The web security matcher configuration explicitly permits selected public/bootstrap actions.

## Acceptance and residual risk

Agree the complete pre-login allowlist and verify no other protected action can be invoked anonymously.

[Local regression evidence](../ci-2026-12-14.md) — LoginConfigCorsFilterTest, AntPathRequestMatcherTest, LoginConfigSecurityIgnoreMatcherTest

### FIA_UAU.1.1-AC-001 · HIGH · Partially Implemented

Agree the complete pre-login allowlist and verify no other protected action can be invoked anonymously.

Selected Actions allowed before login control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
