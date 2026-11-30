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

import static org.hisp.dhis.security.oidc.provider.AbstractOidcProvider.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.RSAKey;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.interfaces.RSAPublicKey;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.hisp.dhis.security.oidc.provider.GenericOidcProviderBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.test.util.ReflectionTestUtils;

class OidcKeystorePasswordBufferTest {
  private static final String PASSWORD = "synthetic-key-password";
  @TempDir Path directory;

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void storeLoaderClearsOnlyItsOwnedPasswordAfterLoad(boolean fails) throws Exception {
    Path path = Files.createFile(directory.resolve("store"));
    var store = mock(KeyStore.class);
    var seen = new AtomicReference<char[]>();
    IOException failure = new IOException("synthetic load failure");
    doAnswer(
            call -> {
              char[] password = call.getArgument(1);
              assertArrayEquals(PASSWORD.toCharArray(), password);
              seen.set(password);
              if (fails) throw failure;
              return null;
            })
        .when(store)
        .load(any(java.io.InputStream.class), any(char[].class));
    try (var stores = mockStatic(KeyStore.class)) {
      stores.when(KeyStore::getDefaultType).thenReturn("PKCS12");
      stores.when(() -> KeyStore.getInstance("PKCS12")).thenReturn(store);
      if (fails)
        assertSame(
            failure,
            assertThrows(
                IOException.class, () -> KeyStoreUtil.readKeyStore(path.toString(), PASSWORD)));
      else assertSame(store, KeyStoreUtil.readKeyStore(path.toString(), PASSWORD));
    }
    assertCleared(seen.get());
    assertEquals("synthetic-key-password", PASSWORD);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void publicKeyHelperRetainsCallerOwnedPin(boolean fails) throws Exception {
    var store = mock(KeyStore.class);
    var cert = mock(Certificate.class);
    when(store.getCertificate("alias")).thenReturn(cert);
    when(cert.getPublicKey()).thenReturn(mock(RSAPublicKey.class));
    char[] pin = PASSWORD.toCharArray();
    var key = mock(RSAKey.class);
    var failure = new JOSEException("synthetic key failure");
    try (var keys = mockStatic(RSAKey.class)) {
      if (fails) keys.when(() -> RSAKey.load(store, "alias", pin)).thenThrow(failure);
      else keys.when(() -> RSAKey.load(store, "alias", pin)).thenReturn(key);
      if (fails)
        assertSame(
            failure,
            assertThrows(
                JOSEException.class, () -> KeyStoreUtil.loadRSAPublicKey(store, "alias", pin)));
      else assertSame(key, KeyStoreUtil.loadRSAPublicKey(store, "alias", pin));
    }
    assertArrayEquals(PASSWORD.toCharArray(), pin);
  }

  @ParameterizedTest
  @CsvSource({"getPublicKey,false", "getPublicKey,true", "getJWK,false", "getJWK,true"})
  void providerBuilderClearsItsOwnKeyPassword(String method, boolean fails) throws Exception {
    var config = config("synthetic-store", PASSWORD);
    var store = mock(KeyStore.class);
    var key = mock(RSAKey.class);
    var publicKey = mock(RSAPublicKey.class);
    when(key.toRSAPublicKey()).thenReturn(publicKey);
    var seen = new AtomicReference<char[]>();
    var failure = new JOSEException("synthetic key failure");
    org.mockito.stubbing.Answer<Object> answer =
        call -> {
          char[] password = call.getArgument(2);
          assertArrayEquals(PASSWORD.toCharArray(), password);
          seen.set(password);
          if (fails) throw failure;
          return key;
        };
    try (var utilities = mockStatic(KeyStoreUtil.class);
        var keys = mockStatic(JWK.class)) {
      utilities
          .when(() -> KeyStoreUtil.readKeyStore("synthetic-store", PASSWORD))
          .thenReturn(store);
      utilities
          .when(() -> KeyStoreUtil.loadRSAPublicKey(eq(store), eq("alias"), any(char[].class)))
          .thenAnswer(answer);
      keys.when(() -> JWK.load(eq(store), eq("alias"), any(char[].class))).thenAnswer(answer);
      if (fails) {
        var error =
            assertThrows(
                IllegalStateException.class,
                () ->
                    ReflectionTestUtils.invokeMethod(
                        GenericOidcProviderBuilder.class, method, config));
        assertSame(failure, error.getCause());
      } else {
        assertSame(
            method.equals("getPublicKey") ? publicKey : key,
            ReflectionTestUtils.invokeMethod(GenericOidcProviderBuilder.class, method, config));
      }
    }
    assertCleared(seen.get());
    assertEquals(PASSWORD, config.get(JWT_PRIVATE_KEY_PASSWORD));
    assertEquals(PASSWORD, config.get(JWT_PRIVATE_KEY_KEYSTORE_PASSWORD));
  }

  @Test
  void unusedKeyPathsDoNotReadKeystoreOrRequirePassword() {
    Map<String, String> config = new HashMap<>();
    config.put(
        CLIENT_AUTHENTICATION_METHOD, ClientAuthenticationMethod.CLIENT_SECRET_BASIC.getValue());
    try (var utilities = mockStatic(KeyStoreUtil.class);
        var keys = mockStatic(JWK.class)) {
      assertNull(
          ReflectionTestUtils.invokeMethod(
              GenericOidcProviderBuilder.class, "getPublicKey", config));
      assertNull(
          ReflectionTestUtils.invokeMethod(GenericOidcProviderBuilder.class, "getJWK", config));
      utilities.verifyNoInteractions();
      keys.verifyNoInteractions();
    }
  }

  @Test
  void realPkcs12StoreStillLoadsAndRejectsWrongPassword() throws Exception {
    Path path = directory.resolve("empty.p12");
    var store = KeyStore.getInstance("PKCS12");
    store.load(null, PASSWORD.toCharArray());
    try (var output = Files.newOutputStream(path)) {
      store.store(output, PASSWORD.toCharArray());
    }
    assertEquals(0, KeyStoreUtil.readKeyStore(path.toString(), PASSWORD).size());
    assertThrows(
        IOException.class, () -> KeyStoreUtil.readKeyStore(path.toString(), "wrong-password"));
  }

  @Test
  void realLoadedPrivateAndPublicKeysStillSignAndVerifyAfterCleanup() throws Exception {
    Path path = directory.resolve("rsa.p12");
    Path log = directory.resolve("keytool.log");
    String keytool = Path.of(System.getProperty("java.home"), "bin", "keytool").toString();
    Process process =
        new ProcessBuilder(
                keytool,
                "-genkeypair",
                "-alias",
                "alias",
                "-keyalg",
                "RSA",
                "-keysize",
                "2048",
                "-sigalg",
                "SHA256withRSA",
                "-dname",
                "CN=AFTA-test",
                "-validity",
                "1",
                "-storetype",
                "PKCS12",
                "-keystore",
                path.toString(),
                "-storepass",
                PASSWORD,
                "-keypass",
                PASSWORD,
                "-noprompt")
            .redirectErrorStream(true)
            .redirectOutput(log.toFile())
            .start();
    if (!process.waitFor(30, TimeUnit.SECONDS)) {
      process.destroyForcibly();
      fail("keytool fixture timed out");
    }
    assertEquals(
        0,
        process.exitValue(),
        () -> {
          try {
            return Files.readString(log);
          } catch (IOException e) {
            return "keytool failed";
          }
        });
    var config = config(path.toString(), PASSWORD);
    RSAKey key =
        ReflectionTestUtils.invokeMethod(GenericOidcProviderBuilder.class, "getJWK", config);
    RSAPublicKey publicKey =
        ReflectionTestUtils.invokeMethod(GenericOidcProviderBuilder.class, "getPublicKey", config);
    assertNotNull(key);
    assertTrue(key.isPrivate());
    assertEquals(key.toRSAPublicKey().getModulus(), publicKey.getModulus());
    var message =
        new JWSObject(new JWSHeader(JWSAlgorithm.RS256), new Payload("synthetic assertion"));
    message.sign(new RSASSASigner(key));
    assertTrue(message.verify(new RSASSAVerifier(publicKey)));
  }

  private static Map<String, String> config(String path, String password) {
    Map<String, String> config = new HashMap<>();
    config.put(JWT_PRIVATE_KEY_KEYSTORE_PATH, path);
    config.put(JWT_PRIVATE_KEY_KEYSTORE_PASSWORD, password);
    config.put(JWT_PRIVATE_KEY_ALIAS, "alias");
    config.put(JWT_PRIVATE_KEY_PASSWORD, password);
    config.put(CLIENT_AUTHENTICATION_METHOD, ClientAuthenticationMethod.PRIVATE_KEY_JWT.getValue());
    return config;
  }

  private static void assertCleared(char[] password) {
    assertNotNull(password);
    assertArrayEquals(new char[password.length], password);
  }
}
