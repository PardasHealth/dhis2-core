# FCS_CKM.4.1 — Destroy cryptographic keys (optional)

Selected row 64. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

FCS_CKM.4.1 is not an element in the supplied 2026 inventory; that edition addresses destruction under FCS_CKM.6. Persisted secrets are not a destruction mechanism.

## Acceptance and residual risk

Obtain the AFTA edition and actual requirement. Define keys/material, destruction events/methods and backup/media behavior; demonstrate the approved destruction method. Do not automatically substitute a different element.

### FCS_CKM.4.1-AC-001 · MEDIUM · Deferred – Medium

Obtain the AFTA edition and actual requirement. Define keys/material, destruction events/methods and backup/media behavior; demonstrate the approved destruction method. Do not automatically substitute a different element.

Explicitly optional key lifecycle scope. Retain for evaluation and check dependencies.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `container/entrypoint.sh` — `keytool -genkeypair`
- core `dhis-2/dhis-support/dhis-support-hibernate/src/main/java/org/hisp/dhis/config/HibernateEncryptionConfig.java` — `class HibernateEncryptionConfig`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
