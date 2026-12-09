# Authentication audit records in logs and the audit database

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-007, AE-008 and AE-009. Required sinks: both logs and audit database. Status: Partial evidence.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) supplies the event scope; this change adds bounded both-sink evidence for controlled authentication/logout paths.

| Approved ID | Event | Verified controlled flow |
| --- | --- | --- |
| AE-007 | Successful user authentication | Password JSON login produces matching canonical log and PostgreSQL record; persisted record survives operation rollback |
| AE-008 | Failed user authentication | Wrong password, unknown user and OIDC-only local-password precheck rejection produce matching canonical log and PostgreSQL record |
| AE-009 | User logout | HTTP logout with a saved session, after clearing the thread context, produces matching canonical log and PostgreSQL record |

Current follow-up: [synchronous authentication collection](afta-authentication-synchronous-collection.md) prevents a configured async multicaster from deferring this collector and adds four unit plus three PostgreSQL/file cases. The original implementation and dated execution below remain historical.

## Implementation and record contract

The existing authentication listener generated diagnostics without writing to the audit database. New `AuthenticationAuditListener` handles Spring success, failure and logout events. It emits `SECURITY_AUDIT_RECORD <JSON>` and persists the identical JSON payload in the existing `audit` table. Interactive duplicate events and unrelated event types are excluded. Existing diagnostic messages remain available in their existing logger and are not the canonical AE record.

The payload includes `eventId`, a random `recordId`, the event timestamp as UTC `occurredAt`, actor, outcome and authentication type. It adds a known native subject UID and servlet-resolved address when available. It does not read credentials or exception messages. Mapped OIDC principals use the local username; unresolved PATs do not fall back to token material as an actor. JSON encoding protects record boundaries. PostgreSQL `createdBy` encodes a NUL character as a literal escape because TEXT cannot store it; the original actor remains in the compressed JSON payload.

Database records use `auditType=SECURITY`, `auditScope=API`, `code=<AE-ID>`, `uid=<recordId>` and the listener class as `klass`. Attributes repeat the event ID, record ID and outcome for query support. The database timestamp is the event instant expressed as UTC in the existing timestamp column. This is system-clock evidence, not a trusted-time guarantee.

`SecurityAuditPersistence.persist` uses `REQUIRES_NEW` so a surrounding operation's rollback does not erase the security record. Canonical records are independent of business object scope/type matrices. They follow the existing global sink switches. No new schema migration is required when the existing audit table has been provisioned.

JSON login also rejected unknown users and OIDC-only accounts before calling `AuthenticationManager`, bypassing its failure publisher. The controller now publishes one ordinary bad-credentials failure event for those precheck rejections. It does not republish manager failures. Those events also reach existing failure subscribers, including lockout counting when configured; thresholds and default enablement are unchanged.

Implementation: [`f76f119d80`](https://github.com/PardasHealth/dhis2-core/commit/f76f119d80f703caafcdb7f6d97775e9ac346015).

| Code or check | Evidence |
| --- | --- |
| Canonical event mapping, safe field selection and sink handling | [AuthenticationAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationAuditListener.java) |
| Independent database transaction | [SecurityAuditPersistence](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SecurityAuditPersistence.java) |
| Production listener registration | [AuthenticationProviderConfig](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java) |
| Previously omitted precheck failure events | [AuthenticationController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/AuthenticationController.java) |
| 13 mapping/sink/identity/secret-exclusion/failure controls | [Dual audit unit suite](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/AuthenticationDualAuditTest.java) |
| 3 precheck and no-duplication controls | [Precheck unit suite](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/security/config/AuthenticationPrecheckAuditTest.java) |
| 7 actual HTTP/PostgreSQL/listener cases | [PostgreSQL HTTP suite](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands, source/report hashes and baseline | [Execution record](../evidence/afta-authentication-dual-sink-2026-12-05.json) |

## Required deployment configuration

```properties
audit.logger=on
audit.database=on
```

Keep `org.hisp.dhis.security.AuthenticationAuditListener` at effective INFO level and route its records to the required retained log sink. Provision the existing audit schema and verify database permissions. The PostgreSQL fixture uses the project's existing audit-table migration. Global sink switches still work; raising the logger level can suppress the log side while database persistence continues. Actual appenders, shipping, retention and storage capacity require deployment verification.

Log serialization occurs once and the database receives that same payload, allowing exact record-ID/payload correlation. If serialization fails, persistence is not attempted. If database persistence fails, a fixed error marker is logged and a sanitized exception propagates from event delivery. A failed database write is not silently treated as both-sink success; no retry queue is added. A log record can exist without its matching database record during failure. On logout, the context may already be cleared when event persistence fails. Successful authentication events describe the provider outcome and do not by themselves prove final session admission.

## Verification and limits

**67 targeted tests passed, with zero failures, errors or skips:** 44 unit cases across five suites, 7 PostgreSQL cases and 16 existing H2 login-controller compatibility cases. The preceding precheck implementation failed **2 of the same 3 baseline cases** because no failure event was published; its manager-failure no-duplication control passed. This is not a failing-before claim for the new canonical listener.

The PostgreSQL suite uses the real security filter chain, configured publisher/listener, transaction proxy and audit repository. It applies the existing 2.34 audit-table migration in its disposable fixture, verifies exact log/persisted-payload equality, rejects forged forwarding addresses, excludes fixture passwords and verifies rollback survival. A direct-listener case verifies NUL actor storage without changing the original JSON actor. The fixture disables business audit matrices while enabling both global sinks. H2 checks retain ordinary login, MFA, invitation and session behavior. CI selects and requires all seven suites, including a separate PostgreSQL HTTP step; hosted CI success is not claimed.

This covers controlled password/precheck/logout flows. It does not establish every Basic/OIDC/bearer/PAT/MFA/provider path, production collectors, retention, multi-node behavior, all storage outages or all 62 approved events. Existing legacy diagnostics remain separate and are not universally redacted by this patch. [Lifecycle both-sink collection](afta-lifecycle-dual-sink.md) now has its own controlled evidence and extends this HTTP suite with file readback. Other security/platform events and deployment acceptance remain open. **AE-007–AE-009 have bounded both-sink evidence; `FAU_GEN.1.1` remains Partial evidence and no full AFTA requirement is closed.**

Subsequent [HTTP Basic verification](afta-basic-authentication-verification.md) checks actual valid/wrong credentials, JSON/XML responses, exact file/database matching and rollback survival without AE-024 duplicates. This verification-only extension does not close other Basic/provider/session/deployment paths.
