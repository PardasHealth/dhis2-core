# Security audit progress · 19 December 2026

## 19 December 2026 · FAU only

[Local evidence](FAU_VERIFICATION.md#december-19) covers 34 PostgreSQL tests and
five producer tests, including failed clock corrections. GitHub listed no runs
for d99f22b841, 80c3afd7a0 or 06e8adb2ba. Settings require an authenticated administrator.
Review [legacy receipts](FAU_RELAY.md#upgrading-timestamp-only-receipts) before rollout. Continue live producer checks. All 79 HIGH entries remain partial.

## 18 December 2026 · FAU only

[Restricted paging](afta-fau-paging-2026-12-18.md) passed 15 query tests and six PostgreSQL tests. GitHub listed no runs for 46dea80144. Cross-route authorization and concurrent changes between page requests remain open.

[Selection validation](afta-fau-selection-2026-12-18.md) passed 28 cases. The [16 December regression](FAU_VERIFICATION.md) remains the baseline for generation and storage. GitHub returned no runs for bc30c0452c. Continue authorized review and readable filtering. Preserve the original checklist and open criteria.

FAU is the exclusive implementation scope. Continue with generation before moving
to the dependent controls. Do not start another class on completion. The selected
checklist has 12 FAU requirements across nine components. The register contains
79 HIGH criteria, 79 partial and zero classified as blocked. None has passed every gate.
There are no selected MEDIUM or LOW FAU criteria to defer. Reclassifying missing
evidence would leave mandatory behavior unverified.

| Order | Selected requirement | HIGH partial / blocked | Next evidence needed |
| --- | --- | --- | --- |
| 1 | [FAU_GEN.1.1](requirements/FAU_GEN.1.1.md) Generate audit events | 62 / 0 | [62 event definitions](afta-fau-gen-1-1-approved-events.md), [stream and review tests](afta-fau-local-2026-12-16.md). Pair each actual producer with both destinations. |
| 2 | [FAU_GEN.1.2](requirements/FAU_GEN.1.2.md) Record fields | 3 / 0 | Verify time, type, subject and result against each generated record. |
| 2 | [FAU_GEN.2.1](requirements/FAU_GEN.2.1.md) Attribution | 3 / 0 | Verify failed, automated and service identities independently of the recorder. |
| 3 | [FAU_SEL.1.1](requirements/FAU_SEL.1.1.md) Event selection | 1 / 0 | Obtain selected attributes and test AuditMatrixConfigurer against the event inventory. |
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

## Latest verification

[Relay and capacity policy](FAU_RELAY.md) · [Local test matrix](FAU_VERIFICATION.md).
The owner supplied provisional decisions after worksheet verification. Seven
HIGH entries moved from blocked to partial in the repository. The sheet remains
the historical baseline. No priority changed. The STG source rows still have
unresolved formal mapping in the selection inventory.

[Aggregate creation and modification](FAU_VERIFICATION.md) advanced two
more HIGH criteria to partial. The latest non-overlapping Java regression
set comprises 49 unit and 62 PostgreSQL tests. Prior dated records are
preserved. Formal source decisions, live triggers and operational evidence
remain open even where a local control passed.

## Remaining verification by event

Each number below is the suffix of FAU_GEN.1.1-AC. The linked
[criterion entries](requirements/FAU_GEN.1.1.md) retain the individual evidence.
Hosted CI is outstanding for every group. These are verification boundaries,
not claims that every route lacks an implementation.

| Suffix | Remaining check |
| --- | --- |
| 001–002, 060 | Verify deployed start, shutdown drain and interrupted delivery. |
| 003, 059, 061 | Exercise trusted deployment writers, restore reconciliation and real host attribution. |
| 004–005 | Exercise direct grants and every reviewer and retention route. |
| 006 | Inject simultaneous destination loss and verify independent alerts and recovery. |
| 007–009, 013, 024 | Compare enabled providers, session termination and independent denial handlers for duplicates and missing actors. |
| 010–012, 014–015 | Verify alternate administrative, token, recovery and second-factor paths against the same committed outcomes. |
| 016–023, 054–055 | Compare direct, bulk and asynchronous administrative changes with native actor snapshots. |
| 025–034 | Verify import, deletion, read and search entry points beyond the tested service and import fixtures. |
| 035–036 | Verify emergency grant and ownership transaction outcomes through each caller. |
| 037, 044–045, 053 | Correlate writer or importer completion with both destinations through live requests. |
| 038–043 | Verify actual mutation, streaming and approval triggers with target database statistics and rollback. |
| 046–052 | Exercise registered Hibernate listeners through live CRUD transactions. |
| 056–058 | Verify scheduler, remote synchronization and app manager outcomes outside callback fixtures. |
| 062 | Check independent policy denials beyond password rejection. |

For both GEN field and identity requirements, AC-002 needs emergency caller
verification and AC-003 needs broker-path validation of text and non-text actors.
For both SAR review AC-002 entries, verify visibility, count and page boundaries
with deployed authorization. AC-001 gaps for all eleven supporting requirements
are in the matrix above.

## Resume generation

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
