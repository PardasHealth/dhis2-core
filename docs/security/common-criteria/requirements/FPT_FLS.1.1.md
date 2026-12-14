# FPT_FLS.1.1 — Keep a secure state after failure

Selected row 46. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Audit failure propagation/retry is tested. The MFA login guard also refuses acceptance when replay reservation storage is unavailable or rejects a write; this is another bounded failure example, not a complete failure model. TOTP decoder/verifier exceptions now preserve proof rejection while emitting fixed failure diagnostics without attached exception objects, preventing those controlled failure paths from logging secret-bearing diagnostics. This is another bounded failure example, not a complete secure-state/fault model. QR encoder/PNG I/O failures also preserve the empty-image/E3026 response while excluding potentially secret-bearing provisioning exception objects from diagnostics. Generated PKCE authorization requests now stop on S256 unavailability instead of returning a plain fallback, including Spring-generated requests; complete failure policy remains open. Conflicting provider extra parameters for state, nonce, client identity, redirect, response type and scope now reject authorization request construction before returning a redirect. Normal hints, OAuth/OpenID, custom PKCE modes and both resolver entry points are checked; complete failure and peer/schema policies remain open. JWT mapping requires a supported username/email key and a nonblank string before user lookup. Non-string values no longer escape through unchecked casts; malformed claims and missing users reject with fixed messages excluding claim values. Exact valid strings, account-state checks and signed-token HTTP compatibility are verified; complete failure and peer/schema policies remain open. Interactive OIDC login now requires valid mapping configuration and a post-Spring nonblank string before local lookup. Malformed custom claims reject with the existing mapping-error code and a fixed description; debug diagnostics omit mapping/token values. Custom keys, exact identities, existing account restrictions and framework claim precedence/subject checks are preserved. Upstream conversions, complete failure and trusted-peer/schema policies remain outside this bounded fix. JWT parser/decoder authentication boundaries now emit fixed messages without forwarding caught diagnostic messages/causes, preserving invalid-token versus service-failure exception classes. Missing/blank issuers reject before registry lookup, and non-string/malformed issuers reject with a fixed error. Unit and HTTP response/challenge checks preserve signature, expiry, registration and account-state behavior; complete fault and peer/schema policies remain open.

## Acceptance and residual risk

Define the complete AFTA failure set and security invariants; test authentication, storage, broker, session and multi-node failures. Audit retry is only one path.

[Local regression evidence](../ci-2026-12-14.md) — JwtFailureDiagnosticsTest, OidcPkceFailurePolicyTest, TotpFailureDiagnosticsTest, TotpQrFailureDiagnosticsTest

### FPT_FLS.1.1-AC-001 · HIGH · Partially Implemented

Define the complete AFTA failure set and security invariants; test authentication, storage, broker, session and multi-node failures. Audit retry is only one path.

Selected Keep a secure state after failure control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/AbstractAuditConsumer.java` — `class AbstractAuditConsumer`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditScheduler.java` — `class AuditScheduler`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorReplayService.java` — `public boolean consume(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthUtils.java` — `static boolean verifyTOTP2FACode(String code, String secret, long now)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthUtils.java` — `public static byte[] generateQRCode(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisCustomAuthorizationRequestResolver.java` — `private OAuth2AuthorizationRequest customizeAuthorizationRequest(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisCustomAuthorizationRequestResolver.java` — `private void addPkceParameters(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisCustomAuthorizationRequestResolver.java` — `private static final Set<String> SECURITY_PARAMETERS =`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `Object mappingClaim = jwt.getClaims().get(mappingClaimKey);`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisOidcUserService.java` — `if (!(claimValue instanceof String mappingValue) || mappingValue.isBlank())`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `throw new InvalidBearerTokenException("Invalid JWT token");`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `if (issuer == null || issuer.isBlank())`

### Changes and checks

- [`635df509a8`](https://github.com/PardasHealth/dhis2-core/commit/635df509a80c9615d341828dd3c13a5f0bfbd949) [afta-totp-failure-diagnostics.md](../afta-totp-failure-diagnostics.md)
- [`b96f3a2d52`](https://github.com/PardasHealth/dhis2-core/commit/b96f3a2d52c4f720f06796ae380fce2ab3485181) [afta-totp-qr-failure.md](../afta-totp-qr-failure.md)
- [`e3d4f49dd2`](https://github.com/PardasHealth/dhis2-core/commit/e3d4f49dd2158875c8caae9add912d30326e2c7a) [afta-pkce-failure-policy.md](../afta-pkce-failure-policy.md)
- [`be26248818`](https://github.com/PardasHealth/dhis2-core/commit/be2624881835aff359ded8877c1e29326f00cf46) [afta-oidc-authorization-parameters.md](../afta-oidc-authorization-parameters.md)
- [`5e603c0a1c`](https://github.com/PardasHealth/dhis2-core/commit/5e603c0a1c429b9260b5e3237d45995eb0f50352) [afta-jwt-mapping-claims.md](../afta-jwt-mapping-claims.md)
- [`50205759d7`](https://github.com/PardasHealth/dhis2-core/commit/50205759d7ea48b1ed55f76ecb73e0d6759b9800) [afta-oidc-user-mapping.md](../afta-oidc-user-mapping.md)
- [`8a6e590f32`](https://github.com/PardasHealth/dhis2-core/commit/8a6e590f326cfe6172118e1f58443208bdb7387a) [afta-jwt-failure-diagnostics.md](../afta-jwt-failure-diagnostics.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
