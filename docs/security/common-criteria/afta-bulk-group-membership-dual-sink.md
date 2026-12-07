# Bulk user-group membership deletions in both required sinks

Updated: **7 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, bulk user-group deletion subset. Required sinks: both logs and audit database. Status: Partial evidence.**

Subsequent [bulk user-role deletion collection](afta-bulk-role-membership-dual-sink.md) adds the role store and its user-deletion handler path. The group results below retain their original scope; role copying and other mutation paths remain open.

## Actual deleted pair rows

`HibernateUserGroupStore.removeAllMemberships` previously deleted membership rows without a canonical assignment event. It now retains the original target DELETE predicate and returns group identities from that same statement. PostgreSQL uses a DELETE RETURNING data-modifying CTE; the H2 dialect uses OLD TABLE. A LEFT JOIN resolves group UIDs without excluding deletion of a row whose group lookup is missing. This avoids auditing a pre-read of candidate pairs as if they were deleted.

Each returned row stages one `GroupMembershipMutationEvent` with the user/group UID, affectedRows=1 and operation REMOVE_ALL_MEMBERSHIPS. Empty results and repeated deletes publish no change. The method has no caller argument; canonical records omit actorUid and explicitly use actorSource=NOT_SUPPLIED_BY_BULK_OPERATION, SYSTEM and initiatorVerified=false. Names, member lists, profiles and credentials are not serialized. An unavailable group UID is not invented.

Existing synchronous completion collection writes identical canonical JSON to logs and audit data, preserving enclosing commit/rollback/unknown/read-only/savepoint/unverified labels. Positive statement evidence is not final authorization state. Existing bulk cache/timestamp behavior remains unchanged: this patch does not add group metadata updates or local/distributed cache invalidation.

Implementation: [`9ac2cbc2be`](https://github.com/PardasHealth/dhis2-core/commit/9ac2cbc2beaf3be0123b815966e607aab8492e72). No schema, endpoint or authorization-policy change is required.

| Code or check | Evidence |
| --- | --- |
| Same-statement deleted pair identity and dialect selection | [Group store](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/hibernate/HibernateUserGroupStore.java) |
| User-deletion path into bulk removal | [UserGroupDeletionHandler](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/UserGroupDeletionHandler.java) |
| Safe operation/row-count event | [Event](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/GroupMembershipMutationEvent.java) |
| Both sinks and explicit missing caller | [Completion collector](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/GroupMembershipMutationAuditListener.java) |
| 19 completion/sink/operation/privacy controls | [Collector tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/GroupMembershipMutationAuditTest.java) |
| 19 positive/no-op/SQL-failure/dialect/cache/timestamp controls | [Store tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/GroupMembershipMutationStoreTest.java) |
| Two real H2 SQL commit/rollback/no-op/unaffected-user controls | [H2 compatibility tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/BulkGroupMembershipH2Test.java) |
| 104 PostgreSQL/file cases including four added bulk cases | [Native integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Commands, source/report/log hashes and limitations | [Execution record](../evidence/afta-bulk-group-membership-dual-sink-2026-12-07.json) |

## Verification and remaining acceptance

**All 144 targeted tests passed with zero failures, errors or skips.** No executable failing-parent baseline is claimed. Four native PostgreSQL cases cover two group pairs removed through the direct store or user-service deletion, committed and rolled back. Independent SQL checks every pair and user existence; each audit row exactly matches the actual flushed UTF-8 file. Repeated no-op removal adds no records. The one hundred prior native cases remain passing. Unit collaborators are mocked. H2 tests use real minimal-schema SQL/transactions with mocked Hibernate metadata/publisher; they prove SQL compatibility, not H2 canonical sink collection or a full application schema.

CI selects and requires the H2 class and existing suites; static definition checks do not claim hosted CI success. Enable both global sinks, effective INFO and retained collection for the existing audit schema/file. Other bulk/direct SQL, group ORM mutations, role-membership bulk deletion/copying and external providers remain unverified. [Existing role-set deltas](afta-role-assignment-dual-sink.md), [initial native role sets](afta-initial-role-assignment-dual-sink.md) and [single group-pair changes](afta-group-membership-dual-sink.md) remain separate bounded subsets.

Publication/audit failure can interrupt collection of the remaining batch records. An audit write after target completion cannot undo a committed deletion; Spring can log/suppress callback failures. No durable outbox, loss-free batch capture, replay, alert transport, fsync, crash-survival, production recovery or cluster invalidation guarantee is added. Twenty approved IDs have some bounded both-sink evidence, not twenty fully accepted events. **FAU_GEN.1.1 remains Partial evidence.**
