# JWT mapping-claim validation and fixed rejection messages

Updated: **29 November 2026**. Branch: `work`.

| **Selected source rows** | Bounded change | Status |
| --- | --- | --- |
| 46 (`FPT_FLS.1.1`) | Malformed mapping claims produce a controlled authentication rejection instead of unchecked cast failures | Partial evidence |
| 48 (`FPT_TDC.1.1`) | Validate the supported mapping key and value type before local user lookup | Gap |

The resolver previously assigned a generic JWT claim directly to a `String`. A valid signed token carrying a number, boolean, array or object in its mapping claim escaped with `ClassCastException`. Missing/blank claims reached user lookup, and a missing-user error echoed the claim key and value into the response.

The converter now requires the existing supported `username` or `email` key and a nonblank string value. Unsupported/null keys and missing, blank or non-string values raise `InvalidBearerTokenException` with `Invalid mapping claim` before any user lookup. A valid string with no matching account raises `No matching DHIS2 user`. Both fixed messages omit claim values and attach no cause. The existing bearer filter returns `401`/`invalid_token` for these rejected requests.

Valid nonblank strings pass to the existing lookup exactly as supplied. The guard does not trim, case-fold or coerce values into a different identity. Existing signature/audience checks run first; mapped-account enabled/expiry checks continue to run before principal creation.

Implementation: [`5e603c0a1c`](https://github.com/PardasHealth/dhis2-core/commit/5e603c0a1c429b9260b5e3237d45995eb0f50352).

| Code or check | Evidence |
| --- | --- |
| Key/type/content validation, exact lookup and fixed missing-user rejection | [JWT resolver](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java) |
| Both mappings × seven malformed values; unsupported/null keys; private missing-user values; exact Unicode/whitespace preservation | [22 mapping unit cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/jwt/JwtMappingClaimPolicyTest.java) |
| Disabled/expired accounts, repeated requests through cached managers, active principal and signature/audience/missing-account controls | [17 account-state unit cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/jwt/JwtAccountStatePolicyTest.java) |
| Fourteen real signed malformed-claim cases plus the existing sixteen JWT HTTP cases | [30 H2 API cases](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/JwtBearerTokenTest.java) |
| Exact source/report hashes, commands and baseline comparisons | [Execution record](../evidence/afta-jwt-mapping-claims-2026-11-29.json) |

The unchanged resolver failed **17 of 22 mapping unit cases** and **15 of 30 signed-token HTTP cases**, with zero errors or skips. Eight HTTP cases escaped with unchecked casts; six missing/blank cases returned the old claim-bearing message; the existing missing-user case also failed the new fixed-message expectation. The other fifteen HTTP controls passed. Final verification passed **all 69 cases**: 22 mapping units, 17 account-state units and 30 HTTP cases, with zero failures, errors or skips. Unit decoders are mocked; the HTTP suite uses real RSA signatures and Nimbus verification against H2-backed users. CI selects and requires all three suites; hosted CI success is not claimed.

**Compatibility:** IdPs must send the configured mapping value as a nonblank JSON string. Other JSON types now receive a controlled `401` instead of escaping the authentication path. Missing-account requests retain `401`/`invalid_token`, while their developer message changes to the fixed text above. Clients should use the status/error code for handling. No configuration migration or new identity-normalization rule is introduced.

This is a local mapping-schema and rejection boundary. It does not establish every provider attribute schema, trusted-peer/conflict policy, duplicate-identifier/identity-lifecycle rules, live IdP/JWKS discovery/TLS behavior, or the complete AFTA secure-state failure model. Other parser/decoder diagnostics retain their existing behavior. Rows 46 and 48 retain Partial and Gap; no full requirement is closed.
