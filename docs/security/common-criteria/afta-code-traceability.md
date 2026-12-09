# AFTA requirements-to-code traceability: recent remediation

Updated: **9 December 2026**. Branch: `work`. Reviewed code snapshot:
`680eb298b1`. Subsequent documentation-only commits do not change that code.

This guide traces the 88 recent implementation fixes to selected checklist
rows, methods, regression tests and recorded execution evidence. For the complete
82-row source list, use the [row-by-row register](afta-requirement-traceability.md)
and [CSV](afta-requirement-traceability.csv). The authoritative assessment is
[the selected-checklist JSON](../evidence/afta-selected-checklist-2026-11-07.json).
Source hashes in dated evidence identify the exact versions tested; links here
show the methods in the reviewed code snapshot.

The primary list remains **78 entries: 45 partial, 8 gaps and 25 unresolved
requirements/edition definitions; none fully closed**. Three explicitly optional
entries and the original duplicated identifier retain their separate treatment.
These code fixes do not select missing AFTA policies or establish certification.

For current activity, charts and remaining acceptance work, see the
[progress snapshot](afta-remediation-progress.md#current-progress-snapshot).

## Approved event scope for FAU_GEN.1.1

**Selected source row 1 (`FAU_GEN.1.1`)** now has a [user-approved 62-event list](afta-fau-gen-1-1-approved-events.md) and an explicit requirement for **both logs and audit-database collection**. Trace verification and further fixes using `AE-001`–`AE-062` as well as source row 1. The source classifications do not establish verified event coverage. This documentation decision adds no implementation fix and leaves the current status Partial evidence.

The [AE-022 role-assignment source review](afta-role-assignment-review.md) records the pre-implementation collection-specific gap for **Selected source row 1 (`FAU_GEN.1.1`)**. The review itself adds no implementation fix. The [subsequent role-set delta implementation](afta-role-assignment-dual-sink.md) supplies the bounded execution evidence.

The [AE-056 scheduled-job execution source review](afta-job-execution-review.md) traces runner, independent SQL transactions and conditional hooks for **Selected source row 1 (`FAU_GEN.1.1`)**. Cancellation and persisted execution results need distinct evidence; this review adds no implementation fix or verified both-sink event.

The [AE-036 ownership-transfer source review](afta-tracker-ownership-transfer-review.md) separates the explicit transfer manager, previous ownership history, generic tracker updates and temporary override for **Selected source row 1 (`FAU_GEN.1.1`)**. It adds no implementation fix or verified transfer event.

The [AE-003 audit-configuration source review](afta-audit-configuration-change-review.md) maps requested/loaded/effective setting boundaries and existing internal property mutation for **Selected source row 1 (`FAU_GEN.1.1`)**. It adds no implementation fix or verified modification event.

The [AE-024 authentication entry-point source review](afta-authentication-entry-point-review.md) separates the main 401/redirect boundary from independent Basic, JWT/PAT and authorization-server paths for **Selected source row 1 (`FAU_GEN.1.1`)**. It adds no implementation fix or runtime acceptance.

The [AE-023 sharing/permission source review](afta-sharing-permissions-review.md) maps legacy/typed/bulk/cascade/SQL writes and validation/snapshot boundaries for **Selected source row 1 (`FAU_GEN.1.1`)**. It adds no implementation fix or verified both-sink event.

## How to read the row references

**29 (`FIA_AFL.1.1`)** means **original checklist entry 29**, whose requirement ID
is **`FIA_AFL.1.1`**. The number 29 is not a standards chapter, severity, test
count or completion percentage. It locates the entry in the original numbered
[checklist review](afta-selected-requirements-review.csv).

| Part | Meaning |
| --- | --- |
| `29` | Original source-list entry number |
| `FIA` | Identification and authentication class |
| `AFL` | Authentication failures family |
| First `.1` | Component 1: authentication failure handling |
| Final `.1` | Element 1 within that component |

Read an implementation row as: “This commit fixes the described behavior relevant
to these source entries.” A listed entry remains partial until its complete
selected definition and acceptance work are satisfied.

## Implementation summary

**Selected source rows** identify the original checklist entries affected by each
applied fix. Use the implementation commit for the code diff and the dated
execution record for the exact tested source, tests and outcomes. A linked fix
does not close every acceptance condition in those rows.

| **Selected source rows** | Behavior corrected | Implementation commit | Detailed trace and execution evidence |
| --- | --- | --- | --- |
| 1–3: `FAU_GEN.1.1`, `FAU_GEN.1.2`, `FAU_GEN.2.1` | Emit token-failure events, retain available local identity/connection context, clear stale authentication, isolate password counters | [760ade1f11](https://github.com/PardasHealth/dhis2-core/commit/760ade1f11) | [Token failure audit trace](afta-token-failure-audit.md), [62-case record](../evidence/afta-token-failure-audit-2026-11-15.json) |
| 2: `FAU_GEN.1.2` | Use the servlet-resolved audit address instead of client-supplied forwarding headers | [5d426cda14](https://github.com/PardasHealth/dhis2-core/commit/5d426cda14) | [Address-source trace](afta-authentication-address-source.md), [88-case record](../evidence/afta-authentication-address-source-2026-11-15.json) |
| 39: `FIA_USB.1.3` | Preserve session-expiration markers for next-request revocation; share the corrected service with the admin endpoint | [7af7d5a659](https://github.com/PardasHealth/dhis2-core/commit/7af7d5a659) | [Global revocation trace](afta-global-session-invalidation.md), [31-case record](../evidence/afta-global-session-invalidation-2026-11-15.json) |
| 29 and 37: `FIA_AFL.1.1`, `FIA_USB.1.1` | Handle optional OIDC event details and associate bookkeeping with the resolved local account | [efea229e58](https://github.com/PardasHealth/dhis2-core/commit/efea229e58) | [OIDC account-association trace](afta-oidc-event-account-association.md), [81-case record](../evidence/afta-oidc-event-account-association-2026-11-15.json) |
| 29–30: `FIA_AFL.1.1`, `FIA_AFL.1.2` | Commit concurrent failure increments atomically in local and Redis caches, retaining existing thresholds/expiry | [bc6b67654b](https://github.com/PardasHealth/dhis2-core/commit/bc6b67654b) | [Atomic-counter trace](afta-atomic-failure-counters.md), [132-case record](../evidence/afta-atomic-failure-counters-2026-11-15.json) |
| 29 and 37–39: `FIA_AFL.1.1`, `FIA_USB.1.1/.2/.3` | Bind persisted current-user/MFA targets to authenticated UID, not reusable names | [11240d03e0](https://github.com/PardasHealth/dhis2-core/commit/11240d03e0) | [Current-user/MFA UID trace](afta-current-user-uid-binding.md), [145-case record](../evidence/afta-current-user-uid-binding-2026-11-15.json) |
| 35–36: `FIA_UAU.5.1/.2` | Encode TOTP provisioning label/query values to contain URI delimiters | [410acbc03e](https://github.com/PardasHealth/dhis2-core/commit/410acbc03e) | [Provisioning URI trace](afta-totp-provisioning-uri.md), [execution record](../evidence/afta-totp-provisioning-uri-2026-11-16.json) |
| 37–39: `FIA_USB.1.1/.2/.3` | Retain selected account during email disable challenge validation, delivery and persistence | [a9152350ac](https://github.com/PardasHealth/dhis2-core/commit/a9152350ac) | [Email challenge trace](afta-email-challenge-identity.md), [execution record](../evidence/afta-email-challenge-identity-2026-11-16.json) |
| 36–39: `FIA_UAU.5.2`, `FIA_USB.1.1/.2/.3` | Issue login email challenges by principal UID, rejecting missing/deleted owners without name fallback | [a107b60400](https://github.com/PardasHealth/dhis2-core/commit/a107b60400) | [Login challenge UID trace](afta-login-email-challenge-uid.md), [execution record](../evidence/afta-login-email-challenge-uid-2026-11-16.json) |
| 1–3, 29–30 and 36: audit, `FIA_AFL.1.1/.2`, `FIA_UAU.5.2` | Map rejected MFA proofs to failure events and existing configured lockout; exclude successful challenge issuance | [51eb123a81](https://github.com/PardasHealth/dhis2-core/commit/51eb123a81) | [MFA failure-event trace](afta-mfa-failure-events.md), [execution record](../evidence/afta-mfa-failure-events-2026-11-16.json) |
| 2: `FAU_GEN.1.2` | Retain success request context with copied factor details and cleared submitted OTP | [1114c5c925](https://github.com/PardasHealth/dhis2-core/commit/1114c5c925) | [Success context trace](afta-login-success-context.md), [execution record](../evidence/afta-login-success-context-2026-11-16.json) |
| 29: `FIA_AFL.1.1`; 37: `FIA_USB.1.1`; 38: `FIA_USB.1.2`; 39: `FIA_USB.1.3` | Applied 16 November: mapped OIDC bookkeeping follows principal UID and retains its entity through success updates | [90c44ffa76](https://github.com/PardasHealth/dhis2-core/commit/90c44ffa76) | [Per-row UID trace](afta-oidc-event-uid-binding.md), [execution record](../evidence/afta-oidc-event-uid-binding-2026-11-16.json) |
| 1: `FAU_GEN.1.1`; 29: `FIA_AFL.1.1` | Applied 16 November: token rejection catch excludes downstream failures, retaining their own handling/event attribution | [38ffff2be6](https://github.com/PardasHealth/dhis2-core/commit/38ffff2be6e2768a8d6730c68a5b5d0a5f88ab26) | [Per-row boundary trace](afta-token-failure-boundary.md), [execution record](../evidence/afta-token-failure-boundary-2026-11-16.json) |
| 20: `FDP_RIP.2.1` | Applied 16 November: best-effort clearing of resolver-owned raw-token array on processing success/failure; full residual-data guarantee remains Gap | [20342bc346](https://github.com/PardasHealth/dhis2-core/commit/20342bc3467840a006afdf4596a024ea96e04458) | [Bounded buffer-hygiene trace](afta-token-secret-buffer.md), [execution record](../evidence/afta-token-secret-buffer-2026-11-16.json) |
| 20: `FDP_RIP.2.1` | Applied 16 November: both checksum validators clear their extracted arrays while retaining caller input; full residual-data guarantee remains Gap | [f9ab1c6c86](https://github.com/PardasHealth/dhis2-core/commit/f9ab1c6c86eb6cb22f866a479e42bb37b347e1bf) | [Checksum-copy trace](afta-token-checksum-buffers.md), [execution record](../evidence/afta-token-checksum-buffers-2026-11-16.json) |
| 20: `FDP_RIP.2.1` | Applied 16 November: hash/CRC helpers clear owned UTF-8 storage, preserve caller inputs and retain digest/token formats; full residual-data guarantee remains Gap | [469ad5a9d0](https://github.com/PardasHealth/dhis2-core/commit/469ad5a9d024e9a6f7cd6002b51101274e7cb30f) | [Hash/CRC buffer trace](afta-hash-crc-buffer-hygiene.md), [execution record](../evidence/afta-hash-crc-buffer-hygiene-2026-11-16.json) |
| 20: `FDP_RIP.2.1` | Applied 18 November: clear generation-owned components and unreturned plaintext on wrapper failure; retain successful caller output; full residual-data guarantee remains Gap | [2493199a48](https://github.com/PardasHealth/dhis2-core/commit/2493199a48ff5e85a5688177eccc33c8643edbd9) | [Generation ownership trace](afta-token-generation-buffer-hygiene.md), [execution record](../evidence/afta-token-generation-buffer-hygiene-2026-11-18.json) |
| 27: `FDP_SDI.2.1`; 28: `FDP_SDI.2.2` | Applied 18 November: opt-in signed audit records; verify before decoding, ERROR alert and blocked query/count on tampering; both rows now Partial evidence | [399eaa924a](https://github.com/PardasHealth/dhis2-core/commit/399eaa924a9f7bd24963cc225db07b651738b96d) | [Audit integrity trace](afta-audit-record-integrity.md), [execution record](../evidence/afta-audit-record-integrity-2026-11-18.json) |
| 49: `FPT_STM.1.1` | Applied 18 November: measure optional audit-buffer delays monotonically and order by actual expiry; trusted-time status remains Gap | [b8898fc224](https://github.com/PardasHealth/dhis2-core/commit/b8898fc224ef730cbf45329812e3e96c96633e54) | [Monotonic delay trace](afta-audit-monotonic-delay.md), [execution record](../evidence/afta-audit-monotonic-delay-2026-11-18.json) |
| 52: `FRU_FLT.1.1` | Applied 18 November: atomic optional audit-buffer capacity/deduplication and coordination with retry requeue; full fault tolerance remains Gap | [7318e85b9d](https://github.com/PardasHealth/dhis2-core/commit/7318e85b9d628c29d25705c96d0414e5264b948c) | [Buffer capacity trace](afta-audit-buffer-capacity.md), [execution record](../evidence/afta-audit-buffer-capacity-2026-11-18.json) |
| 52: `FRU_FLT.1.1` | Applied 21 November: reject missing/blank audit destinations so the scheduler retains failed events for retry; full fault tolerance remains Gap | [376bd531a2](https://github.com/PardasHealth/dhis2-core/commit/376bd531a2103e6ed0da6a98e1b74c36b11d130b) | [Destination failure trace](afta-audit-destination-failure.md), [execution record](../evidence/afta-audit-destination-failure-2026-11-21.json) |
| 1: `FAU_GEN.1.1`; 52: `FRU_FLT.1.1` | Applied 21 November: stop direct/buffered publication after audit payload serialization failure; safe failure marker; statuses unchanged | [532ef82f92](https://github.com/PardasHealth/dhis2-core/commit/532ef82f92eae405f042099435ef7102095e2269) | [Payload failure trace](afta-audit-payload-failure.md), [execution record](../evidence/afta-audit-payload-failure-2026-11-21.json) |
| 48: `FPT_TDC.1.1` | Applied 21 November: reject duplicate/trailing audit JSON before logging/storage; isolate strict reader and generic failure diagnostics; status remains Gap | [76ed5687b5](https://github.com/PardasHealth/dhis2-core/commit/76ed5687b5994391342a56df6668dd0da814ee1c) | [Message validation trace](afta-audit-message-validation.md), [execution record](../evidence/afta-audit-message-validation-2026-11-21.json) |
| 48: `FPT_TDC.1.1` | Applied 21 November: require message scope to match each receiving audit consumer before sinks; reject missing scope and null roots; status remains Gap | [29a53061e8](https://github.com/PardasHealth/dhis2-core/commit/29a53061e83a51c53d7573d407ea92dbd304ab7d) | [Destination scope trace](afta-audit-destination-scope.md), [execution record](../evidence/afta-audit-destination-scope-2026-11-21.json) |
| 2: `FAU_GEN.1.2`; 48: `FPT_TDC.1.1` | Applied 21 November: require audit type and reject numeric type/scope enums before sinks; statuses unchanged | [b80da28532](https://github.com/PardasHealth/dhis2-core/commit/b80da28532223c385729f1886f802cf5e9bc3365) | [Event type trace](afta-audit-event-type.md), [execution record](../evidence/afta-audit-event-type-2026-11-21.json) |
| 20: `FDP_RIP.2.1` | Applied 21 November: clear TOTP precheck-owned decoded secret bytes on valid/rejected input; full residual protection remains Gap | [8c36aaa0c5](https://github.com/PardasHealth/dhis2-core/commit/8c36aaa0c58db153945a8d513567e169d9c5ab8f) | [TOTP buffer trace](afta-totp-validation-buffer.md), [execution record](../evidence/afta-totp-validation-buffer-2026-11-21.json) |
| 20: `FDP_RIP.2.1` | Applied 23 November: clear enrollment-owned raw TOTP seed after encoding or encoder failure, before user mutation/persistence; full residual protection remains Gap | [46af98846e](https://github.com/PardasHealth/dhis2-core/commit/46af98846e7b30daf77de51e85baaa8f4f3bbae1) | [Enrollment buffer trace](afta-totp-enrollment-buffer.md), [execution record](../evidence/afta-totp-enrollment-buffer-2026-11-23.json) |
| 46: `FPT_FLS.1.1` | Applied 23 November: preserve TOTP failure rejection with fixed diagnostics and no attached decoder/verifier exceptions; full failure model remains open | [635df509a8](https://github.com/PardasHealth/dhis2-core/commit/635df509a80c9615d341828dd3c13a5f0bfbd949) | [Failure diagnostic trace](afta-totp-failure-diagnostics.md), [execution record](../evidence/afta-totp-failure-diagnostics-2026-11-23.json) |
| 46: `FPT_FLS.1.1` | Applied 23 November: retain QR failure E3026/empty response with fixed diagnostics and no attached provisioning exceptions; full failure model remains open | [b96f3a2d52](https://github.com/PardasHealth/dhis2-core/commit/b96f3a2d52c4f720f06796ae380fce2ab3485181) | [QR failure trace](afta-totp-qr-failure.md), [execution record](../evidence/afta-totp-qr-failure-2026-11-23.json) |
| 20: `FDP_RIP.2.1` | Applied 23 November: clear fingerprint-owned UTF-8 replay challenge bytes on hashing success/failure; retain fingerprint/replay behavior; full residual protection remains Gap | [bfbb87408c](https://github.com/PardasHealth/dhis2-core/commit/bfbb87408c6c92835cd90654815f511a9d7e8615) | [Replay buffer trace](afta-replay-fingerprint-buffer.md), [execution record](../evidence/afta-replay-fingerprint-buffer-2026-11-23.json) |
| 20: `FDP_RIP.2.1` | Applied 23 November: clear current QR-owned input/output/matrix buffers while retaining returned image and error/normalization behavior; full residual protection remains Gap | [b5313faa57](https://github.com/PardasHealth/dhis2-core/commit/b5313faa57d714e6721404f3f59d926a5928ca88) | [QR buffer trace](afta-qr-owned-buffers.md), [execution record](../evidence/afta-qr-owned-buffers-2026-11-23.json) |
| 20: `FDP_RIP.2.1` | Applied 23 November: clear audit codec-owned plaintext/current output buffers while retaining caller data and error/codec semantics; full residual protection remains Gap | [fdf52396c2](https://github.com/PardasHealth/dhis2-core/commit/fdf52396c23f065c8ef542c28799415cc54701e1) | [Audit codec trace](afta-audit-codec-buffers.md), [execution record](../evidence/afta-audit-codec-buffers-2026-11-23.json) |
| 20: `FDP_RIP.2.1` | Applied 23 November: clear email-code/secure-token wrapper-owned random characters, retaining returned strings and caller character ownership; full residual protection remains Gap | [e98b283c8b](https://github.com/PardasHealth/dhis2-core/commit/e98b283c8be740d62e39bad3b87152b3532da930) | [Generated character trace](afta-generated-secret-characters.md), [execution record](../evidence/afta-generated-secret-characters-2026-11-23.json) |
| 20: `FDP_RIP.2.1`; 46: `FPT_FLS.1.1`; 48: `FPT_TDC.1.1` | Applied 23 November: fail generated PKCE requests on S256 downgrade, reject reserved extra overrides and clear owned verifier bytes; statuses unchanged | [e3d4f49dd2](https://github.com/PardasHealth/dhis2-core/commit/e3d4f49dd2158875c8caae9add912d30326e2c7a) | [PKCE failure trace](afta-pkce-failure-policy.md), [execution record](../evidence/afta-pkce-failure-policy-2026-11-23.json) |
| 46: `FPT_FLS.1.1`; 48: `FPT_TDC.1.1` | Applied 28 November: reject conflicting authorization security extras while retaining generated fields and provider hints; statuses unchanged | [be26248818](https://github.com/PardasHealth/dhis2-core/commit/be2624881835aff359ded8877c1e29326f00cf46) | [Parameter-policy trace](afta-oidc-authorization-parameters.md), [execution record](../evidence/afta-oidc-authorization-parameters-2026-11-28.json) |
| 36: `FIA_UAU.5.2`; 59: `FTA_TSE.1.1` (related bearer admission) | Applied 29 November: reject mapped disabled/expired JWT accounts and recheck each request; full session policy remains open | [8ba0cab106](https://github.com/PardasHealth/dhis2-core/commit/8ba0cab106df3c4fd1024132183b2d34a59fb136) | [Account-state trace](afta-jwt-account-state.md), [execution record](../evidence/afta-jwt-account-state-2026-11-29.json) |
| 46: `FPT_FLS.1.1`; 48: `FPT_TDC.1.1` | Applied 29 November: validate JWT mapping key/string before lookup and reject with fixed messages excluding claim values; statuses unchanged | [5e603c0a1c](https://github.com/PardasHealth/dhis2-core/commit/5e603c0a1c429b9260b5e3237d45995eb0f50352) | [Mapping-claim trace](afta-jwt-mapping-claims.md), [execution record](../evidence/afta-jwt-mapping-claims-2026-11-29.json) |
| 46: `FPT_FLS.1.1`; 48: `FPT_TDC.1.1` | Applied 29 November: validate interactive OIDC mapping after Spring processing and use fixed failure/debug diagnostics; statuses unchanged | [50205759d7](https://github.com/PardasHealth/dhis2-core/commit/50205759d7ea48b1ed55f76ecb73e0d6759b9800) | [OIDC mapping trace](afta-oidc-user-mapping.md), [execution record](../evidence/afta-oidc-user-mapping-2026-11-29.json) |
| 48: `FPT_TDC.1.1`; 59: `FTA_TSE.1.1` (related provider admission) | Applied 30 November: recheck issuer registration per JWT resolution, evict removals and rebuild replacement providers; statuses remain Gap | [98ef3b30e6](https://github.com/PardasHealth/dhis2-core/commit/98ef3b30e602f4756a800f77733e108ce07df76d) | [Registration freshness trace](afta-jwt-registration-freshness.md), [execution record](../evidence/afta-jwt-registration-freshness-2026-11-30.json) |
| 46: `FPT_FLS.1.1`; 48: `FPT_TDC.1.1` | Applied 30 November: fixed parser/decoder errors without caught messages/causes, preserved failure classes and early blank-issuer rejection; statuses unchanged | [8a6e590f32](https://github.com/PardasHealth/dhis2-core/commit/8a6e590f326cfe6172118e1f58443208bdb7387a) | [JWT diagnostic trace](afta-jwt-failure-diagnostics.md), [execution record](../evidence/afta-jwt-failure-diagnostics-2026-11-30.json) |
| 20: `FDP_RIP.2.1` | Applied 30 November: clear four owned keystore/password character copies after load success/failure, retain borrowed pins and working keys; status remains Gap | [648b10b78b](https://github.com/PardasHealth/dhis2-core/commit/648b10b78b4b2d731ea9128c40799d17906adc51) | [Keystore password trace](afta-keystore-password-buffers.md), [execution record](../evidence/afta-keystore-password-buffers-2026-11-30.json) |
| 37–39: `FIA_USB.1.1/.2/.3` | Applied 1 December: bind linked logout to authenticated UID and validate current linked-group membership before timestamp writes | [6856b0b9ea](https://github.com/PardasHealth/dhis2-core/commit/6856b0b9eaa281fc423c2828d3b88241ec81e0e7) | [Linked logout identity trace](afta-linked-logout-identity.md), [27-test execution record](../evidence/afta-linked-logout-identity-2026-12-01.json) |
| 38: `FIA_USB.1.2`; 59: `FTA_TSE.1.1` | Applied 1 December: enforce existing impersonation target account-status flags before switched authentication | [7c4cfd1a49](https://github.com/PardasHealth/dhis2-core/commit/7c4cfd1a49d2af401172ff6a44692ca846715ba5) | [Impersonation admission trace](afta-impersonation-account-status.md), [22-test execution record](../evidence/afta-impersonation-account-status-2026-12-01.json) |
| 1: `FAU_GEN.1.1` | Applied 5 December: survey generation paths and preserve explicit API event selection across JVM locales | [962be3bc14](https://github.com/PardasHealth/dhis2-core/commit/962be3bc14d8609bba6123e1cda8fca8caa95e8e) | [Audit-generation survey](afta-audit-generation-survey.md), [27-test execution record](../evidence/afta-audit-generation-locale-2026-12-05.json) |
| 1: `FAU_GEN.1.1` | Applied 5 December: emit own-context correlated lifecycle records, with duplicate/hierarchy/failure and close-order controls | [b3e67893b2](https://github.com/PardasHealth/dhis2-core/commit/b3e67893b2b3f06196964fd0c189ca1787e60abc) | [Audit-context lifecycle trace](afta-audit-context-lifecycle.md), [37-test execution record](../evidence/afta-audit-context-lifecycle-2026-12-05.json) |
| 1: `FAU_GEN.1.1` | Applied 5 December: retain switch-user records when target details are absent, preserving available actor/address and escaping | [916b7270c2](https://github.com/PardasHealth/dhis2-core/commit/916b7270c258e0c096f50a3da550a8f8758b1a53) | [Absent-target audit trace](afta-switch-user-audit-target.md), [25-test execution record](../evidence/afta-switch-user-audit-target-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-007/008/009 | Applied 5 December: canonical logs/audit-database records, independent persistence and missing JSON-login precheck failure events | [f76f119d80](https://github.com/PardasHealth/dhis2-core/commit/f76f119d80f703caafcdb7f6d97775e9ac346015) | [Authentication both-sink trace](afta-authentication-dual-sink.md), [67-test execution record](../evidence/afta-authentication-dual-sink-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-001/AE-002 | Applied 5 December: synchronous lifecycle publication and canonical logs/database collection, with actual file/PostgreSQL readback | [9c56669c69](https://github.com/PardasHealth/dhis2-core/commit/9c56669c69f3ad406d90a4516ac29c7268e44bb6) | [Lifecycle both-sink trace](afta-lifecycle-dual-sink.md), [60-test execution record](../evidence/afta-lifecycle-dual-sink-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-004/AE-005 | Applied 5 December: central audit-table access/deletion metadata with commit/rollback and canonical logs/database collection | [ffda7a53e0](https://github.com/PardasHealth/dhis2-core/commit/ffda7a53e0f74652c87152404c9a850d0054df8d) | [Audit-log management trace](afta-audit-log-management.md), [94-test execution record](../evidence/afta-audit-log-management-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-006 | Applied 5 December: fixed processing-failure marker and cause-free JMS exception; real redelivery/recovery retained | [50456e4553](https://github.com/PardasHealth/dhis2-core/commit/50456e45532aadc25287df74871c44e26ab0cb2e) | [Consumer failure diagnostics](afta-audit-consumer-failure-diagnostics.md), [16-test execution record](../evidence/afta-audit-consumer-failure-diagnostics-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-007/AE-008/AE-009 | Applied 5 December: synchronous canonical authentication collection with queued-executor and real PostgreSQL/file checks | [353eedbce7](https://github.com/PardasHealth/dhis2-core/commit/353eedbce75378abee04f5123f9b67fdb1c92677) | [Synchronous authentication trace](afta-authentication-synchronous-collection.md), [27-test execution record](../evidence/afta-authentication-synchronous-collection-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-010 | Applied 5 December: committed login-counter threshold signal and canonical logs/database collection, with concurrency/retry controls | [82ee622663](https://github.com/PardasHealth/dhis2-core/commit/82ee62266351e2e32f3ba64379f558680ed80b24) | [Login-lockout trace](afta-login-lockout-dual-sink.md), [32-test execution record](../evidence/afta-login-lockout-dual-sink-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-011 | Applied 5 December: observed locked-counter removal, atomic local/Redis support and canonical logs/database collection | [d065908047](https://github.com/PardasHealth/dhis2-core/commit/d0659080476bd0ff5e9f1e5d5ce04935195e0867) | [Login-unlock trace](afta-login-unlock-dual-sink.md), [57-test execution record](../evidence/afta-login-unlock-dual-sink-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-012 prerequisite | Applied 5 December: reject false-success empty internal-password restore before proof consumption; collection remains open | [76e1469ac7](https://github.com/PardasHealth/dhis2-core/commit/76e1469ac77e2f7606b0577dfb22decde4bd098c) | [Restore-outcome trace](afta-password-restore-empty-input.md), [20-test execution record](../evidence/afta-password-restore-empty-input-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-012 | Applied 5 December: safe internal-restore signal and canonical records of enclosing transaction outcomes | [48df07a919](https://github.com/PardasHealth/dhis2-core/commit/48df07a91964b536bea1a10cd10f278db5cdc4d5) | [Restore collection trace](afta-password-restore-dual-sink.md), [45-test execution record](../evidence/afta-password-restore-dual-sink-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-013 | Applied 5 December: safe session-destruction notification observation and canonical logs/database collection, preserving cleanup on failure | [6f7fefd115](https://github.com/PardasHealth/dhis2-core/commit/6f7fefd115fdc0b42bef41eac7862f33e1bd44d1) | [Session notification trace](afta-session-destruction-dual-sink.md), [32-test execution record](../evidence/afta-session-destruction-dual-sink-2026-12-05.json) |
| 1: `FAU_GEN.1.1`; AE-014 | Applied 6 December: token-store/metadata-import snapshots and synchronous transaction-outcome collection in both sinks | [cdc0bd9ea7](https://github.com/PardasHealth/dhis2-core/commit/cdc0bd9ea7450b995ce746872a280a6aa75df061) | [Token mutation trace](afta-token-mutation-dual-sink.md), [45-test execution record](../evidence/afta-token-mutation-dual-sink-2026-12-06.json) |
| 1: `FAU_GEN.1.1`; AE-015 | Applied 6 December: staged MFA configuration metadata and synchronous transaction outcomes in both sinks | [d012e3ef60](https://github.com/PardasHealth/dhis2-core/commit/d012e3ef60e3b59af48655effe7440b7ab636854) | [MFA change trace](afta-two-factor-mutation-dual-sink.md), [67-test execution record](../evidence/afta-two-factor-mutation-dual-sink-2026-12-06.json) |
| 1: `FAU_GEN.1.1`; AE-016/AE-018 | Applied 6 December: safe user-account lifecycle snapshots and transaction-outcome collection in both sinks | [c1a600ef83](https://github.com/PardasHealth/dhis2-core/commit/c1a600ef83c86408485445b3a45a21719162d0b5) | [Account lifecycle trace](afta-user-account-lifecycle-dual-sink.md), [53-test execution record](../evidence/afta-user-account-lifecycle-dual-sink-2026-12-06.json) |
| 1: `FAU_GEN.1.1`; AE-017 | Applied 6 December: safe account update/merge/internal/metadata request snapshots and both-sink completion collection | [77d0932625](https://github.com/PardasHealth/dhis2-core/commit/77d09326255f0dc3f2c7835eece4d05040c5f0ab) | [Account modification trace](afta-user-account-modification-dual-sink.md), [74-test execution record](../evidence/afta-user-account-modification-dual-sink-2026-12-06.json) |
| 1: `FAU_GEN.1.1`; AE-020/AE-021 | Applied 6 December: safe role/group CRUD requests and transaction-outcome collection in both sinks | [6b1aba46de](https://github.com/PardasHealth/dhis2-core/commit/6b1aba46de0a098322d36eb0f780ed4f3cba2261) | [Role/group trace](afta-role-group-mutation-dual-sink.md), [135-test execution record](../evidence/afta-role-group-mutation-dual-sink-2026-12-06.json) |
| 1: `FAU_GEN.1.1`; AE-019 | Applied 6 December: safe disabled-flag Hibernate completion snapshots and canonical both-sink records | [d54b83553c](https://github.com/PardasHealth/dhis2-core/commit/d54b83553cc31eb373ffed32379df07e4564d957) | [Account status trace](afta-account-status-completion-dual-sink.md), [88-test execution record](../evidence/afta-account-status-completion-dual-sink-2026-12-06.json) |
| 1: `FAU_GEN.1.1`; AE-022 group subset | Applied 7 December: positive SQL membership pair snapshots and canonical completion collection | [72380663bc](https://github.com/PardasHealth/dhis2-core/commit/72380663bc85c79c25e8521fdfb9a3b6b041a036) | [Membership trace](afta-group-membership-dual-sink.md), [101-test execution record](../evidence/afta-group-membership-dual-sink-2026-12-06.json) |
| 1: `FAU_GEN.1.1`; AE-022 role subset | Applied 7 December: safe existing role-set UID differences and canonical completion collection | [a588899104](https://github.com/PardasHealth/dhis2-core/commit/a588899104d1f150d3350cdbeb0bc8ed3d4d3c43) | [Role assignment trace](afta-role-assignment-dual-sink.md), [124-test execution record](../evidence/afta-role-assignment-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-022 initial role subset | Applied 7 December: safe native insert-action role UIDs and both-sink completion | [3c467a4dea](https://github.com/PardasHealth/dhis2-core/commit/3c467a4dea6555fee86ffdcce4bfbb912006c0ff) | [Initial role trace](afta-initial-role-assignment-dual-sink.md), [142-test execution record](../evidence/afta-initial-role-assignment-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-022 bulk group subset | Applied 7 December: exact deleted pair UIDs and both-sink completion | [9ac2cbc2be](https://github.com/PardasHealth/dhis2-core/commit/9ac2cbc2beaf3be0123b815966e607aab8492e72) | [Bulk group trace](afta-bulk-group-membership-dual-sink.md), [144-test execution record](../evidence/afta-bulk-group-membership-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-022 bulk role subset | Applied 7 December: exact deleted role row identities/count and both-sink completion | [c44366b85b](https://github.com/PardasHealth/dhis2-core/commit/c44366b85b42ae228f2593903d4ebabc53dd726d) | [Bulk role trace](afta-bulk-role-membership-dual-sink.md), [166-test execution record](../evidence/afta-bulk-role-membership-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-022 SQL copy subset | Applied 7 December: inserted role rows, safe source/target UIDs and both-sink completion | [41cd025e84](https://github.com/PardasHealth/dhis2-core/commit/41cd025e840e73a841cd79edaedbe1cc6df95b00) | [Role-copy trace](afta-role-membership-copy-dual-sink.md), [184-test execution record](../evidence/afta-role-membership-copy-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-016 SQL replication subset | Applied 7 December: positive account SQL copy UID/count snapshot and both-sink completion | [3035dd731f](https://github.com/PardasHealth/dhis2-core/commit/3035dd731f9b81ff65d94539602691761e1280f5) | [Account SQL-copy trace](afta-account-sql-copy-dual-sink.md), [164-test execution record](../evidence/afta-account-sql-copy-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-054 setting PUT subset | Applied 7 December: safe five-key SQL write observations and both-sink completion | [223b617bc8](https://github.com/PardasHealth/dhis2-core/commit/223b617bc87ca2f907452e04f1928f61a432827e) | [Security setting trace](afta-security-setting-writes-dual-sink.md), [171-test execution record](../evidence/afta-security-setting-writes-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-054 setting deletion subset | Applied 7 December: actual deleted names, preserved counts and both-sink completion | [9513200908](https://github.com/PardasHealth/dhis2-core/commit/951320090851db644dd2dcd6e1dc10c1fa886b79) | [Setting deletion trace](afta-security-setting-deletes-dual-sink.md), [200-test execution record](../evidence/afta-security-setting-deletes-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-055 job CRUD subset | Applied 7 December: safe job/caller UID/op requests and both-sink completion | [0cd6c5feb9](https://github.com/PardasHealth/dhis2-core/commit/0cd6c5feb9d934350d050fa3a97287c548b34040) | [Job configuration trace](afta-job-configuration-dual-sink.md), [249-test execution record](../evidence/afta-job-configuration-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-056 accepted-start subset | Applied 7 December: safe UID-only committed admission and immediate both-sink collection | [3265d535c6](https://github.com/PardasHealth/dhis2-core/commit/3265d535c6f5d89e09b2069060b6a579dcd6d540) | [Start collection trace](afta-job-start-dual-sink.md), [185-test execution record](../evidence/afta-job-start-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-056 exact finish subset | Applied 7 December: safe requested/returned execution status and immediate both-sink collection | [3f1091f07c](https://github.com/PardasHealth/dhis2-core/commit/3f1091f07cf2397cd94802de76c6f1f807604b1d) | [Finish trace](afta-job-finish-dual-sink.md), [222-test execution record](../evidence/afta-job-finish-dual-sink-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-023 validation preparation | Applied 7 December: reject typed sharing errors before entity changes/persistence | [211d9994f9](https://github.com/PardasHealth/dhis2-core/commit/211d9994f92aeb496cc04b0f03371514486cb359) | [Validation trace](afta-sharing-validation-boundary.md), [216-test execution record](../evidence/afta-sharing-validation-boundary-2026-12-07.json) |
| 1: `FAU_GEN.1.1`; AE-023 legacy validation preparation | Applied 7 December: defer managed-state writes until all masks validate | [0a3ba225c5](https://github.com/PardasHealth/dhis2-core/commit/0a3ba225c578cd60959c55cd4df76609392017eb) | [Legacy validation trace](afta-legacy-sharing-validation-boundary.md), [223-test execution record](../evidence/afta-legacy-sharing-validation-boundary-2026-12-08.json) |
| 1: `FAU_GEN.1.1`; AE-023 supported ORM subset | Applied 9 December: immutable permission-field flags/counts and both-sink completion | [3cae05dbf1](https://github.com/PardasHealth/dhis2-core/commit/3cae05dbf1386d75be9c6319155f5649906ea62c) | [Permission-field trace](afta-sharing-permission-dual-sink.md), [267-test execution record](../evidence/afta-sharing-permission-dual-sink-2026-12-09.json) |
| 1: `FAU_GEN.1.1`; AE-023 cascade preparation | Applied 9 December: run both grant-family merges | [ea79b25c3d](https://github.com/PardasHealth/dhis2-core/commit/ea79b25c3d1640b469de7c886cbeacfd58f1992b) | [Eight-case regression and one-failure baseline](afta-cascade-grant-merge.md) |
| 1: `FAU_GEN.1.1`; AE-023 cascade verification only | Verified 9 December: native Visualization apply/dry-run/no-op and enclosing outcomes | [09ebe45c39](https://github.com/PardasHealth/dhis2-core/commit/09ebe45c399ca0cf25379b8c30c614f4a9422606) | [228-case execution and remaining acceptance](afta-cascade-permission-verification.md); no implementation-count change |
| 1: `FAU_GEN.1.1`; AE-023 mixed-target verification only | Verified 9 December: real limited-user ACL, atomic denial and best-effort outcomes | [769fb7ebe5](https://github.com/PardasHealth/dhis2-core/commit/769fb7ebe5d1e9ad6ca87e9408ec455d92c6e8b2) | [232-case execution and remaining acceptance](afta-cascade-mixed-permission-verification.md); no implementation-count change |
| 1: `FAU_GEN.1.1`; AE-023 HTTP bulk verification only | Verified 9 December: UserGroup valid/mixed-ID atomic/best-effort and VALIDATE outcomes | [826f2aa34a](https://github.com/PardasHealth/dhis2-core/commit/826f2aa34ac7689a716ec96cb0f88c5f25b111e7) | [240-case execution and remaining acceptance](afta-bulk-sharing-permission-verification.md); no implementation-count change |
| 1: `FAU_GEN.1.1`; AE-023 delete preparation | Applied 9 December: gate cleanup on positive error-free target-type deletion report | [9012baaffe](https://github.com/PardasHealth/dhis2-core/commit/9012baaffe2d538518cc8d0cdc0ce49d1b1cc5ba) | [246-case execution and native one-failure baseline](afta-delete-hook-boundary.md); SQL collection remains open |
| 1: `FAU_GEN.1.1`; AE-023 SQL preparation | Applied 9 December: bound group values, affected-grant predicate and returned UIDs | [9300fca37f](https://github.com/PardasHealth/dhis2-core/commit/9300fca37f4b24d1da593eb67aa693c61a0346ac) | [250-case execution and remaining SQL collection](afta-sharing-sql-affected-rows.md) |
| 1: `FAU_GEN.1.1`; AE-023 manager SQL subset | Applied 9 December: returned-target publication and distinct-scope both-sink completion | [3f2e3b709f](https://github.com/PardasHealth/dhis2-core/commit/3f2e3b709fee86b30710694406b3564b2c06dd12) | [293-case execution and remaining acceptance](afta-sharing-sql-removal-dual-sink.md) |
| 1: `FAU_GEN.1.1`; AE-024 MVC subset | Applied 9 December: safe denial observations in both sinks independent of request outcome | [30c9f461af](https://github.com/PardasHealth/dhis2-core/commit/30c9f461af100cfcc7dc0a05bfcad338d8e45b1c) | [284-case execution and remaining acceptance](afta-mvc-access-denial-dual-sink.md) |
| 1: `FAU_GEN.1.1`; AE-024 E3014 subset | Applied 9 December: safe report-denial observations in both sinks | [16dc0af129](https://github.com/PardasHealth/dhis2-core/commit/16dc0af129df365c38e5287e699b1749098f7fee) | [289-case execution and remaining acceptance](afta-sharing-manage-denial-dual-sink.md) |
| 1: `FAU_GEN.1.1`; AE-024 E3001 subset | Applied 9 December: cascade report-denial observations in both sinks | [4b5e8bf75d](https://github.com/PardasHealth/dhis2-core/commit/4b5e8bf75d96d18a524c7ecbf9ae374a56e4b771) | [300-case execution and remaining acceptance](afta-cascade-report-denial-dual-sink.md) |
| 1: `FAU_GEN.1.1`; AE-024/023 HTTP verification only | Verified 9 December: typed precheck and persisted-Dashboard report routing without duplicates | [1ed175182f](https://github.com/PardasHealth/dhis2-core/commit/1ed175182f9aef691881f55105c3ba7d8a48a1e4) | [265-case execution and remaining acceptance](afta-http-denial-routing-verification.md); no implementation-count change |
| 1: `FAU_GEN.1.1`; AE-024 filter/CSRF subset | Applied 9 December: fixed filter classifications, distinct scope and current-default delegation | [8e7bc8be74](https://github.com/PardasHealth/dhis2-core/commit/8e7bc8be747e767a66ae366fda65af5da5fd2615) | [314-case execution and remaining acceptance](afta-filter-denial-dual-sink.md) |
| 1: `FAU_GEN.1.1`; AE-024 main entry-point subset | Applied 9 December: fixed authentication-required observation, distinct scope and existing response behavior | [418ed9359f](https://github.com/PardasHealth/dhis2-core/commit/418ed9359f069a5f75692a569434d53d66bdcc6d) | [332-case execution and remaining acceptance](afta-authentication-entry-point-dual-sink.md) |
| 1: `FAU_GEN.1.1`; AE-007/008 HTTP Basic verification only | Verified 9 December: valid/wrong Basic credentials, JSON/XML response and commit/rollback without AE-024 duplicates | [ddb2a30070](https://github.com/PardasHealth/dhis2-core/commit/ddb2a30070690ba3b064ef8c3280f3659d095b73) | [279-case execution and remaining acceptance](afta-basic-authentication-verification.md); no implementation-count change |
| 1: `FAU_GEN.1.1`; AE-036 producer foundation | Applied 9 December: immutable pre-mutation IDs and post-update publication without altering history | [f9c96c0405](https://github.com/PardasHealth/dhis2-core/commit/f9c96c0405f573bc8ae5445740ed9bcd904cf252) | [43-case producer/compatibility evidence](afta-tracker-ownership-transfer-producer.md); no AE-036 both-sink acceptance |
| 1: `FAU_GEN.1.1`; AE-036 explicit manager subset | Applied 9 December: independent canonical sinks and enclosing completion with native SQL/history controls | [680eb298b1](https://github.com/PardasHealth/dhis2-core/commit/680eb298b127191cc5e9990edd926eabf992c70b) | [64-case execution and remaining acceptance](afta-tracker-ownership-transfer-dual-sink.md) |

The counts above belong to separate, overlapping executions. **Do not add them**
to obtain a unique pass total. The email-challenge batch has 30 unit checks and 32 H2 API checks. The provisioning batch has 28 unit checks and 32 H2 API checks. The UID-binding batch has 42 unit checks and 103 H2 API checks; the preceding
atomic-counter batch separately includes six real Redis checks. Earlier records retain their original source hashes and outcomes; the
[generated register](afta-requirement-traceability.md) identifies sources changed
since each historical record. A previous test result is not silently upgraded to
proof for a later source version.

## 1. API-token failure event path

| Code | Owning symbols and invariant |
| --- | --- |
| [Dhis2ApiTokenFilter](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java#L197) | `doFilterInternal`, `authenticationFailed`: resolver and manager/constraint failures clear the security context, publish a sanitized failure authentication and stop before the protected chain. Only an already resolved owner name is retained; credentials are null. |
| [AuthenticationProviderConfig](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java#L123) | `authenticationEventPublisher`: explicitly maps invalid, expired and constraint-rejected token exceptions to a real application event. |
| [ApiTokenAuthenticationFailureEvent](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/ApiTokenAuthenticationFailureEvent.java#L37) | Dedicated failure event distinguishes token rejection from a wrong password/MFA proof. |
| [AuthenticationListener](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationListener.java#L91) | `handleAuthenticationFailure`: token audit failures do not increment password failure counters. |

[ApiTokenIpConstraintTest](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/security/apikey/ApiTokenIpConstraintTest.java)
uses the actual production-configured event publisher and checks emitted events,
not only mocked publish calls. Named cases include
`constraintFailurePublishesResolvedOwnerWithoutToken`,
`malformedTokenPublishesFailureAndClearsPreviousContext` and
`expiredTokenAlsoEmitsAnActualFailureEvent`.
[AuthenticationListenerTest](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/security/config/AuthenticationListenerTest.java)
retains `tokenAuditFailureDoesNotIncrementPasswordFailureCount` and
`passwordFailureStillIncrementsFailureCount`.

The preceding production filter/configuration/listener produced six failures in
24 regression cases. Complete event coverage, trusted time, protected collection,
retention and full-storage behavior remain open. The token itself, its hash and
the full account object are not attached to the new failure authentication.

## 2. Authentication audit address construction

[ForwardedIpAwareWebAuthenticationDetails](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/ForwardedIpAwareWebAuthenticationDetails.java#L41),
its HTTP-request constructor, captures the servlet address already held by
`WebAuthenticationDetails`. The password/MFA and HTTP Basic subclasses inherit
this behavior. Explicit-value constructors and session serialization retain
their existing interface.

[AuthenticationAuditRecordTest](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/AuthenticationAuditRecordTest.java)
captures actual audit messages. Relevant cases include
`passwordFailureCannotForgeAuditAddressWithForwardedHeader`,
`basicSuccessCannotForgeAuditAddressWithForwardedChain` and
`emptyForwardedHeaderCannotEraseAvailableAuditAddress`. Four of the 20 audit
cases fail against the preceding constructor; the patched 88-case batch also
retains provider, listener and token regressions.

Trusted proxy/container client-address resolution and restricted ingress still
need deployment verification. Without that configuration, the servlet address
may identify the proxy. This code does not establish an IP-based lockout policy.

## 3. Global session revocation

| Code | Owning symbols and invariant |
| --- | --- |
| [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java#L1037) | `invalidateAllSessions`: call `SessionInformation.expireNow()` and retain the registry marker so an existing HTTP session cannot escape revocation merely because its registry entry disappeared. |
| [SessionController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/SessionController.java#L103) | `invalidateAllSessions`: the existing `DELETE /api/sessions` endpoint delegates to the corrected service, retaining its `ALL` authority requirement. The endpoint previously had its own expiration loop; the defect was in the service path. |

[UserSessionInvalidationTest](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/user/UserSessionInvalidationTest.java)
contains `invalidatedSessionIsRejectedByTheRealSessionFilter`, which exercises
Spring's real `ConcurrentSessionFilter`, HTTP-session invalidation, cleared
authentication and an unreached chain. Its test expiration handler returns 401;
production retains its existing expiration redirect. Other new cases cover all
users, repeated/empty invalidation and unsupported principal enumeration.

[SessionControllerTest](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/security/SessionControllerTest.java)
checks admin all-user expiration and ordinary-user denial using the real H2/API
security configuration. The existing login fixture now counts only principals
with nonexpired sessions, preserving exactly one active admin login while
allowing revoked markers to remain until lifecycle cleanup.

Four of seven core cases fail against the preceding service, including a request
that reaches the chain with status 200 after global invalidation. The final batch
passes ten core and 21 H2 checks. This establishes next-request enforcement in the
fixtures, not interruption of in-flight requests, atomic revocation of concurrent
new logins, real Redis persistence or cross-node/browser acceptance.

## 4. OIDC event bookkeeping

[AuthenticationListener](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationListener.java#L163)
uses `isOidcLogin`, `localOidcUser` and `logOidcAddress` from its success/failure
handlers. Login-stage and completed OAuth tokens now resolve the mapped
`DhisOidcUser` UID to its local account; section 12 records this later fix.
Optional HTTP details only affect debug address output. Unmapped
success events do not look up or reset a local namesake. Unmapped failures retain
the attempted name. User-info address handling does not assume a JWT principal.

[AuthenticationListenerTest](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/security/config/AuthenticationListenerTest.java)
uses a real local OIDC-principal wrapper and mocked account services. Cases such
as `oidcFailureWithoutHttpDetailsStillCountsAgainstTheKnownLocalAccount` and
`completedOauthLoginUsesCanonicalLocalIdentityAndOidcMetric` verify local-account
method routing. Eight new assertions fail against the preceding listener; all
19 listener cases pass after the patch. The 81-case batch also includes existing
audit/token units and real H2 form/token API checks.

These are not live IdP protocol or browser tests. Provider acceptance/claims
validation is unchanged. Complete attribute freshness, username/UID races,
selected failure/reset rules and deployment acceptance remain open. The next
section records the separate atomic key-update improvement.

## 5. Atomic failure counters

| Code | Owning symbols and invariant |
| --- | --- |
| [Cache](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/Cache.java#L83) | `update`: side-effect-free value transformation may retry; unsupported custom adapters fail explicitly instead of falling back to a non-atomic read/write. |
| [LocalCache](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/LocalCache.java#L111) | `update`: entry processor serializes updates to the same key using cache2k's atomic entry operation. |
| [RedisCache](../../../dhis-2/dhis-support/dhis-support-system/src/main/java/org/hisp/dhis/cache/RedisCache.java#L157) | `update`, `UPDATE_IF_UNCHANGED`: compare original serialized bytes and atomically write the new value/expiry on the server; retry conflicts, with an explicit bounded failure. |
| [DefaultUserService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/user/DefaultUserService.java#L1243) | `registerFailedLogin`, `registerRecoveryAttempt`, `registerFailed2FADisableAttempt`: use atomic updates and checked integer addition, preserving existing predicates, feature flags and resets. |
| [NoOpCache](../../../dhis-2/dhis-api/src/main/java/org/hisp/dhis/cache/NoOpCache.java#L82) | `update`: preserve explicitly disabled-cache semantics; this path is not counter-enforcement evidence. |

[UserFailureCounterConcurrencyTest](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/user/UserFailureCounterConcurrencyTest.java)
reproduces three lost-count assertions against the preceding service: two concurrent
failures were counted as one. Its serial threshold/reset and disabled-setting
cases pass before and after the change.
[AtomicCacheUpdateTest](../../../dhis-2/dhis-api/src/test/java/org/hisp/dhis/cache/AtomicCacheUpdateTest.java)
checks concurrent local updates, mapper failure preservation and default/disabled
behavior.
[RedisAtomicCacheUpdateTest](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/cache/RedisAtomicCacheUpdateTest.java)
uses a disposable digest-pinned Redis container and existing application client
dependencies. It tests deterministic conflict retries, 200 concurrent increments,
a racing reset, serialization, expiry and mapper failure. It runs in a dedicated
unit-profile invocation because the H2 profile does not select untagged fixtures.

The 132-case execution combines 70 unit/cache checks, 56 H2 API checks and six
real Redis checks. The existing Redis-cache suite contributes 35 cases aggregated
from eleven nested JUnit reports; the enclosing zero-case report is not counted
again. Source hashes and all report hashes are preserved in the dated evidence.

Redis scripting permissions (`EVAL`/`EVALSHA`) are required. Custom counter-cache
adapters must implement the new atomic operation; no unsafe fallback is provided.
Full provider/reset policy, expiry/eviction behavior, cluster/failover and deployed
operational acceptance remain open. Multiple cache instances against one Redis
server are not a full multi-process application deployment.

## 6. Persisted current-user and MFA target identity

| Code | Owning symbols and invariant |
| --- | --- |
| [CurrentUserHandlerMethodArgumentResolver](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/mvc/CurrentUserHandlerMethodArgumentResolver.java#L70) | `resolveArgument`: resolve persisted `User` by authenticated UID. Never substitute a name owner. Required missing owners deny; optional owners return null. String/details snapshot contracts remain. |
| [TwoFactorController](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/TwoFactorController.java#L78) | Enrollment, enable/disable and QR handlers require the persisted account. Mutations use entity-based service overloads, with separate acting-user details for enable metadata. |
| [TwoFactorAuthService](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/twofa/TwoFactorAuthService.java#L100) | Entity overloads and `reset2FA(User, UserDetails)` retain the resolved target through proof verification and mutation. Legacy name overloads remain wrappers. Failed-disable counting uses the target's name, matching its lock check. |

[CurrentUserIdentityResolverTest](../../../dhis-2/dhis-web-api/src/test/java/org/hisp/dhis/webapi/mvc/CurrentUserIdentityResolverTest.java)
has five failing assertions in seven cases against the preceding resolver.
[TwoFactorIdentityMutationTest](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/twofa/TwoFactorIdentityMutationTest.java)
has three failures against the preceding reset/counter service paths.
[CurrentUserIdentityBindingTest](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/controller/CurrentUserIdentityBindingTest.java)
has six HTTP failures against the preceding three classes: an ordinary stale
session receives a name-reuse account's profile UID/pending QR seed, or operates
MFA on the wrong name. It then verifies the correct owner after the patch.

The final batch passes 42 unit and 103 H2 API cases, including the existing profile,
MFA/QR/audit and login/token suites. These controlled fixtures do not establish a
live browser incident or universal session freshness. Same-UID factor/account
races, every indirect username consumer, retained snapshot authorities and the
complete selected policy remain open. See the dated evidence for exact classes,
source/report hashes, baseline failures and conditions.

## 7. TOTP provisioning URI data boundaries

`TwoFactorAuthUtils.generateTOTP2FAURL` encodes issuer, account and secret values
with `encodeProvisioningComponent`. The four parser cases cover ordinary input,
reserved delimiters in each label component, plus signs and Unicode account names.
The preceding utility errors in three of four cases; the patched utility passes
all four. See the [implementation and dated execution trace](afta-totp-provisioning-uri.md).
Scanner interoperability and the complete selected mechanism rules remain open.

## 8. Email disable challenge target continuity

`TwoFactorAuthService.disable2FA(User, String)` passes its selected account to
private `sendEmail2FACode(User)`. The compatibility username entry point resolves
once. The helper checks and updates the same account and sends to that recipient.
Two deterministic name-reassignment tests fail against the preceding service and
pass with the fix. They check original challenge/recipient, namesake isolation and
original verified-email enforcement. See the [code and execution trace](afta-email-challenge-identity.md).
Other initial username callers and same-account races remain open.

## 9. Email login challenge principal UID

`TwoFactorAuthenticationProvider.sendEmail2FACode(UserDetails)` calls
`TwoFactorAuthService.sendEmail2FACodeByUid(String)`. Missing/blank/deleted UIDs
fail without a username fallback; the entity helper retains recipient and update
identity. The provider contract assertion fails with the preceding provider and
the additive service helper available. Three new service cases cover renamed
owners, deleted owners and missing UIDs. See the [execution trace and limitations](afta-login-email-challenge-uid.md).
The latest batch passes 33 unit checks and 33 H2 login/MFA cases.
Password/factor-state locking during issuance and other caller contracts remain open.

## 10. Rejected MFA proof events and configured lockout

`AuthenticationProviderConfig.authenticationEventPublisher` maps the exact
`TwoFactorAuthenticationException` class to `AuthenticationFailureBadCredentialsEvent`.
Spring's exact-class lookup does not inherit its superclass mapping. Existing
audit and account-counter listeners now receive the rejection. The distinct
`TwoFactorCodeSentException` remains unmapped. Publisher baseline: two failures
in three cases. H2 baseline: two threshold failures in twelve cases. See the
[full execution trace](afta-mfa-failure-events.md) for final source/report hashes.
The final batch passes 76 unit and 46 H2 API cases.
Threshold/expiry and the lockout setting remain; full selected failure policy,
audit delivery/retention and deployed acceptance remain open.

## 11. Sanitized login success connection context

`TwoFactorAuthenticationProvider.authenticate` retains the parent's details in
its replacement token. Factor details are copied with address/session fields and
a null code. Real `ProviderManager` success-event cases cover password-only,
TOTP and email; all three fail against the preceding provider because details
are null. They also require the incoming request's supplied code to remain
unchanged. See the [execution trace](afta-login-success-context.md). Full event
content policy, other providers and deployed acceptance remain open.

## 12. Mapped OIDC event UID owner

**Selected source rows:** 29 (`FIA_AFL.1.1`), 37 (`FIA_USB.1.1`),
38 (`FIA_USB.1.2`), 39 (`FIA_USB.1.3`). Applied **16 November 2026**.

`AuthenticationListener.localOidcUser` resolves the principal UID. Success
bookkeeping retains that entity, avoiding another mutable-name lookup, and
failure counting follows its current name. Missing/deleted mapped owners have
no name fallback. Seven deterministic rename/reuse/deletion cases fail against
the preceding listener and pass with the fix, covering both OIDC token stages.
See the [per-row implementation and execution trace](afta-oidc-event-uid-binding.md).
All four rows remain partial; same-account name races and full session/provider
freshness remain open.

## 13. Token-processing failure boundary

**Selected source rows:** 1 (`FAU_GEN.1.1`), 29 (`FIA_AFL.1.1`). Applied
**16 November 2026**. `Dhis2ApiTokenFilter.doFilterInternal` now limits its
rejection catch to token processing. Success publication and downstream handling
run afterward. Two downstream exception regressions fail against the preceding
filter and pass with the fix, requiring exception identity, one success event,
no filter-produced failure and no token entry-point invocation. See the
[per-row code and execution trace](afta-token-failure-boundary.md). Both rows
remain partial; surrounding handlers and full event/failure policy remain open.

## 14. Gap row 20: resolver-owned raw-token array

**Selected source row:** 20 (`FDP_RIP.2.1`). Applied **16 November 2026**.
`ApiTokenResolver.resolve` overwrites its local raw-token character array in a
`finally` block after checksum/hash processing. Four controlled lifecycle cases
fail against the preceding resolver and pass with the change. They observe the
same array supplied to the generator under success and three failure outcomes.
See the [bounded trace and remaining resource boundary](afta-token-secret-buffer.md).
This is best-effort mutable-buffer hygiene. Immutable header/runtime copies,
physical JVM erasure and storage/replica/backup guarantees remain unproven;
row 20 stays **Gap / evidence not established**.

## 15. Gap row 20: validator-owned checksum copies

**Selected source row:** 20 (`FDP_RIP.2.1`). Applied **16 November 2026**.
`ApiKeyTokenGenerator` clears private checksum-validation code/checksum arrays
in `finally` blocks for both token versions. Six controlled cases fail against
the preceding implementation and pass with the change; they also require the
caller-owned token to remain unchanged. Public extraction and generation outputs
keep their ownership contract. See the [bounded trace](afta-token-checksum-buffers.md).
Row 20 remains **Gap**: byte/string/runtime copies and complete protected-resource
acceptance remain unproven. This adds a commit, not another distinct source row.

## 16. Gap row 20: hash/CRC encoding storage

**Selected source row:** 20 (`FDP_RIP.2.1`). Applied **16 November 2026**.
`HashUtils.hashOwnedBytes` and `hashChars` clear their own SHA-256/SHA-512 UTF-8
storage; character hashing avoids a second plaintext byte array. CRC calculation
clears its owned encoding array while preserving its existing byte range. Caller
inputs are retained. The 22 new cases have ten baseline lifetime failures and
twelve passing ownership/vector controls. See the [code and compatibility trace](afta-hash-crc-buffer-hygiene.md).
Row 20 remains **Gap**: physical JVM erasure and full protected-resource acceptance
remain unproven. This adds a commit to the same linked entry.

## 17. Gap row 20: token-generation ownership

**Selected source row:** 20 (`FDP_RIP.2.1`). Applied **18 November 2026**.
`ApiKeyTokenGenerator.generatePatToken` clears generation-owned random-code and
checksum components after assembly/failure. `generatePersonalAccessToken` clears
assembled plaintext only if no successful wrapper has taken ownership. The eleven
new cases have eight baseline cleanup failures and three passing ownership/real
compatibility controls. See the [generation trace](afta-token-generation-buffer-hygiene.md).
The H2 token-controller suite is also explicitly required in CI. Row 20 stays
**Gap**: returned caller outputs, runtime/immutable copies and complete protected
resource acceptance remain outside this proof.

## CI and maintaining the trace

The [fork regression workflow](../../../.github/workflows/cc-audit-regression.yml)
now explicitly selects `AuthenticationListenerTest` and
`UserSessionInvalidationTest` and requires their successful, nonempty reports.
The atomic-counter follow-up also requires `AtomicCacheUpdateTest`,
`UserFailureCounterConcurrencyTest` and the dedicated `RedisAtomicCacheUpdateTest`
report. The UID-binding follow-up also requires `CurrentUserIdentityResolverTest`,
`TwoFactorIdentityMutationTest`, `CurrentUserIdentityBindingTest` and the existing
`MeControllerTest` report. The buffer suites `ApiTokenSecretBufferTest`, `ApiTokenChecksumBufferTest`, `HashSecretBufferTest`, `CrcSecretBufferTest` and `ApiTokenGenerationBufferTest` are also required, together with the H2 `ApiTokenControllerTest` report. The publisher suite `TwoFactorFailureEventTest` and mapped-identity suite `OidcEventIdentityTest` are also required. `TwoFactorProvisioningUriTest` and `TwoFactorEmailChallengeIdentityTest` are also selected and required. Existing session/authentication API cases remain selected. Workflow syntax and
report definitions are checked locally; a committed workflow is not proof of a
successful hosted run.

From the repository root, validate the authoritative assessment and generated
row-by-row artifacts with:

```bash
python3 docs/security/tools/render_afta_selected_review.py --check
python3 docs/security/tools/render_afta_traceability.py --check
python3 -m unittest discover -s docs/security/tools -p test_afta_traceability.py
```

For Java reproduction, use each dated evidence file's commands, profiles,
toolchain and dependency-provenance conditions. When changing code, update the
current assessment's source anchors/hashes after reviewing the diff, add a new
execution record, and regenerate the register. Preserve historical hashes and
failed/skipped results. A code link or passing subset never closes a complete
AFTA row without its remaining acceptance work.

## 18. Audit-record integrity and response

**Selected source rows: 27 (`FDP_SDI.2.1`) and 28 (`FDP_SDI.2.2`).** The opt-in guard authenticates persisted record identity, metadata, JSONB attributes and compressed payload before decoding. A bad or absent tag emits `AUDIT_INTEGRITY_FAILURE` and blocks the matching query or count. See the [implementation, rollout and remaining acceptance](afta-audit-record-integrity.md). Both entries move from Gap to Partial evidence; full closure remains zero.

## 19. Monotonic audit-buffer delays

**Selected source row: 49 (`FPT_STM.1.1`).** Actual expiry ordering and monotonic elapsed time prevent wall-clock adjustment delays and head blocking by newer records. [Eight queue/scheduler checks and remaining acceptance](afta-audit-monotonic-delay.md) are recorded. Row 49 stays Gap.

## 20. Concurrent audit-buffer admission

**Selected source row: 52 (`FRU_FLT.1.1`).** Atomic admission preserves the 200-entry buffer bound under concurrent writers and shares the retry-processing monitor. [Code, 12 passing cases and remaining acceptance](afta-audit-buffer-capacity.md) are recorded. Row 52 stays Gap.

## 21. Audit destination failure propagation

**Selected source row: 52 (`FRU_FLT.1.1`).** Invalid destination mapping raises a publication failure, allowing the existing scheduler recovery path to retain the event. [Code, 19 passing cases and remaining acceptance](afta-audit-destination-failure.md) are recorded. Row 52 stays Gap.

## 22. Audit payload serialization failure

**Selected source rows: 1 (`FAU_GEN.1.1`) and 52 (`FRU_FLT.1.1`).** Payload construction errors propagate before direct publication or buffering; serializer exception content is excluded from the fixed failure marker and generic exception. [Code, 30 passing cases and remaining acceptance](afta-audit-payload-failure.md) are recorded. Statuses remain Partial and Gap respectively.

## 23. Audit message ambiguity rejection

**Selected source row: 48 (`FPT_TDC.1.1`).** Local strict parsing rejects duplicate fields and trailing content before the audit sinks. [Code, 15 passing checks and remaining acceptance](afta-audit-message-validation.md) are recorded. Full peer/schema/conflict policy is unestablished; row 48 remains Gap.

## 24. Audit destination and scope binding

**Selected source row: 48 (`FPT_TDC.1.1`).** Each concrete audit consumer binds the message claim to its receiving scope before sinks run. [Code, 39 passing checks and remaining acceptance](afta-audit-destination-scope.md) are recorded. Row 48 remains Gap.

## 25. Audit event type and enum validation

**Selected source rows: 2 (`FAU_GEN.1.2`) and 48 (`FPT_TDC.1.1`).** Require non-null event type and reject numeric enum values before sinks. [Code, 55 passing checks and remaining acceptance](afta-audit-event-type.md) are recorded. Statuses remain Partial and Gap.

## 26. TOTP validation-owned secret cleanup

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear the helper-owned length-validation array before proof verification or rejection. [Code, 44 passing checks and remaining acceptance](afta-totp-validation-buffer.md) are recorded. Full residual protection remains Gap.

## 27. TOTP enrollment-owned raw seed cleanup

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear raw random bytes after Base32 encoding or failure before mutation/persistence. [Code, 48 passing checks and remaining acceptance](afta-totp-enrollment-buffer.md) are recorded. Row 20 remains Gap.

## 28. TOTP failure diagnostics

**Selected source row: 46 (`FPT_FLS.1.1`).** Decoder/verifier errors still reject proofs; fixed diagnostics omit exception objects that may carry secrets. [Code, 50 passing checks and remaining acceptance](afta-totp-failure-diagnostics.md) are recorded. Row 46 remains Partial evidence.

## 29. TOTP QR failure diagnostics

**Selected source row: 46 (`FPT_FLS.1.1`).** Checked QR writer/I/O failures retain the existing error response with fixed, exception-free diagnostics. [Code, 53 passing checks and remaining acceptance](afta-totp-qr-failure.md) are recorded. Row 46 remains Partial evidence.

## 30. Replay fingerprint-owned challenge cleanup

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear the helper-owned UTF-8 challenge array after digest processing or failure. [Code, 72 passing checks and remaining acceptance](afta-replay-fingerprint-buffer.md) are recorded. Row 20 remains Gap.

## 31. TOTP QR-owned buffer cleanup

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear the temporary UTF-8 input, current PNG buffer and bit matrix after their owned use. [Code, 66 passing checks and remaining acceptance](afta-qr-owned-buffers.md) are recorded. Row 20 remains Gap.

## 32. Audit payload codec-owned cleanup

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear temporary UTF-8, current compressed output and decoded payload arrays after their owned use. [Code, 65 passing checks and remaining acceptance](afta-audit-codec-buffers.md) are recorded. Row 20 remains Gap.

## 33. Generated secret character ownership

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear email-code and shared secure-token wrapper-owned characters after conversion, preserving returned data and caller ownership. [Code, 76 passing checks and remaining acceptance](afta-generated-secret-characters.md) are recorded. Row 20 remains Gap.

## 34. PKCE failure policy and derived parameters

**Selected source rows: 20 (`FDP_RIP.2.1`), 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Generated requests require S256, reserve PKCE fields against generic extras and clear custom verifier encoding. [Code, 22 passing checks and compatibility requirements](afta-pkce-failure-policy.md) are recorded. Statuses remain Gap, Partial and Gap.

## 35. OIDC authorization security parameters

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Reject six conflicting extra fields before emitting an authorization request, preserving normal hints and client/correlation fields. [Code, 78 passing checks and deployment compatibility](afta-oidc-authorization-parameters.md) are recorded. Statuses remain Partial and Gap.

## 36. JWT local account admission

**Selected source rows: 36 (`FIA_UAU.5.2`), 59 (`FTA_TSE.1.1`, related bearer-admission boundary).** Reject mapped disabled/expired accounts before constructing a bearer principal, preserving signature/audience checks and rechecking through cached managers. [Code, 33 passing unit/H2 API checks and deployment limits](afta-jwt-account-state.md) are recorded. Statuses remain Partial and Gap.

## 37. JWT mapping claims and rejection messages

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Require a supported key and nonblank string before user lookup, preserving exact valid identities and removing claim values from controlled rejection messages. [Code, 69 passing unit/H2 API checks and compatibility](afta-jwt-mapping-claims.md) are recorded. Statuses remain Partial and Gap.

## 38. Interactive OIDC user mapping

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Reject invalid mapping configuration/post-Spring values before local lookup and exclude claim/token values from local mapping diagnostics. [Code, 39 passing checks and framework/deployment limits](afta-oidc-user-mapping.md) are recorded. Statuses remain Partial and Gap.

## 39. JWT issuer registration freshness

**Selected source rows: 48 (`FPT_TDC.1.1`), 59 (`FTA_TSE.1.1`, related provider-admission boundary).** Recheck current registration before reusing a cached manager, evict removed issuers and rebuild replacements. [Code, 81 passing unit/H2 API checks and operational limits](afta-jwt-registration-freshness.md) are recorded. Both statuses remain Gap.

## 40. JWT failure diagnostics and issuer routing

**Selected source rows: 46 (`FPT_FLS.1.1`), 48 (`FPT_TDC.1.1`).** Keep fixed parser/decoder boundary errors and existing failure classes without attaching caught messages/causes; reject blank issuers before lookup. [Code, 100 passing targeted unit/H2 API tests and compatibility limits](afta-jwt-failure-diagnostics.md) are recorded. Statuses remain Partial and Gap.

## 41. Keystore-owned password character copies

**Selected source row: 20 (`FDP_RIP.2.1`).** Clear owned store/entry password arrays in core, generic OIDC loading and authorization-server JWK construction, preserving borrowed pins and key usability. [Code, 25 passing unit cases and PKCS12/RSA compatibility](afta-keystore-password-buffers.md) are recorded. Row 20 remains Gap.

## 42. Linked-account logout identity binding

**Selected source rows: 37 (`FIA_USB.1.1`), 38 (`FIA_USB.1.2`), 39 (`FIA_USB.1.3`).** Ignore request-supplied acting names, resolve authenticated UID in the store and validate the current linked group before writes; keep redirect selection local. [Code, 27 passing unit/H2 tests and acceptance limits](afta-linked-logout-identity.md) are recorded. All three statuses remain Partial evidence.

## 43. Impersonation target account-status admission

**Selected source rows: 38 (`FIA_USB.1.2`), 59 (`FTA_TSE.1.1`).** Invoke the inherited target status checker before token/context creation, preserving actor restrictions and rejected-call identity. [Code, 22 passing unit/H2 HTTP tests and acceptance limits](afta-impersonation-account-status.md) are recorded. Statuses remain Partial evidence and Gap.

## 44. Audit-generation survey and locale-independent event selection

**Selected source row: 1 (`FAU_GEN.1.1`).** Resolve audit scope keys with `Locale.ROOT`, preserving configured events, disabling and invalid-value rejection in Turkish/Azerbaijani environments. [Generation-path survey, 27 passing tests and open event/lifecycle acceptance](afta-audit-generation-survey.md) are recorded. Row 1 remains Partial evidence.

## 45. Audit-context lifecycle records

**Selected source row: 1 (`FAU_GEN.1.1`).** Record own-context START/STOP transitions before teardown, with fixed SYSTEM actor, timestamp, boundary and per-context correlation; suppress duplicate and propagated child notifications. [Code, 37 passing tests and deployment/abnormal-lifecycle limits](afta-audit-context-lifecycle.md) are recorded. Row 1 remains Partial evidence.

## 46. Switch-user audit generation with absent targets

**Selected source row: 1 (`FAU_GEN.1.1`).** Keep existing switch/generic messages when the event target is missing, retaining available actor/address fields without inventing target identity. [Code, 25 passing tests and collection/full-flow limits](afta-switch-user-audit-target.md) are recorded. Row 1 remains Partial evidence.

## 47. Authentication records in both required sinks

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-007, AE-008, AE-009.** Emit correlated canonical records to logs and the audit database, persist independently of operation rollback and publish previously omitted JSON-login precheck failures. [Code, 67 passing unit/PostgreSQL HTTP/H2 tests and deployment/provider limits](afta-authentication-dual-sink.md) are recorded. Row 1 remains Partial evidence.

## 48. Audit-context lifecycle collection in both sinks

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-001, AE-002.** Publish own-context boundaries synchronously and collect correlated canonical log/database records before teardown, retaining readiness/stop-request semantics. [Code, 60 passing unit/PostgreSQL/file/HTTP/H2 tests and deployment limits](afta-lifecycle-dual-sink.md) are recorded. Row 1 remains Partial evidence.

## 49. Central audit-log access and deletion records

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-004, AE-005.** Record canonical audit-table query/count/delete operations to both sinks, preserving bounded deletion and transaction outcomes without recursive audit writes. [Code, 94 passing unit/PostgreSQL/file/HTTP tests and scope limits](afta-audit-log-management.md) are recorded. Legacy audit endpoints/stores, filesystem and direct SQL paths remain open; row 1 remains Partial evidence.

## 50. Audit consumer processing-failure diagnostics

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-006.** Emit a fixed scope-only processing-failure marker and propagate a fresh exception without SQL/private causes. [Code, 16 passing unit/PostgreSQL/JMS cases, two failing-parent regressions and collection limits](afta-audit-consumer-failure-diagnostics.md) are recorded. AE-003 configuration review identifies further production/collection work. Neither local failure visibility nor recovery tests establish both-sink AE-006 acceptance; row 1 remains Partial evidence.

## 51. Synchronous authentication audit collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-007, AE-008, AE-009.** Opt the canonical collector out of async dispatch so its required sink writes complete before publication returns. [Code, 27 passing unit/PostgreSQL/file/HTTP cases, four failing-parent checks and deployment limits](afta-authentication-synchronous-collection.md) are recorded. Custom error-handler policies, other provider paths and production collection remain open; row 1 remains Partial evidence.

## 52. Login-lockout threshold collection in both sinks

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-010.** Publish one signal after the local login counter commits its existing threshold, outside the retryable callback, and collect canonical records synchronously to both configured sinks. [Code, 32 passing unit/PostgreSQL/file/HTTP cases and deployment limits](afta-login-lockout-dual-sink.md) are recorded. Identity is explicitly an unverified counter key. Other lockout/unlock paths, delivery recovery and production acceptance remain open; row 1 remains Partial evidence.

## 53. Observed login-counter unlock records in both sinks

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-011.** Atomically remove and return the prior local/Redis counter; publish only when the removed value was locked, then synchronously collect canonical records through the existing counter collector. [Code, 57 passing local/Redis/PostgreSQL/file/authentication cases and scope limits](afta-login-unlock-dual-sink.md) are recorded. Passive expiry, other unlock paths, delivery recovery and production acceptance remain open; row 1 remains Partial evidence.

## 54. Empty internal-password restore outcome safeguard

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event under review: AE-012.** Reject a no-op internal restore before it can consume proof and report success. [Code, 20 passing unit/PostgreSQL cases, two failing-parent cases and scope limits](afta-password-restore-empty-input.md) are recorded. No AE-012 producer or both-sink evidence is added; row 1 remains Partial evidence.

## 55. Password restore records at transaction completion

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-012.** Stage only safe target metadata after internal proof validation, then synchronously register transaction completion and collect canonical records in both configured sinks. [Code, 45 passing unit/controlled-store/native-Hibernate/file cases and limits](afta-password-restore-dual-sink.md) are recorded. Other password-change paths, native committed flows and deployment/recovery acceptance remain open; row 1 remains Partial evidence.

## 56. Session destruction notification collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-013.** Observe existing Spring session-destruction notifications synchronously, retain available native UID snapshots without bearer IDs/credentials and collect canonical records while preserving cleanup dispatch on audit failure. [Code, 32 passing unit/servlet-publisher/PostgreSQL/file cases and limits](afta-session-destruction-dual-sink.md) are recorded. Real timers, Redis/platform delivery and deployment/recovery acceptance remain open; row 1 remains Partial evidence.

## 57. Token creation and revocation mutation collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-014.** Separate token-store and metadata-import events cover direct-service and HTTP entry points. Metadata-only snapshots and synchronous completion collection exclude bearer secrets and avoid duplicate creations for assigned-ID saves. [Code, 45 passing tests and remaining acceptance](afta-token-mutation-dual-sink.md) are recorded. Other mutation paths, production recovery and distributed invalidation remain open; row 1 remains Partial evidence.

## 58. Two-factor configuration mutation collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-015.** Stage safe service enrollment/enable/reset metadata, retaining UID/state snapshots without seeds or proofs, and collect synchronous transaction outcomes in both sinks. [Code, 67 passing tests and remaining acceptance](afta-two-factor-mutation-dual-sink.md) are recorded. Native TOTP and self/privileged resets have bounded evidence; real email/HTTP, direct/external paths and production recovery remain open. Row 1 remains Partial evidence.

## 59. User-account creation and deletion collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-016 and AE-018.** Separate user-store and metadata-import events cover native service and HTTP account creation/deletion requests without credentials or profile serialization. [Code, 53 passing tests and remaining acceptance](afta-user-account-lifecycle-dual-sink.md) are recorded. Updates, roles/groups/sharing, other mutation paths and production recovery remain open. Row 1 remains Partial evidence.

## 60. User-account modification collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-017.** Cover update, merge, internal no-ACL and metadata-import account requests with UID-only snapshots and enclosing transaction outcomes. [Code, 74 passing tests and remaining acceptance](afta-user-account-modification-dual-sink.md) include native commit/rollback and token classification controls. Bulk/SQL/external paths, distinct enable/disable semantics and production recovery remain open. Row 1 remains Partial evidence.

## 61. Role and group mutation collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved events: AE-020 and AE-021.** Add safe role/group kind/UID requests across native store and metadata-import CRUD paths, with synchronous completion records in both sinks. [Code, 135 passing tests and remaining acceptance](afta-role-group-mutation-dual-sink.md) include native HTTP/service commit/rollback and existing account/token compatibility. Assignment/sharing semantics, SQL/bulk/external paths and production recovery remain open. Row 1 remains Partial evidence.

## 62. Account enable/disable completion collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-019.** Observe selected disabled-flag update-action snapshots and collect confirmed/nonconfirmed completion records without profile serialization. [Code, 88 passing tests and remaining acceptance](afta-account-status-completion-dual-sink.md) include sixteen native flag-direction/path/commit/rollback cases. SQL/bulk/external paths, missing/pre-flush evidence and production recovery remain open. Row 1 remains Partial evidence.

## 63. SQL group-membership change collection

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-022, group-membership SQL subset.** Stage positive add/remove pair changes before cache/timestamp work and collect safe UID/row-count completion records in both sinks. [Code, 101 passing tests and remaining acceptance](afta-group-membership-dual-sink.md) include native service/store commit/rollback and no-op controls. Role assignments, ORM/bulk/cascade paths and production recovery remain open. Row 1 remains Partial evidence.

## 64. Existing role-assignment delta collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, existing role-set subset.** Observe added/removed role UIDs before Hibernate snapshot replacement and collect enclosing completion in both sinks. [Code, 124 passing tests and remaining acceptance](afta-role-assignment-dual-sink.md) include native HTTP/update/merge/internal add/remove/equal-size replacement commit/rollback. Initial/recreated/removed collections, bulk/external paths and production recovery remain open. Row 1 remains Partial evidence.

## 65. Initial native user role-assignment collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, initial native user role-set subset.** Observe safe role UIDs in User PRE_INSERT action state, preserve explicit initial/update scopes and collect completion in both sinks. [Code, 142 passing tests and remaining acceptance](afta-initial-role-assignment-dual-sink.md) include native HTTP/direct creation commit/rollback, SQL/file/database readback and repeated-save controls. Other initial/import paths, collection recreation/removal, owner deletion, group ORM/bulk/external paths and production recovery remain open. Row 1 remains Partial evidence.

## 66. Bulk user-group membership deletion collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, bulk user-group deletion subset.** Return actual deleted pair identities in the same statement and collect safe per-pair completion in both sinks, with explicitly absent caller attribution. [Code, 144 passing tests and remaining acceptance](afta-bulk-group-membership-dual-sink.md) include native store/user-deletion commit/rollback/no-op and real H2 SQL compatibility controls. Role bulk deletion/copying, group ORM/other SQL/external paths, batch recovery and distributed cache behavior remain open. Row 1 remains Partial evidence.

## 67. Bulk user-role membership deletion collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, bulk user-role deletion subset.** Return actual deleted role rows and collect explicit SQL scope/count with safe per-row completion in both sinks. [Code, 166 passing tests and remaining acceptance](afta-bulk-role-membership-dual-sink.md) include native store/user-deletion commit/rollback/no-op, H2 compatibility and unresolved lookup controls. Role copying, role/group-object deletion, collection lifecycle/other SQL/external paths, batch recovery and distributed cache behavior remain open. Row 1 remains Partial evidence.

## 68. SQL role-membership copy collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-022, SQL role-copy subset.** Return inserted role row identities and collect safe source/target UIDs with SQL scope/count and completion in both sinks. [Code, 184 passing tests and remaining acceptance](afta-role-membership-copy-dual-sink.md) include native store/replication commit/rollback/no-op, H2 compatibility and unresolved lookup controls. HTTP/rejected/concurrent copies, collection/object lifecycle, other SQL/external paths and production recovery remain open. Subsequent [AE-016 SQL account-copy evidence](afta-account-sql-copy-dual-sink.md) addresses the separate creation producer for bounded native paths. Row 1 remains Partial evidence.

## 69. SQL replication account-creation collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-016, SQL replication creation subset.** Observe positive insert results with safe source/new-target/acting-user UIDs and collect separate completion in both sinks. [Code, 164 passing tests and remaining acceptance](afta-account-sql-copy-dual-sink.md) include native store/service commit/rollback, missing-source zero rows and repeated-save controls. This addresses the earlier replication account-creation gap for these bounded paths; HTTP/denied/partial-failure/concurrent flows, ancillary actions, other creation paths and production recovery remain open. Row 1 remains Partial evidence.

## HTTP replication verification (no new implementation fix)

**Selected source row: 1 (`FAU_GEN.1.1`). Approved events: AE-016 and AE-022, HTTP replication subset.** [123 passing PostgreSQL/file cases and remaining acceptance](afta-http-replication-verification.md) include seven new security-chain HTTP commit/rollback and rejected-request controls. Verification records are indexed separately from implementation follow-ups, with source hashes and closure safeguards. Production behavior is unchanged; implementation activity remains 80 distinct commits. Requirement status remains Partial evidence.

## 70. Allowlisted security-setting write collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-054, five-key PUT subset.** Observe positive native update/insert results as key/count-only events and collect native-context UID/completion in both sinks. [Code, 171 passing tests and remaining acceptance](afta-security-setting-writes-dual-sink.md) include service/single-key/bulk HTTP commit/rollback, repeated/mixed-map and rejected-request controls. Deletion, other/credential settings, effective policy/cache/cluster behavior, audit file/environment configuration and production recovery remain open. Row 1 remains Partial evidence.

## 71. Security setting deletion collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-054, five-key deletion subset.** Return actual deleted names, preserve total counts and collect safe allowlisted DELETE completion in both sinks. [Code, 200 passing tests and remaining acceptance](afta-security-setting-deletes-dual-sink.md) include native service/empty-value PUT/single-key/bulk HTTP commit/rollback, mixed/absent/repeated-key controls and real mapped H2 compatibility. Other settings, effective policy/cache/cluster behavior, external configuration and production recovery remain open. Row 1 remains Partial evidence.

## 72. Job configuration request collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-055, entity/metadata CRUD subset.** Dispatch accepted inherited-store and direct-Hibernate metadata requests as safe job/caller UID/op events, with canonical completion in both sinks. [Code, 249 passing tests and remaining acceptance](afta-job-configuration-dual-sink.md) include native disabled-job service/HTTP create/update/delete commit/rollback and role/group compatibility. Stateless SQL, schedule/queue/other paths, execution/failure, provider attribution and production recovery remain open. Row 1 remains Partial evidence.

## AE-056 runner verification (no new implementation fix)

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056.** [Nine actual-runner unit cases and execution record](afta-job-runner-verification.md) cover success, reported failure, exception, cancellation and abort routing with mocked collaborators. No native SQL outcome, new event producer or both-sink acceptance is established. Implementation activity remains 83 distinct commits; requirement status remains Partial evidence.

## 73. Committed scheduler start collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056, accepted-start subset.** [185 passing cases and remaining acceptance](afta-job-start-dual-sink.md) verify safe UID-only collection after the store-owned start transaction commits, exact PostgreSQL/file readback and independence from enclosing commit/rollback. Runtime collection failures preserve accepted admission with a fixed diagnostic. Actual execution, finish/failure/cancellation and delivery/recovery remain open. Requirement status remains Partial evidence.

## AE-056 actual-runner verification (no new implementation fix)

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056.** [168 passing PostgreSQL/file cases](afta-job-runner-native-verification.md) include four actual-runner successful/reported-failure commit/rollback controls with SQL execution status, rescheduled state and matching accepted-start records. SQL outcomes are separate from audit finish/failure acceptance, which remains open. No production behavior or implementation count changes; requirement status remains Partial evidence.

## 74. Exact committed scheduler finish collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056, native finish subset.** [222 passing cases and remaining acceptance](afta-job-finish-dual-sink.md) verify requested/returned status, cancellation overrides and immediate both-sink collection after the store-owned commit. Actual runner success/reported-failure, native enclosing commit/rollback/no-op and real H2 compatibility are recorded. Runtime collection failures preserve committed finish results with a fixed diagnostic. Concurrent/active cancellation, other paths and production recovery remain open; requirement status remains Partial evidence.

## AE-056 exception/cancellation verification (no new implementation fix)

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-056.** [184 passing PostgreSQL/file cases](afta-job-exception-cancellation-verification.md) include four exception and synchronously polled controlled cancellation commit/rollback checks, exact canonical start/finish matching and private-marker exclusions. Notifications and the cancellation resolver are mocked; background/concurrent and other production paths remain open. No production behavior or implementation count changes; requirement status remains Partial evidence.

## 75. Typed sharing validation before accepted changes

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, validation preparation.** [216 passing cases and earlier eight-failure baseline](afta-sharing-validation-boundary.md) bind a candidate-first guard to rejected-state/valid-outcome evidence. Rejected typed/direct requests leave sharing unchanged and add no generic group mutation record; no explicit AE-023 producer or both-sink acceptance is added. Legacy/bulk/cascade/SQL and deployment acceptance remain open; requirement status remains Partial evidence.

## 76. Legacy sharing validation before accepted changes

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, legacy validation preparation.** [223 passing cases and native four-failure baseline](afta-legacy-sharing-validation-boundary.md) bind a candidate-first controller to committed-409 state protection and retained legacy mask normalization/transaction behavior. No explicit AE-023 producer or both-sink acceptance is added. Bulk/cascade/SQL, other failures and deployment acceptance remain open; requirement status remains Partial evidence.

## 77. Sharing permission-field request collection

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, supported ORM subset.** [267 passing cases and remaining acceptance](afta-sharing-permission-dual-sink.md) bind immutable field flags/counts to synchronous both-sink completion, native typed/legacy/direct SQL/file/database checks and no-change/rejection controls. Per-update projections do not retain Sharing objects, raw masks or recipient lists. Initial/unsupported/bulk/cascade/SQL, effective authorization and production acceptance remain open; requirement status remains Partial evidence.

## 78. Cascade merges both grant families

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-023, cascade preparation.** [Eight passing unit cases and a one-failure baseline](afta-cascade-grant-merge.md) verify independent user/group merges and retained access/dry-run/denial/no-op behavior. Actual cascade persistence and both-sink acceptance remain open. Requirement remains Partial evidence.

## Verification follow-up: native Visualization cascade

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023.** [Six new cases within 228 passing PostgreSQL cases](afta-cascade-permission-verification.md) add actual cascade dirty checking, both changed grant families, matching file/database records, independent committed/rolled-back SQL state and dry-run/no-op controls. Verification-only; implementation and event-ID counts stay unchanged. Broader cascade/deployment acceptance remains open.

## Verification follow-up: mixed-target cascade authorization

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023.** [Four new cases within 232 passing PostgreSQL cases](afta-cascade-mixed-permission-verification.md) bind real allowed/denied ACL checks to atomic/best-effort commit/rollback, matching file/database JSON and independent SQL state. Verification-only; implementation/event-ID counts remain unchanged. Broader acceptance remains open.

## Verification follow-up: HTTP bulk UserGroup sharing

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023.** [Eight new cases within 240 passing PostgreSQL cases](afta-bulk-sharing-permission-verification.md) bind real HTTP patch/metadata import to valid/mixed-ID atomic/best-effort/VALIDATE commit/rollback, matching file/database JSON and SQL state. Verification-only; implementation/event-ID counts remain unchanged. Broader acceptance remains open.

## 79. Post-delete hook report boundary

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023 preparation.** [246 passing cases and native failing baseline](afta-delete-hook-boundary.md) verify that a real deletion veto preserves group sharing on enclosing commit, with accepted/rollback controls and H2 compatibility. Successful raw-SQL cleanup still lacks an ORM permission projection; no new sink acceptance. Requirement remains Partial evidence.

## 80. Exact SQL sharing-cleanup rows

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023 preparation.** [250 passing PostgreSQL cases](afta-sharing-sql-affected-rows.md) include six present/absent/quoted-value commit/rollback cases verifying exact returned UIDs, repeated no-op and independent target/unaffected SQL state. Manager publication and both-sink SQL collection remain open. Requirement remains Partial evidence.

## 81. Manager SQL sharing removals in both sinks

**Selected source row: 1 (`FAU_GEN.1.1`), AE-023 manager subset.** [293 passing cases](afta-sharing-sql-removal-dual-sink.md) bind immutable returned-target events and distinct SQL scope to canonical enclosing completion, native heterogeneous/no-op/transaction state and exact file/database matching, plus accepted/vetoed HTTP deletion. Low-level stores and broader deployment acceptance remain open. Requirement remains Partial evidence.

## 82. Bounded MVC access-denial collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 MVC subset.** [284 passing cases](afta-mvc-access-denial-dual-sink.md) bind fixed-kind/native-UID observations to synchronous canonical collection, native application/interceptor denials, allowed-read and commit/rollback controls, matching file/database JSON and unchanged SQL state. Report/filter/provider/resource and production acceptance remain open. Requirement remains Partial evidence.

## 83. Sharing manage report-denial collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 E3014 subset.** [289 passing cases](afta-sharing-manage-denial-dual-sink.md) bind actor/evaluation metadata to synchronous report observations, native file/database matching, unchanged memory/SQL and commit/rollback, plus non-permission-error controls. E3001/HTTP/provider/resource and production acceptance remain open. Requirement remains Partial evidence.

## 84. Cascade report-denial collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 E3001 subset.** [300 passing cases](afta-cascade-report-denial-dual-sink.md) bind fixed-code report observations to native mixed-target atomic/best-effort commit/rollback, matching file/database JSON and SQL state, separately from permitted AE-023 changes. Allowed controls and E3014 compatibility remain passing. HTTP/graph/provider/resource and production acceptance remain open. Requirement remains Partial evidence.

## Verification follow-up: HTTP denial routing

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 with separate AE-023 controls.** [Six new cases within 265 passing PostgreSQL cases](afta-http-denial-routing-verification.md) verify typed precheck routing, persisted-Dashboard report denials, no duplicate observations, distinct identity/completion boundaries and SQL state across atomic/best-effort commit/rollback. Verification-only; implementation/event-ID counts remain unchanged. Broader acceptance remains open.

## 85. Security-filter and CSRF denial collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 main-chain subset.** [314 passing cases](afta-filter-denial-dual-sink.md) bind fixed filter classifications and safe native UID to current-default delegation, real enabled cookie/header/file/database/SQL/transaction controls and existing default-disabled compatibility. Entry-point/session/provider/custom-chain and production acceptance remain open. Requirement remains Partial evidence.

## 86. Main authentication-required entry-point collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-024 main-chain subset.** [332 passing cases](afta-authentication-entry-point-dual-sink.md) bind fixed entry-point classification and safe native UID to unchanged JSON/redirect behavior, real file/database/transaction controls and enabled/disabled CSRF compatibility. Independent provider/chain/session and production acceptance remains open. Requirement remains Partial evidence.

## Verification follow-up: HTTP Basic authentication

**Selected source row: 1 (`FAU_GEN.1.1`), AE-007/008.** [Eight new cases within 279 passing PostgreSQL cases](afta-basic-authentication-verification.md) verify real Basic valid/wrong credential outcomes, existing JSON/XML response distinctions, file/database matching, rollback survival and no AE-024 duplicate. Verification-only; implementation/event-ID counts remain unchanged. Broader acceptance remains open.

## 87. Explicit tracker ownership-transfer producer

**Selected source row: 1 (`FAU_GEN.1.1`), AE-036 foundation.** [43 passing cases](afta-tracker-ownership-transfer-producer.md) cover safe identifier freezing, actor provenance, normal-return publication, rejection and failure containment plus existing native compatibility. Canonical collector and both-sink transaction evidence are pending; bounded IDs stay 25. Requirement remains Partial evidence.

## 88. Explicit tracker ownership-transfer canonical collection

**Selected source row: 1 (`FAU_GEN.1.1`), AE-036 manager subset.** [64 passing cases](afta-tracker-ownership-transfer-dual-sink.md) bind safe frozen IDs to independent sinks, distinct enclosing outcomes and real matching file/database/owner/history SQL controls. Bounded IDs rise to 26; HTTP/broader writers/deployment acceptance remains open. Requirement remains Partial evidence.
