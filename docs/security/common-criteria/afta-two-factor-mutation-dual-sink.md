# Two-factor configuration records in both required sinks

Updated: **6 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-015. Required sinks: both logs and audit database. Status: Partial evidence.**

## Existing inventory and new history

`UserTwoFactorAuditController` and `TwoFactorAuditQueryService` query current account settings. Their counts/list are inventory, not proof that changes were recorded in both required sinks. The user model also marks its secret and two-factor type getters `@JsonIgnore`; ordinary JSON inspection does not establish a safe mutation history.

`TwoFactorAuthService` now stages immutable events for ENROLL_TOTP, ENROLL_EMAIL, ENABLE, SELF_DISABLE and PRIVILEGED_RESET after updating in-memory configuration and before persistence/transport can exit the method. Existing constructor arguments, authorization/proof guards, UID resolution, secret-buffer handling and transaction policy remain intact. Spring supplies the publisher through its aware lifecycle interface.

Each event contains subject/caller UIDs, operation and previous/resulting type enums. It retains no User/principal object, seed, encoded challenge, proof, password, email body/address or display name. Enrollment reads only an authenticated native principal UID when available; anonymous or opaque Spring principals remain unresolved. Other operations retain the passed native caller UID. SYSTEM and `initiatorVerified=false` distinguish context snapshots from independent authentication proof.

Staging before email delivery matters: a checked delivery exception may leave managed state eligible for commit under the surrounding transaction policy. The observer records the staged configuration even if normal method return is skipped; it does not claim delivery succeeded. No transaction policy is changed here.

`TwoFactorMutationAuditListener` runs synchronously in its owning context and observes the enclosing Spring transaction. Outcomes include COMMITTED, ROLLED_BACK and COMPLETION_UNKNOWN; read-only, savepoint rollback and missing-transaction cases are separately labeled. `stateScope=STAGED_ACCOUNT_OBJECT` makes clear that previous/resulting types are in-memory snapshots, not independent database confirmation. Another change in the same transaction can supersede them.

Under existing global sink switches, the collector writes `SECURITY_AUDIT_RECORD <JSON>` and identical JSON through `SecurityAuditPersistence` (`REQUIRES_NEW`). API/SECURITY, AE-015 code, independent record UUID and UTC timestamps identify records. No schema, endpoint, configuration default, authentication policy or SMTP behavior is added or changed.

Implementation: [`d012e3ef60`](https://github.com/PardasHealth/dhis2-core/commit/d012e3ef60e3b59af48655effe7440b7ab636854).

| Code or check | Evidence |
| --- | --- |
| Five configuration-operation producers and safe actor snapshot | [TwoFactorAuthService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java) |
| Immutable metadata-only event | [TwoFactorMutationEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/TwoFactorMutationEvent.java) |
| Transaction completion and canonical sinks | [TwoFactorMutationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/TwoFactorMutationAuditListener.java) |
| 18 completion/privacy/sink/failure/dispatch cases | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/TwoFactorMutationAuditTest.java) |
| 12 operation/guard/unknown-actor/checked-delivery/failure controls | [Producer tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/TwoFactorMutationProducerTest.java) |
| 12 existing UID, email-challenge and enrollment-buffer cases | Three compatibility suites in the execution record |
| 25 PostgreSQL/file cases, including four added TOTP/self/privileged-reset cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-two-factor-mutation-dual-sink-2026-12-06.json) |

## Verification and remaining acceptance

**All 67 targeted tests passed with zero failures, errors or skips.** This is new producer/collector coverage, not an executable failing-parent baseline claim. Unit dependencies are mocked. Four added native PostgreSQL cases commit real service TOTP enrollment and enablement, then commit or roll back self-disable or privileged reset. SQL readback checks persisted MFA type/secret presence. Canonical rows match actual flushed UTF-8 file contents; seeds and target names are absent. The twenty-one prior cases continue to pass. Committed fixtures are removed from the isolated database while preserving PostGIS reference data.

Email enrollment, email enablement and the checked delivery-failure case are producer controls with mocked dependencies, not real SMTP or native email-path acceptance. No new HTTP MFA acceptance fixture is claimed. Existing UID authorization and owned seed-buffer regressions pass alongside the new cases. CI selects and requires both new unit classes and the root suite; static definition checks do not claim hosted CI success.

Enable `audit.logger=on` and `audit.database=on`, keep the collector at effective INFO, provision the existing audit schema and route records into the required retained collector. A failed post-completion audit write cannot undo a committed account change; Spring can log/suppress callback failures. Fixed diagnostics carry no private provider/codec cause. No durable outbox, replay, alert transport, fsync or crash-survival guarantee is added.

Direct User/store/SQL writes, bulk changes, external MFA providers, real email and HTTP collection, production configuration/recovery, downstream session invalidation and all-path acceptance remain open. Routine email challenge refresh and QR reads are outside this configuration-change producer. COMMITTED describes the enclosing transaction and must not be interpreted as verified delivery or every client's updated state.

Thirteen approved IDs have some bounded both-sink evidence; this is not thirteen fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
