# Linked-account logout identity binding

Updated: **1 December 2026**. Branch: `work`.

**Selected source rows: 37 (`FIA_USB.1.1`), 38 (`FIA_USB.1.2`), 39 (`FIA_USB.1.3`). All remain Partial evidence.** This fixes the acting identity and current linked-group boundary for logout-time account selection.

Previously, `current=victim&switch=target` made the logout handler use the request's `current` username as the actor. The store loaded that username's linked group and rewrote its selection timestamps; an unknown target could also reset every member to a past timestamp. The callback did not bind the operation to its authenticated principal. A shared singleton redirect target was changed for each linked logout.

The handler now ignores `current`. It requires an authenticated, non-anonymous native `UserDetails` principal with a nonblank UID and passes that UID to the new `UserService.setActiveLinkedAccountsByUid` operation. The store resolves the actor by UID and requires a nonblank OpenID identifier plus a target in the actor's current persisted linked group before any timestamps change. The acting username is never used as a fallback. This continues to work after logout clears the security context because the callback receives the original authentication argument.

Successful selection retains the existing target-plus-one-hour/other-members-minus-one-hour convention and redirects to the configured relogin URL when present. Rejected selection finishes ordinary linked logout without writes. Redirect choice uses a request-local handler. Existing mobile redirect allowlisting is covered by its seven regression cases. No migration or new public endpoint is introduced. The legacy username service/store method remains available; callers of the new internal method must supply an authenticated actor UID.

Implementation: [`6856b0b9ea`](https://github.com/PardasHealth/dhis2-core/commit/6856b0b9eaa281fc423c2828d3b88241ec81e0e7).

| Code or check | Evidence |
| --- | --- |
| Authenticated UID admission and local redirect choice | [DhisOidcLogoutSuccessHandler](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisOidcLogoutSuccessHandler.java) |
| Transactional service delegation | [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java) |
| UID lookup and current membership before writes | [HibernateUserStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java) |
| Spoofed/missing current value, missing/unauthenticated/anonymous/name-only principals, blank UIDs and success/rejection redirects | [13 handler unit cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/oidc/OidcLinkedLogoutIdentityTest.java) |
| Existing mobile redirect controls | [7 redirect cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/oidc/DhisOidcLogoutSuccessHandlerTest.java) |
| Real service/store timestamp isolation, renamed/reused actor name, missing UID owner, foreign target and missing/blank OpenID groups | [7 H2 cases](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/OidcLinkedLogoutIdentityH2Test.java) |
| Exact commands, source/report hashes and baseline | [Execution record](../evidence/afta-linked-logout-identity-2026-12-01.json) |

Before the fix, **10 of the original 11 handler cases failed**, with zero errors/skips. Two typed success/rejection controls were added afterward. Final verification passed **27 targeted tests: 13 handler unit, 7 existing redirect and 7 H2 integration cases**, with zero failures, errors or skips. CI selects and requires all three suites; hosted CI success is not claimed.

H2 checks invoke the actual handler with the real transactional service/store after clearing the global security context, then flush and reload users to verify persisted timestamps. They cover an actor renamed after the principal snapshot whose old username is reassigned to another user. They do not execute the full HTTP logout filter chain, browser or live IdP flow. The absent-owner test supplies a nonexistent UID with an existing username; it does not physically delete a user.

Full selected attribute lists and association/update rules for all subject types remain open. No account-state, role, provider, session or linked-account eligibility policy is added. Concurrent membership changes, PostgreSQL, multiple nodes and full session/SSO revocation timing need separate acceptance. **Rows 37–39 remain Partial evidence; no full AFTA requirement is closed.**
