/*
 * Copyright (c) 2004-2024, University of Oslo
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
package org.hisp.dhis.system.util;

import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.DefaultRedirectStrategy;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.http.HttpRequest;
import org.apache.hc.core5.http.io.SocketConfig;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.util.Timeout;

public class HttpClientUtils {

  /** Preserve Apache's cross-authority header checks and reject any downgrade from HTTPS. */
  public static final DefaultRedirectStrategy SECURE_REDIRECTS =
      new DefaultRedirectStrategy() {
        @Override
        public boolean isRedirectAllowed(
            HttpHost current, HttpHost target, HttpRequest request, HttpContext context) {
          if ("https".equalsIgnoreCase(current.getSchemeName())
              && !"https".equalsIgnoreCase(target.getSchemeName())) {
            return false;
          }
          return super.isRedirectAllowed(current, target, request, context);
        }
      };

  public static CloseableHttpClient createCloseableHttpClient(Timeout connectionTimeout) {
    // Connect timeout
    ConnectionConfig connectionConfig =
        ConnectionConfig.custom().setConnectTimeout(Timeout.ofMilliseconds(5_000)).build();

    SocketConfig socketConfig =
        SocketConfig.custom().setSoTimeout(Timeout.ofMilliseconds(10_000)).build();

    RequestConfig requestConfig =
        RequestConfig.custom().setConnectTimeout(connectionTimeout).build();

    PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
    connectionManager.setDefaultSocketConfig(socketConfig);
    connectionManager.setDefaultConnectionConfig(connectionConfig);

    return HttpClientBuilder.create()
        .setRedirectStrategy(SECURE_REDIRECTS)
        .setConnectionManager(connectionManager)
        .setDefaultRequestConfig(requestConfig)
        .setUserAgent("")
        .build();
  }
}
