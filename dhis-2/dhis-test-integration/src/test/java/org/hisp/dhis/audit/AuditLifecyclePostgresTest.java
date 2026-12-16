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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sql.DataSource;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.hisp.dhis.artemis.audit.AuditLifecycleListener;
import org.hisp.dhis.datavalue.AggregateDataAudit;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.AuditLifecycleRecordListener;
import org.hisp.dhis.security.SecurityAuditPersistence;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.DisposableBean;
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
class AuditLifecyclePostgresTest {
  private static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>(
              DockerImageName.parse(
                      "postgres:16-alpine@sha256:81e77a4833487b8132fe4b00bedd39dc3f74b8641e387f19312a48f7de218c2e")
                  .asCompatibleSubstituteFor("postgres"))
          .withDatabaseName("audit_lifecycle_fixture")
          .withUsername("isolated_test")
          .withPassword("isolated-test-only")
          .withTmpFs(Map.of("/var/lib/postgresql/data", "rw,size=512m"));
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private DataSource source;
  private JdbcTemplate jdbc;
  private JdbcAuditRepository repository;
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
    logger =
        (Logger)
            LogManager.getLogger(
                test.getTags().contains("aggregate")
                    ? AggregateDataAudit.class
                    : AuditLifecycleRecordListener.class);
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
  }

  @AfterEach
  void restore() {
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
    if (logFileAppender != null) logFileAppender.stop();
  }

  @Test
  void startAndCloseReachBothSinksBeforeBeanDestruction() throws Exception {
    AtomicBoolean destroyed = new AtomicBoolean();
    try (var context = context(true)) {
      context.registerBean(
          "shutdownProbe",
          DisposableBean.class,
          () ->
              () -> {
                assertEquals(2, records().size());
                destroyed.set(true);
              });
      context.refresh();
      assertEquals(1, records().size());
    }
    assertTrue(destroyed.get());
    List<Audit> rows = assertBoth(2);
    assertEquals(
        Set.of("AE-001", "AE-002"),
        rows.stream().map(Audit::getCode).collect(java.util.stream.Collectors.toSet()));
    Audit stop = rows.stream().filter(a -> a.getCode().equals("AE-002")).findFirst().orElseThrow();
    assertEquals("STOP_REQUESTED", mapper.readTree(stop.getData()).get("outcome").asText());
  }

  @Test
  void repeatedStartStopAndRestartProduceFourDistinctCorrelatedRecords() throws Exception {
    try (var context = context(true)) {
      context.refresh();
      context.start();
      context.start();
      context.stop();
      context.stop();
      context.start();
      context.start();
    }
    List<Audit> rows = assertBoth(4);
    assertEquals(4, rows.stream().map(Audit::getUid).distinct().count());
    Set<String> instances = new HashSet<>();
    for (Audit row : rows)
      instances.add(mapper.readTree(row.getData()).get("contextInstanceId").asText());
    assertEquals(1, instances.size());
  }

  @Test
  void parentAndChildContextsDoNotDuplicateEachOthersDatabaseRecords() throws Exception {
    try (var parent = context(true)) {
      parent.refresh();
      try (var child = context(true)) {
        child.setParent(parent);
        child.refresh();
      }
    }
    List<Audit> rows = assertBoth(4);
    Set<String> instances = new HashSet<>();
    for (Audit row : rows)
      instances.add(mapper.readTree(row.getData()).get("contextInstanceId").asText());
    assertEquals(2, instances.size());
  }

  @Test
  void lifecycleRecordsSurviveRollbackOfSurroundingTransaction() throws Exception {
    new TransactionTemplate(new DataSourceTransactionManager(source))
        .executeWithoutResult(
            status -> {
              try (var context = context(true)) {
                context.refresh();
              }
              status.setRollbackOnly();
            });
    assertBoth(2);
  }

  @Test
  void disabledSinksDoNotWriteCanonicalRecords() {
    try (var context = context(false)) {
      context.refresh();
    }
    assertTrue(records().isEmpty());
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void rejectedStartupWriteIsVisibleAndDoesNotClaimBothSinkSuccess() {
    jdbc.execute("ALTER TABLE audit ADD CONSTRAINT fixture_reject_start CHECK (code <> 'AE-001')");
    try (var context = context(true)) {
      assertThrows(Exception.class, context::refresh);
    }
    assertTrue(records().isEmpty());
    assertTrue(capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_RECORD")));
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture_reject_start")));
  }

  @Test
  void asyncMulticasterCannotMoveDatabaseWritesBeyondLifecycleBoundary() throws Exception {
    List<Runnable> queued = new ArrayList<>();
    try (var context = context(true)) {
      context.registerBean(
          org.springframework.context.support.AbstractApplicationContext
              .APPLICATION_EVENT_MULTICASTER_BEAN_NAME,
          org.springframework.context.event.ApplicationEventMulticaster.class,
          () -> {
            var multicaster =
                new org.springframework.context.event.SimpleApplicationEventMulticaster(
                    context.getBeanFactory());
            multicaster.setTaskExecutor(queued::add);
            return multicaster;
          });
      context.refresh();
      assertEquals(1, records().size());
    }
    assertTrue(queued.isEmpty());
    assertBoth(2);
  }

  // FAU_GEN.1.1-AC-040, FAU_GEN.1.1-AC-041, FAU_GEN.1.1-AC-042, FAU_GEN.1.1-AC-043
  @ParameterizedTest
  @CsvSource({
    "CREATE, AE-038, COMMITTED, AGGREGATE_DATA_VALUE",
    "UPDATE, AE-039, COMMITTED, AGGREGATE_DATA_VALUE",
    "SOFT_DELETE, AE-040, COMMITTED, AGGREGATE_DATA_VALUE",
    "READ, AE-041, OBSERVED, AGGREGATE_DATA_VALUE",
    "STREAM_READ, AE-041, OBSERVED, AGGREGATE_DATA_VALUE",
    "APPROVE, AE-042, COMMITTED, DATA_APPROVAL",
    "ACCEPT, AE-042, COMMITTED, DATA_APPROVAL",
    "UNAPPROVE, AE-043, COMMITTED, DATA_APPROVAL",
    "UNACCEPT, AE-043, COMMITTED, DATA_APPROVAL"
  })
  @Tag("aggregate")
  void aggregateActivityReachesBothSinksOnlyAfterCommit(
      AggregateDataAudit.Operation operation, String code, String outcome, String target)
      throws Exception {
    try (var context = context(true)) {
      context.register(AggregateDataAudit.class);
      context.refresh();
      var transaction = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
      var event =
          new AggregateDataAudit.Activity(operation, "reader", 1);
      var query = AuditQuery.builder().klass(Set.of(AggregateDataAudit.class.getName())).build();
      transaction.executeWithoutResult(
          status -> {
            context.publishEvent(event);
            status.setRollbackOnly();
          });
      assertTrue(repository.query(query).isEmpty());
      assertTrue(capture.messages.isEmpty());
      transaction.executeWithoutResult(
          status -> {
            context.publishEvent(event);
            assertTrue(capture.messages.isEmpty());
          });
      List<Audit> rows = repository.query(query);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      assertEquals("reader", row.getCreatedBy());
      var payload = mapper.readTree(row.getData());
      assertEquals(code, payload.path("eventId").asText());
      assertEquals(outcome, payload.path("outcome").asText());
      assertEquals(target, payload.path("target").asText());
      assertEquals(operation.name(), payload.path("operation").asText());
      assertEquals("reader", payload.path("actor").asText());
      assertFalse(payload.path("occurredAt").asText().isBlank());
      if (operation == AggregateDataAudit.Operation.STREAM_READ) {
        assertFalse(payload.has("readRows"));
        assertFalse(payload.has("affectedRows"));
      } else {
        String count = operation == AggregateDataAudit.Operation.READ ? "readRows" : "affectedRows";
        assertEquals(1, payload.path(count).asInt());
      }
      assertEquals(row.getUid(), payload.path("recordId").asText());
      assertEquals(List.of("SECURITY_AUDIT_RECORD " + row.getData()), Files.readAllLines(logFile));
    }
  }

  private AnnotationConfigApplicationContext context(boolean enabled) {
    var context = new AnnotationConfigApplicationContext();
    context.register(Transactions.class);
    context.registerBean(DataSource.class, () -> source);
    context.registerBean(AuditService.class, () -> new DefaultAuditService(repository));
    context.registerBean(ObjectMapper.class, () -> mapper);
    context.registerBean(
        DhisConfigurationProvider.class,
        () -> {
          var config = mock(DhisConfigurationProvider.class);
          when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(enabled);
          when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(enabled);
          return config;
        });
    context.register(
        SecurityAuditPersistence.class,
        AuditLifecycleRecordListener.class,
        AuditLifecycleListener.class);
    return context;
  }

  private List<Audit> records() {
    return repository.query(
        AuditQuery.builder().klass(Set.of(AuditLifecycleRecordListener.class.getName())).build());
  }

  private List<Audit> assertBoth(int expected) throws Exception {
    List<Audit> rows = records();
    assertEquals(capture.messages, Files.readAllLines(logFile, StandardCharsets.UTF_8));
    assertEquals(expected, rows.size());
    assertEquals(expected, capture.messages.size());
    for (Audit row : rows) {
      assertEquals("SYSTEM", row.getCreatedBy());
      assertTrue(capture.messages.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      assertEquals(row.getUid(), mapper.readTree(row.getData()).get("recordId").asText());
      assertNotNull(row.getCreatedAt());
    }
    return rows;
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-lifecycle-postgres-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
