# Targeted FCS review · 28 December 2026

The current scope contains **16 distinct IDs**. The [matrix](FCS-traceability-matrix.csv)
groups rows 13, 14, 65 and 66 under FCS_COP.1.1 and retains all four source
iterations. Rows 63 and 64 are in scope despite their historical optional tags.
The historical 16 primary rows below are a different population.

The supplied wording is reproduced from the selected review in each requirement
page and the matrix. It consists of labels, not complete clauses. No signed
Security Target, refinements, edition or assignment table was located in the
checkout or the available Drive search. The acceptance text is the project's
provisional criterion. No unrelated protection profile was used.

Seven IDs have partial application controls (COP, both CKM and four TLSC).
Nine depend on the external edge (three HTTPS and six TLSS). This describes
responsibility for the observed behavior. In particular, no client-certificate
enforcement was observed for rows 77–79. The [pending register](FCS-security-target-pending.md) separates proposals
from current behavior. Technical evidence is partial for 12 IDs. Destruction
and the three unassigned client-authentication clauses have no direct
acceptance result. All 16 have validated code or infrastructure references.
No formal approval or production verification is recorded. The matrix status
field tracks formal disposition only. The implementation_status and
verification_status columns describe technical work independently. Filter **selected_id** to follow a requirement or
**source_ranges**, **symbols** and **configuration_path** for reverse lookup.
Shared observations are not assignments of a behavior to an unknown clause.

## Historical scope · 21 December 2026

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

The advisory inventory below covers selected runtime libraries. Provider
validation, MAC/signature selections, production secret inventory and
deployed certificate policy remain open.

## Dependency and client follow-up

Baseline a0d7feee5e includes 829d3cedc2. The [runtime inventory](evidence/fcs-dependencies.csv)
maps direct and transitive paths by reactor module. Maven dependency:tree
with -Dscope=runtime succeeded on 37 modules. The baseline and revised trees
each contain 476 distinct JAR package/version pairs including reactor modules.
The only pair replaced globally and in the web-server dependency set was
org.bouncycastle:bcprov-jdk15on 1.70 with bcprov-jdk18on 1.87.
Module paths and dependency scopes can change even when versions do not.

The OSV Maven querybatch check on 21 December covered 67 public package/version
pairs including the removed provider, Netty classifiers grouped by artifact,
Jasypt, Nimbus, OTP, PEM, Spring Security, Redis, sessions, Tomcat, Artemis,
JDBC and logging. Only the old provider returned matches in that historical OSV sample. A no-match result
describes the database response that day. It does not cover all third-party
software, container packages, deployed overrides or future advisories.

