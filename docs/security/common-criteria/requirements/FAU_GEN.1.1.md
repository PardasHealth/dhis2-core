# FAU_GEN.1.1 — Audit events

Selected row 1. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

AuditManager.send and authentication event listeners generate selected audit/log events. Authentication log generation now tolerates missing/non-HTTP details and retains available fields independently of outcome. API-token invalid/expired/constraint failures now emit mapped application events with servlet connection details and an already resolved owner name when available; resolver failures clear prior context. Failure events exclude token secrets and do not increment password counters. Rejected MFA proofs now have an explicit failure-event mapping; configured account lockout counts these failures. Successful email challenge issuance remains excluded from credential-failure events. Audit object serialization failure now aborts direct/buffered publication rather than returning a null payload. A fixed error marker excludes serializer exception details; actual audit coverage and whole-application fault policy remain open. A 5 December source survey records separate authentication and object-audit paths and remaining event/lifecycle acceptance. Scope configuration keys now use Locale.ROOT: explicit audit.api selections and invalid-value rejection no longer depend on the JVM locale. Real-matrix/manager checks verify selected publication and unselected filtering; the matrix does not create missing event instrumentation. Audit-context lifecycle now emits local INFO START/STOP records for own-context refresh/start/stop/close transitions with system actor, event timestamp, boundary and per-context correlation. Parent/child notifications and duplicate transitions are isolated; close records STOP_REQUESTED before bean destruction, not completed shutdown. Failed startup does not claim ready. These logs are independent of business-data sink settings and do not establish durable collection or full audit-facility availability. Switch-user audit generation now tolerates absent target details instead of throwing before both existing records. Available actor/address fields and Unicode/field escaping remain available; the missing target is represented by an empty existing field rather than an invented account identity. Direct and actual Spring event-dispatch tests verify the boundary. The user-approved 62-event list AE-001–AE-062 and the explicit requirement for both logs and audit-database collection were received on 5 December 2026 and are preserved in afta-fau-gen-1-1-approved-events.md and the source CSV. Supplied capability/configuration labels are not verified acceptance results. AE-007/AE-008/AE-009 now have canonical correlated JSON log/audit-database records gated by existing sink settings. Independent transactions retain security records across operation rollback. Unknown-user and external-only JSON-login prechecks now publish failure events before manager admission; manager failures are not republished. Real HTTP/PostgreSQL checks compare identical log and persisted payloads for controlled password/logout paths. Other providers and deployed both-sink collection remain unverified. AE-001/AE-002 now have a typed own-context lifecycle signal and service-layer canonical collection to logs and the audit database. Producer and collector reject async deferral so records complete before lifecycle teardown. Real Spring/PostgreSQL and log-file readback tests verify boundaries, correlation, restart/child isolation, rollback survival and visible rejected writes. Records retain context readiness/stop-request semantics; full facility availability and crash/deployment acceptance remain open. AE-004/AE-005 now have central canonical audit-table query/count/delete operation events and correlated logs/database records. Real PostgreSQL and log-file readback verify commit, rollback, bounded deletion, independent persistence, actor snapshots and synchronous collection without recursive writes. Legacy audit stores/endpoints, filesystem logs, direct SQL and production acceptance remain open. AE-006 generic consumer processing/storage failures now emit a fixed scope-only failure marker and propagate a fresh exception without SQL/private causes. Privacy regressions and real PostgreSQL/JMS redelivery, recovery and dead-letter replay pass. This does not persist the failure event in both sinks; AE-003 configuration readers do not establish modification-event coverage. AE-007/AE-008/AE-009 canonical collection now rejects async deferral. Queued-executor unit and real PostgreSQL/file tests verify collection before publication returns, plus visible storage failure under the default multicaster error policy. Custom error handlers, production collection and remaining providers remain open. AE-010 now has one local login-counter threshold signal after a committed atomic update and canonical logs/database collection. Concurrent and retried-callback controls plus actual PostgreSQL/file readback verify the bounded path. The counter key is explicitly unverified identity; storage failure leaves the counter committed and no retry is added. Provider/platform lockouts, distributed/expiry behavior, unlock records and production acceptance remain open. AE-011 now has an observed successful-login counter reset: local/Redis atomic remove-and-return prevents raced or absent-default unlock claims, and one own-context transition reaches canonical logs/database collection. Concurrent resets, callback/reset conflicts and PostgreSQL/file readback pass. Passive expiry, other unlock paths and delivery failure/recovery remain open; the counter key is explicitly unverified identity. AE-012 review found an outcome prerequisite: an empty internal-password restore could return success and consume a valid proof while leaving the password unchanged. The service now rejects that no-op before proof consumption; recovery/invitation PostgreSQL readback and positive controls pass. This adds no AE-012 audit producer or both-sink evidence; commit-aware collection and other password-change paths remain open. AE-012 internal recovery/invitation restores now stage safe target metadata and collect canonical records after enclosing transaction completion. Unit, controlled SQL-target PostgreSQL/file and production-Hibernate rollback checks distinguish committed, rolled-back, unverified/read-only and observed savepoint rollback outcomes without credentials/proofs/hashes. Other password-change paths, native committed-flow acceptance and deployment/failure recovery remain open. AE-013 now has a synchronous web-config observer for existing Spring session-destruction notifications and canonical logs/database collection. Native authenticated UID snapshots are retained when available without reading bearer session IDs or credentials; cleared/unknown contexts remain unresolved. Observer failure reports fixed markers and preserves registry cleanup. Actual idle timers, Redis/platform delivery, cause attribution, production collection and recovery remain open. AE-014 now has separate safe metadata-only token-store and metadata-import new-entity-save/delete-request events and synchronous completion collection in logs and audit database. Native HTTP metadata-import/inherited-delete and direct-service PostgreSQL/file fixtures cover committed creation and committed/rolled-back deletion; repeated assigned-ID saves are not extra creations. Production recovery, other mutation paths and complete event acceptance remain open. AE-015 now has metadata-only two-factor service snapshots for enrollment, enablement, self-disable and privileged reset, with synchronous transaction-outcome collection in both sinks. Native PostgreSQL/file tests cover committed TOTP enrollment/enablement and committed/rolled-back self/privileged resets. Email delivery and immediate persistence failure are producer controls with mocks; snapshots do not assert transport success or every MFA path. Production collection/recovery and full acceptance remain open. AE-016/AE-018 now have safe user-store and metadata-import lifecycle snapshots and synchronous transaction-outcome collection in both sinks. Native HTTP and direct-service PostgreSQL/file cases cover committed creation and committed/rolled-back deletion without password/hash, MFA secret or profile serialization. Existing assigned-ID saves are not extra creations. Account updates, roles/groups/sharing, other paths and production recovery remain open. AE-017 now has safe update/merge, internal no-ACL and metadata-import request snapshots, collected with transaction outcomes in both sinks. Native HTTP/service/detached-merge/internal update commit/rollback cases match log files and audit rows while excluding private profile values. Other metadata is not classified as an account update; token metadata updates remain outside creation/revocation events. Bulk/SQL/external paths, separate AE-019 transitions and production recovery remain open. AE-020/AE-021 now have safe role/group kind/UID request snapshots from store and metadata-import CRUD paths, collected with transaction outcomes in both sinks. Native HTTP/service PostgreSQL/file cases cover committed creation and committed/rolled-back modification/deletion without names, authorities or member serialization. Account compatibility remains passing. Assignment/sharing semantics, SQL/bulk/external paths and production recovery remain open. AE-019 now observes disabled-flag changes from explicit Hibernate dirty-property and old/new Boolean snapshots. Success and nonconfirmed-completion callbacks produce safe both-sink records without profile serialization. Native enable/disable HTTP/update/merge/internal cases cover committed and explicitly rolled-back flushed actions; SQL independently checks persisted flags. Missing snapshots, SQL/bulk/external paths, pre-flush failures and production recovery remain open. AE-022 now has bounded group-membership SQL add/remove evidence: positive affected-row counts stage safe user/group/caller UID snapshots before cache/timestamp work, with both-sink transaction-completion records. Native service/store commit/rollback and duplicate/no-op controls pass. Role assignments, ORM/bulk/cascade paths, production recovery and distributed cache visibility remain open. AE-022 also has bounded existing role-set delta collection: safe owner/caller and added/removed role UIDs captured before collection snapshot replacement, with canonical completion records in both sinks. Native HTTP/update/detached-merge/internal add/remove/equal-size replacement commit/rollback and no-op flush controls pass. Initial assignment, collection recreation/removal, owner deletion, bulk/external paths and production recovery remain open. AE-022 also has bounded initial native user role-set collection: PRE_INSERT copies only user/caller and role UIDs from insert action state, explicitly scoped separately from existing collection deltas. Native HTTP/direct creation commit/rollback and repeated-save controls pass with matching log/database records and independent SQL. Collection recreation/removal, owner deletion, other initial/import paths, group ORM, bulk/external paths and production recovery remain open. AE-022 also has bounded exact bulk user-group deletion collection: removeAllMemberships retains its target predicate and returns deleted pair identities atomically using PostgreSQL DELETE RETURNING or H2 OLD TABLE, staging one UID/row-count event per returned pair with explicitly absent caller attribution. Native store/user-deletion commit/rollback/no-op checks match SQL, logs and audit database; H2 SQL compatibility passes. Role deletion/copying, group ORM/other SQL/external paths, batch recovery and distributed cache behavior remain open. AE-022 also has bounded exact bulk user-role deletion collection: removeAllMemberships returns deleted pair identities atomically using PostgreSQL DELETE RETURNING or H2 OLD TABLE, staging one explicitly SQL-scoped event per returned row with positive count and absent caller attribution. Missing role UID lookups remain explicit rather than losing the observed deletion. Native store/user-deletion commit/rollback/no-op checks match SQL, logs and audit database; H2 compatibility passes. Role copying, role/group-object deletion, collection lifecycle/other SQL/external paths, batch recovery and distributed cache behavior remain open. AE-022 also has bounded SQL role-copy collection: copyRoleMemberships retains its insert/duplicate guard and returns only inserted rows using PostgreSQL INSERT RETURNING or H2 FINAL TABLE, staging positive-row events with separate source/target UIDs, explicit SQL-copy scope and unresolved lookup/caller labels. Native direct-store/replication commit/rollback/no-op checks match SQL, logs and audit database; H2 compatibility passes. HTTP/rejected/concurrent copies, collection/object lifecycle, other SQL/external paths and production recovery remain open. Raw-SQL replication account creation remains separate unverified AE-016 work. AE-016 now also has bounded raw-SQL replication account-creation collection: insertUserCopy stages safe source/new-target/acting-user UID arguments and positive SQL row counts, with explicit SQL_COPY_INSERT_RESULT scope and canonical completion in both sinks. Native store/replication commit/rollback, missing-source zero-row and repeated-save controls pass with SQL/file/database readback. This supersedes the earlier unverified SQL-copy creation gap for these paths only; HTTP/denied/partial-failure/concurrent replication, ancillary actions, other creation paths and production recovery remain open. HTTP replication verification now adds native security-chain commit/rollback evidence for the existing AE-016 account and AE-022 role-copy producers, with SQL and exact file/database readback. Missing username/password, duplicate username, weak password and missing-authority requests create no target or SQL-copy mutation records; this is not denial-event acceptance. Verification-only work changes no production behavior or implementation count. Group-bearing/partial-failure/concurrent replication, deployment recovery and other paths remain open. AE-054 now has bounded allowlisted security-setting PUT/upsert collection: five fixed keys stage only key/positive SQL row-count events, with native UID attribution captured before completion and canonical records in both sinks. Native service/single-key HTTP/bulk HTTP commit/rollback, repeated-write/mixed-map and rejected-request controls match SQL and actual file/database output. These are write observations, not before/after value deltas or effective-policy claims. Deletion, other/credential settings, audit file/environment configuration, cache coherence/cluster propagation and production recovery remain open. AE-054 now also has bounded security setting deletion collection: the existing five-key allowlist receives only actual returned deleted names from PostgreSQL DELETE RETURNING or H2 OLD TABLE, while the store preserves the total deletion count including excluded rows. DELETE has its own SQL result scope and key/count/native UID/completion metadata without values. Native service delete/empty-value PUT/single-key and bulk HTTP commit/rollback, mixed/absent/repeated-key controls and real mapped H2 compatibility pass. Other settings, external/audit file configuration, effective policy/cache/cluster behavior and production recovery remain open. AE-055 now has bounded job configuration entity/metadata CRUD collection: inherited store and separate direct-Hibernate bundle hooks capture only job/caller UIDs and operation, with explicit accepted-request scope and canonical completion in both sinks. Native disabled-job service/HTTP creation/update/deletion commit/rollback and independent SQL/file/database checks pass; role/group dispatch compatibility remains passing. This is not a parameter/field delta, scheduler execution or AE-056 acceptance. Stateless SQL/schedule/queue/other configuration paths, attribution and production recovery remain open. AE-056 source review and nine actual-runner/mocked-collaborator unit cases now distinguish successful, reported-failure, exception, cancellation and aborted routing, including final finish attempts. These verification-only cases establish neither native SQL outcomes nor log/database collection; safe transition production and both-sink acceptance remain open. No implementation activity or acceptance count increases. AE-056 now has UID-only canonical START_ACCEPTED records after successful store-owned start commit, with immediate PostgreSQL/file readback, enclosing commit/rollback independence and repeated-admission controls. This proves accepted start observation, not job-body execution or completion/failure. Runtime collection failures preserve the accepted result and emit a fixed diagnostic; delivery/recovery and finish/cancellation acceptance remain open. Actual-runner AE-056 verification now adds four successful/reported-failure TEST-job commit/rollback cases with independent COMPLETED/FAILED execution status, rescheduled state and exact start record file/database matching. The audit record remains START_ACCEPTED; SQL finish status alone does not establish finish/failure collection. This verification-only follow-up changes no implementation or acceptance counts. AE-056 now adds exact returned finish status from the store-owned SQL transaction, with safe requested/database enums and immediate canonical collection. PostgreSQL cancellation overrides/no-op/enclosing outcomes and actual runner success/reported-failure have matching finish file/database records; real H2 SQL and start/runner compatibility also pass. Runtime collection failures preserve committed finish results; production recovery, concurrent/abnormal/other paths and full requirement acceptance remain open. AE-056 native exception and controlled cancellation verification now adds four enclosing commit/rollback cases: actual exception routing yields FAILED, while real cancellation flag/application polling yields STOPPED, with matching start/finish file/database records and private-marker exclusions. Notifications and the controlled cancellation resolver are mocked; background/concurrent/other paths and production recovery remain open. This verification-only work changes no implementation or acceptance counts. AE-023 preparation now fixes typed sharing validation so errors return before entity mutation/updateNoAcl. Eight of eleven new unit controls failed against the earlier source; all now pass. Native rejected service/HTTP requests deliberately commit without changing sharing JSON or adding generic group mutation records; denied direct service and valid commit/rollback controls also pass, with existing H2 compatibility. This adds no AE-023 producer or both-sink acceptance; legacy/bulk/cascade/SQL, safe delta production and deployment acceptance remain open. AE-023 legacy sharing preparation now prevents public/grant mutations before full mask validation. Native baseline reproduced four persisted JSON changes after HTTP 409; final POST/PUT rejection cases preserve memory and committed JSON while valid requests retain legacy data-mask normalization and commit/rollback behavior. No explicit AE-023 producer or new both-sink acceptance is added; other write paths, safe delta production and deployment acceptance remain open. AE-023 now has immutable permission-field update requests from supported Hibernate old/new Sharing values, with component flags/counts and separate enclosing completion in both sinks. Native UserGroup typed HTTP, legacy POST and direct service commit/rollback have exact file/database JSON and SQL-state checks, including automatic commit flush and request-scoped OSIV caller capture; delayed ambient HTTP flush is explicitly unresolved; name-only/display-name/no-op and rejection controls add no projected permission record. No object/raw sharing or grant list is retained. Other entity/bulk/cascade/SQL/initial/unsupported paths, effective authorization, attribution and production recovery remain open. AE-023 cascade preparation fixes a short-circuit merge that omitted group grants when user grants changed in the same target. One of eight unit cases failed against the earlier source; all pass after independent merges. Actual cascade persistence and both-sink acceptance remain open; event and requirement acceptance counts do not increase. AE-023 native Visualization cascade verification now covers apply, dry-run and no-op crossed with enclosing commit/rollback. Actual in-place dirty checking produces matching file/database permission projections for both changed grant families, and independent JSONB readback confirms committed or restored state; controls produce no added projected record. The source Dashboard is in memory. Other targets/multi-target/HTTP/bulk/failure/recovery paths remain open; verification does not increase implementation or event-ID counts. AE-023 mixed-target cascade verification now checks two persisted Visualizations under a real limited caller, explicitly allowed for one target and denied for the other. Four atomic/best-effort by commit/rollback cases confirm no target changes or AE-023 projections on atomic denial, only the allowed-target projection in best-effort, matching file/database JSON and independent SQL state. The denied target stays unchanged. This is not AE-024 generation acceptance; other paths remain open and verification does not increase implementation/event-ID counts. AE-023 bulk UserGroup sharing verification adds eight actual HTTP PATCH/metadata-import cases: valid, mixed missing-ID atomic/best-effort and VALIDATE crossed with enclosing commit/rollback. Valid and best-effort imports have matching file/database permission projections and independent SQL state; mixed best-effort can import the valid target despite HTTP 409. Atomic patch rejection and VALIDATE do not change sharing or add a permission projection. Other types/targets/failures and production acceptance remain open; verification does not increase implementation/event-ID counts. AE-023 delete preparation now guards post-delete hooks with a present, positive, error-free target-type deletion report. Native baseline confirmed a configured group surviving HTTP 409 while its sharing grant was removed after commit. Four native veto/accepted by commit/rollback cases now pass, with existing H2 delete compatibility. Successful raw SQL cleanup remains outside ORM permission observation; no new sink acceptance or event-ID count is claimed. AE-023 raw-SQL preparation now has an additive returning store operation with bound group values, existing-grant predicate and exact UPDATE RETURNING UIDs; the void API delegates. Six native present/absent/quoted-value commit/rollback cases verify exact returned targets, repeat no-op and unaffected/preserved SQL state. The manager still discards returned IDs through the void API, so no per-row event or new both-sink acceptance is claimed. AE-023 manager SQL cleanup now publishes immutable returned-target events with schema class and frozen native caller UID, excluding removed recipient identifiers. Existing collector distinguishes SQL_GROUP_GRANT_REMOVAL / SQL_UPDATE_RETURNED_UID and one removed grant from ORM snapshot projections, with enclosing completion in both sinks. Native UserGroup/Visualization, repeat no-op, unaffected and commit/rollback cases match actual file/database JSON and SQL readback; HTTP accepted/vetoed deletion cases now verify presence/absence. Direct low-level store calls and broader schema/provider/recovery paths remain open; event-ID and full-requirement acceptance counts do not increase. AE-024 now has bounded MVC ForbiddenException and Spring AccessDeniedException observations. Safe events retain fixed denial kind/native UID without request or exception content; owning-context synchronous collector records DENIED independently of enclosing mutation outcome in both sinks. Native limited-user application and authority-interceptor denials have matching UTF-8 file/database JSON before completion and survive enclosing commit/rollback, with unchanged SQL state and allowed-read controls. This raises bounded event IDs to 25; report/filter/provider/resource attribution, recovery and full acceptance remain open. AE-024 sharing manage E3014 reports now publish safe fixed-kind/native-actor/evaluated-UID observations without request/target/report data. A core owning-context collector records DENIED synchronously in both sinks independently of request completion. Two native direct-service UserGroup commit/rollback cases match file/database JSON before completion and after rollback while memory/SQL sharing and accepted-mutation counts stay unchanged; twelve typed-sharing mask-error controls add no denial record. E3001/HTTP/provider/resource/recovery acceptance remains open and bounded IDs stay 25. AE-024 cascade E3001 now reuses safe report-denial staging with fixed enum-to-error-code mapping, native actor/evaluated identities and no parameters/target data. Four real mixed-Visualization atomic/best-effort commit/rollback cases match immediate file/database DENIED observations that survive rollback, separately from permitted AE-023 target changes and SQL state. Six allowed apply/dry-run/no-op controls add no denial record. HTTP/graph/provider/resource/recovery acceptance remains open and bounded IDs stay 25. HTTP denial routing verification now adds six native limited-user cases. Typed sharing rejects at the canUpdate precheck under stable default ACL, producing one MVC denial and no E3014 report duplicate. Persisted-Dashboard mixed cascade returns HTTP 200 with E3001 report and one core denial, no MVC duplicate, plus separate AE-023 permitted-target completion and SQL state. Denial identities are captured before cleanup; ambient delayed permission flush is explicitly unresolved. Verification leaves implementation/event-ID counts unchanged; broader acceptance remains open. AE-024 now observes main-chain filter/CSRF access denials through a current-default delegating handler, with fixed missing/invalid/generic kinds and SECURITY_FILTER scope distinct from MVC. Only native actor UID is staged; submitted credentials and token/request/exception contents are excluded. Nine real CSRF-enabled PostgreSQL cases verify cookie/header flow, missing/invalid/anonymous rejection, matching file/database JSON, unchanged denied state and rollback survival, with valid/safe controls; the combined existing 265-case default-disabled fixture remains passing. Entry-point/session/provider/custom-chain/recovery acceptance remains open and bounded IDs stay 25. AE-024 now observes the main exception-handling authentication entry point with fixed AUTHENTICATION_REQUIRED / SECURITY_ENTRY_POINT metadata, preserving JSON 401 and browser login redirects. Six actual-chain PostgreSQL cases cross AJAX/browser/public controls and commit/rollback, verifying immediate matching file/database JSON, unresolved actor and rollback survival without report duplicates; 271 default-disabled and nine CSRF-enabled native cases pass together. Independent Basic, JWT/PAT, authorization-server and other provider/session/deployment acceptance remains open. Bounded IDs stay 25. Eight new actual HTTP Basic PostgreSQL cases verify valid/wrong credential outcomes, JSON/XML failure response and enclosing commit/rollback: exactly one AE-007 or AE-008 record matches real file/database JSON before and after completion, with native success UID versus attempted failure identity and no AE-024 entry-point/report duplicate. All 279 native cases pass; this is verification-only with implementation/event-ID counts unchanged. Broader Basic/provider/session/deployment acceptance remains open. AE-036 explicit manager transfers now publish immutable ID-only observations after normal update return, freezing old owner and native thread actor before mutation without changing previous history attribution. Eleven producer and two existing manager unit cases plus 30 existing native transfer compatibility cases pass. This producer foundation adds no AE-036 collector, canonical sink/completion evidence or new bounded both-sink ID; total stays 25 and broader acceptance remains open. AE-036 explicit manager requests now have synchronous owning-context canonical collection in both independent global sinks, with separate enclosing commit/rollback/unknown/unverified/read-only/savepoint semantics and safe frozen IDs. Six native PostgreSQL cases cross accepted/same-owner/denied requests and commit/rollback, matching actual UTF-8 file/decompressed database JSON and verifying owner/history SQL state with identity frozen before cleanup. All 64 targeted cases pass; 26 approved IDs now retain some bounded both-sink evidence. HTTP, broader writers, duplicates, effective cache/cluster access and production recovery remain open.

