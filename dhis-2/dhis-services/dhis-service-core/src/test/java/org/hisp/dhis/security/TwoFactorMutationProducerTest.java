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

import org.hisp.dhis.email.EmailResponse;
import org.hisp.dhis.external.conf.*;
import org.hisp.dhis.feedback.*;
import org.hisp.dhis.i18n.*;
import org.hisp.dhis.message.MessageSender;
import org.hisp.dhis.outboundmessage.OutboundMessageResponse;
import org.hisp.dhis.security.twofa.*;
import org.hisp.dhis.setting.SystemSettingsProvider;
import org.hisp.dhis.user.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class TwoFactorMutationProducerTest {
  private final UserService users = mock(UserService.class);
  private final DhisConfigurationProvider config = mock(DhisConfigurationProvider.class);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final MessageSender sender = mock(MessageSender.class);
  private final UserDetails caller =
      UserDetails.empty().uid("ActorUid001").username("private-actor-name").build();
  private TwoFactorAuthService service;
  private User user;

  @BeforeEach
  void setup() {
    var settings = mock(SystemSettingsProvider.class, RETURNS_DEEP_STUBS);
    var userSettings = mock(UserSettingsService.class, RETURNS_DEEP_STUBS);
    var i18n = mock(I18nManager.class);
    when(i18n.getI18n(nullable(org.hisp.dhis.common.Locale.class))).thenReturn(mock(I18n.class));
    var sent = new OutboundMessageResponse();
    sent.setResponseObject(EmailResponse.SENT);
    when(sender.sendMessage(any(), any(), isNull(), isNull(), anySet(), eq(true))).thenReturn(sent);
    service = new TwoFactorAuthService(settings, users, sender, userSettings, i18n, config);
    service.setApplicationEventPublisher(publisher);
    when(config.isEnabled(ConfigurationKey.TOTP_2FA_ENABLED)).thenReturn(true);
    when(config.isEnabled(ConfigurationKey.EMAIL_2FA_ENABLED)).thenReturn(true);
    user = new User();
    user.setUid("AccountUid1");
    user.setUsername("private-target-name");
    user.setEmail("private@example.test");
    user.setVerifiedEmail(user.getEmail());
    CurrentUserUtil.injectUserInSecurityContext(caller);
  }

  @AfterEach
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void enrollmentStagesOnlyStateMetadataBeforePersistence(boolean email) throws Exception {
    doAnswer(
            invocation -> {
              assertNotNull(event());
              return null;
            })
        .when(users)
        .updateUser(user);
    if (email) service.enrollEmail2FA(user);
    else service.enrollTOTP2FA(user);
    var event = event();
    assertEquals(
        email
            ? TwoFactorMutationEvent.Operation.ENROLL_EMAIL
            : TwoFactorMutationEvent.Operation.ENROLL_TOTP,
        event.getOperation());
    assertEquals(TwoFactorType.NOT_ENABLED, event.getPreviousType());
    assertEquals(
        email ? TwoFactorType.ENROLLING_EMAIL : TwoFactorType.ENROLLING_TOTP,
        event.getResultingType());
  }

  @Test
  void emailDeliveryFailureStillHasAnObservedStagedChange() {
    var failed = new OutboundMessageResponse();
    when(sender.sendMessage(any(), any(), isNull(), isNull(), anySet(), eq(true)))
        .thenReturn(failed);
    assertThrows(ConflictException.class, () -> service.enrollEmail2FA(user));
    assertEquals(TwoFactorMutationEvent.Operation.ENROLL_EMAIL, event().getOperation());
    verify(users, never()).updateUser(user);
  }

  @Test
  void rejectedEnrollmentHasNoMutationRecord() {
    user.setTwoFactorType(TwoFactorType.TOTP_ENABLED);
    assertThrows(ConflictException.class, () -> service.enrollTOTP2FA(user));
    verifyNoInteractions(publisher);
  }

  @Test
  void unknownEnrollmentCallerIsNotResolvedFromNamesOrUserOwner() throws Exception {
    CurrentUserUtil.clearSecurityContext();
    service.enrollTOTP2FA(user);
    assertNull(event().getActorUid());
  }

  @Test
  void opaqueSpringPrincipalDoesNotBreakEnrollmentOrInventNativeIdentity() throws Exception {
    var auth =
        new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
            new org.springframework.security.core.userdetails.User(
                "private-opaque", "private-password", java.util.List.of()),
            "private-credentials",
            java.util.List.of());
    org.springframework.security.core.context.SecurityContextHolder.getContext()
        .setAuthentication(auth);
    service.enrollTOTP2FA(user);
    assertNull(event().getActorUid());
  }

  @Test
  void anonymousPrincipalIsNotAnEnrollmentInitiator() throws Exception {
    var auth =
        new org.springframework.security.authentication.AnonymousAuthenticationToken(
            "fixture-anonymous",
            caller,
            java.util.List.of(
                new org.springframework.security.core.authority.SimpleGrantedAuthority(
                    "ROLE_ANONYMOUS")));
    org.springframework.security.core.context.SecurityContextHolder.getContext()
        .setAuthentication(auth);
    service.enrollTOTP2FA(user);
    assertNull(event().getActorUid());
  }

  @Test
  void successfulEnableCarriesTheBeforeAndAfterStates() throws Exception {
    emailProof(TwoFactorType.ENROLLING_EMAIL);
    service.enable2FA(user, "123456", caller);
    assertEquals(TwoFactorMutationEvent.Operation.ENABLE, event().getOperation());
    assertEquals(TwoFactorType.ENROLLING_EMAIL, event().getPreviousType());
    assertEquals(TwoFactorType.EMAIL_ENABLED, event().getResultingType());
  }

  @Test
  void wrongEnableProofHasNoConfigurationMutationRecord() {
    emailProof(TwoFactorType.ENROLLING_EMAIL);
    assertThrows(ForbiddenException.class, () -> service.enable2FA(user, "wrong", caller));
    verifyNoInteractions(publisher);
  }

  @Test
  void selfDisableRecordsTheResolvedAccountAndStates() throws Exception {
    emailProof(TwoFactorType.EMAIL_ENABLED);
    service.disable2FA(user, "123456");
    assertEquals(TwoFactorMutationEvent.Operation.SELF_DISABLE, event().getOperation());
    assertEquals(TwoFactorType.EMAIL_ENABLED, event().getPreviousType());
    assertEquals(TwoFactorType.NOT_ENABLED, event().getResultingType());
  }

  @Test
  void privilegedResetPreservesTheExistingAuthorizationGuard() throws Exception {
    user.setTwoFactorType(TwoFactorType.TOTP_ENABLED);
    user.setSecret("fixture-private-seed");
    when(users.getUser(user.getUid())).thenReturn(user);
    assertThrows(
        ForbiddenException.class,
        () -> service.privileged2FADisable(caller, user.getUid(), e -> {}));
    verifyNoInteractions(publisher);
    when(users.canCurrentUserCanModify(eq(caller), eq(user), any())).thenReturn(true);
    service.privileged2FADisable(
        caller, user.getUid(), e -> fail("Unexpected authorization error"));
    assertEquals(TwoFactorMutationEvent.Operation.PRIVILEGED_RESET, event().getOperation());
    assertEquals(TwoFactorType.TOTP_ENABLED, event().getPreviousType());
    assertEquals(TwoFactorType.NOT_ENABLED, event().getResultingType());
  }

  @Test
  void persistenceFailureDoesNotEraseTheStagedMutation() {
    doThrow(new IllegalStateException("fixture-private-store")).when(users).updateUser(user);
    assertThrows(IllegalStateException.class, () -> service.enrollTOTP2FA(user));
    assertEquals(TwoFactorMutationEvent.Operation.ENROLL_TOTP, event().getOperation());
  }

  private void emailProof(TwoFactorType type) {
    user.setTwoFactorType(type);
    user.setSecret("123456|" + (System.currentTimeMillis() + 600000));
  }

  private TwoFactorMutationEvent event() {
    var capture = ArgumentCaptor.forClass(TwoFactorMutationEvent.class);
    verify(publisher).publishEvent(capture.capture());
    var event = capture.getValue();
    assertSame(publisher, event.getSource());
    assertEquals(user.getUid(), event.getSubjectUid());
    return event;
  }
}
