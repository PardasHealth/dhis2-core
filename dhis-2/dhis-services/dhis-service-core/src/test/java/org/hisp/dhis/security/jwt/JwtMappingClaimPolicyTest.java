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
import java.util.Map;
import java.util.stream.Stream;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.oidc.DhisOidcClientRegistration;
import org.hisp.dhis.security.oidc.DhisOidcProviderRepository;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

class JwtMappingClaimPolicyTest {
  private static final String ISSUER = "https://idp.example.invalid";

  @ParameterizedTest
  @MethodSource("invalidClaims")
  void malformedClaimRejectsWithoutLookingUpAnAccount(String mapping, Object value) {
    var fixture = fixture(mapping, value);
    var failure = assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    assertEquals("Invalid mapping claim", failure.getMessage());
    assertNull(failure.getCause());
    verifyNoInteractions(fixture.users());
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"sub", "custom"})
  void unsupportedConfiguredKeyRejectsBeforeUserLookup(String key) {
    var fixture = fixture(key, "synthetic-mapping-value");
    var failure = assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    assertEquals("Invalid mapping claim", failure.getMessage());
    verifyNoInteractions(fixture.users());
  }

  @ParameterizedTest
  @ValueSource(strings = {"username", "email"})
  void missingAccountErrorDoesNotEchoTheClaim(String mapping) {
    var fixture = fixture(mapping, "synthetic-private-claim-value");
    when(fixture.users().createUserDetailsByUsername(anyString())).thenReturn(null);
    when(fixture.users().createUserDetailsByOpenId(anyString())).thenReturn(null);
    var failure = assertThrows(InvalidBearerTokenException.class, fixture::authenticate);
    assertEquals("No matching DHIS2 user", failure.getMessage());
    assertNull(failure.getCause());
  }

  @ParameterizedTest
  @ValueSource(strings = {"username", "email"})
  void validStringIsPassedToTheExistingLookupWithoutNormalization(String mapping) {
    String exactValue = "  synthetic-نام  ";
    var fixture = fixture(mapping, exactValue);
    assertTrue(fixture.authenticate().isAuthenticated());
    if (mapping.equals("username")) verify(fixture.users()).createUserDetailsByUsername(exactValue);
    else verify(fixture.users()).createUserDetailsByOpenId(exactValue);
  }

  private static Stream<Arguments> invalidClaims() {
    return Stream.of("username", "email")
        .flatMap(
            mapping ->
                Stream.of(
                        null,
                        "",
                        "  ",
                        42,
                        true,
                        List.of("synthetic-value"),
                        Map.of("name", "synthetic-value"))
                    .map(value -> Arguments.of(mapping, value)));
  }

  private static Fixture fixture(String mapping, Object value) {
    var user = mock(UserDetails.class);
    when(user.isEnabled()).thenReturn(true);
    when(user.isAccountNonExpired()).thenReturn(true);
    doReturn(List.of()).when(user).getAuthorities();
    var users = mock(UserService.class);
    when(users.createUserDetailsByUsername(anyString())).thenReturn(user);
    when(users.createUserDetailsByOpenId(anyString())).thenReturn(user);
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
    var jwt =
        Jwt.withTokenValue("synthetic-decoded-token")
            .header("alg", "RS256")
            .issuer(ISSUER)
            .subject("subject")
            .audience(List.of("test-client"))
            .claims(
                claims -> {
                  if (mapping != null && value != null) claims.put(mapping, value);
                })
            .build();
    var decoder = mock(JwtDecoder.class);
    when(decoder.decode(anyString())).thenReturn(jwt);
    var resolver = new Dhis2JwtAuthenticationManagerResolver();
    ReflectionTestUtils.setField(resolver, "clientRegistrationRepository", repository);
    ReflectionTestUtils.setField(resolver, "config", config);
    ReflectionTestUtils.setField(resolver, "userService", users);
    resolver.setJwtDecoder(decoder);
    // Issuer parsing only in this unit fixture; the HTTP suite verifies real signed JWTs.
    String encoded = new PlainJWT(new JWTClaimsSet.Builder().issuer(ISSUER).build()).serialize();
    var request = new MockHttpServletRequest("GET", "/api/me");
    request.addHeader("Authorization", "Bearer " + encoded);
    return new Fixture(resolver, users, request, encoded);
  }

  private record Fixture(
      Dhis2JwtAuthenticationManagerResolver resolver,
      UserService users,
      MockHttpServletRequest request,
      String encoded) {
    Authentication authenticate() {
      return resolver.resolve(request).authenticate(new BearerTokenAuthenticationToken(encoded));
    }
  }
}
