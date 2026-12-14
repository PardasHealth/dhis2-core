# FIA_UAU.1.2 — Require authentication for other actions

Selected row 34. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The security chain and login controller authenticate protected requests on selected paths.

## Acceptance and residual risk

Complete endpoint/format coverage and browser acceptance; production CSRF-on login currently returns 403, while development bypass is excluded from security acceptance.

[Local regression evidence](../ci-2026-12-14.md) — AntPathRequestMatcherTest, Http401LoginUrlAuthenticationEntryPointTest

### FIA_UAU.1.2-AC-001 · HIGH · Partially Implemented

Complete endpoint/format coverage and browser acceptance; production CSRF-on login currently returns 403, while development bypass is excluded from security acceptance.

Selected Require authentication for other actions control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`
- platform `container/entrypoint.sh` — `http.security.csrf.enabled`
- platform `container/deployment-mode.sh` — `production) csrf_setting=on`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
