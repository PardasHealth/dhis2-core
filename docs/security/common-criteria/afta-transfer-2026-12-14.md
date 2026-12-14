# FAU_GEN.1.1-AC-053 · metadata transfers

HIGH · Partially Implemented · [direct work commit](https://github.com/PardasHealth/dhis2-core/commit/dc097bce732795a04f0e7902be51b99132bc049d) · [paths, hashes, local cases and rerun](evidence/afta-transfer-2026-12-14.json)

A transfer can involve many metadata changes. In `org.hisp.dhis.dxf2.metadata`,
DefaultMetadataImportService.importMetadata records a non-validation report before cleanup.
DefaultMetadataExportService.getMetadataAsObjectNodeStream and
getMetadataWithDependenciesAsNodeStream record successful JSON writer returns once,
including the delegated dependency path. In `org.hisp.dhis.security.MetadataChangeAudit`,
importReported preserves OK, WARNING or ERROR as a report result. exportWritten
records server writer completion. Neither implies final database commit or client receipt.

MetadataChangeAuditTest.distinguishesImportReportsFromCompletedExports checks log
and mock persistence. DefaultMetadataExportServiceTest.recordsOnlyCompletedStreams checks
successful output and failed close. The three suites passed 35 cases locally.
Existing dhis.conf audit.logger and audit.database switches. No new migration or PR.
Real import, validation bypass, non-stream paths, native database readback and
[hosted CI](ci-2026-12-14.md) remain open.
