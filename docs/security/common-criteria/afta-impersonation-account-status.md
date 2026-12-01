# Impersonation target account-status admission

Updated: **1 December 2026**. Branch: `work`.

| **Selected source rows** | Bounded change | Status |
| --- | --- | --- |
| 38 (`FIA_USB.1.2`) | Apply existing target account-state rules before binding an impersonated subject | Partial evidence |
| 59 (`FTA_TSE.1.1`) | Reject inadmissible targets before switched authentication/session-context creation | Gap |

`ImpersonatingUserDetailsChecker` extends Spring's `AccountStatusUserDetailsChecker`, but its override previously omitted the superclass call. It checked the current actor, self-impersonation and superuser restrictions, then returned without checking target status. Consequently, an authorized caller could impersonate a disabled or expired account; locked and credential-expired `UserDetails` flags were also bypassed.

After the existing checks succeed, the override now calls `super.check(userToImpersonate)`. Spring rejects locked, disabled, account-expired or credential-expired targets using its existing account-status exceptions. `ImpersonateUserController` already calls this checker before constructing the switch token and before saving a new security context; its existing exception translation returns HTTP 403. Successful switches, exit behavior, feature/IP gates and authority restrictions remain in place. No configuration or migration is introduced.

Implementation: [`7c4cfd1a49`](https://github.com/PardasHealth/dhis2-core/commit/7c4cfd1a49d2af401172ff6a44692ca846715ba5).

| Code or check | Evidence |
| --- | --- |
| Existing actor restrictions plus inherited target status check | [ImpersonatingUserDetailsChecker](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/ImpersonatingUserDetailsChecker.java) |
| Check-before-token/context ordering and HTTP rejection handling | [ImpersonateUserController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/ImpersonateUserController.java) |
| Four rejected account states, valid ordinary/superuser targets and existing missing-actor/self/superuser restrictions | [9 unit cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/ImpersonationAccountStatusTest.java) |
| Disabled/expired HTTP rejection, caller identity preservation, recovery and existing switch/exit/authority behavior | [13 H2 HTTP cases](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/security/ImpersonateUserControllerTest.java) |
| Exact commands, source/report hashes and both baselines | [Execution record](../evidence/afta-impersonation-account-status-2026-12-01.json) |

Against the preceding implementation, **4 of 9 unit cases** and **2 of 13 H2 HTTP cases** failed, with zero errors or skips. The four unit failures admitted invalid target flags; both HTTP failures returned successful impersonation instead of 403. After the fix, **all 22 targeted tests passed**, with zero failures, errors or skips. CI selects and requires both suites in the authentication/web job. The previous logout update had also required its three authentication suites in the separate audit job; those misplaced requirements are removed while their authentication-job checks remain. Static validation parsed the workflow and report-check Python, confirming all 23 audit and 63 authentication/web required classes are selected in their respective jobs. Hosted CI success is not claimed.

The two new H2 cases change persisted target disabled/expiry state, flush it, request impersonation, then require `/me` to still identify the original administrator after rejection. After reenable they require successful impersonation, `/me` target identity, successful exit and administrator identity restoration. Existing eleven HTTP cases cover successful ordinary/superuser switching, exit, absent targets, authority/self/superuser rejection and impersonation response fields. Locked/credential-expired flags are covered by unit tests, not configured H2 lockout/password-age scenarios.

This applies the current `UserDetails` flags and the existing framework contract. It does not choose new expiry durations, lockout thresholds or user/time/location/provider restrictions. The original actor is not newly revalidated on exit, and continued-session revocation, concurrent status changes after loading, all subject types, deployed browser flows, PostgreSQL and multi-node acceptance remain open. **Row 38 remains Partial evidence; row 59 remains Gap. No full AFTA requirement is closed.**
