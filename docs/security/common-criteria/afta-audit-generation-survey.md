# FAU_GEN.1.1 audit-generation survey and event-selection fix

Updated: **5 December 2026**. Branch: `work`. Reviewed code: `ffda7a53e0`.

**Selected source row: 1 (`FAU_GEN.1.1`). Status: Partial evidence.** The survey identifies the existing generation paths, fixes locale-dependent event selection and records the remaining completeness work. It does not establish that every AFTA event is audited.

## Survey findings

| Area reviewed | Current evidence and limit |
| --- | --- |
| Authentication success/failure, switch and logout | [AuthenticationLoggerListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationLoggerListener.java) accepts Spring `AbstractAuthenticationEvent` and excludes interactive duplicate/session-fixation events. In the pinned Spring Security version, `LogoutSuccessEvent` also extends that base, so ordinary logout already reaches this listener. INFO level and the configured appender determine emission/delivery. [Absent switch-target handling](afta-switch-user-audit-target.md) now has fresh direct/Spring-dispatch and 20 existing authentication-record regression cases. Full deployed event coverage remains open. |
| Custom MFA and personal-token failures | [Publisher mappings](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java) explicitly map rejected MFA proofs and token failures. [Token filter](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java) attaches available request/owner context and keeps downstream failures outside its token-failure boundary. See [MFA evidence](afta-mfa-failure-events.md) and [token evidence](afta-token-failure-audit.md); these are historical, separate executions. |
| Object event selection and generation | [Matrix configuration](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurer.java) selects scope/type events; [AuditManager](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditManager.java) checks that matrix before serialization/publication. Defaults select CREATE, UPDATE, DELETE and SECURITY; READ needs explicit selection. A selection does not instrument all operations. |
| Payload/publication failure | [Object factory](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/legacy/DefaultAuditObjectFactory.java) propagates serialization failure; [scheduler](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditScheduler.java) retains failed buffered publications for retry. Existing [payload-failure](afta-audit-payload-failure.md) and [buffer](afta-audit-buffer-capacity.md) evidence remains bounded; no fresh transport/durability run is claimed. |
| API security event example | [RouteService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/route/RouteService.java) creates API-scope SECURITY audits for route runs. [API consumer](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/consumers/ApiAuditConsumer.java) uses the configured logger/database sinks. This does not establish coverage of all API reads or all security administration actions. |
| Configuration-dependent omissions | Embedded mode can disable scopes with no enabled sink. [Tracker consumer](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/consumers/TrackerAuditConsumer.java) retains its legacy absent-setting logger fallback of `off`, unlike other consumers. Operators must explicitly configure and verify the required scopes/sinks; this patch does not change logging defaults or enable additional patient-data logging. |
| Audit-facility start/stop | [Canonical AE-001/AE-002 collection](afta-lifecycle-dual-sink.md) now has synchronous boundary, file-log and PostgreSQL evidence. It retains context readiness/stop-request semantics; full audit-facility availability, production collection and abnormal lifecycle detection remain open. |

| Audit-log access/deletion | [Canonical AE-004/AE-005 repository records](afta-audit-log-management.md) have file-log/PostgreSQL evidence with transaction outcomes and no recursive writes. Legacy audit endpoints/stores, filesystem logs and direct SQL remain open. |

## Confirmed gap and fix

`AuditMatrixConfigurer.configure` built keys with `scope.name().toLowerCase()` using the JVM default locale. Under Turkish and Azerbaijani locales, `API` became `apı`, so `ConfigurationKey.getByKey` missed `audit.api`. The configured value was skipped and the default set was used. This could omit a selected READ event, enable default types despite `DISABLED`, or silently accept an invalid API selection.

Both key generation and the invalid-selection diagnostic now use `Locale.ROOT`. Explicit selection, explicit disabling and validation retain the same meaning across locales. Other scope defaults, parsing, sinks and deployment policies retain their existing behavior. No migration is required.

Implementation: [`962be3bc14`](https://github.com/PardasHealth/dhis2-core/commit/962be3bc14d8609bba6123e1cda8fca8caa95e8e).

| Code or check | Evidence |
| --- | --- |
| Locale-independent lookup and diagnostic key | [AuditMatrixConfigurer](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurer.java) |
| English/Turkish/Azerbaijani READ, DISABLED, invalid-value and absent-default checks; actual manager dispatch through the real matrix | [15 locale cases](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixLocalePolicyTest.java) |
| Existing configured/default/disabled, whitespace, invalid-value and sink/broker-mode controls | [11 configuration cases](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurerTest.java) |
| Existing manager behavior | [1 manager case](../../../dhis-2/dhis-support/dhis-support-artemis/src/test/java/org/hisp/dhis/artemis/audit/AuditManagerTest.java) |
| Exact commands, tested hashes, report hashes, survey source hashes and baseline | [Execution record](../evidence/afta-audit-generation-locale-2026-12-05.json) |

The preceding implementation failed **6 of 12 baseline configuration cases**, with zero errors/skips: READ, DISABLED and invalid API values under both affected locales. Three direct manager controls were added afterward. Final verification passed **all 27 targeted tests: 15 locale, 11 existing configuration and 1 manager case**, with zero failures, errors or skips. The manager controls use the real matrix and manager, require selected READ publication to a mocked publisher and forbid unselected SECURITY publication in each locale. CI selects and requires all three suites; hosted CI success is not claimed.

## Remaining acceptance

The user has now approved [62 events, AE-001–AE-062](afta-fau-gen-1-1-approved-events.md), with **both logs and audit-database collection required for every event**. The full normative clause/edition remains unspecified, but event selection and sinks are no longer awaiting a decision. Map every ID and composite action to its producer, configuration and trigger; verify corresponding collected log and database records. Include disabled/misconfigured sinks, appender levels, failure/recovery and normal/abnormal lifecycle behavior. Source capability labels and existing local logs do not establish both-sink completion.

This execution proves local configuration/dispatch behavior. It does not prove all API operations are instrumented, broker/consumer/database delivery, production appender collection, crash survival, multiple nodes or full audit-record content. Legacy authentication diagnostics and object auditing remain separate paths. [Canonical AE-007/008/009 records](afta-authentication-dual-sink.md) now add controlled both-sink evidence for password/precheck/logout flows; other paths remain unverified. **Row 1 remains Partial evidence; no full AFTA requirement is closed.**
