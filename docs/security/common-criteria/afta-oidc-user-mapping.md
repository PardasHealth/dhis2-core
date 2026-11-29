# Interactive OIDC user mapping and fixed diagnostics

Updated: **29 November 2026**. Branch: `work`.

| **Selected source rows** | Bounded change | Status |
| --- | --- | --- |
| 46 (`FPT_FLS.1.1`) | Replace unchecked mapping/configuration failures with controlled OAuth2 authentication rejection | Partial evidence |
| 48 (`FPT_TDC.1.1`) | Validate the post-Spring mapping value before local lookup, retaining existing claim precedence | Gap |

Interactive OIDC login previously cast its mapping value directly to `String`. A malformed custom claim could escape with `ClassCastException`; a missing provider registration could also escape with an unchecked failure. Blank values could reach lookup. Debug messages printed mapping values on lookup and failure, and the mapping-error description echoed the key and value.

`DhisOidcUserService.loadUser` now rejects missing provider registration or blank/missing mapping keys before local lookup. After Spring's claim conversion/merge and the existing null-value userinfo fallback, it requires a nonblank string. An invalid non-null primary claim is rejected without switching to another userinfo identity. Valid strings reach `getUserByOpenId` exactly as supplied, preserving custom keys, Unicode/whitespace content, existing linked-account selection and external-account admission rules.

Mapping failures retain `could_not_map_oidc_user_to_dhis2_user` and use the fixed description/message `Could not map OIDC user to DHIS2 user`, without a cause or claim values. Missing and non-external accounts use that same failure. The existing `user_disabled` rejection for disabled/expired accounts remains. Local mapping diagnostics contain fixed text/reasons only:

```text
OIDC_USER_MAPPING action=LOOKUP
OIDC_USER_MAPPING_FAILURE reason=INVALID_CONFIGURATION action=REJECT_LOGIN
OIDC_USER_MAPPING_FAILURE reason=INVALID_CLAIM action=REJECT_LOGIN
OIDC_USER_MAPPING_FAILURE reason=NO_EXTERNAL_ACCOUNT action=REJECT_LOGIN
```

These remain DEBUG diagnostics; production log levels are not changed. Success/failure tests capture this logger at DEBUG and exclude mapping values, token strings and attached exceptions. Other framework/provider diagnostics are outside this guarantee. Returned principal attributes and the ID token remain available through the existing principal contract.

Implementation: [`50205759d7`](https://github.com/PardasHealth/dhis2-core/commit/50205759d7ea48b1ed55f76ecb73e0d6759b9800).

| Code or check | Evidence |
| --- | --- |
| Configuration/value validation, controlled failure factory and fixed local diagnostics | [OIDC user service](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/oidc/DhisOidcUserService.java) |
| ID-token/userinfo custom claim types, missing configuration/accounts, DEBUG privacy, exact values, account restrictions, precedence and mismatched-subject rejection | [29 mapping cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/oidc/OidcUserMappingPolicyTest.java) |
| Existing provider construction/config parser compatibility | [Execution record](../evidence/afta-oidc-user-mapping-2026-11-29.json) |

The unchanged service failed **23 of 29 new cases**, with six compatibility/security controls passing and zero errors or skips. Some failures were uncontrolled exceptions or diagnostic disclosure rather than successful authentication. After the fix, **all 39 cases pass**: 29 new mapping checks and ten existing builder/parser checks, with zero failures, errors or skips. CI selects and requires all three suites; hosted CI success is not claimed.

The new suite runs the real Spring `OidcUserService` userinfo conversion, subject comparison and claim merge, replacing only remote userinfo transport with a local delegate. Fixtures construct ID tokens and requests directly. This verifies the mapping handoff, not token signatures, a live IdP, a browser callback or the complete authorization-code exchange.

**Compatibility and limits:** custom mapping keys remain supported. The DHIS2 boundary requires a nonblank string after Spring processing; existing upstream claim normalization is preserved. These tests use a custom key for malformed values and do not establish strict raw IdP JSON typing for values Spring normalizes. The mapping error code is stable, while descriptions and DEBUG text become fixed; clients/operators should use the code and fixed reason markers. No migration or new account restriction is introduced. Identity lifecycle, duplicate-identifier selection, concurrent account changes, other failure classes and the complete AFTA trusted-peer/schema policy still need acceptance. Rows 46 and 48 retain Partial and Gap; no full requirement is closed.
