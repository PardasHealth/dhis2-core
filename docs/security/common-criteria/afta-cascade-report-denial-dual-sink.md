# AE-024 cascade E3001 denials in both sinks

Verified: **9 December 2026**. Branch: `work`. Implementation: [`4b5e8bf75d`](https://github.com/PardasHealth/dhis2-core/commit/4b5e8bf75d96d18a524c7ecbf9ae374a56e4b771).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-024. Required sinks: both logs and the audit database.** This adds cascade E3001 to [sharing E3014 report collection](afta-sharing-manage-denial-dual-sink.md), separately from [MVC exception collection](afta-mvc-access-denial-dual-sink.md). The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) records the project selection, not a normative clause quotation.

DefaultCascadeSharingService now observes a false native canUpdate decision when adding E3001 to its report. Fixed CASCADE_UPDATE_DENIED metadata maps to E3001, while SHARING_MANAGE_DENIED continues to map to E3014. No arbitrary report code or message is copied. The existing observer captures the native actor snapshot independently of the evaluated user argument. It retains neither the target identifier, CascadeSharingParameters, Sharing, request/error report nor names, masks or credentials. Missing evaluation identity stays unresolved.

The existing own-context synchronous collector records ACCESS_DENIED / DENIED with PERMISSION_ERROR_REPORT and DENIAL_OBSERVATION scope, plus the fixed code/kind and separately labelled native actor/evaluation UIDs. It uses independent global canonical sinks and REQUIRES_NEW persistence, bypassing business-profile selection. A denial observation is not delayed until request completion and is not labelled a successful mutation. Existing failure containment and SYSTEM/initiatorVerified=false provenance remain in place.

**All 300 targeted cases pass with zero failures, errors or skips:** 16 collector, 6 observer, 11 sharing-validation, 8 cascade and 259 PostgreSQL integration cases. Collector controls now verify both fixed codes under each enabled sink combination; existing context/identity/transaction/failure controls and E3014 behavior remain passing. Cascade unit controls verify the denied evaluation emits an observation while allowed merges, dry-run, public-read and unreadable-source controls emit none.

Four existing native mixed-target cases now verify the E3001 record as well as target changes. A real limited user can update one persisted Visualization and is denied for another. Atomic/best-effort modes are crossed with enclosing commit/rollback. Exactly one denial is visible before completion, matching an actual UTF-8 file line and decompressed audit data with correct kind/code/scope/identities and no private target/recipient/name/parameter/mask content. The same record survives rollback. Atomic mode still changes neither target; best-effort still produces only the allowed target's separate AE-023 permission projection and its enclosing outcome. Independent PostgreSQL JSONB readback preserves the denied target and confirms committed or restored allowed state. Six allowed apply/dry-run/no-op cases add no report-denial record. Both canonical sinks are enabled while business scopes are disabled.

| Artifact | Link |
| --- | --- |
| E3001 evaluation boundary | [Cascade service](../../../dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java) |
| Fixed denial kind/code metadata | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PermissionReportDenialEvent.java) |
| Existing report-denial collection | [Collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PermissionReportDenialAuditListener.java) |
| Native denied/allowed/transaction/file/database/SQL controls | [Integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-cascade-report-denial-dual-sink-2026-12-09.json) |

Unit dependencies are mocked. Existing CI selects/requires the collector, observer, sharing validation and native fixture; its cascade job selects and guards all eight unit cases. YAML/embedded selectors were checked locally; hosted success and a new failing-parent run are not claimed. The Dashboard source is in memory. HTTP cascade routing, other graph/target types, multiple denied evaluations and deduplication, denied dry-run, other providers, resource attribution, deployed contexts, concurrency and production recovery remain open. This is an observed evaluation, not a unique denied-request count or an effective-access/net-transaction claim. No durable outbox, replay, loss-free collection or crash survival is established.

**FAU_GEN.1.1 remains Partial evidence; 25 event IDs retain some bounded both-sink evidence, not full acceptance.**

Subsequent [HTTP routing and duplicate verification](afta-http-denial-routing-verification.md) covers the ordinary typed-sharing MVC precheck and persisted-Dashboard E3001 reports across commit/rollback, with distinct collection boundaries, exact file/database matching and SQL state. Earlier results retain their original scope; broader acceptance remains open.
