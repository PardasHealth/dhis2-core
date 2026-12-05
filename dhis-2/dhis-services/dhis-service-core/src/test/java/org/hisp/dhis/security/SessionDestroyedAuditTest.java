/*
 * Copyright (c) 2004-2026, University of Oslo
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

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

class SessionDestroyedAuditTest {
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
    logger = (Logger) LogManager.getLogger(SessionDestroyedAuditListener.class);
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

  @Test
  void nativeUidIsCollectedWithoutSessionIdsOrAuthenticationSecrets() throws Exception {
    var principal = mock(org.hisp.dhis.user.UserDetails.class);
    when(principal.getUid()).thenReturn("NativeUsr01");
    var auth = authentication(principal);
    listener()
        .onApplicationEvent(
            event(
                List.of(new org.springframework.security.core.context.SecurityContextImpl(auth))));
    var audit = record();
    assertEquals("AE-013", audit.getCode());
    assertEquals("SYSTEM", audit.getCreatedBy());
    var data = mapper.readTree(audit.getData());
    assertEquals("NativeUsr01", data.get("subjectUids").get(0).asText());
    assertEquals("UNSPECIFIED", data.get("cause").asText());
    assertEquals("OBSERVED", data.get("outcome").asText());
    assertFalse(data.get("initiatorVerified").asBoolean());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
    verify(auth, never()).getCredentials();
    verify(auth, never()).getDetails();
    verify(auth, never()).getName();
    verify(principal, never()).getUsername();
    verify(principal, never()).getPassword();
  }

  @Test
  void mappedOidcUidDoesNotExposeTokensOrClaims() throws Exception {
    var principal = mock(org.hisp.dhis.security.oidc.DhisOidcUser.class);
    when(principal.getUid()).thenReturn("NativeUsr01");
    listener()
        .onApplicationEvent(
            event(
                List.of(
                    new org.springframework.security.core.context.SecurityContextImpl(
                        authentication(principal)))));
    assertEquals(
        "NativeUsr01", mapper.readTree(record().getData()).get("subjectUids").get(0).asText());
    verify(principal, never()).getIdToken();
    verify(principal, never()).getClaims();
    verify(principal, never()).getAttributes();
  }

  @Test
  void opaquePrincipalIsNotUsedAsIdentity() throws Exception {
    listener()
        .onApplicationEvent(
            event(
                List.of(
                    new org.springframework.security.core.context.SecurityContextImpl(
                        authentication("fixture-private-token")))));
    var audit = record();
    assertFalse(audit.getData().contains("fixture-private"));
    assertTrue(mapper.readTree(audit.getData()).get("subjectUids").isEmpty());
  }

  @Test
  void duplicateContextsDoNotDuplicateSubjectUids() throws Exception {
    var principal = mock(org.hisp.dhis.user.UserDetails.class);
    when(principal.getUid()).thenReturn("NativeUsr01");
    var context =
        new org.springframework.security.core.context.SecurityContextImpl(
            authentication(principal));
    listener().onApplicationEvent(event(List.of(context, context)));
    assertEquals(1, mapper.readTree(record().getData()).get("subjectUids").size());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void unavailableContextBecomesExplicitlyUnresolved(boolean throwsFailure) throws Exception {
    var event = mock(org.springframework.security.core.session.SessionDestroyedEvent.class);
    if (throwsFailure)
      when(event.getSecurityContexts())
          .thenThrow(new IllegalStateException("fixture-private-session-id"));
    else when(event.getSecurityContexts()).thenReturn(null);
    listener().onApplicationEvent(event);
    var audit = record();
    assertFalse(mapper.readTree(audit.getData()).get("contextSnapshotAvailable").asBoolean());
    assertEquals("UNRESOLVED", mapper.readTree(audit.getData()).get("subjectAssociation").asText());
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  @Test
  void disabledSinksDoNotInspectTheEvent() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    var event = mock(org.springframework.security.core.session.SessionDestroyedEvent.class);
    listener().onApplicationEvent(event);
    verifyNoInteractions(event, persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void individualSinkFlagsAreRespected(boolean loggerOnly) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(loggerOnly);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(!loggerOnly);
    listener().onApplicationEvent(event(List.of()));
    if (loggerOnly) {
      verifyNoInteractions(persistence);
      assertEquals(1, capture.messages.size());
    } else {
      assertNotNull(record());
      assertTrue(capture.messages.isEmpty());
    }
  }

  @Test
  void infoSuppressionDoesNotSuppressDatabaseCollection() {
    org.apache.logging.log4j.core.config.Configurator.setLevel(logger.getName(), Level.WARN);
    listener().onApplicationEvent(event(List.of()));
    assertNotNull(record());
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void asyncDispatcherCannotDeferTheSessionSnapshot() {
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    List<Runnable> queued = new ArrayList<>();
    multicaster.setTaskExecutor(queued::add);
    multicaster.addApplicationListener(listener());
    multicaster.multicastEvent(event(List.of()));
    assertTrue(queued.isEmpty());
    assertNotNull(record());
  }

  @Test
  void auditFailureDoesNotInterruptRegistryCleanup() {
    doThrow(new IllegalStateException("fixture-private-store")).when(persistence).persist(any());
    var registry = new org.springframework.security.core.session.SessionRegistryImpl();
    String privateId = "fixture-private-session-id";
    registry.registerNewSession(privateId, new Object());
    var event =
        new org.springframework.security.core.session.SessionDestroyedEvent(new Object()) {
          @Override
          public String getId() {
            return privateId;
          }

          @Override
          public List<org.springframework.security.core.context.SecurityContext>
              getSecurityContexts() {
            return List.of();
          }
        };
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    multicaster.addApplicationListener(listener());
    multicaster.addApplicationListener(registry);
    assertDoesNotThrow(() -> multicaster.multicastEvent(event));
    assertNull(registry.getSessionInformation(privateId));
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  @Test
  void serializationFailureCannotLeakOrInterruptCleanup() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(
            new com.fasterxml.jackson.core.JsonProcessingException("fixture-private-codec") {});
    assertDoesNotThrow(
        () ->
            new SessionDestroyedAuditListener(persistence, config, broken)
                .onApplicationEvent(event(List.of())));
    verifyNoInteractions(persistence);
    assertEquals(
        List.of("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-013 action=CONTINUE_CLEANUP"),
        capture.messages);
  }

  @Test
  void configurationFailureDoesNotInterruptTheLifecycle() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER))
        .thenThrow(new IllegalStateException("fixture-private-config"));
    assertDoesNotThrow(() -> listener().onApplicationEvent(event(List.of())));
    assertEquals(
        List.of(
            "SECURITY_SESSION_AUDIT_FAILURE eventId=AE-013 reason=CONTEXT_OR_CONFIG_FAILURE action=CONTINUE_CLEANUP"),
        capture.messages);
    verifyNoInteractions(persistence);
  }

  @Test
  void anonymousAuthenticatedFlagDoesNotVerifyANativePrincipal() throws Exception {
    var principal = mock(org.hisp.dhis.user.UserDetails.class);
    var anonymous =
        new org.springframework.security.authentication.AnonymousAuthenticationToken(
            "fixture-key",
            principal,
            List.of(
                new org.springframework.security.core.authority.SimpleGrantedAuthority(
                    "ROLE_ANONYMOUS")));
    assertTrue(anonymous.isAuthenticated());
    listener()
        .onApplicationEvent(
            event(
                List.of(
                    new org.springframework.security.core.context.SecurityContextImpl(anonymous))));
    assertTrue(mapper.readTree(record().getData()).get("subjectUids").isEmpty());
    verify(principal, never()).getUid();
  }

  private org.springframework.security.core.Authentication authentication(Object principal) {
    var auth = mock(org.springframework.security.core.Authentication.class);
    when(auth.isAuthenticated()).thenReturn(true);
    when(auth.getPrincipal()).thenReturn(principal);
    return auth;
  }

  private org.springframework.security.core.session.SessionDestroyedEvent event(
      List<org.springframework.security.core.context.SecurityContext> contexts) {
    return new org.springframework.security.core.session.SessionDestroyedEvent(new Object()) {
      @Override
      public String getId() {
        throw new AssertionError("Audit collector must never read the bearer session ID");
      }

      @Override
      public List<org.springframework.security.core.context.SecurityContext> getSecurityContexts() {
        return contexts;
      }
    };
  }

  private SessionDestroyedAuditListener listener() {
    return new SessionDestroyedAuditListener(persistence, config, mapper);
  }

  private Audit record() {
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    return captor.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-session-destroyed-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
