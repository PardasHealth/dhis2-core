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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.util.ReflectionTestUtils;

class OidcUserMappingPolicyTest {
  private static final String CLAIM = "external_identifier";
  private static final String PRIVATE = "synthetic-private-oidc-value";
  private static final String FAILURE = "Could not map OIDC user to DHIS2 user";
  private final Capture capture = new Capture();
  private Logger logger;
  private LoggerConfig original;

  @BeforeEach
  void captureDebugDiagnostics() {
    logger = (Logger) LogManager.getLogger(DhisOidcUserService.class);
    var configuration = logger.getContext().getConfiguration();
    original = configuration.getLoggers().get(logger.getName());
    var isolated = new LoggerConfig(logger.getName(), Level.DEBUG, false);
    capture.start();
    isolated.addAppender(capture, null, null);
    configuration.addLogger(logger.getName(), isolated);
    logger.getContext().updateLoggers();
  }

  @AfterEach
  void restoreDiagnostics() {
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
  }

  @ParameterizedTest
  @MethodSource("malformedClaims")
  void malformedMappingRejectsBeforeAccountLookup(boolean userInfo, Object value) {
    var fixture = fixture(userInfo, value);
    assertFixedFailure(fixture);
    verifyNoInteractions(fixture.users());
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  "})
  void missingConfiguredMappingKeyRejectsBeforeLookup(String key) {
    var fixture = fixture(false, PRIVATE);
    when(fixture.repository().getDhisOidcClientRegistration("test"))
        .thenReturn(DhisOidcClientRegistration.builder().mappingClaimKey(key).build());
    assertFixedFailure(fixture);
    verifyNoInteractions(fixture.users());
  }

  @Test
  void missingProviderRegistrationRejectsBeforeLookup() {
    var fixture = fixture(false, PRIVATE);
    when(fixture.repository().getDhisOidcClientRegistration("test")).thenReturn(null);
    assertFixedFailure(fixture);
    verifyNoInteractions(fixture.users());
  }

  @ParameterizedTest
  @ValueSource(strings = {"missing", "local"})
  void missingOrNonExternalAccountDoesNotExposeTheClaim(String state) {
    var fixture = fixture(false, PRIVATE);
    if (state.equals("missing")) when(fixture.users().getUserByOpenId(PRIVATE)).thenReturn(null);
    else when(fixture.user().isExternalAuth()).thenReturn(false);
    assertFixedFailure(fixture);
    verify(fixture.users(), never()).createUserDetails(any(User.class));
    assertSafeDiagnostics();
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void successfulLoginDoesNotLogTheMappingValue(boolean userInfo) {
    var fixture = fixture(userInfo, PRIVATE);
    assertInstanceOf(DhisOidcUser.class, fixture.load());
    assertSafeDiagnostics();
  }

  @ParameterizedTest
  @ValueSource(strings = {"disabled", "expired"})
  void existingAccountDenialIsPreserved(String state) {
    var fixture = fixture(false, PRIVATE);
    if (state.equals("disabled")) when(fixture.user().isDisabled()).thenReturn(true);
    else when(fixture.user().isAccountNonExpired()).thenReturn(false);
    var failure = assertThrows(OAuth2AuthenticationException.class, fixture::load);
    assertEquals("user_disabled", failure.getError().getErrorCode());
    verify(fixture.users(), never()).createUserDetails(any(User.class));
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void validCustomMappingPreservesExactIdentityClaimsAndIdToken(boolean userInfo) {
    String value = "  external-نام  ";
    var fixture = fixture(userInfo, value);
    var result = assertInstanceOf(DhisOidcUser.class, fixture.load());
    verify(fixture.users()).getUserByOpenId(value);
    assertSame(fixture.details(), result.getUser());
    assertSame(fixture.request().getIdToken(), result.getIdToken());
    assertEquals(value, result.getAttributes().get(CLAIM));
    assertEquals("subject", result.getName());
  }

  @Test
  void frameworkIdTokenPrecedenceIsPreserved() {
    var fixture = fixture(PRIVATE, "different-userinfo-identity", "subject");
    fixture.load();
    verify(fixture.users()).getUserByOpenId(PRIVATE);
    verify(fixture.users(), never()).getUserByOpenId("different-userinfo-identity");
  }

  @Test
  void invalidPrimaryClaimDoesNotFallBackToAnotherIdentity() {
    var fixture = fixture(Map.of("id", PRIVATE), "different-userinfo-identity", "subject");
    assertFixedFailure(fixture);
    verifyNoInteractions(fixture.users());
  }

  @Test
  void frameworkStillRejectsMismatchedUserInfoSubject() {
    var fixture = fixture(PRIVATE, PRIVATE, "different-subject");
    var failure = assertThrows(OAuth2AuthenticationException.class, fixture::load);
    assertEquals("invalid_user_info_response", failure.getError().getErrorCode());
    verifyNoInteractions(fixture.users());
  }

  private void assertFixedFailure(Fixture fixture) {
    var failure = assertThrows(OAuth2AuthenticationException.class, fixture::load);
    assertEquals("could_not_map_oidc_user_to_dhis2_user", failure.getError().getErrorCode());
    assertEquals(FAILURE, failure.getError().getDescription());
    assertEquals(FAILURE, failure.getMessage());
    assertNull(failure.getCause());
  }

  private void assertSafeDiagnostics() {
    assertFalse(capture.events.isEmpty());
    for (var event : capture.events) {
      assertNull(event.getThrown());
      String message = event.getMessage().getFormattedMessage();
      assertFalse(message.contains(PRIVATE));
      assertFalse(message.contains("synthetic-id-token"));
      assertFalse(message.contains("synthetic-access-token"));
    }
  }

  private static Stream<Arguments> malformedClaims() {
    return Stream.of(false, true)
        .flatMap(
            userInfo ->
                Stream.of(null, "", "  ", 42, true, List.of(PRIVATE), Map.of("id", PRIVATE))
                    .map(value -> Arguments.of(userInfo, value)));
  }

  private static Fixture fixture(boolean userInfo, Object value) {
    return fixture(userInfo ? null : value, userInfo ? value : null, "subject");
  }

  private static Fixture fixture(Object idValue, Object infoValue, String infoSubject) {
    var registration =
        ClientRegistration.withRegistrationId("test")
            .clientId("test-client")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("https://dhis.example.invalid/callback")
            .scope("openid", "profile")
            .authorizationUri("https://idp.example.invalid/authorize")
            .tokenUri("https://idp.example.invalid/token")
            .userInfoUri("https://idp.example.invalid/userinfo")
            .userNameAttributeName("sub")
            .build();
    var repository = mock(DhisOidcProviderRepository.class);
    when(repository.getDhisOidcClientRegistration("test"))
        .thenReturn(DhisOidcClientRegistration.builder().mappingClaimKey(CLAIM).build());
    var user = mock(User.class);
    when(user.isExternalAuth()).thenReturn(true);
    when(user.isAccountNonExpired()).thenReturn(true);
    var details = mock(UserDetails.class);
    doReturn(List.of(new SimpleGrantedAuthority("F_TEST"))).when(details).getAuthorities();
    var users = mock(UserService.class);
    when(users.getUserByOpenId(anyString())).thenReturn(user);
    when(users.createUserDetails(user)).thenReturn(details);
    var service = new DhisOidcUserService();
    service.userService = users;
    ReflectionTestUtils.setField(service, "clientRegistrationRepository", repository);
    Map<String, Object> idClaims = new HashMap<>(Map.of("sub", "subject"));
    if (idValue != null) idClaims.put(CLAIM, idValue);
    Map<String, Object> infoClaims = new HashMap<>(Map.of("sub", infoSubject));
    if (infoValue != null) infoClaims.put(CLAIM, infoValue);
    // Exercise Spring's real userinfo conversion, subject check and claim merge. Only the
    // remote userinfo transport is replaced; ID-token verification belongs to the caller.
    service.setRetrieveUserInfo(request -> true);
    service.setOauth2UserService(
        request ->
            new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")), infoClaims, "sub"));
    Instant now = Instant.now();
    var idToken = new OidcIdToken("synthetic-id-token", now, now.plusSeconds(3600), idClaims);
    var accessToken =
        new OAuth2AccessToken(
            OAuth2AccessToken.TokenType.BEARER,
            "synthetic-access-token",
            now,
            now.plusSeconds(3600),
            Set.of("openid", "profile"));
    return new Fixture(
        service,
        repository,
        users,
        user,
        details,
        new OidcUserRequest(registration, accessToken, idToken));
  }

  private record Fixture(
      DhisOidcUserService service,
      DhisOidcProviderRepository repository,
      UserService users,
      User user,
      UserDetails details,
      OidcUserRequest request) {
    org.springframework.security.oauth2.core.oidc.user.OidcUser load() {
      return service.loadUser(request);
    }
  }

  private static final class Capture extends AbstractAppender {
    final List<LogEvent> events = new ArrayList<>();

    Capture() {
      super("afta-oidc-mapping-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      events.add(event.toImmutable());
    }
  }
}
