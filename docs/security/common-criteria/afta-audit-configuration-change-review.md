# AE-003 audit configuration changes: source and acceptance boundaries

Reviewed: **9 December 2026**. Branch: `work`. Snapshot: `d4773c34fe42187fe18c0d5aa5828aa9a862b212`.

**Selected source row: 1 (`FAU_GEN.1.1`). Approved event: AE-003. Required sinks: both logs and the audit database.** The [approved 62-event list](afta-fau-gen-1-1-approved-events.md) supplies the project event selection. This source review adds no implementation, executed modification event, bounded event ID or progress-count increase. FAU_GEN.1.1 remains **Partial evidence**; AE-003 both-sink acceptance remains open.

## Observed configuration boundaries

| Boundary | Source observation | Acceptance consequence |
| --- | --- | --- |
| File/environment load | DefaultDhisConfigurationProvider.init loads dhis.conf, substitutes environment variables and caches Properties. The reviewed provider interface has no dedicated actor-attributed audit-setting mutation operation. | Loading a value or comparing startup snapshots does not establish a modification event, its operator or its outcome. File/orchestrator/environment changes need their actual deployment change source and collection evidence. No actor is inferred from the application process owner. |
| Mutable in-process properties | getProperties returns the backing Properties object. ReadOnlyDataSourceManager uses it to set ACTIVE_READ_REPLICAS during initialization. The reviewed mutation is not an audit-setting change. | Do not describe the provider as immutable or classify every internal property update as AE-003. Replacing the returned object with an immutable map could break this existing writer. Direct setters, entry/value views, removal, clear, compute and replacement paths need separate assessment if mutation observation is added. No authorized production audit-setting writer was established in the reviewed paths. |
| Business audit selection | AuditMatrix stores configure() output at construction; consumers cache audit.logger/audit.database booleans in constructors. HibernateListenerConfigurer registers the read listener only when the initialized matrix enables READ. | Updating the properties object alone does not demonstrate a changed effective matrix, consumer routing or read-listener registration. Requested, loaded and effective settings must be distinguished. A generic mutable-properties hook cannot claim a successfully applied audit-policy change. |
| Canonical security collection | AuthenticationAuditListener and AccessDeniedAuditListener read global sink switches when handling an event. They bypass the business matrix. | An in-memory change can affect these collectors differently from cached business consumers. Test both producer families. Changes disabling a sink need an explicit ordering/recovery design; writing a record through the already-disabled sink is not proof of collection. |
| Stored-record integrity | AuditIntegrityConfig constructs the guard from enabled/key properties when the bean is created. The key is marked confidential. | Replacing a property is not evidence that the active guard changed or that key rotation completed. Record only an allowlisted change classification; never store the key, whole configuration, environment values or a key fingerprint as audit evidence. Rotation and historical-record verification require their own migration/recovery evidence. |
| Log routing | Log4JLogConfigInitializer configures appenders and logging.level.* overrides from loaded properties. | Sink switches alone do not prove a record is retained or exported. Effective level, appender, file permissions, remote collector and retention changes need their own producer/collection evidence. Framework/JMX/custom reconfiguration is outside this reviewed provider mutation boundary. |

## Next implementation and execution checks

Identify the actual authorized change boundary before choosing a producer. Where the application observes only startup/load state, record it as such; do not relabel it as an actor-attributed modification. For deployment-managed changes, correlate the platform change record and effective application configuration using safe identifiers, actual actor provenance and verified ordering. A restart record alone does not establish who changed configuration.

For an applicable in-process writer, stage only allowlisted key names or fixed change categories, a native caller UID when actually available, a correlation ID and explicit requested/applied/failed or unresolved semantics. Do not copy raw values, property maps, secret aliases, file contents, filesystem paths, request objects or arbitrary exception messages into canonical records. Internal initialization and no-op assignments must not be reported as user policy changes. Do not create a new public configuration endpoint merely to make a producer easy to instrument.

Execute real changes against both collection sinks and independently verify the effective component state. Cover enabling/disabling each sink, business scope/type selection, READ listener initialization, integrity enablement/key rotation, logging level/routing, invalid changes, no-ops, initialization, restart, concurrent mutations, multiple contexts and rejected writes. Prove what remains collected when a requested change disables or breaks a sink. Failed publication/storage must remain explicitly unconfirmed; a local diagnostic is not both-sink acceptance.

