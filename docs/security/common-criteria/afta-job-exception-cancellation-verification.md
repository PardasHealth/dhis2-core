# AE-056 exception and cancellation: native verification

Verified: **7 December 2026**. Branch: `work`. Verification commit: `d66d318ef9f2eaaafa452345120d8149575585fe`. Tested finish implementation: `3f1091f07cf2397cd94802de76c6f1f807604b1d`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056. Required sinks: both logs and the audit database.** This verification-only follow-up exercises the [existing exact finish producer](afta-job-finish-dual-sink.md). It changes no production behavior and adds no implementation fix.

**All 184 PostgreSQL/file cases passed, with zero failures, errors or skips.** Four new cases cover exception and controlled cancellation paths, each through enclosing commit and rollback:

- Exception: the production TEST job throws its configured synthetic private error. The actual runner, scheduler loop and store produce one FAILED finish, without a later spurious success record. MessageService is mocked for this fixture and restored in `finally`; notification delivery is not verified.
- Cancellation: a controlled job runs under the actual runner, loop, store and recording progress. It sets the real database cancellation flag and invokes `applyCancellation()` synchronously. The observed progress is cancelled without an abort, and the runner produces one STOPPED finish. The job resolver is mocked; background timing and concurrent cancellation are not exercised.

Each path has exactly matching canonical start and finish JSON in the collected UTF-8 file and PostgreSQL audit table. SQL independently verifies FAILED or STOPPED execution status and rescheduled SCHEDULED state before and after the enclosing outcome. Canonical records exclude the fixture job name and private error parameter. These exclusions do not establish privacy of all pre-existing job diagnostics.

| Code or record | Link |
| --- | --- |
| Four new controlled native cases, existing 180 regressions | [PostgreSQL/file fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Runner and final-finish decision | [JobScheduler](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/JobScheduler.java) |
| Actual cancellation application and finish routing | [Scheduler loop](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/DefaultJobSchedulerLoopService.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-job-exception-cancellation-verification-2026-12-07.json) |

Other job types/providers, queues, active/background timers, concurrent cancellation, denied/abnormal paths, notification delivery, collection failures, deployment recovery and cluster acceptance remain open. No outbox, loss-free delivery or crash-survival guarantee is added. **FAU_GEN.1.1 remains Partial evidence.** Implementation activity remains 85 distinct commits and 23 approved IDs have some bounded both-sink evidence, not full acceptance.