## Acceptance and residual risk

Verify and remediate all 62 approved events AE-001–AE-062 against both required sinks (logs and audit database); link producer, configuration, trigger and collected-record evidence per event/action. Verify actual lifecycle, failure/recovery and platform-event paths. Existing local logs and native-capability labels do not establish both-sink completion. See afta-fau-gen-1-1-approved-events.md.

[Local regression evidence](../ci-2026-12-14.md) — AuditLifecycleRecordTest

### FAU_GEN.1.1-AC-001 · HIGH · Implemented

AE-001 Audit function startup. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Synchronous canonical lifecycle collection](../afta-lifecycle-dual-sink.md) has real Spring/PostgreSQL and log-file readback evidence, including restart, hierarchy, rollback and async dispatch.

- **Existing control** — Synchronous audit lifecycle listener and transaction completion records
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for Spring lifecycle callbacks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate retained startup and graceful shutdown logs on the target host.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — AuditLifecycleRecordTest

### FAU_GEN.1.1-AC-002 · HIGH · Implemented

AE-002 Audit function shutdown. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Synchronous canonical lifecycle collection](../afta-lifecycle-dual-sink.md) has real Spring/PostgreSQL and log-file readback evidence, including restart, hierarchy, rollback and async dispatch.

- **Existing control** — Synchronous audit lifecycle listener and transaction completion records
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for Spring lifecycle callbacks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate retained startup and graceful shutdown logs on the target host.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-003 · HIGH · Implemented

