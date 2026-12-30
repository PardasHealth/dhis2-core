# FCS_CKM.4.1 — Destroy cryptographic keys (optional)

Selected row 64. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

FCS_CKM.4.1 is not an element in the supplied 2026 inventory; that edition addresses destruction under FCS_CKM.6. Persisted secrets are not a destruction mechanism.

## Acceptance and residual risk

Obtain the AFTA edition and actual requirement. Define keys/material, destruction events/methods and backup/media behavior; demonstrate the approved destruction method. Do not automatically substitute a different element.

### FCS_CKM.4.1-AC-001 · MEDIUM · Deferred – Medium

Obtain the AFTA edition and actual requirement. Define keys/material, destruction events/methods and backup/media behavior; demonstrate the approved destruction method. Do not automatically substitute a different element.

Explicitly optional key lifecycle scope. Retain for evaluation and check dependencies.



**PARTIALLY_IMPLEMENTED · NOT_VERIFIED** · Owned PIN cleanup passed on both paths. Retention passed. Destruction untested. Temporary HMAC bytes cleared after initialization and rejection.

- [Provisional selection](../FCS-security-target-pending.md#fcs_ckm41) · Formal approval pending · Deployment unverified
- Supplied wording — 64.		FCS_CKM.4.1 تخریب کلید رمزنگاری (اختیاری)
- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — FCS_CKM.4.1-AC-001

- Boundary — AuthorizationServerConfig.jwkSource and KeyStoreUtil.readKeyStore. Temporary PIN copies cleared on success and failure. Signing store retained. No approved key destruction demonstrated
- [Configuration](../FCS-deployment-configuration.md) — oauth2.server.jwt.keystore.path, oauth2.server.jwt.keystore.alias, oauth2.server.jwt.keystore.password, oauth2.server.jwt.keystore.key-password, oauth2.server.jwt.keystore.generate-if-missing, DHIS2_HOME, signing.p12, source.pg1.key
- [Verification](../FCS-test-evidence.md) — AuthorizationServerKeyPasswordBufferTest and test-fcs-signing.sh and InfrastructureAuditKeyTest
- Remaining — Resolve edition and material scope. Test destruction on disposable media and backups.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/entrypoint.sh` — `keytool -genkeypair`
- core `dhis-2/dhis-support/dhis-support-hibernate/src/main/java/org/hisp/dhis/config/HibernateEncryptionConfig.java` — `class HibernateEncryptionConfig`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
