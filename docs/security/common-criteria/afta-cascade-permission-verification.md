# AE-023 native cascade permission verification

Verified: **9 December 2026**. Branch: `work`. Verification: [`09ebe45c39`](https://github.com/PardasHealth/dhis2-core/commit/09ebe45c399ca0cf25379b8c30c614f4a9422606).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, bounded Visualization cascade path. Required sinks: both logs and the audit database.** This verifies the [independent user/group merge fix](afta-cascade-grant-merge.md) with the existing [permission-field collector](afta-sharing-permission-dual-sink.md).

**All 228 PostgreSQL integration cases pass with zero failures, errors or skips.** Six new cases cross APPLY, DRY_RUN and NOOP with enclosing commit/rollback. A real persisted Visualization is loaded into the native Hibernate session. An in-memory Dashboard references that target and supplies user/group read/write grants; the actual cascade service and native admin ACL run. No explicit manager update follows the in-place cascade mutation.

APPLY adds both read-only grant families. Flushing before enclosing completion stages one AE-023 projection with both change flags and counts 0→1, unchanged owner/public flags, object UID/type and labelled native caller UID. Before completion no new database record appears. After commit or rollback the decompressed audit data matches exactly one actual UTF-8 file record. Outcome is COMMITTED or ROLLED_BACK with ENCLOSING_SPRING_TRANSACTION scope; caller remains SYSTEM/initiatorVerified=false with a native-thread UID snapshot. Recipient UIDs, private name markers and raw masks are excluded. Independent PostgreSQL JSONB readback confirms both committed grants or the original state after rollback.

Dry-run reports the target but changes no sharing state and adds no permission record. NOOP starts with both read/write grants, retains them and adds no projected record. Source read/write grants remain unchanged. Global canonical sinks are enabled while business scopes are disabled.

| Artifact | Link |
| --- | --- |
| Native cases and collection assertions | [Integration fixture](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Existing cascade implementation | [Cascade service](../../../dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-cascade-permission-verification-2026-12-09.json) |

The Dashboard source is not persisted; HTTP, bulk import, other target types, multi-target/partial/atomic-denial behavior, savepoints, collection-failure recovery, cache/cluster and production acceptance are outside this run. A pre-update request plus enclosing completion does not prove a net effective-access delta or every SQL outcome. Existing CI already selects and requires this fixture; hosted success is not claimed. No new failing-parent run is claimed for this verification.

**Verification-only: 89 implementation commits and 24 event IDs with some bounded both-sink evidence remain unchanged. FAU_GEN.1.1 remains Partial evidence.**

Subsequent [mixed-target native cascade verification](afta-cascade-mixed-permission-verification.md) adds four limited-user atomic/best-effort commit/rollback cases with exact file/database matching and independent SQL state. Earlier results retain their original scope; broader path and production acceptance remain open.
