# AE-024 authentication-required entry point in both sinks

Verified: **9 December 2026**. Branch: `work`. Implementation: [`418ed9359f`](https://github.com/PardasHealth/dhis2-core/commit/418ed9359f069a5f75692a569434d53d66bdcc6d).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-024. Required sinks: both logs and the audit database.** This implements the bounded main entry-point observation identified by the [source review](afta-authentication-entry-point-review.md), using the existing canonical web denial collector. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) records the project selection, not a normative clause quotation.

Http401LoginUrlAuthenticationEntryPoint now stages a fixed AUTHENTICATION_REQUIRED observation before its existing response logic. SECURITY_ENTRY_POINT distinguishes this producer from MVC_EXCEPTION_HANDLER and SECURITY_FILTER. It records that authentication was required, without asserting a credential failure or malicious intent. JSON 401 for AJAX and the existing login redirect for browser requests remain unchanged. Independent Basic, JWT/PAT and authorization-server entry points are untouched and remain separately scoped.

Only an already-native authenticated DHIS UserDetails UID can be staged. Anonymous, missing, unsupported and unauthenticated principals remain unresolved; no identity is inferred from submitted usernames, authorization headers or credentials. The event retains no request/exception object, URI, query, body, session ID, cookie, token or header contents. Publication failure logs a fixed cause-free diagnostic and preserves response handling. Rendering IOException still propagates after observation.

The existing owning-context synchronous collector writes matching canonical JSON to independent global sinks, bypassing business-profile selection. Database persistence uses REQUIRES_NEW. ACCESS_DENIED / DENIED / DENIAL_OBSERVATION, SYSTEM and initiatorVerified=false retain their explicit meanings: this is an encountered boundary, not a committed data mutation. The observation can survive surrounding request rollback.

**All 332 targeted cases pass, with zero failures, errors or skips:** 9 entry-point, 21 collector, 8 advice, 11 filter-handler and 3 existing advice compatibility unit cases, plus 271 default-CSRF-disabled and 9 CSRF-enabled PostgreSQL cases. The six focused native cases executed earlier are repeated within the full fixture and are not added again. Unit dependencies are mocked. An initial unit expectation assumed an absolute redirect; it was corrected to the existing relative `/login/` behavior without changing production redirect logic. The first focused native run exposed committed test-seed leakage; reusing the existing committed-fixture reset fixed isolation without a production change. No failing-parent regression is claimed.

Six new actual-chain cases cross anonymous AJAX, browser and public requests with enclosing commit/rollback. Protected GET `/api/me` retains JSON 401 with Unauthorized or a login redirect; public GET `/api/locales/ui` returns 200 with no entry-point record. Rejection produces exactly one observation before transaction completion, with matching real UTF-8 file and decompressed database JSON. Anonymous actor remains UNRESOLVED_NATIVE_THREAD, request/header/query markers are excluded, records survive rollback, and no core report-denial duplicate appears. The full combined invocation retains existing MVC/report/authentication/sharing behavior and CSRF-enabled controls.

| Artifact | Link |
| --- | --- |
| Main entry-point observation and existing response | [Entry point](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/Http401LoginUrlAuthenticationEntryPoint.java) |
| Distinct fixed scope | [Event metadata](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditEvent.java) |
| Existing independent canonical sinks | [Collector](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditListener.java) |
| Response/identity/failure unit cases | [Unit test](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/security/Http401LoginUrlAuthenticationEntryPointTest.java) |
| Real chain/file/database/transaction cases | [PostgreSQL fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limits | [Execution record](../evidence/afta-authentication-entry-point-dual-sink-2026-12-09.json) |

CI selects and requires the new unit class alongside existing native fixtures; selectors, YAML and embedded Python were checked locally. Hosted execution is not claimed. Basic/form/JWT/PAT/OIDC, authorization-server and other chains, remember-me/session behavior, async/error dispatch, resource attribution, future producer deduplication, deployed contexts and production recovery remain open. Audit outages can leave either required sink unconfirmed; no durable outbox, replay, loss-free delivery or crash survival is established.

**FAU_GEN.1.1 remains Partial evidence; 25 event IDs retain some bounded both-sink evidence, not full acceptance.**

Subsequent [HTTP Basic verification](afta-basic-authentication-verification.md) checks actual valid/wrong credentials, JSON/XML responses, exact file/database matching and rollback survival without AE-024 duplicates. This verification-only extension does not close other Basic/provider/session/deployment paths.
