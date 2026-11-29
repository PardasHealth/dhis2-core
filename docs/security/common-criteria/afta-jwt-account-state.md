# JWT bearer admission follows local account state

Updated: **29 November 2026**. Branch: `work`.

| **Selected source rows** | Bounded change | Status |
| --- | --- | --- |
| 36 (`FIA_UAU.5.2`) | A validated bearer token must also map to an enabled, non-expired local account | Partial evidence |
| 59 (`FTA_TSE.1.1`) | Related admission restriction only; JWT authentication is stateless and does not prove full session-establishment policy | Gap |

The JWT resolver already checked the decoded token and audience, then loaded a DHIS2 user. It did not check the returned account's enabled/expiry flags before constructing its authenticated principal. Username lookup could return a disabled account; both supported mappings could return an expired account. The OpenID/email lookup already excludes disabled users, and its existing missing-account rejection remains intact.

`getTokenConverter` now checks `isEnabled()` and `isAccountNonExpired()` after a successful mapping and before reading authorities or creating a bearer principal. A rejected returned account raises `InvalidBearerTokenException` with the fixed message `User is disabled or account has expired`, without a cause or claim/account values. The existing bearer filter/entry point returns `401` with `invalid_token`. Healthy accounts, current authorities and request details are preserved.

These are the enabled/expiry rules already used by OIDC login. Account-expiry interpretation remains supplied by the existing User/UserDetails service; no new duration or clock source is introduced. The cached object is an authentication manager, not the local principal: each authentication still resolves user details and checks their flags. Tests reuse the same manager and the same signed token across account changes and recovery.

Implementation: [`8ba0cab106`](https://github.com/PardasHealth/dhis2-core/commit/8ba0cab106df3c4fd1024132183b2d34a59fb136).

| Code or check | Evidence |
| --- | --- |
| Check mapped local state before principal creation | [JWT resolver](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java) |
| Both mappings; disabled/expired combinations; cached-manager rechecks and recovery; active principal/details; invalid JWT/audience and missing user | [17 unit checks](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/jwt/JwtAccountStatePolicyTest.java) |
| Real RSA verification through the HTTP filter chain; initial denial and changes after success; recovery; future expiry; existing malformed/expired/wrong-signature/audience/missing-account controls | [16 H2 API checks](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/JwtBearerTokenTest.java) |
| Existing OIDC admission policy | [DhisOidcUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisOidcUserService.java) |
| Exact sources, commands, reports and before/after executions | [Execution record](../evidence/afta-jwt-account-state-2026-11-29.json) |

The unchanged implementation failed **10 of 17 unit cases** and **6 of 16 signed-token HTTP cases**, with zero errors or skips. The other seven unit and ten API controls passed. The six HTTP failures returned successful account data where denial was expected: disabled username accounts and expired accounts in both mappings, initially and after a successful request. Final verification passed **all 33 cases**, with zero failures, errors or skips. Unit decoders are mocked; the API suite verifies RSA-signed tokens with Nimbus against H2-backed local users. CI selects and requires both suites; hosted CI success is not claimed.

No new configuration or migration is needed. After upgrade, disabled username-mapped accounts and expired mapped accounts lose JWT API admission even if their JWT remains otherwise valid. Existing disabled-email rejection behavior remains. Re-enabling an account can admit a still-valid token again; this is not permanent token revocation.

Checks apply to the account state observed by the existing lookup during authentication. They do not establish atomic rejection of concurrent changes after that lookup, multi-node cache freshness, cancellation of in-flight requests, or termination of existing sessions. Live IdP/key-discovery/TLS behavior, other authentication paths, full mechanism-combination rules and selected session user/time/location/provider restrictions still need acceptance. Rows 36 and 59 retain Partial and Gap; no requirement is fully closed.

## Follow-up verification

The [mapping-claim follow-up](afta-jwt-mapping-claims.md) reruns all 17 account-state unit cases and expands the signed-token HTTP suite to 30 cases within its 69-case execution. Use its [dated record](../evidence/afta-jwt-mapping-claims-2026-11-29.json) for those current source/report hashes. The original 33-case execution above remains a historical record.
