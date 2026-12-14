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
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.ContextRefreshedEvent;

class OperationalAuditTest {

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
    logger = (Logger) LogManager.getLogger(OperationalAudit.class);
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

  // FAU_GEN.1.1-AC-057, FAU_GEN.1.1-AC-058, FAU_GEN.1.1-AC-060.
  @Test
  void matchesDestinationsForBoundedSystemOperations() {
    var root = mock(ApplicationContext.class);
    var audit = new OperationalAudit(root, persistence, config, mapper);
    assertFalse(audit.supportsAsyncExecution());
    audit.onApplicationEvent(new ContextRefreshedEvent(mock(ApplicationContext.class)));
    verifyNoInteractions(persistence);
    audit.onApplicationEvent(new ContextRefreshedEvent(root));
    audit.push(org.hisp.dhis.dxf2.importsummary.ImportStatus.SUCCESS);
    audit.push(null);
    audit.pull(org.hisp.dhis.feedback.Status.ERROR);
    audit.installation(org.hisp.dhis.appmanager.AppStatus.OK);
    audit.installation(org.hisp.dhis.appmanager.AppStatus.INSTALLATION_FAILED);
    audit.removal(false);
    audit.removal(true);
    audit.onApplicationEvent(new ContextClosedEvent(root));
    var expected = List.of("OBSERVED", "SUCCESS", "NO_RESPONSE", "ERROR", "OK",
        "INSTALLATION_FAILED", "NOT_REMOVED", "REMOVED", "OBSERVED");
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence, times(expected.size())).persist(captor.capture());
    assertEquals(expected.size(), capture.messages.size());
    for (int i = 0; i < expected.size(); i++) {
      var row = captor.getAllValues().get(i);
      assertEquals(i == 0 || i == 8 ? "AE-060" : i < 4 ? "AE-057" : "AE-058", row.getCode());
      assertEquals(expected.get(i), row.getAttributes().get("outcome"));
      assertEquals("SECURITY_AUDIT_RECORD " + row.getData(), capture.messages.get(i));
    }
  }

  // FAU_GEN.1.1-AC-062
  @Test
  void policyDenialHasNoCredentialPayload() {
    var audit = new OperationalAudit(mock(ApplicationContext.class), persistence, config, mapper);
    audit.passwordPolicyDenied();
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    var row = captor.getValue();
    assertEquals("AE-062", row.getCode());
    assertEquals("DENIED", row.getAttributes().get("outcome"));
    assertEquals("PASSWORD_POLICY", row.getAttributes().get("operation"));
    assertFalse(row.getAttributes().containsKey("password"));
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
