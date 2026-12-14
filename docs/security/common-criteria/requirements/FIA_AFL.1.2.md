# FIA_AFL.1.2 — Act after failed authentication

Selected row 30. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Provider lockout checks and user account state restrict selected authentication attempts. Successful login, recovery and MFA-disable failure-counter updates now commit atomically per key in local and Redis caches, retaining existing thresholds and expiry. Redis conflicts retry with a bounded explicit failure; full deployed counting/reset policy remains open. Rejected MFA proofs now have an explicit failure-event mapping; configured account lockout counts these failures. Successful email challenge issuance remains excluded from credential-failure events.

## Acceptance and residual risk

Verify block duration, reset/unlock authorization and counter races across providers/nodes; preserve authorized recovery.

[Local regression evidence](../ci-2026-12-14.md) — PasswordRestoreOutcomeTest, UserFailureCounterConcurrencyTest, AuthenticationListenerTest

### FIA_AFL.1.2-AC-001 · HIGH · Partially Implemented

Verify block duration, reset/unlock authorization and counter races across providers/nodes; preserve authorized recovery.

Selected Act after failed authentication control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java` — `class TwoFactorAuthenticationProvider`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public void registerFailedLogin(String username)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/Cache.java` — `default V update(String key,`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/LocalCache.java` — `public V update(String key,`
- core `dhis-2/dhis-support/dhis-support-system/src/main/java/org/hisp/dhis/cache/RedisCache.java` — `public V update(String key,`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public DefaultAuthenticationEventPublisher authenticationEventPublisher(`

### Changes and checks

- [`bc6b67654b`](https://github.com/PardasHealth/dhis2-core/commit/bc6b67654b1065fc047a8c7d377ae95533bf054a) [afta-atomic-failure-counters.md](../afta-atomic-failure-counters.md)
- [`51eb123a81`](https://github.com/PardasHealth/dhis2-core/commit/51eb123a81f5e639b46f5f03231cf84231206795) [afta-mfa-failure-events.md](../afta-mfa-failure-events.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
