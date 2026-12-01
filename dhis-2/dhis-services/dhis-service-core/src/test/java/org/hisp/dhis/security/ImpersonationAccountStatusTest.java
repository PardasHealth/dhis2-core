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

import org.hisp.dhis.user.UserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

class ImpersonationAccountStatusTest {
  private final ImpersonatingUserDetailsChecker checker = new ImpersonatingUserDetailsChecker();

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  enum RejectedState {
    DISABLED,
    LOCKED,
    ACCOUNT_EXPIRED,
    CREDENTIALS_EXPIRED
  }

  @ParameterizedTest
  @EnumSource(RejectedState.class)
  void rejectsTargetAccountStatusEvenForSuperuser(RejectedState state) {
    actor(true);
    var builder = User.withUsername("target").password("unused").authorities("READ");
    Class<? extends AccountStatusException> expected =
        switch (state) {
          case DISABLED -> {
            builder.disabled(true);
            yield DisabledException.class;
          }
          case LOCKED -> {
            builder.accountLocked(true);
            yield LockedException.class;
          }
          case ACCOUNT_EXPIRED -> {
            builder.accountExpired(true);
            yield AccountExpiredException.class;
          }
          case CREDENTIALS_EXPIRED -> {
            builder.credentialsExpired(true);
            yield CredentialsExpiredException.class;
          }
        };
    assertThrows(expected, () -> checker.check(builder.build()));
  }

  @Test
  void admitsActiveOrdinaryTarget() {
    actor(false);
    assertDoesNotThrow(() -> checker.check(target("target", "READ")));
  }

  @Test
  void superuserCanStillImpersonateActiveSuperuser() {
    actor(true);
    assertDoesNotThrow(() -> checker.check(target("target", "ALL")));
  }

  @Test
  void ordinaryActorCannotImpersonateSuperuser() {
    actor(false);
    assertThrows(
        InsufficientAuthenticationException.class, () -> checker.check(target("target", "ALL")));
  }

  @Test
  void selfImpersonationStillRejects() {
    actor(true);
    assertThrows(
        InsufficientAuthenticationException.class, () -> checker.check(target("actor", "READ")));
  }

  @Test
  void missingAuthenticationStillRejects() {
    SecurityContextHolder.clearContext();
    assertThrows(
        InsufficientAuthenticationException.class, () -> checker.check(target("target", "READ")));
  }

  private static org.springframework.security.core.userdetails.UserDetails target(
      String username, String authority) {
    return User.withUsername(username).password("unused").authorities(authority).build();
  }

  private static void actor(boolean superuser) {
    var actor = mock(UserDetails.class);
    when(actor.getUsername()).thenReturn("actor");
    when(actor.isSuper()).thenReturn(superuser);
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(actor, null, java.util.List.of()));
  }
}
