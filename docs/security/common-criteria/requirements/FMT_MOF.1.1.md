# FMT_MOF.1.1 — Restrict changes to security functions

Selected row 40. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Configuration management controllers are security-function management candidates.

## Acceptance and residual risk

Enumerate enable/disable/modify actions and allowed roles; test unauthorized management, including bulk and alternate interfaces.

### FMT_MOF.1.1-AC-001 · HIGH · Partially Implemented

Enumerate enable/disable/modify actions and allowed roles; test unauthorized management, including bulk and alternate interfaces.

Selected Restrict changes to security functions control. The remaining acceptance evidence is essential to verify enforcement.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/ConfigurationController.java` — `class ConfigurationController`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/SystemSettingsController.java` — `class SystemSettingsController`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
