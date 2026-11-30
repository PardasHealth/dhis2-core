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
package org.hisp.dhis.webapi.security.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import java.security.KeyStore;
import java.util.concurrent.atomic.AtomicReference;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.oidc.KeyStoreUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AuthorizationServerKeyPasswordBufferTest {
  private static final String PASSWORD = "synthetic-entry-password";

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void sourceClearsItsOwnedPinAfterKeyLoad(boolean fails) throws Exception {
    var config = config(PASSWORD);
    var store = mock(KeyStore.class);
    var key = mock(RSAKey.class);
    var seen = new AtomicReference<char[]>();
    var failure = new JOSEException("synthetic key failure");
    try (var utilities = mockStatic(KeyStoreUtil.class)) {
      utilities
          .when(() -> KeyStoreUtil.readKeyStore("synthetic-store", "synthetic-store-password"))
          .thenReturn(store);
      utilities
          .when(() -> KeyStoreUtil.loadRSAPublicKey(eq(store), eq("alias"), any(char[].class)))
          .thenAnswer(
              call -> {
                char[] pin = call.getArgument(2);
                assertArrayEquals(PASSWORD.toCharArray(), pin);
                seen.set(pin);
                if (fails) throw failure;
                return key;
              });
      var authorization = new AuthorizationServerConfig();
      if (fails)
        assertSame(
            failure,
            assertThrows(IllegalStateException.class, () -> authorization.jwkSource(config))
                .getCause());
      else
        assertSame(
            key,
            ((ImmutableJWKSet<SecurityContext>) authorization.jwkSource(config))
                .getJWKSet()
                .getKeys()
                .get(0));
    }
    assertNotNull(seen.get());
    assertArrayEquals(new char[seen.get().length], seen.get());
    assertEquals(PASSWORD, config.getProperty(ConfigurationKey.OAUTH2_JWT_KEYSTORE_KEY_PASSWORD));
  }

  @Test
  void nullPinRemainsSupported() throws Exception {
    var config = config(null);
    var store = mock(KeyStore.class);
    var key = mock(RSAKey.class);
    try (var utilities = mockStatic(KeyStoreUtil.class)) {
      utilities
          .when(() -> KeyStoreUtil.readKeyStore("synthetic-store", "synthetic-store-password"))
          .thenReturn(store);
      utilities.when(() -> KeyStoreUtil.loadRSAPublicKey(store, "alias", null)).thenReturn(key);
      assertSame(
          key,
          ((ImmutableJWKSet<SecurityContext>) new AuthorizationServerConfig().jwkSource(config))
              .getJWKSet()
              .getKeys()
              .get(0));
      utilities.verify(() -> KeyStoreUtil.loadRSAPublicKey(store, "alias", null));
    }
  }

  @Test
  void disabledEphemeralGenerationStillRejectsMissingStore() {
    var config = mock(DhisConfigurationProvider.class);
    when(config.getProperty(ConfigurationKey.OAUTH2_JWT_KEYSTORE_PATH)).thenReturn("");
    try (var utilities = mockStatic(KeyStoreUtil.class)) {
      assertThrows(
          IllegalStateException.class, () -> new AuthorizationServerConfig().jwkSource(config));
      utilities.verifyNoInteractions();
    }
  }

  private static DhisConfigurationProvider config(String password) {
    var config = mock(DhisConfigurationProvider.class);
    when(config.getProperty(ConfigurationKey.OAUTH2_JWT_KEYSTORE_PATH))
        .thenReturn("synthetic-store");
    when(config.getProperty(ConfigurationKey.OAUTH2_JWT_KEYSTORE_PASSWORD))
        .thenReturn("synthetic-store-password");
    when(config.getProperty(ConfigurationKey.OAUTH2_JWT_KEYSTORE_ALIAS)).thenReturn("alias");
    when(config.getProperty(ConfigurationKey.OAUTH2_JWT_KEYSTORE_KEY_PASSWORD))
        .thenReturn(password);
    return config;
  }
}
