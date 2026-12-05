# Central audit-log access and deletion records

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-004 and AE-005. Required sinks: both logs and audit database. Status: Partial evidence.** This implementation observes operations on the canonical `audit` table through `JdbcAuditRepository`. It adds bounded evidence against the [approved 62-event list](afta-fau-gen-1-1-approved-events.md).

| Approved ID | Implemented trigger | Outcome evidence |
| --- | --- | --- |
| AE-004 | Repository `query` and `count` | Each invocation records SUCCESS with returned/matching rows, or FAILURE without query filters or row contents |
| AE-005 | Repository `delete(Audit)` and bounded `delete(AuditQuery)` | Autocommit or committed deletion records SUCCESS; rollback records ROLLED_BACK with zero committed affected rows; uncertain completion records UNKNOWN |

## Implementation and scope

`JdbcAuditRepository` publishes an immutable `AuditLogOperationEvent` through its owning Spring context. `AuditLogRecordListener` accepts only its own context's event, opts out of async dispatch and writes canonical `SECURITY_AUDIT_RECORD <JSON>` plus a database audit when each global sink is enabled. Repository saves do not publish management events, so the resulting audit writes cannot recursively audit themselves. A query and count are distinct operations, even when a caller uses both for one page.

The payload contains the AE ID, correlation UUID, UTC event timestamp, `AUDIT_DATABASE` target, operation, outcome and bounded row counts. Authenticated native `UserDetails` supplies the actor and optional subject UID, snapshotted before the operation. Missing identity is explicitly marked `UNKNOWN`; no token/name fallback or user lookup is performed. Query filters, audit-record contents, credentials and exception details are excluded.

Log and database payloads are identical. Database records use API scope, SECURITY type, the AE ID as code, record UUID as UID and collector class as klass. Existing `SecurityAuditPersistence` uses `REQUIRES_NEW`. No audit-table migration, public deletion endpoint or authorization change is added. Existing bounded deletion filters, compression and read-integrity guards remain in force.

Deletion records wait for same-datasource Spring transaction completion when an active bound connection has autocommit disabled. A committed deletion reports SUCCESS; rollback reports attempted rows and `affectedRows=0`. UNKNOWN omits a committed affected-row count. An unrelated datasource's outer rollback does not relabel an autocommit deletion as rolled back. The actor is retained even if the caller clears its security context before commit. The event timestamp describes result publication; deferred deletion records are published at completion.

Implementation: [`ffda7a53e0`](https://github.com/PardasHealth/dhis2-core/commit/ffda7a53e0f74652c87152404c9a850d0054df8d).

| Code or check | Evidence |
| --- | --- |
| Operation observation and transaction completion | [JdbcAuditRepository](../../../dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java) |
| Immutable selected metadata | [AuditLogOperationEvent](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/audit/AuditLogOperationEvent.java) |
| Synchronous canonical collector | [AuditLogRecordListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuditLogRecordListener.java) |
| 9 publication/guard/outcome controls | [Publication tests](../../../dhis-2/dhis-support/dhis-support-audit/src/test/java/org/hisp/dhis/audit/AuditLogOperationPublicationTest.java) |
| 6 collector/identity/sink/failure controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/AuditLogRecordTest.java) |
| 11 real PostgreSQL and file-log cases | [Management PostgreSQL tests](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/AuditLogManagementPostgresTest.java) |
| Exact commands, tested source/report/log hashes | [Execution record](../evidence/afta-audit-log-management-2026-12-05.json) |

## Verification

**All 94 targeted tests passed, with zero failures, errors or skips:** 9 operation-publication, 6 collector, 29 integrity-guard and 4 compression unit cases; 11 management, 7 lifecycle and 21 integrity PostgreSQL cases; and 7 authentication HTTP/PostgreSQL cases. Totals describe this execution and overlap earlier runs.

The management suite uses the production repository, real Spring context/transaction proxy, PostgreSQL and the existing audit migration. An actual UTF-8 file appender with immediate flush is read back and compared with persisted canonical payloads. Cases cover query/count, autocommit deletion, bounded deletion preserving unrelated records, commit timing, rollback, unrelated-datasource rollback, rejected broad deletion, read evidence surviving caller rollback, absence of save recursion and synchronous collection with an async multicaster. An unobserved verifier avoids generating evidence about the test assertions themselves.

Existing integrity, compression, lifecycle and authentication tests remain compatible. CI selects and requires the new publication, collector and PostgreSQL suites; static YAML/report-selector checks passed. Hosted CI success is not claimed. These are new feature/compatibility checks, not a claimed failing baseline against the parent where the collector did not exist.

## Deployment and remaining acceptance

Enable `audit.logger=on` and `audit.database=on`, keep `org.hisp.dhis.security.AuditLogRecordListener` at effective INFO and route its records into the required retained collector. Provision the existing audit schema and permissions. Disabling either sink retains existing configuration behavior and does not meet the approved both-sink selection.

The legacy `/api/audits` endpoints read separate audit stores. Their access/deletion, filesystem log access/deletion, direct SQL and operating-system/platform actions remain outside this repository observation. Standalone repositories without a Spring publisher retain their original behavior. Full AE-004/AE-005 acceptance must include every applicable access/deletion path and collected deployment evidence.

Fixed serialization/storage markers expose delivery failures without SQL or record content. A log record can exist when database persistence fails. A postcommit audit-write failure cannot undo the deletion; Spring may report and suppress `afterCompletion` callback errors. No outbox, retry or crash-recovery mechanism is added here. Verify failure/recovery, actual production appenders, retention and durability separately. File readback does not establish fsync, process-crash survival or production collection.

Seven approved IDs now have some bounded both-sink evidence: AE-001/002, AE-004/005 and AE-007/008/009. This is not seven fully accepted events. **Full per-event/provider/deployment acceptance remains open and `FAU_GEN.1.1` remains Partial evidence.**
