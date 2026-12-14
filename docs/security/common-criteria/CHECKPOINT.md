# Resume on work · 14 December 2026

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
