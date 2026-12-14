# FCS_TLSS_EXT.2.6 — Extended TLS server/client-certificate requirements

Selected row 79. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The supplied FCS_TLSS_EXT.2.4/.2.5/.2.6 labels do not identify the complete profile or selected mutual-authentication behavior.

## Acceptance and residual risk

Obtain the source clauses; determine whether client-certificate authentication is required, configure the selected trust/revocation behavior and run its positive/negative tests. Do not infer a pass from HTTPS support.

### FCS_TLSS_EXT.2.6-AC-001 · HIGH · Blocked

Obtain the source clauses; determine whether client-certificate authentication is required, configure the selected trust/revocation behavior and run its positive/negative tests. Do not infer a pass from HTTPS support.

Selected Extended TLS server/client-certificate requirements control. Normative definition needed before security behavior can be verified.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
