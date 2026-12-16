# FAU source reconciliation · 16 December 2026

## Decision and confidence

Retain the four source IDs and their HIGH criteria. The 2026 numbering is
unambiguous in the recovered FAU pages. The project labels for loss and
prevention line up with a different numbering sequence. Reading those labels
as literal 2026 references would change the selected behavior. An earlier
catalogue or local mapping is plausible. Neither the original AFTA edition
nor the cause of the shift can be established from the supplied excerpt.
No verified approved Security Target (ST) or signed crosswalk was found.

The [worksheet](https://docs.google.com/spreadsheets/d/1n43C-o0-fu87aID5tHLfHyLJulKo7ntJXGTXnEsr3Jk/edit?gid=1661288239)
AFTA acceptance A1:K152 contains 79 FAU criteria. Joining by criterion ID to
[acceptance.csv](acceptance.csv) gave zero differences in A:G (row, key, ID,
criterion, priority, rationale, status). All are HIGH. Columns H:K are evidence
and follow-up notes. They are not authority for new ST assignments. The
[selected CSV](afta-selected-requirements-review.csv) rows 1–12 supply the
selection and original labels. Storage source rows 9–12 correspond to sheet
rows 75–78. Each has the same prerequisite to establish the AFTA text and
verify protection, retention, alerts and the agreed full-store response.

## Project authorization after source review

On 16 December the project owner confirmed that an independently approved ST
is unavailable. The provisional implementation baseline requires protection
against unauthorized deletion and modification, warning at 80%, critical at
95%, independent alerts, preservation without overwrite or automatic purge,
bounded recovery and an explicit response policy. These defaults are engineering
decisions. They do not change ISO operations, the original IDs or the historical
worksheet. The implementation must treat reaching a threshold as actionable
even though §8.8.9.3 describes exceeding the assigned limit.

## Storage cross-reference

| Original key and HIGH criterion | Literal ISO/IEC 15408-2:2026 | Project meaning and proposed resolution, pending approval |
| --- | --- | --- |
| FAU_STG.1.1-AC-001 | §8.8.6.3, STG.1.1 selects local storage, external transfer via an FTP_ITC trusted channel, or assigned alternative locations. | Row 9 only identifies checklist requirement 6. Verify location separately. If the intent was unauthorized deletion protection, compare §8.8.7.3 STG.2.1. |
| FAU_STG.1.2-AC-001 | No such element. §8.8.6 ends after .1.1 and §8.8.7 starts STG.2. | Row 10 labels the second storage item. Candidate §8.8.7.4 STG.2.2 requires selecting prevention or detection of unauthorized changes. Neither mode is presumed approved. |
| FAU_STG.3.1-AC-001 | §8.8.8.3 STG.3.1 protects against unauthorized deletion. | Row 11 describes action on potential loss, consistent with §8.8.9.3 STG.4.1. Confirm whether literal protection or threshold response is intended. |
| FAU_STG.4.1-AC-001 | §8.8.9.3 STG.4.1 requires assigned actions when an assigned limit is exceeded. | Row 12 describes prevention of loss, consistent with §8.8.10.3 STG.5.1. Confirm full-store behavior separately from warning behavior. |

STG.3 is hierarchical to STG.2. §8.8.8.4 covers the modification protection
choice. §8.8.8.5 assigns a preservation metric and selects exhaustion, failure
or attack conditions. These elements are context, not additional selections.
STG.4 and STG.5 depend on protected storage. Do not treat one partial element
as implementation of its full component.

* Specify the storage boundary for each destination and the authorized deletion
  roles, retention exceptions and modification protection choice.
* Specify the availability metric, failure conditions, acceptable loss and
  evidence of restoration. An enabled HMAC detects changed matching rows. It
  cannot establish that deleted rows, files or missing records survived.
* For §8.8.9.3 supply the measured resource and units, limit (a2) and action
  (a1). No mandatory percentage is supplied. A retry buffer is not a measure
  of PostgreSQL or filesystem capacity.
* For §8.8.10.3 select the response to exhaustion. Options include ignoring
  events, preventing audited operations except specially privileged actions,
  replacing oldest records, or assigning another action and conditions.
  No default refusal, overwrite, privileged exception or loss policy is inferred.
  Confirm alert routing, reconciliation and restart procedures separately.

## Other selected clauses

| Source key | Part 2 clause | Required behavior and open parameters |
| --- | --- | --- |
| FAU_GEN.1.1 | §8.4.7.3 | Audit lifecycle and selected level plus assigned events. Use the [62 approved project events](afta-fau-gen-1-1-approved-events.md). They do not establish an ST audit level. |
| FAU_GEN.1.2 | §8.4.7.4 | Time, type, applicable subject, result and event-specific details. |
| FAU_GEN.2.1 | §8.4.8.3 | Associate identified users with attributable events. |
| FAU_SAR.1.1 | §8.6.6.3 | Assign authorized users and readable information. |
| FAU_SAR.1.2 | §8.6.6.4 | Make records interpretable for those users. |
| FAU_SAR.2.1 | §8.6.7.3 | Require explicit read grants. |
| FAU_SAR.3.1 | §8.6.8.3 | Assign selection or ordering methods, criteria and logical relationships. |
| FAU_SEL.1.1 | §8.7.6.3 | Select object, user, subject, host identity or event type and assign other attributes. |

## Evidence boundaries

* Part 1 §8.2.1 distinguishes parameter assignment and selection. Part 3
  §9.7 ASE_REQ.1.5C–6C and ASE_REQ.2.5C–6C address identifying and correctly
  performing operations. Neither supplies application policy values.
* All three supplied PDFs are the fifth edition, May 2026. The replacement
  Part 2 file (260 pages, 22,453,182 bytes) opened normally. Its complete text
  confirmed all headings and operations above, including §§8.8.6–8.8.10.
  It supersedes the initial truncated copy. SHA-256 fingerprints follow.
  No licensed PDF is included.

| Part | SHA-256 |
| --- | --- |
| 1 | `319d90d2f2be00e9f14f0db074fecec7494007fa86b6a0886113277c3567e88c` |
| 2 | `a3df6638c66bddfe7a14a305f483bd9326c87623f923f445b38935d974f54837` |
| 3 | `3ac720cedc2b887522e235db0200225180c6e034f2c15bd3602d93b1c37a2a84` |

* Worksheet FAU FIA FMT and All SFR Components rows 13–17 show the 2026
  storage sequence as candidates. Scope and method rows 2, 13–14 and 18 and
  Implementation Progress rows 9, 13 and 24–25 do not approve a boundary or ST.
  Verified source evidence row 10 identifies a repository, not a policy.
  Confirmed findings CC-004 through CC-007 document implementation history.
* Audit failure test matrix AUD-F02, F06 and F10 use legacy-style storage
  associations. Preserve their test IDs. Compare F02 to §8.8.10.3, F06 to
  §8.8.9.3 and F10 to §§8.8.7.3 and 8.8.8.3. The [failure plan](audit-storage-failure-verification.md)
  already uses the 2026 sequence. [Integrity evidence](afta-audit-record-integrity.md)
  and [management evidence](afta-audit-log-management.md) cover bounded
  application controls. Neither establishes external database or log privileges.
