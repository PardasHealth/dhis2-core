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
package org.hisp.dhis.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.apikey.ApiTokenAuthenticationToken;
import org.hisp.dhis.security.oidc.DhisOidcUser;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.*;
import org.springframework.security.oauth2.client.authentication.OAuth2LoginAuthenticationToken;

class AuthenticationDualAuditTest {
  private final SecurityAuditPersistence persistence = mock(SecurityAuditPersistence.class);
  private final DhisConfigurationProvider config = mock(DhisConfigurationProvider.class);
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void setup() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(true);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
    logger = (Logger) LogManager.getLogger(AuthenticationAuditListener.class);
    var configuration = logger.getContext().getConfiguration();
    original = configuration.getLoggers().get(logger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(logger.getName(), Level.INFO, false);
    capture.start();
    isolated.addAppender(capture, null, null);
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
  }

  enum Kind {
    SUCCESS,
    FAILURE,
    LOGOUT
  }

  @ParameterizedTest
  @EnumSource(Kind.class)
  void requiredEventsHaveIdenticalCorrelatedLogAndDatabasePayloads(Kind kind) throws Exception {
    var actor =
        UsernamePasswordAuthenticationToken.authenticated(
            "actor", "fixture-private-password", List.of());
    var event =
        switch (kind) {
          case SUCCESS -> new AuthenticationSuccessEvent(actor);
          case FAILURE ->
              new AuthenticationFailureBadCredentialsEvent(
                  actor, new BadCredentialsException("fixture-private-failure"));
          case LOGOUT -> new LogoutSuccessEvent(actor);
        };
    listener().onApplicationEvent(event);
    Audit audit = persisted();
    String expectedId =
        switch (kind) {
          case SUCCESS -> "AE-007";
          case FAILURE -> "AE-008";
          case LOGOUT -> "AE-009";
        };
    assertEquals(expectedId, audit.getCode());
    assertEquals("actor", audit.getCreatedBy());
    assertEquals(1, capture.messages.size());
    assertEquals("SECURITY_AUDIT_RECORD " + audit.getData(), capture.messages.get(0));
    var json = mapper.readTree(audit.getData());
    assertEquals(expectedId, json.get("eventId").asText());
    assertEquals(audit.getUid(), json.get("recordId").asText());
    assertDoesNotThrow(() -> UUID.fromString(audit.getUid()));
    assertFalse(audit.getData().contains("fixture-private"));
  }

  @Test
  void unknownTokenOwnerDoesNotUseTokenMaterialAsActor() {
    var token = new ApiTokenAuthenticationToken("fixture-private-token");
    listener()
        .onApplicationEvent(
            new AuthenticationFailureBadCredentialsEvent(
                token, new BadCredentialsException("fixture-private-token")));
    Audit audit = persisted();
    assertEquals("", audit.getCreatedBy());
    assertFalse(audit.getData().contains("fixture-private-token"));
  }

  @Test
  void mappedOidcUsesLocalPrincipalIdentity() throws Exception {
    var auth = mock(OAuth2LoginAuthenticationToken.class);
    var principal = mock(DhisOidcUser.class);
    when(principal.getUsername()).thenReturn("local-user");
    when(principal.getUid()).thenReturn("Local123456");
    when(auth.getPrincipal()).thenReturn(principal);
    when(auth.getName()).thenReturn("external-subject");
    listener().onApplicationEvent(new AuthenticationSuccessEvent(auth));
    var audit = persisted();
    assertEquals("local-user", audit.getCreatedBy());
    assertEquals("Local123456", mapper.readTree(audit.getData()).get("subjectUid").asText());
    assertFalse(audit.getData().contains("external-subject"));
  }

