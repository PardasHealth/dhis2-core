# AE-024 authentication entry points: source review

Reviewed: **9 December 2026**. Branch: `work`. Snapshot: `b402058cedbd927732162e051bbb0894cb7174d1`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-024. Required sinks: both logs and the audit database.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) supplies the project event selection. A verbatim normative AFTA clause and its edition have not been supplied. This review adds no implementation, runtime acceptance or progress-count increase. FAU_GEN.1.1 remains **Partial evidence**.

## Observed boundaries

| Boundary | Reviewed source behavior | Implication for the next fix |
| --- | --- | --- |
| Main exception-handling entry point | DhisWebApiWebSecurityConfig explicitly installs Http401LoginUrlAuthenticationEntryPoint separately from AuditingAccessDeniedHandler. Its commence method returns JSON 401 for X-Requested-With: XMLHttpRequest and otherwise delegates to LoginUrlAuthenticationEntryPoint. It currently publishes no project denial observation. | The filter access-denied collector does not establish coverage for this entry point. Add a distinct AUTHENTICATION_REQUIRED classification with SECURITY_ENTRY_POINT scope, preserving JSON/status/redirect behavior. Invocation establishes an authentication requirement, not a failed credential check or a malicious intent. |
| HTTP Basic entry point | FormLoginBasicAuthenticationEntryPoint independently extends LoginUrlAuthenticationEntryPoint; it does not extend Http401LoginUrlAuthenticationEntryPoint. The Basic filter has its own explicit bean. It handles AJAX/Basic headers, XML/JSON negotiation and locked/disabled messages. | Changing the main exception-handling entry point alone does not cover Basic failures. Keep this producer boundary separate and avoid claiming both paths are covered through inheritance. |
| JWT and personal access token paths | JWT configuration installs its bearer entry point and explicitly publishes authentication failure before invoking it. Dhis2ApiTokenFilter has a separate authentication entry point and failure publication. | Preserve AE-008 failure semantics. Do not blanket-wrap every entry point with AE-024 and assume one record per attempt; define and test cross-event correlation and duplication first. |
| Authorization-server chain | AuthorizationServerConfig installs a separate LoginUrlAuthenticationEntryPoint for its own matching requests. | The main web chain is not proof of authorization-server coverage. Other chains and provider paths remain open. |
| Existing collector | AccessDeniedAuditListener consumes immutable fixed-kind web observations with independent canonical sinks. Existing kinds identify MVC or SECURITY_FILTER boundaries. | A new entry-point kind needs its own fixed scope, rather than borrowing filter/MVC labels. Preserve owning-context, synchronous collection, failure containment and explicit DENIAL_OBSERVATION semantics. |

## Bounded implementation and verification plan

Observe the main exception-handling entry point first. Stage only an already-native authenticated DHIS UserDetails UID if one is available. Anonymous, missing and unsupported identities remain unresolved; never infer identity from submitted usernames, authorization headers, cookies, tokens or exception messages. Do not retain request/exception objects, URI, query, body, session IDs or header contents.

Publish a fixed observation before the existing response handling, contain observer failure and preserve the original response and I/O exception behavior. The observation records the encountered authentication boundary, not a committed data mutation. A surrounding request rollback must not erase the denial record. Collection failure remains explicitly unconfirmed; no loss-free claim is justified.

Exercise the actual security chain in the existing default-CSRF-disabled PostgreSQL fixture: protected anonymous AJAX requests must retain JSON 401, browser requests must retain the login redirect, and public requests must produce no entry-point record. Check both enclosing transaction commit and rollback, immediate canonical file/database equality, unresolved actor provenance, excluded request secrets and absence of duplicate MVC/report observations. Add focused unit cases for native and unsupported identity, publication failure and response compatibility. Re-run the separate CSRF-enabled fixture to check scope isolation.

These are planned checks, **not executed results**. Basic, form, JWT/PAT, OIDC, authorization-server, remember-me, invalid/expired sessions, custom chains, deployed contexts and production collection/recovery still need their own acceptance evidence. The [existing filter/CSRF execution evidence](afta-filter-denial-dual-sink.md) retains its original bounded scope.

## Reviewed fingerprints

These hashes bind source observations to the snapshot; they are not test report hashes.

| Source | SHA-256 |
| --- | --- |
| [Main security-chain configuration](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/DhisWebApiWebSecurityConfig.java) | `20ea4076241495b8a162ac43ffe8c55b8faeee5292ab58b5aef80bd555ef44ba` |
| [Main entry point](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/Http401LoginUrlAuthenticationEntryPoint.java) | `091acfd227c7cff0d143fecfeb40ff15988964c65fa1d1e8c80c70bcdea24597` |
| [Independent Basic entry point](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/FormLoginBasicAuthenticationEntryPoint.java) | `f6c238abb905690cca6b50ccb6bd63dc696ad72c01d5d409353be2912c69ddac` |
| [Personal access token filter](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java) | `70ea08370f09ee2fad8b33441b67e6e9d1d7eab19ad408865a28b6bb8dfdad28` |
| [Authorization-server configuration](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthorizationServerConfig.java) | `b4923076ad513d33a885f11f4403bf375cdf33682df127be1854f9cab75cb65a` |
| [Fixed denial metadata](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditEvent.java) | `7a9c69f52b4303a89ae33a55e70ca3e48df24032a7b99b818aa03fa7ffbf022a` |
| [Canonical denial collector](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditListener.java) | `b925aa111ed42278018a4a78aa0660a6d6d4220f8c6c8bb08902086c8951ac36` |

Subsequent [main entry-point implementation and execution](afta-authentication-entry-point-dual-sink.md) adds distinct fixed classification and both-sink response/transaction controls. This dated review retains its pre-implementation source scope; independent producer and broader deployment acceptance remains open.

Subsequent [HTTP Basic verification](afta-basic-authentication-verification.md) checks actual valid/wrong credentials, JSON/XML responses, exact file/database matching and rollback survival without AE-024 duplicates. This verification-only extension does not close other Basic/provider/session/deployment paths.
