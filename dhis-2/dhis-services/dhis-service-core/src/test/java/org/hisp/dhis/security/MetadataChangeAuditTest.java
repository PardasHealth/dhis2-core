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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.hibernate.event.spi.*;
import org.hibernate.persister.entity.EntityPersister;
import org.hisp.dhis.common.IdentifiableObject;
import org.hisp.dhis.user.UserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class MetadataChangeAuditTest {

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
    logger = (Logger) LogManager.getLogger(MetadataChangeAudit.class);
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

  // FAU_GEN.1.1-AC-046, FAU_GEN.1.1-AC-047, FAU_GEN.1.1-AC-048, FAU_GEN.1.1-AC-049,
  // FAU_GEN.1.1-AC-050, FAU_GEN.1.1-AC-051, FAU_GEN.1.1-AC-052.
  // FAU_GEN.1.2-AC-001, FAU_GEN.2.1-AC-001.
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
  void allowedActionsMatchBothDestinations(Class<? extends IdentifiableObject> type,
      String code, boolean all) throws Exception {
    var observer = new MetadataChangeAudit(null, persistence, config, mapper);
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
    var original = SecurityContextHolder.getContext();
    try {
      var user = mock(UserDetails.class);
      when(user.getUid()).thenReturn("ActorUid123");
      var context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, List.of()));
      SecurityContextHolder.setContext(context);
      observer.onPostInsert(insert);
      observer.onPostUpdate(update);
      observer.onPostDelete(delete);
      SecurityContextHolder.clearContext();
      observer.onPostUpdateCommitFailed(update);
    } finally {
      SecurityContextHolder.setContext(original);
    }
    var actions = all ? List.of("CREATE", "UPDATE", "DELETE", "UPDATE") : List.of("UPDATE", "UPDATE");
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence, times(actions.size())).persist(captor.capture());
    assertEquals(actions.size(), capture.messages.size());
    for (int i = 0; i < actions.size(); i++) {
      var row = captor.getAllValues().get(i);
      var data = mapper.readTree(row.getData());
      assertEquals(code, row.getCode());
      assertEquals(row.getUid(), data.get("recordId").asText());
      assertEquals("Subject1234", data.get("subjectUid").asText());
      assertEquals(actions.get(i), data.get("operation").asText());
      assertEquals("SECURITY_AUDIT_RECORD " + row.getData(), capture.messages.get(i));
      assertNotNull(java.time.Instant.parse(data.get("occurredAt").asText()));
      if (i == actions.size() - 1) {
        assertEquals("COMMIT_NOT_CONFIRMED", data.get("outcome").asText());
        assertFalse(data.has("actorUid"));
      } else {
        assertEquals("COMMITTED", data.get("outcome").asText());
        assertEquals("ActorUid123", data.get("actorUid").asText());
      }
    }
  }

  // FAU_GEN.1.1-AC-053
  @ParameterizedTest
  @org.junit.jupiter.params.provider.EnumSource(org.hisp.dhis.feedback.Status.class)
  void distinguishesImportReportsFromCompletedExports(org.hisp.dhis.feedback.Status status) {
    var audit = new MetadataChangeAudit(null, persistence, config, mapper);
    audit.importReported(status);
    audit.exportWritten();
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence, times(2)).persist(captor.capture());
    var records = captor.getAllValues();
    assertEquals("REPORTED_" + status.name(), records.get(0).getAttributes().get("outcome"));
    assertEquals("WRITTEN", records.get(1).getAttributes().get("outcome"));
    for (int i = 0; i < 2; i++) {
      var row = records.get(i);
      assertEquals("AE-053", row.getCode());
      assertEquals(i == 0 ? "IMPORT" : "EXPORT", row.getAttributes().get("operation"));
      assertFalse(row.getAttributes().containsKey("subjectUid"));
      assertEquals("SECURITY_AUDIT_RECORD " + row.getData(), capture.messages.get(i));
    }
  }

  @Test
  void registersAllCompletionHooksOnce() {
    var emf = mock(jakarta.persistence.EntityManagerFactory.class);
    var factory = mock(org.hibernate.internal.SessionFactoryImpl.class);
    var services = mock(org.hibernate.service.spi.ServiceRegistryImplementor.class);
    var registry = mock(org.hibernate.event.service.spi.EventListenerRegistry.class);
    when(emf.unwrap(org.hibernate.internal.SessionFactoryImpl.class)).thenReturn(factory);
    when(factory.getServiceRegistry()).thenReturn(services);
    when(services.getService(org.hibernate.event.service.spi.EventListenerRegistry.class))
        .thenReturn(registry);
    var observer = new MetadataChangeAudit(emf, persistence, config, mapper);
    var insert = group(registry, EventType.POST_COMMIT_INSERT, observer);
    var update = group(registry, EventType.POST_COMMIT_UPDATE, observer);
    var delete = group(registry, EventType.POST_COMMIT_DELETE, observer);
    observer.register();
    observer.register();
    verify(insert).appendListener(observer);
    verify(update).appendListener(observer);
    verify(delete).appendListener(observer);
  }

  @SuppressWarnings("unchecked")
  private <T> org.hibernate.event.service.spi.EventListenerGroup<T> group(
      org.hibernate.event.service.spi.EventListenerRegistry registry, EventType<T> type, T listener) {
    org.hibernate.event.service.spi.EventListenerGroup<T> group =
        mock(org.hibernate.event.service.spi.EventListenerGroup.class);
    when(registry.getEventListenerGroup(type)).thenReturn(group);
    when(group.listeners()).thenReturn(List.of(), List.of(listener));
    return group;
  }

  @Test
  void ignoresUnrelatedEntities() {
    var observer = new MetadataChangeAudit(null, persistence, config, mapper);
    EntityPersister persister = mock(EntityPersister.class);
    doReturn(org.hisp.dhis.user.User.class).when(persister).getMappedClass();
    assertFalse(observer.requiresPostCommitHanding(persister));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("tracker-access-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
