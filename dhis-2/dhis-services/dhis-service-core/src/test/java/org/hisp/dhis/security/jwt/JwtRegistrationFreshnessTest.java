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
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

class JwtRegistrationFreshnessTest {
  private static final String ISSUER = "https://idp.example.invalid";

  @Test
  void unknownIssuerRejectsBeforeDecoderOrUserLookup() {
    var fixture = fixture();
    fixture.repository().clear();
    var failure = assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    assertEquals("Invalid issuer", failure.getMessage());
    verifyNoInteractions(fixture.decoder(), fixture.users());
  }

  @Test
  void withdrawnCachedIssuerRejectsBeforeDecoderOrUserLookup() {
    var fixture = fixture();
    assertTrue(fixture.authenticate().isAuthenticated());
    clearInvocations(fixture.decoder(), fixture.users());
    fixture.repository().clear();
    var failure = assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    assertEquals("Invalid issuer", failure.getMessage());
    verifyNoInteractions(fixture.decoder(), fixture.users());
  }

  @Test
  void withdrawnIssuerCanBeExplicitlyRegisteredAgain() {
    var fixture = fixture();
    assertTrue(fixture.authenticate().isAuthenticated());
    fixture.repository().clear();
    assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    fixture.repository().addRegistration(registration("test", ISSUER, "client-old", "username"));
    assertTrue(fixture.authenticate().isAuthenticated());
  }

  @Test
  void replacementUsesCurrentAudienceRules() {
    var fixture = fixture();
    fixture.authenticate();
    fixture.replace("client-new", "username");
    assertEquals(
        "Invalid audience",
        assertThrows(InvalidBearerTokenException.class, fixture::authenticate).getMessage());
    when(fixture.decoder().decode(anyString())).thenReturn(jwt("client-new"));
    assertTrue(fixture.authenticate().isAuthenticated());
  }

  @Test
  void replacementUsesCurrentMappingRule() {
    var fixture = fixture();
    assertEquals("username-owner", fixture.authenticate().getName());
    clearInvocations(fixture.users());
    fixture.replace("client-old", "email");
    assertEquals("email-owner", fixture.authenticate().getName());
    verify(fixture.users()).createUserDetailsByOpenId("email-owner");
    verify(fixture.users(), never()).createUserDetailsByUsername(anyString());
  }

  @Test
  void replacementRebuildsIssuerDecoder() {
    var fixture = fixture();
    fixture.resolver().setJwtDecoder(null);
    JwtDecoder changedDecoder = mock(JwtDecoder.class);
    when(changedDecoder.decode(anyString()))
        .thenThrow(new BadJwtException("synthetic rejected signature"));
    try (var discovery = mockStatic(JwtDecoders.class)) {
      discovery
          .when(() -> JwtDecoders.fromIssuerLocation(ISSUER))
          .thenReturn(fixture.decoder(), changedDecoder);
      assertTrue(fixture.authenticate().isAuthenticated());
      fixture.replace("client-old", "username");
      assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
      discovery.verify(() -> JwtDecoders.fromIssuerLocation(ISSUER), times(2));
      verify(changedDecoder).decode(anyString());
    }
  }

  @Test
  void unchangedRegistrationReusesDecoderAndManager() {
    var fixture = fixture();
    fixture.resolver().setJwtDecoder(null);
    try (var discovery = mockStatic(JwtDecoders.class)) {
      discovery.when(() -> JwtDecoders.fromIssuerLocation(ISSUER)).thenReturn(fixture.decoder());
      var first = fixture.resolver().resolve(fixture.request());
      assertTrue(first.authenticate(fixture.token()).isAuthenticated());
      var second = fixture.resolver().resolve(fixture.request());
      assertSame(first, second);
      assertTrue(second.authenticate(fixture.token()).isAuthenticated());
      discovery.verify(() -> JwtDecoders.fromIssuerLocation(ISSUER), times(1));
    }
  }

  @Test
  void duplicateRegistrationRetainsRepositoryFirstWinsPolicy() {
    var fixture = fixture();
    fixture.authenticate();
    fixture.repository().addRegistration(registration("test", ISSUER, "client-new", "email"));
    assertEquals("username-owner", fixture.authenticate().getName());
    when(fixture.decoder().decode(anyString())).thenReturn(jwt("client-new"));
    assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
  }

