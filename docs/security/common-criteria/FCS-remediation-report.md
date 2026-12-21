# FCS implementation progress · work · 21 December 2026

Baseline 24e6b4bcab. See [assessment](FCS-assessment.md), [gaps](FCS-gap-analysis.md),
[tests](FCS-test-evidence.md) and [configuration](FCS-deployment-configuration.md).

- [x] Reconcile 19 rows against acceptance.csv and existing requirement pages.
- [x] HIGH — restore Artemis transport initialization. Parent exclusions left
  SocksVersion and HttpRequest unavailable in the module runtime. Declare
  netty-codec-socks and netty-codec-http at runtime in
  dhis-2/dhis-support/dhis-support-artemis/pom.xml using the existing Netty BOM.
  This resolves observed module failures. Production packaging was not tested.
- [x] HIGH — reject malformed external TLS and explicit-password switches.
  Generic isOff treats anything other than on/true as disabled. The two
  security consumers now use DhisConfigurationProvider.isEnabledStrict.
  Existing explicit values and defaults remain supported. No data migration.
- [x] Review optional generation, destruction and COP scope. Preserve retained keys.
- [ ] Obtain approved target, selections and edition. Complete the matrix with
  signed mappings, all client inventories and provider evidence.
- [ ] Run deployed edge and lifecycle checks, full application regression,
  dependency advisory review and hosted CI. Record results before acceptance.

The two reviewed source hashes in the existing selected checklist track current
code. Historical evidence stays unchanged. Regeneration also updates historical
hash comparisons for shared sources in FDP_RIP.2.1.
