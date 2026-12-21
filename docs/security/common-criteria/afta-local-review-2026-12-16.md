# Changelog review and membership revocation · 16 December 2026

The local baseline was `aed7dc82b6`. It includes the two changes in
`69265cbf32`. Keep the historical patches as recovery records only.
All six criteria below remain HIGH and partially implemented.

| Criterion | Enforcement | Regression coverage |
| --- | --- | --- |
| FAU_SAR.1.1-AC-001 | HibernateDataValueChangelogStore.getEntries | DataValueChangelogStoreTest.restrictsAuditRowsAndCountsToReadableData checks permitted and superuser reads. |
| FAU_SAR.2.1-AC-001 | reviewScope applies the same grants to list, count and DataValueKey reads. DataValueQueryParams delegates to the key overload. | restrictsAuditRowsAndCountsToReadableData checks an outside key and an explicit outside unit. |
| FAU_SAR.3.1-AC-001 | createEntriesQuery intersects user filters with access predicates before paging. | DataValueChangelogQueryBuilderTest covers filter construction. DataValueChangelogStoreTest checks counts. |
| FDP_ACC.1.1-AC-001 | reviewScope denies a caller without assigned organisation units. | deniesAllChangelogQueriesWithoutOrganisationUnits checks rows, count and key. |
| FDP_ACF.1.2-AC-001 | ReviewScope.query combines hierarchy membership with HibernateDataExportStore.getAllowedAocIds. | The PostgreSQL fixture uses the default attribute combination. Independently restricted combinations and descendant access still need proof. |
| FIA_USB.1.3-AC-001 | UserRoleSessionInvalidationListener.onGroupMembershipChanged expires the subject's sessions on committed removal. | UserRoleSessionInvalidationListenerTest covers rollback, commit, addition, missing subject and repeated bulk events. GroupMembershipMutationStoreTest and UserSessionInvalidationTest exercise adjacent boundaries separately. |

The session listener uses the existing fallback for events outside a transaction.
Mocked invalidation calls do not demonstrate next-request rejection across nodes,
SSO sessions, or background jobs. Direct database access and deployed reviewer
grants remain open. The baseline SHA had zero GitHub workflow runs.
