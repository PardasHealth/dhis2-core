# Targeted FCS progress · 27 December 2026

- [x] Preserve the original 19 criterion IDs and group them into 16 requested IDs.
- [x] Validate the supplied labels, provisional criteria, core method ranges,
  source paths and test bindings with the existing generator.
- [x] Verify signing-key policy and lifecycle boundaries in 36e22e5070.
- [x] Check external broker transport in f4cf5fbd15 and the edge in bf3507c433 and e6ca59c0ba.
- [x] Exercise the isolated bootstrap without changing production credentials.
- [ ] Obtain the signed wording and COP assignments. Resolve CKM destruction,
  client inventory, cipher and client-authentication selections per matrix row.
- [ ] Verify production-equivalent deployment and hosted CI before acceptance.

Two IDs have direct targeted application changes in 36e22e5070 (COP and
CKM.1.1). Four TLSC rows share the corrected broker dependency graph. Count
these as shared transport evidence until the four clauses are supplied.
PIN cleanup is evidence about temporary copies only. No requirement was closed.

## Historical checklist · 21 December 2026

Original baseline 24e6b4bcab. Resumed from 829d3cedc2 and a0d7feee5e. See [assessment](FCS-assessment.md), [gaps](FCS-gap-analysis.md),
[tests](FCS-test-evidence.md) and [configuration](FCS-deployment-configuration.md).

- [x] Reconcile 19 rows against acceptance.csv and existing requirement pages.
- [x] HIGH — restore Artemis transport initialization. Parent exclusions left
  SocksVersion and HttpRequest unavailable in the module runtime. Declare
  the directly used Artemis core client, which supplies both codecs, in
  dhis-2/dhis-support/dhis-support-artemis/pom.xml using the existing Netty BOM.
  Test the installed WAR separately from the module classpath.
- [x] HIGH — reject malformed external TLS and explicit-password switches.
  Generic isOff treats anything other than on/true as disabled. The two
  security consumers now use DhisConfigurationProvider.isEnabledStrict.
  Existing explicit values and defaults remain supported. No data migration.
- [x] Review optional generation, destruction and COP scope. Preserve retained keys.
- [ ] Obtain approved target, selections and edition. Complete the matrix with
  signed mappings, all client inventories and provider evidence.
- [x] Replace the provider with five published advisory matches in c5cbb2c457.
  Validate retained ciphertext, wrong-key rejection and the resolved dependency set.
- [x] Exercise the real Nginx template and signing bootstrap on disposable fixtures.
- [x] Link all 19 FCS pages to criterion evidence through the checked generator.
- [ ] Obtain deployed edge, provider, key lifecycle and client evidence from
  the operator. Run the approved production-equivalent acceptance suite.
- [ ] Record hosted CI on the delivery SHA before claiming CI coverage.

The two reviewed source hashes in the existing selected checklist track current
code. Historical evidence stays unchanged. Regeneration also updates historical
hash comparisons for shared sources in FDP_RIP.2.1.