AE-003 Audit configuration modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Trusted relay](../FAU_RELAY.md) [Test evidence](../FAU_VERIFICATION.md) [Configuration-source review](../afta-audit-consumer-failure-diagnostics.md#related-ae-003-configuration-review) identifies file/environment initialization and cached reader paths. [Detailed modification-boundary review](../afta-audit-configuration-change-review.md) separates requested, loaded and effective settings, mutable internal properties, sink disablement, integrity and log routing without claiming modification-event acceptance.

Local source and test evidence — [fau-regression-2026-12-16](../evidence/afta-fau-regression-2026-12-16.json), [incidents-2026-12-21](../evidence/afta-incidents-2026-12-21.json)

- **Existing control** — InfrastructureAudit.observePolicy and signed configuration stages.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for observable relay policy reloads.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Bind trusted configuration tools and operator identities.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — AuditLogRecordTest

### FAU_GEN.1.1-AC-004 · HIGH · Implemented

AE-004 Audit log access. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Central audit-table management records](../afta-audit-log-management.md) have real PostgreSQL/file-log evidence for access, bounded deletion, commit/rollback and synchronous collection without recursion.

- **Existing control** — Central audit query, count and bounded deletion listener
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify direct SQL activity outside the repository.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Database audit policy and restricted reviewer and retention grants.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — AuditLogRecordTest

### FAU_GEN.1.1-AC-005 · HIGH · Implemented

AE-005 Audit log deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Deletion checks](../afta-fau-storage-2026-12-16.md) [Central audit-table management records](../afta-audit-log-management.md) have real PostgreSQL/file-log evidence for access, bounded deletion, commit/rollback and synchronous collection without recursion.

Local source and test evidence — [fau-regression-2026-12-16](../evidence/afta-fau-regression-2026-12-16.json)

- **Existing control** — Central audit query, count and bounded deletion listener
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify direct SQL activity outside the repository.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Database audit policy and restricted reviewer and retention grants.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-006 · HIGH · Implemented

AE-006 Audit storage or processing failure. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Storage incidents](../FAU_RELAY.md#ae-006-incident-recovery) [Sanitized processing-failure diagnostics](../afta-audit-consumer-failure-diagnostics.md) add privacy and real PostgreSQL/JMS recovery checks. [Payload failures](../afta-audit-payload-failure.md), [delivery failures](../afta-audit-destination-failure.md) and [buffer retry](../afta-audit-buffer-capacity.md) have separate bounded tests.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [incidents-2026-12-21](../evidence/afta-incidents-2026-12-21.json)

- **Existing control** — AbstractAuditConsumer and SecurityAuditPersistence report through InfrastructureAudit.failureRecord.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Broker redelivery under live outage remains operational.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify the independent destination survives database loss.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — AuthenticationAuditRecordTest, AuthenticationDualAuditTest, AuthenticationSwitchAuditTargetTest

### FAU_GEN.1.1-AC-007 · HIGH · Implemented

AE-007 Successful user authentication. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Synchronous queued-executor collection](../afta-authentication-synchronous-collection.md) now has immediate unit/PostgreSQL/file readback checks. [Canonical both-sink records](../afta-authentication-dual-sink.md) have controlled password/precheck HTTP and real PostgreSQL evidence, plus mapping/failure controls. [HTTP Basic verification](../afta-basic-authentication-verification.md) adds actual valid/wrong credentials, JSON/XML failure responses and file/database/rollback controls without AE-024 duplicates.

- **Existing control** — Synchronous authentication or logout collection with native actor snapshots
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested authentication and logout paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm enabled external identity providers and session adapters.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — AuthenticationAuditRecordTest, AuthenticationDualAuditTest, AuthenticationSwitchAuditTargetTest, AuthenticationPrecheckAuditTest, TwoFactorFailureEventTest

### FAU_GEN.1.1-AC-008 · HIGH · Implemented

AE-008 Failed user authentication. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Synchronous queued-executor collection](../afta-authentication-synchronous-collection.md) now has immediate unit/PostgreSQL/file readback checks. [Canonical both-sink records](../afta-authentication-dual-sink.md) have controlled password/precheck HTTP and real PostgreSQL evidence, plus mapping/failure controls. [HTTP Basic verification](../afta-basic-authentication-verification.md) adds actual valid/wrong credentials, JSON/XML failure responses and file/database/rollback controls without AE-024 duplicates.

- **Existing control** — Synchronous authentication or logout collection with native actor snapshots
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested authentication and logout paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm enabled external identity providers and session adapters.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — AuthenticationDualAuditTest

### FAU_GEN.1.1-AC-009 · HIGH · Implemented

AE-009 User logout. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Synchronous collection](../afta-authentication-synchronous-collection.md) also verifies logout under a queued executor. [HTTP session logout](../afta-authentication-dual-sink.md) has matching canonical log and PostgreSQL records after thread-context clearing.

- **Existing control** — Synchronous authentication or logout collection with native actor snapshots
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested authentication and logout paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm enabled external identity providers and session adapters.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — LoginLockoutAuditTest

### FAU_GEN.1.1-AC-010 · HIGH · Implemented

AE-010 Account lockout. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local login-counter threshold collection](../afta-login-lockout-dual-sink.md) has committed-threshold, concurrency/callback-retry and actual PostgreSQL/file evidence.

- **Existing control** — Threshold transition and atomic counter reset collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested counter transitions.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate deployed counter topology and distributed concurrency.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — LoginLockoutAuditTest

### FAU_GEN.1.1-AC-011 · HIGH · Implemented

AE-011 Account unlock. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Observed explicit counter-reset collection](../afta-login-unlock-dual-sink.md) uses atomic local/Redis removal and has concurrency, PostgreSQL/file and failure evidence.

- **Existing control** — Threshold transition and atomic counter reset collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested counter transitions.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate deployed counter topology and distributed concurrency.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — PasswordRestoreAuditTest

### FAU_GEN.1.1-AC-012 · HIGH · Implemented

AE-012 Password change or reset. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Change routes](../FAU_VERIFICATION.md#password-changes) [Internal restore transaction collection](../afta-password-restore-dual-sink.md) has controlled commit/rollback/savepoint PostgreSQL/file evidence and production-Hibernate rollback collection; the earlier outcome safeguard remains in place.

Local source and test evidence — [password-changes-2026-12-19](../evidence/afta-password-changes-2026-12-19.json)

- **Existing control** — Restore, expired password, self-service and metadata change events
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise both HTTP and metadata producer routes end to end.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm external realm change reporting and log retention.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — SessionDestroyedAuditTest

### FAU_GEN.1.1-AC-013 · HIGH · Implemented

AE-013 Session expiration or termination. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Session destruction notification collection](../afta-session-destruction-dual-sink.md) has native/cleared-context servlet-publisher PostgreSQL/file evidence, privacy controls and cleanup-preserving failure tests.

