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
import org.springframework.context.ApplicationContext;

class AuditLogRecordTest {
  private final ApplicationContext owner = mock(ApplicationContext.class);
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
    logger = (Logger) LogManager.getLogger(AuditLogRecordListener.class);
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
  void accessMetadataReachesBothSinksWithoutRecordContents() throws Exception {
    listener()
        .onApplicationEvent(
            event(AuditLogOperationEvent.Operation.QUERY, AuditLogOperationEvent.Outcome.SUCCESS));
    Audit record = record();
    assertEquals("AE-004", record.getCode());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + record.getData()), capture.messages);
    assertEquals("QUERY", mapper.readTree(record.getData()).get("operation").asText());
    assertEquals("Owner123456", mapper.readTree(record.getData()).get("subjectUid").asText());
  }

  @Test
  void rollbackDoesNotClaimRowsWereDeleted() throws Exception {
    listener()
        .onApplicationEvent(
            event(
                AuditLogOperationEvent.Operation.DELETE_ID,
                AuditLogOperationEvent.Outcome.ROLLED_BACK));
    Audit record = record();
    assertEquals("AE-005", record.getCode());
    var json = mapper.readTree(record.getData());
    assertEquals(0, json.get("affectedRows").asInt());
    assertEquals(1, json.get("attemptedRows").asInt());
  }

  @Test
  void unknownCompletionDoesNotClaimAnAffectedRowCount() throws Exception {
    listener()
        .onApplicationEvent(
            event(
                AuditLogOperationEvent.Operation.DELETE_ID,
                AuditLogOperationEvent.Outcome.UNKNOWN));
    assertFalse(mapper.readTree(record().getData()).has("affectedRows"));
  }

  @Test
  void parentDoesNotDuplicateForeignContextEvent() {
    listener()
        .onApplicationEvent(
            new AuditLogOperationEvent(
                new Object(),
                AuditLogOperationEvent.Operation.QUERY,
                AuditLogOperationEvent.Outcome.SUCCESS,
                0,
                "",
                null));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void disabledSinksStayDisabled() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    listener()
        .onApplicationEvent(
            event(AuditLogOperationEvent.Operation.COUNT, AuditLogOperationEvent.Outcome.SUCCESS));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void storageFailureIsVisibleWithoutPrivateDiagnostic() {
    doThrow(new IllegalStateException("fixture-private-storage")).when(persistence).persist(any());
    var failure =
        assertThrows(
            IllegalStateException.class,
            () ->
                listener()
                    .onApplicationEvent(
                        event(
                            AuditLogOperationEvent.Operation.QUERY,
                            AuditLogOperationEvent.Outcome.SUCCESS)));
    assertNull(failure.getCause());
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  private AuditLogRecordListener listener() {
    return new AuditLogRecordListener(owner, persistence, config, mapper);
  }

  private AuditLogOperationEvent event(
      AuditLogOperationEvent.Operation operation, AuditLogOperationEvent.Outcome outcome) {
    return new AuditLogOperationEvent(owner, operation, outcome, 1, "actor", "Owner123456");
  }

  private Audit record() {
    var c = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(c.capture());
    return c.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-management-record-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
