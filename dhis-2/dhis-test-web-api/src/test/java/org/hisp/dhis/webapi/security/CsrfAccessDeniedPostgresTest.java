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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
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
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.test.config.PostgresTestConfig;
import org.hisp.dhis.test.config.PostgresTestConfigOverride;
import org.hisp.dhis.test.webapi.PostgresControllerIntegrationTestBase;
import org.hisp.dhis.webapi.security.config.WebMvcConfig;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Transactional
@ContextConfiguration(
    inheritLocations = false,
    classes = {
      PostgresTestConfig.class,
      WebMvcConfig.class,
      CsrfAccessDeniedPostgresTest.Config.class
    })
class CsrfAccessDeniedPostgresTest extends PostgresControllerIntegrationTestBase {
  static class Config {
    @Bean
    org.springframework.beans.factory.InitializingBean csrfAuditSchema(JdbcTemplate jdbc) {
      return () -> {
        if (jdbc.queryForObject("SELECT to_regclass('audit')", String.class) == null)
          jdbc.execute(
              new ClassPathResource(
                      "org/hisp/dhis/db/migration/2.34/V2_34_8__Create_Audit_Table.sql")
                  .getContentAsString(StandardCharsets.UTF_8));
      };
    }

    @Bean
    PostgresTestConfigOverride postgresTestConfigOverride() {
      var overrides = new PostgresTestConfigOverride();
      overrides.setProperty("audit.logger", "on");
      overrides.setProperty("audit.database", "on");
      overrides.setProperty("http.security.csrf.enabled", "on");
      for (String scope : List.of("api", "metadata", "tracker", "aggregate"))
        overrides.setProperty("audit." + scope, "DISABLED");
      return overrides;
    }
  }

  @Autowired
  @Qualifier("springSecurityFilterChain")
  private FilterChainProxy security;

  @Autowired private JdbcTemplate jdbc;
  @Autowired private AuditRepository repository;
  @Autowired private PlatformTransactionManager transactions;
  @Autowired private DhisConfigurationProvider config;
  @TempDir Path directory;
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;
  private FileAppender appender;
  private Path logFile;