- **Existing control** — Session destruction listener preserves identity across context cleanup
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for servlet destruction events.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Container idle timers and distributed session event delivery.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — ApiTokenMutationAuditTest

### FAU_GEN.1.1-AC-014 · HIGH · Implemented

AE-014 Personal access token creation or revocation. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Token mutation collection](../afta-token-mutation-dual-sink.md) has metadata-import/inherited-delete HTTP and direct-service PostgreSQL/file evidence for committed creation and committed/rolled-back deletion.

- **Existing control** — Token mutation and second-factor change collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested mutation paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate provisioned token and second-factor providers.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — TwoFactorMutationAuditTest

### FAU_GEN.1.1-AC-015 · HIGH · Implemented

AE-015 Two-factor authentication changes. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Two-factor configuration collection](../afta-two-factor-mutation-dual-sink.md) has native TOTP enrollment/enablement and self/privileged-reset PostgreSQL/file evidence, plus controlled email/guard/failure tests.

- **Existing control** — Token mutation and second-factor change collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested mutation paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate provisioned token and second-factor providers.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — UserAccountMutationAuditTest

### FAU_GEN.1.1-AC-016 · HIGH · Implemented

AE-016 User account creation. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[HTTP replication verification](../afta-http-replication-verification.md) adds creation commit/rollback and five rejected-request controls. [SQL replication creation](../afta-account-sql-copy-dual-sink.md) adds native store/service commit/rollback, zero-row and repeated-save controls with matching file/database records for AE-016. [User-account lifecycle collection](../afta-user-account-lifecycle-dual-sink.md) has metadata-import/inherited-delete HTTP and direct-service PostgreSQL/file evidence for committed creation and committed/rolled-back deletion without credentials/profile serialization.

- **Existing control** — Account lifecycle and disabled-state transaction collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested account and replication paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed account provisioning integrations.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — UserAccountMutationAuditTest

### FAU_GEN.1.1-AC-017 · HIGH · Implemented

AE-017 User account modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[User-account modification collection](../afta-user-account-modification-dual-sink.md) covers native HTTP/service/detached-merge/internal updates with commit/rollback, matching file/database records and private-value exclusions.

- **Existing control** — Account lifecycle and disabled-state transaction collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested account and replication paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed account provisioning integrations.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — UserAccountMutationAuditTest

### FAU_GEN.1.1-AC-018 · HIGH · Implemented

AE-018 User account deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[HTTP replication verification](../afta-http-replication-verification.md) adds creation commit/rollback and five rejected-request controls. [SQL replication creation](../afta-account-sql-copy-dual-sink.md) adds native store/service commit/rollback, zero-row and repeated-save controls with matching file/database records for AE-016. [User-account lifecycle collection](../afta-user-account-lifecycle-dual-sink.md) has metadata-import/inherited-delete HTTP and direct-service PostgreSQL/file evidence for committed creation and committed/rolled-back deletion without credentials/profile serialization.

- **Existing control** — Account lifecycle and disabled-state transaction collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested account and replication paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed account provisioning integrations.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — UserAccountStatusAuditTest

### FAU_GEN.1.1-AC-019 · HIGH · Implemented

AE-019 User account enable or disable. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Disabled-flag completion collection](../afta-account-status-completion-dual-sink.md) has native enable/disable HTTP/update/merge/internal commit/rollback, selected Hibernate snapshots and matching file/database records.

- **Existing control** — Account lifecycle and disabled-state transaction collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested account and replication paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed account provisioning integrations.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — UserAccessMutationAuditTest

### FAU_GEN.1.1-AC-020 · HIGH · Implemented

AE-020 User role creation, modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Role/group mutation collection](../afta-role-group-mutation-dual-sink.md) has native HTTP/service CRUD commit/rollback and file/database readback, plus store/collector and account compatibility controls.

- **Existing control** — Role, group and assignment mutation collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested CRUD and membership routes.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm directory synchronization and administrative grants.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — UserAccessMutationAuditTest

### FAU_GEN.1.1-AC-021 · HIGH · Implemented

AE-021 User group creation, modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Role/group mutation collection](../afta-role-group-mutation-dual-sink.md) has native HTTP/service CRUD commit/rollback and file/database readback, plus store/collector and account compatibility controls.

- **Existing control** — Role, group and assignment mutation collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested CRUD and membership routes.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm directory synchronization and administrative grants.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — GroupMembershipMutationAuditTest, InitialRoleAssignmentAuditTest, RoleAssignmentCollectionAuditTest, RoleAssignmentMutationAuditTest

### FAU_GEN.1.1-AC-022 · HIGH · Implemented

AE-022 User role and group assignment. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[HTTP replication verification](../afta-http-replication-verification.md) adds role-copy commit/rollback and five rejected-request controls. [SQL role copying](../afta-role-membership-copy-dual-sink.md) has inserted-row store/replication commit/rollback/no-op and matching file/database records. [Bulk role-membership deletion](../afta-bulk-role-membership-dual-sink.md) has exact returned-row store/user-deletion commit/rollback/no-op and matching file/database records. [Bulk group-membership deletion](../afta-bulk-group-membership-dual-sink.md) has exact returned-pair store/user-deletion commit/rollback/no-op and matching file/database records. [Initial native user role assignments](../afta-initial-role-assignment-dual-sink.md) have HTTP/direct creation commit/rollback and matching file/database records. [Existing role-set delta collection](../afta-role-assignment-dual-sink.md) has native HTTP/update/merge/internal add/remove/equal-size replacement commit/rollback and matching file/database records. [SQL group-membership subset](../afta-group-membership-dual-sink.md) has positive pair-change service/store commit/rollback and no-op controls with matching file/database records.

- **Existing control** — Role, group and assignment mutation collectors
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested CRUD and membership routes.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm directory synchronization and administrative grants.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — SharingPermissionAuditTest

### FAU_GEN.1.1-AC-023 · HIGH · Implemented

AE-023 Sharing and access permission changes. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Supported ORM permission-field requests](../afta-sharing-permission-dual-sink.md) have native typed/legacy/direct commit/rollback, exact file/database matching and no-change/rejection controls, following typed/legacy candidate guards. [Cascade grant-family mutation fix](../afta-cascade-grant-merge.md) adds eight unit checks without new sink acceptance. [Native Visualization cascade](../afta-cascade-permission-verification.md) adds apply/dry-run/no-op and commit/rollback SQL/file/database checks. [Mixed-target limited-user verification](../afta-cascade-mixed-permission-verification.md) adds atomic denial and best-effort completion checks. [HTTP bulk UserGroup verification](../afta-bulk-sharing-permission-verification.md) adds valid/mixed-ID atomic/best-effort/VALIDATE outcome checks. [Delete-hook boundary fix](../afta-delete-hook-boundary.md) adds native veto/accepted outcome checks without SQL sink acceptance. [SQL exact-row preparation](../afta-sharing-sql-affected-rows.md) returns changed UIDs but adds no per-row collection. [Manager SQL cleanup collection](../afta-sharing-sql-removal-dual-sink.md) adds distinct-scope returned-target records with native both-sink and SQL/HTTP controls. Only safe flags/counts and context are retained.

- **Existing control** — Permission mutation snapshots with commit and rollback recording
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify remaining sharing adapters against effective grants.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Review deployment-specific permission writers.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — PermissionReportDenialAuditTest, AccessDeniedAdvicePublicationTest, AccessDeniedAuditTest, AuditingAccessDeniedHandlerTest, Http401LoginUrlAuthenticationEntryPointTest

### FAU_GEN.1.1-AC-024 · HIGH · Implemented

AE-024 Unauthorized access attempt. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Bounded MVC application/Spring denials](../afta-mvc-access-denial-dual-sink.md) have fixed-kind/native-UID observations, synchronous matching file/database records, native limited-user denied/allowed commit/rollback checks and unchanged SQL state. [Sharing manage E3014](../afta-sharing-manage-denial-dual-sink.md) adds separate core report observations with actor/evaluation identities and direct-service file/database/rollback/unchanged-state checks. [Cascade E3001](../afta-cascade-report-denial-dual-sink.md) adds native mixed-target denial/allowed records with atomic/best-effort and transaction controls. [HTTP routing](../afta-http-denial-routing-verification.md) verifies typed-precheck MVC rejection and persisted-Dashboard E3001 reports without duplicate observations, with atomic/best-effort transaction and SQL controls. [Main filter/CSRF collection](../afta-filter-denial-dual-sink.md) adds real enabled cookie/header rejection and sink/state/transaction checks while retaining default-disabled behavior. [Entry-point source review](../afta-authentication-entry-point-review.md) separates the main 401/redirect path from Basic, JWT/PAT and authorization-server producers; its source review adds no execution acceptance. [Subsequent main entry-point collection](../afta-authentication-entry-point-dual-sink.md) adds real protected/public 401/redirect and file/database/transaction checks, with independent producers still open.

- **Existing control** — MVC, report, filter and CSRF denial handlers
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Correlate denial paths outside tested handlers.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Identify perimeter and proxy denial sources.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-025 · HIGH · Implemented

AE-025 Tracked entity creation. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker writes](../afta-flush-2026-12-14.md) verifies delivery after commit. Full trigger coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json)

- **Existing control** — TrackerAccessAudit committed write counts and tracker import fixtures
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify all import adapters and attribute deletion paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm target tracker import configuration.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-026 · HIGH · Implemented

AE-026 Tracked entity modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker writes](../afta-flush-2026-12-14.md) verifies delivery after commit. Full trigger coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json)

- **Existing control** — TrackerAccessAudit committed write counts and tracker import fixtures
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify all import adapters and attribute deletion paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm target tracker import configuration.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-027 · HIGH · Implemented

AE-027 Tracked entity deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker access](../afta-tracker-2026-12-14.md) verifies both destinations at the service boundary. See also [committed deletion](../afta-flush-2026-12-14.md). Full coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json), [tracker-2026-12-14](../evidence/afta-tracker-2026-12-14.json)

- **Existing control** — Tracker service deletion, read and search events
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify all API entry points reach the tested service.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify deployed access and privacy rules.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-028 · HIGH · Implemented

AE-028 Tracked entity read. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker access](../afta-tracker-2026-12-14.md) verifies both destinations at the service boundary. Full trigger coverage and CI remain open.

Local source and test evidence — [tracker-2026-12-14](../evidence/afta-tracker-2026-12-14.json)

- **Existing control** — Tracker service deletion, read and search events
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify all API entry points reach the tested service.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify deployed access and privacy rules.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-029 · HIGH · Implemented

