# FAU_GEN.1.1 approved auditable-event list

Updated: **9 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`).** The user supplied and approved the following **62 events**, identified as `AE-001` through `AE-062`, and explicitly selected **both logs and the audit database** as the required collection sinks.

This records the approved event selection for the project. A verbatim normative AFTA clause and its document edition have not been supplied; this list is not presented as a quotation from the standard.

The original classifications—**Native capability**, **Configuration required** and **Verification required**—are preserved exactly. They describe the user's starting capability/configuration assessment. They are **not verified implementation status or evidence that an event has reached either sink**. No event is accepted as complete across all applicable provider and deployment paths by the source classification alone.

The [machine-readable CSV](../evidence/afta-auditable-events-2026-12-05.csv) preserves the four supplied columns. [Source provenance and sink selection](../evidence/afta-auditable-events-provenance-2026-12-05.json) record the user decisions and CSV hash. Events containing commas are quoted in the CSV so each row retains four columns.

## Approved events

| ID | Category | Event | User-supplied classification |
| --- | --- | --- | --- |
| AE-001 | Audit management | Audit function startup | Verification required |
| AE-002 | Audit management | Audit function shutdown | Verification required |
| AE-003 | Audit management | Audit configuration modification | Verification required |
| AE-004 | Audit management | Audit log access | Verification required |
| AE-005 | Audit management | Audit log deletion | Verification required |
| AE-006 | Audit management | Audit storage or processing failure | Verification required |
| AE-007 | Authentication and session management | Successful user authentication | Verification required |
| AE-008 | Authentication and session management | Failed user authentication | Verification required |
| AE-009 | Authentication and session management | User logout | Verification required |
| AE-010 | Authentication and session management | Account lockout | Verification required |
| AE-011 | Authentication and session management | Account unlock | Verification required |
| AE-012 | Authentication and session management | Password change or reset | Verification required |
| AE-013 | Authentication and session management | Session expiration or termination | Verification required |
| AE-014 | Authentication and session management | Personal access token creation or revocation | Verification required |
| AE-015 | Authentication and session management | Two-factor authentication changes | Verification required |
| AE-016 | User and access management | User account creation | Native capability |
| AE-017 | User and access management | User account modification | Native capability |
| AE-018 | User and access management | User account deletion | Native capability |
| AE-019 | User and access management | User account enable or disable | Native capability |
| AE-020 | User and access management | User role creation, modification or deletion | Native capability |
| AE-021 | User and access management | User group creation, modification or deletion | Native capability |
| AE-022 | User and access management | User role and group assignment | Native capability |
| AE-023 | User and access management | Sharing and access permission changes | Verification required |
| AE-024 | User and access management | Unauthorized access attempt | Verification required |
| AE-025 | Tracker and patient data | Tracked entity creation | Native capability |
| AE-026 | Tracker and patient data | Tracked entity modification | Native capability |
| AE-027 | Tracker and patient data | Tracked entity deletion | Native capability |
| AE-028 | Tracker and patient data | Tracked entity read | Configuration required |
| AE-029 | Tracker and patient data | Tracked entity search | Configuration required |
| AE-030 | Tracker and patient data | Tracked entity attribute modification | Native capability |
| AE-031 | Tracker and patient data | Program enrollment creation | Native capability |
| AE-032 | Tracker and patient data | Program enrollment modification or deletion | Native capability |
| AE-033 | Tracker and patient data | Program event creation | Native capability |
| AE-034 | Tracker and patient data | Program event modification or deletion | Native capability |
| AE-035 | Tracker and patient data | Emergency access (break the glass) | Native capability |
| AE-036 | Tracker and patient data | Tracked entity ownership transfer | Verification required |
| AE-037 | Tracker and patient data | Patient data export | Verification required |
| AE-038 | Aggregate data management | Aggregate data value creation | Native capability |
| AE-039 | Aggregate data management | Aggregate data value modification | Native capability |
| AE-040 | Aggregate data management | Aggregate data value deletion | Native capability |
| AE-041 | Aggregate data management | Aggregate data access | Configuration required |
| AE-042 | Aggregate data management | Data approval or rejection | Verification required |
| AE-043 | Aggregate data management | Data approval reversal | Verification required |
| AE-044 | Aggregate data management | Bulk data import | Verification required |
| AE-045 | Aggregate data management | Bulk data export | Verification required |
| AE-046 | Metadata management | Data element creation, modification or deletion | Native capability |
| AE-047 | Metadata management | Organisation unit creation, modification or deletion | Native capability |
| AE-048 | Metadata management | Data set creation, modification or deletion | Native capability |
| AE-049 | Metadata management | Program and program stage modification | Native capability |
| AE-050 | Metadata management | Indicator creation, modification or deletion | Native capability |
| AE-051 | Metadata management | Dashboard creation, modification or deletion | Native capability |
| AE-052 | Metadata management | Validation rule modification | Native capability |
| AE-053 | Metadata management | Metadata import or export | Verification required |
| AE-054 | System and security administration | System security settings modification | Verification required |
| AE-055 | System and security administration | Scheduled job configuration changes | Native capability |
| AE-056 | System and security administration | Scheduled job execution or failure | Verification required |
| AE-057 | System and security administration | Data synchronization | Verification required |
| AE-058 | System and security administration | Application installation or removal | Verification required |
| AE-059 | System and security administration | Database backup or restoration | Verification required |
| AE-060 | System and security administration | System startup or shutdown | Verification required |
| AE-061 | System and security administration | System time modification | Verification required |
| AE-062 | System and security administration | Security policy violation | Verification required |

## How to read this selection

`1` in **Selected source row: 1 (`FAU_GEN.1.1`)** is the requirement's row in the selected AFTA checklist. `AE-001` through `AE-062` are project event IDs within that requirement; they are not additional AFTA clauses. Use the event ID to follow implementation evidence and remaining gaps in the table below. The supplied `Status` column remains the original assessment, while the evidence table describes what has actually been checked.

## Required collection and acceptance

**Every listed event requires a record in both logs and the audit database.** Finding an implementation method, emitting a local log message or generating a broker message alone does not meet that selected collection requirement.

For each event ID, the trace must identify its producer, trigger and relevant configuration, then link execution evidence showing the corresponding collected log record and persisted audit-database record. Entries combining multiple actions need each listed action checked; for example, AE-020 covers role creation, modification and deletion. The supplied classifications must remain separate from the verified result.

The event list does not itself configure sinks. Existing logger levels, appenders, scope/type selection, database settings and external collection must be verified against this requirement. Events outside the application boundary, such as database restoration and operating-system time changes, need the applicable platform producer and collection evidence.

## Current bounded evidence against this selection

Latest recorded work (14 December 2026): **37 of the 62 event IDs have some bounded both-sink evidence**. This includes the explicit manager subset of AE-036; it does not establish full acceptance of those events or their composite actions.

| Event IDs | Current bounded evidence | Remaining both-sink acceptance |
| --- | --- | --- |
| AE-001, AE-002 | [Synchronous canonical lifecycle collection](afta-lifecycle-dual-sink.md) has real Spring/PostgreSQL and log-file readback evidence, including restart, hierarchy, rollback and async dispatch. | Verify actual audit-facility boundaries/availability, normal/abnormal deployment lifecycle and durable collectors. These context outcomes do not prove completed shutdown or crash survival. |
| AE-003 | [Configuration-source review](afta-audit-consumer-failure-diagnostics.md#related-ae-003-configuration-review) identifies file/environment initialization and cached reader paths. [Detailed modification-boundary review](afta-audit-configuration-change-review.md) separates requested, loaded and effective settings, mutable internal properties, sink disablement, integrity and log routing without claiming modification-event acceptance. | Modification-event production, actor/outcome attribution and both-sink collection remain unverified; startup reads do not prove changes are audited. |
| AE-004, AE-005 | [Central audit-table management records](afta-audit-log-management.md) have real PostgreSQL/file-log evidence for access, bounded deletion, commit/rollback and synchronous collection without recursion. | Verify legacy audit-store/endpoints, filesystem logs, direct SQL and production collection/failure recovery. Repository evidence does not establish all access/deletion paths. |
| AE-006 | [Sanitized processing-failure diagnostics](afta-audit-consumer-failure-diagnostics.md) add privacy and real PostgreSQL/JMS recovery checks. [Payload failures](afta-audit-payload-failure.md), [delivery failures](afta-audit-destination-failure.md) and [buffer retry](afta-audit-buffer-capacity.md) have separate bounded tests. | Verify the selected storage/processing failure cases, collected failure records and database recording/recovery behavior. Existing error markers do not prove both sinks. |
| AE-007, AE-008 | [Synchronous queued-executor collection](afta-authentication-synchronous-collection.md) now has immediate unit/PostgreSQL/file readback checks. [Canonical both-sink records](afta-authentication-dual-sink.md) have controlled password/precheck HTTP and real PostgreSQL evidence, plus mapping/failure controls. [HTTP Basic verification](afta-basic-authentication-verification.md) adds actual valid/wrong credentials, JSON/XML failure responses and file/database/rollback controls without AE-024 duplicates. | Verify remaining providers, production collection, failure/recovery and retention. Controlled password fixtures do not establish every mechanism. |
| AE-009 | [Synchronous collection](afta-authentication-synchronous-collection.md) also verifies logout under a queued executor. [HTTP session logout](afta-authentication-dual-sink.md) has matching canonical log and PostgreSQL records after thread-context clearing. | Verify applicable deployment/provider logout paths, collected production records and failure/recovery. |
| AE-010 | [Local login-counter threshold collection](afta-login-lockout-dual-sink.md) has committed-threshold, concurrency/callback-retry and actual PostgreSQL/file evidence. | Verify other provider/platform lockouts, distributed/expiry behavior, delivery recovery and production collection. Counter-key identity is explicitly unverified; AE-011 unlock coverage remains open. |
| AE-011 | [Observed explicit counter-reset collection](afta-login-unlock-dual-sink.md) uses atomic local/Redis removal and has concurrency, PostgreSQL/file and failure evidence. | Verify passive cache expiry, provider/platform/admin unlocks, delivery recovery, distributed behavior and actual production collection. A counter key remains unverified identity. |
| AE-012 | [Internal restore transaction collection](afta-password-restore-dual-sink.md) has controlled commit/rollback/savepoint PostgreSQL/file evidence and production-Hibernate rollback collection; the earlier outcome safeguard remains in place. | Verify self/admin changes, external realms, remaining rejected/failure paths, native committed flows, actual production collection and recovery. Enclosing transaction completion is bounded evidence. |
| AE-013 | [Session destruction notification collection](afta-session-destruction-dual-sink.md) has native/cleared-context servlet-publisher PostgreSQL/file evidence, privacy controls and cleanup-preserving failure tests. | Verify real container timers, Redis/platform delivery, other session adapters, cause attribution, duplicates and production recovery. Observation does not prove every expiration path or completed remote cleanup. |
| AE-014 | [Token mutation collection](afta-token-mutation-dual-sink.md) has metadata-import/inherited-delete HTTP and direct-service PostgreSQL/file evidence for committed creation and committed/rolled-back deletion. | Verify other mutation paths, denied attempts, production collection/recovery and distributed invalidation. Native requests and enclosing transaction outcomes do not establish all-client revocation. |
| AE-015 | [Two-factor configuration collection](afta-two-factor-mutation-dual-sink.md) has native TOTP enrollment/enablement and self/privileged-reset PostgreSQL/file evidence, plus controlled email/guard/failure tests. | Verify real email/HTTP paths, direct and external-provider changes, production recovery and downstream invalidation. Staged object state and enclosing transaction outcomes are not transport or all-path acceptance. |
| AE-016, AE-018 | [HTTP replication verification](afta-http-replication-verification.md) adds creation commit/rollback and five rejected-request controls. [SQL replication creation](afta-account-sql-copy-dual-sink.md) adds native store/service commit/rollback, zero-row and repeated-save controls with matching file/database records for AE-016. [User-account lifecycle collection](afta-user-account-lifecycle-dual-sink.md) has metadata-import/inherited-delete HTTP and direct-service PostgreSQL/file evidence for committed creation and committed/rolled-back deletion without credentials/profile serialization. | Verify group-bearing, post-write partial-failure/concurrent replication and other creation/deletion paths, denial-event collection, production recovery and distributed invalidation. See subsequent AE-017 evidence for account modifications; enable/disable, roles/groups/assignments/sharing require separate acceptance. |
| AE-017 | [User-account modification collection](afta-user-account-modification-dual-sink.md) covers native HTTP/service/detached-merge/internal updates with commit/rollback, matching file/database records and private-value exclusions. | Verify SQL/bulk/external paths and production recovery. Request/transaction observation is not a field delta or separate enable/disable, role/group or sharing-event acceptance. |
| AE-020, AE-021 | [Role/group mutation collection](afta-role-group-mutation-dual-sink.md) has native HTTP/service CRUD commit/rollback and file/database readback, plus store/collector and account compatibility controls. | Verify SQL/bulk/external and collection-only paths, downstream invalidation and production recovery. Explicit assignments and sharing remain separate event semantics. |
| AE-019 | [Disabled-flag completion collection](afta-account-status-completion-dual-sink.md) has native enable/disable HTTP/update/merge/internal commit/rollback, selected Hibernate snapshots and matching file/database records. | Verify SQL/bulk/external paths, missing/pre-flush evidence, production recovery and downstream state. Failure callbacks remain nonconfirmed, not inferred rollback. |
| AE-022 | [HTTP replication verification](afta-http-replication-verification.md) adds role-copy commit/rollback and five rejected-request controls. [SQL role copying](afta-role-membership-copy-dual-sink.md) has inserted-row store/replication commit/rollback/no-op and matching file/database records. [Bulk role-membership deletion](afta-bulk-role-membership-dual-sink.md) has exact returned-row store/user-deletion commit/rollback/no-op and matching file/database records. [Bulk group-membership deletion](afta-bulk-group-membership-dual-sink.md) has exact returned-pair store/user-deletion commit/rollback/no-op and matching file/database records. [Initial native user role assignments](afta-initial-role-assignment-dual-sink.md) have HTTP/direct creation commit/rollback and matching file/database records. [Existing role-set delta collection](afta-role-assignment-dual-sink.md) has native HTTP/update/merge/internal add/remove/equal-size replacement commit/rollback and matching file/database records. [SQL group-membership subset](afta-group-membership-dual-sink.md) has positive pair-change service/store commit/rollback and no-op controls with matching file/database records. | Verify group-bearing/post-write partial-failure/concurrent role copies, denial-event collection, other initial/import paths, role collection recreation/removal, role-object/group-object deletion, group ORM and other SQL/external paths, production recovery and distributed cache visibility. This is not all assignment semantics. |
| AE-054 | [Five-key actual-row deletion collection](afta-security-setting-deletes-dual-sink.md) adds service/empty-value PUT/single-key and bulk HTTP commit/rollback, mixed/absent/repeated-key controls and mapped H2 compatibility. [Five-key security setting PUT collection](afta-security-setting-writes-dual-sink.md) has native service/single-key/bulk HTTP commit/rollback, repeated/mixed-map and rejected-request controls with matching file/database records. | Verify other/credential settings, direct/external SQL, attribution, effective policy restoration/cache/cluster behavior and production recovery. This is not audit file/environment configuration modification (AE-003). |
| AE-055 | [Job configuration entity/metadata CRUD requests](afta-job-configuration-dual-sink.md) have native disabled-job service/HTTP create/update/delete commit/rollback and matching file/database records, plus store/collector and role/group compatibility controls. | Verify stateless SQL, schedule/queue/default/other configuration paths, provider/denied/partial-failure attribution, cache/cluster and production recovery. Execution/failure remains separate AE-056 work. |
| AE-056 | [Native exception/controlled cancellation verification](afta-job-exception-cancellation-verification.md) adds FAILED/STOPPED routing and matching canonical start/finish records with fixture privacy controls. [Exact committed finish collection](afta-job-finish-dual-sink.md) has native requested/returned status, cancellation-flag override, enclosing commit/rollback, no-op and actual-runner success/reported-failure file/database evidence. [Accepted starts](afta-job-start-dual-sink.md) remain separately scoped. | Verify active/concurrent cancellation, exception/denied/abnormal/queue/timer and other job paths, attribution, collection failures, cluster behavior and production recovery. |
| AE-023 | [Supported ORM permission-field requests](afta-sharing-permission-dual-sink.md) have native typed/legacy/direct commit/rollback, exact file/database matching and no-change/rejection controls, following typed/legacy candidate guards. [Cascade grant-family mutation fix](afta-cascade-grant-merge.md) adds eight unit checks without new sink acceptance. [Native Visualization cascade](afta-cascade-permission-verification.md) adds apply/dry-run/no-op and commit/rollback SQL/file/database checks. [Mixed-target limited-user verification](afta-cascade-mixed-permission-verification.md) adds atomic denial and best-effort completion checks. [HTTP bulk UserGroup verification](afta-bulk-sharing-permission-verification.md) adds valid/mixed-ID atomic/best-effort/VALIDATE outcome checks. [Delete-hook boundary fix](afta-delete-hook-boundary.md) adds native veto/accepted outcome checks without SQL sink acceptance. [SQL exact-row preparation](afta-sharing-sql-affected-rows.md) returns changed UIDs but adds no per-row collection. [Manager SQL cleanup collection](afta-sharing-sql-removal-dual-sink.md) adds distinct-scope returned-target records with native both-sink and SQL/HTTP controls. Only safe flags/counts and context are retained. | Verify other entity/broader bulk and cascade/low-level SQL/initial/unsupported paths, per-statement/effective authorization, attribution, collection failures, cache/cluster and production recovery. |
| AE-024 | [Bounded MVC application/Spring denials](afta-mvc-access-denial-dual-sink.md) have fixed-kind/native-UID observations, synchronous matching file/database records, native limited-user denied/allowed commit/rollback checks and unchanged SQL state. [Sharing manage E3014](afta-sharing-manage-denial-dual-sink.md) adds separate core report observations with actor/evaluation identities and direct-service file/database/rollback/unchanged-state checks. [Cascade E3001](afta-cascade-report-denial-dual-sink.md) adds native mixed-target denial/allowed records with atomic/best-effort and transaction controls. [HTTP routing](afta-http-denial-routing-verification.md) verifies typed-precheck MVC rejection and persisted-Dashboard E3001 reports without duplicate observations, with atomic/best-effort transaction and SQL controls. [Main filter/CSRF collection](afta-filter-denial-dual-sink.md) adds real enabled cookie/header rejection and sink/state/transaction checks while retaining default-disabled behavior. [Entry-point source review](afta-authentication-entry-point-review.md) separates the main 401/redirect path from Basic, JWT/PAT and authorization-server producers; its source review adds no execution acceptance. [Subsequent main entry-point collection](afta-authentication-entry-point-dual-sink.md) adds real protected/public 401/redirect and file/database/transaction checks, with independent producers still open. | Verify other report/routes and cascade graph paths, other filters/chains, entry-point/method/session/CSRF variants, anonymous/other providers, resource attribution, deduplication, deployed contexts, failure/recovery and production acceptance. |
| AE-035 | [Emergency ownership grant](afta-emergency-2026-12-14.md) has matching PostgreSQL and log-file readback on commit and rollback. Deployed coverage remains open. | Partial |
| AE-036 | [Source review](afta-tracker-ownership-transfer-review.md) maps manager/history and other writers. [Immutable producer foundation](afta-tracker-ownership-transfer-producer.md) precedes [canonical both-sink collection](afta-tracker-ownership-transfer-dual-sink.md), which adds matching real file/database records and owner/history SQL controls across enclosing completion. | Verify HTTP, broader writer/create-or-update/import/SQL paths, duplicate collection, concurrent transfers, native read-only/savepoint/recovery, effective cache/cluster access changes and deployment acceptance. |
| AE-027–029 | [Service calls](afta-tracker-2026-12-14.md) match log and PostgreSQL for deletion requests, reads and empty searches. | Confirm actual caller paths and deletion outcome. |
| AE-025–027, AE-030–034 | [Tracker writes](afta-flush-2026-12-14.md) check both sinks after commit, including a real tracked entity import. | Exercise remaining operation paths with actual mutations. |
| AE-040–043 | [Aggregate actions](afta-aggregate-2026-12-14.md) capture matching log and mock persistence calls. | Verify actual SQL paths, durable storage and rejection semantics. |
| AE-037 | [CSV export](afta-export-2026-12-14.md) captures server writer returns. | Verify live downloads, PostgreSQL and other formats. |
| AE-044–045 | [Local evidence](afta-bulk-2026-12-14.md) Import summary and writer completion with log and mock persistence. | Verify live delivery, other formats and parser failures. |
| AE-046–052 | [Local evidence](afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. | Verify live transactions, non-ORM paths and database delivery. |
| AE-053 | [Local evidence](afta-transfer-2026-12-14.md) Import reports and successful JSON output in log and mock persistence tests. | Verify live imports, other export formats and durable storage. |
| AE-057, AE-058, AE-060 | [Local evidence](afta-operations-2026-12-14.md) App status, synchronization reports and owning root context notifications. | Confirm production boundaries and native paired persistence. |
| AE-062 | [Local evidence](afta-policy-2026-12-14.md) Password policy rejection with log and mock persistence. | Verify other policy controls and native storage. |
| Remaining IDs | The [generation survey](afta-audit-generation-survey.md) identifies general CRUD, route and configuration paths. The original source labels are retained above. | Map and execute each specific event, its composite actions where applicable, configuration and both-sink evidence. No per-event both-sink acceptance has been established here. |

Implementation fixes remain linked from the [code traceability guide](afta-code-traceability.md) and [row-by-row register](afta-requirement-traceability.md). The [progress snapshot](afta-remediation-progress.md#current-progress-snapshot) reports implementation activity separately from requirement acceptance. This scope/collection decision adds no implementation commit and does not change the AFTA status counts.

**FAU_GEN.1.1 remains Partial evidence.** The event-list selection is now recorded; verification and remediation against all 62 events and both required sinks remain active work.

## AE-014 initial implementation review — 5 December 2026

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-014.** Reviewed code: `6f7fefd115fdc0b42bef41eac7862f33e1bd44d1`. This initial source review preceded the [subsequent implementation and tests](afta-token-mutation-dual-sink.md). The review itself is not execution evidence.

Personal access token creation in [ApiTokenController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/ApiTokenController.java) calls metadata import with `ImportStrategy.CREATE`. The controller inherits deletion from [AbstractCrudController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java). Separately, [ApiTokenServiceImpl](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/apikey/ApiTokenServiceImpl.java) delegates save/delete to the token store. Instrumenting only that service would therefore leave the controller creation path uncovered.

[HibernateApiTokenStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/apikey/HibernateApiTokenStore.java) currently inherits save/delete behavior from [HibernateIdentifiableObjectStore](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java). Its save overloads delegate to `save(object, userDetails, clearSharing)`, which uses Hibernate `saveOrUpdate`; a store-level observer must distinguish creation from an existing-object save rather than label every call as creation. Existing generic diagnostics alone do not demonstrate the selected event in both required sinks.

Remaining acceptance work:

- Exercise HTTP metadata-import creation and inherited deletion, plus direct service entry points; establish which generic audit records already reach both sinks before adding duplicate producers.
- Correlate safe event metadata in the collected log and audit database. Exclude plaintext bearer tokens, stored token keys, token codes and token-object serialization.
- Verify committed creation/revocation, denied operations, rollback and collection failure. A return from a Hibernate save/delete call is not proof of transaction commit.
- Check repeated save calls, transaction savepoints and duplicate delivery so outcome labels do not imply an unobserved successful mutation.

The original AE-014 source label remains **Verification required**; subsequent bounded evidence is recorded above. The requirement remains **Partial evidence**; implementation counts and progress charts are unchanged by this review.
