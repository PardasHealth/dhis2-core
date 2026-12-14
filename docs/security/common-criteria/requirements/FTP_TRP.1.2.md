# FTP_TRP.1.2 — Initiate the trusted path

Selected row 61. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The HTTPS edge permits browser-initiated TLS connections in the selected overlay.

## Acceptance and residual risk

Confirm AFTA initiation selections and show the required parties can initiate the authenticated protected path in the real deployment.

### FTP_TRP.1.2-AC-001 · HIGH · Partially Implemented

Confirm AFTA initiation selections and show the required parties can initiate the authenticated protected path in the real deployment.

Selected Initiate the trusted path control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`
- platform `compose.https.yaml` — `ports: !override []`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
