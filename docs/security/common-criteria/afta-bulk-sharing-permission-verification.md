# AE-023 HTTP bulk sharing permission verification

Verified: **9 December 2026**. Branch: `work`. Verification: [`826f2aa34a`](https://github.com/PardasHealth/dhis2-core/commit/826f2aa34ac7689a716ec96cb0f88c5f25b111e7).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023. Required sinks: both logs and the audit database.** This exercises the bulk path identified in the [sharing source review](afta-sharing-permissions-review.md) with the existing [permission-field collector](afta-sharing-permission-dual-sink.md).

**All 240 PostgreSQL integration cases pass with zero failures, errors or skips.** Eight new cases exercise PATCH `/api/userGroups/sharing` with an actual native admin HTTP session, security chain, patch manager, metadata import/bundle pipeline and Hibernate dirty checking. Each of four modes is crossed with enclosing commit/rollback:

| Mode | HTTP result | Permission projection and SQL result |
| --- | --- | --- |
| Valid existing target | 200 | One supported target projection; grants persist only on commit. |
| Existing plus missing UID, atomic true | 409 | No projected change; original sharing remains even if enclosing work commits. |
| Existing plus missing UID, best-effort | 409 | Valid target imported and projected despite overall response error; grants persist only on commit. No missing-target record. |
| Existing target, importMode=VALIDATE | 200 | Validation-only import adds no projection or sharing change. |

Both user/group grant maps are replaced. Applied paths produce one immutable permission-field projection with both change flags, counts 1→1, unchanged owner/public flags, object UID/type and labelled native admin UID. The bundle flushes during the request, capturing the native UID before HTTP security cleanup. No new audit database record appears before enclosing completion. Afterward exactly one canonical UTF-8 file record matches the decompressed audit data with COMMITTED or ROLLED_BACK scope. Independent PostgreSQL JSONB readback confirms the requested grants on commit or the original state after rollback. Atomic/validation-only cases remain unchanged and add no projection. Recipient UIDs, private name/username markers, missing UID and raw access masks are excluded from projected data.

Global canonical sinks are enabled while business scopes are disabled. The actor is SYSTEM/initiatorVerified=false with a native-thread UID snapshot. The HTTP result is not used as a claim that every target succeeded; patch-stage atomic gating and import validation-only handling are distinct.

| Artifact | Link |
| --- | --- |
| Eight HTTP/sink/SQL cases | [Integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Bulk sharing controller | [Controller](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) |
| Import control flow | [Metadata importer](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/DefaultMetadataImportService.java) |
| Native bundle update/flush | [Bundle service](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-bulk-sharing-permission-verification-2026-12-09.json) |

Other entity types, multiple valid targets, `/metadata/sharing`, different patch/import validation errors, denied access, concurrency/savepoints, collection failure, cache/cluster and deployment acceptance remain open. A pre-update request plus enclosing completion does not prove a net effective-access delta, all-target import success or every SQL outcome. Existing CI selects and requires this fixture; hosted success and a new failing-parent run are not claimed.

**Verification-only: 89 implementation commits and 24 event IDs with some bounded both-sink evidence remain unchanged. FAU_GEN.1.1 remains Partial evidence.**
