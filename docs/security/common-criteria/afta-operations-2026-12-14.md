# FAU_GEN.1.1 · synchronization, applications and context events

HIGH · Partially Implemented · [direct work commit](https://github.com/PardasHealth/dhis2-core/commit/636973ed3b2601415c1e242fa40582cdba776cda) · [paths, hashes, local cases and rerun](evidence/afta-operations-2026-12-14.json)

Approved operations require logging and database collection. In `org.hisp.dhis.security`,
OperationalAudit records only bounded operation and outcome names with a thread UID
when available. Existing dhis.conf audit.logger and audit.database switches apply.
No new migration or PR.

| Criterion | Source under org.hisp.dhis | Boundary |
| --- | --- | --- |
| FAU_GEN.1.1-AC-057 | dxf2.sync.DefaultSynchronizationManager.executeDataValuePush and executeMetadataPull call OperationalAudit.push and pull | Returned response status or missing response. No URL, credentials or message. Aborts, thrown failures and other synchronization jobs remain open. |
| FAU_GEN.1.1-AC-058 | appmanager.DefaultAppManager.installAppZipFile and deleteApp call installation and removal | Installation status and removal result. Verify live storage and exceptions. |
| FAU_GEN.1.1-AC-060 | OperationalAudit.onApplicationEvent | Synchronous refresh and closing notifications for the owning root context only. Verify deployment lifecycle. No OS shutdown claim. |

OperationalAuditTest.matchesDestinationsForBoundedSystemOperations compares logs with
mock persistence and checks foreign-context exclusion. DefaultAppManagerTest.failedInstallAndMissingAppRemovalDoNotReportSuccess
checks failure paths. MetadataChangeAuditTest was rerun for regression. Native paired
storage, [hosted CI](ci-2026-12-14.md) and evaluation evidence remain open.

## Blocked deployment events

FAU_GEN.1.1-AC-059 and FAU_GEN.1.1-AC-061 remain HIGH and Blocked. No authoritative
database backup/restore or host clock modification producer was identified in the
reviewed application services. Identify the deployed database and time management
services, approved event source and trusted collection boundary. Verify actual events
and correlated records before crediting these controls. A data export or time zone
preference does not establish those operations.
