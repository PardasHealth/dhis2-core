# FIA_UAU.5.1 — Multiple authentication mechanisms

Selected row 35. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The configuration and provider code support multiple mechanisms.

## Acceptance and residual risk

List the selected mechanisms and verify the delivered browser/API/provider paths and recovery flows.

[Local regression evidence](../ci-2026-12-14.md) — ApiTokenAuthManagerTest, ApiTokenResolverTest

### FIA_UAU.5.1-AC-001 · HIGH · Partially Implemented

List the selected mechanisms and verify the delivered browser/API/provider paths and recovery flows.

Selected Multiple authentication mechanisms control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java` — `class TwoFactorAuthenticationProvider`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthUtils.java` — `public static String generateTOTP2FAURL(`

### Changes and checks

- [`410acbc03e`](https://github.com/PardasHealth/dhis2-core/commit/410acbc03e1161d9fff73f7368fdbcb60599e786) [afta-totp-provisioning-uri.md](../afta-totp-provisioning-uri.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
