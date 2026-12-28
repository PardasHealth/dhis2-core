# FCS_CKM.1.1 — Generate cryptographic keys (optional)

Selected row 63. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Core has RSA ephemeral generation; the platform provisions a persistent RSA-3072 signing store.

## Acceptance and residual risk

Select approved algorithms, key sizes, randomness/provider requirements and lifecycle; verify production generation, permissions, restart and rotation.

### FCS_CKM.1.1-AC-001 · MEDIUM · Deferred – Medium

Select approved algorithms, key sizes, randomness/provider requirements and lifecycle; verify production generation, permissions, restart and rotation.

Explicitly optional key lifecycle scope. Retain for evaluation and check dependencies.



**PARTIALLY_IMPLEMENTED · PARTIALLY_VERIFIED** · RSA-3072 reload and explicit RSA-2048 generation passed. Invalid policy, key size, alias and password rejected.

- [Provisional selection](../FCS-security-target-pending.md#fcs_ckm11) · Formal approval pending · Deployment unverified
- Supplied wording — 63.		FCS_CKM.1.1  تولید کلیدرمزنگاری 1( اختیاری)
- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — FCS_CKM.1.1-AC-001

- Boundary — AuthorizationServerConfig.jwkSource and KeyStoreUtil.readKeyStore. Explicit signing policy, JCA ephemeral key or retained PKCS12
- [Configuration](../FCS-deployment-configuration.md) — oauth2.server.jwt.keystore.path, oauth2.server.jwt.keystore.alias, oauth2.server.jwt.keystore.password, oauth2.server.jwt.keystore.key-password, oauth2.server.jwt.keystore.generate-if-missing, DHIS2_HOME, signing.p12
- [Verification](../FCS-test-evidence.md) — AuthorizationServerKeyPasswordBufferTest and test-fcs-signing.sh
- Remaining — Approve generation, custody and rotation. Verify actual backup and restore.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthorizationServerConfig.java` — `private static @Nonnull RSAKey generateEphemeralKey(`
- platform `container/entrypoint.sh` — `keytool -genkeypair`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
