# Pending FCS selections · 28 December 2026

The [matrix](FCS-traceability-matrix.csv) retains the supplied labels, exact
provisional acceptance criteria and implementation evidence. The project
edition, profile, precise clauses, refinements, evaluation boundary, approved
providers and assurance evidence remain unsigned. Recommendations below
are engineering proposals for evaluation. They do not assign missing
normative text. Each extended row lists an independent verification question.
The proposed checks may overlap or move when authoritative definitions exist.

## FCS_COP.1.1

Rows 13, 14, 65 and 66 each lack an assigned operation, algorithm, mode,
key size, standard and provider. Row 66 also lacks an inclusion decision.
Keep all four unassigned and retain these candidate operations for each.

| Observed operation | Provisional recommendation | Future verification |
|---|---|---|
| Settings use Jasypt AES-128-CBC with BC 1.87. Legacy DESede compatibility remains. | Keep old data readable. Require an explicit secret. For a future format use versioned authenticated encryption through an approved library with an approved key and nonce policy. Do not enable writes until migration and rollback are proven. | Bind each operation to its standard and provider. Run approved vectors, cross-version reads, rollback, wrong-key and corruption cases. CBC readability does not prove authentication. |
| Spring BCrypt and token-type SHA-256/SHA-512 | Retain current credential formats, salts and token-type separation. Select password cost by production latency measurements. CRC is transcription checking only. | Record actual version, cost and provider. Exercise existing and new credentials, mismatches and token hash fixtures. |
| Nimbus RSA signing material | Use the retained RSA-3072 platform key and explicitly document the deployed signature algorithm and validation policy before approval. | Record issuer, algorithm, key ID and public fingerprint. Test sign/verify, wrong key, unsupported algorithm, rollover and outstanding tokens. |

## FCS_CKM.1.1

Current JCA generation creates RSA-2048 ephemeral keys and platform keytool
creates a persistent RSA-3072 PKCS12 entry. Provider, randomness source,
generation standard, custody and rotation interval are unresolved. Prefer
retained RSA-3072 for this deployment with ephemeral generation disabled,
restricted ownership and provider-managed randomness. Record the real JDK,
provider, entropy configuration and ownership. Rehearse reload, restore and
rotation across nodes. Distinct generated public keys do not measure entropy.

## FCS_CKM.4.1

Current code clears owned temporary password arrays and decoded relay HMAC inputs in finally blocks.
The retained signing store, settings password, JVM private-key objects,
snapshots and backups have separate owners. The precise edition, covered
materials, destruction triggers, methods, replicas and retention exceptions
are unresolved. Keep this identifier. Provisionally require controlled
retirement after rollover and retention expiry, provider-supported destruction
for managed keys and approved media sanitization for copies. Test on a
disposable inventory including backups, recording provider receipts and
independent checks for surviving usable copies. Neither deletion nor GC
establishes destruction.

## FCS_HTTPS_EXT.1.1

HTTP health and ACME paths are exceptions. Bootstrap returns 503 and the
configured edge redirects other HTTP traffic. Provisionally allow only these
exceptions and require HTTPS for application traffic. Verify route coverage,
origin and host handling on the deployed proxy including non-default ports.

## FCS_HTTPS_EXT.1.2

Nginx sets HSTS and Secure cookies and replaces the forwarded scheme. The
upstream uses HTTP. Provisionally isolate the upstream and accept proxy
headers only from the trusted edge. Verify the proxy trust boundary, direct
port denial, session cookies and login/API behavior from each ingress.

## FCS_HTTPS_EXT.1.3

The fixture validates server identity and rejects expired and untrusted
certificates. Chain, renewal failure and revocation rules remain open.
Provisionally require a matching SAN, valid dates, approved trust chain and
no silent downgrade. Exercise renewal, missing chain, revocation policy and
failure recovery with the actual consuming clients.

## FCS_TLSC_EXT.1.1

The broker specifies TLS 1.2/1.3. Redis TLS is configurable. The full
[integration inventory](evidence/fcs-http-clients.txt) needs operator
reconciliation with indirect HTTP, identity, mail, JDBC and directory clients.
Provisionally require TLS 1.2/1.3 on external routes. Record the endpoint,
library, trust source and negotiated version per route, including reconnects.

## FCS_TLSC_EXT.1.2

Artemis enables JSSE peer and host verification. Redis evidence covers
configuration only. Provisionally require identity matching and approved
roots for every route. Test SAN mismatch, untrusted and expired chains,
missing trust material and endpoint-specific revocation rules.

## FCS_TLSC_EXT.1.3

Provider defaults determine unassigned client suites, groups and signatures.
Prefer authenticated AEAD suites with ephemeral key exchange, subject to
endpoint support. Capture actual suites and groups per client and exercise
both approved and excluded offers after policy selection.

## FCS_TLSC_EXT.1.4

SMTP requires STARTTLS and identity checking when enabled. The Apache clients reject HTTPS downgrades. The external broker rejects plaintext fallback. Both Redis configuration
paths reject malformed switches. Provisionally fail closed on required TLS
errors and prohibit downgrade on redirects or retry. Test timeouts, redirect
policy, client credential requirements, failed trust and recovery per route.

## FCS_TLSS_EXT.1.1

Nginx terminates TLS 1.2/1.3 and the fixture rejects 1.0/1.1. Provisionally
retain that version floor. Check every deployed listener, default virtual
host and backend exposure with positive handshakes and incoming rejection alerts.

## FCS_TLSS_EXT.1.2

ECDHE-RSA-AES128-GCM-SHA256 succeeded on the RSA fixture. An ECDSA-only
offer failed there. Provisionally prefer interoperable AEAD suites with
ephemeral key exchange. Determine permitted groups, signature algorithms and
key sizes. Verify the complete approved and denied matrix on TLS 1.2 and 1.3.

## FCS_TLSS_EXT.1.3

The edge loads fullchain.pem and privkey.pem, disables tickets and uses a
shared session cache. Provisionally require protected key storage, authenticated
renewal and bounded resumption. Verify the actual serving chain, exchange,
renewal, resumption and stale-session behavior during key replacement.

## FCS_TLSS_EXT.2.4

The template currently accepts clients without certificates. Applicability
and routes are unknown. Provisionally preserve public browser access and
stage any mandatory certificate authentication on explicitly selected routes.
Check both an accepted identity and an absent certificate on each selected route.

## FCS_TLSS_EXT.2.5

No selected client CA, chain depth or mapping rule is recorded. If applicable,
provisionally use dedicated trust anchors and explicit identity mapping.
Test authorized, unauthorized, inappropriate-usage and untrusted identities.
A server-authenticated connection does not establish this behavior.

## FCS_TLSS_EXT.2.6

No client revocation source, freshness or outage policy is recorded. If
applicable, provisionally require current revocation evidence on protected
routes and reject unverifiable status there. Exercise expired and revoked
identities, unavailable status services, stale evidence and recovery.
No mutual TLS acceptance result is assigned to any of these three IDs.
