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
