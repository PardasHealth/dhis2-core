# FTA_TSE.1.1 — Session-establishment policy

Selected row 59. Gap / evidence not established. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Account/token constraints and security matchers are related controls; no complete selected session-denial policy is established. Password-based MFA consumption now rechecks current password/disabled/external-only/expiry state, but the full selected session policy is still unagreed. JWT bearer authentication now rejects a mapped local account when disabled or expired before creating its principal; both username/email mappings and repeated requests through cached managers are checked. The existing OpenID lookup already filters disabled email accounts. This is bounded stateless bearer-admission evidence, not complete session-establishment, provider-combination or revocation policy. JWT manager resolution now rechecks the current issuer registration on each request, evicts removed issuers and rebuilds providers/decoders for replacement registration objects. Signed-token tests reject removed issuers and stale audiences after sequential in-memory registry changes. This is a local trust/admission boundary, not automatic configuration reload, in-flight/session revocation or complete selected peer/session policy. Impersonation admission now invokes the inherited Spring account-status checker before creating the switched authentication. Disabled, locked, account-expired and credential-expired targets reject; existing authority/self/superuser restrictions remain. H2 HTTP checks cover disabled/expired target rejection without changing the caller identity and successful selection after reenable.

## Acceptance and residual risk

Select the required user/time/location/provider conditions and prove every allowed/denied session-establishment path.

[Local regression evidence](../ci-2026-12-14.md) — ApiTokenAuthManagerTest, ApiTokenIpConstraintTest

### FTA_TSE.1.1-AC-001 · HIGH · Blocked

Select the required user/time/location/provider conditions and prove every allowed/denied session-establishment path.

Selected Session-establishment policy control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java` — `private void configureMatchers(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorReplayService.java` — `public boolean consume(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `if (!currentUserDetails.isEnabled() || !currentUserDetails.isAccountNonExpired())`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `clientRegistrationRepository.findByIssuerUri(key);`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/ImpersonatingUserDetailsChecker.java` — `super.check(userToImpersonate);`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/ImpersonateUserController.java` — `this.userDetailsChecker.check(targetUser);`

### Changes and checks

- [`8ba0cab106`](https://github.com/PardasHealth/dhis2-core/commit/8ba0cab106df3c4fd1024132183b2d34a59fb136) [afta-jwt-account-state.md](../afta-jwt-account-state.md)
- [`98ef3b30e6`](https://github.com/PardasHealth/dhis2-core/commit/98ef3b30e602f4756a800f77733e108ce07df76d) [afta-jwt-registration-freshness.md](../afta-jwt-registration-freshness.md)
- [`7c4cfd1a49`](https://github.com/PardasHealth/dhis2-core/commit/7c4cfd1a49d2af401172ff6a44692ca846715ba5) [afta-impersonation-account-status.md](../afta-impersonation-account-status.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
