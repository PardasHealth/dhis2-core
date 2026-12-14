# FPT_TUD_EXT.1.2 — Extended trusted updates

Selected row 50. Definition or edition unresolved. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

The platform fetches a selected revision, builds and records a local artifact checksum with backup/apply logic.

## Acceptance and residual risk

Obtain the exact FPT_TUD_EXT element definition. Git pinning and a self-computed checksum alone do not prove approved-supplier signature verification or trusted update acceptance.

### FPT_TUD_EXT.1.2-AC-001 · HIGH · Blocked

Obtain the exact FPT_TUD_EXT element definition. Git pinning and a self-computed checksum alone do not prove approved-supplier signature verification or trusted update acceptance.

Selected Extended trusted updates control. Normative definition needed before security behavior can be verified.



## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- platform `scripts/update-core.sh` — `git -C "$candidate" fetch`

### Changes and checks


No item-specific execution record linked. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
