# JWT parser and decoder failure diagnostics

Updated: **30 November 2026**. Branch: `work`.

| **Selected source rows** | Bounded change | Status |
| --- | --- | --- |
| 46 (`FPT_FLS.1.1`) | Preserve rejection/failure classes while excluding caught parser/decoder details from forwarded authentication errors | Partial evidence |
| 48 (`FPT_TDC.1.1`) | Reject missing/blank issuers before registry lookup and use fixed malformed-issuer errors | Gap |

JWT parser and decoder exceptions previously supplied their messages and causes directly to authentication exceptions. A parser or decoder can include token/claim/provider details in that diagnostic chain, which can then reach response descriptions, bearer challenges or downstream exception logging. The new tests inject private markers to verify this forwarding boundary. Blank issuers also previously reached repository lookup.

The resolver now uses these fixed boundary messages and excludes the caught cause:

| Condition | Forwarded exception/message |
| --- | --- |
| Parser/issuer-extraction failure, including a non-string issuer | `InvalidBearerTokenException`: `Invalid JWT issuer` |
| Bad JWT decode/validation | `InvalidBearerTokenException`: `Invalid JWT token` |
| Other `JwtException` during decode | `AuthenticationServiceException`: `JWT authentication unavailable` |
| Missing token in a direct resolver call | `InvalidBearerTokenException`: `Missing bearer token` |
| Missing or blank issuer | `InvalidBearerTokenException`: `Missing issuer` |

Missing/blank issuers stop before provider lookup. Valid nonblank issuers keep their existing matching rules; values are not trimmed or normalized. Bearer-header extraction runs outside this parser boundary and retains its existing framework error. Normal bearer-filter requests without a token continue through the existing filter behavior; the new missing-token message applies when the resolver is called directly.

The invalid-token/service-failure class distinction is preserved. Signature, expiry, audience, mapping, account-state and current-registration admission rules remain in place. The caught decoder errors do not fall back to accepting a token. Other runtime errors, decoder construction/discovery and framework/provider logs remain outside this diagnostic change.

Implementation: [`8a6e590f32`](https://github.com/PardasHealth/dhis2-core/commit/8a6e590f326cfe6172118e1f58443208bdb7387a).

| Code or check | Evidence |
| --- | --- |
| Fixed decode errors and issuer validation/parser boundary | [JWT resolver](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java) |
| Private-bearing parser/decoder faults, preserved failure classes, missing/blank/non-string issuers and valid/header-extraction controls | [13 diagnostic unit cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/jwt/JwtFailureDiagnosticsTest.java) |
| Existing current-registration, mapping and account rules | [Execution record: 49 regression unit cases](../evidence/afta-jwt-failure-diagnostics-2026-11-30.json) |
| Real signature/expiry controls, signed malformed-issuer fixtures and response/challenge exclusion of a private decoder marker | [38 H2 API cases](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/JwtBearerTokenTest.java) |

The unchanged implementation failed **10 of 13 diagnostic unit cases** and **8 of 38 HTTP cases**, with zero errors/skips. Those failures concern diagnostics and routing checks; many malformed/invalid tokens already rejected before the fix. Thirty HTTP controls passed. Final verification passes **all 100 targeted tests**: 13 diagnostics, ten registration, 22 mapping, 17 account-state units and 38 HTTP cases, with zero failures, errors or skips. CI selects and requires all five suites; hosted CI success is not claimed.

The HTTP suite retains real RSA/Nimbus signature and expiry verification. Its invalid-issuer fixtures are signed but reject during routing before signature decoding; an injected bad-decoder error verifies fixed response text and a challenge without the private marker. Service-failure classification is verified at unit level, without claiming a new HTTP status contract for service outages. Live IdP discovery, JWKS rotation, TLS and the complete failure set are not established.

**Compatibility:** clients retain the existing invalid-token error code and rejection behavior, but parser/decoder developer descriptions become fixed and caught causes are no longer attached. Expiry/signing/provider diagnostic detail is deliberately excluded from these forwarded errors. No new failure log is introduced and no production log level changes. A complete operational fault/observability policy, issuer schema/URI rules and AFTA acceptance remain open. Rows 46 and 48 retain Partial and Gap; no full requirement is closed.
