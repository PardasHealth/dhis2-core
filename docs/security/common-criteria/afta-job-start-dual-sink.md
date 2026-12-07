# AE-056 committed start collection in both sinks

Verified: **7 December 2026**. Branch: `work`. Implementation: [`3265d535c6`](https://github.com/PardasHealth/dhis2-core/commit/3265d535c6f5d89e09b2069060b6a579dcd6d540).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056, accepted-start subset. Required sinks: both logs and the audit database.** The [source review](afta-job-execution-review.md) and [runner routing verification](afta-job-runner-verification.md) retain their original scope; this implementation adds accepted-start evidence.

Subsequent [actual-runner verification](afta-job-runner-native-verification.md) adds successful/reported-failure execution, SQL finish-state and accepted-start file/database checks. Original results below retain their own scope; finish/failure event collection remains open.

Subsequent [exact committed finish implementation](afta-job-finish-dual-sink.md) adds requested/returned status, cancellation-flag override and actual-runner finish file/database evidence. Earlier review/test results retain their historical scope; remaining deployment and other-path acceptance stays open.

`HibernateJobConfigurationStore.tryStart` keeps its guarded SQL and transaction helper. Only a positive row count returned after the independent stateless transaction commits publishes `JobStartEvent`. The immutable event retains only the supplied job UID. Zero rows or a caught statement/commit failure produce no accepted-start event; an unknown commit acknowledgement remains unresolved.

`JobStartAuditListener` collects synchronously in its owning application context, using the existing global sink switches and REQUIRES_NEW audit persistence. It writes identical canonical log/database JSON with AE-056, JOB_START, SQL_START_COMMITTED, START_ACCEPTED and STORE_OWNED_STATELESS_TRANSACTION. Collection is immediate even inside an unrelated Spring transaction; rolling back that transaction must not relabel or erase the independently committed start. SYSTEM and initiatorVerified=false do not invent requester identity. No job name, parameters, schedule, queue, progress, exception detail or credential is retained.

After an accepted start, a runtime publication/collection failure emits a fixed cause-free diagnostic and preserves the true admission result so the runner can execute the job. The audit write cannot undo the already committed start. This is bounded collection, with a possible committed-write/collection gap; no outbox or loss-free delivery guarantee is added.

| Code or record | Link |
| --- | --- |
| Positive committed start producer | [Scheduler store](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/HibernateJobConfigurationStore.java) |
| UID-only event | [JobStartEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobStartEvent.java) |
| Dedicated immediate collector | [JobStartAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobStartAuditListener.java) |
| Seven sink/context/ambient-transaction/failure controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/JobStartAuditTest.java) |
| Five SQL/commit/no-op/publication controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/JobStartStoreTest.java) |
| Actual PostgreSQL and UTF-8 file readback | [Native integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-job-start-dual-sink-2026-12-07.json) |

**All 185 targeted cases passed with zero failures, errors or skips:** 7 collector, 5 store, 9 existing runner and 164 native PostgreSQL/file cases. The fixture loads the existing production scheduler migration to supply native-only cancel/progress columns absent from Hibernate-generated schema. The two new native cases directly admit a scheduled TEST job, independently query RUNNING state and read exactly matching canonical file/database JSON immediately, before enclosing commit or rollback. Repeated start admission returns false and generates no duplicate record. The original 162 native cases remain passing. No executable failing-parent baseline is claimed.

Unit collaborators are mocked. Native tests admit jobs through the actual store but do not execute their bodies or start the background scheduler. H2 was not rerun because SQL is unchanged. CI selects and requires both new classes and existing suites; hosted success is not claimed.

Finish/failure/cancellation status, actual runner execution with both sinks, missing-entry/racing lifecycle changes, commit-acknowledgement uncertainty, denied/provider attribution, log/database failure recovery, deployment collection and all-node behavior remain open. An accepted start is not a successful execution. **FAU_GEN.1.1 remains Partial evidence; 23 approved event IDs have some bounded both-sink evidence, not complete acceptance.**
