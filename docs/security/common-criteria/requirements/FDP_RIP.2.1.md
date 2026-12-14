# FDP_RIP.2.1 — Residual information after reuse

Selected row 20. Gap / evidence not established. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

File retention, garbage collection or ordinary deletion do not demonstrate complete residual-data protection. Bounded best-effort follow-ups clear resolver-owned token characters, private checksum-validation copies, SHA/CRC encoding storage, generation components and plaintext not transferred to a successful wrapper. Caller-owned successful outputs remain available; immutable/runtime copies, physical JVM erasure and the full memory/storage/replica/backup boundary remain unproven. The TOTP validation precheck now clears its owned decoded secret array in a finally block, including invalid-length rejection. OTP-library/caller/runtime copies and full physical residual protection remain unproven. TOTP enrollment now clears its owned raw random seed after encoding or encoding failure, before user mutation/persistence. The intended encoded secret and full runtime/storage residual guarantee remain outside that array cleanup. The MFA replay fingerprint helper now clears its owned UTF-8 challenge array after hashing or failure, preserving SHA-256 output and replay reservation behavior. Immutable strings, provider/runtime copies and full residual-resource protection remain unproven. QR generation now clears its temporary UTF-8 input, current PNG backing buffer and owned bit matrix after processing/failure, retaining the returned PNG copy and prior normalization/error behavior. Earlier growth allocations and library/runtime copies remain unproven. Audit payload compression/decompression now clears its owned UTF-8, current compressed-output backing allocation and decoded byte arrays after use/failure, retaining caller payloads and codec semantics. Earlier growth/library/runtime copies remain unproven. Email challenge and shared secure-token string wrappers now clear their owned random character arrays after conversion, preserving returned strings and the public character generator ownership contract. Immutable/runtime/provider copies remain unproven. The custom PKCE hash now clears its owned ASCII verifier array after digest success/failure; immutable/framework copies remain unproven. Keystore loading now clears its owned store-password character copy, both generic OIDC key loaders clear owned entry-password copies, and the authorization-server JWK-source caller clears its optional owned pin on success/failure. Source strings, borrowed public-helper pins, returned keys and existing failures/defaults are preserved. This is bounded Java-array hygiene; provider copies, physical erasure and full protected-resource coverage remain unproven.

## Acceptance and residual risk

Define the protected resources and platform boundary; demonstrate allocation/deallocation protection for memory, files, media, replicas and backups. The linked buffer-hygiene changes do not establish complete protected-resource coverage.

[Local regression evidence](../ci-2026-12-14.md) — ApiTokenSecretBufferTest, AuthorizationServerKeyPasswordBufferTest

### FDP_RIP.2.1-AC-001 · HIGH · Blocked

Define the protected resources and platform boundary; demonstrate allocation/deallocation protection for memory, files, media, replicas and backups. The linked buffer-hygiene changes do not establish complete protected-resource coverage.

Selected Residual information after reuse control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-hibernate/src/main/java/org/hisp/dhis/config/HibernateEncryptionConfig.java` — `class HibernateEncryptionConfig`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenResolver.java` — `public String resolve(HttpServletRequest request)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/security/apikey/ApiKeyTokenGenerator.java` — `private static void clearChecksumBuffers(CodeAndChecksum extracted)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/common/HashUtils.java` — `private static String hashChars(HashFunction function, char[] chars)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/common/CRC32Utils.java` — `public static long generateCRC32Checksum(`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/security/apikey/ApiKeyTokenGenerator.java` — `protected static char[] generatePatToken(ApiTokenType type)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/security/apikey/ApiKeyTokenGenerator.java` — `public static TokenWrapper generatePersonalAccessToken(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthUtils.java` — `static boolean verifyTOTP2FACode(String code, String secret, long now)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `public void enrollTOTP2FA(@Nonnull User user)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorReplayService.java` — `private static String fingerprint(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthUtils.java` — `public static byte[] generateQRCode(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `private static byte[] compress(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `private static String decompress(`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/common/CodeGenerator.java` — `public static String getRandomSecureToken(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `public static Email2FACode generateEmail2FACode(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisCustomAuthorizationRequestResolver.java` — `private static String createHash(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/KeyStoreUtil.java` — `char[] password = keystorePassword.toCharArray();`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/provider/GenericOidcProviderBuilder.java` — `private static RSAPublicKey getPublicKey(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/provider/GenericOidcProviderBuilder.java` — `private static JWK getJWK(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthorizationServerConfig.java` — `return loadJWKSetFromKeystore(keyStore, alias, pin);`

### Changes and checks

- [`20342bc346`](https://github.com/PardasHealth/dhis2-core/commit/20342bc3467840a006afdf4596a024ea96e04458) [afta-token-secret-buffer.md](../afta-token-secret-buffer.md)
- [`f9ab1c6c86`](https://github.com/PardasHealth/dhis2-core/commit/f9ab1c6c86eb6cb22f866a479e42bb37b347e1bf) [afta-token-checksum-buffers.md](../afta-token-checksum-buffers.md)
- [`469ad5a9d0`](https://github.com/PardasHealth/dhis2-core/commit/469ad5a9d024e9a6f7cd6002b51101274e7cb30f) [afta-hash-crc-buffer-hygiene.md](../afta-hash-crc-buffer-hygiene.md)
- [`2493199a48`](https://github.com/PardasHealth/dhis2-core/commit/2493199a48ff5e85a5688177eccc33c8643edbd9) [afta-token-generation-buffer-hygiene.md](../afta-token-generation-buffer-hygiene.md)
- [`8c36aaa0c5`](https://github.com/PardasHealth/dhis2-core/commit/8c36aaa0c58db153945a8d513567e169d9c5ab8f) [afta-totp-validation-buffer.md](../afta-totp-validation-buffer.md)
- [`46af98846e`](https://github.com/PardasHealth/dhis2-core/commit/46af98846e7b30daf77de51e85baaa8f4f3bbae1) [afta-totp-enrollment-buffer.md](../afta-totp-enrollment-buffer.md)
- [`bfbb87408c`](https://github.com/PardasHealth/dhis2-core/commit/bfbb87408c6c92835cd90654815f511a9d7e8615) [afta-replay-fingerprint-buffer.md](../afta-replay-fingerprint-buffer.md)
- [`b5313faa57`](https://github.com/PardasHealth/dhis2-core/commit/b5313faa57d714e6721404f3f59d926a5928ca88) [afta-qr-owned-buffers.md](../afta-qr-owned-buffers.md)
- [`fdf52396c2`](https://github.com/PardasHealth/dhis2-core/commit/fdf52396c23f065c8ef542c28799415cc54701e1) [afta-audit-codec-buffers.md](../afta-audit-codec-buffers.md)
- [`e98b283c8b`](https://github.com/PardasHealth/dhis2-core/commit/e98b283c8be740d62e39bad3b87152b3532da930) [afta-generated-secret-characters.md](../afta-generated-secret-characters.md)
- [`e3d4f49dd2`](https://github.com/PardasHealth/dhis2-core/commit/e3d4f49dd2158875c8caae9add912d30326e2c7a) [afta-pkce-failure-policy.md](../afta-pkce-failure-policy.md)
- [`648b10b78b`](https://github.com/PardasHealth/dhis2-core/commit/648b10b78b4b2d731ea9128c40799d17906adc51) [afta-keystore-password-buffers.md](../afta-keystore-password-buffers.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
