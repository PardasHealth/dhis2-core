# FIA_USB.1.3 — Changes to subject attributes

Selected row 39. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

PAT requests reload current persisted token/user state rather than reuse a process-local snapshot. The reloaded principal must have the same stable UID as the token owner; missing or different identities are rejected before authentication. Global invalidation now retains expired registry markers so the session filter rejects an existing HTTP session on its next request; the existing admin endpoint delegates to the corrected service and retains its authority gate. Complete cross-provider/node revocation timing remains open. Persisted current-user arguments now resolve by authenticated UID without username fallback. Self-MFA operations carry that entity through verification and reset; reused names cannot redirect the target. Required missing owners are denied, while String/UserDetails snapshot contracts remain unchanged. Linked-account logout now ignores request-supplied current usernames, binds its actor to the authenticated principal UID and checks the current persisted linked group before changing selection timestamps. Missing actors, blank OpenID identifiers and foreign targets leave selection unchanged; renamed/reused usernames cannot redirect actor lookup.

## Acceptance and residual risk

Demonstrate the selected update/revocation timing for browser/SSO subjects, background jobs and multiple nodes.

[Local regression evidence](../ci-2026-12-14.md) — UserRoleSessionInvalidationListenerTest, UserSessionInvalidationTest

### FIA_USB.1.3-AC-001 · HIGH · Partially Implemented

Demonstrate the selected update/revocation timing for browser/SSO subjects, background jobs and multiple nodes.

Selected Changes to subject attributes control. The remaining acceptance evidence is essential to verify enforcement.

[Local review](../afta-local-review-2026-12-16.md)

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/SessionController.java` — `class SessionController`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public void invalidateAllSessions()`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/mvc/CurrentUserHandlerMethodArgumentResolver.java` — `public Object resolveArgument(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/TwoFactorController.java` — `public WebMessage enrollTOTP2FA(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `public void enrollTOTP2FA(@Nonnull User user)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `private void reset2FA(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `private void sendEmail2FACode(User user)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `public void sendEmail2FACodeByUid(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java` — `private void sendEmail2FACode(UserDetails userDetails)`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationListener.java` — `private User localOidcUser(Authentication auth)`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationListener.java` — `private void registerSuccessfulLogin(User user, String username)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisOidcLogoutSuccessHandler.java` — `&& userService.setActiveLinkedAccountsByUid(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java` — `public boolean setActiveLinkedAccountsByUid(`

### Changes and checks

- [`7cdefca5c4`](https://github.com/PardasHealth/dhis2-core/commit/7cdefca5c4834e01c66a3d3f77b724d588aa9ab7) [afta-token-owner-binding.md](../afta-token-owner-binding.md)
- [`7af7d5a659`](https://github.com/PardasHealth/dhis2-core/commit/7af7d5a659a465147b347b1fd4d73adf1e8a355f) [afta-global-session-invalidation.md](../afta-global-session-invalidation.md)
- [`11240d03e0`](https://github.com/PardasHealth/dhis2-core/commit/11240d03e0ca019e9580c0fad71ed62244a01817) [afta-current-user-uid-binding.md](../afta-current-user-uid-binding.md)
- [`a9152350ac`](https://github.com/PardasHealth/dhis2-core/commit/a9152350ac51ecfeca5a00e9c26606678dd214b1) [afta-email-challenge-identity.md](../afta-email-challenge-identity.md)
- [`a107b60400`](https://github.com/PardasHealth/dhis2-core/commit/a107b60400fef98502c125452811ab33cdeac31c) [afta-login-email-challenge-uid.md](../afta-login-email-challenge-uid.md)
- [`90c44ffa76`](https://github.com/PardasHealth/dhis2-core/commit/90c44ffa766e6b413f0e08a94a08fa5d961abcfd) [afta-oidc-event-uid-binding.md](../afta-oidc-event-uid-binding.md)
- [`6856b0b9ea`](https://github.com/PardasHealth/dhis2-core/commit/6856b0b9eaa281fc423c2828d3b88241ec81e0e7) [afta-linked-logout-identity.md](../afta-linked-logout-identity.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
