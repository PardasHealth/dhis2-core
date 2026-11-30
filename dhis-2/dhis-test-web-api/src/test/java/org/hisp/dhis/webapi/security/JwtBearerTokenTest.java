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

import static org.hisp.dhis.http.HttpClientAdapter.JwtTokenHeader;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;
import org.hisp.dhis.http.HttpStatus;
import org.hisp.dhis.security.jwt.Dhis2JwtAuthenticationManagerResolver;
import org.hisp.dhis.security.oidc.DhisOidcProviderRepository;
import org.hisp.dhis.security.oidc.GenericOidcProviderConfigParser;
import org.hisp.dhis.test.webapi.ControllerWithJwtTokenAuthTestBase;
import org.hisp.dhis.test.webapi.json.domain.JsonError;
import org.hisp.dhis.test.webapi.json.domain.JsonUser;
import org.hisp.dhis.user.User;
import org.hisp.dhis.webapi.security.config.DhisWebApiWebSecurityConfig;
import org.hisp.dhis.webapi.security.utils.JoseHeader;
import org.hisp.dhis.webapi.security.utils.JoseHeaderNames;
import org.hisp.dhis.webapi.security.utils.JwtClaimsSet;
import org.hisp.dhis.webapi.security.utils.JwtUtils;
import org.hisp.dhis.webapi.security.utils.TestJoseHeaders;
import org.hisp.dhis.webapi.security.utils.TestJwks;
import org.hisp.dhis.webapi.security.utils.TestJwtClaimsSets;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * @author Morten Svanæs <msvanaes@dhis2.org>
 */
class JwtBearerTokenTest extends ControllerWithJwtTokenAuthTestBase {
  public static final String TEST_PROVIDER_ONE_URI = "testproviderone.com";

  public static final String TEST_PROVIDER_ONE_NAME = "testproviderone";

  public static final String CLIENT_ID_1 = "client-1";

  public static final String DEFAULT_EMAIL = "admin@dhis2.org";

  public static final String DEFAULT_MAPPING_CLAIM = "email";

  private static final RSAKey RSA_KEY = TestJwks.DEFAULT_RSA_JWK;

  @Autowired private DhisOidcProviderRepository dhisOidcProviderRepository;

  @Autowired private Dhis2JwtAuthenticationManagerResolver dhis2JwtAuthenticationManagerResolver;

  private static JwtUtils jwsEncoder;

  private static NimbusJwtDecoder jwtDecoder;

  @BeforeAll
  static void setUpClass() throws JOSEException {
    DhisWebApiWebSecurityConfig.setApiContextPath("");
    JWKSource<SecurityContext> jwkSource =
        (jwkSelector, securityContext) -> jwkSelector.select(new JWKSet(List.of(RSA_KEY)));
    jwsEncoder = new JwtUtils(jwkSource);
    jwtDecoder = NimbusJwtDecoder.withPublicKey(RSA_KEY.toRSAPublicKey()).build();
  }

  @BeforeEach
  void setUp() {
    dhis2JwtAuthenticationManagerResolver.setJwtDecoder(jwtDecoder);
    dhisOidcProviderRepository.clear();
  }

  private Jwt createJwt(String provider, String clientId, String mappingKey, String mappingValue) {
    JoseHeader joseHeader = TestJoseHeaders.joseHeader(provider).build();
    JwtClaimsSet jwtClaimsSet =
        TestJwtClaimsSets.jwtClaimsSet(provider, clientId, mappingKey, mappingValue).build();
    return jwsEncoder.encode(joseHeader, jwtClaimsSet);
  }

  private Jwt createExpiredJwt(
      String provider, String clientId, String mappingKey, String mappingValue) {
    Instant expiresAt = Instant.ofEpochSecond(1614961190);
    Instant issuedAt = expiresAt.minus(1, ChronoUnit.HOURS);
    JoseHeader joseHeader = TestJoseHeaders.joseHeader(provider).build();
    JwtClaimsSet jwtClaimsSet =
        TestJwtClaimsSets.jwtClaimsSet(provider, clientId, mappingKey, mappingValue)
            .issuedAt(issuedAt)
            .notBefore(issuedAt)
            .expiresAt(expiresAt)
            .build();
    return jwsEncoder.encode(joseHeader, jwtClaimsSet);
  }

