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
package org.hisp.dhis.artemis.audit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.ContextStartedEvent;
import org.springframework.core.Ordered;

class AuditLifecycleListenerTest {
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig originalConfig;

  @BeforeEach
  void captureLogger() {
    logger = (Logger) LogManager.getLogger(AuditLifecycleListener.class);
    var configuration = logger.getContext().getConfiguration();
    originalConfig = configuration.getLoggers().get(logger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(logger.getName(), Level.INFO, false);
    capture.start();
    isolated.addAppender(capture, null, null);
    configuration.addLogger(logger.getName(), isolated);
    logger.getContext().updateLoggers();
  }

  @AfterEach
  void restoreLogger() {
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (originalConfig != null) configuration.addLogger(logger.getName(), originalConfig);
    logger.getContext().updateLoggers();
    capture.stop();
  }

  @Test
  void realContextRefreshAndCloseGenerateCorrelatedTimestampedRecords() {
    try (var context = context()) {
      context.refresh();
      assertEquals(1, capture.messages.size());
      assertTrue(capture.messages.get(0).contains("event=START"));
      assertTrue(capture.messages.get(0).contains("boundary=ContextRefreshedEvent outcome=READY"));
    }
    assertEquals(2, capture.messages.size());
    assertTrue(capture.messages.get(1).contains("event=STOP"));
    assertTrue(
        capture.messages.get(1).contains("boundary=ContextClosedEvent outcome=STOP_REQUESTED"));
    for (String message : capture.messages) {
      assertTrue(message.contains("facility=APPLICATION_AUDIT_CONTEXT actor=SYSTEM"));
      assertDoesNotThrow(() -> UUID.fromString(field(message, "instanceId")));
      assertDoesNotThrow(() -> Instant.parse(field(message, "timestamp")));
    }
    assertEquals(
        field(capture.messages.get(0), "instanceId"), field(capture.messages.get(1), "instanceId"));
  }

  @Test
  void stopRestartAndCloseGenerateOneRecordPerTransition() {
    try (var context = context()) {
      context.refresh();
      context.start(); // no additional start transition after refresh
      context.stop();
      context.stop();
      context.start();
      context.start();
    }
    assertEquals(4, capture.messages.size());
    assertTrue(capture.messages.get(1).contains("boundary=ContextStoppedEvent outcome=STOPPED"));
    assertTrue(capture.messages.get(2).contains("event=START"));
    assertTrue(capture.messages.get(3).contains("outcome=STOP_REQUESTED"));
  }

  @Test
  void repeatedNotificationsDoNotDuplicateLifecycleRecords() {
    try (var context = context()) {
      context.refresh();
      context.publishEvent(new ContextRefreshedEvent(context));
      context.publishEvent(new ContextStartedEvent(context));
      context.publishEvent(new ContextClosedEvent(context));
      context.publishEvent(new ContextClosedEvent(context));
    }
    assertEquals(2, capture.messages.size());
  }

  @Test
  void childContextEventsDoNotProduceParentLifecycleRecords() {
    try (var parent = context()) {
      parent.refresh();
      try (var child = new AnnotationConfigApplicationContext()) {
        child.setParent(parent);
        child.refresh();
      }
      assertEquals(1, capture.messages.size());
    }
    assertEquals(2, capture.messages.size());
  }

  @Test
  void separatelyInstrumentedContextsRetainIndependentCorrelation() {
    try (var parent = context()) {
      parent.refresh();
      try (var child = context()) {
        child.setParent(parent);
        child.refresh();
      }
    }
    assertEquals(4, capture.messages.size());
    String parent = field(capture.messages.get(0), "instanceId");
    String child = field(capture.messages.get(1), "instanceId");
    assertNotEquals(parent, child);
    assertEquals(child, field(capture.messages.get(2), "instanceId"));
    assertEquals(parent, field(capture.messages.get(3), "instanceId"));
  }

  @Test
  void failedRefreshDoesNotClaimReadyOrNormalStop() {
    try (var context = context()) {
      context.registerBean(
          "failedStartup",
          Object.class,
          () -> {
            throw new IllegalStateException("synthetic startup failure");
          });
      assertThrows(Exception.class, context::refresh);
    }
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void closeBeforeStartDoesNotInventAStartStopPair() {
    try (var context = new AnnotationConfigApplicationContext()) {
      var listener = new AuditLifecycleListener(context);
      listener.onApplicationEvent(new ContextClosedEvent(context));
    }
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void stopRecordPrecedesContextBeanDestruction() {
    AtomicBoolean destroyed = new AtomicBoolean();
    try (var context = context()) {
      context.registerBean(
          "shutdownProbe",
          DisposableBean.class,
          () ->
              () -> {
                assertEquals(2, capture.messages.size());
                assertTrue(capture.messages.get(1).contains("outcome=STOP_REQUESTED"));
                destroyed.set(true);
              });
      context.refresh();
      assertEquals(
          Ordered.HIGHEST_PRECEDENCE, context.getBean(AuditLifecycleListener.class).getOrder());
    }
    assertTrue(destroyed.get());
  }

  @Test
  void contextNamesCannotInjectOrLeakIntoLifecycleFields() {
    try (var context = context()) {
      context.setId("fixture-secret-id\n; forged=record");
      context.setDisplayName("fixture-sensitive-display-name");
      context.refresh();
    }
    assertEquals(2, capture.messages.size());
    for (String message : capture.messages) {
      assertFalse(message.contains("fixture-secret-id"));
      assertFalse(message.contains("fixture-sensitive-display-name"));
      assertFalse(message.contains("\n"));
      assertFalse(message.contains("forged=record"));
    }
  }

  @Test
  void disabledInfoLoggingDoesNotForceRecordEmission() {
    org.apache.logging.log4j.core.config.Configurator.setLevel(logger.getName(), Level.WARN);
    try (var context = context()) {
      context.refresh();
    }
    assertTrue(capture.messages.isEmpty());
  }

  private static AnnotationConfigApplicationContext context() {
    var context = new AnnotationConfigApplicationContext();
    context.register(AuditLifecycleListener.class);
    return context;
  }

  private static String field(String message, String field) {
    return message.split(field + "=", 2)[1].split(" ", 2)[0];
  }

  private static final class Capture extends AbstractAppender {
    private final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-lifecycle-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
