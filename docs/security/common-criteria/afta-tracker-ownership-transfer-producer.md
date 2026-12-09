# AE-036 immutable ownership-transfer observation producer

Verified: **9 December 2026**. Branch: `work`. Implementation: [`f9c96c0405`](https://github.com/PardasHealth/dhis2-core/commit/f9c96c0405f573bc8ae5445740ed9bcd904cf252).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-036. Required sinks: both logs and the audit database.** This implements the bounded producer from the [ownership source review](afta-tracker-ownership-transfer-review.md). **It does not implement a collector or establish either canonical sink's AE-036 acceptance.**

The explicit manager transfer now prepares an immutable TrackerOwnershipTransferEvent after existing validation and before mutation. It freezes the tracked-entity/program and old/new organisation-unit UIDs, plus an already-native authenticated thread caller UID when available. It retains no patient attributes, entity/owner/program object, free-text reason, username, credentials, request or exception. Missing/unsupported/unauthenticated callers stay unresolved; neither previous history createdBy nor the validation caller is substituted for thread identity.

The previous owner UID is captured before the mutable owner row changes. Existing ProgramOwnershipHistory retains its previous-interval organisation unit and createdBy semantics. Publication happens only after the native owner update returns normally. Rejected, same-owner and missing-owner branches publish no accepted transfer; a checked update exception retains its original identity and is propagated without publication. Fixed cause-free snapshot/publication diagnostics contain observer failures and preserve the original mutation behavior. No committed-transfer or effective cross-cache authorization outcome is inferred from this method return.

**All 43 targeted cases pass with zero failures, errors or skips:** 11 new producer unit cases, 2 existing manager unit cases and 30 existing PostgreSQL transfer compatibility cases. Unit collaborators and the validation caller are mocked; a separately controlled native security context tests actor provenance. The native fixture checks existing business behavior, not event publication or canonical collection. No new failing-parent baseline is claimed.

| Artifact | Link |
| --- | --- |
| Validation-preserving staging/publication | [Transfer manager](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/DefaultTrackerOwnershipManager.java) |
| Immutable identifier-only metadata | [Event](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/TrackerOwnershipTransferEvent.java) |
| Freeze, rejection, identity and exception controls | [Producer unit cases](../../../dhis-2/dhis-tracker/src/test/java/org/hisp/dhis/tracker/acl/TrackerOwnershipTransferPublicationTest.java) |
| Existing native transfer compatibility | [PostgreSQL fixture](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/tracker/ownership/TrackerOwnershipTransferManagerTest.java) |
| Commands, source/report/log hashes and limits | [Execution record](../evidence/afta-tracker-ownership-transfer-producer-2026-12-09.json) |

CI selects and requires both unit classes; YAML and embedded selectors were validated locally. Hosted execution is not claimed. A collector still needs owning-context handling, independent global sinks, explicit commit/rollback/unknown/unverified semantics, read-only/savepoint controls, real matching UTF-8 file/decompressed database JSON and SQL/history state checks. Generic tracker audit/history must be assessed for duplication. Direct service/create-or-update/import/SQL, temporary override, concurrent transfers, effective cache/cluster access changes and production recovery remain open. No outbox, loss-free delivery or crash survival is established.

**FAU_GEN.1.1 remains Partial evidence; 25 event IDs retain some bounded both-sink evidence. AE-036 is not added to that count.**

Subsequent [explicit-transfer canonical collection](afta-tracker-ownership-transfer-dual-sink.md) adds independent both-sink completion records and native matching file/database/SQL/history checks. Earlier results retain their original scope; broader writer, HTTP and deployment acceptance remains open.
