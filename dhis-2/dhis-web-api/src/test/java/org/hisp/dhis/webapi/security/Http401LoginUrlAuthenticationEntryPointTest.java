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
import org.hisp.dhis.render.RenderService;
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
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class Http401LoginUrlAuthenticationEntryPointTest {
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final RenderService render = mock(RenderService.class);
  private final Http401LoginUrlAuthenticationEntryPoint entryPoint = create();
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final MockHttpServletResponse response = new MockHttpServletResponse();
  private final InsufficientAuthenticationException exception =
      new InsufficientAuthenticationException("private-exception-detail");

  private Http401LoginUrlAuthenticationEntryPoint create() {
    var result = new Http401LoginUrlAuthenticationEntryPoint("/login/");
    ReflectionTestUtils.setField(result, "publisher", publisher);
    ReflectionTestUtils.setField(result, "renderService", render);
    return result;
  }

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void responseContractAndNativeIdentityRemainDistinct(boolean ajax) throws Exception {
    var caller = mock(UserDetails.class);
    when(caller.getUid()).thenReturn("ActorUid001");
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                caller, "private-credential", List.of()));
    if (ajax) request.addHeader("X-Requested-With", "XMLHttpRequest");
    entryPoint.commence(request, response, exception);
    assertResponse(ajax);
    var event = captured();
    assertEquals("ActorUid001", event.getActorUid());
    assertEquals(AccessDeniedAuditEvent.Kind.AUTHENTICATION_REQUIRED, event.getKind());
    assertEquals("SECURITY_ENTRY_POINT", event.getKind().getObservationScope());
    assertSame(publisher, event.getSource());
    SecurityContextHolder.clearContext();
    assertEquals("ActorUid001", event.getActorUid());
  }

  @ParameterizedTest
  @ValueSource(strings = {"MISSING", "UNSUPPORTED", "UNAUTHENTICATED", "ANONYMOUS"})
  void submittedIdentityCannotSupplyNativeUid(String mode) throws Exception {
    var caller = mock(UserDetails.class);
    when(caller.getUid()).thenReturn("DoNotInfer1");
    if (mode.equals("UNSUPPORTED"))
      SecurityContextHolder.getContext()
          .setAuthentication(
              UsernamePasswordAuthenticationToken.authenticated(
                  "private-name", "private-token", List.of()));
    if (mode.equals("UNAUTHENTICATED"))
      SecurityContextHolder.getContext()
          .setAuthentication(
              UsernamePasswordAuthenticationToken.unauthenticated(caller, "private-token"));
    if (mode.equals("ANONYMOUS"))
      SecurityContextHolder.getContext()
          .setAuthentication(
              new AnonymousAuthenticationToken(
                  "key", caller, AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));
    request.addHeader("Authorization", "private-header-value");
    request.setQueryString("private=query");
    entryPoint.commence(request, response, exception);
    assertNull(captured().getActorUid());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void publicationFailurePreservesResponse(boolean ajax) throws Exception {
    doThrow(new IllegalStateException("private-audit-cause"))
        .when(publisher)
        .publishEvent(any(ApplicationEvent.class));
    if (ajax) request.addHeader("X-Requested-With", "XMLHttpRequest");
    assertDoesNotThrow(() -> entryPoint.commence(request, response, exception));
    assertResponse(ajax);
  }

  @Test
  void renderingIoFailurePreservesExceptionAfterObservation() throws Exception {
    request.addHeader("X-Requested-With", "XMLHttpRequest");
    var failure = new IOException("render io");
    doThrow(failure).when(render).toJson(any(), any());
    assertSame(
        failure,
        assertThrows(IOException.class, () -> entryPoint.commence(request, response, exception)));
    captured();
  }

  private void assertResponse(boolean ajax) throws Exception {
    assertEquals(ajax ? 401 : 302, response.getStatus());
    if (ajax) {
      assertEquals("application/json", response.getContentType());
      verify(render).toJson(same(response.getOutputStream()), any());
    } else {
      assertEquals("/login/", response.getRedirectedUrl());
      verifyNoInteractions(render);
    }
  }

  private AccessDeniedAuditEvent captured() {
    var argument = ArgumentCaptor.forClass(AccessDeniedAuditEvent.class);
    verify(publisher).publishEvent(argument.capture());
    return argument.getValue();
  }
}
