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

### Resume checkpoint · 28 December 2026

- [x] Published the scoped matrix and test ledger in 8e9a456a74.
- [x] Passed 71 targeted tests and 62 H2 integration tests. Packaged the
  backend and inspected the four expected JARs in an isolated export.
- [ ] Resolve the web-api audit and logging declarations separately before
  crediting a full Maven verify. Six earlier local POM edits remain unstaged.
- [ ] Obtain hosted results and the outstanding target and operator evidence.
  Formal approval is pending independently of technical results.

## Current technical checkpoint · 28 December 2026

- [x] Recorded the 133 test results and separate 34-module incremental WAR
  build, command options, artifact digest, contents and earlier failed attempts.
- [x] Preserved all 19 source rows and grouped exactly 16 IDs. Checked core
  and sibling platform references and linked the [pending register](FCS-security-target-pending.md).
- [x] Added bootstrap, cookie and forwarded-scheme coverage in 3927bb945b.
- [x] Confirmed 51481bf52b on work. GitHub reported no hosted runs or checks.
- [ ] Repeat the deployment checklist against authorized endpoints and
  record the resulting infrastructure evidence. Formal approval stays separate.

The status fields above supersede historical wording. Twelve IDs have partial
technical verification. Four have no direct technical acceptance result.
The technical changes address two IDs directly and the shared TLSC transport
boundary for four more. HTTPS and TLS server changes improve verification only.

## Final repository checkpoint · 28 December 2026

- [x] 03508be6a6 — compare both runtime graphs and correct mail and HTTP/2 versions.
- [x] 36bf77b4cb — clear decoded HMAC bytes on all initialization paths.
- [x] e144604720 — enforce requested STARTTLS and identity verification,
  preserve explicit opt-out and prevent Apache HTTPS redirect downgrades.
- [x] Record the isolated 23-module test run with 78 passing cases.
- [x] Reconcile the 16 IDs and 19 source rows with new controls and test paths.
- [ ] Retain the previously recorded operator, formal and unrelated Maven
  dependency-analysis follow-ups. No additional confirmed in-scope repository
  implementation fix is outstanding from this review.