  @Test
  void testJwkEncodeEndDecode() {
    Jwt encodedJws =
        createJwt(TEST_PROVIDER_ONE_URI, CLIENT_ID_1, DEFAULT_MAPPING_CLAIM, DEFAULT_EMAIL);
    assertEquals("JWT", encodedJws.getHeaders().get(JoseHeaderNames.TYP));
    assertEquals(RSA_KEY.getKeyID(), encodedJws.getHeaders().get(JoseHeaderNames.KID));
    assertNotNull(encodedJws.getId());
    String tokenValue = encodedJws.getTokenValue();
    jwtDecoder.decode(tokenValue);
  }

  @Test
  void testSuccessfulRequest() {
    setupTestingProvider(CLIENT_ID_1, TEST_PROVIDER_ONE_NAME, TEST_PROVIDER_ONE_URI);
    User openIDUser = createOpenIDUser("openiduser", "openiduser@oidc.org");
    String tokenValue =
        createJwt(TEST_PROVIDER_ONE_URI, CLIENT_ID_1, "email", "openiduser@oidc.org")
            .getTokenValue();
    JsonUser user =
        GET("/me?fields=settings,id", JwtTokenHeader(tokenValue)).content().as(JsonUser.class);
    assertEquals(openIDUser.getUid(), user.getId());
  }

  @Test
  void testMalformedToken() {
    assertInvalidTokenError("Invalid JWT issuer", GET("/me", JwtTokenHeader("NOT_A_JWT_TOKEN")));
  }

  @Test
  void testExpiredToken() {
    setupTestingProvider(CLIENT_ID_1, TEST_PROVIDER_ONE_NAME, TEST_PROVIDER_ONE_URI);
    String tokenValue =
        createExpiredJwt(TEST_PROVIDER_ONE_URI, CLIENT_ID_1, DEFAULT_MAPPING_CLAIM, DEFAULT_EMAIL)
            .getTokenValue();
    assertInvalidTokenError("Invalid JWT token", GET("/me", JwtTokenHeader(tokenValue)));
  }

  /**
   * This error happens when using ephemeral signing keys, so for example when you restart the
   * server, the access tokens issued before the restart will no longer be valid. Here it is
   * simulated by signing the token with an algorithm (RS384) that the decoder does not accept, so
   * no matching key is found.
   */
  @Test
  void testUnknownSigningKey() {
    setupTestingProvider(CLIENT_ID_1, TEST_PROVIDER_ONE_NAME, TEST_PROVIDER_ONE_URI);
    JoseHeader joseHeader =
        TestJoseHeaders.joseHeader(SignatureAlgorithm.RS384, TEST_PROVIDER_ONE_URI).build();
    JwtClaimsSet jwtClaimsSet =
        TestJwtClaimsSets.jwtClaimsSet(
                TEST_PROVIDER_ONE_URI, CLIENT_ID_1, DEFAULT_MAPPING_CLAIM, DEFAULT_EMAIL)
            .build();
    String tokenValue = jwsEncoder.encode(joseHeader, jwtClaimsSet).getTokenValue();
    assertInvalidTokenError("Invalid JWT token", GET("/me", JwtTokenHeader(tokenValue)));
  }

  @Test
  void testMissingUser() {
    setupTestingProvider(CLIENT_ID_1, TEST_PROVIDER_ONE_NAME, TEST_PROVIDER_ONE_URI);
    String tokenValue =
        createJwt(TEST_PROVIDER_ONE_URI, CLIENT_ID_1, DEFAULT_MAPPING_CLAIM, DEFAULT_EMAIL)
            .getTokenValue();
    assertInvalidTokenError("No matching DHIS2 user", GET("/me", JwtTokenHeader(tokenValue)));
  }

  @Test
  void testNoClientMatch() {
    String providerURI = "testprovidertwo.com";
    setupTestingProvider("client-2", "testprovidertwo", providerURI);
    String tokenValue =
        createJwt(providerURI, CLIENT_ID_1, DEFAULT_MAPPING_CLAIM, DEFAULT_EMAIL).getTokenValue();
    assertInvalidTokenError("Invalid audience", GET("/me", JwtTokenHeader(tokenValue)));
  }

  @ParameterizedTest
  @CsvSource({"username,disabled", "username,expired", "email,disabled", "email,expired"})
  void rejectsInactiveLocalAccountDespiteValidSignedToken(String mapping, String state) {
    String issuer = setupMappedProvider(mapping);
    User user = createOpenIDUser("inactivejwtuser", "inactivejwtuser@oidc.org");
    setAccountState(user, state);
    String token =
        createJwt(
                issuer,
                CLIENT_ID_1,
                mapping,
                mapping.equals("username") ? user.getUsername() : user.getOpenId())
            .getTokenValue();
    assertInactiveTokenError(mapping, state, GET("/me", JwtTokenHeader(token)));
  }

