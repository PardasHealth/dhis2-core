# Local FCS verification · 21 December 2026

Core work, JDK 17.0.21, Maven 3.9.12. Run in dhis-2 with loopback access.

```sh
mvn -o -pl dhis-support/dhis-support-artemis,dhis-support/dhis-support-hibernate,dhis-api -am -Dtest=CodeGeneratorTest,ExternalArtemisConnectionFactoryTest,ArtemisExternalTlsIntegrationTest,HibernateEncryptionPolicyTest,ApiTokenGenerationBufferTest,ApiTokenChecksumBufferTest,ArtemisAuditRedeliveryTest,ArtemisAuditBrokerIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test
```

The first run failed on missing Netty SocksVersion. After restoring that codec,
embedded delivery passed but the external connector also needed HttpRequest
and the sandbox denied socket creation. The final run includes both codecs.
The broker tests use temporary certificates. No production trust or keys tested.

From the sibling platform tests directory at 5d2490b with pre-existing local
compose.yaml edits, python3 -B -m unittest test_setup test_modes test_artifact_restart
passed 22 cases. These include SetupTest.test_init_generates_unique_secrets_without_printing_them,
SetupTest.test_https_requires_explicit_configuration_before_starting_services and
ArtifactRestartTest.test_restart_does_not_generate_a_missing_encryption_key.
These isolated fixtures do not prove deployed TLS or secret custody.

From core, run python3 -B with each of docs/security/tools/render_afta_selected_review.py
and docs/security/tools/render_afta_traceability.py and the --check flag.
Both passed after reviewed source hashes and generated traceability were refreshed.
python3 -B -m unittest discover -s docs/security/tools passed 12 tests.

## Core paths

- dhis-2/dhis-support/dhis-support-artemis/pom.xml
- dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/config/ExternalArtemisConnectionFactory.java
- dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/config/ExternalArtemisConnectionFactoryTest.java
- dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/DhisConfigurationProvider.java
- dhis-2/dhis-support/dhis-support-hibernate/src/main/java/org/hisp/dhis/config/HibernateEncryptionConfig.java
- dhis-2/dhis-support/dhis-support-hibernate/src/test/java/org/hisp/dhis/config/HibernateEncryptionPolicyTest.java

## Maven results

13 modules succeeded. 54 tests passed, zero skipped.

* dhis-2/dhis-api/src/test/java/org/hisp/dhis/security/apikey/ApiTokenChecksumBufferTest.java (6)
  clearsValidatorOwnedCopiesWithoutChangingCallerToken

* dhis-2/dhis-api/src/test/java/org/hisp/dhis/security/apikey/ApiTokenGenerationBufferTest.java (11)
  clearsOwnedComponentsAfterAssemblyOrFailure, failedWrapperCreationClearsUnreturnedPlaintext, realGeneratedTokensRetainChecksumAndHashCompatibility, successfulWrapperTransfersPlaintextOwnershipToCaller

* dhis-2/dhis-api/src/test/java/org/hisp/dhis/common/CodeGeneratorTest.java (4)
  testGenerateUid_Timestamp, testGetRandomUrlToken, testGetUid, testUidIsValid

* dhis-2/dhis-support/dhis-support-hibernate/src/test/java/org/hisp/dhis/config/HibernateEncryptionPolicyTest.java (12)
  compatibilityModeRetainsTheOriginalFallback, explicitPasswordIsNotTrimmedOrReplaced, legacyFallbackCiphertextRemainsReadableInCompatibilityMode, malformedPolicyCannotSelectCompatibilityMode, strictFailureAbortsSpringContextStartup, strictModeReadsCiphertextUsingTheSameExplicitKey, strictModeRejectsMissingAndBlankPasswords, strictModeRejectsTheBuiltInFallbackWithoutDisclosingIt

* dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/config/ArtemisAuditBrokerIntegrationTest.java (3)
  deadLetteredAuditEventCanBeRecoveredAfterFailureIsResolved, durableAuditMessageSurvivesBrokerRestart, failedAuditDeliveryIsRetriedAndThenDeadLettered

* dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/config/ArtemisExternalTlsIntegrationTest.java (8)
  expiredLeafRejectsConnectionEvenWithTrustedCa, invalidBrokerCredentialsRejectAfterTls, missingTruststoreRejectsConnection, plaintextClientCannotUseTlsOnlyBroker, tlsClientDoesNotFallBackToPlaintextBroker, trustedHostExchangesMessagesOverNegotiatedTls, untrustedCertificateRejectsConnection, wrongHostnameRejectsTrustedCertificate

* dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/config/ExternalArtemisConnectionFactoryTest.java (9)
  configuredCredentialsRemainOnExternalFactory, configuredTruststoreCannotSilentlyUsePlaintext, embeddedModeDoesNotUseExternalTlsConfiguration, explicitTruststoreIsPassedWithoutUrlInterpolation, malformedTlsSwitchCannotSelectPlaintext, passwordWithoutStoreIsRejectedWithoutDisclosingIt, plaintextDefaultRemainsExplicitlyNonTls, tlsRequiresHostVerificationAndModernProtocols, truststorePasswordIsConfidential

* dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/config/ArtemisAuditRedeliveryTest.java (1)
  retriesAreBoundedOnlyForAuditTopics

## Follow-up verification from a0d7feee5e

The earlier 54 cases above belong to 829d3cedc2. Do not add them to rerun totals.
Use Maven 3.9.12 with JDK 17 from dhis-2. The reactor minimum and compiler release
are 17. An independent Jasypt 1.9.3 fixture generated on Java 11 with the old
provider decrypted with 1.87 on Java 11. This proves that narrow library path
only. HibernateEncryptionPolicyTest.readsSettingWrittenByBouncyCastle170
checks the captured setting on Java 17 and rejects an unrelated key.

The first offline verify lacked Maven dependency plugin artifacts. Fetching
with certificate verification enabled resolved that issue. A separate copy of
a0d7feee5e reproduced dependency analysis failures in dhis-support-artemis,
dhis-support-audit and dhis-service-setting. Other declarations surfaced as
later modules became reachable. No earlier successful build is inferred.
The initial offline test reactor had unavailable web dependencies and a
forked JVM exit 134. A later Maven compiler process reported SIGSEGV in JDK 17
C2. The retries use JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=4".
The crash origin is unresolved. The workaround is limited to verification.

### Infrastructure fixtures

Both scripts in [deployment checks](FCS-deployment-configuration.md) passed.
The platform checkout was 5d2490b with operator edits to compose.yaml left
untouched. No production service or certificate was changed.

* checks/test-fcs-edge.sh exercised container/nginx-entrypoint.sh with
  container/nginx/https.conf.template on nginx:1.28-alpine (1.28.3,
  sha256:a8b39bd9cf0f83869a2162827a0caf6137ddf759d50a171451b335cecc87d236)
  and local nginx:alpine (1.31.4). Both passed redirect target, real TLS
  1.2/1.3, forwarded scheme, HSTS, untrusted chain and wrong hostname checks.
  Reload was accepted. This does not demonstrate real CA renewal or revocation.
* checks/test-fcs-signing.sh ran container/entrypoint.sh on Temurin 21.0.13+9.
  The fixture checked the RSA-3072 alias, private modes, unchanged store and
  configuration after restart, and refusal to start without encryption_password.
  The Java application launch was stubbed. Tomcat, database and provider order
  are separate boundaries.

### Application follow-up

[Suite ledger](evidence/fcs-test-runs.csv) gives test classes, source paths,
method names, counts and SHA-256 values for test sources and local Surefire
reports. The report hashes identify the run. XML files can include local
environment data and are intentionally excluded. Repeated runs differ in
timestamps and timings.

* c5cbb2c457 changes dhis-2/pom.xml and
  dhis-2/dhis-support/dhis-support-hibernate/pom.xml. The fixture and
  configuration tests are in HibernateEncryptionPolicyTest.
