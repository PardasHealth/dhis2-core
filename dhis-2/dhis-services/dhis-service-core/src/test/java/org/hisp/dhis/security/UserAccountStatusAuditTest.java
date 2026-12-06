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
import jakarta.persistence.EntityManagerFactory;
import java.util.*;
import org.apache.logging.log4j.*;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.hibernate.event.spi.*;
import org.hibernate.persister.entity.EntityPersister;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.*;
import org.hisp.dhis.user.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

class UserAccountStatusAuditTest {
  private final EntityManagerFactory emf = mock(EntityManagerFactory.class);
  private final SecurityAuditPersistence persistence = mock(SecurityAuditPersistence.class);
  private final DhisConfigurationProvider config = mock(DhisConfigurationProvider.class);
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private final EntityPersister persister = mock(EntityPersister.class);
  private User user;
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void setup() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(true);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
    when(persister.getPropertyNames()).thenReturn(new String[] {"password", "disabled", "secret"});
    user = spy(new User());
    user.setUid("StatusUid01");
    var caller = UserDetails.empty().uid("ActorUid001").username("fixture-private-actor").build();
    CurrentUserUtil.injectUserInSecurityContext(caller);
    logger = (Logger) LogManager.getLogger(UserAccountStatusAuditListener.class);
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
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void committedUpdatesUseSnapshotsWithoutReadingProfiles(boolean disabled) throws Exception {
    listener().onPostUpdate(event(!disabled, disabled));
    var audit = record();
    var data = mapper.readTree(audit.getData());
    assertEquals("AE-019", audit.getCode());
    assertEquals("COMMITTED", data.get("outcome").asText());
    assertEquals(disabled ? "DISABLE_UPDATE" : "ENABLE_UPDATE", data.get("operation").asText());
    assertEquals(!disabled, data.get("previousDisabled").asBoolean());
    assertEquals(disabled, data.get("newDisabled").asBoolean());
    assertEquals("ActorUid001", data.get("actorUid").asText());
    assertEquals("StatusUid01", data.get("subjectUid").asText());
    assertFalse(data.get("initiatorVerified").asBoolean());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
    assertFalse(audit.getData().contains("fixture-private"));
    verify(user, never()).getPassword();
    verify(user, never()).getSecret();
    verify(user, never()).getUsername();
    verify(user, never()).isDisabled();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void failedCompletionDoesNotInventConfirmedRollbackOrCommit(boolean disabled) throws Exception {
    listener().onPostUpdateCommitFailed(event(!disabled, disabled));
    assertEquals(
        "COMMIT_NOT_CONFIRMED", mapper.readTree(record().getData()).get("outcome").asText());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void equalDisabledSnapshotsAreNotTransitions(boolean disabled) {
    listener().onPostUpdate(event(disabled, disabled));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {"NO_OLD", "NO_NEW", "SHORT", "NON_BOOLEAN", "NO_DIRTY"})
  void missingEvidenceIsNotInferredFromTheCurrentUserObject(String missing) {
    var oldState = new Object[] {"fixture-private-old", false, "fixture-private-seed"};
    var state = new Object[] {"fixture-private-new", true, "fixture-private-seed"};
    int[] dirty = new int[] {1};
    if ("NO_OLD".equals(missing)) oldState = null;
    if ("NO_NEW".equals(missing)) state = null;
    if ("SHORT".equals(missing)) oldState = new Object[0];
    if ("NON_BOOLEAN".equals(missing)) oldState[1] = "fixture-private-value";
    if ("NO_DIRTY".equals(missing)) dirty = null;
    listener()
        .onPostUpdate(
            new PostUpdateEvent(
                user, 1L, state, oldState, dirty, persister, mock(EventSource.class)));
    verifyNoInteractions(persistence);
    assertEquals(
        List.of(
            "ACCOUNT_STATUS_AUDIT_SNAPSHOT_UNAVAILABLE eventId=AE-019 action=CHANGE_NOT_INFERRED"),
        capture.messages);
  }

  @Test
  void otherEntityKindsAreIgnored() {
    listener()
        .onPostUpdate(
            new PostUpdateEvent(
                new UserRole(),
                1L,
                new Object[] {true},
                new Object[] {false},
                new int[] {0},
                persister,
                mock(EventSource.class)));
    verifyNoInteractions(config, persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void unrelatedDirtyPropertiesAreNotStatusEvents() {
    var event =
        new PostUpdateEvent(
            user,
            1L,
            new Object[] {"new", true},
            new Object[] {"old", false},
            new int[] {0},
            persister,
            mock(EventSource.class));
    listener().onPostUpdate(event);
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"MISSING", "OPAQUE", "ANONYMOUS"})
  void missingNativeInitiatorNeverFallsBackToNames(String mode) throws Exception {
    CurrentUserUtil.clearSecurityContext();
    if ("OPAQUE".equals(mode))
      org.springframework.security.core.context.SecurityContextHolder.getContext()
          .setAuthentication(
              new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                  "fixture-private-principal", "fixture-private-secret", List.of()));
    if ("ANONYMOUS".equals(mode))
      org.springframework.security.core.context.SecurityContextHolder.getContext()
          .setAuthentication(
              new org.springframework.security.authentication.AnonymousAuthenticationToken(
                  "fixture-key",
                  UserDetails.empty().uid("NotAnActor1").build(),
                  List.of(
                      new org.springframework.security.core.authority.SimpleGrantedAuthority(
                          "ROLE_ANONYMOUS"))));
    listener().onPostUpdate(event(false, true));
    var data = mapper.readTree(record().getData());
    assertFalse(data.has("actorUid"));
    assertEquals("UNRESOLVED_NATIVE_THREAD", data.get("actorSource").asText());
    assertFalse(data.toString().contains("fixture-private"));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void individualSinkFlagsAreRespected(boolean loggerOnly) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(loggerOnly);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(!loggerOnly);
    listener().onPostUpdate(event(false, true));
    if (loggerOnly) {
      verifyNoInteractions(persistence);
      assertEquals(1, capture.messages.size());
    } else {
      assertNotNull(record());
      assertTrue(capture.messages.isEmpty());
    }
  }

  @Test
  void disabledSinksStayDisabled() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    listener().onPostUpdate(event(false, true));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void infoSuppressionIsNotMistakenForCollectedLogs() {
    logger.setLevel(Level.WARN);
    listener().onPostUpdate(event(false, true));
    assertNotNull(record());
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void storageFailureIsContainedWithoutProviderDetails() {
    doThrow(new IllegalStateException("fixture-private-store")).when(persistence).persist(any());
    assertDoesNotThrow(() -> listener().onPostUpdate(event(false, true)));
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.startsWith("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  @Test
  void serializationFailureIsContained() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(
            new com.fasterxml.jackson.core.JsonProcessingException("fixture-private-codec") {});
    assertDoesNotThrow(
        () ->
            new UserAccountStatusAuditListener(emf, persistence, config, broken)
                .onPostUpdate(event(false, true)));
    verifyNoInteractions(persistence);
    assertEquals(
        List.of("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-019 action=RECORD_NOT_CONFIRMED"),
        capture.messages);
  }

  @Test
  void configurationFailureDoesNotInterruptHibernateCompletion() {
    when(config.isEnabled(any())).thenThrow(new IllegalStateException("fixture-private-config"));
    assertDoesNotThrow(() -> listener().onPostUpdate(event(false, true)));
    verifyNoInteractions(persistence);
    assertEquals(
        List.of("ACCOUNT_STATUS_AUDIT_OBSERVER_FAILURE eventId=AE-019 action=RECORD_NOT_CONFIRMED"),
        capture.messages);
  }

  @Test
  void registersOneListenerOnTheActualPostCommitGroup() {
    var factory = mock(org.hibernate.internal.SessionFactoryImpl.class);
    var services = mock(org.hibernate.service.spi.ServiceRegistryImplementor.class);
    var registry = mock(org.hibernate.event.service.spi.EventListenerRegistry.class);
    @SuppressWarnings("unchecked")
    org.hibernate.event.service.spi.EventListenerGroup<PostUpdateEventListener> group =
        mock(org.hibernate.event.service.spi.EventListenerGroup.class);
    when(emf.unwrap(org.hibernate.internal.SessionFactoryImpl.class)).thenReturn(factory);
    when(factory.getServiceRegistry()).thenReturn(services);
    when(services.getService(org.hibernate.event.service.spi.EventListenerRegistry.class))
        .thenReturn(registry);
    when(registry.getEventListenerGroup(EventType.POST_COMMIT_UPDATE)).thenReturn(group);
    var listener = listener();
    when(group.listeners()).thenReturn(List.of(), List.of(listener));
    listener.register();
    listener.register();
    verify(group).appendListener(listener);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void onlyUserPersistersNeedTheCompletionHook(boolean userType) {
    doReturn(userType ? User.class : UserGroup.class).when(persister).getMappedClass();
    assertEquals(userType, listener().requiresPostCommitHanding(persister));
  }

  private UserAccountStatusAuditListener listener() {
    return new UserAccountStatusAuditListener(emf, persistence, config, mapper);
  }

  private PostUpdateEvent event(boolean before, boolean after) {
    return new PostUpdateEvent(
        user,
        1L,
        new Object[] {"fixture-private-new", after, "fixture-private-seed"},
        new Object[] {"fixture-private-old", before, "fixture-private-seed"},
        new int[] {1},
        persister,
        mock(EventSource.class));
  }

  private Audit record() {
    var c = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(c.capture());
    return c.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-account-status", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
