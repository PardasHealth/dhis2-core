# AE-023 exact SQL sharing-cleanup rows

Verified: **9 December 2026**. Branch: `work`. Implementation: [`9300fca37f`](https://github.com/PardasHealth/dhis2-core/commit/9300fca37f4b24d1da593eb67aa693c61a0346ac).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, raw-SQL instrumentation preparation. Required sinks remain both logs and the audit database.** This addresses the exact-row boundary in the [SQL maintenance review](afta-sharing-sql-maintenance-review.md), after the [post-delete validation guard](afta-delete-hook-boundary.md).

Previously, cleanup interpolated the group value into a JSON path and issued an unconditional table UPDATE with no returned object UIDs. The additive `removeUserGroupFromSharingAndReturnAffected` operation binds the group value independently, updates only rows where `jsonb_exists(sharing->'userGroups', ?)` is true, removes the corresponding path and returns UIDs directly from PostgreSQL UPDATE RETURNING. It performs no pre-query. Table identifiers retain their persisted-schema metadata origin. The existing void method delegates to it, preserving callers and transaction ownership. The old SQL debug message containing the interpolated value is removed.

**All 250 PostgreSQL integration cases pass with zero failures, errors or skips.** Six new cases cross PRESENT, ABSENT and QUOTED group values with enclosing commit/rollback. The present grant returns exactly the matching target UID; absent and quoted values return none. A repeated cleanup always returns no rows. Independent SQL readback verifies that the unrelated group remains unchanged, committed removal preserves owner/public/user fields, and rollback restores the original target sharing. Existing HTTP successful/vetoed delete, bulk and cascade controls remain passing.

| Artifact | Link |
| --- | --- |
| Additive store contract | [Store API](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/common/IdentifiableObjectStore.java) |
| Predicate, bound values and exact returned UIDs | [Hibernate store](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java) |
| Six native SQL cases and previous regression suite | [Integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-sharing-sql-affected-rows-2026-12-09.json) |

This is the exact-row foundation for a later safe per-object producer. The manager still calls the void API and does not publish returned targets. **No new canonical audit record or both-sink acceptance is added; successful SQL cleanup remains outside ORM observation.** The previous SQL was PostgreSQL-specific and these checks claim no H2 cleanup support. One matching and one unaffected target are covered; multiple matching targets, other schema tables, malformed JSON, caller provenance, cache/session, concurrency, collection failure and deployment recovery remain open. No failing-parent execution is claimed for the new API. Existing CI selects and requires the native fixture; hosted success is not claimed.

**FAU_GEN.1.1 remains Partial evidence; 24 event IDs retain some bounded both-sink evidence.**

Subsequent [manager SQL removal collection](afta-sharing-sql-removal-dual-sink.md) adds immutable returned-target events and distinct-scope both-sink completion, with native heterogeneous targets/no-op/transaction/accepted-vetoed HTTP checks. Earlier results retain their original scope; direct low-level stores and broader production acceptance remain open.
