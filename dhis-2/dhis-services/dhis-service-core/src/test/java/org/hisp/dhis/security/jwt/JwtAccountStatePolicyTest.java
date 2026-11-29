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
package org.hisp.dhis.security.jwt;

import static org.hisp.dhis.external.conf.ConfigurationKey.OIDC_DHIS2_INTERNAL_CLIENT_ID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import java.util.List;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.oidc.DhisOidcClientRegistration;
import org.hisp.dhis.security.oidc.DhisOidcProviderRepository;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

class JwtAccountStatePolicyTest {
  private static final String ISSUER = "https://idp.example.invalid";
  private static final String MAPPING_VALUE = "synthetic-mapping-value";

  @ParameterizedTest
  @CsvSource({
    "username,false,true",
    "username,true,false",
    "username,false,false",
    "email,false,true",
    "email,true,false",
    "email,false,false"
  })
  void rejectsDisabledOrExpiredLocalAccounts(String mapping, boolean enabled, boolean nonExpired) {
    var fixture = fixture(mapping);
    when(fixture.user().isEnabled()).thenReturn(enabled);
    when(fixture.user().isAccountNonExpired()).thenReturn(nonExpired);
    var failure = assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    assertEquals("User is disabled or account has expired", failure.getMessage());
    assertNull(failure.getCause());
    verify(fixture.user(), never()).getAuthorities();
  }

  @ParameterizedTest
  @ValueSource(strings = {"username", "email"})
  void permitsActiveMappedAccountsAndPreservesPrincipalAndRequestDetails(String mapping) {
    var fixture = fixture(mapping);
    var authentication = fixture.authenticate();
    assertTrue(authentication.isAuthenticated());
    assertInstanceOf(DhisJwtAuthenticationToken.class, authentication);
    assertEquals(MAPPING_VALUE, authentication.getName());
    assertEquals(
        List.of(new SimpleGrantedAuthority("F_TEST")),
        List.copyOf(authentication.getAuthorities()));
    assertEquals("request-context", authentication.getDetails());
    assertSame(
        fixture.user(),
        ((org.hisp.dhis.security.oidc.DhisOidcUser) authentication.getPrincipal()).getUser());
  }

  @ParameterizedTest
  @CsvSource({"username,disabled", "username,expired", "email,disabled", "email,expired"})
  void cachedManagerRechecksAccountOnEveryRequestAndAllowsRecovery(String mapping, String change) {
    var fixture = fixture(mapping);
    var manager = fixture.resolver().resolve(fixture.request());
    assertTrue(manager.authenticate(fixture.token()).isAuthenticated());
    if (change.equals("disabled")) when(fixture.user().isEnabled()).thenReturn(false);
    else when(fixture.user().isAccountNonExpired()).thenReturn(false);
    assertSame(manager, fixture.resolver().resolve(fixture.request()));
    assertThrows(InvalidBearerTokenException.class, () -> manager.authenticate(fixture.token()));
    when(fixture.user().isEnabled()).thenReturn(true);
    when(fixture.user().isAccountNonExpired()).thenReturn(true);
    assertTrue(manager.authenticate(fixture.token()).isAuthenticated());
    if (mapping.equals("username"))
      verify(fixture.users(), times(3)).createUserDetailsByUsername(MAPPING_VALUE);
    else verify(fixture.users(), times(3)).createUserDetailsByOpenId(MAPPING_VALUE);
  }

  @ParameterizedTest
  @ValueSource(strings = {"username", "email"})
  void invalidAudienceStillRejectsBeforeAccountLookup(String mapping) {
    var fixture = fixture(mapping);
    when(fixture.decoder().decode(anyString())).thenReturn(jwt(mapping, "untrusted-client"));
    assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    verifyNoInteractions(fixture.users());
  }

  @ParameterizedTest
  @ValueSource(strings = {"username", "email"})
  void missingLocalAccountStillRejects(String mapping) {
    var fixture = fixture(mapping);
    if (mapping.equals("username"))
      when(fixture.users().createUserDetailsByUsername(MAPPING_VALUE)).thenReturn(null);
    else when(fixture.users().createUserDetailsByOpenId(MAPPING_VALUE)).thenReturn(null);
    assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
  }

  @Test
  void invalidTokenStillRejectsBeforeAccountLookup() {
    var fixture = fixture("email");
    when(fixture.decoder().decode(anyString()))
        .thenThrow(new BadJwtException("synthetic invalid token"));
    assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    verifyNoInteractions(fixture.users());
  }

  private static Jwt jwt(String mapping, String audience) {
    return Jwt.withTokenValue("synthetic-decoded-token")
        .header("alg", "RS256")
        .issuer(ISSUER)
        .subject("subject")
        .audience(List.of(audience))
        .claim(mapping, MAPPING_VALUE)
        .build();
  }

  private static Fixture fixture(String mapping) {
    var user = mock(UserDetails.class);
    when(user.isEnabled()).thenReturn(true);
    when(user.isAccountNonExpired()).thenReturn(true);
    doReturn(List.of(new SimpleGrantedAuthority("F_TEST"))).when(user).getAuthorities();
    var users = mock(UserService.class);
    if (mapping.equals("username"))
      when(users.createUserDetailsByUsername(MAPPING_VALUE)).thenReturn(user);
    else when(users.createUserDetailsByOpenId(MAPPING_VALUE)).thenReturn(user);
    var registration =
        ClientRegistration.withRegistrationId("test")
            .clientId("test-client")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("https://dhis.example.invalid/callback")
            .authorizationUri(ISSUER + "/authorize")
            .tokenUri(ISSUER + "/token")
            .build();
    var repository = mock(DhisOidcProviderRepository.class);
    when(repository.findByIssuerUri(ISSUER))
        .thenReturn(
            DhisOidcClientRegistration.builder()
                .clientRegistration(registration)
                .mappingClaimKey(mapping)
                .build());
    var config = mock(DhisConfigurationProvider.class);
    when(config.getProperty(OIDC_DHIS2_INTERNAL_CLIENT_ID)).thenReturn("internal-client");
    var decoder = mock(JwtDecoder.class);
    when(decoder.decode(anyString())).thenReturn(jwt(mapping, "test-client"));
    var resolver = new Dhis2JwtAuthenticationManagerResolver();
    ReflectionTestUtils.setField(resolver, "clientRegistrationRepository", repository);
    ReflectionTestUtils.setField(resolver, "config", config);
    ReflectionTestUtils.setField(resolver, "userService", users);
    resolver.setJwtDecoder(decoder);
    // The unit fixture only parses the issuer; signature verification is mocked here.
    // JwtBearerTokenTest exercises a real RSA-signed token through the HTTP filter chain.
    String encoded = new PlainJWT(new JWTClaimsSet.Builder().issuer(ISSUER).build()).serialize();
    var request = new MockHttpServletRequest("GET", "/api/me");
    request.addHeader("Authorization", "Bearer " + encoded);
    return new Fixture(resolver, users, user, decoder, request, encoded);
  }

  private record Fixture(
      Dhis2JwtAuthenticationManagerResolver resolver,
      UserService users,
      UserDetails user,
      JwtDecoder decoder,
      MockHttpServletRequest request,
      String encoded) {
    BearerTokenAuthenticationToken token() {
      var token = new BearerTokenAuthenticationToken(encoded);
      token.setDetails("request-context");
      return token;
    }

    org.springframework.security.core.Authentication authenticate() {
      return resolver.resolve(request).authenticate(token());
    }
  }
}