  @ParameterizedTest
  @CsvSource({"username,disabled", "username,expired", "email,disabled", "email,expired"})
  void previouslyAcceptedTokenRechecksAccountAndRecoversAfterReenable(
      String mapping, String state) {
    String issuer = setupMappedProvider(mapping);
    User user = createOpenIDUser("changingjwtuser", "changingjwtuser@oidc.org");
    String token =
        createJwt(
                issuer,
                CLIENT_ID_1,
                mapping,
                mapping.equals("username") ? user.getUsername() : user.getOpenId())
            .getTokenValue();
    assertEquals(
        user.getUid(),
        GET("/me?fields=id", JwtTokenHeader(token)).content().as(JsonUser.class).getId());
    setAccountState(user, state);
    assertInactiveTokenError(mapping, state, GET("/me", JwtTokenHeader(token)));
    injectAdminIntoSecurityContext();
    user.setDisabled(false);
    user.setAccountExpiry(null);
    userService.updateUser(user);
    hibernateService.flushSession();
    assertEquals(
        user.getUid(),
        GET("/me?fields=id", JwtTokenHeader(token)).content().as(JsonUser.class).getId());
  }

  @Test
  void futureAccountExpiryStillPermitsValidSignedToken() {
    setupTestingProvider(CLIENT_ID_1, TEST_PROVIDER_ONE_NAME, TEST_PROVIDER_ONE_URI);
    User user = createOpenIDUser("futurejwtuser", "futurejwtuser@oidc.org");
    user.setAccountExpiry(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
    userService.updateUser(user);
    String token =
        createJwt(TEST_PROVIDER_ONE_URI, CLIENT_ID_1, "email", "futurejwtuser@oidc.org")
            .getTokenValue();
    assertEquals(
        user.getUid(),
        GET("/me?fields=id", JwtTokenHeader(token)).content().as(JsonUser.class).getId());
  }

  @ParameterizedTest
  @MethodSource("invalidMappingClaims")
  void malformedSignedMappingClaimReturnsControlledUnauthorized(String mapping, Object value) {
    String issuer = setupMappedProvider(mapping);
    var headers = TestJoseHeaders.joseHeader(issuer).build();
    var claims =
        TestJwtClaimsSets.jwtClaimsSet(issuer, CLIENT_ID_1, mapping, "synthetic-placeholder")
            .claims(
                values -> {
                  if (value == null) values.remove(mapping);
                  else values.put(mapping, value);
                })
            .build();
    String token = jwsEncoder.encode(headers, claims).getTokenValue();
    var response = assertDoesNotThrow(() -> GET("/me", JwtTokenHeader(token)));
    assertInvalidTokenError("Invalid mapping claim", response);
  }

  private static Stream<Arguments> invalidMappingClaims() {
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

  @Test
  void removedIssuerCannotReusePreviouslyAcceptedSignedToken() {
    String issuer = "withdrawnprovider.com";
    setupTestingProvider(CLIENT_ID_1, "withdrawnprovider", issuer);
    User user = createOpenIDUser("withdrawnjwtuser", "withdrawnjwtuser@oidc.org");
    String token = createJwt(issuer, CLIENT_ID_1, "email", user.getOpenId()).getTokenValue();
    assertEquals(
        user.getUid(),
        GET("/me?fields=id", JwtTokenHeader(token)).content().as(JsonUser.class).getId());
    dhisOidcProviderRepository.clear();
    assertInvalidTokenError("Invalid issuer", GET("/me", JwtTokenHeader(token)));
    setupTestingProvider(CLIENT_ID_1, "withdrawnprovider", issuer);
    assertEquals(
        user.getUid(),
        GET("/me?fields=id", JwtTokenHeader(token)).content().as(JsonUser.class).getId());
  }

  @Test
  void replacementIssuerRegistrationAppliesCurrentAudienceToSignedTokens() {
    String issuer = "replacementprovider.com";
    setupTestingProvider(CLIENT_ID_1, "replacementprovider", issuer);
    User user = createOpenIDUser("replacementjwtuser", "replacementjwtuser@oidc.org");
    String oldToken = createJwt(issuer, CLIENT_ID_1, "email", user.getOpenId()).getTokenValue();
    assertEquals(
        user.getUid(),
        GET("/me?fields=id", JwtTokenHeader(oldToken)).content().as(JsonUser.class).getId());
    dhisOidcProviderRepository.clear();
    setupTestingProvider("replacement-client", "replacementprovider", issuer);
    assertInvalidTokenError("Invalid audience", GET("/me", JwtTokenHeader(oldToken)));
    String newToken =
        createJwt(issuer, "replacement-client", "email", user.getOpenId()).getTokenValue();
    assertEquals(
        user.getUid(),
        GET("/me?fields=id", JwtTokenHeader(newToken)).content().as(JsonUser.class).getId());
  }

  @Test
  void decoderFailureDoesNotEchoProviderDetailsInResponseOrChallenge() {
    String issuer = "diagnosticsprovider.com";
    setupTestingProvider(CLIENT_ID_1, "diagnosticsprovider", issuer);
    String token = createJwt(issuer, CLIENT_ID_1, "email", DEFAULT_EMAIL).getTokenValue();
    String privateDetails = "synthetic-private-provider-details";
    dhis2JwtAuthenticationManagerResolver.setJwtDecoder(
        value -> {
          throw new BadJwtException(privateDetails);
        });
    try {
      var response = GET("/me", JwtTokenHeader(token));
      assertInvalidTokenError("Invalid JWT token", response);
      String challenge = response.header("WWW-Authenticate");
      assertNotNull(challenge);
      assertFalse(challenge.contains(privateDetails));
    } finally {
      dhis2JwtAuthenticationManagerResolver.setJwtDecoder(jwtDecoder);
    }
  }

  @ParameterizedTest
  @MethodSource("invalidIssuerClaims")
  void invalidSignedIssuerReturnsFixedAuthenticationError(Object issuer) throws JOSEException {
    Map<String, Object> claims = new HashMap<>(Map.of("sub", "subject", "aud", CLIENT_ID_1));
    if (issuer != null) claims.put("iss", issuer);
    var signed =
        new JWSObject(
            new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(RSA_KEY.getKeyID()).build(),
            new Payload(claims));
    signed.sign(new RSASSASigner(RSA_KEY));
    String expected =
        issuer == null || issuer instanceof String ? "Missing issuer" : "Invalid JWT issuer";
    assertInvalidTokenError(expected, GET("/me", JwtTokenHeader(signed.serialize())));
  }

  private static Stream<Arguments> invalidIssuerClaims() {
    return Stream.of(null, "", "  ", 42, List.of("private-issuer-value")).map(Arguments::of);
  }

  private void setAccountState(User user, String state) {
    injectAdminIntoSecurityContext();
    if (state.equals("disabled")) user.setDisabled(true);
    else user.setAccountExpiry(Date.from(Instant.now().minus(1, ChronoUnit.DAYS)));
    userService.updateUser(user);
    hibernateService.flushSession();
  }

  private String setupMappedProvider(String mapping) {
    String issuer = "testprovider" + mapping + ".com";
    setupTestingProvider(CLIENT_ID_1, "testprovider" + mapping, issuer, mapping);
    return issuer;
  }

  private void assertInactiveTokenError(String mapping, String state, HttpResponse response) {
    JsonError error = response.error(HttpStatus.UNAUTHORIZED);
    assertEquals("invalid_token", error.getMessage());
    // The OpenID lookup already excludes disabled users; retain that rejection path.
    if (mapping.equals("username") || state.equals("expired")) {
      assertEquals("User is disabled or account has expired", error.getDevMessage());
    }
  }

  private void assertInvalidTokenError(String expected, HttpResponse response) {
    JsonError error = response.error(HttpStatus.UNAUTHORIZED);
    assertEquals("invalid_token", error.getMessage());
    assertEquals(expected, error.getDevMessage());
  }

  private void setupTestingProvider(
      String clientId, String providerName, final String providerURI) {
    setupTestingProvider(clientId, providerName, providerURI, DEFAULT_MAPPING_CLAIM);
  }

  private void setupTestingProvider(
      String clientId, String providerName, String providerURI, String mapping) {
    Properties config = new Properties();
    config.put("oidc.provider." + providerName + ".client_id", clientId);
    config.put("oidc.provider." + providerName + ".mapping_claim", mapping);
    config.put("oidc.provider." + providerName + ".client_secret", "secret");
    config.put("oidc.provider." + providerName + ".issuer_uri", "https://" + providerURI);
    config.put(
        "oidc.provider." + providerName + ".authorization_uri",
        "https://" + providerURI + "/authorize");
    config.put("oidc.provider." + providerName + ".token_uri", "https://" + providerURI + "/token");
    config.put(
        "oidc.provider." + providerName + ".user_info_uri", "https://" + providerURI + "/userinfo");
    config.put("oidc.provider." + providerName + ".jwk_uri", "https://" + providerURI + "/jwk");
    GenericOidcProviderConfigParser.parse(config)
        .forEach(dhisOidcProviderRepository::addRegistration);
  }
}
