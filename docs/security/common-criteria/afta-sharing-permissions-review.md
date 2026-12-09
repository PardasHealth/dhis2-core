# AE-023 sharing and access permissions: source review

Reviewed: **7 December 2026**. Branch: `work`. Snapshot: `c7aeb6ca00d4a62d329b21247fe0540db367082c`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, sharing and access permission changes. Required sinks: both logs and the audit database.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) records the project selection; no verbatim normative clause is claimed here.

This review maps producer and validation boundaries. It adds no implementation fix, execution evidence, both-sink event acceptance or progress-count increase. **FAU_GEN.1.1 remains Partial evidence; AE-023 per-event both-sink acceptance remains open.**

Subsequent [typed-service validation fix](afta-sharing-validation-boundary.md) validates a separate candidate before entity mutation and has rejected-state/valid-outcome tests. Original findings below retain the reviewed snapshot; explicit AE-023 production and the other write paths remain open.

Subsequent [legacy validation fix](afta-legacy-sharing-validation-boundary.md) prevents persisted sharing changes after late access-mask conflicts, with POST/PUT baseline and state/normalization tests. Earlier findings retain their reviewed snapshot; explicit AE-023 production, other write paths and deployment acceptance remain open.

Subsequent [ORM permission-field collection](afta-sharing-permission-dual-sink.md) adds safe immutable flags/counts, separate completion and controlled native file/database evidence. The earlier review/results below retain their historical scope; broader path and production acceptance remain open.

## Observed paths

| Path | Source observation | Acceptance implication |
| --- | --- | --- |
| Legacy POST/PUT `/api/sharing` | `SharingController.postSharing` checks class/object/manage access, mutates sharing and calls `manager.updateNoAcl`. PUT delegates to POST. Program, visualization and category-option paths have additional synchronization/cache actions. | Instrumenting only the typed sharing service would miss these routes and secondary changes. Distinguish the primary request from each actual affected object. |
| Typed PUT `/api/{type}/{uid}/sharing` | `AbstractCrudController.setSharing` performs an update-permission check, calls `DefaultSharingService.saveSharing`, then converts its error reports to a response. The service calls `manager.updateNoAcl` and may synchronize an event-program stage. | A service return or generic update does not establish a committed permission delta. Verify both manage and update checks, side effects and enclosing completion. |
| Error-report flow | `DefaultSharingService.saveSharing` accumulates default-object, manage-access and access-mask errors, but its source flow continues into sharing mutation and `manager.updateNoAcl`. Some errors are detected while rebuilding grant maps. | Before defining accepted-change audit semantics, verify rejected/error-report paths with native persistence checks. This source review establishes control flow, not an executed unauthorized persistence result. |
| Legacy late validation | The legacy controller can set public access, clear/rebuild grants and subsequently return a conflict for a bad group/user access mask. | Do not assume an error response means no managed-state mutation or flush. Test transaction/dirty-state behavior; validate before mutation where a defect is confirmed. |
| Bulk PATCH `/api/{type}/sharing` | `AbstractCrudController.bulkSharing` applies sharing validators and routes patched objects through metadata import. Atomic/error handling is distinct. The bundle has direct Hibernate writes. | Store-only observation is insufficient. Verify atomic/non-atomic, dry-run, partial and rollback behavior at actual persisted changes. |
| Cascade sharing | `DefaultCascadeSharingService` has a transactional cascade path, atomic/dry-run guards and in-memory `mergeSharing` updates of related targets. | A Hibernate dirty-state observer may cover changes that do not make a per-object service update call. Confirm affected objects and transaction boundaries rather than infer coverage. |
| Raw SQL maintenance | Transactional `DefaultIdentifiableObjectManager.removeUserGroupFromSharing` enumerates shareable persisted schemas. The store executes a JSON path-removal UPDATE through JdbcTemplate. | This bypasses Hibernate entity events and returns no per-object changed-row data to the caller. It needs separate exact-row/change evidence; a generic group deletion record is not AE-023 coverage. Invocation from a user-group deletion path is not established by this review. |
| Existing local diagnostic | `DefaultSharingService` logs `SharingUtils.sharingToString`, which includes username, object name and grant display names/access strings. | This uncorrelated INFO message is not a canonical both-sink AE-023 record. Do not copy its object/name-bearing output into a new producer or globally expand object logging. |
| Existing administrative records | Generic user/role/group/job collectors describe their own accepted mutation operations and event IDs. Generic business auditing has separate matrix/configuration rules. | AE-020/021 CRUD or a generic metadata record alone does not establish explicit permission-change semantics or all AE-023 paths in both sinks. |
| Persisted JSON semantics | Sharing is mapped as `jsbObjectSharing` on the example UserGroup entity. `SharingJsonBinaryType` documents deep-copied dirty-check snapshots and compares owner, public access and grant maps, including display names. | Dirty JSON can include a display-name-only change. Compare safe permission semantics separately; do not label every dirty sharing property as a changed permission or assume missing snapshots mean empty grants. |

