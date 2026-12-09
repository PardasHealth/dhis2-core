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
package org.hisp.dhis.webapi.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.webapi.security.AccessDeniedAuditEvent;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class AccessDeniedAdvicePublicationTest {
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final CrudControllerAdvice advice = new CrudControllerAdvice();

  @BeforeEach
  void setup() {
    ReflectionTestUtils.setField(advice, "auditPublisher", publisher);
  }

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  @ParameterizedTest
  @EnumSource(
      value = AccessDeniedAuditEvent.Kind.class,
      names = {"APPLICATION_FORBIDDEN", "SPRING_ACCESS_DENIED"})
  void bothHandlersPublishNativeUidWithoutExceptionPayload(AccessDeniedAuditEvent.Kind kind)
      throws Exception {
    var caller = mock(UserDetails.class);
    when(caller.getUid()).thenReturn("ActorUid001");
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                caller, "private-credential", List.of()));
    var message = invoke(kind);
    assertEquals(403, message.getHttpStatusCode());
    assertEquals("private-exception-detail", message.getMessage());
    var c = ArgumentCaptor.forClass(AccessDeniedAuditEvent.class);
    verify(publisher).publishEvent(c.capture());
    assertSame(publisher, c.getValue().getSource());
    assertEquals(kind, c.getValue().getKind());
    assertEquals("ActorUid001", c.getValue().getActorUid());
  }

  @ParameterizedTest
  @EnumSource(
      value = AccessDeniedAuditEvent.Kind.class,
      names = {"APPLICATION_FORBIDDEN", "SPRING_ACCESS_DENIED"})
  void publicationFailurePreservesForbiddenResponse(AccessDeniedAuditEvent.Kind kind) {
    doThrow(new IllegalStateException("private-publisher-detail"))
        .when(publisher)
        .publishEvent(any(ApplicationEvent.class));
    assertEquals(403, invoke(kind).getHttpStatusCode());
  }

  @ParameterizedTest
  @ValueSource(strings = {"ANONYMOUS", "UNSUPPORTED", "UNAUTHENTICATED"})
  void unsupportedOrUnauthenticatedCallersStayUnresolved(String mode) {
    if (!mode.equals("ANONYMOUS")) {
      var caller = mock(UserDetails.class);
      when(caller.getUid()).thenReturn("DoNotInfer1");
      SecurityContextHolder.getContext()
          .setAuthentication(
              mode.equals("UNSUPPORTED")
                  ? UsernamePasswordAuthenticationToken.authenticated(
                      "private-name", "private-credential", List.of())
                  : UsernamePasswordAuthenticationToken.unauthenticated(
                      caller, "private-credential"));
    }
    invoke(AccessDeniedAuditEvent.Kind.APPLICATION_FORBIDDEN);
    var c = ArgumentCaptor.forClass(AccessDeniedAuditEvent.class);
    verify(publisher).publishEvent(c.capture());
    assertNull(c.getValue().getActorUid());
  }

  @Test
  void nonDenialHandlerPublishesNothing() {
    advice.notFoundException(new org.hisp.dhis.feedback.NotFoundException("private-not-found"));
    verifyNoInteractions(publisher);
  }

  private org.hisp.dhis.dxf2.webmessage.WebMessage invoke(AccessDeniedAuditEvent.Kind kind) {
    return kind == AccessDeniedAuditEvent.Kind.APPLICATION_FORBIDDEN
        ? advice.forbiddenException(
            new org.hisp.dhis.feedback.ForbiddenException("private-exception-detail"))
        : advice.accessDeniedExceptionHandler(
            new org.springframework.security.access.AccessDeniedException(
                "private-exception-detail"));
  }
}
