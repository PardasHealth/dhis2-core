# FCS_TLSC_EXT.1.4 — Extended TLS client

Selected row 73. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Application integrations, broker and JVM libraries can act as clients; no complete selected client-TLS profile is established.

## Acceptance and residual risk

Obtain this exact FCS_TLSC_EXT definition; inventory outbound clients and prove required versions, ciphers, hostname/peer validation, failure behavior and certificate handling.

### FCS_TLSC_EXT.1.4-AC-001 · HIGH · Blocked

Obtain this exact FCS_TLSC_EXT definition; inventory outbound clients and prove required versions, ciphers, hostname/peer validation, failure behavior and certificate handling.

Selected Extended TLS client control. Normative definition needed before security behavior can be verified.



**PARTIALLY_IMPLEMENTED · PARTIALLY_VERIFIED** · Broker trusted and rejected peers, Redis configuration only. SMTP trusted peer passed, absent STARTTLS, wrong name and untrusted chain rejected. Redirect policy passed. OIDC and S3 tests are functional only.

- [Provisional selection](../FCS-security-target-pending.md#fcs_tlsc_ext14) · Formal approval pending · Deployment unverified
- Supplied wording — 73.		FCS_TLSC_EXT.1.4 ( الزام شماره10-  کلاس کانال ها/مسیرهای مورد اعتماد/TLS-Client)
- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — FCS_TLSC_EXT.1.4-AC-001

- Boundary — ExternalArtemisConnectionFactory.create, RedisConfig.lettuceConnectionFactory, CacheInvalidationConfig.redisUri, EmailMessageSender.configureTransport, HttpClientUtils.SECURE_REDIRECTS and WebhookHandler.configure. Additional clients listed under symbols
- [Configuration](../FCS-deployment-configuration.md) — artemis.ssl.enabled, artemis.ssl.truststore.path, redis.use.ssl, artemis.ssl.truststore.type, artemis.ssl.truststore.password, keyEmailTls, filestore.endpoint, route.remote_servers_allowed, jakarta-email.version, httpcomponents-core.version
- [Verification](../FCS-test-evidence.md) — ArtemisExternalTlsIntegrationTest.trustedHostExchangesMessagesOverNegotiatedTls and wrongHostnameRejectsTrustedCertificate, RedisConfigTlsTest and CacheInvalidationConfigTlsTest plus EmailTransportTlsTest and HttpRedirectTlsTest
- Remaining — Obtain clause and client inventory. Verify negotiated ciphers and identity checks for each deployed endpoint.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/config/ArtemisConfig.java` — `class ArtemisConfig`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthorizationServerConfig.java` — `private static @Nonnull RSAKey generateEphemeralKey(`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
