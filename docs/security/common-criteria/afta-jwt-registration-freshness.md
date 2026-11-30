# JWT issuer registration freshness at manager resolution

Updated: **30 November 2026**. Branch: `work`.

| **Selected source rows** | Bounded change | Status |
| --- | --- | --- |
| 48 (`FPT_TDC.1.1`) | Use current registered issuer/audience/mapping rules instead of a permanently cached provider snapshot | Gap |
| 59 (`FTA_TSE.1.1`) | Related stateless bearer provider-admission check; complete session-establishment restrictions remain unagreed | Gap |

The JWT resolver previously checked the provider repository only inside `computeIfAbsent`. Once an issuer had a cached manager, later resolutions could keep accepting it after its registration was removed. Replacing the registration could also leave the old audience, mapping converter and decoder in use. Signed-token HTTP baselines reproduced successful account responses after removal and an audience-changing replacement.

Each manager-cache entry now records the registration object it was built from. Every resolution checks `findByIssuerUri` inside the cache update. A missing registration removes the entry and rejects with `Invalid issuer` before token decoding or local user lookup. The same registration object reuses its existing manager/decoder; a replacement object constructs a new converter and decoder through the existing construction path. Replacement audience and mapping rules apply on the next resolution. Rebuild/discovery errors propagate without returning the old manager; a failed cache computation cannot make the old registration match the replacement on a later resolution.

This retains the repository's first-wins rule for duplicate registration IDs, existing issuer matching, and cache reuse when an unrelated provider is added. Explicit re-registration can admit a still-valid token again under the current rules.

Implementation: [`98ef3b30e6`](https://github.com/PardasHealth/dhis2-core/commit/98ef3b30e602f4756a800f77733e108ce07df76d).

| Code or check | Evidence |
| --- | --- |
| Registration-aware cache entry and per-resolution repository check | [JWT resolver](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/jwt/Dhis2JwtAuthenticationManagerResolver.java) |
| Withdrawal/re-addition, replacement audience/mapping/decoder, unchanged/unrelated providers, first-wins and failed-rebuild no-fallback | [10 registration unit cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/jwt/JwtRegistrationFreshnessTest.java) |
| Existing malformed mapping and local-account admission compatibility | [22 mapping cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/jwt/JwtMappingClaimPolicyTest.java), [17 account cases](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/jwt/JwtAccountStatePolicyTest.java) |
| Real signed tokens rejected after removal/replacement, recovery and existing signature/audience/mapping/account controls | [32 H2 API cases](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/JwtBearerTokenTest.java) |
| Exact source/report hashes, commands and before/after comparisons | [Execution record](../evidence/afta-jwt-registration-freshness-2026-11-30.json) |

The **nine-case unit baseline had five failures** and four passing controls. The **32-case signed-token HTTP baseline had two failures** and thirty passing controls, with zero errors/skips in both executions. The two HTTP failures returned successful account data where current registration policy should have denied admission. Final verification passed **all 81 checks**: ten registration units, 22 mapping units, 17 account units and 32 HTTP cases, with zero failures, errors or skips. The tenth registration unit adds failed-discovery/no-fallback assertions after the baseline. CI selects and requires all four suites; hosted CI success is not claimed.

The unit tests use the real provider repository with mocked JWT decoding/discovery. The HTTP suite verifies real RSA-signed tokens through the bearer filter with H2-backed users and a test-supplied Nimbus decoder. It does not prove live issuer discovery, remote JWKS rotation or TLS behavior.

**Operational boundary:** this applies after an in-memory repository change. The repository is normally populated at startup; this patch adds no automatic `dhis.conf` reload or new configuration-management endpoint. Tests change registrations sequentially between requests and do not establish safe concurrent mutation of the repository or cross-node synchronization. Each normal bearer request resolves a manager again; custom integrations that retain a previously returned manager keep that snapshot. In-flight requests, existing sessions and held manager references are not revoked. Decoder construction and its failure behavior retain their existing policy; production latency/reload-volume limits are unmeasured. Complete trusted-peer/schema rules and selected user/time/location/provider session acceptance remain open. Both rows retain Gap; no full requirement is closed.

## Follow-up verification

The [JWT failure-diagnostic follow-up](afta-jwt-failure-diagnostics.md) reruns all ten registration unit cases and expands the HTTP suite to 38 cases within a 100-test execution. Its [dated record](../evidence/afta-jwt-failure-diagnostics-2026-11-30.json) contains those current source/report hashes. The original 81-test execution above remains historical.