* 65fd2aff28 covers DhisConfigurationProvider.isEnabledStrict() and
  parseSecuritySwitch() in dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/DhisConfigurationProvider.java.
  The two Redis consumers are listed in [assessment](FCS-assessment.md).
  RedisConfigTlsTest and CacheInvalidationConfigTlsTest exercise
  honorsExplicitTlsChoice and invalidTlsSwitchStopsClientSetup. Spring's
  client reports FULL verification. No Redis server handshake was performed.
  The isolated system test initially lacked Lettuce and Netty TLS classes.
  Adding the managed test dependency and retaining Lettuce's BOM-aligned
  Netty dependencies resolved both class-loading errors.
* e05714ab81 adds both container scripts. The broker tests exercise
  ExternalArtemisConnectionFactory.create() with the direct Artemis client
  and transitive HTTP and SOCKS codecs. All 51 cases in the six focused
  suites passed, including eight broker handshake cases.

Run the selected suites separately. Totals overlap with the unit profile.

```sh
export JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=4"
mvn -pl dhis-support/dhis-support-cache-invalidation,dhis-support/dhis-support-artemis -am -Dtest=RedisConfigTlsTest,CacheInvalidationConfigTlsTest,ArtemisExternalTlsIntegrationTest,ExternalArtemisConnectionFactoryTest,DhisConfigurationProviderTest,HibernateEncryptionPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl dhis-test-integration,dhis-test-web-api -am -Pintegration-test -Dtest=PasswordManagerTest,AuditIntegrityPostgresTest,AuditLifecyclePostgresTest,AuthenticationAuditPostgresTest,CsrfAccessDeniedPostgresTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl dhis-test-web-api -am -Pintegration-h2-test -Dtest=SessionControllerTest,ApiTokenAuthenticationTest,ApiTokenStateAuthenticationTest,JwtBearerTokenTest,OidcLinkedLogoutIdentityH2Test -Dsurefire.failIfNoSpecifiedTests=false test
```

## Targeted verification

On 27 December 2026 the work checkout included six existing local Maven
declaration changes outside the targeted commits. Maven 3.9.12 used JDK 17,
the reactor release, with the JAVA_TOOL_OPTIONS above. From dhis-2 run

```sh
mvn -B -o -Punit-test -Dtest=AuthorizationServerKeyPasswordBufferTest,OidcKeystorePasswordBufferTest,HibernateEncryptionPolicyTest,ArtemisExternalTlsIntegrationTest,ExternalArtemisConnectionFactoryTest,RedisConfigTlsTest,CacheInvalidationConfigTlsTest,DhisConfigurationProviderTest -Dsurefire.failIfNoSpecifiedTests=false verify
```

All eight suites passed (71 cases, no skips). The subsequent dependency
analysis at dhis-web-api failed on dhis-support-audit and Log4j API/core
declarations and scopes. This was not a test failure. No clean baseline result
for that module is available. The changed signing code introduces no new
imports of those libraries. No analysis exclusions were added to dhis-web-api.

The 9 authorization-server cases in 36e22e5070 cover explicit RSA generation,
independent public fingerprints, retained PKCS12 identity, wrong alias and
password, public-only and undersized entries, malformed policy, disabled
generation, null PIN and PIN clearing. The 11 OIDC cases include real signing,
verification and cleanup. Tests establish key use and owned-buffer handling,
not physical destruction or provider validation.

Run both scripts as shown in [deployment](FCS-deployment-configuration.md).
The isolated signing check passed under Temurin 21.0.13. Nginx 1.28.3 at
platform 5d2490b passed TLS 1.2 and 1.3, HTTP redirect, HSTS, forwarded
scheme, unknown CA, wrong name, certificate expiry with verifier time advanced
two days, and reload. A local policy initially prevented a legacy ClientHello.
The final probe observed incoming server alerts for TLS 1.0 and 1.1 and
negotiated ECDHE-RSA-AES128-GCM-SHA256 on TLS 1.2. No client certificate
was needed. No revocation, production endpoint or mutual TLS pass is claimed.

The additional e6ca59c0ba run received a server handshake_failure alert for
an ECDHE-ECDSA-AES128-GCM-SHA256-only offer to the RSA fixture. This is a
certificate and cipher incompatibility check. It says nothing about whether
the project permits ECDSA. Both generator checks and all 13 documentation
tests passed. Missing criteria, changed wording, unsupported status, wrong
symbols and broken test bindings are rejected.

