# FIA_UAU.5.2 — Rules combining authentication mechanisms

Selected row 36. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Disabled or malformed enrolled factor types are rejected. Valid login proofs now also require a committed database reservation: email challenges and accepted TOTP steps cannot be reserved twice. The existing provider and OTP library are retained. Login proof consumption also checks and locks the current primary user row; stale secret/type snapshots and deleted users are rejected. The same locked primary row must now also retain the password hash, allow local login and not be disabled or expired. The legacy QR read now preserves a nonempty pending TOTP seed; explicit POST rotation remains available. JWT bearer authentication now rejects a mapped local account when disabled or expired before creating its principal; both username/email mappings and repeated requests through cached managers are checked. The existing OpenID lookup already filters disabled email accounts. This is bounded stateless bearer-admission evidence, not complete session-establishment, provider-combination or revocation policy.

## Acceptance and residual risk

Disabled-factor and login-replay subgaps have implementation changes dated 2026-11-09; factor-state consumption freshness is added on 2026-11-11. Full AFTA combination rules, cross-purpose consumption, freshness across other providers, roles and existing sessions, browser recovery, trusted time, backup/restore and deployed multi-node acceptance remain open. This row remains Partial evidence; see the remediation progress and replay record.

[Local regression evidence](../ci-2026-12-14.md) — TwoFactorAuthenticationPolicyTest

### FIA_UAU.5.2-AC-001 · HIGH · Partially Implemented

Disabled-factor and login-replay subgaps have implementation changes dated 2026-11-09; factor-state consumption freshness is added on 2026-11-11. Full AFTA combination rules, cross-purpose consumption, freshness across other providers, roles and existing sessions, browser recovery, trusted time, backup/restore and deployed multi-node acceptance remain open. This row remains Partial evidence; see the remediation progress and replay record.

Selected Rules combining authentication mechanisms control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java` — `class TwoFactorAuthenticationProvider`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthManager.java` — `public Authentication authenticate(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorReplayService.java` — `public boolean consume(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/TwoFactorController.java` — `public void generateQRCode(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthUtils.java` — `public static String generateTOTP2FAURL(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `public void sendEmail2FACodeByUid(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java` — `private void sendEmail2FACode(UserDetails userDetails)`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public DefaultAuthenticationEventPublisher authenticationEventPublisher(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java` — `if (!currentUserDetails.isEnabled() || !currentUserDetails.isAccountNonExpired())`

### Changes and checks

- [`85c6310a5b`](https://github.com/PardasHealth/dhis2-core/commit/85c6310a5bca76251f9981266570b0ab8046a85d) [afta-login-replay-protection.md](../afta-login-replay-protection.md)
- [`685579cd43`](https://github.com/PardasHealth/dhis2-core/commit/685579cd43e53b86fcaecd1570a9d74ece54b16c) [afta-factor-state-freshness.md](../afta-factor-state-freshness.md)
- [`6dcdde2c3e`](https://github.com/PardasHealth/dhis2-core/commit/6dcdde2c3eeb3cb5c9949e7c81cee187b9116319) [afta-account-state-freshness.md](../afta-account-state-freshness.md)
- [`bb1acc0c8d`](https://github.com/PardasHealth/dhis2-core/commit/bb1acc0c8d7ab63502aa641d01feb7c8fa8012a6) [afta-pending-qr-stability.md](../afta-pending-qr-stability.md)
- [`410acbc03e`](https://github.com/PardasHealth/dhis2-core/commit/410acbc03e1161d9fff73f7368fdbcb60599e786) [afta-totp-provisioning-uri.md](../afta-totp-provisioning-uri.md)
- [`a107b60400`](https://github.com/PardasHealth/dhis2-core/commit/a107b60400fef98502c125452811ab33cdeac31c) [afta-login-email-challenge-uid.md](../afta-login-email-challenge-uid.md)
- [`51eb123a81`](https://github.com/PardasHealth/dhis2-core/commit/51eb123a81f5e639b46f5f03231cf84231206795) [afta-mfa-failure-events.md](../afta-mfa-failure-events.md)
- [`8ba0cab106`](https://github.com/PardasHealth/dhis2-core/commit/8ba0cab106df3c4fd1024132183b2d34a59fb136) [afta-jwt-account-state.md](../afta-jwt-account-state.md)
- [`d62f105528`](https://github.com/PardasHealth/dhis2-core/commit/d62f10552816e93a19f8e4bb37e6f87a12bca44d) [afta-remediation-progress.md](../afta-remediation-progress.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
