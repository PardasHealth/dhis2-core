# AE-023 cascade user and group grant merge

Verified: **9 December 2026**. Branch: `work`. Implementation: [`ea79b25c3d`](https://github.com/PardasHealth/dhis2-core/commit/ea79b25c3d1640b469de7c886cbeacfd58f1992b).

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, cascade mutation preparation. Required sinks remain both logs and the audit database.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) records the project selection, not a verbatim normative clause.

Previously, `DefaultCascadeSharingService.mergeSharing` joined mutating user/group merge calls with short-circuit `||`. When the user merge changed a target, the group merge did not execute. A target missing both grants received only its user grant in that cascade invocation. The fix evaluates both merges independently and reports the target if either changed.

**Eight unit cases pass, with zero failures, errors or skips.** The identical test source overlaid on snapshot `830c577461` produced one assertion failure and seven passing cases: the target missing both grant families had no group grant. Four combinations of existing user/group read/write grants verify both new read-only grants and preservation of existing read/write access. Additional controls cover dry-run reporting without mutation, denied atomic cascade, public-read targets and unreadable source grants. Source read/write grants remain unchanged.

The tests invoke the public cascade service with real Dashboard, Visualization and Sharing objects. ACL, schema and object-manager collaborators are mocked. CI selects the suite and checks that all eight cases execute; the YAML and embedded guard were checked locally. Hosted execution is not claimed.

| Artifact | Link |
| --- | --- |
| Independent merges | [Cascade service](../../../dhis-2/dhis-services/dhis-service-reporting/src/main/java/org/hisp/dhis/dashboard/impl/DefaultCascadeSharingService.java) |
| Eight regression cases | [Test source](../../../dhis-2/dhis-services/dhis-service-reporting/src/test/java/org/hisp/dhis/dashboard/impl/CascadeSharingGrantMergeTest.java) |
| Commands, source/report/log hashes, failing baseline and limits | [Execution record](../evidence/afta-cascade-grant-merge-2026-12-09.json) |
| Earlier path review | [Bulk and cascade acceptance](afta-sharing-permissions-review.md#9-december-follow-up-bulk-and-cascade-acceptance) |

This fixes mutation behavior before broader audit acceptance. It does not execute a database, HTTP request, Hibernate callback or either collected audit sink. Other cascade object types, mixed-object atomic/partial failures, commit/rollback, concurrency and production recovery remain open. **FAU_GEN.1.1 remains Partial evidence; 24 event IDs retain some bounded both-sink evidence, and none is newly accepted by these unit tests.**

Subsequent [native cascade verification](afta-cascade-permission-verification.md) adds six controlled Visualization cases with SQL readback and matching file/database records. The unit results above retain their original scope; broader cascade and deployment acceptance remain open.
