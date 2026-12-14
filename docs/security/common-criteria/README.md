# DHIS2 web-application Common Criteria review guide

Start with the [implementation strategy](IMPLEMENTATION_STRATEGY.md), [progress](afta-remediation-progress.md) and [criterion register](afta-requirement-traceability.md).
See [blocked criteria](BLOCKERS.md) and [deferred work](DEFERRED_BACKLOG.md). Edit acceptance.csv and run `python3 docs/security/tools/render_afta_traceability.py` to refresh the matrix and requirement pages.


Review baseline: `07d4f3f7ea`, DHIS2 `2.44-SNAPSHOT`, plus the recorded security
patches. Original documentation date: 2026-11-04. Current implementation follow-ups
are summarized in the [progress snapshot](afta-remediation-progress.md#current-progress-snapshot).

The engineering package documents web scope, component dispositions, code/test
traces, known findings and proposed solutions. **It is not a claim that the full
source, all app workflows or all selected normative elements passed evaluation.**
Formal approval and the open web-security/compatibility gaps remain unresolved.

## Current AFTA progress

Start with the [current progress snapshot and charts](afta-remediation-progress.md#current-progress-snapshot),
[remaining gap acceptance](afta-remediation-progress.md#remaining-gaps-and-acceptance),
and [complete selected assessment](afta-selected-requirements-review.md).
The snapshot is generated from the authoritative checklist and linked implementation records.
Dated follow-ups preserve their historical counts; they are not the current status summary.

## Document guide

| Review question | Document |
| --- | --- |
| Are initial native user role assignments collected separately from updates? | [Row 1 / AE-022 initial role scope and completion evidence](afta-initial-role-assignment-dual-sink.md) |
| Are existing role-set changes, including equal-size replacements, collected? | [Row 1 / AE-022 role subset: UID delta and completion evidence](afta-role-assignment-dual-sink.md) |
| Are enabled CSRF denials collected without changing the default-off policy? | [Row 1 / AE-024 main filter/CSRF collection and compatibility](afta-filter-denial-dual-sink.md) |
| Do explicit ownership-transfer requests reach both canonical sinks? | [Row 1 / AE-036 completion, native file/database and SQL/history evidence](afta-tracker-ownership-transfer-dual-sink.md) |
| Is an explicit ownership-transfer observation producer available? | [Row 1 / AE-036 immutable producer; collector still pending](afta-tracker-ownership-transfer-producer.md) |
| Does ownership history prove an AE-036 transfer reached both audit sinks? | [Row 1 / tracked-entity ownership-transfer source boundaries](afta-tracker-ownership-transfer-review.md) |
| Does loading an audit setting prove its modification was audited? | [Row 1 / AE-003 configuration-change boundaries and acceptance](afta-audit-configuration-change-review.md) |
| Are HTTP Basic login outcomes collected in both sinks without denial duplicates? | [Row 1 / AE-007/008 native Basic verification](afta-basic-authentication-verification.md) |
| Does the main anonymous authentication-required entry point reach both sinks? | [Row 1 / AE-024 bounded entry-point execution](afta-authentication-entry-point-dual-sink.md) |
| Are anonymous 401/redirect entry points covered by filter-denial evidence? | [Row 1 / AE-024 entry-point boundaries and remaining checks](afta-authentication-entry-point-review.md) |
| Which security-filter denials still need separate instrumentation? | [Row 1 / AE-024 filter/CSRF and entry-point source boundaries](afta-filter-denial-review.md) |
| Can HTTP status alone distinguish MVC denial from a cascade report? | [Row 1 / AE-024 native routing and duplicate controls](afta-http-denial-routing-verification.md) |
| Can cascade denial be recorded separately from permitted target changes? | [Row 1 / AE-024 E3001 report collection in both sinks](afta-cascade-report-denial-dual-sink.md) |
| Are returned sharing manage errors collected without becoming MVC exceptions? | [Row 1 / AE-024 E3014 core observations in both sinks](afta-sharing-manage-denial-dual-sink.md) |
| Are MVC access denials collected even when the request transaction rolls back? | [Row 1 / AE-024 bounded canonical denial observations](afta-mvc-access-denial-dual-sink.md) |
| Are unauthorized access attempts distinct from authentication failures and permission changes? | [Row 1 / AE-024 source boundaries and acceptance](afta-unauthorized-access-review.md) |
| Does manager SQL cleanup collect one safe record per changed object? | [Row 1 / AE-023 returned-target collection in both sinks](afta-sharing-sql-removal-dual-sink.md) |
| Can SQL group-grant cleanup identify only changed objects? | [Row 1 / AE-023 bound SQL and exact returned UIDs](afta-sharing-sql-affected-rows.md) |
| Can a rejected group deletion remove sharing grants? | [Row 1 / AE-023 native regression and post-delete guard](afta-delete-hook-boundary.md) |
| Does deleting a user group invoke raw-SQL permission cleanup? | [Row 1 / AE-023 source flow and remaining SQL acceptance](afta-sharing-sql-maintenance-review.md) |
| Can bulk sharing import a valid subset despite an overall request error? | [Row 1 / AE-023 HTTP bulk UserGroup verification](afta-bulk-sharing-permission-verification.md) |
| Does mixed-target cascade preserve denied targets and atomic outcomes? | [Row 1 / AE-023 limited-user native verification](afta-cascade-mixed-permission-verification.md) |
| Does cascade dirty checking produce both-sink records for a persisted target? | [Row 1 / AE-023 bounded native Visualization verification](afta-cascade-permission-verification.md) |
| Can cascade sharing merge both user and group grants in one invocation? | [Row 1 / AE-023 cascade regression and fix](afta-cascade-grant-merge.md) |
| Are sharing permission-field updates collected without names or raw recipient lists? | [Row 1 / AE-023 safe ORM projection and both-sink evidence](afta-sharing-permission-dual-sink.md) |
| Can legacy sharing persist changes after a late conflict? | [Row 1 / AE-023 legacy candidate validation and committed-state tests](afta-legacy-sharing-validation-boundary.md) |
| Can a rejected typed sharing request still change the object? | [Row 1 / AE-023 candidate-first validation and state checks](afta-sharing-validation-boundary.md) |
| Which sharing/permission paths need explicit AE-023 evidence? | [Row 1 / sharing source review](afta-sharing-permissions-review.md) |
| Do finish records reflect the actual persisted result when cancellation overrides the requested status? | [Row 1 / AE-056 exact committed finish](afta-job-finish-dual-sink.md) |
| Is an accepted job start collected after its independent SQL commit? | [Row 1 / AE-056 committed-start subset](afta-job-start-dual-sink.md) |
| Are scheduled-job configuration requests collected without job parameters or credentials? | [Row 1 / AE-055 safe UID/op and completion evidence](afta-job-configuration-dual-sink.md) |
| Do security setting deletions record only actual removed keys without values? | [Row 1 / AE-054 deletion/count/completion evidence](afta-security-setting-deletes-dual-sink.md) |
| Are selected security-setting writes collected without setting values or secrets? | [Row 1 / AE-054 five-key SQL write and completion evidence](afta-security-setting-writes-dual-sink.md) |
| Are HTTP replication records and rejected-request controls verified through the security chain? | [Row 1 / AE-016 and AE-022 HTTP verification](afta-http-replication-verification.md) |
| Does raw-SQL account replication produce safe creation records in both sinks? | [Row 1 / AE-016 SQL result and completion evidence](afta-account-sql-copy-dual-sink.md) |
| Are copied role records tied only to inserted pairs, with separate source/target UIDs? | [Row 1 / AE-022 SQL role-copy scope and completion evidence](afta-role-membership-copy-dual-sink.md) |
| Are bulk user-role deletions tied to actual removed rows, including missing UID lookups? | [Row 1 / AE-022 bulk role SQL count, scope and completion evidence](afta-bulk-role-membership-dual-sink.md) |
| Are bulk user-group deletion records tied to actual removed rows? | [Row 1 / AE-022 bulk group pair and completion evidence](afta-bulk-group-membership-dual-sink.md) |
| Are positive SQL group-membership pair changes collected without member lists? | [Row 1 / AE-022 group subset: UID/row-count completion evidence](afta-group-membership-dual-sink.md) |
| Are enable/disable flag updates distinguished from general account requests? | [Row 1 / AE-019: selected Hibernate completion snapshots in both sinks](afta-account-status-completion-dual-sink.md) |
| Are role/group CRUD requests collected without names, grants or member lists? | [Row 1 / AE-020 and AE-021: safe kind/UID completion evidence](afta-role-group-mutation-dual-sink.md) |
| Are user-account modifications collected without profile values or credentials? | [Row 1 / AE-017: update, merge and internal/metadata completion evidence](afta-user-account-modification-dual-sink.md) |
| Are user-account creation and deletion collected without credentials or profiles? | [Row 1 / AE-016 and AE-018: safe lifecycle outcomes in both sinks](afta-user-account-lifecycle-dual-sink.md) |
| Are two-factor configuration changes recorded as history without seeds or proofs? | [Row 1 / AE-015: staged state and both-sink completion evidence](afta-two-factor-mutation-dual-sink.md) |
| Are token creation and revocation recorded without bearer secrets? | [Row 1 / AE-014: mutation outcomes and HTTP/service both-sink evidence](afta-token-mutation-dual-sink.md) |
| Are session-destruction notifications audited without exposing bearer IDs or blocking cleanup? | [Row 1 / AE-013: safe snapshots and servlet-publisher both-sink evidence](afta-session-destruction-dual-sink.md) |
| Can internal restores be recorded with their enclosing transaction outcome? | [Row 1 / AE-012: safe signals, commit/rollback/savepoint classification and both-sink fixtures](afta-password-restore-dual-sink.md) |
| Can an empty internal-password restore consume proof and falsely report success? | [Row 1 / AE-012 prerequisite: outcome safeguard and PostgreSQL proof retention](afta-password-restore-empty-input.md) |
| Can an explicit counter reset be proved as an actual unlock without racing reads? | [Row 1 / AE-011: atomic removal and observed both-sink collection](afta-login-unlock-dual-sink.md) |
| Does reaching the local login-lockout threshold create records in both sinks? | [Row 1 / AE-010: committed threshold, concurrency controls and PostgreSQL/file evidence](afta-login-lockout-dual-sink.md) |
| Can an async event multicaster defer canonical authentication audit writes? | [Row 1 / AE-007–AE-009: synchronous collection and queued-executor evidence](afta-authentication-synchronous-collection.md) |
| Can audit consumer failures expose storage/provider details, and does safe failure preserve redelivery? | [Row 1 / AE-006: fixed diagnostics, recovery tests and remaining collection work](afta-audit-consumer-failure-diagnostics.md) |
| Do canonical audit-table reads and deletions produce management records in both sinks? | [Row 1 / AE-004–AE-005: transaction outcomes and PostgreSQL/file evidence](afta-audit-log-management.md) |
| Do audit-context lifecycle records reach logs and the database before teardown? | [Row 1 / AE-001–AE-002: synchronous collection and real file/PostgreSQL evidence](afta-lifecycle-dual-sink.md) |
| Do authentication success, rejection and logout reach both required sinks? | [Row 1 / AE-007–AE-009: canonical records and real HTTP/PostgreSQL evidence](afta-authentication-dual-sink.md) |
| What is the approved auditable-event list for FAU_GEN.1.1, and which sinks are required? | [Row 1: all 62 approved events and both-sink collection requirement](afta-fau-gen-1-1-approved-events.md) |
| Can missing switch-user target details drop the available audit record? | [Row 1: absent-target record generation and regression evidence](afta-switch-user-audit-target.md) |
| Are audit-context start/stop boundaries recorded and distinguished from completed shutdown? | [Row 1: lifecycle logs, Spring-event verification and deployment limits](afta-audit-context-lifecycle.md) |
| Where are audit events generated, and can JVM locale change the selected events? | [Row 1: generation survey, event-selection fix and remaining acceptance](afta-audit-generation-survey.md) |
| Can impersonation bypass a target account being disabled, locked or expired? | [Rows 38/59: target status admission and HTTP evidence](afta-impersonation-account-status.md) |
| Can logout select another user through a forged or reused username? | [Rows 37–39: UID-bound linked selection and persisted membership checks](afta-linked-logout-identity.md) |
| Are keystore password character copies cleared without corrupting callers or keys? | [Row 20: owned-password cleanup and PKCS12/RSA evidence](afta-keystore-password-buffers.md) |
| Can JWT parser/decoder diagnostics disclose token or provider details? | [Rows 46/48: fixed errors, issuer routing and response/challenge checks](afta-jwt-failure-diagnostics.md) |
| Can a cached JWT issuer bypass removal or changed registration rules? | [Rows 48/59: registration freshness, signed-token regressions and operational limits](afta-jwt-registration-freshness.md) |
| How does interactive OIDC login reject malformed mapping values without exposing them? | [Rows 46/48: user mapping, fixed diagnostics and framework limits](afta-oidc-user-mapping.md) |
| How do malformed JWT mapping values fail before account lookup? | [Rows 46/48: claim validation, fixed errors and signed-token regressions](afta-jwt-mapping-claims.md) |
| Can a valid JWT still authenticate a disabled or expired local account? | [Rows 36/59: mapped-account admission, signed-token tests and limits](afta-jwt-account-state.md) |
| Can provider hints override authorization correlation or client fields? | [Rows 46/48: authorization parameter protection and upgrade compatibility](afta-oidc-authorization-parameters.md) |
| Are token-generation buffers cleared without erasing returned tokens? | [Row 20: generation ownership and failed-wrapper cleanup](afta-token-generation-buffer-hygiene.md) |
| Are hash/CRC encoding buffers cleared? | [Row 20: owned UTF-8 buffers and compatibility checks](afta-hash-crc-buffer-hygiene.md) |
| Are token-validator copies cleared too? | [Row 20: checksum-buffer cleanup and caller ownership](afta-token-checksum-buffers.md) |
| What residual-data gap work has started? | [Row 20: token buffer cleanup and remaining resource scope](afta-token-secret-buffer.md) |
| Can downstream failures be mistaken for token rejection? | [Token failure boundary and selected source rows](afta-token-failure-boundary.md) |
| Which account receives mapped OIDC event bookkeeping? | [UID binding, selected source rows and regression evidence](afta-oidc-event-uid-binding.md) |
| Does login success retain request context without an OTP? | [Sanitized success details and regression evidence](afta-login-success-context.md) |
| Do rejected MFA proofs reach audit and account lockout? | [Failure-event mapping and HTTP regressions](afta-mfa-failure-events.md) |
| How is an email login challenge bound to the principal? | [Authenticated UID routing and regression evidence](afta-login-email-challenge-uid.md) |
| How is the email disable challenge bound to its selected account? | [Target continuity and regression evidence](afta-email-challenge-identity.md) |
| How are TOTP provisioning values escaped? | [URI component encoding and regression evidence](afta-totp-provisioning-uri.md) |
| Where is the recent requirements-to-code trace? | [Methods, regression cases, implementation commits and evidence](afta-code-traceability.md) |
| How are persisted current-user/MFA targets protected against name reuse? | [Authenticated UID routing, entity-bound mutations and HTTP regressions](afta-current-user-uid-binding.md) |
| How are concurrent failure counters updated? | [Local/Redis atomicity, tests and required Redis permissions](afta-atomic-failure-counters.md) |
| Which AFTA gaps have implementation changes? | [Remediation progress](afta-remediation-progress.md), [login replay protection and upgrade notes](afta-login-replay-protection.md) |
| How are API tokens bound to their owner? | [PAT owner UID validation, regressions and evidence](afta-token-owner-binding.md) |
| How do token IP constraints handle forwarding headers? | [Servlet-address enforcement, proxy compatibility and evidence](afta-token-ip-constraints.md) |
| How does tracked-entity audit review apply paging and filters? | [Audit-review fixes, seven regressions and evidence](afta-audit-review-paging.md) |
| What is the result for the user-selected AFTA list? | [Selected AFTA requirements, gaps and percentages](afta-selected-requirements-review.md) |
| How does each selected AFTA row trace to code, tests and dated evidence? | [AFTA-only traceability register](afta-requirement-traceability.md), [CSV](afta-requirement-traceability.csv), [current work and acceptance](afta-remediation-progress.md#current-progress-snapshot) |
| What source excerpt identifies the selected list? | [AFTA source provenance and transcription limits](afta-source-provenance.md) |
| What should management know? | [Plain-language gap report](management-gap-report.md) |
| What is in scope, and why are features excluded? | [Web scope and exclusions](web-application-scope.md) |
| Which code covers a key such as `FMT_MSA.3`? | [Component-to-code index](../common-criteria-component-code-index.md), [CSV](../common-criteria-component-code-index.csv), [199 individual component pages and exclusions](component-traces/README.md), [detailed FMT_MSA.3 element trace](component-traces/FMT_MSA.3.md) |
| What is the disposition of every standard component? | [261-component gap assessment](../common-criteria-gap-assessment.md), [machine-readable dispositions](../evidence/component-gap-assessment-2026-11-04.json) |
| What was fixed, and which gaps are open? | [Review and prioritized register](../common-criteria-review.md) |
| What should be done, and how will closure be tested? | [G-01–G-15 and W-01–W-10 solutions and acceptance](web-gap-solutions.md) |
| Which web attack surfaces were considered? | [Web attack-surface review](web-attack-surface-review.md) |
| What are the exact encryption and MFA findings? | [Source findings and migration/recovery concerns](crypto-and-two-factor-gaps.md) |
| Which tests/build/browser checks actually ran? | [Verification record](../common-criteria-verification.md), [original execution evidence](../evidence/review-2026-11-03.json), [web extension evidence](../evidence/review-2026-11-04.json) |
| What configuration/assurance decisions remain? | [Decision worksheet](evaluation-decisions.md), [Part 1 model and traceability](../common-criteria-traceability.md) |
| How should the fork continue tracking upstream? | [Upstream maintenance guide](../../fork/upstream-maintenance.md) |

## Reading the conclusions

All **155 Part 2** and **106 Part 3** IDs have a baseline scope/gap disposition.
The inventory corrects five previously omitted composite assurance components.
There are **199 related component candidates**, including platform/distributed
and alternative assurance levels, and **62 excluded activities or specialized
features not selected in this baseline profile**. These counts are scope triage,
not 199 mandatory implemented requirements or 62 passing requirements. Every row
has a reason; no physical/platform responsibility is assumed to disappear.

The code index distinguishes **45 code/artifact candidate rows** from related
boundary references. Candidate code is partial evidence. Most rows are not
complete element-by-element implementation mappings; selected operations,
dependencies and coverage still need an ST and supporting evidence.

The production patch fixes stale PAT authorization/shared authentication objects
and audit-buffer loss on publication failure. The 2026-11-09 provider fix also
rejects disabled enrolled second factors. Login replay reservation is also implemented; see the remediation progress record. The replay follow-up also changes the OTP utility and adds two internal persistence/service classes plus an additive migration;
other additions are focused tests, fork CI and documentation. No change to
dependencies or app selection is implied by this review package.

The original November 3–4 test inventory contains **262 passes, four existing skips, 31 classes**
(266 total cases). The web extension adds 51 passes/one skip to the original
evidence; this is not one full-suite invocation. A production build and selected
browser/API checks were recorded. The Interpretations bundle error, broader
workflows, production TLS/CSRF/topology behavior, encryption migration, 2FA policy/
replay behavior and complete vulnerability/independent evidence remain open.
Execution records preserve conditions at capture time, including publication
status; Git history and branch state determine subsequent publication.

The component-traces folder now inventories the normative element IDs for all
199 retained components. Additional partial element mappings cover PAT
expiry, revocation, subject binding and logout. Unmapped elements are explicitly
open. This expansion does not change the implementation coverage conclusions.

## Maintaining this package

Edit component dispositions in the JSON source, then regenerate the index, CSV
and gap report and individual trace pages from the repository root. Element IDs
and partial mappings are maintained in
`../evidence/component-trace-elements-2026-11-07.json`; the FMT_MSA.3 page remains
manually maintained. Run:

```bash
python docs/security/tools/render_common_criteria_review.py
python docs/security/tools/render_common_criteria_review.py --check
```

The checker validates counts, identifiers, required disposition fields,
source/test existence, solution-anchor coverage and generated consistency. It
does not prove Common Criteria conformance. Review source changes against the
recorded hashes, rerun affected security and browser tests when behavior changes,
and preserve dated evidence rather than rewriting failed/skipped outcomes as
passes. Follow the solution plan's closure record requirements before changing
an open gap's status.

- [11 November: current factor state at login consumption](afta-factor-state-freshness.md).

- [11 November: optional external broker TLS and code trace](afta-external-broker-tls.md).

- [11 November: current account state during MFA login](afta-account-state-freshness.md).

- [11 November: explicit encryption-key startup guard](afta-explicit-encryption-key.md).

- [11 November: stable pending TOTP QR reads](afta-pending-qr-stability.md).

- [13 November: authentication audit record fields](afta-authentication-audit-records.md).

## Audit-record integrity follow-up — 18 November 2026

Selected source rows **27 (`FDP_SDI.2.1`) and 28 (`FDP_SDI.2.2`)** now have [opt-in audit integrity implementation and evidence](afta-audit-record-integrity.md). Preserve the fork repeatable migration, confidential independent signing-key configuration and pre-decode verification when integrating upstream changes. Defaults remain off; do not sign historical records without trusted provenance. Both rows have partial evidence, with rollout and full acceptance open.

- [Row 49: monotonic audit-buffer timing, code and tests](afta-audit-monotonic-delay.md). Trusted-time acceptance remains open.

- [Row 52: concurrent audit-buffer capacity and recovery](afta-audit-buffer-capacity.md). Whole-application fault-tolerance acceptance remains open.

- [Row 52: audit destination failures and retained-event recovery](afta-audit-destination-failure.md). Full fault-tolerance acceptance remains open.

- [Rows 1/52: audit payload serialization failure boundary](afta-audit-payload-failure.md). Full acceptance remains open.

- [Row 48: reject ambiguous audit-message JSON](afta-audit-message-validation.md). Full peer/schema/conflict-policy acceptance remains open.

- [Row 48: audit destination/scope binding](afta-audit-destination-scope.md). Full publisher trust and schema policy remain open.

- [Rows 2/48: audit event type and enum validation](afta-audit-event-type.md). Full audit schema and peer-policy acceptance remain open.

- [Row 20: TOTP validation-owned secret buffer cleanup](afta-totp-validation-buffer.md). Full residual-protection acceptance remains open.

- [Row 20: TOTP enrollment-owned raw seed cleanup](afta-totp-enrollment-buffer.md). Full residual-protection acceptance remains open.

- [Row 46: TOTP failure diagnostics without secret-bearing exceptions](afta-totp-failure-diagnostics.md). Full failure-model acceptance remains open.

- [Row 46: TOTP provisioning QR failure diagnostics](afta-totp-qr-failure.md). Full failure-model acceptance remains open.

- [Row 20: replay fingerprint-owned challenge buffer cleanup](afta-replay-fingerprint-buffer.md). Full residual-protection acceptance remains open.

- [Row 20: TOTP QR-owned buffer cleanup](afta-qr-owned-buffers.md). Full residual-protection acceptance remains open.

- [Row 20: audit payload codec-owned buffer cleanup](afta-audit-codec-buffers.md). Full residual-protection acceptance remains open.

- [Row 20: generated secret character ownership](afta-generated-secret-characters.md). Full residual-protection acceptance remains open.

- [Rows 20/46/48: PKCE S256 failure and derived parameter policy](afta-pkce-failure-policy.md). Remove reserved PKCE extras for generated requests; full acceptance remains open.
