# FTP_TRP.1.3 — Require the trusted path for sensitive actions

Selected row 62. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The TLS overlay removes the backend host port and the edge redirects HTTP; this is partial deployment evidence.

## Acceptance and residual risk

Prove required login/security actions cannot use unprotected alternate routes and complete the production CSRF-aware browser workflows. Real certificate operation is not yet verified.

### FTP_TRP.1.3-AC-001 · HIGH · Partially Implemented

Prove required login/security actions cannot use unprotected alternate routes and complete the production CSRF-aware browser workflows. Real certificate operation is not yet verified.

Selected Require the trusted path for sensitive actions control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`
- platform `compose.https.yaml` — `ports: !override []`
- platform `container/deployment-mode.sh` — `production) csrf_setting=on`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
