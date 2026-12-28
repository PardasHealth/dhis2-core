# FCS_TLSS_EXT.2.4 — Extended TLS server/client-certificate requirements

Selected row 77. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The supplied FCS_TLSS_EXT.2.4/.2.5/.2.6 labels do not identify the complete profile or selected mutual-authentication behavior.

## Acceptance and residual risk

Obtain the source clauses; determine whether client-certificate authentication is required, configure the selected trust/revocation behavior and run its positive/negative tests. Do not infer a pass from HTTPS support.

### FCS_TLSS_EXT.2.4-AC-001 · HIGH · Blocked

Obtain the source clauses; determine whether client-certificate authentication is required, configure the selected trust/revocation behavior and run its positive/negative tests. Do not infer a pass from HTTPS support.

Selected Extended TLS server/client-certificate requirements control. Normative definition needed before security behavior can be verified.



**EXTERNALLY_IMPLEMENTED · NOT_VERIFIED** · No client certificate required by fixture. No approved client-authentication test.

- [Provisional selection](../FCS-security-target-pending.md#fcs_tlss_ext24) · Formal approval pending · Deployment unverified
- Supplied wording — 77.		FCS_TLSS_EXT.2.4 ( الزام شماره 1-  کلاس پروتکل TLS مشترک کلاینت سرور/ X509 )
- [Source ranges, tests and commits](../FCS-traceability-matrix.csv) — FCS_TLSS_EXT.2.4-AC-001

- Boundary — External Nginx TLS termination and private HTTP upstream to Tomcat Main.main
- [Configuration](../FCS-deployment-configuration.md) — DHIS2_DOMAIN, DHIS2_PUBLIC_URL, ssl_protocols, ssl_certificate, ssl_certificate_key, server.port
- [Verification](../FCS-test-evidence.md) — test-fcs-edge.sh (top level and reject_cert)
- Remaining — Obtain clause and client CA, revocation and exemption decisions. Test required and rejected identities.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/nginx/https.conf.template` — `ssl_protocols`

### Changes and checks


The baseline checklist has no linked run. See the criterion evidence above. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
