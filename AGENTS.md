# DHIS2 Common Criteria work

Before starting, fetch origin/work and read docs/security/common-criteria/IMPLEMENTATION_STRATEGY.md,
afta-remediation-progress.md and the relevant requirement and evidence links in that directory.
Use work as the implementation baseline and push verified increments to origin/work.
If a PR is needed, target work. Never force-push or update master or main.
Keep existing work and the selected checklist intact. Use the existing traceability
generator and Google assessment workbook. Implement only HIGH criteria, with focused
tests, stable criterion IDs and evidence in the same change. Record blockers and
continue. Check hosted CI on each pushed SHA before crediting completion.
