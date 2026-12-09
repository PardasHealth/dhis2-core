# AE-023 post-delete hook validation boundary

Verified: **9 December 2026**. Branch: `work`. Implementation: [`9012baaffe`](https://github.com/PardasHealth/dhis2-core/commit/9012baaffe2d538518cc8d0cdc0ce49d1b1cc5ba).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, deletion validation preparation. Required sinks remain both logs and the audit database.** This fixes the returned-import-error hazard identified in the [raw-SQL maintenance review](afta-sharing-sql-maintenance-review.md). It does not instrument the SQL cleanup.

Previously, the generic controller called `postDeleteEntity` whenever metadata import returned, including a returned deletion error. The user-group hook then removed that UID from sharing JSON through raw SQL. A native baseline configured a group as feedback recipients, invoking the actual ConfigurationDeletionHandler veto: DELETE returned HTTP 409 and the group remained, yet its grant disappeared from another group's committed sharing JSON.

The controller now invokes the hook only when the target entity type has a report with a positive deleted count and no errors. Missing, zero-deletion and error reports do not trigger cleanup. The import report/response is returned through the existing mapping. A positive report still belongs to the enclosing transaction and is not labelled committed or per-SQL proof.

**All 246 targeted cases pass with zero failures, errors or skips:** 244 PostgreSQL/file integration cases, including four new delete cases, and two existing H2 delete/not-found methods. The identical native test source overlaid on snapshot `21015b8b1c` produced one failure and three passes: only veto plus enclosing commit removed a grant incorrectly. Final cases cross configured veto/accepted deletion with commit/rollback. SQL readback verifies group existence, rejected/rolled-back sharing preservation and successful committed removal while owner/public/user fields remain intact. The veto and metadata import are real collaborators, not mocked outcomes.

The four new cases also confirm that the target receives no added ORM AE-023 permission record. This is expected for existing raw-SQL cleanup and explicitly preserves the instrumentation gap; absence of a false record is not both-sink acceptance of successful cleanup. Earlier runtime evidence retains its original scope. CI already selects and requires the native fixture; H2 compatibility was selected locally and hosted success is not claimed.

| Artifact | Link |
| --- | --- |
| Target-type report guard | [Base controller](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) |
| Four native delete/veto/transaction cases | [Integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes, baseline and limitations | [Execution record](../evidence/afta-delete-hook-boundary-2026-12-09.json) |

Other post-delete hooks and report shapes, exact changed-row SQL instrumentation, ORM/cache/session effects, concurrency, retry/outbox, collection failures and production recovery remain open. **FAU_GEN.1.1 remains Partial evidence; 24 event IDs retain some bounded both-sink evidence, with no new event-ID acceptance from this fix.**

Subsequent [manager SQL removal collection](afta-sharing-sql-removal-dual-sink.md) adds immutable returned-target events and distinct-scope both-sink completion, with native heterogeneous targets/no-op/transaction/accepted-vetoed HTTP checks. Earlier results retain their original scope; direct low-level stores and broader production acceptance remain open.