These are **planned acceptance checks, not executed results**. Broader external configuration management, attribution, durable failure recovery, deployment collection and all 62 event selections remain open. No policy change, hot-reload feature, immutable-provider change or new producer is introduced by this review.

## Reviewed fingerprints

These bind source observations to the snapshot; they are not test report hashes.

| Source | SHA-256 |
| --- | --- |
| [Provider interface](../../../dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/DhisConfigurationProvider.java) | `1d7c539bb5393d6f46a8e00c6a9b81e44adecc632684263bb6a829eef01eccf8` |
| [File/environment load and mutable backing properties](../../../dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/DefaultDhisConfigurationProvider.java) | `f35f17758e9edf8bf69db3a77f5ad05019f09deecfba0e5bbc3e9f1b25335ec9` |
| [Audit sink/matrix/integrity keys](../../../dhis-2/dhis-support/dhis-support-external/src/main/java/org/hisp/dhis/external/conf/ConfigurationKey.java) | `0eacf40db61c6a68ac7e9ece5332b719ab38a210e77cf38fe05978735f7961c3` |
| [Existing internal property writer](../../../dhis-2/dhis-support/dhis-support-hibernate/src/main/java/org/hisp/dhis/datasource/ReadOnlyDataSourceManager.java) | `ac4f756e51af5e85ba06b27029af8cbaf03b5f509206bbc435d95f4ab1b75eb3` |
| [Matrix selection construction](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrixConfigurer.java) | `831cc074b9ce2a803da8cd01d73b59d27e476afc61ba6b15b2bcfee35a279eaa` |
| [Cached matrix](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/configuration/AuditMatrix.java) | `5d72e2b9b1312d13bd5f4b180761054f6418aa133eed73e6f3bf9d2ed0c0d82b` |
| [Read listener registration](../../../dhis-2/dhis-support/dhis-support-artemis/src/main/java/org/hisp/dhis/artemis/audit/listener/HibernateListenerConfigurer.java) | `ba7ac14359a3b408f9fc7c50d1028c43b4cd9fc04887a79bf46d2c02ba662a68` |
| [Canonical authentication sink decisions](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/security/AuthenticationAuditListener.java) | `b77540be39e327f27f24fa102b88007cc68f61cd2ec0550279161beaa1367f59` |
| [Canonical web denial sink decisions](../../../dhis-2/dhis-web-api/src/main/java/org/hisp/dhis/webapi/security/AccessDeniedAuditListener.java) | `b925aa111ed42278018a4a78aa0660a6d6d4220f8c6c8bb08902086c8951ac36` |
| [Integrity guard construction](../../../dhis-2/dhis-services/dhis-service-core/src/main/java/org/hisp/dhis/config/AuditIntegrityConfig.java) | `45d6a5bcba4c7c8890ecef5c3e6b8b3889af2617d163e4253a1a6919eeb1cd5c` |
| [Appender and logging-level initialization](../../../dhis-2/dhis-support/dhis-support-system/src/main/java/org/hisp/dhis/system/log/Log4JLogConfigInitializer.java) | `2aba66e64e300169f59813d5826bfa3ea1b227536f09440098bdbb85e272227a` |
| [Api consumer constructor settings](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/consumers/ApiAuditConsumer.java) | `89b80b030fa7a76227ae5dfe6cdbdaf586eceb0d3d33f4075f7fb1cc47482fc3` |
| [Metadata consumer constructor settings](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/consumers/MetadataAuditConsumer.java) | `88f9a67cd6b01be1e671a6f91f414d45e20daeb7cadd2ace8bdd3d3d102f7497` |
| [Aggregate consumer constructor settings](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/consumers/AggregateAuditConsumer.java) | `b9797af35271f2e1588be8944b25d3b0d18dedcec907ec96ce761e021d73eaf2` |
| [Tracker consumer constructor settings](../../../dhis-2/dhis-services/dhis-service-audit-consumer/src/main/java/org/hisp/dhis/audit/consumers/TrackerAuditConsumer.java) | `38e7bbb0b28a062aeafbb168bb7629cb6539e9d6eecea5eb700eff62ab4cf084` |
