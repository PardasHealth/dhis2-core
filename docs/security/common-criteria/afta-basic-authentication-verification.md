# AE-007/008 HTTP Basic authentication verification

Verified: **9 December 2026**. Branch: `work`. Verification: [`ddb2a30070`](https://github.com/PardasHealth/dhis2-core/commit/ddb2a30070690ba3b064ef8c3280f3659d095b73).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved events: AE-007 and AE-008. Required sinks: both logs and the audit database.** This extends [authentication collection evidence](afta-authentication-dual-sink.md) to actual HTTP Basic requests. It checks the independent Basic boundary identified by the [entry-point source review](afta-authentication-entry-point-review.md), without adding an AE-024 producer to credential failures.

**All 279 PostgreSQL integration cases pass with zero failures, errors or skips.** Eight new cases cross valid/wrong Basic credentials, JSON/XML Accept selection and enclosing transaction commit/rollback. Their focused run is repeated inside the full fixture and is not added as unique passes. Production code is unchanged. The initial focused test assumed XML success would return 200; its expectation was corrected to the actual 406 representation response, without changing production behavior.

The actual BasicAuthenticationFilter authenticates protected GET `/api/me` through the configured provider manager and its authentication-event publisher. Valid credentials produce exactly one canonical AE-007 / SUCCESS observation. JSON requests return 200; XML requests to this endpoint return the existing 406 representation response after successful authentication. Authentication success is distinct from endpoint representation acceptance; wrong credentials return 401 through FormLoginBasicAuthenticationEntryPoint with the existing JSON/XML Unauthorized representation and no redirect. Exactly one AE-008 / FAILURE record appears. These credential outcomes are distinct from the main AUTHENTICATION_REQUIRED entry point; no web or core-report AE-024 duplicate appears before or after transaction completion in these cases.

For both outcomes, the UTF-8 file line exactly matches decompressed audit-database JSON before the enclosing transaction completes and remains present after commit or rollback with the same record UID. Successful authentication retains a native subject UID. Bad credentials retain the attempted actor without a subject UID; that attempted name is not asserted to be an authenticated user. Servlet-resolved remote address is checked, while the forged forwarding value, plaintext password, encoded Basic credentials, arbitrary header/query markers and raw request/exception fields are excluded from canonical payloads. Both canonical sinks are enabled while business scopes are disabled.

The configured provider manager already publishes authentication events, and the Basic entry point independently extends LoginUrlAuthenticationEntryPoint rather than the main Http401 entry point. The observed paths therefore require verification, not a second denial producer that would misclassify or duplicate failed authentication.

| Artifact | Link |
| --- | --- |
| Eight real HTTP/file/database/transaction cases | [Native fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Authentication event collection | [Collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationAuditListener.java) |
| Existing Basic failure response | [Basic entry point](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/FormLoginBasicAuthenticationEntryPoint.java) |
| Provider manager and Basic filter configuration | [Security chain](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java) |
| Exact commands, source/report/log hashes and limits | [Execution record](../evidence/afta-basic-authentication-verification-2026-12-09.json) |

Existing CI selects and requires this fixture; hosted success and a new failing-parent run are not claimed. Disabled/locked/expired accounts, malformed/non-ASCII/missing Basic headers, external providers, 2FA Basic policy, other session/remember-me behavior, deployed contexts and production collection/recovery remain open. No loss-free delivery, outbox, replay or crash survival is established.

**Verification-only: 97 implementation commits and 25 event IDs with some bounded both-sink evidence remain unchanged. FAU_GEN.1.1 remains Partial evidence.**
