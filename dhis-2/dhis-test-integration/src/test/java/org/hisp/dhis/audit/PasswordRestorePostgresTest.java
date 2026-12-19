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
import org.hisp.dhis.security.PasswordRestoreAuditListener;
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
class PasswordRestorePostgresTest {
  private static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>(
              DockerImageName.parse(
                      "postgres:16-alpine@sha256:81e77a4833487b8132fe4b00bedd39dc3f74b8641e387f19312a48f7de218c2e")
                  .asCompatibleSubstituteFor("postgres"))
          .withDatabaseName("password_restore_fixture")
          .withUsername("isolated_test")
          .withPassword("isolated-test-only")
          .withTmpFs(Map.of("/var/lib/postgresql/data", "rw,size=512m"));
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private DataSource source;
  private JdbcTemplate jdbc;
  private JdbcAuditRepository repository;
  private org.hisp.dhis.security.PasswordManager passwords;
  private final java.util.concurrent.atomic.AtomicBoolean rejectStoreWrites =
      new java.util.concurrent.atomic.AtomicBoolean();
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
    jdbc.execute("DROP TABLE IF EXISTS restore_fixture");
    jdbc.execute(
        "CREATE TABLE restore_fixture (uid varchar(11) PRIMARY KEY, password text, restoretoken text, idtoken text, restoreexpiry timestamp, invitation boolean)");
    logger = (Logger) LogManager.getLogger(PasswordRestoreAuditListener.class);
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

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.EnumSource(org.hisp.dhis.user.RestoreType.class)
  void committedRestoreReachesBothSinksOnlyAfterTransactionCompletion(
      org.hisp.dhis.user.RestoreType type) throws Exception {
    var proof = proof(type);
    transaction()
        .executeWithoutResult(
            status -> {
              assertTrue(users.restore(proof.user(), proof.token(), "fixture-new-password", type));
              assertTrue(records().isEmpty());
              assertTrue(capture.messages.isEmpty());
            });
    assertTrue(passwords.matches("fixture-new-password", stored("password")));
    assertNull(stored("restoretoken"));
    assertBoth("COMMITTED", 1, proof);
  }

