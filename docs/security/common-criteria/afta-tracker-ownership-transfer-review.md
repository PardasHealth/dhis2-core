# AE-036 tracked-entity ownership transfer: source review

Reviewed: **9 December 2026**. Branch: `work`. Snapshot: `03e122f6eebeb1b274d261bf3913b157a44f9f10`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-036. Required sinks: both logs and the audit database.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) labels this event Verification required. This review adds no implementation, executed transfer evidence, bounded event ID or progress-count increase. FAU_GEN.1.1 remains **Partial evidence**.

## Existing transfer and history boundaries

| Boundary | Source observation | Acceptance consequence |
| --- | --- | --- |
| HTTP transfer | PUT `/api/tracker/ownership/transfer` resolves the tracked entity/program and delegates to TrackerOwnershipManager.transferOwnership, returning Ownership transferred on normal return. | Instrumenting only the controller would miss direct manager calls. HTTP success and manager return precede possible enclosing transaction completion; neither alone proves committed transfer or audit collection. |
| Manager validation | The transactional manager resolves a writable tracker program and destination organisation unit, checks search scope, current ownership access and program association, and rejects absent or unchanged ownership. | Stage an accepted-transfer observation only after these checks and the mutation path returns. Rejected/no-op branches must not be labelled transferred. Denied attempts belong to separately scoped denial evidence rather than a fabricated successful AE-036 event. |
| Previous interval history | Before changing ownership, the manager saves ProgramOwnershipHistory using the old organisation unit, old lastUpdated and old createdBy. The history service persists this entity in the operation transaction. | This is history of the previous ownership interval. Its createdBy is not proof of the user initiating the new transfer. It is not an independently collected canonical event in both required sinks and can roll back with the operation. Preserve the existing history semantics. |
| Current ownership update | DefaultTrackedEntityProgramOwnerService updates the owner organisation unit, dates and createdBy, updates the owner store, then updates tracked-entity lastUpdated. | This identifies a mutation path but not a committed or both-sink event. Snapshot minimal native identifiers while they are available; do not retain mutable owner/entity objects for later completion. |
| Generic tracker audit | TrackedEntity is marked Auditable with TRACKER scope; TrackedEntityProgramOwner is not marked Auditable in the reviewed source. Updating the tracked entity can involve general tracker auditing. | A generic tracked-entity update is not automatically an explicit ownership-transfer event. Verify its actual payload/routing before making any coverage or duplication claim. Do not serialize the patient object just to add AE-036. |
| Other ownership writers | The create-or-update service can alter an existing owner. The import JDBC writer shown here stages INSERT-only ownership rows with a separate allocation sequence. | Distinguish initial ownership creation, explicit transfer and create-or-update changes. A manager-only producer has bounded scope; it cannot claim all service/import/SQL ownership changes. An initial INSERT is not evidence of a transfer. |
| Temporary override | POST `/api/tracker/ownership/override` delegates to grantTemporaryOwnership with a free-text reason; its temporary audit is conditional on the tracked-entity type flag. | Keep AE-035 break-glass evidence separate from AE-036 permanent transfer. Do not reuse the free-text reason or temporary-access object in a permanent-transfer record. |

## Bounded implementation and execution plan

Start with the explicit manager transfer method, preserving validation, historical intervals and response behavior. Freeze the old owner UID before the mutable owner row is updated. After the native update returns, publish an immutable transfer-request observation containing only the identifiers needed to distinguish the tracked entity, program and old/new owner organisation units, plus an already-native caller UID when actually available. Missing or unsupported caller identity must remain unresolved; the old history createdBy or new owner value is not a fallback for the initiating user. Exclude patient attributes, names, whole tracked-entity/owner/program objects, search criteria, free-text reasons, request/exception objects and credentials.

Use a separate fixed AE-036 operation/scope and the existing independent canonical log/database pattern. Record transaction completion distinctly as committed, rolled back, unknown or unverified, with read-only/savepoint limitations explicit. A successfully returned update request is not an observed effective authorization change across caches or cluster nodes. Preserve the original operation if observation/publication fails; failed collection remains unconfirmed, without loss-free or outbox claims.

