# FIA_AFL.1.1 — Count failed authentication

Selected row 29. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The authentication provider and user service have lockout/failure handling. OIDC failure bookkeeping now tolerates missing/non-HTTP details and uses a known resolved local username when available; unmapped failures retain the attempted name. Successful login, recovery and MFA-disable failure-counter updates now commit atomically per key in local and Redis caches, retaining existing thresholds and expiry. Redis conflicts retry with a bounded explicit failure; full deployed counting/reset policy remains open. MFA-disable failure counting now uses the same resolved target username as its lock check after a session username becomes stale. Rejected MFA proofs now have an explicit failure-event mapping; configured account lockout counts these failures. Successful email challenge issuance remains excluded from credential-failure events.

## Acceptance and residual risk

Fix the AFTA threshold, counting conditions and reset rules; test all login mechanisms and distributed counters.

[Local regression evidence](../ci-2026-12-14.md) — UserFailureCounterConcurrencyTest, AuthenticationListenerTest, TwoFactorFailureEventTest

### FIA_AFL.1.1-AC-001 · HIGH · Partially Implemented

Fix the AFTA threshold, counting conditions and reset rules; test all login mechanisms and distributed counters.

Selected Count failed authentication control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java` — `class TwoFactorAuthenticationProvider`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationListener.java` — `private User localOidcUser(Authentication auth)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public void registerFailedLogin(String username)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/Cache.java` — `default V update(String key,`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/LocalCache.java` — `public V update(String key,`
- core `dhis-2/dhis-support/dhis-support-system/src/main/java/org/hisp/dhis/cache/RedisCache.java` — `public V update(String key,`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/mvc/CurrentUserHandlerMethodArgumentResolver.java` — `public Object resolveArgument(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/TwoFactorController.java` — `public WebMessage disable(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `public void disable2FA(@Nonnull User user,`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public DefaultAuthenticationEventPublisher authenticationEventPublisher(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationListener.java` — `private void registerSuccessfulLogin(User user, String username)`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java` — `protected void doFilterInternal(`

### Changes and checks

- [`efea229e58`](https://github.com/PardasHealth/dhis2-core/commit/efea229e581e89fffa75332b7a9199727bd272ff) [afta-oidc-event-account-association.md](../afta-oidc-event-account-association.md)
- [`bc6b67654b`](https://github.com/PardasHealth/dhis2-core/commit/bc6b67654b1065fc047a8c7d377ae95533bf054a) [afta-atomic-failure-counters.md](../afta-atomic-failure-counters.md)
- [`11240d03e0`](https://github.com/PardasHealth/dhis2-core/commit/11240d03e0ca019e9580c0fad71ed62244a01817) [afta-current-user-uid-binding.md](../afta-current-user-uid-binding.md)
- [`51eb123a81`](https://github.com/PardasHealth/dhis2-core/commit/51eb123a81f5e639b46f5f03231cf84231206795) [afta-mfa-failure-events.md](../afta-mfa-failure-events.md)
- [`90c44ffa76`](https://github.com/PardasHealth/dhis2-core/commit/90c44ffa766e6b413f0e08a94a08fa5d961abcfd) [afta-oidc-event-uid-binding.md](../afta-oidc-event-uid-binding.md)
- [`38ffff2be6`](https://github.com/PardasHealth/dhis2-core/commit/38ffff2be6e2768a8d6730c68a5b5d0a5f88ab26) [afta-token-failure-boundary.md](../afta-token-failure-boundary.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