  @Test
  void interactiveDuplicateDoesNotCreateAnotherCanonicalRecord() {
    listener().onApplicationEvent(new InteractiveAuthenticationSuccessEvent(actor(), getClass()));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void disabledSinksDoNotInspectAuthenticationOrPersist() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    var auth = mock(org.springframework.security.core.Authentication.class);
    listener().onApplicationEvent(new AuthenticationSuccessEvent(auth));
    verifyNoInteractions(auth, persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void loggerOnlyDoesNotPersist() {
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    listener().onApplicationEvent(new AuthenticationSuccessEvent(actor()));
    verifyNoInteractions(persistence);
    assertEquals(1, capture.messages.size());
  }

  @Test
  void databaseOnlyDoesNotEmitCanonicalInfoRecord() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    listener().onApplicationEvent(new AuthenticationSuccessEvent(actor()));
    assertNotNull(persisted());
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void infoLevelSuppressionDoesNotSuppressDatabaseRecord() {
    org.apache.logging.log4j.core.config.Configurator.setLevel(logger.getName(), Level.WARN);
    listener().onApplicationEvent(new AuthenticationSuccessEvent(actor()));
    assertNotNull(persisted());
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void persistenceFailureEscapesWithoutSensitiveCauseOrDiagnostic() {
    doThrow(new IllegalStateException("fixture-private-store-error"))
        .when(persistence)
        .persist(any());
    var failure =
        assertThrows(
            IllegalStateException.class,
            () -> listener().onApplicationEvent(new AuthenticationSuccessEvent(actor())));
    assertNull(failure.getCause());
    assertFalse(failure.getMessage().contains("fixture-private"));
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  @Test
  void serializationFailureDoesNotReachPersistenceOrLeakException() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(new JsonProcessingException("fixture-private-serialization") {});
    var listener = new AuthenticationAuditListener(persistence, config, broken);
    assertThrows(
        IllegalStateException.class,
        () -> listener.onApplicationEvent(new AuthenticationSuccessEvent(actor())));
    verifyNoInteractions(persistence);
    assertEquals(
        List.of("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-007 action=FAIL_EVENT"),
        capture.messages);
  }

  @Test
  void nulInAttemptedActorRemainsInPayloadButCannotBreakPostgresTextColumn() throws Exception {
    String attempted = "before" + (char) 0 + "after";
    var token = UsernamePasswordAuthenticationToken.unauthenticated(attempted, null);
    listener()
        .onApplicationEvent(
            new AuthenticationFailureBadCredentialsEvent(
                token, new BadCredentialsException("Bad credentials")));
    Audit audit = persisted();
    assertEquals("before\\u0000after", audit.getCreatedBy());
    assertEquals(attempted, mapper.readTree(audit.getData()).get("actor").asText());
    assertFalse(capture.messages.get(0).contains(String.valueOf((char) 0)));
  }

  @ParameterizedTest
  @EnumSource(Kind.class)
  void asyncMulticasterCannotDeferRequiredCollection(Kind kind) {
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    List<Runnable> queued = new ArrayList<>();
    multicaster.setTaskExecutor(queued::add);
    multicaster.addApplicationListener(listener());
    AbstractAuthenticationEvent event =
        switch (kind) {
          case SUCCESS -> new AuthenticationSuccessEvent(actor());
          case FAILURE ->
              new AuthenticationFailureBadCredentialsEvent(
                  actor(), new BadCredentialsException("fixture-private-failure"));
          case LOGOUT -> new LogoutSuccessEvent(actor());
        };
    multicaster.multicastEvent(event);
    assertTrue(queued.isEmpty(), "Required collection must finish in the publisher thread");
    Audit audit = persisted();
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
  }

  @Test
  void asyncMulticasterCannotHideRequiredStorageFailureFromPublisher() {
    doThrow(new IllegalStateException("fixture-private-store-error"))
        .when(persistence)
        .persist(any());
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    List<Runnable> queued = new ArrayList<>();
    multicaster.setTaskExecutor(queued::add);
    multicaster.addApplicationListener(listener());
    var failure =
        assertThrows(
            IllegalStateException.class,
            () -> multicaster.multicastEvent(new AuthenticationSuccessEvent(actor())));
    assertNull(failure.getCause());
    assertTrue(queued.isEmpty());
    assertFalse(failure.getMessage().contains("fixture-private"));
  }

  private AuthenticationAuditListener listener() {
    return new AuthenticationAuditListener(persistence, config, mapper);
  }

  private static UsernamePasswordAuthenticationToken actor() {
    return UsernamePasswordAuthenticationToken.authenticated("actor", null, List.of());
  }

  private Audit persisted() {
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    return captor.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-dual-auth-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