## Next implementation and verification

- Verify validation/authorization boundaries before recording accepted changes. Add meaningful controls for denied manage access, default objects, invalid public/group/user masks and late validation; inspect independent persisted state and transaction outcomes.
- Define a safe immutable observation using object UID/type, fixed operation/outcome and explicit actor provenance. If permission deltas are claimed, compare supported old/new owner/access/grant semantics; distinguish no-op and name-only changes. Do not retain objects, raw sharing JSON, display names, usernames, credentials or arbitrary request fields.
- Review Hibernate snapshot/event coverage for native object changes, metadata import and cascade updates. Keep raw SQL maintenance separate. Avoid duplicate request and delta producers that claim the same event without distinct scope.
- Exercise legacy and typed HTTP, direct services, bulk import and relevant cascade/SQL paths. Check committed/rolled-back changes, no-ops, partial failures, missing snapshots, savepoints and rejected operations as applicable.
- Read matching canonical JSON from a flushed log file and PostgreSQL audit table with business scopes disabled, and independently inspect sharing state. Existing source methods, diagnostics or mocked publication are insufficient for both-sink acceptance.
- Keep collection failure after target commit distinct from the permission outcome. Outbox/replay, deployment collection, cache/cluster effects, concurrent changes and production recovery remain separate acceptance work.

## Reviewed source fingerprints

The hashes bind the review to the snapshot above; they are not test report hashes.

| Source | SHA-256 |
| --- | --- |
| [Legacy sharing routes](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/SharingController.java) | `56d0a98d8035199c711f0d5846c1df88a5724fe8cc4f1c36de2622767cb683bb` |
| [Typed/bulk sharing routes](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) | `caf83fafbd11fadb856f0cd3ba80f64ba9d860b5ba84100650b2c0bf6c939a6a` |
| [Typed sharing service](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/sharing/DefaultSharingService.java) | `0a88cf0d0791ca438a0e395239af168cba5a9e2ec37efff2b6ffa9e7f9a07ef9` |
| [Administrative store and raw SQL](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java) | `3714932613bf42a07f4f55f13509d6f0dcd4b630af4426e15da7d480e6c15c3a` |
| [Bulk maintenance manager](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/DefaultIdentifiableObjectManager.java) | `98789f810fc3dece4af1569602352b61b6b4efa2b2d64a6eada3c2a00863567d` |
| [Metadata bundle writes](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) | `49e6333d0eaa732dde393ec6081692e656b7f1463b491f996403fded6b83c7fb` |
| [Cascade sharing](../../../dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java) | `7545d14a1033c25e1490ab0f549e1f54e575bc6628c12f0f688b6204dcf6195e` |
| [Existing sharing diagnostic](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/util/SharingUtils.java) | `4d72a6c3ccc865713249e001bcc89651b99d21e4247951d0b5d847b7b447ff86` |
| [Sharing JSON comparison](../../../dhis-2/dhis-support/dhis-support-hibernate/src/main/java/org/hisp/dhis/hibernate/jsonb/type/SharingJsonBinaryType.java) | `71ee7f21b5f839484385df188473bdf3fdd83e9fee402d6491b5faf2c3f7a2e8` |
| [Example persisted sharing mapping](../../../dhis-2/dhis-services/dhis-service-core/src/main/resources/org/hisp/dhis/user/hibernate/UserGroup.hbm.xml) | `ca8bc15785abba4beffd3906828613239f80ea76ea8b6882a137645757adc3bf` |