The integration-h2-test command above completed across 34 modules. All 62
cases passed without skips (11 API token, 38 JWT bearer, 2 API token state,
7 linked logout and 4 session controller). The 2026-12-27 ledger entries
identify the 71 targeted cases and 62 H2 cases by source and report digest.
The earlier PostgreSQL results are historical. H2 does not validate production
database settings, TLS transport or external identity providers.

For a clean packaging check, export dhis-2 at 36e22e5070 with git archive.
Run `mvn -B -nsu -pl dhis-web-server -am -Dskip.bundle.apps=true -DskipTests package`
from that export's dhis-2 directory. This omits frontend downloads and tests.
The first offline attempt lacked exec-maven-plugin 3.6.4. Check WEB-INF/lib
in the resulting WAR for the intended provider and both Netty codecs.

### Packaging and publication · 28 December 2026

The first online retry crashed in OpenLogic JDK 17.0.17 during web-api
testCompile (SIGSEGV). The same isolated export then completed all 34
backend packaging modules with the following command, reusing compiled
production classes. This is an incremental packaging result, not a clean
full verify or a bundled UI release.

```sh
mvn -B -nsu -pl dhis-web-server -am -Dskip.bundle.apps=true -Dmaven.test.skip=true -Dmaven.compiler.useIncrementalCompilation=false package
unzip -Z1 dhis-web-server/target/dhis.war | grep -E '/(bcprov|netty-codec-(socks|http)-|artemis-core-client)'
```

The WAR SHA-256 was
`2ffa53a495db38c018519f1229c8223773bddbcee8f20098e2ab5bdab403542b`.
WEB-INF/lib contained bcprov-jdk18on 1.87 only, artemis-core-client 2.57.0
and netty-codec-http and netty-codec-socks 4.2.19.Final. This verifies
packaging, not loaded provider order or an installed deployment. GitHub
confirmed work at 8e9a456a74. Actions and check-run queries returned no
runs for that SHA. No settings were changed.

## Final technical evidence · 28 December 2026

