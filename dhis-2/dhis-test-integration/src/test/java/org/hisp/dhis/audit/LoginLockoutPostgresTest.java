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
import org.hisp.dhis.security.LoginLockoutAuditListener;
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
class LoginLockoutPostgresTest {
  private static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>(
              DockerImageName.parse(
                      "postgres:16-alpine@sha256:81e77a4833487b8132fe4b00bedd39dc3f74b8641e387f19312a48f7de218c2e")
                  .asCompatibleSubstituteFor("postgres"))
          .withDatabaseName("login_lockout_fixture")
          .withUsername("isolated_test")
          .withPassword("isolated-test-only")
          .withTmpFs(Map.of("/var/lib/postgresql/data", "rw,size=512m"));
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private DataSource source;
  private JdbcTemplate jdbc;
  private JdbcAuditRepository repository;
  private AnnotationConfigApplicationContext context;
  private org.hisp.dhis.user.UserService users;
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
    logger = (Logger) LogManager.getLogger(LoginLockoutAuditListener.class);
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
    context = context();
    context.refresh();
    users = context.getBean(org.hisp.dhis.user.UserService.class);
  }

  @AfterEach
  void restore() {
    context.close();
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
    if (logFileAppender != null) logFileAppender.stop();
  }

  @Test
  void thresholdIsCollectedOnceAfterCommitAndNotOnEveryFailure() throws Exception {
    for (int i = 1; i < org.hisp.dhis.user.UserConstants.LOGIN_MAX_FAILED_ATTEMPTS; i++) {
      users.registerFailedLogin("counter-account");
      assertTrue(records().isEmpty());
    }
    users.registerFailedLogin("counter-account");
    users.registerFailedLogin("counter-account");
    Audit audit = assertBoth(1).get(0);
    var data = mapper.readTree(audit.getData());
    assertEquals("counter-account", data.get("accountIdentifier").asText());
    assertEquals("COUNTER_KEY", data.get("identitySource").asText());
    assertFalse(data.get("identityVerified").asBoolean());
    assertFalse(data.has("subjectUid"));
    assertEquals(4, data.get("failedAttempts").asInt());
    assertTrue(users.isLocked("counter-account"));
  }

  @Test
  void successResetAllowsASecondDistinctLockoutRecord() throws Exception {
    lock();
    users.registerSuccessfulLogin("counter-account");
    assertFalse(users.isLocked("counter-account"));
    lock();
    var rows = assertBoth(2);
    assertNotEquals(rows.get(0).getUid(), rows.get(1).getUid());
    var unlocked = mapper.readTree(assertBoth("AE-011", 1).get(0).getData());
    assertEquals(4, unlocked.get("previousFailedAttempts").asInt());
    assertEquals(0, unlocked.get("failedAttempts").asInt());
    assertEquals("UNLOCKED", unlocked.get("outcome").asText());
  }

  @Test
  void concurrentThresholdCrossingPersistsExactlyOneRecord() throws Exception {
    for (int i = 1; i < org.hisp.dhis.user.UserConstants.LOGIN_MAX_FAILED_ATTEMPTS; i++)
      users.registerFailedLogin("counter-account");
    var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
    var start = new java.util.concurrent.CountDownLatch(1);
    try {
      var first =
          pool.submit(
              () -> {
                start.await();
                users.registerFailedLogin("counter-account");
                return null;
              });
      var second =
          pool.submit(
              () -> {
                start.await();
                users.registerFailedLogin("counter-account");
                return null;
              });
      start.countDown();
      first.get(15, java.util.concurrent.TimeUnit.SECONDS);
      second.get(15, java.util.concurrent.TimeUnit.SECONDS);
    } finally {
      pool.shutdownNow();
    }
    assertBoth(1);
  }

  @Test
  void recordSurvivesRollbackOfTheCallingTransaction() throws Exception {
    new TransactionTemplate(context.getBean(PlatformTransactionManager.class))
        .executeWithoutResult(
            status -> {
              lock();
              status.setRollbackOnly();
            });
    assertBoth(1);
    // The existing cache counter is not transactional either.
    assertTrue(users.isLocked("counter-account"));
  }

  @Test
  void asyncMulticasterCannotDeferTheRequiredRecord() throws Exception {
    context.close();
    context = context();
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
    users = context.getBean(org.hisp.dhis.user.UserService.class);
    lock();
    assertBoth(1);
    users.registerSuccessfulLogin("counter-account");
    assertBoth("AE-011", 1);
    assertTrue(queued.isEmpty());
  }

  @Test
  void rejectedStorageIsNotClaimedAsBothSinkSuccessOrCounterRollback() throws Exception {
    jdbc.execute(
        "ALTER TABLE audit ADD CONSTRAINT fixture_reject_lockout CHECK (code <> 'AE-010')");
    var failure = assertThrows(IllegalStateException.class, this::lock);
    assertNull(failure.getCause());
    assertTrue(records().isEmpty());
    assertTrue(users.isLocked("counter-account"));
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture_reject_lockout")));
    assertEquals(capture.messages, Files.readAllLines(logFile, StandardCharsets.UTF_8));
  }

  @Test
  void concurrentResetsProduceOneObservedUnlock() throws Exception {
    lock();
    var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
    var start = new java.util.concurrent.CountDownLatch(1);
    try {
      var first =
          pool.submit(
              () -> {
                start.await();
                users.registerSuccessfulLogin("counter-account");
                return null;
              });
      var second =
          pool.submit(
              () -> {
                start.await();
                users.registerSuccessfulLogin("counter-account");
                return null;
              });
      start.countDown();
      first.get(15, java.util.concurrent.TimeUnit.SECONDS);
      second.get(15, java.util.concurrent.TimeUnit.SECONDS);
    } finally {
      pool.shutdownNow();
    }
    assertBoth("AE-011", 1);
    assertFalse(users.isLocked("counter-account"));
  }

  @Test
  void resetRecordAndClearedCounterSurviveCallerRollback() throws Exception {
    lock();
    new TransactionTemplate(context.getBean(PlatformTransactionManager.class))
        .executeWithoutResult(
            status -> {
              users.registerSuccessfulLogin("counter-account");
              status.setRollbackOnly();
            });
    assertBoth("AE-011", 1);
    assertFalse(users.isLocked("counter-account"));
  }

  @Test
  void failedUnlockStorageDoesNotInventCacheRollbackOrReplay() throws Exception {
    lock();
    jdbc.execute("ALTER TABLE audit ADD CONSTRAINT fixture_reject_unlock CHECK (code <> 'AE-011')");
    var failure =
        assertThrows(
            IllegalStateException.class, () -> users.registerSuccessfulLogin("counter-account"));
    assertNull(failure.getCause());
    assertFalse(users.isLocked("counter-account"));
    assertTrue(records("AE-011").isEmpty());
    long markers =
        capture.messages.stream()
            .filter(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE eventId=AE-011"))
            .count();
    assertEquals(1, markers);
    users.registerSuccessfulLogin("counter-account");
    assertEquals(
        markers,
        capture.messages.stream()
            .filter(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE eventId=AE-011"))
            .count());
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture_reject_unlock")));
    assertEquals(capture.messages, Files.readAllLines(logFile, StandardCharsets.UTF_8));
  }

  private void lock() {
    for (int i = 0; i < org.hisp.dhis.user.UserConstants.LOGIN_MAX_FAILED_ATTEMPTS; i++)
      users.registerFailedLogin("counter-account");
  }

  private AnnotationConfigApplicationContext context() {
    var owner = new AnnotationConfigApplicationContext();
    owner.register(Transactions.class);
    owner.registerBean(DataSource.class, () -> source);
    owner.registerBean(AuditService.class, () -> new DefaultAuditService(repository));
    owner.registerBean(ObjectMapper.class, () -> mapper);
    owner.registerBean(
        DhisConfigurationProvider.class,
        () -> {
          var config = mock(DhisConfigurationProvider.class);
          when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(true);
          when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
          return config;
        });
    owner.registerBean(org.hisp.dhis.user.DefaultUserService.class, this::userService);
    owner.register(SecurityAuditPersistence.class, LoginLockoutAuditListener.class);
    return owner;
  }

  private org.hisp.dhis.user.DefaultUserService userService() {
    var settingsProvider = mock(org.hisp.dhis.setting.SystemSettingsProvider.class);
    var settings = mock(org.hisp.dhis.setting.SystemSettings.class);
    when(settingsProvider.getCurrentSettings()).thenReturn(settings);
    when(settings.getLockMultipleFailedLogins()).thenReturn(true);
    var caches = mock(org.hisp.dhis.cache.CacheProvider.class);
    when(caches.<String>createUserDisplayNameCache())
        .thenReturn(new org.hisp.dhis.cache.SimpleCacheBuilder<String>().build());
    when(caches.<Integer>createUserFailedLoginAttemptCache(0))
        .thenReturn(
            new org.hisp.dhis.cache.SimpleCacheBuilder<Integer>().withDefaultValue(0).build());
    when(caches.<Integer>createUserAccountRecoverAttemptCache(0))
        .thenReturn(
            new org.hisp.dhis.cache.SimpleCacheBuilder<Integer>().withDefaultValue(0).build());
    when(caches.<Integer>createDisable2FAFailedAttemptCache(0))
        .thenReturn(
            new org.hisp.dhis.cache.SimpleCacheBuilder<Integer>().withDefaultValue(0).build());
    return new org.hisp.dhis.user.DefaultUserService(
        mock(org.hisp.dhis.user.UserSettingsService.class),
        mock(org.springframework.web.client.RestTemplate.class),
        mock(org.hisp.dhis.message.MessageSender.class),
        mock(org.hisp.dhis.i18n.I18nManager.class),
        mapper,
        mock(org.hisp.dhis.user.UserStore.class),
        mock(org.hisp.dhis.user.UserGroupService.class),
        mock(org.hisp.dhis.user.UserRoleStore.class),
        settingsProvider,
        caches,
        mock(org.hisp.dhis.security.PasswordManager.class),
        mock(org.hisp.dhis.security.acl.AclService.class),
        mock(org.hisp.dhis.organisationunit.OrganisationUnitService.class),
        new org.springframework.security.core.session.SessionRegistryImpl(),
        mock(org.hisp.dhis.attribute.AttributeService.class));
  }

  private List<Audit> records() {
    return records("AE-010");
  }

  private List<Audit> records(String code) {
    return repository.query(
        AuditQuery.builder()
            .code(Set.of(code))
            .klass(Set.of(LoginLockoutAuditListener.class.getName()))
            .build());
  }

  private List<Audit> assertBoth(int expected) throws Exception {
    return assertBoth("AE-010", expected);
  }

  private List<Audit> assertBoth(String code, int expected) throws Exception {
    List<Audit> rows = records(code);
    assertEquals(capture.messages, Files.readAllLines(logFile, StandardCharsets.UTF_8));
    assertEquals(expected, rows.size());
    assertEquals(
        expected,
        capture.messages.stream().filter(m -> m.contains("\"eventId\":\"" + code + "\"")).count());
    for (Audit row : rows) {
      assertEquals(code, row.getCode());
      assertEquals("SYSTEM", row.getCreatedBy());
      assertTrue(capture.messages.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      assertEquals(row.getUid(), mapper.readTree(row.getData()).get("recordId").asText());
    }
    return rows;
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new java.util.concurrent.CopyOnWriteArrayList<>();

    Capture() {
      super("afta-lockout-postgres-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
