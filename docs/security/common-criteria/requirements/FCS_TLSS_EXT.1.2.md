# FCS_TLSS_EXT.1.2 — Extended TLS server

Selected row 75. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The Nginx TLS template restricts protocol configuration, but extension-specific parameters and tests are not provided.

## Acceptance and residual risk

Obtain this exact FCS_TLSS_EXT definition and selections; verify protocol/cipher/key/exchange and certificate behavior against the real deployed edge.

### FCS_TLSS_EXT.1.2-AC-001 · HIGH · Blocked

Obtain this exact FCS_TLSS_EXT definition and selections; verify protocol/cipher/key/exchange and certificate behavior against the real deployed edge.

Selected Extended TLS server control. Normative definition needed before security behavior can be verified.



**EXTERNALLY_IMPLEMENTED · PARTIALLY_VERIFIED** · Redirect, HSTS, TLS 1.2/1.3, TLS 1.0/1.1 rejection, expiry, trust and hostname checks passed.

- [Provisional selection](../FCS-security-target-pending.md#fcs_tlss_ext12) · Formal approval pending · Deployment unverified
- Supplied wording — 75.		FCS_TLSS_EXT.1.2 ( الزام شماره6 -  کلاس کانال ها/مسیرهای مورد اعتماد/TLS-Server)
- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — FCS_TLSS_EXT.1.2-AC-001

- Boundary — External Nginx TLS termination and private HTTP upstream to Tomcat Main.main
- [Configuration](../FCS-deployment-configuration.md) — DHIS2_DOMAIN, DHIS2_PUBLIC_URL, ssl_protocols, ssl_certificate, ssl_certificate_key, server.port
- [Verification](../FCS-test-evidence.md) — test-fcs-edge.sh (top level and reject_cert)
- Remaining — Obtain clause, production route, certificate and negotiated handshake evidence.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
