# FCS_TLSC_EXT.1.3 — Extended TLS client

Selected row 72. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Application integrations, broker and JVM libraries can act as clients; no complete selected client-TLS profile is established.

## Acceptance and residual risk

Obtain this exact FCS_TLSC_EXT definition; inventory outbound clients and prove required versions, ciphers, hostname/peer validation, failure behavior and certificate handling.

### FCS_TLSC_EXT.1.3-AC-001 · HIGH · Blocked

Obtain this exact FCS_TLSC_EXT definition; inventory outbound clients and prove required versions, ciphers, hostname/peer validation, failure behavior and certificate handling.

Selected Extended TLS client control. Normative definition needed before security behavior can be verified.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/config/ArtemisConfig.java` — `class ArtemisConfig`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthorizationServerConfig.java` — `private static @Nonnull RSAKey generateEphemeralKey(`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
