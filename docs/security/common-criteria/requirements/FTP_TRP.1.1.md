# FTP_TRP.1.1 — Protected user-to-application path

Selected row 60. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The platform includes Nginx TLS termination and a TLS overlay that removes the backend host port; local certificate/gateway tests are recorded.

## Acceptance and residual risk

Verify the real production domain/certificate, endpoint identity, confidentiality/integrity and blocked direct ingress. Development HTTP is excluded.

### FTP_TRP.1.1-AC-001 · HIGH · Partially Implemented

Verify the real production domain/certificate, endpoint identity, confidentiality/integrity and blocked direct ingress. Development HTTP is excluded.

Selected Protected user-to-application path control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`
- platform `compose.https.yaml` — `ports: !override []`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
