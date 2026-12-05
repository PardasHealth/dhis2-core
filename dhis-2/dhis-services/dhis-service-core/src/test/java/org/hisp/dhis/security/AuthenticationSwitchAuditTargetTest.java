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

import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.authentication.switchuser.AuthenticationSwitchUserEvent;

class AuthenticationSwitchAuditTargetTest {
  private final AuthenticationLoggerListener listener = new AuthenticationLoggerListener();
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig originalConfig;

  @BeforeEach
  void captureLogger() {
    logger = (Logger) LogManager.getLogger(AuthenticationLoggerListener.class);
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
  void absentTargetRetainsActorAndAvailableAddressWithoutInventingIdentity() {
    var actor = actor("admin");
    actor.setDetails(new ForwardedIpAwareWebAuthenticationDetails("127.0.0.1", null, "192.0.2.55"));
    assertDoesNotThrow(
        () -> listener.onApplicationEvent(new AuthenticationSwitchUserEvent(actor, null)));
    assertEquals(2, capture.messages.size());
    assertEquals(
        "Authentication event: AuthenticationSwitchUserEvent; username: admin; targetUser: ",
        capture.messages.get(0));
    assertTrue(capture.messages.get(1).contains("username: admin; ip: 192.0.2.55"));
    assertFalse(
        capture.messages.stream()
            .anyMatch(m -> m.contains("fixture-password") || m.contains("targetUser: null")));
  }

  @Test
  void absentTargetDoesNotBypassActorEscaping() {
    assertDoesNotThrow(
        () ->
            listener.onApplicationEvent(
                new AuthenticationSwitchUserEvent(actor("مدیر\n; forged=record"), null)));
    assertEquals(2, capture.messages.size());
    for (String message : capture.messages) {
      assertTrue(message.contains("مدیر\\u000a\\u003b forged=record"));
      assertFalse(message.contains("\n"));
    }
  }

  @Test
  void springEventDispatchDoesNotFailWhenTargetIsAbsent() {
    try (var context = new AnnotationConfigApplicationContext()) {
      context.registerBean(AuthenticationLoggerListener.class);
      context.refresh();
      assertDoesNotThrow(
          () -> context.publishEvent(new AuthenticationSwitchUserEvent(actor("admin"), null)));
    }
    assertEquals(2, capture.messages.size());
    assertTrue(capture.messages.get(1).contains("username: admin"));
  }

  @Test
  void missingUsernameOnPresentTargetRetainsExistingEmptyFieldBehavior() {
    var target = mock(org.springframework.security.core.userdetails.UserDetails.class);
    assertDoesNotThrow(
        () ->
            listener.onApplicationEvent(new AuthenticationSwitchUserEvent(actor("admin"), target)));
    assertEquals(2, capture.messages.size());
    assertTrue(capture.messages.get(0).endsWith("targetUser: "));
  }

  @Test
  void disabledInfoLoggingDoesNotInspectOptionalTarget() {
    org.apache.logging.log4j.core.config.Configurator.setLevel(logger.getName(), Level.WARN);
    var event = mock(AuthenticationSwitchUserEvent.class);
    listener.onApplicationEvent(event);
    verifyNoInteractions(event);
    assertTrue(capture.messages.isEmpty());
  }

  private static UsernamePasswordAuthenticationToken actor(String username) {
    return UsernamePasswordAuthenticationToken.authenticated(
        username, "fixture-password", List.of());
  }

  private static final class Capture extends AbstractAppender {
    private final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-switch-target-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
