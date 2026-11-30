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
import com.nimbusds.jwt.JWTParser;
import com.nimbusds.jwt.PlainJWT;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Base64;
import java.util.List;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.oidc.DhisOidcClientRegistration;
import org.hisp.dhis.security.oidc.DhisOidcProviderRepository;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

class JwtFailureDiagnosticsTest {
  private static final String ISSUER = "https://idp.example.invalid";
  private static final String PRIVATE = "synthetic-private-token-or-provider-details";

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void decoderFailureKeepsItsClassificationWithoutExposingProviderDiagnostics(
      boolean serviceFailure) {
    var fixture = fixture();
    JwtException failure =
        serviceFailure ? new JwtException(PRIVATE) : new BadJwtException(PRIVATE);
    when(fixture.decoder().decode(anyString())).thenThrow(failure);
    Class<? extends AuthenticationException> expectedType =
        serviceFailure ? AuthenticationServiceException.class : InvalidBearerTokenException.class;
    var actual =
        assertThrows(
            expectedType,
            () ->
                fixture
                    .resolver()
                    .resolve(fixture.request())
                    .authenticate(new BearerTokenAuthenticationToken(fixture.encoded())));
    assertEquals(
        serviceFailure ? "JWT authentication unavailable" : "Invalid JWT token",
        actual.getMessage());
    assertNull(actual.getCause());
    verifyNoInteractions(fixture.users());
  }

  @Test
  void parserFailureExcludesTokenBearingMessageAndCause() throws Exception {
    var fixture = fixture();
    try (var parser = mockStatic(JWTParser.class)) {
      parser
          .when(() -> JWTParser.parse(fixture.encoded()))
          .thenThrow(new ParseException(PRIVATE, 0));
      assertSafeIssuerFailure(fixture, fixture.request(), "Invalid JWT issuer");
    }
  }

  @Test
  void missingBearerTokenRejectsBeforeParsingOrLookup() {
    var fixture = fixture();
    assertSafeIssuerFailure(
        fixture, new MockHttpServletRequest("GET", "/api/me"), "Missing bearer token");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  ", "\t"})
  void missingOrBlankIssuerRejectsBeforeRepositoryLookup(String issuer) {
    var fixture = fixture();
    String encoded = new PlainJWT(new JWTClaimsSet.Builder().issuer(issuer).build()).serialize();
    assertSafeIssuerFailure(fixture, request(encoded), "Missing issuer");
  }

  @ParameterizedTest
  @ValueSource(strings = {"42", "[\"synthetic-private-token-or-provider-details\"]"})
  void nonStringIssuerRejectsWithFixedDescription(String jsonValue) {
    var fixture = fixture();
    String encoded =
        "eyJhbGciOiJub25lIn0."
            + Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(("{\"iss\":" + jsonValue + "}").getBytes(StandardCharsets.UTF_8))
            + ".";
    assertSafeIssuerFailure(fixture, request(encoded), "Invalid JWT issuer");
  }

  @Test
  void malformedSerializationRejectsWithFixedDescription() {
    var fixture = fixture();
    assertSafeIssuerFailure(fixture, request("NOT_A_JWT_TOKEN"), "Invalid JWT issuer");
  }

  @Test
  void malformedBearerExtractionRetainsItsExistingError() {
    var fixture = fixture();
    var failure =
        assertThrows(
            OAuth2AuthenticationException.class,
            () -> fixture.resolver().resolve(request("invalid token with spaces")));
    assertEquals("Bearer token is malformed", failure.getMessage());
    verifyNoInteractions(fixture.repository(), fixture.decoder(), fixture.users());
  }

  @Test
  void validIssuerAndTokenStillAuthenticate() {
    var fixture = fixture();
    var result =
        fixture
            .resolver()
            .resolve(fixture.request())
            .authenticate(new BearerTokenAuthenticationToken(fixture.encoded()));
    assertTrue(result.isAuthenticated());
    assertEquals("mapped-user", result.getName());
    verify(fixture.repository()).findByIssuerUri(ISSUER);
  }

  private static void assertSafeIssuerFailure(
      Fixture fixture, MockHttpServletRequest request, String message) {
    var failure =
        assertThrows(InvalidBearerTokenException.class, () -> fixture.resolver().resolve(request));
    assertEquals(message, failure.getMessage());
    assertEquals("invalid_token", failure.getError().getErrorCode());
    assertEquals(message, failure.getError().getDescription());
    assertNull(failure.getCause());
    verifyNoInteractions(fixture.repository(), fixture.decoder(), fixture.users());
  }

  private static MockHttpServletRequest request(String encoded) {
    var request = new MockHttpServletRequest("GET", "/api/me");
    request.addHeader("Authorization", "Bearer " + encoded);
    return request;
  }

  private static Fixture fixture() {
    var user = mock(UserDetails.class);
    when(user.isEnabled()).thenReturn(true);
    when(user.isAccountNonExpired()).thenReturn(true);
    doReturn(List.of()).when(user).getAuthorities();
    var users = mock(UserService.class);
    when(users.createUserDetailsByUsername("mapped-user")).thenReturn(user);
    var registration =
        ClientRegistration.withRegistrationId("test")
            .clientId("client")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("https://dhis.example.invalid/callback")
            .authorizationUri(ISSUER + "/authorize")
            .tokenUri(ISSUER + "/token")
            .issuerUri(ISSUER)
            .build();
    var repository = mock(DhisOidcProviderRepository.class);
    when(repository.findByIssuerUri(ISSUER))
        .thenReturn(
            DhisOidcClientRegistration.builder()
                .clientRegistration(registration)
                .mappingClaimKey("username")
                .build());
    var config = mock(DhisConfigurationProvider.class);
    when(config.getProperty(OIDC_DHIS2_INTERNAL_CLIENT_ID)).thenReturn("internal-client");
    var decoder = mock(JwtDecoder.class);
    when(decoder.decode(anyString()))
        .thenReturn(
            Jwt.withTokenValue("decoded-token")
                .header("alg", "RS256")
                .subject("subject")
                .issuer(ISSUER)
                .audience(List.of("client"))
                .claim("username", "mapped-user")
                .build());
    var resolver = new Dhis2JwtAuthenticationManagerResolver();
    ReflectionTestUtils.setField(resolver, "clientRegistrationRepository", repository);
    ReflectionTestUtils.setField(resolver, "config", config);
    ReflectionTestUtils.setField(resolver, "userService", users);
    resolver.setJwtDecoder(decoder);
    String encoded = new PlainJWT(new JWTClaimsSet.Builder().issuer(ISSUER).build()).serialize();
    return new Fixture(resolver, repository, users, decoder, request(encoded), encoded);
  }

  private record Fixture(
      Dhis2JwtAuthenticationManagerResolver resolver,
      DhisOidcProviderRepository repository,
      UserService users,
      JwtDecoder decoder,
      MockHttpServletRequest request,
      String encoded) {}
}
