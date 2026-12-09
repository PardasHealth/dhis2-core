/*
 * Copyright (c) 2004-2026, University of Oslo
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
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;

class SharingPermissionAuditTest {
  private final ApplicationContext owner = mock(ApplicationContext.class);
  private final SecurityAuditPersistence persistence = mock(SecurityAuditPersistence.class);
  private final DhisConfigurationProvider config = mock(DhisConfigurationProvider.class);
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void setup() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(true);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
    logger = (Logger) LogManager.getLogger(SharingPermissionAuditListener.class);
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
    if (org.springframework.transaction.support.TransactionSynchronizationManager
        .isSynchronizationActive())
      org.springframework.transaction.support.TransactionSynchronizationManager
          .clearSynchronization();
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setActualTransactionActive(false);
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setCurrentTransactionReadOnly(false);
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1, 2})
  void immutableProjectionUsesEnclosingCompletion(int status) throws Exception {
    transaction(false);
    listener().onApplicationEvent(event(owner));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
    complete(status);
    var audit = record();
    var data = mapper.readTree(audit.getData());
    assertEquals("AE-023", audit.getCode());
    assertEquals(
        status == 0 ? "COMMITTED" : status == 1 ? "ROLLED_BACK" : "COMPLETION_UNKNOWN",
        data.get("outcome").asText());
    assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
  }

  @Test
  void noTransactionDoesNotInventVerification() throws Exception {
    listener().onApplicationEvent(event(owner));
    var data = mapper.readTree(record().getData());
    assertEquals("TRANSACTION_UNVERIFIED", data.get("outcome").asText());
    assertFalse(data.get("transactionObserved").asBoolean());
  }

  @Test
  void readOnlyCompletionIsLabelled() throws Exception {
    transaction(true);
    listener().onApplicationEvent(event(owner));
    complete(0);
    assertEquals(
        "COMMITTED_READ_ONLY_CONTEXT", mapper.readTree(record().getData()).get("outcome").asText());
  }

  @Test
  void savepointRollbackIsNotMislabelledAsCommittedChange() throws Exception {
    transaction(false);
    listener().onApplicationEvent(event(owner));
    org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations()
        .forEach(s -> s.savepointRollback(new Object()));
    complete(0);
    assertEquals(
        "SAVEPOINT_ROLLBACK_OBSERVED", mapper.readTree(record().getData()).get("outcome").asText());
  }

  @Test
  void foreignContextIsIgnored() {
    listener().onApplicationEvent(event(new Object()));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({"false,false", "true,false", "false,true"})
  void configuredSinksRemainIndependent(boolean logs, boolean database) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(logs);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(database);
    listener().onApplicationEvent(event(owner));
    verify(persistence, times(database ? 1 : 0)).persist(any());
    assertEquals(logs ? 1 : 0, capture.messages.size());
  }

  @Test
  void asyncMulticasterRegistersCompletionSynchronously() {
    transaction(false);
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    List<Runnable> queued = new ArrayList<>();
    multicaster.setTaskExecutor(queued::add);
    multicaster.addApplicationListener(listener());
    multicaster.multicastEvent(event(owner));
    assertTrue(queued.isEmpty());
    verifyNoInteractions(persistence);
    complete(0);
    assertNotNull(record());
  }

  @Test
  void payloadContainsOnlySafeFlagsCountsAndContext() throws Exception {
    listener().onApplicationEvent(event(owner));
    var audit = record();
    var data = mapper.readTree(audit.getData());
    assertEquals("ShareTarget", data.get("subjectUid").asText());
    assertEquals("ActorUid001", data.get("actorUid").asText());
    assertEquals("SHARING_PERMISSION_UPDATE_REQUEST", data.get("operation").asText());
    assertEquals("PRE_ENTITY_UPDATE_PERMISSION_FIELDS", data.get("stateScope").asText());
    assertTrue(data.get("ownerChanged").asBoolean());
    assertTrue(data.get("userAccessChanged").asBoolean());
    assertEquals(1, data.get("previousUserGrantCount").asInt());
    assertEquals(2, data.get("newUserGrantCount").asInt());
    assertFalse(data.has("sharing"));
    assertFalse(data.has("owner"));
    assertFalse(data.has("users"));
    assertFalse(data.has("name"));
    assertFalse(data.get("initiatorVerified").asBoolean());
  }

  @Test
  void storageFailureIsContainedWithoutPrivateCause() {
    doThrow(new IllegalStateException("private-storage-detail")).when(persistence).persist(any());
    assertDoesNotThrow(() -> listener().onApplicationEvent(event(owner)));
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("private-storage-detail")));
  }

  @Test
  void codecFailureIsContainedAndDoesNotPersist() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(
            new com.fasterxml.jackson.core.JsonProcessingException("private-codec-detail") {});
    assertDoesNotThrow(
        () ->
            new SharingPermissionAuditListener(owner, persistence, config, broken)
                .onApplicationEvent(event(owner)));
    verifyNoInteractions(persistence);
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("private-codec-detail")));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1, 2})
  void sqlReturnedTargetsHaveDistinctScopeWithoutInventedSnapshots(int status) throws Exception {
    transaction(false);
    listener()
        .onApplicationEvent(
            SharingPermissionUpdateEvent.forSqlGroupGrantRemoval(
                owner, "ShareTarget", "org.hisp.dhis.user.UserGroup", "ActorUid001"));
    verifyNoInteractions(persistence);
    complete(status);
    var audit = record();
    var data = mapper.readTree(audit.getData());
    assertEquals("SQL_GROUP_GRANT_REMOVAL", data.get("operation").asText());
    assertEquals("SQL_UPDATE_RETURNED_UID", data.get("stateScope").asText());
    assertEquals(1, data.get("removedGroupGrantCount").asInt());
    assertFalse(data.has("previousGroupGrantCount"));
    assertFalse(data.has("newGroupGrantCount"));
    assertFalse(data.has("ownerChanged"));
    assertEquals(
        status == 0 ? "COMMITTED" : status == 1 ? "ROLLED_BACK" : "COMPLETION_UNKNOWN",
        data.get("outcome").asText());
    assertEquals(data.get("operation").asText(), audit.getAttributes().get("operation"));
    assertEquals(data.get("stateScope").asText(), audit.getAttributes().get("stateScope"));
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
  }

  @Test
  void sqlWithoutTransactionDoesNotInventVerification() throws Exception {
    listener()
        .onApplicationEvent(
            SharingPermissionUpdateEvent.forSqlGroupGrantRemoval(
                owner, "ShareTarget", "org.hisp.dhis.user.UserGroup", null));
    var data = mapper.readTree(record().getData());
    assertEquals("TRANSACTION_UNVERIFIED", data.get("outcome").asText());
    assertFalse(data.has("actorUid"));
    assertEquals("UNRESOLVED_NATIVE_THREAD", data.get("actorSource").asText());
  }

  private void transaction(boolean readOnly) {
    org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setActualTransactionActive(true);
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setCurrentTransactionReadOnly(readOnly);
  }

  private void complete(int status) {
    org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations()
        .forEach(s -> s.afterCompletion(status));
  }

  private SharingPermissionAuditListener listener() {
    return new SharingPermissionAuditListener(owner, persistence, config, mapper);
  }

  private SharingPermissionUpdateEvent event(Object source) {
    return new SharingPermissionUpdateEvent(
        source,
        "ShareTarget",
        "org.hisp.dhis.user.UserGroup",
        "ActorUid001",
        new SharingPermissionUpdateEvent.Delta(true, true, true, true, 1, 2, 1, 2));
  }

  private Audit record() {
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    return captor.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-user-account-mutation-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
