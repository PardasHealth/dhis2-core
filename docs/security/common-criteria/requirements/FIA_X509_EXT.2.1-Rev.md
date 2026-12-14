# FIA_X509_EXT.2.1/Rev — Extended X.509 and revocation

Selected row 82. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The supplied list has the same FIA_X509_EXT.1.1/Rev identifier twice. No exact extension text or full certificate/revocation test set is supplied.

## Acceptance and residual risk

Obtain the exact definitions/profile/version and clarify the duplicated identifier. Verify required certificate path, trust, purpose, expiry and revocation behavior for every selected client/server use.

### FIA_X509_EXT.2.1/Rev-AC-001 · HIGH · Blocked

Obtain the exact definitions/profile/version and clarify the duplicated identifier. Verify required certificate path, trust, purpose, expiry and revocation behavior for every selected client/server use.

Selected Extended X.509 and revocation control. Normative definition needed before security behavior can be verified.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthorizationServerConfig.java` — `private static @Nonnull RSAKey generateEphemeralKey(`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
