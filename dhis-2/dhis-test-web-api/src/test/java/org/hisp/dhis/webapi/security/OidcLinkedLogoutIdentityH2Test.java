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

import static org.hisp.dhis.external.conf.ConfigurationKey.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Date;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.oidc.DhisOidcLogoutSuccessHandler;
import org.hisp.dhis.security.oidc.DhisOidcProviderRepository;
import org.hisp.dhis.setting.SystemSettingsProvider;
import org.hisp.dhis.test.webapi.H2ControllerIntegrationTestBase;
import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class OidcLinkedLogoutIdentityH2Test extends H2ControllerIntegrationTestBase {
  private static final Date ORIGINAL = new Date(1700000000000L);

  @Test
  void forgedCurrentCannotChangeAnotherLinkedGroup() throws Exception {
    User actor = createOpenIDUser("actor", "own-group");
    User target = createOpenIDUser("target", "own-group");
    User victim = createOpenIDUser("victim", "other-group");
    User victimTarget = createOpenIDUser("victimtarget", "other-group");
    seed(actor, target, victim, victimTarget);
    assertEquals("/linked-login", logout(UserDetails.fromUser(actor), "victim", "target"));
    assertSelected(actor, target);
    assertUnchanged(victim, victimTarget);
  }

  @Test
  void renamedActorUsesUidEvenWhenOldUsernameIsReassigned() throws Exception {
    User actor = createOpenIDUser("actor", "own-group");
    User target = createOpenIDUser("target", "own-group");
    User victim = createOpenIDUser("victim", "other-group");
    UserDetails snapshot = UserDetails.fromUser(actor);
    injectAdminIntoSecurityContext();
    actor.setUsername("renamedactor");
    userService.updateUser(actor);
    hibernateService.flushSession();
    victim.setUsername("actor");
    userService.updateUser(victim);
    seed(actor, target, victim);
    assertEquals("/linked-login", logout(snapshot, "actor", "target"));
    assertSelected(actor, target);
    assertUnchanged(victim);
  }

  @Test
  void missingUidOwnerDoesNotFallBackToExistingUsername() throws Exception {
    User actor = createOpenIDUser("actor", "own-group");
    User target = createOpenIDUser("target", "own-group");
    seed(actor, target);
    UserDetails missing = mock(UserDetails.class);
    when(missing.getUid()).thenReturn("Missing1234");
    when(missing.getUsername()).thenReturn("actor");
    assertEquals("/linked-logout", logout(missing, "actor", "target"));
    assertUnchanged(actor, target);
  }

  @Test
  void targetOutsideCurrentGroupDoesNotChangeAnyTimestamp() throws Exception {
    User actor = createOpenIDUser("actor", "own-group");
    User target = createOpenIDUser("target", "own-group");
    User victim = createOpenIDUser("victim", "other-group");
    seed(actor, target, victim);
    assertEquals("/linked-logout", logout(UserDetails.fromUser(actor), "victim", "victim"));
    assertUnchanged(actor, target, victim);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  "})
  void missingOpenIdCannotCreateAnImplicitLinkedGroup(String openId) throws Exception {
    User actor = createOpenIDUser("actor", openId);
    User target = createOpenIDUser("target", openId);
    seed(actor, target);
    assertEquals("/linked-logout", logout(UserDetails.fromUser(actor), "actor", "target"));
    assertUnchanged(actor, target);
  }

  private void seed(User... users) {
    injectAdminIntoSecurityContext();
    for (User user : users) {
      user.setLastLogin(new Date(ORIGINAL.getTime()));
      userService.updateUser(user);
    }
    hibernateService.flushSession();
  }

  private void assertUnchanged(User... users) {
    hibernateService.flushSession();
    hibernateService.clearSession();
    for (User user : users)
      assertEquals(ORIGINAL, userService.getUser(user.getUid()).getLastLogin());
  }

  private void assertSelected(User actor, User target) {
    hibernateService.flushSession();
    hibernateService.clearSession();
    Date now = new Date();
    Date actorLogin = userService.getUser(actor.getUid()).getLastLogin();
    Date targetLogin = userService.getUser(target.getUid()).getLastLogin();
    assertTrue(actorLogin.before(now));
    assertNotEquals(ORIGINAL, actorLogin);
    assertTrue(targetLogin.after(now));
  }

  private String logout(UserDetails principal, String current, String target) throws Exception {
    var config = mock(DhisConfigurationProvider.class);
    when(config.isEnabled(OIDC_OAUTH2_LOGIN_ENABLED)).thenReturn(true);
    when(config.isEnabled(LINKED_ACCOUNTS_ENABLED)).thenReturn(true);
    when(config.getPropertyOrDefault(OIDC_LOGOUT_REDIRECT_URL, "/")).thenReturn("/default-logout");
    when(config.getProperty(LINKED_ACCOUNTS_LOGOUT_URL)).thenReturn("/linked-logout");
    when(config.getProperty(LINKED_ACCOUNTS_RELOGIN_URL)).thenReturn("/linked-login");
    var handler =
        new DhisOidcLogoutSuccessHandler(
            config,
            mock(DhisOidcProviderRepository.class),
            userService,
            mock(SystemSettingsProvider.class));
    handler.init();
    var request = new MockHttpServletRequest("GET", "/logout");
    request.addParameter("current", current);
    request.addParameter("switch", target);
    var response = new MockHttpServletResponse();
    var authentication =
        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    SecurityContextHolder.clearContext();
    handler.onLogoutSuccess(request, response, authentication);
    return response.getRedirectedUrl();
  }
}
