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
package org.hisp.dhis.webapi.security.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserService;
import org.hisp.dhis.webapi.controller.security.AuthenticationController;
import org.hisp.dhis.webapi.controller.security.LoginRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.test.util.ReflectionTestUtils;

class AuthenticationPrecheckAuditTest {
  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void precheckRejectionPublishesOneFailureWithAttemptedIdentityAndServletAddress(
      boolean external) {
    var users = mock(UserService.class);
    if (external) {
      var user = new User();
      user.setUsername("attempted-user");
      user.setExternalAuth(true);
      user.setOpenId("fixture-openid");
      when(users.getUserByUsername("attempted-user")).thenReturn(user);
    }
    var manager = mock(AuthenticationManager.class);
    var publisher = mock(ApplicationEventPublisher.class);
    var controller = controller(users, manager, publisher);
    var request = new MockHttpServletRequest();
    request.setRemoteAddr("203.0.113.24");
    request.addHeader("X-Forwarded-For", "198.51.100.99");
    assertThrows(
        BadCredentialsException.class,
        () -> controller.login(request, new MockHttpServletResponse(), login()));
    var event = ArgumentCaptor.forClass(AuthenticationFailureBadCredentialsEvent.class);
    verify(publisher).publishEvent(event.capture());
    verifyNoMoreInteractions(publisher);
    verifyNoInteractions(manager);
    assertEquals("attempted-user", event.getValue().getAuthentication().getName());
    assertEquals(
        "203.0.113.24",
        ((WebAuthenticationDetails) event.getValue().getAuthentication().getDetails())
            .getRemoteAddress());
    assertEquals("Bad credentials", event.getValue().getException().getMessage());
  }

  @Test
  void managerFailureIsNotRepublishedByController() {
    var users = mock(UserService.class);
    when(users.getUserByUsername("attempted-user")).thenReturn(new User());
    var manager = mock(AuthenticationManager.class);
    when(manager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));
    var publisher = mock(ApplicationEventPublisher.class);
    var controller = controller(users, manager, publisher);
    assertThrows(
        BadCredentialsException.class,
        () ->
            controller.login(new MockHttpServletRequest(), new MockHttpServletResponse(), login()));
    verifyNoInteractions(publisher);
  }

  private static LoginRequest login() {
    return LoginRequest.builder()
        .username("attempted-user")
        .password("fixture-private-password")
        .build();
  }

  private static AuthenticationController controller(
      UserService users, AuthenticationManager manager, ApplicationEventPublisher publisher) {
    var controller = new AuthenticationController();
    ReflectionTestUtils.setField(controller, "userService", users);
    ReflectionTestUtils.setField(controller, "authenticationManager", manager);
    ReflectionTestUtils.setField(controller, "eventPublisher", publisher);
    return controller;
  }
}