  @BeforeEach
  void setupAudit() {
    assertTrue(config.isEnabled(ConfigurationKey.CSRF_ENABLED));
    assertTrue(
        security.getFilterChains().stream()
            .flatMap(chain -> chain.getFilters().stream())
            .anyMatch(CsrfFilter.class::isInstance));
    mvc =
        MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(
                org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers
                    .springSecurity(security))
            .build();
    TestTransaction.flagForCommit();
    TestTransaction.end();
    TestTransaction.start();
    clearSecurityContext();
    logger = (Logger) LogManager.getLogger(AccessDeniedAuditListener.class);
    var configuration = logger.getContext().getConfiguration();
    original = configuration.getLoggers().get(logger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(logger.getName(), Level.INFO, false);
    capture.start();
    isolated.addAppender(capture, null, null);
    logFile = directory.resolve("csrf-audit.log");
    appender =
        FileAppender.newBuilder()
            .setName("csrf-native-file")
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
    appender.start();
    isolated.addAppender(appender, null, null);
    configuration.addLogger(logger.getName(), isolated);
    logger.getContext().updateLoggers();
  }

  @AfterEach
  void cleanupAudit() {
    try {
      clearSecurityContext();
      if (TestTransaction.isActive()) {
        TestTransaction.flagForRollback();
        TestTransaction.end();
      }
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
      var settings =
          webApplicationContext.getBean(org.hisp.dhis.setting.SystemSettingsService.class);
      settings.clearCurrentSettings();
      org.springframework.test.util.ReflectionTestUtils.setField(settings, "allSettings", null);
      TestTransaction.start();
    } finally {
      if (logger != null) {
        var configuration = logger.getContext().getConfiguration();
        configuration.removeLogger(logger.getName());
        if (original != null) configuration.addLogger(logger.getName(), original);
        logger.getContext().updateLoggers();
      }
      if (appender != null) appender.stop();
      capture.stop();
    }
  }

  @ParameterizedTest
  @CsvSource({
    "MISSING,false",
    "MISSING,true",
    "INVALID,false",
    "INVALID,true",
    "VALID,false",
    "VALID,true"
  })
  void realCsrfCookieAndHeaderControlCollectionAndMutation(String mode, boolean commit)
      throws Exception {
    var bootstrap = cookie(null);
    var login =
        mvc.perform(
                post("/api/auth/login")
                    .cookie(bootstrap)
                    .header("X-XSRF-TOKEN", bootstrap.getValue())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        mapper.writeValueAsString(
                            java.util.Map.of("username", "admin", "password", "district"))))
            .andExpect(
                result ->
                    assertEquals(
                        200,
                        result.getResponse().getStatus(),
                        result.getResponse().getContentAsString()))
            .andReturn();
    var authenticated = (MockHttpSession) login.getRequest().getSession(false);
    assertNotNull(authenticated);
    var token = cookie(authenticated);
    var before =
        jdbc.queryForList(
            "SELECT value FROM systemsetting WHERE name=?", String.class, "minPasswordLength");
    var baseline = rows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet());
    var request =
        post("/api/systemSettings/minPasswordLength")
            .session(authenticated)
            .contentType(MediaType.TEXT_PLAIN)
            .content("15")
            .header("X-Private-Audit", "PrivateCsrfHeader");
    if (!mode.equals("MISSING"))
      request
          .cookie(token)
          .header("X-XSRF-TOKEN", mode.equals("VALID") ? token.getValue() : "PrivateInvalidCsrf");
    mvc.perform(request)
        .andExpect(
            result ->
                assertEquals(
                    mode.equals("VALID") ? 200 : 403,
                    result.getResponse().getStatus(),
                    result.getResponse().getContentAsString()));
    var added = rows().stream().filter(row -> !baseline.contains(row.getUid())).toList();
    assertEquals(mode.equals("VALID") ? 0 : 1, added.size());
    if (!mode.equals("VALID"))
      assertRecord(
          added.get(0),
          mode.equals("MISSING") ? "CSRF_MISSING_TOKEN" : "CSRF_INVALID_TOKEN",
          getAdminUid(),
          token.getValue());
    if (commit) TestTransaction.flagForCommit();
    else TestTransaction.flagForRollback();
    TestTransaction.end();
    assertEquals(
        added.stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet()),
        rows().stream()
            .filter(row -> !baseline.contains(row.getUid()))
            .map(Audit::getUid)
            .collect(java.util.stream.Collectors.toSet()));
    var actual =
        jdbc.queryForList(
            "SELECT value FROM systemsetting WHERE name=?", String.class, "minPasswordLength");
    if (mode.equals("VALID") && commit) assertEquals(List.of("15"), actual);
    else assertEquals(before, actual);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void anonymousCsrfDenialDoesNotInferActorFromCredentials(boolean commit) throws Exception {
    var baseline = rows().stream().map(Audit::getUid).collect(java.util.stream.Collectors.toSet());
    mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    mapper.writeValueAsString(
                        java.util.Map.of(
                            "username",
                            "PrivateSubmittedName",
                            "password",
                            "PrivateSubmittedPassword"))))
        .andExpect(
            result ->
                assertEquals(
                    403,
                    result.getResponse().getStatus(),
                    result.getResponse().getContentAsString()));
    var added = rows().stream().filter(row -> !baseline.contains(row.getUid())).toList();
    assertEquals(1, added.size());
    assertRecord(added.get(0), "CSRF_MISSING_TOKEN", null, "PrivateSubmittedPassword");
    if (commit) TestTransaction.flagForCommit();
    else TestTransaction.flagForRollback();
    TestTransaction.end();
    assertEquals(1, rows().stream().filter(row -> !baseline.contains(row.getUid())).count());
  }

  @Test
  void safeGetNeedsNoTokenAndAddsNoDenial() throws Exception {
    int before = rows().size();
    assertNotNull(cookie(null));
    assertEquals(before, rows().size());
  }

  private Cookie cookie(MockHttpSession authenticated) throws Exception {
    var request = get("/api/locales/ui");
    if (authenticated != null) request.session(authenticated);
    MvcResult result =
        mvc.perform(request)
            .andExpect(
                response ->
                    assertEquals(
                        200,
                        response.getResponse().getStatus(),
                        response.getResponse().getContentAsString()))
            .andReturn();
    Cookie token = result.getResponse().getCookie("XSRF-TOKEN");
    assertNotNull(token);
    assertFalse(token.getValue().isBlank());
    assertFalse(token.isHttpOnly());
    return token;
  }

  private List<Audit> rows() {
    return repository.query(
        AuditQuery.builder()
            .code(Set.of("AE-024"))
            .klass(Set.of(AccessDeniedAuditListener.class.getName()))
            .build());
  }

  private void assertRecord(Audit row, String kind, String actorUid, String privateToken)
      throws Exception {
    var data = mapper.readTree(row.getData());
    assertEquals("DENIED", data.get("outcome").asText());
    assertEquals("ACCESS_DENIED", data.get("operation").asText());
    assertEquals(kind, data.get("denialKind").asText());
    assertEquals("SECURITY_FILTER", data.get("observationScope").asText());
    assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
    assertFalse(data.get("initiatorVerified").asBoolean());
    if (actorUid == null) {
      assertFalse(data.has("actorUid"));
      assertEquals("UNRESOLVED_NATIVE_THREAD", data.get("actorSource").asText());
    } else {
      assertEquals(actorUid, data.get("actorUid").asText());
      assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
    }
    for (String secret :
        List.of(
            privateToken,
            "PrivateSubmittedName",
            "PrivateSubmittedPassword",
            "PrivateInvalidCsrf",
            "PrivateCsrfHeader",
            "/api/",
            "district")) assertFalse(row.getData().contains(secret));
    for (String field :
        List.of(
            "uri",
            "query",
            "headers",
            "body",
            "exception",
            "message",
            "csrfToken",
            "sessionId",
            "cookie",
            "subjectUid")) assertFalse(data.has(field));
    String message = "SECURITY_AUDIT_RECORD " + row.getData();
    assertEquals(1, capture.messages.stream().filter(message::equals).count());
    assertEquals(
        1,
        Files.readAllLines(logFile, StandardCharsets.UTF_8).stream()
            .filter(message::equals)
            .count());
    assertEquals(kind, row.getAttributes().get("denialKind"));
    assertEquals("SECURITY_FILTER", row.getAttributes().get("observationScope"));
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("csrf-native-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
