# Data approval audit review

[Direct commit to work](https://github.com/PardasHealth/dhis2-core/commit/242a3649e57da3264d4aaf218a5f6a67c5553d7f) · [paths, source hashes and test command](evidence/afta-levels-2026-12-14.json)

All three criteria are HIGH and Partially Implemented. In org.hisp.dhis.dataapproval,
DefaultDataApprovalAuditService.getDataApprovalAudits intersects requested levels
with user levels. An empty non-superuser scope now returns zero rows before the store
call because HibernateDataApprovalAuditStore.getDataApprovalAudits omits the predicate
for an empty filter. Denial leaves the requested levels intact on reuse. Existing
dimension checks still apply. No migration, configuration change or PR.

| Criterion | DataApprovalAuditServiceTest.approvalAuditLevelRestrictions |
| --- | --- |
| FAU_SAR.1.1-AC-001 | Check allowed level and preserved superuser access. |
| FAU_SAR.2.1-AC-001 | Reject disjoint levels repeatedly and verify no store call with no grants. |
| FAU_SAR.3.1-AC-001 | Check mixed requested levels and explicit superuser filter. |

The focused PostgreSQL selection also runs testDeleteDataApprovalAudits.
No claim for the existing disabled broader test. Other review paths, direct database
roles, full selected filters and [hosted CI](ci-2026-12-14.md) remain open.
