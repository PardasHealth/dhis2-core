# Session destruction notification records in both required sinks

Updated: **5 December 2026**. Branch: `work`.

**Selected source row: 1 (`FAU_GEN.1.1`). Selected approved event: AE-013. Required sinks: both logs and audit database. Status: Partial evidence.** This observes existing Spring session-destruction notifications. It does not create a new termination operation or establish every expiration path.

## Existing producer and observer

The web initializer already registers `HttpSessionEventPublisher`, and local/Redis session configurations expose its bean. New `SessionDestroyedAuditListener` is registered once through `AuthenticationProviderConfig`, rather than also being component-scanned in the service layer. It accepts `SessionDestroyedEvent` and opts out of async dispatch so available session security contexts can be read before the destruction callback returns.

The observer generates `SECURITY_AUDIT_RECORD <JSON>` and an identical existing-table audit payload under the respective global sink switches. Fields include AE-013, a record UUID, original event time in UTC, SYSTEM actor, `initiatorVerified=false`, `SESSION_DESTROYED_NOTIFICATION` operation, OBSERVED outcome, UNSPECIFIED cause and LOCAL_APPLICATION_EVENT scope.

Anonymous tokens are excluded even when their authenticated flag is true. Native authenticated `UserDetails` UIDs are sorted/deduplicated into `subjectUids`; mapped `DhisOidcUser` implements that interface. Empty/cleared snapshots or opaque principals remain unresolved without name/token fallback. Missing/throwing context access is explicitly unavailable. An associated UID is a historical session snapshot, not proof of an authenticated destruction initiator.

The observer never reads the event's bearer session ID, authentication credentials/details/name, username or OIDC token/claims. It serializes no session, security context or principal object. There is no new hash/key policy or credential-derived correlation value. One record identifies one observed notification; it is not globally exactly-once identification of a physical session.

Database records use API scope, SECURITY type, AE-013 as code, record UUID as UID and collector class as klass, with SYSTEM creator and selected outcome/correlation attributes. Existing `SecurityAuditPersistence` uses `REQUIRES_NEW`. No migration, timeout/session policy, public endpoint or new servlet-listener registration is added. Canonical collection bypasses the business matrix/JMS.

Implementation: [`6f7fefd115`](https://github.com/PardasHealth/dhis2-core/commit/6f7fefd115fdc0b42bef41eac7862f33e1bd44d1).

| Code or check | Evidence |
| --- | --- |
| Existing servlet lifecycle publisher | [DhisWebApiWebAppInitializer](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/servlet/DhisWebApiWebAppInitializer.java) |
| Synchronous observer, safe UID selection and canonical sinks | [SessionDestroyedAuditListener](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/SessionDestroyedAuditListener.java) |
| Web-only bean registration | [AuthenticationProviderConfig](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/config/AuthenticationProviderConfig.java) |
| 15 identity/privacy, sink, async and cleanup/failure controls | [Unit tests](../../../dhis-2/dhis-services/dhis-service-core/src/test/java/org/hisp/dhis/security/SessionDestroyedAuditTest.java) |
| 17 PostgreSQL/file/native-store cases, including two new real servlet-publisher callbacks | [Root integration tests](../../../dhis-2/dhis-test-web-api/src/test/java/org/hisp/dhis/webapi/security/AuthenticationAuditPostgresTest.java) |
| Exact commands and tested source/report/log hashes | [Execution record](../evidence/afta-session-destruction-dual-sink-2026-12-05.json) |

## Verification

**All 32 targeted tests passed, with zero failures, errors or skips.** This is a new observer with controlled tests, not a claimed executable failing-parent baseline.

Unit cases verify native/OIDC UID selection, exclusion of anonymous-token principals, no opaque-principal fallback, deduplication, explicit unavailable contexts, sink flags, INFO suppression, synchronous snapshots and safe diagnostics. A test event throws if the collector reads its session ID; credential/detail/name/token/claim getters are forbidden. A real Spring multicaster with the observer and `SessionRegistryImpl` verifies that a simulated storage failure does not interrupt registry cleanup.

Two added root PostgreSQL cases invoke the existing real `HttpSessionEventPublisher` with `MockHttpSession` and the test servlet context. One carries an authenticated native security context; the other is cleared while the calling thread still has an authenticated principal, preventing accidental thread-identity fallback. The callback removes the registry entry, the mock session is then invalidated, and the canonical row is matched to actual flushed UTF-8 file contents. Bearer session IDs and synthetic credential values are absent from the payload. This is a publisher-callback fixture, not a running container idle-timeout test.

The existing fifteen authentication/restore/Hibernate cases remain passing. Test cleanup also removes session observer audit rows. CI now selects and requires the new unit class alongside the existing root suite; hosted CI success is not claimed.

## Failure and remaining acceptance

A destruction notification describes an irreversible lifecycle action. Audit failure must not stop later security/registry cleanup listeners from observing it. This observer therefore emits fixed diagnostics and contains runtime/configuration/serialization/storage errors instead of propagating private causes through lifecycle dispatch. Unavailable subject data yields an explicitly unresolved record when the sinks remain usable. A failed database write is not both-sink success; no durable outbox, replay, alert transport or crash guarantee is added.

Enable `audit.logger=on` and `audit.database=on`, keep `org.hisp.dhis.security.SessionDestroyedAuditListener` at effective INFO and route its records into the required retained collector. Provision the existing audit schema/permissions. File flush readback is not fsync, process-crash survival or production collection.

Real container idle timers, Redis keyspace/event delivery, all session adapters, administrative expiration requests before destruction, shutdown/crash behavior, duplicate/hierarchical publication, cause attribution and deployment/failure recovery still need acceptance. UNSPECIFIED cause must not be reinterpreted as a verified timeout or logout. Other listeners keep their scheduling policies; observer return alone does not prove all cleanup or remote-client invalidation is complete.

Eleven approved IDs now have some bounded both-sink evidence; this is not eleven fully accepted events. The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) remains the full scope. **`FAU_GEN.1.1` remains Partial evidence.**
