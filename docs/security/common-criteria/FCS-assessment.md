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
JDBC and logging. Only the old provider returned matches. A no-match result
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
