# AE-023 preparation: validate typed sharing before mutation

Verified: **7 December 2026**. Branch: `work`. Implementation: [`211d9994f9`](https://github.com/PardasHealth/dhis2-core/commit/211d9994f92aeb496cc04b0f03371514486cb359).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023. Required sinks: both logs and the audit database.** This fixes the typed-service validation boundary identified in the [sharing source review](afta-sharing-permissions-review.md). It adds no explicit AE-023 producer or both-sink acceptance.

Subsequent [ORM permission-field collection](afta-sharing-permission-dual-sink.md) adds safe immutable flags/counts, separate completion and controlled native file/database evidence. The earlier review/results below retain their historical scope; broader path and production acceptance remain open.

Previously, `DefaultSharingService.saveSharing` accumulated default-object/manage/access-mask errors but continued to mutate the current sharing owner and grant maps, call `manager.updateNoAcl` and log a sharing update. An error report alone therefore did not prevent that attempted update. The new regression suite reproduced owner mutation in **all eight rejection controls**, with **8 failures out of 11 cases**, zero errors/skips, against the existing production source before this fix. The [execution record](../evidence/afta-sharing-validation-boundary-2026-12-07.json) binds the overlaid test and earlier source hashes; it does not claim the parent commit already contains the new test.

The service now returns on initial default/manage/public-mask errors. It then validates a separate candidate for effective public access and resolved group/user grants. Remaining errors return before changing the entity. Only a fully validated candidate is applied to the existing Sharing object, followed by the original update, program synchronization and diagnostic flow. The current public value is retained when the caller cannot make it public. Existing unresolved-reference handling and valid transaction behavior remain intact; no new authorization policy or transaction is introduced.

This boundary matters for later audit semantics: a rejected typed request must not be recorded as an accepted permission change merely because a persistence update was attempted. Existing generic group mutation records still describe AE-021 requests; this fix does not turn them into AE-023 records.

| Code or record | Link |
| --- | --- |
| Candidate validation and apply boundary | [DefaultSharingService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/sharing/DefaultSharingService.java) |
| Eleven rejection/success/policy/reference controls | [Unit tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/sharing/SharingValidationBoundaryTest.java) |
| Typed endpoint and error report handling | [AbstractCrudController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) |
| Committed rejection and valid outcome checks | [PostgreSQL fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Four existing typed-sharing HTTP compatibility methods | [H2 controller tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/AbstractCrudControllerTest.java) |
| Commands, source/report/log hashes, baseline and limitations | [Execution record](../evidence/afta-sharing-validation-boundary-2026-12-07.json) |

**All 216 targeted cases passed with zero failures, errors or skips:** 11 unit, 4 H2 compatibility and 201 PostgreSQL cases. Seventeen new native cases cover six invalid/unsupported public/group/user masks through direct service and typed HTTP, direct denied manage access, and valid service/HTTP commit/rollback. Rejection cases deliberately commit after inspecting in-memory state; independent JSONB readback remains unchanged and generic group mutation-record counts do not increase. Valid writes still commit or roll back as requested. Existing 184 native cases remain passing.

Unit policy/manager/schema/user/group collaborators are mocked. Native rejection coverage is bounded to UserGroup sharing and the typed/direct paths. Default-object rejection, inability to make public and unresolved references have unit controls. H2 checks cover selected existing typed endpoint/display-name behavior; no all-controller or all-provider acceptance is claimed. CI selects and requires the new unit class and existing native fixture; H2 compatibility methods were selected locally and hosted success is not claimed.

Legacy `/api/sharing` late validation, bulk metadata/cascade/raw SQL writes, permission delta/no-op semantics, actual denied-event generation, safe explicit AE-023 collection in both sinks, cache/cluster effects and production recovery remain open. **FAU_GEN.1.1 remains Partial evidence.** Implementation activity rises to 86 commits; the 23 IDs with some bounded both-sink evidence do not increase for this preparatory fix.
