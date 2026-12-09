# AE-024 HTTP denial routing and duplicate controls

Verified: **9 December 2026**. Branch: `work`. Verification: [`1ed175182f`](https://github.com/PardasHealth/dhis2-core/commit/1ed175182f9aef691881f55105c3ba7d8a48a1e4).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved events: AE-024, with separate AE-023 permission controls. Required sinks: both logs and the audit database.** This verifies routing between [MVC denial collection](afta-mvc-access-denial-dual-sink.md), [E3014 sharing reports](afta-sharing-manage-denial-dual-sink.md) and [E3001 cascade reports](afta-cascade-report-denial-dual-sink.md).

**All 265 PostgreSQL integration cases pass with zero failures, errors or skips.** Six new cases are first run separately and then within the full suite; those repeated executions are not added as unique passes. Production code is unchanged.

## Typed sharing rejects at the precheck

DefaultAclService.canManage delegates to canUpdate. AbstractCrudController.setSharing performs updatePermissionCheck before invoking the sharing service. Under stable permissions in this implementation, a denial therefore reaches MVC before the service can return E3014. A forced E3014 fixture would not prove this ordinary route.

Two real limited-user PUT requests target a public-readable UserGroup without update rights, crossed with enclosing commit/rollback. HTTP 403 produces exactly one APPLICATION_FORBIDDEN / MVC_EXCEPTION_HANDLER record with the native caller UID. Actual UTF-8 file and decompressed audit data match before completion; the observation survives request rollback. There is no E3014 report observation or AE-023 permission-change record, and full sharing JSON remains unchanged. This establishes precheck routing and lack of duplicate collection; it does not claim ordinary typed-HTTP E3014 coverage or rule out changed permissions/custom ACL behavior between checks.

## HTTP cascade can return 200 with a denial report

Four requests use a real persisted Dashboard and two persisted Visualizations: the limited caller owns one target and is denied for the other. The source Dashboard contains both grant families. Tests load the existing production V2_36_9 sharing-functions migration and use the actual session, security chain, controller and cascade service. Atomic/best-effort modes are crossed with enclosing commit/rollback.

POST `/api/dashboards/cascadeSharing/{uid}` returns HTTP 200 with one E3001 error report. Exactly one CASCADE_UPDATE_DENIED / PERMISSION_ERROR_REPORT observation is visible before completion, matches file/database JSON and survives rollback. Actor/evaluated UIDs are the limited caller; private target/dashboard/route/name/mask/parameter content is excluded. No MVC denial is added. Atomic mode changes neither target. Best-effort changes only the allowed target and creates its separate AE-023 permission projection. Independent PostgreSQL JSONB readback confirms committed grants or rollback restoration, preserving the denied target.

The ambient test transaction flushes permitted changes after the HTTP security context is cleared. That AE-023 record correctly has no actor UID and labels UNRESOLVED_NATIVE_THREAD, rather than borrowing a session identity. Its COMMITTED/ROLLED_BACK outcome and exact file/database JSON are checked separately from the already-collected DENIED observation. This is not a production-wide requester-attribution or transaction-layout claim.

| Artifact | Link |
| --- | --- |
| Six HTTP/sink/SQL cases | [Native fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Manage/update alias | [Default ACL](../../../dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java) |
| Typed sharing precheck | [CRUD controller](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) |
| Cascade HTTP response | [Dashboard controller](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/DashboardController.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-http-denial-routing-verification-2026-12-09.json) |

Existing CI selects and requires this native fixture; hosted success and a new failing-parent run are not claimed. Other routes, graphs and providers, concurrent/changed permissions, denied dry-run, future producer deduplication, resource attribution, deployed parent/child contexts, collection recovery and production acceptance remain open. HTTP status alone does not classify the observed denial or accepted subset.

**Verification-only: 95 implementation commits and 25 event IDs with some bounded both-sink evidence remain unchanged. FAU_GEN.1.1 remains Partial evidence.**
