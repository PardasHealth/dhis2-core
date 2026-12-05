# Empty internal-password restore outcome safeguard

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event under review: AE-012. Required sinks: both logs and audit database. Status: Partial evidence.** This fixes an operation-outcome prerequisite for trustworthy reset auditing. It adds no AE-012 event producer or collection acceptance.

Current follow-up: [AE-012 records at transaction completion](afta-password-restore-dual-sink.md) now add bounded internal-restore collection. The outcome safeguard and original execution below remain historical; full password-change coverage is still open.

## Problem and change

A direct `DefaultUserService.restore` call with a valid proof and an empty internal password passed the non-null check. The method cleared the restore token, ID token, expiry and invitation flag, then called `encodeAndSetPassword`. That encoder intentionally leaves an internal password unchanged for empty input. The service nevertheless updated the user and returned `true`: the proof was consumed without the requested password being set.

`restore` now rejects empty **internal** password input before validating/consuming proof or updating the user. It returns `false` and leaves the existing password, proof, expiry and invitation state intact, so an otherwise valid proof can still be used with a valid nonempty password.

The guard matches the encoder's existing internal-password no-op boundary. Null rejection, nonempty restoration and external-authentication delegation retain their prior behavior. It selects no new minimum length, strength, reuse or whitespace-normalization rule. The current web account controller has a separate password-validation path; this evidence concerns direct service outcome fidelity and does not claim an ordinary HTTP validation bypass.

Implementation: [`76e1469ac7`](https://github.com/PardasHealth/dhis2-core/commit/76e1469ac77e2f7606b0577dfb22decde4bd098c).

| Code or check | Evidence |
| --- | --- |
| Restore guard and existing encoder behavior | [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java) |
| Recovery/invitation no-op rejection, state preservation and compatibility | [6 unit cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/user/PasswordRestoreOutcomeTest.java) |
| Real generated proofs, password encoding and PostgreSQL reload; existing authentication compatibility | [14 PostgreSQL cases](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Existing HTTP password-validation boundary | [AccountController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/AccountController.java) |
| Exact commands, tested hashes and failing-parent reproduction | [Execution record](../evidence/afta-password-restore-empty-input-2026-12-05.json) |

## Verification

**All 20 targeted tests passed, with zero failures, errors or skips.** The same six-case unit suite against the reviewed parent's service had **two failures**, with zero errors/skips: recovery and invitation empty-password calls returned success instead of rejection. The other four cases passed. Baseline hashes verify the parent production and identical baseline/final unit source.

Unit controls isolate proof acceptance, encoding and store delegation to exercise restore's outcome/consumption boundary. They cover empty internal input for both restore types, unchanged existing fields, nonempty delegation, null rejection and preserved external-authentication empty-input delegation.

Four added PostgreSQL service cases generate and validate real recovery/invitation proofs using the production service and password manager. After empty input, flush/clear/reload verifies that the stored password and proof fields remain unchanged and the proof is still valid. Positive nonempty cases verify the encoded password matches the new input and the proof/invitation fields are consumed. These readbacks occur within controlled test transactions; they are not postcommit audit-event collection evidence.

The existing ten authentication HTTP/listener/PostgreSQL cases remain passing. The fixture enables the canonical authentication sinks but disables business matrices, so these restore tests do not establish password-reset audit collection. CI now selects and requires the new unit suite alongside the existing PostgreSQL suite; hosted CI success is not claimed.

## Remaining AE-012 work

Define and verify the actual producer paths for password change/reset, including applicable self-service, administrator, recovery and invitation flows. Completion records must distinguish committed operations, rollback and rejected/failed attempts without including passwords, restore tokens or hashes. Matching collected log and audit-database records are still required.

This fix prevents a no-op restore from being labelled successful at the service boundary; it does not create that completion record. Nine other approved IDs retain some bounded both-sink evidence, and that count does not increase here. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) remains the full scope. **`FAU_GEN.1.1` remains Partial evidence.**
