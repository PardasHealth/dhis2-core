# Tracked-entity audit review

**FAU_SAR.1.1-AC-002 and FAU_SAR.2.1-AC-002 remain Partially Implemented.**
Direct delivery to work. No new role, migration, configuration or PR.
[Local execution record and source hashes](evidence/afta-review-2026-12-14.json).
[Hosted CI limitation](ci-2026-12-14.md).

## Control

Under `dhis-2/dhis-tracker/src/main/java/org/hisp/dhis/tracker/audit/` in package
`org.hisp.dhis.tracker.audit`, DefaultTrackedEntityAuditService.java methods
`getTrackedEntityAudits` and `getTrackedEntityAuditsCount` now share `readableQuery`.
Previously the total included hidden rows and filtering happened after paging.
For non-superusers, access checks use the authenticated reviewer and
TrackerAccessManager.canRead before the store applies the page or count. Empty
authorized sets short-circuit because empty filters mean unrestricted to the store.
Explicit entity lists are checked directly. Otherwise TrackedEntityAuditStore.java
and HibernateTrackedEntityAuditStore.java method `getMatchingTrackedEntityUids`
select distinct candidate UIDs under the same date, actor and operation filters.
Superusers retain historical access, including audit entries for deleted entities.

## Verification and risk

In the corresponding test package, AuditReviewAccessTest covers denied and missing
targets, authorized page filters and superuser history. In
`dhis-2/dhis-test-integration/src/test/java/org/hisp/dhis/tracker/audit/`,
TrackedEntityAuditStoreTest.testGetAuditsByParams checks distinct matching UIDs.
DefaultTrackedEntityAuditServiceTest and TrackedEntityAuditConcurrencyTest poll on
the authenticated test thread. The initial asynchronous poll failed because the
worker had no security context. Production checks still require authentication.

Broad non-superuser searches can require one authorization decision per distinct
entity and a large SQL parameter list. Measure on deployment data before rollout.
Count and page are separate transactions. Database grants, remaining audit routes,
reviewer roles and concurrent permission changes require further verification.
