# FCS review · 21 December 2026

[Selection provenance](afta-source-provenance.md) and [acceptance](acceptance.csv)
identify 16 primary HIGH elements and three optional elements. The approved
Security Target, edition and completed selections remain unavailable. All 16
primary decisions are BLOCKED before and after this change. Zero verified passes.
No separate RBG, distribution or exchange element was selected. Do not equate
absence from this list with exemption from another profile.

The [matrix](FCS-traceability-matrix.csv) retains each provisional criterion and
points to its existing requirement page. Optional items are outside the primary
count. Review their dependencies before final scope approval. The existing
[register](afta-requirement-traceability.csv) keeps its historical evidence ratings.

## Candidate operations

Paths below start in dhis-2. No COP iteration is assigned by inference.

* dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/PasswordEncoderConfig.java
  supplies Spring BCryptPasswordEncoder in passwordEncoder(). The same package's
  AuthorizationServerConfig.java uses jwkSource(), loadJWKSetFromKeystore() and
  generateEphemeralKey() for configured or ephemeral RSA signing material.
  Ephemeral generation uses JCA RSA with 2048 bits. Neither establishes approval.
* dhis-api/src/main/java/org/hisp/dhis/security/apikey/ApiKeyTokenGenerator.java
  calls generatePersonalAccessToken() and hashToken(). CRC32 checks transcription,
  not authenticity. dhis-api/src/main/java/org/hisp/dhis/common/CodeGenerator.java
  uses SecureRandomHolder.GENERATOR in generateSecureRandomCode(). Token tests
  exercise generation and compatibility, not entropy validation.
* HibernateEncryptionConfig.init(), tripleDesStringEncryptor(),
  aes128StringEncryptor() and addProvider() cover Jasypt legacy DESede and
  AES-CBC settings. See [migration history](crypto-and-two-factor-gaps.md).
  No algorithm, salt, IV, key, credential or stored representation changed.
* [Broker transport](afta-external-broker-tls.md) is one outbound client.
  Inventory remaining HTTP integrations, identity providers, mail, directory
  services, database drivers and proxies with the operator. Record negotiated
  parameters, trust sources, rejection tests and provider versions per route.
  [Deployment](FCS-deployment-configuration.md) separates server evidence.

This focused implementation review does not establish a complete dependency
advisory assessment, provider validation, MAC/signature profile, production
secret inventory or deployed certificate policy.
