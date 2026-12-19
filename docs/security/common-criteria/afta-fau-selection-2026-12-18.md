# FAU_SEL.1.1-AC-001 · 18 December 2026

HIGH, partially implemented. The AFTA acceptance tab row 74 and repository
criterion agree. ISO/IEC 15408-2:2026 §8.7.6.3 permits event type as a selection
attribute. The full project set of subject, object and additional attributes is
still unresolved. This change preserves the existing scope and type contract.

[AuditMatrixConfigurer.configure](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurer.java)
reads each selection once. An absent or empty property keeps the historical
defaults. parseAuditTypes rejects a nonempty list containing only separators
or whitespace. DISABLED still explicitly disables a scope, and valid types
combined with DISABLED retain the existing behavior. Invalid tokens never
appear in the exception. Consumer availability rules still apply.

[AuditMatrixConfigurerTest](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurerTest.java)
passed 13 cases including rejectsImplicitDisableAndNeverEchoesRawTokens and
eachScopeUsesOneConfigurationSnapshot. [AuditMatrixLocalePolicyTest](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixLocalePolicyTest.java)
passed 15 cases including invalid configuration across three locales.
Direct JUnit Platform 6.1.3, JDK 21 targeting release 17, explicit Mockito
agent and the previously resolved classpath with isolated verified Commons IO.
No failures or skips. [Report and source hashes](evidence/afta-fau-selection-2026-12-18.json).

From dhis-2 the equivalent Maven selection is
`mvn -pl dhis-support/dhis-support-artemis -am -Punit-test -Dtest=AuditMatrixConfigurerTest,AuditMatrixLocalePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`.

The Common Criteria workflow already selected both suites. Added missing
DataExportQueryBuilderTest execution and expected report, producer script
coverage and both ephemeral PostgreSQL checks. The four producer cases and
both disposable PostgreSQL 17 scripts passed locally. Workflow YAML parsed
with unchanged read-only permissions. Hosted CI remains a separate gate.
