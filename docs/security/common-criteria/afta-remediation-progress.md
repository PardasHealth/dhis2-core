# AFTA remediation implementation progress

## FAU implementation review · 21 December 2026

[Incident recovery and policy changes](FAU_VERIFICATION.md#incident-recovery) passed 53 tests on 21 December.
79 of 79 HIGH criteria have an implemented application control.
[Executor and storage regression](FAU_VERIFICATION.md#executor-and-storage) passed 101 cases.
Hosted CI and operational evaluation remain open. [Acceptance](acceptance.csv) records implementation separately from
[verification gaps](evidence/fau-verification.csv). Requirement pages join
both by permanent ID. The original worksheet assessment is unchanged.
[AE-006 recovery](FAU_RELAY.md#ae-006-incident-recovery) shipped in 07360a8935.
[AE-012](FAU_VERIFICATION.md#password-changes) passed 46 focused cases.
[Common review](FAU_VERIFICATION.md#common-security-review) passed 35 PostgreSQL cases and one MockMvc test.
[Optional reads](FAU_VERIFICATION.md#optional-read-selection) passed 34 cases.
Hosted CI returned no runs for 07360a8935, c6de726ae6 and b2e9f86249. Approval exists, settings access
is unavailable. Compliance remains open. No MEDIUM or LOW FAU entries.

## 19 December 2026 · FAU only

[Local evidence](FAU_VERIFICATION.md#december-19) covers 34 PostgreSQL tests and
five producer tests, including failed clock corrections. GitHub listed no runs
for d99f22b841, 80c3afd7a0 or 06e8adb2ba. Settings require an authenticated administrator.
Review [legacy receipts](FAU_RELAY.md#upgrading-timestamp-only-receipts) before rollout. Continue live producer checks. Historical counts below precede the implementation review.

## 18 December 2026 · FAU only

[Restricted paging](afta-fau-paging-2026-12-18.md) passed 15 query tests and six PostgreSQL tests. GitHub listed no runs for 46dea80144. Cross-route authorization and concurrent changes between page requests remain open.

[Selection validation](afta-fau-selection-2026-12-18.md) passed 28 cases. The [16 December regression](FAU_VERIFICATION.md) remains the baseline for generation and storage. GitHub returned no runs for bc30c0452c. Continue authorized review and readable filtering. Preserve the original checklist and open criteria.

## 16 December 2026 · FAU only

Follow the [FAU progress matrix](FAU_PROGRESS.md) before older instructions. Continue FAU_GEN.1.1 first. Preserve all other work and stop after the selected FAU class. The [local verification record](afta-fau-local-2026-12-16.md) supersedes the earlier pending changelog checks.

Updated: **14 December 2026**. Scope: the [user-selected AFTA checklist](afta-selected-requirements-review.md).
This records implemented changes separately from the remaining requirements.
It is not AFTA/Common Criteria approval or a statement that all listed gaps are closed.

## Risk-based phase

## 16 December 2026 · Verification pending

[69265cbf32](https://github.com/PardasHealth/dhis2-core/commit/69265cbf32ab750d583e730a5dceaf050d0eb519) applies both recovered changes to Java, tests and cc-audit-regression.yml.
Verification remains outstanding for FAU_SAR.2.1-AC-001 and FIA_USB.1.3-AC-001. See [checkpoint](CHECKPOINT.md) for related criteria and tests.

[Resume checkpoint](CHECKPOINT.md) · [Levels review](afta-levels-2026-12-14.md) · [Policy tests](afta-policy-2026-12-14.md) · [Operations tests](afta-operations-2026-12-14.md) · [Transfer tests](afta-transfer-2026-12-14.md) · [Metadata tests](afta-metadata-2026-12-14.md) · [Bulk tests](afta-bulk-2026-12-14.md) · [Export tests](afta-export-2026-12-14.md) · [Aggregate tests](afta-aggregate-2026-12-14.md) · [Tracker writes](afta-flush-2026-12-14.md) · [Tracker access evidence](afta-tracker-2026-12-14.md)

[Criteria](acceptance.csv) cover 82 source rows including the duplicate. 148 HIGH checks remain open, including the 62 approved events. [Three deferrals](DEFERRED_BACKLOG.md) and [blockers](BLOCKERS.md) are tracked separately. Only completed evaluation evidence counts toward compliance. See the [Drive register](https://docs.google.com/spreadsheets/d/1n43C-o0-fu87aID5tHLfHyLJulKo7ntJXGTXnEsr3Jk/edit#gid=20261214).

<!-- AFTA_CURRENT_PROGRESS_START -->

## Current progress snapshot

Latest recorded implementation: **14 December 2026**. Branch: `work`.

**113 distinct implementation commits** are linked to **30/78 primary entries (38.5%)**, plus **1/3 optional entries**. A linked fix records bounded implementation work; every primary entry retains acceptance work.

| Requirement evidence status | Primary entries | Percentage |
| --- | ---: | ---: |
| Partial evidence | 45 | 57.7% |
| Gap / evidence not established | 8 | 10.3% |
| Definition or edition unresolved | 25 | 32.1% |
| Fully closed | 0 | 0.0% |

![Current AFTA manager summary](charts/afta-selected-dashboard.png?v=progress-2026-12-14-113)

![Recorded implementation activity](charts/afta-implementation-progress.png?v=progress-2026-12-14-113)

Implementation activity increases when another distinct code commit is linked with dated evidence. The linked-entry count increases when a previously unlinked primary entry receives a follow-up. Repeated fixes to one entry increase activity without closing its remaining requirements. Evidence status changes only when the assessment supports that change; partial evidence is not a compliance or effort percentage.

### Work recorded on 14 December 2026

Test totals belong to each linked execution record and overlap across fixes; do not sum them as unique tests.

| **Selected source rows** | Implementation | Detailed trace and execution record |
| --- | --- | --- |
| 4 (`FAU_SAR.1.1`), 6 (`FAU_SAR.2.1`), 7 (`FAU_SAR.3.1`) | [242a3649e5](https://github.com/PardasHealth/dhis2-core/commit/242a3649e57da3264d4aaf218a5f6a67c5553d7f) | [Data approval audit review](afta-levels-2026-12-14.md) |
| 48 (`FPT_TDC.1.1`), 55 (`FTA_SSL.4.1`) | [9e2f99eff2](https://github.com/PardasHealth/dhis2-core/commit/9e2f99eff27ad0c444574fc5b6174bc4b4f3c72c) | [Device enrollment and logout callbacks](afta-redirect-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`), 2 (`FAU_GEN.1.2`), 3 (`FAU_GEN.2.1`) | [0587705fac](https://github.com/PardasHealth/dhis2-core/commit/0587705facc5706674fb7998a91807f5f290ca27) | [Emergency access grant records](afta-emergency-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [6baf023ade](https://github.com/PardasHealth/dhis2-core/commit/6baf023adea8f5f3f284055c59c87fd14b967670) | [FAU_GEN.1.1 committed tracker writes](afta-flush-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [c8b4d88ffe](https://github.com/PardasHealth/dhis2-core/commit/c8b4d88ffe61717bdb4067efb90c82c98075fae1) | [FAU_GEN.1.1 tracker access](afta-tracker-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [7ecf336bd4](https://github.com/PardasHealth/dhis2-core/commit/7ecf336bd4ac8c6908819fc8783ddb2291e89525) | [FAU_GEN.1.1 · aggregate operations](afta-aggregate-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [636973ed3b](https://github.com/PardasHealth/dhis2-core/commit/636973ed3b2601415c1e242fa40582cdba776cda) | [FAU_GEN.1.1 · synchronization, applications and context events](afta-operations-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [05f3262ddc](https://github.com/PardasHealth/dhis2-core/commit/05f3262ddcc036b372aa1d8743e69fceb2a125be) | [FAU_GEN.1.1-AC-037 · patient export](afta-export-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [ffa0da2765](https://github.com/PardasHealth/dhis2-core/commit/ffa0da27653e8b30f03769580392989e9eeacc57) | [FAU_GEN.1.1-AC-044 and FAU_GEN.1.1-AC-045](afta-bulk-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [dc097bce73](https://github.com/PardasHealth/dhis2-core/commit/dc097bce732795a04f0e7902be51b99132bc049d) | [FAU_GEN.1.1-AC-053 · metadata transfers](afta-transfer-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`) | [3dbe0d8ff0](https://github.com/PardasHealth/dhis2-core/commit/3dbe0d8ff0ecef268e2931bac4d0ee670ad7bae3) | [FAU_GEN.1.1-AC-062 · password policy denial](afta-policy-2026-12-14.md) |
| 2 (`FAU_GEN.1.2`), 3 (`FAU_GEN.2.1`), 48 (`FPT_TDC.1.1`) | [c381393901](https://github.com/PardasHealth/dhis2-core/commit/c38139390174b771c6bd93be1a0cbc6b34ba2542) | [JMS actor type validation](afta-actor-2026-12-14.md) |
| 1 (`FAU_GEN.1.1`), 2 (`FAU_GEN.1.2`), 3 (`FAU_GEN.2.1`) | [cf7b80c7cc](https://github.com/PardasHealth/dhis2-core/commit/cf7b80c7cccf8524ed601115d96f3e7d72b623b5) | [Metadata audit completion and attribution](afta-metadata-2026-12-14.md) |
| 4 (`FAU_SAR.1.1`), 6 (`FAU_SAR.2.1`) | [64126de4b8](https://github.com/PardasHealth/dhis2-core/commit/64126de4b82a56937f08c8cdd4d414188a87142b) | [Tracked-entity audit review](afta-review-2026-12-14.md) |

### Remaining gaps and acceptance

**8 primary entries remain Gap.** Existing bounded fixes remain linked; the following acceptance work is still open.

| **Selected source row** | Requirement | Remaining acceptance |
| --- | --- | --- |
| 20 | `FDP_RIP.2.1` | Define the protected resources and platform boundary; demonstrate allocation/deallocation protection for memory, files, media, replicas and backups. The linked buffer-hygiene changes do not establish complete protected-resource coverage. |
| 48 | `FPT_TDC.1.1` | Define trusted peers, attribute schemas and conflict/precedence rules; verify contradictory and malformed security-data exchange. |
| 49 | `FPT_STM.1.1` | Document clock authority, synchronization, access control and allowed drift; test rollback, skew and failure for audit/session/token behavior. |
| 52 | `FRU_FLT.1.1` | Define required degraded functions/fault classes; demonstrate service/data behavior under the chosen database, broker, disk and node failures. |
| 56 | `FTA_TAH.1.1` | Confirm this AFTA element definition and demonstrate its required user-visible history, timing and preservation/acknowledgement rules. Existing last-login storage alone is insufficient. |
| 57 | `FTA_TAH.1.2` | Confirm this AFTA element definition and demonstrate its required user-visible history, timing and preservation/acknowledgement rules. Existing last-login storage alone is insufficient. |
| 58 | `FTA_TAH.1.3` | Confirm this AFTA element definition and demonstrate its required user-visible history, timing and preservation/acknowledgement rules. Existing last-login storage alone is insufficient. |
| 59 | `FTA_TSE.1.1` | Select the required user/time/location/provider conditions and prove every allowed/denied session-establishment path. |

The **25 unresolved primary entries** need the exact AFTA clauses, edition or selections. The **45 partial entries** still need their remaining coverage, deployment and acceptance proof. Rows 27–28 have partial evidence for the consolidated audit-table control; their complete acceptance remains open.

Use the [selected assessment](afta-selected-requirements-review.md), [row-by-row code/test register](afta-requirement-traceability.md) and [authoritative checklist data](../evidence/afta-selected-checklist-2026-11-07.json) for every entry and its exact evidence boundary. The dated sections below preserve the implementation history.

<!-- AFTA_CURRENT_PROGRESS_END -->

## 9 December 2026 follow-up: ownership-transfer canonical collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-036 explicit manager subset.** [64 passing cases](afta-tracker-ownership-transfer-dual-sink.md) add independent canonical sinks, distinct enclosing outcomes and native matching file/database/owner/history SQL checks. Activity rises to **99 implementation commits**; **26 event IDs** now retain some bounded both-sink evidence. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**; broader acceptance remains open.


## 9 December 2026 follow-up: ownership-transfer producer foundation

**Selected source row: 1 (`FAU_GEN.1.1`), AE-036.** [43 passing producer/compatibility cases](afta-tracker-ownership-transfer-producer.md) add immutable native IDs and normal-return publication while preserving history and failure behavior. Activity rises to **98 implementation commits**; **25 event IDs** retain some bounded both-sink evidence. AE-036 collection is pending. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 9 December 2026 source review: tracker ownership transfer

**Selected source row: 1 (`FAU_GEN.1.1`), AE-036.** [Detailed source review](afta-tracker-ownership-transfer-review.md) separates previous ownership history from explicit transfer-event collection and its initiating actor, with a bounded manager/transaction/file/database verification plan. No implementation or transfer-event acceptance is added: **97 implementation commits**, **25 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 source review: audit configuration changes

**Selected source row: 1 (`FAU_GEN.1.1`), AE-003.** [Detailed source review](afta-audit-configuration-change-review.md) maps file/environment versus mutable in-process changes, cached versus per-event effective settings, read-listener initialization, integrity and log routing. No modification event or both-sink acceptance is added: **97 implementation commits**, **25 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 verification: HTTP Basic authentication

**Selected source row: 1 (`FAU_GEN.1.1`), AE-007/008.** [279 passing PostgreSQL cases](afta-basic-authentication-verification.md) include eight new actual Basic valid/wrong-credential JSON/XML/transaction controls, exact file/database matching and no AE-024 duplicate. Verification-only: **97 implementation commits**, **25 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 follow-up: authentication-required entry point

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 main-chain subset.** [332 passing cases](afta-authentication-entry-point-dual-sink.md) add fixed entry-point scope, preserved JSON/redirect behavior and actual-chain both-sink/transaction controls. Activity rises to **97 implementation commits**; **25 event IDs** retain some bounded both-sink evidence. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**; independent providers/chains/session/deployment acceptance remains open.


## 9 December 2026 source review: authentication entry points

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024.** [Entry-point source review](afta-authentication-entry-point-review.md) identifies the main 401/redirect observation gap and independent Basic, JWT/PAT and authorization-server boundaries. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) now explains checklist row numbers versus event IDs. This adds no implementation or execution acceptance: **96 implementation commits**, **25 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged. Progress charts retain the existing counts.


## 9 December 2026 follow-up: filter and CSRF denials

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 main-chain subset.** [314 passing cases](afta-filter-denial-dual-sink.md) add fixed filter kinds/scope, current-default delegation, real enabled cookie/header/sink/state/transaction controls and default-disabled compatibility. Activity rises to **96 implementation commits**; **25 event IDs** retain some bounded both-sink evidence. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**; broader acceptance remains open.


## 9 December 2026 source review: security-filter denials

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024.** [Source/dependency review](afta-filter-denial-review.md) separates optional CSRF/filter handling from entry-point and session responses, and defines enabled-context runtime checks. No implementation or execution acceptance is added: **95 implementation commits**, **25 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 verification: HTTP denial routing

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024/023.** [265 passing PostgreSQL cases](afta-http-denial-routing-verification.md) include six new native typed-precheck and persisted-Dashboard mixed-report routing checks, no duplicate collection, exact file/database matching and SQL state across commit/rollback. Verification-only: **95 implementation commits**, **25 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 follow-up: cascade report denials

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 E3001 subset.** [300 passing cases](afta-cascade-report-denial-dual-sink.md) add fixed-code cascade observations, native both-sink mixed-target atomic/best-effort/transaction controls and no false observations for allowed apply/dry-run/no-op cases. Activity rises to **95 implementation commits**; **25 event IDs** retain some bounded both-sink evidence. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**; broader acceptance remains open.


## 9 December 2026 follow-up: sharing manage report denials

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 E3014 subset.** [289 passing cases](afta-sharing-manage-denial-dual-sink.md) add safe actor/evaluation observations, synchronous both-sink collection and native unchanged-state/commit/rollback/non-permission-error controls. Activity rises to **94 implementation commits**; **25 event IDs** retain some bounded both-sink evidence. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**; broader acceptance remains open.


## 9 December 2026 follow-up: bounded MVC access denials

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 MVC subset.** [284 passing cases](afta-mvc-access-denial-dual-sink.md) add safe denial observations, synchronous both-sink collection, real limited-user denied/allowed and commit/rollback controls with SQL readback. Activity rises to **93 implementation commits**; **25 event IDs** now have some bounded both-sink evidence. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**; broader acceptance remains open.


## 9 December 2026 source review: unauthorized access attempts

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024.** [Source review](afta-unauthorized-access-review.md) separates MVC forbidden/access-denied handlers, filter responses and report-based permission errors, and defines bounded execution checks. No implementation or runtime acceptance is added: **92 implementation commits**, **24 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 follow-up: manager SQL removal collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023 manager subset.** [293 passing cases](afta-sharing-sql-removal-dual-sink.md) add immutable returned-target publication, distinct SQL scope and matching native file/database completion with SQL and HTTP controls. Activity rises to **92 implementation commits**; **24 event IDs** retain some bounded both-sink evidence. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**; broader acceptance remains open.


## 9 December 2026 follow-up: exact SQL cleanup rows

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023 preparation.** [250 passing PostgreSQL cases](afta-sharing-sql-affected-rows.md) include six new bound-value/exact-target/no-op/transaction checks. Activity rises to **91 implementation commits**; **24 event IDs** retain some bounded both-sink evidence. Per-row SQL publication/collection remains open. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 9 December 2026 follow-up: post-delete validation boundary

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023 preparation.** [246 passing cases and one failing native baseline case](afta-delete-hook-boundary.md) verify sharing preservation after returned deletion errors and retained accepted/rollback behavior. Activity rises to **90 implementation commits**; **24 event IDs** retain some bounded both-sink evidence. Raw-SQL collection remains open. Status stays **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 9 December 2026 verification: HTTP bulk UserGroup sharing

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023.** [240 passing PostgreSQL cases](afta-bulk-sharing-permission-verification.md) include eight new valid/mixed-ID atomic/best-effort/VALIDATE commit/rollback checks, matching file/database records and independent SQL state. Verification-only: **89 implementation commits**, **24 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 verification: mixed-target cascade authorization

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023.** [232 passing PostgreSQL cases](afta-cascade-mixed-permission-verification.md) include four new real limited-user atomic/best-effort commit/rollback checks, matching file/database records and independent allowed/denied target SQL state. Verification-only: **89 implementation commits**, **24 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 verification: native Visualization cascade

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023.** [228 passing PostgreSQL cases](afta-cascade-permission-verification.md) include six new apply/dry-run/no-op commit/rollback checks, actual in-place dirty checking, matching canonical file/database records and independent SQL readback. Verification-only: **89 implementation commits**, **24 bounded event IDs**, **45 partial, 8 gaps, 25 unresolved, 0 closed** remain unchanged.


## 9 December 2026 follow-up: cascade grant-family merge

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023 preparation.** [Eight passing unit cases and one failing baseline case](afta-cascade-grant-merge.md) verify that one cascade invocation merges both grant families. Activity rises to **89 implementation commits**; **24 event IDs** retain some bounded both-sink evidence. This suite adds no sink acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 9 December 2026 follow-up: sharing permission-field requests

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, supported ORM subset.** [267 passing cases](afta-sharing-permission-dual-sink.md) add safe field flags/counts and separate completion in both sinks, with native typed/legacy/direct state checks, automatic flush and no-change/rejection controls. Activity rises to **88 implementation commits**; **24 event IDs** now have some bounded both-sink evidence. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Other paths, effective authorization and production recovery remain open.


## 8 December 2026 follow-up: legacy sharing validation

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, legacy validation preparation.** [223 passing cases and native four-failure baseline](afta-legacy-sharing-validation-boundary.md) verify committed-409 state protection, owner/mask normalization and valid outcomes. Activity rises to **87 implementation commits**; bounded both-sink coverage stays **23 IDs** because no AE-023 producer is added. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Other paths, safe event generation and production acceptance remain open.


## 7 December 2026 follow-up: typed sharing validation

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, validation preparation.** [216 passing cases and earlier eight-failure baseline](afta-sharing-validation-boundary.md) verify rejection before entity changes/persistence and retained valid outcomes. Activity rises to **86 implementation commits**; bounded both-sink coverage stays **23 IDs** because no AE-023 producer is added. Primary status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Legacy/bulk/cascade/SQL, safe explicit event generation and production acceptance remain open.


## 7 December 2026 verification: job exception and cancellation

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056.** [184 passing PostgreSQL/file cases](afta-job-exception-cancellation-verification.md) add four exception/controlled cancellation enclosing-outcome checks with matching start/finish records and private-marker exclusions. Notifications and the controlled resolver are mocked; background/concurrent and production acceptance remain open. Activity remains **85 implementation commits**, bounded coverage **23 event IDs**, status **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 follow-up: exact committed job finishes

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056, native finish subset.** [222 passing cases](afta-job-finish-dual-sink.md) add exact requested/returned status, cancellation-flag override, enclosing commit/rollback/no-op and actual-runner finish file/database evidence, plus H2 compatibility. Activity rises to **85 implementation commits**; bounded event coverage remains **23 IDs**. Primary status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Active/concurrent cancellation, other paths and production acceptance remain open.


## 7 December 2026 verification: actual scheduled-job runner

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056.** [168 passing PostgreSQL/file cases](afta-job-runner-native-verification.md) include four actual-runner successful/reported-failure commit/rollback checks. Exact start records match both sinks and SQL confirms execution outcome separately. No production change: activity remains **84 implementation commits**, bounded coverage **23 event IDs**, status **45 partial, 8 gaps, 25 unresolved, 0 closed**. Finish/failure/cancellation auditing and production acceptance remain open.


## 7 December 2026 follow-up: committed job starts

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056, accepted-start subset.** [185 passing cases](afta-job-start-dual-sink.md) include native immediate file/database readback through enclosing commit/rollback and repeated-admission controls. Activity increases to **84 implementation commits**; **23 approved IDs** now have some bounded both-sink evidence. Primary status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Actual execution, finish/failure/cancellation and production recovery remain open.


## 7 December 2026 verification: scheduled-job runner

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056.** [Nine passing runner decision cases](afta-job-runner-verification.md) verify control flow with mocked collaborators. Production behavior, implementation activity (83 commits), bounded both-sink event coverage (22 IDs) and acceptance counts are unchanged. Safe transition collection, native SQL outcomes and matching file/database evidence remain open.


## 7 December 2026 follow-up: job configuration requests

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-055, entity/metadata CRUD subset.** Collect safe job/caller UID/op requests and separate completion in both sinks without parameters or credentials. [249 passing tests, native disabled-job service/HTTP commit/rollback and role/group compatibility](afta-job-configuration-dual-sink.md) are recorded. Activity increases to **83 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty-two approved IDs now have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 follow-up: security setting deletions

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-054, five-key deletion subset.** Collect actual deleted names without values, preserving total row counts and separate completion in both sinks. [200 passing tests, native service/empty-value PUT/HTTP commit/rollback and mapped H2 compatibility](afta-security-setting-deletes-dual-sink.md) are recorded. Activity increases to **82 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty-one approved IDs have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 follow-up: security-setting PUT writes

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-054, five-key PUT subset.** Collect safe key/positive-row observations and completion in both sinks without values. [171 passing tests, native service/HTTP commit/rollback, repeated/mixed-map and rejected-request controls](afta-security-setting-writes-dual-sink.md) are recorded. Activity increases to **81 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty-one approved IDs now have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 verification: HTTP replication

**Selected source row: 1 (`FAU_GEN.1.1`). Approved events: AE-016 and AE-022.** [123 passing PostgreSQL/file cases](afta-http-replication-verification.md) include seven new HTTP security-chain commit/rollback and rejected-request controls. No production behavior changed, so activity remains **80 implementation commits** and linked coverage **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**; chart counts are unchanged. Group-bearing/partial-failure/concurrent flows, denial-event collection and production recovery remain open.


## 7 December 2026 follow-up: SQL replication account creation

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-016, SQL replication creation subset.** Collect positive SQL account insert results with safe UID/count arguments and separate completion in both sinks. [164 passing tests, native store/service commit/rollback, zero-row/repeated-save controls and remaining acceptance](afta-account-sql-copy-dual-sink.md) are recorded. Activity increases to **80 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty approved IDs have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 follow-up: SQL role-membership copying

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, SQL role-copy subset.** Collect actual inserted role rows, separate source/target UIDs and completion in both sinks. [184 passing tests, native store/replication commit/rollback/no-op, H2 compatibility and remaining acceptance](afta-role-membership-copy-dual-sink.md) are recorded. Activity increases to **79 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty approved IDs have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Raw-SQL replication account creation remains separate unverified AE-016 work.


## 7 December 2026 follow-up: bulk user-role membership deletion

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, bulk user-role deletion subset.** Collect actual deleted role row identities/counts and completion in both sinks. [166 passing tests, native store/user-delete commit/rollback/no-op, H2 compatibility and remaining acceptance](afta-bulk-role-membership-dual-sink.md) are recorded. Activity increases to **78 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty approved IDs have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 follow-up: bulk user-group membership deletion

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, bulk user-group deletion subset.** Collect actual deleted pair identities and completion in both sinks. [144 passing tests, native store/user-delete commit/rollback/no-op, H2 compatibility and remaining acceptance](afta-bulk-group-membership-dual-sink.md) are recorded. Activity increases to **77 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty approved IDs have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 follow-up: initial native user role assignments

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, initial native user role-set subset.** Collect insert-action role UIDs with explicit scope and completion in both sinks. [142 passing tests, native HTTP/direct creation commit/rollback and remaining acceptance](afta-initial-role-assignment-dual-sink.md) are recorded. Activity increases to **76 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty approved IDs have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 follow-up: existing role-assignment deltas

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, existing role-set subset.** Collect safe UID identity differences and enclosing completion in both sinks. [124 passing tests, native HTTP/update/merge/internal commit/rollback and remaining acceptance](afta-role-assignment-dual-sink.md) are recorded. Activity increases to **75 implementation commits**, while linked coverage remains **28/78 primary entries**. Twenty approved IDs have some bounded both-sink evidence, not full acceptance. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 7 December 2026 source review: role assignments

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022.** The [role-assignment review](afta-role-assignment-review.md) traces the owning Hibernate collection, metadata-import bypass and cache-listener boundary, and specifies the next native acceptance matrix. This is documentation/source review, not a new implementation fix or runtime verification. Activity remains **74 implementation commits**; status counts and charts are unchanged.

## 7 December 2026 follow-up: SQL group-membership changes

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-022, group-membership SQL subset.** Record positive pair changes and canonical transaction outcomes without member-list serialization. [101 passing tests completed 6 December, native commit/rollback/no-op evidence and remaining acceptance](afta-group-membership-dual-sink.md) are recorded. Twenty approved IDs have some bounded both-sink evidence, not full acceptance. Activity increases to **74 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 6 December 2026 follow-up: account enable/disable flags

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-019.** Observe safe Hibernate flag-change snapshots and collect completion records in both sinks. [88 passing tests, native enable/disable path/commit/rollback evidence and remaining acceptance](afta-account-status-completion-dual-sink.md) are recorded. Nineteen approved IDs have some bounded both-sink evidence, not full acceptance. Activity increases to **73 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 6 December 2026 follow-up: role and group CRUD

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-020 and AE-021.** Record safe kind/UID CRUD requests and transaction outcomes in both sinks. [135 passing tests, native HTTP/service commit/rollback and remaining acceptance](afta-role-group-mutation-dual-sink.md) are recorded. Eighteen approved IDs have some bounded both-sink evidence, not full acceptance. Activity increases to **72 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 6 December 2026 follow-up: user-account modifications

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-017.** Record safe update/merge/internal/metadata requests with transaction outcomes in both sinks. [74 passing tests, native profile commit/rollback and token regression evidence](afta-user-account-modification-dual-sink.md) are recorded. Sixteen approved IDs have some bounded both-sink evidence, not full acceptance. Activity increases to **71 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 6 December 2026 follow-up: user-account creation and deletion

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-016 and AE-018.** Add safe lifecycle snapshots to user-store and metadata-import paths and collect transaction outcomes in both sinks. [53 passing tests, native HTTP/service evidence and remaining acceptance](afta-user-account-lifecycle-dual-sink.md) are recorded. Fifteen approved IDs have some bounded both-sink evidence, not full acceptance. Activity increases to **70 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 6 December 2026 follow-up: two-factor configuration changes

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-015.** Stage safe enrollment/enable/reset snapshots and collect transaction outcomes in both sinks. [67 passing tests, native TOTP/self/privileged-reset evidence and remaining acceptance](afta-two-factor-mutation-dual-sink.md) are recorded. Thirteen approved IDs have some bounded both-sink evidence, not full acceptance. Activity increases to **69 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 6 December 2026 follow-up: token creation and revocation

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-014.** Separate token-store and metadata-import snapshots with synchronous completion collection cover HTTP and direct-service paths without bearer material. [45 passing tests, code and remaining acceptance](afta-token-mutation-dual-sink.md) are recorded. Twelve approved IDs have some bounded both-sink evidence, not full acceptance. Activity increases to **68 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: session destruction notifications

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-013.** Add safe canonical observation of existing session-destruction notifications, with available native UID association and cleanup-preserving failures. [32 passing tests, code, fixture scope and remaining deployment work](afta-session-destruction-dual-sink.md) are recorded. Eleven approved IDs now have some bounded both-sink evidence, not full acceptance. Activity increases to **67 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: password restore transaction records

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-012.** Add safe internal-restore stage metadata and canonical collection of enclosing transaction outcomes. [45 passing tests, code, fixture scope and remaining deployment work](afta-password-restore-dual-sink.md) are recorded. Ten approved IDs now have some bounded both-sink evidence, not full acceptance. Activity increases to **66 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: truthful password-restore outcomes

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event under review: AE-012.** Reject an empty internal-password no-op before proof consumption and false success. [20 passing tests, two failing-parent cases and remaining collection work](afta-password-restore-empty-input.md) are recorded. Activity increases to **65 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Nine other approved IDs retain bounded both-sink evidence; this safeguard adds no reset audit record or newly accepted collection ID.


## 5 December 2026 follow-up: observed explicit counter unlocks

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-011.** Use atomic local/Redis removal to observe an actual locked-counter reset, then collect one canonical record in both sinks. [57 passing tests, code and remaining path/deployment work](afta-login-unlock-dual-sink.md) are recorded. Nine approved IDs now have some bounded both-sink evidence, not full acceptance. Activity increases to **64 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: login-lockout threshold collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-010.** Add one post-commit counter-threshold signal and canonical logs/database collection with concurrency/retry controls. [32 passing tests, code and remaining path/deployment work](afta-login-lockout-dual-sink.md) are recorded. Eight approved IDs now have some bounded both-sink evidence, not full acceptance. Activity increases to **63 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: synchronous authentication collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-007, AE-008, AE-009.** Prevent an async multicaster from deferring the canonical collector. [27 passing tests, four failing-parent checks and scope limits](afta-authentication-synchronous-collection.md) are recorded. Activity increases to **62 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. No additional event ID gains full or both-sink acceptance from this dispatch fix.


## 5 December 2026 follow-up: safe consumer failure diagnostics

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-006.** Remove private storage/provider causes from processing diagnostics and preserve broker redelivery/recovery. [16 passing tests, two failing-parent regressions and remaining collection work](afta-audit-consumer-failure-diagnostics.md) are recorded; AE-003 configuration modification remains open after reader-path review. Activity increases to **61 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. No additional event receives full or both-sink acceptance from this diagnostic fix.


## 5 December 2026 follow-up: audit-log access and deletion

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-004, AE-005.** Add canonical audit-table operation records in both sinks, distinguish commit/rollback and verify actual file/PostgreSQL collection without recursion. [94 passing tests, code and remaining path/deployment work](afta-audit-log-management.md) are recorded. Seven approved IDs now have some bounded both-sink evidence; none is declared fully accepted by that count. Activity increases to **60 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: lifecycle records in both sinks

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-001, AE-002.** Add synchronous typed boundaries and canonical log/database collection; verify actual file readback and PostgreSQL persistence, including async safety and teardown order. [60 passing tests, code and limits](afta-lifecycle-dual-sink.md) are recorded. Five approved IDs now have some controlled both-sink evidence; full event/provider/deployment acceptance remains open. Activity increases to **59 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: authentication records in both sinks

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-007, AE-008, AE-009.** Add matching canonical log/database records, independent persistence and missing JSON-login precheck failure events. [67 passing unit/PostgreSQL HTTP/H2 tests, code and limits](afta-authentication-dual-sink.md) are recorded. Three approved IDs gain controlled both-sink evidence; full provider and deployment acceptance remains open. Activity increases to **58 implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 decision: approved FAU_GEN.1.1 event list and sinks

**Selected source row: 1 (`FAU_GEN.1.1`).** The user supplied and approved [62 events, AE-001–AE-062](afta-fau-gen-1-1-approved-events.md), and selected **both logs and the audit database** for every event. The original capability/configuration classifications are preserved separately from verification. The event-list decision is now resolved; both-sink implementation and acceptance must be verified per event. This documentation update leaves activity at **57 implementation commits** and status at **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 5 December 2026 follow-up: absent switch-target audit records

**Selected source row: 1 (`FAU_GEN.1.1`).** Prevent null target details from aborting switch-user audit generation, preserving existing actor/address fields and escaping. [25 passing tests, code and limits](afta-switch-user-audit-target.md) are recorded. Activity increases to **57 distinct implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Full selected event coverage and deployed collection remain open.


## 5 December 2026 follow-up: audit-context lifecycle records

**Selected source row: 1 (`FAU_GEN.1.1`).** Emit own-context timestamped/correlated lifecycle records with duplicate, child-context and failure controls; record close requests before destruction. [37 passing tests, code and limits](afta-audit-context-lifecycle.md) are recorded. Activity increases to **56 distinct implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**. Full selected event coverage and deployed lifecycle collection remain open.


## 5 December 2026 follow-up: audit-generation survey and event selection

**Selected source row: 1 (`FAU_GEN.1.1`).** Survey authentication/object generation and remaining event/lifecycle evidence; fix locale-dependent `audit.api` lookup so explicit READ, DISABLED and invalid selections retain their meaning. [27 passing tests, code and limits](afta-audit-generation-survey.md) are recorded. Activity increases to **55 distinct implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 1 December 2026 follow-up: impersonation target admission

**Selected source rows: 38 (`FIA_USB.1.2`), 59 (`FTA_TSE.1.1`).** Apply the existing Spring account-status checker before creating switched authentication; invalid targets reject without changing the caller identity. [22 passing unit/H2 HTTP tests, code and limits](afta-impersonation-account-status.md) are recorded. Activity increases to **54 distinct implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 1 December 2026 follow-up: linked-account logout identity

**Selected source rows: 37 (`FIA_USB.1.1`), 38 (`FIA_USB.1.2`), 39 (`FIA_USB.1.3`).** Bind logout selection to authenticated UID and current linked-group membership; ignore forged/stale acting usernames and keep redirects local. [27 passing unit/H2 tests, code and limits](afta-linked-logout-identity.md) are recorded. Activity increases to **53 distinct implementation commits**, while linked coverage remains **28/78 primary entries**. Status remains **45 partial, 8 gaps, 25 unresolved, 0 closed**.


## 30 November follow-up: keystore-owned password characters

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear four owned store/entry-password character copies on success/failure, preserving borrowed inputs and returned keys. [Code, eight baseline failures, 25 passing final unit cases and real PKCS12/RSA compatibility](afta-keystore-password-buffers.md) are recorded. Activity reaches **52 implementation commits across 28/78 primary entries**, plus one optional entry. Status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 30 November follow-up: JWT failure diagnostics and issuer routing

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Replace caught parser/decoder messages and causes with fixed authentication errors, preserving failure classes; reject blank issuers before registry lookup. [Code, failing unit/HTTP baselines, 100 passing final tests and compatibility limits](afta-jwt-failure-diagnostics.md) are recorded. Activity reaches **51 implementation commits across 28/78 primary entries**, plus one optional entry. Status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 30 November follow-up: JWT issuer registration freshness

**Selected source rows: 48 (`FPT_TDC.1.1`), 59 (`FTA_TSE.1.1`, related provider-admission boundary).** Recheck the current registration on every JWT manager resolution; evict removed issuers and rebuild for replacement objects. [Code, failing unit/signed-token baselines, 81 passing final checks and operational limits](afta-jwt-registration-freshness.md) are recorded. Activity reaches **50 implementation commits across 28/78 primary entries**, plus one optional entry. Status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 29 November follow-up: interactive OIDC user mapping

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Validate configuration and the post-Spring mapping value before local lookup; replace claim-bearing error/debug text with fixed diagnostics. [Code, 23 baseline failures, 39 passing final checks and framework/deployment limits](afta-oidc-user-mapping.md) are recorded. Activity reaches **49 implementation commits across 28/78 primary entries**, plus one optional entry. Status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 29 November follow-up: JWT mapping-claim validation

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Validate the mapping key and nonblank string before user lookup; replace unchecked casts and claim-bearing rejection messages with controlled fixed errors. [Code, failing unit/signed-token baselines, 69 passing final checks and compatibility](afta-jwt-mapping-claims.md) are recorded. Activity reaches **48 implementation commits across 28/78 primary entries**, plus one optional entry. Status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 29 November follow-up: JWT local account admission

**Selected source rows: 36 (`FIA_UAU.5.2`), 59 (`FTA_TSE.1.1`, related bearer-admission boundary).** Require a mapped JWT account to be enabled and non-expired before creating its principal; recheck through cached managers. [Code, failing unit/signed-token baselines, 33 passing final checks and acceptance limits](afta-jwt-account-state.md) are recorded. Activity reaches **47 implementation commits across 28/78 primary entries**, plus one optional entry. Status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 28 November follow-up: OIDC authorization security parameters

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Reject generic extras for state, nonce, client identity, redirect, response type and scope before returning a request. [Code, 48 failing baseline cases, 78 passing final checks and deployment compatibility](afta-oidc-authorization-parameters.md) are recorded. Activity reaches **46 implementation commits across 27/78 primary entries**, plus one optional entry. Status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November follow-up: PKCE failure and parameter policy

**Selected source rows: 20 (`FDP_RIP.2.1`), 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Generated PKCE fails closed on S256 downgrade, rejects reserved extra overrides and clears custom verifier bytes. [Code, 22 passing checks and operator compatibility requirements](afta-pkce-failure-policy.md) are recorded. Statuses remain Gap/Partial/Gap. Activity now records **45 implementation commits across 27/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November gap follow-up: generated secret characters

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear email-code and shared secure-token wrapper-owned random characters after conversion; retain output strings, expiry and caller character ownership. [Code and 76 passing checks](afta-generated-secret-characters.md) are recorded. Row 20 remains Gap. At this follow-up, activity reached **44 implementation commits across 27/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November gap follow-up: audit codec buffers

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear codec-owned plaintext and current compressed output allocations, preserving caller payloads and legacy error/conversion behavior. [Code, 40 unit checks and 25 PostgreSQL/JMS checks](afta-audit-codec-buffers.md) are recorded. Row 20 remains Gap. At this follow-up, activity reached **43 implementation commits across 27/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November gap follow-up: QR-owned buffers

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear temporary QR UTF-8 input, current PNG backing allocation and owned bit matrix, preserving returned PNG and existing error/normalization behavior. [Code and 66 passing checks](afta-qr-owned-buffers.md) are recorded. Row 20 remains Gap. At this follow-up, activity reached **42 implementation commits across 27/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November gap follow-up: replay fingerprint challenge bytes

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear the fingerprint-owned UTF-8 challenge array after digest success/failure, retaining digest and replay behavior. [Code, 59 unit checks and 13 PostgreSQL replay checks](afta-replay-fingerprint-buffer.md) are recorded. Row 20 remains Gap. At this follow-up, activity reached **41 implementation commits across 27/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November follow-up: TOTP QR failure diagnostics

**Selected source row: 46 (`FPT_FLS.1.1`).** Preserve checked QR-generation failure response (E3026 and empty image) while omitting exception diagnostics that could carry the provisioning URI. [Code and 53 passing checks](afta-totp-qr-failure.md) include real PNG decode compatibility. Row 46 remains Partial evidence. At this follow-up, activity reached **40 implementation commits across 27/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November follow-up: TOTP failure diagnostics

**Selected source row: 46 (`FPT_FLS.1.1`).** Preserve proof rejection while emitting fixed decoder/verifier failure diagnostics without attached exceptions. [Code and 50 passing checks](afta-totp-failure-diagnostics.md) are recorded. Row 46 remains Partial evidence. At this follow-up, activity reached **39 implementation commits across 27/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 23 November gap follow-up: TOTP enrollment raw seed

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear enrollment-owned random seed bytes after encoding or encoder failure, before user mutation/persistence. [Code and 48 passing checks](afta-totp-enrollment-buffer.md) are recorded. Row 20 remains Gap. At this follow-up, activity reached **38 implementation commits across 26/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 21 November gap follow-up: TOTP validation secret bytes

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear the helper-owned decoded TOTP precheck array on accepted/rejected input, preserving independent OTP-library verification. [Code and 44 passing checks](afta-totp-validation-buffer.md) are recorded. Row 20 remains Gap. At this follow-up, activity reached **37 implementation commits across 26/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 21 November gap follow-up: audit event type and enums

**Selected source rows: 2 (`FAU_GEN.1.2`) and 48 (`FPT_TDC.1.1`).** Reject numeric type/scope enums and require event type before audit sinks. [Code, 51 unit checks and four PostgreSQL/JMS checks](afta-audit-event-type.md) are recorded. Statuses remain Partial and Gap. At this follow-up, activity reached **36 implementation commits across 26/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 21 November gap follow-up: audit destination/scope binding

**Selected source row: 48 (`FPT_TDC.1.1`).** All four receiving audit consumers now reject mismatched/missing scopes and null root records before sinks run. [Code, 35 unit checks and four PostgreSQL/JMS checks](afta-audit-destination-scope.md) are recorded. Full publisher trust/schema policy remains Gap. At this follow-up, activity reached **35 implementation commits across 26/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 21 November gap follow-up: audit message ambiguity

**Selected source row: 48 (`FPT_TDC.1.1`).** Reject duplicate fields and trailing JSON before audit sinks, without changing the shared mapper. [Code, 11 unit checks and four PostgreSQL/JMS checks](afta-audit-message-validation.md) are recorded. Full peer/schema/conflict policy remains Gap. At this follow-up, activity reached **34 implementation commits across 26/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 21 November gap follow-up: audit payload failures

**Selected source rows: 1 (`FAU_GEN.1.1`) and 52 (`FRU_FLT.1.1`).** Serialization errors now stop publication instead of producing a null payload, with a fixed failure marker that excludes serializer exception details. [Code and 30 passing tests](afta-audit-payload-failure.md) cover all scopes and both direct/buffered paths. Statuses remain Partial and Gap. At this follow-up, activity reached **33 implementation commits across 25/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 21 November gap follow-up: audit destination failures

**Selected source row: 52 (`FRU_FLT.1.1`).** Missing or blank destinations now propagate publication failure, allowing the optional scheduler to retain the pending event. [Code and 19 passing tests](afta-audit-destination-failure.md) include retry after in-process mapping repair. Row 52 remains Gap. At this follow-up, activity reached **32 implementation commits across 25/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 18 November gap follow-up: concurrent audit-buffer capacity

**Selected source row: 52 (`FRU_FLT.1.1`).** Made optional audit-buffer capacity and duplicate admission atomic with processing/requeue. A pre-fix concurrent run reached 202 entries against the 200 limit; all 12 queue/scheduler cases pass after the fix. See the [code trace and evidence](afta-audit-buffer-capacity.md). Row 52 remains Gap. At this follow-up, activity reached **31 implementation commits across 25/78 primary entries**, plus one optional entry; status stays **45 partial, 8 gaps, 25 unresolved; 0 closed**.

## 18 November gap follow-up: monotonic audit-buffer delays

**Selected source row: 49 (`FPT_STM.1.1`).** Corrected expiry ordering and wall-clock-dependent elapsed time in the optional audit buffer. [Eight tests and code trace](afta-audit-monotonic-delay.md) cover queue expiry and scheduler retry compatibility. Row 49 remains Gap; current status totals stay **45 partial, 8 gaps, 25 unresolved; 0 closed**. At this follow-up, activity reached **30 implementation commits across 24/78 primary entries**, plus one optional entry.

## 18 November gap follow-up: audit-record integrity

**Selected source rows: 27 (`FDP_SDI.2.1`) and 28 (`FDP_SDI.2.2`).** Implemented opt-in keyed integrity tags for the consolidated `audit` table, verification before decoding, ERROR alerts and blocked reads/counts on tampering. See the [code, execution evidence and rollout conditions](afta-audit-record-integrity.md). Both rows move **Gap → Partial evidence**; default-off deployment, trusted legacy-history migration, other audit stores and remaining acceptance stay open. Current primary status: **45 partial, 8 gaps, 25 unresolved; 0 closed**. At this follow-up, linked activity reached **29 commits across 23/78 primary entries**, plus one optional entry.

## 18 November gap follow-up: generation-owned token storage

**Selected source row: 20 (`FDP_RIP.2.1`).** Token generation now clears its
random-code/checksum components after assembly or failure, and clears assembled
plaintext when wrapper creation fails before ownership transfer. Successfully
returned plaintext remains available to the caller. See the
[generation ownership trace](afta-token-generation-buffer-hygiene.md).
Row 20 stays Gap; full physical/runtime/storage residual protection is unproven.
This adds another implementation commit to the same linked primary entry.

## 16 November gap follow-up: hash/CRC encoding storage

**Selected source row: 20 (`FDP_RIP.2.1`).** SHA-256/SHA-512 string/character
helpers and CRC processing now clear their own encoded plaintext storage. Caller
byte/character inputs retain their ownership contract. Real digest vectors and
token checks retain compatibility coverage; see the [UTF-8 buffer trace](afta-hash-crc-buffer-hygiene.md).
This is best-effort buffer hygiene; row 20 stays Gap. The commit count rises for
an already linked row, without increasing the distinct primary-entry count.

## 16 November gap follow-up: validator-owned token copies

**Selected source row: 20 (`FDP_RIP.2.1`).** Both token checksum validators
now clear their extracted code/checksum arrays after valid, rejected and throwing
validation outcomes, retaining caller-owned input. See the
[six-case lifecycle trace](afta-token-checksum-buffers.md). Row 20 stays Gap: this
is best-effort buffer hygiene, not a JVM or full protected-resource erasure proof.
This adds a commit to an already linked row rather than another covered entry.

## 16 November gap follow-up: resolver-owned raw-token buffer

**Selected source row: 20 (`FDP_RIP.2.1`).** The resolver overwrites its mutable
raw-token array after checksum/hash processing on success and failure. See the
[buffer lifecycle trace and four baseline cases](afta-token-secret-buffer.md).
This is best-effort hygiene only; immutable request/runtime copies and the
complete memory/file/media/replica/backup boundary remain unproven. Row 20 stays
**Gap / evidence not established**. The progress chart records the bounded work
without changing the full-requirement evidence/closure totals.

## 16 November follow-up: token failure boundary

**Selected source rows: 1 (`FAU_GEN.1.1`), 29 (`FIA_AFL.1.1`).**
The token filter now handles only its own token-processing exceptions as token
rejections. Success publication and downstream processing run outside that catch.
See the [per-row boundary trace](afta-token-failure-boundary.md). Both rows remain partial.

## 16 November follow-up: OIDC event UID binding

**Selected source rows: 29 (`FIA_AFL.1.1`), 37 (`FIA_USB.1.1`),
38 (`FIA_USB.1.2`), 39 (`FIA_USB.1.3`).** The listener resolves mapped principals
by UID and retains that entity for success bookkeeping; failures use its current
name. Missing/deleted mapped owners have no name fallback. See the
[per-row change trace](afta-oidc-event-uid-binding.md). All four rows remain partial.

## 16 November follow-up: login success connection context

The replacement success token now retains request address/session context, using
a copied factor-details object with the submitted OTP cleared. The incoming
request object remains unchanged. See the [success-context trace](afta-login-success-context.md).
This supports row 2; full audit content and deployment acceptance remain open.

## 16 November follow-up: rejected MFA proof events

The publisher explicitly maps the custom MFA rejection exception to a credential
failure event, enabling existing audit and atomic account-counter listeners.
Successful email challenge issuance remains separate. See the
[publisher and HTTP lockout trace](afta-mfa-failure-events.md).
Selected rows 1–3, 29–30 and 36 remain partial; complete failure policy is open.

## 16 November follow-up: email login challenge UID

The login provider now routes email challenge issuance by the principal UID.
Missing/deleted owners fail without a mutable-name fallback, while the existing
entity helper retains the selected recipient and secret update. See the
[login UID trace and regression scope](afta-login-email-challenge-uid.md).
Rows 36–39 remain partial; issuance state races and full policy remain open.

## 16 November follow-up: email disable challenge identity

The empty-code email MFA disable branch now retains its selected account through
verified-email checks, challenge generation, delivery and persistence, avoiding
a repeated mutable-name lookup. See the [target-continuity trace](afta-email-challenge-identity.md).
Rows 37–39 remain partial; other caller and same-account race limits remain open.

## 16 November follow-up: TOTP provisioning URI

The provisioning generator now percent-encodes issuer, account and secret values
to keep URI delimiters inside their data components. See the
[code, parser regressions and execution evidence](afta-totp-provisioning-uri.md).
This supports rows 35–36 without closing the full mechanism requirements.

## 15 November follow-up: current-user and MFA UID binding

Rows 29 and 37–39 have a concrete name-reuse fix. Persisted current-user entity
arguments now follow the authenticated UID, and self-MFA handlers pass that entity
to the service without repeating name resolution. Reset retains its selected
entity, and failed-disable counting uses the target's current name. Required
missing owners are denied without a namesake fallback. See the
[identity-routing trace and baseline HTTP reproduction](afta-current-user-uid-binding.md).
Full session/provider attribute freshness and same-account races remain open.

## 15 November follow-up: atomic failure counters

Rows 29 and 30 have a concurrent-counting fix. Login, recovery and MFA-disable
failures now use atomic local/Redis cache updates rather than a separate read
and write. The configured thresholds, feature flag and cache expiry remain.
See the [counter implementation, compatibility and Redis permission requirements](afta-atomic-failure-counters.md).
Complete provider/reset policy and deployed cluster/failover acceptance remain open.

## 15 November follow-up: OIDC event account association

Rows 29 and 37 have a lifecycle-listener fix: optional OIDC HTTP details no
longer interrupt failed/successful-login bookkeeping, and completed OAuth events
use their resolved local DHIS2 identity rather than an external subject name.
Unmapped success events do not mutate a local namesake. See the [bounded event
association trace](afta-oidc-event-account-association.md). Provider acceptance and full selected row definitions remain open; the later
atomic-counter follow-up addresses the separate per-key update race.

## 15 November follow-up: global session invalidation

Row 39 has a concrete revocation fix: global invalidation retains expired
session markers so the session filter can reject an existing session's next
request. The admin sessions API now uses the shared corrected service and retains
its existing authority requirement. See the [implementation and deployment limits](afta-global-session-invalidation.md).
The row remains partial; full selected revocation timing and cross-node/provider
acceptance are not established.

## 15 November follow-up: authentication address provenance

Row 2 has a further audit-field fix: password/MFA and HTTP Basic request details
now use the servlet-resolved connection address instead of raw forwarding headers.
This prevents direct request headers from supplying or erasing that audit field.
See the [address-source trace and proxy compatibility conditions](afta-authentication-address-source.md).
Explicit-value/session constructors and the earlier API-token event fix remain.
The row stays partial pending the selected event policy and deployed evidence.

## 15 November follow-up: API-token failure audit events

Rows 1–3 now have explicit application-event mappings for invalid, expired and
constraint-rejected API tokens. Resolver failures join the same audit path;
resolved owner names and servlet connection details are retained without the
token secret or full account object. Token rejections do not increment password
failure counters. See the [implementation and verification boundary](afta-token-failure-audit.md).
The selected rows remain partial.

## Latest follow-up: authentication audit records

Authentication event logging now retains available failure addresses and Unicode
identities, handles optional details without unsafe casts, and escapes supplied
line/field boundaries consistently. See the [audit-field trace and remaining
storage/policy limits](afta-authentication-audit-records.md).

## 13 November follow-up: token IP constraints and raw forwarding headers

Rows 16, 17 and 19 have a concrete access-control fix: token IP rules now use
the servlet remote address rather than trusting raw `X-Forwarded-For`. Two
baseline assertions reproduce the header-trust defect; all 37 targeted
filter/token/audit-review cases pass with the fix. Proxy deployments need trusted
server-side client-address resolution before accepting IP-constrained tokens.
See the [implementation, compatibility notes and execution evidence](afta-token-ip-constraints.md).
The selected rows remain partial.

## 13 November follow-up: audit-review paging and optional filters

Selected rows 4, 5 and 7 have two concrete controller fixes: requested paging
now reaches the audit query and response metadata; omitting the optional entity
filter no longer causes a null-pointer exception. Seven new cases reproduce six
failed assertions and one error on the preceding controller. With the fixes,
all 30 targeted audit-review and token cases pass. See the
[code/test trace, dated evidence and remaining acceptance](afta-audit-review-paging.md).
The rows remain partial; complete AFTA fit is not asserted.

## 12 November follow-up: stable PAT owner binding

Rows 37–39 now have a concrete identity-binding fix: a token's reloaded account
must have the same stable UID as its owner. Missing or mismatched identities
reject; a legitimate rename retains access. Three baseline denial assertions
failed before the fix; all 23 targeted manager/resolver cases pass after it.
See the [code, tests, execution evidence and remaining boundaries](afta-token-owner-binding.md).
The selected rows remain partial; full checklist percentages do not change.

## 11 November follow-up: stable pending TOTP QR reads

The deprecated QR image route now reuses an existing nonempty pending TOTP seed,
so a refresh does not replace the seed already scanned by the user. The bundled
profile app, initial legacy flow and explicit POST rotation are retained. See the
[QR stability trace and remaining GET/CSRF limits](afta-pending-qr-stability.md).

## Earlier 11 November follow-up: explicit platform encryption key

The platform now enables a core startup guard requiring a nonblank, non-default
encryption password. Its existing secret is retained; no key rotation or
ciphertext migration occurs. See the [key guard and migration limits](afta-explicit-encryption-key.md).
The unknown AFTA crypto iterations remain unresolved; percentages do not change.

## Earlier 11 November follow-up: current account state during MFA login

The proof guard now rechecks the current stored password hash, disabled and
external-only flags, and account expiry under its primary-row lock. See the
[account-state trace, ordering and remaining limits](afta-account-state-freshness.md).
This prevents these stale snapshots from accepting an MFA proof; it does not
revoke existing sessions or cover every other authentication provider. This phase
records **114 passing authentication/database checks** plus successful
WAR packaging and PDF verification; counts overlap the historical inventories.

## Earlier 11 November follow-up: external broker TLS

The optional NATIVE audit-broker connection now supports server-authenticated TLS
with certificate and hostname verification. See the [implementation, configuration
and limits](afta-external-broker-tls.md). One bounded transfer path moves row 47
from gap to partial evidence; full internal transport protection remains open.

## Earlier 11 November follow-up: current factor state at consumption

The login guard now locks and rechecks the current primary user row before
accepting a proof. Replaced email challenges, changed secret/type snapshots and
deleted users are rejected. Database-read failure prevents acceptance. See the
[factor-state freshness trace and limits](afta-factor-state-freshness.md).
This does not revoke existing sessions or close broader account/provider freshness.
This phase records **102 passing targeted cases**; WAR packaging and
the PDF check pass. It overlaps the older inventories below.

## 9 November implementation: login replay protection

The next implementation adds durable single-use reservations for email challenges
and accepted authenticator time steps. Reuse and failed storage cannot return
successful MFA authentication. The new internal table is created through a
fork-specific, additive repeatable migration; no existing user secret is cleared.
See [login replay protection, upgrade notes and evidence](afta-login-replay-protection.md).

The first-phase counts below belong to commit `d62f105528`; the source files now
also contain the replay follow-up. The separate dated replay record carries the
9 November **94-case** passing inventory (including overlaps with the first phase). Neither phase closes the entire AFTA item.

## Implemented: prevent password-only downgrade of enrolled two-factor accounts

**Checklist:** source row 36, `FIA_UAU.5.2`; related broader gap G-15.
Implementation commit: `d62f10552816e93a19f8e4bb37e6f87a12bca44d`.

**Before:** after a correct password, the provider could accept an enrolled user
without validating the second factor if that factor type was disabled globally.
An inconsistent enrolled state could also skip the factor; a missing type raised
a null-pointer exception.

**After:** the same provider rejects login when an enrolled type is globally
disabled, unsupported or missing. Enabled factors still validate their codes.
Password-only users without an enrollment requirement retain normal login;
role-required enrollment, lockout, external-only account restrictions and
non-form restrictions remain in place. The existing generic failure response is
used; no parallel authentication provider, database migration or dependency change
is introduced. This controls new password-based authentication; it does not
automatically revoke existing authenticated sessions when global factor settings change.

**Operational impact:** before disabling a factor used by enrolled users, make
sure that authorized recovery is available. Re-enable the factor or use the
existing authorized account-recovery/enrollment-management path; disabling its
global flag no longer makes an enrolled account password-only. Do not reset user
secrets directly in the database as an upgrade workaround. Development CSRF-off
mode is unrelated and is not evidence for production browser acceptance.

### Code and regression traces

| Artifact | What it establishes |
| --- | --- |
| [TwoFactorAuthenticationProvider](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java), `checkTwoFactorAuthentication` and `isTwoFactorTypeEnabled` | Reject disabled/unsupported/missing enrolled factor types before accepting login; validate enabled factors. |
| [TwoFactorAuthenticationPolicyTest](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationPolicyTest.java) | 19 cases exercise real provider/code-validation behavior with mocked external services/configuration: disabled email/TOTP with missing/submitted code, enabled valid codes, wrong/missing codes, required enrollment, ordinary password login, lockout, external-only and non-form restrictions, malformed enrolled states. |
| [TwoFactorLoginPolicyTest](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/security/TwoFactorLoginPolicyTest.java) | Six H2/Spring-security API cases assert disabled email/TOTP failure status and absent redirect, including submitted valid codes, plus successful enabled-factor logins. HTTP 200 alone is not treated as authentication success. |
| [AuthenticationControllerTest](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/security/AuthenticationControllerTest.java), `testLoginEmail2FA` | Its success fixture now explicitly enables the factor and restores the prior configuration. The original fixture relied on globally disabled email MFA being accepted. The expected successful login is retained. |
| [Fork regression workflow](../../../.github/workflows/cc-audit-regression.yml) | Runs the new classes with existing authentication tests and requires their reports to be present and successful. CI definition is not a claim that a hosted run has completed. |

### Verification and limits

- On the original provider, the new 19-case policy suite produced **eight failures**: seven expected-denial checks accepted login and one missing-type check raised the wrong exception. The other 11 cases passed. An earlier fixture setup error was corrected before recording this baseline comparison.
- On the patched provider, **19 policy cases pass, with no failures, errors or skips**.
- H2 web regression: **49 pass, with no failures, errors or skips**, across `AuthenticationControllerTest` (16), `TwoFactorLoginPolicyTest` (6), `TwoFactorControllerTest` (18) and `UserTwoFactorAuditControllerTest` (9).
- These are **68 targeted cases**, not 68 newly closed requirements. They are reported separately from the earlier 262-pass inventory because some classes overlap that inventory.
- Tests use checksum-verified Temurin 17.0.17+10 and Maven 3.9.11 with the existing local dependency cache. The H2 run required local broker sockets outside the command sandbox; the initial sandbox attempt could not allocate a port. The first unrestricted web run identified the email-success fixture issue, which was corrected before the passing run.
- The local cached `sms-compression` artifact retains the previously documented source-build provenance caveat. No new dependency or upstream app selection is introduced.
- Embedded WAR packaging succeeded with existing bundled browser assets (`-Dskip.bundle.apps=true`), without downloading new app versions. The packaged provider matches the compiled patched class, and the PDF class check passes with the verified OpenPDF artifact. This is not a cold release build or live deployment acceptance.
- A new real browser/MFA recovery session, cross-node deployment, code replay/race test and independent evaluation are not established by these checks. See the dated [machine-readable follow-up](../evidence/afta-remediation-2026-11-09.json) for source hashes, build outcome and commands.

Example commands from `dhis-2` (use the project's normal configured repositories):

```bash
mvn -B -ntp -pl dhis-services/dhis-service-core -am -Punit-test \
  -Dtest=TwoFactorAuthenticationPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
mvn -B -ntp -pl dhis-test-web-api -am -Pintegration-h2-test \
  -Dtest=TwoFactorLoginPolicyTest,AuthenticationControllerTest,TwoFactorControllerTest,UserTwoFactorAuditControllerTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

## Still open

| Work | Why it is not closed by this patch |
| --- | --- |
| Full `FIA_UAU.5.2` fit | The complete selected AFTA mechanism-combination rules, provider/SSO paths, recovery, browser and multi-node evidence are not finalized. The row remains **Partial evidence**. |
| Wider single-use policy, G-14 | Login reservation is now implemented. Enrollment/disable/other purposes, broader account/session freshness, trusted clocks, restore and full deployed acceptance remain open. |
| Production CSRF-aware login | Local development can use the explicitly selected localhost-only CSRF-off mode. The production client integration gap remains open. |
| Audit protection, capacity and failure policy | Retention/grants, threshold/full-storage actions, persistence and recovery need the selected AFTA definitions and deployed evidence. |
| Integrity/residual protection, reliable time, fault tolerance and access history | Audit-record integrity now has the bounded implementation above; the remaining selected guarantees need designs, deployment and acceptance evidence per checklist row. |
| Extensions, iterations and edition mismatches | Exact AFTA document/version and clause definitions remain missing. No behavior or algorithm is assigned to an unknown extension/crypto iteration by guesswork. |

For current checklist totals and implementation activity, see the
[current progress snapshot](#current-progress-snapshot). The external broker transport tests
add partial evidence for one previously untraced item. They do not close the whole
item. Earlier MFA fixes corrected subgaps within an already partial requirement.
