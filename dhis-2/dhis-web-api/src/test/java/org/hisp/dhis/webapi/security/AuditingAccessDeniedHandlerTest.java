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
package org.hisp.dhis.webapi.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.util.List;
import org.hisp.dhis.user.UserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;

class AuditingAccessDeniedHandlerTest {
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final AccessDeniedHandler delegate = mock(AccessDeniedHandler.class);
  private final AuditingAccessDeniedHandler handler =
      new AuditingAccessDeniedHandler(publisher, delegate);
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final MockHttpServletResponse response = new MockHttpServletResponse();

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  @ParameterizedTest
  @ValueSource(strings = {"GENERIC", "MISSING", "INVALID"})
  void knownKindsFreezeNativeUidAndDelegateOriginalObjects(String type) throws Exception {
    var caller = mock(UserDetails.class);
    when(caller.getUid()).thenReturn("ActorUid001");
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                caller, "private-credential", List.of()));
    request.setRequestURI("/private/request");
    request.setQueryString("private=query");
    request.addHeader("Private-Header", "private-header-value");
    var exception = exception(type);
    handler.handle(request, response, exception);
    var event = captured();
    assertEquals(
        type.equals("MISSING")
            ? AccessDeniedAuditEvent.Kind.CSRF_MISSING_TOKEN
            : type.equals("INVALID")
                ? AccessDeniedAuditEvent.Kind.CSRF_INVALID_TOKEN
                : AccessDeniedAuditEvent.Kind.FILTER_ACCESS_DENIED,
        event.getKind());
    assertEquals("SECURITY_FILTER", event.getKind().getObservationScope());
    assertEquals("ActorUid001", event.getActorUid());
    assertSame(publisher, event.getSource());
    verify(delegate).handle(same(request), same(response), same(exception));
    SecurityContextHolder.clearContext();
    assertEquals("ActorUid001", event.getActorUid());
  }

  @ParameterizedTest
  @ValueSource(strings = {"GENERIC", "MISSING", "INVALID"})
  void publicationFailureStillInvokesDelegate(String type) throws Exception {
    doThrow(new IllegalStateException("private-audit-cause"))
        .when(publisher)
        .publishEvent(any(ApplicationEvent.class));
    var exception = exception(type);
    assertDoesNotThrow(() -> handler.handle(request, response, exception));
    verify(delegate).handle(same(request), same(response), same(exception));
  }

  @ParameterizedTest
  @ValueSource(strings = {"MISSING", "UNSUPPORTED", "UNAUTHENTICATED"})
  void credentialsCannotInventNativeIdentity(String mode) throws Exception {
    if (!mode.equals("MISSING")) {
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
    handler.handle(request, response, exception("GENERIC"));
    assertNull(captured().getActorUid());
  }

  @Test
  void delegateIoFailureRetainsItsContract() throws Exception {
    var exception = exception("GENERIC");
    var failure = new IOException("delegate io");
    doThrow(failure).when(delegate).handle(request, response, exception);
    assertSame(
        failure,
        assertThrows(IOException.class, () -> handler.handle(request, response, exception)));
    verify(publisher).publishEvent(any(ApplicationEvent.class));
  }

  @Test
  void alreadyCommittedResponseStillUsesOriginalDelegate() throws Exception {
    response.flushBuffer();
    var exception = exception("GENERIC");
    handler.handle(request, response, exception);
    verify(delegate).handle(request, response, exception);
  }

  private AccessDeniedAuditEvent captured() {
    var c = ArgumentCaptor.forClass(AccessDeniedAuditEvent.class);
    verify(publisher).publishEvent(c.capture());
    return c.getValue();
  }

  private AccessDeniedException exception(String type) {
    return type.equals("MISSING")
        ? new MissingCsrfTokenException("private-submitted-token")
        : type.equals("INVALID")
            ? new InvalidCsrfTokenException(
                new DefaultCsrfToken(
                    "private-header", "private-parameter", "private-expected-token"),
                "private-submitted-token")
            : new AccessDeniedException("private-exception-detail");
  }
}
