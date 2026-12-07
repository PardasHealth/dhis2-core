# AE-022 role-assignment gap review

Updated: **7 December 2026**. Branch: `work`. Reviewed commit: `749434c81cc3a6a8633c51b76ee8f89ab01e7ead`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022. Required sinks: both logs and audit database. Status: Partial evidence.**

This source review narrows the next implementation gap. It adds no executable coverage, implementation fix or accepted event. The existing [SQL group-membership evidence](afta-group-membership-dual-sink.md) remains a separate bounded subset.

The [subsequent implementation and tests](afta-role-assignment-dual-sink.md) address existing owning role-set updates. Initial assignments and collection recreation/removal remain open. The findings below describe the reviewed pre-implementation snapshot.

Subsequent [initial native user role assignment collection](afta-initial-role-assignment-dual-sink.md) adds insert-action evidence. The review/results below retain their original scope; collection recreation/removal and other paths remain open.

## Source findings

| Source | Finding |
| --- | --- |
| [User.hbm.xml](../../../dhis-2/dhis-services/dhis-service-core/src/main/resources/org/hisp/dhis/user/hibernate/User.hbm.xml) | `User.userRoles` owns `userrolemembers`; its mapping has no `inverse=true`. |
| [UserRole.hbm.xml](../../../dhis-2/dhis-services/dhis-service-core/src/main/resources/org/hisp/dhis/user/hibernate/UserRole.hbm.xml) | `UserRole.members` is inverse. Observing role-object CRUD alone does not establish assignment changes. |
| [User.java](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/user/User.java) | `setUserRoles` replaces a set; assignment identity can change while its size stays equal. |
| [UserAccountMutationEvent.java](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/UserAccountMutationEvent.java) | The event contains account UID, caller UID and operation; it has no role UID or membership delta. |
| [DefaultObjectBundleService.java](../../../dhis-2/dhis-services/dhis-service-dxf2/src/main/java/org/hisp/dhis/dxf2/metadata/objectbundle/DefaultObjectBundleService.java) | Metadata create/update invokes Hibernate directly, then emits general account mutation events. A service/store-only assignment hook would miss these paths. |
| [PostCollectionCacheEventPublisher.java](../../../dhis-2/dhis-support/dhis-support-cache-invalidation/src/main/java/org/hisp/dhis/cacheinvalidation/redis/PostCollectionCacheEventPublisher.java) | The collection callback compares sizes and publishes Redis cache messages. These are not canonical records in the two required sinks; equal-size replacement needs identity comparison. |
| [CacheInvalidationPreStartupRoutine.java](../../../dhis-2/dhis-support/dhis-support-cache-invalidation/src/main/java/org/hisp/dhis/cacheinvalidation/redis/CacheInvalidationPreStartupRoutine.java) | Registers the cache callback on `PRE_COLLECTION_UPDATE`, without providing audit transaction-completion evidence. |
| [HibernateListenerConfigurer.java](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/listener/HibernateListenerConfigurer.java) | The reviewed registration wires entity insert/update/delete/load listeners, not collection callbacks. |

## Next implementation acceptance

Capture a safe immutable user/role UID delta at a collection-aware point before Hibernate replaces its snapshot. Retain neither entity objects nor names, authorities, profiles or credentials in the event. Observe transaction completion separately; a flush callback alone must not be labeled committed. Missing or unsupported snapshots must be explicit, rather than inferred as empty memberships.

The native verification matrix must include add, remove, equal-cardinality replacement, unchanged sets and initial assignments; managed updates, detached merge and HTTP metadata import; committed and rolled-back transactions after explicit flush. Independently query `userrolemembers`, then match each target record in the actual file and audit database. Test collection recreation/removal, owner deletion and missing snapshots separately before claiming those paths. Avoid duplicate pair records when more than one producer observes a mutation.

Bulk/direct SQL, external providers, production collection and recovery remain separate acceptance work. Do not equate role-object CRUD (AE-020) or a generic account update (AE-017) with role assignment (AE-022).

[Dated source hashes and findings](../evidence/afta-role-assignment-review-2026-12-07.json) make this review reproducible. **No new Java tests were run for this documentation-only review.** Implementation activity remains 74 distinct commits; requirement statuses and charts remain unchanged.