  // FAU_GEN.1.1-AC-012
  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void expiredChangeRecordsVerifiedUidAfterCompletion(boolean rollback) throws Exception {
    var audit = new org.hisp.dhis.security.OperationalAudit(
        context, context.getBean(SecurityAuditPersistence.class),
        context.getBean(DhisConfigurationProvider.class), mapper);
    transaction().executeWithoutResult(status -> {
      audit.expiredPasswordChanged("ExpiredUid1");
      assertTrue(records().isEmpty());
      assertTrue(capture.messages.isEmpty());
      if (rollback) status.setRollbackOnly();
    });
    var rows = records();
    assertEquals(1, rows.size());
    var row = rows.get(0);
    assertEquals("SYSTEM", row.getCreatedBy());
    var data = mapper.readTree(row.getData());
    assertEquals("EXPIRED_PASSWORD_CHANGE", data.get("operation").asText());
    assertEquals("ExpiredUid1", data.get("actorUid").asText());
    assertEquals("ExpiredUid1", data.get("subjectUid").asText());
    assertTrue(data.get("initiatorVerified").asBoolean());
    assertFalse(data.has("restoreType"));
    assertEquals(rollback ? "ROLLED_BACK" : "COMMITTED", data.get("outcome").asText());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + row.getData()), Files.readAllLines(logFile));
  }

  @Test
  void passwordChangeRoutesKeepSubjectSeparateFromUnresolvedActor() throws Exception {
    var audit = new org.hisp.dhis.security.OperationalAudit(
        context, context.getBean(SecurityAuditPersistence.class),
        context.getBean(DhisConfigurationProvider.class), mapper);
    audit.selfPasswordChanged("SelfUser123");
    transaction().executeWithoutResult(status -> audit.metadataPasswordChanged("OtherUsr123"));
    var rows = records();
    assertEquals(2, rows.size());
    var lines = Files.readAllLines(logFile);
    for (var row : rows) {
      var data = mapper.readTree(row.getData());
      assertTrue(lines.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      if (data.get("subjectUid").asText().equals("SelfUser123")) {
        assertEquals("SELF_PASSWORD_CHANGE", data.get("operation").asText());
        assertEquals("SelfUser123", data.get("actorUid").asText());
        assertEquals("TRANSACTION_UNVERIFIED", data.get("outcome").asText());
      } else {
        assertEquals("OtherUsr123", data.get("subjectUid").asText());
        assertEquals("METADATA_PASSWORD_CHANGE", data.get("operation").asText());
        assertFalse(data.has("actorUid"));
        assertFalse(data.get("initiatorVerified").asBoolean());
        assertEquals("COMMITTED", data.get("outcome").asText());
      }
    }
  }

  @Test
  void rollbackPreservesTargetAndRecordsARolledBackAttempt() throws Exception {
    var proof = proof(org.hisp.dhis.user.RestoreType.RECOVER_PASSWORD);
    String oldPassword = stored("password");
    String oldToken = stored("restoretoken");
    transaction()
        .executeWithoutResult(
            status -> {
              assertTrue(
                  users.restore(proof.user(), proof.token(), "fixture-new-password", proof.type()));
              status.setRollbackOnly();
            });
    assertEquals(oldPassword, stored("password"));
    assertEquals(oldToken, stored("restoretoken"));
    assertBoth("ROLLED_BACK", 1, proof);
  }

  @Test
  void savepointRollbackCannotBecomeACommittedPasswordChange() throws Exception {
    var proof = proof(org.hisp.dhis.user.RestoreType.RECOVER_PASSWORD);
    String oldPassword = stored("password");
    var nested = transaction();
    nested.setPropagationBehavior(
        org.springframework.transaction.TransactionDefinition.PROPAGATION_NESTED);
    transaction()
        .executeWithoutResult(
            outer ->
                nested.executeWithoutResult(
                    inner -> {
                      assertTrue(
                          users.restore(
                              proof.user(), proof.token(), "fixture-new-password", proof.type()));
                      inner.setRollbackOnly();
                    }));
    assertEquals(oldPassword, stored("password"));
    assertBoth("SAVEPOINT_ROLLBACK_OBSERVED", 1, proof);
  }

  @Test
  void targetStoreFailureStillProducesARolledBackAttempt() throws Exception {
    var proof = proof(org.hisp.dhis.user.RestoreType.RECOVER_PASSWORD);
    String oldPassword = stored("password");
    rejectStoreWrites.set(true);
    assertThrows(
        IllegalStateException.class,
        () -> users.restore(proof.user(), proof.token(), "fixture-new-password", proof.type()));
    assertEquals(oldPassword, stored("password"));
    assertBoth("ROLLED_BACK", 1, proof);
  }

  @Test
  void failedAuditStorageDoesNotUndoOrFalselyAcceptTheCommittedRestore() throws Exception {
    var proof = proof(org.hisp.dhis.user.RestoreType.RECOVER_PASSWORD);
    jdbc.execute(
        "ALTER TABLE audit ADD CONSTRAINT fixture_reject_restore_audit CHECK (code <> 'AE-012')");
    assertTrue(users.restore(proof.user(), proof.token(), "fixture-new-password", proof.type()));
    assertTrue(passwords.matches("fixture-new-password", stored("password")));
    assertNull(stored("restoretoken"));
    assertTrue(records().isEmpty());
    assertTrue(
        capture.messages.stream()
            .anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE eventId=AE-012")));
    assertFalse(
        capture.messages.stream().anyMatch(m -> m.contains("fixture_reject_restore_audit")));
    assertEquals(capture.messages, Files.readAllLines(logFile, StandardCharsets.UTF_8));
  }

  @Test
  void asyncDispatcherCannotMissThePublishingTransaction() throws Exception {
    var proof = proof(org.hisp.dhis.user.RestoreType.RECOVER_PASSWORD);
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
    assertTrue(users.restore(proof.user(), proof.token(), "fixture-new-password", proof.type()));
    assertTrue(queued.isEmpty());
    assertBoth("COMMITTED", 1, proof);
  }

  @Test
  void emptyOrInvalidProofDoesNotCreateAnAcceptedRestoreSignal() throws Exception {
    var proof = proof(org.hisp.dhis.user.RestoreType.RECOVER_PASSWORD);
    assertFalse(users.restore(proof.user(), proof.token(), "", proof.type()));
    assertFalse(
        users.restore(
            proof.user(), proof.token() + "invalid", "fixture-new-password", proof.type()));
    assertTrue(records().isEmpty());
    assertTrue(capture.messages.isEmpty());
  }

  private record Proof(
      org.hisp.dhis.user.User user, String token, org.hisp.dhis.user.RestoreType type) {}

  private Proof proof(org.hisp.dhis.user.RestoreType type) {
    var user = new org.hisp.dhis.user.User();
    user.setUid("RestoreUsr1");
    user.setUsername("restore-fixture");
    user.setPassword(passwords.encode("fixture-old-password"));
    user.setInvitation(type == org.hisp.dhis.user.RestoreType.INVITE);
    jdbc.update(
        "INSERT INTO restore_fixture(uid,password,invitation) VALUES (?,?,?)",
        user.getUid(),
        user.getPassword(),
        user.isInvitation());
    var options =
        type == org.hisp.dhis.user.RestoreType.INVITE
            ? org.hisp.dhis.user.RestoreOptions.INVITE_WITH_DEFINED_USERNAME
            : org.hisp.dhis.user.RestoreOptions.RECOVER_PASSWORD_OPTION;
    String token = users.decodeEncodedTokens(users.generateAndPersistTokens(user, options))[1];
    assertTrue(users.canRestore(user, token, type));
    return new Proof(user, token, type);
  }

  private String stored(String column) {
    // The column comes only from fixed test literals.
    return jdbc.queryForObject(
        "SELECT " + column + " FROM restore_fixture WHERE uid=?", String.class, "RestoreUsr1");
  }

  private TransactionTemplate transaction() {
    return new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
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
    owner.register(SecurityAuditPersistence.class, PasswordRestoreAuditListener.class);
    return owner;
  }

  private org.hisp.dhis.user.DefaultUserService userService() {
    var settingsProvider = mock(org.hisp.dhis.setting.SystemSettingsProvider.class);
    when(settingsProvider.getCurrentSettings())
        .thenReturn(mock(org.hisp.dhis.setting.SystemSettings.class));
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
    var encoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4);
    passwords = mock(org.hisp.dhis.security.PasswordManager.class);
    when(passwords.encode(anyString()))
        .thenAnswer(invocation -> encoder.encode(invocation.getArgument(0, String.class)));
    when(passwords.matches(anyString(), anyString()))
        .thenAnswer(
            invocation ->
                encoder.matches(
                    invocation.getArgument(0, String.class),
                    invocation.getArgument(1, String.class)));
    var store = mock(org.hisp.dhis.user.UserStore.class);
    doAnswer(
            invocation -> {
              if (rejectStoreWrites.get())
                throw new IllegalStateException("fixture-private-target-store");
              org.hisp.dhis.user.User user = invocation.getArgument(0);
              var expiry =
                  user.getRestoreExpiry() == null
                      ? null
                      : new java.sql.Timestamp(user.getRestoreExpiry().getTime());
              int count =
                  jdbc.update(
                      "UPDATE restore_fixture SET password=?,restoretoken=?,idtoken=?,restoreexpiry=?,invitation=? WHERE uid=?",
                      user.getPassword(),
                      user.getRestoreToken(),
                      user.getIdToken(),
                      expiry,
                      user.isInvitation(),
                      user.getUid());
              if (count != 1) throw new IllegalStateException("Missing fixture target");
              return null;
            })
        .when(store)
        .update(any(org.hisp.dhis.user.User.class), any(org.hisp.dhis.user.UserDetails.class));
    return new org.hisp.dhis.user.DefaultUserService(
        mock(org.hisp.dhis.user.UserSettingsService.class),
        mock(org.springframework.web.client.RestTemplate.class),
        mock(org.hisp.dhis.message.MessageSender.class),
        mock(org.hisp.dhis.i18n.I18nManager.class),
        mapper,
        store,
        mock(org.hisp.dhis.user.UserGroupService.class),
        mock(org.hisp.dhis.user.UserRoleStore.class),
        settingsProvider,
        caches,
        passwords,
        mock(org.hisp.dhis.security.acl.AclService.class),
        mock(org.hisp.dhis.organisationunit.OrganisationUnitService.class),
        new org.springframework.security.core.session.SessionRegistryImpl(),
        mock(org.hisp.dhis.attribute.AttributeService.class));
  }

  private List<Audit> records() {
    return repository.query(
        AuditQuery.builder()
            .code(Set.of("AE-012"))
            .klass(Set.of(PasswordRestoreAuditListener.class.getName()))
            .build());
  }

  private void assertBoth(String outcome, int expected, Proof proof) throws Exception {
    var rows = records();
    assertEquals(expected, rows.size());
    assertEquals(capture.messages, Files.readAllLines(logFile, StandardCharsets.UTF_8));
    assertEquals(expected, capture.messages.size());
    for (Audit row : rows) {
      assertEquals("SYSTEM", row.getCreatedBy());
      var data = mapper.readTree(row.getData());
      assertEquals(outcome, data.get("outcome").asText());
      assertEquals("RestoreUsr1", data.get("subjectUid").asText());
      assertEquals(proof.type().name(), data.get("restoreType").asText());
      assertEquals(row.getUid(), data.get("recordId").asText());
      assertTrue(capture.messages.contains("SECURITY_AUDIT_RECORD " + row.getData()));
      assertFalse(row.getData().contains(proof.token()));
      assertFalse(row.getData().contains("fixture-new-password"));
      assertFalse(row.getData().contains("fixture-old-password"));
      assertFalse(row.getData().contains("fixture-private-target-store"));
      assertFalse(row.getData().contains(stored("password")));
    }
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new java.util.concurrent.CopyOnWriteArrayList<>();

    Capture() {
      super("afta-password-restore-postgres-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
