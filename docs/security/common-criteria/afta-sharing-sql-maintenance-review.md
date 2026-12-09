# AE-023 raw-SQL sharing maintenance: source review

Reviewed: **9 December 2026**. Branch: `work`. Snapshot: `d068cbc15fd46e2329e98d302cc5c90f2de47bb2`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023. Required sinks: both logs and the audit database.** This source-only review adds no runtime acceptance, implementation fix or progress-count increase. The requirement remains Partial evidence.

`UserGroupController.postDeleteEntity` calls `manager.removeUserGroupFromSharing` and then invalidates current-user group information. The base DELETE route checks native delete authorization, calls metadata import with DELETE strategy and invokes `postDeleteEntity` after the import method returns. This establishes the source invocation from HTTP user-group deletion, which was left unestablished in the earlier sharing review.

The source does not inspect the returned import report for errors before invoking the hook. An import can return an error report without throwing. A rejected-delete scenario therefore needs native testing of group existence, target sharing and enclosing completion before a confirmed persistence defect or fix is claimed. Do not equate method return, hook invocation or a generic group DELETE_REQUEST record with successful group deletion.

The manager enumerates shareable persisted schemas in a transaction and delegates each schema table to the UserGroup store. The store interpolates the group UID into a PostgreSQL JSON path-removal UPDATE through JdbcTemplate. The SQL has no affected-grant predicate and returns no changed-object UIDs; even rows lacking the requested grant are targeted. It bypasses Hibernate permission events. Row/update counts or the number of enumerated schemas cannot establish how many permissions changed. Table identifiers originate from schema metadata; a future implementation should bind the group value separately from those identifiers.

The existing `IdentifiableObjectManagerTest.testRemoveUserGroupFromSharing` seeds one DataElement with a group grant, deletes the group, invokes cleanup explicitly, clears the session and checks that the grant is gone. That source shows intended positive cleanup behavior, but this review does not execute it and does not establish no-op, rollback, error, multiple-target or either-sink acceptance.

## Next implementation and acceptance

- Reproduce the normal HTTP-delete and a returned-import-error path. On failure verify group existence, unchanged grants and no false accepted permission records; cover enclosing commit as well as rollback.
- Capture exact changed objects from the modifying statement, with a predicate requiring the grant to exist. Do not infer changed objects from a pre-query or total table update count. Preserve transaction boundaries, binding and applicable database behavior.
- Stage only safe immutable object UID/type and bounded flags/counts with explicit actor provenance. Distinguish raw-SQL maintenance from supported ORM PRE_UPDATE projections; no raw Sharing JSON or grant-recipient lists should be retained in events or records.
- Exercise one/multiple changed targets, unaffected targets, repeat/no-op cleanup and rollback. Correlate actual UTF-8 logs with decompressed audit database JSON and independently read back sharing state with business scopes disabled.
- Verify metadata-import, direct service and HTTP entry points separately. Current hook placement, ORM cache/session effects, collection failure after completion, concurrency, retry/outbox and production recovery remain acceptance concerns.

## Reviewed fingerprints

These hashes bind source observations to the snapshot; they are not execution report hashes.

| Source | SHA-256 |
| --- | --- |
| [Delete authorization/import/hook ordering](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) | `caf83fafbd11fadb856f0cd3ba80f64ba9d860b5ba84100650b2c0bf6c939a6a` |
| [User-group delete hook](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/user/UserGroupController.java) | `3785d6637ae43bdb527d1e67ffd1700c377ca87c20577f53c6f8f713c1e09316` |
| [Schema enumeration/transaction](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/DefaultIdentifiableObjectManager.java) | `98789f810fc3dece4af1569602352b61b6b4efa2b2d64a6eada3c2a00863567d` |
| [Raw SQL cleanup](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java) | `3714932613bf42a07f4f55f13509d6f0dcd4b630af4426e15da7d480e6c15c3a` |
| [Existing cleanup test](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/common/IdentifiableObjectManagerTest.java) | `dd672fb1b042611a317a53bab293937f2f6c4a663424068dd8f9cf8757c2816e` |

Subsequent [native delete-hook regression and guard](afta-delete-hook-boundary.md) confirms the returned-error persistence defect with one failing baseline case and fixes the hook boundary. Successful raw-SQL permission instrumentation and broader acceptance remain open; the source observations above retain their reviewed snapshot.

Subsequent [exact returned-row preparation](afta-sharing-sql-affected-rows.md) replaces unconditional interpolated cleanup with bound values, an existing-grant predicate and an additive returned-UID operation. Six native cases cover actual changed rows, no-op/quoted values and enclosing outcomes. Per-row publication and both-sink collection remain open; the source observations above retain their reviewed snapshot.

Subsequent [manager SQL removal collection](afta-sharing-sql-removal-dual-sink.md) adds immutable returned-target events and distinct-scope both-sink completion, with native heterogeneous targets/no-op/transaction/accepted-vetoed HTTP checks. Earlier results retain their original scope; direct low-level stores and broader production acceptance remain open.
