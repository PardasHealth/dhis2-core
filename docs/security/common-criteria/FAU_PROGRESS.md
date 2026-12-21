# Security audit progress · 21 December 2026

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

FAU is the exclusive implementation scope. Do not start another class on completion. The selected
checklist has 12 FAU requirements across nine components. The register contains
79 HIGH criteria. The table separates implemented controls from code gaps.
There are no selected MEDIUM or LOW FAU criteria to defer. Reclassifying missing
evidence would leave mandatory behavior unverified.

| Order | Selected requirement | Implemented / code gaps | Next evidence needed |
| --- | --- | --- | --- |
| 1 | [FAU_GEN.1.1](requirements/FAU_GEN.1.1.md) Generate audit events | 62 / 0 | [62 event definitions](afta-fau-gen-1-1-approved-events.md), [stream and review tests](afta-fau-local-2026-12-16.md). Pair each actual producer with both destinations. |
| 2 | [FAU_GEN.1.2](requirements/FAU_GEN.1.2.md) Record fields | 3 / 0 | Verify time, type, subject and result against each generated record. |
| 2 | [FAU_GEN.2.1](requirements/FAU_GEN.2.1.md) Attribution | 3 / 0 | Verify failed, automated and service identities independently of the recorder. |
| 3 | [FAU_SEL.1.1](requirements/FAU_SEL.1.1.md) Event selection | 1 / 0 | Confirm attribute assignments and deployment policy. |
| 4 | [FAU_SAR.1.1](requirements/FAU_SAR.1.1.md) Authorized review | 2 / 0 | Verify reviewer roles and retrieval for all selected records. |
| 4 | [FAU_SAR.1.2](requirements/FAU_SAR.1.2.md) Readability | 1 / 0 | Verify field interpretation in the selected review interface. |
| 4 | [FAU_SAR.2.1](requirements/FAU_SAR.2.1.md) Restricted review | 2 / 0 | Exercise denied API and database access with approved grants. |
| 4 | [FAU_SAR.3.1](requirements/FAU_SAR.3.1.md) Search and sort | 1 / 0 | Exercise permitted filter combinations under the same restrictions. |
| 5 | [FAU_STG.1.1](requirements/FAU_STG.1.1.md) Storage | 1 / 0 | Confirm location versus the checklist deletion mapping. |
| 5 | [FAU_STG.1.2](requirements/FAU_STG.1.2.md) Storage | 1 / 0 | No literal 2026 element. Confirm the mapping and protection mode. |
| 5 | [FAU_STG.3.1](requirements/FAU_STG.3.1.md) Storage | 1 / 0 | Resolve literal deletion versus checklist threshold response. |
| 5 | [FAU_STG.4.1](requirements/FAU_STG.4.1.md) Storage | 1 / 0 | Resolve literal threshold versus checklist full-store policy. |

The [ISO/AFTA cross-reference](FAU_ISO_AFTA.md) distinguishes the literal 2026
clauses from proposed interpretations. The AFTA numbering and assignments
remain unresolved. See [provenance](afta-source-provenance.md)
and [storage evidence](audit-storage-failure-verification.md).

## Earlier verification

[Relay and capacity policy](FAU_RELAY.md) · [Local test matrix](FAU_VERIFICATION.md).
The owner supplied provisional decisions after worksheet verification. Seven
HIGH entries moved from blocked to partial in the repository. The sheet remains
the historical baseline. No priority changed. The STG source rows still have
unresolved formal mapping in the selection inventory.

[Aggregate creation and modification](FAU_VERIFICATION.md) advanced two
more HIGH criteria to partial. The earlier non-overlapping Java regression
set comprises 49 unit and 62 PostgreSQL tests. Prior dated records are
preserved. Formal source decisions, live triggers and operational evidence
remain open even where a local control passed.

## Verification still open

No selected FAU code gaps remain under the provisional project policy.
Use the requirement links above for individual code and test gaps.

## Operational checks

Use [acceptance.csv](acceptance.csv) for stable IDs and [the trace register](afta-requirement-traceability.csv)
for source paths, tests, dated evidence and source drift. Partial means a bounded
control or evidence exists. It does not mean the full event passed. Preserve
the existing switches, transaction outcomes and shared security persistence.

* AE-003 has an authenticated configuration hook and external stage records.
  Verify the actual deployment writer and effective values without logging secrets.
* AE-038 and AE-039 use transaction-local insert and conflict-update counts.
  Verify statistics and additional database triggers on each target environment.
* AE-059 and AE-061 have a signed collector. Verify actual backup, restore and clock agents.
  Application startup and clock sampling do not establish those actions.
* Verify [hosted runs](ci-2026-12-14.md) for each pushed SHA. Enable Actions when settings access permits.
