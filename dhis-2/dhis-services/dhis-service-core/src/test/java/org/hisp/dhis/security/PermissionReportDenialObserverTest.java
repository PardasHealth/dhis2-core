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

import java.util.List;
import org.hisp.dhis.user.UserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class PermissionReportDenialObserverTest {
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final PermissionReportDenialObserver observer =
      new PermissionReportDenialObserver(publisher);

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void nativeActorAndEvaluatedIdentityRemainDistinct() {
    var caller = mock(UserDetails.class);
    when(caller.getUid()).thenReturn("ActorUid001");
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(caller, "private-secret", List.of()));
    observer.observe(PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED, "Evaluated01");
    var event = captured();
    assertEquals("ActorUid001", event.getActorUid());
    assertEquals("Evaluated01", event.getEvaluatedUid());
    assertEquals(PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED, event.getKind());
    assertSame(publisher, event.getSource());
    SecurityContextHolder.clearContext();
    assertEquals("ActorUid001", event.getActorUid());
  }

  @ParameterizedTest
  @ValueSource(strings = {"MISSING", "UNSUPPORTED", "UNAUTHENTICATED"})
  void missingNativeIdentityIsNotInferredFromEvaluation(String mode) {
    if (!mode.equals("MISSING")) {
      var caller = mock(UserDetails.class);
      when(caller.getUid()).thenReturn("DoNotInfer1");
      SecurityContextHolder.getContext()
          .setAuthentication(
              mode.equals("UNSUPPORTED")
                  ? UsernamePasswordAuthenticationToken.authenticated(
                      "private-name", "private-secret", List.of())
                  : UsernamePasswordAuthenticationToken.unauthenticated(caller, "private-secret"));
    }
    observer.observe(PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED, "Evaluated01");
    var event = captured();
    assertNull(event.getActorUid());
    assertEquals("Evaluated01", event.getEvaluatedUid());
  }

  @Test
  void absentEvaluationIsNotInvented() {
    observer.observe(PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED, null);
    assertNull(captured().getEvaluatedUid());
  }

  @Test
  void publicationFailureCannotChangePermissionDecision() {
    doThrow(new IllegalStateException("private-observer-detail"))
        .when(publisher)
        .publishEvent(any(ApplicationEvent.class));
    assertDoesNotThrow(
        () ->
            observer.observe(
                PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED, "Evaluated01"));
  }

  private PermissionReportDenialEvent captured() {
    var c = ArgumentCaptor.forClass(PermissionReportDenialEvent.class);
    verify(publisher).publishEvent(c.capture());
    return c.getValue();
  }
}
