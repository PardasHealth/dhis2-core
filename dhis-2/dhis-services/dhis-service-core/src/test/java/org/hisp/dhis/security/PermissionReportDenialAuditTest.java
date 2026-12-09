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
package org.hisp.dhis.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class PermissionReportDenialAuditTest {
  private final ApplicationContext owner = mock(ApplicationContext.class);
  private final SecurityAuditPersistence persistence = mock(SecurityAuditPersistence.class);
  private final DhisConfigurationProvider config = mock(DhisConfigurationProvider.class);
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private final Logger logger =
      (Logger) LogManager.getLogger(PermissionReportDenialAuditListener.class);
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void setup() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(true);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
    var configuration = logger.getContext().getConfiguration();
    original = configuration.getLoggers().get(logger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(logger.getName(), Level.INFO, false);
    capture.start();
    isolated.addAppender(capture, null, null);
    configuration.addLogger(logger.getName(), isolated);
    logger.getContext().updateLoggers();
  }

  @AfterEach
  void restore() {
    TransactionSynchronizationManager.setActualTransactionActive(false);
    TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
  }

  @ParameterizedTest
  @CsvSource({
    "SHARING_MANAGE_DENIED,true,true",
    "SHARING_MANAGE_DENIED,true,false",
    "SHARING_MANAGE_DENIED,false,true",
    "CASCADE_UPDATE_DENIED,true,true",
    "CASCADE_UPDATE_DENIED,true,false",
    "CASCADE_UPDATE_DENIED,false,true"
  })
  void canonicalDenialsHonorIndependentSinks(
      PermissionReportDenialEvent.Kind kind, boolean logs, boolean database) throws Exception {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(logs);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(database);
    listener(mapper)
        .onApplicationEvent(
            new PermissionReportDenialEvent(owner, "ActorUid001", "Evaluated01", kind));
    String payload;
    if (database) {
      var audit = record();
      payload = audit.getData();
      assertEquals("AE-024", audit.getCode());
      assertEquals("DENIED", audit.getAttributes().get("outcome"));
      assertEquals(kind.name(), audit.getAttributes().get("denialKind"));
    } else {
      verifyNoInteractions(persistence);
      payload = capture.messages.get(0).substring("SECURITY_AUDIT_RECORD ".length());
    }
    assertEquals(logs ? List.of("SECURITY_AUDIT_RECORD " + payload) : List.of(), capture.messages);
    var data = mapper.readTree(payload);
    assertEquals("ActorUid001", data.get("actorUid").asText());
    assertEquals("Evaluated01", data.get("evaluatedUid").asText());
    assertEquals(
        kind == PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED ? "E3014" : "E3001",
        data.get("permissionErrorCode").asText());
    assertEquals("NATIVE_PERMISSION_CHECK_ARGUMENT", data.get("evaluationSource").asText());
    assertEquals("NATIVE_THREAD_UID_SNAPSHOT", data.get("actorSource").asText());
    assertEquals("ACCESS_DENIED", data.get("operation").asText());
    assertEquals("DENIED", data.get("outcome").asText());
    assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
    assertEquals("PERMISSION_ERROR_REPORT", data.get("observationScope").asText());
    assertFalse(data.get("initiatorVerified").asBoolean());
    for (String field :
        List.of("request", "uri", "query", "headers", "body", "exception", "message", "subjectUid"))
      assertFalse(data.has(field));
  }

  @Test
  void disabledSinksDoNothing() {
    when(config.isEnabled(any())).thenReturn(false);
    listener(mapper).onApplicationEvent(event(owner, null));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void foreignContextIsIgnored() {
    listener(mapper).onApplicationEvent(event(new Object(), "ActorUid001"));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void unresolvedCallerHasNoInventedIdentity() throws Exception {
    listener(mapper).onApplicationEvent(event(owner, null));
    var data = mapper.readTree(record().getData());
    assertFalse(data.has("actorUid"));
    assertEquals("UNRESOLVED_NATIVE_THREAD", data.get("actorSource").asText());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void activeTransactionDoesNotDelayOrRelabelTheDenial(boolean readOnly) throws Exception {
    TransactionSynchronizationManager.setActualTransactionActive(true);
    TransactionSynchronizationManager.setCurrentTransactionReadOnly(readOnly);
    listener(mapper).onApplicationEvent(event(owner, "ActorUid001"));
    var data = mapper.readTree(record().getData());
    assertTrue(data.get("transactionObserved").asBoolean());
    assertEquals(readOnly, data.get("transactionReadOnly").asBoolean());
    assertEquals("DENIAL_OBSERVATION", data.get("completionScope").asText());
    assertEquals("DENIED", data.get("outcome").asText());
  }

  @Test
  void storageFailureIsContainedWithoutPrivateCause() {
    doThrow(new IllegalStateException("private-storage-detail")).when(persistence).persist(any());
    assertDoesNotThrow(() -> listener(mapper).onApplicationEvent(event(owner, null)));
    assertTrue(
        capture.messages.stream().anyMatch(x -> x.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(x -> x.contains("private-storage-detail")));
  }

  @Test
  void codecFailureIsContainedWithoutPrivateCause() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(
            new com.fasterxml.jackson.core.JsonProcessingException("private-codec-detail") {});
    assertDoesNotThrow(() -> listener(broken).onApplicationEvent(event(owner, null)));
    verifyNoInteractions(persistence);
    assertTrue(
        capture.messages.stream()
            .anyMatch(x -> x.contains("SECURITY_AUDIT_SERIALIZATION_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(x -> x.contains("private-codec-detail")));
  }

  @Test
  void unexpectedObserverFailureIsContained() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(new IllegalStateException("private-observer-detail"));
    assertDoesNotThrow(() -> listener(broken).onApplicationEvent(event(owner, null)));
    verifyNoInteractions(persistence);
    assertTrue(
        capture.messages.stream()
            .anyMatch(x -> x.contains("PERMISSION_REPORT_DENIAL_AUDIT_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(x -> x.contains("private-observer-detail")));
  }

  @Test
  void synchronousCollectionIsRequired() {
    assertFalse(listener(mapper).supportsAsyncExecution());
  }

  @Test
  void missingEvaluationIsNotInferredFromTheActor() throws Exception {
    listener(mapper)
        .onApplicationEvent(
            new PermissionReportDenialEvent(
                owner,
                "ActorUid001",
                null,
                PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED));
    var data = mapper.readTree(record().getData());
    assertFalse(data.has("evaluatedUid"));
    assertEquals("UNRESOLVED_PERMISSION_CHECK_ARGUMENT", data.get("evaluationSource").asText());
  }

  private PermissionReportDenialEvent event(Object source, String uid) {
    return new PermissionReportDenialEvent(
        source, uid, "Evaluated01", PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED);
  }

  private PermissionReportDenialAuditListener listener(ObjectMapper codec) {
    return new PermissionReportDenialAuditListener(owner, persistence, config, codec);
  }

  private Audit record() {
    var c = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(c.capture());
    return c.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-denial-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
