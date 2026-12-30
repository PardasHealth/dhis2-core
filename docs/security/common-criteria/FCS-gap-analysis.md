# FCS decisions still needed

|Rows | Priority | Missing input and next verification |
|---|---|---|
|13–14, 65|HIGH|Target owner must bind each COP iteration to operation, algorithm, mode, size, standard and provider. Run matching vectors, negative cases and migration checks.|
|67–69|HIGH|Obtain HTTPS clauses. Exercise deployed redirects, route isolation, certificate chain and application paths.|
|70–73|HIGH|Obtain client clauses and endpoint inventory. Reconcile broker results with each selected version, cipher, identity and failure rule across clients.|
|74–76|HIGH|Obtain server clauses and actual edge configuration. Capture positive and rejected handshakes including key exchange and chain validation.|
|77–79|HIGH|Resolve each client-authentication clause. If required, verify trusted, absent, untrusted, expired and revoked client certificates at the edge.|
|63|MEDIUM|Optional generation has partial evidence. Establish approved randomness, generation, custody, permissions, restart and rotation on disposable infrastructure.|
|64|MEDIUM|Resolve CKM.4.1 edition mismatch. Specify destruction triggers and methods including backups and media. Do not substitute CKM.6 or erase live keys.|
|66|LOW|Optional fourth operation needs a selection decision and the same inputs as the primary operations.|

Priorities follow acceptance.csv. No severity inferred from missing documentation.
See [changes](FCS-remediation-report.md) for the two HIGH implementation issues addressed.

## Follow-up triage from a0d7feee5e

| Priority | Control | Disposition | Residual check |
|---|---|---|---|
| HIGH | Settings provider | Replaced the 1.70 dependency associated with five OSV matches. The existing CBC settings representation was retained. | Verify actual loaded provider and test a restored site copy. COP selections remain open. |
| HIGH | Redis transport | Both Redis factories now share explicit switch validation. | Test trusted and rejected connections with the operator's endpoint and trust configuration. |
| HIGH | Audit transport | Declare the Artemis core client directly. Its managed graph supplies the two codecs needed at runtime. | Verify package contents and audit delivery on the deployed artifact. |
| MEDIUM | Provisioning | Real keytool bootstrap and file modes checked in a temporary container. | Obtain custody, rotation, backup and destruction rules. |
| LOW | Optional COP | No fourth operation assigned. | Request a signed selection or exclusion. |

These priorities reflect the related project criteria. They are not CVSS
scores. No confirmed critical rating was assigned. Local client and server
results cannot resolve missing clause text. No FCS_RBG row or independent
key-exchange element was added. Neither optional scope nor a failed evidence
check is counted as a missing control without an agreed definition.

## Targeted disposition · 27 December 2026

| Priority | IDs | Cause and disposition |
|---|---|---|
| HIGH | COP, CKM.1.1 | Startup accepted a JWK without verifying the presence and minimum size of the signing key. 36e22e5070 requires a private RSA key of at least 2048 bits, matching the existing generator floor. This is an application compatibility check, not an approved assignment. |
| HIGH | TLSC 1.1–1.4 | The module needed the actual Artemis transport client. f4cf5fbd15 declares it. The broker exercised trust, identity, expiry and fallback. Other routes need endpoint evidence. |
| HIGH | HTTPS 1.1–1.3 and TLSS 1.1–1.3 | Positive requests alone could not prove legacy rejection. bf3507c433 requires a peer alert. The accepted cipher is an observation. No approved forbidden suite list was supplied. |
| HIGH | TLSS 2.4, 2.5, 2.6 | Each clause remains independently missing. A client without a certificate reached the fixture backend. Enabling mutual TLS without the selected routes, client CA and revocation policy could exclude legitimate users. |
| MEDIUM | CKM.4.1 | Owned PIN buffers have bounded lifetime. Neither provider keys nor backups have a specified destruction procedure. Obtain the method, triggers and media inventory before a disposable destruction trial. |
| MEDIUM | CKM.1.1 | Permissive switch parsing obscured invalid configuration. Strict parsing now rejects malformed values. |
| LOW | CKM.1.1 | Incorrect property names in diagnostics and an absent-alias null dereference obscured configuration errors. Corrected in 36e22e5070. |

No critical finding was established. No production policy, live key, password
hash, retained ciphertext or default algorithm was changed.

## Provisional review · 28 December 2026

The [selection register](FCS-security-target-pending.md) tracks all 16 IDs
including the four historical COP iterations. The HIGH evidence gap for
certificate bootstrap and proxy behavior now has a repeatable fixture check
(3927bb945b). A missing certificate produced HTTP 503 for an application path,
not a plaintext proxy response. Secure cookie rewriting and scheme replacement
were observed. Production isolation, client certificates and media destruction
remain unverified. No client-authentication behavior is assigned to an unknown
clause. No additional application change follows from the available provisional
criteria without choosing a new policy or changing stored data formats.

## Final repository fixes · 28 December 2026

| Priority | Requirement boundary | Root cause and disposition |
|---|---|---|
| HIGH | TLSC 1.1–1.4 | SMTP requested STARTTLS without requiring it or checking the peer name. e144604720 couples all three settings and prevents malformed stored values from disabling TLS. |
| HIGH | TLSC 1.1–1.4 | Apache redirect defaults did not reject all HTTPS downgrades. Both application builders now share the scheme guard in e144604720. |
| HIGH | TLSC transport dependencies | 03508be6a6 patches the SMTP artifact and resolves the stale transitive HTTP/2 version. See the assessment for applicability. |
| MEDIUM | CKM.4.1 and COP candidates | 36bf77b4cb bounds the lifetime of the decoded relay HMAC input while retaining the existing provider and MAC representation. |

The earlier provisional review preceded these checks. No further confirmed,
independently implementable in-scope application defect remains from this
review. Deployment policy, actual remote trust behavior and formal assignment
are separate open items. No inference of secure media destruction is made.
