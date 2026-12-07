# HTTP replication: creation and role-copy verification

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved events: AE-016 and AE-022, HTTP replication subset. Required sinks: both logs and audit database. Status: Partial evidence.**

## Existing producers verified through HTTP

The [account SQL-copy producer](afta-account-sql-copy-dual-sink.md) and [role SQL-copy producer](afta-role-membership-copy-dual-sink.md) already generated canonical completion records for native store/service paths. This verification-only change exercises POST /api/users/{uid}/replica through the actual controller, authority checks, password validation and Spring Security filter chain in MockMvc. **No production behavior changes and no new implementation fix is counted.**

Two added cases commit or roll back the enclosing test transaction after a successful HTTP request. One AE-016 SQL_COPY_INSERT record and the expected AE-022 SQL_COPY_RETURNED_ROW records retain source/target UIDs, positive counts and the appropriate completion outcome. SQL independently verifies source/target role pairs and target existence; each target audit row exactly matches the actual flushed UTF-8 file. Source/target password hashes, profile values, email, replica username and submitted password are absent from canonical records.

Five added cases reject missing username, missing password, duplicate username, weak password or a caller lacking replication authority. They leave the target absent and produce no account-copy or role-copy mutation observations in the database or captured file. These are negative controls for successful mutation generation; they do not establish canonical denial-event coverage for AE-024 or AE-062.

Verification/test-tooling commit: [`f3c921cc6b`](https://github.com/PardasHealth/dhis2-core/commit/f3c921cc6bc455914e61e96e29431e2a610f1311). The production producers remain those recorded in the two implementation traces.

| Code or check | Evidence |
| --- | --- |
| Controller validation and F_REPLICATE_USER requirement | [HTTP controller](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/user/UserController.java) |
| Owning context/security chain and positive/negative cases | [PostgreSQL/file fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Counts, source/report/log hashes, commands and limitations | [Execution record](../evidence/afta-http-replication-verification-2026-12-07.json) |
| Separate verification-record ingestion and activity-count safeguard | [Traceability tooling](../tools/render_afta_traceability.py), [tool tests](../tools/test_afta_traceability.py) |

## Execution and remaining acceptance

**All 123 PostgreSQL cases passed with zero failures, errors or skips**, including the seven new HTTP cases and the previous 116 compatibility cases. Twelve documentation-tool tests pass, including source binding, missing verification evidence, forbidden closure and unchanged implementation-activity checks. CI already selects/requires the root class; static checks do not claim hosted CI success.

The fixture uses the real owning application context, existing audit schema and global sink switches, with business audit scopes disabled. It uses MockMvc and an enclosing test transaction, not a deployed servlet container. HTTP success can precede the enclosing rollback, so the recorded completion outcome must be read with its SQL-result scope. Contextual UID attribution and existing post-completion write limitations remain unchanged.

Group-bearing replication, failures after an initial SQL write, concurrent requests, real container/platform delivery, production recovery and other event paths remain open. No outbox, loss-free capture, replay, alert transport, fsync, crash survival or cluster-invalidation guarantee is added. **FAU_GEN.1.1 remains Partial evidence.** Implementation activity remains **80 distinct commits**, linked coverage **28/78 primary entries**, and requirement status counts/charts are unchanged. Twenty approved IDs have some bounded both-sink evidence, not full acceptance.