  @Test
  void unrelatedRegistrationDoesNotRebuildThisProvider() {
    var fixture = fixture();
    fixture.resolver().setJwtDecoder(null);
    try (var discovery = mockStatic(JwtDecoders.class)) {
      discovery.when(() -> JwtDecoders.fromIssuerLocation(ISSUER)).thenReturn(fixture.decoder());
      fixture.authenticate();
      fixture
          .repository()
          .addRegistration(
              registration("other", "https://other.example.invalid", "other-client", "email"));
      assertTrue(fixture.authenticate().isAuthenticated());
      discovery.verify(() -> JwtDecoders.fromIssuerLocation(ISSUER), times(1));
    }
  }

  @Test
  void failedReplacementDiscoveryDoesNotFallBackToTheOldManager() {
    var fixture = fixture();
    fixture.resolver().setJwtDecoder(null);
    try (var discovery = mockStatic(JwtDecoders.class)) {
      discovery
          .when(() -> JwtDecoders.fromIssuerLocation(ISSUER))
          .thenReturn(fixture.decoder())
          .thenThrow(new IllegalStateException("synthetic discovery unavailable"));
      assertTrue(fixture.authenticate().isAuthenticated());
      fixture.replace("client-old", "username");
      assertThrows(IllegalStateException.class, fixture::authenticate);
      assertThrows(IllegalStateException.class, fixture::authenticate);
      verify(fixture.decoder(), times(1)).decode(anyString());
    }
  }

  private static DhisOidcClientRegistration registration(
      String id, String issuer, String client, String mapping) {
    var spring =
        ClientRegistration.withRegistrationId(id)
            .clientId(client)
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("https://dhis.example.invalid/callback")
            .issuerUri(issuer)
            .authorizationUri(issuer + "/authorize")
            .tokenUri(issuer + "/token")
            .build();
    return DhisOidcClientRegistration.builder()
        .clientRegistration(spring)
        .mappingClaimKey(mapping)
        .build();
  }

  private static Jwt jwt(String audience) {
    return Jwt.withTokenValue("synthetic-decoded-token")
        .header("alg", "RS256")
        .issuer(ISSUER)
        .subject("subject")
        .audience(List.of(audience))
        .claim("username", "username-owner")
        .claim("email", "email-owner")
        .build();
  }

  private static Fixture fixture() {
    var user = mock(UserDetails.class);
    when(user.isEnabled()).thenReturn(true);
    when(user.isAccountNonExpired()).thenReturn(true);
    doReturn(List.of()).when(user).getAuthorities();
    var users = mock(UserService.class);
    when(users.createUserDetailsByUsername("username-owner")).thenReturn(user);
    when(users.createUserDetailsByOpenId("email-owner")).thenReturn(user);
    var repository = new DhisOidcProviderRepository();
    repository.addRegistration(registration("test", ISSUER, "client-old", "username"));
    var config = mock(DhisConfigurationProvider.class);
    when(config.getProperty(OIDC_DHIS2_INTERNAL_CLIENT_ID)).thenReturn("internal-client");
    var decoder = mock(JwtDecoder.class);
    when(decoder.decode(anyString())).thenReturn(jwt("client-old"));
    var resolver = new Dhis2JwtAuthenticationManagerResolver();
    ReflectionTestUtils.setField(resolver, "clientRegistrationRepository", repository);
    ReflectionTestUtils.setField(resolver, "config", config);
    ReflectionTestUtils.setField(resolver, "userService", users);
    resolver.setJwtDecoder(decoder);
    String encoded = new PlainJWT(new JWTClaimsSet.Builder().issuer(ISSUER).build()).serialize();
    return new Fixture(resolver, repository, users, decoder, encoded);
  }

  private record Fixture(
      Dhis2JwtAuthenticationManagerResolver resolver,
      DhisOidcProviderRepository repository,
      UserService users,
      JwtDecoder decoder,
      String encoded) {
    MockHttpServletRequest request() {
      var request = new MockHttpServletRequest("GET", "/api/me");
      request.addHeader("Authorization", "Bearer " + encoded);
      return request;
    }

    BearerTokenAuthenticationToken token() {
      return new BearerTokenAuthenticationToken(encoded);
    }

    Authentication authenticate() {
      return resolver.resolve(request()).authenticate(token());
    }

    void replace(String client, String mapping) {
      repository.clear();
      repository.addRegistration(registration("test", ISSUER, client, mapping));
    }
  }
}
