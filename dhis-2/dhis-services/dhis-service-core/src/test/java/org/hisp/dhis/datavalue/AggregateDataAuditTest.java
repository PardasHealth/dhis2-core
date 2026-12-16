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
package org.hisp.dhis.datavalue;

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
import org.hisp.dhis.security.SecurityAuditPersistence;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

class AggregateDataAuditTest {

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
    logger = (Logger) LogManager.getLogger(AggregateDataAudit.class);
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

  // FAU_GEN.1.1-AC-040
  @ParameterizedTest
  @CsvSource({"true,true", "true,false", "false,true", "false,false"})
  void recordsOnlyAffectedRows(boolean logs, boolean database) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(logs);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(database);
    var audit = new AggregateDataAudit(config, mapper, persistence);
    audit.onActivity(new AggregateDataAudit.Activity(AggregateDataAudit.Operation.SOFT_DELETE, "actor", 0));
    audit.onActivity(new AggregateDataAudit.Activity(AggregateDataAudit.Operation.SOFT_DELETE, "actor", 3));
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence, times(database ? 1 : 0)).persist(captor.capture());
    assertEquals(logs ? 1 : 0, capture.messages.size());
    if (database) {
      var row = captor.getValue();
      assertEquals("actor", row.getCreatedBy());
      assertEquals("AE-040", row.getCode());
      assertEquals(3, row.getAttributes().get("affectedRows"));
      if (logs) assertEquals("SECURITY_AUDIT_RECORD " + row.getData(), capture.messages.get(0));
    }
  }

  // FAU_GEN.1.1-AC-041, FAU_GEN.1.1-AC-042, FAU_GEN.1.1-AC-043.
  @ParameterizedTest
  @CsvSource({"CREATE,AE-038,COMMITTED", "UPDATE,AE-039,COMMITTED", "READ,AE-041,OBSERVED", "STREAM_READ,AE-041,OBSERVED", "APPROVE,AE-042,COMMITTED", "ACCEPT,AE-042,COMMITTED",
      "UNAPPROVE,AE-043,COMMITTED", "UNACCEPT,AE-043,COMMITTED"})
  void recordsExactOperation(AggregateDataAudit.Operation operation, String code, String outcome) {
    var audit = new AggregateDataAudit(config, mapper, persistence);
    audit.onActivity(new AggregateDataAudit.Activity(operation, "actor", 1));
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    var row = captor.getValue();
    if (operation == AggregateDataAudit.Operation.STREAM_READ) {
      assertEquals("AGGREGATE_DATA_VALUE", row.getAttributes().get("target"));
      assertEquals(null, row.getAttributes().get("readRows"));
      assertEquals(null, row.getAttributes().get("affectedRows"));
    }
    assertEquals(code, row.getCode());
    assertEquals(operation.name(), row.getAttributes().get("operation"));
    assertEquals(outcome, row.getAttributes().get("outcome"));
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + row.getData()), capture.messages);
  }

  @Test
  void publishesOnlyOnCommit() {
    try (var context = new AnnotationConfigApplicationContext()) {
      context.register(TransactionalEventListenerFactory.class);
      context.registerBean(AggregateDataAudit.class,
          () -> new AggregateDataAudit(config, mapper, persistence));
      context.refresh();
      for (int status : List.of(TransactionSynchronization.STATUS_ROLLED_BACK,
          TransactionSynchronization.STATUS_COMMITTED)) {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
          context.publishEvent(new AggregateDataAudit.Activity(AggregateDataAudit.Operation.SOFT_DELETE, "actor", 2));
          verifyNoInteractions(persistence);
          assertTrue(capture.messages.isEmpty());
          TransactionSynchronizationUtils.triggerAfterCompletion(status);
        } finally {
          TransactionSynchronizationManager.clearSynchronization();
          TransactionSynchronizationManager.setActualTransactionActive(false);
        }
      }
      verify(persistence).persist(any());
      assertEquals(1, capture.messages.size());
    }
  }

  // FAU_GEN.1.1-AC-044
  @Test
  void importPreservesStatusAndDryRun() {
    var audit = new AggregateDataAudit(config, mapper, persistence);
    var settings = mock(org.hisp.dhis.setting.SystemSettingsProvider.class, RETURNS_DEEP_STUBS);
    var pipeline = new DataEntryPipeline(mock(DataEntryService.class), audit, settings,
        mock(org.hisp.dhis.dataset.CompleteDataSetRegistrationService.class));
    var summary = pipeline.importInputGroups(List.of(), new DataEntryGroup.Options(true, true, false),
        false, org.hisp.dhis.scheduling.RecordingJobProgress.transitory());
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    var row = captor.getValue();
    assertEquals("AE-044", row.getCode());
    assertEquals(summary.getStatus().name(), row.getAttributes().get("outcome"));
    assertEquals(true, row.getAttributes().get("dryRun"));
    assertFalse(row.getAttributes().containsKey("affectedRows"));
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + row.getData()), capture.messages);
  }

  // FAU_GEN.1.1-AC-045
  @Test
  void exportRequiresSuccessfulWriterClose() throws Exception {
    var service = mock(DataExportService.class);
    var pipeline = new DataExportPipeline(service, new AggregateDataAudit(config, mapper, persistence));
    var params = new DataExportParams.Input();
    params.setCompression(org.hisp.dhis.common.Compression.NONE);
    when(service.exportInGroups(params)).thenAnswer(invocation -> java.util.stream.Stream.empty());
    assertThrows(java.io.UncheckedIOException.class, () -> pipeline.exportAsXmlGroups(params,
        () -> new java.io.ByteArrayOutputStream() {
          @Override
          public void close() throws java.io.IOException {
            throw new java.io.IOException("write failed");
          }
        }));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
    pipeline.exportAsXmlGroups(params, java.io.ByteArrayOutputStream::new);
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    var row = captor.getValue();
    assertEquals("AE-045", row.getCode());
    assertEquals("WRITTEN", row.getAttributes().get("outcome"));
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + row.getData()), capture.messages);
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
