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
package org.hisp.dhis.webapi.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.audit.AuditQuery;
import org.hisp.dhis.audit.AuditRepository;
import org.hisp.dhis.security.AuthenticationAuditListener;
import org.hisp.dhis.test.config.PostgresTestConfig;
import org.hisp.dhis.test.config.PostgresTestConfigOverride;
import org.hisp.dhis.test.webapi.PostgresControllerIntegrationTestBase;
import org.hisp.dhis.webapi.security.config.WebMvcConfig;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Transactional
@ContextConfiguration(
    inheritLocations = false,
    classes = {
      PostgresTestConfig.class,
      WebMvcConfig.class,
      AuthenticationAuditPostgresTest.Config.class
    })
class AuthenticationAuditPostgresTest extends PostgresControllerIntegrationTestBase {
  static class Config {
    @Bean
    org.springframework.beans.factory.InitializingBean auditSchemaFixture(JdbcTemplate jdbc) {
      return () -> {
        if (jdbc.queryForObject("SELECT to_regclass('audit')", String.class) == null) {
          jdbc.execute(
              new ClassPathResource(
                      "org/hisp/dhis/db/migration/2.34/V2_34_8__Create_Audit_Table.sql")
                  .getContentAsString(StandardCharsets.UTF_8));
        }
      };
    }

    @Bean
    PostgresTestConfigOverride postgresTestConfigOverride() {
      var overrides = new PostgresTestConfigOverride();
      overrides.setProperty("audit.logger", "on");
      overrides.setProperty("audit.database", "on");
      overrides.setProperty("login.security.totp_2fa.enabled", "on");
      for (String scope : List.of("api", "metadata", "tracker", "aggregate"))
        overrides.setProperty("audit." + scope, "DISABLED");
      return overrides;
    }
  }

  @Autowired
  @Qualifier("springSecurityFilterChain")
  private FilterChainProxy security;

  @Autowired private AuditRepository repository;
  @Autowired private JdbcTemplate jdbc;
  @Autowired private PlatformTransactionManager transactions;

  @jakarta.persistence.PersistenceContext
  private jakarta.persistence.EntityManager finishEntityManager;

  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  @TempDir private Path logDirectory;
  private FileAppender logFileAppender;
  private Path logFile;
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void setupHttpAndCapture() {
    mvc =
        MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(SecurityMockMvcConfigurers.springSecurity(security))
            .build();
    cleanupRecords();
    clearSecurityContext();
    logger = (Logger) LogManager.getLogger(AuthenticationAuditListener.class);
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
  void cleanup() {
    clearSecurityContext();
    cleanupRecords();
    if (logger != null) {
      var configuration = logger.getContext().getConfiguration();
      configuration.removeLogger(logger.getName());
      if (original != null) configuration.addLogger(logger.getName(), original);
      logger.getContext().updateLoggers();
      capture.stop();
      if (logFileAppender != null) logFileAppender.stop();
    }
  }

  @Test
  void httpSuccessfulAuthenticationReachesLogsAndPostgres() throws Exception {
    login("district", 200);
    assertBoth("AE-007", "SUCCESS");
  }

  @Test
  void httpFailedAuthenticationReachesLogsAndPostgresWithoutPassword() throws Exception {
    login("fixture-private-wrong-password", 401);
    assertBoth("AE-008", "FAILURE");
  }

  @Test
  void httpLogoutReachesLogsAndPostgresAfterContextClearing() throws Exception {
    MvcResult login = login("district", 200);
    var session = (MockHttpSession) login.getRequest().getSession(false);
    assertNotNull(session);
    capture.messages.clear();
    clearSecurityContext();
    mvc.perform(
            post("/dhis-web-commons-security/logout.action")
                .session(session)
                .with(
                    request -> {
                      request.setRemoteAddr("203.0.113.24");
                      return request;
                    }))
        .andExpect(status().is3xxRedirection());
    assertBoth("AE-009", "SUCCESS");
  }

  @Test
  void committedAuditSurvivesRollbackOfTheOperationTransaction() throws Exception {
    login("district", 200);
    TestTransaction.flagForRollback();
    TestTransaction.end();
    try {
      assertBoth("AE-007", "SUCCESS");
    } finally {
      TestTransaction.start();
    }
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void precheckRejectionsAlsoReachBothSinks(boolean external) throws Exception {
    String username = "missing-audit-user";
    if (external) {
      injectAdminIntoSecurityContext();
      var admin = userService.getUserByUsername("admin");
      admin.setExternalAuth(true);
      admin.setOpenId("fixture-openid");
      userService.updateUser(admin);
      hibernateService.flushSession();
      clearSecurityContext();
      username = "admin";
    }
    login(username, "district", 401);
    assertBoth("AE-008", "FAILURE", username);
  }

  @Test
  void listenerCanPersistAnAttemptedActorContainingNulWithoutLosingOriginalPayload()
      throws Exception {
    String attempted = "before" + (char) 0 + "after";
    var token =
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken
            .unauthenticated(attempted, null);
    webApplicationContext
        .getBean(AuthenticationAuditListener.class)
        .onApplicationEvent(
            new org.springframework.security.authentication.event
                .AuthenticationFailureBadCredentialsEvent(
                token,
                new org.springframework.security.authentication.BadCredentialsException(
                    "Bad credentials")));
    List<Audit> rows =
        repository.query(
            AuditQuery.builder()
                .code(Set.of("AE-008"))
                .klass(Set.of(AuthenticationAuditListener.class.getName()))
                .build());
    assertEquals(1, rows.size());
    assertEquals("before\\u0000after", rows.get(0).getCreatedBy());
    assertEquals(attempted, mapper.readTree(rows.get(0).getData()).get("actor").asText());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + rows.get(0).getData()), capture.messages);
  }

