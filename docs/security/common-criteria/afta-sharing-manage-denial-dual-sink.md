# AE-024 sharing manage E3014 denials in both sinks

Verified: **9 December 2026**. Branch: `work`. Implementation: [`16dc0af129`](https://github.com/PardasHealth/dhis2-core/commit/16dc0af129df365c38e5287e699b1749098f7fee).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-024. Required sinks: both logs and the audit database.** This adds the E3014 report boundary from the [unauthorized-access source review](afta-unauthorized-access-review.md), separately from [MVC exception collection](afta-mvc-access-denial-dual-sink.md). The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) records the project selection, not a normative clause quotation.

DefaultSharingService now observes a false native manage-access decision when adding E3014 to its ObjectReport. Default-object and mask-validation errors with allowed manage access do not generate this denial kind. The existing report, candidate validation and accepted-write behavior remain intact. The core observer freezes SHARING_MANAGE_DENIED, the native thread actor UID when available and the independently supplied evaluated UID. Evaluation identity never fills in an unresolved actor. No target identifier, Sharing, request, exception, error-report object, name, username, mask or arbitrary principal string is retained.

The core collector runs synchronously in its owning context and records ACCESS_DENIED / DENIED with PERMISSION_ERROR_REPORT, fixed permissionErrorCode E3014 and DENIAL_OBSERVATION scope. Native actor and evaluation provenance are separately labelled; SYSTEM/initiatorVerified=false remains explicit. Independent global log/database switches bypass business profile selection, and existing REQUIRES_NEW persistence permits recording an attempted denial before enclosing completion and surviving rollback. This does not claim a committed mutation. Observer, codec and storage failures use fixed cause-free diagnostics without changing the report decision; durable delivery is not guaranteed.

**All 289 targeted cases pass with zero failures, errors or skips:** 13 collector, 6 observer, 11 sharing-validation and 259 PostgreSQL integration cases. Collector controls cover independent sinks, context/identity, missing evaluation, transaction observations, synchronous operation and contained failures. Observer controls distinguish actor/evaluation, freeze values after context cleanup, reject inferred identity for unsupported/missing/unauthenticated callers and contain publication failure. Sharing controls verify that only the denied manage branch emits an observation; default/invalid-mask errors and accepted writes do not.

Two native direct-service UserGroup cases use the actual limited-user context and ACL decision, crossed with enclosing commit/rollback. E3014 remains in the returned report. Exactly one canonical UTF-8 file line matches decompressed audit data before completion; the same record survives rollback. Kind, error code, both identity UIDs/provenance, scope and outcome match; target/recipient/name/username/mask/credential markers and request/report fields are excluded. In-memory and full PostgreSQL sharing stay unchanged, as do accepted mutation/permission-record counts. Twelve existing native typed-sharing mask-error cases also verify no added report-denial record. Both canonical sinks are enabled while business scopes are disabled.

| Artifact | Link |
| --- | --- |
| E3014 service boundary | [Sharing service](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/sharing/DefaultSharingService.java) |
| Safe native actor/evaluation staging | [Observer](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PermissionReportDenialObserver.java) |
| Immutable metadata | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PermissionReportDenialEvent.java) |
| Core canonical denial collection | [Collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PermissionReportDenialAuditListener.java) |
| Native report/file/database/SQL controls | [Integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-sharing-manage-denial-dual-sink-2026-12-09.json) |

Unit dependencies are mocked. CI selects and requires the new collector/observer unit classes, existing sharing validation and native fixture; YAML/embedded selectors were checked locally. Hosted success and a new failing-parent run are not claimed. Typed HTTP rendering of E3014, E3001 cascade/report integration, other entities/providers, security-filter/entry-point/method/CSRF paths, resource attribution, future producer deduplication, deployed contexts, concurrency and production recovery remain open. This record supplies no target/resource attribution. No durable outbox, replay, loss-free collection or crash survival is established.

**FAU_GEN.1.1 remains Partial evidence; 25 event IDs retain some bounded both-sink evidence, not full acceptance.**

Subsequent [cascade E3001 denial collection](afta-cascade-report-denial-dual-sink.md) adds distinct fixed-code report observations with native mixed-target atomic/best-effort and transaction/file/database/SQL controls. Earlier results retain their original scope; broader HTTP/graph/provider/resource and production acceptance remains open.

Subsequent [HTTP routing and duplicate verification](afta-http-denial-routing-verification.md) covers the ordinary typed-sharing MVC precheck and persisted-Dashboard E3001 reports across commit/rollback, with distinct collection boundaries, exact file/database matching and SQL state. Earlier results retain their original scope; broader acceptance remains open.
