# FPT_ITT.1.1 — Protect internal security-data transfers

Selected row 47. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The optional NATIVE broker client now supports certificate- and hostname-verified TLS 1.2/1.3. Local Netty/JMS tests exchange a message over negotiated TLS and reject wrong-host, untrusted/expired certificates, invalid credentials and plaintext endpoints. Embedded in-VM transport is retained.

## Acceptance and residual risk

This proves one configurable broker path, conditional on its inclusion in the evaluated boundary. Configure every deployed node/broker, define the internal link inventory and threat model, and verify Redis/database/other selected links, rotation, recovery and production acceptance. Plain TCP remains the compatibility default unless TLS is explicitly enabled; no full item closure.

### FPT_ITT.1.1-AC-001 · HIGH · Partially Implemented

This proves one configurable broker path, conditional on its inclusion in the evaluated boundary. Configure every deployed node/broker, define the internal link inventory and threat model, and verify Redis/database/other selected links, rotation, recovery and production acceptance. Plain TCP remains the compatibility default unless TLS is explicitly enabled; no full item closure.

Selected Protect internal security-data transfers control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/config/ArtemisConfig.java` — `class ArtemisConfig`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/config/ExternalArtemisConnectionFactory.java` — `static ActiveMQJMSConnectionFactory create(`

### Changes and checks

- [`a3f6a77f45`](https://github.com/PardasHealth/dhis2-core/commit/a3f6a77f45260ebd11c44b574739e8418d928dd2) [afta-external-broker-tls.md](../afta-external-broker-tls.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
