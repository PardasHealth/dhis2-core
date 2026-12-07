# AE-056 exact committed finish records in both sinks

Verified: **7 December 2026**. Branch: `work`. Implementation: [`3f1091f07c`](https://github.com/PardasHealth/dhis2-core/commit/3f1091f07cf2397cd94802de76c6f1f807604b1d).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056, native finish subset. Required sinks: both logs and the audit database.** This extends [accepted starts](afta-job-start-dual-sink.md) and [actual-runner verification](afta-job-runner-native-verification.md).

Subsequent [exception/cancellation verification](afta-job-exception-cancellation-verification.md) adds actual exception routing and synchronously polled controlled cancellation with both-sink matching. Original results below retain their own scope; notification delivery, background/concurrent and other deployment acceptance remain open.

`HibernateJobConfigurationStore.tryFinish` retains the RUNNING guard and existing assignments. Because returning rows uses the native select path, it explicitly retains Hibernate 5.6 bulk-operation cache cleanup for the StatelessSession using the query's mapped synchronized spaces rather than a hard-coded schema; native checks warm the entity cache, clear the owning persistence context and verify the resulting execution status through ORM readback. PostgreSQL RETURNING / H2 FINAL TABLE obtain the actual `lastexecutedstatus` from that update. This matters when `cancel=true`: a requested COMPLETED or FAILED finish stores STOPPED. The separately updated scheduling status SCHEDULED or DISABLED is not substituted for the execution result.

Only positive returned rows followed by successful return from the store-owned stateless commit publish `JobFinishEvent`. It retains job UID, requested enum and safe returned enum. Unexpected text becomes UNRESOLVED_RETURNED_STATUS. No job object, name, parameter, schedule, queue, progress, exception detail or credential is retained. Zero rows and caught statement/commit failures produce no confirmed finish event; lost commit acknowledgement remains unresolved.

`JobFinishAuditListener` collects synchronously in its owning context and uses the existing global sink switches and REQUIRES_NEW audit persistence. Identical canonical JSON reaches log/database under AE-056 / JOB_FINISH / FINISH_ACCEPTED / SQL_FINISH_RETURNED_STATUS, with separate requestedStatus and databaseStatus. STORE_OWNED_STATELESS_TRANSACTION does not borrow an unrelated Spring outcome. SYSTEM / initiatorVerified=false do not invent requester attribution.

After commit, runtime publication/collection failure emits a fixed cause-free diagnostic and preserves the true finish result. Already committed work cannot be undone by the audit write. A committed-write/collection gap remains; no outbox or loss-free delivery is established.

| Code or record | Link |
| --- | --- |
| Guarded update and exact returned status | [Scheduler store](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/HibernateJobConfigurationStore.java) |
| Safe UID/status event | [JobFinishEvent](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobFinishEvent.java) |
| Immediate canonical collector | [JobFinishAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobFinishAuditListener.java) |
| Seven collector/context/sink/ambient/failure controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/JobFinishAuditTest.java) |
| Eight commit/no-op/dialect/unknown-status/publication controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/JobFinishStoreTest.java) |
| Six real Hibernate/H2 status and cancellation cases | [H2 compatibility](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/JobFinishH2Test.java) |
| Native finish and actual-runner both-sink evidence | [PostgreSQL/file fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-job-finish-dual-sink-2026-12-07.json) |

**All 222 targeted cases passed with zero failures, errors or skips:** 7 finish collector, 8 finish store, 7 existing start collector, 5 start store, 9 runner, 6 H2 and 180 PostgreSQL/file cases. Twelve new native cases cover requested COMPLETED/FAILED/STOPPED × cancellation flag × enclosing commit/rollback. Exact SQL execution result and ORM readback after a warmed entity cache match the canonical requested/database status; repeating finish generates no second record. Four existing actual-runner success/reported-failure cases now read matching finish JSON from the real file and audit database as well as start JSON. Failed runs produce one FAILED finish, without a later spurious success record in these controlled cases.

The fixture loads the existing production scheduler migration for native-only columns; no production schema change is added. H2 uses an actual factory and stateless transaction with a minimal entity mapping; publisher/ACL are mocked. Other unit collaborators are mocked. CI selects and requires all new suites; hosted success and an executable failing-parent baseline are not claimed.

Active or concurrent cancellation delivery, background timers, queues, other jobs/platforms, exception/denied/abnormal paths, independent attribution, collection failures, cluster behavior and production recovery remain open. These controlled SQL/runner observations do not cover every AE-056 path or all 62 approved events. **FAU_GEN.1.1 remains Partial evidence; 23 IDs have some bounded both-sink evidence, not full acceptance.**
