# FPT_TDC.1.1 — Consistent security-data interpretation

Selected row 48. Gap / evidence not established. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Import validation is related context; no complete cross-system interpretation contract is established. The audit consumer now rejects duplicate JSON fields and trailing tokens with a local strict reader, preventing silent selection of conflicting actor/scope values. Parser errors fail delivery without copying payload-bearing diagnostics; full trusted-peer/schema/conflict policy remains unestablished. Each of the four receiving consumers now requires the message scope to match its fixed destination scope before logging/storage. Missing scope and null records fail delivery; full publisher identity, authorization and conflict policy remain open. Audit consumers now require a non-null event type and reject numeric enum inputs, preventing ordinal-to-event/scope coercion before audit sinks. Valid named enum values remain compatible; full event schema and peer policy remain open. Reserved PKCE fields cannot be overridden by generic extra parameters for generated requests; this is one client-side consistency rule, not a complete peer/schema policy. Conflicting provider extra parameters for state, nonce, client identity, redirect, response type and scope now reject authorization request construction before returning a redirect. Normal hints, OAuth/OpenID, custom PKCE modes and both resolver entry points are checked; complete failure and peer/schema policies remain open. JWT mapping requires a supported username/email key and a nonblank string before user lookup. Non-string values no longer escape through unchecked casts; malformed claims and missing users reject with fixed messages excluding claim values. Exact valid strings, account-state checks and signed-token HTTP compatibility are verified; complete failure and peer/schema policies remain open. Interactive OIDC login now requires valid mapping configuration and a post-Spring nonblank string before local lookup. Malformed custom claims reject with the existing mapping-error code and a fixed description; debug diagnostics omit mapping/token values. Custom keys, exact identities, existing account restrictions and framework claim precedence/subject checks are preserved. Upstream conversions, complete failure and trusted-peer/schema policies remain outside this bounded fix. JWT manager resolution now rechecks the current issuer registration on each request, evicts removed issuers and rebuilds providers/decoders for replacement registration objects. Signed-token tests reject removed issuers and stale audiences after sequential in-memory registry changes. This is a local trust/admission boundary, not automatic configuration reload, in-flight/session revocation or complete selected peer/session policy. JWT parser/decoder authentication boundaries now emit fixed messages without forwarding caught diagnostic messages/causes, preserving invalid-token versus service-failure exception classes. Missing/blank issuers reject before registry lookup, and non-string/malformed issuers reject with a fixed error. Unit and HTTP response/challenge checks preserve signature, expiry, registration and account-state behavior; complete fault and peer/schema policies remain open.

## Acceptance and residual risk

Define trusted peers, attribute schemas and conflict/precedence rules; verify contradictory and malformed security-data exchange.

[Local regression evidence](../ci-2026-12-14.md) — JwtFailureDiagnosticsTest, OidcPkceFailurePolicyTest

### FPT_TDC.1.1-AC-001 · HIGH · Blocked

Define trusted peers, attribute schemas and conflict/precedence rules; verify contradictory and malformed security-data exchange.

Selected Consistent security-data interpretation control. The remaining acceptance evidence is essential to verify enforcement.



### FPT_TDC.1.1-AC-002 · HIGH · Partially Implemented

Reject non-text JMS actor values before collection and preserve text usernames.

Numeric or Boolean coercion can assign a false identity.

[Actor validation](../afta-actor-2026-12-14.md)

### FPT_TDC.1.1-AC-003 · HIGH · Partially Implemented

Interpret device redirect allowlists consistently before issuing credentials.

Callback punctuation must not change policy meaning.

[Implementation and local tests](../afta-redirect-2026-12-14.md)

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/validation/SecurityCheck.java` — `public class SecurityCheck`
- core `dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/AbstractAuditConsumer.java` — `protected void _consume(`
- core `dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/AbstractAuditConsumer.java` — `protected void _consume(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisCustomAuthorizationRequestResolver.java` — `private OAuth2AuthorizationRequest customizeAuthorizationRequest(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisCustomAuthorizationRequestResolver.java` — `private static final Set<String> SECURITY_PARAMETERS =`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `Object mappingClaim = jwt.getClaims().get(mappingClaimKey);`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisOidcUserService.java` — `if (!(claimValue instanceof String mappingValue) || mappingValue.isBlank())`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `clientRegistrationRepository.findByIssuerUri(key);`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `if (issuer == null || issuer.isBlank())`

### Changes and checks

- [`76ed5687b5`](https://github.com/PardasHealth/dhis2-core/commit/76ed5687b5994391342a56df6668dd0da814ee1c) [afta-audit-message-validation.md](../afta-audit-message-validation.md)
- [`29a53061e8`](https://github.com/PardasHealth/dhis2-core/commit/29a53061e83a51c53d7573d407ea92dbd304ab7d) [afta-audit-destination-scope.md](../afta-audit-destination-scope.md)
- [`b80da28532`](https://github.com/PardasHealth/dhis2-core/commit/b80da28532223c385729f1886f802cf5e9bc3365) [afta-audit-event-type.md](../afta-audit-event-type.md)
- [`e3d4f49dd2`](https://github.com/PardasHealth/dhis2-core/commit/e3d4f49dd2158875c8caae9add912d30326e2c7a) [afta-pkce-failure-policy.md](../afta-pkce-failure-policy.md)
- [`be26248818`](https://github.com/PardasHealth/dhis2-core/commit/be2624881835aff359ded8877c1e29326f00cf46) [afta-oidc-authorization-parameters.md](../afta-oidc-authorization-parameters.md)
- [`5e603c0a1c`](https://github.com/PardasHealth/dhis2-core/commit/5e603c0a1c429b9260b5e3237d45995eb0f50352) [afta-jwt-mapping-claims.md](../afta-jwt-mapping-claims.md)
- [`50205759d7`](https://github.com/PardasHealth/dhis2-core/commit/50205759d7ea48b1ed55f76ecb73e0d6759b9800) [afta-oidc-user-mapping.md](../afta-oidc-user-mapping.md)
- [`98ef3b30e6`](https://github.com/PardasHealth/dhis2-core/commit/98ef3b30e602f4756a800f77733e108ce07df76d) [afta-jwt-registration-freshness.md](../afta-jwt-registration-freshness.md)
- [`8a6e590f32`](https://github.com/PardasHealth/dhis2-core/commit/8a6e590f326cfe6172118e1f58443208bdb7387a) [afta-jwt-failure-diagnostics.md](../afta-jwt-failure-diagnostics.md)
- [`c381393901`](https://github.com/PardasHealth/dhis2-core/commit/c38139390174b771c6bd93be1a0cbc6b34ba2542) [afta-actor-2026-12-14.md](../afta-actor-2026-12-14.md)
- [`9e2f99eff2`](https://github.com/PardasHealth/dhis2-core/commit/9e2f99eff27ad0c444574fc5b6174bc4b4f3c72c) [afta-redirect-2026-12-14.md](../afta-redirect-2026-12-14.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
