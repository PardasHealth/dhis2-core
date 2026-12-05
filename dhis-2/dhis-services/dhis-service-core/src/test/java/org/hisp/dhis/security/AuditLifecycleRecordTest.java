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
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.hisp.dhis.artemis.audit.AuditLifecycleListener;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class AuditLifecycleRecordTest {
  private final SecurityAuditPersistence persistence = mock(SecurityAuditPersistence.class);
  private final DhisConfigurationProvider config = mock(DhisConfigurationProvider.class);
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void setup() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(true);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
    logger = (Logger) LogManager.getLogger(AuditLifecycleRecordListener.class);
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
  void actualStartAndCloseGenerateIdenticalCorrelatedLogAndDatabasePayloads() throws Exception {
    try (var context = context(new ObjectMapper(), true)) {
      context.refresh();
    }
    var audits = records(2);
    assertEquals(List.of("AE-001", "AE-002"), audits.stream().map(Audit::getCode).toList());
    for (Audit audit : audits)
      assertTrue(capture.messages.contains("SECURITY_AUDIT_RECORD " + audit.getData()));
    var mapper = new ObjectMapper();
    assertEquals(
        mapper.readTree(audits.get(0).getData()).get("contextInstanceId"),
        mapper.readTree(audits.get(1).getData()).get("contextInstanceId"));
    assertEquals(
        "STOP_REQUESTED", mapper.readTree(audits.get(1).getData()).get("outcome").asText());
  }

  @Test
  void separatelyInstrumentedChildAndParentAreNotDoubleRecorded() {
    try (var parent = context(new ObjectMapper(), true)) {
      parent.refresh();
      try (var child = context(new ObjectMapper(), true)) {
        child.setParent(parent);
        child.refresh();
      }
    }
    assertEquals(4, records(4).size());
    assertEquals(4, capture.messages.size());
  }

  @Test
  void parentDoesNotRecordUninstrumentedChildBoundaries() {
    try (var parent = context(new ObjectMapper(), true)) {
      parent.refresh();
      try (var child = context(new ObjectMapper(), false)) {
        child.setParent(parent);
        child.refresh();
      }
    }
    assertEquals(2, records(2).size());
  }

  @Test
  void disabledSinksDoNotGenerateCanonicalRecords() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    try (var context = context(new ObjectMapper(), true)) {
      context.refresh();
    }
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void persistenceFailureAtStartIsVisibleWithoutPrivateDiagnostic() {
    doThrow(new IllegalStateException("fixture-private-storage-error"))
        .when(persistence)
        .persist(any());
    try (var context = context(new ObjectMapper(), true)) {
      assertThrows(Exception.class, context::refresh);
    }
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  @Test
  void serializerFailureCannotSendARecordOrLeakItsCause() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(new JsonProcessingException("fixture-private-serialization") {});
    try (var context = context(broken, true)) {
      assertThrows(Exception.class, context::refresh);
    }
    verifyNoInteractions(persistence);
    assertEquals(
        List.of("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-001 action=FAIL_EVENT"),
        capture.messages);
  }

  @Test
  void asyncMulticasterCannotDeferLifecyclePublicationOrPersistence() {
    List<Runnable> queued = new ArrayList<>();
    try (var context = context(new ObjectMapper(), true)) {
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
      assertEquals(1, records(1).size());
    }
    assertEquals(2, records(2).size());
    assertTrue(queued.isEmpty());
  }

  private AnnotationConfigApplicationContext context(ObjectMapper mapper, boolean canonical) {
    var context = new AnnotationConfigApplicationContext();
    context.registerBean(SecurityAuditPersistence.class, () -> persistence);
    context.registerBean(DhisConfigurationProvider.class, () -> config);
    context.registerBean(ObjectMapper.class, () -> mapper);
    context.register(AuditLifecycleListener.class);
    if (canonical) context.register(AuditLifecycleRecordListener.class);
    return context;
  }

  private List<Audit> records(int count) {
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence, times(count)).persist(captor.capture());
    return captor.getAllValues();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-lifecycle-record-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
