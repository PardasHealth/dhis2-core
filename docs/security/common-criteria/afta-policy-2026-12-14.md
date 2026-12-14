# FAU_GEN.1.1-AC-062 · password policy denial

HIGH · Partially Implemented · [direct work commit](https://github.com/PardasHealth/dhis2-core/commit/3dbe0d8ff0ecef268e2931bac4d0ee670ad7bae3) · [paths, hashes, local cases and rerun](evidence/afta-policy-2026-12-14.json)

Policy violations require paired records. In org.hisp.dhis.user.DefaultUserAccountService,
updateExpiredPassword, validateNewPassword and validatePassword call
org.hisp.dhis.security.OperationalAudit.passwordPolicyDenied when a password is rejected
for matching the old password or username or failing the validator. No credential,
account identifier or validation message is passed to the observer. The optional
caller UID is separate from the affected account. Existing dhis.conf audit.logger
and audit.database switches. No new migration or PR.

UserAccountServiceTest.updateExpiredPasswordSameAsOldTest verifies rejection and
updateExpiredPasswordOkTest verifies no false rejection. OperationalAuditTest.policyDenialHasNoCredentialPayload
compares log and mock persistence. 22 local cases passed including PasswordValidationServiceTest.
Additional policy boundaries, live paired readback, unauthenticated attribution and
[hosted CI](ci-2026-12-14.md) remain open.
