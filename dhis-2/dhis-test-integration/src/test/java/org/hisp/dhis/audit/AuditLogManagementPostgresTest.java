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
import org.hisp.dhis.security.SecurityAuditPersistence;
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
  void setup() throws Exception {
    source =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = new JdbcTemplate(source);
    jdbc.execute("DROP TABLE IF EXISTS audit CASCADE");
    jdbc.execute(
        new ClassPathResource("org/hisp/dhis/db/migration/2.34/V2_34_8__Create_Audit_Table.sql")
            .getContentAsString(StandardCharsets.UTF_8));
    repository = new JdbcAuditRepository(jdbc, mapper);
    logger = (Logger) LogManager.getLogger(AuditLogRecordListener.class);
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

  private void actor() {
    var principal = mock(org.hisp.dhis.user.UserDetails.class);
    when(principal.getUsername()).thenReturn("audit-reader");
    when(principal.getUid()).thenReturn("Reader12345");
    org.springframework.security.core.context.SecurityContextHolder.getContext()
        .setAuthentication(
            org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                .authenticated(principal, null, List.of()));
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
