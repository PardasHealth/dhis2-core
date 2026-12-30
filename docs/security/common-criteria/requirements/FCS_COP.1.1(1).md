# FCS_COP.1.1(1) — Cryptographic operation iteration

Selected row 13. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Password hashing, token hashing and field encryption are code candidates; the four numbered iterations are not defined in the supplied list. Strict explicit-key startup validation is available and enabled by the platform; it does not identify or approve this unresolved crypto iteration.

## Acceptance and residual risk

For this particular iteration, obtain operation, approved algorithm, mode, key size, standard and provider requirements; then map and test the matching operation. Do not assign an iteration to a feature by guesswork.

### FCS_COP.1.1(1)-AC-001 · HIGH · Blocked

For this particular iteration, obtain operation, approved algorithm, mode, key size, standard and provider requirements; then map and test the matching operation. Do not assign an iteration to a feature by guesswork.

Selected Cryptographic operation iteration control. Normative definition needed before security behavior can be verified.



**PARTIALLY_IMPLEMENTED · PARTIALLY_VERIFIED** · Retained setting and wrong-key checks passed. PKCS12 reload passed. Token and password evidence historical. Temporary HMAC bytes cleared after initialization and rejection.

- [Provisional selection](../FCS-security-target-pending.md#fcs_cop11) · Formal approval pending · Deployment unverified
- Supplied wording — 13.		FCS_COP.1.1(1) (الزام دوم از کلاس رمزنگاری سند چک‌لیست الزامات امنیتی)
- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — FCS_COP.1.1(1)-AC-001

- Boundary — HibernateEncryptionConfig.aes128StringEncryptor and addProvider
- [Configuration](../FCS-deployment-configuration.md) — encryption.password, encryption.require_explicit_password, oauth2.server.jwt.keystore.path, source.pg1.key
- [Verification](../FCS-test-evidence.md) — HibernateEncryptionPolicyTest.readsSettingWrittenByBouncyCastle170 and InfrastructureAuditKeyTest
- Remaining — Obtain operation, mode, algorithm, size, standard and provider per iteration. No assignment inferred.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/PasswordEncoderConfig.java` — `class PasswordEncoderConfig`
- core `dhis-2/dhis-support/dhis-support-hibernate/src/main/java/org/hisp/dhis/config/HibernateEncryptionConfig.java` — `class HibernateEncryptionConfig`

### Changes and checks

- [`27a7c8ddf6`](https://github.com/PardasHealth/dhis2-core/commit/27a7c8ddf6099e5c724194a30a416d9d91344e87) [afta-explicit-encryption-key.md](../afta-explicit-encryption-key.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
