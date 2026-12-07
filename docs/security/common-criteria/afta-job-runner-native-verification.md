# AE-056 actual runner: native start verification

Verified: **7 December 2026**. Branch: `work`. Verification commit: `1db8c5248d7dc0274e40dc2d87144db8f9d2585f`. Tested start implementation: `3265d535c6f5d89e09b2069060b6a579dcd6d540`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056. Required sinks: both logs and the audit database.** This verification-only follow-up exercises the [existing accepted-start producer](afta-job-start-dual-sink.md) through the actual runner, loop service, store and controlled TEST job. Production behavior and implementation counts are unchanged.

**All 168 PostgreSQL/file cases passed, with zero failures, errors or skips.** Four new cases run successful and reported-failure jobs through both enclosing commit and rollback. Jobs have a single controlled stage and no simulated wait. Native SQL independently verifies `lastexecutedstatus` COMPLETED or FAILED and rescheduled `jobstatus` SCHEDULED. The runner's final success attempt does not overwrite the observed failed result in these controlled cases.

Each actual run produces one matching canonical accepted-start JSON record in the collected UTF-8 log file and PostgreSQL audit table. The record remains JOB_START / START_ACCEPTED with STORE_OWNED_STATELESS_TRANSACTION scope, independent of the enclosing outcome. It excludes the private fixture job name and parameter message. The fixture loads the existing production scheduler migration to supply native-only fields absent from Hibernate-generated schema.

Subsequent [exact committed finish implementation](afta-job-finish-dual-sink.md) adds requested/returned status, cancellation-flag override and actual-runner finish file/database evidence. Earlier review/test results retain their historical scope; remaining deployment and other-path acceptance stays open.

| Code or record | Link |
| --- | --- |
| Four actual runner cases and existing 164-case regression coverage | [Native integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Runner | [JobScheduler](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/JobScheduler.java) |
| Controlled successful/failed work | [TestJob](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/TestJob.java) |
| Exact command and source/report/log hashes | [Execution record](../evidence/afta-job-runner-native-verification-2026-12-07.json) |

**The collected record still describes accepted start.** Reading a completed/failed SQL status does not establish a corresponding finish/failure event in both audit sinks. Native cancellation, exception/denied/concurrent paths, queues, background scheduler/timers, collection failures, deployment recovery and cluster acceptance remain open. No production outbox, loss-free delivery or crash-survival guarantee is added.

**FAU_GEN.1.1 remains Partial evidence.** Implementation activity remains 84 distinct commits and 23 approved IDs have some bounded both-sink evidence; these are not fully accepted events.
