# AE-024 unauthorized access attempts: source review

Reviewed: **9 December 2026**. Branch: `work`. Snapshot: `47271d8d571e9b33fb9d7620218c5b652308039f`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-024, unauthorized access attempt. Required sinks: both logs and the audit database.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) supplies the project selection. This source review adds no implementation, runtime acceptance, new bounded event ID or progress-count increase. FAU_GEN.1.1 remains Partial evidence.

| Denial boundary | Reviewed source behavior | Acceptance consequence |
| --- | --- | --- |
| MVC application ForbiddenException | CrudControllerAdvice maps the application exception to a 403 WebMessage and uses its message/code in the response. CRUD routes can throw it after native ACL checks. | A producer here could observe this specific exception boundary before HTTP security cleanup. It would not cover all forbidden responses or non-HTTP callers. Do not copy exception messages into canonical audit data. |
| MVC Spring AccessDeniedException | A separate advice handler returns a forbidden WebMessage. | Keep an explicit fixed source classification and avoid duplicate records if later filter/event instrumentation observes the same request. A 403 response mapping alone does not establish both-sink collection. |
| Security-filter authentication/authorization | The reviewed chain has public matchers followed by an authenticated catch-all. exceptionHandling explicitly configures an authentication entry point; no project AE-024 access-denied adapter is configured in this section. | Library defaults and actual filter behavior need execution checks. Unauthenticated entry-point responses, authenticated denial, method authorization and CSRF are distinct paths; do not infer one from another or from authentication-failure records. |
| Sharing report rejection | DefaultSharingService returns ObjectReport error E3014 when native manage access is denied. Other error codes cover default objects and invalid masks. | Report-based rejection may bypass both advice handlers and return a conflict response. Instrument only a verified permission error, not every 409 or validation error. |
| Cascade report rejection | Cascade authorization records E3001 and can return an error report while best-effort changes another permitted target. | Denied access and accepted permission changes are different event projections. The existing AE-023 mixed-target records do not establish an AE-024 record for the denied target. |
| Existing authentication audit | AuthenticationAuditListener maps success, failure and logout to AE-007, AE-008 and AE-009. | These mappings do not establish authorization-attempt coverage. Existing denied mutation tests verify response/state behavior; no new AE-024 collected-record evidence is supplied by this review. |

## First implementation and acceptance boundary

Start with the two explicit MVC exception handlers as a bounded path. Stage a fixed denial kind and only a native caller UID when already available, before security cleanup. Label unresolved identity instead of deriving it from a request name, token or exception. Preserve the existing response behavior. Do not retain request objects, raw URIs/query strings, bodies, headers, credentials, exception messages or arbitrary denied values; resource paths and error messages may contain sensitive data. This source review does not choose a route allowlist or claim a verified initiator.

Exercise actual authenticated native requests reaching application and Spring denial handlers, plus allowed controls and anonymous/provider cases as applicable. Read matching canonical UTF-8 logs and decompressed audit database JSON with business audit scopes disabled. Independently confirm the denied operation did not change target state. A denial observation must retain its meaning across enclosing transaction outcomes; a rejected request is not a successful mutation. Handle codec/storage failure without changing the existing forbidden response.

Then verify report-based E3014/E3001 paths, security-filter/method/CSRF boundaries, duplicate suppression between producers, other authentication providers and non-HTTP callers separately. Concurrency, collection recovery, outbox/replay, cache/cluster and production acceptance remain open. No 403/409 catch-all, source method presence or local diagnostic is accepted as all-event both-sink coverage.

## Reviewed fingerprints

These bind source observations to the snapshot; they are not execution report hashes.

| Source | SHA-256 |
| --- | --- |
| [MVC forbidden/access-denied handlers](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/CrudControllerAdvice.java) | `62d0ae4810f27ce39e812ddac214558f3a147c4aa58330dfa8ff19f32de033fa` |
| [Security chain and authentication entry point](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java) | `8f7f5d63dce2f6bdc10a559e2966cd2bb1580a1437163e10aeacdb23b268318a` |
| [Native CRUD authorization](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java) | `36186a875f30f8ae875d23910f23aa22757dfb0f1caa428b905c202ed3b56981` |
| [Sharing error-report permission rejection](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/sharing/DefaultSharingService.java) | `a0c4650302b95c6588e447ed10613a1d50c99102e4d4b324ece134afa1cae53e` |
| [Cascade error-report permission rejection](../../../dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java) | `c1ba3ca53e0f00ac1963c5a3b4fb34890d1a3fbe49ebfed02723a39f960223a3` |
| [Existing authentication collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationAuditListener.java) | `b77540be39e327f27f24fa102b88007cc68f61cd2ec0550279161beaa1367f59` |
| [Current native fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) | `bd7c9cd2df73ffe37722f4a18456f28f3f0a24837f8ed2d9a8318dc4c157f908` |

Subsequent [bounded MVC denial collection](afta-mvc-access-denial-dual-sink.md) implements the two explicit advice handlers and adds native both-sink/denied-state/allowed-read/commit/rollback checks. The review above retains its historical source scope; report/filter/provider/resource and production acceptance remain open.

Subsequent [sharing manage E3014 collection](afta-sharing-manage-denial-dual-sink.md) adds a separate core report observation with native actor/evaluation identities, direct-service file/database/transaction evidence and non-permission-error controls. E3001, HTTP/filter/provider/resource and production acceptance remain open; the source review above retains its historical scope.

Subsequent [cascade E3001 denial collection](afta-cascade-report-denial-dual-sink.md) adds distinct fixed-code report observations with native mixed-target atomic/best-effort and transaction/file/database/SQL controls. Earlier results retain their original scope; broader HTTP/graph/provider/resource and production acceptance remains open.

Subsequent [HTTP routing and duplicate verification](afta-http-denial-routing-verification.md) covers the ordinary typed-sharing MVC precheck and persisted-Dashboard E3001 reports across commit/rollback, with distinct collection boundaries, exact file/database matching and SQL state. Earlier results retain their original scope; broader acceptance remains open.

Subsequent [security-filter denial source review](afta-filter-denial-review.md) maps the default-off CSRF branch, access-denied versus entry-point delegation, session variants and pinned dependency behavior. This is source/dependency inspection only, with no new implementation or runtime acceptance.

Subsequent [main filter/CSRF denial collection](afta-filter-denial-dual-sink.md) adds distinct fixed kinds/scope, current-default delegation and dedicated real cookie/header PostgreSQL/file/database/transaction checks, with default-disabled compatibility. Earlier observations retain their original scope; broader entry-point/session/provider and production acceptance remains open.
