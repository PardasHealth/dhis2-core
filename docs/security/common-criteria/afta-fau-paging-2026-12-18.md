# Restricted audit paging · 18 December 2026

FAU_SAR.2.1-AC-001 and FAU_SAR.3.1-AC-001 remain HIGH and partially implemented.

HibernateDataValueChangelogStore orders both query paths by creation time and
then unique audit ID, both descending. For an unchanged result set this prevents
equal timestamps from making page boundaries ambiguous. Offset paging cannot
promise a consistent snapshot across requests with intervening writes.

DataValueChangelogQueryBuilderTest checks SQL ordering. In DataValueChangelogStoreTest,
pagesEqualTimestampsInIdOrderAfterApplyingReviewScope creates three records with
the same timestamp. A restricted reviewer sees only two IDs in descending order,
an empty third page and the same first page on repeat. The total stays at two.
The CI report check requires this case to run.

[Source and test hashes](evidence/afta-fau-paging-2026-12-18.json) cover 15 query tests and six
PostgreSQL tests with no failures or skips. The same local unit run passed 19
export tests. Direct JUnit used a checksum-verified temporary Commons IO jar
because the cached copy was corrupt. Other review routes, approved grants and
the complete filter matrix still need evidence.
