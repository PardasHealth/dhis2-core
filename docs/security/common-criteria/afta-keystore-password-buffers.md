# Keystore-owned password character cleanup

Updated: **30 November 2026**. Branch: `work`.

**Selected source row: 20 (`FDP_RIP.2.1`). Status: Gap.** This adds best-effort cleanup for four owned password-character copies. It does not establish the full residual-information requirement.

The loaders previously created temporary `char[]` passwords with `toCharArray()` and left them populated after key/store loading returned or failed. The patch clears those owned copies in `finally` blocks:

| Owned copy | Cleanup boundary |
| --- | --- |
| `KeyStoreUtil.readKeyStore`: store password encoding | After `KeyStore.load`, before returning/propagating its error and closing the input stream |
| `GenericOidcProviderBuilder.getPublicKey`: entry password | After RSA-key/public-key loading, including failure |
| `GenericOidcProviderBuilder.getJWK`: entry password | After private-key-JWT JWK loading, including failure |
| `AuthorizationServerConfig.jwkSource`: optional entry pin | After JWK-source construction or key-loading failure; null remains null |

Provider key-password arrays are allocated after successful store loading, retaining the prior evaluation order. The original configuration strings/maps remain available. Returned keystores, RSA keys and JWK sources remain usable. The public `KeyStoreUtil.loadRSAPublicKey` receives a borrowed `char[]`; this patch leaves that caller-owned array untouched and clears copies at the callers that created them. Existing disabled/unused key paths, null server pin, checked exceptions/wrapped causes and generation policy remain in place. No configuration migration is required.

Implementation: [`648b10b78b`](https://github.com/PardasHealth/dhis2-core/commit/648b10b78b4b2d731ea9128c40799d17906adc51).

| Code or check | Evidence |
| --- | --- |
| Store-password copy and borrowed-pin helper | [KeyStoreUtil](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/KeyStoreUtil.java) |
| Two owned generic-provider entry-password copies | [GenericOidcProviderBuilder](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/provider/GenericOidcProviderBuilder.java) |
| Authorization-server owned pin | [AuthorizationServerConfig](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthorizationServerConfig.java) |
| Success/failure observations, caller ownership, unused paths, real store loading and key usability | [11 core cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/oidc/OidcKeystorePasswordBufferTest.java) |
| Server pin success/failure, null pin and missing-store policy | [4 server cases](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/security/config/AuthorizationServerKeyPasswordBufferTest.java) |
| Existing provider builder/parser compatibility and exact hashes/command | [Execution record](../evidence/afta-keystore-password-buffers-2026-11-30.json) |

The unchanged loaders failed **6 of 11 core cases** and **2 of 4 server cases**, with zero errors/skips. Those eight failures observe populated owned arrays after the operations. Final verification passed **all 25 targeted unit cases**: eleven core, four server and ten existing provider/configuration checks, with zero failures, errors or skips. CI selects and requires all four suites; hosted CI success is not claimed.

Tests retain references to the actual arrays passed to the mocked key/store APIs, verify their original password contents during use, then require zeros afterward on success and failure. Caller-owned helper pins remain unchanged. Separate controls load a real temporary PKCS12 store, reject a wrong password, and generate a synthetic PKCS12 RSA fixture with the JDK `keytool`. The keys loaded through both provider paths still produce and verify a real RSA-signed assertion after cleanup. This is selected JDK/provider compatibility evidence, not all formats/providers/HSMs or live OAuth2/IdP exchange.

The configuration/caller strings, KeyStore/Nimbus/JVM/provider copies, backing native memory and returned key material remain outside this clearing boundary. No physical erasure or JIT/GC guarantee is established. Define the protected resource/platform inventory and prove the required allocation/deallocation behavior for memory, files, media, replicas and backups before closing row 20. Password/key lifecycle, other loaders, chosen-provider startup and deployment acceptance remain open. **Row 20 remains Gap; no full AFTA requirement is closed.**
