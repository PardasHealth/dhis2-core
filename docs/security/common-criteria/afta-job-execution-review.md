# AE-056 scheduled-job execution: source review

Reviewed: **7 December 2026**. Branch: `work`. Snapshot: `0eeaa4f81cc6194107250abe02acabb0db072aad`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056, scheduled job execution or failure. Required sinks: both logs and the audit database.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) supplies the project event selection; no verbatim normative clause is claimed here.

This is a source review and implementation plan. It supplies no new execution or both-sink evidence, adds no implementation fix and leaves requirement status and progress charts unchanged. [AE-055 configuration mutation evidence](afta-job-configuration-dual-sink.md) does not establish execution auditing.

Subsequent [nine-case runner verification](afta-job-runner-verification.md) exercises these routing decisions with mocked collaborators. It does not establish native SQL outcomes or both-sink collection.

Subsequent [committed-start implementation](afta-job-start-dual-sink.md) adds safe collection at the actual store commit boundary. The original review below remains historical; finish/failure/cancellation and deployment acceptance remain open.

Subsequent [exact committed finish implementation](afta-job-finish-dual-sink.md) adds requested/returned status, cancellation-flag override and actual-runner finish file/database evidence. Earlier review/test results retain their historical scope; remaining deployment and other-path acceptance stays open.

## Observed producer paths

| Path | Source observation | Audit implication |
| --- | --- | --- |
| Run admission | `JobScheduler.runDueJob` calls `tryRun`; a false result returns without executing the job. The store attempts a guarded SCHEDULED-to-RUNNING update, requiring an enabled job and no other RUNNING job of the same type. | Distinguish an accepted start from rejected admission. A false result can also represent a caught store error; do not infer a specific rejection reason. |
| Start observation | `DefaultJobSchedulerLoopService.tryRun` reads a `JobEntry` after a positive store result and publishes `schedulerStart`. A missing entry returns false after the write. | A post-write lookup can fail or race with another change. An audit design must account for the interval between a committed transition and record collection. |
| Normal or failed progress | The runner calls the job implementation, then checks cancellation and `isSuccessful()`. Unsuccessful progress calls `finishRunFail` even without an exception. `RecordingJobProgress.isSuccessful` auto-completes the final running process before evaluating statuses. | Exception-only instrumentation misses reported failures. Progress and exception text must not be copied into canonical records. |
| Exception and cancellation | Cancellation exceptions are classified using `isAborted`; other exceptions call `finishRunFail`. `finishRunCancel` requests STOPPED but publishes `schedulerFailed`, whose metadata operation is FAILED. | Hook FAILED is not sufficient proof of actual FAILED execution status. Cancellation needs a distinct safe observation. |
| Final success attempt | The runner calls `finishRunSuccess` in `finally`. The store update only matches RUNNING, so a preceding finish normally prevents a second successful transition. | Test that failed/cancelled runs do not acquire a misleading completion-success record, including concurrent cancellation. |
| Persisted outcome | `tryFinish` writes `lastexecutedstatus` as STOPPED when `cancel=true`, otherwise the requested status. It separately changes `jobstatus` to DISABLED or SCHEDULED. `JobEntry` exposes current `status`, not `lastexecutedstatus`. | Neither a requested finish status nor the later scheduling status alone proves the persisted execution result. Capture exact returned transition fields if claiming a database outcome. |
| Transaction boundary | `runWriteInStatelessSession` opens a separate stateless session and transaction, commits before returning the row count, catches runtime errors and returns zero. | An enclosing application transaction is not the commit boundary of these SQL writes. Do not label their outcomes using unrelated Spring transaction completion. A lost commit acknowledgement still needs careful handling. |
| Hook routing | `SpringEventHookPublisher` dispatches only when EVENT_HOOKS_ENABLED is enabled. Factories attach the entire `JobEntry`, including name, parameters, schedule and queue fields. Loop post-actions use `doSafely`, which catches exceptions. | Hooks alone do not prove required collection. Avoid broad job-object serialization; dispatch configuration, observer failure and committed-write/collection gaps need explicit verification. |

## Next implementation and acceptance checks

- Generate a dedicated immutable record containing only safe job UID, fixed event/phase/status codes and explicitly labelled actor provenance. Do not retain job objects, parameters, names, cron/queue text, progress messages, credentials or exception details.
- Base persisted-result claims on the actual SQL transition result, including cancellation overrides. Keep request, committed transition and collection outcomes distinct. Reuse the canonical log/database format without enabling generic object logging.
- Exercise the actual runner with controlled successful, reported-failure, exception, cancellation and aborted paths. Verify no duplicate success after failure, admission/no-op behavior and the relevant independent SQL transaction boundaries.
- Read matching canonical records from a flushed log file and PostgreSQL audit table with business scopes disabled. Independently query job state; mock event publication is insufficient.
- Check missing-entry/post-write lookup failures, duplicate/concurrent transitions, collector failures, disabled hooks, restart and production recovery. No outbox, loss-free delivery or crash-survival claim is established by this review.

**FAU_GEN.1.1 remains Partial evidence. AE-056 both-sink acceptance remains open.**

## Reviewed source fingerprints

The hashes bind this review to source at the snapshot above; they are not test report hashes.

| Source | SHA-256 |
| --- | --- |
| [Runner](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/JobScheduler.java) | `df657d4c96657d983a94175fa63e1e5733cf560befe5df38bd7b06933deb0190` |
| [Scheduler transitions](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/DefaultJobSchedulerLoopService.java) | `a45c2e743c3d8a78ca02b2ac66e229037e405b4e6620b839036c2230ed6e6305` |
| [Stateless SQL and transactions](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/HibernateJobConfigurationStore.java) | `ca99d990784a56b21ef25e40b886ebdfd52e9dcac6e382414ca39f13c347d84a` |
| [Hook event factories](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/eventhook/EventUtils.java) | `14d7836a9f4aecc99380ebdf4291d03f63f00d0f80966c119ea77f76c90e7b01` |
| [Conditional hook publisher](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/eventhook/SpringEventHookPublisher.java) | `c1631d862fefb1c19498d3936b2bda7c6b1fd46bb2ccb50f09d7fdc87dc0c05d` |
| [Job snapshot](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/scheduling/JobEntry.java) | `92882e11a25812a0ec8c91792d300957aefe4caf6b35f97481ab53f2f250484c` |
| [Progress result](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/RecordingJobProgress.java) | `0ecc4ed100e303b5985b299e11335a0dc47a386925631817c00f3a907b17233e` |
