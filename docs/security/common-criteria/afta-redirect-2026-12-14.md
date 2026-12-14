# Device enrollment and logout callbacks

**FPT_TDC.1.1-AC-003 and FTA_SSL.4.1-AC-002 remain Partially Implemented.**
Direct work delivery, no PR. [Test references and commit](evidence/afta-redirect-2026-12-14.json).
[Hosted CI status](ci-2026-12-14.md).

In `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/`,
`oauth2/dcr/DeviceRedirectPolicy.java` method `allows` and
`oidc/DhisOidcLogoutSuccessHandler.java` method `isRedirectUriAllowed` apply the
existing deviceEnrollmentRedirectAllowlist. In
`dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/controller/security/oauth/OAuth2DynamicClientRegistrationController.java`,
`enroll` checks the same policy before creating an initial access token.
This preserves case-insensitive glob matching for mobile callbacks and treats
regular expression punctuation literally. Malformed, relative and user-info
callbacks are rejected. No migration or setting change. Review broad globs and
case-sensitive paths at deployment. Logout session invalidation and federated
logout still require independent evidence.

The matching src/test/java packages contain
DhisOidcLogoutSuccessHandlerTest.callbackWithLiteralPlusIsPreserved and
DeviceEnrollmentRedirectTest.callbackMustMatchLiteralPolicyBeforeTokenCreation.
The latter requires a rejected request to produce no token-service interaction.