## 9 December follow-up: bulk and cascade acceptance

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023.** Source-only review after the permission-field collector, at `c51e67aaf38cff9faee20c875ad2901637876071`. This adds no runtime acceptance or implementation-count increase. The requirement remains Partial evidence.

Bulk sharing's controller-level `atomic` guard returns before import when patch reports contain errors; otherwise it obtains metadata import parameters from the request and forces UPDATE strategy. Patch-stage atomic handling and downstream metadata import outcomes must be verified separately. Test mixed valid/invalid targets with atomic true/false, import dry-run, no-op and enclosing commit/rollback. Inspect each persisted sharing value and correlate only actual supported PRE_UPDATE observations with both collected sinks; an import report alone is insufficient.

Cascade sharing returns before merge for atomic reports containing errors and for dry-run requests. Accepted targets are merged in memory, so native Hibernate dirty checking, rather than a per-target service call, is the important observation boundary. Verify target-by-target changes, no-op and rollback, including a target that needs both a user grant and a group grant. `mergeSharing` joins the two merge calls with short-circuit `||`: a true user-merge result skips the group-merge call in that invocation. This source finding requires a regression test against the intended cascade behavior before claiming a confirmed defect or fix. Do not equate reported updated-object counts with complete permission changes.

| Reviewed source | SHA-256 at this follow-up |
| --- | --- |
| [Bulk controller](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) | `caf83fafbd11fadb856f0cd3ba80f64ba9d860b5ba84100650b2c0bf6c939a6a` |
| [Cascade service](../../../dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java) | `7545d14a1033c25e1490ab0f549e1f54e575bc6628c12f0f688b6204dcf6195e` |
| [Metadata bundle](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) | `49e6333d0eaa732dde393ec6081692e656b7f1463b491f996403fded6b83c7fb` |

Subsequent [cascade merge regression and fix](afta-cascade-grant-merge.md) confirms the skipped-group case with one failing baseline test and eight passing final cases. The review above retains its historical scope; native cascade persistence and both-sink acceptance remain open.

Subsequent [native Visualization cascade verification](afta-cascade-permission-verification.md) covers apply/dry-run/no-op across commit/rollback. Broader target, multi-target, HTTP/bulk and recovery acceptance remain open.

Subsequent [mixed-target native cascade verification](afta-cascade-mixed-permission-verification.md) adds four limited-user atomic/best-effort commit/rollback cases with exact file/database matching and independent SQL state. Earlier results retain their original scope; broader path and production acceptance remain open.

Subsequent [HTTP bulk UserGroup sharing verification](afta-bulk-sharing-permission-verification.md) adds eight valid/mixed-ID atomic/best-effort/VALIDATE commit/rollback cases with matching file/database records and independent SQL state. Earlier results retain their original scope; broader path and production acceptance remain open.

Subsequent [raw-SQL maintenance source review](afta-sharing-sql-maintenance-review.md) establishes the user-group HTTP delete-hook invocation, maps unconditional table updates without exact changed-object results, and identifies returned-import-error hook ordering for regression testing. This is source-only; no new runtime acceptance or implementation-count increase. Earlier observations retain their historical scope.

Subsequent [post-delete report guard](afta-delete-hook-boundary.md) preserves sharing after a real configured-group deletion veto, with native commit/rollback and accepted-delete controls. Raw-SQL both-sink collection remains open.

Subsequent [manager SQL removal collection](afta-sharing-sql-removal-dual-sink.md) adds immutable returned-target events and distinct-scope both-sink completion, with native heterogeneous targets/no-op/transaction/accepted-vetoed HTTP checks. Earlier results retain their original scope; direct low-level stores and broader production acceptance remain open.
