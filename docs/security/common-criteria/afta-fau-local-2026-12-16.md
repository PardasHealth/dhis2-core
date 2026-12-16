# Local FAU evidence · 16 December 2026

The clean baseline was `aed7dc82b6` on work, including the recovered changes
in `69265cbf32`. All criteria here remain HIGH and partially implemented.
[Progress matrix](FAU_PROGRESS.md) · [Source and report hashes](evidence/afta-fau-local-2026-12-16.json)

## FAU_GEN.1.1-AC-041 · Aggregate data access

Under `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/datavalue/`,
`hibernate/HibernateDataExportStore.java` captures the caller in exportValues.
auditReads publishes one STREAM_READ activity on first traversal of a mapped
value. Empty or unconsumed streams produce none. Short-circuit consumption is
included. The event does not contain row contents or a claimed total.
`AggregateDataAudit.java` handles it in onActivity after commit and writes an
OBSERVED record through the existing log and database switches. This describes
observed access, independent of AE-045 writer completion. Streams are expected to
be consumed on the caller's transaction thread. Parallel or detached consumption,
failed attempts and production log collection remain outside this evidence.

The matching test packages under `src/test/java` contain
`hibernate/DataExportQueryBuilderTest.observesOnlyConsumedStreamsOnce`
and `AggregateDataAuditTest.recordsExactOperation`. The former exercises the
stream wrapper with a capturing publisher, the latter compares log payloads
with mock persistence. Neither establishes a complete live export journey.

## Previously started FAU_SAR review verification

In the same main package, `hibernate/HibernateDataValueChangelogStore.java`
uses reviewScope and ReviewScope.query for list, count and DataValueKey reads.
The DataValueQueryParams overload delegates to the key. Readable organisation
roots and HibernateDataExportStore.getAllowedAocIds constrain queries before
paging. Superusers retain unrestricted access. No root or no allowed combination
returns empty results. No query parameters can grant additional roots.

| HIGH criterion | Test and scope |
| --- | --- |
| FAU_SAR.1.1-AC-001 | DataValueChangelogStoreTest.restrictsAuditRowsAndCountsToReadableData checks permitted and superuser access. |
| FAU_SAR.2.1-AC-001 | The same test checks an outside key and explicit outside filter. deniesAllChangelogQueriesWithoutOrganisationUnits checks all three read shapes. |
| FAU_SAR.3.1-AC-001 | DataValueChangelogQueryBuilderTest checks query construction. PostgreSQL tests compare count and row scope. |

The PostgreSQL source is `dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/datavalue/DataValueChangelogStoreTest.java`.
Restricted nondefault combinations, descendant grants, deployed reviewer roles,
direct SQL controls and complete endpoint coverage still need evidence.

## Verification

The initial Java 17 and Java 21 builds crashed inside garbage collection before
the integration suite ran. Serial GC with bounded processors and first-tier
compilation allowed the PostgreSQL run to complete. The first isolated run passed
all four changelog tests. Maven 3.9.12, Java 21 targeting release 17, from dhis-2
with `JAVA_TOOL_OPTIONS="-XX:ActiveProcessorCount=4 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xmx4g"`.
The focused run passed 47 cases across three suites. No Actions setting or deployment change.

The integration fixture in `dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/AuditLifecyclePostgresTest.java`
passed eight cases. `aggregateStreamObservationReachesBothSinksOnlyAfterCommit`
publishes a Spring activity in a real transaction, checks rollback and precommit
silence, and compares the entire committed PostgreSQL payload with the file line.
It verifies the actor, event ID, record ID and outcome separately. The producer
and sink tests are separate. Do not infer full AE-041 or FAU closure.

The first combined run passed the eight lifecycle cases, then the separate PostGIS
fixture lost its connection during initialization. The unchanged combined rerun
passed all 12 integration cases with no skips, failures or errors. The linked
report hashes are from the successful rerun and the 47-case focused run.
The traceability validator suite passed 12 tests. These counts measure tests,
not closed requirements. Hosted execution remains unverified.
