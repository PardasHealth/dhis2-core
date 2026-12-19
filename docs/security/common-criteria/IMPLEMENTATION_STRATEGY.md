# Risk-based implementation

## 16 December 2026 · FAU only

Follow the [FAU progress matrix](FAU_PROGRESS.md) before older instructions. Continue FAU_GEN.1.1 first. Preserve all other work and stop after the selected FAU class. The [local verification record](afta-fau-local-2026-12-16.md) supersedes the earlier pending changelog checks.

[Hosted CI blocker and local evidence boundary](ci-2026-12-14.md)

Read [current progress](afta-remediation-progress.md), [scope provenance](afta-source-provenance.md)
and [traceability](afta-requirement-traceability.md) before each change.
Use the work branch. The selected checklist has 78 primary entries, 3 optional
entries and one repeated row (81 refers to 80). The broader 215-component Drive
inventory is separate. The project selection and approved two-destination event
list are engineering inputs. An approved Security Target, exact AFTA edition,
selected parameters and evaluation evidence remain outstanding.

* **HIGH** covers mandatory obligations, essential tests and evidence, missing controls
  with serious security consequences, and dependencies needed for those controls.
* **MEDIUM** covers supplementary defense, operational improvements and extended tests.
* **LOW** covers optional enhancements, cosmetics and extra documentation.

Timebox initial review to ten minutes per item. Reuse existing controls. Test the smallest
secure fix including failure paths. Preserve existing behavior and record any residual
risk or selection decision. Defer MEDIUM and LOW without code or new tests. Reassess
optional items if selected or needed for a HIGH dependency.

Criterion IDs are permanent. The AE number supplies the first 62 audit generation IDs.
Do not recycle retired IDs or renumber when editing prose. Keep each original compound
acceptance statement together until its separate controls can be traced. Record
independent increments under additional IDs. Row 81 shares row 80's ID.
Use the per-requirement pages linked from the matrix and preserve historical evidence.
Update the Drive workbook's AFTA tab with the same IDs and status before closure.
Commit tests, evidence and code in the same delivery to work. A direct push has no PR.
Verify CI on the pushed SHA. For FAU the register status measures code delivery.
Implemented means the selected application control exists, with bounded local
evidence and no identified remaining code change. Track test gaps, hosted runs,
operational evidence and blockers separately on each requirement page.
Outstanding evidence keeps compliance acceptance open. Count assessment, implementation and evaluation
separately. No requirement closes while mandatory criteria or evidence remain open.
