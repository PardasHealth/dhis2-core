# AE-023 mixed-target cascade authorization verification

Verified: **9 December 2026**. Branch: `work`. Verification: [`769fb7ebe5`](https://github.com/PardasHealth/dhis2-core/commit/769fb7ebe5d1e9ad6ca87e9408ec455d92c6e8b2).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023. Required sinks: both logs and the audit database.** This extends [single-target cascade verification](afta-cascade-permission-verification.md) with native authorization and mixed-target outcomes.

**All 232 PostgreSQL integration cases pass with zero failures, errors or skips.** Four new cases cross atomic true/false with enclosing commit/rollback. Two Visualizations are committed before execution: one owned by a limited user and one private to admin. After loading both, the actual security context switches to that limited user. Real ACL checks explicitly confirm the caller can update only the first target. An in-memory Dashboard references both and supplies user/group read/write grants; the actual cascade service mutates managed targets without explicit per-target manager updates.

Atomic mode reports the denial and merges neither target. Independent PostgreSQL JSONB readback shows both unchanged after commit or rollback; neither receives a new AE-023 permission record. Best-effort mode reports the denial while merging both grant families into only the allowed target. Its immutable projection has both changed-component flags, counts 0→1, unchanged owner/public flags, object UID/type and labelled limited-caller UID. No new record appears before enclosing completion. Afterward exactly one matching canonical UTF-8 file and decompressed audit database record identifies COMMITTED or ROLLED_BACK. Independent SQL readback confirms both grants only for best-effort commit; rollback restores the original allowed-target state, and the denied target stays unchanged throughout.

The caller UID is a native-thread snapshot with SYSTEM/initiatorVerified=false provenance. Private name markers, recipient UIDs and raw masks are excluded. Both canonical sinks are enabled independently of disabled business scopes. These checks do not claim a separate AE-024 denied-access event.

| Artifact | Link |
| --- | --- |
| Four mixed-target cases and sink/SQL assertions | [Integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Existing cascade implementation | [Cascade service](../../../dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java) |
| Actual authorization behavior | [ACL service](../../../dhis-2/dhis-services/dhis-service-acl/src/main/java/org/hisp/dhis/security/acl/DefaultAclService.java) |
| Exact commands, report/source/log hashes and limitations | [Execution record](../evidence/afta-cascade-mixed-permission-verification-2026-12-09.json) |

The Dashboard source is in memory. Other target types and item orderings, HTTP, bulk import, concurrency, savepoints, collection-failure recovery, cache/cluster and production acceptance remain open. A pre-update request plus enclosing completion does not prove a net effective-access delta or every SQL outcome. Existing CI selects and requires this fixture; hosted success and a new failing-parent run are not claimed.

**Verification-only: 89 implementation commits and 24 event IDs with some bounded both-sink evidence remain unchanged. FAU_GEN.1.1 remains Partial evidence.**

Subsequent [cascade E3001 denial collection](afta-cascade-report-denial-dual-sink.md) adds distinct fixed-code report observations with native mixed-target atomic/best-effort and transaction/file/database/SQL controls. Earlier results retain their original scope; broader HTTP/graph/provider/resource and production acceptance remains open.
