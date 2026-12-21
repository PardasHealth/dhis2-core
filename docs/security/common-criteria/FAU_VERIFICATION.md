# Local verification and source index · 19 December 2026

[FAU matrix](FAU_PROGRESS.md) · [Deployment prerequisites](FAU_RELAY.md) · [ISO source crosswalk](FAU_ISO_AFTA.md)

## December 19

[AE-006 incident recovery](FAU_RELAY.md#ae-006-incident-recovery) passed within the 34-case run.

[Source and report hashes](evidence/afta-fau-2026-12-19.json) cover 34 passing
AuditLogManagementPostgresTest cases. The direct JUnit run used the verified
temporary Commons IO dependency from the paging run.

* FAU_GEN.1.1-AC-046 through 052 map to MetadataChangeAudit post-commit callbacks
  and metadataCallbacksReachFileAndDatabase. Eight entity types exercise commit
  and unconfirmed outcomes, including update-only restrictions. AC-053 maps to
  importReported and exportWritten in metadataTransferReportsReachFileAndDatabase.
  assertMetadataRecords compares every stored payload with the file and checks
  unique IDs, timestamps, operations, subjects, outcomes and recorder versus
  thread UID for FAU_GEN.1.2-AC-001 and FAU_GEN.2.1-AC-001. Live ORM registration,
  request paths and initiating identity beyond the thread remain open.
* FAU_STG.4.1-AC-001 maps to InfrastructureAudit.drain and
  fullStoragePreservesAndRecoversWithoutConcurrentDuplication. STOP to BUFFER
  to STOP at full quota preserves the event until recovery. All five Python
  producer tests passed. test_thread_contention_and_retry_at_capacity exercises
  audit_event.publication_lock, contention rejection, retry and the queue limit.
  The process lock serializes threads before they open the POSIX lock file.
  Separate processes continue to use POSIX locks. Busy producers must retry.

* FAU_GEN.1.1-AC-037 maps to TrackerAccessAudit.recordExport in
  patientExportReachesFileAndDatabase. AC-044 and AC-045 map to AggregateDataAudit
  recordImport and recordExport in bulkTransferReachesFileAndDatabase. The fixture
  calls package-private methods reflectively for each report status and dry-run
  flag. These cases verify writer reports without claiming client receipt.
* AC-057, AC-058, AC-060 and AC-062 map to OperationalAudit in
  operationalOutcomesReachFileAndDatabase. It refreshes and closes a real Spring
  root context, supplies sync and app outcomes and invokes the denial callback.
  The fixture distinguishes absent context identity from a request UID.
* AC-061 maps to InfrastructureAudit.verify in failedClockCorrectionsAreNeverRoutine.
  At a configured 2000 ms threshold, a failed zero change and successful 2000 ms
  change reach both destinations. A successful 1999 ms change is routine.
  Both out-of-range clock values are rejected before collection.

* FAU_GEN.1.2-AC-001 and FAU_GEN.2.1-AC-001 map to InfrastructureAudit.process
  and verify. preservesObservedIdentityAndSelectionAcrossRetries checks a changed
  operator binding, clock threshold change and both OS identities. Recovery
  matches the two logged payloads without duplicate records.
  legacyReceiptRequiresOriginalLogForRecovery verifies the
  [receipt upgrade](FAU_RELAY.md#upgrading-timestamp-only-receipts) and holds
  unverifiable evidence until the original log can be checked.

## December 16

The first eight worksheet columns were reviewed as source context. The 79 IDs
and acceptance values in A:G agreed before the new controls. The local register
now advances AE-003, AE-059, AE-061 and four storage criteria to partial. No
worksheet edits or new formal selections. Earlier evidence remains dated.

The Java source is [InfrastructureAudit](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/InfrastructureAudit.java).
The [integration suite](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/AuditLogManagementPostgresTest.java)
uses a real PostgreSQL container, Spring transactions, the production repository
and an immediate-flush file appender. The fixtures sign synthetic observations.
They do not execute a backup or change a system clock.

| HIGH criterion | Methods | Verification |
| --- | --- | --- |
| FAU_GEN.1.1-AC-003 | recordConfiguration, verify, persist | configurationStagesUseAuthenticatedUidOrExplicitUnknown checks native UID, absent identity, all stages and a rejected database write. |
| FAU_GEN.1.1-AC-059 | verify, process, persist | authenticatesSourcesAndPairsSafeRecords checks backup and restore starts, completions and failures. reconcilesIndependentRestoreEvidenceWithoutDuplicateRows removes test rows and rebuilds the same payload from the retained envelope. |
| FAU_GEN.1.1-AC-061 | verify | Signed manual changes, correction at 1000 ms, exclusion at 999 ms, sync configuration, failure and denial. rejectsTamperingWrongSourceUnsafeFieldsAndReplay checks rejection and no secret echo. |
| FAU_STG.1.1-AC-001 and .1.2-AC-001 | JdbcAuditRepository.deleteMatching, verifyStoredRecord and AuditIntegrityGuard | [Protection and recovery](afta-fau-storage-2026-12-16.md) covers deletion guards, tamper detection and database failures. Direct SQL and file grants remain environmental. |
| FAU_STG.3.1-AC-001 | level, available, drain | reportsCapacityTransitionsUsingConfiguredQuota checks inclusive warning, critical, full, invalid settings and configured overrides. |
| FAU_STG.4.1-AC-001 | processQueue, process, persist | fullStoragePreservesAndRecoversWithoutConcurrentDuplication and unavailableDatabaseAndPersistentRejectionKeepDurableEvidence cover concurrent drains, quota exhaustion, missing table, rejected writes, three-attempt hold and operator recovery. |

## Execution

* Direct JUnit Platform 6.1.3 on JDK 21, javac release 17, isolated Testcontainers
  PostgreSQL, using the integration module's resolved classpath. The expanded
  AuditLogManagementPostgresTest passed 19 cases. AuditIntegrityPostgresTest
  passed 21 and AuditLifecyclePostgresTest passed 14. The application-context
  AuditRepositoryFailureRecoveryTest passed its one case separately. Zero failures, skips or
  aborts. This rerun supersedes overlapping cases in earlier evidence. See
  [the JVM fallback](afta-fau-storage-2026-12-16.md). To rerun in a healthy
  Maven environment, use the command below from dhis-2.
* [Producer](../../../scripts/security/audit_event.py) and
  [tests](../../../scripts/security/test_audit_event.py) passed four cases via
  `python3 -B -m unittest discover -s scripts/security`. These cover signed
  format, rejection of unsafe fields, queue bounds and STOP admission policy.
* `sh docs/security/common-criteria/checks/test-audit-storage-size.sh` passed
  in a disposable PostgreSQL 17 cluster for above, equal, below, invalid and
  missing limits, unsupported tables, absent schema, and preservation of data.
* A simulated quota, rejected writes and a missing table do not establish
  physical disk exhaustion, production time provenance, authenticated agent
  deployment, independent alert delivery, or the full business-operation policy.
  No hosted runs were returned for 58944525d3, ed84e2244c or 98e528c626.

```sh
mvn -pl dhis-test-integration -am -Pintegration-test -Dtest=AuditLogManagementPostgresTest,AuditIntegrityPostgresTest,AuditLifecyclePostgresTest,AuditRepositoryFailureRecoveryTest -Dsurefire.failIfNoSpecifiedTests=false test
```

## AE-038 and AE-039 · latest regression

[Source and launcher hashes](evidence/afta-fau-regression-2026-12-16.json)
cover eight suites. The current counts supersede the earlier runs above.
The local cached Commons IO 2.22.0 failed both CRC and SHA-1 verification.
The isolated replacement from Maven Central matched the recorded SHA-1 and
passed ZIP verification. The original cache was left unchanged. The direct
JUnit run with the replacement passed 111 tests with no skips or aborts.

| Suite | Passed |
| --- | ---: |
| AggregateDataAuditTest | 15 |
| DataExportQueryBuilderTest | 19 |
| DataValueChangelogQueryBuilderTest | 15 |
| DataValueChangelogStoreTest | 5 |
| AuditRepositoryFailureRecoveryTest | 1 |
| AuditLifecyclePostgresTest | 16 |
| AuditLogManagementPostgresTest | 19 |
| AuditIntegrityPostgresTest | 21 |

In HibernateDataEntryStore.upsertValues, WriteCounts.read samples PostgreSQL
transaction-local insert and update statistics on the same JDBC connection
before and after upsert batches. WriteCounts.publishSince requires nonnegative
deltas totaling the JDBC affected count. It excludes subsequent soft deletes.
It reports UPSERT_COUNTS_UNCONFIRMED on a mismatch rather than claiming an
action. Require track_counts, an active transaction and the ordinary datavalue
table. Partitioned deployments, custom triggers, speculative conflict accounting
and unavailable statistics need separate validation. Two extra SQL round trips
per nonempty upsert group have not been benchmarked in production.

DataValueChangelogStoreTest.distinguishesCommittedWriteKindsBeforeTransactionCompletion
exercises the real store in a test transaction and observes the events before
rollback. AggregateDataAudit.onActivity records CREATE or UPDATE only after
commit. AuditLifecyclePostgresTest.aggregateActivityReachesBothSinksOnlyAfterCommit
verifies both actions with actual PostgreSQL and file readback from separately
published activities. This is complementary evidence, not one end-to-end test.
[Concurrent SQL control](checks/test-audit-upsert-counts.sh) passed on an
isolated PostgreSQL 17 cluster. Writer A reported one insert and no updates.
Writer B reported one insert and one conflict update. Its rollback left only
the first writer's value. This test does not execute the application service.

## Password changes

FAU_GEN.1.1-AC-012 now covers DefaultUserAccountService.updateExpiredPassword,
MeController.changePassword and UserObjectBundleHook.postUpdate. OperationalAudit
publishes a UID-only event to PasswordRestoreAuditListener. It keeps existing
restore semantics and distinguishes a verified current password from a metadata
actor snapshot. Missing metadata callers are never inferred from the subject.
Without a transaction the outcome remains TRANSACTION_UNVERIFIED.

[Source and suite hashes](evidence/afta-password-changes-2026-12-19.json)
record 35 service, listener and hook cases plus 11 PostgreSQL cases.
UserAccountServiceTest checks publication. PasswordRestorePostgresTest checks
commit, rollback, self-service and unresolved metadata actor readback in both
destinations. MeController compiled separately. The producer HTTP request and
metadata import were not exercised end to end by these 46 cases.

## Common security review

FAU_SAR.1.1, 1.2, 2.1 and 3.1 AC-001 use SecurityAuditReviewController.read,
SecurityAuditReview.read and JdbcAuditRepository.queryRecords. The provisional
review role is ALL, consistent with the existing security administration route.
The service also checks authentication and authority before repository access.
The ordinary read observer and enabled integrity checks remain in the path.

Request `GET /api/audits/security?event=AE-004&from=2026-01-01T00:00:00Z&limit=50`.
Optional exact recorder and event filters combine with inclusive from and
exclusive until (requires from). The result is a no-store JSON array ordered by
descending audit ID. Supply the last id as beforeId for the next page. The
default limit is 50, maximum 100. Invalid filters return 400. Only SECURITY
records coded AE-001 through AE-062 qualify. Time is UTC. Recorder is the
stored createdBy. Actor and subject UIDs, operation and outcome may be absent
on older events. Never infer the initiator from the recorder. Raw data and
arbitrary attributes are excluded.

[Verification](evidence/afta-security-review-2026-12-19.json) includes
securityReviewRequiresAuthorityAndProjectsOnlySelectedFields on PostgreSQL
and validatesAndBoundsSecurityRequestsWithoutCaching in standalone MockMvc.
Production role approval, live interceptor behavior, direct database grants
and evaluator readability remain separate evidence.

## Optional read selection

FAU_SEL.1.1-AC-001 uses AuditMatrixConfigurer.selection, AuditMatrix.excludesRead
and AuditManager.send. Two optional dhis.conf properties apply after scope and
type selection and username resolution. Set `audit.selection.subjects` to exact
usernames and `audit.selection.objects` to DHIS2 object UIDs, separated by
semicolons. Leave empty for unrestricted selection. Values within a list are
alternatives. Both configured dimensions must match when known. Missing identity
or UID never excludes an event on that dimension. Restart to apply.
Only optional Artemis READ events are narrowed. SECURITY and independent
canonical producers are unaffected. These attributes are provisional.

[34 local cases](evidence/afta-selection-2026-12-19.json) include
AuditMatrixLocalePolicyTest.optionalReadsMatchBothDimensionsAfterActorResolution
and invalidObjectSelectorsFailWithoutEcho. Hosted execution remains outstanding.

### Local Maven regression on 19 December

The integration-test profile for dhis-test-integration and dependencies passed
93 cases with zero failures and errors. AuditLogManagementPostgresTest ran 35,
AuditIntegrityPostgresTest 21, AuditRepositoryTest 26 and PasswordRestorePostgresTest
11. The two pre-existing disabled 200k insertion benchmarks were skipped.
These results overlap the direct launcher runs above. No hosted run is implied.

## Incident recovery

[21 December local results](evidence/afta-incidents-2026-12-21.json) cover 53 passes.
AuditLogManagementPostgresTest.detectsEffectivePolicyReloadWithoutAttributingPollThread
pairs AE-003 policy changes with UNKNOWN attribution. Its
processingFailuresSurviveRestartWithoutRecursiveCollection checks AE-006 and
FAU_GEN.1.2-AC-001 field recovery for three causes. AuditConsumerFailureDiagnosticsTest
and AuditMessageValidationTest cover consumer diagnostics and validation.
rejectsTamperingWrongSourceUnsafeFieldsAndReplay checks AE-062 policy rejection.
These fixtures do not establish live broker redelivery or independent log retention.

## Executor and storage

[21 December local results](evidence/afta-executor-storage-2026-12-21.json)
record 101 passing tests across eight suites, including 63 PostgreSQL cases.
The register separates application implementation from test coverage, hosted
runs and operational evidence. The original worksheet combined those questions.

* FAU_GEN.2.1-AC-001 maps DefaultJobSchedulerLoopService.startRun to JobStartEvent
  and JobStartAuditListener. JobStartAuditTest.executorIsDistinctFromUnverifiedRequester
  checks the log, attributes and recorder after authenticated executor selection.
  The scheduler transition remains SYSTEM. The executor UID must match the
  principal after authentication and does not prove a human requester.
* FAU_STG.4.1-AC-001 maps SecurityAuditPersistence.persist to InfrastructureAudit.buffer
  and recoverSecurity. AuditLogManagementPostgresTest.synchronousSecurityWritesRespectStopAndBufferAcrossRestart
  covers policy switching, preservation, duplicate recovery and failure to acquire
  a transaction. See the [operating limits](FAU_RELAY.md#synchronous-security-records).
