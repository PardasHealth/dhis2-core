# FAU_GEN.2.1 — Link events to users

Selected row 3. Partial evidence. Full compliance remains open.

## Obligations and implementation boundary

These project criteria are provisional where normative text or parameters are missing. See [source provenance](../afta-source-provenance.md).

Selected authentication events and audit data carry user identity. Known local OIDC/PAT identity is resolved independently of details. Attempted names remain available when no local OIDC identity is known; token keys and credentials are not serialized. API-token invalid/expired/constraint failures now emit mapped application events with servlet connection details and an already resolved owner name when available; resolver failures clear prior context. Failure events exclude token secrets and do not increment password counters.

## Acceptance and residual risk

Demonstrate attribution for every required event, including failed authentication, jobs and service accounts.

### FAU_GEN.2.1-AC-001 · HIGH · Implemented

Demonstrate attribution for every required event, including failed authentication, jobs and service accounts.

Selected Link events to users control. The remaining acceptance evidence is essential to verify enforcement.

[Recovery attribution](../FAU_VERIFICATION.md#december-19) [Metadata action fields and attribution](../afta-metadata-2026-12-14.md) cover a subset of events.

Local source and test evidence — [executor-storage-2026-12-21](../evidence/afta-executor-storage-2026-12-21.json), [fau-2026-12-19](../evidence/afta-fau-2026-12-19.json), [metadata-2026-12-14](../evidence/afta-metadata-2026-12-14.json)

- **Existing control** — Native UID snapshots, signed identities and DefaultJobSchedulerLoopService.startRun with JobStartAuditListener authenticated executor records.
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — JobStartAuditTest covers separate executor and requester fields. Live scheduler identity binding remains unverified.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm identity bindings for job, automation and external sources.
- **Implementation blocker** — None for implementation.

### FAU_GEN.2.1-AC-002 · HIGH · Implemented

Record emergency access using the current user UID, separate from the system recorder.

Emergency grants must be attributable and distinguish rollback from commit.

[Emergency grant](../afta-emergency-2026-12-14.md)

Local source and test evidence — [emergency-2026-12-14](../evidence/afta-emergency-2026-12-14.json)

- **Existing control** — Emergency grant time, outcome and actor UID separate from recorder
- **Remaining code** — None identified for the selected application path.
- **Missing local tests** — None for grant commit and rollback.
- **Hosted CI** — No verified security workflow run on the delivery SHA. [Access limitation](../ci-2026-12-14.md).
- **External evidence** — Confirm deployment identity mapping for emergency operators.
- **Implementation blocker** — None for implementation.

### FAU_GEN.2.1-AC-003 · HIGH · Implemented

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

- core `dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationLoggerListener.java` — `public void onApplicationEvent(`
- core `dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/AuditManager.java` — `public void send(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/apikey/Dhis2ApiTokenFilter.java` — `private void authenticationFailed(`
- core `dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java` — `public DefaultAuthenticationEventPublisher authenticationEventPublisher(`

### Changes and checks

- [`8dd8a28bf2`](https://github.com/PardasHealth/dhis2-core/commit/8dd8a28bf27272e56db522a640b55ee74113d425) [afta-authentication-audit-records.md](../afta-authentication-audit-records.md)
- [`760ade1f11`](https://github.com/PardasHealth/dhis2-core/commit/760ade1f11d6bc7982f93307f7638e2e50dcfbcd) [afta-token-failure-audit.md](../afta-token-failure-audit.md)
- [`51eb123a81`](https://github.com/PardasHealth/dhis2-core/commit/51eb123a81f5e639b46f5f03231cf84231206795) [afta-mfa-failure-events.md](../afta-mfa-failure-events.md)
- [`0587705fac`](https://github.com/PardasHealth/dhis2-core/commit/0587705facc5706674fb7998a91807f5f290ca27) [afta-emergency-2026-12-14.md](../afta-emergency-2026-12-14.md)
- [`c381393901`](https://github.com/PardasHealth/dhis2-core/commit/c38139390174b771c6bd93be1a0cbc6b34ba2542) [afta-actor-2026-12-14.md](../afta-actor-2026-12-14.md)
- [`cf7b80c7cc`](https://github.com/PardasHealth/dhis2-core/commit/cf7b80c7cccf8524ed601115d96f3e7d72b623b5) [afta-metadata-2026-12-14.md](../afta-metadata-2026-12-14.md)

Historical record; changed sources require rerun. See the [matrix](../afta-requirement-traceability.md) for exact test paths and dated evidence. No current CI pass or PR inferred.
