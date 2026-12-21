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
package org.hisp.dhis.audit;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.JMSException;
import jakarta.jms.TextMessage;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.*;

class AuditConsumerFailureDiagnosticsTest {
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void captureErrors() {
    logger = (Logger) LogManager.getLogger(AbstractAuditConsumer.class);
    var configuration = logger.getContext().getConfiguration();
    original = configuration.getLoggers().get(logger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(logger.getName(), Level.ERROR, false);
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
  void storageFailureCannotExposeSqlOrNestedDiagnostics() {
    var raw =
        new IllegalStateException(
            "synthetic-private SQL INSERT patient-value",
            new RuntimeException("synthetic-private credential"));
    raw.addSuppressed(new RuntimeException("synthetic-private suppressed"));
    var consumer = new TestConsumer();
    consumer.objectMapper = new ObjectMapper();
    consumer.isAuditDatabaseEnabled = true;
    var incidents = new ArrayList<AuditFailureReporter.Cause>();
    consumer.incidentReporter = incidents::add;
    consumer.auditService =
        (AuditService)
            Proxy.newProxyInstance(
                AuditService.class.getClassLoader(),
                new Class<?>[] {AuditService.class},
                (proxy, method, args) -> {
                  throw raw;
                });
    assertSanitized(
        assertThrows(
            IllegalStateException.class,
            () -> consumer._consume(message(false), AuditScope.METADATA)));
    assertEquals(List.of(AuditFailureReporter.Cause.PROCESSING), incidents);
  }

  @Test
  void jmsReadFailureCannotExposeProviderDiagnostics() {
    var consumer = new TestConsumer();
    consumer.objectMapper = new ObjectMapper();
    assertSanitized(
        assertThrows(
            IllegalStateException.class,
            () -> consumer._consume(message(true), AuditScope.METADATA)));
  }

  private void assertSanitized(IllegalStateException failure) {
    assertEquals("Audit message processing failed", failure.getMessage());
    assertNull(failure.getCause());
    assertEquals(0, failure.getSuppressed().length);
    var stack = new StringWriter();
    failure.printStackTrace(new PrintWriter(stack));
    assertFalse(stack.toString().contains("synthetic-private"));
    assertEquals(1, capture.events.size());
    var record = capture.events.get(0);
    assertEquals(
        "AUDIT_DELIVERY_FAILURE eventId=AE-006 scope=METADATA reason=PROCESSING_FAILURE action=FAIL_DELIVERY",
        record.getMessage().getFormattedMessage());
    assertNull(record.getThrown());
    assertFalse(record.getMessage().getFormattedMessage().contains("synthetic-private"));
  }

  private TextMessage message(boolean failRead) {
    return (TextMessage)
        Proxy.newProxyInstance(
            TextMessage.class.getClassLoader(),
            new Class<?>[] {TextMessage.class},
            (proxy, method, args) -> {
              if (method.getName().equals("getText")) {
                if (failRead) throw new JMSException("synthetic-private broker credential");
                return "{\"auditType\":\"CREATE\",\"auditScope\":\"METADATA\"}";
              }
              throw new UnsupportedOperationException(method.getName());
            });
  }

  private static final class TestConsumer extends AbstractAuditConsumer {}

  private static final class Capture extends AbstractAppender {
    final List<LogEvent> events = new ArrayList<>();

    Capture() {
      super("afta-consumer-failure-diagnostics", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      events.add(event.toImmutable());
    }
  }
}
