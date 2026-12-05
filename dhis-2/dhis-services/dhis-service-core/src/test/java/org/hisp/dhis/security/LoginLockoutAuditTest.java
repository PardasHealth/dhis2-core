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

class LoginLockoutAuditTest {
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
    logger = (Logger) LogManager.getLogger(LoginLockoutAuditListener.class);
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
  void thresholdRecordReachesBothSinksWithoutClaimingVerifiedIdentity() throws Exception {
    listener().onApplicationEvent(event(owner));
    Audit audit = record();
    assertEquals("AE-010", audit.getCode());
    assertEquals("SYSTEM", audit.getCreatedBy());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
    var data = mapper.readTree(audit.getData());
    assertEquals("attempted-account", data.get("accountIdentifier").asText());
    assertEquals("COUNTER_KEY", data.get("identitySource").asText());
    assertFalse(data.get("identityVerified").asBoolean());
    assertFalse(data.has("subjectUid"));
    assertEquals("LOCKED", data.get("outcome").asText());
  }

  @Test
  void foreignContextDoesNotDuplicateCollection() {
    listener().onApplicationEvent(event(new Object()));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void disabledSinksStayDisabled() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    listener().onApplicationEvent(event(owner));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void failedStorageIsVisibleWithoutPrivateCause() {
    doThrow(new IllegalStateException("fixture-private-storage")).when(persistence).persist(any());
    var failure =
        assertThrows(
            IllegalStateException.class, () -> listener().onApplicationEvent(event(owner)));
    assertNull(failure.getCause());
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void asyncMulticasterCannotDeferLockoutCollection(boolean unlock) {
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    List<Runnable> queued = new ArrayList<>();
    multicaster.setTaskExecutor(queued::add);
    multicaster.addApplicationListener(listener());
    multicaster.multicastEvent(
        unlock ? new LoginUnlockEvent(owner, "attempted-account", 5, 4) : event(owner));
    assertTrue(queued.isEmpty());
    assertNotNull(record());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void singleSinkConfigurationIsRespected(boolean loggerOnly) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(loggerOnly);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(!loggerOnly);
    listener().onApplicationEvent(event(owner));
    if (loggerOnly) {
      verifyNoInteractions(persistence);
      assertEquals(1, capture.messages.size());
    } else {
      assertNotNull(record());
      assertTrue(capture.messages.isEmpty());
    }
  }

  @Test
  void unlockRecordDescribesTheRemovedCountAndZeroRemainingFailures() throws Exception {
    listener().onApplicationEvent(new LoginUnlockEvent(owner, "attempted-account", 5, 4));
    Audit audit = record();
    assertEquals("AE-011", audit.getCode());
    var data = mapper.readTree(audit.getData());
    assertEquals("UNLOCKED", data.get("outcome").asText());
    assertEquals(5, data.get("previousFailedAttempts").asInt());
    assertEquals(0, data.get("failedAttempts").asInt());
    assertEquals("SUCCESSFUL_LOGIN_COUNTER_RESET", data.get("resetReason").asText());
    assertFalse(data.get("identityVerified").asBoolean());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
  }

  private LoginLockoutAuditListener listener() {
    return new LoginLockoutAuditListener(owner, persistence, config, mapper);
  }

  private LoginLockoutEvent event(Object source) {
    return new LoginLockoutEvent(source, "attempted-account", 4, 4);
  }

  private Audit record() {
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    return captor.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-lockout-record-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
