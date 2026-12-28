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
package org.hisp.dhis.message;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.mail.MessagingException;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;
import org.apache.commons.mail.HtmlEmail;
import org.hisp.dhis.setting.SystemSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EmailTransportTlsTest {
  @Test
  void onlyExplicitFalseDisablesStartTls() {
    assertTrue(SystemSettings.of(Map.of()).getEmailTls());
    for (String value : new String[] {"true", "TRUE", "false ", "off", "invalid", ""}) {
      assertTrue(SystemSettings.of(Map.of("keyEmailTls", value)).getEmailTls());
    }
    assertFalse(SystemSettings.of(Map.of("keyEmailTls", "FaLsE")).getEmailTls());
  }

  @Test
  void requiresStartTlsAndServerIdentityOnlyWhenEnabled() throws Exception {
    for (boolean tls : new boolean[] {true, false}) {
      HtmlEmail email = new HtmlEmail();
      email.setHostName("localhost");
      EmailMessageSender.configureTransport(email, tls);
      var session = email.getMailSession();
      assertEquals(String.valueOf(tls), session.getProperty("mail.smtp.starttls.enable"));
      assertEquals(String.valueOf(tls), session.getProperty("mail.smtp.starttls.required"));
      assertEquals(tls, Boolean.parseBoolean(session.getProperty("mail.smtp.ssl.checkserveridentity")));
    }
  }

  @Test
  void missingStartTlsStopsBeforeMailOrAuthentication() throws Exception {
    var executor = Executors.newSingleThreadExecutor();
    try (var server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      server.setSoTimeout(5000);
      var peer = executor.submit(() -> {
        try (var socket = server.accept()) {
          socket.setSoTimeout(5000);
          var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
          var out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.US_ASCII);
          out.print("220 localhost test\r\n");
          out.flush();
          assertTrue(in.readLine().startsWith("EHLO "));
          out.print("250 localhost\r\n");
          out.flush();
          String next = in.readLine();
          if ("QUIT".equals(next)) out.println("221 closing");
          return next;
        }
      });
      HtmlEmail email = new HtmlEmail();
      String host = server.getInetAddress().getHostAddress();
      email.setHostName(host);
      EmailMessageSender.configureTransport(email, true);
      var session = email.getMailSession();
      session.getProperties().setProperty("mail.smtp.timeout", "5000");
      session.getProperties().setProperty("mail.smtp.localhost", "localhost");
      try (var transport = session.getTransport("smtp")) {
        var failure = assertThrows(MessagingException.class,
            () -> transport.connect(host, server.getLocalPort(), null, null));
        assertTrue(failure.getMessage().contains("STARTTLS"));
      }
      String next = peer.get(6, TimeUnit.SECONDS);
      assertTrue(next == null || "QUIT".equals(next));
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  void negotiatesStartTlsOnlyWithTrustedMatchingPeer(@TempDir Path dir) throws Exception {
    Path store = dir.resolve("smtp.p12");
    var tool = new ProcessBuilder(
        Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
        "-genkeypair", "-alias", "smtp", "-keyalg", "RSA", "-keysize", "2048",
        "-dname", "CN=localhost", "-ext", "SAN=DNS:localhost",
        "-storetype", "PKCS12", "-keystore", store.toString(),
        "-storepass:env", "SMTP_FIXTURE_PASSWORD", "-noprompt");
    tool.environment().put("SMTP_FIXTURE_PASSWORD", "test-only");
    assertEquals(0, tool.inheritIO().start().waitFor());
    var keys = KeyStore.getInstance("PKCS12");
    try (var input = Files.newInputStream(store)) {
      keys.load(input, "test-only".toCharArray());
    }
    var km = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
    km.init(keys, "test-only".toCharArray());
    var tm = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
    tm.init(keys);
    var server = SSLContext.getInstance("TLS");
    server.init(km.getKeyManagers(), null, null);
    var trusted = SSLContext.getInstance("TLS");
    trusted.init(null, tm.getTrustManagers(), null);
    exchange(server, trusted, "localhost", true);
    exchange(server, trusted, "127.0.0.1", false);
    exchange(server, SSLContext.getDefault(), "localhost", false);
  }

  private static void exchange(SSLContext server, SSLContext client, String host, boolean accept)
      throws Exception {
    var executor = Executors.newSingleThreadExecutor();
    try (var listener = new ServerSocket(0, 1, InetAddress.getByName(host))) {
      listener.setSoTimeout(8000);
      var peer = executor.submit(() -> {
        try (var socket = listener.accept()) {
          socket.setSoTimeout(8000);
          var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
          var out = socket.getOutputStream();
          out.write("220 localhost ready\r\n".getBytes(StandardCharsets.US_ASCII));
          assertTrue(in.readLine().startsWith("EHLO "));
          out.write("250-localhost\r\n250 STARTTLS\r\n".getBytes(StandardCharsets.US_ASCII));
          assertEquals("STARTTLS", in.readLine());
          out.write("220 begin TLS\r\n".getBytes(StandardCharsets.US_ASCII));
          try (var secure = (SSLSocket) server.getSocketFactory().createSocket(
              socket, host, socket.getPort(), true)) {
            secure.setUseClientMode(false);
            secure.startHandshake();
            var commands = new BufferedReader(
                new InputStreamReader(secure.getInputStream(), StandardCharsets.US_ASCII));
            String hello = commands.readLine();
            if (hello == null) return false;
            assertTrue(hello.startsWith("EHLO "));
            secure.getOutputStream().write("250 localhost\r\n".getBytes(StandardCharsets.US_ASCII));
            assertEquals("QUIT", commands.readLine());
            secure.getOutputStream().write("221 bye\r\n".getBytes(StandardCharsets.US_ASCII));
            return true;
          } catch (java.io.IOException ex) {
            if (accept) throw ex;
            return false;
          }
        }
      });
      var email = new HtmlEmail();
      email.setHostName(host);
      EmailMessageSender.configureTransport(email, true);
      var session = email.getMailSession();
      var props = session.getProperties();
      props.put("mail.smtp.ssl.socketFactory", client.getSocketFactory());
      props.setProperty("mail.smtp.timeout", "8000");
      props.setProperty("mail.smtp.localhost", "localhost");
      try (var transport = session.getTransport("smtp")) {
        if (accept) {
          transport.connect(host, listener.getLocalPort(), null, null);
        } else {
          assertThrows(MessagingException.class,
              () -> transport.connect(host, listener.getLocalPort(), null, null));
        }
      }
      assertEquals(accept, peer.get(10, TimeUnit.SECONDS));
    } finally {
      executor.shutdownNow();
    }
  }
}
