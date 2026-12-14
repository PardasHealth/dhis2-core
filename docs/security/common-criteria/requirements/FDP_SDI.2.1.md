# FDP_SDI.2.1 — Detect tampering with stored data

Selected row 27. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Opt-in HMAC-SHA256 authenticates the consolidated audit table records on query and count before decoding. Missing, malformed or mismatched tags emit an ERROR alert and block the read. PostgreSQL tamper-injection and configuration tests are recorded; legacy audit tables, deletion/rollback and deployment acceptance remain unproven.

## Acceptance and residual risk

Complete agreed AFTA clauses and protected audit-store inventory; provision an independent key, establish trusted legacy-history migration, deploy all writers consistently, test external alert delivery/failure and recovery, deletion/rollback threats, key rotation and production performance. No automatic historical attestation or full requirement closure.

[Local regression evidence](../ci-2026-12-14.md) — AuditIntegrityConfigTest

### FDP_SDI.2.1-AC-001 · HIGH · Partially Implemented

Complete agreed AFTA clauses and protected audit-store inventory; provision an independent key, establish trusted legacy-history migration, deploy all writers consistently, test external alert delivery/failure and recovery, deletion/rollback threats, key rotation and production performance. No automatic historical attestation or full requirement closure.

Selected Detect tampering with stored data control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public List<Audit> query(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/AuditIntegrityGuard.java` — `void verify(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `private MapSqlParameterSource buildParameterSource(`
- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `private StoredRecord verifyStoredRecord(`

### Changes and checks

- [`399eaa924a`](https://github.com/PardasHealth/dhis2-core/commit/399eaa924a9f7bd24963cc225db07b651738b96d) [afta-audit-record-integrity.md](../afta-audit-record-integrity.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
