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
package org.hisp.dhis.security.oidc;

import static org.hisp.dhis.external.conf.ConfigurationKey.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.setting.SystemSettingsProvider;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class OidcLinkedLogoutIdentityTest {
  private static final String UID = "Actor123456";
  private static final String TARGET = "linked-target";

  @ParameterizedTest
  @ValueSource(strings = {"victim-current", "stale-reused-name"})
  void suppliedCurrentNameCannotChooseTheActingAccount(String current) throws Exception {
    var fixture = fixture();
    var request = request(current);
    SecurityContextHolder.clearContext();
    fixture
        .handler()
        .onLogoutSuccess(request, new MockHttpServletResponse(), authentication(UID, true, true));
    assertUidBoundWrite(fixture.users());
  }

  @Test
  void authenticatedUidDoesNotRequireTheCurrentParameter() throws Exception {
    var fixture = fixture();
    fixture
        .handler()
        .onLogoutSuccess(
            request(null), new MockHttpServletResponse(), authentication(UID, true, true));
    assertUidBoundWrite(fixture.users());
  }

  @Test
  void missingAuthenticationCannotMutateLinkedAccounts() throws Exception {
    var fixture = fixture();
    fixture
        .handler()
        .onLogoutSuccess(request("victim-current"), new MockHttpServletResponse(), null);
    assertNoWrites(fixture.users());
  }

  @Test
  void unauthenticatedTokenCannotMutateLinkedAccounts() throws Exception {
    var fixture = fixture();
    fixture
        .handler()
        .onLogoutSuccess(
            request("victim-current"),
            new MockHttpServletResponse(),
            authentication(UID, false, true));
    assertNoWrites(fixture.users());
  }

  @Test
  void anonymousPrincipalCannotMutateEvenWithUid() throws Exception {
    var fixture = fixture();
    var details = mock(UserDetails.class);
    when(details.getUid()).thenReturn(UID);
    var anonymous =
        new AnonymousAuthenticationToken(
            "test", details, List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
    fixture
        .handler()
        .onLogoutSuccess(request("victim-current"), new MockHttpServletResponse(), anonymous);
    assertNoWrites(fixture.users());
  }

  @Test
  void nameOnlyPrincipalCannotFallBackToRequestIdentity() throws Exception {
    var fixture = fixture();
    fixture
        .handler()
        .onLogoutSuccess(
            request("victim-current"),
            new MockHttpServletResponse(),
            authentication(UID, true, false));
    assertNoWrites(fixture.users());
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  "})
  void missingPrincipalUidCannotFallBackToNames(String uid) throws Exception {
    var fixture = fixture();
    fixture
        .handler()
        .onLogoutSuccess(
            request("victim-current"),
            new MockHttpServletResponse(),
            authentication(uid, true, true));
    assertNoWrites(fixture.users());
  }

  @Test
  void ordinaryLinkedLogoutDoesNotWrite() throws Exception {
    var fixture = fixture();
    var response = new MockHttpServletResponse();
    fixture
        .handler()
        .onLogoutSuccess(new MockHttpServletRequest(), response, authentication(UID, true, true));
    assertNoWrites(fixture.users());
    assertEquals("/linked-logout", response.getRedirectedUrl());
  }

  @Test
  void successfulUidSelectionRedirectsToReloginWithoutLegacyMutation() throws Exception {
    var fixture = fixture();
    when(fixture.users().setActiveLinkedAccountsByUid(UID, TARGET)).thenReturn(true);
    var response = new MockHttpServletResponse();
    fixture
        .handler()
        .onLogoutSuccess(request("forged-current"), response, authentication(UID, true, true));
    assertEquals("/linked-login", response.getRedirectedUrl());
    verify(fixture.users()).setActiveLinkedAccountsByUid(UID, TARGET);
    verify(fixture.users(), never()).setActiveLinkedAccounts(anyString(), anyString());
  }

  @Test
  void rejectedSelectionCompletesOrdinaryLogout() throws Exception {
    var fixture = fixture();
    var response = new MockHttpServletResponse();
    fixture
        .handler()
        .onLogoutSuccess(request("forged-current"), response, authentication(UID, true, true));
    assertEquals("/linked-logout", response.getRedirectedUrl());
    verify(fixture.users()).setActiveLinkedAccountsByUid(UID, TARGET);
    verify(fixture.users(), never()).setActiveLinkedAccounts(anyString(), anyString());
  }

  private static void assertUidBoundWrite(UserService users) {
    var writes =
        mockingDetails(users).getInvocations().stream()
            .filter(call -> call.getMethod().getName().startsWith("setActiveLinkedAccounts"))
            .toList();
    assertEquals(1, writes.size());
    assertArrayEquals(new Object[] {UID, TARGET}, writes.get(0).getArguments());
  }

  private static void assertNoWrites(UserService users) {
    assertTrue(
        mockingDetails(users).getInvocations().stream()
            .noneMatch(call -> call.getMethod().getName().startsWith("setActiveLinkedAccounts")));
  }

  private static Authentication authentication(
      String uid, boolean authenticated, boolean nativePrincipal) {
    var auth = mock(Authentication.class);
    when(auth.isAuthenticated()).thenReturn(authenticated);
    if (nativePrincipal) {
      var principal = mock(UserDetails.class);
      when(principal.getUid()).thenReturn(uid);
      when(auth.getPrincipal()).thenReturn(principal);
    } else when(auth.getPrincipal()).thenReturn("name-only-principal");
    when(auth.getName()).thenReturn("stale-principal-name");
    return auth;
  }

  private static MockHttpServletRequest request(String current) {
    var request = new MockHttpServletRequest("GET", "/logout");
    request.addParameter("switch", TARGET);
    if (current != null) request.addParameter("current", current);
    return request;
  }

  private static Fixture fixture() {
    var config = mock(DhisConfigurationProvider.class);
    when(config.isEnabled(OIDC_OAUTH2_LOGIN_ENABLED)).thenReturn(true);
    when(config.isEnabled(LINKED_ACCOUNTS_ENABLED)).thenReturn(true);
    when(config.getPropertyOrDefault(OIDC_LOGOUT_REDIRECT_URL, "/")).thenReturn("/default-logout");
    when(config.getProperty(LINKED_ACCOUNTS_LOGOUT_URL)).thenReturn("/linked-logout");
    when(config.getProperty(LINKED_ACCOUNTS_RELOGIN_URL)).thenReturn("/linked-login");
    var users = mock(UserService.class);
    var handler =
        new DhisOidcLogoutSuccessHandler(
            config,
            mock(DhisOidcProviderRepository.class),
            users,
            mock(SystemSettingsProvider.class));
    handler.init();
    return new Fixture(handler, users);
  }

  private record Fixture(DhisOidcLogoutSuccessHandler handler, UserService users) {}
}
