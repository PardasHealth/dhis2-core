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

class JobFinishAuditTest {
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
    logger = (Logger) LogManager.getLogger(JobFinishAuditListener.class);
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
    if (org.springframework.transaction.support.TransactionSynchronizationManager
        .isSynchronizationActive())
      org.springframework.transaction.support.TransactionSynchronizationManager
          .clearSynchronization();
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setActualTransactionActive(false);
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setCurrentTransactionReadOnly(false);
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void committedFinishCollectsImmediatelyRegardlessOfAmbientTransaction(boolean ambient)
      throws Exception {
    if (ambient) {
      org.springframework.transaction.support.TransactionSynchronizationManager
          .initSynchronization();
      org.springframework.transaction.support.TransactionSynchronizationManager
          .setActualTransactionActive(true);
    }
    listener()
        .onApplicationEvent(
            new JobFinishEvent(
                owner,
                "JobStart001",
                org.hisp.dhis.scheduling.JobStatus.COMPLETED,
                org.hisp.dhis.scheduling.JobStatus.STOPPED));
    var audit = record();
    var fields = mapper.readTree(audit.getData());
    assertEquals("AE-056", audit.getCode());
    assertEquals("JobStart001", fields.get("subjectUid").asText());
    assertEquals("SQL_FINISH_RETURNED_STATUS", fields.get("stateScope").asText());
    assertEquals("FINISH_ACCEPTED", fields.get("outcome").asText());
    assertEquals("STORE_OWNED_STATELESS_TRANSACTION", fields.get("completionScope").asText());
    assertEquals("COMPLETED", fields.get("requestedStatus").asText());
    assertEquals("STOPPED", fields.get("databaseStatus").asText());
    assertFalse(fields.has("actorUid"));
    assertFalse(fields.has("parameters"));
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
    if (ambient)
      assertTrue(
          org.springframework.transaction.support.TransactionSynchronizationManager
              .getSynchronizations()
              .isEmpty());
  }

  @Test
  void otherContextIsIgnored() {
    listener()
        .onApplicationEvent(
            new JobFinishEvent(
                new Object(), "JobStart001", org.hisp.dhis.scheduling.JobStatus.FAILED, null));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({"false,false", "true,false", "false,true"})
  void configuredSinksRemainIndependent(boolean logs, boolean database) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(logs);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(database);
    listener()
        .onApplicationEvent(
            new JobFinishEvent(
                owner,
                "JobStart001",
                org.hisp.dhis.scheduling.JobStatus.COMPLETED,
                org.hisp.dhis.scheduling.JobStatus.STOPPED));
    verify(persistence, times(database ? 1 : 0)).persist(any());
    assertEquals(logs ? 1 : 0, capture.messages.size());
  }

  @Test
  void persistenceFailureUsesCauseFreeDiagnostic() {
    doThrow(new IllegalStateException("private storage detail")).when(persistence).persist(any());
    var failure =
        assertThrows(
            IllegalStateException.class,
            () ->
                listener()
                    .onApplicationEvent(
                        new JobFinishEvent(
                            owner,
                            "JobStart001",
                            org.hisp.dhis.scheduling.JobStatus.COMPLETED,
                            org.hisp.dhis.scheduling.JobStatus.STOPPED)));
    assertNull(failure.getCause());
    assertTrue(capture.messages.stream().noneMatch(m -> m.contains("private storage detail")));
  }

  private JobFinishAuditListener listener() {
    return new JobFinishAuditListener(owner, persistence, config, mapper);
  }

  private Audit record() {
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    return captor.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-user-account-mutation-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