The focused command in [targeted verification](#targeted-verification) passed
71 test cases before dependency analysis failed. The separate command was

```sh
mvn -B -o -pl dhis-test-web-api -am -Pintegration-h2-test -Dtest=SessionControllerTest,ApiTokenAuthenticationTest,ApiTokenStateAuthenticationTest,JwtBearerTokenTest,OidcLinkedLogoutIdentityH2Test -Dsurefire.failIfNoSpecifiedTests=false test
```

It passed 62 cases. Together these are 133 executed cases with zero failures,
errors or skips. The separate 34-module WAR retry used the command and digest
under [packaging](#packaging-and-publication--28-december-2026). The 133
cases were not run by that retry.

In 3927bb945b the edge check passed bootstrap 503, health, ACME isolation,
scheme override and Secure cookie checks alongside all previous handshake
checks. Both 8e9a456a74 and 51481bf52b were confirmed remotely. Actions and
check-run lookups returned empty results. No hosted pass was credited.

The platform-aware generator check validated all 19 mappings, including the
configuration ranges and properties. All 12 distinct commit references
resolved in their respective repositories. The 13 targeted suite source
digests and all 13 Surefire report digests matched the ledger for 133 cases.
The selected-review check and 13 Python documentation tests passed.

## Client closure command · 28 December 2026

A separate export contained the committed dhis-2 sources plus the current
changes, with the six unrelated worktree POM edits excluded. All nine changed
implementation, build and test files matched e144604720 byte for byte. From
dhis-2 with Maven 3.9.12 and Microsoft JDK 17.0.21, the final command was

```sh
export JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=2"
taskset -c 10,11 mvn -e -o -B -pl dhis-services/dhis-service-setting,dhis-services/dhis-service-event-hook,dhis-services/dhis-service-core -am -Punit-test -Dmaven.compiler.useIncrementalCompilation=false -Dtest=InfrastructureAuditKeyTest,AuditIntegrityGuardTest,AuditIntegrityConfigTest,SystemSettingsTest,EmailTransportTlsTest,HttpRedirectTlsTest,DhisAuthorizationCodeTokenResponseClientTest,S3BlobStoreServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

The CPU affinity is host-specific. Select available CPUs or omit taskset.
All 23 reactor modules succeeded. The [ledger](evidence/fcs-test-runs.csv)
profile client-closure-2026-12-28 records 78 passing cases and zero skipped,
failed or errored. Counts are SMTP 4, HTTP redirect 1, relay key 2, audit
integrity 29, audit configuration 3, OIDC 3, S3 10 and system settings 26.
No rerun is counted twice or added to historical totals. Earlier attempts
encountered a Mockito retransformation VerifyError, JVM crashes, an invalid
compiler classpath diagnostic and a Maven reflection error. The later
successful run used unchanged assertions. The separate SMTP JUnit run overlaps.

EmailTransportTlsTest uses a temporary PKCS12 certificate and loopback SMTP
listeners. The matching trusted peer completed a second EHLO over TLS.
The missing capability, wrong identity and untrusted peer cases terminated
without proceeding to message delivery. HttpRedirectTlsTest checks upgrade,
same-origin, secure cross-origin, downgrade and sensitive-header decisions.
InfrastructureAuditKeyTest compares the resulting HMAC against JCA and
checks zeroed input after both initialization and length rejection.
The S3 and OIDC suites exercise functional behavior, not deployed trust.
The earlier Redis, Artemis, HTTPS and signing evidence remains historical.

### Runtime graph comparison

Resolve from dhis-2 at ed5d43876a and again after 03508be6a6 using
`mvn -B -o dependency:tree -Dscope=runtime -DoutputFile=target/fcs-runtime.txt`
after the dependencies are cached. Both graphs included 37 modules.
Group external JARs by Maven group, artifact and version. Direct nodes are
the first tree depth. Retain every module containing a deeper occurrence.
The [inventory](evidence/fcs-dependencies.csv) includes the selected client,
provider and adjacent transport packages. The historical OSV column is unchanged
for old entries. The new column uses GitHub-reviewed Maven records from
13a0c5c739b662161d82a8145a32fec6de9c2dbc (7,266 records after withdrawal
filtering). Compare exact listed versions and ECOSYSTEM intervals using
Maven 3.9.12 ComparableVersion. Introduced is inclusive, fixed and limit
are exclusive, last_affected is inclusive. The archived source SHA-256 was
9db73d9c2fb5da4b7fb28d2d59fa84e9e5665d4dde72780344d8e9f633177ad6.
No live secret or internal source file was submitted for matching.

### Updated transport WAR · e144604720

Packaging was repeated because the transport dependencies changed. Several
attempts on this host terminated inside the JVM, including an interpreted
run during coverage report generation. The successful incremental run used
OpenLogic 17.0.17 with class-data sharing disabled. The previous exploded
WAR and archive were moved aside in the disposable export. Tests were run
separately above. No code, trust or compiler release changes were used to
work around the JVM faults.

```sh
export JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=4 -Xshare:off"
mvn -o -B -pl dhis-web-server -am -Dmaven.compiler.useIncrementalCompilation=false -Dmaven.test.skip=true -Dskip.bundle.apps=true package
unzip -Z1 dhis-web-server/target/dhis.war | grep -E '/(httpcore5|jakarta.mail|bcprov|netty-codec-(socks|http)-|artemis-core-client)'
sha256sum dhis-web-server/target/dhis.war
```

All 34 modules succeeded. WEB-INF/lib contained only Jakarta Mail 1.6.8,
HTTP Core and HTTP Core H2 5.4.4 in their respective lines. BC 1.87,
Artemis core client 2.57.0 and the HTTP and SOCKS codecs 4.2.19.Final
remained present. The updated WAR digest was
`d2cb930c39b1c6dc578cd28f4176f68b763277863de2ad3610386f6a25d92b0e`.
This packaging check excludes frontend bundling and does not supersede the
earlier dependency-analysis result from verify. Both traceability checks,
including --platform ../dhis2-platform, and 13 documentation tests passed.