AE-029 Tracked entity search. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker access](../afta-tracker-2026-12-14.md) verifies both destinations at the service boundary. Full trigger coverage and CI remain open.

Local source and test evidence — [tracker-2026-12-14](../evidence/afta-tracker-2026-12-14.json)

- **Existing control** — Tracker service deletion, read and search events
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify all API entry points reach the tested service.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify deployed access and privacy rules.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-030 · HIGH · Implemented

AE-030 Tracked entity attribute modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker writes](../afta-flush-2026-12-14.md) verifies delivery after commit. Full trigger coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json)

- **Existing control** — TrackerAccessAudit committed write counts and tracker import fixtures
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify all import adapters and attribute deletion paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm target tracker import configuration.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-031 · HIGH · Implemented

AE-031 Program enrollment creation. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker writes](../afta-flush-2026-12-14.md) verifies delivery after commit. Full trigger coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json)

- **Existing control** — TrackerAccessAudit enrollment and event commit callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise native imports and deletions beyond persistence reports.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed enrollment and event integrations.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-032 · HIGH · Implemented

AE-032 Program enrollment modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker writes](../afta-flush-2026-12-14.md) verifies delivery after commit. Full trigger coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json)

- **Existing control** — TrackerAccessAudit enrollment and event commit callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise native imports and deletions beyond persistence reports.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed enrollment and event integrations.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-033 · HIGH · Implemented

AE-033 Program event creation. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker writes](../afta-flush-2026-12-14.md) verifies delivery after commit. Full trigger coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json)

- **Existing control** — TrackerAccessAudit enrollment and event commit callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise native imports and deletions beyond persistence reports.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed enrollment and event integrations.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-034 · HIGH · Implemented

AE-034 Program event modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Tracker writes](../afta-flush-2026-12-14.md) verifies delivery after commit. Full trigger coverage and CI remain open.

Local source and test evidence — [flush-2026-12-14](../evidence/afta-flush-2026-12-14.json)

- **Existing control** — TrackerAccessAudit enrollment and event commit callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise native imports and deletions beyond persistence reports.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed enrollment and event integrations.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-035 · HIGH · Implemented

AE-035 Emergency access (break the glass). Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Emergency grant](../afta-emergency-2026-12-14.md)

Local source and test evidence — [emergency-2026-12-14](../evidence/afta-emergency-2026-12-14.json)

- **Existing control** — Ownership grant and transfer transaction listener with separate recorder
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested ownership paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm emergency authorization and history retention.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-036 · HIGH · Implemented

AE-036 Tracked entity ownership transfer. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Source review](../afta-tracker-ownership-transfer-review.md) maps manager/history and other writers. [Immutable producer foundation](../afta-tracker-ownership-transfer-producer.md) precedes [canonical both-sink collection](../afta-tracker-ownership-transfer-dual-sink.md), which adds matching real file/database records and owner/history SQL controls across enclosing completion.

- **Existing control** — Ownership grant and transfer transaction listener with separate recorder
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for tested ownership paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm emergency authorization and history retention.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-037 · HIGH · Implemented

AE-037 Patient data export. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-export-2026-12-14.md) Tracked entity CSV writer completion across collection, archive and single-record routes. Controller and destination unit checks. [File and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed at the collector boundary. Deployment paths and CI remain open.

Local source and test evidence — [export-2026-12-14](../evidence/afta-export-2026-12-14.json), [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json)

- **Existing control** — TrackerAccessAudit CSV export writer completion
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise live CSV and archive requests through both sinks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Identify alternate export adapters.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-038 · HIGH · Implemented

AE-038 Aggregate data value creation. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Transaction-local counts](../FAU_VERIFICATION.md) Mixed inserts and updates plus paired after-commit readback. Requires PostgreSQL transaction statistics.

Local source and test evidence — [fau-regression-2026-12-16](../evidence/afta-fau-regression-2026-12-16.json)

- **Existing control** — Transaction-local insert and conflict update counters with after-commit delivery
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify mixed counts with site triggers.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — PostgreSQL transaction statistics must be enabled.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-039 · HIGH · Implemented

AE-039 Aggregate data value modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Transaction-local counts](../FAU_VERIFICATION.md) Mixed inserts and updates plus paired after-commit readback. Requires PostgreSQL transaction statistics.

Local source and test evidence — [fau-regression-2026-12-16](../evidence/afta-fau-regression-2026-12-16.json)

- **Existing control** — Transaction-local insert and conflict update counters with after-commit delivery
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify mixed counts with site triggers.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — PostgreSQL transaction statistics must be enabled.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-040 · HIGH · Implemented

AE-040 Aggregate data value deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Paired readback](../afta-fau-paired-2026-12-16.md) [Producer review](../afta-aggregate-2026-12-14.md) Committed activity verified in PostgreSQL and file. Live producer and deployment evidence remain open.

Local source and test evidence — [aggregate-2026-12-14](../evidence/afta-aggregate-2026-12-14.json), [fau-paired-2026-12-16](../evidence/afta-fau-paired-2026-12-16.json)

- **Existing control** — AggregateDataAudit deletion, keyed reads and streamed reads
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Pair live request and stream completion with sink readback.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate production cursor lifetime and supported readers.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-041 · HIGH · Implemented

AE-041 Aggregate data access. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Paired readback](../afta-fau-paired-2026-12-16.md) [Producer review](../afta-aggregate-2026-12-14.md) Committed activity verified in PostgreSQL and file. Live producer and deployment evidence remain open.

Local source and test evidence — [aggregate-2026-12-14](../evidence/afta-aggregate-2026-12-14.json), [fau-local-2026-12-16](../evidence/afta-fau-local-2026-12-16.json), [fau-paired-2026-12-16](../evidence/afta-fau-paired-2026-12-16.json), [fau-regression-2026-12-16](../evidence/afta-fau-regression-2026-12-16.json)

- **Existing control** — AggregateDataAudit deletion, keyed reads and streamed reads
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Pair live request and stream completion with sink readback.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Validate production cursor lifetime and supported readers.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-042 · HIGH · Implemented

AE-042 Data approval or rejection. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Paired readback](../afta-fau-paired-2026-12-16.md) [Producer review](../afta-aggregate-2026-12-14.md) Committed activity verified in PostgreSQL and file. Live producer and deployment evidence remain open.

Local source and test evidence — [aggregate-2026-12-14](../evidence/afta-aggregate-2026-12-14.json), [fau-paired-2026-12-16](../evidence/afta-fau-paired-2026-12-16.json)

- **Existing control** — Approval, acceptance and reversal callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise each live workflow transition against both sinks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Map site approval levels and workflows.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-043 · HIGH · Implemented

AE-043 Data approval reversal. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Paired readback](../afta-fau-paired-2026-12-16.md) [Producer review](../afta-aggregate-2026-12-14.md) Committed activity verified in PostgreSQL and file. Live producer and deployment evidence remain open.

Local source and test evidence — [aggregate-2026-12-14](../evidence/afta-aggregate-2026-12-14.json), [fau-paired-2026-12-16](../evidence/afta-fau-paired-2026-12-16.json)

- **Existing control** — Approval, acceptance and reversal callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise each live workflow transition against both sinks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Map site approval levels and workflows.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-044 · HIGH · Implemented

AE-044 Bulk data import. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-bulk-2026-12-14.md) Import summary and writer completion with log and mock persistence. [File and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed at the collector boundary. Deployment paths and CI remain open.

Local source and test evidence — [bulk-2026-12-14](../evidence/afta-bulk-2026-12-14.json), [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json)

- **Existing control** — Aggregate import reports and export writer completion
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify live parser and writer completion beyond callbacks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed bulk import and export routes.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-045 · HIGH · Implemented

AE-045 Bulk data export. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-bulk-2026-12-14.md) Import summary and writer completion with log and mock persistence. [File and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed at the collector boundary. Deployment paths and CI remain open.

Local source and test evidence — [bulk-2026-12-14](../evidence/afta-bulk-2026-12-14.json), [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json)

- **Existing control** — Aggregate import reports and export writer completion
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify live parser and writer completion beyond callbacks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployed bulk import and export routes.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-046 · HIGH · Implemented

AE-046 Data element creation, modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — MetadataChangeAudit post-commit entity listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify listener registration through live ORM mutations.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Reconcile any direct metadata writers outside Hibernate.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-047 · HIGH · Implemented

AE-047 Organisation unit creation, modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — MetadataChangeAudit post-commit entity listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify listener registration through live ORM mutations.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Reconcile any direct metadata writers outside Hibernate.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-048 · HIGH · Implemented

AE-048 Data set creation, modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — MetadataChangeAudit post-commit entity listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify listener registration through live ORM mutations.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Reconcile any direct metadata writers outside Hibernate.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-049 · HIGH · Implemented

AE-049 Program and program stage modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — MetadataChangeAudit post-commit entity listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify listener registration through live ORM mutations.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Reconcile any direct metadata writers outside Hibernate.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-050 · HIGH · Implemented

AE-050 Indicator creation, modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — MetadataChangeAudit post-commit entity listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify listener registration through live ORM mutations.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Reconcile any direct metadata writers outside Hibernate.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-051 · HIGH · Implemented

AE-051 Dashboard creation, modification or deletion. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — MetadataChangeAudit post-commit entity listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify listener registration through live ORM mutations.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Reconcile any direct metadata writers outside Hibernate.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-052 · HIGH · Implemented

AE-052 Validation rule modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-metadata-2026-12-14.md) Selected metadata completion, actor UID and event field verification in callback tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — MetadataChangeAudit post-commit entity listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify listener registration through live ORM mutations.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Reconcile any direct metadata writers outside Hibernate.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-053 · HIGH · Implemented

AE-053 Metadata import or export. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-transfer-2026-12-14.md) Import reports and successful JSON output in log and mock persistence tests. [Paired file and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed. Live trigger and hosted CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [transfer-2026-12-14](../evidence/afta-transfer-2026-12-14.json)

- **Existing control** — Metadata import status and JSON export completion
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Pair real transfer requests with both sinks.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Check alternate metadata formats in use.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — SecuritySettingMutationAuditTest

### FAU_GEN.1.1-AC-054 · HIGH · Implemented

AE-054 System security settings modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Five-key actual-row deletion collection](../afta-security-setting-deletes-dual-sink.md) adds service/empty-value PUT/single-key and bulk HTTP commit/rollback, mixed/absent/repeated-key controls and mapped H2 compatibility. [Five-key security setting PUT collection](../afta-security-setting-writes-dual-sink.md) has native service/single-key/bulk HTTP commit/rollback, repeated/mixed-map and rejected-request controls with matching file/database records.

