# AE-056 runner outcome verification

Verified: **7 December 2026**. Branch: `work`. Verification commit: `88bc65e1e0a8e4c974fb79a890ea33b0446f7aa3`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056. Required sinks: both logs and the audit database.** This test-only follow-up to the [scheduled-job source review](afta-job-execution-review.md) changes no production behavior and adds no implementation fix or both-sink acceptance.

**All 9 targeted unit cases passed, with zero failures, errors or skips.** The actual `JobScheduler.runDueJob` executes against mocked loop-service, job, progress and settings collaborators. The tests cover rejected admission, successful progress, reported failure without an exception, cancelled versus aborted progress, cancellation exceptions with both abort states, execution exceptions and a start/authentication exception before progress exists. Call-order checks distinguish the initial failure/cancellation operation from the final success attempt.

The runner attempts `finishRunSuccess` in `finally` after an admitted job. These unit checks do not prove that the database rejects a second finish, that persisted outcomes match requested statuses, or that concurrent cancellation cannot override the requested result. Those require native SQL/runner evidence described in the source review. No background scheduling is started.

Subsequent [committed-start collection](afta-job-start-dual-sink.md) adds native store/file/database evidence. The nine runner unit cases below retain their original scope; actual job execution and finish/failure/cancellation collection remain open.

| Code or record | Link |
| --- | --- |
| Actual runner | [JobScheduler](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/JobScheduler.java) |
| Nine runner decision cases | [JobRunnerOutcomeTest](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/scheduling/JobRunnerOutcomeTest.java) |
| CI selector and required-suite guard | [Regression workflow](../../../.github/workflows/cc-audit-regression.yml) |
| Exact command, source/report/log hashes and limitations | [Execution record](../evidence/afta-job-runner-verification-2026-12-07.json) |

CI statically selects and requires this suite; hosted execution is not claimed. **AE-056 still needs a safe producer and matching collected file/database records. FAU_GEN.1.1 remains Partial evidence.** Implementation activity remains 83 distinct commits, and 22 approved IDs retain some bounded both-sink evidence; AE-056 is not added to that count.
