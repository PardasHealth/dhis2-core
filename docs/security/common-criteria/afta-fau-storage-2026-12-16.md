# Audit protection and recovery evidence · 16 December 2026

[Source decisions](FAU_ISO_AFTA.md) · [FAU coverage](FAU_PROGRESS.md)

## Stored records and deletion

FAU_GEN.1.1-AC-005 and checklist storage rows 9–12 share this evidence.
In `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java`,
deleteMatching validates a captured range and copies both UID and code filters
before constructing deletion SQL. deletionIdentifiers rejects missing, null or
blank selectors even if another selector is valid. Existing UID-or-code logic
and the half-open range remain. This is a deletion safeguard, not a grant of
authority. Application roles and direct SQL privileges must be constrained
separately. [Record authentication](afta-audit-record-integrity.md) is opt-in.
A successful read check does not establish that rows were never deleted.

All suites below live in `dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/audit/`.
The changed repository and test classes were compiled with javac --release 17
using the resolved integration classpath. JUnit Platform Launcher 6.1.3 ran
on JDK 21 with isolated Testcontainers databases. Maven's reactor had stalled
and several JVMs crashed during garbage collection. The fallback used
Epsilon GC in a bounded 5 GiB process. No application runtime setting changed.

| Suite | Passed | Evidence boundary |
| --- | ---: | --- |
| AuditLogManagementPostgresTest | 12 | rejectsBlankDeletionFiltersEvenAlongsideValidCodes preserves the seeded row and verifies AE-005 failure in PostgreSQL and file without selector values. |
| AuditIntegrityPostgresTest | 21 | Authenticated record reads and integrity failures. |
| AuditRepositoryFailureRecoveryTest | 1 | A rejected insert preserves earlier data and a later insert succeeds after removing the test constraint. |
| AuditLifecyclePostgresTest | 14 | Lifecycle and aggregate paired readback regression. |

All 48 executed cases succeeded with zero skips or aborts. The 14 lifecycle
cases repeat the prior milestone. A rejected write is not a physical disk-full
test. The operational environment remains responsible for independent log
routing, database administration, filesystem permissions and restoration drills.
