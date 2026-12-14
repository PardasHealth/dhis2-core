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
package org.hisp.dhis.tracker.audit;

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

class TrackerAccessAuditTest {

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
    logger = (Logger) LogManager.getLogger(TrackerAccessAudit.class);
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

  // FAU_GEN.1.1-AC-027, FAU_GEN.1.1-AC-028, FAU_GEN.1.1-AC-029.
  @ParameterizedTest
  @CsvSource({"DELETE,AE-027,REQUESTED", "READ,AE-028,OBSERVED", "SEARCH,AE-029,OBSERVED"})
  void recordsOnlySafeMetadata(AuditOperationType type, String code, String outcome)
      throws Exception {
    new TrackerAccessAudit(config, mapper, persistence).record(type, "reviewer", 1);
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    var audit = captor.getValue();
    assertEquals(code, audit.getCode());
    assertEquals("reviewer", audit.getCreatedBy());
    assertEquals(outcome, audit.getAttributes().get("outcome"));
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
    assertEquals(audit.getUid(), mapper.readTree(audit.getData()).get("recordId").asText());
  }

  @ParameterizedTest
  @CsvSource({"true,false", "false,true", "false,false"})
  void respectsIndependentDestinations(boolean logs, boolean database) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(logs);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(database);
    new TrackerAccessAudit(config, mapper, persistence).record(AuditOperationType.SEARCH, "user", 0);
    verify(persistence, times(database ? 1 : 0)).persist(any());
    assertEquals(logs ? 1 : 0, capture.messages.size());
  }

  // FAU_GEN.1.1-AC-037
  @Test
  void exportRecordsWriterOutcomeInBothDestinations() {
    new TrackerAccessAudit(config, mapper, persistence).recordExport("reviewer", 2);
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    var audit = captor.getValue();
    assertEquals("AE-037", audit.getCode());
    assertEquals("WRITTEN", audit.getAttributes().get("outcome"));
    assertEquals(2, audit.getAttributes().get("batchSize"));
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
  }

  @Test
  void databaseFailureRetainsLogWithoutPrivateDiagnostics() {
    doThrow(new IllegalStateException("private SQL")).when(persistence).persist(any());
    new TrackerAccessAudit(config, mapper, persistence).record(AuditOperationType.READ, "user", 1);
    assertEquals(2, capture.messages.size());
    assertTrue(capture.messages.get(0).startsWith("SECURITY_AUDIT_RECORD "));
    assertEquals(
        "TRACKER_ACCESS_AUDIT_FAILURE eventId=AE-028 action=RECORD_NOT_CONFIRMED",
        capture.messages.get(1));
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