Execute real PostgreSQL transfers through the manager and HTTP chain, with allowed, denied, same-owner and missing-owner controls. Verify exact UTF-8 file/decompressed audit JSON, native versus unresolved initiator, exclusions, one record per staged transfer, old/new ownership SQL state and historical intervals across commit/rollback. Cover checked exceptions before/after mutation, independent sink switches, disabled business matrices, multiple contexts, read-only/savepoint outcomes, collection failure and no temporary-override misclassification. Existing ownership tests are useful fixture candidates, but **were inspected, not executed for this review**, and do not supply both-sink acceptance here.

Direct service/create-or-update/import/SQL paths, initial ownership, effective cache/cluster access changes, concurrent transfers, external collection and production recovery remain open. No new AE-036 producer or both-sink acceptance is claimed by this document.

## Reviewed fingerprints

These bind source observations to the snapshot; they are not test report hashes.

| Source | SHA-256 |
| --- | --- |
| [HTTP transfer and temporary override](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/tracker/ownership/TrackerOwnershipController.java) | `74dc9c81f934b5d50902663d4dda3703522497026b99ff701e5a07931ec16950` |
| [Validated explicit transfer manager](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/DefaultTrackerOwnershipManager.java) | `52de568c7a5aa74d659b2f063509a9fc3bbc4ddd4a17f490ea01a0dec436c938` |
| [Current owner service updates](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/DefaultTrackedEntityProgramOwnerService.java) | `4fdbf963cbb66cc04b48154d35bf51d19f9f2324d0d9783ee457e215da11f169` |
| [History service](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/DefaultProgramOwnershipHistoryService.java) | `caa66ad7af1d3de2c23030e38c5922312e534ec2899fd32b93f811a8e75d8ee0` |
| [Transactional history persistence](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/HibernateProgramOwnershipHistoryStore.java) | `103b502581ed4943b23fb84dfc112b4ede7b6606aa2cae03bc88ceddc14f6716` |
| [Previous interval history model](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/acl/ProgramOwnershipHistory.java) | `1bead6f7aca870b3e3806fa6ba622bea73bcbf454d01c7e4a40cd601fb9c77a6` |
| [Tracked entity audit annotation](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/model/TrackedEntity.java) | `931509bb38ee4e2ffe2ce06515b9eeb94271b992d244343da36af0d8ea1e6ac2` |
| [Current ownership model](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/model/TrackedEntityProgramOwner.java) | `8417f4ddff11ff3b58a161e4a37ee42293e6431439b439e407473414f31705ce` |
| [INSERT-only import ownership writer](../../../dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/imports/bundle/persister/TrackedEntityProgramOwnerWriter.java) | `5b10665da6414129d2d2287ceb6ee5b5aa4ef932109324457a6ce76b175b1326` |
| [Existing manager unit fixture, not executed here](../../../dhis-2/dhis-tracker/src/test/java/org/hisp/dhis/tracker/acl/DefaultTrackerOwnershipManagerTest.java) | `96bc4c547c51dfb882799e13ca415de2c9cc3b2f7036cdd2c98b67f4d94be1ce` |
| [Existing PostgreSQL transfer fixture, not executed here](../../../dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/tracker/ownership/TrackerOwnershipTransferManagerTest.java) | `8a5d5f48419137ac1dd160843539e8851d31e2899ed9b6a4f6661993476fece6` |
| [Existing HTTP ownership fixture, not executed here](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/tracker/ownership/TrackerOwnershipControllerTest.java) | `67d548628d7ebe3c05335f5e83fe0e5abfbd963dcf854da63d7e0c2e18f48529` |

Subsequent [immutable explicit-transfer producer](afta-tracker-ownership-transfer-producer.md) stages native identifiers and publishes only after normal update return, with unit and existing native compatibility checks. It adds no collector or canonical both-sink acceptance; the broader plan remains open.

Subsequent [explicit-transfer canonical collection](afta-tracker-ownership-transfer-dual-sink.md) adds independent both-sink completion records and native matching file/database/SQL/history checks. Earlier results retain their original scope; broader writer, HTTP and deployment acceptance remains open.