| GitHub advisory | Affected operation |
|---|---|
| [CVE-2024-34447](https://github.com/advisories/GHSA-4h8f-2wvx-gg5w) | TLS endpoint identity |
| [CVE-2024-29857](https://github.com/advisories/GHSA-8xfc-gm6g-vgpv) | Certificate parameter processing |
| [CVE-2023-33201](https://github.com/advisories/GHSA-hr8g-6v94-x4m9) | LDAP certificate lookup |
| [CVE-2024-30171](https://github.com/advisories/GHSA-v435-xc8x-wvr9) | RSA key exchange |
| [CVE-2023-33202](https://github.com/advisories/GHSA-wjxj-5m7g-mg7q) | ASN.1 processing |

The direct production import is in HibernateEncryptionConfig.addProvider().
The AES settings path uses the provider. No direct use of the advisory-specific
operations was established from that import. Indirect selection depends on
provider order and runtime consumers. Replace the old JAR as a unit and never
install both provider lines. Check production overrides before rollout.

### TLS client inventory

The [HTTP client source list](evidence/fcs-http-clients.txt) records production
imports of Spring RestTemplate or RestClient, JDK HttpClient and Apache
HttpClients. It includes OIDC, application hub, SMS, exchange, synchronization,
monitoring and event hooks. Imports can include handlers and omit indirectly
constructed clients. They do not prove active traffic or HTTPS enforcement.

Under dhis-2/dhis-support/dhis-support-system/src/main/java/org/hisp/dhis,
support/config/ServiceConfig.java restTemplate() creates the Spring client,
system/util/HttpClientUtils.java createCloseableHttpClient() builds the pooled
Apache client and configuration/RedisConfig.java lettuceConnectionFactory()
configures Redis. The second Redis path is
dhis-2/dhis-support/dhis-support-cache-invalidation/src/main/java/org/hisp/dhis/cacheinvalidation/redis/CacheInvalidationConfig.java
redisClient() and redisUri(). Both use DhisConfigurationProvider.parseSecuritySwitch().
See [operator checks](FCS-deployment-configuration.md) before asserting any
deployed protocol, trust or certificate behavior.

## Repository closure · 28 December 2026

The current [dependency inventory](evidence/fcs-dependencies.csv) distinguishes
the dated OSV responses from a new [GitHub-reviewed advisory snapshot](https://github.com/github/advisory-database/tree/13a0c5c739b662161d82a8145a32fec6de9c2dbc).
All 37 runtime trees were resolved in a separate export without the six
operator POM edits. Public JAR group/artifact/version pairs fell from 446
to 445 after the two transport corrections. Of the final pairs, 154 were
direct somewhere and 434 transitive somewhere. These sets overlap. The
inventory retains the 109 relevant current pairs and three historical
entries. Direct and transitive module names are recorded separately.

The historical BC 1.70 control matched five reviewed advisories. The actual
BC 1.87, Jasypt, Nimbus, JSSE-facing Netty and managed crypto library versions
had no matching reviewed cryptographic advisory in that snapshot. This is a
version comparison, not a statement that the entire product is vulnerability-free.

| Coordinate | Applicability and decision |
|---|---|
| com.sun.mail:jakarta.mail 1.6.7 | EmailMessageSender uses the SMTP implementation through Commons Email. [GHSA-9342-92gg-6v29](https://github.com/advisories/GHSA-9342-92gg-6v29) applies to the version. Moved to 1.6.8 without changing the javax.mail namespace. |
| org.apache.httpcomponents.core5:httpcore5-h2 5.3.4 | [GHSA-v3jc-474w-2wm6](https://github.com/advisories/GHSA-v3jc-474w-2wm6) affects HTTP/2 header decoding. The application builders use the classic client. Runtime exposure via other consumers was not established. Aligned the transitive artifact with existing httpcore5 5.4.4. |
| org.apache.tomcat.embed:tomcat-embed-core 11.0.27 | [GHSA-hjgg-fgrg-v37h](https://github.com/advisories/GHSA-hjgg-fgrg-v37h) concerns RewriteValve processing. No application registration located. Keep affected rules out of external overrides and evaluate 11.0.29 or newer separately. |
| org.springframework.security:spring-security-web 7.1.1 | [GHSA-jvvm-h938-83p5](https://github.com/advisories/GHSA-jvvm-h938-83p5) concerns ELRequestMatcher. No application use located. Avoid external expression-based matcher configuration and evaluate the aligned 7.1.3 line separately. |

Other version matches concerned LZ4, Aircompressor, Snappy, JasperReports,
Reactor buffering and Jackson processing. Those operations fall outside the
16 selected controls. No general framework or compression upgrade was made.
No assertion is made about non-Maven dependencies, vendor overrides, runtime
JDK patches, shaded components without coordinates or later advisories.

### Client boundaries

The matrix identifies the source ranges for the following client paths.
Inspection and behavioral testing are distinguished here.

- SMTP now enables and requires STARTTLS and identity checking together.
  Only a persisted case-insensitive false opts out. Omission defaults to TLS.
  The fixture tested trusted and rejected peers and missing STARTTLS.
- Apache HttpClientUtils and WebhookHandler share a redirect strategy which
  rejects a move from HTTPS to a different scheme while retaining Apache's
  sensitive-header checks. There is no custom trust manager. Unit tests
  exercise the actual policy, not every remote integration.
- The OIDC token exchange uses the JDK client with its default no-redirect
  policy. Spring RestTemplate, data exchange and SMS use the JDK-backed
  simple request factory on the reviewed paths. RouteService uses Spring's
  Reactor connector with no application opt-in to following redirects.
  URL configuration and operating environment trust remain deployment inputs.
  See the [additional HTTP inventory](evidence/fcs-http-clients.txt).
- Both Lettuce factories retain their verified configuration behavior.
  Artemis uses JSSE TLS 1.2/1.3, explicit host verification and no trust-all.
  Earlier broker handshake evidence still applies. Redis live handshakes
  remain an operator check.
- S3BlobStoreService passes the selected endpoint to both AWS SDK v2 client
  and presigner. No retry to a plaintext endpoint is implemented here.
  Explicit HTTP overrides remain possible for compatibility. The existing
  storage suite uses mocks, not a remote HTTPS service. Filesystem and
  transient stores have no external transport.

Signing generation, PKCS12 retention and OIDC PIN cleanup were reviewed
against their existing tests. AuditIntegrityGuard already clears its decoded
key. InfrastructureAudit now clears its own decoded per-message copy on both
success and failure. Provider-held key material, configuration strings,
retained stores and media are separate lifecycle boundaries.