- **Existing control** — Security setting change and deletion collection
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify remaining security-sensitive setting keys.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm the deployment security key inventory.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — JobConfigurationMutationAuditTest

### FAU_GEN.1.1-AC-055 · HIGH · Implemented

AE-055 Scheduled job configuration changes. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Job configuration entity/metadata CRUD requests](../afta-job-configuration-dual-sink.md) have native disabled-job service/HTTP create/update/delete commit/rollback and matching file/database records, plus store/collector and role/group compatibility controls.

- **Existing control** — Job configuration CRUD and scheduler outcome listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise deployed scheduler adapters and cancellation.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify scheduler service identity and clustered execution.
- **Implementation blocker** — None for implementation.

[Local regression evidence](../ci-2026-12-14.md) — JobFinishAuditTest, JobStartAuditTest

### FAU_GEN.1.1-AC-056 · HIGH · Implemented

AE-056 Scheduled job execution or failure. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Native exception/controlled cancellation verification](../afta-job-exception-cancellation-verification.md) adds FAILED/STOPPED routing and matching canonical start/finish records with fixture privacy controls. [Exact committed finish collection](../afta-job-finish-dual-sink.md) has native requested/returned status, cancellation-flag override, enclosing commit/rollback, no-op and actual-runner success/reported-failure file/database evidence. [Accepted starts](../afta-job-start-dual-sink.md) remain separately scoped.

- **Existing control** — Job configuration CRUD and scheduler outcome listeners
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Exercise deployed scheduler adapters and cancellation.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify scheduler service identity and clustered execution.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-057 · HIGH · Implemented

AE-057 Data synchronization. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-operations-2026-12-14.md) App status, synchronization reports and owning root context notifications. [File and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed at the collector boundary. Deployment paths and CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [operations-2026-12-14](../evidence/afta-operations-2026-12-14.json)

- **Existing control** — OperationalAudit sync outcomes and application manager callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify real orchestration calls beyond supplied outcomes.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Exercise trusted peers and the installed app manager.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-058 · HIGH · Implemented

AE-058 Application installation or removal. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-operations-2026-12-14.md) App status, synchronization reports and owning root context notifications. [File and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed at the collector boundary. Deployment paths and CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [operations-2026-12-14](../evidence/afta-operations-2026-12-14.json)

- **Existing control** — OperationalAudit sync outcomes and application manager callbacks
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — Verify real orchestration calls beyond supplied outcomes.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Exercise trusted peers and the installed app manager.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-059 · HIGH · Implemented

AE-059 Database backup or restoration. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Trusted relay](../FAU_RELAY.md) [Test evidence](../FAU_VERIFICATION.md) [Deployment event sources](../afta-operations-2026-12-14.md) and paired production collection still required.

Local source and test evidence — [fau-regression-2026-12-16](../evidence/afta-fau-regression-2026-12-16.json)

- **Existing control** — Signed infrastructure relay with source binding, replay checks and recovery
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for controlled relay fixtures.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Run trusted backup, restore or OS agent with verified identities and independent retention.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-060 · HIGH · Implemented

