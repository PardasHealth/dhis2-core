/*
 * Copyright (c) 2004-2022, University of Oslo
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 * list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 * this list of conditions and the following disclaimer in the documentation
 * and/or other materials provided with the distribution.
 *
 * 3. Neither the name of the copyright holder nor the names of its contributors 
 * may be used to endorse or promote products derived from this software without
 * specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package org.hisp.dhis.audit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import javax.sql.DataSource;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.AuditLogRecordListener;
import org.hisp.dhis.security.InfrastructureAudit;
import org.hisp.dhis.security.MetadataChangeAudit;
import org.hisp.dhis.security.OperationalAudit;
import org.hisp.dhis.datavalue.AggregateDataAudit;
import org.hisp.dhis.tracker.audit.TrackerAccessAudit;
import org.hisp.dhis.security.SecurityAuditPersistence;
import org.hisp.dhis.common.IdentifiableObject;
import org.hibernate.persister.entity.EntityPersister;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.event.spi.PostDeleteEvent;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.mockito.Mockito.doReturn;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@Tag("integration")
class AuditLogManagementPostgresTest {
  private static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>(
              DockerImageName.parse(
                      "postgres:16-alpine@sha256:81e77a4833487b8132fe4b00bedd39dc3f74b8641e387f19312a48f7de218c2e")
                  .asCompatibleSubstituteFor("postgres"))
          .withDatabaseName("audit_management_fixture")
          .withUsername("isolated_test")
          .withPassword("isolated-test-only")
          .withTmpFs(Map.of("/var/lib/postgresql/data", "rw,size=512m"));
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private DataSource source;
  private JdbcTemplate jdbc;
  private JdbcAuditRepository repository;
  private JdbcAuditRepository observer;
  private AnnotationConfigApplicationContext context;
  @TempDir private Path logDirectory;
  private FileAppender logFileAppender;
  private Path logFile;
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @EnableTransactionManagement
  static class Transactions {
    @Bean
    PlatformTransactionManager transactionManager(DataSource source) {
      return new DataSourceTransactionManager(source);
    }
  }

  @BeforeAll
  static void startDatabase() {
    POSTGRES.start();
  }

  @AfterAll
  static void stopDatabase() {
    POSTGRES.stop();
  }

  @BeforeEach
  void setup(TestInfo test) throws Exception {
    source =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = new JdbcTemplate(source);
    jdbc.execute("DROP TABLE IF EXISTS audit CASCADE");
    jdbc.execute(
        new ClassPathResource("org/hisp/dhis/db/migration/2.34/V2_34_8__Create_Audit_Table.sql")
            .getContentAsString(StandardCharsets.UTF_8));
    repository = new JdbcAuditRepository(jdbc, mapper);
    Class<?> producer = AuditLogRecordListener.class;
    if (test.getTags().contains("relay")) producer = InfrastructureAudit.class;
    if (test.getTags().contains("metadata")) producer = MetadataChangeAudit.class;
    if (test.getTags().contains("operations")) producer = OperationalAudit.class;
    if (test.getTags().contains("transfer")) producer = AggregateDataAudit.class;
    if (test.getTags().contains("patient")) producer = TrackerAccessAudit.class;
    logger = (Logger) LogManager.getLogger(producer);
    var configuration = logger.getContext().getConfiguration();
    original = configuration.getLoggers().get(logger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(logger.getName(), Level.INFO, false);
    capture.start();
    isolated.addAppender(capture, null, null);
    logFile = logDirectory.resolve("security-audit.log");
    logFileAppender =
        FileAppender.newBuilder()
            .setName("afta-persisted-log")
            .setFileName(logFile.toString())
            .setAppend(false)
            .setImmediateFlush(true)
            .setConfiguration(configuration)
            .setLayout(
                PatternLayout.newBuilder()
                    .withPattern("%m%n")
                    .withCharset(StandardCharsets.UTF_8)
                    .build())
            .build();
    logFileAppender.start();
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(logger.getName(), isolated);
    logger.getContext().updateLoggers();
    context = context(true);
    context.refresh();
  }

  @AfterEach
  void restore() {
    org.springframework.security.core.context.SecurityContextHolder.clearContext();
    context.close();
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
    if (logFileAppender != null) logFileAppender.stop();
  }

  // FAU_GEN.1.1-AC-003, FAU_GEN.1.1-AC-059, FAU_GEN.1.1-AC-061.
  // FAU_STG.3.1-AC-001, FAU_STG.4.1-AC-001.
  private Properties relayConfig() throws Exception {
    for (String dir : List.of("pending", "buffered", "done", "logged", "held", "retry", "rejected", "ignored"))
      Files.createDirectory(logDirectory.resolve(dir));
    Properties p = new Properties();
    p.setProperty("directory", logDirectory.toString());
    p.setProperty("capacityBytes", "100000000");
    for (String code : List.of("003", "059", "061")) {
      String prefix = "source.agent" + code + ".";
      p.setProperty(prefix + "key", code.substring(1).repeat(32));
      p.setProperty(prefix + "event", "AE-" + code);
      p.setProperty(prefix + "service", "agent" + code);
      p.setProperty(prefix + "host", "host1");
      p.setProperty(prefix + "target", "db1");
      if (!code.equals("061")) p.setProperty(prefix + "actor", "operator1");
    }
    return p;
  }

  private InfrastructureAudit relay() {
    return new InfrastructureAudit(context.getBean(AuditService.class), jdbc, mapper,
        context.getBean(PlatformTransactionManager.class));
  }

  private Path submit(String code, String details) throws Exception {
    var id = java.util.UUID.randomUUID();
    String message = "v1|agent" + code + "|" + id + "|" + java.util.UUID.randomUUID() + "|"
        + System.currentTimeMillis() + "|" + details;
    var mac = javax.crypto.Mac.getInstance("HmacSHA256");
    mac.init(new javax.crypto.spec.SecretKeySpec(
        java.util.HexFormat.of().parseHex(code.substring(1).repeat(32)), "HmacSHA256"));
    String signature = java.util.HexFormat.of().formatHex(
        mac.doFinal(message.getBytes(StandardCharsets.UTF_8)));
    return Files.writeString(logDirectory.resolve("pending/" + id + ".event"), message + "|" + signature);
  }

  @Tag("relay")
  @Test
  void preservesObservedIdentityAndSelectionAcrossRetries() throws Exception {
    var p = relayConfig();
    p.setProperty("capacityBytes", "1");
    p.setProperty("source.agent061.loginUid", "1001");
    p.setProperty("source.agent061.effectiveUid", "0");
    var restore = submit("059", "RESTORE|STARTED|NONE|-|-");
    submit("061", "CORRECTION|COMPLETED|NONE|0|1000");
    relay().drain(p);
    p.setProperty("capacityBytes", "100000000");
    p.setProperty("clockMinimumMillis", "2000");
    p.setProperty("source.agent059.actor", "replacement");
    relay().drain(p);
    var held = logDirectory.resolve("held").resolve(restore.getFileName());
    assertTrue(Files.exists(held));
    assertTrue(Files.readString(logFile).contains("reason=RECEIPT_MISMATCH"));
    assertEquals(2, repository.count(AuditQuery.builder().build()));
    p.setProperty("source.agent059.actor", "operator1");
    Files.move(held, restore);
    relay().drain(p);
    var lines = Files.readAllLines(logFile);
    assertEquals(3, lines.stream().filter(line -> line.startsWith("SECURITY_AUDIT_RECORD")).count());
    var rows = repository.query(AuditQuery.builder().build());
    assertEquals(3, rows.size());
    for (var row : rows) {
      assertTrue(lines.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      assertFalse(row.getData().contains("replacement"));
      if (row.getCode().equals("AE-061")) {
        var fields = mapper.readTree(row.getData());
        assertEquals("1001", fields.get("loginUid").asText());
        assertEquals("0", fields.get("effectiveUid").asText());
      }
    }
  }

  @Tag("relay")
  @Test
  void legacyReceiptRequiresOriginalLogForRecovery() throws Exception {
    var p = relayConfig();
    p.setProperty("capacityBytes", "1");
    var event = submit("059", "BACKUP|COMPLETED|NONE|-|-");
    relay().drain(p);
    String prefix = "SECURITY_AUDIT_RECORD ";
    String payload = Files.readAllLines(logFile).stream().filter(line -> line.startsWith(prefix) && line.contains("AE-059"))
        .findFirst().orElseThrow().substring(prefix.length());
    String timestamp = mapper.readTree(payload).get("observedAt").asText();
    Path receipt = logDirectory.resolve("logged").resolve(event.getFileName());
    Files.writeString(receipt, timestamp);
    p.setProperty("capacityBytes", "100000000");
    relay().drain(p);
    assertEquals(0, repository.count(AuditQuery.builder().code(Set.of("AE-059")).build()));
    assertEquals(timestamp, Files.readString(receipt));
    var hash = java.security.MessageDigest.getInstance("SHA-256")
        .digest(payload.getBytes(StandardCharsets.UTF_8));
    Files.writeString(receipt, timestamp + " " + java.util.HexFormat.of().formatHex(hash));
    Files.move(logDirectory.resolve("held").resolve(event.getFileName()), event);
    relay().drain(p);
    var rows = repository.query(AuditQuery.builder().code(Set.of("AE-059")).build());
    assertEquals(1, rows.size());
    assertEquals(payload, rows.get(0).getData());
    assertEquals(1, Files.readAllLines(logFile).stream().filter(line -> line.startsWith(prefix) && line.contains("AE-059")).count());
  }

  @Tag("relay")
  @Test
  void reconcilesIndependentRestoreEvidenceWithoutDuplicateRows() throws Exception {
    var p = relayConfig();
    var collector = relay();
    var event = submit("059", "RESTORE|STARTED|NONE|-|-");
    collector.drain(p);
    var original = repository.query(AuditQuery.builder().build()).get(0).getData();
    Path done = logDirectory.resolve("done").resolve(event.getFileName());
    Path buffered = logDirectory.resolve("buffered").resolve(event.getFileName());
    Files.move(done, buffered);
    collector.drain(p);
    assertEquals(1, repository.count(AuditQuery.builder().build()));
    jdbc.execute("TRUNCATE TABLE audit");
    assertTrue(Files.exists(done));
    assertTrue(Files.readString(logFile).contains(original));
    Files.move(done, buffered);
    relay().drain(p);
    var restored = repository.query(AuditQuery.builder().build());
    assertEquals(1, restored.size());
    assertEquals(original, restored.get(0).getData());
    assertEquals(1, capture.messages.stream().filter(x -> x.startsWith("SECURITY_AUDIT_RECORD")).count());
  }

  @Tag("relay")
  @Test
  void configurationStagesUseAuthenticatedUidOrExplicitUnknown() throws Exception {
    var collector = relay();
    var correlation = java.util.UUID.randomUUID();
    actor();
    for (var stage : InfrastructureAudit.Stage.values()) {
      collector.recordConfiguration(InfrastructureAudit.Change.SELECTION, stage, correlation);
    }
    org.springframework.security.core.context.SecurityContextHolder.clearContext();
    collector.recordConfiguration(InfrastructureAudit.Change.STORAGE,
        InfrastructureAudit.Stage.EFFECTIVE, correlation);
    var rows = repository.query(AuditQuery.builder().code(Set.of("AE-003")).build());
    assertEquals(5, rows.size());
    var lines = Files.readAllLines(logFile);
    for (var row : rows) {
      var data = mapper.readTree(row.getData());
      assertEquals(correlation.toString(), data.path("correlationId").asText());
      assertEquals(data.path("operation").asText().equals("STORAGE") ? "UNKNOWN" : "Reader12345",
          row.getCreatedBy());
      assertTrue(lines.contains("SECURITY_AUDIT_RECORD " + row.getData()));
    }
    jdbc.execute("ALTER TABLE audit ADD CONSTRAINT reject_new CHECK (false) NOT VALID");
    assertThrows(IllegalStateException.class,
        () -> collector.recordConfiguration(InfrastructureAudit.Change.STORAGE,
            InfrastructureAudit.Stage.REQUESTED, correlation));
  }

  @Tag("relay")
  @Test
  @org.junit.jupiter.api.parallel.ResourceLock("java.lang.System.properties")
  void detectsEffectivePolicyReloadWithoutAttributingPollThread() throws Exception {
    var config = relayConfig();
    var settings = logDirectory.resolve("relay.properties");
    String previous = System.getProperty("dhis.audit.relay");
    try {
      System.setProperty("dhis.audit.relay", settings.toString());
      var collector = relay();
      actor();
      try (var out = Files.newOutputStream(settings)) { config.store(out, null); }
      collector.poll();
      assertEquals(0, repository.count(AuditQuery.builder().build()));
      config.setProperty("warning", "70");
      config.setProperty("fullResponse", "STOP");
      config.setProperty("clockMinimumMillis", "2000");
      config.setProperty("capacityBytes", "200000000");
      try (var out = Files.newOutputStream(settings)) { config.store(out, null); }
      collector.poll();
      collector.poll();
      var expected = new java.util.HashSet<>(Set.of("THRESHOLDS", "STORAGE", "FAILURE_POLICY", "SELECTION"));
      var correlations = new java.util.HashSet<String>();
      var lines = Files.readAllLines(logFile);
      for (var row : repository.query(AuditQuery.builder().build())) {
        assertEquals("AE-003", row.getCode());
        assertEquals("UNKNOWN", row.getCreatedBy());
        var fields = mapper.readTree(row.getData());
        assertEquals("EFFECTIVE", fields.get("outcome").asText());
        assertTrue(expected.remove(fields.get("operation").asText()));
        correlations.add(fields.get("correlationId").asText());
        assertTrue(lines.contains("SECURITY_AUDIT_RECORD " + row.getData()));
        assertFalse(row.getData().contains(config.getProperty("source.agent059.key")));
      }
      assertTrue(expected.isEmpty());
      assertEquals(1, correlations.size());
    } finally {
      if (previous == null) System.clearProperty("dhis.audit.relay");
      else System.setProperty("dhis.audit.relay", previous);
    }
  }

  @Tag("relay")
  @Test
  void reportsCapacityTransitionsUsingConfiguredQuota() throws Exception {
    var p = relayConfig();
    seed();
    long size = jdbc.queryForObject("select pg_total_relation_size('audit')", Long.class);
    var collector = relay();
    p.setProperty("capacityBytes", String.valueOf(size * 100 / 80));
    collector.drain(p);
    collector.drain(p);
    assertEquals(1, capture.messages.stream().filter(x -> x.contains("severity=WARNING")).count());
    p.setProperty("capacityBytes", String.valueOf(size * 100 / 95));
    collector.drain(p);
    assertTrue(Files.readString(logFile).contains("reason=CRITICAL"));
    p.setProperty("capacityBytes", String.valueOf(size));
    collector.drain(p);
    assertTrue(Files.readString(logFile).contains("reason=FULL"));
    p.setProperty("capacityBytes", String.valueOf(size * 2));
    p.setProperty("warning", "50");
    p.setProperty("critical", "75");
    collector.drain(p);
    assertEquals(2, capture.messages.stream().filter(x -> x.contains("severity=WARNING")).count());
    p.setProperty("warning", "90");
    collector.drain(p);
    assertTrue(Files.readString(logFile).contains("reason=UNKNOWN"));
    assertEquals(1, repository.count(seedQuery()));
  }

  @Tag("relay")
  @Test
  void authenticatesSourcesAndPairsSafeRecords() throws Exception {
    var p = relayConfig();
    var collector = relay();
    for (String stage : List.of("REQUESTED", "PERSISTED", "EFFECTIVE"))
      submit("003", "THRESHOLDS|" + stage + "|NONE|-|-");
    submit("003", "DESTINATION|FAILED|DENIED|-|-");
    for (String action : List.of("BACKUP", "RESTORE")) {
      submit("059", action + "|STARTED|NONE|-|-");
      submit("059", action + "|COMPLETED|NONE|-|-");
      submit("059", action + "|FAILED|IO|-|-");
    }
    submit("061", "CORRECTION|COMPLETED|NONE|5000|4000");
    submit("061", "MANUAL|COMPLETED|NONE|5000|6000");
    submit("061", "SYNC_CONFIG|COMPLETED|NONE|-|-");
    submit("061", "SYNC_FAILURE|FAILED|TIMEOUT|-|-");
    submit("061", "DENIED|FAILED|DENIED|-|-");
    var routine = submit("061", "CORRECTION|COMPLETED|NONE|5000|5999");
    collector.drain(p);
    assertFalse(Files.exists(routine));
    var lines = Files.readAllLines(logFile);
    var rows = repository.query(AuditQuery.builder().build());
    assertEquals(15, rows.size());
    for (Audit row : rows) {
      assertTrue(lines.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      var data = mapper.readTree(row.getData());
      assertEquals(row.getUid(), data.path("recordId").asText());
      assertEquals(row.getCode().equals("AE-061") ? "UNKNOWN" : "operator1", row.getCreatedBy());
      assertEquals("agent" + row.getCode().substring(3), data.path("service").asText());
      if (data.path("operation").asText().equals("CORRECTION"))
        assertEquals(1000, data.path("adjustmentMillis").asLong());
    }
  }

  @Tag("relay")
  @Test
  void failedClockCorrectionsAreNeverRoutine() throws Exception {
    var settings = relayConfig();
    settings.setProperty("clockMinimumMillis", "2000");
    submit("061", "CORRECTION|FAILED|TIMEOUT|5000|5000");
    submit("061", "CORRECTION|COMPLETED|NONE|5000|6999");
    submit("061", "CORRECTION|COMPLETED|NONE|5000|3000");
    submit("061", "MANUAL|COMPLETED|NONE|-1|0");
    submit("061", "MANUAL|COMPLETED|NONE|0|253402300800000");
    relay().drain(settings);
    var expected = new java.util.HashSet<>(Set.of("FAILED/TIMEOUT/0", "COMPLETED/NONE/2000"));
    var lines = Files.readAllLines(logFile);
    for (var row : repository.query(AuditQuery.builder().build())) {
      assertEquals("AE-061", row.getCode());
      assertTrue(lines.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      var data = mapper.readTree(row.getData());
      assertTrue(expected.remove(data.get("outcome").asText() + "/"
          + data.get("failureCategory").asText() + "/" + data.get("adjustmentMillis").asText()));
    }
    assertTrue(expected.isEmpty());
    try (var rejected = Files.list(logDirectory.resolve("rejected"));
        var ignored = Files.list(logDirectory.resolve("ignored"))) {
      assertEquals(2, rejected.count());
      assertEquals(1, ignored.count());
    }
  }

  @Tag("relay")
  @Test
  void rejectsTamperingWrongSourceUnsafeFieldsAndReplay() throws Exception {
    var p = relayConfig();
    var collector = relay();
    var good = submit("059", "BACKUP|COMPLETED|NONE|-|-");
    String copy = Files.readString(good);
    var invalid = submit("059", "BACKUP|STARTED|NONE|-|-");
    Files.writeString(invalid, Files.readString(invalid).replace("BACKUP", "RESTORE"));
    submit("003", "BACKUP|STARTED|NONE|-|-");
    submit("003", "STORAGE|FAILED|sensitive-value|-|-");
    submit("061", "MANUAL|FAILED|IO|-|-|admin");
    collector.drain(p);
    Files.writeString(good, copy);
    collector.drain(p);
    collector.drain(p);
    assertEquals(1, repository.count(AuditQuery.builder().code(Set.of("AE-059")).build()));
    var policy = repository.query(AuditQuery.builder().code(Set.of("AE-062")).build());
    assertEquals(2, policy.size());
    var causes = new java.util.HashSet<>(Set.of("SOURCE_DENIED", "REPLAY"));
    for (var row : policy) {
      var data = mapper.readTree(row.getData());
      assertEquals("UNKNOWN", row.getCreatedBy());
      assertEquals("DENIED", data.get("outcome").asText());
      assertTrue(causes.remove(data.get("failureCategory").asText()));
      assertTrue(Files.readAllLines(logFile).contains("SECURITY_AUDIT_RECORD " + row.getData()));
    }
    assertEquals(3, capture.messages.stream().filter(x -> x.startsWith("SECURITY_AUDIT_RECORD")).count());
    assertFalse(Files.readString(logFile).contains("sensitive-value"));
    try (var rejected = Files.list(logDirectory.resolve("rejected"))) {
      assertEquals(5, rejected.count());
    }
  }

  @Tag("relay")
  @Test
  void processingFailuresSurviveRestartWithoutRecursiveCollection() throws Exception {
    var p = relayConfig();
    var collector = relay();
    collector.drain(p);
    for (var cause : AuditFailureReporter.Cause.values()) {
      collector.report(cause);
      collector.report(cause);
    }
    assertEquals(0, repository.count(AuditQuery.builder().build()));
    relay().drain(p);
    relay().drain(p);
    assertEquals(3, repository.count(AuditQuery.builder().build()));
    for (var cause : AuditFailureReporter.Cause.values()) assertIncident(cause.name());
  }

  @Tag("relay")
  @Test
  void synchronousSecurityWritesRespectStopAndBufferAcrossRestart() throws Exception {
    // FAU_STG.4.1-AC-001
    var p = relayConfig();
    var collector = relay();
    var writer = new SecurityAuditPersistence(context.getBean(AuditService.class),
        context.getBean(PlatformTransactionManager.class), java.util.Optional.of(collector));
    seed();
    p.setProperty("capacityBytes", "1");
    p.setProperty("fullResponse", "STOP");
    collector.drain(p);
    var audit = Audit.builder().auditType(AuditType.SECURITY).auditScope(AuditScope.API)
        .createdAt(java.time.LocalDateTime.now()).createdBy("SYSTEM").klass("fixture")
        .uid(java.util.UUID.randomUUID().toString()).code("AE-056").data("{}").build();
    assertThrows(IllegalStateException.class, () -> writer.persist(audit));
    p.setProperty("fullResponse", "BUFFER");
    collector.drain(p);
    writer.persist(audit);
    var query = AuditQuery.builder().code(Set.of("AE-056")).build();
    assertEquals(0, repository.count(query));
    assertEquals(1, repository.count(seedQuery()));
    p.setProperty("capacityBytes", "100000000");
    relay().drain(p);
    relay().drain(p);
    assertEquals(1, repository.count(query));
    assertEquals(audit.getUid(), repository.query(query).get(0).getUid());
    collector.drain(p);
    var unavailable = mock(PlatformTransactionManager.class);
    when(unavailable.getTransaction(any())).thenThrow(
        new org.springframework.transaction.CannotCreateTransactionException("offline"));
    var offline = new SecurityAuditPersistence(context.getBean(AuditService.class),
        unavailable, java.util.Optional.of(collector));
    audit.setUid(java.util.UUID.randomUUID().toString());
    offline.persist(audit);
    assertEquals(1, repository.count(query));
    relay().drain(p);
    assertEquals(2, repository.count(query));
    assertEquals(1, repository.count(seedQuery()));
  }

  @Tag("relay")
  @Test
  void fullStoragePreservesAndRecoversWithoutConcurrentDuplication() throws Exception {
    var p = relayConfig();
    var collector = relay();
    seed();
    p.setProperty("capacityBytes", "1");
    p.setProperty("fullResponse", "STOP");
    var pending = submit("059", "RESTORE|STARTED|NONE|-|-");
    collector.drain(p);
    assertTrue(Files.exists(logDirectory.resolve("buffered").resolve(pending.getFileName())));
    assertTrue(Files.exists(logDirectory.resolve("STOP")));
    assertEquals(1, repository.count(seedQuery()));
    assertTrue(Files.readString(logFile).contains("reason=FULL"));
    // FAU_STG.4.1-AC-001: policy changes take effect even before capacity recovers.
    p.setProperty("fullResponse", "BUFFER");
    collector.drain(p);
    assertFalse(Files.exists(logDirectory.resolve("STOP")));
    assertTrue(Files.exists(logDirectory.resolve("buffered").resolve(pending.getFileName())));
    assertEquals(1, repository.count(seedQuery()));
    p.setProperty("fullResponse", "STOP");
    collector.drain(p);
    assertTrue(Files.exists(logDirectory.resolve("STOP")));
    p.setProperty("capacityBytes", "100000000");
    var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
    try {
      var a = pool.submit(() -> { collector.drain(p); return true; });
      var b = pool.submit(() -> { collector.drain(p); return true; });
      assertTrue(a.get() && b.get());
    } finally {
      pool.shutdownNow();
    }
    assertFalse(Files.exists(logDirectory.resolve("STOP")));
    assertEquals(3, repository.count(AuditQuery.builder().build()));
    assertIncident("FULL");
    assertEquals(2, capture.messages.stream().filter(x -> x.startsWith("SECURITY_AUDIT_RECORD")).count());
  }

  @Tag("relay")
  @Test
  void unavailableDatabaseAndPersistentRejectionKeepDurableEvidence() throws Exception {
    var p = relayConfig();
    var collector = relay();
    var file = submit("059", "RESTORE|FAILED|IO|-|-");
    jdbc.execute("ALTER TABLE audit RENAME TO unavailable_audit");
    collector.drain(p);
    assertTrue(Files.exists(logDirectory.resolve("buffered").resolve(file.getFileName())));
    assertTrue(Files.readString(logFile).contains("RESTORE"));
    jdbc.execute("ALTER TABLE unavailable_audit RENAME TO audit");
    jdbc.execute("ALTER TABLE audit ADD CONSTRAINT reject_all CHECK (false)");
    for (int i = 0; i < 4; i++) collector.drain(p);
    Path held = logDirectory.resolve("held").resolve(file.getFileName());
    assertTrue(Files.exists(held));
    assertEquals(3, capture.messages.stream().filter(x -> x.contains("reason=WRITE_FAILED")).count());
    jdbc.execute("ALTER TABLE audit DROP CONSTRAINT reject_all");
    assertEquals(2, capture.messages.stream().filter(x -> x.contains("reason=INCIDENT_HELD")).count());
    for (String cause : List.of("UNAVAILABLE", "WRITE")) {
      var attempts = logDirectory.resolve("retry/failure-" + cause);
      assertEquals(3, Files.size(attempts));
      Files.writeString(attempts, "");
    }
    Files.move(held, file);
    relay().drain(p);
    relay().drain(p);
    assertEquals(3, repository.count(AuditQuery.builder().build()));
    assertIncident("UNAVAILABLE");
    assertIncident("WRITE");
  }

  // FAU_GEN.1.1-AC-006
  private void assertIncident(String cause) throws Exception {
    var rows = repository.query(AuditQuery.builder().code(Set.of("AE-006")).build());
    var lines = Files.readAllLines(logFile);
    int matches = 0;
    for (var row : rows) {
      var fields = mapper.readTree(row.getData());
      if (!cause.equals(fields.get("failureCategory").asText())) continue;
      matches++;
      assertEquals("SYSTEM", row.getCreatedBy());
      assertEquals("FAILED", fields.get("outcome").asText());
      assertEquals(row.getUid(), fields.get("recordId").asText());
      java.time.Instant.parse(fields.get("occurredAt").asText());
      assertEquals(1, lines.stream().filter(line -> line.equals("SECURITY_AUDIT_RECORD " + row.getData())).count());
    }
    assertEquals(1, matches);
    assertFalse(Files.exists(logDirectory.resolve("failure-" + cause)));
  }

  @Test
  void queryReachesBothSinksWithoutRecordContents() throws Exception {
    seed();
    actor();
    assertEquals(1, observer.query(seedQuery()).size());
    Audit record = assertBoth(1).get(0);
    var json = mapper.readTree(record.getData());
    assertEquals("AE-004", record.getCode());
    assertEquals("QUERY", json.get("operation").asText());
    assertEquals("SUCCESS", json.get("outcome").asText());
    assertEquals(1, json.get("affectedRows").asInt());
    assertEquals("audit-reader", record.getCreatedBy());
    assertEquals("Reader12345", json.get("subjectUid").asText());
    assertFalse(record.getData().contains("private-seed-payload"));
    assertFalse(record.getData().contains("seed-code"));
  }

  @Test
  void countReachesBothSinksWithoutRecursion() throws Exception {
    seed();
    assertEquals(1, observer.count(seedQuery()));
    Audit record = assertBoth(1).get(0);
    assertEquals("COUNT", mapper.readTree(record.getData()).get("operation").asText());
    assertEquals("AE-004", record.getCode());
    assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM audit", Integer.class));
  }

  @Test
  void autocommitDeletionPersistsItsOwnResult() throws Exception {
    Audit target = seed();
    observer.delete(target);
    assertEquals(0, repository.count(seedQuery()));
    Audit record = assertBoth(1).get(0);
    assertEquals("AE-005", record.getCode());
    assertEquals("SUCCESS", mapper.readTree(record.getData()).get("outcome").asText());
    assertEquals("DELETE_ID", mapper.readTree(record.getData()).get("operation").asText());
  }

  @Test
  void boundedDeletionPreservesUnrelatedRecords() throws Exception {
    seed();
    var other =
        Audit.builder()
            .auditScope(AuditScope.API)
            .auditType(AuditType.SECURITY)
            .createdAt(java.time.LocalDateTime.now())
            .createdBy("fixture")
            .klass("fixture")
            .uid("unrelated")
            .code("other-code")
            .data("other")
            .build();
    repository.save(other);
    observer.delete(
        AuditQuery.builder()
            .code(Set.of("seed-code"))
            .range(
                AuditQuery.range(
                    java.time.LocalDateTime.now().minusDays(1),
                    java.time.LocalDateTime.now().plusDays(1)))
            .build());
    assertEquals(0, repository.count(seedQuery()));
    assertEquals(1, repository.count(AuditQuery.builder().uid(Set.of("unrelated")).build()));
    var json = mapper.readTree(assertBoth(1).get(0).getData());
    assertEquals("DELETE_QUERY", json.get("operation").asText());
    assertEquals(1, json.get("affectedRows").asInt());
  }

  @Test
  void transactionCommitWaitsAndPreservesActorSnapshot() throws Exception {
    Audit target = seed();
    actor();
    transaction()
        .executeWithoutResult(
            status -> {
              observer.delete(target);
              assertTrue(records().isEmpty());
              org.springframework.security.core.context.SecurityContextHolder.clearContext();
            });
    assertEquals(0, repository.count(seedQuery()));
    Audit result = assertBoth(1).get(0);
    assertEquals("audit-reader", result.getCreatedBy());
    assertEquals("SUCCESS", mapper.readTree(result.getData()).get("outcome").asText());
  }

  @Test
  void rollbackRetainsTargetAndRecordsZeroCommittedRows() throws Exception {
    Audit target = seed();
    transaction()
        .executeWithoutResult(
            status -> {
              observer.delete(target);
              assertTrue(records().isEmpty());
              status.setRollbackOnly();
            });
    assertEquals(1, repository.count(seedQuery()));
    var json = mapper.readTree(assertBoth(1).get(0).getData());
    assertEquals("ROLLED_BACK", json.get("outcome").asText());
    assertEquals(0, json.get("affectedRows").asInt());
    assertEquals(1, json.get("attemptedRows").asInt());
  }

  @Test
  void unrelatedDatasourceRollbackDoesNotMislabelAutocommitDelete() throws Exception {
    Audit target = seed();
    DataSource other =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    new TransactionTemplate(new DataSourceTransactionManager(other))
        .executeWithoutResult(
            status -> {
              observer.delete(target);
              status.setRollbackOnly();
            });
    assertEquals(0, repository.count(seedQuery()));
    assertEquals(
        "SUCCESS", mapper.readTree(assertBoth(1).get(0).getData()).get("outcome").asText());
  }

  // FAU_GEN.1.1-AC-005
  @Test
  void rejectsBlankDeletionFiltersEvenAlongsideValidCodes() throws Exception {
    seed();
    var now = java.time.LocalDateTime.now();
    var range = AuditQuery.range(now.minusDays(1), now.plusDays(1));
    for (var query :
        List.of(
            AuditQuery.builder().range(range).uid(Set.of(" ")).code(Set.of("seed-code")).build(),
            AuditQuery.builder().range(range).code(Set.of("", "seed-code")).build(),
            AuditQuery.builder().range(range).uid(java.util.Collections.singleton(null)).build())) {
      assertThrows(IllegalArgumentException.class, () -> observer.delete(query));
    }
    assertEquals(1, repository.count(seedQuery()));
    for (Audit record : assertBoth(3)) {
      assertEquals("AE-005", record.getCode());
      var payload = mapper.readTree(record.getData());
      assertEquals("FAILURE", payload.path("outcome").asText());
      assertFalse(payload.has("affectedRows"));
      assertFalse(record.getData().contains("seed-code"));
    }
  }

  @Test
  void invalidDeleteRecordsFailureAndPreservesGuard() throws Exception {
    seed();
    assertThrows(
        IllegalArgumentException.class, () -> observer.delete(AuditQuery.builder().build()));
    assertEquals(1, repository.count(seedQuery()));
    var json = mapper.readTree(assertBoth(1).get(0).getData());
    assertEquals("FAILURE", json.get("outcome").asText());
    assertFalse(json.has("affectedRows"));
  }

  @Test
  void readEvidenceSurvivesOuterRollback() throws Exception {
    seed();
    transaction()
        .executeWithoutResult(
            status -> {
              assertEquals(1, observer.query(seedQuery()).size());
              status.setRollbackOnly();
            });
    assertEquals("AE-004", assertBoth(1).get(0).getCode());
  }

  @Test
  void writesDoNotAuditThemselves() throws Exception {
    seed();
    assertBoth(0);
  }

  @Test
  void asyncMulticasterCannotDeferManagementCollection() throws Exception {
    context.close();
    context = context(true);
    List<Runnable> queued = new ArrayList<>();
    context.registerBean(
        "applicationEventMulticaster",
        org.springframework.context.event.SimpleApplicationEventMulticaster.class,
        () -> {
          var multicaster =
              new org.springframework.context.event.SimpleApplicationEventMulticaster(
                  context.getBeanFactory());
          multicaster.setTaskExecutor(queued::add);
          return multicaster;
        });
    context.refresh();
    seed();
    observer.query(seedQuery());
    assertBoth(1);
    assertTrue(queued.isEmpty());
  }

  private TransactionTemplate transaction() {
    return new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
  }

  // FAU_GEN.1.1-AC-046, FAU_GEN.1.1-AC-047, FAU_GEN.1.1-AC-048, FAU_GEN.1.1-AC-049,
  // FAU_GEN.1.1-AC-050, FAU_GEN.1.1-AC-051, FAU_GEN.1.1-AC-052.
  // FAU_GEN.1.2-AC-001, FAU_GEN.2.1-AC-001.
  @Tag("metadata")
  @ParameterizedTest
  @CsvSource({
    "org.hisp.dhis.dataelement.DataElement,AE-046,true",
    "org.hisp.dhis.organisationunit.OrganisationUnit,AE-047,true",
    "org.hisp.dhis.dataset.DataSet,AE-048,true",
    "org.hisp.dhis.program.Program,AE-049,false",
    "org.hisp.dhis.program.ProgramStage,AE-049,false",
    "org.hisp.dhis.indicator.Indicator,AE-050,true",
    "org.hisp.dhis.dashboard.Dashboard,AE-051,true",
    "org.hisp.dhis.validation.ValidationRule,AE-052,false"
  })
  void metadataCallbacksReachFileAndDatabase(Class<? extends IdentifiableObject> type,
      String code, boolean all) throws Exception {
    var observer = metadataCollector();
    EntityPersister persister = mock(EntityPersister.class);
    doReturn(type).when(persister).getMappedClass();
    assertTrue(observer.requiresPostCommitHanding(persister));
    var entity = mock(type);
    when(entity.getUid()).thenReturn("Subject1234");
    var insert = mock(PostInsertEvent.class);
    var update = mock(PostUpdateEvent.class);
    var delete = mock(PostDeleteEvent.class);
    when(insert.getEntity()).thenReturn(entity);
    when(update.getEntity()).thenReturn(entity);
    when(delete.getEntity()).thenReturn(entity);
    when(insert.getPersister()).thenReturn(persister);
    when(update.getPersister()).thenReturn(persister);
    when(delete.getPersister()).thenReturn(persister);
    actor();
    observer.onPostInsert(insert);
    observer.onPostUpdate(update);
    observer.onPostDelete(delete);
    observer.onPostInsertCommitFailed(insert);
    observer.onPostUpdateCommitFailed(update);
    observer.onPostDeleteCommitFailed(delete);
    var expected = new java.util.HashSet<String>();
    for (String action : all ? List.of("CREATE", "UPDATE", "DELETE") : List.of("UPDATE")) {
      expected.add(action + "/COMMITTED");
      expected.add(action + "/COMMIT_NOT_CONFIRMED");
    }
    assertMetadataRecords(code, type.getSimpleName(), expected);
  }

  private MetadataChangeAudit metadataCollector() {
    return new MetadataChangeAudit(
        null, context.getBean(SecurityAuditPersistence.class),
        context.getBean(DhisConfigurationProvider.class), mapper);
  }

  // FAU_GEN.1.1-AC-053
  @Test
  @Tag("metadata")
  void metadataTransferReportsReachFileAndDatabase() throws Exception {
    actor();
    var collector = metadataCollector();
    var expected = new java.util.HashSet<String>();
    for (var status : org.hisp.dhis.feedback.Status.values()) {
      collector.importReported(status);
      expected.add("IMPORT/REPORTED_" + status.name());
    }
    collector.exportWritten();
    expected.add("EXPORT/WRITTEN");
    assertMetadataRecords("AE-053", "METADATA", expected);
  }

  private void assertMetadataRecords(String code, String target, Set<String> expected)
      throws Exception {
    for (var row : pairedRows(expected.size())) {
      var fields = mapper.readTree(row.getData());
      assertEquals(code, row.getCode());
      assertEquals(code, fields.get("eventId").asText());
      assertEquals(target, fields.get("target").asText());
      assertEquals("SYSTEM", row.getCreatedBy());
      assertEquals("Reader12345", fields.get("actorUid").asText());
      assertFalse(fields.get("initiatorVerified").asBoolean());
      java.time.Instant.parse(fields.get("occurredAt").asText());
      if (!code.equals("AE-053")) assertEquals("Subject1234", fields.get("subjectUid").asText());
      assertTrue(expected.remove(fields.get("operation").asText() + "/" + fields.get("outcome").asText()));
    }
    assertTrue(expected.isEmpty());
  }

  // FAU_GEN.1.1-AC-057, FAU_GEN.1.1-AC-058, FAU_GEN.1.1-AC-060, FAU_GEN.1.1-AC-062
  @Test
  @Tag("operations")
  void operationalOutcomesReachFileAndDatabase() throws Exception {
    var expected = new java.util.HashSet<String>();
    try (var root = context(true)) {
      root.register(OperationalAudit.class);
      root.refresh();
      expected.add("AE-060/CONTEXT_REFRESHED/OBSERVED");
      var collector = root.getBean(OperationalAudit.class);
      actor();
      for (var status : org.hisp.dhis.dxf2.importsummary.ImportStatus.values()) {
        collector.push(status);
        expected.add("AE-057/DATA_VALUE_PUSH/" + status.name());
      }
      collector.push(null);
      expected.add("AE-057/DATA_VALUE_PUSH/NO_RESPONSE");
      for (var status : org.hisp.dhis.feedback.Status.values()) {
        collector.pull(status);
        expected.add("AE-057/METADATA_PULL/" + status.name());
      }
      collector.pull(null);
      expected.add("AE-057/METADATA_PULL/NO_REPORT");
      for (var status : org.hisp.dhis.appmanager.AppStatus.values()) {
        collector.installation(status);
        expected.add("AE-058/APP_INSTALL/" + status.name());
      }
      collector.removal(true);
      collector.removal(false);
      expected.add("AE-058/APP_REMOVE/REMOVED");
      expected.add("AE-058/APP_REMOVE/NOT_REMOVED");
      collector.passwordPolicyDenied();
      expected.add("AE-062/PASSWORD_POLICY/DENIED");
      org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
    expected.add("AE-060/CONTEXT_CLOSING/OBSERVED");
    for (var row : pairedRows(expected.size())) {
      var fields = mapper.readTree(row.getData());
      assertEquals("SYSTEM", row.getCreatedBy());
      if (row.getCode().equals("AE-060")) {
        assertFalse(fields.has("actorUid"));
      } else {
        assertEquals("Reader12345", fields.get("actorUid").asText());
      }
      assertTrue(expected.remove(row.getCode() + "/" + fields.get("operation").asText()
          + "/" + fields.get("outcome").asText()));
    }
    assertTrue(expected.isEmpty());
  }

  // FAU_GEN.1.1-AC-037
  @Test
  @Tag("patient")
  void patientExportReachesFileAndDatabase() throws Exception {
    new TrackerAccessAudit(context.getBean(DhisConfigurationProvider.class), mapper,
        context.getBean(SecurityAuditPersistence.class)).recordExport("audit-reader", 3);
    var row = pairedRows(1).get(0);
    var fields = mapper.readTree(row.getData());
    assertEquals("AE-037", row.getCode());
    assertEquals("audit-reader", row.getCreatedBy());
    assertEquals("audit-reader", fields.get("actor").asText());
    assertEquals(3, fields.get("batchSize").asInt());
    assertEquals("WRITTEN", fields.get("outcome").asText());
    assertEquals("EXPORT", fields.get("operation").asText());
  }

  // FAU_GEN.1.1-AC-044, FAU_GEN.1.1-AC-045
  @Test
  @Tag("transfer")
  void bulkTransferReachesFileAndDatabase() throws Exception {
    actor();
    var collector = new AggregateDataAudit(context.getBean(DhisConfigurationProvider.class),
        mapper, context.getBean(SecurityAuditPersistence.class));
    var expected = new java.util.HashSet<String>();
    for (var status : org.hisp.dhis.dxf2.importsummary.ImportStatus.values()) {
      for (boolean dryRun : List.of(true, false)) {
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
            collector, "recordImport", status, dryRun);
        expected.add("AE-044/IMPORT/" + status.name() + "/" + dryRun);
      }
    }
    org.springframework.test.util.ReflectionTestUtils.invokeMethod(collector, "recordExport");
    expected.add("AE-045/EXPORT/WRITTEN/absent");
    for (var row : pairedRows(expected.size())) {
      var fields = mapper.readTree(row.getData());
      assertEquals("audit-reader", row.getCreatedBy());
      assertEquals("audit-reader", fields.get("actor").asText());
      assertEquals("DATA_VALUE_SET", fields.get("target").asText());
      assertTrue(expected.remove(row.getCode() + "/" + fields.get("operation").asText()
          + "/" + fields.get("outcome").asText() + "/" + fields.path("dryRun").asText("absent")));
    }
    assertTrue(expected.isEmpty());
  }

  private List<Audit> pairedRows(int count) throws Exception {
    var lines = Files.readAllLines(logFile);
    var rows = repository.query(AuditQuery.builder().build());
    assertEquals(count, rows.size());
    assertEquals(count, lines.size());
    var ids = new java.util.HashSet<String>();
    for (var row : rows) {
      assertTrue(lines.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      var fields = mapper.readTree(row.getData());
      assertTrue(ids.add(row.getUid()));
      assertEquals(row.getUid(), fields.get("recordId").asText());
      assertEquals(row.getCode(), fields.get("eventId").asText());
      java.time.Instant.parse(fields.get("occurredAt").asText());
    }
    return rows;
  }

  private void actor() {
    var principal = mock(org.hisp.dhis.user.UserDetails.class);
    when(principal.getUsername()).thenReturn("audit-reader");
    when(principal.getUid()).thenReturn("Reader12345");
    org.springframework.security.core.context.SecurityContextHolder.getContext()
        .setAuthentication(
            org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                .authenticated(principal, null, List.of()));
  }

  // FAU_SAR.1.1-AC-001, FAU_SAR.1.2-AC-001, FAU_SAR.2.1-AC-001, FAU_SAR.3.1-AC-001.
  @Test
  void securityReviewRequiresAuthorityAndProjectsOnlySelectedFields() throws Exception {
    var review = new SecurityAuditReview(context.getBean(AuditService.class), mapper);
    actor();
    assertThrows(org.springframework.security.access.AccessDeniedException.class,
        () -> review.read(null, null, null, null, null, 50));
    assertTrue(records().isEmpty());
    var security = org.springframework.security.core.context.SecurityContextHolder.getContext();
    security.setAuthentication(org.springframework.security.authentication.UsernamePasswordAuthenticationToken
        .authenticated(security.getAuthentication().getPrincipal(), null,
            List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ALL"))));
    var from = java.time.Instant.parse("2026-01-01T00:00:00Z");
    var until = from.plusSeconds(60);
    seed();
    for (String code : List.of("AE-001", "AE-062", "AE-063", "AE-062")) {
      repository.save(Audit.builder().auditScope(AuditScope.API).auditType(AuditType.SECURITY)
          .createdAt(java.time.LocalDateTime.ofInstant(from, java.time.ZoneOffset.UTC))
          .createdBy("fixture").klass("fixture").uid(java.util.UUID.randomUUID().toString())
          .code(code).data("""
              {"outcome":"FAILED","operation":"POLICY","actorUid":"ActorUid123",
               "subjectUid":"Subject1234","details":"private-fixture"}
              """).build());
    }
    var first = review.read(null, "fixture", from, until, null, 2);
    assertEquals(List.of("AE-062", "AE-062"), first.stream().map(SecurityAuditReview.Entry::event).toList());
    assertTrue(first.get(0).id() > first.get(1).id());
    var entry = first.get(0);
    assertEquals("FAILED", entry.outcome());
    assertEquals("POLICY", entry.operation());
    assertEquals("ActorUid123", entry.actorUid());
    assertEquals("Subject1234", entry.subjectUid());
    assertEquals(from, entry.time());
    assertFalse(mapper.copy().findAndRegisterModules().writeValueAsString(first).contains("private-fixture"));
    assertEquals("AE-001", review.read(null, "fixture", from, until, first.get(1).id(), 2).get(0).event());
    assertEquals(2, review.read("AE-062", "fixture", from, until, null, 100).size());
    assertTrue(review.read(null, "fixture", from.minusSeconds(1), from, null, 1).isEmpty());
    assertTrue(review.read(null, "unknown", from, until, null, 1).isEmpty());
    assertThrows(IllegalArgumentException.class, () -> review.read("AE-063", null, null, null, null, 1));
    assertThrows(IllegalArgumentException.class, () -> review.read(null, null, from, from, null, 1));
    assertThrows(IllegalArgumentException.class, () -> review.read(null, null, null, null, null, 101));
    assertThrows(IllegalArgumentException.class, () -> review.read(null, null, null, null, 0L, 1));
    assertEquals(5, records().size());
  }

  private Audit seed() {
    Audit audit =
        Audit.builder()
            .auditScope(AuditScope.API)
            .auditType(AuditType.SECURITY)
            .createdAt(java.time.LocalDateTime.now())
            .createdBy("fixture")
            .klass("fixture")
            .uid("seed-uid")
            .code("seed-code")
            .data("private-seed-payload")
            .build();
    audit.setId(repository.save(audit));
    return audit;
  }

  private AuditQuery seedQuery() {
    return AuditQuery.builder().code(Set.of("seed-code")).build();
  }

  private AnnotationConfigApplicationContext context(boolean enabled) {
    var owner = new AnnotationConfigApplicationContext();
    owner.register(Transactions.class);
    owner.registerBean(DataSource.class, () -> source);
    owner.registerBean(
        JdbcAuditRepository.class,
        () -> {
          observer = new JdbcAuditRepository(jdbc, mapper);
          return observer;
        });
    owner.registerBean(
        AuditService.class,
        () -> new DefaultAuditService(owner.getBean(JdbcAuditRepository.class)));
    owner.registerBean(ObjectMapper.class, () -> mapper);
    owner.registerBean(
        DhisConfigurationProvider.class,
        () -> {
          var config = mock(DhisConfigurationProvider.class);
          when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(enabled);
          when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(enabled);
          return config;
        });
    owner.register(SecurityAuditPersistence.class, AuditLogRecordListener.class);
    return owner;
  }

  private List<Audit> records() {
    // An unobserved verifier avoids generating evidence about the test's own assertions.
    return repository.query(
        AuditQuery.builder().klass(Set.of(AuditLogRecordListener.class.getName())).build());
  }

  private List<Audit> assertBoth(int expected) throws Exception {
    List<Audit> rows = records();
    assertEquals(capture.messages, Files.readAllLines(logFile, StandardCharsets.UTF_8));
    assertEquals(expected, rows.size());
    assertEquals(expected, capture.messages.size());
    for (Audit row : rows) {
      assertTrue(capture.messages.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      assertEquals(row.getUid(), mapper.readTree(row.getData()).get("recordId").asText());
      assertNotNull(row.getCreatedAt());
    }
    return rows;
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-management-postgres-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
