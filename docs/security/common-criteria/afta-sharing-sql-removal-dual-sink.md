# AE-023 exact SQL sharing removals in both sinks

Verified: **9 December 2026**. Branch: `work`. Implementation: [`3f2e3b709f`](https://github.com/PardasHealth/dhis2-core/commit/3f2e3b709fee86b30710694406b3564b2c06dd12).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023. Required sinks: both logs and the audit database.** This connects the [exact returned-row SQL operation](afta-sharing-sql-affected-rows.md) after the [post-delete report guard](afta-delete-hook-boundary.md) to the existing canonical collector. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) records the project selection, not a normative clause quotation.

The manager now consumes UIDs returned by each modifying SQL statement and publishes one immutable event for each, with schema class and the native caller UID frozen before iteration. Removed group UID, recipient lists, Sharing objects, raw masks, names and arbitrary request fields are not retained. SQL errors propagate. A publication RuntimeException produces a fixed cause-free diagnostic without undoing completed SQL or preventing later targets from being observed.

The event retains its existing ORM constructor and adds a distinct SQL form. The collector records SQL_GROUP_GRANT_REMOVAL with SQL_UPDATE_RETURNED_UID scope and removedGroupGrantCount=1; it does not invent old/new grant totals or ORM component flags. Canonical log/database attributes match the payload operation/scope. Native UID provenance remains SYSTEM/initiatorVerified=false. Existing global switches and REQUIRES_NEW persistence apply independently of business audit scope/profile selection.

Collection waits for enclosing Spring completion. COMMITTED, ROLLED_BACK, COMPLETION_UNKNOWN, COMMITTED_READ_ONLY_CONTEXT, SAVEPOINT_ROLLBACK_OBSERVED and TRANSACTION_UNVERIFIED remain separate. A returned SQL UID proves a matched modifying statement, not final commitment, effective authorization or a net-transaction delta. Diagnostics contain no private exception cause; no outbox/replay/loss-free guarantee is added.

**All 293 targeted cases pass with zero failures, errors or skips:** 18 ORM producer, 18 collector, 5 manager publication and 252 PostgreSQL integration cases. Manager unit controls cover two returned targets with caller context cleared during publication, no rows, per-target observer failure continuation, SQL error propagation and schema filtering. Four new collector cases cover SQL commit/rollback/unknown and unverified contexts without fabricated snapshots; existing ORM controls remain passing.

Two new native cases use actual manager enumeration with a UserGroup and a Visualization sharing the same group grant. A repeated cleanup yields no extra records. Neither a record nor a grant change is attributed to the unaffected group. After commit/rollback each changed target has exactly one canonical UTF-8 file record matching its decompressed audit data, correct type/caller/scope/outcome and count, with recipient/name/mask exclusions. Independent PostgreSQL JSONB readback confirms committed removal or rollback restoration, preserving owner/public/user fields. Four existing HTTP group-delete cases now verify matching cleanup records for accepted deletion and none for the real feedback-recipient veto; grant preservation remains covered.

| Artifact | Link |
| --- | --- |
| Returned-target publication | [Manager](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/DefaultIdentifiableObjectManager.java) |
| Immutable ORM/SQL event forms | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SharingPermissionUpdateEvent.java) |
| Distinct scope and canonical completion | [Collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SharingPermissionAuditListener.java) |
| Manager controls | [Unit tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/SqlSharingRemovalPublicationTest.java) |
| Actual SQL/file/database/HTTP checks | [Native fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-sharing-sql-removal-dual-sink-2026-12-09.json) |

Unit collaborators are mocked. CI selects and requires the new manager unit class and existing native fixture; YAML/embedded selectors were checked locally, while hosted success and a new failing-parent run are not claimed. Direct low-level store calls still do not publish. Other schemas/entities and entry points, savepoints beyond controlled outcomes, concurrency/cache/session/cluster behavior, collection-failure recovery and production deployment remain open. Audit failure after target completion cannot undo it; durable replay, crash survival and loss-free collection are not established.

**FAU_GEN.1.1 remains Partial evidence; 24 event IDs retain some bounded both-sink evidence, not full acceptance.**
