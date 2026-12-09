# AE-023 preparation: legacy sharing validation boundary

Recorded: **8 December 2026**. Runtime verification completed **7 December 2026 at 18:04:36 UTC**. Branch: `work`. Implementation: [`0a3ba225c5`](https://github.com/PardasHealth/dhis2-core/commit/0a3ba225c578cd60959c55cd4df76609392017eb).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023. Required sinks: both logs and the audit database.** This fixes the legacy path identified in the [sharing source review](afta-sharing-permissions-review.md), alongside the [typed-service guard](afta-sharing-validation-boundary.md). It adds no explicit AE-023 producer or both-sink acceptance.

Subsequent [ORM permission-field collection](afta-sharing-permission-dual-sink.md) adds safe immutable flags/counts, separate completion and controlled native file/database evidence. The earlier review/results below retain their historical scope; broader path and production acceptance remain open.

Previously, legacy POST/PUT `/api/sharing` changed public access and cleared/rebuilt grant maps before validating all user/group access masks. A late conflict could leave the managed object dirty. The native baseline committed after `409`: **four of six regression cases failed at independent stored JSONB comparison**, with zero errors/skips. Both POST and PUT persisted changes after late group/user errors; two early public-mask rejection controls passed. The [execution record](../evidence/afta-legacy-sharing-validation-boundary-2026-12-08.json) binds the overlaid test, earlier controller source and report hashes, rather than claiming that the parent commit already contains the new method.

The controller now builds a separate candidate, retaining existing public/mask policy and reference resolution. Only fully validated settings are applied to the existing Sharing instance. The owner is retained and missing-creator repair is deferred until validation succeeds. Public, user and group data permissions are still normalized away for non-data-shareable objects, as in the legacy API. The typed API's separate rejection policy is unchanged. No transaction or new permission policy is introduced.

| Code or record | Link |
| --- | --- |
| Legacy candidate validation and apply boundary | [SharingController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/SharingController.java) |
| Six native conflicts and four valid POST/PUT outcomes | [PostgreSQL fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Three existing mocked early-guard unit cases | [Web API unit tests](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/controller/SharingControllerTest.java) |
| Nine existing H2 HTTP compatibility cases | [Web API integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/SharingControllerTest.java) |
| Exact commands, report/source/log hashes, baseline and limitations | [Execution record](../evidence/afta-legacy-sharing-validation-boundary-2026-12-08.json) |

**All 223 targeted cases passed with zero failures, errors or skips:** 3 unit, 9 H2 and 211 PostgreSQL cases. Six native rejection cases deliberately commit after POST/PUT `409` and verify unchanged JSONB plus in-memory sharing. Four valid cases verify owner retention, public/user/group mask normalization and commit/rollback. Existing 201 native cases remain passing. The two compatibility classes have the same fully qualified name; their module/report/source paths are recorded separately.

Unit guards are mocked; H2 compatibility is bounded. Native coverage is UserGroup sharing with the existing actual security chain/services/schema. Null-creator repair, other types and secondary synchronization failures are not fully verified by these new cases. CI requires the existing native fixture; controller compatibility was selected locally and hosted success is not claimed.

This change addresses access-mask validation conflicts, not global atomicity for later persistence/synchronization failures. Bulk/cascade/raw SQL paths, safe explicit permission-change event generation, no-op/denied-event semantics, both-sink AE-023 collection, cache/cluster effects and production recovery remain open. **FAU_GEN.1.1 remains Partial evidence.** Implementation activity rises to 87 commits, while the 23 IDs with some bounded both-sink evidence do not increase for this preparatory fix.
