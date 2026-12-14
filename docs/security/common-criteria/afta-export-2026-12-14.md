# FAU_GEN.1.1-AC-037 · patient export

HIGH · Partially Implemented · [direct work commit](https://github.com/PardasHealth/dhis2-core/commit/05f3262ddcc036b372aa1d8743e69fceb2a125be) · [paths, hashes, local cases and rerun](evidence/afta-export-2026-12-14.json)

Patient export must be distinguishable from ordinary access in both destinations.
In `org.hisp.dhis.webapi.controller.tracker.export.trackedentity.TrackedEntitiesExportController`,
getTrackedEntitiesAsCsv, getTrackedEntitiesAsCsvZip, getTrackedEntitiesAsCsvGZip
and getTrackedEntityByUidAsCsv call `org.hisp.dhis.tracker.audit.TrackerAccessAudit.recordExport`
after writer return. WRITTEN confirms server output only. Metadata includes actor and
row count without entity identifiers, parameters or patient data.

TrackedEntitiesExportControllerUnitTest.recordsOnlyCompletedCsvWriters checks collection
writers and IOException. TrackerAccessAuditTest.exportRecordsWriterOutcomeInBothDestinations
compares captured log and persistence argument. Existing dhis.conf audit.logger and
audit.database switches, no migration or PR. Single-record routing, actual file delivery,
PostgreSQL matching, other formats and [hosted CI](ci-2026-12-14.md) remain open.
