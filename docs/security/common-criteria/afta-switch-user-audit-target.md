# Switch-user audit records with absent target details

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Status: Partial evidence.** This fixes an exception that prevented an existing switch-user event from producing its audit/log records when target details were absent.

Spring Security 7.1.1 permits `AuthenticationSwitchUserEvent` to contain a null target. The reviewed `ImpersonateUserController.attemptExitUser` also initializes the event target to null and fills it only when the original principal implements Spring `UserDetails`. The audit listener previously called `getTargetUser().getUsername()` unconditionally. A permitted incomplete event could therefore throw before either the switch-specific message or the generic authentication record, discarding available actor and connection context and propagating a listener exception to the publisher.

The listener now reads the target once and uses the existing empty-field representation when it is absent. It keeps both existing messages, the supplied actor, available HTTP address, Unicode handling, field escaping and INFO-level gate. No target account is inferred from the actor or another name. No credentials, principal objects or additional exception details are read into the record. Existing authority decisions and switch/exit token/context operations are not changed.

Implementation: [`916b7270c2`](https://github.com/PardasHealth/dhis2-core/commit/916b7270c258e0c096f50a3da550a8f8758b1a53).

| Code or check | Evidence |
| --- | --- |
| Nullable target handling before existing switch/generic messages | [AuthenticationLoggerListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationLoggerListener.java) |
| Reviewed nullable exit-event producer | [ImpersonateUserController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/ImpersonateUserController.java) |
| Missing target with actor/address, Unicode/newline injection, real Spring dispatch, missing target name and INFO-off behavior | [5 target cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/AuthenticationSwitchAuditTargetTest.java) |
| Existing success/failure, OIDC/PAT identity, address-source, optional-details, Unicode/field escaping, target escaping and logging-level controls | [20 authentication record cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/AuthenticationAuditRecordTest.java) |
| Exact commands, tested/report hashes and baseline | [Execution record](../evidence/afta-switch-user-audit-target-2026-12-05.json) |

Against the preceding implementation, **3 of the same 5 target cases failed**, with zero errors/skips, because the listener threw on the absent target. The existing empty-name and INFO-off controls passed. After the fix, **all 25 targeted tests passed: 5 target cases and 20 existing authentication-record cases**, with zero failures, errors or skips. One test publishes the actual Spring event through an `AnnotationConfigApplicationContext`; the remaining tests capture actual Log4j output from direct listener delivery. CI selects and requires both suites; hosted CI success is not claimed.

An absent target still means its identity is unknown. Keeping the record does not reconstruct missing identity or prove the complete required record schema. The tests do not execute the full HTTP impersonation/exit flow, all authentication providers or deployed log collection. The existing event labels, dual switch/generic output and provider exception-message input remain unchanged; this patch is not a universal secret-redaction guarantee.

The [audit-generation survey](afta-audit-generation-survey.md) and [context-lifecycle trace](afta-audit-context-lifecycle.md) record the other current paths and acceptance limits. The [user-approved 62-event list](afta-fau-gen-1-1-approved-events.md) and both-sink requirement are now documented. Per-event security-action coverage, collected log and database records, retention and deployment lifecycle acceptance remain open. **Row 1 remains Partial evidence; no full AFTA requirement is closed.**