  @ParameterizedTest
  @ValueSource(strings = {"SUCCESS", "FAILURE", "LOGOUT"})
  void asyncMulticasterStillCollectsToFileAndPostgresBeforeReturning(String kind) throws Exception {
    var token =
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken
            .authenticated("admin", "fixture-private-password", List.of());
    var request = new org.springframework.mock.web.MockHttpServletRequest();
    request.setRemoteAddr("203.0.113.24");
    token.setDetails(
        new org.springframework.security.web.authentication.WebAuthenticationDetails(request));
    org.springframework.security.authentication.event.AbstractAuthenticationEvent event =
        switch (kind) {
          case "SUCCESS" ->
              new org.springframework.security.authentication.event.AuthenticationSuccessEvent(
                  token);
          case "FAILURE" ->
              new org.springframework.security.authentication.event
                  .AuthenticationFailureBadCredentialsEvent(
                  token,
                  new org.springframework.security.authentication.BadCredentialsException(
                      "fixture-private-failure"));
          default ->
              new org.springframework.security.authentication.event.LogoutSuccessEvent(token);
        };
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    List<Runnable> queued = new ArrayList<>();
    multicaster.setTaskExecutor(queued::add);
    multicaster.addApplicationListener(
        webApplicationContext.getBean(AuthenticationAuditListener.class));
    multicaster.multicastEvent(event);
    assertTrue(queued.isEmpty());
    assertBoth(
        switch (kind) {
          case "SUCCESS" -> "AE-007";
          case "FAILURE" -> "AE-008";
          default -> "AE-009";
        },
        kind.equals("FAILURE") ? "FAILURE" : "SUCCESS");
    assertFalse(capture.messages.get(0).contains("fixture-private"));
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void emptyInternalRestoreRetainsAValidProofAndTheStoredPassword(boolean invite) {
    var proof = restoreProof(invite);
    var user = proof.user();
    String uid = user.getUid();
    String password = user.getPassword();
    String restoreToken = user.getRestoreToken();
    String idToken = user.getIdToken();
    long expiry = user.getRestoreExpiry().getTime();
    assertFalse(userService.restore(user, proof.token(), "", proof.type()));
    hibernateService.flushSession();
    hibernateService.clearSession();
    var reloaded = userService.getUser(uid);
    assertEquals(password, reloaded.getPassword());
    assertEquals(restoreToken, reloaded.getRestoreToken());
    assertEquals(idToken, reloaded.getIdToken());
    assertEquals(expiry, reloaded.getRestoreExpiry().getTime());
    assertEquals(invite, reloaded.isInvitation());
    assertTrue(userService.canRestore(reloaded, proof.token(), proof.type()));
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void nonemptyInternalRestoreStillPersistsTheNewPasswordAndConsumesProof(boolean invite) {
    var proof = restoreProof(invite);
    String uid = proof.user().getUid();
    assertTrue(
        userService.restore(
            proof.user(), proof.token(), "fixture-new-restore-password", proof.type()));
    hibernateService.flushSession();
    hibernateService.clearSession();
    var reloaded = userService.getUser(uid);
    assertTrue(
        webApplicationContext
            .getBean(org.hisp.dhis.security.PasswordManager.class)
            .matches("fixture-new-restore-password", reloaded.getPassword()));
    assertNull(reloaded.getRestoreToken());
    assertNull(reloaded.getIdToken());
    assertNull(reloaded.getRestoreExpiry());
    assertFalse(reloaded.isInvitation());
  }

  private record RestoreProof(
      org.hisp.dhis.user.User user, String token, org.hisp.dhis.user.RestoreType type) {}

  private RestoreProof restoreProof(boolean invite) {
    injectAdminIntoSecurityContext();
    var user = userService.getUserByUsername("admin");
    user.setInvitation(invite);
    var options =
        invite
            ? org.hisp.dhis.user.RestoreOptions.INVITE_WITH_DEFINED_USERNAME
            : org.hisp.dhis.user.RestoreOptions.RECOVER_PASSWORD_OPTION;
    String encoded = userService.generateAndPersistTokens(user, options);
    String token = userService.decodeEncodedTokens(encoded)[1];
    assertTrue(userService.canRestore(user, token, options.getRestoreType()));
    return new RestoreProof(user, token, options.getRestoreType());
  }

  @Test
  void nativeHibernateRestoreRollbackHasMatchingCompletionRecords() throws Exception {
    var restoreLogger =
        (Logger) LogManager.getLogger(org.hisp.dhis.security.PasswordRestoreAuditListener.class);
    var configuration = restoreLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(restoreLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            restoreLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(restoreLogger.getName(), isolated);
    restoreLogger.getContext().updateLoggers();
    try {
      var proof = restoreProof(false);
      assertTrue(
          userService.restore(
              proof.user(), proof.token(), "fixture-new-restore-password", proof.type()));
      var query =
          AuditQuery.builder()
              .code(Set.of("AE-012"))
              .klass(Set.of(org.hisp.dhis.security.PasswordRestoreAuditListener.class.getName()))
              .build();
      assertTrue(repository.query(query).isEmpty());
      TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = repository.query(query);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("ROLLED_BACK", data.get("outcome").asText());
      assertEquals(proof.user().getUid(), data.get("subjectUid").asText());
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(List.of(message), capture.messages);
      assertEquals(List.of(message), Files.readAllLines(logFile, StandardCharsets.UTF_8));
      assertFalse(row.getData().contains(proof.token()));
      assertFalse(row.getData().contains("fixture-new-restore-password"));
    } finally {
      if (!TestTransaction.isActive()) TestTransaction.start();
      configuration.removeLogger(restoreLogger.getName());
      if (previous != null) configuration.addLogger(restoreLogger.getName(), previous);
      restoreLogger.getContext().updateLoggers();
    }
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void servletSessionDestructionReachesBothSinksAndCleansRegistry(boolean keepContext)
      throws Exception {
    var sessionLogger =
        (Logger) LogManager.getLogger(org.hisp.dhis.security.SessionDestroyedAuditListener.class);
    var configuration = sessionLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(sessionLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            sessionLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(sessionLogger.getName(), isolated);
    sessionLogger.getContext().updateLoggers();
    var servletContext = webApplicationContext.getServletContext();
    String rootKey =
        org.springframework.web.context.WebApplicationContext
            .ROOT_WEB_APPLICATION_CONTEXT_ATTRIBUTE;
    Object previousRoot = servletContext.getAttribute(rootKey);
    var registry =
        webApplicationContext.getBean(
            org.springframework.security.core.session.SessionRegistry.class);
    String privateId = "fixture-private-session-id";
    try {
      servletContext.setAttribute(rootKey, webApplicationContext);
      injectAdminIntoSecurityContext();
      var originalAuth =
          org.springframework.security.core.context.SecurityContextHolder.getContext()
              .getAuthentication();
      var principal = (org.hisp.dhis.user.UserDetails) originalAuth.getPrincipal();
      String uid = principal.getUid();
      var session = new MockHttpSession(servletContext, privateId);
      var publisher =
          webApplicationContext.getBean(
              org.springframework.security.web.session.HttpSessionEventPublisher.class);
      publisher.sessionCreated(new jakarta.servlet.http.HttpSessionEvent(session));
      if (keepContext) {
        var scopedAuth =
            org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                .authenticated(
                    principal, "fixture-private-session-secret", originalAuth.getAuthorities());
        session.setAttribute(
            org.springframework.security.web.context.HttpSessionSecurityContextRepository
                .SPRING_SECURITY_CONTEXT_KEY,
            new org.springframework.security.core.context.SecurityContextImpl(scopedAuth));
      }
      registry.registerNewSession(privateId, principal);
      assertNotNull(registry.getSessionInformation(privateId));
      publisher.sessionDestroyed(new jakarta.servlet.http.HttpSessionEvent(session));
      session.invalidate();
      assertNull(registry.getSessionInformation(privateId));
      var rows =
          repository.query(
              AuditQuery.builder()
                  .code(Set.of("AE-013"))
                  .klass(
                      Set.of(org.hisp.dhis.security.SessionDestroyedAuditListener.class.getName()))
                  .build());
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("OBSERVED", data.get("outcome").asText());
      assertEquals("UNSPECIFIED", data.get("cause").asText());
      assertEquals(keepContext ? 1 : 0, data.get("subjectUids").size());
      if (keepContext) assertEquals(uid, data.get("subjectUids").get(0).asText());
      assertFalse(row.getData().contains(privateId));
      assertFalse(row.getData().contains("fixture-private-session-secret"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(List.of(message), capture.messages);
      assertEquals(List.of(message), Files.readAllLines(logFile, StandardCharsets.UTF_8));
    } finally {
      registry.removeSessionInformation(privateId);
      if (previousRoot == null) servletContext.removeAttribute(rootKey);
      else servletContext.setAttribute(rootKey, previousRoot);
      configuration.removeLogger(sessionLogger.getName());
      if (previous != null) configuration.addLogger(sessionLogger.getName(), previous);
      sessionLogger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void tokenCreationAndRevocationHaveTransactionRecordsInBothSinks(
      boolean http, boolean commitDelete) throws Exception {
    var tokenLogger =
        (Logger) LogManager.getLogger(org.hisp.dhis.security.ApiTokenMutationAuditListener.class);
    var configuration = tokenLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(tokenLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            tokenLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(tokenLogger.getName(), isolated);
    tokenLogger.getContext().updateLoggers();
    String uid = null;
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var service =
          webApplicationContext.getBean(org.hisp.dhis.security.apikey.ApiTokenService.class);
      String plaintext;
      if (http) {
        var created =
            mvc.perform(
                    post("/api/apiTokens")
                        .session(authenticatedSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andReturn();
        var response = mapper.readTree(created.getResponse().getContentAsString()).get("response");
        uid = response.get("uid").asText();
        plaintext = response.get("key").asText();
      } else {
        var pair =
            org.hisp.dhis.security.apikey.ApiKeyTokenGenerator.generatePersonalAccessToken(
                null, System.currentTimeMillis() + 60000, "fixture-private-token-code");
        var token = pair.getApiToken();
        plaintext = new String(pair.getPlaintextToken());
        java.util.Arrays.fill(pair.getPlaintextToken(), '0');
        service.save(token);
        uid = token.getUid();
      }
      injectAdminIntoSecurityContext();
      var token = service.getByUid(uid);
      assertNotNull(token);
      String key = token.getKey();
      // A repeated save of an assigned entity must not generate a second creation event.
      service.save(token);
      hibernateService.flushSession();
      assertTrue(tokenMutationRows().isEmpty());
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(1, tokenMutationRows().size());
      assertTokenMutationRecord(
          tokenMutationRows().get(0), uid, "NEW_ENTITY_SAVE", "COMMITTED", plaintext, key);
      assertEquals(
          1,
          jdbc.queryForObject("SELECT count(*) FROM api_token WHERE uid = ?", Integer.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      if (http) {
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        "/api/apiTokens/" + uid)
                    .session(authenticatedSession))
            .andExpect(status().isOk());
      } else {
        service.delete(service.getByUid(uid));
      }
      hibernateService.flushSession();
      assertEquals(1, tokenMutationRows().size());
      if (commitDelete) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = tokenMutationRows();
      assertEquals(2, rows.size());
      var deleted =
          rows.stream()
              .filter(a -> a.getData().contains("DELETE_REQUEST"))
              .findFirst()
              .orElseThrow();
      assertTokenMutationRecord(
          deleted,
          uid,
          "DELETE_REQUEST",
          commitDelete ? "COMMITTED" : "ROLLED_BACK",
          plaintext,
          key);
      assertEquals(
          commitDelete ? 0 : 1,
          jdbc.queryForObject("SELECT count(*) FROM api_token WHERE uid = ?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(tokenLogger.getName());
      if (previous != null) configuration.addLogger(tokenLogger.getName(), previous);
      tokenLogger.getContext().updateLoggers();
    }
  }

  private void resetCommittedFixtures() {
    if (TestTransaction.isActive()) {
      TestTransaction.flagForRollback();
      TestTransaction.end();
    }
    // This class uses an isolated PostgreSQL Testcontainer. Committed fixtures must not
    // leak into the next test; generic cleanup names legacy tables absent from this schema.
    new TransactionTemplate(transactions)
        .executeWithoutResult(
            status -> {
              var tables =
                  jdbc.queryForList(
                      "SELECT quote_ident(schemaname) || '.' || quote_ident(tablename) FROM pg_tables WHERE schemaname = current_schema() AND tablename <> 'spatial_ref_sys'",
                      String.class);
              assertFalse(tables.isEmpty());
              jdbc.execute("TRUNCATE TABLE " + String.join(",", tables) + " CASCADE");
            });
    webApplicationContext.getBean(org.hisp.dhis.cache.HibernateCacheManager.class).clearCache();
    TestTransaction.start();
  }

  private List<Audit> tokenMutationRows() {
    return repository.query(
        AuditQuery.builder()
            .code(Set.of("AE-014"))
            .klass(Set.of(org.hisp.dhis.security.ApiTokenMutationAuditListener.class.getName()))
            .build());
  }

  private void assertTokenMutationRecord(
      Audit row, String uid, String operation, String outcome, String plaintext, String key)
      throws Exception {
    var data = mapper.readTree(row.getData());
    assertEquals("AE-014", row.getCode());
    assertEquals(uid, data.get("subjectUid").asText());
    assertEquals(getAdminUid(), data.get("actorUid").asText());
    assertEquals(operation, data.get("operation").asText());
    assertEquals(outcome, data.get("outcome").asText());
    assertFalse(row.getData().contains(plaintext));
    assertFalse(row.getData().contains(key));
    assertFalse(row.getData().contains("fixture-private-token-code"));
    String message = "SECURITY_AUDIT_RECORD " + row.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void twoFactorConfigurationHasBothSinkRecordsAndResetRollback(
      boolean privileged, boolean commitReset) throws Exception {
    var factorLogger =
        (Logger) LogManager.getLogger(org.hisp.dhis.security.TwoFactorMutationAuditListener.class);
    var configuration = factorLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(factorLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            factorLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(factorLogger.getName(), isolated);
    factorLogger.getContext().updateLoggers();
    try {
      injectAdminIntoSecurityContext();
      var target = createUserWithAuth("mfaAuditTarget");
      String uid = target.getUid();
      var factors =
          webApplicationContext.getBean(org.hisp.dhis.security.twofa.TwoFactorAuthService.class);
      factors.enrollTOTP2FA(target);
      String seed = target.getSecret();
      assertNotNull(seed);
      assertTrue(twoFactorMutationRows().isEmpty());
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(1, twoFactorMutationRows().size());
      assertTwoFactorMutation(
          "ENROLL_TOTP", uid, getAdminUid(), "NOT_ENABLED", "ENROLLING_TOTP", "COMMITTED", seed);
      assertEquals(
          "ENROLLING_TOTP",
          jdbc.queryForObject(
              "SELECT twofactortype FROM userinfo WHERE uid = ?", String.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      target = userService.getUser(uid);
      String proof = new org.jboss.aerogear.security.otp.Totp(seed).now();
      factors.enable2FA(target, proof, org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(2, twoFactorMutationRows().size());
      assertTwoFactorMutation(
          "ENABLE", uid, getAdminUid(), "ENROLLING_TOTP", "TOTP_ENABLED", "COMMITTED", seed);
      assertEquals(
          "TOTP_ENABLED",
          jdbc.queryForObject(
              "SELECT twofactortype FROM userinfo WHERE uid = ?", String.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      target = userService.getUser(uid);
      String operation;
      String actor;
      if (privileged) {
        operation = "PRIVILEGED_RESET";
        actor = getAdminUid();
        factors.privileged2FADisable(
            org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails(),
            uid,
            e -> fail("Unexpected authorization error"));
      } else {
        operation = "SELF_DISABLE";
        actor = uid;
        injectSecurityContextUser(target);
        factors.disable2FA(target, new org.jboss.aerogear.security.otp.Totp(seed).now());
      }
      assertEquals(2, twoFactorMutationRows().size());
      hibernateService.flushSession();
      if (commitReset) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(3, twoFactorMutationRows().size());
      assertTwoFactorMutation(
          operation,
          uid,
          actor,
          "TOTP_ENABLED",
          "NOT_ENABLED",
          commitReset ? "COMMITTED" : "ROLLED_BACK",
          seed);
      assertEquals(
          commitReset ? "NOT_ENABLED" : "TOTP_ENABLED",
          jdbc.queryForObject(
              "SELECT twofactortype FROM userinfo WHERE uid = ?", String.class, uid));
      assertEquals(
          commitReset,
          jdbc.queryForObject(
              "SELECT secret IS NULL FROM userinfo WHERE uid = ?", Boolean.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(factorLogger.getName());
      if (previous != null) configuration.addLogger(factorLogger.getName(), previous);
      factorLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> twoFactorMutationRows() {
    return repository.query(
        AuditQuery.builder()
            .code(Set.of("AE-015"))
            .klass(Set.of(org.hisp.dhis.security.TwoFactorMutationAuditListener.class.getName()))
            .build());
  }

  private void assertTwoFactorMutation(
      String operation,
      String uid,
      String actor,
      String before,
      String after,
      String outcome,
      String seed)
      throws Exception {
    Audit found = null;
    for (var row : twoFactorMutationRows()) {
      var data = mapper.readTree(row.getData());
      if (operation.equals(data.get("operation").asText())) {
        assertNull(found);
        found = row;
      }
    }
    assertNotNull(found);
    var data = mapper.readTree(found.getData());
    assertEquals(uid, data.get("subjectUid").asText());
    assertEquals(actor, data.get("actorUid").asText());
    assertEquals(before, data.get("previousType").asText());
    assertEquals(after, data.get("resultingType").asText());
    assertEquals(outcome, data.get("outcome").asText());
    assertEquals("STAGED_ACCOUNT_OBJECT", data.get("stateScope").asText());
    assertFalse(found.getData().contains(seed));
    assertFalse(found.getData().contains("mfaAuditTarget"));
    assertFalse(data.has("code"));
    assertFalse(data.has("secret"));
    assertFalse(data.has("email"));
    String message = "SECURITY_AUDIT_RECORD " + found.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void userAccountLifecycleHasBothSinkRecordsAndDeletionRollback(boolean http, boolean commitDelete)
      throws Exception {
    var accountLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.UserAccountMutationAuditListener.class);
    var configuration = accountLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(accountLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            accountLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(accountLogger.getName(), isolated);
    accountLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      org.hisp.dhis.user.User target;
      if (http) {
        String roleUid = getAdminUser().getUserRoles().iterator().next().getUid();
        var body =
            java.util.Map.of(
                "username",
                "auditAccountTarget",
                "firstName",
                "PrivateFirst",
                "surname",
                "PrivateSurname",
                "password",
                "Saf€sEcre1",
                "email",
                "private-account@example.org",
                "userRoles",
                List.of(java.util.Map.of("id", roleUid)));
        mvc.perform(
                post("/api/users")
                    .session(authenticatedSession)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(body)))
            .andExpect(
                result ->
                    assertEquals(
                        201,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
        injectAdminIntoSecurityContext();
        target = userService.getUserByUsername("auditAccountTarget");
      } else {
        target = createUserWithAuth("auditAccountTarget");
      }
      assertNotNull(target);
      String uid = target.getUid();
      String passwordHash = target.getPassword();
      // A repeated save of an existing account is not a second account creation.
      userService.addUser(target);
      hibernateService.flushSession();
      assertTrue(userAccountRows(uid).isEmpty());
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(1, userAccountRows(uid).size());
      assertUserAccountRecord(
          userAccountRows(uid).get(0), uid, "AE-016", "NEW_ENTITY_SAVE", "COMMITTED", passwordHash);
      assertEquals(
          1,
          jdbc.queryForObject("SELECT count(*) FROM userinfo WHERE uid = ?", Integer.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      if (http)
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        "/api/users/" + uid)
                    .session(authenticatedSession))
            .andExpect(status().isOk());
      else userService.deleteUser(userService.getUser(uid));
      hibernateService.flushSession();
      assertEquals(1, userAccountRows(uid).size());
      if (commitDelete) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = userAccountRows(uid);
      assertEquals(2, rows.size());
      var deleted =
          rows.stream().filter(a -> "AE-018".equals(a.getCode())).findFirst().orElseThrow();
      assertUserAccountRecord(
          deleted,
          uid,
          "AE-018",
          "DELETE_REQUEST",
          commitDelete ? "COMMITTED" : "ROLLED_BACK",
          passwordHash);
      assertEquals(
          commitDelete ? 0 : 1,
          jdbc.queryForObject("SELECT count(*) FROM userinfo WHERE uid = ?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(accountLogger.getName());
      if (previous != null) configuration.addLogger(accountLogger.getName(), previous);
      accountLogger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void sqlAccountCopiesHaveBothSinkCreationCompletionRecords(
      boolean replicate, boolean commitCreate) throws Exception {
    var accountLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.UserAccountMutationAuditListener.class);
    var configuration = accountLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(accountLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            accountLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(accountLogger.getName(), isolated);
    accountLogger.getContext().updateLoggers();
    try {
      injectAdminIntoSecurityContext();
      var source =
          addUser(
              "accountcopysource",
              user -> {
                user.setFirstName("PrivateAccountCopyFirst");
                user.setSurname("PrivateAccountCopySurname");
                user.setEmail("private-account-copy@example.org");
                user.getUserRoles().addAll(getAdminUser().getUserRoles());
                userService.encodeAndSetPassword(user, "Saf€sEcre1");
              });
      String sourceUid = source.getUid();
      String sourceHash = source.getPassword();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      String targetUid;
      String targetHash;
      var store = webApplicationContext.getBean(org.hisp.dhis.user.UserStore.class);
      if (replicate) {
        var target =
            userService.replicateUser(
                userService.getUser(sourceUid), "auditSqlAccountReplica", "Saf€sEcre1");
        targetUid = target.getUid();
        targetHash = target.getPassword();
        // An assigned-ID save must not add another creation event.
        userService.addUser(target);
      } else {
        var targetId = org.hisp.dhis.common.UID.generate();
        targetUid = targetId.getValue();
        targetHash = sourceHash;
        assertEquals(
            1,
            store.insertUserCopy(
                org.hisp.dhis.common.UID.of(sourceUid),
                targetId,
                java.util.UUID.randomUUID(),
                "auditSqlAccountReplica",
                targetHash,
                org.hisp.dhis.common.UID.of(getAdminUid())));
      }
      var missingTarget = org.hisp.dhis.common.UID.generate();
      assertEquals(
          0,
          store.insertUserCopy(
              org.hisp.dhis.common.UID.generate(),
              missingTarget,
              java.util.UUID.randomUUID(),
              "auditMissingAccountReplica",
              sourceHash,
              org.hisp.dhis.common.UID.of(getAdminUid())));
      hibernateService.flushSession();
      assertTrue(userAccountRows(targetUid).isEmpty());
      assertTrue(userAccountRows(missingTarget.getValue()).isEmpty());
      if (commitCreate) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = userAccountRows(targetUid);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      assertUserAccountRecord(
          row,
          targetUid,
          "AE-016",
          "SQL_COPY_INSERT",
          commitCreate ? "COMMITTED" : "ROLLED_BACK",
          sourceHash);
      var data = mapper.readTree(row.getData());
      assertEquals("SQL_COPY_INSERT_RESULT", data.get("stateScope").asText());
      assertEquals(sourceUid, data.get("sourceSubjectUid").asText());
      assertEquals(1, data.get("affectedRows").asInt());
      assertEquals("ACTING_USER_UID_ARGUMENT", data.get("actorSource").asText());
      assertEquals("NEW_USER_UID_ARGUMENT", data.get("targetSource").asText());
      assertEquals("SOURCE_USER_UID_ARGUMENT", data.get("sourceSubjectSource").asText());
      assertFalse(row.getData().contains(targetHash));
      assertFalse(row.getData().contains("PrivateAccountCopy"));
      assertFalse(row.getData().contains("private-account-copy@example.org"));
      assertFalse(row.getData().contains("auditSqlAccountReplica"));
      assertTrue(userAccountRows(missingTarget.getValue()).isEmpty());
      assertEquals(
          commitCreate ? 1 : 0,
          jdbc.queryForObject(
              "SELECT count(*) FROM userinfo WHERE uid=?", Integer.class, targetUid));
      assertEquals(
          0,
          jdbc.queryForObject(
              "SELECT count(*) FROM userinfo WHERE uid=?",
              Integer.class,
              missingTarget.getValue()));
      assertEquals(
          sourceHash,
          jdbc.queryForObject(
              "SELECT password FROM userinfo WHERE uid=?", String.class, sourceUid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(accountLogger.getName());
      if (previous != null) configuration.addLogger(accountLogger.getName(), previous);
      accountLogger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void httpReplicationHasAccountAndRoleRecordsInBothSinks(boolean commitCreate) throws Exception {
    var prior = captureSqlMutationLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var source =
          addUser(
              "httpreplicasource",
              user -> {
                user.setFirstName("PrivateHttpCopyFirst");
                user.setSurname("PrivateHttpCopySurname");
                user.setEmail("private-http-copy@example.org");
                user.getUserRoles().addAll(getAdminUser().getUserRoles());
                userService.encodeAndSetPassword(user, "Saf€sEcre1");
              });
      String sourceUid = source.getUid();
      String sourceHash = source.getPassword();
      var expectedRoleUids =
          source.getUserRoles().stream()
              .map(org.hisp.dhis.user.UserRole::getUid)
              .collect(java.util.stream.Collectors.toSet());
      assertFalse(expectedRoleUids.isEmpty());
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var response =
          mvc.perform(
                  post("/api/users/" + sourceUid + "/replica")
                      .session(authenticatedSession)
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(
                          mapper.writeValueAsString(
                              java.util.Map.of(
                                  "username", "auditHttpReplica", "password", "Saf€sEcre1"))))
              .andExpect(
                  result ->
                      assertEquals(
                          201,
                          result.getResponse().getStatus(),
                          result.getResponse().getContentAsString()))
              .andReturn();
      assertTrue(response.getResponse().getContentAsString().contains("User replica created"));
      injectAdminIntoSecurityContext();
      var target = userService.getUserByUsername("auditHttpReplica");
      assertNotNull(target);
      String targetUid = target.getUid();
      String targetHash = target.getPassword();
      hibernateService.flushSession();
      assertTrue(userAccountRows(targetUid).isEmpty());
      assertTrue(copiedRoleAssignmentRows(targetUid).isEmpty());
      if (commitCreate) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var accountRows = userAccountRows(targetUid);
      assertEquals(1, accountRows.size());
      String outcome = commitCreate ? "COMMITTED" : "ROLLED_BACK";
      assertUserAccountRecord(
          accountRows.get(0), targetUid, "AE-016", "SQL_COPY_INSERT", outcome, sourceHash);
      assertHttpReplicationPayload(
          accountRows.get(0), sourceUid, targetUid, outcome, sourceHash, targetHash);
      var roleRows = copiedRoleAssignmentRows(targetUid);
      assertEquals(expectedRoleUids.size(), roleRows.size());
      var actual = new java.util.HashSet<String>();
      for (var row : roleRows) {
        var data = mapper.readTree(row.getData());
        assertEquals("SQL_COPY_RETURNED_ROW", data.get("stateScope").asText());
        assertEquals(1, data.get("addedRoleUids").size());
        assertTrue(actual.add(data.get("addedRoleUids").get(0).asText()));
        assertHttpReplicationPayload(row, sourceUid, targetUid, outcome, sourceHash, targetHash);
      }
      assertEquals(expectedRoleUids, actual);
      for (String roleUid : expectedRoleUids) {
        assertEquals(1, membershipRoleCount(sourceUid, roleUid));
        assertEquals(commitCreate ? 1 : 0, membershipRoleCount(targetUid, roleUid));
      }
      assertEquals(
          commitCreate ? 1 : 0,
          jdbc.queryForObject(
              "SELECT count(*) FROM userinfo WHERE uid=?", Integer.class, targetUid));
    } finally {
      resetCommittedFixtures();
      restoreSqlMutationLoggers(prior);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {
        "NO_USERNAME",
        "NO_PASSWORD",
        "DUPLICATE_USERNAME",
        "WEAK_PASSWORD",
        "NO_AUTHORITY"
      })
  void rejectedHttpReplicationDoesNotProduceSuccessfulSqlMutationRecords(String rejection)
      throws Exception {
    var prior = captureSqlMutationLoggers();
    try {
      injectAdminIntoSecurityContext();
      var source = createUserWithAuth("httpRejectedSource");
      String sourceUid = source.getUid();
      var limited = createUserWithAuth("httpLimitedReplica", "F_USER_VIEW");
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var loginResult =
          "NO_AUTHORITY".equals(rejection)
              ? login(limited.getUsername(), "district", 200)
              : login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      var body = new java.util.HashMap<String, String>();
      body.put("username", "auditHttpRejectedReplica");
      body.put("password", "Saf€sEcre1");
      switch (rejection) {
        case "NO_USERNAME" -> body.remove("username");
        case "NO_PASSWORD" -> body.remove("password");
        case "DUPLICATE_USERNAME" -> body.put("username", source.getUsername());
        case "WEAK_PASSWORD" -> body.put("password", "short");
      }
      int initialUsers = jdbc.queryForObject("SELECT count(*) FROM userinfo", Integer.class);
      mvc.perform(
              post("/api/users/" + sourceUid + "/replica")
                  .session(authenticatedSession)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(mapper.writeValueAsString(body)))
          .andExpect(
              result ->
                  assertEquals(
                      "NO_AUTHORITY".equals(rejection) ? 403 : 409,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      injectAdminIntoSecurityContext();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(
          initialUsers, jdbc.queryForObject("SELECT count(*) FROM userinfo", Integer.class));
      assertEquals(
          0,
          jdbc.queryForObject(
              "SELECT count(*) FROM userinfo WHERE username=?",
              Integer.class,
              "auditHttpRejectedReplica"));
      assertTrue(
          repository
              .query(
                  AuditQuery.builder()
                      .code(Set.of("AE-016"))
                      .klass(
                          Set.of(
                              org.hisp.dhis.security.UserAccountMutationAuditListener.class
                                  .getName()))
                      .build())
              .stream()
              .noneMatch(row -> "SQL_COPY_INSERT".equals(row.getAttributes().get("operation"))));
      assertTrue(
          repository
              .query(
                  AuditQuery.builder()
                      .code(Set.of("AE-022"))
                      .klass(
                          Set.of(
                              org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class
                                  .getName()))
                      .build())
              .stream()
              .noneMatch(
                  row -> "SQL_COPY_RETURNED_ROW".equals(row.getAttributes().get("stateScope"))));
      assertTrue(
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .noneMatch(
                  line ->
                      line.contains("SQL_COPY_INSERT") || line.contains("SQL_COPY_RETURNED_ROW")));
    } finally {
      resetCommittedFixtures();
      restoreSqlMutationLoggers(prior);
    }
  }

  private java.util.Map<String, org.apache.logging.log4j.core.config.LoggerConfig>
      captureSqlMutationLoggers() {
    var config = logger.getContext().getConfiguration();
    var prior = new java.util.HashMap<String, org.apache.logging.log4j.core.config.LoggerConfig>();
    for (Class<?> type :
        List.of(
            org.hisp.dhis.security.UserAccountMutationAuditListener.class,
            org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class)) {
      String name = type.getName();
      prior.put(name, config.getLoggers().get(name));
      var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
      isolated.addAppender(capture, null, null);
      isolated.addAppender(logFileAppender, null, null);
      config.addLogger(name, isolated);
    }
    logger.getContext().updateLoggers();
    return prior;
  }

  private void restoreSqlMutationLoggers(
      java.util.Map<String, org.apache.logging.log4j.core.config.LoggerConfig> prior) {
    var config = logger.getContext().getConfiguration();
    prior.forEach(
        (name, originalConfig) -> {
          config.removeLogger(name);
          if (originalConfig != null) config.addLogger(name, originalConfig);
        });
    logger.getContext().updateLoggers();
  }

  private void assertHttpReplicationPayload(
      Audit row,
      String sourceUid,
      String targetUid,
      String outcome,
      String sourceHash,
      String targetHash)
      throws Exception {
    var data = mapper.readTree(row.getData());
    assertEquals(sourceUid, data.get("sourceSubjectUid").asText());
    assertEquals(targetUid, data.get("subjectUid").asText());
    assertEquals(outcome, data.get("outcome").asText());
    assertEquals(1, data.get("affectedRows").asInt());
    assertFalse(row.getData().contains(sourceHash));
    assertFalse(row.getData().contains(targetHash));
    assertFalse(row.getData().contains("PrivateHttpCopy"));
    assertFalse(row.getData().contains("private-http-copy@example.org"));
    assertFalse(row.getData().contains("auditHttpReplica"));
    assertFalse(row.getData().contains("Saf€sEcre1"));
    String message = "SECURITY_AUDIT_RECORD " + row.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
  }

  private List<Audit> userAccountRows(String uid) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-016", "AE-018"))
                .klass(
                    Set.of(org.hisp.dhis.security.UserAccountMutationAuditListener.class.getName()))
                .build())
        .stream()
        .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
        .toList();
  }

  private void assertUserAccountRecord(
      Audit row, String uid, String eventId, String operation, String outcome, String passwordHash)
      throws Exception {
    var data = mapper.readTree(row.getData());
    assertEquals(eventId, row.getCode());
    assertEquals(uid, data.get("subjectUid").asText());
    assertEquals(getAdminUid(), data.get("actorUid").asText());
    assertEquals(operation, data.get("operation").asText());
    assertEquals(outcome, data.get("outcome").asText());
    assertFalse(row.getData().contains(passwordHash));
    assertFalse(row.getData().contains("Saf€sEcre1"));
    assertFalse(row.getData().contains("auditAccountTarget"));
    assertFalse(row.getData().contains("private-account@example.org"));
    assertFalse(row.getData().contains("PrivateFirst"));
    assertFalse(row.getData().contains("PrivateSurname"));
    assertFalse(data.has("password"));
    assertFalse(data.has("secret"));
    assertFalse(data.has("email"));
    String message = "SECURITY_AUDIT_RECORD " + row.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "HTTP,true",
    "HTTP,false",
    "UPDATE,true",
    "UPDATE,false",
    "MERGE,true",
    "MERGE,false",
    "NO_ACL,true",
    "NO_ACL,false"
  })
  void accountProfileUpdatesHaveBothSinkCompletionRecords(String path, boolean commitUpdate)
      throws Exception {
    var accountLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.UserAccountMutationAuditListener.class);
    var configuration = accountLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(accountLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            accountLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(accountLogger.getName(), isolated);
    accountLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var target = createUserWithAuth("auditAccountUpdateTarget");
      String uid = target.getUid();
      String oldName = target.getFirstName();
      String hash = target.getPassword();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertTrue(userAccountUpdateRows(uid).isEmpty());
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      target = userService.getUser(uid);
      if ("HTTP".equals(path)) {
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/users/" + uid)
                    .session(authenticatedSession)
                    .contentType("application/json-patch+json")
                    .content(
                        mapper.writeValueAsString(
                            List.of(
                                java.util.Map.of(
                                    "op",
                                    "replace",
                                    "path",
                                    "/firstName",
                                    "value",
                                    "PrivateUpdatedField")))))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      } else {
        var store = webApplicationContext.getBean(org.hisp.dhis.user.UserStore.class);
        if ("MERGE".equals(path)) entityManager.detach(target);
        target.setFirstName("PrivateUpdatedField");
        switch (path) {
          case "UPDATE" ->
              userService.updateUser(
                  target, org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
          case "MERGE" ->
              store.merge(target, org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
          case "NO_ACL" -> store.updateNoAcl(target);
          default -> fail("Unexpected fixture path");
        }
      }
      hibernateService.flushSession();
      assertTrue(userAccountUpdateRows(uid).isEmpty());
      if (commitUpdate) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = userAccountUpdateRows(uid);
      assertEquals(1, rows.size());
      assertUserAccountRecord(
          rows.get(0),
          uid,
          "AE-017",
          "UPDATE_REQUEST",
          commitUpdate ? "COMMITTED" : "ROLLED_BACK",
          hash);
      assertFalse(rows.get(0).getData().contains("auditAccountUpdateTarget"));
      assertFalse(rows.get(0).getData().contains("PrivateUpdatedField"));
      assertEquals(
          commitUpdate ? "PrivateUpdatedField" : oldName,
          jdbc.queryForObject("SELECT firstname FROM userinfo WHERE uid = ?", String.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(accountLogger.getName());
      if (previous != null) configuration.addLogger(accountLogger.getName(), previous);
      accountLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> userAccountUpdateRows(String uid) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-017"))
                .klass(
                    Set.of(org.hisp.dhis.security.UserAccountMutationAuditListener.class.getName()))
                .build())
        .stream()
        .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
        .toList();
  }

  @Test
  void tokenMetadataUpdateIsNotCreationOrRevocation() throws Exception {
    var tokenLogger =
        (Logger) LogManager.getLogger(org.hisp.dhis.security.ApiTokenMutationAuditListener.class);
    var configuration = tokenLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(tokenLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            tokenLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(tokenLogger.getName(), isolated);
    tokenLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      var created =
          mvc.perform(
                  post("/api/apiTokens")
                      .session(authenticatedSession)
                      .contentType(MediaType.APPLICATION_JSON)
                      .content("{}"))
              .andExpect(status().isCreated())
              .andReturn();
      String uid =
          mapper
              .readTree(created.getResponse().getContentAsString())
              .get("response")
              .get("uid")
              .asText();
      mvc.perform(
              org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                      "/api/apiTokens/" + uid)
                  .session(authenticatedSession)
                  .contentType("application/json-patch+json")
                  .content(
                      mapper.writeValueAsString(
                          List.of(
                              java.util.Map.of(
                                  "op", "replace", "path", "/version", "value", 333)))))
          .andExpect(
              result ->
                  assertEquals(
                      200,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(
          333,
          jdbc.queryForObject("SELECT version FROM api_token WHERE uid = ?", Integer.class, uid));
      var rows = tokenMutationRows();
      assertEquals(1, rows.size());
      assertEquals(
          "NEW_ENTITY_SAVE", mapper.readTree(rows.get(0).getData()).get("operation").asText());
      String message = "SECURITY_AUDIT_RECORD " + rows.get(0).getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(tokenLogger.getName());
      if (previous != null) configuration.addLogger(tokenLogger.getName(), previous);
      tokenLogger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "ROLE,true,true",
    "ROLE,true,false",
    "ROLE,false,true",
    "ROLE,false,false",
    "GROUP,true,true",
    "GROUP,true,false",
    "GROUP,false,true",
    "GROUP,false,false"
  })
  void roleGroupCrudHasBothSinkRecordsAndRollback(String kind, boolean http, boolean commitChanges)
      throws Exception {
    var accessLogger =
        (Logger) LogManager.getLogger(org.hisp.dhis.security.UserAccessMutationAuditListener.class);
    var configuration = accessLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(accessLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            accessLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(accessLogger.getName(), isolated);
    accessLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      boolean role = "ROLE".equals(kind);
      String originalName = role ? "PrivateRoleName" : "PrivateGroupName";
      String updatedName = role ? "PrivateUpdatedRole" : "PrivateUpdatedGroup";
      String route = role ? "/api/userRoles" : "/api/userGroups";
      String table = role ? "userrole" : "usergroup";
      var groups = webApplicationContext.getBean(org.hisp.dhis.user.UserGroupService.class);
      org.hisp.dhis.common.IdentifiableObject object;
      if (http) {
        var body = new java.util.LinkedHashMap<String, Object>();
        body.put("name", originalName);
        if (role) body.put("authorities", List.of("F_USER_ADD"));
        mvc.perform(
                post(route)
                    .session(authenticatedSession)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(body)))
            .andExpect(
                result ->
                    assertEquals(
                        201,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
        injectAdminIntoSecurityContext();
        object =
            role
                ? manager.getByName(org.hisp.dhis.user.UserRole.class, originalName)
                : manager.getByName(org.hisp.dhis.user.UserGroup.class, originalName);
      } else if (role) {
        var created = new org.hisp.dhis.user.UserRole();
        created.setName(originalName);
        created.getAuthorities().add("F_USER_ADD");
        userService.addUserRole(created);
        object = created;
      } else {
        var created = new org.hisp.dhis.user.UserGroup();
        created.setName(originalName);
        groups.addUserGroup(created);
        object = created;
      }
      assertNotNull(object);
      String uid = object.getUid();
      hibernateService.flushSession();
      assertTrue(accessMutationRows(uid).isEmpty());
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(1, accessMutationRows(uid).size());
      assertAccessMutation(uid, kind, "NEW_ENTITY_SAVE", "COMMITTED");
      assertEquals(
          originalName,
          jdbc.queryForObject("SELECT name FROM " + table + " WHERE uid = ?", String.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      object = role ? userService.getUserRole(uid) : groups.getUserGroup(uid);
      if (http) {
        var patches = new ArrayList<java.util.Map<String, Object>>();
        patches.add(java.util.Map.of("op", "replace", "path", "/name", "value", updatedName));
        if (role)
          patches.add(
              java.util.Map.of(
                  "op", "replace", "path", "/authorities", "value", List.of("F_USER_DELETE")));
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        route + "/" + uid)
                    .session(authenticatedSession)
                    .contentType("application/json-patch+json")
                    .content(mapper.writeValueAsString(patches)))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      } else {
        object.setName(updatedName);
        if (role) {
          ((org.hisp.dhis.user.UserRole) object).setAuthorities(Set.of("F_USER_DELETE"));
          userService.updateUserRole((org.hisp.dhis.user.UserRole) object);
        } else groups.updateUserGroup((org.hisp.dhis.user.UserGroup) object);
      }
      hibernateService.flushSession();
      assertEquals(1, accessMutationRows(uid).size());
      if (commitChanges) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(2, accessMutationRows(uid).size());
      assertAccessMutation(
          uid, kind, "UPDATE_REQUEST", commitChanges ? "COMMITTED" : "ROLLED_BACK");
      assertEquals(
          commitChanges ? updatedName : originalName,
          jdbc.queryForObject("SELECT name FROM " + table + " WHERE uid = ?", String.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      object = role ? userService.getUserRole(uid) : groups.getUserGroup(uid);
      if (http)
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        route + "/" + uid)
                    .session(authenticatedSession))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      else if (role) manager.delete(object);
      else groups.deleteUserGroup((org.hisp.dhis.user.UserGroup) object);
      hibernateService.flushSession();
      assertEquals(2, accessMutationRows(uid).size());
      if (commitChanges) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(3, accessMutationRows(uid).size());
      assertAccessMutation(
          uid, kind, "DELETE_REQUEST", commitChanges ? "COMMITTED" : "ROLLED_BACK");
      assertEquals(
          commitChanges ? 0 : 1,
          jdbc.queryForObject(
              "SELECT count(*) FROM " + table + " WHERE uid = ?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(accessLogger.getName());
      if (previous != null) configuration.addLogger(accessLogger.getName(), previous);
      accessLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> accessMutationRows(String uid) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-020", "AE-021"))
                .klass(
                    Set.of(org.hisp.dhis.security.UserAccessMutationAuditListener.class.getName()))
                .build())
        .stream()
        .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
        .toList();
  }

  private void assertAccessMutation(String uid, String kind, String operation, String outcome)
      throws Exception {
    Audit found = null;
    for (var row : accessMutationRows(uid)) {
      if (operation.equals(mapper.readTree(row.getData()).get("operation").asText())) {
        assertNull(found);
        found = row;
      }
    }
    assertNotNull(found);
    var data = mapper.readTree(found.getData());
    assertEquals("ROLE".equals(kind) ? "AE-020" : "AE-021", found.getCode());
    assertEquals(
        "ROLE".equals(kind) ? "USER_ROLE" : "USER_GROUP", data.get("subjectKind").asText());
    assertEquals(uid, data.get("subjectUid").asText());
    assertEquals(getAdminUid(), data.get("actorUid").asText());
    assertEquals(outcome, data.get("outcome").asText());
    assertFalse(found.getData().contains("PrivateRoleName"));
    assertFalse(found.getData().contains("PrivateGroupName"));
    assertFalse(found.getData().contains("PrivateUpdatedRole"));
    assertFalse(found.getData().contains("PrivateUpdatedGroup"));
    assertFalse(found.getData().contains("F_USER_ADD"));
    assertFalse(found.getData().contains("F_USER_DELETE"));
    assertFalse(data.has("authorities"));
    assertFalse(data.has("members"));
    String message = "SECURITY_AUDIT_RECORD " + found.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "HTTP,true,true",
    "HTTP,true,false",
    "HTTP,false,true",
    "HTTP,false,false",
    "UPDATE,true,true",
    "UPDATE,true,false",
    "UPDATE,false,true",
    "UPDATE,false,false",
    "MERGE,true,true",
    "MERGE,true,false",
    "MERGE,false,true",
    "MERGE,false,false",
    "NO_ACL,true,true",
    "NO_ACL,true,false",
    "NO_ACL,false,true",
    "NO_ACL,false,false"
  })
  void accountDisabledFlagUsesHibernateCompletionSnapshots(
      String path, boolean disabled, boolean commitChange) throws Exception {
    var statusLogger =
        (Logger) LogManager.getLogger(org.hisp.dhis.security.UserAccountStatusAuditListener.class);
    var configuration = statusLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(statusLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            statusLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(statusLogger.getName(), isolated);
    statusLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var target =
          addUser(
              "statusaudit",
              user -> {
                user.setFirstName("PrivateStatusFirst");
                user.setSurname("PrivateStatusSurname");
                user.setEmail("private-status@example.org");
                user.setDisabled(!disabled);
                user.getUserRoles().addAll(getAdminUser().getUserRoles());
                userService.encodeAndSetPassword(user, "PrivateStatusPass1!");
              });
      String uid = target.getUid();
      String hash = target.getPassword();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertTrue(accountStatusRows(uid).isEmpty());
      assertEquals(
          !disabled,
          jdbc.queryForObject("SELECT disabled FROM userinfo WHERE uid = ?", Boolean.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      target = userService.getUser(uid);
      if ("HTTP".equals(path)) {
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/users/" + uid)
                    .session(authenticatedSession)
                    .contentType("application/json-patch+json")
                    .content(
                        mapper.writeValueAsString(
                            List.of(
                                java.util.Map.of(
                                    "op", "replace", "path", "/disabled", "value", disabled)))))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
        // A test-managed transaction commits after MockMvc has cleared the request context.
        injectAdminIntoSecurityContext();
      } else {
        var store = webApplicationContext.getBean(org.hisp.dhis.user.UserStore.class);
        if ("MERGE".equals(path)) entityManager.detach(target);
        target.setDisabled(disabled);
        switch (path) {
          case "UPDATE" ->
              userService.updateUser(
                  target, org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
          case "MERGE" ->
              store.merge(target, org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
          case "NO_ACL" -> store.updateNoAcl(target);
          default -> fail("Unexpected fixture path");
        }
      }
      hibernateService.flushSession();
      assertTrue(accountStatusRows(uid).isEmpty());
      if (commitChange) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = accountStatusRows(uid);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("AE-019", row.getCode());
      assertEquals(getAdminUid(), data.get("actorUid").asText());
      assertEquals(!disabled, data.get("previousDisabled").asBoolean());
      assertEquals(disabled, data.get("newDisabled").asBoolean());
      assertEquals(disabled ? "DISABLE_UPDATE" : "ENABLE_UPDATE", data.get("operation").asText());
      assertEquals(
          commitChange ? "COMMITTED" : "COMMIT_NOT_CONFIRMED", data.get("outcome").asText());
      assertEquals(
          commitChange ? disabled : !disabled,
          jdbc.queryForObject("SELECT disabled FROM userinfo WHERE uid = ?", Boolean.class, uid));
      assertFalse(row.getData().contains(hash));
      assertFalse(row.getData().contains("PrivateStatusPass1!"));
      assertFalse(row.getData().contains("PrivateStatusFirst"));
      assertFalse(row.getData().contains("PrivateStatusSurname"));
      assertFalse(row.getData().contains("private-status@example.org"));
      assertFalse(row.getData().contains("usernamestatusaudit"));
      assertFalse(data.has("password"));
      assertFalse(data.has("secret"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(statusLogger.getName());
      if (previous != null) configuration.addLogger(statusLogger.getName(), previous);
      statusLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> accountStatusRows(String uid) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-019"))
                .klass(
                    Set.of(org.hisp.dhis.security.UserAccountStatusAuditListener.class.getName()))
                .build())
        .stream()
        .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
        .toList();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "ADD_SERVICE,true,true",
    "ADD_SERVICE,true,false",
    "REPLACE_SERVICE,true,true",
    "REPLACE_SERVICE,true,false",
    "REPLACE_SERVICE,false,true",
    "REPLACE_SERVICE,false,false",
    "STORE,true,true",
    "STORE,true,false",
    "STORE,false,true",
    "STORE,false,false"
  })
  void positiveGroupMembershipSqlChangesHaveBothSinkCompletionRecords(
      String path, boolean add, boolean commitChange) throws Exception {
    var membershipLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.GroupMembershipMutationAuditListener.class);
    var configuration = membershipLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(membershipLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            membershipLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(membershipLogger.getName(), isolated);
    membershipLogger.getContext().updateLoggers();
    try {
      injectAdminIntoSecurityContext();
      var member = createUserWithAuth("privateMembershipUser");
      String userUid = member.getUid();
      var group = new org.hisp.dhis.user.UserGroup();
      group.setName("PrivateMembershipGroup");
      if (!add) group.getMembers().add(member);
      var groups = webApplicationContext.getBean(org.hisp.dhis.user.UserGroupService.class);
      groups.addUserGroup(group);
      String groupUid = group.getUid();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertTrue(groupMembershipRows(userUid, groupUid).isEmpty());
      assertEquals(add ? 0 : 1, membershipCount(userUid, groupUid));
      // ORM creation is a separate baseline path; load its inverse collection from the database.
      webApplicationContext.getBean(org.hisp.dhis.cache.HibernateCacheManager.class).clearCache();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      member = userService.getUser(userUid);
      var store = webApplicationContext.getBean(org.hisp.dhis.user.UserGroupStore.class);
      var actor = org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails();
      var groupId = org.hisp.dhis.common.UID.of(groupUid);
      var userId = org.hisp.dhis.common.UID.of(userUid);
      var actorId = org.hisp.dhis.common.UID.of(actor.getUid());
      for (int repeat = 0; repeat < 2; repeat++) {
        switch (path) {
          case "ADD_SERVICE" -> groups.addUserToGroups(member, List.of(groupUid), actor);
          case "REPLACE_SERVICE" ->
              groups.updateUserGroups(member, add ? List.of(groupId) : List.of(), actor);
          case "STORE" -> {
            boolean changed =
                add
                    ? store.addMember(groupId, userId, actorId)
                    : store.removeMember(groupId, userId, actorId);
            assertEquals(repeat == 0, changed);
          }
          default -> fail("Unexpected fixture path");
        }
      }
      hibernateService.flushSession();
      assertTrue(groupMembershipRows(userUid, groupUid).isEmpty());
      if (commitChange) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = groupMembershipRows(userUid, groupUid);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("AE-022", row.getCode());
      assertEquals(userUid, data.get("subjectUid").asText());
      assertEquals(groupUid, data.get("groupUid").asText());
      assertEquals(getAdminUid(), data.get("actorUid").asText());
      assertEquals(add ? "ADD_MEMBER" : "REMOVE_MEMBER", data.get("operation").asText());
      assertEquals(1, data.get("affectedRows").asInt());
      assertEquals("USER_GROUP", data.get("membershipKind").asText());
      assertEquals(commitChange ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
      assertEquals(
          commitChange ? (add ? 1 : 0) : (add ? 0 : 1), membershipCount(userUid, groupUid));
      assertFalse(row.getData().contains("privateMembershipUser"));
      assertFalse(row.getData().contains("PrivateMembershipGroup"));
      assertFalse(data.has("members"));
      assertFalse(data.has("password"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(membershipLogger.getName());
      if (previous != null) configuration.addLogger(membershipLogger.getName(), previous);
      membershipLogger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void bulkGroupMembershipDeletionHasExactPairCompletionRecords(
      boolean deleteUser, boolean commitChange) throws Exception {
    var membershipLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.GroupMembershipMutationAuditListener.class);
    var configuration = membershipLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(membershipLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            membershipLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(membershipLogger.getName(), isolated);
    membershipLogger.getContext().updateLoggers();
    try {
      injectAdminIntoSecurityContext();
      var member = createUserWithAuth("privateBulkMembershipUser");
      String uid = member.getUid();
      var groups = webApplicationContext.getBean(org.hisp.dhis.user.UserGroupService.class);
      var groupUids = new ArrayList<String>();
      for (int n = 0; n < 2; n++) {
        var group = new org.hisp.dhis.user.UserGroup();
        group.setName("PrivateBulkGroup" + n);
        group.getMembers().add(member);
        groups.addUserGroup(group);
        groupUids.add(group.getUid());
      }
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      for (String groupUid : groupUids) {
        assertEquals(1, membershipCount(uid, groupUid));
        assertTrue(groupMembershipRows(uid, groupUid).isEmpty());
      }
      webApplicationContext.getBean(org.hisp.dhis.cache.HibernateCacheManager.class).clearCache();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var store = webApplicationContext.getBean(org.hisp.dhis.user.UserGroupStore.class);
      if (deleteUser) userService.deleteUser(userService.getUser(uid));
      else store.removeAllMemberships(org.hisp.dhis.common.UID.of(uid));
      // A repeated bulk delete with no remaining pair rows adds no change record.
      store.removeAllMemberships(org.hisp.dhis.common.UID.of(uid));
      hibernateService.flushSession();
      for (String groupUid : groupUids) assertTrue(groupMembershipRows(uid, groupUid).isEmpty());
      if (commitChange) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      for (String groupUid : groupUids) {
        var rows = groupMembershipRows(uid, groupUid);
        assertEquals(1, rows.size());
        var row = rows.get(0);
        var data = mapper.readTree(row.getData());
        assertEquals("REMOVE_ALL_MEMBERSHIPS", data.get("operation").asText());
        assertEquals(1, data.get("affectedRows").asInt());
        assertEquals("NOT_SUPPLIED_BY_BULK_OPERATION", data.get("actorSource").asText());
        assertFalse(data.has("actorUid"));
        assertEquals(commitChange ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
        assertFalse(row.getData().contains("PrivateBulkGroup"));
        assertFalse(row.getData().contains("privateBulkMembershipUser"));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
        assertEquals(commitChange ? 0 : 1, membershipCount(uid, groupUid));
      }
      assertEquals(
          deleteUser && commitChange ? 0 : 1,
          jdbc.queryForObject("SELECT count(*) FROM userinfo WHERE uid=?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(membershipLogger.getName());
      if (previous != null) configuration.addLogger(membershipLogger.getName(), previous);
      membershipLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> groupMembershipRows(String userUid, String groupUid) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-022"))
                .klass(
                    Set.of(
                        org.hisp.dhis.security.GroupMembershipMutationAuditListener.class
                            .getName()))
                .build())
        .stream()
        .filter(
            a ->
                userUid.equals(a.getAttributes().get("subjectUid"))
                    && groupUid.equals(a.getAttributes().get("groupUid")))
        .toList();
  }

  private int membershipCount(String userUid, String groupUid) {
    return jdbc.queryForObject(
        "SELECT count(*) FROM usergroupmembers m JOIN userinfo u ON u.userinfoid=m.userid JOIN usergroup g ON g.usergroupid=m.usergroupid WHERE u.uid=? AND g.uid=?",
        Integer.class,
        userUid,
        groupUid);
  }

  private MvcResult login(String password, int expectedStatus) throws Exception {
    return login("admin", password, expectedStatus);
  }

  private MvcResult login(String username, String password, int expectedStatus) throws Exception {
    return mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    mapper.writeValueAsString(
                        java.util.Map.of("username", username, "password", password)))
                .header("X-Forwarded-For", "198.51.100.99")
                .with(
                    request -> {
                      request.setRemoteAddr("203.0.113.24");
                      return request;
                    }))
        .andExpect(status().is(expectedStatus))
        .andReturn();
  }

  private void assertBoth(String eventId, String outcome) throws Exception {
    assertBoth(eventId, outcome, "admin");
  }

  private void assertBoth(String eventId, String outcome, String actor) throws Exception {
    List<Audit> rows =
        repository.query(
            AuditQuery.builder()
                .code(Set.of(eventId))
                .klass(Set.of(AuthenticationAuditListener.class.getName()))
                .build());
    assertEquals(1, rows.size());
    Audit row = rows.get(0);
    assertEquals(actor, row.getCreatedBy());
    assertNotNull(row.getCreatedAt());
    String message = "SECURITY_AUDIT_RECORD " + row.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
    var data = mapper.readTree(row.getData());
    assertEquals(eventId, data.get("eventId").asText());
    assertEquals(outcome, data.get("outcome").asText());
    assertEquals(row.getUid(), data.get("recordId").asText());
    assertEquals("203.0.113.24", data.get("remoteAddress").asText());
    assertFalse(row.getData().contains("198.51.100.99"));
    assertFalse(row.getData().contains("district"));
    assertFalse(row.getData().contains("fixture-private-wrong-password"));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "HTTP,ADD,true",
    "HTTP,ADD,false",
    "HTTP,REMOVE,true",
    "HTTP,REMOVE,false",
    "HTTP,REPLACE,true",
    "HTTP,REPLACE,false",
    "UPDATE,ADD,true",
    "UPDATE,ADD,false",
    "UPDATE,REMOVE,true",
    "UPDATE,REMOVE,false",
    "UPDATE,REPLACE,true",
    "UPDATE,REPLACE,false",
    "MERGE,ADD,true",
    "MERGE,ADD,false",
    "MERGE,REMOVE,true",
    "MERGE,REMOVE,false",
    "MERGE,REPLACE,true",
    "MERGE,REPLACE,false",
    "NO_ACL,ADD,true",
    "NO_ACL,ADD,false",
    "NO_ACL,REMOVE,true",
    "NO_ACL,REMOVE,false",
    "NO_ACL,REPLACE,true",
    "NO_ACL,REPLACE,false"
  })
  void roleAssignmentDeltasHaveBothSinkCompletionRecords(
      String path, String operation, boolean commitChange) throws Exception {
    var roleLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class);
    var configuration = roleLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(roleLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            roleLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(roleLogger.getName(), isolated);
    roleLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var first = new org.hisp.dhis.user.UserRole();
      first.setName("PrivateAssignmentFirst");
      userService.addUserRole(first);
      var second = new org.hisp.dhis.user.UserRole();
      second.setName("PrivateAssignmentSecond");
      userService.addUserRole(second);
      String firstUid = first.getUid();
      String secondUid = second.getUid();
      var target =
          addUser(
              "roleaudit",
              user -> {
                user.setFirstName("PrivateAssignmentProfile");
                user.setSurname("PrivateAssignmentSurname");
                user.setEmail("private-assignment@example.org");
                user.getUserRoles().addAll(getAdminUser().getUserRoles());
                if (!"ADD".equals(operation)) user.getUserRoles().add(first);
                userService.encodeAndSetPassword(user, "PrivateAssignmentPass1!");
              });
      String uid = target.getUid();
      String hash = target.getPassword();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertTrue(roleAssignmentRows(uid).isEmpty());
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      target = userService.getUser(uid);
      var requested = new java.util.HashSet<>(target.getUserRoles());
      requested.removeIf(role -> role.getUid().equals(firstUid));
      if (!"REMOVE".equals(operation)) requested.add(userService.getUserRole(secondUid));
      // A same-identity flush before the change must not generate a delta.
      hibernateService.flushSession();
      assertTrue(roleAssignmentRows(uid).isEmpty());
      if ("HTTP".equals(path)) {
        var roles = requested.stream().map(role -> java.util.Map.of("id", role.getUid())).toList();
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/users/" + uid)
                    .session(authenticatedSession)
                    .contentType("application/json-patch+json")
                    .content(
                        mapper.writeValueAsString(
                            List.of(
                                java.util.Map.of(
                                    "op", "replace", "path", "/userRoles", "value", roles)))))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
        injectAdminIntoSecurityContext();
      } else {
        var store = webApplicationContext.getBean(org.hisp.dhis.user.UserStore.class);
        if ("MERGE".equals(path)) entityManager.detach(target);
        target.getUserRoles().clear();
        target.getUserRoles().addAll(requested);
        switch (path) {
          case "UPDATE" ->
              userService.updateUser(
                  target, org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
          case "MERGE" ->
              store.merge(target, org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
          case "NO_ACL" -> store.updateNoAcl(target);
          default -> fail("Unexpected fixture path");
        }
      }
      hibernateService.flushSession();
      hibernateService.flushSession();
      assertTrue(roleAssignmentRows(uid).isEmpty());
      if (commitChange) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = roleAssignmentRows(uid);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("USER_ROLE", data.get("membershipKind").asText());
      assertEquals("ROLE_ASSIGNMENT_DELTA", data.get("operation").asText());
      assertEquals("PRE_COLLECTION_UPDATE_SNAPSHOT_DELTA", data.get("stateScope").asText());
      assertEquals(commitChange ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
      assertEquals(
          mapper.valueToTree("REMOVE".equals(operation) ? List.of() : List.of(secondUid)),
          data.get("addedRoleUids"));
      assertEquals(
          mapper.valueToTree("ADD".equals(operation) ? List.of() : List.of(firstUid)),
          data.get("removedRoleUids"));
      assertFalse(data.get("initiatorVerified").asBoolean());
      assertFalse(row.getData().contains("PrivateAssignment"));
      assertFalse(row.getData().contains("private-assignment@example.org"));
      assertFalse(row.getData().contains(hash));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      assertEquals(
          !commitChange && !"ADD".equals(operation) ? 1 : 0, membershipRoleCount(uid, firstUid));
      assertEquals(
          commitChange && !"REMOVE".equals(operation) ? 1 : 0, membershipRoleCount(uid, secondUid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(roleLogger.getName());
      if (previous != null) configuration.addLogger(roleLogger.getName(), previous);
      roleLogger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void initialRoleAssignmentsHaveBothSinkInsertCompletionRecords(boolean http, boolean commitCreate)
      throws Exception {
    var roleLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class);
    var configuration = roleLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(roleLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            roleLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(roleLogger.getName(), isolated);
    roleLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var expectedRoleUids =
          getAdminUser().getUserRoles().stream()
              .map(org.hisp.dhis.user.UserRole::getUid)
              .sorted()
              .toList();
      assertFalse(expectedRoleUids.isEmpty());
      org.hisp.dhis.user.User target;
      if (http) {
        var body =
            java.util.Map.of(
                "username",
                "auditInitialRoleTarget",
                "firstName",
                "PrivateInitialFirst",
                "surname",
                "PrivateInitialSurname",
                "password",
                "Saf€sEcre1",
                "email",
                "private-initial@example.org",
                "userRoles",
                expectedRoleUids.stream().map(uid -> java.util.Map.of("id", uid)).toList());
        mvc.perform(
                post("/api/users")
                    .session(authenticatedSession)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(body)))
            .andExpect(
                result ->
                    assertEquals(
                        201,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
        injectAdminIntoSecurityContext();
        target = userService.getUserByUsername("auditInitialRoleTarget");
      } else {
        target =
            addUser(
                "initialroleaudit",
                user -> {
                  user.setFirstName("PrivateInitialFirst");
                  user.setSurname("PrivateInitialSurname");
                  user.setEmail("private-initial@example.org");
                  user.getUserRoles().addAll(getAdminUser().getUserRoles());
                  userService.encodeAndSetPassword(user, "Saf€sEcre1");
                });
      }
      assertNotNull(target);
      String uid = target.getUid();
      String hash = target.getPassword();
      // Saving the assigned-ID user again is not another insert action.
      userService.addUser(target);
      hibernateService.flushSession();
      assertTrue(initialRoleAssignmentRows(uid).isEmpty());
      if (commitCreate) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = initialRoleAssignmentRows(uid);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("PRE_ENTITY_INSERT_ROLE_SET", data.get("stateScope").asText());
      assertEquals("ENTITY_INSERT_UID", data.get("targetSource").asText());
      assertEquals(commitCreate ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
      assertEquals(mapper.valueToTree(expectedRoleUids), data.get("addedRoleUids"));
      assertTrue(data.get("removedRoleUids").isEmpty());
      assertFalse(data.get("initiatorVerified").asBoolean());
      assertFalse(row.getData().contains("PrivateInitial"));
      assertFalse(row.getData().contains("private-initial@example.org"));
      assertFalse(row.getData().contains(hash));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      for (String roleUid : expectedRoleUids)
        assertEquals(commitCreate ? 1 : 0, membershipRoleCount(uid, roleUid));
      assertEquals(
          commitCreate ? 1 : 0,
          jdbc.queryForObject("SELECT count(*) FROM userinfo WHERE uid=?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(roleLogger.getName());
      if (previous != null) configuration.addLogger(roleLogger.getName(), previous);
      roleLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> initialRoleAssignmentRows(String uid) {
    return roleAssignmentRows(uid, "PRE_ENTITY_INSERT_ROLE_SET");
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void bulkRoleMembershipDeletionHasExactPairCompletionRecords(
      boolean deleteUser, boolean commitChange) throws Exception {
    var roleLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class);
    var configuration = roleLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(roleLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            roleLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(roleLogger.getName(), isolated);
    roleLogger.getContext().updateLoggers();
    try {
      injectAdminIntoSecurityContext();
      var roles = new java.util.HashSet<org.hisp.dhis.user.UserRole>();
      for (int n = 0; n < 2; n++) {
        var role = new org.hisp.dhis.user.UserRole();
        role.setName("PrivateBulkRole" + n);
        userService.addUserRole(role);
        roles.add(role);
      }
      var target =
          addUser(
              "bulkroleaudit",
              user -> {
                user.setFirstName("PrivateBulkRoleProfile");
                user.setSurname("PrivateBulkRoleSurname");
                user.setEmail("private-bulk-role@example.org");
                user.getUserRoles().addAll(roles);
                userService.encodeAndSetPassword(user, "Saf€sEcre1");
              });
      String uid = target.getUid();
      String hash = target.getPassword();
      var roleUids = roles.stream().map(org.hisp.dhis.user.UserRole::getUid).sorted().toList();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertTrue(bulkRoleAssignmentRows(uid).isEmpty());
      for (String roleUid : roleUids) assertEquals(1, membershipRoleCount(uid, roleUid));
      webApplicationContext.getBean(org.hisp.dhis.cache.HibernateCacheManager.class).clearCache();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var store = webApplicationContext.getBean(org.hisp.dhis.user.UserRoleStore.class);
      if (deleteUser) userService.deleteUser(userService.getUser(uid));
      else store.removeAllMemberships(org.hisp.dhis.common.UID.of(uid));
      store.removeAllMemberships(org.hisp.dhis.common.UID.of(uid));
      hibernateService.flushSession();
      assertTrue(bulkRoleAssignmentRows(uid).isEmpty());
      if (commitChange) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = bulkRoleAssignmentRows(uid);
      assertEquals(2, rows.size());
      var actualRoleUids = new java.util.HashSet<String>();
      for (var row : rows) {
        var data = mapper.readTree(row.getData());
        assertEquals(1, data.get("affectedRows").asInt());
        assertEquals(1, data.get("removedRoleUids").size());
        assertTrue(actualRoleUids.add(data.get("removedRoleUids").get(0).asText()));
        assertTrue(data.get("addedRoleUids").isEmpty());
        assertEquals("SQL_RETURNED_ROLE_UID", data.get("roleSource").asText());
        assertEquals("NOT_SUPPLIED_BY_BULK_OPERATION", data.get("actorSource").asText());
        assertEquals("USER_UID_ARGUMENT", data.get("targetSource").asText());
        assertFalse(data.has("actorUid"));
        assertEquals(commitChange ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
        assertFalse(row.getData().contains("PrivateBulkRole"));
        assertFalse(row.getData().contains("private-bulk-role@example.org"));
        assertFalse(row.getData().contains(hash));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      assertEquals(new java.util.HashSet<>(roleUids), actualRoleUids);
      for (String roleUid : roleUids)
        assertEquals(commitChange ? 0 : 1, membershipRoleCount(uid, roleUid));
      assertEquals(
          deleteUser && commitChange ? 0 : 1,
          jdbc.queryForObject("SELECT count(*) FROM userinfo WHERE uid=?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(roleLogger.getName());
      if (previous != null) configuration.addLogger(roleLogger.getName(), previous);
      roleLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> bulkRoleAssignmentRows(String uid) {
    return roleAssignmentRows(uid, "SQL_BULK_DELETE_RETURNED_ROW");
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void roleMembershipCopiesHaveReturnedPairCompletionRecords(
      boolean replicate, boolean commitChange) throws Exception {
    var roleLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class);
    var configuration = roleLogger.getContext().getConfiguration();
    var previous = configuration.getLoggers().get(roleLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            roleLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(roleLogger.getName(), isolated);
    roleLogger.getContext().updateLoggers();
    try {
      injectAdminIntoSecurityContext();
      var roles = new java.util.ArrayList<org.hisp.dhis.user.UserRole>();
      for (int n = 0; n < 2; n++) {
        var role = new org.hisp.dhis.user.UserRole();
        role.setName("PrivateCopiedRole" + n);
        userService.addUserRole(role);
        roles.add(role);
      }
      var source =
          addUser(
              "rolecopysource",
              user -> {
                user.setFirstName("PrivateCopySource");
                user.setSurname("PrivateCopySurname");
                user.setEmail("private-copy-source@example.org");
                user.getUserRoles().addAll(roles);
                userService.encodeAndSetPassword(user, "Saf€sEcre1");
              });
      String sourceUid = source.getUid();
      String sourceHash = source.getPassword();
      String existingTargetUid = null;
      if (!replicate) {
        var target =
            addUser(
                "rolecopytarget",
                user -> {
                  user.setFirstName("PrivateCopyTarget");
                  user.setSurname("PrivateCopySurname");
                  user.setEmail("private-copy-target@example.org");
                  user.getUserRoles().add(roles.get(0));
                  userService.encodeAndSetPassword(user, "Saf€sEcre1");
                });
        existingTargetUid = target.getUid();
      }
      var roleUids = roles.stream().map(org.hisp.dhis.user.UserRole::getUid).toList();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      webApplicationContext.getBean(org.hisp.dhis.cache.HibernateCacheManager.class).clearCache();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var store = webApplicationContext.getBean(org.hisp.dhis.user.UserRoleStore.class);
      String targetUid;
      if (replicate)
        targetUid =
            userService
                .replicateUser(userService.getUser(sourceUid), "auditRoleReplica", "Saf€sEcre1")
                .getUid();
      else {
        targetUid = existingTargetUid;
        store.copyRoleMemberships(
            org.hisp.dhis.common.UID.of(sourceUid), org.hisp.dhis.common.UID.of(targetUid));
      }
      store.copyRoleMemberships(
          org.hisp.dhis.common.UID.of(sourceUid), org.hisp.dhis.common.UID.of(targetUid));
      store.copyRoleMemberships(
          org.hisp.dhis.common.UID.of(sourceUid), org.hisp.dhis.common.UID.of(sourceUid));
      hibernateService.flushSession();
      assertTrue(copiedRoleAssignmentRows(targetUid).isEmpty());
      if (commitChange) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var expectedCopied = replicate ? new java.util.HashSet<>(roleUids) : Set.of(roleUids.get(1));
      var rows = copiedRoleAssignmentRows(targetUid);
      assertEquals(expectedCopied.size(), rows.size());
      var actualCopied = new java.util.HashSet<String>();
      for (var row : rows) {
        var data = mapper.readTree(row.getData());
        assertEquals(sourceUid, data.get("sourceSubjectUid").asText());
        assertEquals(targetUid, data.get("subjectUid").asText());
        assertEquals("SOURCE_USER_UID_ARGUMENT", data.get("sourceSubjectSource").asText());
        assertEquals("SQL_RETURNED_ROLE_UID", data.get("roleSource").asText());
        assertEquals("NOT_SUPPLIED_BY_BULK_OPERATION", data.get("actorSource").asText());
        assertEquals(1, data.get("affectedRows").asInt());
        assertEquals(1, data.get("addedRoleUids").size());
        assertTrue(actualCopied.add(data.get("addedRoleUids").get(0).asText()));
        assertTrue(data.get("removedRoleUids").isEmpty());
        assertEquals(commitChange ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
        assertFalse(row.getData().contains("PrivateCopy"));
        assertFalse(row.getData().contains(sourceHash));
        assertFalse(row.getData().contains("auditRoleReplica"));
        assertFalse(row.getData().contains("private-copy-source@example.org"));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      assertEquals(expectedCopied, actualCopied);
      for (String roleUid : roleUids) {
        assertEquals(1, membershipRoleCount(sourceUid, roleUid));
        boolean existingPair = !replicate && roleUid.equals(roleUids.get(0));
        assertEquals(existingPair || commitChange ? 1 : 0, membershipRoleCount(targetUid, roleUid));
      }
      assertEquals(
          !replicate || commitChange ? 1 : 0,
          jdbc.queryForObject(
              "SELECT count(*) FROM userinfo WHERE uid=?", Integer.class, targetUid));
    } finally {
      resetCommittedFixtures();
      configuration.removeLogger(roleLogger.getName());
      if (previous != null) configuration.addLogger(roleLogger.getName(), previous);
      roleLogger.getContext().updateLoggers();
    }
  }

  private List<Audit> copiedRoleAssignmentRows(String uid) {
    return roleAssignmentRows(uid, "SQL_COPY_RETURNED_ROW");
  }

  private int membershipRoleCount(String userUid, String roleUid) {
    return jdbc.queryForObject(
        "SELECT count(*) FROM userrolemembers m JOIN userinfo u ON u.userinfoid=m.userid JOIN userrole r ON r.userroleid=m.userroleid WHERE u.uid=? AND r.uid=?",
        Integer.class,
        userUid,
        roleUid);
  }

  private List<Audit> roleAssignmentRows(String uid) {
    return roleAssignmentRows(uid, "PRE_COLLECTION_UPDATE_SNAPSHOT_DELTA");
  }

  private List<Audit> roleAssignmentRows(String uid, String stateScope) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-022"))
                .klass(
                    Set.of(
                        org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class.getName()))
                .build())
        .stream()
        .filter(row -> uid.equals(row.getAttributes().get("subjectUid")))
        .filter(row -> stateScope.equals(row.getAttributes().get("stateScope")))
        .toList();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "SERVICE,minPasswordLength,15,true",
    "SERVICE,minPasswordLength,15,false",
    "SERVICE,keyLockMultipleFailedLogins,true,true",
    "SERVICE,keyLockMultipleFailedLogins,true,false",
    "HTTP_SINGLE,minPasswordLength,15,true",
    "HTTP_SINGLE,minPasswordLength,15,false",
    "HTTP_SINGLE,keyLockMultipleFailedLogins,true,true",
    "HTTP_SINGLE,keyLockMultipleFailedLogins,true,false",
    "HTTP_BULK,minPasswordLength,15,true",
    "HTTP_BULK,minPasswordLength,15,false",
    "HTTP_BULK,keyLockMultipleFailedLogins,true,true",
    "HTTP_BULK,keyLockMultipleFailedLogins,true,false"
  })
  void allowlistedSecuritySettingPutsHaveBothSinkSqlCompletionRecords(
      String path, String key, String value, boolean commitWrite) throws Exception {
    var settings = webApplicationContext.getBean(org.hisp.dhis.setting.SystemSettingsService.class);
    var settingLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.SecuritySettingMutationAuditListener.class);
    var config = settingLogger.getContext().getConfiguration();
    var prior = config.getLoggers().get(settingLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            settingLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    config.addLogger(settingLogger.getName(), isolated);
    settingLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      assertEquals(
          0,
          jdbc.queryForObject(
              "SELECT count(*) FROM systemsetting WHERE name=?", Integer.class, key));
      for (int repeat = 0; repeat < 2; repeat++) {
        switch (path) {
          case "SERVICE" ->
              settings.putAll(
                  java.util.Map.of(key, value, "applicationTitle", "private-setting-marker"));
          case "HTTP_SINGLE" ->
              mvc.perform(
                      post("/api/systemSettings/" + key)
                          .session(authenticatedSession)
                          .contentType(MediaType.TEXT_PLAIN)
                          .content(value))
                  .andExpect(
                      result ->
                          assertEquals(
                              200,
                              result.getResponse().getStatus(),
                              result.getResponse().getContentAsString()));
          case "HTTP_BULK" ->
              mvc.perform(
                      post("/api/systemSettings")
                          .session(authenticatedSession)
                          .contentType(MediaType.APPLICATION_JSON)
                          .content(
                              mapper.writeValueAsString(
                                  java.util.Map.of(
                                      key, value, "applicationTitle", "private-setting-marker"))))
                  .andExpect(
                      result ->
                          assertEquals(
                              200,
                              result.getResponse().getStatus(),
                              result.getResponse().getContentAsString()));
          default -> fail("Unexpected fixture path");
        }
        injectAdminIntoSecurityContext();
      }
      hibernateService.flushSession();
      assertTrue(securitySettingRows(key).isEmpty());
      if (commitWrite) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = securitySettingRows(key);
      assertEquals(2, rows.size());
      assertEquals(2, rows.stream().map(Audit::getUid).distinct().count());
      for (var row : rows) {
        var data = mapper.readTree(row.getData());
        assertEquals("AE-054", row.getCode());
        assertEquals(key, data.get("settingKey").asText());
        assertEquals("PUT_REQUEST", data.get("operation").asText());
        assertEquals("SQL_SETTING_PUT_RESULT", data.get("stateScope").asText());
        assertEquals(1, data.get("affectedRows").asInt());
        assertEquals(getAdminUid(), data.get("actorUid").asText());
        assertEquals(commitWrite ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
        assertFalse(data.has("value"));
        assertFalse(data.has("settings"));
        assertFalse(data.has("password"));
        assertFalse(data.get("initiatorVerified").asBoolean());
        assertFalse(row.getData().contains("private-setting-marker"));
        assertFalse(row.getData().contains("applicationTitle"));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      assertEquals(
          commitWrite ? 1 : 0,
          jdbc.queryForObject(
              "SELECT count(*) FROM systemsetting WHERE name=?", Integer.class, key));
      if (commitWrite)
        assertEquals(
            value,
            jdbc.queryForObject("SELECT value FROM systemsetting WHERE name=?", String.class, key));
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        settings.clearCurrentSettings();
        org.springframework.test.util.ReflectionTestUtils.setField(settings, "allSettings", null);
        config.removeLogger(settingLogger.getName());
        if (prior != null) config.addLogger(settingLogger.getName(), prior);
        settingLogger.getContext().updateLoggers();
      }
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "INVALID_KEY,404",
    "INVALID_VALUE,400",
    "NO_AUTHORITY,403"
  })
  void rejectedSecuritySettingRequestsDoNotProduceAcceptedWriteRecords(
      String rejection, int expectedStatus) throws Exception {
    var settings = webApplicationContext.getBean(org.hisp.dhis.setting.SystemSettingsService.class);
    try {
      injectAdminIntoSecurityContext();
      var limited = createUserWithAuth("settingLimited", "F_USER_VIEW");
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var loginResult =
          "NO_AUTHORITY".equals(rejection)
              ? login(limited.getUsername(), "district", 200)
              : login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      String key = "INVALID_KEY".equals(rejection) ? "private-invalid-key" : "minPasswordLength";
      String value = "INVALID_VALUE".equals(rejection) ? "private-invalid-value" : "15";
      mvc.perform(
              post("/api/systemSettings/" + key)
                  .session(authenticatedSession)
                  .contentType(MediaType.TEXT_PLAIN)
                  .content(value))
          .andExpect(
              result ->
                  assertEquals(
                      expectedStatus,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      TestTransaction.flagForRollback();
      TestTransaction.end();
      assertTrue(securitySettingRows("minPasswordLength").isEmpty());
      assertEquals(
          0,
          jdbc.queryForObject(
              "SELECT count(*) FROM systemsetting WHERE name IN (?,?)",
              Integer.class,
              "minPasswordLength",
              "private-invalid-key"));
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        settings.clearCurrentSettings();
        org.springframework.test.util.ReflectionTestUtils.setField(settings, "allSettings", null);
      }
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "SERVICE_DELETE,minPasswordLength,15,true",
    "SERVICE_DELETE,minPasswordLength,15,false",
    "SERVICE_DELETE,keyLockMultipleFailedLogins,true,true",
    "SERVICE_DELETE,keyLockMultipleFailedLogins,true,false",
    "SERVICE_EMPTY_PUT,minPasswordLength,15,true",
    "SERVICE_EMPTY_PUT,minPasswordLength,15,false",
    "SERVICE_EMPTY_PUT,keyLockMultipleFailedLogins,true,true",
    "SERVICE_EMPTY_PUT,keyLockMultipleFailedLogins,true,false",
    "HTTP_SINGLE,minPasswordLength,15,true",
    "HTTP_SINGLE,minPasswordLength,15,false",
    "HTTP_SINGLE,keyLockMultipleFailedLogins,true,true",
    "HTTP_SINGLE,keyLockMultipleFailedLogins,true,false",
    "HTTP_BULK,minPasswordLength,15,true",
    "HTTP_BULK,minPasswordLength,15,false",
    "HTTP_BULK,keyLockMultipleFailedLogins,true,true",
    "HTTP_BULK,keyLockMultipleFailedLogins,true,false"
  })
  void allowlistedSettingDeletesHaveReturnedKeyCompletionRecords(
      String path, String key, String value, boolean commitDelete) throws Exception {
    var settings = webApplicationContext.getBean(org.hisp.dhis.setting.SystemSettingsService.class);
    var settingLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.SecuritySettingMutationAuditListener.class);
    var config = settingLogger.getContext().getConfiguration();
    var prior = config.getLoggers().get(settingLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            settingLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    config.addLogger(settingLogger.getName(), isolated);
    settingLogger.getContext().updateLoggers();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      settings.putAll(
          java.util.Map.of(key, value, "applicationTitle", "private-delete-setting-marker"));
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(
          1,
          securitySettingRows(key).stream()
              .filter(row -> "PUT_REQUEST".equals(row.getAttributes().get("operation")))
              .count());
      assertTrue(securitySettingDeleteRows(key).isEmpty());
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      for (int repeat = 0; repeat < 2; repeat++) {
        switch (path) {
          case "SERVICE_DELETE" ->
              settings.deleteAll(Set.of(key, "applicationTitle", "maxPasswordLength"));
          case "SERVICE_EMPTY_PUT" ->
              settings.putAll(
                  java.util.Map.of(key, "", "applicationTitle", "", "maxPasswordLength", ""));
          case "HTTP_SINGLE" ->
              mvc.perform(
                      org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                              "/api/systemSettings/" + key)
                          .session(authenticatedSession))
                  .andExpect(
                      result ->
                          assertEquals(
                              204,
                              result.getResponse().getStatus(),
                              result.getResponse().getContentAsString()));
          case "HTTP_BULK" ->
              mvc.perform(
                      org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                              "/api/systemSettings")
                          .param("key", key, "applicationTitle", "maxPasswordLength")
                          .session(authenticatedSession))
                  .andExpect(
                      result ->
                          assertEquals(
                              204,
                              result.getResponse().getStatus(),
                              result.getResponse().getContentAsString()));
          default -> fail("Unexpected fixture path");
        }
        injectAdminIntoSecurityContext();
      }
      hibernateService.flushSession();
      assertTrue(securitySettingDeleteRows(key).isEmpty());
      if (commitDelete) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = securitySettingDeleteRows(key);
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("SQL_SETTING_DELETE_RETURNED_ROW", data.get("stateScope").asText());
      assertEquals(key, data.get("settingKey").asText());
      assertEquals(1, data.get("affectedRows").asInt());
      assertEquals(getAdminUid(), data.get("actorUid").asText());
      assertEquals(commitDelete ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
      assertFalse(data.has("value"));
      assertFalse(data.has("settings"));
      assertFalse(row.getData().contains("private-delete-setting-marker"));
      assertFalse(row.getData().contains("applicationTitle"));
      assertTrue(securitySettingDeleteRows("maxPasswordLength").isEmpty());
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      assertEquals(
          commitDelete ? 0 : 1,
          jdbc.queryForObject(
              "SELECT count(*) FROM systemsetting WHERE name=?", Integer.class, key));
      if (!commitDelete)
        assertEquals(
            value,
            jdbc.queryForObject("SELECT value FROM systemsetting WHERE name=?", String.class, key));
      assertEquals(
          commitDelete && !"HTTP_SINGLE".equals(path) ? 0 : 1,
          jdbc.queryForObject(
              "SELECT count(*) FROM systemsetting WHERE name='applicationTitle'", Integer.class));
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        settings.clearCurrentSettings();
        org.springframework.test.util.ReflectionTestUtils.setField(settings, "allSettings", null);
        config.removeLogger(settingLogger.getName());
        if (prior != null) config.addLogger(settingLogger.getName(), prior);
        settingLogger.getContext().updateLoggers();
      }
    }
  }

  private List<Audit> securitySettingDeleteRows(String key) {
    return securitySettingRows(key).stream()
        .filter(row -> "DELETE".equals(row.getAttributes().get("operation")))
        .toList();
  }

  private List<Audit> securitySettingRows(String key) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-054"))
                .klass(
                    Set.of(
                        org.hisp.dhis.security.SecuritySettingMutationAuditListener.class
                            .getName()))
                .build())
        .stream()
        .filter(row -> key.equals(row.getAttributes().get("settingKey")))
        .toList();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void jobConfigurationCrudHasBothSinkRequestCompletionRecords(boolean http, boolean commitChanges)
      throws Exception {
    var prior = captureJobConfigurationLogger();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var service =
          webApplicationContext.getBean(org.hisp.dhis.scheduling.JobConfigurationService.class);
      var target = createAuditJobConfiguration(http, authenticatedSession, "PrivateJobConfigName");
      String uid = target.getUid();
      hibernateService.flushSession();
      assertTrue(jobConfigurationRows(uid).isEmpty());
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(1, jobConfigurationRows(uid).size());
      assertJobConfigurationRecord(
          jobConfigurationRows(uid).get(0), uid, "NEW_ENTITY_SAVE", "COMMITTED");
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      if (http)
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/jobConfigurations/" + uid)
                    .session(authenticatedSession)
                    .contentType("application/json-patch+json")
                    .content(
                        mapper.writeValueAsString(
                            List.of(
                                java.util.Map.of(
                                    "op",
                                    "replace",
                                    "path",
                                    "/name",
                                    "value",
                                    "PrivateUpdatedJobConfig")))))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      else {
        target = service.getJobConfigurationByUid(uid);
        target.setName("PrivateUpdatedJobConfig");
        service.updateJobConfiguration(target);
      }
      injectAdminIntoSecurityContext();
      hibernateService.flushSession();
      assertEquals(1, jobConfigurationRows(uid).size());
      if (commitChanges) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(2, jobConfigurationRows(uid).size());
      assertJobConfigurationRecord(
          jobConfigurationRows(uid).stream()
              .filter(row -> "UPDATE_REQUEST".equals(row.getAttributes().get("operation")))
              .findFirst()
              .orElseThrow(),
          uid,
          "UPDATE_REQUEST",
          commitChanges ? "COMMITTED" : "ROLLED_BACK");
      assertEquals(
          commitChanges ? "PrivateUpdatedJobConfig" : "PrivateJobConfigName",
          jdbc.queryForObject("SELECT name FROM jobconfiguration WHERE uid=?", String.class, uid));
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      if (http)
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        "/api/jobConfigurations/" + uid)
                    .session(authenticatedSession))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      else service.deleteJobConfiguration(service.getJobConfigurationByUid(uid));
      injectAdminIntoSecurityContext();
      hibernateService.flushSession();
      assertEquals(2, jobConfigurationRows(uid).size());
      if (commitChanges) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(3, jobConfigurationRows(uid).size());
      assertJobConfigurationRecord(
          jobConfigurationRows(uid).stream()
              .filter(row -> "DELETE_REQUEST".equals(row.getAttributes().get("operation")))
              .findFirst()
              .orElseThrow(),
          uid,
          "DELETE_REQUEST",
          commitChanges ? "COMMITTED" : "ROLLED_BACK");
      assertEquals(
          commitChanges ? 0 : 1,
          jdbc.queryForObject(
              "SELECT count(*) FROM jobconfiguration WHERE uid=?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      restoreJobConfigurationLogger(prior);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,true",
    "true,false",
    "false,true",
    "false,false"
  })
  void jobConfigurationCreationHasBothSinkCommitAndRollbackRecords(
      boolean http, boolean commitCreate) throws Exception {
    var prior = captureJobConfigurationLogger();
    try {
      var loginResult = login("district", 200);
      var authenticatedSession = (MockHttpSession) loginResult.getRequest().getSession(false);
      assertNotNull(authenticatedSession);
      injectAdminIntoSecurityContext();
      var target =
          createAuditJobConfiguration(http, authenticatedSession, "PrivateJobCreationName");
      String uid = target.getUid();
      hibernateService.flushSession();
      assertTrue(jobConfigurationRows(uid).isEmpty());
      if (commitCreate) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var rows = jobConfigurationRows(uid);
      assertEquals(1, rows.size());
      assertJobConfigurationRecord(
          rows.get(0), uid, "NEW_ENTITY_SAVE", commitCreate ? "COMMITTED" : "ROLLED_BACK");
      assertEquals(
          commitCreate ? 1 : 0,
          jdbc.queryForObject(
              "SELECT count(*) FROM jobconfiguration WHERE uid=?", Integer.class, uid));
    } finally {
      resetCommittedFixtures();
      restoreJobConfigurationLogger(prior);
    }
  }

  private org.hisp.dhis.scheduling.JobConfiguration createAuditJobConfiguration(
      boolean http, MockHttpSession session, String name) throws Exception {
    if (http) {
      var body =
          java.util.Map.of(
              "name",
              name,
              "jobType",
              "TEST",
              "cronExpression",
              "0 0 0 * * ?",
              "enabled",
              false,
              "jobParameters",
              java.util.Map.of("failWithMessage", "private-job-parameter-marker"));
      mvc.perform(
              post("/api/jobConfigurations")
                  .session(session)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(mapper.writeValueAsString(body)))
          .andExpect(
              result ->
                  assertEquals(
                      201,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      injectAdminIntoSecurityContext();
      return webApplicationContext
          .getBean(org.hisp.dhis.common.IdentifiableObjectManager.class)
          .getByName(org.hisp.dhis.scheduling.JobConfiguration.class, name);
    }
    var job =
        new org.hisp.dhis.scheduling.JobConfiguration(name, org.hisp.dhis.scheduling.JobType.TEST);
    job.setEnabled(false);
    job.setCronExpression("0 0 0 * * ?");
    var parameters = new org.hisp.dhis.scheduling.parameters.TestJobParameters();
    parameters.setFailWithMessage("private-job-parameter-marker");
    job.setJobParameters(parameters);
    webApplicationContext
        .getBean(org.hisp.dhis.scheduling.JobConfigurationService.class)
        .addJobConfiguration(job);
    return job;
  }

  private org.apache.logging.log4j.core.config.LoggerConfig captureJobConfigurationLogger() {
    var config = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.JobConfigurationMutationAuditListener.class.getName();
    var prior = config.getLoggers().get(name);
    var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    config.addLogger(name, isolated);
    logger.getContext().updateLoggers();
    return prior;
  }

  private void restoreJobConfigurationLogger(
      org.apache.logging.log4j.core.config.LoggerConfig prior) {
    var config = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.JobConfigurationMutationAuditListener.class.getName();
    config.removeLogger(name);
    if (prior != null) config.addLogger(name, prior);
    logger.getContext().updateLoggers();
  }

  private List<Audit> jobConfigurationRows(String uid) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-055"))
                .klass(
                    Set.of(
                        org.hisp.dhis.security.JobConfigurationMutationAuditListener.class
                            .getName()))
                .build())
        .stream()
        .filter(row -> uid.equals(row.getAttributes().get("subjectUid")))
        .toList();
  }

  private void assertJobConfigurationRecord(Audit row, String uid, String operation, String outcome)
      throws Exception {
    var data = mapper.readTree(row.getData());
    assertEquals("AE-055", row.getCode());
    assertEquals(uid, data.get("subjectUid").asText());
    assertEquals(getAdminUid(), data.get("actorUid").asText());
    assertEquals(operation, data.get("operation").asText());
    assertEquals(outcome, data.get("outcome").asText());
    assertEquals("ACCEPTED_JOB_CONFIGURATION_REQUEST", data.get("stateScope").asText());
    assertFalse(data.has("jobParameters"));
    assertFalse(data.has("parameters"));
    assertFalse(data.has("name"));
    assertFalse(data.has("cronExpression"));
    assertFalse(row.getData().contains("PrivateJob"));
    assertFalse(row.getData().contains("private-job-parameter-marker"));
    String message = "SECURITY_AUDIT_RECORD " + row.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void committedJobStartHasImmediateBothSinkRecordsIndependentOfOuterCompletion(boolean commitOuter)
      throws Exception {
    var config = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.JobStartAuditListener.class.getName();
    var prior = config.getLoggers().get(name);
    var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    config.addLogger(name, isolated);
    logger.getContext().updateLoggers();
    try {
      jdbc.execute(
          new ClassPathResource(
                  "org/hisp/dhis/db/migration/2.41/V2_41_22__jobconfiguration_db_sync.sql")
              .getContentAsString(StandardCharsets.UTF_8));
      var loginResult = login("district", 200);
      injectAdminIntoSecurityContext();
      var target =
          createAuditJobConfiguration(
              false,
              (MockHttpSession) loginResult.getRequest().getSession(false),
              "PrivateJobStartName");
      target.setEnabled(true);
      target.setJobStatus(org.hisp.dhis.scheduling.JobStatus.SCHEDULED);
      webApplicationContext
          .getBean(org.hisp.dhis.scheduling.JobConfigurationService.class)
          .updateJobConfiguration(target);
      hibernateService.flushSession();
      String uid = target.getUid();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var store =
          webApplicationContext.getBean(org.hisp.dhis.scheduling.JobConfigurationStore.class);
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          true,
          jdbc.queryForObject(
              "SELECT enabled FROM jobconfiguration WHERE uid=?", Boolean.class, uid));
      assertTrue(store.tryStart(org.hisp.dhis.common.UID.of(uid)));
      assertEquals(
          "RUNNING",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertFalse(store.tryStart(org.hisp.dhis.common.UID.of(uid)));
      var rows =
          repository.query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build());
      rows =
          rows.stream().filter(row -> uid.equals(row.getAttributes().get("subjectUid"))).toList();
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("JOB_START", data.get("operation").asText());
      assertEquals("SQL_START_COMMITTED", data.get("stateScope").asText());
      assertEquals("START_ACCEPTED", data.get("outcome").asText());
      assertEquals("STORE_OWNED_STATELESS_TRANSACTION", data.get("completionScope").asText());
      assertFalse(data.has("actorUid"));
      assertFalse(row.getData().contains("PrivateJobStartName"));
      assertFalse(row.getData().contains("private-job-parameter-marker"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      if (commitOuter) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          "RUNNING",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          1,
          repository
              .query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build())
              .stream()
              .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
              .count());
    } finally {
      resetCommittedFixtures();
      config.removeLogger(name);
      if (prior != null) config.addLogger(name, prior);
      logger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "false,false",
    "false,true",
    "true,false",
    "true,true"
  })
  void actualJobRunnerHasStartRecordsForSuccessAndReportedFailure(
      boolean failRun, boolean commitOuter) throws Exception {
    var config = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.JobStartAuditListener.class.getName();
    var prior = config.getLoggers().get(name);
    var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    config.addLogger(name, isolated);
    String finishName = org.hisp.dhis.security.JobFinishAuditListener.class.getName();
    var priorFinish = config.getLoggers().get(finishName);
    var finishLogger =
        new org.apache.logging.log4j.core.config.LoggerConfig(finishName, Level.INFO, false);
    finishLogger.addAppender(capture, null, null);
    finishLogger.addAppender(logFileAppender, null, null);
    config.addLogger(finishName, finishLogger);
    logger.getContext().updateLoggers();
    try {
      jdbc.execute(
          new ClassPathResource(
                  "org/hisp/dhis/db/migration/2.41/V2_41_22__jobconfiguration_db_sync.sql")
              .getContentAsString(StandardCharsets.UTF_8));
      var loginResult = login("district", 200);
      injectAdminIntoSecurityContext();
      var target =
          createAuditJobConfiguration(
              false,
              (MockHttpSession) loginResult.getRequest().getSession(false),
              "PrivateNativeRunnerName");
      target.setEnabled(true);
      target.setJobStatus(org.hisp.dhis.scheduling.JobStatus.SCHEDULED);
      var parameters =
          (org.hisp.dhis.scheduling.parameters.TestJobParameters) target.getJobParameters();
      parameters.setStages(1);
      parameters.setFailAtStage(failRun ? 1 : null);

      webApplicationContext
          .getBean(org.hisp.dhis.scheduling.JobConfigurationService.class)
          .updateJobConfiguration(target);
      hibernateService.flushSession();
      String uid = target.getUid();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var store =
          webApplicationContext.getBean(org.hisp.dhis.scheduling.JobConfigurationStore.class);
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          true,
          jdbc.queryForObject(
              "SELECT enabled FROM jobconfiguration WHERE uid=?", Boolean.class, uid));
      var entry = store.getJobById(org.hisp.dhis.common.UID.of(uid));
      assertNotNull(entry);
      webApplicationContext.getBean(org.hisp.dhis.scheduling.JobRunner.class).runDueJob(entry);
      assertEquals(
          failRun ? "FAILED" : "COMPLETED",
          jdbc.queryForObject(
              "SELECT lastexecutedstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      var finishRows =
          repository
              .query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(finishName)).build())
              .stream()
              .filter(row -> uid.equals(row.getAttributes().get("subjectUid")))
              .toList();
      assertEquals(1, finishRows.size());
      var finish = finishRows.get(0);
      var finishData = mapper.readTree(finish.getData());
      assertEquals("JOB_FINISH", finishData.get("operation").asText());
      assertEquals(failRun ? "FAILED" : "COMPLETED", finishData.get("databaseStatus").asText());
      assertEquals(failRun ? "FAILED" : "COMPLETED", finishData.get("requestedStatus").asText());
      assertFalse(finish.getData().contains("PrivateNativeRunnerName"));
      assertFalse(finish.getData().contains("private-job-parameter-marker"));
      String finishMessage = "SECURITY_AUDIT_RECORD " + finish.getData();
      assertEquals(1, capture.messages.stream().filter(finishMessage::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(finishMessage::equals)
              .count());
      var rows =
          repository.query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build());
      rows =
          rows.stream().filter(row -> uid.equals(row.getAttributes().get("subjectUid"))).toList();
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("JOB_START", data.get("operation").asText());
      assertEquals("SQL_START_COMMITTED", data.get("stateScope").asText());
      assertEquals("START_ACCEPTED", data.get("outcome").asText());
      assertEquals("STORE_OWNED_STATELESS_TRANSACTION", data.get("completionScope").asText());
      assertFalse(data.has("actorUid"));
      assertFalse(row.getData().contains("PrivateNativeRunnerName"));
      assertFalse(row.getData().contains("private-job-parameter-marker"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      if (commitOuter) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          failRun ? "FAILED" : "COMPLETED",
          jdbc.queryForObject(
              "SELECT lastexecutedstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          1,
          repository
              .query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build())
              .stream()
              .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
              .count());
    } finally {
      resetCommittedFixtures();
      config.removeLogger(finishName);
      if (priorFinish != null) config.addLogger(finishName, priorFinish);
      config.removeLogger(name);
      if (prior != null) config.addLogger(name, prior);
      logger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "COMPLETED,false,false",
    "COMPLETED,false,true",
    "COMPLETED,true,false",
    "COMPLETED,true,true",
    "FAILED,false,false",
    "FAILED,false,true",
    "FAILED,true,false",
    "FAILED,true,true",
    "STOPPED,false,false",
    "STOPPED,false,true",
    "STOPPED,true,false",
    "STOPPED,true,true"
  })
  void committedJobFinishHasReturnedStatusRecordsIndependentOfOuterCompletion(
      String requested, boolean cancel, boolean commitOuter) throws Exception {
    var config = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.JobFinishAuditListener.class.getName();
    var prior = config.getLoggers().get(name);
    var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    config.addLogger(name, isolated);
    logger.getContext().updateLoggers();
    try {
      jdbc.execute(
          new ClassPathResource(
                  "org/hisp/dhis/db/migration/2.41/V2_41_22__jobconfiguration_db_sync.sql")
              .getContentAsString(StandardCharsets.UTF_8));
      var loginResult = login("district", 200);
      injectAdminIntoSecurityContext();
      var target =
          createAuditJobConfiguration(
              false,
              (MockHttpSession) loginResult.getRequest().getSession(false),
              "PrivateJobFinishName");
      target.setEnabled(true);
      target.setJobStatus(org.hisp.dhis.scheduling.JobStatus.SCHEDULED);
      webApplicationContext
          .getBean(org.hisp.dhis.scheduling.JobConfigurationService.class)
          .updateJobConfiguration(target);
      hibernateService.flushSession();
      String uid = target.getUid();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var store =
          webApplicationContext.getBean(org.hisp.dhis.scheduling.JobConfigurationStore.class);
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          true,
          jdbc.queryForObject(
              "SELECT enabled FROM jobconfiguration WHERE uid=?", Boolean.class, uid));
      assertTrue(store.tryStart(org.hisp.dhis.common.UID.of(uid)));
      if (cancel) assertTrue(store.tryCancel(org.hisp.dhis.common.UID.of(uid)));
      try (var cacheReader = finishEntityManager.getEntityManagerFactory().createEntityManager()) {
        cacheReader.getTransaction().begin();
        assertEquals(
            org.hisp.dhis.scheduling.JobStatus.NOT_STARTED,
            cacheReader
                .find(org.hisp.dhis.scheduling.JobConfiguration.class, target.getId())
                .getLastExecutedStatus());
        cacheReader.getTransaction().commit();
      }
      assertTrue(
          finishEntityManager
              .getEntityManagerFactory()
              .getCache()
              .contains(org.hisp.dhis.scheduling.JobConfiguration.class, target.getId()));
      finishEntityManager.clear();
      assertTrue(
          store.tryFinish(
              org.hisp.dhis.common.UID.of(uid),
              org.hisp.dhis.scheduling.JobStatus.valueOf(requested)));
      String expected = cancel ? "STOPPED" : requested;
      assertEquals(
          expected,
          finishEntityManager
              .find(org.hisp.dhis.scheduling.JobConfiguration.class, target.getId())
              .getLastExecutedStatus()
              .name());
      finishEntityManager.clear();
      assertEquals(
          expected,
          jdbc.queryForObject(
              "SELECT lastexecutedstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertFalse(
          store.tryFinish(
              org.hisp.dhis.common.UID.of(uid), org.hisp.dhis.scheduling.JobStatus.COMPLETED));
      var rows =
          repository.query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build());
      rows =
          rows.stream().filter(row -> uid.equals(row.getAttributes().get("subjectUid"))).toList();
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("JOB_FINISH", data.get("operation").asText());
      assertEquals("SQL_FINISH_RETURNED_STATUS", data.get("stateScope").asText());
      assertEquals("FINISH_ACCEPTED", data.get("outcome").asText());
      assertEquals("STORE_OWNED_STATELESS_TRANSACTION", data.get("completionScope").asText());
      assertEquals(requested, data.get("requestedStatus").asText());
      assertEquals(expected, data.get("databaseStatus").asText());
      assertFalse(data.has("actorUid"));
      assertFalse(row.getData().contains("PrivateJobFinishName"));
      assertFalse(row.getData().contains("private-job-parameter-marker"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      if (commitOuter) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          expected,
          jdbc.queryForObject(
              "SELECT lastexecutedstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          1,
          repository
              .query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build())
              .stream()
              .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
              .count());
    } finally {
      resetCommittedFixtures();
      config.removeLogger(name);
      if (prior != null) config.addLogger(name, prior);
      logger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "EXCEPTION,false",
    "EXCEPTION,true",
    "CANCEL,false",
    "CANCEL,true"
  })
  void actualJobRunnerHasPrivateExceptionAndCancellationFinishRecords(
      String mode, boolean commitOuter) throws Exception {
    var config = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.JobStartAuditListener.class.getName();
    var prior = config.getLoggers().get(name);
    var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    config.addLogger(name, isolated);
    String finishName = org.hisp.dhis.security.JobFinishAuditListener.class.getName();
    var priorFinish = config.getLoggers().get(finishName);
    var finishLogger =
        new org.apache.logging.log4j.core.config.LoggerConfig(finishName, Level.INFO, false);
    finishLogger.addAppender(capture, null, null);
    finishLogger.addAppender(logFileAppender, null, null);
    config.addLogger(finishName, finishLogger);
    logger.getContext().updateLoggers();
    String expected = mode.equals("CANCEL") ? "STOPPED" : "FAILED";
    var loopService =
        webApplicationContext.getBean(org.hisp.dhis.scheduling.JobSchedulerLoopService.class);
    Object loopTarget =
        org.springframework.test.util.AopTestUtils.getUltimateTargetObject(loopService);
    Object originalMessages =
        org.springframework.test.util.ReflectionTestUtils.getField(loopTarget, "messages");
    var messages = org.mockito.Mockito.mock(org.hisp.dhis.message.MessageService.class);
    try {
      jdbc.execute(
          new ClassPathResource(
                  "org/hisp/dhis/db/migration/2.41/V2_41_22__jobconfiguration_db_sync.sql")
              .getContentAsString(StandardCharsets.UTF_8));
      var loginResult = login("district", 200);
      injectAdminIntoSecurityContext();
      var target =
          createAuditJobConfiguration(
              false,
              (MockHttpSession) loginResult.getRequest().getSession(false),
              "PrivateExceptionalRunnerName");
      target.setEnabled(true);
      target.setJobStatus(org.hisp.dhis.scheduling.JobStatus.SCHEDULED);
      var parameters =
          (org.hisp.dhis.scheduling.parameters.TestJobParameters) target.getJobParameters();
      parameters.setStages(1);
      parameters.setFailAtStage(mode.equals("EXCEPTION") ? 1 : null);
      parameters.setFailWithException(mode.equals("EXCEPTION"));

      webApplicationContext
          .getBean(org.hisp.dhis.scheduling.JobConfigurationService.class)
          .updateJobConfiguration(target);
      hibernateService.flushSession();
      String uid = target.getUid();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var store =
          webApplicationContext.getBean(org.hisp.dhis.scheduling.JobConfigurationStore.class);
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          true,
          jdbc.queryForObject(
              "SELECT enabled FROM jobconfiguration WHERE uid=?", Boolean.class, uid));
      var entry = store.getJobById(org.hisp.dhis.common.UID.of(uid));
      assertNotNull(entry);
      org.springframework.test.util.ReflectionTestUtils.setField(loopTarget, "messages", messages);
      if (mode.equals("CANCEL")) {
        var resolver = org.mockito.Mockito.mock(org.hisp.dhis.scheduling.JobService.class);
        var entered = new java.util.concurrent.atomic.AtomicBoolean();
        org.mockito.Mockito.when(resolver.getJob(org.hisp.dhis.scheduling.JobType.TEST))
            .thenReturn(
                new org.hisp.dhis.scheduling.Job() {
                  @Override
                  public org.hisp.dhis.scheduling.JobType getJobType() {
                    return org.hisp.dhis.scheduling.JobType.TEST;
                  }

                  @Override
                  public void execute(
                      org.hisp.dhis.scheduling.JobEntry job,
                      org.hisp.dhis.scheduling.JobProgress progress) {
                    entered.set(true);
                    progress.startingProcess("Controlled cancellation");
                    progress.startingStage("Controlled stage");
                    assertTrue(store.tryCancel(job.id()));
                    assertEquals(1, loopService.applyCancellation());
                    assertTrue(progress.isCancelled());
                    assertFalse(progress.isAborted());
                  }
                });
        new org.hisp.dhis.scheduling.JobScheduler(
                resolver,
                loopService,
                webApplicationContext.getBean(org.hisp.dhis.setting.SystemSettingsService.class))
            .runDueJob(entry);
        assertTrue(entered.get());
      } else {
        webApplicationContext.getBean(org.hisp.dhis.scheduling.JobRunner.class).runDueJob(entry);
        org.mockito.Mockito.verify(messages, org.mockito.Mockito.atLeastOnce())
            .asyncSendSystemErrorNotification(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(Throwable.class));
      }
      assertEquals(
          expected,
          jdbc.queryForObject(
              "SELECT lastexecutedstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      var finishRows =
          repository
              .query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(finishName)).build())
              .stream()
              .filter(row -> uid.equals(row.getAttributes().get("subjectUid")))
              .toList();
      assertEquals(1, finishRows.size());
      var finish = finishRows.get(0);
      var finishData = mapper.readTree(finish.getData());
      assertEquals("JOB_FINISH", finishData.get("operation").asText());
      assertEquals(expected, finishData.get("databaseStatus").asText());
      assertEquals(expected, finishData.get("requestedStatus").asText());
      assertFalse(finish.getData().contains("PrivateExceptionalRunnerName"));
      assertFalse(finish.getData().contains("private-job-parameter-marker"));
      String finishMessage = "SECURITY_AUDIT_RECORD " + finish.getData();
      assertEquals(1, capture.messages.stream().filter(finishMessage::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(finishMessage::equals)
              .count());
      var rows =
          repository.query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build());
      rows =
          rows.stream().filter(row -> uid.equals(row.getAttributes().get("subjectUid"))).toList();
      assertEquals(1, rows.size());
      var row = rows.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("JOB_START", data.get("operation").asText());
      assertEquals("SQL_START_COMMITTED", data.get("stateScope").asText());
      assertEquals("START_ACCEPTED", data.get("outcome").asText());
      assertEquals("STORE_OWNED_STATELESS_TRANSACTION", data.get("completionScope").asText());
      assertFalse(data.has("actorUid"));
      assertFalse(row.getData().contains("PrivateExceptionalRunnerName"));
      assertFalse(row.getData().contains("private-job-parameter-marker"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      if (commitOuter) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          expected,
          jdbc.queryForObject(
              "SELECT lastexecutedstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          "SCHEDULED",
          jdbc.queryForObject(
              "SELECT jobstatus FROM jobconfiguration WHERE uid=?", String.class, uid));
      assertEquals(
          1,
          repository
              .query(AuditQuery.builder().code(Set.of("AE-056")).klass(Set.of(name)).build())
              .stream()
              .filter(a -> uid.equals(a.getAttributes().get("subjectUid")))
              .count());
    } finally {
      org.springframework.test.util.ReflectionTestUtils.setField(
          loopTarget, "messages", originalMessages);
      resetCommittedFixtures();
      config.removeLogger(finishName);
      if (priorFinish != null) config.addLogger(finishName, priorFinish);
      config.removeLogger(name);
      if (prior != null) config.addLogger(name, prior);
      logger.getContext().updateLoggers();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "INVALID_PUBLIC,false",
    "INVALID_PUBLIC,true",
    "INVALID_USER,false",
    "INVALID_USER,true",
    "INVALID_GROUP,false",
    "INVALID_GROUP,true",
    "DATA_PUBLIC,false",
    "DATA_PUBLIC,true",
    "DATA_USER,false",
    "DATA_USER,true",
    "DATA_GROUP,false",
    "DATA_GROUP,true"
  })
  void rejectedTypedSharingDoesNotMutateMemoryOrCommittedJson(String rejection, boolean http)
      throws Exception {
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var memoryBefore = mapper.valueToTree(fixture.target().getSharing());
      int permissionRecordsBefore = sharingPermissionRows(uid).size();
      int reportDenialsBefore = permissionReportDenialRows().size();
      int recordsBefore = accessMutationRows(uid).size();
      var requested = sharingValidationRequest(fixture);
      switch (rejection) {
        case "INVALID_PUBLIC" -> requested.setPublicAccess("invalid!");
        case "INVALID_USER" ->
            requested.getUsers().get(fixture.grant().getUid()).setAccess("invalid!");
        case "INVALID_GROUP" ->
            requested.getUserGroups().get(fixture.group().getUid()).setAccess("invalid!");
        case "DATA_PUBLIC" -> requested.setPublicAccess("r-r-----");
        case "DATA_USER" ->
            requested.getUsers().get(fixture.grant().getUid()).setAccess("r-r-----");
        case "DATA_GROUP" ->
            requested.getUserGroups().get(fixture.group().getUid()).setAccess("r-r-----");
        default -> fail("Unknown fixture rejection");
      }
      if (http)
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                        "/api/userGroups/" + uid + "/sharing")
                    .session(fixture.session())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(requested)))
            .andExpect(
                result ->
                    assertEquals(
                        409,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      else {
        var report =
            webApplicationContext
                .getBean(org.hisp.dhis.sharing.SharingService.class)
                .saveSharing(org.hisp.dhis.user.UserGroup.class, fixture.target(), requested);
        assertTrue(report.hasErrorReports());
      }
      assertEquals(memoryBefore, mapper.valueToTree(fixture.target().getSharing()));
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(
          before,
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid)));
      assertEquals(recordsBefore, accessMutationRows(uid).size());
      assertEquals(permissionRecordsBefore, sharingPermissionRows(uid).size());
      assertEquals(reportDenialsBefore, permissionReportDenialRows().size());
    } finally {
      resetCommittedFixtures();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void deniedSharingServiceDoesNotWriteThroughNoAclUpdate(boolean commit) throws Exception {
    var deniedLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.security.PermissionReportDenialAuditListener.class);
    var configuration = deniedLogger.getContext().getConfiguration();
    var prior = configuration.getLoggers().get(deniedLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            deniedLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(deniedLogger.getName(), isolated);
    deniedLogger.getContext().updateLoggers();
    try {
      var fixture = sharingValidationFixture(true);
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var memoryBefore = mapper.valueToTree(fixture.target().getSharing());
      int permissionRecordsBefore = sharingPermissionRows(uid).size();
      int recordsBefore = accessMutationRows(uid).size();
      injectSecurityContextUser(fixture.limited());
      var baseline =
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var report =
          webApplicationContext
              .getBean(org.hisp.dhis.sharing.SharingService.class)
              .saveSharing(
                  org.hisp.dhis.user.UserGroup.class,
                  fixture.target(),
                  sharingValidationRequest(fixture));
      assertTrue(
          report.hasErrorReport(
              error -> error.getErrorCode() == org.hisp.dhis.feedback.ErrorCode.E3014));
      assertEquals(memoryBefore, mapper.valueToTree(fixture.target().getSharing()));
      var added =
          permissionReportDenialRows().stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(1, added.size());
      var denied = added.get(0);
      var data = mapper.readTree(denied.getData());
      assertEquals("AE-024", denied.getCode());
      assertEquals("DENIED", data.get("outcome").asText());
      assertEquals("ACCESS_DENIED", data.get("operation").asText());
      assertEquals("SHARING_MANAGE_DENIED", data.get("denialKind").asText());
      assertEquals("E3014", data.get("permissionErrorCode").asText());
      assertEquals("PERMISSION_ERROR_REPORT", data.get("observationScope").asText());
      assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
      assertEquals(fixture.limited().getUid(), data.get("actorUid").asText());
      assertEquals(fixture.limited().getUid(), data.get("evaluatedUid").asText());
      assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
      assertEquals("NATIVE_PERMISSION_CHECK_ARGUMENT", data.get("evaluationSource").asText());
      assertFalse(data.get("initiatorVerified").asBoolean());
      assertTrue(data.get("transactionObserved").asBoolean());
      for (String secret :
          List.of(
              uid,
              fixture.grant().getUid(),
              fixture.group().getUid(),
              "PrivateSharing",
              "sharingValidationDenied",
              "rw------",
              "r-------",
              "district")) assertFalse(denied.getData().contains(secret));
      for (String field :
          List.of(
              "subjectUid", "uri", "query", "headers", "body", "exception", "message", "sharing"))
        assertFalse(data.has(field));
      String message = "SECURITY_AUDIT_RECORD " + denied.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      hibernateService.flushSession();
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          before,
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid)));
      assertEquals(recordsBefore, accessMutationRows(uid).size());
      assertEquals(permissionRecordsBefore, sharingPermissionRows(uid).size());
      var after =
          permissionReportDenialRows().stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(1, after.size());
      assertEquals(denied.getUid(), after.get(0).getUid());
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        configuration.removeLogger(deniedLogger.getName());
        if (prior != null) configuration.addLogger(deniedLogger.getName(), prior);
        deniedLogger.getContext().updateLoggers();
      }
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "false,false",
    "false,true",
    "true,false",
    "true,true"
  })
  void validTypedSharingStillRespectsCommitAndRollback(boolean http, boolean commit)
      throws Exception {
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var requested = sharingValidationRequest(fixture);
      if (http)
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                        "/api/userGroups/" + uid + "/sharing")
                    .session(fixture.session())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(requested)))
            .andExpect(
                result ->
                    assertEquals(
                        204,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      else
        assertFalse(
            webApplicationContext
                .getBean(org.hisp.dhis.sharing.SharingService.class)
                .saveSharing(org.hisp.dhis.user.UserGroup.class, fixture.target(), requested)
                .hasErrorReports());
      hibernateService.flushSession();
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      if (commit) {
        assertEquals(fixture.grant().getUid(), actual.get("owner").asText());
        assertEquals("r-------", actual.get("public").asText());
        assertTrue(actual.get("users").has(fixture.grant().getUid()));
        assertTrue(actual.get("userGroups").has(fixture.group().getUid()));
      } else assertEquals(before, actual);
    } finally {
      resetCommittedFixtures();
    }
  }

  private record SharingValidationFixture(
      org.hisp.dhis.user.UserGroup target,
      org.hisp.dhis.user.User grant,
      org.hisp.dhis.user.UserGroup group,
      org.hisp.dhis.user.User limited,
      MockHttpSession session) {}

  private SharingValidationFixture sharingValidationFixture(boolean denied) throws Exception {
    var loginResult = login("district", 200);
    var session = (MockHttpSession) loginResult.getRequest().getSession(false);
    assertNotNull(session);
    injectAdminIntoSecurityContext();
    var grant = createUserWithAuth("sharingValidationGrant");
    var limited = denied ? createUserWithAuth("sharingValidationDenied", "F_USER_VIEW") : null;
    var groups = webApplicationContext.getBean(org.hisp.dhis.user.UserGroupService.class);
    var group = new org.hisp.dhis.user.UserGroup();
    group.setName("PrivateSharingRecipientGroup");
    groups.addUserGroup(group);
    var target = new org.hisp.dhis.user.UserGroup();
    target.setName("PrivateSharingValidationTarget");
    groups.addUserGroup(target);
    target.getSharing().setOwner(getAdminUid());
    target.getSharing().setPublicAccess("--------");
    target
        .getSharing()
        .addUserAccess(new org.hisp.dhis.user.sharing.UserAccess("r-------", getAdminUid()));
    target
        .getSharing()
        .addUserGroupAccess(
            new org.hisp.dhis.user.sharing.UserGroupAccess("r-------", group.getUid()));
    groups.updateUserGroup(target);
    assertFalse(
        webApplicationContext
            .getBean(org.hisp.dhis.schema.SchemaService.class)
            .getSchema(org.hisp.dhis.user.UserGroup.class)
            .isDataShareable());
    String uid = target.getUid();
    hibernateService.flushSession();
    TestTransaction.flagForCommit();
    TestTransaction.end();
    TestTransaction.start();
    injectAdminIntoSecurityContext();
    return new SharingValidationFixture(groups.getUserGroup(uid), grant, group, limited, session);
  }

  private org.hisp.dhis.user.sharing.Sharing sharingValidationRequest(
      SharingValidationFixture fixture) {
    var sharing = new org.hisp.dhis.user.sharing.Sharing();
    sharing.setOwner(fixture.grant().getUid());
    sharing.setPublicAccess("r-------");
    sharing.addUserAccess(
        new org.hisp.dhis.user.sharing.UserAccess("r-------", fixture.grant().getUid()));
    sharing.addUserGroupAccess(
        new org.hisp.dhis.user.sharing.UserGroupAccess("r-------", fixture.group().getUid()));
    return sharing;
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "INVALID_PUBLIC,POST",
    "INVALID_PUBLIC,PUT",
    "INVALID_GROUP,POST",
    "INVALID_GROUP,PUT",
    "INVALID_USER,POST",
    "INVALID_USER,PUT"
  })
  void legacySharingValidationErrorsDoNotPersistManagedState(String rejection, String verb)
      throws Exception {
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var memoryBefore = mapper.valueToTree(fixture.target().getSharing());
      int permissionRecordsBefore = sharingPermissionRows(uid).size();
      var body = legacySharingValidationBody(fixture, "r-------");
      @SuppressWarnings("unchecked")
      var object = (java.util.Map<String, Object>) body.get("object");
      if (rejection.equals("INVALID_PUBLIC")) object.put("publicAccess", "invalid!");
      else {
        String key = rejection.equals("INVALID_GROUP") ? "userGroupAccesses" : "userAccesses";
        @SuppressWarnings("unchecked")
        var entries = (List<java.util.Map<String, Object>>) object.get(key);
        entries.get(0).put("access", "invalid!");
      }
      var request =
          verb.equals("POST")
              ? post("/api/sharing")
              : org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                  "/api/sharing");
      mvc.perform(
              request
                  .param("type", "userGroup")
                  .param("id", uid)
                  .session(fixture.session())
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(mapper.writeValueAsString(body)))
          .andExpect(
              result ->
                  assertEquals(
                      409,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      var memoryAfter = mapper.valueToTree(fixture.target().getSharing());
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(
          before,
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid)));
      assertEquals(memoryBefore, memoryAfter);
      assertEquals(permissionRecordsBefore, sharingPermissionRows(uid).size());
    } finally {
      resetCommittedFixtures();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({"POST,false", "POST,true", "PUT,false", "PUT,true"})
  void validLegacySharingRetainsDataMaskNormalizationAndTransactionOutcome(
      String verb, boolean commit) throws Exception {
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var request =
          verb.equals("POST")
              ? post("/api/sharing")
              : org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                  "/api/sharing");
      mvc.perform(
              request
                  .param("type", "userGroup")
                  .param("id", uid)
                  .session(fixture.session())
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      mapper.writeValueAsString(legacySharingValidationBody(fixture, "r-r-----"))))
          .andExpect(
              result ->
                  assertEquals(
                      200,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      hibernateService.flushSession();
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      if (commit) {
        assertEquals(getAdminUid(), actual.get("owner").asText());
        assertEquals("r-------", actual.get("public").asText());
        assertEquals(
            "r-------", actual.get("users").get(fixture.grant().getUid()).get("access").asText());
        assertEquals(
            "r-------",
            actual.get("userGroups").get(fixture.group().getUid()).get("access").asText());
      } else assertEquals(before, actual);
    } finally {
      resetCommittedFixtures();
    }
  }

  private java.util.Map<String, Object> legacySharingValidationBody(
      SharingValidationFixture fixture, String access) {
    var object = new java.util.LinkedHashMap<String, Object>();
    object.put("publicAccess", access);
    object.put(
        "userAccesses",
        List.of(
            new java.util.LinkedHashMap<String, Object>(
                java.util.Map.of("id", fixture.grant().getUid(), "access", access))));
    object.put(
        "userGroupAccesses",
        List.of(
            new java.util.LinkedHashMap<String, Object>(
                java.util.Map.of("id", fixture.group().getUid(), "access", access))));
    return java.util.Map.of("object", object);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "DIRECT,false",
    "DIRECT,true",
    "TYPED,false",
    "TYPED,true",
    "LEGACY,false",
    "LEGACY,true"
  })
  void sharingPermissionFieldsHaveSafeBothSinkCompletionRecords(String path, boolean commit)
      throws Exception {
    var prior = captureSharingPermissionLogger();
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var baseline =
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var requested = sharingValidationRequest(fixture);
      requested.getUserGroups().get(fixture.group().getUid()).setAccess("rw------");
      if (path.equals("DIRECT")) {
        fixture.target().setSharing(requested);
        webApplicationContext
            .getBean(org.hisp.dhis.user.UserGroupService.class)
            .updateUserGroup(fixture.target());
      } else if (path.equals("TYPED")) {
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                        "/api/userGroups/" + uid + "/sharing")
                    .session(fixture.session())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(requested)))
            .andExpect(
                result ->
                    assertEquals(
                        204,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      } else {
        mvc.perform(
                post("/api/sharing")
                    .param("type", "userGroup")
                    .param("id", uid)
                    .session(fixture.session())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        mapper.writeValueAsString(
                            legacySharingValidationBody(fixture, "rw------"))))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      }
      if (!path.equals("DIRECT") || !commit) hibernateService.flushSession();
      assertEquals(baseline.size(), sharingPermissionRows(uid).size());
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var added =
          sharingPermissionRows(uid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(1, added.size());
      var row = added.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals("AE-023", row.getCode());
      assertEquals(uid, data.get("subjectUid").asText());
      assertEquals("org.hisp.dhis.user.UserGroup", data.get("subjectType").asText());
      if (path.equals("DIRECT")) {
        assertEquals(getAdminUid(), data.get("actorUid").asText());
        assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
      } else {
        assertFalse(data.has("actorUid"));
        assertEquals("UNRESOLVED_NATIVE_THREAD", data.get("actorSource").asText());
      }
      assertFalse(data.get("initiatorVerified").asBoolean());
      assertEquals("SHARING_PERMISSION_UPDATE_REQUEST", data.get("operation").asText());
      assertEquals("PRE_ENTITY_UPDATE_PERMISSION_FIELDS", data.get("stateScope").asText());
      assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
      assertEquals(commit ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
      assertEquals(!path.equals("LEGACY"), data.get("ownerChanged").asBoolean());
      assertTrue(data.get("publicAccessChanged").asBoolean());
      assertTrue(data.get("userAccessChanged").asBoolean());
      assertTrue(data.get("userGroupAccessChanged").asBoolean());
      assertEquals(1, data.get("previousUserGrantCount").asInt());
      assertEquals(1, data.get("newUserGrantCount").asInt());
      assertEquals(1, data.get("previousGroupGrantCount").asInt());
      assertEquals(1, data.get("newGroupGrantCount").asInt());
      assertFalse(data.has("sharing"));
      assertFalse(data.has("owner"));
      assertFalse(data.has("users"));
      assertFalse(row.getData().contains("PrivateSharing"));
      assertFalse(row.getData().contains("sharingValidationGrant"));
      assertFalse(row.getData().contains(fixture.grant().getUid()));
      assertFalse(row.getData().contains(fixture.group().getUid()));
      assertFalse(row.getData().contains("rw------"));
      assertFalse(row.getData().contains("r-------"));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      if (commit) {
        assertEquals(
            path.equals("LEGACY") ? getAdminUid() : fixture.grant().getUid(),
            actual.get("owner").asText());
        assertEquals(
            path.equals("LEGACY") ? "rw------" : "r-------", actual.get("public").asText());
        assertTrue(actual.get("users").has(fixture.grant().getUid()));
        assertEquals(
            "rw------",
            actual.get("userGroups").get(fixture.group().getUid()).get("access").asText());
      } else assertEquals(before, actual);
    } finally {
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {"ENTITY_NAME", "GRANT_DISPLAY_NAME", "NOOP"})
  void nonPermissionChangesDoNotCreatePermissionRecords(String kind) throws Exception {
    var prior = captureSharingPermissionLogger();
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      int baseline = sharingPermissionRows(uid).size();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      if (kind.equals("ENTITY_NAME")) fixture.target().setName("PrivateNonPermissionName");
      if (kind.equals("GRANT_DISPLAY_NAME"))
        fixture
            .target()
            .getSharing()
            .getUsers()
            .get(getAdminUid())
            .setDisplayName("PrivateGrantDisplayName");
      webApplicationContext
          .getBean(org.hisp.dhis.user.UserGroupService.class)
          .updateUserGroup(fixture.target());
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      assertEquals(baseline, sharingPermissionRows(uid).size());
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      if (kind.equals("GRANT_DISPLAY_NAME"))
        assertEquals(
            "PrivateGrantDisplayName",
            actual.get("users").get(getAdminUid()).get("displayName").asText());
      else assertEquals(before, actual);
      if (kind.equals("ENTITY_NAME"))
        assertEquals(
            "PrivateNonPermissionName",
            jdbc.queryForObject("SELECT name FROM usergroup WHERE uid=?", String.class, uid));
    } finally {
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
    }
  }

  private org.apache.logging.log4j.core.config.LoggerConfig captureSharingPermissionLogger() {
    var configuration = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.SharingPermissionAuditListener.class.getName();
    var prior = configuration.getLoggers().get(name);
    var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(name, isolated);
    logger.getContext().updateLoggers();
    return prior;
  }

  private void restoreSharingPermissionLogger(
      org.apache.logging.log4j.core.config.LoggerConfig prior) {
    var configuration = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.SharingPermissionAuditListener.class.getName();
    configuration.removeLogger(name);
    if (prior != null) configuration.addLogger(name, prior);
    logger.getContext().updateLoggers();
  }

  private List<Audit> sharingPermissionRows(String uid) {
    return repository
        .query(
            AuditQuery.builder()
                .code(Set.of("AE-023"))
                .klass(
                    Set.of(org.hisp.dhis.security.SharingPermissionAuditListener.class.getName()))
                .build())
        .stream()
        .filter(row -> uid.equals(row.getAttributes().get("subjectUid")))
        .toList();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"TYPED", "LEGACY"})
  void requestScopedSharingCommitRetainsTheNativeCallerBeforeSecurityCleanup(String path)
      throws Exception {
    var prior = captureSharingPermissionLogger();
    var osiv = new org.hisp.dhis.webapi.filter.ConditionalOpenEntityManagerInViewFilter();
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      var baseline =
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var requested = sharingValidationRequest(fixture);
      requested.getUserGroups().get(fixture.group().getUid()).setAccess("rw------");
      TestTransaction.flagForRollback();
      TestTransaction.end();
      clearSecurityContext();
      var filterConfig =
          new org.springframework.mock.web.MockFilterConfig(
              webApplicationContext.getServletContext(), "aftaMetadataOsiv");
      filterConfig.addInitParameter("entityManagerFactoryBeanName", "entityManagerFactory");
      osiv.init(filterConfig);
      var requestMvc =
          MockMvcBuilders.webAppContextSetup(webApplicationContext)
              .addFilters(osiv)
              .apply(SecurityMockMvcConfigurers.springSecurity(security))
              .build();
      if (path.equals("TYPED"))
        requestMvc
            .perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                        "/api/userGroups/" + uid + "/sharing")
                    .session(fixture.session())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(requested)))
            .andExpect(
                result ->
                    assertEquals(
                        204,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      else
        requestMvc
            .perform(
                post("/api/sharing")
                    .param("type", "userGroup")
                    .param("id", uid)
                    .session(fixture.session())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        mapper.writeValueAsString(
                            legacySharingValidationBody(fixture, "rw------"))))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()));
      assertFalse(org.hisp.dhis.user.CurrentUserUtil.hasCurrentUser());
      var added =
          sharingPermissionRows(uid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(1, added.size());
      var row = added.get(0);
      var data = mapper.readTree(row.getData());
      assertEquals(getAdminUid(), data.get("actorUid").asText());
      assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
      assertEquals("COMMITTED", data.get("outcome").asText());
      assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
      assertFalse(data.get("initiatorVerified").asBoolean());
      assertEquals("PRE_ENTITY_UPDATE_PERMISSION_FIELDS", data.get("stateScope").asText());
      assertEquals(!path.equals("LEGACY"), data.get("ownerChanged").asBoolean());
      assertTrue(data.get("publicAccessChanged").asBoolean());
      assertTrue(data.get("userAccessChanged").asBoolean());
      assertTrue(data.get("userGroupAccessChanged").asBoolean());
      assertFalse(row.getData().contains("PrivateSharing"));
      assertFalse(row.getData().contains("sharingValidationGrant"));
      assertFalse(row.getData().contains(fixture.grant().getUid()));
      assertFalse(row.getData().contains(fixture.group().getUid()));
      String message = "SECURITY_AUDIT_RECORD " + row.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      assertEquals(
          path.equals("LEGACY") ? getAdminUid() : fixture.grant().getUid(),
          actual.get("owner").asText());
      assertEquals(path.equals("LEGACY") ? "rw------" : "r-------", actual.get("public").asText());
      assertTrue(actual.get("users").has(fixture.grant().getUid()));
      assertEquals(
          "rw------",
          actual.get("userGroups").get(fixture.group().getUid()).get("access").asText());
    } finally {
      osiv.destroy();
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
    }
  }

  private void cleanupRecords() {
    var tx = new TransactionTemplate(transactions);
    tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    tx.executeWithoutResult(
        status -> {
          if (jdbc.queryForObject("SELECT to_regclass('audit')", String.class) == null) {
            try {
              jdbc.execute(
                  new ClassPathResource(
                          "org/hisp/dhis/db/migration/2.34/V2_34_8__Create_Audit_Table.sql")
                      .getContentAsString(StandardCharsets.UTF_8));
            } catch (java.io.IOException e) {
              throw new IllegalStateException("Unable to load audit migration fixture", e);
            }
          }
          String[] classes = {
            AuthenticationAuditListener.class.getName(),
            org.hisp.dhis.security.PasswordRestoreAuditListener.class.getName(),
            org.hisp.dhis.security.SessionDestroyedAuditListener.class.getName(),
            org.hisp.dhis.security.ApiTokenMutationAuditListener.class.getName(),
            org.hisp.dhis.security.TwoFactorMutationAuditListener.class.getName(),
            org.hisp.dhis.security.UserAccountMutationAuditListener.class.getName(),
            org.hisp.dhis.security.UserAccessMutationAuditListener.class.getName(),
            org.hisp.dhis.security.UserAccountStatusAuditListener.class.getName(),
            org.hisp.dhis.security.GroupMembershipMutationAuditListener.class.getName(),
            org.hisp.dhis.security.RoleAssignmentMutationAuditListener.class.getName(),
            org.hisp.dhis.security.SecuritySettingMutationAuditListener.class.getName(),
            org.hisp.dhis.security.JobConfigurationMutationAuditListener.class.getName(),
            org.hisp.dhis.security.JobStartAuditListener.class.getName(),
            org.hisp.dhis.security.JobFinishAuditListener.class.getName(),
            org.hisp.dhis.security.PermissionReportDenialAuditListener.class.getName(),
            org.hisp.dhis.webapi.security.AccessDeniedAuditListener.class.getName(),
            org.hisp.dhis.security.SharingPermissionAuditListener.class.getName()
          };
          jdbc.update(
              "DELETE FROM audit WHERE klass IN ("
                  + String.join(",", java.util.Collections.nCopies(classes.length, "?"))
                  + ")",
              (Object[]) classes);
        });
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-http-pg-auth-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "APPLY,false",
    "APPLY,true",
    "DRY_RUN,false",
    "DRY_RUN,true",
    "NOOP,false",
    "NOOP,true"
  })
  void cascadeSharingHasMatchingNativePermissionRecords(String mode, boolean commit)
      throws Exception {
    var prior = captureSharingPermissionLogger();
    try {
      var fixture = sharingValidationFixture(false);
      var manager =
          webApplicationContext.getBean(org.hisp.dhis.common.IdentifiableObjectManager.class);
      var target = org.hisp.dhis.test.TestBase.createVisualization('C');
      target.setName("PrivateCascadeVisualization");
      var initial =
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(getAdminUid())
              .publicAccess("--------")
              .build();
      if (mode.equals("NOOP")) {
        initial.addUserAccess(
            new org.hisp.dhis.user.sharing.UserAccess("rw------", fixture.grant().getUid()));
        initial.addUserGroupAccess(
            new org.hisp.dhis.user.sharing.UserGroupAccess("rw------", fixture.group().getUid()));
      }
      target.setSharing(initial);
      manager.save(target, false);
      String uid = target.getUid();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      target = manager.get(org.hisp.dhis.visualization.Visualization.class, uid);
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, uid));
      var baseline =
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var source =
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(getAdminUid())
              .publicAccess("--------")
              .build()
              .addUserAccess(
                  new org.hisp.dhis.user.sharing.UserAccess("rw------", fixture.grant().getUid()))
              .addUserGroupAccess(
                  new org.hisp.dhis.user.sharing.UserGroupAccess(
                      "rw------", fixture.group().getUid()));
      var dashboard = new org.hisp.dhis.dashboard.Dashboard();
      dashboard.setSharing(source);
      var item = new org.hisp.dhis.dashboard.DashboardItem();
      item.setVisualization(target);
      dashboard.setItems(List.of(item));
      int reportDenialsBefore = permissionReportDenialRows().size();
      var params = new org.hisp.dhis.sharing.CascadeSharingParameters();
      params.setUser(org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails());
      params.setDryRun(mode.equals("DRY_RUN"));
      var report =
          webApplicationContext
              .getBean(org.hisp.dhis.sharing.CascadeSharingService.class)
              .cascadeSharing(dashboard, params);
      assertFalse(report.hasErrors());
      assertEquals(reportDenialsBefore, permissionReportDenialRows().size());
      assertEquals(mode.equals("NOOP") ? 0 : 1, report.getUpdateObjects().size());
      if (mode.equals("APPLY")) {
        assertEquals(
            "r-------", target.getSharing().getUsers().get(fixture.grant().getUid()).getAccess());
        assertEquals(
            "r-------",
            target.getSharing().getUserGroups().get(fixture.group().getUid()).getAccess());
      }
      assertEquals("rw------", source.getUsers().get(fixture.grant().getUid()).getAccess());
      assertEquals("rw------", source.getUserGroups().get(fixture.group().getUid()).getAccess());
      // Cascade mutates the managed target in place; no explicit manager update call follows it.
      hibernateService.flushSession();
      assertEquals(baseline.size(), sharingPermissionRows(uid).size());
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var added =
          sharingPermissionRows(uid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(mode.equals("APPLY") ? 1 : 0, added.size());
      if (mode.equals("APPLY")) {
        var row = added.get(0);
        var data = mapper.readTree(row.getData());
        assertEquals("AE-023", row.getCode());
        assertEquals(uid, data.get("subjectUid").asText());
        assertEquals("org.hisp.dhis.visualization.Visualization", data.get("subjectType").asText());
        assertEquals(getAdminUid(), data.get("actorUid").asText());
        assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
        assertFalse(data.get("initiatorVerified").asBoolean());
        assertEquals("SHARING_PERMISSION_UPDATE_REQUEST", data.get("operation").asText());
        assertEquals("PRE_ENTITY_UPDATE_PERMISSION_FIELDS", data.get("stateScope").asText());
        assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
        assertEquals(commit ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
        assertFalse(data.get("ownerChanged").asBoolean());
        assertFalse(data.get("publicAccessChanged").asBoolean());
        assertTrue(data.get("userAccessChanged").asBoolean());
        assertTrue(data.get("userGroupAccessChanged").asBoolean());
        assertEquals(0, data.get("previousUserGrantCount").asInt());
        assertEquals(1, data.get("newUserGrantCount").asInt());
        assertEquals(0, data.get("previousGroupGrantCount").asInt());
        assertEquals(1, data.get("newGroupGrantCount").asInt());
        for (String secret :
            List.of(
                "PrivateCascade",
                fixture.grant().getUid(),
                fixture.group().getUid(),
                "rw------",
                "r-------")) assertFalse(row.getData().contains(secret));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, uid));
      if (mode.equals("APPLY") && commit) {
        assertEquals(getAdminUid(), actual.get("owner").asText());
        assertEquals("--------", actual.get("public").asText());
        assertEquals(
            "r-------", actual.get("users").get(fixture.grant().getUid()).get("access").asText());
        assertEquals(
            "r-------",
            actual.get("userGroups").get(fixture.group().getUid()).get("access").asText());
      } else assertEquals(before, actual);
    } finally {
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "false,false",
    "false,true",
    "true,false",
    "true,true"
  })
  void mixedCascadePermissionsRespectAtomicDenialAndBothSinks(boolean atomic, boolean commit)
      throws Exception {
    var prior = captureSharingPermissionLogger();
    var priorDenial = capturePermissionReportDenialLogger();
    try {
      var fixture = sharingValidationFixture(true);
      var manager =
          webApplicationContext.getBean(org.hisp.dhis.common.IdentifiableObjectManager.class);
      var allowed = org.hisp.dhis.test.TestBase.createVisualization('A');
      allowed.setName("PrivateMixedCascadeAllowed");
      allowed.setSharing(
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(fixture.limited().getUid())
              .publicAccess("--------")
              .build());
      var denied = org.hisp.dhis.test.TestBase.createVisualization('D');
      denied.setName("PrivateMixedCascadeDenied");
      denied.setSharing(
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(getAdminUid())
              .publicAccess("--------")
              .build());
      manager.save(allowed, false);
      manager.save(denied, false);
      String allowedUid = allowed.getUid();
      String deniedUid = denied.getUid();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      allowed = manager.get(org.hisp.dhis.visualization.Visualization.class, allowedUid);
      denied = manager.get(org.hisp.dhis.visualization.Visualization.class, deniedUid);
      var allowedBefore =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, allowedUid));
      var deniedBefore =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, deniedUid));
      var baseline =
          java.util.stream.Stream.concat(
                  sharingPermissionRows(allowedUid).stream(),
                  sharingPermissionRows(deniedUid).stream())
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      injectSecurityContextUser(fixture.limited());
      var caller = org.hisp.dhis.user.CurrentUserUtil.getCurrentUserDetails();
      var acl = webApplicationContext.getBean(org.hisp.dhis.security.acl.AclService.class);
      assertTrue(acl.canUpdate(caller, allowed));
      assertFalse(acl.canUpdate(caller, denied));
      var source =
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(fixture.limited().getUid())
              .publicAccess("--------")
              .build()
              .addUserAccess(
                  new org.hisp.dhis.user.sharing.UserAccess("rw------", fixture.grant().getUid()))
              .addUserGroupAccess(
                  new org.hisp.dhis.user.sharing.UserGroupAccess(
                      "rw------", fixture.group().getUid()));
      var dashboard = new org.hisp.dhis.dashboard.Dashboard();
      dashboard.setSharing(source);
      var allowedItem = new org.hisp.dhis.dashboard.DashboardItem();
      allowedItem.setVisualization(allowed);
      var deniedItem = new org.hisp.dhis.dashboard.DashboardItem();
      deniedItem.setVisualization(denied);
      dashboard.setItems(List.of(allowedItem, deniedItem));
      var params = new org.hisp.dhis.sharing.CascadeSharingParameters();
      params.setUser(caller);
      params.setAtomic(atomic);
      var denialBaseline =
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var report =
          webApplicationContext
              .getBean(org.hisp.dhis.sharing.CascadeSharingService.class)
              .cascadeSharing(dashboard, params);
      assertTrue(report.hasErrors());
      assertTrue(
          report.getErrorReports().stream()
              .anyMatch(error -> error.getErrorCode() == org.hisp.dhis.feedback.ErrorCode.E3001));
      var deniedObservations =
          permissionReportDenialRows().stream()
              .filter(row -> !denialBaseline.contains(row.getUid()))
              .toList();
      assertEquals(1, deniedObservations.size());
      var deniedObservation = deniedObservations.get(0);
      var denialData = mapper.readTree(deniedObservation.getData());
      assertEquals("DENIED", denialData.get("outcome").asText());
      assertEquals("ACCESS_DENIED", denialData.get("operation").asText());
      assertEquals("CASCADE_UPDATE_DENIED", denialData.get("denialKind").asText());
      assertEquals("E3001", denialData.get("permissionErrorCode").asText());
      assertEquals("PERMISSION_ERROR_REPORT", denialData.get("observationScope").asText());
      assertEquals("DENIAL_OBSERVATION", denialData.get("completionScope").asText());
      assertEquals(fixture.limited().getUid(), denialData.get("actorUid").asText());
      assertEquals(fixture.limited().getUid(), denialData.get("evaluatedUid").asText());
      assertEquals("NATIVE_THREAD_UID_SNAPSHOT", denialData.get("actorSource").asText());
      assertEquals("NATIVE_PERMISSION_CHECK_ARGUMENT", denialData.get("evaluationSource").asText());
      assertFalse(denialData.get("initiatorVerified").asBoolean());
      assertTrue(denialData.get("transactionObserved").asBoolean());
      for (String secret :
          List.of(
              allowedUid,
              deniedUid,
              fixture.grant().getUid(),
              fixture.group().getUid(),
              "PrivateMixed",
              "sharingValidationDenied",
              "rw------",
              "r-------",
              "district")) assertFalse(deniedObservation.getData().contains(secret));
      for (String field :
          List.of(
              "subjectUid",
              "uri",
              "query",
              "headers",
              "body",
              "exception",
              "message",
              "sharing",
              "parameters")) assertFalse(denialData.has(field));
      String denialMessage = "SECURITY_AUDIT_RECORD " + deniedObservation.getData();
      assertEquals(1, capture.messages.stream().filter(denialMessage::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(denialMessage::equals)
              .count());
      assertEquals(1, report.getErrorReports().size());
      assertEquals(atomic ? 0 : 1, report.getUpdateObjects().size());
      if (!atomic) {
        assertEquals(1, report.getUpdateObjects().get("visualizations").size());
        assertEquals(
            "r-------", allowed.getSharing().getUsers().get(fixture.grant().getUid()).getAccess());
        assertEquals(
            "r-------",
            allowed.getSharing().getUserGroups().get(fixture.group().getUid()).getAccess());
      } else {
        assertTrue(allowed.getSharing().getUsers().isEmpty());
        assertTrue(allowed.getSharing().getUserGroups().isEmpty());
      }
      assertTrue(denied.getSharing().getUsers().isEmpty());
      assertTrue(denied.getSharing().getUserGroups().isEmpty());
      hibernateService.flushSession();
      assertEquals(
          baseline.size(),
          sharingPermissionRows(allowedUid).size() + sharingPermissionRows(deniedUid).size());
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var denialsAfter =
          permissionReportDenialRows().stream()
              .filter(row -> !denialBaseline.contains(row.getUid()))
              .toList();
      assertEquals(1, denialsAfter.size());
      assertEquals(deniedObservation.getUid(), denialsAfter.get(0).getUid());
      var allowedRows =
          sharingPermissionRows(allowedUid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      var deniedRows =
          sharingPermissionRows(deniedUid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertTrue(deniedRows.isEmpty());
      assertEquals(atomic ? 0 : 1, allowedRows.size());
      if (!atomic) {
        var row = allowedRows.get(0);
        var data = mapper.readTree(row.getData());
        assertEquals(allowedUid, data.get("subjectUid").asText());
        assertEquals("org.hisp.dhis.visualization.Visualization", data.get("subjectType").asText());
        assertEquals(fixture.limited().getUid(), data.get("actorUid").asText());
        assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
        assertFalse(data.get("initiatorVerified").asBoolean());
        assertEquals("SHARING_PERMISSION_UPDATE_REQUEST", data.get("operation").asText());
        assertEquals("PRE_ENTITY_UPDATE_PERMISSION_FIELDS", data.get("stateScope").asText());
        assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
        assertEquals(commit ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
        assertFalse(data.get("ownerChanged").asBoolean());
        assertFalse(data.get("publicAccessChanged").asBoolean());
        assertTrue(data.get("userAccessChanged").asBoolean());
        assertTrue(data.get("userGroupAccessChanged").asBoolean());
        assertEquals(0, data.get("previousUserGrantCount").asInt());
        assertEquals(1, data.get("newUserGrantCount").asInt());
        assertEquals(0, data.get("previousGroupGrantCount").asInt());
        assertEquals(1, data.get("newGroupGrantCount").asInt());
        for (String secret :
            List.of(
                "PrivateMixed",
                fixture.grant().getUid(),
                fixture.group().getUid(),
                "rw------",
                "r-------")) assertFalse(row.getData().contains(secret));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      var allowedAfter =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, allowedUid));
      var deniedAfter =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, deniedUid));
      assertEquals(deniedBefore, deniedAfter);
      if (!atomic && commit) {
        assertEquals(fixture.limited().getUid(), allowedAfter.get("owner").asText());
        assertEquals("--------", allowedAfter.get("public").asText());
        assertEquals(
            "r-------",
            allowedAfter.get("users").get(fixture.grant().getUid()).get("access").asText());
        assertEquals(
            "r-------",
            allowedAfter.get("userGroups").get(fixture.group().getUid()).get("access").asText());
      } else assertEquals(allowedBefore, allowedAfter);
    } finally {
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
      restorePermissionReportDenialLogger(priorDenial);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "VALID,false", "VALID,true", "MIXED_ATOMIC,false", "MIXED_ATOMIC,true",
    "MIXED_BEST_EFFORT,false", "MIXED_BEST_EFFORT,true", "VALIDATE,false", "VALIDATE,true"
  })
  void bulkSharingPatchHasBoundedNativePermissionEvidence(String mode, boolean commit)
      throws Exception {
    var prior = captureSharingPermissionLogger();
    try {
      var fixture = sharingValidationFixture(false);
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var baseline =
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      boolean mixed = mode.startsWith("MIXED_");
      var ids = mixed ? List.of(uid, "Missing0001") : List.of(uid);
      var users =
          java.util.Map.of(
              fixture.grant().getUid(),
              java.util.Map.of("id", fixture.grant().getUid(), "access", "rw------"));
      var groups =
          java.util.Map.of(
              fixture.group().getUid(),
              java.util.Map.of("id", fixture.group().getUid(), "access", "rw------"));
      var body =
          java.util.Map.of(
              "userGroups",
              ids,
              "patch",
              List.of(
                  java.util.Map.of("op", "replace", "path", "/sharing/users", "value", users),
                  java.util.Map.of(
                      "op", "replace", "path", "/sharing/userGroups", "value", groups)));
      var request =
          org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                  "/api/userGroups/sharing")
              .session(fixture.session())
              .contentType("application/json-patch+json")
              .content(mapper.writeValueAsString(body));
      request.param("atomic", Boolean.toString(mode.equals("MIXED_ATOMIC")));
      if (mode.equals("VALIDATE")) request.param("importMode", "VALIDATE");
      mvc.perform(request)
          .andExpect(
              result ->
                  assertEquals(
                      mixed ? 409 : 200,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      hibernateService.flushSession();
      assertEquals(baseline.size(), sharingPermissionRows(uid).size());
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      boolean applied = mode.equals("VALID") || mode.equals("MIXED_BEST_EFFORT");
      var added =
          sharingPermissionRows(uid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(applied ? 1 : 0, added.size());
      assertTrue(sharingPermissionRows("Missing0001").isEmpty());
      if (applied) {
        var row = added.get(0);
        var data = mapper.readTree(row.getData());
        assertEquals(uid, data.get("subjectUid").asText());
        assertEquals("org.hisp.dhis.user.UserGroup", data.get("subjectType").asText());
        assertEquals(getAdminUid(), data.get("actorUid").asText());
        assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
        assertFalse(data.get("initiatorVerified").asBoolean());
        assertEquals("SHARING_PERMISSION_UPDATE_REQUEST", data.get("operation").asText());
        assertEquals("PRE_ENTITY_UPDATE_PERMISSION_FIELDS", data.get("stateScope").asText());
        assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
        assertEquals(commit ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
        assertFalse(data.get("ownerChanged").asBoolean());
        assertFalse(data.get("publicAccessChanged").asBoolean());
        assertTrue(data.get("userAccessChanged").asBoolean());
        assertTrue(data.get("userGroupAccessChanged").asBoolean());
        assertEquals(1, data.get("previousUserGrantCount").asInt());
        assertEquals(1, data.get("newUserGrantCount").asInt());
        assertEquals(1, data.get("previousGroupGrantCount").asInt());
        assertEquals(1, data.get("newGroupGrantCount").asInt());
        for (String secret :
            List.of(
                "PrivateSharing",
                "sharingValidationGrant",
                fixture.grant().getUid(),
                fixture.group().getUid(),
                "rw------",
                "r-------",
                "Missing0001")) assertFalse(row.getData().contains(secret));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      if (applied && commit) {
        assertEquals(getAdminUid(), actual.get("owner").asText());
        assertEquals("--------", actual.get("public").asText());
        assertFalse(actual.get("users").has(getAdminUid()));
        assertEquals(
            "rw------", actual.get("users").get(fixture.grant().getUid()).get("access").asText());
        assertEquals(
            "rw------",
            actual.get("userGroups").get(fixture.group().getUid()).get("access").asText());
      } else assertEquals(before, actual);
    } finally {
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "false,false",
    "false,true",
    "true,false",
    "true,true"
  })
  void userGroupDeleteHookPreservesSharingWhenImportIsVetoed(boolean blocked, boolean commit)
      throws Exception {
    var prior = captureSharingPermissionLogger();
    try {
      var fixture = sharingValidationFixture(false);
      String groupUid = fixture.group().getUid();
      String targetUid = fixture.target().getUid();
      if (blocked) {
        var configurations =
            webApplicationContext.getBean(org.hisp.dhis.configuration.ConfigurationService.class);
        var config = configurations.getConfiguration();
        config.setFeedbackRecipients(fixture.group());
        configurations.setConfiguration(config);
        hibernateService.flushSession();
        TestTransaction.flagForCommit();
        TestTransaction.end();
        TestTransaction.start();
        injectAdminIntoSecurityContext();
      }
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, targetUid));
      var permissionRecordsBefore =
          sharingPermissionRows(targetUid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      mvc.perform(
              org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                      "/api/userGroups/" + groupUid)
                  .session(fixture.session()))
          .andExpect(
              result ->
                  assertEquals(
                      blocked ? 409 : 200,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      hibernateService.flushSession();
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, targetUid));
      assertEquals(
          blocked || !commit ? 1 : 0,
          jdbc.queryForObject(
              "SELECT count(*) FROM usergroup WHERE uid=?", Integer.class, groupUid));
      if (blocked || !commit) assertEquals(before, actual);
      else {
        assertFalse(actual.get("userGroups").has(groupUid));
        assertEquals(before.get("users"), actual.get("users"));
        assertEquals(before.get("owner"), actual.get("owner"));
        assertEquals(before.get("public"), actual.get("public"));
      }
      var added =
          sharingPermissionRows(targetUid).stream()
              .filter(row -> !permissionRecordsBefore.contains(row.getUid()))
              .toList();
      assertEquals(blocked ? 0 : 1, added.size());
      if (!blocked)
        assertSqlSharingRemovalRecord(
            added.get(0),
            targetUid,
            "org.hisp.dhis.user.UserGroup",
            getAdminUid(),
            commit,
            groupUid);
    } finally {
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "PRESENT,false",
    "PRESENT,true",
    "ABSENT,false",
    "ABSENT,true",
    "QUOTED,false",
    "QUOTED,true"
  })
  void sqlSharingCleanupReturnsOnlyChangedRows(String kind, boolean commit) throws Exception {
    try {
      var fixture = sharingValidationFixture(false);
      String targetUid = fixture.target().getUid();
      String untouchedUid = fixture.group().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, targetUid));
      var untouchedBefore =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, untouchedUid));
      String grantUid =
          kind.equals("PRESENT")
              ? fixture.group().getUid()
              : kind.equals("ABSENT") ? fixture.grant().getUid() : "Quoted'Group";
      var store = webApplicationContext.getBean(org.hisp.dhis.user.UserGroupStore.class);
      var returned = store.removeUserGroupFromSharingAndReturnAffected(grantUid, "usergroup");
      assertEquals(kind.equals("PRESENT") ? Set.of(targetUid) : Set.of(), Set.copyOf(returned));
      assertEquals(kind.equals("PRESENT") ? 1 : 0, returned.size());
      assertTrue(
          store.removeUserGroupFromSharingAndReturnAffected(grantUid, "usergroup").isEmpty());
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, targetUid));
      var untouchedAfter =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, untouchedUid));
      assertEquals(untouchedBefore, untouchedAfter);
      if (kind.equals("PRESENT") && commit) {
        assertFalse(actual.get("userGroups").has(grantUid));
        assertEquals(before.get("users"), actual.get("users"));
        assertEquals(before.get("owner"), actual.get("owner"));
        assertEquals(before.get("public"), actual.get("public"));
      } else assertEquals(before, actual);
    } finally {
      resetCommittedFixtures();
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void sqlSharingManagerCollectsOnlyReturnedTargets(boolean commit) throws Exception {
    var prior = captureSharingPermissionLogger();
    try {
      var fixture = sharingValidationFixture(false);
      String groupUid = fixture.group().getUid();
      String targetUid = fixture.target().getUid();
      var manager =
          webApplicationContext.getBean(org.hisp.dhis.common.IdentifiableObjectManager.class);
      var visualization = org.hisp.dhis.test.TestBase.createVisualization('S');
      visualization.setName("PrivateSqlSharingTarget");
      visualization.setSharing(
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(getAdminUid())
              .publicAccess("--------")
              .build()
              .addUserGroupAccess(
                  new org.hisp.dhis.user.sharing.UserGroupAccess("r-------", groupUid)));
      manager.save(visualization, false);
      String visualizationUid = visualization.getUid();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, targetUid));
      var visualizationBefore =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?",
                  String.class,
                  visualizationUid));
      var unaffectedBefore =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, groupUid));
      var baseline =
          java.util.stream.Stream.of(targetUid, visualizationUid, groupUid)
              .flatMap(uid -> sharingPermissionRows(uid).stream())
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      manager.removeUserGroupFromSharing(groupUid);
      manager.removeUserGroupFromSharing(
          groupUid); // repeat has no matching grants, hence no events
      hibernateService.flushSession();
      assertEquals(
          baseline.size(),
          java.util.stream.Stream.of(targetUid, visualizationUid, groupUid)
              .mapToInt(uid -> sharingPermissionRows(uid).size())
              .sum());
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      var groupRows =
          sharingPermissionRows(targetUid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      var visualRows =
          sharingPermissionRows(visualizationUid).stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(1, groupRows.size());
      assertEquals(1, visualRows.size());
      assertTrue(
          sharingPermissionRows(groupUid).stream()
              .allMatch(row -> baseline.contains(row.getUid())));
      assertSqlSharingRemovalRecord(
          groupRows.get(0),
          targetUid,
          "org.hisp.dhis.user.UserGroup",
          getAdminUid(),
          commit,
          groupUid);
      assertSqlSharingRemovalRecord(
          visualRows.get(0),
          visualizationUid,
          "org.hisp.dhis.visualization.Visualization",
          getAdminUid(),
          commit,
          groupUid);
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, targetUid));
      var visualizationAfter =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?",
                  String.class,
                  visualizationUid));
      var unaffectedAfter =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, groupUid));
      assertEquals(unaffectedBefore, unaffectedAfter);
      if (commit) {
        assertFalse(actual.get("userGroups").has(groupUid));
        assertFalse(visualizationAfter.get("userGroups").has(groupUid));
        assertEquals(before.get("users"), actual.get("users"));
        assertEquals(before.get("owner"), actual.get("owner"));
        assertEquals(before.get("public"), actual.get("public"));
        assertEquals(visualizationBefore.get("users"), visualizationAfter.get("users"));
        assertEquals(visualizationBefore.get("owner"), visualizationAfter.get("owner"));
        assertEquals(visualizationBefore.get("public"), visualizationAfter.get("public"));
      } else {
        assertEquals(before, actual);
        assertEquals(visualizationBefore, visualizationAfter);
      }
    } finally {
      resetCommittedFixtures();
      restoreSharingPermissionLogger(prior);
    }
  }

  private void assertSqlSharingRemovalRecord(
      Audit row, String uid, String type, String actorUid, boolean commit, String removedGroupUid)
      throws Exception {
    var data = mapper.readTree(row.getData());
    assertEquals("AE-023", row.getCode());
    assertEquals(uid, data.get("subjectUid").asText());
    assertEquals(type, data.get("subjectType").asText());
    assertEquals(actorUid, data.get("actorUid").asText());
    assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
    assertFalse(data.get("initiatorVerified").asBoolean());
    assertEquals("SQL_GROUP_GRANT_REMOVAL", data.get("operation").asText());
    assertEquals("SQL_UPDATE_RETURNED_UID", data.get("stateScope").asText());
    assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
    assertEquals(commit ? "COMMITTED" : "ROLLED_BACK", data.get("outcome").asText());
    assertEquals(1, data.get("removedGroupGrantCount").asInt());
    assertFalse(data.has("previousGroupGrantCount"));
    assertFalse(data.has("newGroupGrantCount"));
    assertFalse(data.has("ownerChanged"));
    for (String secret :
        List.of("PrivateSharing", "PrivateSqlSharing", removedGroupUid, "rw------", "r-------"))
      assertFalse(row.getData().contains(secret));
    String message = "SECURITY_AUDIT_RECORD " + row.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "APPLICATION_FORBIDDEN,false",
    "APPLICATION_FORBIDDEN,true",
    "SPRING_ACCESS_DENIED,false",
    "SPRING_ACCESS_DENIED,true",
    "ALLOWED_READ,false",
    "ALLOWED_READ,true"
  })
  void mvcAccessDenialsReachBothSinksBeforeRequestRollback(String kind, boolean commit)
      throws Exception {
    var deniedLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.webapi.security.AccessDeniedAuditListener.class);
    var configuration = deniedLogger.getContext().getConfiguration();
    var prior = configuration.getLoggers().get(deniedLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            deniedLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(deniedLogger.getName(), isolated);
    deniedLogger.getContext().updateLoggers();
    try {
      var fixture = sharingValidationFixture(true);
      jdbc.execute(
          new ClassPathResource(
                  "org/hisp/dhis/db/migration/2.36/V2_36_9__Add_custom_jsonb_functions_for_sharing.sql")
              .getContentAsString(StandardCharsets.UTF_8));
      String uid = fixture.target().getUid();
      fixture.target().getSharing().setPublicAccess("r-------");
      webApplicationContext
          .getBean(org.hisp.dhis.user.UserGroupService.class)
          .updateUserGroup(fixture.target());
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var settingsBefore =
          jdbc.queryForList(
              "SELECT value FROM systemsetting WHERE name=?", String.class, "minPasswordLength");
      var session =
          (MockHttpSession)
              login(fixture.limited().getUsername(), "district", 200)
                  .getRequest()
                  .getSession(false);
      var permissionRecordsBefore =
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var baseline =
          denialRows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet());
      var request =
          kind.equals("APPLICATION_FORBIDDEN")
              ? org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                  "/api/userGroups/" + uid)
              : kind.equals("SPRING_ACCESS_DENIED")
                  ? post("/api/systemSettings/minPasswordLength")
                      .contentType(MediaType.TEXT_PLAIN)
                      .content("15")
                  : org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                      "/api/userGroups/" + uid);
      mvc.perform(
              request
                  .session(session)
                  .param("auditPrivateMarker", "PrivateDeniedQuery")
                  .header("X-Audit-Private", "PrivateDeniedHeader"))
          .andExpect(
              result ->
                  assertEquals(
                      kind.equals("ALLOWED_READ") ? 200 : 403,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      var addedBeforeCompletion =
          denialRows().stream().filter(row -> !baseline.contains(row.getUid())).toList();
      assertEquals(kind.equals("ALLOWED_READ") ? 0 : 1, addedBeforeCompletion.size());
      if (!kind.equals("ALLOWED_READ")) {
        var row = addedBeforeCompletion.get(0);
        var data = mapper.readTree(row.getData());
        assertEquals("AE-024", row.getCode());
        assertEquals("ACCESS_DENIED", data.get("operation").asText());
        assertEquals("DENIED", data.get("outcome").asText());
        assertEquals(kind, data.get("denialKind").asText());
        assertEquals("MVC_EXCEPTION_HANDLER", data.get("observationScope").asText());
        assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
        assertEquals(fixture.limited().getUid(), data.get("actorUid").asText());
        assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
        assertFalse(data.get("initiatorVerified").asBoolean());
        assertTrue(data.get("transactionObserved").asBoolean());
        for (String secret :
            List.of(
                uid,
                "PrivateSharing",
                "sharingValidationDenied",
                "PrivateDeniedQuery",
                "PrivateDeniedHeader",
                "district",
                "/api/",
                "minPasswordLength")) assertFalse(row.getData().contains(secret));
        for (String field :
            List.of("uri", "query", "headers", "body", "exception", "message", "subjectUid"))
          assertFalse(data.has(field));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          addedBeforeCompletion.stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()),
          denialRows().stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()));
      var actual =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      if (kind.equals("ALLOWED_READ")) {
        // Read serialization can enrich display labels. Compare all permission fields unchanged.
        for (var sharing : List.of(before, actual)) {
          for (String grants : List.of("users", "userGroups")) {
            sharing
                .get(grants)
                .elements()
                .forEachRemaining(
                    grant ->
                        ((com.fasterxml.jackson.databind.node.ObjectNode) grant)
                            .remove("displayName"));
          }
        }
      }
      assertEquals(before, actual);
      assertEquals(
          permissionRecordsBefore,
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()));
      assertEquals(
          1, jdbc.queryForObject("SELECT count(*) FROM usergroup WHERE uid=?", Integer.class, uid));
      assertEquals(
          settingsBefore,
          jdbc.queryForList(
              "SELECT value FROM systemsetting WHERE name=?", String.class, "minPasswordLength"));
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        configuration.removeLogger(deniedLogger.getName());
        if (prior != null) configuration.addLogger(deniedLogger.getName(), prior);
        deniedLogger.getContext().updateLoggers();
      }
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "AJAX,false",
    "AJAX,true",
    "BROWSER,false",
    "BROWSER,true",
    "PUBLIC,false",
    "PUBLIC,true"
  })
  void authenticationRequiredEntryPointPreservesResponseAndBothSinks(String mode, boolean commit)
      throws Exception {
    var deniedLogger = (Logger) LogManager.getLogger(AccessDeniedAuditListener.class);
    var configuration = deniedLogger.getContext().getConfiguration();
    var prior = configuration.getLoggers().get(deniedLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            deniedLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(deniedLogger.getName(), isolated);
    deniedLogger.getContext().updateLoggers();
    try {
      clearSecurityContext();
      var baseline =
          denialRows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet());
      var reportsBefore =
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var request =
          org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                  mode.equals("PUBLIC") ? "/api/locales/ui" : "/api/me")
              .param("auditPrivateMarker", "PrivateEntryPointQuery")
              .header("X-Audit-Private", "PrivateEntryPointHeader");
      if (mode.equals("AJAX")) request.header("X-Requested-With", "XMLHttpRequest");
      var result = mvc.perform(request).andReturn();
      assertEquals(
          mode.equals("PUBLIC") ? 200 : mode.equals("AJAX") ? 401 : 302,
          result.getResponse().getStatus(),
          result.getResponse().getContentAsString());
      if (mode.equals("AJAX")) {
        assertTrue(result.getResponse().getContentType().contains("application/json"));
        assertEquals(
            "Unauthorized",
            mapper.readTree(result.getResponse().getContentAsString()).get("message").asText());
      }
      if (mode.equals("BROWSER"))
        assertTrue(result.getResponse().getRedirectedUrl().endsWith("/login/"));
      var added = denialRows().stream().filter(row -> !baseline.contains(row.getUid())).toList();
      assertEquals(mode.equals("PUBLIC") ? 0 : 1, added.size());
      if (!added.isEmpty()) {
        var row = added.get(0);
        var data = mapper.readTree(row.getData());
        assertEquals("AE-024", row.getCode());
        assertEquals("AUTHENTICATION_REQUIRED", data.get("denialKind").asText());
        assertEquals("SECURITY_ENTRY_POINT", data.get("observationScope").asText());
        assertEquals("ACCESS_DENIED", data.get("operation").asText());
        assertEquals("DENIED", data.get("outcome").asText());
        assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
        assertEquals("UNRESOLVED_NATIVE_THREAD", data.get("actorSource").asText());
        assertFalse(data.has("actorUid"));
        assertFalse(data.get("initiatorVerified").asBoolean());
        assertTrue(data.get("transactionObserved").asBoolean());
        for (String secret : List.of("PrivateEntryPoint", "/api/", "XMLHttpRequest"))
          assertFalse(row.getData().contains(secret));
        for (String field :
            List.of("uri", "query", "headers", "body", "exception", "message", "subjectUid"))
          assertFalse(data.has(field));
        String message = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(message::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(message::equals)
                .count());
      }
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          added.stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet()),
          denialRows().stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()));
      assertEquals(
          reportsBefore,
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()));
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        configuration.removeLogger(deniedLogger.getName());
        if (prior != null) configuration.addLogger(deniedLogger.getName(), prior);
        deniedLogger.getContext().updateLoggers();
      }
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,false,false", "true,false,true", "true,true,false", "true,true,true",
    "false,false,false", "false,false,true", "false,true,false", "false,true,true"
  })
  void httpBasicOutcomesReachBothSinksWithoutEntryPointDuplicates(
      boolean success, boolean xml, boolean commit) throws Exception {
    try {
      clearSecurityContext();
      String password = success ? "district" : "fixture-private-wrong-password";
      String encoded =
          java.util.Base64.getEncoder()
              .encodeToString(("admin:" + password).getBytes(StandardCharsets.UTF_8));
      var response =
          mvc.perform(
                  org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/me")
                      .header("Authorization", "Basic " + encoded)
                      .header("X-Forwarded-For", "198.51.100.99")
                      .header("X-Audit-Private", "PrivateBasicHeader")
                      .param("auditPrivateMarker", "PrivateBasicQuery")
                      .accept(xml ? MediaType.APPLICATION_XML : MediaType.APPLICATION_JSON)
                      .with(
                          request -> {
                            request.setRemoteAddr("203.0.113.24");
                            return request;
                          }))
              .andReturn()
              .getResponse();
      // Authentication success is independent of the endpoint representation result.
      assertEquals(
          success ? (xml ? 406 : 200) : 401, response.getStatus(), response.getContentAsString());
      assertNull(response.getRedirectedUrl());
      if (!success) {
        assertTrue(
            response
                .getContentType()
                .contains(
                    xml ? MediaType.APPLICATION_XML_VALUE : MediaType.APPLICATION_JSON_VALUE));
        if (xml) assertTrue(response.getContentAsString().contains("Unauthorized"));
        else
          assertEquals(
              "Unauthorized",
              mapper.readTree(response.getContentAsString()).get("message").asText());
      }
      String eventId = success ? "AE-007" : "AE-008";
      String outcome = success ? "SUCCESS" : "FAILURE";
      assertBoth(eventId, outcome);
      var rows =
          repository.query(
              AuditQuery.builder()
                  .code(Set.of("AE-007", "AE-008"))
                  .klass(Set.of(AuthenticationAuditListener.class.getName()))
                  .build());
      assertEquals(1, rows.size());
      var row = rows.get(0);
      for (String secret : List.of(encoded, "PrivateBasic", "Authorization", "/api/"))
        assertFalse(row.getData().contains(secret));
      var data = mapper.readTree(row.getData());
      assertEquals("UsernamePasswordAuthenticationToken", data.get("authenticationType").asText());
      if (success) assertEquals(getAdminUid(), data.get("subjectUid").asText());
      else assertFalse(data.has("subjectUid"));
      for (String field :
          List.of("credentials", "password", "headers", "query", "uri", "exception"))
        assertFalse(data.has(field));
      assertTrue(denialRows().isEmpty());
      assertTrue(permissionReportDenialRows().isEmpty());
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertBoth(eventId, outcome);
      var retained =
          repository.query(
              AuditQuery.builder()
                  .code(Set.of("AE-007", "AE-008"))
                  .klass(Set.of(AuthenticationAuditListener.class.getName()))
                  .build());
      assertEquals(List.of(row.getUid()), retained.stream().map(Audit::getUid).toList());
      assertTrue(denialRows().isEmpty());
      assertTrue(permissionReportDenialRows().isEmpty());
    } finally {
      resetCommittedFixtures();
    }
  }

  private List<Audit> denialRows() {
    return repository.query(
        AuditQuery.builder()
            .code(Set.of("AE-024"))
            .klass(Set.of(org.hisp.dhis.webapi.security.AccessDeniedAuditListener.class.getName()))
            .build());
  }

  private List<Audit> permissionReportDenialRows() {
    return repository.query(
        AuditQuery.builder()
            .code(Set.of("AE-024"))
            .klass(
                Set.of(org.hisp.dhis.security.PermissionReportDenialAuditListener.class.getName()))
            .build());
  }

  private org.apache.logging.log4j.core.config.LoggerConfig capturePermissionReportDenialLogger() {
    var configuration = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.PermissionReportDenialAuditListener.class.getName();
    var prior = configuration.getLoggers().get(name);
    var isolated = new org.apache.logging.log4j.core.config.LoggerConfig(name, Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(name, isolated);
    logger.getContext().updateLoggers();
    return prior;
  }

  private void restorePermissionReportDenialLogger(
      org.apache.logging.log4j.core.config.LoggerConfig prior) {
    var configuration = logger.getContext().getConfiguration();
    String name = org.hisp.dhis.security.PermissionReportDenialAuditListener.class.getName();
    configuration.removeLogger(name);
    if (prior != null) configuration.addLogger(name, prior);
    logger.getContext().updateLoggers();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void typedSharingDenialStopsAtMvcWithoutDuplicateReport(boolean commit) throws Exception {
    var deniedLogger =
        (Logger)
            LogManager.getLogger(org.hisp.dhis.webapi.security.AccessDeniedAuditListener.class);
    var configuration = deniedLogger.getContext().getConfiguration();
    var prior = configuration.getLoggers().get(deniedLogger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            deniedLogger.getName(), Level.INFO, false);
    isolated.addAppender(capture, null, null);
    isolated.addAppender(logFileAppender, null, null);
    configuration.addLogger(deniedLogger.getName(), isolated);
    deniedLogger.getContext().updateLoggers();
    try {
      var fixture = sharingValidationFixture(true);
      jdbc.execute(
          new ClassPathResource(
                  "org/hisp/dhis/db/migration/2.36/V2_36_9__Add_custom_jsonb_functions_for_sharing.sql")
              .getContentAsString(StandardCharsets.UTF_8));
      fixture.target().getSharing().setPublicAccess("r-------");
      webApplicationContext
          .getBean(org.hisp.dhis.user.UserGroupService.class)
          .updateUserGroup(fixture.target());
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      String uid = fixture.target().getUid();
      var before =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid));
      var baseline =
          denialRows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet());
      var reportBaseline =
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var permissionBaseline =
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var session =
          (MockHttpSession)
              login(fixture.limited().getUsername(), "district", 200)
                  .getRequest()
                  .getSession(false);
      mvc.perform(
              org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                      "/api/userGroups/" + uid + "/sharing")
                  .session(session)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(mapper.writeValueAsString(sharingValidationRequest(fixture))))
          .andExpect(
              result ->
                  assertEquals(
                      403,
                      result.getResponse().getStatus(),
                      result.getResponse().getContentAsString()));
      var observations =
          denialRows().stream().filter(row -> !baseline.contains(row.getUid())).toList();
      assertEquals(1, observations.size());
      var record = observations.get(0);
      var data = mapper.readTree(record.getData());
      assertEquals("APPLICATION_FORBIDDEN", data.get("denialKind").asText());
      assertEquals("MVC_EXCEPTION_HANDLER", data.get("observationScope").asText());
      assertEquals("DENIED", data.get("outcome").asText());
      assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
      assertEquals(fixture.limited().getUid(), data.get("actorUid").asText());
      assertFalse(data.has("permissionErrorCode"));
      assertFalse(data.has("subjectUid"));
      assertFalse(record.getData().contains(uid));
      String message = "SECURITY_AUDIT_RECORD " + record.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      assertEquals(
          reportBaseline,
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()));
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          before,
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM usergroup WHERE uid=?", String.class, uid)));
      assertEquals(
          permissionBaseline,
          sharingPermissionRows(uid).stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()));
      assertEquals(
          1, denialRows().stream().filter(row -> !baseline.contains(row.getUid())).count());
      assertEquals(
          reportBaseline,
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet()));
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        configuration.removeLogger(deniedLogger.getName());
        if (prior != null) configuration.addLogger(deniedLogger.getName(), prior);
        deniedLogger.getContext().updateLoggers();
      }
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "false,false",
    "false,true",
    "true,false",
    "true,true"
  })
  void httpCascadeReportDenialsHaveOneProducerAndSeparatePermissionCompletion(
      boolean atomic, boolean commit) throws Exception {
    var priorPermission = captureSharingPermissionLogger();
    var priorDenial = capturePermissionReportDenialLogger();
    try {
      var fixture = sharingValidationFixture(true);
      jdbc.execute(
          new ClassPathResource(
                  "org/hisp/dhis/db/migration/2.36/V2_36_9__Add_custom_jsonb_functions_for_sharing.sql")
              .getContentAsString(StandardCharsets.UTF_8));
      var manager =
          webApplicationContext.getBean(org.hisp.dhis.common.IdentifiableObjectManager.class);
      var allowed = org.hisp.dhis.test.TestBase.createVisualization('H');
      allowed.setName("PrivateHttpCascadeAllowed");
      allowed.setSharing(
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(fixture.limited().getUid())
              .publicAccess("--------")
              .build());
      var denied = org.hisp.dhis.test.TestBase.createVisualization('I');
      denied.setName("PrivateHttpCascadeDenied");
      denied.setSharing(
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(getAdminUid())
              .publicAccess("--------")
              .build());
      manager.save(allowed, false);
      manager.save(denied, false);
      String allowedUid = allowed.getUid();
      String deniedUid = denied.getUid();
      var dashboard = new org.hisp.dhis.dashboard.Dashboard();
      dashboard.setAutoFields();
      dashboard.setName("PrivateHttpCascadeDashboard");
      dashboard.setSharing(
          org.hisp.dhis.user.sharing.Sharing.builder()
              .owner(fixture.limited().getUid())
              .publicAccess("--------")
              .build()
              .addUserAccess(
                  new org.hisp.dhis.user.sharing.UserAccess("rw------", fixture.grant().getUid()))
              .addUserGroupAccess(
                  new org.hisp.dhis.user.sharing.UserGroupAccess(
                      "rw------", fixture.group().getUid())));
      var first = new org.hisp.dhis.dashboard.DashboardItem();
      first.setVisualization(allowed);
      var second = new org.hisp.dhis.dashboard.DashboardItem();
      second.setVisualization(denied);
      dashboard.setItems(List.of(first, second));
      manager.save(dashboard, false);
      String dashboardUid = dashboard.getUid();
      hibernateService.flushSession();
      TestTransaction.flagForCommit();
      TestTransaction.end();
      TestTransaction.start();
      injectAdminIntoSecurityContext();
      var beforeAllowed =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, allowedUid));
      var beforeDenied =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, deniedUid));
      var baseline =
          permissionReportDenialRows().stream()
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var mvcBaseline =
          denialRows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet());
      var permissionBaseline =
          java.util.stream.Stream.concat(
                  sharingPermissionRows(allowedUid).stream(),
                  sharingPermissionRows(deniedUid).stream())
              .map(Audit::getUid)
              .collect(java.util.stream.Collectors.toSet());
      var session =
          (MockHttpSession)
              login(fixture.limited().getUsername(), "district", 200)
                  .getRequest()
                  .getSession(false);
      var response =
          mvc.perform(
                  post("/api/dashboards/cascadeSharing/" + dashboardUid)
                      .session(session)
                      .param("atomic", Boolean.toString(atomic)))
              .andExpect(
                  result ->
                      assertEquals(
                          200,
                          result.getResponse().getStatus(),
                          result.getResponse().getContentAsString()))
              .andReturn();
      var report = mapper.readTree(response.getResponse().getContentAsString());
      assertEquals(1, report.get("errorReports").size());
      assertEquals("E3001", report.get("errorReports").get(0).get("errorCode").asText());
      assertEquals(atomic ? 0 : 1, report.get("updateObjects").size());
      var observations =
          permissionReportDenialRows().stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .toList();
      assertEquals(1, observations.size());
      var record = observations.get(0);
      var data = mapper.readTree(record.getData());
      assertEquals("CASCADE_UPDATE_DENIED", data.get("denialKind").asText());
      assertEquals("E3001", data.get("permissionErrorCode").asText());
      assertEquals("PERMISSION_ERROR_REPORT", data.get("observationScope").asText());
      assertEquals("DENIED", data.get("outcome").asText());
      assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
      assertEquals(fixture.limited().getUid(), data.get("actorUid").asText());
      assertEquals(fixture.limited().getUid(), data.get("evaluatedUid").asText());
      assertFalse(data.get("initiatorVerified").asBoolean());
      for (String secret :
          List.of(
              allowedUid,
              deniedUid,
              dashboardUid,
              "PrivateHttpCascade",
              "sharingValidationDenied",
              "rw------",
              "r-------",
              "parameters",
              "/api/")) assertFalse(record.getData().contains(secret));
      String message = "SECURITY_AUDIT_RECORD " + record.getData();
      assertEquals(1, capture.messages.stream().filter(message::equals).count());
      assertEquals(
          1,
          Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
              .filter(message::equals)
              .count());
      assertEquals(
          mvcBaseline,
          denialRows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet()));
      // The ambient transaction flushes after HTTP security cleanup; do not infer its caller.
      assertFalse(org.hisp.dhis.user.CurrentUserUtil.hasCurrentUser());
      hibernateService.flushSession();
      if (commit) TestTransaction.flagForCommit();
      else TestTransaction.flagForRollback();
      TestTransaction.end();
      assertEquals(
          1,
          permissionReportDenialRows().stream()
              .filter(row -> !baseline.contains(row.getUid()))
              .count());
      assertEquals(
          mvcBaseline,
          denialRows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet()));
      var allowedRows =
          sharingPermissionRows(allowedUid).stream()
              .filter(row -> !permissionBaseline.contains(row.getUid()))
              .toList();
      assertEquals(atomic ? 0 : 1, allowedRows.size());
      assertTrue(
          sharingPermissionRows(deniedUid).stream()
              .allMatch(row -> permissionBaseline.contains(row.getUid())));
      if (!atomic) {
        var row = allowedRows.get(0);
        var permission = mapper.readTree(row.getData());
        assertEquals("SHARING_PERMISSION_UPDATE_REQUEST", permission.get("operation").asText());
        assertEquals(commit ? "COMMITTED" : "ROLLED_BACK", permission.get("outcome").asText());
        assertFalse(permission.has("actorUid"));
        assertEquals("UNRESOLVED_NATIVE_THREAD", permission.get("actorSource").asText());
        assertTrue(permission.get("userAccessChanged").asBoolean());
        assertTrue(permission.get("userGroupAccessChanged").asBoolean());
        String permissionMessage = "SECURITY_AUDIT_RECORD " + row.getData();
        assertEquals(1, capture.messages.stream().filter(permissionMessage::equals).count());
        assertEquals(
            1,
            Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
                .filter(permissionMessage::equals)
                .count());
      }
      var afterAllowed =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, allowedUid));
      var afterDenied =
          mapper.readTree(
              jdbc.queryForObject(
                  "SELECT sharing::text FROM visualization WHERE uid=?", String.class, deniedUid));
      assertEquals(beforeDenied, afterDenied);
      if (!atomic && commit) {
        assertEquals(fixture.limited().getUid(), afterAllowed.get("owner").asText());
        assertEquals("--------", afterAllowed.get("public").asText());
        assertEquals(
            "r-------",
            afterAllowed.get("users").get(fixture.grant().getUid()).get("access").asText());
        assertEquals(
            "r-------",
            afterAllowed.get("userGroups").get(fixture.group().getUid()).get("access").asText());
      } else assertEquals(beforeAllowed, afterAllowed);
    } finally {
      try {
        resetCommittedFixtures();
      } finally {
        restorePermissionReportDenialLogger(priorDenial);
        restoreSharingPermissionLogger(priorPermission);
      }
    }
  }
}
