# FCS_HTTPS_EXT.1.2 — Extended HTTPS

Selected row 68. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Nginx HTTPS configuration is a boundary candidate, not evidence for an unspecified HTTPS extension.

## Acceptance and residual risk

Obtain this exact FCS_HTTPS_EXT definition and selections; test the required HTTPS behavior against the actual edge, certificate and application routes.

### FCS_HTTPS_EXT.1.2-AC-001 · HIGH · Blocked

Obtain this exact FCS_HTTPS_EXT definition and selections; test the required HTTPS behavior against the actual edge, certificate and application routes.

Selected Extended HTTPS control. Normative definition needed before security behavior can be verified.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`
- platform `compose.https.yaml` — `ports: !override []`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
