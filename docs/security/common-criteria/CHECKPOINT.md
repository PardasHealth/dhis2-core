# Resume on work · 21 December 2026

## FAU implementation review · 21 December 2026

Local verification of `953d8c2b67` matched all 79 HIGH IDs across the committed
register, evidence and 12 requirement pages. All six assessment fields were
present per criterion. Both generators passed their checks and 12 traceability
tests passed. The [101-test run](evidence/afta-executor-storage-2026-12-21.json)
was reused after matching the report and seven source hashes. See the
[hosted CI check](ci-2026-12-14.md#21-december-follow-up).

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

## 16 December 2026 · Verification pending

[69265cbf32](https://github.com/PardasHealth/dhis2-core/commit/69265cbf32ab750d583e730a5dceaf050d0eb519) applies both recovered changes to Java, tests and cc-audit-regression.yml.
Do not reapply either patch. The instructions below describe the earlier recovery state.
Both diffs matched their candidate files independently before combining the workflow changes.
The offline executor prevented Maven and PostgreSQL verification. No completion credit.
Resume with FAU_SAR.2.1-AC-001 and the two Maven commands in step 3, then run the
FIA_USB.1.3-AC-001 Maven command below. Check hosted CI, regenerate traceability
and synchronize verified results before closing any criterion.

## Historical recovery instructions

## Interrupted HIGH implementation

Current criterion **FAU_SAR.2.1-AC-001**, also mapped to FAU_SAR.1.1-AC-001,
FAU_SAR.3.1-AC-001, FDP_ACC.1.1-AC-001 and FDP_ACF.1.2-AC-001.
Status remains Partially Implemented. No new completion credit. Last pushed local
verification was [approval review](afta-levels-2026-12-14.md) at 3184bda1cb.
GitHub reported zero runs for that SHA. The cloud executor became unavailable
before the changelog PostgreSQL result could be recovered.

The [recovery patch](https://github.com/PardasHealth/dhis2-core/blob/e5a0fff720fd0087ee06955cf33ff5ad8c2056fc/docs/security/common-criteria/evidence/pending-changelog-3184bda1cb.patch) contains the pending
Java implementation, integration test and workflow selection. It is not applied
to the build. Its reconstructed [candidate commit](https://github.com/PardasHealth/dhis2-core/commit/af2c86ca2ddb7fd31d712aa6f744c0462b97647c)
is based on 3184bda1cb4e306001c2213ac474b46e14113d9c. The four-file diff was replayed against
that base and checked against the reconstructed text. This is a source consistency
check only. The previous workspace reported 15 passing query-builder tests before
interruption. No Maven result has been obtained for the reconstructed copy.

1. Fetch origin/work and preserve any recovered local edits. Compare existing changes
   before applying the patch. If already present, skip application. From a clean work
   checkout run `git apply --check docs/security/common-criteria/evidence/pending-changelog-3184bda1cb.patch`
   followed by `git apply docs/security/common-criteria/evidence/pending-changelog-3184bda1cb.patch`.
2. Verify org.hisp.dhis.datavalue.hibernate.HibernateDataValueChangelogStore.readableEntries
   restricts both getEntries and countEntries to the caller's organisation hierarchy
   and HibernateDataExportStore.getAllowedAocIds. Verify no grants yields zero rows,
   explicit filters cannot widen scope and superuser retrieval remains compatible.
3. From dhis-2 run both commands below. Inspect the Surefire reports, including
   DataValueChangelogStoreTest.restrictsAuditRowsAndCountsToReadableData.

```sh
mvn -pl dhis-services/dhis-service-core -am -Punit-test -Dtest=DataValueChangelogQueryBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl dhis-test-integration -am -Pintegration-test -Dtest=DataValueChangelogStoreTest -Dsurefire.failIfNoSpecifiedTests=false test
```

4. Record actual results and hashes, regenerate the existing matrix and charts, sync
   the workbook, remove the recovery patch once landed, push work and check CI.
   Next independent HIGH criterion is FIA_USB.1.3-AC-001. Verify post-commit
   session expiration for direct group removals using GroupMembershipMutationEvent.
   The group-removal implementation is staged below and has not been applied to the build.

## Pending group-removal verification

FIA_USB.1.3-AC-001 remains HIGH and Partially Implemented. The [pending implementation](https://github.com/PardasHealth/dhis2-core/blob/e5a0fff720fd0087ee06955cf33ff5ad8c2056fc/docs/security/common-criteria/evidence/pending-group-revocation-f3d478a037.patch)
is also available as [candidate b485bc11c3](https://github.com/PardasHealth/dhis2-core/commit/b485bc11c3fdae8329fecc47946f57a917c761e9).
It was reconstructed and checked against the three candidate files at base f3d478a037.
No Java execution or hosted CI result is available for this candidate. The executor
reported offline. There is no PR or completion credit.

Under dhis-2/dhis-services/dhis-service-core, org.hisp.dhis.user.UserRoleSessionInvalidationListener.onGroupMembershipChanged
uses GroupMembershipMutationEvent and UserService.invalidateUserSessions. An affected
member is resolved by subject UID after commit, independently of audit delivery.
Nontransactional events use the existing fallback convention. The unit test class
UserRoleSessionInvalidationListenerTest checks commit versus rollback, addition and
removal of all memberships. The proposed cc-audit-regression.yml change selects and
requires that suite. No database or application configuration changes are required.

After checking for equivalent local edits, apply this patch after the changelog patch.
The workflow hunks are disjoint. Run from the repository root.

```sh
git apply --check docs/security/common-criteria/evidence/pending-group-revocation-f3d478a037.patch
git apply docs/security/common-criteria/evidence/pending-group-revocation-f3d478a037.patch
cd dhis-2
mvn -pl dhis-services/dhis-service-core -am -Punit-test -Dtest=UserRoleSessionInvalidationListenerTest,UserSessionInvalidationTest,GroupMembershipMutationStoreTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Verify native membership removal, missing users, repeated bulk events and session
expiry at the next request. SSO, other write paths, failures and cross-node timing
remain unverified. Record results with the existing traceability generator and
workbook before claiming progress. Remove the recovery patch once landed.

## Earlier verified local increments

No requirement or HIGH criterion has passed every gate. All 148 HIGH IDs remain
open in [acceptance.csv](acceptance.csv). Last local increments [AC-027 through AC-029](afta-tracker-2026-12-14.md)
and [AC-025–027 and AC-030–034](afta-flush-2026-12-14.md) overlap. Use the latest
13 unit and 5 integration results. Actual enrollment, event, deletion and attribute
replacement and removal triggers remain open. No production or evaluation approval.

[AC-037](afta-export-2026-12-14.md) passed 10 tracker and web unit cases.
Actual single-record export, failure paths and live paired evidence remain open.
AC-038/039 need a reliable distinction between create and update because
HibernateDataEntryStore.upsertValues returns a combined affected count. Do not infer
the operation from the incoming payload. AC-040 can use the separate deletion
statement and deleteScope counts, excluding dry runs and rollbacks.

Fetch origin/work first, follow [strategy](IMPLEMENTATION_STRATEGY.md), rerun evidence
commands and both renderers with --check. Sync the workbook and dispatch
cc-audit-regression.yml on work when [Actions access](ci-2026-12-14.md) is restored.

## Aggregate increment

[AC-040 to AC-043](afta-aggregate-2026-12-14.md) passed ten local listener tests.
Native producers, paired SQL delivery and hosted Actions are pending. AC-038 and
AC-039 remain blocked as described above. [AC-044 and AC-045](afta-bulk-2026-12-14.md)
passed the expanded 12-case local suite. Live paired collection remains outstanding.

[AC-046 through AC-052](afta-metadata-2026-12-14.md) passed ten callback/registration
tests and 26 existing account status tests. Live paired collection and full
FAU_GEN.1.2-AC-001 and FAU_GEN.2.1-AC-001 attribution remain open.

[AC-053](afta-transfer-2026-12-14.md) passed 35 cases including overlapping metadata tests.
[AC-057, AC-058 and AC-060](afta-operations-2026-12-14.md) passed 16 local cases
including 13 overlapping metadata tests. AC-059 and AC-061 need deployment producers.

[AC-062](afta-policy-2026-12-14.md) passed 22 local cases. Other policy
boundaries and native paired evidence remain open.

[Approval level restrictions](afta-levels-2026-12-14.md) passed both selected
PostgreSQL tests for FAU_SAR.1.1-AC-001, FAU_SAR.2.1-AC-001 and FAU_SAR.3.1-AC-001.

Next FAU_SAR.2.1-AC-001 with FDP_ACC.1.1-AC-001 and FDP_ACF.1.2-AC-001.
Apply organisation hierarchy and attribute combo access at HibernateDataValueChangelogStore
before retrieving or counting entries. Test filtered and unfiltered queries with
DataValueChangelogStoreTest and DataValueChangelogQueryBuilderTest.

## FCS · 21 December 2026

[Resume checklist](FCS-remediation-report.md) and [19 FCS entries](FCS-traceability-matrix.csv). All 16 primary decisions await normative selections.
