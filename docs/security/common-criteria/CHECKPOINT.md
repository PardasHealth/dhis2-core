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
AC-039 remain blocked as described above. Next FAU_GEN.1.1-AC-044 and AC-045. Continue partial work on DataEntryPipeline
and DataExportPipeline. Test reported import outcomes including dry runs, successful writer
return and failed close. Run AggregateDataAuditTest in dhis-services/dhis-service-core.
