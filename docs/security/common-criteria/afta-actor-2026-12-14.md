# JMS actor type validation

FAU_GEN.1.2-AC-003, FAU_GEN.2.1-AC-003 and FPT_TDC.1.1-AC-002 remain **Partially Implemented**.
Direct work branch commit, no PR. [Implementation and 61 passing unit cases](evidence/afta-actor-2026-12-14.json).

In `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/Audit.java`,
`org.hisp.dhis.artemis.audit.Audit.AuditBuilder.createdBy` binds a field-specific
ActorDeserializer.deserialize. Numeric and Boolean tokens previously became
account names. Invalid types now reach the existing generic delivery rejection
before either sink. Text names retain leading zeroes. Null and absent actors
retain existing handling. No schema, shared mapper or configuration changes.

In `dhis-2/dhis-services/dhis-service-audit-consumer/src/test/java/org/hisp/dhis/audit/AuditMessageValidationTest.java`,
`org.hisp.dhis.audit.AuditMessageValidationTest.nonTextActorCannotBecomeAnAccountName`
and `numericUsernameRemainsText` verify rejection and compatibility. Three negative
cases initially failed before the typed deserializer was installed. Hosted CI,
broker replay and producer identity trust remain unverified. A valid string alone
cannot establish who acted. Invalid messages follow existing retries and DLQ policy.
