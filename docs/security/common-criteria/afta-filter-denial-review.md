# AE-024 security-filter denials: source review

Reviewed: **9 December 2026**. Branch: `work`. Snapshot: `a6b7d8c4caf9b8216a1ea677c19ea8759e8a616b`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-024. Required sinks: both logs and the audit database.** This source-only review adds no implementation, runtime acceptance, bounded event ID or progress-count increase. FAU_GEN.1.1 remains Partial evidence.

The existing [MVC](afta-mvc-access-denial-dual-sink.md) and [report](afta-cascade-report-denial-dual-sink.md) collectors do not establish filter-level coverage. [HTTP routing checks](afta-http-denial-routing-verification.md) show why status alone cannot identify the correct producer.

| Boundary | Source observation | Acceptance consequence |
| --- | --- | --- |
| Optional CSRF filter | http.security.csrf.enabled defaults OFF. When enabled, the chain uses CookieCsrfTokenRepository.withHttpOnlyFalse, the SPA header/form token handler and a deferred-token cookie filter. | Instrument enabled behavior without changing the property, protection matcher or existing client response. Use a separate enabled test context; do not enable CSRF globally in the existing no-token regression fixture. |
| Shared access-denied handler | exceptionHandling explicitly sets an authentication entry point but no project denial-auditing handler. | A delegating AccessDeniedHandler is a candidate boundary for framework denials outside MVC. Verify actual handler installation and preserve the original delegate behavior, including already-committed responses. Do not equate every HTTP 403 with this invocation. |
| Authentication entry point | Http401LoginUrlAuthenticationEntryPoint returns JSON 401 for the XMLHttpRequest header; otherwise it delegates to login-URL behavior. | Anonymous/insufficient-authentication handling may go to an entry point instead of an access-denied handler. Preserve 401/redirect semantics and keep this path separate from authenticated denial, authentication failure and CSRF. |
| Session variants | The reviewed configuration sets fixation migration, IF_REQUIRED, concurrency limits and an expired URL. It does not set an invalid-session strategy in this method. | Test session and CSRF ordering. Custom configuration can introduce other delegation paths; an expired-session redirect alone is not proof of an audited access-denied decision. |
| Existing web denial event | Current kinds and observation scope describe MVC exception handlers. | Filter observations need distinct fixed kinds/scope; reusing MVC labels would misstate the producer. Keep native caller provenance unresolved when no authenticated DHIS principal is available. |

## Dependency inspection, not runtime acceptance

The POM pins Spring Security 7.1.1. Inspection of the locally resolved spring-security-config 7.1.1 CsrfConfigurer bytecode shows that its default denial handler is obtained from ExceptionHandlingConfigurer, falling back to AccessDeniedHandlerImpl. When an invalid-session strategy is supplied, MissingCsrfTokenException can be delegated to InvalidSessionAccessDeniedHandler instead. This is dependency inspection, not an executed application/collection result; runtime wiring and the installed filter chain must be tested. An upgrade or customizer can change the applicable path.

## Next implementation and execution checks

Use fixed classifications for the supported filter/CSRF cases and a distinct SECURITY_FILTER observation scope. Stage only an already-native caller UID when available, never a username from a login body, authorization header, cookie or exception message. A CSRF check can reject before an authentication filter runs; do not invent an authenticated identity from submitted credentials. Do not retain request/exception objects, tokens, cookies, session IDs, URI/query/body/header contents or arbitrary denied values.

Delegate exactly once with the original request, response and exception. Audit publication/storage/codec failures must preserve the existing rejection response. Use the existing independent canonical sinks and explicit denial-observation semantics, with no committed-mutation or loss-free claim. Confirm owning-context collection and no duplicate MVC/report record.

Run native PostgreSQL/file tests in a dedicated CSRF-enabled context using actual cookie/header token behavior, authenticated and unresolved cases, missing/invalid/valid-token controls, safe methods and unchanged denied target state. Verify canonical JSON from the real UTF-8 file and decompressed audit database, not mocked publication alone. Retain the default-disabled context as a compatibility check. Cover entry-point 401/redirect, invalid/expired sessions, provider/filter order, deployed contexts, failure recovery and future-producer deduplication separately.

## Reviewed fingerprints

These bind project source observations to the snapshot; they are not test report hashes.

| Source | SHA-256 |
| --- | --- |
| [Security chain, CSRF flag and exception/session configuration](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java) | `8f7f5d63dce2f6bdc10a559e2966cd2bb1580a1437163e10aeacdb23b268318a` |
| [Default CSRF property](../../../dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/ConfigurationKey.java) | `0eacf40db61c6a68ac7e9ece5332b719ab38a210e77cf38fe05978735f7961c3` |
| [Unauthenticated entry-point response behavior](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/Http401LoginUrlAuthenticationEntryPoint.java) | `091acfd227c7cff0d143fecfeb40ff15988964c65fa1d1e8c80c70bcdea24597` |
| [Production web context/filter bootstrap](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/servlet/DhisWebApiWebAppInitializer.java) | `15684bcb8398ba9a6f21938dc8792e0b69373e793828f0ada384baaa0f8b1da3` |
| [Existing MVC-only denial metadata](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditEvent.java) | `f479e15324378a46941f8543016d5f42699867c377ae08ca7f21587d1bbb0193` |
| [Existing canonical web collector](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditListener.java) | `cd46a6588c538258effae9a0a1ed225a7ee39bc8c2aeb93459c57fabb1048ec3` |
| [Dependency version pin](../../../dhis-2/pom.xml) | `76e74bcaf00419ed4e2ae7af8ed2de5d129f6e0b292c9548b17c6832a01f6899` |

Subsequent [main filter/CSRF denial collection](afta-filter-denial-dual-sink.md) adds distinct fixed kinds/scope, current-default delegation and dedicated real cookie/header PostgreSQL/file/database/transaction checks, with default-disabled compatibility. Earlier observations retain their original scope; broader entry-point/session/provider and production acceptance remains open.
