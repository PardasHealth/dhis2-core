# FAU_GEN.1.2 — Audit record fields

Selected row 2. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Audit repository and authentication listener expose event/identity/time information on selected paths. Failure records retain available addresses; identity/exception/address values preserve Unicode and escape line/field controls. API-token invalid/expired/constraint failures now emit mapped application events with servlet connection details and an already resolved owner name when available; resolver failures clear prior context. Failure events exclude token secrets and do not increment password counters. HTTP-request authentication details for password/MFA and Basic now retain the servlet-resolved address rather than raw forwarding headers; explicit session/detail values still depend on a trusted source. The replacement password/MFA success token now retains request address/session context in copied factor details with the submitted OTP cleared. Audit consumers now require a non-null event type and reject numeric enum inputs, preventing ordinal-to-event/scope coercion before audit sinks. Valid named enum values remain compatible; full event schema and peer policy remain open.

## Acceptance and residual risk

Map each required date/time, type, subject and outcome field; test success/failure, background and administrative events.

### FAU_GEN.1.2-AC-001 · HIGH · Implemented

Map each required date/time, type, subject and outcome field; test success/failure, background and administrative events.

Selected Audit record fields control. The remaining acceptance evidence is essential to verify enforcement.

[Recovery attribution](../FAU_VERIFICATION.md#december-19) [Metadata action fields and attribution](../afta-metadata-2026-12-14.md) cover a subset of events.

Local source and test evidence — [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [incidents-2026-12-21](../evidence/afta-incidents-2026-12-21.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — InfrastructureAudit.failureRecord adds structured UTC incident fields to the existing event mappings.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for selected recovery and denial fields.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm selected event-specific subject fields.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.2-AC-002 · HIGH · Implemented

Record emergency access type, time and enclosing outcome.

Emergency grants must be attributable and distinguish rollback from commit.

[Emergency grant](../afta-emergency-2026-12-14.md)

Local source and test evidence — [emergency-2026-12-14](../evidence/afta-emergency-2026-12-14.json)

- **Existing control** — Emergency grant time, outcome and actor UID separate from recorder
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for grant commit and rollback.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployment identity mapping for emergency operators.
- **Implementation blocker** — None for implementation.

### FAU_GEN.1.2-AC-003 · HIGH · Implemented

Reject non-text JMS actor values before collection and preserve text usernames.

Numeric or Boolean coercion can assign a false identity.

[Actor validation](../afta-actor-2026-12-14.md)

Local source and test evidence — [actor-2026-12-14](../evidence/afta-actor-2026-12-14.json)

- **Existing control** — Typed JMS actor deserialization preserves numeric-looking usernames
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for text and non-text deserialization.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Verify broker trust, replay and dead-letter policy.
- **Implementation blocker** — None for implementation.

## Source and verification

The following references are candidates or boundaries until verified. Unlinked methods, tests, configuration and deployment evidence remain open.

- core `dhis-2/dhis-support/dhis-support-audit/src/main/java/org/hisp/dhis/audit/JdbcAuditRepository.java` — `public List<Audit> query(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationLoggerListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java` — `private void authenticationFailed(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public DefaultAuthenticationEventPublisher authenticationEventPublisher(`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/ForwardedIpAwareWebAuthenticationDetails.java` — `public ForwardedIpAwareWebAuthenticationDetails(HttpServletRequest request)`
- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/spring2fa/TwoFactorAuthenticationProvider.java` — `Object completedDetails = result.getDetails();`
- core `dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/AbstractAuditConsumer.java` — `protected void _consume(`

### Changes and checks

- [`8dd8a28bf2`](https://github.com/PardasHealth/dhis2-core/commit/8dd8a28bf27272e56db522a640b55ee74113d425) [afta-authentication-audit-records.md](../afta-authentication-audit-records.md)
- [`760ade1f11`](https://github.com/PardasHealth/dhis2-core/commit/760ade1f11d6bc7982f93307f7638e2e50dcfbcd) [afta-token-failure-audit.md](../afta-token-failure-audit.md)
- [`5d426cda14`](https://github.com/PardasHealth/dhis2-core/commit/5d426cda14764fdda0c6eab833699c7cbef0772d) [afta-authentication-address-source.md](../afta-authentication-address-source.md)
- [`51eb123a81`](https://github.com/PardasHealth/dhis2-core/commit/51eb123a81f5e639b46f5f03231cf84231206795) [afta-mfa-failure-events.md](../afta-mfa-failure-events.md)
- [`1114c5c925`](https://github.com/PardasHealth/dhis2-core/commit/1114c5c925156520e83acad1b0697a4d445cddf0) [afta-login-success-context.md](../afta-login-success-context.md)
- [`b80da28532`](https://github.com/PardasHealth/dhis2-core/commit/b80da28532223c385729f1886f802cf5e9bc3365) [afta-audit-event-type.md](../afta-audit-event-type.md)
- [`0587705fac`](https://github.com/PardasHealth/dhis2-core/commit/0587705facc5706674fb7998a91807f5f290ca27) [afta-emergency-2026-12-14.md](../afta-emergency-2026-12-14.md)
- [`c381393901`](https://github.com/PardasHealth/dhis2-core/commit/c38139390174b771c6bd93be1a0cbc6b34ba2542) [afta-actor-2026-12-14.md](../afta-actor-2026-12-14.md)
- [`cf7b80c7cc`](https://github.com/PardasHealth/dhis2-core/commit/cf7b80c7cccf8524ed601115d96f3e7d72b623b5) [afta-metadata-2026-12-14.md](../afta-metadata-2026-12-14.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