AE-060 System startup or shutdown. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-operations-2026-12-14.md) App status, synchronization reports and owning root context notifications. [File and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed at the collector boundary. Deployment paths and CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [operations-2026-12-14](../evidence/afta-operations-2026-12-14.json)

- **Existing control** — Root context refresh and close observation
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for root Spring lifecycle events.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify service manager and abrupt host shutdown evidence.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-061 · HIGH · Implemented

AE-061 System time modification. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Trusted relay](../FAU_RELAY.md) [Failed corrections and bounds](../FAU_VERIFICATION.md#december-19) [Deployment event sources](../afta-operations-2026-12-14.md) and paired production collection still required.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [fau-regression-2026-12-16](../evidence/afta-fau-regression-2026-12-16.json)

- **Existing control** — Signed infrastructure relay with source binding, replay checks and recovery
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for controlled relay fixtures.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Run trusted backup, restore or OS agent with verified identities and independent retention.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.1-AC-062 · HIGH · Implemented

AE-062 Security policy violation. Verify the trigger and matching log and audit database records.

Approved event. Missing either destination leaves an incomplete audit trail.

[Local evidence](../afta-policy-2026-12-14.md) Password policy rejection with log and mock persistence. [File and PostgreSQL readback](../FAU_VERIFICATION.md#december-19) passed at the collector boundary. Deployment paths and CI remain open.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [incidents-2026-12-21](../evidence/afta-incidents-2026-12-21.json), [policy-2026-12-14](../evidence/afta-policy-2026-12-14.json)

- **Existing control** — OperationalAudit password policy and InfrastructureAudit source denial and replay records.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for selected rejection paths.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Approve the policy violation inventory.
- **Implementation blocker** — None for implementation.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditManager.java` — `public void send(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationLoggerListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java` — `private void authenticationFailed(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public DefaultAuthenticationEventPublisher authenticationEventPublisher(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java` — `protected void doFilterInternal(`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/legacy/DefaultAuditObjectFactory.java` — `private String toJson(`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurer.java` — `ConfigurationKey.getByKey(PROPERTY_PREFIX + scope.name().toLowerCase(Locale.ROOT))`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditLifecycleListener.java` — `public synchronized void onApplicationEvent(ApplicationContextEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationLoggerListener.java` — `var targetUser = switchUserEvent.getTargetUser();`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationAuditListener.java` — `public void onApplicationEvent(AbstractAuthenticationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SecurityAuditPersistence.java` — `public void persist(Audit audit)`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public AuthenticationAuditListener authenticationAuditListener(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/AuthenticationController.java` — `new AuthenticationFailureBadCredentialsEvent(`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditContextLifecycleEvent.java` — `public class AuditContextLifecycleEvent extends ApplicationEvent`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuditLifecycleRecordListener.java` — `public void onApplicationEvent(AuditContextLifecycleEvent event)`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditLifecycleListener.java` — `public boolean supportsAsyncExecution()`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/audit/AuditLogOperationEvent.java` — `public class AuditLogOperationEvent extends ApplicationEvent`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuditLogRecordListener.java` — `public void onApplicationEvent(AuditLogOperationEvent event)`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `private void deletionResult(`
- core `dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/AbstractAuditConsumer.java` — `AUDIT_DELIVERY_FAILURE eventId=AE-006`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationAuditListener.java` — `public boolean supportsAsyncExecution()`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginLockoutEvent.java` — `public class LoginLockoutEvent extends LoginCounterEvent`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginLockoutAuditListener.java` — `public void onApplicationEvent(LoginCounterEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public void registerFailedLogin(String username)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginUnlockEvent.java` — `public class LoginUnlockEvent extends LoginCounterEvent`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/LoginCounterEvent.java` — `public abstract class LoginCounterEvent extends ApplicationEvent`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public void registerSuccessfulLogin(String username)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/Cache.java` — `default Optional<V> invalidateAndGet(String key)`
- core `dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/LocalCache.java` — `public Optional<V> invalidateAndGet(String key)`
- core `dhis-2/dhis-support/dhis-support-system/src/main/java/org/hisp/dhis/cache/RedisCache.java` — `public Optional<V> invalidateAndGet(String key)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public boolean restore(User user, String token, String newPassword, RestoreType restoreType)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java` — `public void encodeAndSetPassword(User user, String rawPassword)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PasswordRestoreEvent.java` — `public class PasswordRestoreEvent extends ApplicationEvent`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PasswordRestoreAuditListener.java` — `public void onApplicationEvent(PasswordRestoreEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PasswordRestoreAuditListener.java` — `public void afterCompletion(int status)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SessionDestroyedAuditListener.java` — `public void onApplicationEvent(SessionDestroyedEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SessionDestroyedAuditListener.java` — `private Subjects subjects(SessionDestroyedEvent event)`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public SessionDestroyedAuditListener sessionDestroyedAuditListener(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/apikey/HibernateApiTokenStore.java` — `public void save(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/apikey/HibernateApiTokenStore.java` — `public void delete(@Nonnull ApiToken token)`
- core `dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java` — `private void publishSecurityMutation(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/ApiTokenMutationAuditListener.java` — `public void onApplicationEvent(ApiTokenMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `private void publishMutation(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java` — `private void reset2FA(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/TwoFactorMutationAuditListener.java` — `public void onApplicationEvent(TwoFactorMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java` — `public void save(@Nonnull User user, @Nonnull UserDetails caller`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java` — `public void delete(@Nonnull User user)`
- core `dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java` — `private void publishSecurityMutation(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountMutationAuditListener.java` — `public void onApplicationEvent(UserAccountMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java` — `public void update(@Nonnull User user, @Nonnull UserDetails caller)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java` — `public void merge(@Nonnull User user, @Nonnull UserDetails caller)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java` — `public final void updateNoAcl(@Nonnull T object)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java` — `private void publishAdministrativeMutation(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccessMutationAuditListener.java` — `public void onApplicationEvent(UserAccessMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountStatusAuditListener.java` — `public void register()`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountStatusAuditListener.java` — `public void onPostUpdate(PostUpdateEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountStatusAuditListener.java` — `private void observe(PostUpdateEvent event, String outcome)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserGroupStore.java` — `public boolean addMember(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserGroupStore.java` — `public boolean removeMember(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/GroupMembershipMutationAuditListener.java` — `public void onApplicationEvent(GroupMembershipMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentCollectionAuditListener.java` — `public void onPreUpdateCollection(PreCollectionUpdateEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/RoleAssignmentMutationAuditListener.java` — `public void onApplicationEvent(RoleAssignmentMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/InitialRoleAssignmentAuditListener.java` — `public boolean onPreInsert(PreInsertEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserGroupStore.java` — `public void removeAllMemberships(@Nonnull UID userUid)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserRoleStore.java` — `public void removeAllMemberships(@Nonnull UID userUid)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserRoleStore.java` — `public void copyRoleMemberships(@Nonnull UID sourceUserUid, @Nonnull UID targetUserUid)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserStore.java` — `public int insertUserCopy(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/user/UserController.java` — `public WebMessage replicateUser(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void httpReplicationHasAccountAndRoleRecordsInBothSinks(`
- core `dhis-2/dhis-services/dhis-service-setting/src/main/java/org/hisp/dhis/setting/hibernate/HibernateSystemSettingStore.java` — `public void put(@Nonnull String key, @Nonnull String value)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SecuritySettingMutationAuditListener.java` — `public void onApplicationEvent(SecuritySettingMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-setting/src/main/java/org/hisp/dhis/setting/hibernate/HibernateSystemSettingStore.java` — `public int delete(@Nonnull Set<String> keys)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java` — `private void publishAdministrativeMutation(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobConfigurationMutationAuditListener.java` — `public void onApplicationEvent(JobConfigurationMutationEvent event)`
- core `dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/scheduling/JobRunnerOutcomeTest.java` — `void reportedFailureWithoutExceptionPrecedesFinalSuccessAttempt()`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/HibernateJobConfigurationStore.java` — `public boolean tryStart(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobStartAuditListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void committedJobStartHasImmediateBothSinkRecordsIndependentOfOuterCompletion(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void actualJobRunnerHasStartRecordsForSuccessAndReportedFailure(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/scheduling/HibernateJobConfigurationStore.java` — `public boolean tryFinish(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/JobFinishAuditListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void committedJobFinishHasReturnedStatusRecordsIndependentOfOuterCompletion(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void actualJobRunnerHasPrivateExceptionAndCancellationFinishRecords(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/sharing/DefaultSharingService.java` — `public <T extends IdentifiableObject> ObjectReport saveSharing(`
- core `dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/sharing/SharingValidationBoundaryTest.java` — `void errorsNeverMutateExistingSharingOrCallPersistence(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void rejectedTypedSharingDoesNotMutateMemoryOrCommittedJson(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/SharingController.java` — `public WebMessage postSharing(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void legacySharingValidationErrorsDoNotPersistManagedState(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SharingPermissionUpdateProducer.java` — `public boolean onPreUpdate(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SharingPermissionAuditListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void sharingPermissionFieldsHaveSafeBothSinkCompletionRecords(`
- core `dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java` — `boolean usersUpdated =`
- core `dhis-2/dhis-services/dhis-service-reporting/src/test/java/org/hisp/dhis/dashboard/impl/CascadeSharingGrantMergeTest.java` — `void mergesBothGrantFamiliesAndPreservesExistingReadWrite(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void cascadeSharingHasMatchingNativePermissionRecords(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void mixedCascadePermissionsRespectAtomicDenialAndBothSinks(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void bulkSharingPatchHasBoundedNativePermissionEvidence(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AbstractCrudController.java` — `TypeReport deletionReport =`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void userGroupDeleteHookPreservesSharingWhenImportIsVetoed(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/hibernate/HibernateIdentifiableObjectStore.java` — `public List<String> removeUserGroupFromSharingAndReturnAffected(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void sqlSharingCleanupReturnsOnlyChangedRows(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/common/DefaultIdentifiableObjectManager.java` — `public void removeUserGroupFromSharing(`
- core `dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/SqlSharingRemovalPublicationTest.java` — `void returnedRowsFreezeCallerAndExcludeTheRemovedRecipient(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void sqlSharingManagerCollectsOnlyReturnedTargets(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/CrudControllerAdvice.java` — `private void recordAccessDenial(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void mvcAccessDenialsReachBothSinksBeforeRequestRollback(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PermissionReportDenialObserver.java` — `public void observe(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/PermissionReportDenialAuditListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java` — `private <T extends IdentifiableObject> boolean canUserUpdate(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void mixedCascadePermissionsRespectAtomicDenialAndBothSinks(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void typedSharingDenialStopsAtMvcWithoutDuplicateReport(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void httpCascadeReportDenialsHaveOneProducerAndSeparatePermissionCompletion(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AuditingAccessDeniedHandler.java` — `public void handle(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/CsrfAccessDeniedPostgresTest.java` — `void realCsrfCookieAndHeaderControlCollectionAndMutation(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/CsrfAccessDeniedPostgresTest.java` — `void anonymousCsrfDenialDoesNotInferActorFromCredentials(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/Http401LoginUrlAuthenticationEntryPoint.java` — `public void commence(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void authenticationRequiredEntryPointPreservesResponseAndBothSinks(`
- core `dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java` — `void httpBasicOutcomesReachBothSinksWithoutEntryPointDuplicates(`
- core `dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/DefaultTrackerOwnershipManager.java` — `private TrackerOwnershipTransferEvent transferObservation(`
- core `dhis-2/dhis-tracker/src/test/java/org/hisp/dhis/tracker/acl/TrackerOwnershipTransferPublicationTest.java` — `void snapshotPrecedesMutationAndPublicationFollowsNormalReturn(`
- core `dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/TrackerOwnershipTransferAuditListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/tracker/ownership/TrackerOwnershipTransferManagerTest.java` — `void explicitTransferHasMatchingCanonicalRecordsAndSqlState(`

### Changes and checks

- [`8dd8a28bf2`](https://github.com/PardasHealth/dhis2-core/commit/8dd8a28bf27272e56db522a640b55ee74113d425) [afta-authentication-audit-records.md](../afta-authentication-audit-records.md)
- [`760ade1f11`](https://github.com/PardasHealth/dhis2-core/commit/760ade1f11d6bc7982f93307f7638e2e50dcfbcd) [afta-token-failure-audit.md](../afta-token-failure-audit.md)
- [`51eb123a81`](https://github.com/PardasHealth/dhis2-core/commit/51eb123a81f5e639b46f5f03231cf84231206795) [afta-mfa-failure-events.md](../afta-mfa-failure-events.md)
- [`38ffff2be6`](https://github.com/PardasHealth/dhis2-core/commit/38ffff2be6e2768a8d6730c68a5b5d0a5f88ab26) [afta-token-failure-boundary.md](../afta-token-failure-boundary.md)
- [`532ef82f92`](https://github.com/PardasHealth/dhis2-core/commit/532ef82f92eae405f042099435ef7102095e2269) [afta-audit-payload-failure.md](../afta-audit-payload-failure.md)
- [`962be3bc14`](https://github.com/PardasHealth/dhis2-core/commit/962be3bc14d8609bba6123e1cda8fca8caa95e8e) [afta-audit-generation-survey.md](../afta-audit-generation-survey.md)
- [`b3e67893b2`](https://github.com/PardasHealth/dhis2-core/commit/b3e67893b2b3f06196964fd0c189ca1787e60abc) [afta-audit-context-lifecycle.md](../afta-audit-context-lifecycle.md)
- [`916b7270c2`](https://github.com/PardasHealth/dhis2-core/commit/916b7270c258e0c096f50a3da550a8f8758b1a53) [afta-switch-user-audit-target.md](../afta-switch-user-audit-target.md)
- [`f76f119d80`](https://github.com/PardasHealth/dhis2-core/commit/f76f119d80f703caafcdb7f6d97775e9ac346015) [afta-authentication-dual-sink.md](../afta-authentication-dual-sink.md)
- [`9c56669c69`](https://github.com/PardasHealth/dhis2-core/commit/9c56669c69f3ad406d90a4516ac29c7268e44bb6) [afta-lifecycle-dual-sink.md](../afta-lifecycle-dual-sink.md)
- [`ffda7a53e0`](https://github.com/PardasHealth/dhis2-core/commit/ffda7a53e0f74652c87152404c9a850d0054df8d) [afta-audit-log-management.md](../afta-audit-log-management.md)
- [`50456e4553`](https://github.com/PardasHealth/dhis2-core/commit/50456e45532aadc25287df74871c44e26ab0cb2e) [afta-audit-consumer-failure-diagnostics.md](../afta-audit-consumer-failure-diagnostics.md)
- [`353eedbce7`](https://github.com/PardasHealth/dhis2-core/commit/353eedbce75378abee04f5123f9b67fdb1c92677) [afta-authentication-synchronous-collection.md](../afta-authentication-synchronous-collection.md)
- [`82ee622663`](https://github.com/PardasHealth/dhis2-core/commit/82ee62266351e2e32f3ba64379f558680ed80b24) [afta-login-lockout-dual-sink.md](../afta-login-lockout-dual-sink.md)
- [`d065908047`](https://github.com/PardasHealth/dhis2-core/commit/d0659080476bd0ff5e9f1e5d5ce04935195e0867) [afta-login-unlock-dual-sink.md](../afta-login-unlock-dual-sink.md)
- [`76e1469ac7`](https://github.com/PardasHealth/dhis2-core/commit/76e1469ac77e2f7606b0577dfb22decde4bd098c) [afta-password-restore-empty-input.md](../afta-password-restore-empty-input.md)
- [`48df07a919`](https://github.com/PardasHealth/dhis2-core/commit/48df07a91964b536bea1a10cd10f278db5cdc4d5) [afta-password-restore-dual-sink.md](../afta-password-restore-dual-sink.md)
- [`6f7fefd115`](https://github.com/PardasHealth/dhis2-core/commit/6f7fefd115fdc0b42bef41eac7862f33e1bd44d1) [afta-session-destruction-dual-sink.md](../afta-session-destruction-dual-sink.md)
- [`cdc0bd9ea7`](https://github.com/PardasHealth/dhis2-core/commit/cdc0bd9ea7450b995ce746872a280a6aa75df061) [afta-token-mutation-dual-sink.md](../afta-token-mutation-dual-sink.md)
- [`d012e3ef60`](https://github.com/PardasHealth/dhis2-core/commit/d012e3ef60e3b59af48655effe7440b7ab636854) [afta-two-factor-mutation-dual-sink.md](../afta-two-factor-mutation-dual-sink.md)
- [`c1a600ef83`](https://github.com/PardasHealth/dhis2-core/commit/c1a600ef83c86408485445b3a45a21719162d0b5) [afta-user-account-lifecycle-dual-sink.md](../afta-user-account-lifecycle-dual-sink.md)
- [`77d0932625`](https://github.com/PardasHealth/dhis2-core/commit/77d09326255f0dc3f2c7835eece4d05040c5f0ab) [afta-user-account-modification-dual-sink.md](../afta-user-account-modification-dual-sink.md)
- [`6b1aba46de`](https://github.com/PardasHealth/dhis2-core/commit/6b1aba46de0a098322d36eb0f780ed4f3cba2261) [afta-role-group-mutation-dual-sink.md](../afta-role-group-mutation-dual-sink.md)
- [`d54b83553c`](https://github.com/PardasHealth/dhis2-core/commit/d54b83553cc31eb373ffed32379df07e4564d957) [afta-account-status-completion-dual-sink.md](../afta-account-status-completion-dual-sink.md)
- [`72380663bc`](https://github.com/PardasHealth/dhis2-core/commit/72380663bc85c79c25e8521fdfb9a3b6b041a036) [afta-group-membership-dual-sink.md](../afta-group-membership-dual-sink.md)
- [`a588899104`](https://github.com/PardasHealth/dhis2-core/commit/a588899104d1f150d3350cdbeb0bc8ed3d4d3c43) [afta-role-assignment-dual-sink.md](../afta-role-assignment-dual-sink.md)
- [`3c467a4dea`](https://github.com/PardasHealth/dhis2-core/commit/3c467a4dea6555fee86ffdcce4bfbb912006c0ff) [afta-initial-role-assignment-dual-sink.md](../afta-initial-role-assignment-dual-sink.md)
- [`9ac2cbc2be`](https://github.com/PardasHealth/dhis2-core/commit/9ac2cbc2beaf3be0123b815966e607aab8492e72) [afta-bulk-group-membership-dual-sink.md](../afta-bulk-group-membership-dual-sink.md)
- [`c44366b85b`](https://github.com/PardasHealth/dhis2-core/commit/c44366b85b42ae228f2593903d4ebabc53dd726d) [afta-bulk-role-membership-dual-sink.md](../afta-bulk-role-membership-dual-sink.md)
- [`41cd025e84`](https://github.com/PardasHealth/dhis2-core/commit/41cd025e840e73a841cd79edaedbe1cc6df95b00) [afta-role-membership-copy-dual-sink.md](../afta-role-membership-copy-dual-sink.md)
- [`3035dd731f`](https://github.com/PardasHealth/dhis2-core/commit/3035dd731f9b81ff65d94539602691761e1280f5) [afta-account-sql-copy-dual-sink.md](../afta-account-sql-copy-dual-sink.md)
- [`223b617bc8`](https://github.com/PardasHealth/dhis2-core/commit/223b617bc87ca2f907452e04f1928f61a432827e) [afta-security-setting-writes-dual-sink.md](../afta-security-setting-writes-dual-sink.md)
- [`9513200908`](https://github.com/PardasHealth/dhis2-core/commit/951320090851db644dd2dcd6e1dc10c1fa886b79) [afta-security-setting-deletes-dual-sink.md](../afta-security-setting-deletes-dual-sink.md)
- [`0cd6c5feb9`](https://github.com/PardasHealth/dhis2-core/commit/0cd6c5feb9d934350d050fa3a97287c548b34040) [afta-job-configuration-dual-sink.md](../afta-job-configuration-dual-sink.md)
- [`3265d535c6`](https://github.com/PardasHealth/dhis2-core/commit/3265d535c6f5d89e09b2069060b6a579dcd6d540) [afta-job-start-dual-sink.md](../afta-job-start-dual-sink.md)
- [`3f1091f07c`](https://github.com/PardasHealth/dhis2-core/commit/3f1091f07cf2397cd94802de76c6f1f807604b1d) [afta-job-finish-dual-sink.md](../afta-job-finish-dual-sink.md)
- [`211d9994f9`](https://github.com/PardasHealth/dhis2-core/commit/211d9994f92aeb496cc04b0f03371514486cb359) [afta-sharing-validation-boundary.md](../afta-sharing-validation-boundary.md)
- [`0a3ba225c5`](https://github.com/PardasHealth/dhis2-core/commit/0a3ba225c578cd60959c55cd4df76609392017eb) [afta-legacy-sharing-validation-boundary.md](../afta-legacy-sharing-validation-boundary.md)
- [`3cae05dbf1`](https://github.com/PardasHealth/dhis2-core/commit/3cae05dbf1386d75be9c6319155f5649906ea62c) [afta-sharing-permission-dual-sink.md](../afta-sharing-permission-dual-sink.md)
- [`ea79b25c3d`](https://github.com/PardasHealth/dhis2-core/commit/ea79b25c3d1640b469de7c886cbeacfd58f1992b) [afta-cascade-grant-merge.md](../afta-cascade-grant-merge.md)
- [`9012baaffe`](https://github.com/PardasHealth/dhis2-core/commit/9012baaffe2d538518cc8d0cdc0ce49d1b1cc5ba) [afta-delete-hook-boundary.md](../afta-delete-hook-boundary.md)
- [`9300fca37f`](https://github.com/PardasHealth/dhis2-core/commit/9300fca37f4b24d1da593eb67aa693c61a0346ac) [afta-sharing-sql-affected-rows.md](../afta-sharing-sql-affected-rows.md)
- [`3f2e3b709f`](https://github.com/PardasHealth/dhis2-core/commit/3f2e3b709fee86b30710694406b3564b2c06dd12) [afta-sharing-sql-removal-dual-sink.md](../afta-sharing-sql-removal-dual-sink.md)
- [`30c9f461af`](https://github.com/PardasHealth/dhis2-core/commit/30c9f461af100cfcc7dc0a05bfcad338d8e45b1c) [afta-mvc-access-denial-dual-sink.md](../afta-mvc-access-denial-dual-sink.md)
- [`16dc0af129`](https://github.com/PardasHealth/dhis2-core/commit/16dc0af129df365c38e5287e699b1749098f7fee) [afta-sharing-manage-denial-dual-sink.md](../afta-sharing-manage-denial-dual-sink.md)
- [`4b5e8bf75d`](https://github.com/PardasHealth/dhis2-core/commit/4b5e8bf75d96d18a524c7ecbf9ae374a56e4b771) [afta-cascade-report-denial-dual-sink.md](../afta-cascade-report-denial-dual-sink.md)
- [`8e7bc8be74`](https://github.com/PardasHealth/dhis2-core/commit/8e7bc8be747e767a66ae366fda65af5da5fd2615) [afta-filter-denial-dual-sink.md](../afta-filter-denial-dual-sink.md)
- [`418ed9359f`](https://github.com/PardasHealth/dhis2-core/commit/418ed9359f069a5f75692a569434d53d66bdcc6d) [afta-authentication-entry-point-dual-sink.md](../afta-authentication-entry-point-dual-sink.md)
- [`f9c96c0405`](https://github.com/PardasHealth/dhis2-core/commit/f9c96c0405f573bc8ae5445740ed9bcd904cf252) [afta-tracker-ownership-transfer-producer.md](../afta-tracker-ownership-transfer-producer.md)
- [`680eb298b1`](https://github.com/PardasHealth/dhis2-core/commit/680eb298b127191cc5e9990edd926eabf992c70b) [afta-tracker-ownership-transfer-dual-sink.md](../afta-tracker-ownership-transfer-dual-sink.md)
- [`0587705fac`](https://github.com/PardasHealth/dhis2-core/commit/0587705facc5706674fb7998a91807f5f290ca27) [afta-emergency-2026-12-14.md](../afta-emergency-2026-12-14.md)
- [`c8b4d88ffe`](https://github.com/PardasHealth/dhis2-core/commit/c8b4d88ffe61717bdb4067efb90c82c98075fae1) [afta-tracker-2026-12-14.md](../afta-tracker-2026-12-14.md)
- [`6baf023ade`](https://github.com/PardasHealth/dhis2-core/commit/6baf023adea8f5f3f284055c59c87fd14b967670) [afta-flush-2026-12-14.md](../afta-flush-2026-12-14.md)
- [`7ecf336bd4`](https://github.com/PardasHealth/dhis2-core/commit/7ecf336bd4ac8c6908819fc8783ddb2291e89525) [afta-aggregate-2026-12-14.md](../afta-aggregate-2026-12-14.md)
- [`05f3262ddc`](https://github.com/PardasHealth/dhis2-core/commit/05f3262ddcc036b372aa1d8743e69fceb2a125be) [afta-export-2026-12-14.md](../afta-export-2026-12-14.md)
- [`ffa0da2765`](https://github.com/PardasHealth/dhis2-core/commit/ffa0da27653e8b30f03769580392989e9eeacc57) [afta-bulk-2026-12-14.md](../afta-bulk-2026-12-14.md)
- [`cf7b80c7cc`](https://github.com/PardasHealth/dhis2-core/commit/cf7b80c7cccf8524ed601115d96f3e7d72b623b5) [afta-metadata-2026-12-14.md](../afta-metadata-2026-12-14.md)
- [`dc097bce73`](https://github.com/PardasHealth/dhis2-core/commit/dc097bce732795a04f0e7902be51b99132bc049d) [afta-transfer-2026-12-14.md](../afta-transfer-2026-12-14.md)
- [`636973ed3b`](https://github.com/PardasHealth/dhis2-core/commit/636973ed3b2601415c1e242fa40582cdba776cda) [afta-operations-2026-12-14.md](../afta-operations-2026-12-14.md)
- [`3dbe0d8ff0`](https://github.com/PardasHealth/dhis2-core/commit/3dbe0d8ff0ecef268e2931bac4d0ee670ad7bae3) [afta-policy-2026-12-14.md](../afta-policy-2026-12-14.md)
- [`f3c921cc6b`](https://github.com/PardasHealth/dhis2-core/commit/f3c921cc6bc455914e61e96e29431e2a610f1311) [afta-http-replication-verification.md](../afta-http-replication-verification.md)
- [`88bc65e1e0`](https://github.com/PardasHealth/dhis2-core/commit/88bc65e1e0a8e4c974fb79a890ea33b0446f7aa3) [afta-job-runner-verification.md](../afta-job-runner-verification.md)
- [`1db8c5248d`](https://github.com/PardasHealth/dhis2-core/commit/1db8c5248d7dc0274e40dc2d87144db8f9d2585f) [afta-job-runner-native-verification.md](../afta-job-runner-native-verification.md)
- [`d66d318ef9`](https://github.com/PardasHealth/dhis2-core/commit/d66d318ef9f2eaaafa452345120d8149575585fe) [afta-job-exception-cancellation-verification.md](../afta-job-exception-cancellation-verification.md)
- [`09ebe45c39`](https://github.com/PardasHealth/dhis2-core/commit/09ebe45c399ca0cf25379b8c30c614f4a9422606) [afta-cascade-permission-verification.md](../afta-cascade-permission-verification.md)
- [`769fb7ebe5`](https://github.com/PardasHealth/dhis2-core/commit/769fb7ebe5d1e9ad6ca87e9408ec455d92c6e8b2) [afta-cascade-mixed-permission-verification.md](../afta-cascade-mixed-permission-verification.md)
- [`826f2aa34a`](https://github.com/PardasHealth/dhis2-core/commit/826f2aa34ac7689a716ec96cb0f88c5f25b111e7) [afta-bulk-sharing-permission-verification.md](../afta-bulk-sharing-permission-verification.md)
- [`1ed175182f`](https://github.com/PardasHealth/dhis2-core/commit/1ed175182f9aef691881f55105c3ba7d8a48a1e4) [afta-http-denial-routing-verification.md](../afta-http-denial-routing-verification.md)
- [`ddb2a30070`](https://github.com/PardasHealth/dhis2-core/commit/ddb2a30070690ba3b064ef8c3280f3659d095b73) [afta-basic-authentication-verification.md](../afta-basic-authentication-verification.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
