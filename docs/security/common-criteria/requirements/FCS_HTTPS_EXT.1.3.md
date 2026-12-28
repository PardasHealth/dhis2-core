# FCS_HTTPS_EXT.1.3 — Extended HTTPS

Selected row 69. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Nginx HTTPS configuration is a boundary candidate, not evidence for an unspecified HTTPS extension.

## Acceptance and residual risk

Obtain this exact FCS_HTTPS_EXT definition and selections; test the required HTTPS behavior against the actual edge, certificate and application routes.

### FCS_HTTPS_EXT.1.3-AC-001 · HIGH · Blocked

Obtain this exact FCS_HTTPS_EXT definition and selections; test the required HTTPS behavior against the actual edge, certificate and application routes.

Selected Extended HTTPS control. Normative definition needed before security behavior can be verified.



**EXTERNALLY_IMPLEMENTED · PARTIALLY_VERIFIED** · Bootstrap 503, ACME isolation, health, redirect, secure cookies, HSTS, scheme override, certificate rejection and TLS checks passed.

- [Provisional selection](../FCS-security-target-pending.md#fcs_https_ext13) · Formal approval pending · Deployment unverified
- Supplied wording — 69.		FCS_HTTPS_EXT.1.3 ( الزام شماره3-  کلاس کانال ها/مسیرهای مورد اعتماد/HTPS)
- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — FCS_HTTPS_EXT.1.3-AC-001

- Boundary — External Nginx TLS termination and private HTTP upstream to Tomcat Main.main
- [Configuration](../FCS-deployment-configuration.md) — DHIS2_DOMAIN, DHIS2_PUBLIC_URL, ssl_protocols, ssl_certificate, ssl_certificate_key, server.port
- [Verification](../FCS-test-evidence.md) — test-fcs-edge.sh (top level and reject_cert)
- Remaining — Obtain clause, production route, certificate and negotiated handshake evidence.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`
- platform `compose.https.yaml` — `ports: !override []`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
